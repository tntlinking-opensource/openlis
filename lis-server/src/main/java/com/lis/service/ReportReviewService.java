package com.lis.service;

import com.lis.entity.BgxtBrxx;
import com.lis.enums.SampleProcessStatus;
import com.lis.mapper.ReportReviewMapper;
import com.lis.mapper.SysYbztMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

@Service
@Slf4j
public class ReportReviewService {

    @Autowired
    private ReportReviewMapper reportReviewMapper;

    @Autowired
    private SysYbztMapper sysYbztMapper;

    @Autowired
    private SampleProcessService sampleProcessService;

    @Autowired
    private HISNotificationService hisNotificationService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public Map<String, Object> list(Map<String, Object> request) {
        Map<String, Object> q = normalizeQuery(request);
        int page = positiveInt(q.get("page"), 1);
        int pageSize = Math.min(positiveInt(q.get("pageSize"), 50), 500);
        q.put("limit", pageSize);
        q.put("offset", (page - 1) * pageSize);

        Map<String, Object> stats = reportReviewMapper.selectReviewStatistics(q);
        if (stats == null) {
            stats = new HashMap<>();
        }
        List<Map<String, Object>> records = reportReviewMapper.selectReviewSamples(q);
        if (records == null) {
            records = Collections.emptyList();
        }

        long pageExternalCount = records.stream()
                .filter(row -> numberValue(row.get("externalFlag")) == 1)
                .count();
        stats.put("pageExternalCount", pageExternalCount);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", records);
        result.put("total", numberValue(stats.get("total")));
        result.put("page", page);
        result.put("pageSize", pageSize);
        result.put("statistics", stats);
        return result;
    }

    public Map<String, Object> options() {
        List<Map<String, Object>> statuses = new ArrayList<>();
        statuses.add(statusOption("pending", "待初审"));
        statuses.add(statusOption("first", "初审"));
        statuses.add(statusOption("final", "已复审"));

        List<String> chargeItems = reportReviewMapper.selectChargeItems();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("statuses", statuses);
        result.put("chargeItems", chargeItems == null ? Collections.emptyList() : chargeItems);
        return result;
    }

    public Map<String, Object> detail(Integer brxxId) {
        Map<String, Object> detail = reportReviewMapper.selectReviewDetail(brxxId);
        if (detail == null) {
            return Collections.emptyMap();
        }
        normalizeStatus(detail);
        return detail;
    }

    public Map<String, Object> results(Integer brxxId, Integer page, Integer pageSize) {
        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 20 : Math.min(pageSize, 500);
        int offset = (currentPage - 1) * size;

        List<Map<String, Object>> records = reportReviewMapper.selectReviewResults(brxxId, size, offset);
        Integer total = reportReviewMapper.countReviewResults(brxxId);
        Integer emptyTotal = reportReviewMapper.countEmptyReviewResults(brxxId);
        int totalCount = total == null ? 0 : total;
        int emptyCount = emptyTotal == null ? 0 : emptyTotal;
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", records == null ? Collections.emptyList() : records);
        result.put("total", totalCount);
        result.put("emptyTotal", emptyCount);
        result.put("allEmpty", totalCount == 0 || emptyCount >= totalCount);
        result.put("page", currentPage);
        result.put("pageSize", size);
        return result;
    }

    public List<Map<String, Object>> process(Integer brxxId) {
        List<Map<String, Object>> records = reportReviewMapper.selectReviewProcess(brxxId);
        return records == null ? Collections.emptyList() : records;
    }

    public List<Map<String, Object>> history(Integer brxxId) {
        List<Map<String, Object>> records = reportReviewMapper.selectReviewLogs(brxxId);
        return records == null ? Collections.emptyList() : records;
    }

