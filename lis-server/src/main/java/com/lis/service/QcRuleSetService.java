package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.ZkGzDict;
import com.lis.entity.ZkGzt;
import com.lis.entity.ZkGzmx;
import com.lis.mapper.ZkGzDictMapper;
import com.lis.mapper.ZkGztMapper;
import com.lis.mapper.ZkGzmxMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

/**
 * 质控规则套管理：规则套 + 规则明细的增删改查。
 */
@Service
@Slf4j
public class QcRuleSetService {

    @Autowired
    private ZkGztMapper zkGztMapper;

    @Autowired
    private ZkGzmxMapper zkGzmxMapper;

    @Autowired
    private ZkGzDictMapper zkGzDictMapper;

    /** 常用 Westgard 规则模板，供自定义规则套时快速添加 */
    private static final List<Map<String, String>> RULE_TEMPLATES = new ArrayList<>();

    static {
        RULE_TEMPLATES.add(template("1-2S", "连续1个结果超过2倍标准差"));
        RULE_TEMPLATES.add(template("1-3S", "连续1个结果超过3倍标准差"));
        RULE_TEMPLATES.add(template("2-2S", "连续2个结果超过2倍标准差"));
        RULE_TEMPLATES.add(template("R-4S", "同批两个结果之差超过4倍标准差，为违背此规则"));
        RULE_TEMPLATES.add(template("4-1S", "四个连续的质控测定值同时超过 X-1S 或 X+1S"));
        RULE_TEMPLATES.add(template("8X", "八个连续的质控测定值落在平均数同一侧"));
        RULE_TEMPLATES.add(template("9X", "九个连续的质控测定值落在平均数同一侧"));
        RULE_TEMPLATES.add(template("10X", "十个连续的质控测定值落在平均数同一侧"));
        RULE_TEMPLATES.add(template("12X", "十二个连续的质控测定值落在平均数(X)的同一侧"));
    }

