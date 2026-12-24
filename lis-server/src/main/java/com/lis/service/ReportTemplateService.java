package com.lis.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
public class ReportTemplateService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    private final ObjectMapper objectMapper = new ObjectMapper();

    public List<Map<String, Object>> listTemplates(String keyword, String bgbh, String bgmc) {
        return listTemplates(keyword, bgbh, bgmc, false);
    }

    public List<Map<String, Object>> listTemplates(String keyword, String bgbh, String bgmc, boolean includeInactive) {
        return listTemplates(keyword, bgbh, bgmc, null, includeInactive);
    }

    public List<Map<String, Object>> listTemplates(String keyword, String bgbh, String bgmc,
                                                   String category, boolean includeInactive) {
        String sql = "SELECT template_id, template_name, template_type, template_category, template_code, description, mr, sycx, bgbh, bgmc, paper_width_mm, paper_height_mm, sb_djid, czyxm, gxrq FROM sys_report_template WHERE 1 = 1";
        if (!includeInactive) {
            sql += " AND status = 1";
        }
        if (category != null && !category.isBlank()) {
            sql += " AND template_category = '" + category.trim().replace("'", "''") + "'";
        }
        if (bgbh != null && !bgbh.isEmpty()) {
            sql += " AND bgbh = '" + bgbh.replace("'", "''") + "'";
            if (bgmc != null && !bgmc.isEmpty()) {
                sql += " AND bgmc = '" + bgmc.replace("'", "''") + "'";
            }
        } else if (bgmc != null && !bgmc.isEmpty()) {
            sql += " AND bgmc = '" + bgmc.replace("'", "''") + "'";
        }
        if ((keyword != null && !keyword.trim().isEmpty()) && (bgbh == null || bgbh.isEmpty()) && (bgmc == null || bgmc.isEmpty())) {
            sql += " AND (template_name LIKE '%" + keyword.replace("'", "''") + "%' OR template_code LIKE '%" + keyword.replace("'", "''") + "%')";
        }
        sql += " ORDER BY template_id";
        return jdbcTemplate.queryForList(sql);
    }

    public Map<String, Object> getTemplateById(Integer templateId) {
        Map<String, Object> template = jdbcTemplate.queryForMap(
            "SELECT * FROM sys_report_template WHERE template_id = ?", templateId);
        template.put("sbDjidList", getTemplateInstrumentIds(templateId));
        return template;
    }

    public Map<String, Object> getTemplateByCode(String templateCode) {
        try {
            return jdbcTemplate.queryForMap(
                "SELECT * FROM sys_report_template WHERE template_code = ?", templateCode);
        } catch (Exception e) {
            log.warn("模板不存在: {}", templateCode);
            return null;
        }
    }

    @Transactional
    public Integer saveTemplate(Map<String, Object> data) {
        Integer templateId = data.get("templateId") != null ?
            ((Number) data.get("templateId")).intValue() : null;

        String templateName = (String) data.get("templateName");
        String templateType = (String) data.getOrDefault("templateType", "custom");
        String templateCategory = (String) data.getOrDefault("templateCategory", "REPORT");
        if (!"BARCODE".equalsIgnoreCase(templateCategory)) {
            templateCategory = "REPORT";
        } else {
            templateCategory = "BARCODE";
        }
        final String finalTemplateCategory = templateCategory;
        String templateCode = (String) data.getOrDefault("templateCode", "CUSTOM_" + System.currentTimeMillis());
        String description = (String) data.getOrDefault("description", "");
        String htmlContent = (String) data.getOrDefault("htmlContent", "");
        String bbzl = (String) data.getOrDefault("bbzl", "[]");
        List<Integer> templateInstrumentIds = parseInstrumentIds(data);
        final Integer sbDjid = templateInstrumentIds.isEmpty() ? null : templateInstrumentIds.get(0);
        String bgbh = (String) data.getOrDefault("bgbh", "");
        String bgmc = (String) data.getOrDefault("bgmc", "");
        java.math.BigDecimal paperWidthMm = decimalValue(data.get("paperWidthMm"));
        java.math.BigDecimal paperHeightMm = decimalValue(data.get("paperHeightMm"));

        boolean hasInstrumentBindingPayload = data.containsKey("sbDjid") || data.containsKey("sbDjidList");
        if (templateId != null && templateName == null && hasInstrumentBindingPayload) {
            jdbcTemplate.update("UPDATE sys_report_template SET sb_djid = ?, gxrq = NOW() WHERE template_id = ?", sbDjid, templateId);
            replaceTemplateInstruments(templateId, templateInstrumentIds);
            return templateId;
        }

        if (templateId != null && !hasInstrumentBindingPayload) {
            templateInstrumentIds = getTemplateInstrumentIds(templateId);
        }

        if (templateId != null) {
            String sql = "UPDATE sys_report_template SET template_name = ?, template_type = ?, template_category = ?, description = ?, html_content = ?, bbzl = ?, sb_djid = ?, bgbh = ?, bgmc = ?, paper_width_mm = ?, paper_height_mm = ?, gxrq = NOW() WHERE template_id = ?";
            jdbcTemplate.update(sql, templateName, templateType, templateCategory, description, htmlContent, bbzl,
                    sbDjid, bgbh, bgmc, paperWidthMm, paperHeightMm, templateId);
            replaceTemplateInstruments(templateId, templateInstrumentIds);
            return templateId;
        } else {
            String sql = "INSERT INTO sys_report_template (template_name, template_type, template_category, template_code, description, html_content, bbzl, sb_djid, bgbh, bgmc, paper_width_mm, paper_height_mm, config, status, sycx) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, '{}', 1, 101)";
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, templateName);
                ps.setString(2, templateType);
                ps.setString(3, finalTemplateCategory);
                ps.setString(4, templateCode);
                ps.setString(5, description);
                ps.setString(6, htmlContent);
                ps.setString(7, bbzl);
                ps.setObject(8, sbDjid);
                ps.setString(9, bgbh);
                ps.setString(10, bgmc);
                ps.setObject(11, paperWidthMm);
                ps.setObject(12, paperHeightMm);
                return ps;
            }, keyHolder);
            Integer newTemplateId = keyHolder.getKey().intValue();
            replaceTemplateInstruments(newTemplateId, templateInstrumentIds);
            return newTemplateId;
        }
    }

    public List<Integer> getTemplateInstrumentIds(Integer templateId) {
        if (templateId == null) {
            return new ArrayList<>();
        }
        try {
            return jdbcTemplate.queryForList(
                "SELECT sb_djid FROM sys_report_template_instrument WHERE template_id = ? ORDER BY create_time, sb_djid",
                Integer.class, templateId);
        } catch (Exception e) {
            log.warn("读取报告模板仪器绑定失败: templateId={}", templateId, e);
            return new ArrayList<>();
        }
    }

    private List<Integer> parseInstrumentIds(Map<String, Object> data) {
        Set<Integer> ids = new LinkedHashSet<>();
        Object listValue = data.get("sbDjidList");
        if (listValue instanceof Iterable<?>) {
            for (Object value : (Iterable<?>) listValue) {
                addInstrumentId(ids, value);
            }
        } else if (listValue != null && !listValue.toString().isBlank()) {
            for (String value : listValue.toString().split(",")) {
                addInstrumentId(ids, value);
            }
        }
        if (ids.isEmpty()) {
            addInstrumentId(ids, data.get("sbDjid"));
        }
        return new ArrayList<>(ids);
    }

    private void addInstrumentId(Set<Integer> ids, Object value) {
        if (value == null) {
            return;
        }
        try {
            ids.add(Integer.parseInt(value.toString().trim()));
        } catch (NumberFormatException ignored) {
        }
    }

    private void replaceTemplateInstruments(Integer templateId, List<Integer> instrumentIds) {
        if (templateId == null) {
            return;
        }
        jdbcTemplate.update("DELETE FROM sys_report_template_instrument WHERE template_id = ?", templateId);
        if (instrumentIds == null || instrumentIds.isEmpty()) {
            return;
        }
        List<Object[]> batchArgs = new ArrayList<>();
        for (Integer instrumentId : instrumentIds) {
            batchArgs.add(new Object[]{templateId, instrumentId});
        }
        jdbcTemplate.batchUpdate(
            "INSERT INTO sys_report_template_instrument (template_id, sb_djid) VALUES (?, ?)", batchArgs);
    }

    public void deleteTemplate(Integer templateId) {
        jdbcTemplate.update("UPDATE sys_report_template SET status = 0 WHERE template_id = ?", templateId);
    }

    public void setDefaultTemplate(Integer templateId) {
        String category = jdbcTemplate.queryForObject(
                "SELECT COALESCE(template_category, 'REPORT') FROM sys_report_template WHERE template_id = ?",
                String.class,
                templateId
        );
        jdbcTemplate.update("UPDATE sys_report_template SET mr = 0 WHERE template_category = ?", category);
        jdbcTemplate.update("UPDATE sys_report_template SET mr = 1 WHERE template_id = ?", templateId);
    }

    public Map<String, Object> getDefaultBarcodeTemplate() {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT * FROM sys_report_template WHERE status = 1 AND template_category = 'BARCODE' " +
                        "AND mr = 1 ORDER BY template_id DESC LIMIT 1"
        );
        return rows.isEmpty() ? null : rows.get(0);
    }

    public String getHtmlContent(Integer templateId) {
        try {
            Map<String, Object> template = getTemplateById(templateId);
            if (template != null && template.get("html_content") != null) {
                return (String) template.get("html_content");
            }
        } catch (Exception e) {
            log.error("获取HTML内容失败", e);
        }
        return null;
    }

    public void saveHtmlContent(Integer templateId, String htmlContent) {
        jdbcTemplate.update("UPDATE sys_report_template SET html_content = ?, gxrq = NOW() WHERE template_id = ?", htmlContent, templateId);
    }

    private java.math.BigDecimal decimalValue(Object value) {
        if (value == null || String.valueOf(value).isBlank()) {
            return null;
        }
        try {
            return new java.math.BigDecimal(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}
