package com.lis.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.stream.Stream;

@Service
@Slf4j
public class HeadlessBrowserPdfService {

    private static final String[] DEFAULT_BROWSER_PATHS = {
        "C:\\Program Files\\Google\\Chrome\\Application\\chrome.exe",
        "C:\\Program Files (x86)\\Microsoft\\Edge\\Application\\msedge.exe",
        "C:\\Program Files\\Microsoft\\Edge\\Application\\msedge.exe"
    };

    @Value("${lis.pdf.browser-path:}")
    private String configuredBrowserPath;

    @Value("${lis.pdf.base-url:http://127.0.0.1:3000/}")
    private String baseUrl;

    @Value("${lis.pdf.timeout-seconds:60}")
    private int timeoutSeconds;

    public byte[] render(String html) {
        Path workDirectory = null;
        try {
            String browserPath = resolveBrowserPath();
            if (browserPath == null) {
                log.warn("未找到 Chrome/Edge，回退旧 PDF 转换器");
                return null;
            }

            workDirectory = Files.createTempDirectory("lis-report-pdf-");
            Path htmlFile = workDirectory.resolve("report.html");
            Path pdfFile = workDirectory.resolve("report.pdf");
            Path logFile = workDirectory.resolve("browser.log");
            Files.writeString(htmlFile, injectBaseHref(html), StandardCharsets.UTF_8);

            List<String> command = new ArrayList<>();
            command.add(browserPath);
            command.add("--headless=new");
            command.add("--disable-gpu");
            command.add("--no-sandbox");
            command.add("--disable-extensions");
            command.add("--hide-scrollbars");
            command.add("--run-all-compositor-stages-before-draw");
            command.add("--virtual-time-budget=5000");
            command.add("--no-pdf-header-footer");
            command.add("--print-to-pdf-no-header");
            command.add("--user-data-dir=" + workDirectory.resolve("profile"));
            command.add("--print-to-pdf=" + pdfFile);
            command.add(htmlFile.toUri().toString());

            ProcessBuilder processBuilder = new ProcessBuilder(command);
            processBuilder.redirectErrorStream(true);
            processBuilder.redirectOutput(logFile.toFile());
            Process process = processBuilder.start();
            boolean finished = process.waitFor(Math.max(10, timeoutSeconds), TimeUnit.SECONDS);
            if (!finished) {
                process.destroyForcibly();
                log.warn("Chrome PDF 转换超时");
                return null;
            }

            if (process.exitValue() != 0 || !Files.exists(pdfFile) || Files.size(pdfFile) == 0) {
                log.warn("Chrome PDF 转换失败，exitCode={}, log={}",
                    process.exitValue(), readLog(logFile));
                return null;
            }

            return Files.readAllBytes(pdfFile);
        } catch (Exception e) {
            log.warn("Chrome PDF 转换异常，回退旧 PDF 转换器: {}", e.getMessage());
            return null;
        } finally {
            deleteQuietly(workDirectory);
        }
    }

    private String resolveBrowserPath() {
        if (configuredBrowserPath != null && !configuredBrowserPath.isBlank()) {
            Path configured = Path.of(configuredBrowserPath);
            if (Files.isRegularFile(configured)) {
                return configured.toString();
            }
        }

        String environmentPath = System.getenv("CHROME_PATH");
        if (environmentPath != null && !environmentPath.isBlank()
                && Files.isRegularFile(Path.of(environmentPath))) {
            return environmentPath;
        }

        for (String candidate : DEFAULT_BROWSER_PATHS) {
            if (Files.isRegularFile(Path.of(candidate))) {
                return candidate;
            }
        }
        return null;
    }

    private String injectBaseHref(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        String normalizedBase = baseUrl == null || baseUrl.isBlank()
            ? "http://127.0.0.1:3000/"
            : baseUrl.trim();
        if (!normalizedBase.endsWith("/")) {
            normalizedBase += "/";
        }
        String baseTag = "<base href=\"" + normalizedBase.replace("\"", "&quot;") + "\">";
        String lower = html.toLowerCase();
        int headIndex = lower.indexOf("<head>");
        if (headIndex >= 0) {
            return html.substring(0, headIndex + 6) + baseTag + html.substring(headIndex + 6);
        }
        return "<!DOCTYPE html><html><head>" + baseTag + "</head><body>" + html + "</body></html>";
    }

    private String readLog(Path logFile) {
        try {
            return Files.exists(logFile) ? Files.readString(logFile, StandardCharsets.UTF_8) : "";
        } catch (IOException ignored) {
            return "";
        }
    }

    private void deleteQuietly(Path directory) {
        if (directory == null || !Files.exists(directory)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(directory)) {
            paths.sorted(Comparator.reverseOrder()).forEach(path -> {
                try {
                    Files.deleteIfExists(path);
                } catch (IOException ignored) {
                }
            });
        } catch (IOException ignored) {
        }
    }
}
