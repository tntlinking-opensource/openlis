package com.lis.service;

import com.lis.enums.SampleProcessStatus;
import com.lis.mapper.BgxtInpatientApplicationMapper;
import com.lis.mapper.BgxtOutpatientSamplingMapper;
import com.lis.mapper.SysYbztMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Slf4j
public class OutpatientSamplingService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private BgxtOutpatientSamplingMapper outpatientSamplingMapper;

    @Autowired
    private BgxtInpatientApplicationMapper applicationMapper;

    @Autowired
    private SysYbztMapper sysYbztMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TubeMergeService tubeMergeService;

    @Autowired
    private SampleAcceptanceService sampleAcceptanceService;

    @Autowired
    private SampleProcessService sampleProcessService;

    public Map<String, Object> list(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        List<Map<String, Object>> rows = outpatientSamplingMapper.selectSamplingList(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "doctorCode"),
            text(query, "collectorCode"),
            text(query, "specimenType"),
            integer(query, "sampleStatus"),
            text(query, "patientKeyword"),
            text(query, "patientId"),
            text(query, "barcode"),
            bool(query, "includeInvalid")
        );

        Map<String, Object> result = pageResult(rows, query);
        result.put("statistics", loadStatistics(query));
        return result;
    }

    public List<Map<String, Object>> listSamplingItems(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        return outpatientSamplingMapper.selectSamplingItems(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "keyword"),
            text(query, "patientId"),
            text(query, "specimenType")
        );
    }

    @Transactional
    public Map<String, Object> syncFromInterfaceMirror() {
        int applicationRows = applicationMapper.upsertApplicationsFromInterfaceMirrorByVisitType("门诊");
        int insertedItems = applicationMapper.insertMissingItemsFromInterfaceMirrorByVisitType("门诊");
        int updatedItems = applicationMapper.updateExistingItemsFromInterfaceMirror("门诊");

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("applicationRows", applicationRows);
        result.put("insertedItems", insertedItems);
        result.put("updatedItems", updatedItems);
        if (applicationRows == 0 && insertedItems == 0 && updatedItems == 0) {
            result.put("message", "没有需要同步的新增或更新申请单");
        } else {
            result.put("message", "同步完成，共处理申请单 " + applicationRows
                + " 条，新增项目 " + insertedItems + " 条，更新项目 " + updatedItems + " 条");
        }
        return result;
    }

    @Transactional
    public Map<String, Object> sampleItems(List<Long> itemIds, Map<String, Object> payload) {
        if (itemIds == null || itemIds.isEmpty()) {
            throw new IllegalArgumentException("请选择需要采样的项目");
        }
        String placeholders = itemIds.stream().map(ignored -> "?").collect(java.util.stream.Collectors.joining(","));
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
            "SELECT i.id AS itemId, i.application_id AS applicationId, a.application_no AS applicationNo, " +
                "a.patient_name AS patientName, a.visit_type AS visitType " +
                "FROM bgxt_patient_application_item i " +
                "JOIN bgxt_patient_application a ON i.application_id = a.id " +
                "WHERE i.id IN (" + placeholders + ")",
            itemIds.toArray()
        );
        if (items.isEmpty()) {
            throw new IllegalArgumentException("未找到待采样项目");
        }
        Map<Long, List<Long>> grouped = new LinkedHashMap<>();
        for (Map<String, Object> item : items) {
            grouped.computeIfAbsent(longValue(item.get("applicationId")), ignored -> new ArrayList<>())
                .add(longValue(item.get("itemId")));
        }

        String collectorCode = firstText(payload, "collectorCode", "czydm", "samplerCode");
        String collectorName = firstText(payload, "collectorName", "czyxm", "samplerName");
        if (collectorCode == null) collectorCode = "admin";
        if (collectorName == null) collectorName = resolveOperatorName(collectorCode);
        LocalDateTime samplingTime = parseDateTime(payload.get("samplingTime"));
        if (samplingTime == null) samplingTime = LocalDateTime.now();
        String sampleSite = text(payload, "sampleSite");
        String remark = text(payload, "remark");
        String action = text(payload, "action");
        if (action == null) action = "sample-items";
        boolean autoSend = bool(payload, "autoSend") || bool(payload, "autoSendAndReceive");
        boolean autoReceive = bool(payload, "autoReceive") || bool(payload, "autoSendAndReceive");
        if (autoReceive) {
            autoSend = true;
        }

        List<Map<String, Object>> tubes = new ArrayList<>();
        for (Map.Entry<Long, List<Long>> entry : grouped.entrySet()) {
            List<Map<String, Object>> appItems = items.stream()
                .filter(item -> longValue(item.get("applicationId")) == entry.getKey().longValue())
                .collect(java.util.stream.Collectors.toList());
            String applicationNo = string(appItems.get(0).get("applicationNo"));
            Integer sampleId = ensurePendingSample(entry.getKey(), applicationNo);
            Integer sampleCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bgxt_brxx WHERE brxx_id = ? AND brlb = 1",
                Integer.class,
                sampleId
            );
            if (sampleCount == null || sampleCount == 0) {
                throw new IllegalArgumentException("Sample not found: " + sampleId);
            }
            outpatientSamplingMapper.markSampleSampled(sampleId, collectorCode);
            List<Map<String, Object>> generated = tubeMergeService.generateByTubeRules(
                sampleId, collectorCode, entry.getValue());
            for (Map<String, Object> tube : generated) {
                Integer tubeId = integer(tube, "sampleId");
                if (tubeId == null) {
                    continue;
                }
                outpatientSamplingMapper.upsertSamplingRecord(
                    tubeId,
                    text(tube, "barcode"),
                    1,
                    collectorCode,
                    collectorName,
                    samplingTime,
                    sampleSite,
                    action,
                    remark
                );
                sampleProcessService.mark(tubeId, SampleProcessStatus.COLLECTED, collectorCode,
                    collectorName, samplingTime, action);
                if (autoSend) {
                    sampleProcessService.mark(tubeId, SampleProcessStatus.SENT_OUT, collectorCode,
                        collectorName, samplingTime, "auto-send");
                }
                if (autoReceive) {
                    Map<String, Object> receivePayload = new LinkedHashMap<>();
                    receivePayload.put("barcode", tube.get("barcode"));
                    receivePayload.put("autoInstrument", bool(payload, "autoInstrument"));
                    receivePayload.put("instrumentId", integer(payload, "instrumentId"));
                    receivePayload.put("receiverCode", collectorCode);
                    receivePayload.put("receiverName", collectorName);
                    sampleAcceptanceService.receive(receivePayload);
                }
            }
            tubes.addAll(generated);
        }

        Map<String, Object> result = success("项目采样完成");
        result.put("tubeCount", tubes.size());
        result.put("tubes", tubes);
        return result;
    }

    /**
     * HIS 申请单同步只落申请单和申请项目，标本要等采样才产生。
     * 采样时先按申请单补一条待采样基础标本，再由 TubeMergeService 按分管规则克隆成正式标本。
     */
    private Integer ensurePendingSample(Long applicationId, String applicationNo) {
        Integer existing = jdbcTemplate.queryForList(
            "SELECT brxx_id FROM bgxt_brxx WHERE bgbh = ? " +
                "AND brlb = 1 AND COALESCE(sfbz, 0) = 0 " +
                "AND (brxx_tmh IS NULL OR TRIM(brxx_tmh) = '') " +
                "ORDER BY brxx_id DESC " +
                "LIMIT 1",
            Integer.class,
            applicationNo
        ).stream().findFirst().orElse(null);
        if (existing != null) {
            return existing;
        }

        Map<String, Object> application = jdbcTemplate.queryForMap(
            "SELECT patient_name, gender, age, patient_id, outpatient_no, inpatient_no, id_number, phone, " +
                "primary_diagnosis, application_time FROM bgxt_patient_application WHERE id = ? LIMIT 1",
            applicationId
        );
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
            "SELECT project_name, specimen_type FROM bgxt_patient_application_item " +
                "WHERE application_id = ? ORDER BY id",
            applicationId
        );
        String projectNames = items.stream()
            .map(item -> string(item.get("project_name")))
            .filter(Objects::nonNull)
            .collect(java.util.stream.Collectors.joining("、"));

        String specimenType = items.isEmpty() ? null : string(items.get(0).get("specimen_type"));
        Integer specimenCode = null;
        if (specimenType != null && !specimenType.trim().isEmpty()) {
            List<Integer> codes = jdbcTemplate.queryForList(
                "SELECT bm FROM sys_bbzl_dict WHERE bmsm = ? LIMIT 1",
                Integer.class,
                specimenType
            );
            if (!codes.isEmpty()) {
                specimenCode = codes.get(0);
            }
        }

        String gender = string(application.get("gender"));
        Integer sex = null;
        if ("男".equals(gender) || "1".equals(gender) || "M".equalsIgnoreCase(gender)) {
            sex = 1;
        } else if ("女".equals(gender) || "2".equals(gender) || "F".equalsIgnoreCase(gender)) {
            sex = 2;
        }

        String age = string(application.get("age"));
        String ageUnit = "1";
        if (age != null && age.contains("月")) {
            ageUnit = "2";
        } else if (age != null && age.contains("天")) {
            ageUnit = "3";
        }

        String patientNo = string(application.get("patient_id"));
        if (patientNo == null || patientNo.trim().isEmpty()) {
            patientNo = string(application.get("id_number"));
        }
        if (patientNo == null || patientNo.trim().isEmpty()) {
            patientNo = string(application.get("outpatient_no"));
        }
        if (patientNo == null || patientNo.trim().isEmpty()) {
            patientNo = string(application.get("inpatient_no"));
        }

        Object applicationTime = application.get("application_time");
        if (applicationTime == null) {
            applicationTime = LocalDateTime.now();
        }

        jdbcTemplate.update(
            "INSERT INTO bgxt_brxx (brbh, brxm, brxb, brnl, nllx, brlb, syqk, bbzl, ybzt, jyrq, sfbz, " +
                "lczd, zjhm, lxfs, bgbh, bgmc, czrq) " +
                "VALUES (?, ?, ?, ?, ?, 1, 0, ?, 0, ?, 0, ?, ?, ?, ?, ?, NOW())",
            patientNo,
            string(application.get("patient_name")),
            sex,
            age,
            ageUnit,
            specimenCode,
            applicationTime,
            string(application.get("primary_diagnosis")),
            string(application.get("id_number")),
            string(application.get("phone")),
            applicationNo,
            projectNames
        );

        return jdbcTemplate.queryForList(
            "SELECT brxx_id FROM bgxt_brxx WHERE bgbh = ? ORDER BY brxx_id DESC LIMIT 1",
            Integer.class,
            applicationNo
        ).stream().findFirst().orElse(null);
    }

    public Map<String, Object> scan(String barcode) {
        if (barcode == null || barcode.trim().isEmpty()) {
            throw new IllegalArgumentException("条码号不能为空");
        }
        Map<String, Object> sample = outpatientSamplingMapper.selectByBarcode(barcode.trim());
        if (sample == null) {
            sample = outpatientSamplingMapper.selectByKeyword(barcode.trim());
        }
        if (sample == null) {
            throw new IllegalArgumentException("未找到该条码对应的门诊样本");
        }
        Map<String, Object> result = success("已识别人工门诊样本");
        result.put("sample", sample);
        return result;
    }

    @Transactional
    public Map<String, Object> markSampled(List<Integer> sampleIds, Map<String, Object> payload) {
        if (sampleIds == null || sampleIds.isEmpty()) {
            throw new IllegalArgumentException("请选择需要采样登记的标本");
        }

        String collectorCode = firstText(payload, "collectorCode", "czydm", "samplerCode");
        String collectorName = firstText(payload, "collectorName", "czyxm", "samplerName");
        if (collectorCode == null || collectorCode.trim().isEmpty()) {
            collectorCode = "admin";
        }
        if (collectorName == null || collectorName.trim().isEmpty()) {
            collectorName = resolveOperatorName(collectorCode);
        }

        LocalDateTime samplingTime = parseDateTime(payload.get("samplingTime"));
        if (samplingTime == null) {
            samplingTime = LocalDateTime.now();
        }
        String sampleSite = text(payload, "sampleSite");
        String remark = text(payload, "remark");
        String action = text(payload, "action");
        if (action == null) {
            action = "采样登记";
        }
        boolean autoSend = bool(payload, "autoSend") || bool(payload, "autoSendAndReceive");
        boolean autoReceive = bool(payload, "autoReceive") || bool(payload, "autoSendAndReceive");
        if (autoReceive) {
            autoSend = true;
        }

        int successCount = 0;
        List<String> errors = new ArrayList<>();
        for (Integer sampleId : new LinkedHashSet<>(sampleIds)) {
            Map<String, Object> sample = outpatientSamplingMapper.selectBySampleId(sampleId);
            if (sample == null) {
                errors.add("样本ID " + sampleId + " 不存在或不是门诊样本");
                continue;
            }
            if (integer(sample, "invalidFlag") != null && integer(sample, "invalidFlag") == 1) {
                errors.add("样本ID " + sampleId + " 已作废");
                continue;
            }

            Integer oldStatus = integer(sample, "sampleStatus");
            if (oldStatus != null && oldStatus != 0) {
                errors.add("样本ID " + sampleId + " 当前状态不允许重复采样登记");
                continue;
            }

            int rows = outpatientSamplingMapper.markSampleSampled(sampleId, collectorCode);
            if (rows <= 0) {
                errors.add("样本ID " + sampleId + " 采样登记失败");
                continue;
            }
            String sampleBarcode = text(sample, "barcode");
            List<Map<String, Object>> tubes;
            if (sampleBarcode != null && !sampleBarcode.trim().isEmpty()) {
                Map<String, Object> currentTube = new LinkedHashMap<>();
                currentTube.put("sampleId", sampleId);
                currentTube.put("barcode", sampleBarcode);
                tubes = Collections.singletonList(currentTube);
            } else {
                tubes = tubeMergeService.generateByTubeRules(sampleId, collectorCode);
            }
            boolean processed = false;
            for (Map<String, Object> tube : tubes) {
                Integer tubeId = integer(tube, "sampleId");
                if (tubeId == null) {
                    continue;
                }
                outpatientSamplingMapper.upsertSamplingRecord(
                    tubeId,
                    text(tube, "barcode"),
                    1,
                    collectorCode,
                    collectorName,
                    samplingTime,
                    sampleSite,
                    action,
                    remark
                );
                sampleProcessService.mark(tubeId, SampleProcessStatus.COLLECTED, collectorCode,
                    collectorName, samplingTime, action);
                if (autoSend) {
                    sampleProcessService.mark(tubeId, SampleProcessStatus.SENT_OUT, collectorCode,
                        collectorName, samplingTime, "采样后自动送出");
                }
                try {
                    sysYbztMapper.insertLog(tubeId, oldStatus, 1, collectorCode);
                } catch (Exception e) {
                    log.debug("记录门诊采样状态失败: sampleId={}, error={}", tubeId, e.getMessage());
                }
                if (autoReceive) {
                    Map<String, Object> receivePayload = new LinkedHashMap<>();
                    receivePayload.put("barcode", tube.get("barcode"));
                    receivePayload.put("autoInstrument", bool(payload, "autoInstrument"));
                    receivePayload.put("instrumentId", integer(payload, "instrumentId"));
                    receivePayload.put("receiverCode", collectorCode);
                    receivePayload.put("receiverName", collectorName);
                    sampleAcceptanceService.receive(receivePayload);
                }
                processed = true;
            }
            if (!processed) {
                errors.add("样本ID " + sampleId + " 未生成可采样的试管");
                continue;
            }
            successCount++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", successCount > 0);
        result.put("successCount", successCount);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put("message", "采样登记完成：成功 " + successCount + " 条，失败 " + errors.size() + " 条");
        return result;
    }

    @Transactional
    public Map<String, Object> dispatch(List<Integer> sampleIds, Map<String, Object> payload) {
        if (sampleIds == null || sampleIds.isEmpty()) {
            throw new IllegalArgumentException("请选择需要送出的标本");
        }

        String operatorCode = firstText(payload, "operatorCode", "collectorCode", "czydm");
        String operatorName = firstText(payload, "operatorName", "collectorName", "czyxm");
        if (operatorCode == null) operatorCode = "admin";
        if (operatorName == null) operatorName = resolveOperatorName(operatorCode);

        LocalDateTime dispatchTime = parseDateTime(payload.get("dispatchTime"));
        if (dispatchTime == null) dispatchTime = parseDateTime(payload.get("samplingTime"));
        if (dispatchTime == null) dispatchTime = LocalDateTime.now();
        String remark = text(payload, "remark");

        int successCount = 0;
        List<String> errors = new ArrayList<>();
        for (Integer sampleId : new LinkedHashSet<>(sampleIds)) {
            Map<String, Object> sample = outpatientSamplingMapper.selectBySampleId(sampleId);
            if (sample == null) {
                errors.add("标本ID " + sampleId + " 不存在");
                continue;
            }
            Integer oldStatus = integer(sample, "sampleStatus");
            if (oldStatus == null || oldStatus < 1) {
                errors.add("标本ID " + sampleId + " 尚未采集，不能送出");
                continue;
            }
            if (oldStatus >= 2) {
                errors.add("标本ID " + sampleId + " 已送出或已进入后续流程，不能重复送出");
                continue;
            }

            outpatientSamplingMapper.upsertSamplingRecord(
                sampleId,
                text(sample, "barcode"),
                2,
                text(sample, "collectorCode"),
                text(sample, "collectorName"),
                parseDateTime(sample.get("samplingTime")),
                text(sample, "sampleSite"),
                "标本送出",
                remark == null ? text(sample, "remark") : remark
            );
            sampleProcessService.mark(sampleId, SampleProcessStatus.SENT_OUT,
                operatorCode, operatorName, dispatchTime, remark);
            successCount++;
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", successCount > 0);
        result.put("successCount", successCount);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put("message", "标本送出完成：成功 " + successCount + " 条，失败 " + errors.size() + " 条");
        return result;
    }

    @Transactional
    public Map<String, Object> modifyRegistration(Integer sampleId, Map<String, Object> payload) {
        Map<String, Object> sample = outpatientSamplingMapper.selectBySampleId(sampleId);
        if (sample == null) {
            throw new IllegalArgumentException("门诊样本不存在");
        }
        Integer oldStatus = integer(sample, "sampleStatus");
        if (oldStatus != null && oldStatus >= 3) {
            throw new IllegalArgumentException("标本已核收，不能修改采样登记");
        }

        String collectorCode = firstText(payload, "collectorCode", "czydm");
        String collectorName = firstText(payload, "collectorName", "czyxm");
        if (collectorName == null && collectorCode != null) {
            collectorName = resolveOperatorName(collectorCode);
        }
        LocalDateTime samplingTime = parseDateTime(payload.get("samplingTime"));
        outpatientSamplingMapper.upsertSamplingRecord(
            sampleId,
            text(sample, "barcode"),
            oldStatus == null || oldStatus < 1 ? 1 : oldStatus,
            collectorCode,
            collectorName,
            samplingTime,
            text(payload, "sampleSite"),
            "修改登记",
            text(payload, "remark")
        );
        sampleProcessService.markIfAbsent(sampleId, SampleProcessStatus.COLLECTED, collectorCode,
            collectorName, samplingTime, "修改采样登记");
        return success("采样登记信息已修改");
    }

    public Map<String, Object> details(Integer sampleId) {
        Map<String, Object> sample = outpatientSamplingMapper.selectBySampleId(sampleId);
        if (sample == null) {
            throw new IllegalArgumentException("门诊样本不存在");
        }
        Map<String, Object> result = success("加载成功");
        result.put("sample", sample);
        result.put("orders", outpatientSamplingMapper.selectOrderDetails(sampleId));
        result.put("processes", loadProcessHistory(sampleId, sample));
        result.put("standards", outpatientSamplingMapper.selectCollectionStandards(sampleId));
        return result;
    }

    private List<Map<String, Object>> loadProcessHistory(Integer sampleId, Map<String, Object> sample) {
        Map<Integer, Map<String, Object>> processByCode = new LinkedHashMap<>();
        for (Map<String, Object> process : selectLegacyProcesses(sample)) {
            Integer code = integer(process, "processCode");
            if (code != null) {
                processByCode.put(code, process);
            }
        }

        String operatorCode = text(sample, "collectorCode");
        String operatorName = text(sample, "collectorName");
        addFallbackProcess(processByCode, 0, SampleProcessStatus.BARCODE_PRINTED.getDesc(),
            text(sample, "applicationTime"), operatorCode, operatorName);
        addFallbackProcess(processByCode, 1, SampleProcessStatus.COLLECTED.getDesc(),
            firstText(sample, "samplingTime", "applicationTime"), operatorCode, operatorName);

        for (Map<String, Object> process : sampleProcessService.list(sampleId)) {
            Integer code = integer(process, "processCode");
            if (code != null) {
                processByCode.put(code, process);
            }
        }

        List<Map<String, Object>> result = new ArrayList<>(processByCode.values());
        result.sort((left, right) -> {
            String leftTime = string(left.get("operateTime"));
            String rightTime = string(right.get("operateTime"));
            int timeCompare = (leftTime == null ? "" : leftTime)
                .compareTo(rightTime == null ? "" : rightTime);
            if (timeCompare != 0) {
                return timeCompare;
            }
            int leftCode = number(left.get("processCode"), 0);
            int rightCode = number(right.get("processCode"), 0);
            return Integer.compare(leftCode, rightCode);
        });
        return result;
    }

    private List<Map<String, Object>> selectLegacyProcesses(Map<String, Object> sample) {
        String operatorCode = text(sample, "collectorCode");
        String samplingTime = text(sample, "samplingTime");
        if (samplingTime == null) {
            return Collections.emptyList();
        }
        return jdbcTemplate.queryForList(
            "SELECT p.process_code AS processCode, p.process_name AS processName, " +
                "p.operator_code AS operatorCode, " +
                "COALESCE(NULLIF(p.operator_name, ''), c.czyxm, p.operator_code) AS operatorName, " +
                "DATE_FORMAT(p.operate_time, '%Y-%m-%d %H:%i:%s') AS operateTime, " +
                "COALESCE(p.remark, '') AS remark " +
                "FROM bgxt_sample_process p " +
                "LEFT JOIN bgxt_brxx b ON b.brxx_id = p.brxx_id " +
                "LEFT JOIN sys_czydm c ON CONVERT(p.operator_code USING utf8mb4) COLLATE utf8mb4_unicode_ci " +
                "= CONVERT(c.czydm USING utf8mb4) COLLATE utf8mb4_unicode_ci " +
                "WHERE b.brxx_id IS NULL " +
                "AND COALESCE(p.operator_code, '') = COALESCE(?, '') " +
                "AND p.operate_time BETWEEN DATE_SUB(STR_TO_DATE(?, '%Y-%m-%d %H:%i:%s'), INTERVAL 120 SECOND) " +
                "AND DATE_ADD(STR_TO_DATE(?, '%Y-%m-%d %H:%i:%s'), INTERVAL 120 SECOND) " +
                "ORDER BY p.operate_time, p.process_code",
            operatorCode, samplingTime, samplingTime
        );
    }

    private void addFallbackProcess(Map<Integer, Map<String, Object>> processByCode,
                                    Integer code, String processName, String operateTime,
                                    String operatorCode, String operatorName) {
        if (code == null || operateTime == null || processByCode.containsKey(code)) {
            return;
        }
        Map<String, Object> process = new LinkedHashMap<>();
        process.put("processCode", code);
        process.put("processName", processName);
        process.put("operatorCode", operatorCode);
        process.put("operatorName", operatorName == null ? operatorCode : operatorName);
        process.put("operateTime", operateTime);
        process.put("remark", "");
        processByCode.put(code, process);
    }

    public Map<String, Object> getOptions() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("departments", outpatientSamplingMapper.selectDepartmentOptions());
        result.put("doctors", outpatientSamplingMapper.selectDoctorOptions());
        result.put("collectors", outpatientSamplingMapper.selectCollectorOptions());
        result.put("specimenTypes", outpatientSamplingMapper.selectSpecimenTypeOptions());
        result.put("statuses", Arrays.asList(
            option(0, SampleProcessStatus.BARCODE_PRINTED.getDesc()),
            option(1, SampleProcessStatus.COLLECTED.getDesc()),
            option(2, SampleProcessStatus.SENT_OUT.getDesc()),
            option(3, SampleProcessStatus.RECEIVED.getDesc()),
            option(4, SampleProcessStatus.TESTING.getDesc()),
            option(5, SampleProcessStatus.FIRST_REVIEWED.getDesc()),
            option(6, SampleProcessStatus.FINAL_REVIEWED.getDesc()),
            option(7, SampleProcessStatus.REPORT_PRINTED.getDesc()),
            option(9, SampleProcessStatus.REJECTED.getDesc())
        ));
        return result;
    }

    private Map<String, Object> loadStatistics(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        List<Map<String, Object>> rows = outpatientSamplingMapper.selectStatusCounts(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "doctorCode"),
            text(query, "collectorCode"),
            text(query, "specimenType"),
            text(query, "patientKeyword"),
            text(query, "patientId"),
            text(query, "barcode"),
            bool(query, "includeInvalid")
        );
        Map<Integer, Long> counts = new HashMap<>();
        for (Map<String, Object> row : rows) {
            counts.put(number(row.get("sampleStatus"), 0), longValue(row.get("total")));
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("pending", counts.getOrDefault(0, 0L));
        result.put("collected", counts.getOrDefault(1, 0L));
        result.put("sentOut", counts.getOrDefault(2, 0L));
        result.put("received", counts.getOrDefault(3, 0L));
        result.put("testing", counts.getOrDefault(4, 0L));
        result.put("firstReviewed", counts.getOrDefault(5, 0L));
        result.put("finalReviewed", counts.getOrDefault(6, 0L));
        result.put("reportPrinted", counts.getOrDefault(7, 0L));
        return result;
    }

    private DateRange resolveDateRange(Map<String, Object> query) {
        String beginDate = text(query, "beginDate");
        String endDate = text(query, "endDate");
        if (beginDate == null) {
            beginDate = LocalDate.now().format(DATE_FORMATTER);
        }
        if (endDate == null) {
            endDate = LocalDate.now().format(DATE_FORMATTER);
        }
        return new DateRange(beginDate, endDate);
    }

    private Map<String, Object> pageResult(List<Map<String, Object>> rows, Map<String, Object> query) {
        int pageNum = Math.max(1, Optional.ofNullable(integer(query, "pageNum")).orElse(1));
        int pageSize = Math.min(500, Math.max(1, Optional.ofNullable(integer(query, "pageSize")).orElse(200)));
        int fromIndex = Math.min(rows.size(), (pageNum - 1) * pageSize);
        int toIndex = Math.min(rows.size(), fromIndex + pageSize);
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("data", rows.subList(fromIndex, toIndex));
        result.put("total", rows.size());
        result.put("pageNum", pageNum);
        result.put("pageSize", pageSize);
        result.put("success", true);
        return result;
    }

    private String resolveOperatorName(String operatorCode) {
        List<String> names = jdbcTemplate.queryForList(
            "SELECT czyxm FROM sys_czydm WHERE czydm = ? LIMIT 1",
            String.class,
            operatorCode
        );
        return names.isEmpty() ? operatorCode : names.get(0);
    }

    private Map<String, Object> option(Object value, String label) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("value", value);
        result.put("label", label);
        return result;
    }

    private Map<String, Object> success(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }

    private String text(Map<String, Object> source, String key) {
        if (source == null || source.get(key) == null) {
            return null;
        }
        String value = String.valueOf(source.get(key)).trim();
        return value.isEmpty() ? null : value;
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String firstText(Map<String, Object> source, String... keys) {
        if (source == null) {
            return null;
        }
        for (String key : keys) {
            String value = text(source, key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private Integer integer(Map<String, Object> source, String key) {
        if (source == null || source.get(key) == null) {
            return null;
        }
        Object value = source.get(key);
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Boolean bool(Map<String, Object> source, String key) {
        if (source == null || source.get(key) == null) {
            return false;
        }
        Object value = source.get(key);
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        String text = String.valueOf(value);
        return "true".equalsIgnoreCase(text) || "1".equals(text);
    }

    private int number(Object value, int defaultValue) {
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ignored) {
            return defaultValue;
        }
    }

    private long longValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ignored) {
            return 0L;
        }
    }

    private LocalDateTime parseDateTime(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof LocalDateTime) {
            return (LocalDateTime) value;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDateTime.parse(text.replace(" ", "T"));
        } catch (Exception ignored) {
        }
        try {
            return LocalDate.parse(text, DATE_FORMATTER).atStartOfDay();
        } catch (Exception ignored) {
            return null;
        }
    }

    private static class DateRange {
        private final String beginDate;
        private final String endDate;

        private DateRange(String beginDate, String endDate) {
            this.beginDate = beginDate;
            this.endDate = endDate;
        }
    }
}
