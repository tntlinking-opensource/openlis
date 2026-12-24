package com.lis.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.lis.mapper.ReportTemplateMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import lombok.extern.slf4j.Slf4j;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.util.*;

@Service
@Slf4j
public class TemplateRenderService {

    @Autowired
    private ReportTemplateMapper templateMapper;

    @Autowired
    private SpecimenTypeService specimenTypeService;

    private final ObjectMapper objectMapper = new ObjectMapper();

    private static final double RESULT_TABLE_LINE_HEIGHT_RATIO = 1.2;
    private static final int RESULT_TABLE_CELL_VERTICAL_PADDING = 4;
    private static final int RESULT_TABLE_HEADER_BORDER = 1;

    public String renderReport(Integer templateId, Map<String, Object> reportData) {
        Map<String, Object> template = null;
        String searchReason = "";

        if (templateId != null) {
            template = templateMapper.getById(templateId);
            if (template == null) {
                return "<div style='padding:40px;text-align:center;color:#e74c3c;font-size:16px;'>错误：指定的模板不存在（templateId=" + templateId + "）</div>";
            }
            searchReason = "指定模板";
        } else {
            Object reportTypeObj = reportData.get("reportType");
            Object bbzlCodeObj = reportData.get("bbzlCode");
            String bbzlCode = bbzlCodeObj == null ? null : String.valueOf(bbzlCodeObj);
            Object sbDjidObj = reportData.get("sb_djid");
            Integer sbDjid = null;
            if (sbDjidObj != null) {
                if (sbDjidObj instanceof Number) {
                    sbDjid = ((Number) sbDjidObj).intValue();
                } else {
                    try { sbDjid = Integer.parseInt(sbDjidObj.toString()); } catch (NumberFormatException ignored) {}
                }
            }
            // 优先级1: 组合项目ReportType匹配（对应Delphi: isnull(@ReportType,sb.bblb)=bggs.bgid）
            if (template == null && reportTypeObj != null) {
                String reportTypeCode = "RT_" + reportTypeObj;
                template = templateMapper.getTemplateByCode(reportTypeCode);
                if (template != null) {
                    searchReason = "组合项目ReportType匹配(reportType=" + reportTypeObj + ")";
                    log.info("报告模板匹配成功: {}, brxxId={}", searchReason, reportData.get("brxx_id"));
                }
            }

            // 优先级2: 仪器+标本类型匹配
            if (template == null && sbDjid != null && bbzlCode != null) {
                template = templateMapper.getTemplateBySbDjidAndBbzl(sbDjid, bbzlCode);
                if (template != null) {
                    searchReason = "仪器+标本类型匹配(sbDjid=" + sbDjid + ",bbzl=" + bbzlCode + ")";
                }
            }

            // 优先级3: 仪器专用模板
            if (template == null && sbDjid != null) {
                template = templateMapper.getTemplateBySbDjid(sbDjid);
                if (template != null) {
                    searchReason = "仪器专用模板匹配(sbDjid=" + sbDjid + ")";
                }
            }

            // 优先级4: 标本类型匹配
            if (template == null && bbzlCode != null) {
                template = templateMapper.getTemplateByBbzl(bbzlCode);
                if (template != null) {
                    searchReason = "标本类型匹配(bbzl=" + bbzlCode + ")";
                }
            }

            // 优先级5: 系统默认模板兜底
            if (template == null) {
                template = templateMapper.getDefaultTemplate();
                if (template != null) {
                    searchReason = "系统默认模板兜底";
                    log.warn("报告模板兜底匹配: 使用系统默认模板, brxxId={}", reportData.get("brxx_id"));
                }
            }
        }

        if (template == null) {
            Object bbzlCodeObj = reportData.get("bbzlCode");
            String bbzlCode = bbzlCodeObj == null ? null : String.valueOf(bbzlCodeObj);
            return "<div style='padding:40px;text-align:center;color:#e74c3c;font-size:16px;'>请先在检验报告模板设计器中创建对应标本类型【" + (bbzlCode != null ? bbzlCode : "未知") + "】的模板</div>";
        }

        String htmlContent = (String) template.get("htmlContent");
        String config = (String) template.get("config");
        String templateType = (String) template.get("templateType");
        String templateName = (String) template.get("templateName");

        if (htmlContent != null && !htmlContent.isEmpty()) {
            try {
                return renderFromHtmlContent(htmlContent, reportData);
            } catch (Exception e) {
                e.printStackTrace();
                return "<div style='padding:40px;text-align:center;color:#e74c3c;font-size:16px;'>模板渲染失败：" + templateName + " - " + e.getMessage() + "</div>";
            }
        }

        try {
            JsonNode templateConfig = objectMapper.readTree(config);
            String html = renderByType(templateType, templateConfig, reportData);
            return html;
        } catch (Exception e) {
            e.printStackTrace();
            return "<div style='padding:40px;text-align:center;color:#e74c3c;font-size:16px;'>模板渲染失败：" + templateName + " - " + e.getMessage() + "</div>";
        }
    }

    public String renderFromHtmlContentDirect(String htmlContent, Map<String, Object> reportData) {
        try {
            return renderFromHtmlContent(htmlContent, reportData);
        } catch (Exception e) {
            log.error("renderFromHtmlContentDirect失败", e);
            return "<div style='padding:40px;text-align:center;color:#e74c3c;font-size:16px;'>模板渲染失败：" + e.getMessage() + "</div>";
        }
    }

    public Integer resolveTemplateId(Integer templateId, Map<String, Object> reportData) {
        if (templateId != null) {
            return getTemplateId(templateMapper.getById(templateId));
        }

        Map<String, Object> data = reportData == null ? Collections.emptyMap() : reportData;
        Map<String, Object> template = null;
        Object reportTypeObj = data.get("reportType");
        Object bbzlCodeObj = data.get("bbzlCode");
        String bbzlCode = bbzlCodeObj == null ? null : String.valueOf(bbzlCodeObj);
        Integer sbDjid = parseInteger(data.get("sb_djid"));

        if (template == null && reportTypeObj != null) {
            template = templateMapper.getTemplateByCode("RT_" + reportTypeObj);
        }
        if (template == null && sbDjid != null && bbzlCode != null) {
            template = templateMapper.getTemplateBySbDjidAndBbzl(sbDjid, bbzlCode);
        }
        if (template == null && sbDjid != null) {
            template = templateMapper.getTemplateBySbDjid(sbDjid);
        }
        if (template == null && bbzlCode != null) {
            template = templateMapper.getTemplateByBbzl(bbzlCode);
        }
        if (template == null) {
            template = templateMapper.getDefaultTemplate();
        }
        return getTemplateId(template);
    }

    private Integer getTemplateId(Map<String, Object> template) {
        if (template == null || template.get("templateId") == null) {
            return null;
        }
        return parseInteger(template.get("templateId"));
    }

