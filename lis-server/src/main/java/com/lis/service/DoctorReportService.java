package com.lis.service;

import com.lis.mapper.DoctorReportMapper;
import com.lis.mapper.ReportReviewMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class DoctorReportService {

    @Autowired
    private DoctorReportMapper doctorReportMapper;

    @Autowired
    private ReportReviewMapper reportReviewMapper;

    @Autowired
    private SampleService sampleService;

    @Autowired
    private TemplateRenderService templateRenderService;

    public Map<String, Object> patients(Map<String, Object> request) {
        Map<String, Object> query = normalizeQuery(request);
        int page = positiveInt(query.get("page"), 1);
        int pageSize = Math.min(positiveInt(query.get("pageSize"), 20), 100);
        query.put("limit", pageSize);
        query.put("offset", (page - 1) * pageSize);

        List<Map<String, Object>> records = doctorReportMapper.selectPatients(query);
        Integer total = doctorReportMapper.countPatients(query);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", records == null ? Collections.emptyList() : records);
        result.put("total", total == null ? 0 : total);
        result.put("page", page);
        result.put("pageSize", pageSize);
        return result;
    }

    public Map<String, Object> reports(Map<String, Object> request) {
        Map<String, Object> query = normalizeQuery(request);
        String patientKey = text(query.get("patientKey"));
        List<Map<String, Object>> records = patientKey.isEmpty()
                ? Collections.emptyList()
                : doctorReportMapper.selectPatientReports(query);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("records", records == null ? Collections.emptyList() : records);
        result.put("total", records == null ? 0 : records.size());
        return result;
    }

    public Map<String, Object> results(Integer reportId, Integer page, Integer pageSize) {
        Map<String, Object> result = new LinkedHashMap<>();
        Map<String, Object> detail = reportReviewMapper.selectReviewDetail(reportId);
        if (detail == null) {
            result.put("success", false);
            result.put("notFound", true);
            result.put("message", "报告不存在");
            return result;
        }

        int currentPage = page == null || page < 1 ? 1 : page;
        int size = pageSize == null || pageSize < 1 ? 100 : Math.min(pageSize, 500);
        int statusCode = numberValue(detail.get("statusCode"));
        boolean reviewed = statusCode == 3 || statusCode == 6;

        List<Map<String, Object>> records = Collections.emptyList();
        int total = 0;
        if (reviewed) {
            int offset = (currentPage - 1) * size;
            records = reportReviewMapper.selectReviewResults(reportId, size, offset);
            Integer count = reportReviewMapper.countReviewResults(reportId);
            total = count == null ? 0 : count;
        }

        result.put("success", true);
        result.put("locked", !reviewed);
        result.put("watermark", !reviewed);
        result.put("message", reviewed ? "" : "报告尚未完成复审，结果暂不可查看");
        result.put("detail", detail);
        result.put("records", records == null ? Collections.emptyList() : records);
        result.put("total", total);
        result.put("allEmpty", reviewed && total == 0);
        result.put("page", currentPage);
        result.put("pageSize", size);
        return result;
    }

    public Map<String, Object> preview(Integer reportId) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (reportId == null) {
            result.put("success", false);
            result.put("notFound", true);
            result.put("message", "报告不存在");
            return result;
        }

        Map<String, Object> detail = reportReviewMapper.selectReviewDetail(reportId);
        if (detail == null) {
            result.put("success", false);
            result.put("notFound", true);
            result.put("message", "报告不存在");
            return result;
        }

        int statusCode = numberValue(detail.get("statusCode"));
        boolean reviewed = statusCode == 3 || statusCode == 6;

        Map<String, Object> reportData = sampleService.getReportData(reportId);
        if (reportData == null) {
            result.put("success", false);
            result.put("notFound", true);
            result.put("message", "报告不存在");
            return result;
        }

        if (!reviewed) {
            reportData.put("results", Collections.emptyList());
            reportData.put("chartImage", "");
            reportData.put("chartWbc", "");
            reportData.put("chartRbc", "");
            reportData.put("chartPlt", "");
        }

        String html = templateRenderService.renderReport(null, reportData);
        result.put("success", true);
        result.put("locked", !reviewed);
        result.put("watermark", !reviewed);
        result.put("reviewed", reviewed);
        result.put("html", html == null ? "" : html);
        result.put("message", reviewed ? "" : "报告尚未完成复审，结果暂不可查看");
        return result;
    }

    public Map<String, Object> options() {
        List<String> departments = doctorReportMapper.selectDepartments();
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("departments", departments == null ? Collections.emptyList() : departments);
        return result;
    }

    public Map<String, Object> hisReportByOrderItem(String patientId, String orderItemNo,
                                                    Integer page, Integer pageSize) {
        String normalizedPatientId = text(patientId);
        String normalizedOrderItemNo = text(orderItemNo);
        if (normalizedPatientId.isEmpty() || normalizedOrderItemNo.isEmpty()) {
            return hisFailure("PARAM_ERROR", "患者ID和申请单明细号不能为空");
        }

        Map<String, Object> header = doctorReportMapper.selectHisReportByOrderItem(
                normalizedPatientId, normalizedOrderItemNo);
        if (header == null) {
            return hisFailure("REPORT_NOT_FOUND", "未找到对应的检验报告");
        }

        int reportId = numberValue(header.get("id"));
        boolean reviewed = numberValue(header.get("reviewed")) == 1;
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", true);
        response.put("code", reviewed ? "OK" : "REPORT_NOT_REVIEWED");
        response.put("message", reviewed ? "" : "报告尚未完成复审，检验结果暂不可查看");
        response.put("reviewed", reviewed);
        response.put("patient", toHisPatient(header));
        response.put("report", toHisReport(header));

        if (!reviewed) {
            response.put("detail", Collections.emptyMap());
            response.put("results", Collections.emptyList());
            response.put("total", 0);
            response.put("page", 1);
            response.put("pageSize", 0);
            return response;
        }

        int currentPage = positiveInt(page, 1);
        int size = Math.min(positiveInt(pageSize, 500), 500);
        Map<String, Object> result = results(reportId, currentPage, size);
        int offset = (currentPage - 1) * size;
        List<Map<String, Object>> publishedResults = doctorReportMapper.selectHisPublishedResults(
                normalizedPatientId, normalizedOrderItemNo, reportId, size, offset);
        Integer publishedTotal = doctorReportMapper.countHisPublishedResults(
                normalizedPatientId, normalizedOrderItemNo, reportId);
        response.put("detail", result.get("detail"));
        response.put("results", publishedResults == null ? Collections.emptyList() : publishedResults);
        response.put("total", publishedTotal == null ? 0 : publishedTotal);
        response.put("page", currentPage);
        response.put("pageSize", size);
        return response;
    }

    private Map<String, Object> normalizeQuery(Map<String, Object> request) {
        Map<String, Object> source = request == null ? Collections.emptyMap() : request;
        Map<String, Object> query = new LinkedHashMap<>();
        query.put("patientKey", text(source.get("patientKey")));
        query.put("keyword", text(source.get("keyword")));
        query.put("department", text(source.get("department")));
        query.put("patientType", text(source.get("patientType")));
        query.put("reviewStatus", text(source.get("reviewStatus")));
        query.put("startDate", text(source.get("startDate")));
        query.put("endDate", text(source.get("endDate")));
        query.put("page", positiveInt(source.get("page"), 1));
        query.put("pageSize", positiveInt(source.get("pageSize"), 20));
        return query;
    }

    private Map<String, Object> toHisPatient(Map<String, Object> header) {
        Map<String, Object> patient = new LinkedHashMap<>();
        String patientNo = text(header.get("patientNo"));
        patient.put("patientKey", patientNo.isEmpty() ? "" : "PID:" + patientNo);
        patient.put("patientNo", patientNo);
        patient.put("patientName", text(header.get("patientName")));
        patient.put("sex", text(header.get("sex")));
        patient.put("age", text(header.get("age")));
        patient.put("ageUnit", text(header.get("ageUnit")));
        patient.put("patientType", text(header.get("patientType")));
        patient.put("department", text(header.get("department")));
        return patient;
    }

    private Map<String, Object> toHisReport(Map<String, Object> header) {
        Map<String, Object> report = new LinkedHashMap<>();
        report.put("id", numberValue(header.get("id")));
        report.put("reportNo", text(header.get("reportNo")));
        report.put("applicationNo", text(header.get("applicationNo")));
        report.put("orderItemNo", text(header.get("orderItemNo")));
        report.put("comboCode", text(header.get("comboCode")));
        report.put("comboName", text(header.get("comboName")));
        report.put("patientNo", text(header.get("patientNo")));
        report.put("patientName", text(header.get("patientName")));
        report.put("sex", text(header.get("sex")));
        report.put("age", text(header.get("age")));
        report.put("ageUnit", text(header.get("ageUnit")));
        report.put("patientType", text(header.get("patientType")));
        report.put("barcode", text(header.get("barcode")));
        report.put("sampleNo", text(header.get("sampleNo")));
        report.put("projectName", text(header.get("projectName")));
        report.put("department", text(header.get("department")));
        report.put("instrumentName", text(header.get("instrumentName")));
        report.put("sampleType", text(header.get("sampleType")));
        report.put("testTime", text(header.get("testTime")));
        report.put("reportTime", text(header.get("reportTime")));
        report.put("statusCode", numberValue(header.get("statusCode")));
        report.put("status", text(header.get("status")));
        report.put("reviewed", numberValue(header.get("reviewed")) == 1);
        return report;
    }

    private Map<String, Object> hisFailure(String code, String message) {
        Map<String, Object> response = new LinkedHashMap<>();
        response.put("success", false);
        response.put("code", code);
        response.put("message", message);
        response.put("reviewed", false);
        response.put("patient", Collections.emptyMap());
        response.put("report", Collections.emptyMap());
        response.put("detail", Collections.emptyMap());
        response.put("results", Collections.emptyList());
        response.put("total", 0);
        response.put("page", 1);
        response.put("pageSize", 0);
        return response;
    }

    private int positiveInt(Object value, int fallback) {
        int parsed = numberValue(value);
        return parsed > 0 ? parsed : fallback;
    }

    private int numberValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        if (value == null) {
            return 0;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return 0;
        }
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }
}
