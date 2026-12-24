package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.QcLotChange;
import com.lis.entity.QcLotChangeItem;
import com.lis.entity.QcLotVersion;
import com.lis.entity.QcReagent;
import com.lis.entity.SysZkpd;
import com.lis.entity.ZkNyzkxm;
import com.lis.mapper.QcLotChangeItemMapper;
import com.lis.mapper.QcLotChangeMapper;
import com.lis.mapper.QcLotVersionMapper;
import com.lis.mapper.QcReagentMapper;
import com.lis.mapper.SysZkpdMapper;
import com.lis.mapper.ZkNyzkxmMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

/** 质控品/试剂换批流程服务。 */
@Service
@Slf4j
public class QcLotChangeService {

    private static final DateTimeFormatter DATE_TIME_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private QcLotChangeMapper changeMapper;
    @Autowired
    private QcLotChangeItemMapper itemMapper;
    @Autowired
    private QcLotVersionMapper versionMapper;
    @Autowired
    private SysZkpdMapper sysZkpdMapper;
    @Autowired
    private ZkNyzkxmMapper zkNyzkxmMapper;
    @Autowired
    private QcReagentMapper qcReagentMapper;

    public List<Map<String, Object>> listChanges(Integer zkpid, String status, String keyword) {
        List<Map<String, Object>> list = changeMapper.selectChangeList(zkpid, str(status), str(keyword));
        for (Map<String, Object> row : list) {
            row.put("typeLabel", typeLabel(text(row.get("change_type"))));
            row.put("statusLabel", statusLabel(text(row.get("status"))));
        }
        return list;
    }

    public Map<String, Object> getChangeDetail(Integer changeId) {
        Map<String, Object> detail = changeMapper.selectChangeDetail(changeId);
        if (detail == null) {
            return new LinkedHashMap<>();
        }
        detail.put("typeLabel", typeLabel(text(detail.get("change_type"))));
        detail.put("statusLabel", statusLabel(text(detail.get("status"))));
        detail.put("items", itemMapper.selectChangeItems(changeId));
        return detail;
    }

    public List<Map<String, Object>> listVersions(Integer zkpid, Integer zkxmid, String status) {
        return versionMapper.selectVersions(zkpid, zkxmid, str(status));
    }