    private Integer parseInteger(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value != null) {
            try {
                return Integer.parseInt(value.toString());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private String renderFromHtmlContent(String htmlContent, Map<String, Object> reportData) throws Exception {
        Map<String, Object> parsed = objectMapper.readValue(htmlContent, Map.class);
        Object componentsObj = parsed.get("components");
        if (componentsObj == null) {
            return "<div style='padding:40px;text-align:center;color:#e74c3c;font-size:16px;'>模板格式错误：缺少components</div>";
        }

        List<Map<String, Object>> components = (List<Map<String, Object>>) componentsObj;
        if (components.isEmpty()) {
            return "<div style='padding:40px;text-align:center;color:#e74c3c;font-size:16px;'>模板为空</div>";
        }

        String pageSize = parsed.get("pageSize") != null ? parsed.get("pageSize").toString() : "A4";
        int canvasWidth = "A5_LANDSCAPE".equals(pageSize) ? 794 : ("A5".equals(pageSize) ? 559 : 793);
        int canvasHeight = "A5_LANDSCAPE".equals(pageSize) ? 559 : ("A5".equals(pageSize) ? 794 : 1123);

        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
        html.append("<meta name='page-size' content='").append(pageSize).append("'>");
        html.append("<style>@page{size:").append("A5_LANDSCAPE".equals(pageSize) ? "A5 landscape" : pageSize).append(";margin:0;}");
        html.append(getCompReportCss());
        html.append("</style></head><body>");

        List<Map<String, Object>> sortedComponents = new ArrayList<>(components);
        sortedComponents.sort((a, b) -> {
            int ta = a.get("top") != null ? ((Number) a.get("top")).intValue() : 0;
            int tb = b.get("top") != null ? ((Number) b.get("top")).intValue() : 0;
            return Integer.compare(ta, tb);
        });

        List<ReportResultPage> resultPages = splitResultsIntoPages(reportData, sortedComponents, canvasHeight);
        String previousPageLastCombo = "";
        for (ReportResultPage resultPage : resultPages) {
            Map<String, Object> pageData = new LinkedHashMap<>(reportData);
            pageData.put("results", resultPage.results());
            pageData.put("resultOffset", resultPage.start());
            pageData.put("doubleColumnLeftSize", resultPage.leftSize());
            pageData.put("doubleColumnInitialCombo", previousPageLastCombo);
            html.append("<div class='report-page' style='position:relative;width:").append(canvasWidth)
                .append("px;height:").append(canvasHeight).append("px;margin:0 auto;overflow:hidden;'>");

            for (Map<String, Object> comp : sortedComponents) {
                String type = (String) comp.get("type");
                if (type == null) continue;

                int top = comp.get("top") != null ? ((Number) comp.get("top")).intValue() : 0;
                int left = comp.get("left") != null ? ((Number) comp.get("left")).intValue() : 0;
                int width = comp.get("width") != null ? ((Number) comp.get("width")).intValue() : 793;
                int fontSize = comp.get("fontSize") != null ? ((Number) comp.get("fontSize")).intValue() : 12;
                String align = (String) comp.getOrDefault("align", "left");

                switch (type) {
                case "hospitalHeader":
                    String text = (String) comp.get("text");
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;font-size:").append(fontSize).append("px;text-align:").append(align).append(";font-weight:bold;'>").append(text != null ? text : "").append("</div>");
                    break;
                case "hospitalInfo":
                    String info = (String) comp.get("text");
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;font-size:").append(fontSize).append("px;text-align:").append(align).append(";color:#888;'>").append(info != null ? info : "").append("</div>");
                    break;
                case "divider":
                    String dividerOrientation = comp.get("orientation") == null
                        ? "horizontal"
                        : String.valueOf(comp.get("orientation"));
                    int dividerHeight = getIntValue(comp.get("height"), 80);
                    html.append("<div style='position:absolute;top:").append(top)
                        .append("px;left:").append(left)
                        .append("px;width:").append(width)
                        .append("px;height:").append(dividerHeight).append("px;'>");
                    if ("vertical".equalsIgnoreCase(dividerOrientation)) {
                        html.append("<div style='height:100%;display:flex;justify-content:center;'>")
                            .append("<div style='height:100%;border-left:1px solid #333;'></div></div>");
                    } else {
                        html.append("<hr style='border:none;border-top:1px solid #333;margin:0;'/>");
                    }
                    html.append("</div>");
                    break;
                case "field":
                    String label = (String) comp.get("label");
                    String field = (String) comp.get("field");
                    String normalizedField = field == null ? "" : field.trim();
                    if ((normalizedField.isEmpty() || ".".equals(normalizedField)) && label != null) {
                        String normalizedLabel = label.replace('\u3000', ' ').trim();
                        switch (normalizedLabel) {
                            case "申请医生":
                            case "送检医生":
                            case "开单医生":
                                field = "requestDoctor";
                                break;
                            case "检验者":
                            case "检验医生":
                                field = "inspector";
                                break;
                            case "初审者":
                            case "初审人":
                            case "初审医生":
                                field = "firstReviewer";
                                break;
                            case "复核者":
                            case "复审者":
                            case "复审人":
                            case "审核医生":
                            case "复核医生":
                                field = "finalReviewer";
                                break;
                            default:
                                break;
                        }
                    }
                    Boolean showLabel = (Boolean) comp.getOrDefault("showLabel", true);
                    String value = getFieldValue(pageData, field);
                    if ("firstReviewer".equals(field)
                            || "firstReviewerName".equals(field)
                            || "finalReviewer".equals(field)
                            || "finalReviewerName".equals(field)
                            || "reviewer".equals(field)) {
                        value = "";
                    }
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;font-size:").append(fontSize).append("px;white-space:nowrap;overflow:hidden;'>");
                    if (showLabel != null && showLabel && label != null) {
                        html.append("<span style='color:#333;'>").append(label).append("：</span>");
                    }
                    html.append("<span style='font-weight:500;'>").append(value).append("</span></div>");
                    break;
                case "resultTable":
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;'>"); 
                    html.append(renderResultTableFromComponents(pageData, comp));
                    html.append("</div>");
                    break;
                case "doubleColumnResultTable":
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;'>"); 
                    html.append(renderDoubleColumnResultTableGroupedFromComponents(pageData, comp));
                    html.append("</div>");
                    break;
                case "image": {
                    String imageField = (String) comp.get("field");
                    String imageSource = imageField != null && pageData.get(imageField) != null
                        ? pageData.get(imageField).toString()
                        : (String) comp.get("src");
                    if (imageSource != null && !imageSource.isEmpty()) {
                        int imageWidth = comp.get("width") != null ? ((Number) comp.get("width")).intValue() : 120;
                        String imageHeight = comp.get("height") != null ? comp.get("height").toString() + "px" : "auto";
                        String imageFit = comp.get("imageFit") == null
                            ? "contain"
                            : String.valueOf(comp.get("imageFit"));
                        boolean signatureBold = Boolean.TRUE.equals(comp.get("signatureBold"))
                            || "true".equalsIgnoreCase(String.valueOf(comp.get("signatureBold")));
                        if (signatureBold) {
                            imageSource = boldenSignatureImage(imageSource);
                        }
                        html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left)
                            .append("px;width:").append(width).append("px;text-align:").append(align).append("'>")
                            .append("<img src='").append(imageSource.replace("'", "&#39;")).append("' style='width:")
                            .append(imageWidth).append("px;height:").append(imageHeight).append(";object-fit:")
                            .append(imageFit).append(";background:transparent;'/></div>");
                    }
                    break;
                }
                case "signLinePair":
                    String leftLabel = (String) comp.get("leftLabel");
                    String rightLabel = (String) comp.get("rightLabel");
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;display:flex;justify-content:space-between;'>");
                    html.append("<div style='text-align:center;'><div style='width:120px;border-bottom:1px solid #333;margin-bottom:2px;'></div><span style='font-size:10px;color:#666;'>").append(leftLabel != null ? leftLabel : "").append("</span></div>");
                    html.append("<div style='text-align:center;'><div style='width:120px;border-bottom:1px solid #333;margin-bottom:2px;'></div><span style='font-size:10px;color:#666;'>").append(rightLabel != null ? rightLabel : "").append("</span></div>");
                    html.append("</div>");
                    break;
                case "footerNote":
                    String note = (String) comp.get("text");
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;font-size:11px;color:#333;'>").append(note != null ? note : "").append("</div>");
                    break;
                case "footerInfo":
                    String footerInfo = (String) comp.get("text");
                    html.append("<div style='position:absolute;top:").append(top).append("px;left:").append(left).append("px;width:").append(width).append("px;font-size:10px;color:#666;text-align:center;'>").append(footerInfo != null ? footerInfo : "").append("</div>");
                    break;
                }
            }
            html.append("</div>");
            previousPageLastCombo = getLastComboName(resultPage.results(), previousPageLastCombo);
        }

        html.append("</body></html>");
        return html.toString();
    }

    private static class ReportResultPage {
        private final int start;
        private final int leftSize;
        private final List<Map<String, Object>> results;

        private ReportResultPage(int start, int leftSize, List<Map<String, Object>> results) {
            this.start = start;
            this.leftSize = leftSize;
            this.results = results;
        }

        private int start() {
            return start;
        }

        private int leftSize() {
            return leftSize;
        }

        private List<Map<String, Object>> results() {
            return results;
        }
    }

    private List<ReportResultPage> splitResultsIntoPages(
            Map<String, Object> reportData,
            List<Map<String, Object>> components,
            int canvasHeight) {
        List<Map<String, Object>> results = getResultsWithForwardFilledComboNames(reportData);
        if (results.isEmpty()) {
            return List.of(new ReportResultPage(0, 0, new ArrayList<>()));
        }

        Map<String, Object> resultTable = null;
        for (Map<String, Object> comp : components) {
            String type = getText(comp.get("type"));
            if ("resultTable".equals(type) || "doubleColumnResultTable".equals(type)) {
                resultTable = comp;
                break;
            }
        }
        if (resultTable == null) {
            return List.of(new ReportResultPage(0, results.size(), new ArrayList<>(results)));
        }

        String type = getText(resultTable.get("type"));
        boolean doubleColumn = "doubleColumnResultTable".equals(type);
        List<Map<String, Object>> columns = getComponentColumns(resultTable);
        int tableHeight = resolveResultTableHeight(resultTable, components, canvasHeight);

        List<ReportResultPage> pages = new ArrayList<>();
        int cursor = 0;
        while (cursor < results.size()) {
            int leftEnd = takeRowsWithinHeight(results, cursor, resultTable, columns, tableHeight, doubleColumn);
            int rightEnd = leftEnd;
            if (doubleColumn) {
                rightEnd = takeRowsWithinHeight(results, leftEnd, resultTable, columns, tableHeight, true);
            }
            pages.add(new ReportResultPage(
                cursor,
                leftEnd - cursor,
                new ArrayList<>(results.subList(cursor, rightEnd))));
            cursor = rightEnd;
        }
        return pages;
    }

    private int resolveResultTableHeight(
            Map<String, Object> resultTable,
            List<Map<String, Object>> components,
            int canvasHeight) {
        int top = Math.max(0, getIntValue(resultTable.get("top"), 0));
        int configuredHeight = getIntValue(resultTable.get("height"), 0);
        int maxHeight = Math.max(40, canvasHeight - top);
        if (configuredHeight > 0) {
            return Math.min(configuredHeight, maxHeight);
        }

        int nextTop = canvasHeight;
        for (Map<String, Object> comp : components) {
            if (comp == resultTable) {
                continue;
            }
            int candidateTop = getIntValue(comp.get("top"), 0);
            if (candidateTop > top + 1) {
                nextTop = Math.min(nextTop, candidateTop - 4);
            }
        }
        return Math.max(80, nextTop - top);
    }

    private int takeRowsWithinHeight(
            List<Map<String, Object>> results,
            int start,
            Map<String, Object> comp,
            List<Map<String, Object>> columns,
            int tableHeight,
            boolean doubleColumn) {
        if (start >= results.size()) {
            return start;
        }

        double fontSize = Math.max(6, getIntValue(comp.get("fontSize"), doubleColumn ? 8 : 10));
        double lineHeight = fontSize * RESULT_TABLE_LINE_HEIGHT_RATIO;
        double headerHeight = lineHeight + RESULT_TABLE_CELL_VERTICAL_PADDING + RESULT_TABLE_HEADER_BORDER;
        double availableHeight = Math.max(1, tableHeight - headerHeight);
        double usedHeight = 0;
        int count = 0;
        String lastCombo = "";

        while (start + count < results.size()) {
            Map<String, Object> row = results.get(start + count);
            String comboName = getText(row.get("comboName"));
            double rowHeight = estimateResultRowHeight(
                comp, row, columns, start + count + 1, doubleColumn);
            boolean startsNewCombo = !comboName.isEmpty()
                && (!comboName.equals(lastCombo) || count == 0);
            if (startsNewCombo) {
                rowHeight += estimateComboHeaderHeight(comp, comboName, columns, doubleColumn);
            }
            if (count > 0 && usedHeight + rowHeight > availableHeight) {
                break;
            }
            usedHeight += rowHeight;
            count++;
            if (!comboName.isEmpty()) {
                lastCombo = comboName;
            }
        }
        return start + Math.max(1, count);
    }

    private double estimateComboHeaderHeight(
            Map<String, Object> comp,
            String comboName,
            List<Map<String, Object>> columns,
            boolean doubleColumn) {
        if (comboName == null || comboName.isEmpty()) {
            return 0;
        }
        double fontSize = Math.max(6, getIntValue(comp.get("fontSize"), doubleColumn ? 8 : 10));
        double lineHeight = fontSize * RESULT_TABLE_LINE_HEIGHT_RATIO;
        int columnWidth = columns.stream()
            .mapToInt(column -> Math.max(1, getIntValue(column.get("width"), 100)))
            .sum();
        int componentWidth = Math.max(1, getIntValue(comp.get("width"), columnWidth * (doubleColumn ? 2 : 1)));
        double headerWidth = doubleColumn
            ? Math.max(1, (componentWidth - 8) / 2.0)
            : componentWidth;
        double unitsPerLine = Math.max(1, (headerWidth - 8) / fontSize);
        int lineCount = estimateWrappedLineCount(comboName, unitsPerLine);
        return lineCount * lineHeight + RESULT_TABLE_CELL_VERTICAL_PADDING;
    }

    private double estimateResultRowHeight(
            Map<String, Object> comp,
            Map<String, Object> row,
            List<Map<String, Object>> columns,
            int displayIndex,
            boolean doubleColumn) {
        double fontSize = Math.max(6, getIntValue(comp.get("fontSize"), doubleColumn ? 8 : 10));
        double lineHeight = fontSize * RESULT_TABLE_LINE_HEIGHT_RATIO;
        int lineCount = 1;

        for (Map<String, Object> column : columns) {
            boolean wrap = Boolean.TRUE.equals(column.get("wrap"))
                || "true".equalsIgnoreCase(String.valueOf(column.get("wrap")));
            if (!wrap) {
                continue;
            }
            String text = getTableResultValue(row, column, displayIndex);
            double columnWidth = Math.max(1, getIntValue(column.get("width"), 100) - 12);
            double unitsPerLine = Math.max(1, columnWidth / fontSize);
            lineCount = Math.max(lineCount, estimateWrappedLineCount(text, unitsPerLine));
        }
        return lineCount * lineHeight + RESULT_TABLE_CELL_VERTICAL_PADDING;
    }

    private double estimateTextUnits(String value) {
        if (value == null || value.isEmpty()) {
            return 0;
        }
        double units = 0;
        for (int index = 0; index < value.length(); index++) {
            units += value.charAt(index) > 127 ? 1 : 0.55;
        }
        return units;
    }

    private int estimateWrappedLineCount(String value, double unitsPerLine) {
        if (value == null || value.isEmpty()) {
            return 1;
        }
        int lineCount = 0;
        for (String line : value.split("\\r?\\n", -1)) {
            lineCount += Math.max(1, (int) Math.ceil(estimateTextUnits(line) / unitsPerLine));
        }
        return Math.max(1, lineCount);
    }

    private String renderDoubleColumnResultTableGroupedFromComponents(
            Map<String, Object> reportData,
            Map<String, Object> comp) {
        StringBuilder html = new StringBuilder();
        List<Map<String, Object>> results = getResults(reportData);

        List<Map<String, Object>> columns = getComponentColumns(comp);
        int halfWidth = columns.stream()
            .mapToInt(column -> Math.max(1, getIntValue(column.get("width"), 100)))
            .sum();
        int displayWidth = Math.max(getIntValue(comp.get("width"), halfWidth * 2), halfWidth * 2);

        int leftSize = Math.min(
            results.size(),
            Math.max(0, getIntValue(reportData.get("doubleColumnLeftSize"), results.size())));
        List<Map<String, Object>> leftRows = new ArrayList<>(results.subList(0, leftSize));
        List<Map<String, Object>> rightRows = new ArrayList<>(results.subList(leftSize, results.size()));
        int resultOffset = getIntValue(reportData.get("resultOffset"), 0);
        String previousComboName = getText(reportData.get("doubleColumnInitialCombo"));

        html.append("<div style='width:100%;overflow-x:auto;'><div style='width:")
            .append(displayWidth)
            .append("px;min-width:")
            .append(halfWidth * 2)
            .append("px;display:flex;gap:8px;align-items:flex-start;'>");
        int displayRowCount = Math.max(1, Math.max(leftRows.size(), rightRows.size()));
        appendGroupedDoubleColumnTable(html, comp, leftRows, columns, resultOffset, displayRowCount, previousComboName);
        String leftLastCombo = getLastComboName(leftRows, previousComboName);
        appendGroupedDoubleColumnTable(html, comp, rightRows, columns, resultOffset + leftRows.size(), displayRowCount, leftLastCombo);
        html.append("</div></div>");
        return html.toString();
    }

    private void appendGroupedDoubleColumnTable(
            StringBuilder html,
            Map<String, Object> comp,
            List<Map<String, Object>> results,
            List<Map<String, Object>> columns,
            int offset,
            int rowCount,
            String previousComboName) {
        html.append("<div style='flex:1;min-width:0;'><table class='result-table double-result-table' ")
            .append("style='width:100%;border-collapse:collapse;table-layout:fixed;")
            .append(getResultTableFontStyle(comp, 8, "normal"))
            .append("'>")
            .append("<thead><tr>");
        for (Map<String, Object> column : columns) {
            html.append("<th style='border:none;border-bottom:1px solid #333;padding:2px 3px;")
                .append(getTableCellStyle(column))
                .append("'>")
                .append(getText(column.get("label")))
                .append("</th>");
        }
        html.append("</tr></thead><tbody>");

        String lastCombo = getText(previousComboName);
        for (int index = 0; index < rowCount; index++) {
            Map<String, Object> item = index < results.size() ? results.get(index) : Collections.emptyMap();
            String comboName = getText(item.get("comboName"));
            if (!comboName.isEmpty() && !comboName.equals(lastCombo)) {
                html.append("<tr><td colspan='").append(columns.size())
                    .append("' style='background:#f5f7fa;color:#303133;padding:2px 3px 2px 0;text-align:left;'>")
                    .append(comboName).append("</td></tr>");
                lastCombo = comboName;
            }

            html.append("<tr>");
            for (Map<String, Object> column : columns) {
                String value = index < results.size()
                    ? getTableResultValue(item, column, offset + index + 1)
                    : "";
                html.append("<td style='border:none;padding:2px 3px;")
                    .append(getTableCellStyle(column))
                    .append("'>")
                    .append(value)
                    .append("</td>");
            }
            html.append("</tr>");
        }
        html.append("</tbody></table></div>");
    }

    private String getLastComboName(List<Map<String, Object>> rows, String fallback) {
        for (int index = rows.size() - 1; index >= 0; index--) {
            String comboName = getText(rows.get(index).get("comboName"));
            if (!comboName.isEmpty()) {
                return comboName;
            }
        }
        return fallback;
    }

    private String renderDoubleColumnResultTableFromComponents(Map<String, Object> reportData, Map<String, Object> comp) {
        StringBuilder html = new StringBuilder();
        List<Map<String, Object>> results = getResults(reportData);
        int rowCount = (int) Math.ceil(results.size() / 2.0);
        if (rowCount < 1) {
            rowCount = Math.max(1, (int) Math.ceil(((Number) comp.getOrDefault("rows", 18)).doubleValue() / 2.0));
        }
        html.append("<table class='result-table double-result-table' style='width:100%;border-collapse:collapse;table-layout:fixed;'>");
        html.append("<thead><tr>");
        boolean showEnglish = Boolean.TRUE.equals(comp.get("showEnglish"))
            || "true".equalsIgnoreCase(String.valueOf(comp.get("showEnglish")));
        for (int column = 0; column < 2; column++) {
            if (showEnglish) {
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:1px 2px;font-size:6.5px;text-align:left;'>项目</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:1px 2px;font-size:6.5px;text-align:left;'>英文</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:1px 2px;font-size:6.5px;'>结果</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:1px 2px;font-size:6.5px;'>生物参考区间</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:1px 2px;font-size:6.5px;'>单位</th>");
            } else {
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:2px 3px;font-size:7px;text-align:left;'>项目名称</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:2px 3px;font-size:7px;'>结果</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:2px 3px;font-size:7px;'>参考区间</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:2px 3px;font-size:7px;'>单位</th>");
                html.append("<th style='border:none;border-bottom:1px solid #333;padding:2px 3px;font-size:7px;'>标志</th>");
            }
        }
        html.append("</tr></thead><tbody>");
        for (int row = 0; row < rowCount; row++) {
            html.append("<tr>");
            appendDoubleColumnResultCells(html, results, row, showEnglish);
            appendDoubleColumnResultCells(html, results, row + rowCount, showEnglish);
            html.append("</tr>");
        }
        html.append("</tbody></table>");
        return html.toString();
    }

    private void appendDoubleColumnResultCells(StringBuilder html, List<Map<String, Object>> results, int index, boolean showEnglish) {
        Map<String, Object> item = index < results.size() ? results.get(index) : Collections.emptyMap();
        String name = getItemValue(item, "xmzwmc");
        String result = getItemValue(item, "jyjg");
        String unit = getItemValue(item, "jldw");
        String ref = getItemValue(item, "ckz");
        String[] flagInfo = getResultFlagWithDir(item, result, ref);
        String flagDir = flagInfo[0], flagSym = flagInfo[1];
        String color = "H".equals(flagDir) ? "color:#d32f2f;" : ("L".equals(flagDir) ? "color:#1976d2;" : "");
        String displayResult = showEnglish && !flagSym.isEmpty() ? result + " " + flagSym : result;
        String cellPad = showEnglish ? "1px 2px" : "2px 3px";
        String cellSize = showEnglish ? "6.5px" : "7px";
        html.append("<td style='border:none;padding:").append(cellPad).append(";font-size:").append(cellSize).append(";text-align:left;'>").append(name).append("</td>");
        if (showEnglish) {
            String code = getItemValue(item, "xmywmc");
            html.append("<td style='border:none;padding:1px 2px;font-size:6.5px;text-align:left;'>").append(code).append("</td>");
        }
        html.append("<td style='border:none;padding:").append(cellPad).append(";font-size:").append(cellSize).append(";text-align:center;font-weight:bold;").append(color).append("'>").append(displayResult).append("</td>");
        html.append("<td style='border:none;padding:").append(cellPad).append(";font-size:").append(cellSize).append(";text-align:center;'>").append(ref).append("</td>");
        html.append("<td style='border:none;padding:").append(cellPad).append(";font-size:").append(cellSize).append(";text-align:center;'>").append(unit).append("</td>");
        if (!showEnglish) {
            html.append("<td style='border:none;padding:2px 3px;font-size:7px;text-align:center;font-weight:bold;").append(color).append("'>").append(flagSym).append("</td>");
        }
    }

    private String boldenSignatureImage(String imageSource) {
        if (imageSource == null || !imageSource.startsWith("data:image/")) {
            return imageSource;
        }
        try {
            int commaIndex = imageSource.indexOf(',');
            if (commaIndex < 0 || commaIndex >= imageSource.length() - 1) {
                return imageSource;
            }
            byte[] imageBytes = Base64.getDecoder().decode(imageSource.substring(commaIndex + 1));
            BufferedImage sourceImage = ImageIO.read(new ByteArrayInputStream(imageBytes));
            if (sourceImage == null) {
                return imageSource;
            }

            int width = sourceImage.getWidth();
            int height = sourceImage.getHeight();
            BufferedImage boldImage = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int argb = sourceImage.getRGB(x, y);
                    boldImage.setRGB(x, y, argb);
                    int alpha = (argb >>> 24) & 0xFF;
                    if (alpha <= 16) {
                        continue;
                    }
                    int red = (argb >> 16) & 0xFF;
                    int green = (argb >> 8) & 0xFF;
                    int blue = argb & 0xFF;
                    if (red + green + blue >= 660) {
                        continue;
                    }
                    for (int dy = -1; dy <= 1; dy++) {
                        for (int dx = -1; dx <= 1; dx++) {
                            if (dx == 0 && dy == 0) {
                                continue;
                            }
                            int nx = x + dx;
                            int ny = y + dy;
                            if (nx >= 0 && nx < width && ny >= 0 && ny < height) {
                                boldImage.setRGB(nx, ny, argb);
                            }
                        }
                    }
                }
            }

            ByteArrayOutputStream output = new ByteArrayOutputStream();
            ImageIO.write(boldImage, "png", output);
            return "data:image/png;base64," + Base64.getEncoder().encodeToString(output.toByteArray());
        } catch (Exception e) {
            log.warn("签字图片加粗失败: {}", e.getMessage());
            return imageSource;
        }
    }

     private String renderResultTableFromComponents(Map<String, Object> reportData, Map<String, Object> comp) {
         StringBuilder html = new StringBuilder();
         List<Map<String, Object>> columns = getComponentColumns(comp);
         int minWidth = columns.stream()
             .mapToInt(column -> getIntValue(column.get("width"), 100))
             .sum();
         html.append("<div style='width:100%;overflow-x:auto;'><table style='border-collapse:collapse;")
             .append(getResultTableFontStyle(comp, 12, "normal"))
             .append("min-width:")
             .append(Math.max(minWidth, 1)).append("px;table-layout:fixed;'>");
         html.append("<thead><tr style='background:#f0f0f0;'>");
         for (Map<String, Object> column : columns) {
             html.append("<th style='border:none;border-bottom:1px solid #333;padding:4px 6px;")
                 .append(getTableCellStyle(column))
                 .append("'>")
                 .append(getText(column.get("label")))
                 .append("</th>");
         }
         html.append("</tr></thead><tbody>");

         List<Map<String, Object>> results = getResults(reportData);
         String lastCategory = "";
         String lastCombo = "";
         int displayIndex = getIntValue(reportData.get("resultOffset"), 0);
         for (Map<String, Object> item : results) {
             displayIndex++;
             String category = "";
             String comboName = getText(item.get("comboName"));
             if (!category.isEmpty() && !category.equals(lastCategory)) {
                 html.append("<tr><td colspan='").append(columns.size())
                     .append("' style='background:#e8f0fe;color:#1f4e79;font-weight:bold;padding:4px 6px;'>【")
                     .append(category).append("】</td></tr>");
                 lastCategory = category;
                 lastCombo = "";
             }
             if (!comboName.isEmpty() && !comboName.equals(lastCombo)) {
                 html.append("<tr><td colspan='").append(columns.size())
                     .append("' style='background:#f5f7fa;color:#303133;padding:4px 6px 4px 0;text-align:left;'>")
                     .append(comboName).append("</td></tr>");
                 lastCombo = comboName;
             }

             html.append("<tr>");
             for (Map<String, Object> column : columns) {
                 String value = getTableResultValue(item, column, displayIndex);
                 html.append("<td style='border:none;padding:3px 6px;")
                     .append(getTableCellStyle(column))
                     .append("'>").append(value).append("</td>");
             }
             html.append("</tr>");
         }
         html.append("</tbody></table></div>");
         return html.toString();
     }

    private String getFieldValue(Map<String, Object> data, String field) {
        if (field == null || field.isEmpty()) return "";
        String value = null;
        switch (field) {
            case "patientName": value = getPatientValue(data, "brxm"); break;
            case "patientNo": value = getPatientValue(data, "brbh"); break;
            case "gender": value = getPatientValue(data, "brxb"); break;
            case "age": value = getPatientValue(data, "brnl"); break;
            case "patientType": value = firstNonEmpty(data.get("patientType"), getPatientValue(data, "brlb")); break;
            case "department": value = getPatientValue(data, "ksdm"); break;
            case "bedNo": value = getPatientValue(data, "brch"); break;
            case "sampleBarcode": value = getPatientValue(data, "brxx_tmh"); break;
            case "specimen": value = getPatientValue(data, "bbzl"); break;
            case "collectTime": value = getPatientValue(data, "jyrq"); break;
            case "inspector": value = firstNonEmpty(data.get("inspector"), getPatientValue(data, "jyys")); break;
            case "reviewer": value = firstNonEmpty(data.get("reviewer"), getPatientValue(data, "shys")); break;
            case "firstReviewer": value = firstNonEmpty(data.get("firstReviewerName"), data.get("firstReviewer"), data.get("inspector")); break;
            case "finalReviewer": value = firstNonEmpty(data.get("finalReviewerName"), data.get("finalReviewer"), data.get("reviewer")); break;
            case "firstReviewTime": value = firstNonEmpty(data.get("firstReviewTime"), data.get("first_review_time")); break;
            case "finalReviewTime": value = firstNonEmpty(data.get("finalReviewTime"), data.get("final_review_time")); break;
            case "testNo": value = getPatientValue(data, "syh"); break;
            case "medicalRecordNo": value = getPatientValue(data, "brbh"); break;
            case "ward": value = getPatientValue(data, "brch"); break;
            case "diagnosis": value = getPatientValue(data, "lczd"); break;
            case "remarks": value = getPatientValue(data, "remarks"); break;
            case "testItems": value = getPatientValue(data, "bgbt"); break;
            case "reportNo": value = getPatientValue(data, "bgbh"); break;
            case "applicationNo": value = getPatientValue(data, "bgbh"); break;
            case "orderItemNo": value = getPatientValue(data, "bgbh"); break;
            case "comboCode": value = getPatientValue(data, "zhid"); break;
            case "comboName": value = getPatientValue(data, "bgmc"); break;
            case "barcode": value = getPatientValue(data, "brxx_tmh"); break;
            case "sampleNo": value = getPatientValue(data, "syh"); break;
            case "projectName": value = getPatientValue(data, "bgmc"); break;
            case "instrumentName": value = getPatientValue(data, "sbmc"); break;
            case "requestDoctor": value = firstNonEmpty(
                data.get("requestDoctor"),
                getPatientValue(data, "sjys")
            ); break;
            case "sampleTime": value = getPatientValue(data, "jyrq"); break;
            case "receiveTime": value = getPatientValue(data, "jyrq"); break;
            case "reportTime": value = firstNonEmpty(getPatientValue(data, "shrq"), data.get("finalReviewTime")); break;
            case "reportDate": value = getPatientValue(data, "shrq"); break;
            case "result": value = getPatientValue(data, "result"); break;
            default: break;
        }
        if ((value == null || value.isEmpty()) && data.containsKey(field)) {
            Object v = data.get(field);
            value = v != null ? v.toString() : "";
        }
        return value != null ? value : "";
    }

    private String renderByType(String type, JsonNode config, Map<String, Object> data) {
        switch (type) {
            case "single_col":
                return renderSingleColReport(config, data);
            case "double_col":
                return renderDoubleColReport(config, data);
            case "chart":
                return renderChartReport(config, data);
            default:
                return renderSingleColReport(config, data);
        }
    }

    private String renderSingleColReport(JsonNode config, Map<String, Object> data) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><style>");
        html.append(getReportCss());
        html.append("</style></head><body>");

        html.append("<div class='report-container'>");
        html.append("<div class='report-header'>");
        html.append("<div class='hospital-name'>").append(getConfigValue(config, "hospitalName", "医院名称")).append("</div>");
        String title1 = data.get("bgbt") != null ? data.get("bgbt").toString() : getConfigValue(config, "reportTitle", "检验报告单");
        html.append("<div class='report-title'>").append(title1.isEmpty() ? getConfigValue(config, "reportTitle", "检验报告单") : title1).append("</div>");
        html.append("</div>");

        html.append("<table class='patient-info'>");
        html.append("<tr><td class='label'>姓名:</td><td>").append(getPatientValue(data, "brxm")).append("</td>");
        html.append("<td class='label'>性别:</td><td>").append(getPatientValue(data, "brxb")).append("</td>");
        html.append("<td class='label'>年龄:</td><td>").append(getPatientValue(data, "brnl")).append("</td>");
        html.append("<td class='label'>科室:</td><td>").append(getPatientValue(data, "ksdm")).append("</td></tr>");
        html.append("<tr><td class='label'>样本号:</td><td>").append(getPatientValue(data, "syh")).append("</td>");
        html.append("<td class='label'>标本:</td><td>").append(getPatientValue(data, "bbzl")).append("</td>");
        html.append("<td class='label'>床号:</td><td>").append(getPatientValue(data, "brch")).append("</td>");
        html.append("<td class='label'>送检医生:</td><td>").append(firstNonEmpty(data.get("requestDoctor"), getPatientValue(data, "sjys"))).append("</td></tr>");
        html.append("<tr><td class='label'>检验日期:</td><td>").append(getPatientValue(data, "jyrq")).append("</td>");
        html.append("<td class='label'>审核日期:</td><td>").append(getPatientValue(data, "shrq")).append("</td>");
        html.append("<td class='label'>审核医生:</td><td>").append(firstNonEmpty(data.get("reviewer"), getPatientValue(data, "shys"))).append("</td>");
        html.append("<td></td><td></td></tr>");
        html.append("</table>");

        html.append("<table class='result-table'>");
        html.append("<thead><tr>");
        html.append("<th>项目名称</th><th>结果</th><th>参考值</th><th>单位</th><th>标志</th>");
        html.append("</tr></thead><tbody>");

         List<Map<String, Object>> results = getResults(data);
         String lastCategory = "";
         String lastCombo = "";
         int displayIndex = 0;
         for (Map<String, Object> item : results) {
             displayIndex++;
             String result = getItemValue(item, "jyjg");
             String ref = getItemValue(item, "ckz");
             String[] flagInfo = getResultFlagWithDir(item, result, ref);
             String flagDir = flagInfo[0], flagSym = flagInfo[1];
             String category = "";
             String comboName = getItemValue(item, "comboName");
             if (!category.isEmpty() && !category.equals(lastCategory)) {
                 html.append("<tr><td colspan='5' style='background:#e8f0fe;color:#1f4e79;font-weight:bold;'>")
                     .append('\u3010').append(category).append('\u3011')
                     .append("</td></tr>");
                 lastCategory = category;
                 lastCombo = "";
             }
             if (!comboName.isEmpty() && !comboName.equals(lastCombo)) {
                 html.append("<tr><td colspan='5' style='background:#f5f7fa;color:#303133;font-weight:bold;padding-left:0;text-align:left;'>")
                     .append(comboName)
                     .append("</td></tr>");
                 lastCombo = comboName;
             }

             html.append("<tr>");
             String itemName = getItemValue(item, "xmzwmc");
             html.append("<td>")
                 .append(itemName.isEmpty() ? "" : displayIndex + ". " + itemName)
                 .append("</td>");
             html.append("<td class='result-value").append(flagDir.isEmpty() ? "" : " flag-" + flagDir.toLowerCase()).append("'>").append(result).append("</td>");
             html.append("<td>").append(ref).append("</td>");
             html.append("<td>").append(getItemValue(item, "jldw")).append("</td>");
             html.append("<td class='flag'>").append(flagSym).append("</td>");
             html.append("</tr>");
         }

         html.append("</tbody></table>");

         html.append("<div class='report-footer'>");
         html.append("<div class='footer-info'>");
         String footer1 = data.get("bgyj") != null ? data.get("bgyj").toString() : "";
        if (!footer1.isEmpty()) {
            html.append("<span>").append(footer1).append("</span>");
        }
        html.append("<span>打印时间: ").append(new Date()).append("</span>");
        html.append("</div>");
        html.append("</div>");

        html.append("</div></body></html>");

        return html.toString();
    }

    private String renderDoubleColReport(JsonNode config, Map<String, Object> data) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'><style>");
        html.append(getReportCss());
        html.append("</style></head><body>");

        html.append("<div class='report-container'>");
        html.append("<div class='report-header'>");
        html.append("<div class='hospital-name'>").append(getConfigValue(config, "hospitalName", "医院名称")).append("</div>");
        String title2 = data.get("bgbt") != null ? data.get("bgbt").toString() : getConfigValue(config, "reportTitle", "检验报告单");
        html.append("<div class='report-title'>").append(title2.isEmpty() ? getConfigValue(config, "reportTitle", "检验报告单") : title2).append("</div>");
        html.append("</div>");

        html.append("<table class='patient-info'>");
        html.append("<tr><td class='label'>姓名:</td><td>").append(getPatientValue(data, "brxm")).append("</td>");
        html.append("<td class='label'>性别:</td><td>").append(getPatientValue(data, "brxb")).append("</td>");
        html.append("<td class='label'>年龄:</td><td>").append(getPatientValue(data, "brnl")).append("</td>");
        html.append("<td class='label'>科室:</td><td>").append(getPatientValue(data, "ksdm")).append("</td></tr>");
        html.append("<tr><td class='label'>样本号:</td><td>").append(getPatientValue(data, "syh")).append("</td>");
        html.append("<td class='label'>标本:</td><td>").append(getPatientValue(data, "bbzl")).append("</td>");
        html.append("<td class='label'>床号:</td><td>").append(getPatientValue(data, "brch")).append("</td>");
        html.append("<td class='label'>送检医生:</td><td>").append(firstNonEmpty(data.get("requestDoctor"), getPatientValue(data, "sjys"))).append("</td></tr>");
        html.append("</table>");

        html.append("<table class='result-table'>");
        html.append("<thead><tr>");
        html.append("<th>项目名称</th><th>结果</th><th>参考值</th><th>单位</th><th>标志</th>");
        html.append("</tr></thead><tbody>");

         List<Map<String, Object>> results = getResults(data);
         String lastCategory = "";
         String lastCombo = "";
         int displayIndex = 0;
         for (Map<String, Object> item : results) {
             displayIndex++;
             String result = getItemValue(item, "jyjg");
             String ref = getItemValue(item, "ckz");
             String[] flagInfo = getResultFlagWithDir(item, result, ref);
             String flagDir = flagInfo[0], flagSym = flagInfo[1];
             String category = "";
             String comboName = getItemValue(item, "comboName");
             if (!category.isEmpty() && !category.equals(lastCategory)) {
                 html.append("<tr><td colspan='5' style='background:#e8f0fe;color:#1f4e79;font-weight:bold;'>")
                     .append('\u3010').append(category).append('\u3011')
                     .append("</td></tr>");
                 lastCategory = category;
                 lastCombo = "";
             }
             if (!comboName.isEmpty() && !comboName.equals(lastCombo)) {
                 html.append("<tr><td colspan='5' style='background:#f5f7fa;color:#303133;font-weight:bold;padding-left:0;text-align:left;'>")
                     .append(comboName)
                     .append("</td></tr>");
                 lastCombo = comboName;
             }

             html.append("<tr>");
             String itemName = getItemValue(item, "xmzwmc");
             html.append("<td>")
                 .append(itemName.isEmpty() ? "" : displayIndex + ". " + itemName)
                 .append("</td>");
             html.append("<td class='result-value").append(flagDir.isEmpty() ? "" : " flag-" + flagDir.toLowerCase()).append("'>").append(result).append("</td>");
             html.append("<td>").append(ref).append("</td>");
             html.append("<td>").append(getItemValue(item, "jldw")).append("</td>");
             html.append("<td class='flag'>").append(flagSym).append("</td>");
             html.append("</tr>");
         }

         html.append("</tbody></table>");

         html.append("<div class='report-footer'>");
        html.append("<div class='footer-info'>");
        String footer2 = data.get("bgyj") != null ? data.get("bgyj").toString() : "";
        if (!footer2.isEmpty()) {
            html.append("<span>").append(footer2).append("</span>");
        }
        html.append("<span>打印时间: ").append(new Date()).append("</span>");
        html.append("</div>");
        html.append("</div>");

        html.append("</div></body></html>");

        return html.toString();
    }

    private String renderChartReport(JsonNode config, Map<String, Object> data) {
        StringBuilder html = new StringBuilder();
        html.append("<!DOCTYPE html><html><head><meta charset='UTF-8'>");
        html.append("<style>");
        html.append(getReportCss());
        html.append(".chart-container { display: flex; justify-content: space-around; margin: 20px 0; }");
        html.append(".chart-box { text-align: center; }");
        html.append(".chart-box canvas { max-width: 200px; }");
        html.append("</style>");
        html.append("</head><body>");

        html.append("<div class='report-container'>");
        html.append(renderSingleColReport(config, data));

        html.append("<div class='chart-container'>");
        html.append("<div class='chart-box'><canvas id='wbcChart'></canvas><div>WBC直方图</div></div>");
        html.append("<div class='chart-box'><canvas id='rbcChart'></canvas><div>RBC直方图</div></div>");
        html.append("<div class='chart-box'><canvas id='pltChart'></canvas><div>PLT直方图</div></div>");
        html.append("</div>");

        html.append("</div></body></html>");

        return html.toString();
    }

    private String renderDefaultReport(Map<String, Object> data) {
        return renderSingleColReport(null, data);
    }

    private String getCompReportCss() {
        return """
            * { margin: 0; padding: 0; box-sizing: border-box; }
            .report-page { page-break-after: always; break-after: page; }
            .report-page:last-child { page-break-after: auto; break-after: auto; }
            body { font-family: 'SimSun', '宋体', serif; font-size: 14px; }
            """;
    }

    private String getReportCss() {
        return """
            * { margin: 0; padding: 0; box-sizing: border-box; }
            body { font-family: 'SimSun', '宋体', serif; font-size: 14px; }
            .report-container { max-width: 800px; margin: 0 auto; padding: 20px; }
            .report-header { text-align: center; margin-bottom: 20px; border-bottom: 2px solid #333; padding-bottom: 15px; }
            .hospital-name { font-size: 20px; font-weight: bold; margin-bottom: 10px; }
            .report-title { font-size: 18px; font-weight: bold; }
            .patient-info { width: 100%; border-collapse: collapse; margin-bottom: 20px; }
            .patient-info td { padding: 5px 10px; border: 1px solid #ddd; }
            .patient-info .label { font-weight: bold; background-color: #f5f5f5; width: 80px; }
            .result-table { width: 100%; border-collapse: collapse; margin-bottom: 20px; }
            .result-table th, .result-table td { border: 1px solid #333; padding: 8px; text-align: center; }
            .result-table th { background-color: #f0f0f0; font-weight: bold; }
            .result-value { font-weight: bold; }
            .flag { font-weight: bold; }
            .flag-H { color: #d32f2f; }
            .flag-L { color: #1976d2; }
            .flag-P { color: #388e3c; }
            .report-footer { margin-top: 30px; border-top: 1px solid #ddd; padding-top: 15px; }
            .footer-info { display: flex; justify-content: space-between; }
            """;
    }

    private String getConfigValue(JsonNode config, String key, String defaultValue) {
        if (config == null || !config.has(key)) {
            return defaultValue;
        }
        return config.get(key).asText(defaultValue);
    }

    private String firstNonEmpty(Object... values) {
        if (values == null) {
            return "";
        }
        for (Object value : values) {
            if (value == null) {
                continue;
            }
            String text = String.valueOf(value).trim();
            if (!text.isEmpty()) {
                return text;
            }
        }
        return "";
    }

    private String getPatientValue(Map<String, Object> data, String key) {
        Object value = data.get(key);
        if (value == null) return "";
        String strValue = value.toString();
        if ("brxb".equals(key)) {
            return "1".equals(strValue) ? "男" : "女";
        }
        if ("jyrq".equals(key) || "shrq".equals(key)) {
            if (strValue.length() > 19) {
                return strValue.substring(0, 19);
            }
        }
        return strValue;
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getResults(Map<String, Object> data) {
        Object results = data.get("results");
        if (results instanceof List) {
            return (List<Map<String, Object>>) results;
        }
        return new ArrayList<>();
    }

    private List<Map<String, Object>> getResultsWithForwardFilledComboNames(Map<String, Object> data) {
        List<Map<String, Object>> normalized = new ArrayList<>();
        String currentComboName = "";
        for (Map<String, Object> source : getResults(data)) {
            Map<String, Object> row = new LinkedHashMap<>(source);
            String comboName = getText(row.get("comboName"));
            if (!comboName.isEmpty()) {
                currentComboName = comboName;
            } else if (!currentComboName.isEmpty()) {
                row.put("comboName", currentComboName);
            }
            normalized.add(row);
        }
        return normalized;
    }

    private String getItemValue(Map<String, Object> item, String key) {
        Object value = item.get(key);
        return value == null ? "" : value.toString();
    }

    @SuppressWarnings("unchecked")
    private List<Map<String, Object>> getComponentColumns(Map<String, Object> comp) {
        Object configured = comp == null ? null : comp.get("columns");
        if (configured instanceof List && !((List<?>) configured).isEmpty()) {
            List<Map<String, Object>> columns = new ArrayList<>();
            for (Object value : (List<?>) configured) {
                if (value instanceof Map) {
                    Map<String, Object> column = (Map<String, Object>) value;
                    if (!"index".equals(String.valueOf(column.get("key")))) {
                        columns.add(column);
                    }
                }
            }
            if (!columns.isEmpty()) {
                return columns;
            }
        }

        List<Map<String, Object>> columns = new ArrayList<>();
        columns.add(defaultColumn("name", "项目名称", 220, "left"));
        boolean showEnglish = comp != null
            && (Boolean.TRUE.equals(comp.get("showEnglish"))
                || "true".equalsIgnoreCase(String.valueOf(comp.get("showEnglish"))));
        if (showEnglish) {
            columns.add(defaultColumn("code", "英文简称", 90, "left"));
        }
        columns.add(defaultColumn("result", "测定结果", 100, "center"));
        columns.add(defaultColumn("unit", "单位", 80, "center"));
        columns.add(defaultColumn("reference", "参考区间", 120, "center"));
        columns.add(defaultColumn("method", "检测方法", 120, "center"));
        columns.add(defaultColumn("flag", "标志", 60, "center"));
        return columns;
    }

    private Map<String, Object> defaultColumn(String key, String label, int width, String align) {
        Map<String, Object> column = new LinkedHashMap<>();
        column.put("key", key);
        column.put("label", label);
        column.put("width", width);
        column.put("align", align);
        column.put("wrap", false);
        return column;
    }

    private String getTableResultValue(
            Map<String, Object> item,
            Map<String, Object> column,
            int displayIndex) {
        String key = getText(column.get("key"));
        switch (key) {
            case "code": {
                return getItemValue(item, "xmywmc");
            }
            case "name": {
                String name = getItemValue(item, "xmzwmc");
                return name.isEmpty() ? "" : displayIndex + ". " + name;
            }
            case "result":
                return getItemValue(item, "jyjg");
            case "unit":
                return getItemValue(item, "jldw");
            case "reference":
                return getItemValue(item, "ckz");
            case "method":
                return getItemValue(item, "jyff");
            case "flag": {
                String result = getItemValue(item, "jyjg");
                String ref = getItemValue(item, "ckz");
                return getResultFlagWithDir(item, result, ref)[1];
            }
            default:
                return getItemValue(item, key);
        }
    }

    private String getTableCellStyle(Map<String, Object> column) {
        int width = Math.max(1, getIntValue(column.get("width"), 100));
        String align = getText(column.get("align"));
        if (align.isEmpty()) {
            align = "left";
        }
        boolean wrap = Boolean.TRUE.equals(column.get("wrap"))
            || "true".equalsIgnoreCase(String.valueOf(column.get("wrap")));
        return "width:" + width + "px;min-width:" + width + "px;max-width:" + width
            + "px;text-align:" + align + ";white-space:" + (wrap ? "normal" : "nowrap")
            + ";word-break:" + (wrap ? "break-word" : "normal")
            + ";overflow:hidden;vertical-align:top;";
    }

    private String getResultTableFontStyle(
            Map<String, Object> comp,
            int defaultSize,
            String defaultWeight) {
        String fontFamily = comp == null ? "" : getText(comp.get("fontFamily"));
        if (fontFamily.isEmpty()) {
            fontFamily = "SimSun,serif";
        }
        int fontSize = comp == null ? defaultSize : getIntValue(comp.get("fontSize"), defaultSize);
        String fontWeight = comp == null ? "" : getText(comp.get("fontWeight"));
        if (fontWeight.isEmpty()) {
            fontWeight = defaultWeight;
        }
        double lineHeight = fontSize * RESULT_TABLE_LINE_HEIGHT_RATIO;
        return "font-family:" + fontFamily + ";font-size:" + fontSize + "px;line-height:" + lineHeight
            + "px;font-weight:" + fontWeight + ";";
    }

    private int getIntValue(Object value, int fallback) {
        if (value == null) {
            return fallback;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return fallback;
        }
    }

    private String getText(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private Map<String, Object> getHighLowFlagConfig() {
        try {
            return specimenTypeService.getActiveHighLowFlag();
        } catch (Exception e) {
            return null;
        }
    }

    private String[] getResultFlagWithDir(Map<String, Object> item, String result, String ref) {
        if (result == null || result.isEmpty() || ref == null || ref.isEmpty()) {
            return new String[]{"", ""};
        }
        String storedFlag = getItemValue(item, "gdbj");
        if (storedFlag.isEmpty()) {
            storedFlag = getItemValue(item, "flag");
        }
        String storedUpper = storedFlag.trim().toUpperCase();
        Map<String, Object> flagConfig = getHighLowFlagConfig();
        String highSym = "H";
        String lowSym = "L";
        if (flagConfig != null) {
            if (flagConfig.get("high") != null) highSym = flagConfig.get("high").toString();
            if (flagConfig.get("low") != null) lowSym = flagConfig.get("low").toString();
        }
        if (Arrays.asList("H", "HU", "↑", "高").contains(storedUpper)) {
            return new String[]{"H", highSym};
        }
        if (Arrays.asList("L", "LU", "↓", "低").contains(storedUpper)) {
            return new String[]{"L", lowSym};
        }
        try {
            double resultVal = Double.parseDouble(result);
            String normalizedRef = ref.replace("～", "~");
            String[] refParts = normalizedRef.contains("~")
                ? normalizedRef.split("~", 2)
                : normalizedRef.split("-", 2);
            if (refParts.length == 2) {
                double low = Double.parseDouble(refParts[0].trim());
                double high = Double.parseDouble(refParts[1].trim());
                if (resultVal > high) return new String[]{"H", highSym};
                if (resultVal < low) return new String[]{"L", lowSym};
            }
        } catch (NumberFormatException e) {
            return new String[]{"", ""};
        }
        return new String[]{"", ""};
    }
}
