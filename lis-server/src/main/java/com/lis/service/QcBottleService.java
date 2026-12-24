package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.QcBottle;
import com.lis.entity.QcBottleItem;
import com.lis.entity.QcLotVersion;
import com.lis.entity.SysZkpd;
import com.lis.entity.ZkNyzkxm;
import com.lis.mapper.QcBottleItemMapper;
import com.lis.mapper.QcBottleMapper;
import com.lis.mapper.QcLotVersionMapper;
import com.lis.mapper.SysZkpdMapper;
import com.lis.mapper.ZkNyzkxmMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 质控瓶快捷管理服务。 */
@Service
public class QcBottleService {

    @Autowired
    private QcBottleMapper bottleMapper;
    @Autowired
    private QcBottleItemMapper bottleItemMapper;
    @Autowired
    private QcLotVersionMapper versionMapper;
    @Autowired
    private SysZkpdMapper sysZkpdMapper;
    @Autowired
    private ZkNyzkxmMapper zkNyzkxmMapper;
    @Autowired
    private QcReagentService qcReagentService;

    public List<Map<String, Object>> listBottles(Integer zkpid, String status) {
        refreshExpiredBottles();
        List<Map<String, Object>> list = bottleMapper.selectBottles(zkpid, str(status));
        for (Map<String, Object> row : list) {
            row.put("statusLabel", statusLabel(text(row.get("status"))));
        }
        return list;
    }

    public Map<String, Object> getBottleDetail(Integer bottleId) {
        refreshExpiredBottles();
        Map<String, Object> detail = bottleMapper.selectBottleDetail(bottleId);
        if (detail == null) {
            return new LinkedHashMap<>();
        }
        detail.put("statusLabel", statusLabel(text(detail.get("status"))));
        detail.put("items", bottleItemMapper.selectBottleItems(bottleId));
        return detail;
    }

    @Transactional
    public Map<String, Object> createBottle(Map<String, Object> payload) {
        Map<String, Object> validation = validate(payload, null);
        if (!Boolean.TRUE.equals(validation.get("success"))) {
            return validation;
        }
        QcBottle bottle = fromPayload(new QcBottle(), payload);
        bottle.setStatus("PENDING");
        bottle.setCreateTime(LocalDateTime.now());
        bottle.setUpdateTime(LocalDateTime.now());
        bottleMapper.insert(bottle);
        saveItems(bottle.getBottleId(), bottle.getZkpid(), payload.get("items"));
        Map<String, Object> result = ok("质控瓶已保存，可启用");
        result.put("bottleId", bottle.getBottleId());
        return result;
    }

    @Transactional
    public Map<String, Object> updateBottle(Integer bottleId, Map<String, Object> payload) {
        QcBottle existing = bottleMapper.selectById(bottleId);
        if (existing == null) {
            return fail("质控瓶不存在");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            return fail("只有待启用状态的质控瓶可以修改");
        }
        Map<String, Object> validation = validate(payload, bottleId);
        if (!Boolean.TRUE.equals(validation.get("success"))) {
            return validation;
        }
        QcBottle updated = fromPayload(existing, payload);
        updated.setBottleId(bottleId);
        updated.setUpdateTime(LocalDateTime.now());
        bottleMapper.updateById(updated);
        if (payload.containsKey("items")) {
            bottleItemMapper.deleteByBottleId(bottleId);
            saveItems(bottleId, updated.getZkpid(), payload.get("items"));
        }
        return ok("保存成功");
    }

    @Transactional
    public Map<String, Object> deleteBottle(Integer bottleId) {
        QcBottle existing = bottleMapper.selectById(bottleId);
        if (existing == null) {
            return fail("质控瓶不存在");
        }
        if (!"PENDING".equals(existing.getStatus())) {
            return fail("只有待启用状态的质控瓶可以删除，历史瓶信息需要保留");
        }
        bottleItemMapper.deleteByBottleId(bottleId);
        bottleMapper.deleteById(bottleId);
        return ok("删除成功");
    }

