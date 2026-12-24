package com.lis.service;

import com.lis.mapper.BgxtBrxxMapper;
import com.lis.mapper.BgxtJyjgMapper;
import lombok.extern.slf4j.Slf4j;
import net.sf.jasperreports.engine.JasperCompileManager;
import net.sf.jasperreports.engine.JasperFillManager;
import net.sf.jasperreports.engine.JasperPrint;
import net.sf.jasperreports.engine.JasperReport;
import net.sf.jasperreports.engine.data.JRMapCollectionDataSource;
import net.sf.jasperreports.engine.export.JRPdfExporter;
import net.sf.jasperreports.export.SimpleExporterInput;
import net.sf.jasperreports.export.SimpleOutputStreamExporterOutput;
import net.sf.jasperreports.export.SimplePdfExporterConfiguration;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.support.GeneratedKeyHolder;
import org.springframework.jdbc.support.KeyHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

@Service
@Slf4j
public class JasperReportService {

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BgxtBrxxMapper brxxMapper;

    @Autowired
    private BgxtJyjgMapper jyjgMapper;

    private final Map<Integer, CompiledTemplate> compiledCache = new ConcurrentHashMap<>();

    public List<Map<String, Object>> listReports(String keyword, Integer enabled) {
        StringBuilder sql = new StringBuilder(
            "SELECT report_id, report_code, report_name, description, paper_size, orientation, " +
            "enabled, is_default, version, operator_code, operator_name, create_time, update_time " +
            "FROM sys_jasper_report WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (report_name LIKE ? OR report_code LIKE ? OR description LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        if (enabled != null) {
            sql.append(" AND enabled = ?");
            args.add(enabled);
        }
        sql.append(" ORDER BY is_default DESC, update_time DESC, report_id DESC");

        List<Map<String, Object>> rows = jdbcTemplate.queryForList(sql.toString(), args.toArray());
        for (Map<String, Object> row : rows) {
            Integer reportId = toInteger(row.get("report_id"));
            row.put("instruments", getInstruments(reportId));
            row.put("instrumentIds", getInstrumentIds(reportId));
        }
        return rows;
    }

    public Map<String, Object> getReport(Integer reportId) {
        Map<String, Object> report = jdbcTemplate.queryForMap(
            "SELECT * FROM sys_jasper_report WHERE report_id = ?", reportId);
        report.put("instruments", getInstruments(reportId));
        report.put("instrumentIds", getInstrumentIds(reportId));
        return report;
    }

    @Transactional
    public Integer saveReport(Map<String, Object> data) {
        Integer reportId = toInteger(data.get("reportId"));
        String reportCode = stringValue(data.get("reportCode"));
        String reportName = stringValue(data.get("reportName"));
        String description = stringValue(data.get("description"));
        String paperSize = defaultIfBlank(stringValue(data.get("paperSize")), "A4");
        String orientation = defaultIfBlank(stringValue(data.get("orientation")), "PORTRAIT");
        String jrxmlContent = stringValue(data.get("jrxmlContent"));
        Integer enabled = toInteger(data.get("enabled"));
        Integer isDefault = toInteger(data.get("isDefault"));
        String operatorCode = stringValue(data.get("operatorCode"));
        String operatorName = stringValue(data.get("operatorName"));
        List<Integer> instrumentIds = parseInstrumentIds(data.get("instrumentIds"));

        if (reportName.isEmpty()) {
            throw new IllegalArgumentException("模板名称不能为空");
        }
        if (jrxmlContent.isBlank()) {
            throw new IllegalArgumentException("JRXML 模板内容不能为空");
        }
        if (reportCode.isEmpty()) {
            reportCode = "JR_" + System.currentTimeMillis();
        }
        final String finalReportCode = reportCode;
        validateJrxml(jrxmlContent);

        Integer finalReportId;
        if (reportId == null) {
            String sql = "INSERT INTO sys_jasper_report " +
                "(report_code, report_name, description, paper_size, orientation, jrxml_content, " +
                "enabled, is_default, version, operator_code, operator_name, create_time, update_time) " +
                "VALUES (?, ?, ?, ?, ?, ?, ?, ?, 1, ?, ?, NOW(), NOW())";
            KeyHolder keyHolder = new GeneratedKeyHolder();
            jdbcTemplate.update(connection -> {
                PreparedStatement ps = connection.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
                ps.setString(1, finalReportCode);
                ps.setString(2, reportName);
                ps.setString(3, description);
                ps.setString(4, paperSize);
                ps.setString(5, orientation);
                ps.setString(6, jrxmlContent);
                ps.setInt(7, enabled == null ? 1 : enabled);
                ps.setInt(8, isDefault == null ? 0 : isDefault);
                ps.setString(9, operatorCode);
                ps.setString(10, operatorName);
                return ps;
            }, keyHolder);
            finalReportId = keyHolder.getKey().intValue();
        } else {
            finalReportId = reportId;
            jdbcTemplate.update(
                "UPDATE sys_jasper_report SET report_code = ?, report_name = ?, description = ?, " +
                "paper_size = ?, orientation = ?, jrxml_content = ?, enabled = ?, is_default = ?, " +
                "version = version + 1, operator_code = ?, operator_name = ?, update_time = NOW() " +
                "WHERE report_id = ?",
                reportCode, reportName, description, paperSize, orientation, jrxmlContent,
                enabled == null ? 1 : enabled, isDefault == null ? 0 : isDefault,
                operatorCode, operatorName, finalReportId);
        }

        replaceInstruments(finalReportId, instrumentIds);
        if (Integer.valueOf(1).equals(isDefault)) {
            jdbcTemplate.update("UPDATE sys_jasper_report SET is_default = 0 WHERE report_id <> ?", finalReportId);
            jdbcTemplate.update("UPDATE sys_jasper_report SET is_default = 1 WHERE report_id = ?", finalReportId);
        }
        compiledCache.remove(finalReportId);
        return finalReportId;
    }

