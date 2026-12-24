package com.lis.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lis.enums.SampleProcessStatus;
import com.lis.mapper.BgxtBrxxMapper;
import com.lis.mapper.BgxtHisXmMapper;
import com.lis.mapper.SysXtszMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.imageio.ImageIO;
import java.awt.Color;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Base64;
import java.util.Date;
import java.util.List;
import java.util.Map;

@Service
@Slf4j
public class LabelPrintService {

    @Autowired
    private BgxtBrxxMapper brxxMapper;

    @Autowired
    private BgxtHisXmMapper bgxtHisXmMapper;

    @Autowired
    private SysXtszMapper xtszMapper;

    @Autowired
    private SampleProcessService sampleProcessService;

    @Autowired
    private ReportTemplateService reportTemplateService;

    @Autowired
    private HeadlessBrowserPdfService headlessBrowserPdfService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public byte[] generateLabelPdf(Integer brxxId) {
        return generateLabelPdf(brxxId, null);
    }

    public byte[] generateLabelPdf(Integer brxxId, String operatorCode) {
        try {
            Map<String, Object> data = brxxMapper.selectLabelDataById(brxxId);
            if (data == null) {
                throw new RuntimeException("样本不存在");
            }

            Map<String, Object> barcodeTemplate = reportTemplateService.getDefaultBarcodeTemplate();
            if (barcodeTemplate != null) {
                byte[] pdf = renderBarcodeTemplatePdf(List.of(data), barcodeTemplate);
                sampleProcessService.markIfAbsent(brxxId, SampleProcessStatus.BARCODE_PRINTED,
                    operatorCode, null, null, "打印条码模板PDF");
                return pdf;
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            com.lowagie.text.Document document = new com.lowagie.text.Document(
                com.lowagie.text.PageSize.A4.rotate(), 30, 30, 30, 30);

            com.lowagie.text.pdf.PdfWriter writer = com.lowagie.text.pdf.PdfWriter.getInstance(document, outputStream);
            document.open();

            String hospitalName = getHospitalName();
            String barcode = (String) data.get("brxx_tmh");

            com.lowagie.text.pdf.BaseFont baseFont = getChineseFont();
            if (baseFont == null) {
                baseFont = com.lowagie.text.pdf.BaseFont.createFont();
            }
            com.lowagie.text.Font titleFont = new com.lowagie.text.Font(baseFont, 20, com.lowagie.text.Font.BOLD);
            com.lowagie.text.Font headerFont = new com.lowagie.text.Font(baseFont, 14, com.lowagie.text.Font.BOLD);
            com.lowagie.text.Font normalFont = new com.lowagie.text.Font(baseFont, 12, com.lowagie.text.Font.NORMAL);

            document.add(new com.lowagie.text.Paragraph(hospitalName, titleFont));
            document.add(new com.lowagie.text.Paragraph("检验标本标签", headerFont));
            document.add(new com.lowagie.text.Paragraph(" "));

            String name = (String) data.get("brxm");
            Integer gender = (Integer) data.get("brxb");
            String genderStr = gender != null ? (gender == 1 ? "男" : "女") : "";
            String age = data.get("brnl") != null ? data.get("brnl").toString() : "";

            String dept = (String) data.get("ksmc");
            String bed = (String) data.get("brch");
            String sampleType = (String) data.get("bbzl");
            String sampleNo = (String) data.get("syh");
            String dateStr = "";
            Object jyrq = data.get("jyrq");
            if (jyrq != null) {
                if (jyrq instanceof Date) {
                    dateStr = new SimpleDateFormat("yyyy-MM-dd").format((Date) jyrq);
                } else {
                    dateStr = jyrq.toString().substring(0, 10);
                }
            }

            document.add(new com.lowagie.text.Paragraph("条码号: " + (barcode != null ? barcode : ""), headerFont));
            document.add(new com.lowagie.text.Paragraph("姓名: " + (name != null ? name : "") + "  性别: " + genderStr + "  年龄: " + age, normalFont));
            document.add(new com.lowagie.text.Paragraph("科室: " + (dept != null ? dept : ""), normalFont));
            document.add(new com.lowagie.text.Paragraph("床号: " + (bed != null ? bed : "") + "  标本: " + (sampleType != null ? sampleType : ""), normalFont));
            document.add(new com.lowagie.text.Paragraph("样本号: " + (sampleNo != null ? sampleNo : "") + "  日期: " + dateStr, normalFont));
            document.add(new com.lowagie.text.Paragraph(" "));

            com.lowagie.text.pdf.PdfContentByte canvas = writer.getDirectContent();

            if (barcode != null && !barcode.isEmpty()) {
                com.lowagie.text.pdf.Barcode128 barcode128 = new com.lowagie.text.pdf.Barcode128();
                barcode128.setCode(barcode);
                barcode128.setFont(null);
                barcode128.setBarHeight(40f);
                barcode128.setX(1.5f);
                com.lowagie.text.Image barcodeImage = barcode128.createImageWithBarcode(canvas, null, null);
                barcodeImage.setAbsolutePosition(100, 100);
                barcodeImage.scaleToFit(200, 50);
                document.add(barcodeImage);
            }

            document.close();
            sampleProcessService.markIfAbsent(brxxId, SampleProcessStatus.BARCODE_PRINTED,
                operatorCode, null, null, "打印条码PDF");
            return outputStream.toByteArray();

        } catch (Exception e) {
            log.error("生成标签PDF失败", e);
            throw new RuntimeException("生成标签PDF失败：" + e.getMessage());
        }
    }

    public byte[] generateLabelsPdf(List<Integer> brxxIds) {
        if (brxxIds == null || brxxIds.isEmpty()) {
            throw new RuntimeException("没有可打印的标本标签");
        }

        try {
            List<Map<String, Object>> labels = new ArrayList<>();
            for (Integer brxxId : brxxIds) {
                if (brxxId == null) {
                    continue;
                }
                Map<String, Object> data = brxxMapper.selectLabelDataById(brxxId);
                if (data != null) {
                    labels.add(data);
                }
            }
            if (labels.isEmpty()) {
                throw new RuntimeException("没有可打印的标本标签");
            }

            Map<String, Object> barcodeTemplate = reportTemplateService.getDefaultBarcodeTemplate();
            if (barcodeTemplate != null) {
                byte[] pdf = renderBarcodeTemplatePdf(labels, barcodeTemplate);
                for (Integer brxxId : brxxIds) {
                    sampleProcessService.markIfAbsent(brxxId, SampleProcessStatus.BARCODE_PRINTED,
                        "admin", null, null, "批量打印条码模板PDF");
                }
                return pdf;
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            com.lowagie.text.Document document = new com.lowagie.text.Document(
                com.lowagie.text.PageSize.A4.rotate(), 30, 30, 30, 30);
            com.lowagie.text.pdf.PdfWriter writer = com.lowagie.text.pdf.PdfWriter.getInstance(document, outputStream);
            document.open();

            String hospitalName = getHospitalName();
            com.lowagie.text.pdf.BaseFont baseFont = getChineseFont();
            if (baseFont == null) {
                baseFont = com.lowagie.text.pdf.BaseFont.createFont();
            }
            com.lowagie.text.Font titleFont = new com.lowagie.text.Font(baseFont, 20, com.lowagie.text.Font.BOLD);
            com.lowagie.text.Font headerFont = new com.lowagie.text.Font(baseFont, 14, com.lowagie.text.Font.BOLD);
            com.lowagie.text.Font normalFont = new com.lowagie.text.Font(baseFont, 12, com.lowagie.text.Font.NORMAL);

            for (int index = 0; index < labels.size(); index++) {
                if (index > 0) {
                    document.newPage();
                }
                Map<String, Object> data = labels.get(index);
                String barcode = data.get("brxx_tmh") == null ? "" : String.valueOf(data.get("brxx_tmh"));
                String name = data.get("brxm") == null ? "" : String.valueOf(data.get("brxm"));
                Integer gender = data.get("brxb") instanceof Number ? ((Number) data.get("brxb")).intValue() : null;
                String genderStr = gender == null ? "" : (gender == 1 ? "男" : "女");
                String age = data.get("brnl") == null ? "" : String.valueOf(data.get("brnl"));
                String dept = data.get("ksmc") == null ? "" : String.valueOf(data.get("ksmc"));
                String bed = data.get("brch") == null ? "" : String.valueOf(data.get("brch"));
                String sampleType = data.get("bbzl") == null ? "" : String.valueOf(data.get("bbzl"));
                String sampleNo = data.get("syh") == null ? "" : String.valueOf(data.get("syh"));
                String dateStr = "";
                Object jyrq = data.get("jyrq");
                if (jyrq instanceof Date) {
                    dateStr = new SimpleDateFormat("yyyy-MM-dd").format((Date) jyrq);
                } else if (jyrq != null) {
                    String value = jyrq.toString();
                    dateStr = value.length() >= 10 ? value.substring(0, 10) : value;
                }

                document.add(new com.lowagie.text.Paragraph(hospitalName, titleFont));
                document.add(new com.lowagie.text.Paragraph("检验标本标签", headerFont));
                document.add(new com.lowagie.text.Paragraph(" "));
                document.add(new com.lowagie.text.Paragraph("条码号: " + barcode, headerFont));
                document.add(new com.lowagie.text.Paragraph(
                    "姓名: " + name + "  性别: " + genderStr + "  年龄: " + age, normalFont));
                document.add(new com.lowagie.text.Paragraph("科室: " + dept, normalFont));
                document.add(new com.lowagie.text.Paragraph("床号: " + bed + "  标本: " + sampleType, normalFont));
                document.add(new com.lowagie.text.Paragraph("样本号: " + sampleNo + "  日期: " + dateStr, normalFont));
                document.add(new com.lowagie.text.Paragraph(" "));

                if (!barcode.isEmpty()) {
                    com.lowagie.text.pdf.PdfContentByte canvas = writer.getDirectContent();
                    com.lowagie.text.pdf.Barcode128 barcode128 = new com.lowagie.text.pdf.Barcode128();
                    barcode128.setCode(barcode);
                    barcode128.setFont(null);
                    barcode128.setBarHeight(40f);
                    barcode128.setX(1.5f);
                    com.lowagie.text.Image barcodeImage = barcode128.createImageWithBarcode(canvas, null, null);
                    barcodeImage.setAbsolutePosition(100, 100);
                    barcodeImage.scaleToFit(200, 50);
                    document.add(barcodeImage);
                }
            }
            document.close();
            for (Integer brxxId : brxxIds) {
                sampleProcessService.markIfAbsent(brxxId, SampleProcessStatus.BARCODE_PRINTED,
                    "admin", null, null, "批量打印条码PDF");
            }
            return outputStream.toByteArray();
        } catch (Exception e) {
            log.error("批量生成标签PDF失败", e);
            throw new RuntimeException("批量生成标签PDF失败：" + e.getMessage());
        }
    }

    private byte[] renderBarcodeTemplatePdf(List<Map<String, Object>> labels,
                                            Map<String, Object> template) throws Exception {
        String htmlContent = text(template.get("html_content"));
        if (htmlContent.isEmpty()) {
            throw new RuntimeException("条码模板内容为空");
        }
        JsonNode root = objectMapper.readTree(htmlContent);
        JsonNode components = root.path("components");
        if (!components.isArray() || components.isEmpty()) {
            throw new RuntimeException("条码模板没有组件");
        }

        double paperWidthMm = positiveNumber(template.get("paper_width_mm"),
                root.path("paperWidthMm"), 60d);
        double paperHeightMm = positiveNumber(template.get("paper_height_mm"),
                root.path("paperHeightMm"), 40d);
        int canvasWidth = (int) Math.round(paperWidthMm * 3.779527559);
        int canvasHeight = (int) Math.round(paperHeightMm * 3.779527559);

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset=\"UTF-8\"/>");
        html.append("<style>")
                .append("@page{size:").append(paperWidthMm).append("mm ").append(paperHeightMm).append("mm;margin:0;}")
                .append("html,body{margin:0;padding:0;background:#fff;font-family:SimSun,serif;}")
                .append(".label-page{position:relative;width:").append(canvasWidth).append("px;height:")
                .append(canvasHeight).append("px;overflow:hidden;page-break-after:always;}")
                .append("</style></head><body>");

        for (Map<String, Object> label : labels) {
            Map<String, Object> values = buildBarcodeTemplateData(label);
            html.append("<div class=\"label-page\">");
            for (JsonNode component : components) {
                appendBarcodeTemplateComponent(html, component, values);
            }
            html.append("</div>");
        }
        html.append("</body></html>");

        byte[] pdf = headlessBrowserPdfService.render(html.toString());
        if (pdf == null || pdf.length == 0) {
            throw new RuntimeException("条码模板PDF生成失败");
        }
        return pdf;
    }

    private void appendBarcodeTemplateComponent(StringBuilder html, JsonNode component,
                                                Map<String, Object> values) throws Exception {
        String type = component.path("type").asText("");
        double left = number(component.path("left"), 0);
        double top = number(component.path("top"), 0);
        double width = number(component.path("width"), 120);
        double height = number(component.path("height"), 20);
        int fontSize = component.path("fontSize").asInt(12);
        String fontFamily = component.path("fontFamily").asText("SimSun,serif");
        String fontWeight = component.path("fontWeight").asText("normal");
        String color = component.path("color").asText("#333333");
        String textAlign = component.path("textAlign").asText("left");
        String positionStyle = "position:absolute;left:" + left + "px;top:" + top
                + "px;width:" + width + "px;height:" + height
                + "px;overflow:hidden;box-sizing:border-box;";

        String componentField = component.path("field").asText("");
        if ("barcode".equals(type) || "barcodeImage".equals(componentField)) {
            String sourceField = componentField.isBlank() ? "barcode" : componentField;
            String barcode = blankToEmpty(values.get(sourceField));
            String image = createBarcodeDataUri(barcode);
            if (component.path("showBarcodeValue").asBoolean(false)) {
                int valueFontSize = component.path("barcodeValueFontSize").asInt(10);
                html.append("<div style=\"").append(positionStyle)
                        .append("display:flex;flex-direction:column;align-items:center;justify-content:center;\">")
                        .append("<img src=\"").append(image)
                        .append("\" style=\"flex:1;min-height:0;max-width:100%;object-fit:contain;\"/>")
                        .append("<div style=\"font-family:SimSun,serif;font-size:").append(valueFontSize)
                        .append("px;color:#333;line-height:1;white-space:nowrap;\">")
                        .append(escapeHtml(barcode)).append("</div></div>");
            } else {
                html.append("<img src=\"").append(image).append("\" style=\"")
                        .append(positionStyle).append("object-fit:contain;\"/>");
            }
            return;
        }

        String style = positionStyle + "font-family:" + escapeAttr(fontFamily)
                + ";font-size:" + fontSize + "px;font-weight:" + escapeAttr(fontWeight)
                + ";color:" + escapeAttr(color) + ";text-align:" + escapeAttr(textAlign)
                + ";line-height:1.25;white-space:normal;";

        if ("divider".equals(type)) {
            html.append("<div style=\"").append(positionStyle)
                    .append("border-top:1px solid #333;\"></div>");
            return;
        }
        if ("space".equals(type)) {
            html.append("<div style=\"").append(positionStyle).append("\"></div>");
            return;
        }

        String text;
        if ("field".equals(type)) {
            String field = component.path("field").asText("");
            String value = blankToEmpty(values.get(field));
            boolean showLabel = component.path("showLabel").asBoolean(true);
            String label = component.path("label").asText("");
            text = showLabel && !label.isBlank() ? label + "：" + value : value;
        } else {
            text = component.path("text").asText(component.path("label").asText(""));
        }
        html.append("<div style=\"").append(style).append("\">")
                .append(escapeHtml(text)).append("</div>");
    }

    private Map<String, Object> buildBarcodeTemplateData(Map<String, Object> data) throws Exception {
        Map<String, Object> values = new java.util.LinkedHashMap<>(data);
        putIfAbsent(values, "sampleId", data.get("brxx_id"));
        putIfAbsent(values, "barcode", data.get("brxx_tmh"));
        putIfAbsent(values, "sampleBarcode", data.get("brxx_tmh"));
        putIfAbsent(values, "sampleNo", data.get("syh"));
        putIfAbsent(values, "patientId", data.get("brbh"));
        putIfAbsent(values, "inpatientNo", data.get("brbh"));
        putIfAbsent(values, "outpatientNo", data.get("brbh"));
        putIfAbsent(values, "visitNo", data.get("brbh"));
        putIfAbsent(values, "medicalRecordNo", data.get("brbh"));
        putIfAbsent(values, "applicationNo", data.get("bgbh"));
        putIfAbsent(values, "reportNo", data.get("bgbh"));
        putIfAbsent(values, "patientName", data.get("brxm"));
        putIfAbsent(values, "gender", genderText(data.get("brxb")));
        putIfAbsent(values, "age", data.get("brnl"));
        putIfAbsent(values, "department", data.get("ksmc"));
        putIfAbsent(values, "bedNo", data.get("brch"));
        putIfAbsent(values, "specimen", data.containsKey("specimenName")
                ? data.get("specimenName") : data.get("bbzl"));
        putIfAbsent(values, "applicationTime", formatDateTime(data.get("jyrq")));
        putIfAbsent(values, "collectionTime", formatDateTime(data.get("srrq")));
        putIfAbsent(values, "receiveTime", formatDateTime(data.get("shrq")));
        String orderItems = resolveOrderItems(data);
        putIfAbsent(values, "orderItems", orderItems);
        putIfAbsent(values, "comboItems", orderItems);
        putIfAbsent(values, "medicalOrders", orderItems);
        putIfAbsent(values, "testItems", orderItems);
        putIfAbsent(values, "hospitalName", getHospitalName());
        values.put("barcodeImage", createBarcodeDataUri(blankToEmpty(values.get("barcode"))));
        return values;
    }

    private String resolveOrderItems(Map<String, Object> data) {
        Object sampleIdValue = data.get("brxx_id");
        if (sampleIdValue == null) {
            return blankToEmpty(data.get("bgmc"));
        }
        Integer sampleId;
        try {
            sampleId = Integer.parseInt(String.valueOf(sampleIdValue));
        } catch (NumberFormatException e) {
            return blankToEmpty(data.get("bgmc"));
        }
        try {
            List<Map<String, Object>> rows = bgxtHisXmMapper.selectByBrxxId(sampleId);
            String value = rows.stream()
                    .map(row -> blankToEmpty(row.get("zhxmmc")))
                    .filter(item -> !item.isBlank())
                    .distinct()
                    .collect(java.util.stream.Collectors.joining("、"));
            return value.isBlank() ? blankToEmpty(data.get("bgmc")) : value;
        } catch (Exception e) {
            log.warn("读取样本医嘱项目失败: brxxId={}, error={}", sampleId, e.getMessage());
            return blankToEmpty(data.get("bgmc"));
        }
    }

    private String createBarcodeDataUri(String barcode) throws Exception {
        if (barcode == null || barcode.isBlank()) {
            return "";
        }
        com.lowagie.text.pdf.Barcode128 barcode128 = new com.lowagie.text.pdf.Barcode128();
        barcode128.setCode(barcode);
        barcode128.setFont(null);
        barcode128.setBarHeight(40f);
        barcode128.setX(1.5f);
        java.awt.Image image = barcode128.createAwtImage(Color.BLACK, Color.WHITE);
        int width = Math.max(1, image.getWidth(null));
        int height = Math.max(1, image.getHeight(null));
        BufferedImage buffered = new BufferedImage(width, height, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = buffered.createGraphics();
        graphics.drawImage(image, 0, 0, null);
        graphics.dispose();
        ByteArrayOutputStream output = new ByteArrayOutputStream();
        ImageIO.write(buffered, "png", output);
        return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
    }

    private void putIfAbsent(Map<String, Object> target, String key, Object value) {
        if (!target.containsKey(key) || target.get(key) == null
                || String.valueOf(target.get(key)).isBlank()) {
            target.put(key, value == null ? "" : value);
        }
    }

    private String genderText(Object value) {
        if (value instanceof Number) {
            Number number = (Number) value;
            return number.intValue() == 1 ? "男" : (number.intValue() == 2 ? "女" : "");
        }
        String text = text(value);
        return "1".equals(text) ? "男" : ("2".equals(text) ? "女" : text);
    }

    private String formatDateTime(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Date) {
            Date date = (Date) value;
            return new SimpleDateFormat("yyyy-MM-dd HH:mm").format(date);
        }
        String text = String.valueOf(value);
        return text.length() >= 16 ? text.substring(0, 16) : text;
    }

    private double positiveNumber(Object primary, JsonNode fallback, double defaultValue) {
        double value = number(primary, Double.NaN);
        if (!Double.isFinite(value) || value <= 0) {
            value = number(fallback, defaultValue);
        }
        return value > 0 ? value : defaultValue;
    }

    private double number(Object value, double defaultValue) {
        if (value == null) {
            return defaultValue;
        }
        if (value instanceof Number) {
            Number number = (Number) value;
            return number.doubleValue();
        }
        try {
            return Double.parseDouble(String.valueOf(value));
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    private double number(JsonNode node, double defaultValue) {
        return node == null || node.isMissingNode() || node.isNull()
                ? defaultValue : node.asDouble(defaultValue);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String blankToEmpty(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private String escapeHtml(String value) {
        if (value == null) {
            return "";
        }
        return value.replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;");
    }

    private String escapeAttr(String value) {
        return escapeHtml(value).replace("\"", "&quot;");
    }

    private String getHospitalName() {
        try {
            String name = xtszMapper.selectHospitalName();
            return name != null ? name : "医院名称";
        } catch (Exception e) {
            return "医院名称";
        }
    }

    private com.lowagie.text.pdf.BaseFont getChineseFont() {
        try {
            return com.lowagie.text.pdf.BaseFont.createFont("STSong-Light", "UniGB-UCS2-H", com.lowagie.text.pdf.BaseFont.NOT_EMBEDDED);
        } catch (Exception e) {
            log.warn("获取中文字体失败", e);
            try {
                return com.lowagie.text.pdf.BaseFont.createFont();
            } catch (Exception ex) {
                return null;
            }
        }
    }
}