    public Map<String, Object> patientHistory(Integer brxxId) {
        Map<String, Object> detail = reportReviewMapper.selectReviewDetail(brxxId);
        Map<String, Object> result = new LinkedHashMap<>();
        if (detail == null) {
            result.put("patient", Collections.emptyMap());
            result.put("summary", Collections.emptyMap());
            result.put("reports", Collections.emptyList());
            result.put("trends", Collections.emptyList());
            result.put("trendReports", Collections.emptyList());
            return result;
        }

        String idCard = text(detail.get("idCard"));
        String patientId = text(detail.get("patientId"));
        String outpatientNo = text(detail.get("outpatientNo"));
        String identity = !idCard.isEmpty() ? idCard : (!patientId.isEmpty() ? patientId : outpatientNo);

        List<Map<String, Object>> reports = reportReviewMapper.selectPatientHistoryReports(
                brxxId, identity, idCard, 50);
        if (reports == null) {
            reports = Collections.emptyList();
        }

        List<Integer> reportIds = new ArrayList<>();
        int criticalCount = 0;
        int abnormalCount = 0;
        for (Map<String, Object> report : reports) {
            reportIds.add((int) numberValue(report.get("id")));
            criticalCount += (int) numberValue(report.get("criticalCount"));
            abnormalCount += (int) numberValue(report.get("abnormalCount"));
        }

        List<Map<String, Object>> trendRows = reportIds.isEmpty()
                ? Collections.emptyList()
                : reportReviewMapper.selectPatientHistoryResults(reportIds);
        if (trendRows == null) {
            trendRows = Collections.emptyList();
        }

        Set<Integer> trendReportIds = new HashSet<>();
        for (Map<String, Object> row : trendRows) {
            trendReportIds.add((int) numberValue(row.get("reportId")));
        }
        List<Map<String, Object>> trendReports = new ArrayList<>();
        for (Map<String, Object> report : reports) {
            if (trendReportIds.contains((int) numberValue(report.get("id")))) {
                trendReports.add(report);
            }
        }

        Map<String, Object> patient = new LinkedHashMap<>();
        patient.put("id", brxxId);
        patient.put("name", detail.get("patientName"));
        patient.put("sex", detail.get("sex"));
        patient.put("age", detail.get("age"));
        patient.put("ageUnit", detail.get("ageUnit"));
        patient.put("patientType", detail.get("patientType"));
        patient.put("patientId", patientId);
        patient.put("outpatientNo", outpatientNo);
        patient.put("idCard", idCard);
        patient.put("phone", detail.get("phone"));
        patient.put("department", detail.get("department"));

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("total", reports.size());
        summary.put("criticalCount", criticalCount);
        summary.put("abnormalCount", abnormalCount);
        summary.put("latestReportTime", reports.isEmpty() ? "" : reports.get(0).get("testTime"));

        result.put("patient", patient);
        result.put("summary", summary);
        result.put("reports", reports);
        result.put("trends", buildHistoryTrend(trendRows));
        result.put("trendReports", trendReports);
        return result;
    }

    private List<Map<String, Object>> buildHistoryTrend(List<Map<String, Object>> rows) {
        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> row : rows) {
            String code = text(row.get("code"));
            if (code.isEmpty()) {
                code = text(row.get("name"));
            }
            if (code.isEmpty()) {
                continue;
            }

            Map<String, Object> item = grouped.computeIfAbsent(code, key -> {
                Map<String, Object> created = new LinkedHashMap<>();
                created.put("code", key);
                created.put("name", row.get("name"));
                created.put("shortName", row.get("shortName"));
                created.put("unit", row.get("unit"));
                created.put("refRange", row.get("refRange"));
                created.put("values", new ArrayList<Map<String, Object>>());
                created.put("abnormalCount", 0);
                created.put("criticalCount", 0);
                return created;
            });

            boolean critical = numberValue(row.get("critical")) == 1;
            boolean abnormal = critical || isAbnormalFlag(row.get("flag"));
            Map<String, Object> value = new LinkedHashMap<>();
            value.put("reportId", numberValue(row.get("reportId")));
            value.put("reportDate", row.get("reportDate"));
            value.put("testTime", row.get("testTime"));
            value.put("result", row.get("result"));
            value.put("flag", row.get("flag"));
            value.put("critical", critical ? 1 : 0);
            value.put("abnormal", abnormal ? 1 : 0);

            @SuppressWarnings("unchecked")
            List<Map<String, Object>> values = (List<Map<String, Object>>) item.get("values");
            values.add(value);
            if (critical) {
                item.put("criticalCount", (int) numberValue(item.get("criticalCount")) + 1);
            }
            if (abnormal) {
                item.put("abnormalCount", (int) numberValue(item.get("abnormalCount")) + 1);
            }
        }

        for (Map<String, Object> item : grouped.values()) {
            @SuppressWarnings("unchecked")
            List<Map<String, Object>> values = (List<Map<String, Object>>) item.get("values");
            item.put("valueCount", values.size());
        }