    public Map<String, Object> validate(String jrxmlContent) {
        Map<String, Object> result = new HashMap<>();
        try {
            validateJrxml(jrxmlContent);
            result.put("valid", true);
            result.put("message", "模板校验通过");
        } catch (Exception e) {
            result.put("valid", false);
            result.put("message", e.getMessage());
        }
        return result;
    }

    public Map<String, Object> preview(Integer reportId, String jrxmlContent, Integer brxxId) {
        String xml = jrxmlContent;
        if ((xml == null || xml.isBlank()) && reportId != null) {
            Map<String, Object> report = getReport(reportId);
            xml = stringValue(report.get("jrxml_content"));
        }
        if (xml == null || xml.isBlank()) {
            throw new IllegalArgumentException("没有可渲染的 JRXML 模板");
        }

        JasperReport report = reportId == null ? compile(xml) : getCompiledReport(reportId, xml);
        Map<String, Object> parameters = buildReportData(brxxId);
        @SuppressWarnings("unchecked")
        List<Map<String, ?>> rows = (List<Map<String, ?>>) parameters.remove("RESULT_ROWS");
        if (rows == null) {
            rows = new ArrayList<>();
        }

        try {
            JasperPrint print = JasperFillManager.fillReport(
                report, parameters, new JRMapCollectionDataSource(rows));
            ByteArrayOutputStream output = new ByteArrayOutputStream();
            JRPdfExporter exporter = new JRPdfExporter();
            exporter.setExporterInput(new SimpleExporterInput(print));
            exporter.setExporterOutput(new SimpleOutputStreamExporterOutput(output));
            SimplePdfExporterConfiguration configuration = new SimplePdfExporterConfiguration();
            configuration.setMetadataTitle(stringValue(parameters.get("REPORT_TITLE")));
            exporter.setConfiguration(configuration);
            exporter.exportReport();

            Map<String, Object> result = new HashMap<>();
            result.put("success", true);
            result.put("pdf", Base64.getEncoder().encodeToString(output.toByteArray()));
            result.put("rowCount", rows.size());
            return result;
        } catch (Exception e) {
            log.error("JasperReports 预览失败", e);
            throw new IllegalArgumentException("预览失败: " + e.getMessage(), e);
        }
    }

    public byte[] downloadJrxml(Integer reportId) {
        Map<String, Object> report = getReport(reportId);
        return stringValue(report.get("jrxml_content")).getBytes(StandardCharsets.UTF_8);
    }

    @Transactional
    public void deleteReport(Integer reportId) {
        jdbcTemplate.update("DELETE FROM sys_jasper_report_instrument WHERE report_id = ?", reportId);
        jdbcTemplate.update("DELETE FROM sys_jasper_report WHERE report_id = ?", reportId);
        compiledCache.remove(reportId);
    }

    @Transactional
    public void setDefault(Integer reportId) {
        jdbcTemplate.update("UPDATE sys_jasper_report SET is_default = 0");
        jdbcTemplate.update("UPDATE sys_jasper_report SET is_default = 1, enabled = 1 WHERE report_id = ?", reportId);
    }

