package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.QcReagent;
import com.lis.entity.SysZkpd;
import com.lis.mapper.QcReagentMapper;
import com.lis.mapper.SysZkpdMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** 质控试剂维护服务。 */
@Service
public class QcReagentService {

    @Autowired
    private QcReagentMapper qcReagentMapper;

    @Autowired
    private SysZkpdMapper sysZkpdMapper;

    /** 查询试剂；available=true 时只返回已启用且处于有效期内的试剂。 */
    public List<QcReagent> list(boolean available) {
        QueryWrapper<QcReagent> query = new QueryWrapper<>();
        if (available) {
            LocalDate today = LocalDate.now();
            query.eq("sybz", 1)
                    .le("qyrq", today)
                    .ge("sxrq", today);
        }
        query.orderByAsc("sxrq").orderByAsc("sjid");
        return qcReagentMapper.selectList(query);
    }

    public QcReagent get(Integer sjid) {
        return sjid == null ? null : qcReagentMapper.selectById(sjid);
    }

    public boolean isAvailable(Integer sjid) {
        QcReagent reagent = get(sjid);
        if (reagent == null || !Integer.valueOf(1).equals(reagent.getSybz())) {
            return false;
        }
        LocalDate today = LocalDate.now();
        return reagent.getQyrq() != null
                && reagent.getSxrq() != null
                && !reagent.getQyrq().isAfter(today)
                && !reagent.getSxrq().isBefore(today);
    }

    @Transactional
    public Map<String, Object> add(Map<String, Object> payload) {
        Map<String, Object> validation = validate(payload, null);
        if (!Boolean.TRUE.equals(validation.get("success"))) {
            return validation;
        }
        QcReagent reagent = fromPayload(new QcReagent(), payload);
        qcReagentMapper.insert(reagent);
        Map<String, Object> result = ok("新增成功");
        result.put("sjid", reagent.getSjid());
        return result;
    }

    @Transactional
    public Map<String, Object> update(Integer sjid, Map<String, Object> payload) {
        QcReagent existing = get(sjid);
        if (existing == null) {
            return fail("试剂不存在");
        }
        Map<String, Object> validation = validate(payload, sjid);
        if (!Boolean.TRUE.equals(validation.get("success"))) {
            return validation;
        }
        qcReagentMapper.updateById(fromPayload(existing, payload));
        return ok("保存成功");
    }

    @Transactional
    public Map<String, Object> delete(Integer sjid) {
        QcReagent existing = get(sjid);
        if (existing == null) {
            return fail("试剂不存在");
        }
        Long used = sysZkpdMapper.selectCount(new QueryWrapper<SysZkpd>().eq("sjid", sjid));
        if (used != null && used > 0) {
            return fail("该试剂已被质控品使用，不能删除");
        }
        qcReagentMapper.deleteById(sjid);
        return ok("删除成功");
    }

    private Map<String, Object> validate(Map<String, Object> payload, Integer excludeId) {
        String name = str(payload.get("sjmc"));
        String batch = str(payload.get("ph"));
        if (name.isEmpty() || batch.isEmpty()) {
            return fail("试剂名称和批号不能为空");
        }
        LocalDate start = date(payload.get("qyrq"));
        LocalDate expiry = date(payload.get("sxrq"));
        if (start == null || expiry == null) {
            return fail("启用日期和失效日期不能为空");
        }
        if (expiry.isBefore(start)) {
            return fail("失效日期不能早于启用日期");
        }
        QueryWrapper<QcReagent> query = new QueryWrapper<QcReagent>()
                .eq("sjmc", name)
                .eq("ph", batch);
        if (excludeId != null) {
            query.ne("sjid", excludeId);
        }
        Long exists = qcReagentMapper.selectCount(query);
        if (exists != null && exists > 0) {
            return fail("相同名称和批号的试剂已存在");
        }
        return ok("校验通过");
    }

    private QcReagent fromPayload(QcReagent reagent, Map<String, Object> payload) {
        reagent.setSjmc(str(payload.get("sjmc")));
        reagent.setPh(str(payload.get("ph")));
        reagent.setQyrq(date(payload.get("qyrq")));
        reagent.setSxrq(date(payload.get("sxrq")));
        reagent.setSccj(str(payload.get("sccj")));
        reagent.setBz(str(payload.get("bz")));
        Object sybz = payload.get("sybz");
        reagent.setSybz(sybz instanceof Boolean ? (((Boolean) sybz) ? 1 : 0) : intVal(sybz, 1));
        return reagent;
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

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static LocalDate date(Object value) {
        String text = str(value);
        if (text.isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(text);
        } catch (Exception e) {
            return null;
        }
    }

    private static Integer intVal(Object value, Integer def) {
        if (value == null) {
            return def;
        }
        try {
            return Integer.valueOf(String.valueOf(value).trim());
        } catch (NumberFormatException e) {
            return def;
        }
    }
}
