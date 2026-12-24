package com.lis.service;

import com.lis.mapper.BgxtXmzhMxMapper;
import com.lis.mapper.InstrumentMapper;
import com.lis.mapper.SysZkpdMapper;
import com.lis.mapper.ZkNyskclMapper;
import com.lis.mapper.ZkNyzkjgMapper;
import com.lis.mapper.ZkNyzkpjMapper;
import com.lis.mapper.ZkNyzkxmMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.lis.service.WestgardRuleService.WestgardViolation;
import com.lis.entity.SysZkpd;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
@Slf4j
public class QcService {

    @Autowired
    private SysZkpdMapper sysZkpdMapper;
    @Autowired
    private InstrumentMapper instrumentMapper;
    @Autowired
    private ZkNyzkjgMapper zkNyzkjgMapper;
    @Autowired
    private ZkNyzkxmMapper zkNyzkxmMapper;
    @Autowired
    private BgxtXmzhMxMapper bgxtXmzhMxMapper;
    @Autowired
    private ZkNyskclMapper zkNyskclMapper;
    @Autowired
    private ZkNyzkpjMapper zkNyzkpjMapper;
    @Autowired
    private JdbcTemplate jdbcTemplate;
    @Autowired
    private WestgardRuleService westgardRuleService;

    @Autowired
    private QcReagentService qcReagentService;

    @Autowired
    private QcLotChangeService qcLotChangeService;

    public List<Map<String, Object>> searchProducts(Integer sbDjid, String keyword) {
        if (keyword != null) {
            keyword = keyword.trim();
        }
        List<Map<String, Object>> list = sysZkpdMapper.searchProducts(sbDjid, keyword);
        for (Map<String, Object> row : list) {
            convertToBoolean(row, "zxbz", "sybz", "tybz");
        }
        return list;
    }

    public List<Map<String, Object>> listActiveInstruments() {
        return instrumentMapper.selectActiveInstruments();
    }

    public List<Map<String, Object>> listAllProducts() {
        return searchProducts(null, null);
    }

