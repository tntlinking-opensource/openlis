package com.lis.service;

import com.lis.entity.BgxtSampleReceiveRecord;
import com.lis.entity.BgxtSampleRejectDetail;
import com.lis.enums.SampleProcessStatus;
import com.lis.mapper.BgxtSampleReceiveRecordMapper;
import com.lis.mapper.BgxtSampleRejectDetailMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Slf4j
public class SampleAcceptanceService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private BgxtSampleReceiveRecordMapper receiveMapper;

    @Autowired
    private BgxtSampleRejectDetailMapper rejectMapper;

    @Autowired
    private SampleService sampleService;

    @Autowired
    private HISNotificationService hisNotificationService;

    @Autowired
    private SampleProcessService sampleProcessService;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public Map<String, Object> scan(String barcode) {
        if (barcode == null || barcode.trim().isEmpty()) {
            throw new IllegalArgumentException("请输入标本条码");
        }
        Map<String, Object> sample = receiveMapper.selectSampleByBarcode(barcode.trim());
        if (sample == null) {
            throw new IllegalArgumentException("未找到条码对应的标本");
        }
        enrichReceiveInfo(sample);
        Map<String, Object> result = success("条码识别成功，当前状态：" + text(sample, "sampleStatusText"));
        result.put("sample", sample);
        return result;
    }

    private void enrichReceiveInfo(Map<String, Object> sample) {
        Integer sampleId = integer(sample, "sampleId");
        Integer processStatus = null;
        for (Map<String, Object> process : sampleProcessService.list(sampleId)) {
            Integer code = integer(process, "processCode");
            if (code != null && (processStatus == null || code > processStatus)) {
                processStatus = code;
            }
        }
        if (processStatus == null) {
            processStatus = integer(sample, "sampleStatus");
        }

        Map<String, Object> existing = receiveMapper.selectReceiveBySampleId(sampleId);
        boolean received = existing != null
            && integer(existing, "canceled") != null
            && integer(existing, "canceled") == 0;
        Integer patientTypeCode = integer(sample, "patientTypeCode");
        boolean requiresSentOut = patientTypeCode != null && patientTypeCode == 1;
        boolean sentOut = sampleProcessService.hasProcess(sampleId, SampleProcessStatus.SENT_OUT);
        boolean canReceive = !received && (!requiresSentOut || sentOut);

        String statusText = SampleProcessStatus.getDesc(processStatus);
        sample.put("sampleStatus", processStatus);
        sample.put("sampleStatusText", statusText);
        sample.put("canReceive", canReceive);
        if (received) {
            sample.put("receiveBlockReason", "样本状态为" + statusText + "，无法接收");
        } else if (!canReceive) {
            sample.put("receiveBlockReason", "样本状态为" + statusText + "，尚未送出，无法接收");
        } else {
            sample.put("receiveBlockReason", "");
        }
    }

    @Transactional
    public Map<String, Object> receive(Map<String, Object> payload) {
        String barcode = text(payload, "barcode");
        Map<String, Object> sample = receiveMapper.selectSampleByBarcode(barcode);
        if (sample == null) {
            throw new IllegalArgumentException("未找到条码对应的标本");
        }
        enrichReceiveInfo(sample);
        if (!Boolean.TRUE.equals(sample.get("canReceive"))) {
            throw new IllegalArgumentException(text(sample, "receiveBlockReason"));
        }

        Integer sampleId = integer(sample, "sampleId");
        Integer instrumentId = integer(payload, "instrumentId");
        boolean autoInstrument = bool(payload, "autoInstrument");
        String receiverCode = firstText(payload, "receiverCode", "czydm");
        String receiverName = firstText(payload, "receiverName", "czyxm");
        if (receiverCode == null) {
            receiverCode = "admin";
        }
        if (receiverName == null) {
            receiverName = resolveOperatorName(receiverCode);
        }

        Map<String, Object> existing = receiveMapper.selectReceiveBySampleId(sampleId);

        if (autoInstrument) {
            jdbcTemplate.update(
                "UPDATE bgxt_brxx SET ybzt = 1, sb_djid = NULL WHERE brxx_id = ? AND COALESCE(sfbz, 0) = 0",
                sampleId
            );
        } else if (instrumentId != null) {
            jdbcTemplate.update(
                "UPDATE bgxt_brxx SET ybzt = 1, sb_djid = ? WHERE brxx_id = ? AND COALESCE(sfbz, 0) = 0",
                instrumentId, sampleId
            );
        } else {
            jdbcTemplate.update(
                "UPDATE bgxt_brxx SET ybzt = 1 WHERE brxx_id = ? AND COALESCE(sfbz, 0) = 0",
                sampleId
            );
        }

        BgxtSampleReceiveRecord record = toReceiveRecord(
            sample, payload, receiverCode, receiverName, instrumentId);
        receiveMapper.upsertReceive(record);
        sampleProcessService.mark(sampleId, SampleProcessStatus.RECEIVED, receiverCode,
            receiverName, LocalDateTime.now(), "标本核收");

        Map<String, Object> result = success(existing != null && integer(existing, "canceled") != null
            && integer(existing, "canceled") == 1 ? "样本重新接收成功" : "样本接收成功");
        result.put("sampleId", sampleId);

        if (autoInstrument) {
            Map<String, Object> loadResult = sampleService.loadAutoToInstruments(barcode, receiverCode);
            result.put("routeCount", integer(loadResult, "loadedCount") == null
                ? 0 : integer(loadResult, "loadedCount") + (integer(loadResult, "failedCount") == null
                    ? 0 : integer(loadResult, "failedCount")));
            result.put("loadedRouteCount", integer(loadResult, "loadedCount"));
            result.put("failedRouteCount", integer(loadResult, "failedCount"));
            result.put("routes", loadResult.get("routes"));
            result.put("instrumentNames", loadResult.get("instrumentNames"));
            if (!Boolean.TRUE.equals(loadResult.get("success"))) {
                result.put("autoInstrument", false);
                result.put("autoInstrumentSkipped", true);
                result.put("autoInstrumentMessage",
                    "样本已核收，但自动上机未完成：" + loadResult.getOrDefault("message", "未知原因"));
            } else {
                result.put("message", loadResult.get("message"));
                result.put("instrumentSampleNo", loadResult.get("instrumentSampleNo"));
                result.put("instrumentId", loadResult.get("instrumentId"));
                result.put("instrumentName", loadResult.get("instrumentName"));
                result.put("autoInstrument", true);
                Integer loadedCount = integer(loadResult, "loadedCount");
                Integer failedCount = integer(loadResult, "failedCount");
                if (failedCount != null && failedCount > 0) {
                    result.put("autoInstrumentPartial", true);
                    result.put("autoInstrumentMessage",
                        "自动上机完成 " + loadedCount + " 个项目，失败 " + failedCount + " 个项目");
                }
                receiveMapper.update(
                    null,
                    new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<BgxtSampleReceiveRecord>()
                        .eq("brxx_id", sampleId)
                        .eq("canceled", 0)
                        .set("instrument_id", loadResult.get("instrumentId"))
                        .set("instrument_name", loadResult.get("instrumentName"))
                );
            }
        }

        // 样本核收成功后回写 HIS 申请单状态：2=已接收。
        hisNotificationService.notifySampleStatus(sampleId, 2);
        result.put("sample", receiveMapper.selectSampleByBarcode(barcode));
        return result;
    }

    public List<Map<String, Object>> acceptedList(Map<String, Object> query) {
        return queryReceiveList(query, true);
    }

    public List<Map<String, Object>> receiveList(Map<String, Object> query) {
        return queryReceiveList(query, false);
    }

    public List<Map<String, Object>> sentOutList(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        return receiveMapper.selectSentOutList(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "keyword")
        );
    }

    private List<Map<String, Object>> queryReceiveList(Map<String, Object> query, boolean acceptedOnly) {
        DateRange dateRange = resolveDateRange(query);
        return receiveMapper.selectReceiveList(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "deptCode"),
            text(query, "groupName"),
            integer(query, "instrumentId"),
            text(query, "keyword"),
            text(query, "chargeItem"),
            text(query, "status"),
            parseStatusCodes(query.get("statuses")),
            bool(query, "externalOnly"),
            acceptedOnly
        );
    }

    @Transactional
    public Map<String, Object> reject(Map<String, Object> payload) {
        String barcode = text(payload, "barcode");
        Map<String, Object> sample = receiveMapper.selectSampleByBarcode(barcode);
        if (sample == null) {
            throw new IllegalArgumentException("未找到条码对应的标本");
        }
        require(payload, "unqualifiedCategory", "不合格大类");
        require(payload, "unqualifiedType", "不合格类型");
        require(payload, "specificReason", "具体原因");
        require(payload, "handlingMeasures", "处理措施");

        Integer sampleId = integer(sample, "sampleId");
        String collectorCode = firstText(payload, "collectorCode", "recipientCode", "czydm");
        String collectorName = firstText(payload, "collectorName", "recipientName", "czyxm");
        if (collectorCode == null) {
            collectorCode = "admin";
        }
        if (collectorName == null) {
            collectorName = resolveOperatorName(collectorCode);
        }

        Map<String, Object> rejectResult = sampleService.rejectSample(
            sampleId,
            text(payload, "specificReason"),
            collectorCode
        );
        if (!Boolean.TRUE.equals(rejectResult.get("success"))) {
            throw new IllegalArgumentException(String.valueOf(rejectResult.get("message")));
        }

        Integer rejectId = writeRejectDetail(sampleId, barcode, payload, collectorCode, collectorName);

        // 拒收后 HIS 申请单状态回到未接收
        hisNotificationService.notifySampleStatus(sampleId, 1);

        Map<String, Object> result = success("样本拒收登记成功");
        result.put("sampleId", sampleId);
        result.put("rejectId", rejectId);
        return result;
    }

    /**
     * 批量拒收：一次勾选多个标本，套用同一份不合格信息。
     * 逐条走单标本拒收校验，成功的写拒收明细，失败的汇总返回给前端。
     */
    public Map<String, Object> rejectBatch(Map<String, Object> payload) {
        List<Integer> sampleIds = parseSampleIds(payload.get("sampleIds"));
        if (sampleIds.isEmpty()) {
            throw new IllegalArgumentException("请选择需要拒收的标本");
        }
        require(payload, "unqualifiedCategory", "不合格大类");
        require(payload, "unqualifiedType", "不合格类型");
        require(payload, "specificReason", "具体原因");
        require(payload, "handlingMeasures", "处理措施");

        String collectorCode = firstText(payload, "collectorCode", "recipientCode", "czydm");
        String collectorName = firstText(payload, "collectorName", "recipientName", "czyxm");
        if (collectorCode == null) {
            collectorCode = "admin";
        }
        if (collectorName == null) {
            collectorName = resolveOperatorName(collectorCode);
        }

        int successCount = 0;
        List<String> errors = new ArrayList<>();
        for (Integer sampleId : sampleIds) {
            String barcode = queryBarcode(sampleId);
            String label = barcode == null || barcode.isEmpty() ? ("样本ID " + sampleId) : barcode;
            try {
                Map<String, Object> rejectResult = sampleService.rejectSample(
                    sampleId,
                    text(payload, "specificReason"),
                    collectorCode
                );
                if (!Boolean.TRUE.equals(rejectResult.get("success"))) {
                    errors.add(label + "：" + rejectResult.get("message"));
                    continue;
                }
                writeRejectDetail(sampleId, barcode, payload, collectorCode, collectorName);
                hisNotificationService.notifySampleStatus(sampleId, 1);
                successCount++;
            } catch (Exception e) {
                errors.add(label + "：" + e.getMessage());
            }
        }

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", successCount > 0);
        result.put("successCount", successCount);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put("message", "批量拒收完成：成功 " + successCount + " 条，失败 " + errors.size() + " 条");
        return result;
    }

    private Integer writeRejectDetail(Integer sampleId, String barcode, Map<String, Object> payload,
                                      String collectorCode, String collectorName) {
        Map<String, Object> oldReject = rejectMapper.selectLatestRejectBySampleId(sampleId);
        if (oldReject == null) {
            throw new IllegalArgumentException("拒收记录创建失败");
        }

        BgxtSampleRejectDetail detail = new BgxtSampleRejectDetail();
        detail.setRejectId(integer(oldReject, "id"));
        detail.setBrxxId(sampleId);
        detail.setBarcode(barcode);
        detail.setUnqualifiedCategory(text(payload, "unqualifiedCategory"));
        detail.setUnqualifiedType(text(payload, "unqualifiedType"));
        detail.setSpecificReason(text(payload, "specificReason"));
        detail.setClinicalNotifier(text(payload, "clinicalNotifier"));
        detail.setLabReason(bool(payload, "labReason") ? 1 : 0);
        detail.setGroupName(text(payload, "groupName"));
        detail.setCollectorCode(collectorCode);
        detail.setCollectorName(collectorName);
        detail.setHandlingMeasures(text(payload, "handlingMeasures"));
        detail.setPhotoName(text(payload, "photoName"));
        detail.setPhotoData(text(payload, "photoData"));
        rejectMapper.upsertRejectDetail(detail);
        return detail.getRejectId();
    }

    private String queryBarcode(Integer sampleId) {
        if (sampleId == null) {
            return null;
        }
        List<String> values = jdbcTemplate.queryForList(
            "SELECT brxx_tmh FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
            String.class,
            sampleId
        );
        return values.isEmpty() ? null : values.get(0);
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

    private List<Integer> parseStatusCodes(Object value) {
        List<Integer> codes = new ArrayList<>();
        if (value == null) {
            return codes;
        }
        for (String part : String.valueOf(value).split(",")) {
            try {
                String trimmed = part.trim();
                if (!trimmed.isEmpty()) {
                    codes.add(Integer.parseInt(trimmed));
                }
            } catch (NumberFormatException ignored) {
                // 忽略无效状态值
            }
        }
        return codes;
    }

    public List<Map<String, Object>> rejectedList(Map<String, Object> query) {
        DateRange dateRange = resolveDateRange(query);
        return rejectMapper.selectRejectList(
            dateRange.beginDate,
            dateRange.endDate,
            text(query, "keyword")
        );
    }

    public Map<String, Object> rejectPhoto(Integer rejectId) {
        Map<String, Object> record = rejectMapper.selectRejectRecord(rejectId);
        if (record == null) {
            throw new IllegalArgumentException("拒收记录不存在");
        }
        Map<String, Object> result = success("加载成功");
        result.put("photoName", record.get("photo_name"));
        result.put("photoData", record.get("photo_data"));
        return result;
    }

    @Transactional
    public Map<String, Object> cancelReceive(List<Long> ids, String reason, String operatorCode) {
        if (ids == null || ids.isEmpty()) {
            throw new IllegalArgumentException("请选择需要取消签收的记录");
        }
        int successCount = 0;
        List<String> errors = new ArrayList<>();
        for (Long id : new LinkedHashSet<>(ids)) {
            BgxtSampleReceiveRecord record = receiveMapper.selectById(id);
            if (record == null) {
                errors.add("接收记录 " + id + " 不存在");
                continue;
            }
            if (record.getCanceled() != null && record.getCanceled() == 1) {
                errors.add(record.getBarcode() + " 已取消签收");
                continue;
            }
            Integer processStatus = jdbcTemplate.queryForObject(
                "SELECT ybzt FROM bgxt_brxx WHERE brxx_id = ?",
                Integer.class,
                record.getBrxxId()
            );
            if (processStatus != null
                    && (processStatus == 2 || processStatus == 3 || processStatus >= SampleProcessStatus.FIRST_REVIEWED.getCode())) {
                errors.add(record.getBarcode() + " 已进入审核流程，不能取消核收");
                continue;
            }
            jdbcTemplate.update(
                "DELETE FROM bgxt_sample_instrument_route WHERE brxx_id = ?",
                record.getBrxxId()
            );
            jdbcTemplate.update(
                "UPDATE bgxt_brxx SET ybzt = 0, sb_djid = NULL WHERE brxx_id = ?",
                record.getBrxxId()
            );
            jdbcTemplate.update(
                "DELETE FROM bgxt_sample_process WHERE brxx_id = ? AND process_code IN (?, ?)",
                record.getBrxxId(),
                SampleProcessStatus.RECEIVED.getCode(),
                SampleProcessStatus.TESTING.getCode()
            );
            jdbcTemplate.update(
                "UPDATE bgxt_outpatient_sampling SET sample_status = 2, last_action = '取消核收', updated_at = NOW() " +
                    "WHERE sample_id = ?",
                record.getBrxxId()
            );
            receiveMapper.update(
                null,
                new com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper<BgxtSampleReceiveRecord>()
                    .eq("id", id)
                    .set("canceled", 1)
                    .set("cancel_time", LocalDateTime.now())
                    .set("cancel_reason", reason)
            );
            hisNotificationService.notifySampleStatus(record.getBrxxId(), 1);
            successCount++;
        }
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", successCount > 0);
        result.put("successCount", successCount);
        result.put("failCount", errors.size());
        result.put("errors", errors);
        result.put("message", "取消签收完成：成功 " + successCount + " 条，失败 " + errors.size() + " 条");
        return result;
    }

    public Map<String, Object> instrumentRoutes(Integer sampleId) {
        if (sampleId == null) {
            throw new IllegalArgumentException("\u7f3a\u5c11\u6837\u672cID");
        }
        List<Map<String, Object>> routes = jdbcTemplate.queryForList(
            "SELECT id, project_key AS projectKey, project_type AS projectType, " +
                "project_id AS projectId, project_name AS projectName, sb_djid AS instrumentId, " +
                "instrument_name AS instrumentName, instrument_sample_no AS instrumentSampleNo, " +
                "route_status AS routeStatus, " +
                "CASE route_status WHEN 'LOADED' THEN '\u4e0a\u673a\u6210\u529f' " +
                "WHEN 'FAILED' THEN '\u4e0a\u673a\u5931\u8d25' ELSE route_status END AS routeStatusText, " +
                "message, operator_code AS operatorCode, operator_name AS operatorName, " +
                "DATE_FORMAT(load_time, '%Y-%m-%d %H:%i:%s') AS loadTime " +
                "FROM bgxt_sample_instrument_route WHERE brxx_id = ? " +
                "ORDER BY CASE route_status WHEN 'FAILED' THEN 0 ELSE 1 END, " +
                "CASE project_type WHEN 'COMBO' THEN 0 ELSE 1 END, project_id",
            sampleId
        );
        Map<String, Object> result = success("\u52a0\u8f7d\u6210\u529f");
        result.put("sampleId", sampleId);
        result.put("routes", routes);
        return result;
    }

    public Map<String, Object> options() {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("instruments", jdbcTemplate.queryForList(
            "SELECT sb_djid AS value, sbmc AS label FROM sys_sbdjb WHERE COALESCE(tybz, 0) = 0 ORDER BY sb_djid"
        ));
        result.put("departments", jdbcTemplate.queryForList(
            "SELECT ksdm AS value, COALESCE(ksmc, ksdm) AS label FROM sys_kssz WHERE COALESCE(sybz, 1) = 1 ORDER BY ksdm"
        ));
        result.put("groups", rejectMapper.selectGroups());
        result.put("unqualifiedCategories", Arrays.asList(
            option("标本质量", "标本质量"),
            option("申请信息", "申请信息"),
            option("采集容器", "采集容器"),
            option("运输保存", "运输保存"),
            option("其他", "其他")
        ));
        result.put("unqualifiedTypes", Arrays.asList(
            option("标本量不足", "标本量不足"),
            option("标本溶血", "标本溶血"),
            option("标本脂血", "标本脂血"),
            option("标本凝集", "标本凝集"),
            option("容器错误", "容器错误"),
            option("信息不符", "信息不符"),
            option("条码错误", "条码错误"),
            option("超时送检", "超时送检"),
            option("其他", "其他")
        ));
        result.put("handlingMeasures", Arrays.asList(
            option("重新采样", "重新采样"),
            option("补做检测", "补做检测"),
            option("让步检验", "让步检验"),
            option("无需处理", "无需处理"),
            option("其他", "其他")
        ));
        return result;
    }

    private BgxtSampleReceiveRecord toReceiveRecord(
            Map<String, Object> sample,
            Map<String, Object> payload,
            String receiverCode,
            String receiverName,
            Integer resolvedInstrumentId) {
        BgxtSampleReceiveRecord record = new BgxtSampleReceiveRecord();
        record.setBrxxId(integer(sample, "sampleId"));
        record.setBarcode(string(sample.get("barcode")));
        record.setPatientId(string(sample.get("patientId")));
        record.setPatientName(string(sample.get("patientName")));
        record.setSex(string(sample.get("sex")));
        record.setAge(string(sample.get("age")));
        record.setPatientType(string(sample.get("patientType")));
        record.setProjectName(string(sample.get("projectName")));
        record.setSampleNo(string(sample.get("sampleNo")));
        record.setInstrumentId(integer(sample, "instrumentId"));
        record.setInstrumentName(string(sample.get("instrumentName")));
        record.setPrice(decimal(sample.get("price")));
        record.setSampleType(string(sample.get("sampleType")));
        record.setIdNumber(string(sample.get("idNumber")));
        record.setPhone(string(sample.get("phone")));
        record.setDepartment(string(sample.get("department")));
        record.setBedNumber(string(sample.get("bedNumber")));
        record.setUrgency(integer(sample, "urgency"));
        record.setExternalFlag(integer(sample, "externalFlag"));
        record.setReceiveTime(LocalDateTime.now());
        record.setReceiverCode(receiverCode);
        record.setReceiverName(receiverName);
        record.setCanceled(0);

        if (resolvedInstrumentId != null) {
            record.setInstrumentId(resolvedInstrumentId);
            List<String> names = jdbcTemplate.queryForList(
                "SELECT sbmc FROM sys_sbdjb WHERE sb_djid = ? LIMIT 1",
                String.class,
                record.getInstrumentId()
            );
            record.setInstrumentName(names.isEmpty() ? record.getInstrumentName() : names.get(0));
        }
        return record;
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

    private void require(Map<String, Object> payload, String key, String label) {
        if (text(payload, key) == null) {
            throw new IllegalArgumentException(label + "不能为空");
        }
    }

    private String resolveOperatorName(String code) {
        List<String> names = jdbcTemplate.queryForList(
            "SELECT czyxm FROM sys_czydm WHERE czydm = ? LIMIT 1",
            String.class,
            code
        );
        return names.isEmpty() ? code : names.get(0);
    }

    private Map<String, Object> option(String value, String label) {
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

    private String text(Map<String, Object> source, String key) {
        if (source == null || source.get(key) == null) {
            return null;
        }
        String value = String.valueOf(source.get(key)).trim();
        return value.isEmpty() ? null : value;
    }

    private String firstText(Map<String, Object> source, String... keys) {
        for (String key : keys) {
            String value = text(source, key);
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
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
        } catch (Exception ignored) {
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

    private BigDecimal decimal(Object value) {
        if (value == null || String.valueOf(value).trim().isEmpty()) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception ignored) {
            return BigDecimal.ZERO;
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