    private static Map<String, String> template(String code, String desc) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put("gzdm", code);
        map.put("gzmc", code);
        map.put("gzms", desc);
        return map;
    }

    public List<Map<String, String>> listRuleTemplates() {
        try {
            List<ZkGzDict> rules = zkGzDictMapper.selectList(
                    new QueryWrapper<ZkGzDict>()
                            .eq("sybz", 1)
                            .orderByAsc("xh")
                            .orderByAsc("djid"));
            if (!rules.isEmpty()) {
                List<Map<String, String>> result = new ArrayList<>();
                for (ZkGzDict rule : rules) {
                    Map<String, String> item = new LinkedHashMap<>();
                    item.put("gzdm", rule.getGzdm());
                    item.put("gzmc", rule.getGzmc());
                    item.put("gzms", rule.getGzms());
                    result.add(item);
                }
                return result;
            }
        } catch (Exception e) {
            log.warn("查询质控规则库失败，临时使用内置常用规则", e);
        }
        return RULE_TEMPLATES;
    }

    /** 常用规则库维护列表。 */
    public List<ZkGzDict> listRuleDictionary() {
        return zkGzDictMapper.selectList(
                new QueryWrapper<ZkGzDict>().orderByAsc("xh").orderByAsc("djid"));
    }

    @Transactional
    public Map<String, Object> addRuleDictionary(Map<String, Object> payload) {
        String code = str(payload.get("gzdm"));
        String name = str(payload.get("gzmc"));
        if (code.isEmpty()) {
            return fail("规则代码不能为空");
        }
        if (name.isEmpty()) {
            name = code;
        }
        Long exists = zkGzDictMapper.selectCount(
                new QueryWrapper<ZkGzDict>().eq("gzdm", code));
        if (exists != null && exists > 0) {
            return fail("常用规则代码 " + code + " 已存在");
        }
        ZkGzDict dict = new ZkGzDict();
        dict.setGzdm(code);
        dict.setGzmc(name);
        dict.setGzms(str(payload.get("gzms")));
        dict.setXh(intVal(payload.get("xh"), nextDictionaryXh()));
        dict.setSybz(flag(payload.get("sybz"), 1));
        zkGzDictMapper.insert(dict);
        Map<String, Object> resp = ok("新增成功");
        resp.put("djid", dict.getDjid());
        return resp;
    }

    @Transactional
    public Map<String, Object> deleteRuleDictionary(Integer djid) {
        if (djid == null || zkGzDictMapper.selectById(djid) == null) {
            return fail("常用规则不存在");
        }
        zkGzDictMapper.deleteById(djid);
        return ok("删除成功");
    }

    /** 规则套列表，附带各套规则条数 */
    public List<ZkGzt> listRuleSets() {
        List<ZkGzt> sets = zkGztMapper.selectList(
                new QueryWrapper<ZkGzt>().orderByAsc("xh").orderByAsc("gztid"));
        Map<Integer, Integer> counts = new HashMap<>();
        for (ZkGzmx item : zkGzmxMapper.selectList(null)) {
            if (item.getGztid() != null) {
                counts.merge(item.getGztid(), 1, Integer::sum);
            }
        }
        for (ZkGzt set : sets) {
            set.setRuleCount(counts.getOrDefault(set.getGztid(), 0));
        }
        return sets;
    }

    public ZkGzt getRuleSet(Integer gztid) {
        return zkGztMapper.selectById(gztid);
    }

    @Transactional
    public Map<String, Object> addRuleSet(Map<String, Object> payload) {
        String name = str(payload.get("gztmc"));
        if (name.isEmpty()) {
            return fail("规则套名称不能为空");
        }
        String code = str(payload.get("gztbh"));
        if (!code.isEmpty()) {
            Long exists = zkGztMapper.selectCount(new QueryWrapper<ZkGzt>().eq("gztbh", code));
            if (exists != null && exists > 0) {
                return fail("规则套编号 " + code + " 已存在");
            }
        }
        ZkGzt entity = new ZkGzt();
        entity.setGztbh(code.isEmpty() ? null : code);
        entity.setGztmc(name);
        entity.setGzsm(str(payload.get("gzsm")));
        entity.setXh(intVal(payload.get("xh"), nextXh()));
        entity.setSybz(flag(payload.get("sybz"), 1));
        zkGztMapper.insert(entity);
        Map<String, Object> resp = ok("新增成功");
        resp.put("gztid", entity.getGztid());
        return resp;
    }

    @Transactional
    public Map<String, Object> updateRuleSet(Integer gztid, Map<String, Object> payload) {
        ZkGzt entity = zkGztMapper.selectById(gztid);
        if (entity == null) {
            return fail("规则套不存在");
        }
        String name = str(payload.get("gztmc"));
        if (name.isEmpty()) {
            return fail("规则套名称不能为空");
        }
        String code = str(payload.get("gztbh"));
        if (!code.isEmpty()) {
            Long exists = zkGztMapper.selectCount(
                    new QueryWrapper<ZkGzt>().eq("gztbh", code).ne("gztid", gztid));
            if (exists != null && exists > 0) {
                return fail("规则套编号 " + code + " 已存在");
            }
        }
        entity.setGztbh(code.isEmpty() ? null : code);
        entity.setGztmc(name);
        if (payload.containsKey("gzsm")) {
            entity.setGzsm(str(payload.get("gzsm")));
        }
        if (payload.containsKey("xh")) {
            entity.setXh(intVal(payload.get("xh"), entity.getXh() == null ? 0 : entity.getXh()));
        }
        if (payload.containsKey("sybz")) {
            entity.setSybz(flag(payload.get("sybz"), 1));
        }
        zkGztMapper.updateById(entity);
        return ok("保存成功");
    }

    @Transactional
    public Map<String, Object> deleteRuleSet(Integer gztid) {
        zkGzmxMapper.delete(new QueryWrapper<ZkGzmx>().eq("gztid", gztid));
        zkGztMapper.deleteById(gztid);
        return ok("删除成功");
    }

    public List<ZkGzmx> listRules(Integer gztid) {
        return zkGzmxMapper.selectList(
                new QueryWrapper<ZkGzmx>().eq("gztid", gztid).orderByAsc("xh").orderByAsc("gzid"));
    }
    @Transactional
    public Map<String, Object> addRule(Integer gztid, Map<String, Object> payload) {
        if (zkGztMapper.selectById(gztid) == null) {
            return fail("规则套不存在");
        }
        String code = str(payload.get("gzdm"));
        String name = str(payload.get("gzmc"));
        if (code.isEmpty()) {
            code = name;
        }
        if (name.isEmpty()) {
            name = code;
        }
        if (code.isEmpty()) {
            return fail("规则代码不能为空");
        }
        Long exists = zkGzmxMapper.selectCount(
                new QueryWrapper<ZkGzmx>().eq("gztid", gztid).eq("gzdm", code));
        if (exists != null && exists > 0) {
            return fail("该规则套下已存在规则 " + code);
        }
        ZkGzmx entity = new ZkGzmx();
        entity.setGztid(gztid);
        entity.setGzdm(code);
        entity.setGzmc(name);
        entity.setGzms(str(payload.get("gzms")));
        entity.setXh(intVal(payload.get("xh"), nextRuleXh(gztid)));
        entity.setSybz(flag(payload.get("sybz"), 1));
        zkGzmxMapper.insert(entity);
        syncRuleDictionary(code, name, entity.getGzms());
        Map<String, Object> resp = ok("新增成功");
        resp.put("gzid", entity.getGzid());
        return resp;
    }

    @Transactional
    public Map<String, Object> updateRule(Integer gzid, Map<String, Object> payload) {
        ZkGzmx entity = zkGzmxMapper.selectById(gzid);
        if (entity == null) {
            return fail("规则不存在");
        }
        String code = str(payload.get("gzdm"));
        String name = str(payload.get("gzmc"));
        if (code.isEmpty()) {
            code = entity.getGzdm();
        }
        if (name.isEmpty()) {
            name = entity.getGzmc();
        }
        if (code.isEmpty()) {
            return fail("规则代码不能为空");
        }
        Long exists = zkGzmxMapper.selectCount(
                new QueryWrapper<ZkGzmx>().eq("gztid", entity.getGztid()).eq("gzdm", code).ne("gzid", gzid));
        if (exists != null && exists > 0) {
            return fail("该规则套下已存在规则 " + code);
        }
        entity.setGzdm(code);
        entity.setGzmc(name);
        if (payload.containsKey("gzms")) {
            entity.setGzms(str(payload.get("gzms")));
        }
        if (payload.containsKey("xh")) {
            entity.setXh(intVal(payload.get("xh"), entity.getXh() == null ? 0 : entity.getXh()));
        }
        if (payload.containsKey("sybz")) {
            entity.setSybz(flag(payload.get("sybz"), 1));
        }
        zkGzmxMapper.updateById(entity);
        syncRuleDictionary(code, name, entity.getGzms());
        return ok("保存成功");
    }

    @Transactional
    public Map<String, Object> deleteRule(Integer gzid) {
        zkGzmxMapper.deleteById(gzid);
        return ok("删除成功");
    }

    private int nextXh() {
        List<ZkGzt> sets = zkGztMapper.selectList(new QueryWrapper<ZkGzt>().orderByDesc("xh").last("LIMIT 1"));
        if (sets.isEmpty() || sets.get(0).getXh() == null) {
            return 1;
        }
        return sets.get(0).getXh() + 1;
    }

    private int nextRuleXh(Integer gztid) {
        List<ZkGzmx> rules = zkGzmxMapper.selectList(
                new QueryWrapper<ZkGzmx>().eq("gztid", gztid).orderByDesc("xh").last("LIMIT 1"));
        if (rules.isEmpty() || rules.get(0).getXh() == null) {
            return 1;
        }
        return rules.get(0).getXh() + 1;
    }

    /** 将规则套中使用的规则同步到常用规则库，重复代码只保留一条。 */
    private void syncRuleDictionary(String code, String name, String description) {
        ZkGzDict existing = zkGzDictMapper.selectOne(
                new QueryWrapper<ZkGzDict>().eq("gzdm", code).last("LIMIT 1"));
        if (existing == null) {
            ZkGzDict dict = new ZkGzDict();
            dict.setGzdm(code);
            dict.setGzmc(name);
            dict.setGzms(description);
            dict.setXh(nextDictionaryXh());
            dict.setSybz(1);
            zkGzDictMapper.insert(dict);
            return;
        }
        boolean changed = false;
        if (name != null && !name.equals(existing.getGzmc())) {
            existing.setGzmc(name);
            changed = true;
        }
        if (description != null && !description.equals(existing.getGzms())) {
            existing.setGzms(description);
            changed = true;
        }
        if (changed) {
            zkGzDictMapper.updateById(existing);
        }
    }

    private int nextDictionaryXh() {
        List<ZkGzDict> rules = zkGzDictMapper.selectList(
                new QueryWrapper<ZkGzDict>().orderByDesc("xh").last("LIMIT 1"));
        if (rules.isEmpty() || rules.get(0).getXh() == null) {
            return 1;
        }
        return rules.get(0).getXh() + 1;
    }

    private static Map<String, Object> ok(String message) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", true);
        resp.put("message", message);
        return resp;
    }

    private static Map<String, Object> fail(String message) {
        Map<String, Object> resp = new LinkedHashMap<>();
        resp.put("success", false);
        resp.put("message", message);
        return resp;
    }

    private static String str(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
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

    private static Integer flag(Object value, Integer def) {
        if (value == null) {
            return def;
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? 1 : 0;
        }
        String text = String.valueOf(value).trim();
        if ("true".equalsIgnoreCase(text)) {
            return 1;
        }
        if ("false".equalsIgnoreCase(text)) {
            return 0;
        }
        return intVal(value, def);
    }}