    @Transactional
    public Map<String, Object> activateBottle(Integer bottleId, Map<String, Object> payload) {
        QcBottle bottle = bottleMapper.selectById(bottleId);
        if (bottle == null) {
            return fail("质控瓶不存在");
        }
        if (!"PENDING".equals(bottle.getStatus())) {
            return fail("只有待启用状态的质控瓶可以启用");
        }
        if (bottle.getExpiryDate() != null && bottle.getExpiryDate().isBefore(LocalDate.now())) {
            return fail("该质控瓶已过失效日期，不能启用");
        }
        if (bottle.getReagentId() != null && !qcReagentService.isAvailable(bottle.getReagentId())) {
            return fail("该质控瓶关联的试剂不存在、已停用或已失效");
        }

        List<Map<String, Object>> items = bottleItemMapper.selectBottleItems(bottleId);
        if (items.isEmpty()) {
            return fail("质控瓶没有项目明细，不能启用");
        }

        LocalDateTime effectiveFrom = LocalDateTime.now();

        QueryWrapper<QcBottle> previousActive = new QueryWrapper<QcBottle>()
                .eq("zkpid", bottle.getZkpid())
                .eq("status", "ACTIVE")
                .ne("bottle_id", bottleId);
        List<QcBottle> previousBottles = bottleMapper.selectList(previousActive);
        for (QcBottle previousBottle : previousBottles) {
            List<Map<String, Object>> previousItems = bottleItemMapper.selectBottleItems(previousBottle.getBottleId());
            for (Map<String, Object> previousItem : previousItems) {
                Integer previousZkxmid = integer(previousItem.get("zkxmid"));
                if (previousZkxmid != null) {
                    versionMapper.closeActiveVersion(previousZkxmid, null);
                }
            }
        }

        for (Map<String, Object> item : items) {
            Integer zkxmid = integer(item.get("zkxmid"));
            ZkNyzkxm project = zkxmid == null ? null : zkNyzkxmMapper.selectById(zkxmid);
            if (project == null || !bottle.getZkpid().equals(project.getZkpid())) {
                return fail("质控瓶项目不属于当前质控品");
            }

            versionMapper.closeActiveVersion(zkxmid, null);
            QcLotVersion version = new QcLotVersion();
            version.setZkpid(bottle.getZkpid());
            version.setSbDjid(bottle.getSbDjid());
            version.setZkxmid(zkxmid);
            version.setQcBatch(bottle.getQcBatch());
            version.setQcLevel(firstNonBlank(bottle.getQcLevel(), project.getBc()));
            version.setReagentId(bottle.getReagentId());
            version.setReagentBatch(bottle.getReagentBatch());
            version.setBottleNo(bottle.getBottleNo());
            version.setTargetBz(firstNonBlank(text(item.get("target_bz")), project.getBz()));
            version.setTargetBzc(firstNonBlank(text(item.get("target_bzc")), project.getBzc()));
            version.setZkdz(firstNonBlank(text(item.get("zkdz")), project.getZkdz()));
            version.setZkgz(firstNonBlank(text(item.get("zkgz")), project.getZkgz()));
            version.setEffectiveFrom(effectiveFrom);
            version.setStatus("ACTIVE");
            version.setBottleId(bottleId);
            version.setCreateTime(effectiveFrom);
            version.setUpdateTime(effectiveFrom);
            versionMapper.insert(version);

            project.setBz(version.getTargetBz());
            project.setBzc(version.getTargetBzc());
            project.setZkdz(version.getZkdz());
            project.setZkgz(version.getZkgz());
            project.setBc(version.getQcLevel());
            zkNyzkxmMapper.updateById(project);
        }

        QcBottle stopped = new QcBottle();
        stopped.setStatus("STOPPED");
        stopped.setStopTime(effectiveFrom);
        stopped.setUpdateTime(effectiveFrom);
        bottleMapper.update(stopped, previousActive);

        SysZkpd product = sysZkpdMapper.selectById(bottle.getZkpid());
        if (product != null) {
            product.setPh(bottle.getQcBatch());
            product.setSjid(bottle.getReagentId());
            product.setQyrq(bottle.getOpenDate());
            product.setSxrq(bottle.getExpiryDate());
            product.setSyrq(effectiveFrom);
            if (notBlank(bottle.getQcLevel())) {
                product.setSp(bottle.getQcLevel());
            }
            sysZkpdMapper.updateById(product);
        }

        bottle.setStatus("ACTIVE");
        bottle.setActivateTime(effectiveFrom);
        bottle.setOperatorId(str(payload == null ? null : payload.get("operatorId")));
        bottle.setOperatorName(str(payload == null ? null : payload.get("operatorName")));
        bottle.setUpdateTime(effectiveFrom);
        bottleMapper.updateById(bottle);
        return ok("质控瓶已启用，当前批次已切换");
    }

