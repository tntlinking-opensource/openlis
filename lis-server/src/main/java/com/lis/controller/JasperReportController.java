package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.JasperReportService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/jasper-report")
@Slf4j
public class JasperReportController {

    @Autowired
    private JasperReportService jasperReportService;

    @GetMapping("/list")
    public ResponseEntity<List<Map<String, Object>>> list(
            @RequestParam(required = false) String keyword,
            @RequestParam(required = false) Integer enabled) {
        return ResponseEntity.ok(jasperReportService.listReports(keyword, enabled));
    }

    @GetMapping("/{id}")
    public ResponseEntity<Map<String, Object>> get(@PathVariable Integer id) {
        return ResponseEntity.ok(jasperReportService.getReport(id));
    }

    @OperationLog(value = "保存 JasperReports 模板", module = "报表管理设计")
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> save(@RequestBody Map<String, Object> data) {
        try {
            Integer reportId = jasperReportService.saveReport(data);
            return ResponseEntity.ok(Map.of(
                "success", true,
                "message", "保存成功",
                "reportId", reportId
            ));
        } catch (Exception e) {
            log.error("保存 JasperReports 模板失败", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    @PostMapping("/validate")
    public ResponseEntity<Map<String, Object>> validate(@RequestBody Map<String, Object> data) {
        Object content = data.get("jrxmlContent");
        return ResponseEntity.ok(jasperReportService.validate(content == null ? "" : content.toString()));
    }

    @PostMapping("/preview")
    public ResponseEntity<Map<String, Object>> preview(@RequestBody Map<String, Object> data) {
        try {
            Integer reportId = toInteger(data.get("reportId"));
            Integer brxxId = toInteger(data.get("brxxId"));
            String jrxmlContent = data.get("jrxmlContent") == null ? null : data.get("jrxmlContent").toString();
            return ResponseEntity.ok(jasperReportService.preview(reportId, jrxmlContent, brxxId));
        } catch (Exception e) {
            log.error("预览 JasperReports 模板失败", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    @GetMapping("/{id}/download")
    public ResponseEntity<byte[]> download(@PathVariable Integer id) {
        Map<String, Object> report = jasperReportService.getReport(id);
        String reportCode = String.valueOf(report.getOrDefault("report_code", "jasper_report"));
        byte[] content = jasperReportService.downloadJrxml(id);
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_XML);
        headers.setContentDisposition(ContentDisposition.attachment()
            .filename(reportCode + ".jrxml", StandardCharsets.UTF_8)
            .build());
        return ResponseEntity.ok().headers(headers).body(content);
    }

    @OperationLog(value = "删除 JasperReports 模板", module = "报表管理设计")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Integer id) {
        try {
            jasperReportService.deleteReport(id);
            return ResponseEntity.ok(Map.of("success", true, "message", "删除成功"));
        } catch (Exception e) {
            log.error("删除 JasperReports 模板失败", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    @OperationLog(value = "设置默认 JasperReports 模板", module = "报表管理设计")
    @PostMapping("/set-default/{id}")
    public ResponseEntity<Map<String, Object>> setDefault(@PathVariable Integer id) {
        try {
            jasperReportService.setDefault(id);
            return ResponseEntity.ok(Map.of("success", true, "message", "已设为默认模板"));
        } catch (Exception e) {
            log.error("设置默认 JasperReports 模板失败", e);
            return ResponseEntity.badRequest().body(Map.of(
                "success", false,
                "message", e.getMessage()
            ));
        }
    }

    @GetMapping("/samples")
    public ResponseEntity<List<Map<String, Object>>> samples(@RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(jasperReportService.listPreviewSamples(keyword));
    }

    @GetMapping("/resolve")
    public ResponseEntity<Map<String, Object>> resolve(@RequestParam(required = false) Integer sbDjid) {
        Map<String, Object> report = jasperReportService.resolveTemplate(sbDjid);
        Map<String, Object> result = new HashMap<>();
        result.put("success", report != null);
        result.put("template", report);
        return ResponseEntity.ok(result);
    }

    private Integer toInteger(Object value) {
        if (value == null || value.toString().isBlank()) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(value.toString().trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