    public List<Map<String, Object>> listPreviewSamples(String keyword) {
        StringBuilder sql = new StringBuilder(
            "SELECT brxx_id, brxm, brxx_tmh, syh, jyrq, ybzt FROM bgxt_brxx WHERE 1 = 1");
        List<Object> args = new ArrayList<>();
        if (keyword != null && !keyword.trim().isEmpty()) {
            sql.append(" AND (brxm LIKE ? OR brxx_tmh LIKE ? OR CAST(syh AS CHAR) LIKE ?)");
            String like = "%" + keyword.trim() + "%";
            args.add(like);
            args.add(like);
            args.add(like);
        }
        sql.append(" ORDER BY brxx_id DESC LIMIT 50");
        return jdbcTemplate.queryForList(sql.toString(), args.toArray());
    }

    public Map<String, Object> resolveTemplate(Integer sbDjid) {
        List<Map<String, Object>> rows;
        if (sbDjid != null) {
            rows = jdbcTemplate.queryForList(
                "SELECT r.* FROM sys_jasper_report r " +
                "WHERE r.enabled = 1 AND (r.is_default = 1 OR EXISTS (" +
                "SELECT 1 FROM sys_jasper_report_instrument i WHERE i.report_id = r.report_id AND i.sb_djid = ?)) " +
                "ORDER BY CASE WHEN r.is_default = 1 THEN 0 ELSE 1 END, r.update_time DESC LIMIT 1",
                sbDjid);
        } else {
            rows = jdbcTemplate.queryForList(
                "SELECT * FROM sys_jasper_report WHERE enabled = 1 ORDER BY is_default DESC, update_time DESC LIMIT 1");
        }
        return rows.isEmpty() ? null : rows.get(0);
    }