    @Transactional
    public Map<String, Object> createChange(Map<String, Object> payload) {
        Map<String, Object> validation = validateHeader(payload, null);
        if (!Boolean.TRUE.equals(validation.get("success"))) {
            return validation;
        }
        QcLotChange change = fromPayload(new QcLotChange(), payload);
        change.setChangeNo("HB" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss")) + randomSuffix());
        change.setStatus("DRAFT");
        change.setCreateTime(LocalDateTime.now());
        change.setUpdateTime(LocalDateTime.now());
        changeMapper.insert(change);
        saveItems(change.getChangeId(), payload.get("items"));
        Map<String, Object> result = ok("换批单已保存为草稿");
        result.put("changeId", change.getChangeId());
        result.put("changeNo", change.getChangeNo());
        return result;
    }

    @Transactional
    public Map<String, Object> updateChange(Integer changeId, Map<String, Object> payload) {
        QcLotChange existing = changeMapper.selectById(changeId);
        if (existing == null) {
            return fail("换批单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return fail("只有草稿状态的换批单可以修改");
        }
        Map<String, Object> validation = validateHeader(payload, changeId);
        if (!Boolean.TRUE.equals(validation.get("success"))) {
            return validation;
        }
        QcLotChange updated = fromPayload(existing, payload);
        updated.setChangeId(changeId);
        updated.setUpdateTime(LocalDateTime.now());
        changeMapper.updateById(updated);
        if (payload.containsKey("items")) {
            itemMapper.deleteByChangeId(changeId);
            saveItems(changeId, payload.get("items"));
        }
        return ok("保存成功");
    }

    @Transactional
    public Map<String, Object> deleteChange(Integer changeId) {
        QcLotChange existing = changeMapper.selectById(changeId);
        if (existing == null) {
            return fail("换批单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return fail("只有草稿状态的换批单可以删除");
        }
        itemMapper.deleteByChangeId(changeId);
        changeMapper.deleteById(changeId);
        return ok("删除成功");
    }

    @Transactional
    public Map<String, Object> submitChange(Integer changeId, Map<String, Object> payload) {
        QcLotChange existing = changeMapper.selectById(changeId);
        if (existing == null) {
            return fail("换批单不存在");
        }
        if (!"DRAFT".equals(existing.getStatus())) {
            return fail("只有草稿状态的换批单可以提交复核");
        }
        if (itemMapper.selectChangeItems(changeId).isEmpty()) {
            return fail("请至少添加一个换批项目");
        }
        existing.setStatus("PENDING_REVIEW");
        existing.setOperatorId(str(payload == null ? null : payload.get("operatorId")));
        existing.setOperatorName(str(payload == null ? null : payload.get("operatorName")));
        existing.setUpdateTime(LocalDateTime.now());
        changeMapper.updateById(existing);
        return ok("已提交复核");
    }

    @Transactional
    public Map<String, Object> reviewChange(Integer changeId, Map<String, Object> payload) {
        QcLotChange existing = changeMapper.selectById(changeId);
        if (existing == null) {
            return fail("换批单不存在");
        }
        if (!"PENDING_REVIEW".equals(existing.getStatus())) {
            return fail("只有待复核状态可以执行复核");
        }
        boolean approved = payload != null && Boolean.TRUE.equals(payload.get("approved"));
        existing.setReviewerId(str(payload == null ? null : payload.get("reviewerId")));
        existing.setReviewerName(str(payload == null ? null : payload.get("reviewerName")));
        existing.setConclusion(approved ? "APPROVED" : "REJECTED");
        existing.setConclusionRemark(str(payload == null ? null : payload.get("conclusionRemark")));
        existing.setReviewTime(LocalDateTime.now());
        existing.setStatus(approved ? "APPROVED" : "REJECTED");
        existing.setUpdateTime(LocalDateTime.now());
        changeMapper.updateById(existing);
        return ok(approved ? "复核通过，可执行换批" : "已驳回");
    }

    /**
     * 激活换批单。旧版本先关闭，再生成新版本，最后更新质控品当前配置和项目当前靶值。
     * 质控结果录入时会保存这里生成的快照，保证历史结果不会被后续换批重算。
     */
    @Transactional
    public Map<String, Object> activateChange(Integer changeId, Map<String, Object> payload) {
        QcLotChange change = changeMapper.selectById(changeId);
        if (change == null) {
            return fail("换批单不存在");
        }
        if (!"APPROVED".equals(change.getStatus())) {
            return fail("只有复核通过的换批单可以执行换批");
        }
        List<Map<String, Object>> items = itemMapper.selectChangeItems(changeId);
        if (items.isEmpty()) {
            return fail("换批单没有项目明细");
        }

        LocalDateTime effectiveFrom = LocalDateTime.now();
        for (Map<String, Object> item : items) {
            Integer zkxmid = integer(item.get("zkxmid"));
            if (zkxmid == null) {
                continue;
            }
            versionMapper.closeActiveVersion(zkxmid, changeId);

            QcLotVersion version = new QcLotVersion();
            version.setZkpid(change.getZkpid());
            version.setSbDjid(change.getSbDjid());
            version.setZkxmid(zkxmid);
            version.setQcBatch(firstNonBlank(change.getNewQcBatch(), change.getOldQcBatch()));
            version.setQcLevel(firstNonBlank(text(item.get("qc_level")), change.getNewQcLevel(), change.getOldQcLevel()));
            version.setReagentId(change.getNewReagentId() != null ? change.getNewReagentId() : change.getOldReagentId());
            version.setReagentBatch(firstNonBlank(change.getNewReagentBatch(), change.getOldReagentBatch()));
            version.setBottleNo(firstNonBlank(change.getNewBottleNo(), change.getOldBottleNo()));
            version.setTargetBz(firstNonBlank(text(item.get("new_target_bz")), text(item.get("old_target_bz"))));
            version.setTargetBzc(firstNonBlank(text(item.get("new_target_bzc")), text(item.get("old_target_bzc"))));
            version.setZkdz(firstNonBlank(text(item.get("new_zkdz")), text(item.get("old_zkdz"))));
            version.setZkgz(firstNonBlank(text(item.get("new_zkgz")), text(item.get("old_zkgz"))));
            version.setEffectiveFrom(effectiveFrom);
            version.setStatus("ACTIVE");
            version.setChangeId(changeId);
            version.setCreateTime(effectiveFrom);
            version.setUpdateTime(effectiveFrom);
            versionMapper.insert(version);

            ZkNyzkxm project = zkNyzkxmMapper.selectById(zkxmid);
            if (project != null) {
                project.setBz(version.getTargetBz());
                project.setBzc(version.getTargetBzc());
                project.setZkdz(version.getZkdz());
                project.setZkgz(version.getZkgz());
                project.setBc(version.getQcLevel());
                zkNyzkxmMapper.updateById(project);
            }
        }

        SysZkpd product = sysZkpdMapper.selectById(change.getZkpid());
        if (product != null) {
            if (notBlank(change.getNewQcBatch())) {
                product.setPh(change.getNewQcBatch());
            }
            if (change.getNewReagentId() != null) {
                product.setSjid(change.getNewReagentId());
            }
            if (change.getNewQcQyrq() != null) {
                product.setQyrq(change.getNewQcQyrq());
            }
            if (change.getNewQcSxrq() != null) {
                product.setSxrq(change.getNewQcSxrq());
            }
            product.setSyrq(effectiveFrom);
            sysZkpdMapper.updateById(product);
        }

        QueryWrapper<QcLotChange> previousActive = new QueryWrapper<QcLotChange>()
                .eq("zkpid", change.getZkpid())
                .eq("status", "ACTIVE")
                .ne("change_id", changeId);
        if (change.getSbDjid() != null) {
            previousActive.eq("sb_djid", change.getSbDjid());
        }
        QcLotChange close = new QcLotChange();
        close.setStatus("CLOSED");
        close.setUpdateTime(LocalDateTime.now());
        changeMapper.update(close, previousActive);

        change.setStatus("ACTIVE");
        change.setChangeTime(effectiveFrom);
        change.setOperatorId(str(payload == null ? null : payload.get("operatorId")));
        change.setOperatorName(str(payload == null ? null : payload.get("operatorName")));
        change.setUpdateTime(effectiveFrom);
        changeMapper.updateById(change);
        return ok("换批已生效，质控结果将按新批号写入版本快照");
    }

    /** 获取当前有效批号快照；没有版本记录时回退到当前质控项目配置。 */
    public Map<String, Object> getResultSnapshot(Integer zkxmid) {
        Map<String, Object> version = versionMapper.selectActiveVersion(zkxmid);
        Map<String, Object> current = versionMapper.selectCurrentSnapshot(zkxmid);
        Map<String, Object> result = new HashMap<>();
        if (current != null) {
            copyIfPresent(current, result, "lotVersionId", "lot_version_id");
            copyIfPresent(current, result, "qcBatch", "qc_batch");
            copyIfPresent(current, result, "qcLevel", "qc_level");
            copyIfPresent(current, result, "reagentBatch", "reagent_batch");
            copyIfPresent(current, result, "targetBz", "target_bz");
            copyIfPresent(current, result, "targetBzc", "target_bzc");
            copyIfPresent(current, result, "zkdz", "zkdz");
            copyIfPresent(current, result, "zkgz", "zkgz");
        }
        if (version != null) {
            copyIfPresent(version, result, "lotVersionId", "lot_version_id");
            copyIfPresent(version, result, "qcBatch", "qc_batch");
            copyIfPresent(version, result, "qcLevel", "qc_level");
            copyIfPresent(version, result, "reagentBatch", "reagent_batch");
            copyIfPresent(version, result, "targetBz", "target_bz");
            copyIfPresent(version, result, "targetBzc", "target_bzc");
            copyIfPresent(version, result, "zkdz", "zkdz");
            copyIfPresent(version, result, "zkgz", "zkgz");
        }
        return result;
    }

    private Map<String, Object> validateHeader(Map<String, Object> payload, Integer changeId) {
        if (payload == null) {
            return fail("参数不能为空");
        }
        Integer zkpid = integer(payload.get("zkpid"));
        String changeType = str(payload.get("changeType"));
        if (zkpid == null || sysZkpdMapper.selectById(zkpid) == null) {
            return fail("请选择有效的质控品");
        }
        if (!isValidType(changeType)) {
            return fail("换批类型不正确");
        }
        String newBatch = str(payload.get("newQcBatch"));
        if (newBatch.isEmpty() && !"SAME_REAGENT_LOT".equals(changeType) && !"NEW_REAGENT_LOT".equals(changeType)) {
            return fail("新质控品批号不能为空");
        }
        Object items = payload.get("items");
        if (changeId == null && (!(items instanceof List) || ((List<?>) items).isEmpty())) {
            return fail("请至少添加一个换批项目");
        }
        return ok("校验通过");
    }

    private void saveItems(Integer changeId, Object itemPayload) {
        if (!(itemPayload instanceof List)) {
            return;
        }
        List<?> items = (List<?>) itemPayload;
        for (Object raw : items) {
            if (!(raw instanceof Map)) {
                continue;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> item = (Map<String, Object>) raw;
            Integer zkxmid = integer(item.get("zkxmid"));
            if (zkxmid == null) {
                continue;
            }
            ZkNyzkxm project = zkNyzkxmMapper.selectById(zkxmid);
            if (project == null) {
                throw new IllegalArgumentException("换批项目不存在: " + zkxmid);
            }
            QcLotChangeItem entity = new QcLotChangeItem();
            entity.setChangeId(changeId);
            entity.setZkxmid(zkxmid);
            entity.setQcLevel(str(item.get("qcLevel")));
            entity.setOldTargetBz(firstNonBlank(str(item.get("oldTargetBz")), project.getBz()));
            entity.setOldTargetBzc(firstNonBlank(str(item.get("oldTargetBzc")), project.getBzc()));
            entity.setNewTargetBz(firstNonBlank(str(item.get("newTargetBz")), entity.getOldTargetBz()));
            entity.setNewTargetBzc(firstNonBlank(str(item.get("newTargetBzc")), entity.getOldTargetBzc()));
            entity.setOldZkdz(firstNonBlank(str(item.get("oldZkdz")), project.getZkdz()));
            entity.setOldZkgz(firstNonBlank(str(item.get("oldZkgz")), project.getZkgz()));
            entity.setNewZkdz(firstNonBlank(str(item.get("newZkdz")), entity.getOldZkdz()));
            entity.setNewZkgz(firstNonBlank(str(item.get("newZkgz")), entity.getOldZkgz()));
            entity.setOldBatchMean(str(item.get("oldBatchMean")));
            entity.setOldBatchSd(str(item.get("oldBatchSd")));
            entity.setNewBatchMean(str(item.get("newBatchMean")));
            entity.setNewBatchSd(str(item.get("newBatchSd")));
            entity.setAllowedBias(str(item.get("allowedBias")));
            entity.setBiasValue(calculateBias(entity));
            entity.setPassFlag(resolvePassFlag(item.get("passFlag"), entity));
            entity.setRemark(str(item.get("remark")));
            entity.setCreateTime(LocalDateTime.now());
            entity.setUpdateTime(LocalDateTime.now());
            itemMapper.insert(entity);
        }
    }

    private String calculateBias(QcLotChangeItem item) {
        BigDecimal oldValue = decimal(item.getOldTargetBz());
        BigDecimal newValue = decimal(item.getNewTargetBz());
        if (oldValue == null || newValue == null || oldValue.compareTo(BigDecimal.ZERO) == 0) {
            return "";
        }
        return newValue.subtract(oldValue)
                .divide(oldValue.abs(), 6, RoundingMode.HALF_UP)
                .multiply(BigDecimal.valueOf(100))
                .setScale(4, RoundingMode.HALF_UP)
                .toPlainString();
    }

    private Integer resolvePassFlag(Object supplied, QcLotChangeItem item) {
        if (supplied != null) {
            if (supplied instanceof Boolean) {
                return ((Boolean) supplied) ? 1 : 0;
            }
            Integer value = integer(supplied);
            if (value != null) {
                return value == 0 ? 0 : 1;
            }
        }
        BigDecimal allowed = decimal(item.getAllowedBias());
        BigDecimal bias = decimal(item.getBiasValue());
        if (allowed == null || bias == null) {
            return null;
        }
        return bias.abs().compareTo(allowed.abs()) <= 0 ? 1 : 0;
    }

    private QcLotChange fromPayload(QcLotChange change, Map<String, Object> payload) {
        change.setChangeType(str(payload.get("changeType")));
        change.setZkpid(integer(payload.get("zkpid")));
        change.setSbDjid(integer(payload.get("sbDjid")));
        change.setOldQcBatch(str(payload.get("oldQcBatch")));
        change.setNewQcBatch(str(payload.get("newQcBatch")));
        change.setOldQcLevel(str(payload.get("oldQcLevel")));
        change.setNewQcLevel(str(payload.get("newQcLevel")));
        change.setOldQcQyrq(date(payload.get("oldQcQyrq")));
        change.setNewQcQyrq(date(payload.get("newQcQyrq")));
        change.setOldQcSxrq(date(payload.get("oldQcSxrq")));
        change.setNewQcSxrq(date(payload.get("newQcSxrq")));
        change.setOldBottleNo(str(payload.get("oldBottleNo")));
        change.setNewBottleNo(str(payload.get("newBottleNo")));
        change.setOldReagentId(integer(payload.get("oldReagentId")));
        change.setNewReagentId(integer(payload.get("newReagentId")));
        change.setOldReagentBatch(str(payload.get("oldReagentBatch")));
        change.setNewReagentBatch(str(payload.get("newReagentBatch")));
        change.setChangeReason(str(payload.get("changeReason")));
        change.setChangeReasonDesc(str(payload.get("changeReasonDesc")));
        change.setPlanTime(dateTime(payload.get("planTime")));
        change.setAttachmentUrl(str(payload.get("attachmentUrl")));
        change.setRemark(str(payload.get("remark")));
        return change;
    }

    private boolean isValidType(String type) {
        return "SAME_QC_LOT".equals(type)
                || "NEW_QC_LOT".equals(type)
                || "SAME_REAGENT_LOT".equals(type)
                || "NEW_REAGENT_LOT".equals(type);
    }

    private String typeLabel(String type) {
        if (type == null) return "";
        switch (type) {
            case "SAME_QC_LOT": return "同质控品批号换瓶";
            case "NEW_QC_LOT": return "新质控品批号";
            case "SAME_REAGENT_LOT": return "同试剂批号换瓶";
            case "NEW_REAGENT_LOT": return "新试剂批号";
            default: return type;
        }
    }

    private String statusLabel(String status) {
        if (status == null) return "";
        switch (status) {
            case "DRAFT": return "草稿";
            case "PENDING_REVIEW": return "待复核";
            case "APPROVED": return "复核通过";
            case "REJECTED": return "已驳回";
            case "ACTIVE": return "已生效";
            case "CLOSED": return "已关闭";
            default: return status;
        }
    }

    private static String randomSuffix() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 4).toUpperCase(Locale.ROOT);
    }

    public Map<String, Object> activeVersion(Integer zkxmid) {
        return versionMapper.selectActiveVersion(zkxmid);
    }

    private static void copyIfPresent(Map<String, Object> source, Map<String, Object> target, String targetKey, String sourceKey) {
        Object value = source.get(sourceKey);
        if (value != null) {
            target.put(targetKey, value);
        }
    }

    private static String firstNonBlank(String... values) {
        if (values == null) return "";
        for (String value : values) {
            if (notBlank(value)) return value;
        }
        return "";
    }

    private static boolean notBlank(String value) {
        return value != null && !value.trim().isEmpty();
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static String text(Object value) {
        return value == null ? "" : String.valueOf(value);
    }

    private static Integer integer(Object value) {
        if (value == null || "".equals(value)) return null;
        try {
            return new BigDecimal(String.valueOf(value)).intValue();
        } catch (Exception e) {
            return null;
        }
    }

    private static BigDecimal decimal(String value) {
        if (!notBlank(value)) return null;
        try {
            return new BigDecimal(value.trim());
        } catch (Exception e) {
            return null;
        }
    }

    private static LocalDate date(Object value) {
        String text = str(value);
        if (text.isEmpty()) return null;
        try {
            return LocalDate.parse(text.substring(0, Math.min(10, text.length())));
        } catch (Exception e) {
            return null;
        }
    }

    private static LocalDateTime dateTime(Object value) {
        String text = str(value).replace('T', ' ');
        if (text.isEmpty()) return null;
        try {
            if (text.length() == 10) text += " 00:00:00";
            if (text.length() == 16) text += ":00";
            return LocalDateTime.parse(text, DATE_TIME_FORMATTER);
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(text);
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private static Map<String, Object> ok(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", true);
        result.put("message", message);
        return result;
    }

    private static Map<String, Object> fail(String message) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("success", false);
        result.put("message", message);
        return result;
    }
}