    @Transactional
    public Map<String, Object> stopBottle(Integer bottleId, Map<String, Object> payload) {
        QcBottle bottle = bottleMapper.selectById(bottleId);
        if (bottle == null) {
            return fail("质控瓶不存在");
        }
        if (!"ACTIVE".equals(bottle.getStatus()) && !"PENDING".equals(bottle.getStatus())) {
            return fail("当前状态不能停用");
        }
        LocalDateTime now = LocalDateTime.now();
        if ("ACTIVE".equals(bottle.getStatus())) {
            List<Map<String, Object>> items = bottleItemMapper.selectBottleItems(bottleId);
            for (Map<String, Object> item : items) {
                Integer zkxmid = integer(item.get("zkxmid"));
                if (zkxmid != null) {
                    versionMapper.closeActiveVersion(zkxmid, null);
                }
            }
        }
        bottle.setStatus("STOPPED");
        bottle.setStopTime(now);
        bottle.setOperatorId(str(payload == null ? null : payload.get("operatorId")));
        bottle.setOperatorName(str(payload == null ? null : payload.get("operatorName")));
        bottle.setUpdateTime(now);
        bottleMapper.updateById(bottle);
        return ok("质控瓶已停用");
    }

    private Map<String, Object> validate(Map<String, Object> payload, Integer bottleId) {
        if (payload == null) {
            return fail("参数不能为空");
        }
        Integer zkpid = integer(payload.get("zkpid"));
        String batch = str(payload.get("qcBatch"));
        if (zkpid == null || sysZkpdMapper.selectById(zkpid) == null) {
            return fail("请选择有效的质控品");
        }
        if (batch.isEmpty()) {
            return fail("质控批号不能为空");
        }
        LocalDate openDate = date(payload.get("openDate"));
        LocalDate expiryDate = date(payload.get("expiryDate"));
        if (openDate != null && expiryDate != null && expiryDate.isBefore(openDate)) {
            return fail("到期日期不能早于开瓶日期");
        }
        Integer reagentId = integer(payload.get("reagentId"));
        if (reagentId != null && !qcReagentService.isAvailable(reagentId)) {
            return fail("所选试剂不存在、已停用或已失效");
        }

        QueryWrapper<QcBottle> duplicate = new QueryWrapper<QcBottle>()
                .eq("zkpid", zkpid)
                .eq("qc_batch", batch)
                .eq("bottle_no", str(payload.get("bottleNo")));
        if (bottleId != null) {
            duplicate.ne("bottle_id", bottleId);
        }
        Long count = bottleMapper.selectCount(duplicate);
        if (count != null && count > 0) {
            return fail("该质控品下相同批号和瓶号已经存在");
        }
        return ok("校验通过");
    }