    @Transactional
    public Map<String, Object> addProduct(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        String zwmc = text(payload.get("zwmc"));
        String ph = text(payload.get("ph"));
        if (zwmc.isEmpty() || ph.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "名称和批号不能为空");
            return resp;
        }
        Integer sjid = parseInteger(payload.get("sjid"));
        if (sjid != null && !qcReagentService.isAvailable(sjid)) {
            resp.put("success", false);
            resp.put("message", "所选试剂已失效、未启用或不存在");
            return resp;
        }
        sysZkpdMapper.insertProduct(buildProduct(payload, null));
        resp.put("success", true);
        resp.put("message", "新增成功");
        return resp;
    }

    @Transactional
    public Map<String, Object> updateProduct(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        Integer zkpid = parseInteger(payload.get("zkpid"));
        if (zkpid == null) {
            resp.put("success", false);
            resp.put("message", "ID不能为空");
            return resp;
        }
        Integer sjid = parseInteger(payload.get("sjid"));
        if (sjid != null && !qcReagentService.isAvailable(sjid)) {
            resp.put("success", false);
            resp.put("message", "所选试剂已失效、未启用或不存在");
            return resp;
        }
        sysZkpdMapper.updateProduct(buildProduct(payload, zkpid));
        resp.put("success", true);
        resp.put("message", "更新成功");
        return resp;
    }

    private SysZkpd buildProduct(Map<String, Object> payload, Integer zkpid) {
        SysZkpd product = new SysZkpd();
        product.setZkpid(zkpid);
        product.setZwmc(text(payload.get("zwmc")));
        product.setYwmc(text(payload.get("ywmc")));
        product.setPh(text(payload.get("ph")));
        product.setSccj(text(payload.get("sccj")));
        product.setZkpsm(text(payload.get("zkpsm")));
        product.setSjid(parseInteger(payload.get("sjid")));
        product.setSbDjid(parseInteger(payload.get("sb_djid")));
        product.setGztid(parseInteger(payload.get("gztid")));
        product.setQyrq(parseDate(payload.get("qyrq")));
        product.setSxrq(parseDate(payload.get("sxrq")));
        product.setSp(text(payload.get("sp")));
        product.setGysmc(text(payload.get("gysmc")));
        product.setZbbh(text(payload.get("zbbh")));
        product.setJyff(text(payload.get("jyff")));
        product.setZkplcs(parseInteger(payload.get("zkplcs")));
        product.setXczksj(parseDateTime(payload.get("xczksj")));
        product.setZkplts(parseInteger(payload.get("zkplts")));
        product.setTybz(booleanValue(payload.get("tybz")) ? 1 : 0);
        product.setZkcxsj(parseDateTime(payload.get("zkcxsj")));
        product.setSybz(booleanValue(payload.get("sybz")) ? 1 : 0);
        return product;
    }

    @Transactional
    public Map<String, Object> deleteProduct(Integer zkpid) {
        Map<String, Object> resp = new HashMap<>();
        sysZkpdMapper.deleteProduct(zkpid);
        resp.put("success", true);
        resp.put("message", "删除成功");
        return resp;
    }

    public List<Map<String, Object>> listProjects(Integer zkpid) {
        List<Map<String, Object>> list = zkNyzkxmMapper.findProjects(zkpid);
        for (Map<String, Object> row : list) {
            Object xmidObj = row.get("xmid");
            if (xmidObj != null) {
                try {
                    String xmzwmc = bgxtXmzhMxMapper.findXmzwmcById(xmidObj.toString());
                    if (xmzwmc != null) row.put("xmmc", xmzwmc);
                    else row.put("xmmc", "");
                } catch (Exception e) {
                    row.put("xmmc", "");
                }
            }
            ensureInteger(row, "zkxmid");
            ensureInteger(row, "zkpid");
            ensureInteger(row, "xmid");
        }
        return list;
    }

    public List<Map<String, Object>> listAllProjects() {
        List<Map<String, Object>> list = zkNyzkxmMapper.findProjects(null);
        for (Map<String, Object> row : list) {
            Object xmidObj = row.get("xmid");
            if (xmidObj != null) {
                try {
                    Map<String, Object> xmInfo = bgxtXmzhMxMapper.findXmInfoById(xmidObj.toString());
                    if (xmInfo != null && xmInfo.get("xmzwmc") != null) {
                        row.put("xmmc", xmInfo.get("xmzwmc"));
                    }
                } catch (Exception ignored) {}
            }
            ensureInteger(row, "zkxmid");
            ensureInteger(row, "zkpid");
            ensureInteger(row, "xmid");
        }
        return list;
    }

    @Transactional
    public Map<String, Object> addProject(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        Integer zkpid = parseInteger(payload.get("zkpid"));
        Object xmidObj = payload.get("xmid");
        if (zkpid == null || xmidObj == null) {
            resp.put("success", false);
            resp.put("message", "参数不完整");
            return resp;
        }
        Integer xmid = parseInteger(xmidObj);
        if (xmid == null) {
            resp.put("success", false);
            resp.put("message", "检验项目不正确");
            return resp;
        }
        for (Map<String, Object> existing : zkNyzkxmMapper.findProjects(zkpid)) {
            if (xmid.equals(parseInteger(existing.get("xmid")))) {
                resp.put("success", false);
                resp.put("message", "该项目已添加，请勿重复添加");
                return resp;
            }
        }
        String bz = (String) payload.getOrDefault("bz", "");
        String bzc = (String) payload.getOrDefault("bzc", "");
        String zkdz = (String) payload.getOrDefault("zkdz", "");
        String zkgz = (String) payload.getOrDefault("zkgz", "");
        String dxLx = payload.getOrDefault("dx_lx", "0").toString();
        String dxFanwei = text(payload.get("dx_fanwei"));
        zkNyzkxmMapper.insertProject(zkpid, xmid, bz, bzc, zkdz, zkgz,
                Integer.parseInt(dxLx), dxFanwei, parseIntegerDefault(payload.get("fhbz"), 0));
        resp.put("success", true);
        resp.put("message", "添加成功");
        return resp;
    }

    @Transactional
    public Map<String, Object> addProjects(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        Integer zkpid = parseInteger(payload.get("zkpid"));
        Object xmidsObj = payload.get("xmids");
        if (zkpid == null || !(xmidsObj instanceof Collection)) {
            resp.put("success", false);
            resp.put("message", "请选择需要添加的检验项目");
            return resp;
        }

        LinkedHashSet<Integer> xmids = new LinkedHashSet<>();
        for (Object item : (Collection<?>) xmidsObj) {
            Integer xmid = parseInteger(item);
            if (xmid != null) xmids.add(xmid);
        }
        if (xmids.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "请选择需要添加的检验项目");
            return resp;
        }

        Set<Integer> existingIds = new HashSet<>();
        for (Map<String, Object> existing : zkNyzkxmMapper.findProjects(zkpid)) {
            Integer existingId = parseInteger(existing.get("xmid"));
            if (existingId != null) existingIds.add(existingId);
        }

        int addedCount = 0;
        int skippedCount = 0;
        for (Integer xmid : xmids) {
            if (existingIds.contains(xmid)) {
                skippedCount++;
                continue;
            }
            zkNyzkxmMapper.insertProject(zkpid, xmid, "", "", "", "", 0, "", 0);
            existingIds.add(xmid);
            addedCount++;
        }

        resp.put("success", true);
        resp.put("addedCount", addedCount);
        resp.put("skippedCount", skippedCount);
        resp.put("message", "已添加 " + addedCount + " 个项目" +
                (skippedCount > 0 ? "，跳过已存在的 " + skippedCount + " 个项目" : ""));
        return resp;
    }

    @Transactional
    public Map<String, Object> deleteProject(Integer zkxmid) {
        Map<String, Object> resp = new HashMap<>();
        zkNyzkxmMapper.deleteProject(zkxmid);
        resp.put("success", true);
        resp.put("message", "删除成功");
        return resp;
    }

    public List<Map<String, Object>> listEvaluations(Integer zkpid, String date) {
        return zkNyzkpjMapper.listEvaluations(zkpid, date);
    }

    @Transactional
    public Map<String, Object> addEvaluation(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        Integer zkpid = parseInteger(payload.get("zkpid"));
        if (zkpid == null) {
            resp.put("success", false);
            resp.put("message", "请选择质控品");
            return resp;
        }
        Integer zkxmid = parseInteger(payload.get("zkxmid"));
        String pjlx = text(payload.get("pjlx"));
        if (pjlx.isEmpty()) {
            pjlx = "质控评价";
        }
        if (!"质控评价".equals(pjlx) && !"失控评价".equals(pjlx)) {
            resp.put("success", false);
            resp.put("message", "评价类型不正确");
            return resp;
        }
        String pjmd = (String) payload.getOrDefault("pjmd", "");
        String pjjg = (String) payload.getOrDefault("pjjg", "");
        String pjjsyj = (String) payload.getOrDefault("pjjsyj", "");
        String pjczy = (String) payload.getOrDefault("pjczy", "");
        zkNyzkpjMapper.insertEvaluation(zkpid, pjlx, zkxmid, pjmd, pjjg, pjjsyj, pjczy);
        resp.put("success", true);
        resp.put("message", "新增成功");
        return resp;
    }

    @Transactional
    public Map<String, Object> deleteEvaluation(Integer id) {
        Map<String, Object> resp = new HashMap<>();
        int rows = zkNyzkpjMapper.deleteEvaluation(id);
        if (rows > 0) {
            resp.put("success", true);
            resp.put("message", "删除成功");
        } else {
            resp.put("success", false);
            resp.put("message", "记录不存在");
        }
        return resp;
    }

    public Map<String, Object> getQcAnalysis(Integer zkpid, Integer zkxmid, String begDate, String endDate, Integer days) {
        Map<String, Object> result = new HashMap<>();
        int queryDays = (days != null && days > 0) ? days : 30;
        List<Map<String, Object>> rawData = zkNyzkjgMapper.findAnalysisData(zkpid, zkxmid, begDate, endDate, queryDays);

        for (Map<String, Object> row : rawData) {
            row.put("xmmc", "");
            row.put("xmdw", "");
            Object yhsjObj = row.get("yhsj");
            if (yhsjObj == null || yhsjObj.toString().trim().isEmpty()) {
                row.put("yhsj", row.get("yssj"));
            }
            convertToBoolean(row, "sybz");
            convertToBoolean(row, "skbz");

            Object zkxmidObj = row.get("zkxmid");
            if (zkxmidObj != null) {
                try {
                    Map<String, Object> xmInfo = bgxtXmzhMxMapper.findXmInfoById(zkxmidObj.toString());
                    if (xmInfo != null) {
                        if (xmInfo.get("xmzwmc") != null) row.put("xmmc", xmInfo.get("xmzwmc"));
                        if (xmInfo.get("xmdw") != null) row.put("xmdw", xmInfo.get("xmdw"));
                    }
                } catch (Exception ignored) {
                }
            }
        }

        int total = rawData.size();
        int valid = 0;
        int invalid = 0;
        List<Map<String, Object>> processedData = new ArrayList<>();
        List<Double> cumulativeResults = new ArrayList<>();

        for (Map<String, Object> item : rawData) {
            Object sybzObj = item.get("sybz");
            boolean isValid = Boolean.TRUE.equals(sybzObj);

            if (!isValid) {
                item.put("isOutOfControl", false);
                item.put("status", "无效");
                item.put("westgardRules", "");
                processedData.add(item);
                continue;
            }

            valid++;
            boolean isOutOfControl = false;
            String status = "在控";
            String westgardRules = "";

            Object yhsjObj = item.get("yhsj");
            Object dxLxObj = item.get("dx_lx");
            Object targetBzObj = item.get("target_bz");
            Object targetBzcObj = item.get("target_bzc");
            Object zkgzObj = item.get("zkgz");
            Object zkdzObj = item.get("zkdz");
            Object dxFanweiObj = item.get("dx_fanwei");

            if (yhsjObj != null && targetBzObj != null) {
                String yhsj = yhsjObj.toString();
                String targetBz = targetBzObj.toString();
                int dxLx = (dxLxObj != null) ? Integer.parseInt(dxLxObj.toString()) : 0;

                if (dxLx == 1) {
                    if (isQualitativeOutOfControl(yhsj, targetBz, text(zkdzObj), text(zkgzObj), text(dxFanweiObj))) {
                        isOutOfControl = true;
                        status = "失控";
                    }
                } else {
                    try {
                        double yhsjValue = parseNumericResult(yhsj);
                        double targetValue = parseNumericResult(targetBz);
                        double bzc = 0;
                        if (targetBzcObj != null) {
                            bzc = parseNumericResult(targetBzcObj.toString());
                        }
                        boolean outOfControl = false;
                        double zkdz = 0;
                        double zkgz = 0;
                        if (zkdzObj != null) {
                            zkdz = parseNumericResult(zkdzObj.toString());
                        }
                        if (zkgzObj != null) {
                            zkgz = parseNumericResult(zkgzObj.toString());
                        }
                        if (zkdz > 0 || zkgz > 0) {
                            if (yhsjValue < zkdz || yhsjValue > zkgz) {
                                outOfControl = true;
                            }
                        }
                        if (!outOfControl && bzc > 0) {
                            double diff = Math.abs(yhsjValue - targetValue);
                            double sd = diff / bzc;
                            if (sd > 2) {
                                outOfControl = true;
                            }
                        }

                        cumulativeResults.add(yhsjValue);
                        if (bzc > 0 && cumulativeResults.size() >= 1) {
                            List<WestgardViolation> violations = westgardRuleService.evaluate(
                                    new ArrayList<>(cumulativeResults), targetValue, bzc);
                            if (!violations.isEmpty()) {
                                List<String> ruleNames = new ArrayList<>();
                                List<String> ruleMessages = new ArrayList<>();
                                for (WestgardViolation v : violations) {
                                    ruleNames.add(v.getRuleName());
                                    ruleMessages.add(v.getMessage());
                                }
                                westgardRules = String.join(",", ruleNames);
                                item.put("westgardMessages", String.join("; ", ruleMessages));
                                for (WestgardViolation v : violations) {
                                    if (v.isError()) {
                                        outOfControl = true;
                                        break;
                                    }
                                }
                            }
                        }

                        if (outOfControl) {
                            isOutOfControl = true;
                            status = "失控";
                        }
                    } catch (NumberFormatException e) {
                    }
                }
            } else {
                if (yhsjObj != null) {
                    try {
                        cumulativeResults.add(parseNumericResult(yhsjObj.toString()));
                    } catch (NumberFormatException e) {}
                }
            }

            if (isOutOfControl) {
                invalid++;
            }

            item.put("skbz", isOutOfControl);
            item.put("isOutOfControl", isOutOfControl);
            item.put("status", status);
            item.put("westgardRules", westgardRules);
            processedData.add(item);
        }

        result.put("total", total);
        result.put("valid", valid);
        result.put("invalid", invalid);
        result.put("invalidRate", valid > 0 ? String.format("%.1f", (invalid * 100.0 / valid)) : "0.0");
        result.put("data", processedData);
        return result;
    }

    public List<Map<String, Object>> listProcessingRecords(Integer zkxmid, String month) {
        String monthStart = null;
        if (month != null && !month.isEmpty()) {
            monthStart = month + "-01";
        }
        return zkNyskclMapper.findProcessingRecords(zkxmid, monthStart);
    }

    @Transactional
    public Map<String, Object> saveProcessingRecord(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        Integer zkxmid = parseInteger(payload.get("zkxmid"));
        if (zkxmid == null) {
            resp.put("success", false);
            resp.put("message", "参数不完整");
            return resp;
        }
        String zkcl = (String) payload.getOrDefault("zkcl", "");
        String czydmClr = (String) payload.getOrDefault("czydm_clr", "");
        String ksrq = (String) payload.getOrDefault("ksrq", "");
        String jsrq = (String) payload.getOrDefault("jsrq", "");
        zkNyskclMapper.insertProcessingRecord(zkxmid, zkcl, czydmClr, ksrq, jsrq);
        resp.put("success", true);
        resp.put("message", "保存成功");
        return resp;
    }

    public List<Map<String, Object>> getQcData(Integer zkxmid, String begDate, String endDate) {
        List<Map<String, Object>> list = zkNyzkjgMapper.findQcData(zkxmid, begDate, endDate);
        for (Map<String, Object> item : list) {
            convertToBoolean(item, "sybz", "skbz");
            Object xmidObj = item.get("xmdm");
            if (xmidObj != null) {
                try {
                    String xmzwmc = bgxtXmzhMxMapper.findXmzwmcById(xmidObj.toString());
                    if (xmzwmc != null) {
                        item.put("xmmc", xmzwmc);
                    }
                } catch (Exception e) {
                    item.put("xmmc", "");
                }
            }
        }
        return list;
    }

    public Map<String, Object> getProduct(Integer zkpid) {
        List<Map<String, Object>> all = sysZkpdMapper.searchProducts(null, null);
        for (Map<String, Object> p : all) {
            convertToBoolean(p, "sybz", "tybz");
            if (zkpid.equals(parseInteger(p.get("zkpid")))) return p;
        }
        return null;
    }

    public Map<String, Object> updateProduct(Integer zkpid, Map<String, Object> payload) {
        payload.put("zkpid", zkpid);
        return updateProduct(payload);
    }

    public List<Map<String, Object>> listDailyResults(Integer zkpid, String date, Integer days) {
        List<Map<String, Object>> list = zkNyzkjgMapper.findDailyResults(zkpid, date, days);
        for (Map<String, Object> row : list) {
            convertToBoolean(row, "sybz", "skbz");
        }
        return list;
    }

    @Transactional
    public Map<String, Object> addDailyResult(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        try {
            Integer zkxmid = parseInteger(payload.get("zkxmid"));
            String yssj = (String) payload.getOrDefault("yssj", "");
            String yhsj = (String) payload.getOrDefault("yhsj", "");
            String resultDate = (String) payload.getOrDefault("resultDate", "");
            boolean sybz = Boolean.TRUE.equals(payload.get("sybz"));
            int skbz = calculateSkbz(zkxmid, yhsj);
            Map<String, Object> snapshot = qcLotChangeService.getResultSnapshot(zkxmid);
            Integer lotVersionId = parseInteger(snapshot.get("lotVersionId"));
            String qcBatch = text(snapshot.get("qcBatch"));
            String qcLevel = text(snapshot.get("qcLevel"));
            String reagentBatch = text(snapshot.get("reagentBatch"));
            String targetBzSnapshot = text(snapshot.get("targetBz"));
            String targetBzcSnapshot = text(snapshot.get("targetBzc"));
            String zkdzSnapshot = text(snapshot.get("zkdz"));
            String zkgzSnapshot = text(snapshot.get("zkgz"));
            if (resultDate != null && !resultDate.isEmpty()) {
                zkNyzkjgMapper.insertResultWithDate(zkxmid, yssj, yhsj, resultDate, sybz ? 1 : 0, skbz,
                        lotVersionId, qcBatch, qcLevel, reagentBatch,
                        targetBzSnapshot, targetBzcSnapshot, zkdzSnapshot, zkgzSnapshot);
            } else {
                zkNyzkjgMapper.insertResultWithCurdate(zkxmid, yssj, yhsj, sybz ? 1 : 0, skbz,
                        lotVersionId, qcBatch, qcLevel, reagentBatch,
                        targetBzSnapshot, targetBzcSnapshot, zkdzSnapshot, zkgzSnapshot);
            }
            resp.put("success", true);
            resp.put("message", "录入成功");
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "录入失败: " + e.getMessage());
        }
        return resp;
    }

    @Transactional
    public Map<String, Object> generateQcSamples(Integer sbDjid, String date, String operator) {
        Map<String, Object> resp = new HashMap<>();
        if (sbDjid == null) {
            resp.put("success", false);
            resp.put("message", "请先选择仪器");
            return resp;
        }
        String targetDate = text(date);
        if (targetDate.isEmpty()) {
            targetDate = LocalDate.now().toString();
        }
        String currentOperator = text(operator);
        if (currentOperator.isEmpty()) {
            currentOperator = "admin";
        }

        List<Map<String, Object>> products = jdbcTemplate.queryForList(
                "SELECT z.zkpid, " +
                        "COALESCE(NULLIF(z.zwmc, ''), NULLIF(z.zkpmc, ''), CONCAT('质控品', z.zkpid)) AS product_name, " +
                        "COALESCE(NULLIF(z.sp, ''), '') AS qc_level, " +
                        "COALESCE(z.ph, '') AS qc_batch " +
                        "FROM sys_zkpd z " +
                        "WHERE z.sb_djid = ? " +
                        "AND COALESCE(z.sybz, 1) = 1 " +
                        "AND COALESCE(z.tybz, 0) = 0 " +
                        "AND (z.qyrq IS NULL OR z.qyrq <= ?) " +
                        "AND (z.sxrq IS NULL OR z.sxrq >= ?) " +
                        "ORDER BY z.zkpid",
                sbDjid, targetDate, targetDate
        );
        if (products.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "当前仪器没有可用质控品，请先维护质控品及启用、失效日期");
            return resp;
        }

        int generatedSamples = 0;
        int updatedSamples = 0;
        int generatedItems = 0;
        int missingMappings = 0;
        List<String> generatedNames = new ArrayList<>();

        for (Map<String, Object> product : products) {
            Integer zkpid = parseInteger(product.get("zkpid"));
            if (zkpid == null) {
                continue;
            }
            String productName = text(product.get("product_name"));
            String qcLevel = text(product.get("qc_level"));
            String sampleName = qcLevel.isEmpty() ? productName : productName + " " + qcLevel;
            if (sampleName.length() > 50) {
                sampleName = sampleName.substring(0, 50);
            }
            String sampleCode = "QC" + String.format("%06d", zkpid);

            List<Integer> existingIds = jdbcTemplate.queryForList(
                    "SELECT brxx_id FROM bgxt_brxx WHERE qc_zkpid = ? ORDER BY brxx_id LIMIT 1",
                    Integer.class, zkpid
            );
            Integer brxxId;
            if (existingIds.isEmpty()) {
                jdbcTemplate.update(
                        "INSERT INTO bgxt_brxx " +
                                "(brxx_tmh, brbh, brxm, brlb, syqk, ksdm, syh, ybzt, jyrq, sb_djid, qc_zkpid, czy, czrq) " +
                                "VALUES (?, ?, ?, 5, 0, 'QC', ?, 4, CONCAT(?, ' 08:00:00'), ?, ?, ?, NOW())",
                        sampleCode, "QC-" + zkpid, sampleName, sampleCode, targetDate, sbDjid, zkpid, currentOperator
                );
                brxxId = jdbcTemplate.queryForObject("SELECT LAST_INSERT_ID()", Integer.class);
                generatedSamples++;
            } else {
                brxxId = existingIds.get(0);
                jdbcTemplate.update(
                        "UPDATE bgxt_brxx SET brxx_tmh = ?, brbh = ?, brxm = ?, brlb = 5, syqk = 0, " +
                                "ksdm = 'QC', syh = ?, ybzt = 4, jyrq = CONCAT(?, ' 08:00:00'), sb_djid = ?, " +
                                "qc_zkpid = ?, czy = ?, czrq = NOW() WHERE brxx_id = ?",
                        sampleCode, "QC-" + zkpid, sampleName, sampleCode, targetDate,
                        sbDjid, zkpid, currentOperator, brxxId
                );
                updatedSamples++;
            }

            List<Map<String, Object>> qcItems = jdbcTemplate.queryForList(
                    "SELECT x.zkxmid, mx.id AS combo_item_id, mx.xmid AS full_item_id, " +
                            "f.xmdm, COALESCE(f.xmzwmc, mx.xmzwmc, '') AS xmzwmc, " +
                            "COALESCE(f.xmdw, mx.xmdw, '') AS xmdw, " +
                            "COALESCE(x.zkdz, '') AS zkdz, COALESCE(x.zkgz, '') AS zkgz " +
                            "FROM zk_nyzkxm x " +
                            "LEFT JOIN bgxt_xmzh_mx mx ON mx.id = x.xmid " +
                            "LEFT JOIN sys_jyxm_full f ON f.xmid = mx.xmid " +
                            "WHERE x.zkpid = ? ORDER BY x.zkxmid",
                    zkpid
            );

            for (Map<String, Object> item : qcItems) {
                String xmdm = text(item.get("xmdm"));
                if (xmdm.isEmpty()) {
                    missingMappings++;
                    continue;
                }
                Integer exists = jdbcTemplate.queryForObject(
                        "SELECT COUNT(*) FROM bgxt_jyjg WHERE brxx_id = ? AND xmdm = ?",
                        Integer.class, brxxId, xmdm
                );
                if (exists != null && exists > 0) {
                    continue;
                }
                String zkdz = text(item.get("zkdz"));
                String zkgz = text(item.get("zkgz"));
                String refRange = zkdz.isEmpty() ? zkgz : (zkgz.isEmpty() ? zkdz : zkdz + "-" + zkgz);
                jdbcTemplate.update(
                        "INSERT INTO bgxt_jyjg (brxx_id, xmdm, xmzwmc, jyjg, jldw, ckz, gdbj, czri) " +
                                "VALUES (?, ?, ?, '', ?, ?, '', NOW())",
                        brxxId, xmdm, text(item.get("xmzwmc")), text(item.get("xmdw")), refRange
                );
                generatedItems++;
            }
            generatedNames.add(sampleName);
        }

        resp.put("success", true);
        resp.put("generatedSamples", generatedSamples);
        resp.put("updatedSamples", updatedSamples);
        resp.put("generatedItems", generatedItems);
        resp.put("missingMappings", missingMappings);
        resp.put("sampleNames", generatedNames);
        resp.put("message", "已生成质控品样本 " + (generatedSamples + updatedSamples) +
                " 个，项目 " + generatedItems + " 项" +
                (missingMappings > 0 ? "，有 " + missingMappings + " 个项目未匹配到检验项目" : ""));
        return resp;
    }

    /**
     * 将质控品样本结果按质控项目配置写入质控结果表。
     */
    @Transactional
    public Map<String, Object> generateQcResultsFromSample(Integer brxxId) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少质控样本ID");
            return resp;
        }

        List<Map<String, Object>> samples = jdbcTemplate.queryForList(
                "SELECT brxx_id, qc_zkpid, sb_djid, jyrq FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                brxxId
        );
        if (samples.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "质控样本不存在");
            return resp;
        }
        Map<String, Object> sample = samples.get(0);
        Integer qcZkpid = parseInteger(sample.get("qc_zkpid"));
        if (qcZkpid == null) {
            resp.put("success", false);
            resp.put("message", "当前样本不是质控品样本");
            return resp;
        }

        List<Map<String, Object>> qcItems = jdbcTemplate.queryForList(
                "SELECT x.zkxmid, COALESCE(f.xmdm, '') AS xmdm, " +
                        "COALESCE(f.xmzwmc, mx.xmzwmc, '') AS xmzwmc " +
                        "FROM zk_nyzkxm x " +
                        "LEFT JOIN bgxt_xmzh_mx mx ON mx.id = x.xmid " +
                        "LEFT JOIN sys_jyxm_full f ON f.xmid = mx.xmid " +
                        "WHERE x.zkpid = ? ORDER BY x.zkxmid",
                qcZkpid
        );
        if (qcItems.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "该质控品未维护质控项目");
            return resp;
        }

        List<Map<String, Object>> resultRows = jdbcTemplate.queryForList(
                "SELECT latest.xmdm, latest.jyjg FROM bgxt_jyjg latest " +
                        "INNER JOIN (SELECT xmdm, MAX(id) AS max_id FROM bgxt_jyjg " +
                        "WHERE brxx_id = ? GROUP BY xmdm) picked ON picked.max_id = latest.id",
                brxxId
        );
        Map<String, String> resultByCode = new HashMap<>();
        for (Map<String, Object> row : resultRows) {
            resultByCode.put(text(row.get("xmdm")), text(row.get("jyjg")));
        }

        String resultDate = LocalDate.now().toString();
        Object sampleDate = sample.get("jyrq");
        if (sampleDate != null) {
            String dateText = String.valueOf(sampleDate);
            if (dateText.length() >= 10) {
                resultDate = dateText.substring(0, 10);
            }
        }

        int generated = 0;
        int skippedEmpty = 0;
        int unmatched = 0;
        List<String> skippedNames = new ArrayList<>();
        for (Map<String, Object> item : qcItems) {
            Integer zkxmid = parseInteger(item.get("zkxmid"));
            String xmdm = text(item.get("xmdm"));
            if (zkxmid == null || xmdm.isEmpty() || !resultByCode.containsKey(xmdm)) {
                unmatched++;
                continue;
            }
            String resultValue = resultByCode.get(xmdm);
            if (resultValue == null || resultValue.trim().isEmpty()) {
                skippedEmpty++;
                skippedNames.add(text(item.get("xmzwmc")));
                continue;
            }

            int skbz = calculateSkbz(zkxmid, resultValue);
            Map<String, Object> snapshot = qcLotChangeService.getResultSnapshot(zkxmid);
            Map<String, Object> params = new HashMap<>();
            params.put("zkxmid", zkxmid);
            params.put("sourceBrxxId", brxxId);
            params.put("yssj", resultValue);
            params.put("yhsj", resultValue);
            params.put("resultDate", resultDate);
            params.put("sybz", 1);
            params.put("skbz", skbz);
            params.put("lotVersionId", parseInteger(snapshot.get("lotVersionId")));
            params.put("qcBatch", text(snapshot.get("qcBatch")));
            params.put("qcLevel", text(snapshot.get("qcLevel")));
            params.put("reagentBatch", text(snapshot.get("reagentBatch")));
            params.put("targetBzSnapshot", text(snapshot.get("targetBz")));
            params.put("targetBzcSnapshot", text(snapshot.get("targetBzc")));
            params.put("zkdzSnapshot", text(snapshot.get("zkdz")));
            params.put("zkgzSnapshot", text(snapshot.get("zkgz")));
            zkNyzkjgMapper.upsertGeneratedResult(params);
            generated++;
        }

        if (generated == 0) {
            resp.put("success", false);
            resp.put("message", "没有可生成的质控结果" +
                    (skippedEmpty > 0 ? "，有 " + skippedEmpty + " 个项目结果为空" : "") +
                    (unmatched > 0 ? "，有 " + unmatched + " 个项目未匹配" : ""));
            resp.put("generatedCount", 0);
            resp.put("skippedEmpty", skippedEmpty);
            resp.put("unmatched", unmatched);
            resp.put("skippedNames", skippedNames);
            return resp;
        }

        resp.put("success", true);
        resp.put("generatedCount", generated);
        resp.put("skippedEmpty", skippedEmpty);
        resp.put("unmatched", unmatched);
        resp.put("skippedNames", skippedNames);
        resp.put("message", "已生成质控数据 " + generated + " 项" +
                (skippedEmpty > 0 ? "，空结果跳过 " + skippedEmpty + " 项" : "") +
                (unmatched > 0 ? "，未匹配项目 " + unmatched + " 项" : ""));
        return resp;
    }

    @Transactional
    public Map<String, Object> deleteDailyResult(Integer id) {
        Map<String, Object> resp = new HashMap<>();
        zkNyzkjgMapper.deleteResult(id);
        resp.put("success", true);
        resp.put("message", "删除成功");
        return resp;
    }

    @Transactional
    public Map<String, Object> updateDailyResult(Integer id, Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        try {
            Integer zkxmid = parseInteger(payload.get("zkxmid"));
            if (id == null || zkxmid == null) {
                resp.put("success", false);
                resp.put("message", "记录ID和质控项目不能为空");
                return resp;
            }
            String yssj = text(payload.get("yssj"));
            String yhsj = text(payload.get("yhsj"));
            String resultDate = text(payload.get("resultDate"));
            if (resultDate.isEmpty()) {
                resultDate = LocalDate.now().toString();
            }
            boolean sybz = Boolean.TRUE.equals(payload.get("sybz"));
            int skbz = calculateSkbz(zkxmid, yhsj);
            Map<String, Object> snapshot = qcLotChangeService.getResultSnapshot(zkxmid);

            Map<String, Object> params = new HashMap<>();
            params.put("id", id);
            params.put("zkxmid", zkxmid);
            params.put("yssj", yssj);
            params.put("yhsj", yhsj);
            params.put("resultDate", resultDate);
            params.put("sybz", sybz ? 1 : 0);
            params.put("skbz", skbz);
            params.put("lotVersionId", parseInteger(snapshot.get("lotVersionId")));
            params.put("qcBatch", text(snapshot.get("qcBatch")));
            params.put("qcLevel", text(snapshot.get("qcLevel")));
            params.put("reagentBatch", text(snapshot.get("reagentBatch")));
            params.put("targetBzSnapshot", text(snapshot.get("targetBz")));
            params.put("targetBzcSnapshot", text(snapshot.get("targetBzc")));
            params.put("zkdzSnapshot", text(snapshot.get("zkdz")));
            params.put("zkgzSnapshot", text(snapshot.get("zkgz")));

            int rows = zkNyzkjgMapper.updateResult(params);
            resp.put("success", rows > 0);
            resp.put("message", rows > 0 ? "修改成功" : "记录不存在");
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "修改失败: " + e.getMessage());
        }
        return resp;
    }

    public List<Map<String, Object>> listQcProjects(Integer zkpid) {
        return listProjects(zkpid);
    }

    public List<Map<String, Object>> listAvailableProjects(Integer zkpid, Integer sbDjid) {
        if (zkpid == null) {
            return Collections.emptyList();
        }
        return bgxtXmzhMxMapper.findAvailableProjects(zkpid, sbDjid);
    }

    @Transactional
    public Map<String, Object> addQcProject(Map<String, Object> payload) {
        Integer zkpid = parseInteger(payload.get("zkpid"));
        Object xmidObj = payload.get("xmid");
        if (xmidObj != null) {
            payload.put("xmid", parseInteger(xmidObj));
        }
        return addProject(payload);
    }

    @Transactional
    public Map<String, Object> updateQcProject(Integer zkxmid, Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        String bz = (String) payload.getOrDefault("bz", "");
        String bzc = (String) payload.getOrDefault("bzc", "");
        String zkdz = (String) payload.getOrDefault("zkdz", "");
        String zkgz = (String) payload.getOrDefault("zkgz", "");
        int dxLx = parseIntegerDefault(payload.get("dx_lx"), 0);
        String dxFanwei = (String) payload.getOrDefault("dx_fanwei", "");
        int fhbz = payload.get("fhbz") != null ? parseIntegerDefault(payload.get("fhbz"), 0) : 0;
        String bc = (String) payload.getOrDefault("bc", "");
        zkNyzkxmMapper.updateProject(bz, bzc, zkdz, zkgz, dxLx, dxFanwei, fhbz, bc, zkxmid);
        resp.put("success", true);
        resp.put("message", "更新成功");
        return resp;
    }

    @Transactional
    public Map<String, Object> deleteQcProject(Integer id) {
        return deleteProject(id);
    }

    public List<Map<String, Object>> getProductsWithData() {
        return zkNyzkjgMapper.selectProductsWithData();
    }

    public List<Map<String, Object>> getCvTrend(Integer zkxmid, Integer zkpid, String begDate, String endDate) {
        if (begDate == null || begDate.isEmpty()) begDate = LocalDate.now().minusMonths(6).toString();
        if (endDate == null || endDate.isEmpty()) endDate = LocalDate.now().toString();
        return zkNyzkjgMapper.selectCvTrend(zkxmid, zkpid, begDate, endDate);
    }

    public List<Map<String, Object>> getZScoreData(Integer zkxmid, Integer zkpid, String begDate, String endDate) {
        if (begDate == null || begDate.isEmpty()) begDate = LocalDate.now().minusMonths(6).toString();
        if (endDate == null || endDate.isEmpty()) endDate = LocalDate.now().toString();
        return zkNyzkjgMapper.selectZScoreData(zkxmid, zkpid, begDate, endDate);
    }

    public Map<String, Object> getQcStats(Integer zkxmid, Integer zkpid, String begDate, String endDate) {
        if (begDate == null || begDate.isEmpty()) begDate = LocalDate.now().minusMonths(6).toString();
        if (endDate == null || endDate.isEmpty()) endDate = LocalDate.now().toString();
        Map<String, Object> stats = zkNyzkjgMapper.selectQcStats(zkxmid, zkpid, begDate, endDate);
        if (stats == null) stats = new HashMap<>();
        return stats;
    }

    public List<Map<String, Object>> getZScoreMultiData(Integer zkpid, String begDate, String endDate) {
        if (zkpid == null) return new ArrayList<>();
        if (begDate == null || begDate.isEmpty()) begDate = LocalDate.now().minusMonths(6).toString();
        if (endDate == null || endDate.isEmpty()) endDate = LocalDate.now().toString();
        List<Map<String, Object>> projects = zkNyzkxmMapper.findByZkpid(zkpid);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Map<String, Object> proj : projects) {
            Integer zkxmid = parseInteger(proj.get("zkxmid"));
            if (zkxmid == null) continue;
            List<Map<String, Object>> zData = zkNyzkjgMapper.selectZScoreData(zkxmid, null, begDate, endDate);
            if (zData == null || zData.isEmpty()) continue;
            Map<String, Object> entry = new HashMap<>();
            String xmmc = proj.get("xmzwmc") != null ? proj.get("xmzwmc").toString() : ("项目" + zkxmid);
            String level = proj.get("zknd") != null ? proj.get("zknd").toString() : "";
            String label = xmmc;
            if ("高".equals(level) || "g".equalsIgnoreCase(level)) label = xmmc + "(高)";
            else if ("中".equals(level) || "z".equalsIgnoreCase(level)) label = xmmc + "(中)";
            else if ("低".equals(level) || "d".equalsIgnoreCase(level)) label = xmmc + "(低)";
            entry.put("label", label);
            entry.put("zkxmid", zkxmid);
            entry.put("data", zData);
            result.add(entry);
        }
        return result;
    }

    public String exportAnalysisCsv(Integer zkpid, Integer zkxmid, String begDate, String endDate) {
        int days = 0;
        if ((begDate == null || begDate.isEmpty()) && (endDate == null || endDate.isEmpty())) {
            days = 365;
        }
        Map<String, Object> analysis = getQcAnalysis(zkpid, zkxmid, begDate, endDate, days);
        List<Map<String, Object>> data = (List<Map<String, Object>>) analysis.getOrDefault("data", new ArrayList<>());
        StringBuilder sb = new StringBuilder();
        sb.append("日期,靶值,实测值,SD偏移,在控状态\n");
        for (Map<String, Object> row : data) {
            String yhsj = row.get("yhsj") != null ? row.get("yhsj").toString() : "";
            String targetBz = row.get("target_bz") != null ? row.get("target_bz").toString() : "";
            String targetBzc = row.get("target_bzc") != null ? row.get("target_bzc").toString() : "0";
            String syrq = row.get("syrq") != null ? row.get("syrq").toString() : "";
            String status = row.get("status") != null ? row.get("status").toString() : "";
            double sd = 0;
            try {
                double val = Double.parseDouble(yhsj);
                double bz = Double.parseDouble(targetBz);
                double bzc = Double.parseDouble(targetBzc);
                if (bzc != 0) sd = (val - bz) / bzc;
            } catch (Exception ignored) {}
            sb.append('"').append(syrq).append('"').append(',')
              .append(targetBz).append(',')
              .append(yhsj).append(',')
              .append(String.format("%.2f", sd)).append(',')
              .append(status).append('\n');
        }
        return sb.toString();
    }

    private int calculateSkbz(Integer zkxmid, String jyjg) {
        try {
            Map<String, Object> qcRule = zkNyzkxmMapper.findRuleByZkxmid(zkxmid);
            if (qcRule == null) return 0;

            Object dxLxObj = qcRule.get("dx_lx");
            Object targetBzObj = qcRule.get("bz");
            Object zkdzObj = qcRule.get("zkdz");
            Object zkgzObj = qcRule.get("zkgz");
            Object bzcObj = qcRule.get("bzc");
            Object dxFanweiObj = qcRule.get("dx_fanwei");

            if (jyjg == null || jyjg.trim().isEmpty() || targetBzObj == null) return 0;

            int dxLx = (dxLxObj != null) ? Integer.parseInt(dxLxObj.toString()) : 0;

            if (dxLx == 1) {
                if (isQualitativeOutOfControl(jyjg, targetBzObj.toString(), text(zkdzObj),
                        text(zkgzObj), text(dxFanweiObj))) return 1;
            } else {
                double jyjgValue = parseNumericResult(jyjg);
                double targetValue = parseNumericResult(targetBzObj.toString());
                double bzc = (bzcObj != null) ? parseNumericResult(bzcObj.toString()) : 0;
                double zkdz = (zkdzObj != null) ? parseNumericResult(zkdzObj.toString()) : 0;
                double zkgz = (zkgzObj != null) ? parseNumericResult(zkgzObj.toString()) : 0;

                if (zkdz > 0 || zkgz > 0) {
                    if (jyjgValue < zkdz || jyjgValue > zkgz) return 1;
                } else if (bzc > 0) {
                    double sd = Math.abs(jyjgValue - targetValue) / bzc;
                    if (sd > 2) return 1;
                }
            }
        } catch (Exception e) {
            log.error("规则判断失败: {}", e.getMessage());
        }
        return 0;
    }

    /**
     * 定性质控按维护的定性值顺序判断：结果低于在控低值或高于在控高值均判为失控。
     */
    private boolean isQualitativeOutOfControl(String resultValue, String targetValue,
                                              String lowValue, String highValue, String scaleValue) {
        String result = normalizeQualitativeValue(resultValue);
        String target = normalizeQualitativeValue(targetValue);
        String low = normalizeQualitativeValue(lowValue);
        String high = normalizeQualitativeValue(highValue);
        List<String> scale = parseQualitativeScale(scaleValue);

        int resultIndex = findQualitativeIndex(scale, result);
        int lowIndex = findQualitativeIndex(scale, low);
        int highIndex = findQualitativeIndex(scale, high);

        if (lowIndex >= 0 && highIndex >= 0) {
            if (resultIndex < 0) return true;
            int start = Math.min(lowIndex, highIndex);
            int end = Math.max(lowIndex, highIndex);
            return resultIndex < start || resultIndex > end;
        }

        int targetIndex = findQualitativeIndex(scale, target);
        return resultIndex < 0 || resultIndex != targetIndex;
    }

    private List<String> parseQualitativeScale(String value) {
        String raw = text(value);
        if (raw.isEmpty()) {
            raw = "-|+/-|1+|2+|3+|4+";
        }
        List<String> values = new ArrayList<>();
        for (String item : raw.split("[|,，;；\\\\r\\\\n]+")) {
            String normalized = normalizeQualitativeValue(item);
            if (!normalized.isEmpty() && !values.contains(normalized)) {
                values.add(normalized);
            }
        }
        return values;
    }

    private int findQualitativeIndex(List<String> values, String target) {
        if (target == null || target.isEmpty()) return -1;
        for (int i = 0; i < values.size(); i++) {
            if (target.equals(normalizeQualitativeValue(values.get(i)))) {
                return i;
            }
        }
        return -1;
    }

    private String normalizeQualitativeValue(String value) {
        return text(value)
                .replace('＋', '+')
                .replace('－', '-')
                .replace('﹣', '-');
    }

    private double parseNumericResult(String value) {
        if (value == null || value.trim().isEmpty()) return 0;
        value = value.trim();
        int plusCount = 0, minusCount = 0;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '+') plusCount++;
            else if (c == '-') minusCount++;
        }
        if (plusCount > 0 || minusCount > 0) {
            if (plusCount > 0 && minusCount == 0) return plusCount;
            if (minusCount > 0 && plusCount == 0) return -minusCount;
            if (plusCount > 0 && minusCount > 0) {
                String numericPart = value.replaceAll("[^0-9]", "");
                if (!numericPart.isEmpty()) {
                    return Double.parseDouble(numericPart) * (plusCount > minusCount ? 1 : -1);
                }
            }
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    private Integer parseInteger(Object obj) {
        if (obj == null) return null;
        try {
            return Integer.parseInt(obj.toString());
        } catch (Exception e) {
            return null;
        }
    }

    private String text(Object value) {
        return value == null ? "" : value.toString().trim();
    }

    private boolean booleanValue(Object value) {
        if (value instanceof Boolean) return (Boolean) value;
        if (value instanceof Number) return ((Number) value).intValue() != 0;
        String text = text(value);
        return "1".equals(text) || "true".equalsIgnoreCase(text) || "Y".equalsIgnoreCase(text);
    }

    private LocalDate parseDate(Object value) {
        String text = text(value);
        if (text.isEmpty()) return null;
        try {
            return LocalDate.parse(text.substring(0, Math.min(10, text.length())));
        } catch (Exception e) {
            return null;
        }
    }

    private LocalDateTime parseDateTime(Object value) {
        String text = text(value).replace('T', ' ');
        if (text.isEmpty()) return null;
        try {
            if (text.length() == 10) text += " 00:00:00";
            if (text.length() == 16) text += ":00";
            return LocalDateTime.parse(text, DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"));
        } catch (Exception e) {
            try {
                return LocalDateTime.parse(text);
            } catch (Exception ignored) {
                return null;
            }
        }
    }

    private Integer parseIntegerDefault(Object obj, int defaultValue) {
        Integer result = parseInteger(obj);
        return result != null ? result : defaultValue;
    }

    private void convertToBoolean(Map<String, Object> row, String... fields) {
        for (String field : fields) {
            Object val = row.get(field);
            if (val != null) {
                if (val instanceof Boolean) {
                } else if (val instanceof Number) {
                    row.put(field, ((Number) val).intValue() != 0);
                } else {
                    row.put(field, "1".equals(val.toString()) || "true".equalsIgnoreCase(val.toString()));
                }
            }
        }
    }

    private void ensureInteger(Map<String, Object> row, String field) {
        Object val = row.get(field);
        if (val != null && !(val instanceof Integer)) {
            try {
                row.put(field, Integer.parseInt(val.toString()));
            } catch (Exception ignored) {
            }
        }
    }
}