        List<Map<String, Object>> trends = new ArrayList<>(grouped.values());
        trends.sort(Comparator
                .comparingInt((Map<String, Object> item) -> (int) numberValue(item.get("valueCount")))
                .reversed()
                .thenComparing(item -> text(item.get("name"))));
        return trends;
    }

    private Map<String, Object> normalizeQuery(Map<String, Object> request) {
        Map<String, Object> source = request == null ? Collections.emptyMap() : request;
        Map<String, Object> q = new HashMap<>();
        q.put("startDate", text(source.get("startDate")));
        q.put("endDate", text(source.get("endDate")));
        q.put("patientId", text(source.get("patientId")));
        q.put("keyword", text(source.get("keyword")));
        q.put("chargeItem", text(source.get("chargeItem")));
        q.put("status", text(source.get("status")));
        q.put("urgentOnly", Boolean.TRUE.equals(source.get("urgentOnly")));
        q.put("externalOnly", Boolean.TRUE.equals(source.get("externalOnly")));
        q.put("criticalOnly", Boolean.TRUE.equals(source.get("criticalOnly")));
        q.put("abnormalOnly", Boolean.TRUE.equals(source.get("abnormalOnly")));
        q.put("page", positiveInt(source.get("page"), 1));
        q.put("pageSize", positiveInt(source.get("pageSize"), 50));
        return q;
    }

    private Map<String, Object> statusOption(String value, String label) {
        Map<String, Object> option = new LinkedHashMap<>();
        option.put("value", value);
        option.put("label", label);
        return option;
    }

    private void normalizeStatus(Map<String, Object> row) {
        int status = (int) numberValue(row.get("statusCode"));
        if (status == 0) {
            row.put("status", "待检验");
        } else if (status == 1 || status == 4) {
            row.put("status", "待初审");
        } else if (status == 2 || status == 5) {
            row.put("status", "初审");
        } else if (status == 3 || status == 6) {
            row.put("status", "已复审");
        }
        row.putIfAbsent("locked", status == 3 || status == 6 ? 1 : 0);
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private int positiveInt(Object value, int defaultValue) {
        try {
            int parsed = Integer.parseInt(String.valueOf(value));
            return parsed > 0 ? parsed : defaultValue;
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private long numberValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ignored) {
            return 0L;
        }
    }

    @Transactional
    public Map<String, Object> review(Integer brxxId, Map<String, Object> payload) {
        Map<String, Object> request = payload == null ? Collections.emptyMap() : payload;
        String stage = text(request.get("stage")).toUpperCase(Locale.ROOT);
        String operatorCode = text(request.get("operatorCode"));
        String operatorName = text(request.get("operatorName"));
        String remark = text(request.get("remark"));
        boolean confirmEmpty = Boolean.TRUE.equals(request.get("confirmEmpty"))
                || "true".equalsIgnoreCase(text(request.get("confirmEmpty")));
        Integer sbDjid = nullableInt(request.get("sbDjid"));
        if (operatorCode.isEmpty()) {
            operatorCode = "admin";
        }
        if (operatorName.isEmpty() || operatorName.equals(operatorCode)) {
            String resolvedName = null;
            try {
                resolvedName = reportReviewMapper.selectOperatorName(operatorCode);
            } catch (Exception ignored) {
            }
            if (resolvedName != null && !resolvedName.trim().isEmpty()) {
                operatorName = resolvedName.trim();
            } else if (operatorName.isEmpty()) {
                operatorName = operatorCode;
            }
        }
        if (remark.length() > 500) {
            remark = remark.substring(0, 500);
        }

        BgxtBrxx sample = reportReviewMapper.selectById(brxxId);
        if (sample == null) {
            return reviewFailure("样本不存在或已被删除");
        }
        // 已解除患者绑定的样本不能检验/初审/复审
        if (sample.getBrxm() == null || sample.getBrxm().trim().isEmpty()) {
            return reviewFailure("样本未绑定患者，不能检验审核");
        }
        Integer currentStatus = sample.getYbzt();
        if (sbDjid != null) {
            currentStatus = selectInstrumentReviewStatus(brxxId, sbDjid);
            if (currentStatus == null) {
                return reviewFailure("当前标本未在该仪器上机，不能审核");
            }
        }
        int targetStatus;
        int affected;

        if ("FIRST".equals(stage)) {
            if (currentStatus == null || (currentStatus != 1 && currentStatus != 4)) {
                return reviewFailure(currentStatus != null && (currentStatus == 5 || currentStatus == 2 || currentStatus == 6 || currentStatus == 3)
                        ? "该报告已完成初审，不能重复初审" : "当前状态不允许初审");
            }
            Map<String, Object> emptyGuard = validateReviewResults(brxxId, stage, confirmEmpty, sbDjid);
            if (emptyGuard != null) {
                return emptyGuard;
            }
            targetStatus = 5;
            affected = sbDjid == null
                    ? reportReviewMapper.updateFirstReview(brxxId, operatorCode)
                    : updateInstrumentReview(brxxId, sbDjid, stage, operatorCode, operatorName);
        } else if ("FINAL".equals(stage)) {
            if (currentStatus == null || currentStatus != 5) {
                if (currentStatus != null && (currentStatus == 6 || currentStatus == 3)) {
                    return reviewFailure("该报告已经复审并锁定，不能重复复审");
                }
                return reviewFailure("请先完成初审后再进行复审");
            }
            Map<String, Object> emptyGuard = validateReviewResults(brxxId, stage, confirmEmpty, sbDjid);
            if (emptyGuard != null) {
                return emptyGuard;
            }
            targetStatus = 6;
            affected = sbDjid == null
                    ? reportReviewMapper.updateFinalReview(brxxId, operatorCode)
                    : updateInstrumentReview(brxxId, sbDjid, stage, operatorCode, operatorName);
        } else {
            return reviewFailure("审核阶段不正确");
        }

        if (affected == 0) {
            return reviewFailure("报告状态已变化，请刷新后重试");
        }
        sysYbztMapper.insertLog(brxxId, currentStatus, targetStatus, operatorCode);
        reportReviewMapper.insertReviewLog(brxxId, stage, operatorCode, operatorName,
                currentStatus, targetStatus, remark);
        sampleProcessService.mark(
            brxxId,
            "FIRST".equals(stage) ? SampleProcessStatus.FIRST_REVIEWED : SampleProcessStatus.FINAL_REVIEWED,
            operatorCode,
            operatorName,
            null,
            remark
        );
        Integer overallStatus = null;
        if (sbDjid != null) {
            overallStatus = refreshOverallReviewStatus(brxxId);
        }
        if ("FINAL".equals(stage) && (sbDjid == null || Integer.valueOf(6).equals(overallStatus))) {
            hisNotificationService.notifySampleStatus(brxxId, 3);
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", "FIRST".equals(stage) ? "初审完成，等待复审" : "复审完成，报告已锁定");
        result.put("statusCode", targetStatus);
        if (overallStatus != null) {
            result.put("overallStatusCode", overallStatus);
        }
        result.put("status", "FIRST".equals(stage) ? "初审" : "已复审");
        return result;
    }

    public Map<String, Object> aiInterpretation(Integer brxxId) {
        Map<String, Object> result = results(brxxId, 1, 500);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) result.get("records");
        int abnormalCount = 0;
        int criticalCount = 0;
        List<Map<String, Object>> highlights = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            boolean critical = numberValue(row.get("critical")) == 1;
            boolean abnormal = critical || isAbnormalFlag(row.get("flag"));
            if (abnormal) {
                abnormalCount++;
            }
            if (critical) {
                criticalCount++;
            }
            if (abnormal && highlights.size() < 20) {
                Map<String, Object> item = new LinkedHashMap<>();
                item.put("name", row.get("name"));
                item.put("result", row.get("result"));
                item.put("unit", row.get("unit"));
                item.put("refRange", row.get("refRange"));
                item.put("level", critical ? "危急值" : "异常");
                highlights.add(item);
            }
        }

        String summary;
        if (rows.isEmpty()) {
            summary = "暂无可解读的检验结果。";
        } else if (criticalCount > 0) {
            summary = "共 " + rows.size() + " 项结果，发现 " + abnormalCount + " 项异常，其中 "
                    + criticalCount + " 项危急值，请优先核对并与临床沟通。";
        } else if (abnormalCount > 0) {
            summary = "共 " + rows.size() + " 项结果，发现 " + abnormalCount
                    + " 项异常，建议结合患者情况复核。";
        } else {
            summary = "共 " + rows.size() + " 项结果，当前未识别到明显异常标记。";
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("summary", summary);
        response.put("resultCount", rows.size());
        response.put("abnormalCount", abnormalCount);
        response.put("criticalCount", criticalCount);
        response.put("highlights", highlights);
        response.put("disclaimer", "该内容仅基于系统结果标记进行归纳，不能替代医师诊断。");
        return response;
    }

    private boolean isAbnormalFlag(Object flagValue) {
        String flag = text(flagValue).toUpperCase(Locale.ROOT);
        return "H".equals(flag) || "L".equals(flag) || "↑".equals(flag) || "↓".equals(flag)
                || "高".equals(flag) || "低".equals(flag) || "HU".equals(flag) || "LU".equals(flag);
    }

    private Map<String, Object> reviewFailure(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", false);
        result.put("message", message);
        return result;
    }

    private Map<String, Object> validateReviewResults(Integer brxxId, String stage, boolean confirmEmpty,
                                                      Integer sbDjid) {
        if (sbDjid != null) {
            return validateInstrumentReviewResults(brxxId, sbDjid, stage, confirmEmpty);
        }
        Integer total = reportReviewMapper.countReviewResults(brxxId);
        Integer emptyTotal = reportReviewMapper.countEmptyReviewResults(brxxId);
        int totalCount = total == null ? 0 : total;
        int emptyCount = emptyTotal == null ? 0 : emptyTotal;
        String stageName = "FIRST".equals(stage) ? "\u521d\u5ba1" : "\u590d\u5ba1";
        if (totalCount == 0 || emptyCount >= totalCount) {
            return reviewFailure("\u5168\u90e8\u68c0\u9a8c\u7ed3\u679c\u4e3a\u7a7a\uff0c\u4e0d\u80fd\u63d0\u4ea4" + stageName);
        }
        if (emptyCount > 0 && !confirmEmpty) {
            return reviewFailure("\u5b58\u5728 " + emptyCount + " \u9879\u7a7a\u7ed3\u679c\uff0c\u8bf7\u786e\u8ba4\u540e\u518d\u63d0\u4ea4" + stageName);
        }
        return null;
    }

    private Integer nullableInt(Object value) {
        if (value == null || text(value).isEmpty()) {
            return null;
        }
        try {
            int parsed = Integer.parseInt(text(value));
            return parsed > 0 ? parsed : null;
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Integer selectInstrumentReviewStatus(Integer brxxId, Integer sbDjid) {
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT COUNT(*) AS route_count, COALESCE(MAX(review_status), 1) AS review_status " +
                        "FROM bgxt_sample_instrument_route " +
                        "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED'",
                brxxId, sbDjid
        );
        if (rows.isEmpty() || numberValue(rows.get(0).get("route_count")) == 0) {
            return null;
        }
        return (int) numberValue(rows.get(0).get("review_status"));
    }

    private int updateInstrumentReview(Integer brxxId, Integer sbDjid, String stage,
                                       String operatorCode, String operatorName) {
        if ("FIRST".equals(stage)) {
            return jdbcTemplate.update(
                    "UPDATE bgxt_sample_instrument_route " +
                            "SET review_status = 5, first_reviewer = ?, first_reviewer_name = ?, " +
                            "first_review_time = NOW() " +
                            "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED' " +
                            "AND (review_status IS NULL OR review_status IN (1, 4))",
                    operatorCode, operatorName, brxxId, sbDjid
            );
        }
        return jdbcTemplate.update(
                "UPDATE bgxt_sample_instrument_route " +
                        "SET review_status = 6, final_reviewer = ?, final_reviewer_name = ?, " +
                        "final_review_time = NOW() " +
                        "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED' " +
                        "AND review_status = 5",
                operatorCode, operatorName, brxxId, sbDjid
        );
    }

    private int refreshOverallReviewStatus(Integer brxxId) {
        Integer currentStatus = jdbcTemplate.queryForObject(
                "SELECT ybzt FROM bgxt_brxx WHERE brxx_id = ?",
                Integer.class,
                brxxId
        );
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT COUNT(*) AS total_count, " +
                        "COALESCE(SUM(CASE WHEN review_status >= 5 THEN 1 ELSE 0 END), 0) AS first_count, " +
                        "COALESCE(SUM(CASE WHEN review_status >= 6 THEN 1 ELSE 0 END), 0) AS final_count " +
                        "FROM (SELECT sb_djid, MAX(review_status) AS review_status " +
                        "FROM bgxt_sample_instrument_route " +
                        "WHERE brxx_id = ? AND route_status = 'LOADED' AND sb_djid IS NOT NULL " +
                        "GROUP BY sb_djid) instrument_status",
                brxxId
        );
        if (rows.isEmpty()) {
            return currentStatus == null ? 4 : currentStatus;
        }
        int total = (int) numberValue(rows.get(0).get("total_count"));
        int first = (int) numberValue(rows.get(0).get("first_count"));
        int fin = (int) numberValue(rows.get(0).get("final_count"));
        if (total == 0) {
            return currentStatus == null ? 4 : currentStatus;
        }

        int overallStatus;
        if (fin == total) {
            overallStatus = Integer.valueOf(3).equals(currentStatus) ? 3 : 6;
        } else if (first == total) {
            overallStatus = 5;
        } else {
            overallStatus = 4;
        }
        jdbcTemplate.update("UPDATE bgxt_brxx SET ybzt = ? WHERE brxx_id = ?", overallStatus, brxxId);
        return overallStatus;
    }

    private Map<String, Object> validateInstrumentReviewResults(Integer brxxId, Integer sbDjid,
                                                                String stage, boolean confirmEmpty) {
        Set<Integer> routedItemIds = getRoutedItemIds(brxxId, sbDjid);
        int totalCount = routedItemIds.size();
        if (totalCount == 0) {
            return reviewFailure("当前仪器没有分配到检验项目，不能审核");
        }

        Set<Integer> completedItemIds = new HashSet<>();
        List<Map<String, Object>> resultRows = jdbcTemplate.queryForList(
                "SELECT f.xmid AS xmid, jg.jyjg AS result " +
                        "FROM bgxt_jyjg jg " +
                        "JOIN sys_jyxm_full f ON f.xmdm = jg.xmdm " +
                        "WHERE jg.brxx_id = ? ORDER BY jg.id",
                brxxId
        );
        for (Map<String, Object> row : resultRows) {
            Integer xmid = nullableInt(row.get("xmid"));
            if (xmid != null && !text(row.get("result")).isEmpty()) {
                completedItemIds.add(xmid);
            }
        }
        int emptyCount = 0;
        for (Integer xmid : routedItemIds) {
            if (!completedItemIds.contains(xmid)) {
                emptyCount++;
            }
        }

        String stageName = "FIRST".equals(stage) ? "初审" : "复审";
        if (emptyCount >= totalCount) {
            return reviewFailure("当前仪器全部检验结果为空，不能提交" + stageName);
        }
        if (emptyCount > 0 && !confirmEmpty) {
            return reviewFailure("当前仪器存在 " + emptyCount + " 项空结果，请确认后再提交" + stageName);
        }
        return null;
    }

    private Set<Integer> getRoutedItemIds(Integer brxxId, Integer sbDjid) {
        Set<Integer> itemIds = new HashSet<>();
        List<Map<String, Object>> routes = jdbcTemplate.queryForList(
                "SELECT project_type, project_id FROM bgxt_sample_instrument_route " +
                        "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED' ORDER BY id",
                brxxId, sbDjid
        );
        Set<Integer> comboIds = new HashSet<>();
        for (Map<String, Object> route : routes) {
            Integer projectId = nullableInt(route.get("project_id"));
            if (projectId == null) {
                continue;
            }
            if ("ITEM".equalsIgnoreCase(text(route.get("project_type")))) {
                itemIds.add(projectId);
            } else if ("COMBO".equalsIgnoreCase(text(route.get("project_type")))) {
                comboIds.add(projectId);
            }
        }
        if (!comboIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(comboIds.size(), "?"));
            List<Map<String, Object>> comboItems = jdbcTemplate.queryForList(
                    "SELECT xmid FROM bgxt_xmzh_mx WHERE zhid IN (" + placeholders + ")",
                    comboIds.toArray()
            );
            for (Map<String, Object> item : comboItems) {
                Integer xmid = nullableInt(item.get("xmid"));
                if (xmid != null) {
                    itemIds.add(xmid);
                }
            }
        }
        return itemIds;
    }
}