    private void saveItems(Integer bottleId, Integer zkpid, Object rawItems) {
        if (rawItems instanceof List && !((List<?>) rawItems).isEmpty()) {
            for (Object raw : (List<?>) rawItems) {
                if (!(raw instanceof Map)) continue;
                @SuppressWarnings("unchecked")
                Map<String, Object> item = (Map<String, Object>) raw;
                Integer zkxmid = integer(item.get("zkxmid"));
                ZkNyzkxm project = zkxmid == null ? null : zkNyzkxmMapper.selectById(zkxmid);
                if (project == null || !zkpid.equals(project.getZkpid())) {
                    throw new IllegalArgumentException("质控瓶项目不属于当前质控品");
                }
                QcBottleItem entity = new QcBottleItem();
                entity.setBottleId(bottleId);
                entity.setZkxmid(zkxmid);
                entity.setTargetBz(firstNonBlank(str(item.get("targetBz")), project.getBz()));
                entity.setTargetBzc(firstNonBlank(str(item.get("targetBzc")), project.getBzc()));
                entity.setZkdz(firstNonBlank(str(item.get("zkdz")), project.getZkdz()));
                entity.setZkgz(firstNonBlank(str(item.get("zkgz")), project.getZkgz()));
                entity.setBatchMean(str(item.get("batchMean")));
                entity.setBatchSd(str(item.get("batchSd")));
                entity.setRemark(str(item.get("remark")));
                entity.setCreateTime(LocalDateTime.now());
                entity.setUpdateTime(LocalDateTime.now());
                bottleItemMapper.insert(entity);
            }
            return;
        }

        List<ZkNyzkxm> projects = zkNyzkxmMapper.selectList(new QueryWrapper<ZkNyzkxm>().eq("zkpid", zkpid));
        for (ZkNyzkxm project : projects) {
            QcBottleItem entity = new QcBottleItem();
            entity.setBottleId(bottleId);
            entity.setZkxmid(project.getZkxmid());
            entity.setTargetBz(project.getBz());
            entity.setTargetBzc(project.getBzc());
            entity.setZkdz(project.getZkdz());
            entity.setZkgz(project.getZkgz());
            entity.setCreateTime(LocalDateTime.now());
            entity.setUpdateTime(LocalDateTime.now());
            bottleItemMapper.insert(entity);
        }
    }

    private QcBottle fromPayload(QcBottle bottle, Map<String, Object> payload) {
        bottle.setZkpid(integer(payload.get("zkpid")));
        bottle.setSbDjid(integer(payload.get("sbDjid")));
        bottle.setQcBatch(str(payload.get("qcBatch")));
        bottle.setQcLevel(str(payload.get("qcLevel")));
        bottle.setBottleNo(str(payload.get("bottleNo")));
        bottle.setOpenDate(date(payload.get("openDate")));
        bottle.setExpiryDate(date(payload.get("expiryDate")));
        bottle.setReagentId(integer(payload.get("reagentId")));
        bottle.setReagentBatch(str(payload.get("reagentBatch")));
        bottle.setOperatorId(str(payload.get("operatorId")));
        bottle.setOperatorName(str(payload.get("operatorName")));
        bottle.setRemark(str(payload.get("remark")));
        return bottle;
    }

    public List<ZkNyzkxm> currentProjects(Integer zkpid) {
        if (zkpid == null) return new ArrayList<>();
        return zkNyzkxmMapper.selectList(new QueryWrapper<ZkNyzkxm>().eq("zkpid", zkpid));
    }

    private void refreshExpiredBottles() {
        bottleMapper.markExpiredBottles();
        bottleMapper.closeExpiredBottleVersions();
    }

    private static String statusLabel(String status) {
        if (status == null) return "";
        switch (status) {
            case "PENDING": return "待启用";
            case "ACTIVE": return "使用中";
            case "STOPPED": return "已停用";
            case "EXPIRED": return "已失效";
            default: return status;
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
            return Integer.valueOf(String.valueOf(value).trim());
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
