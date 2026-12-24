package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.BgxtBrxx;
import com.lis.entity.BgxtInpatientApplication;
import com.lis.enums.SampleProcessStatus;
import com.lis.mapper.BgxtBrxxMapper;
import com.lis.mapper.BgxtInpatientApplicationMapper;
import com.lis.mapper.BgxtOutpatientSamplingMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.EmptyResultDataAccessException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class InpatientSamplingService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final DateTimeFormatter BARCODE_DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyyMMdd");
    private static final List<String> DEFAULT_SYNC_PROCEDURES = Arrays.asList(
        "his_sync_inpatient_applications",
        "sys_in_config"
    );

    @Autowired
    private BgxtInpatientApplicationMapper applicationMapper;

    @Autowired
    private BgxtBrxxMapper brxxMapper;

    @Autowired
    private BgxtOutpatientSamplingMapper outpatientSamplingMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private TubeMergeService tubeMergeService;

    @Autowired
    private SampleProcessService sampleProcessService;

    public Map<String, Object> listApplications(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        List<Map<String, Object>> rows = applicationMapper.selectApplicationList(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "doctorCode"),
            text(query, "specimenTypeCode"),
            text(query, "patientKeyword"),
            text(query, "patientId"),
            bool(query, "showInvalid")
        );
        return pageResult(rows, query);
    }

    public Map<String, Object> listSamplingApplications(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        List<Map<String, Object>> rows = applicationMapper.selectInpatientSampleList(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "doctorCode"),
            text(query, "samplerCode"),
            firstText(query, "specimenType", "specimenTypeCode"),
            integer(query, "sampleStatus"),
            text(query, "patientKeyword"),
            text(query, "patientId")
        );

        Map<String, Object> result = pageResult(rows, query);
        result.put("statistics", loadStatusStatistics(query));
        return result;
    }

    public List<Map<String, Object>> listSamplingItems(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        return applicationMapper.selectSamplingItems(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "doctorCode"),
            firstText(query, "specimenType", "specimenTypeCode"),
            firstText(query, "patientKeyword", "keyword"),
            text(query, "patientId")
        );
    }

    @Transactional
    public Map<String, Object> sampleItems(List<Long> itemIds, Map<String, Object> payload) {
        return processItems(itemIds, payload, true);
    }

    @Transactional
    public Map<String, Object> prepareBarcodes(List<Long> itemIds, Map<String, Object> payload) {
        return processItems(itemIds, payload, false);
    }

    private Map<String, Object> processItems(List<Long> itemIds, Map<String, Object> payload, boolean sampled) {
        if (itemIds == null || itemIds.isEmpty()) {
            throw new IllegalArgumentException("请选择需要采样的项目");
        }
        String placeholders = itemIds.stream().map(ignored -> "?").collect(Collectors.joining(","));
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
            "SELECT i.id AS itemId, i.application_id AS applicationId, a.application_no AS applicationNo " +
                "FROM bgxt_patient_application_item i " +
                "JOIN bgxt_patient_application a ON i.application_id = a.id " +
                "WHERE a.visit_type = '住院' AND i.id IN (" + placeholders + ")",
            itemIds.toArray()
        );
        if (items.isEmpty()) {
            throw new IllegalArgumentException("未找到待采样住院项目");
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
        String action = defaultText(text(payload, "action"), "住院项目采样");
        boolean autoSend = bool(payload, "autoSend");

        List<Map<String, Object>> tubes = new ArrayList<>();
        for (Map.Entry<Long, List<Long>> entry : grouped.entrySet()) {
            String applicationNo = null;
            for (Map<String, Object> item : items) {
                if (longValue(item.get("applicationId")) == entry.getKey()) {
                    applicationNo = text(item, "applicationNo");
                    break;
                }
            }
            if (applicationNo == null || applicationNo.trim().isEmpty()) {
                applicationNo = jdbcTemplate.queryForObject(
                    "SELECT application_no FROM bgxt_patient_application WHERE id = ?",
                    String.class,
                    entry.getKey()
                );
            }
            Integer sampleId = ensurePendingSample(entry.getKey(), applicationNo);
            Map<String, Object> sample = applicationMapper.selectInpatientSampleById(sampleId);
            if (sample == null) {
                BgxtBrxx pending = brxxMapper.selectById(sampleId);
                if (pending == null || pending.getBrlb() == null || pending.getBrlb() != 2) {
                    throw new IllegalArgumentException("住院待采样样本不存在：" + sampleId);
                }
            }
            if (sampled) {
                applicationMapper.markInpatientSampleSampled(sampleId, collectorCode);
            }
            List<Map<String, Object>> generated = tubeMergeService.generateByTubeRules(
                sampleId, collectorCode, entry.getValue(), sampled);
            for (Map<String, Object> tube : generated) {
                Integer tubeId = integer(tube, "sampleId");
                if (tubeId == null) {
                    continue;
                }
                if (!sampled) {
                    continue;
                }
                String barcode = text(tube, "barcode");
                outpatientSamplingMapper.upsertSamplingRecord(
                    tubeId,
                    barcode,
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
                    outpatientSamplingMapper.upsertSamplingRecord(
                        tubeId,
                        barcode,
                        2,
                        collectorCode,
                        collectorName,
                        samplingTime,
                        sampleSite,
                        "采样后自动送出",
                        remark
                    );
                    sampleProcessService.mark(tubeId, SampleProcessStatus.SENT_OUT, collectorCode,
                        collectorName, samplingTime, "采样后自动送出");
                    updateApplicationStatusBySampleId(tubeId, 2);
                } else {
                    updateApplicationStatusBySampleId(tubeId, 1);
                }
            }
            if (!sampled) {
                for (Long itemId : entry.getValue()) {
                    jdbcTemplate.update(
                        "UPDATE bgxt_patient_application_item SET status_code = ? WHERE id = ?",
                        "\u5df2\u5206\u7ba1",
                        itemId
                    );
                }
            }
            tubes.addAll(generated);
        }

        Map<String, Object> result = success(sampled ? "住院项目采样完成" : "住院项目分管完成");
        result.put("tubeCount", tubes.size());
        result.put("tubes", tubes);
        return result;
    }

    public Map<String, Object> getOptions() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("departments", applicationMapper.selectDepartmentOptions());
        result.put("doctors", applicationMapper.selectDoctorOptions());
        result.put("samplers", applicationMapper.selectSamplerOptions());
        result.put("specimenTypes", applicationMapper.selectSpecimenTypeOptions());
        result.put("statuses", Arrays.asList(
            option(0, "待采样"),
            option(1, "已采集"),
            option(2, "已送出"),
            option(3, "已核收"),
            option(4, "检验中"),
            option(5, "已初审"),
            option(6, "已复审"),
            option(7, "已打印报告"),
            option(9, "已拒收")
        ));
        return result;
    }

    @Transactional
    public Map<String, Object> syncFromHis(Map<String, Object> query) {
        Map<String, Object> result = new LinkedHashMap<>();
        String configuredProcedure = configuredSyncProcedure();
        String executedProcedure = null;

        if (configuredProcedure != null && procedureExists(configuredProcedure)) {
            executeProcedure(configuredProcedure);
            executedProcedure = configuredProcedure;
        } else {
            for (String procedure : DEFAULT_SYNC_PROCEDURES) {
                if (procedureExists(procedure)) {
                    executeProcedure(procedure);
                    executedProcedure = procedure;
                    break;
                }
            }
        }

        int mirrorApplications = applicationMapper.upsertApplicationsFromInterfaceMirrorByVisitType("住院");
        int insertedMirrorItems = applicationMapper.insertMissingItemsFromInterfaceMirrorByVisitType("住院");
        int updatedMirrorItems = applicationMapper.updateExistingItemsFromInterfaceMirror("住院");
        int mirrorItems = insertedMirrorItems + updatedMirrorItems;
        int syncedRows = applicationMapper.upsertFromStage();
        int linkedSamples = applicationMapper.syncLinkedSamplesFromApplications();
        int stageRows = syncedRows;
        String source = "HIS中间表";
        if (syncedRows == 0) {
            syncedRows = applicationMapper.upsertLegacyInpatientSamples();
            source = executedProcedure == null ? "LIS住院样本兼容同步" : "HIS中间表及LIS兼容同步";
        } else if (executedProcedure != null) {
            source = "HIS同步存储过程 + 中间表";
        }

        result.put("success", true);
        result.put("syncedRows", syncedRows);
        result.put("mirrorApplications", mirrorApplications);
        result.put("insertedMirrorItems", insertedMirrorItems);
        result.put("updatedMirrorItems", updatedMirrorItems);
        result.put("mirrorItems", mirrorItems);
        result.put("linkedSamples", linkedSamples);
        result.put("procedure", executedProcedure);
        result.put("source", source);
        if (mirrorApplications > 0 || mirrorItems > 0) {
            result.put("message", "同步完成，回灌住院申请 " + mirrorApplications
                + " 条，新增项目 " + insertedMirrorItems + " 条，更新项目 " + updatedMirrorItems + " 条");
        } else if (executedProcedure == null && stageRows == 0) {
            result.put("message", "HIS同步过程未配置，已从HIS中间表/LIS住院样本兼容同步");
        } else {
            result.put("message", "同步完成，共处理 " + syncedRows + " 条住院检验申请");
        }
        return result;
    }

    @Transactional
    public List<Integer> prepareBarcodePrint(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> uniqueIds = ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        String placeholders = uniqueIds.stream().map(ignored -> "?").collect(Collectors.joining(","));
        List<Integer> sampleIds = jdbcTemplate.queryForList(
            "SELECT brxx_id FROM bgxt_brxx " +
                "WHERE brlb = 2 AND brxx_id IN (" + placeholders + ") " +
                "AND brxx_tmh IS NOT NULL AND TRIM(brxx_tmh) <> '' " +
                "AND COALESCE(sfbz, 0) = 0 ORDER BY brxx_id",
            Integer.class,
            uniqueIds.toArray()
        );
        if (sampleIds.size() == uniqueIds.size()) {
            return sampleIds;
        }

        List<Long> unresolved = new ArrayList<>(uniqueIds);
        for (Integer sampleId : sampleIds) {
            unresolved.remove(Long.valueOf(sampleId));
        }
        for (Map<String, Object> application : loadApplications(unresolved)) {
            if (integer(application, "invalidFlag") != null && integer(application, "invalidFlag") == 1) {
                continue;
            }
            Integer sampleId = integer(application, "sampleId");
            String barcode = text(application, "barcodeNo");
            if (sampleId != null && barcode != null && !sampleIds.contains(sampleId)) {
                sampleIds.add(sampleId);
            }
        }
        if (sampleIds.isEmpty()) {
            throw new IllegalArgumentException("所选样本尚无条码或已作废，不能打印");
        }
        return sampleIds;
    }

    @Transactional
    public Map<String, Object> registerSampling(Long id, Map<String, Object> payload) {
        Map<String, Object> application = requireApplication(id);
        if (integer(application, "invalidFlag") != null && integer(application, "invalidFlag") == 1) {
            throw new IllegalArgumentException("申请单已作废，无法采样登记");
        }

        Integer sampleId = integer(application, "sampleId");
        if (sampleId == null) {
            sampleId = ensureSample(application);
        }

        String samplerCode = firstText(payload, "samplerCode", "czydm");
        String samplerName = firstText(payload, "samplerName", "czyxm");
        if (samplerName == null || samplerName.trim().isEmpty()) {
            samplerName = resolveOperatorName(samplerCode);
        }
        LocalDateTime samplingTime = parseDateTime(payload.get("samplingTime"));
        if (samplingTime == null) {
            samplingTime = LocalDateTime.now();
        }

        List<Map<String, Object>> tubes = tubeMergeService.generateByTubeRules(sampleId, samplerCode);
        brxxMapper.updateStatusById(sampleId, 1);
        applicationMapper.updateRegistration(
            id,
            1,
            samplerCode,
            samplerName,
            samplingTime,
            text(payload, "containerType"),
            text(payload, "remark")
        );

        Map<String, Object> result = success("采样登记成功");
        result.put("sampleId", sampleId);
        result.put("sampleStatus", 1);
        result.put("tubes", tubes);
        return result;
    }

    @Transactional
    public Map<String, Object> registerSample(Integer sampleId, Map<String, Object> payload) {
        Map<String, Object> sample = applicationMapper.selectInpatientSampleById(sampleId);
        if (sample == null) {
            throw new IllegalArgumentException("住院样本不存在");
        }
        if (integer(sample, "invalidFlag") != null && integer(sample, "invalidFlag") == 1) {
            throw new IllegalArgumentException("样本已作废，无法采样登记");
        }
        Integer currentStatus = integer(sample, "sampleStatus");
        if (currentStatus != null && currentStatus >= 2) {
            throw new IllegalArgumentException("样本已送出，不能重复采样登记");
        }

        String collectorCode = firstText(payload, "collectorCode", "samplerCode", "czydm");
        String collectorName = firstText(payload, "collectorName", "samplerName", "czyxm");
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
        boolean autoSend = !payload.containsKey("autoSend") || bool(payload, "autoSend");
        String action = defaultText(text(payload, "action"), autoSend ? "采样登记并送出" : "采样登记");
        String barcode = text(sample, "barcode");

        applicationMapper.markInpatientSampleSampled(sampleId, collectorCode);
        outpatientSamplingMapper.upsertSamplingRecord(
            sampleId,
            barcode,
            autoSend ? 2 : 1,
            collectorCode,
            collectorName,
            samplingTime,
            text(payload, "sampleSite"),
            action,
            text(payload, "remark")
        );
        sampleProcessService.mark(sampleId, SampleProcessStatus.COLLECTED, collectorCode,
            collectorName, samplingTime, action);
        if (autoSend) {
            sampleProcessService.mark(sampleId, SampleProcessStatus.SENT_OUT, collectorCode,
                collectorName, samplingTime, action);
        }
        updateApplicationStatusBySampleId(sampleId, autoSend ? 2 : 1);

        Map<String, Object> result = success(autoSend ? "采样登记成功，样本已送出" : "采样登记成功");
        result.put("sampleId", sampleId);
        result.put("sampleStatus", autoSend ? 2 : 1);
        result.put("barcode", barcode);
        return result;
    }

    /**
     * 批量采样登记（可同时送出）：一次勾选多条已开申请单，逐条登记并汇总结果。
     * 单条失败不影响其它条目，失败原因一并返回前端。
     */
    public Map<String, Object> registerSamplesBatch(Map<String, Object> payload) {
        List<Integer> sampleIds = parseSampleIds(payload.get("sampleIds"));
        if (sampleIds.isEmpty()) {
            throw new IllegalArgumentException("请选择需要采样登记的申请单");
        }

        int successCount = 0;
        List<String> errors = new ArrayList<>();
        for (Integer sampleId : sampleIds) {
            try {
                Map<String, Object> result = registerSample(sampleId, payload);
                if (!Boolean.TRUE.equals(result.get("success"))) {
                    errors.add("样本ID " + sampleId + "：" + result.get("message"));
                    continue;
                }
                successCount++;
            } catch (Exception e) {
                errors.add("样本ID " + sampleId + "：" + e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", successCount > 0);
        result.put("successCount", successCount);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put("message", "批量采样登记完成：成功 " + successCount + " 条，失败 " + errors.size() + " 条");
        return result;
    }

    private List<Integer> parseSampleIds(Object value) {
        List<Integer> ids = new ArrayList<>();
        if (value instanceof List) {
            for (Object item : (List<?>) value) {
                Integer id = item instanceof Number ? ((Number) item).intValue() : null;
                if (id == null) {
                    try {
                        id = Integer.parseInt(String.valueOf(item).trim());
                    } catch (Exception ignored) {
                        id = null;
                    }
                }
                if (id != null) {
                    ids.add(id);
                }
            }
        }
        return ids;
    }

    @Transactional
    public Map<String, Object> scanRegister(String barcode, Map<String, Object> payload) {
        if (barcode == null || barcode.trim().isEmpty()) {
            throw new IllegalArgumentException("条码号不能为空");
        }
        Map<String, Object> sample = applicationMapper.selectInpatientSampleByBarcode(barcode.trim());
        if (sample != null) {
            Integer sampleId = integer(sample, "id");
            Map<String, Object> mergePayload = new LinkedHashMap<>(payload);
            mergePayload.putIfAbsent("samplingTime",
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            Map<String, Object> result = registerSample(sampleId, mergePayload);
            result.put("sample", sample);
            return result;
        }

        Map<String, Object> application = applicationMapper.selectApplicationByBarcode(barcode.trim());
        if (application == null) {
            Integer sampleId = brxxMapper.selectIdByTmh(barcode.trim());
            if (sampleId != null) {
                BgxtInpatientApplication wrapperMatch = applicationMapper.selectOne(
                    new QueryWrapper<BgxtInpatientApplication>().eq("sample_id", sampleId).last("LIMIT 1")
                );
                if (wrapperMatch != null) {
                    application = applicationMapper.selectApplicationsByIds(Collections.singletonList(wrapperMatch.getId())).stream()
                        .findFirst().orElse(null);
                }
            }
        }
        if (application == null) {
            throw new IllegalArgumentException("未找到条码对应的住院申请单");
        }

        Long id = longValue(application.get("id"));
        Map<String, Object> mergePayload = new LinkedHashMap<>(payload);
        mergePayload.putIfAbsent("samplingTime", LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
        Map<String, Object> result = registerSampling(id, mergePayload);
        result.put("application", application);
        return result;
    }

    @Transactional
    public Map<String, Object> modifyRegistration(Long id, Map<String, Object> payload) {
        Map<String, Object> application = requireApplication(id);
        Integer sampleStatus = integer(payload, "sampleStatus");
        Integer currentStatus = integer(application, "sampleStatus");
        if (sampleStatus != null && sampleStatus < currentStatus && currentStatus == 2) {
            throw new IllegalArgumentException("已审核标本不能回退为未审核状态");
        }

        LocalDateTime samplingTime = parseDateTime(payload.get("samplingTime"));
        applicationMapper.updateRegistration(
            id,
            sampleStatus,
            text(payload, "samplerCode"),
            text(payload, "samplerName"),
            samplingTime,
            payload.containsKey("containerType") ? text(payload, "containerType") : null,
            payload.containsKey("remark") ? text(payload, "remark") : null
        );
        return success("采样登记信息已修改");
    }

    @Transactional
    public Map<String, Object> modifySampleRegistration(Integer sampleId, Map<String, Object> payload) {
        Map<String, Object> sample = applicationMapper.selectInpatientSampleById(sampleId);
        if (sample == null) {
            throw new IllegalArgumentException("住院样本不存在");
        }
        Integer currentStatus = integer(sample, "sampleStatus");
        if (currentStatus != null && currentStatus >= 3) {
            throw new IllegalArgumentException("样本已进入核收流程，不能修改采样登记");
        }
        String collectorCode = firstText(payload, "collectorCode", "samplerCode", "czydm");
        String collectorName = firstText(payload, "collectorName", "samplerName", "czyxm");
        if (collectorName == null && collectorCode != null) {
            collectorName = resolveOperatorName(collectorCode);
        }
        LocalDateTime samplingTime = parseDateTime(payload.get("samplingTime"));
        outpatientSamplingMapper.upsertSamplingRecord(
            sampleId,
            text(sample, "barcode"),
            currentStatus == null || currentStatus < 1 ? 1 : currentStatus,
            collectorCode,
            collectorName,
            samplingTime,
            text(payload, "sampleSite"),
            "修改采样登记",
            text(payload, "remark")
        );
        sampleProcessService.markIfAbsent(sampleId, SampleProcessStatus.COLLECTED, collectorCode,
            collectorName, samplingTime, "修改采样登记");
        return success("采样登记信息已修改");
    }

    public Map<String, Object> getSampleReportUrl(Integer sampleId) {
        Map<String, Object> sample = applicationMapper.selectInpatientSampleById(sampleId);
        if (sample == null) {
            throw new IllegalArgumentException("住院样本不存在");
        }
        Integer sampleStatus = integer(sample, "sampleStatus");
        if (sampleStatus == null || sampleStatus < 2) {
            throw new IllegalArgumentException("样本尚未送出，不能打印报告");
        }
        Map<String, Object> result = success("报告已生成");
        result.put("sampleId", sampleId);
        result.put("url", "/api/sample/report/" + sampleId);
        return result;
    }

    @Transactional
    public Map<String, Object> splitTubes(Long id, Integer tubeCount) {
        if (tubeCount == null || tubeCount < 2 || tubeCount > 20) {
            throw new IllegalArgumentException("拆管数量必须在2到20之间");
        }
        Map<String, Object> source = requireApplication(id);
        if (integer(source, "invalidFlag") != null && integer(source, "invalidFlag") == 1) {
            throw new IllegalArgumentException("已作废申请单不能拆管");
        }

        ensureSample(source);
        List<Long> createdIds = new ArrayList<>();
        String baseApplicationNo = text(source, "applicationNo");
        for (int index = 1; index < tubeCount; index++) {
            BgxtInpatientApplication clone = mapToEntity(source);
            clone.setId(null);
            clone.setApplicationNo(uniqueApplicationNo(baseApplicationNo, index));
            clone.setBarcodeNo(null);
            clone.setSampleId(null);
            clone.setSampleStatus(0);
            clone.setSamplerCode(null);
            clone.setSamplerName(null);
            clone.setSamplingTime(null);
            clone.setInvalidFlag(0);
            clone.setCreatedAt(LocalDateTime.now());
            clone.setUpdatedAt(LocalDateTime.now());
            applicationMapper.insert(clone);
            createdIds.add(clone.getId());
        }

        for (Long createdId : createdIds) {
            ensureSample(requireApplication(createdId));
        }

        Map<String, Object> result = success("已拆分为 " + tubeCount + " 管标本");
        result.put("createdIds", createdIds);
        return result;
    }

    @Transactional
    public Map<String, Object> appendItems(Long id, String items) {
        if (items == null || items.trim().isEmpty()) {
            throw new IllegalArgumentException("追加项目不能为空");
        }
        requireApplication(id);
        applicationMapper.appendTestItems(id, items.trim());
        return success("检验项目已追加");
    }

    public Map<String, Object> getReportUrl(Long id) {
        Map<String, Object> application = requireApplication(id);
        Integer sampleId = integer(application, "sampleId");
        Integer sampleStatus = integer(application, "sampleStatus");
        if (sampleId == null) {
            throw new IllegalArgumentException("该申请单尚未生成样本，不能打印报告");
        }
        if (sampleStatus == null || sampleStatus < 2) {
            throw new IllegalArgumentException("标本尚未审核，不能打印报告");
        }
        Map<String, Object> result = success("报告已生成");
        result.put("sampleId", sampleId);
        result.put("url", "/api/sample/report/" + sampleId);
        return result;
    }

    private Map<String, Object> loadStatusStatistics(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        List<Map<String, Object>> rows = applicationMapper.selectInpatientSampleStatusCounts(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "doctorCode"),
            text(query, "samplerCode"),
            firstText(query, "specimenType", "specimenTypeCode"),
            text(query, "patientKeyword"),
            text(query, "patientId")
        );
        Map<Integer, Long> counts = rows.stream().collect(Collectors.toMap(
            row -> number(row.get("sampleStatus"), 0),
            row -> longValue(row.get("total")),
            Long::sum
        ));
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("pending", counts.getOrDefault(0, 0L));
        stats.put("sampled", counts.getOrDefault(1, 0L));
        stats.put("sentOut", counts.getOrDefault(2, 0L));
        stats.put("received", counts.getOrDefault(3, 0L));
        stats.put("testing", counts.getOrDefault(4, 0L));
        stats.put("firstReviewed", counts.getOrDefault(5, 0L));
        stats.put("finalReviewed", counts.getOrDefault(6, 0L));
        stats.put("reportPrinted", counts.getOrDefault(7, 0L));
        return stats;
    }

    private int ensureSample(Map<String, Object> application) {
        Integer existingSampleId = integer(application, "sampleId");
        if (existingSampleId != null) {
            return existingSampleId;
        }

        BgxtBrxx sample = new BgxtBrxx();
        sample.setBrxxTmh(null);
        sample.setBrbh(firstNonBlank(text(application, "patientId"), text(application, "idCard"),
            text(application, "visitNo")));
        sample.setBrxm(text(application, "patientName"));
        sample.setBrxb(resolveSex(text(application, "gender")));
        sample.setBrnl(text(application, "age"));
        sample.setNllx(String.valueOf(resolveAgeUnit(text(application, "ageUnit"))));
        sample.setBrlb(2);
        sample.setSyqk(resolveUrgency(integer(application, "urgency")));
        sample.setKsdm(text(application, "deptCode"));
        sample.setBrch(text(application, "bedNo"));
        sample.setSyh(null);
        sample.setBbzl(null);
        sample.setYbzt(0);
        sample.setJyrq(parseDateTime(application.get("applicationTime")));
        if (sample.getJyrq() == null) {
            sample.setJyrq(LocalDateTime.now());
        }
        sample.setSfbz(0);
        sample.setLczd(text(application, "specialDisease"));
        sample.setSjys(text(application, "doctorName"));
        sample.setZjhm(text(application, "idCard"));
        sample.setBz(text(application, "remark"));
        sample.setCzy(text(application, "samplerCode"));
        sample.setBgbh(text(application, "applicationNo"));
        brxxMapper.insert(sample);

        Long applicationId = longValue(application.get("id"));
        applicationMapper.updateSampleLink(applicationId, sample.getBrxxId(), null);
        application.put("sampleId", sample.getBrxxId());
        application.put("barcodeNo", null);
        return sample.getBrxxId();
    }

    private Integer ensurePendingSample(Long applicationId, String applicationNo) {
        Integer existing = jdbcTemplate.queryForList(
            "SELECT brxx_id FROM bgxt_brxx WHERE bgbh = ? AND brlb = 2 " +
                "ORDER BY CASE WHEN brxx_tmh IS NULL OR TRIM(brxx_tmh) = '' THEN 0 ELSE 1 END, brxx_id DESC LIMIT 1",
            Integer.class,
            applicationNo
        ).stream().findFirst().orElse(null);
        if (existing != null) {
            return existing;
        }

        Map<String, Object> application = jdbcTemplate.queryForMap(
            "SELECT patient_name, gender, age, patient_id, inpatient_no, outpatient_no, id_number, phone, " +
                "primary_diagnosis, application_time " +
                "FROM bgxt_patient_application WHERE id = ? LIMIT 1",
            applicationId
        );
        List<Map<String, Object>> items = jdbcTemplate.queryForList(
            "SELECT project_name, specimen_type FROM bgxt_patient_application_item " +
                "WHERE application_id = ? ORDER BY id",
            applicationId
        );
        String projectNames = items.stream()
            .map(item -> text(item, "project_name"))
            .filter(Objects::nonNull)
            .collect(Collectors.joining("、"));
        String specimenType = items.isEmpty() ? null : text(items.get(0), "specimen_type");
        Integer specimenCode = null;
        if (specimenType != null) {
            List<Integer> codes = jdbcTemplate.queryForList(
                "SELECT bm FROM sys_bbzl_dict WHERE bmsm = ? LIMIT 1",
                Integer.class,
                specimenType
            );
            if (!codes.isEmpty()) {
                specimenCode = codes.get(0);
            }
        }

        String gender = text(application, "gender");
        Integer sex = null;
        if ("男".equals(gender) || "1".equals(gender) || "M".equalsIgnoreCase(gender)) {
            sex = 1;
        } else if ("女".equals(gender) || "2".equals(gender) || "F".equalsIgnoreCase(gender)) {
            sex = 2;
        }

        String age = text(application, "age");
        String ageUnit = "1";
        if (age != null && age.contains("月")) {
            ageUnit = "2";
        } else if (age != null && age.contains("天")) {
            ageUnit = "3";
        } else if (age != null && age.contains("小时")) {
            ageUnit = "4";
        }
        String patientNo = firstNonBlank(text(application, "patient_id"), text(application, "id_number"),
            text(application, "inpatient_no"), text(application, "outpatient_no"), applicationNo);
        LocalDateTime applicationTime = parseDateTime(application.get("application_time"));
        if (applicationTime == null) {
            applicationTime = LocalDateTime.now();
        }

        jdbcTemplate.update(
            "INSERT INTO bgxt_brxx (brbh, brxm, brxb, brnl, nllx, brlb, syqk, bbzl, ybzt, jyrq, sfbz, " +
                "lczd, zjhm, lxfs, bgbh, bgmc, czrq) " +
                "VALUES (?, ?, ?, ?, ?, 2, 0, ?, 0, ?, 0, ?, ?, ?, ?, ?, NOW())",
            patientNo,
            text(application, "patient_name"),
            sex,
            age,
            ageUnit,
            specimenCode == null ? 1 : specimenCode,
            applicationTime,
            text(application, "primary_diagnosis"),
            text(application, "id_number"),
            text(application, "phone"),
            applicationNo,
            projectNames
        );
        return jdbcTemplate.queryForList(
            "SELECT brxx_id FROM bgxt_brxx WHERE bgbh = ? AND brlb = 2 ORDER BY brxx_id DESC LIMIT 1",
            Integer.class,
            applicationNo
        ).stream().findFirst().orElse(null);
    }

    private String generateBarcode() {
        String datePart = LocalDate.now().format(BARCODE_DATE_FORMATTER);
        Integer maxSequence = jdbcTemplate.queryForObject(
            "SELECT IFNULL(MAX(CAST(SUBSTRING(brxx_tmh, 11) AS UNSIGNED)), 0) " +
                "FROM bgxt_brxx WHERE brxx_tmh LIKE CONCAT('ZY', ?, '%')",
            Integer.class,
            datePart
        );
        int next = (maxSequence == null ? 0 : maxSequence) + 1;
        return "ZY" + datePart + String.format("%04d", next);
    }

    private Map<String, Object> requireApplication(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("申请单ID不能为空");
        }
        BgxtInpatientApplication entity = applicationMapper.selectById(id);
        if (entity == null) {
            throw new IllegalArgumentException("申请单不存在");
        }
        return applicationMapper.selectApplicationsByIds(Collections.singletonList(id)).stream()
            .findFirst()
            .orElseThrow(() -> new IllegalArgumentException("申请单不存在"));
    }

    private List<Map<String, Object>> loadApplications(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return Collections.emptyList();
        }
        List<Long> uniqueIds = ids.stream().filter(Objects::nonNull).distinct().collect(Collectors.toList());
        if (uniqueIds.isEmpty()) {
            return Collections.emptyList();
        }
        return applicationMapper.selectApplicationsByIds(uniqueIds);
    }

    private BgxtInpatientApplication mapToEntity(Map<String, Object> row) {
        BgxtInpatientApplication entity = new BgxtInpatientApplication();
        entity.setApplicationNo(text(row, "applicationNo"));
        entity.setBarcodeNo(text(row, "barcodeNo"));
        entity.setSampleId(integer(row, "sampleId"));
        entity.setPatientId(text(row, "patientId"));
        entity.setVisitNo(text(row, "visitNo"));
        entity.setPatientName(text(row, "patientName"));
        entity.setBedNo(text(row, "bedNo"));
        entity.setGender(text(row, "gender"));
        entity.setAge(text(row, "age"));
        entity.setAgeUnit(text(row, "ageUnit"));
        entity.setSpecimenTypeCode(text(row, "specimenTypeCode"));
        entity.setSpecimenType(text(row, "specimenType"));
        entity.setContainerType(text(row, "containerType"));
        entity.setTestItems(text(row, "testItems"));
        entity.setSpecialDisease(text(row, "specialDisease"));
        entity.setIdCard(text(row, "idCard"));
        entity.setDeptCode(text(row, "deptCode"));
        entity.setDeptName(text(row, "deptName"));
        entity.setDoctorCode(text(row, "doctorCode"));
        entity.setDoctorName(text(row, "doctorName"));
        entity.setApplicationTime(parseDateTime(row.get("applicationTime")));
        entity.setUrgency(integer(row, "urgency"));
        entity.setExternalFlag(integer(row, "externalFlag"));
        entity.setInvalidFlag(integer(row, "invalidFlag"));
        entity.setSampleStatus(integer(row, "sampleStatus"));
        entity.setSamplerCode(text(row, "samplerCode"));
        entity.setSamplerName(text(row, "samplerName"));
        entity.setSamplingTime(parseDateTime(row.get("samplingTime")));
        entity.setRemark(text(row, "remark"));
        return entity;
    }

    private String uniqueApplicationNo(String base, int index) {
        String candidate = base + "-" + String.format("%02d", index);
        Long count = applicationMapper.selectCount(new QueryWrapper<BgxtInpatientApplication>()
            .eq("application_no", candidate));
        if (count == null || count == 0) {
            return candidate;
        }
        return candidate + "-" + System.currentTimeMillis();
    }

    private Integer resolveSpecimenCode(Map<String, Object> application) {
        String code = text(application, "specimenTypeCode");
        if (code != null) {
            try {
                return Integer.parseInt(code);
            } catch (NumberFormatException ignored) {
            }
        }

        String specimenName = text(application, "specimenType");
        if (specimenName != null) {
            List<Integer> matches = jdbcTemplate.queryForList(
                "SELECT bm FROM sys_bbzl_dict WHERE bmsm = ? OR his_bmdm = ? LIMIT 1",
                Integer.class,
                specimenName,
                specimenName
            );
            if (!matches.isEmpty()) {
                return matches.get(0);
            }
        }
        return 1;
    }

    private Integer resolveSex(String gender) {
        if (gender == null) {
            return null;
        }
        String value = gender.trim();
        if ("1".equals(value) || "男".equals(value) || "M".equalsIgnoreCase(value)) {
            return 1;
        }
        if ("2".equals(value) || "女".equals(value) || "F".equalsIgnoreCase(value)) {
            return 2;
        }
        return null;
    }

    private int resolveAgeUnit(String ageUnit) {
        if (ageUnit == null) {
            return 1;
        }
        String value = ageUnit.trim();
        if ("月".equals(value) || "M".equalsIgnoreCase(value) || "2".equals(value)) {
            return 2;
        }
        if ("天".equals(value) || "D".equalsIgnoreCase(value) || "3".equals(value)) {
            return 3;
        }
        if ("小时".equals(value) || "H".equalsIgnoreCase(value) || "4".equals(value)) {
            return 4;
        }
        return 1;
    }

    private int resolveUrgency(Integer urgency) {
        if (urgency == null) {
            return 0;
        }
        return urgency >= 2 ? 2 : urgency;
    }

    private String resolveOperatorName(String operatorCode) {
        if (operatorCode == null || operatorCode.trim().isEmpty()) {
            return null;
        }
        List<String> names = jdbcTemplate.queryForList(
            "SELECT czyxm FROM sys_czydm WHERE czydm = ? LIMIT 1",
            String.class,
            operatorCode
        );
        return names.isEmpty() ? operatorCode : names.get(0);
    }

    private String configuredSyncProcedure() {
        try {
            String value = jdbcTemplate.queryForObject(
                "SELECT xtsz_value FROM sys_xtsz WHERE xtsz_key = 'his_inpatient_sync_procedure' LIMIT 1",
                String.class
            );
            if (value == null || value.trim().isEmpty()) {
                return null;
            }
            String procedure = value.trim();
            return procedure.matches("[A-Za-z0-9_]+") ? procedure : null;
        } catch (EmptyResultDataAccessException ignored) {
            return null;
        } catch (Exception e) {
            log.debug("读取HIS同步存储过程配置失败: {}", e.getMessage());
            return null;
        }
    }

    private boolean procedureExists(String procedure) {
        if (procedure == null || !procedure.matches("[A-Za-z0-9_]+")) {
            return false;
        }
        Integer count = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM information_schema.ROUTINES " +
                "WHERE ROUTINE_SCHEMA = DATABASE() AND ROUTINE_NAME = ? AND ROUTINE_TYPE = 'PROCEDURE'",
            Integer.class,
            procedure
        );
        return count != null && count > 0;
    }

    private void executeProcedure(String procedure) {
        jdbcTemplate.execute("CALL `" + procedure + "`()");
    }

    private DateRange resolveDateRange(Map<String, Object> query) {
        String beginDate = text(query, "beginDate");
        String endDate = text(query, "endDate");
        if (beginDate == null || beginDate.isEmpty()) {
            beginDate = LocalDate.now().minusDays(1).format(DATE_FORMATTER);
        }
        if (endDate == null || endDate.isEmpty()) {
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

    private Map<String, Object> option(Object value, String label) {
        Map<String, Object> option = new LinkedHashMap<>();
        option.put("value", value);
        option.put("label", label);
        return option;
    }

    private Map<String, Object> success(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }

    private void updateApplicationStatusBySampleId(Integer sampleId, Integer status) {
        if (sampleId == null) {
            return;
        }
        applicationMapper.updateSampleStatusBySampleId(sampleId, status == null ? 1 : (status >= 2 ? 2 : status));
    }

    private String defaultText(String value, String defaultValue) {
        return value == null || value.trim().isEmpty() ? defaultValue : value.trim();
    }

    private String text(Map<String, Object> source, String key) {
        if (source == null || source.get(key) == null) {
            return null;
        }
        String value = String.valueOf(source.get(key));
        return value.trim().isEmpty() ? null : value.trim();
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

    private String firstNonBlank(String... values) {
        if (values == null) {
            return null;
        }
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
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

    private Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        return Long.parseLong(String.valueOf(value));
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