    private void validateJrxml(String jrxmlContent) {
        try {
            JasperCompileManager.compileReport(new ByteArrayInputStream(jrxmlContent.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalArgumentException("JRXML 编译失败: " + e.getMessage(), e);
        }
    }

    private JasperReport getCompiledReport(Integer reportId, String jrxmlContent) {
        CompiledTemplate cached = compiledCache.get(reportId);
        if (cached != null && cached.contentHash == jrxmlContent.hashCode()) {
            return cached.report;
        }
        JasperReport compiled = compile(jrxmlContent);
        compiledCache.put(reportId, new CompiledTemplate(compiled, jrxmlContent.hashCode()));
        return compiled;
    }

    private JasperReport compile(String jrxmlContent) {
        try {
            return JasperCompileManager.compileReport(
                new ByteArrayInputStream(jrxmlContent.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalArgumentException("JRXML 编译失败: " + e.getMessage(), e);
        }
    }

    private Map<String, Object> buildReportData(Integer brxxId) {
        Map<String, Object> patient = null;
        if (brxxId != null) {
            patient = brxxMapper.selectReportInfoById(brxxId);
        }
        if (patient == null) {
            List<Map<String, Object>> samples = jdbcTemplate.queryForList(
                "SELECT brxx_id FROM bgxt_brxx ORDER BY brxx_id DESC LIMIT 1");
            if (!samples.isEmpty()) {
                patient = brxxMapper.selectReportInfoById(toInteger(samples.get(0).get("brxx_id")));
            }
        }

        Map<String, Object> parameters = new HashMap<>();
        List<Map<String, ?>> rows = new ArrayList<>();
        if (patient != null) {
            Integer sampleId = toInteger(patient.get("brxx_id"));
            parameters.put("REPORT_TITLE", defaultIfBlank(stringValue(patient.get("bgbt")), "检验报告单"));
            parameters.put("HOSPITAL_NAME", defaultIfBlank(stringValue(patient.get("yymc")), "医院检验科"));
            parameters.put("PATIENT_NAME", stringValue(patient.get("brxm")));
            parameters.put("GENDER", genderText(patient.get("brxb")));
            parameters.put("AGE", stringValue(patient.get("brnl")));
            parameters.put("SAMPLE_NO", stringValue(patient.get("syh")));
            parameters.put("BARCODE", stringValue(patient.get("brxx_tmh")));
            parameters.put("DEPARTMENT", stringValue(patient.get("ksdm")));
            parameters.put("BED_NO", stringValue(patient.get("brch")));
            parameters.put("INSPECT_TIME", stringValue(patient.get("jyrq")));
            parameters.put("REVIEW_TIME", stringValue(patient.get("shrq")));
            parameters.put("INSPECTOR", stringValue(patient.get("jyys")));
            parameters.put("REVIEWER", stringValue(patient.get("shys")));
            parameters.put("DIAGNOSIS", stringValue(patient.get("lczd")));
            parameters.put("SPECIMEN_TYPE", stringValue(patient.get("bbzl")));
            parameters.put("REPORT_NO", stringValue(patient.get("brbh")));
            if (sampleId != null) {
                for (Map<String, Object> item : jyjgMapper.selectReportResultsByBrxxId(sampleId)) {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("itemCode", stringValue(item.get("xmdm")));
                    row.put("itemName", stringValue(item.get("xmzwmc")));
                    row.put("result", stringValue(item.get("jyjg")));
                    row.put("unit", stringValue(item.get("jldw")));
                    row.put("refRange", stringValue(item.get("ckz")));
                    row.put("flag", flagText(item));
                    rows.add(row);
                }
            }
        }
        if (rows.isEmpty()) {
            rows.add(sampleRow("白细胞", "7.76", "10^9/L", "3.50-9.50", ""));
            rows.add(sampleRow("中性粒细胞百分比", "82.8", "%", "40.0-75.0", "↑"));
            rows.add(sampleRow("淋巴细胞百分比", "9.6", "%", "20.0-50.0", "↓"));
        }
        if (!parameters.containsKey("REPORT_TITLE")) {
            parameters.put("REPORT_TITLE", "检验报告单");
            parameters.put("HOSPITAL_NAME", "医院检验科");
            parameters.put("PATIENT_NAME", "示例患者");
            parameters.put("GENDER", "男");
            parameters.put("AGE", "35");
            parameters.put("SAMPLE_NO", "202609220001");
            parameters.put("BARCODE", "JR202609220001");
            parameters.put("DEPARTMENT", "检验科");
            parameters.put("INSPECT_TIME", LocalDateTime.now().toString());
            parameters.put("REVIEWER", "系统管理员");
        }
        parameters.put("RESULT_ROWS", rows);
        return parameters;
    }

    private Map<String, Object> sampleRow(String name, String result, String unit, String range, String flag) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("itemCode", "");
        row.put("itemName", name);
        row.put("result", result);
        row.put("unit", unit);
        row.put("refRange", range);
        row.put("flag", flag);
        return row;
    }

    private List<Map<String, Object>> getInstruments(Integer reportId) {
        return jdbcTemplate.queryForList(
            "SELECT i.sb_djid, COALESCE(d.sbmc, CONCAT('仪器#', i.sb_djid)) AS sbmc " +
            "FROM sys_jasper_report_instrument i " +
            "LEFT JOIN sys_sbdjb d ON d.sb_djid = i.sb_djid " +
            "WHERE i.report_id = ? ORDER BY i.create_time, i.sb_djid",
            reportId);
    }

    private List<Integer> getInstrumentIds(Integer reportId) {
        return jdbcTemplate.queryForList(
            "SELECT sb_djid FROM sys_jasper_report_instrument WHERE report_id = ? ORDER BY create_time, sb_djid",
            Integer.class, reportId);
    }

    private void replaceInstruments(Integer reportId, List<Integer> instrumentIds) {
        jdbcTemplate.update("DELETE FROM sys_jasper_report_instrument WHERE report_id = ?", reportId);
        if (instrumentIds == null || instrumentIds.isEmpty()) {
            return;
        }
        for (Integer instrumentId : instrumentIds) {
            jdbcTemplate.update(
                "INSERT INTO sys_jasper_report_instrument (report_id, sb_djid) VALUES (?, ?)",
                reportId, instrumentId);
        }
    }

    private List<Integer> parseInstrumentIds(Object value) {
        Set<Integer> ids = new LinkedHashSet<>();
        if (value instanceof Iterable<?>) {
            for (Object item : (Iterable<?>) value) {
                Integer id = toInteger(item);
                if (id != null) {
                    ids.add(id);
                }
            }
        } else if (value != null) {
            for (String item : value.toString().split(",")) {
                Integer id = toInteger(item);
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return new ArrayList<>(ids);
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

    private String stringValue(Object value) {
        return value == null ? "" : value.toString();
    }

    private String defaultIfBlank(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private String genderText(Object value) {
        String text = stringValue(value);
        return "1".equals(text) ? "男" : ("2".equals(text) ? "女" : text);
    }

    private String flagText(Map<String, Object> item) {
        if (toInteger(item.get("bjzdx")) != null || toInteger(item.get("bjzgx")) != null) {
            return "危急";
        }
        String flag = stringValue(item.get("gdbj"));
        if ("H".equalsIgnoreCase(flag) || "1".equals(flag)) {
            return "↑";
        }
        if ("L".equalsIgnoreCase(flag) || "-1".equals(flag)) {
            return "↓";
        }
        return flag;
    }

    private static class CompiledTemplate {
        private final JasperReport report;
        private final int contentHash;

        private CompiledTemplate(JasperReport report, int contentHash) {
            this.report = report;
            this.contentHash = contentHash;
        }
    }
}
