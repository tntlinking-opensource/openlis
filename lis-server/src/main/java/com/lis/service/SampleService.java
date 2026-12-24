package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.enums.SampleProcessStatus;
import com.lis.enums.SampleStatus;
import com.lis.entity.BgxtBrxx;
import com.lis.entity.BgxtJyjg;
import com.lis.entity.BgxtSampleReject;
import com.lis.mapper.*;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
@Slf4j
public class SampleService {

    @Autowired
    private BgxtBrxxMapper brxxMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private BgxtJyjgMapper jyjgMapper;

    @Autowired
    private SysJyxmMapper sysJyxmMapper;

    @Autowired
    private ReferenceRangeService referenceRangeService;

    @Autowired
    private SysBbzlDictMapper sysBbzlDictMapper;

    @Autowired
    private BgxtXmzhMxMapper bgxtXmzhMxMapper;

    @Autowired
    private BgxtXmzhZbMapper bgxtXmzhZbMapper;

    @Autowired
    private BgxtYqxmzhMapper bgxtYqxmzhMapper;

    @Autowired
    private SysCjdzbMapper sysCjdzbMapper;

    @Autowired
    private SysCjyszMxMapper sysCjyszMxMapper;

    @Autowired
    private SysCjyszZbMapper sysCjyszZbMapper;

    @Autowired
    private AuditVerificationService auditVerificationService;

    @Autowired
    private SampleProcessService sampleProcessService;

    @Autowired
    private ReportReviewService reportReviewService;

    @Autowired
    private BgxtJgdybMapper jgdybMapper;

    @Autowired
    private HISNotificationService hisNotificationService;

    @Autowired
    private CASignatureService caSignatureService;

    @Autowired
    private BgxtHisXmMapper bgxtHisXmMapper;

    @Autowired
    private BgxtSampleRejectMapper sampleRejectMapper;

    @Autowired
    private TemplateRenderService templateRenderService;

    @Autowired
    private com.lis.mapper.InstrumentMapper instrumentMapper;

    @Autowired
    private SystemService systemService;

    @Autowired
    private BgxtHisXmMapper hisXmMapper;

    @Autowired
    private BgxtInpatientApplicationMapper inpatientApplicationMapper;

    @Transactional
    public Map<String, Object> saveSample(Map<String, Object> payload) {
        log.debug("=== SAVE DEBUG START ===");
        log.debug("payload keys: {}", payload.keySet());

        @SuppressWarnings("unchecked")
        Map<String, Object> patient = (Map<String, Object>) payload.get("patient");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> results = (List<Map<String, Object>>) payload.get("results");

        log.info("patient: {}", patient);
        log.info("results count: {}", results == null ? "null" : results.size());
        if (results != null && !results.isEmpty()) {
            log.debug("first result: {}", results.get(0));
        }

        if (patient == null) {
            patient = new HashMap<>();
        }

        validateSaveRequest(patient);

        Integer brxxId = resolveBrxxId(patient, payload);
        Integer sbDjid = resolveSbDjid(payload);
        String bgbh = (String) payload.get("bgbh");
        String bgmc = (String) payload.get("bgmc");
        String bgbt = (String) payload.get("bgbt");
        String bgyj = (String) payload.get("bgyj");
        Integer bgjglx = payload.get("bgjglx") != null ? ((Number) payload.get("bgjglx")).intValue() : null;

        checkSampleStatusForUpdate(brxxId);

        Integer bbzlCode = mapSampleTypeToBbzl((String) patient.getOrDefault("sampleType", ""));
        if (bbzlCode == null) {
            bbzlCode = 1;
        }

        Integer brxxIdFinal = savePatientInfo(patient, brxxId, bbzlCode, sbDjid, bgbh, bgmc, bgbt, bgyj, bgjglx);

        if (results != null) {
            saveTestResults(brxxIdFinal, results, sbDjid);
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("brxx_id", brxxIdFinal);
        resp.put("message", "样本信息已保存");

        attachApplicationCombos(brxxIdFinal);

        return resp;
    }

    private void validateSaveRequest(Map<String, Object> patient) {
        String name = (String) patient.getOrDefault("name", "");
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("病人姓名不能为空！");
        }

        String sampleNo = (String) patient.getOrDefault("sampleNo", "");
        if (sampleNo == null || sampleNo.trim().isEmpty()) {
            throw new IllegalArgumentException("样本号不能为空！");
        }

        String sampleType = (String) patient.getOrDefault("sampleType", "");
        if (sampleType == null || sampleType.trim().isEmpty()) {
            throw new IllegalArgumentException("必须要设置标本种类！");
        }

        String type = (String) patient.getOrDefault("type", "");
        String patientId = (String) patient.getOrDefault("patientId", "");
        if (type.contains("住院") && (patientId == null || patientId.trim().isEmpty())) {
            throw new IllegalArgumentException("住院病人必须输入住院号，请输入正确的住院号！");
        }

        Object ageObj = patient.get("age");
        if (ageObj != null) {
            try {
                int age = Integer.parseInt(ageObj.toString());
                if (age < 0) {
                    throw new IllegalArgumentException("年龄不能小于0！");
                }
            } catch (NumberFormatException ignored) {
            }
        }
    }

    private void checkResultEditable(Integer brxxId, Integer sbDjid) {
        if (sbDjid != null) {
            List<Map<String, Object>> routes = jdbcTemplate.queryForList(
                    "SELECT COUNT(*) AS route_count, COALESCE(MAX(review_status), 1) AS review_status " +
                            "FROM bgxt_sample_instrument_route " +
                            "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED'",
                    brxxId, sbDjid
            );
            if (!routes.isEmpty() && toInt(routes.get(0).get("route_count")) != null
                    && toInt(routes.get(0).get("route_count")) > 0) {
                Integer instrumentStatus = toInt(routes.get(0).get("review_status"));
                if (instrumentStatus == null || instrumentStatus == 1 || instrumentStatus == 4) {
                    return;
                }
                if (instrumentStatus == 5) {
                    throw new IllegalArgumentException("\u5f53\u524d\u4eea\u5668\u5df2\u521d\u5ba1\uff0c\u7ed3\u679c\u4e0d\u53ef\u4fee\u6539");
                }
                if (instrumentStatus == 6) {
                    throw new IllegalArgumentException("\u5f53\u524d\u4eea\u5668\u5df2\u590d\u5ba1\uff0c\u7ed3\u679c\u4e0d\u53ef\u4fee\u6539");
                }
            }
        }
        Integer currentStatus = brxxMapper.selectStatusById(brxxId);
        if (currentStatus == null) {
            throw new IllegalArgumentException("\u6837\u672c\u4e0d\u5b58\u5728\uff0c\u65e0\u6cd5\u4fdd\u5b58\u68c0\u9a8c\u7ed3\u679c");
        }
        if (currentStatus == 0 || currentStatus == 1 || currentStatus == 4) {
            return;
        }
        if (currentStatus == 5) {
            throw new IllegalArgumentException("\u6837\u672c\u5df2\u521d\u5ba1\uff0c\u7ed3\u679c\u4e0d\u53ef\u4fee\u6539");
        }
        if (currentStatus == 6) {
            throw new IllegalArgumentException("\u6837\u672c\u5df2\u590d\u5ba1\uff0c\u7ed3\u679c\u4e0d\u53ef\u4fee\u6539");
        }
        if (currentStatus == 3) {
            throw new IllegalArgumentException("\u6837\u672c\u5df2\u6253\u5370\uff0c\u7ed3\u679c\u4e0d\u53ef\u4fee\u6539");
        }
        if (currentStatus == 2) {
            throw new IllegalArgumentException("\u6837\u672c\u5df2\u5ba1\u6838\uff0c\u7ed3\u679c\u4e0d\u53ef\u4fee\u6539");
        }
        throw new IllegalArgumentException("\u5f53\u524d\u6837\u672c\u72b6\u6001\u4e0d\u5141\u8bb8\u4fee\u6539\u68c0\u9a8c\u7ed3\u679c");
    }
    private Integer resolveBrxxId(Map<String, Object> patient, Map<String, Object> payload) {
        Object brxxIdObj = patient.get("brxx_id");
        if (brxxIdObj == null) {
            brxxIdObj = payload.get("brxx_id");
        }
        if (brxxIdObj != null) {
            try {
                return Integer.parseInt(brxxIdObj.toString());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private Integer resolveSbDjid(Map<String, Object> payload) {
        Object sbDjidObj = payload.get("sb_djid");
        if (sbDjidObj != null) {
            try {
                return Integer.parseInt(sbDjidObj.toString());
            } catch (NumberFormatException ignored) {
            }
        }
        return null;
    }

    private void checkSampleStatusForUpdate(Integer brxxId) {
        if (brxxId == null) {
            return;
        }
        Integer currentStatus = brxxMapper.selectStatusById(brxxId);
        if (currentStatus != null && (currentStatus == 3 || currentStatus == 6)) {
            throw new IllegalArgumentException("样本已经复审并锁定，无法对修改的内容进行保存！");
        }
        if (currentStatus != null && (currentStatus == 2 || currentStatus == 5)) {
            throw new IllegalArgumentException("样本已经审核，无法对修改的内容进行保存！");
        }
    }

    private Integer savePatientInfo(Map<String, Object> patient, Integer brxxId, Integer bbzlCode, Integer sbDjid, String bgbh, String bgmc, String bgbt, String bgyj, Integer bgjglx) {
        String name = (String) patient.getOrDefault("name", "");
        String sampleNo = (String) patient.getOrDefault("sampleNo", "");
        String barcode = (String) patient.getOrDefault("barcode", "");
        String patientId = (String) patient.getOrDefault("patientId", "");
        String type = (String) patient.getOrDefault("type", "");
        String ageUnit = (String) patient.getOrDefault("ageUnit", "Y");
        String experimentStatus = (String) patient.getOrDefault("experimentStatus", "");
        String bedNo = (String) patient.getOrDefault("bedNo", "");
        String diagnosis = (String) patient.getOrDefault("diagnosis", "");
        String sjys = (String) patient.getOrDefault("doctor", "");
        String jyys = (String) patient.getOrDefault("inspectingPhysician", "");
        String shys = (String) patient.getOrDefault("reviewingPhysician", "");
        String ksdm = (String) patient.getOrDefault("dept", "");
        String bz = (String) patient.getOrDefault("remarks", "");
        String bz2 = (String) patient.getOrDefault("additionalRemarks", "");
        String tjdw = (String) patient.getOrDefault("physicalExamUnit", "");
        String zjhm = (String) patient.getOrDefault("idNumber", "");
        String lxfs = (String) patient.getOrDefault("contactInfo", "");
        String bbxt = (String) patient.getOrDefault("sampleMorphology", "");
        String czy = (String) patient.getOrDefault("entryPerson", "");

        Integer sex = resolveSex((String) patient.getOrDefault("sex", ""));
        Integer age = resolveAge(patient.get("age"));
        int nllx = resolveNllx(ageUnit);
        Integer brlb = resolveBrlb(type);
        int syqk = resolveSyqk(experimentStatus);

        if (brxxId == null) {
            if (barcode == null || barcode.trim().isEmpty()) {
                barcode = generateBarcode();
            }
            BgxtBrxx entity = new BgxtBrxx();
            entity.setBrxxTmh(barcode);
            entity.setBrbh(patientId);
            entity.setBrxm(name);
            entity.setBrxb(sex);
            entity.setBrnl(age != null ? age.toString() : null);
            entity.setNllx(String.valueOf(nllx));
            entity.setBrlb(brlb);
            entity.setSyh(sampleNo);
            entity.setSyqk(syqk);
            entity.setKsdm(ksdm);
            entity.setBrch(bedNo);
            entity.setBbzl(bbzlCode);
            entity.setSbDjid(sbDjid);
            entity.setBgbh(bgbh);
            entity.setBgmc(bgmc);
            entity.setBgbt(bgbt);
            entity.setBgyj(bgyj);
            entity.setBgjglx(bgjglx);
            entity.setLczd(diagnosis);
            entity.setJyys(jyys);
            entity.setSjys(sjys);
            entity.setShys(shys);
            entity.setBz(bz);
            entity.setBz2(bz2);
            entity.setTjdw(tjdw);
            entity.setZjhm(zjhm);
            entity.setLxfs(lxfs);
            entity.setBbxt(bbxt);
            entity.setCzy(czy);
            entity.setYbzt(0);
            entity.setJyrq(java.time.LocalDateTime.now());
            brxxMapper.insert(entity);
            return entity.getBrxxId();
        } else {
            BgxtBrxx entity = brxxMapper.selectById(brxxId);
            if (entity == null) {
                entity = new BgxtBrxx();
                entity.setBrxxId(brxxId);
            }
            Integer originalYbzt = entity.getYbzt();
            entity.setBrxxTmh(barcode);
            entity.setBrbh(patientId);
            entity.setBrxm(name);
            entity.setBrxb(sex);
            entity.setBrnl(age != null ? age.toString() : null);
            entity.setNllx(String.valueOf(nllx));
            entity.setBrlb(brlb);
            entity.setSyh(sampleNo);
            entity.setSyqk(syqk);
            entity.setKsdm(ksdm);
            entity.setBrch(bedNo);
            entity.setBbzl(bbzlCode);
             entity.setLczd(diagnosis);
             entity.setJyys(jyys);
             entity.setSjys(sjys);
             entity.setShys(shys);
             entity.setBz(bz);
             entity.setBz2(bz2);
             entity.setTjdw(tjdw);
             entity.setZjhm(zjhm);
             entity.setLxfs(lxfs);
             entity.setBbxt(bbxt);
             entity.setCzy(czy);
             entity.setSbDjid(sbDjid);
            entity.setBgbh(bgbh);
            entity.setBgmc(bgmc);
            entity.setBgbt(bgbt);
            entity.setBgyj(bgyj);
            entity.setBgjglx(bgjglx);
            if (originalYbzt != null) {
                entity.setYbzt(originalYbzt);
            }
            if (entity.getBrxxId() != null && brxxMapper.selectById(brxxId) != null) {
                brxxMapper.updateById(entity);
            } else {
                entity.setBrxxId(brxxId);
                brxxMapper.insert(entity);
            }
            return brxxId;
        }
    }

    private void saveTestResults(Integer brxxId, List<Map<String, Object>> results, Integer sbDjid) {
        if (results == null || results.isEmpty()) {
            return;
        }

        jyjgMapper.deleteByBrxxId(brxxId);

        for (Map<String, Object> r : results) {
            log.debug("Processing result: {}", r);

            Integer xmid = resolveXmid(r);
            if (xmid == null) {
                log.debug("SAVE WARNING: xmid is null, skipping result");
                continue;
            }

            Object resultObj = r.get("result");
            String jyjg = resultObj == null ? "" : resultObj.toString();
            log.debug("SAVE SUCCESS: brxxId={}, xmid={}, jyjg={}", brxxId, xmid, jyjg);

            Map<String, Object> ckzRow = findReferenceRange(brxxId, xmid, sbDjid, r);

            String ckz = ckzRow == null ? "" : String.valueOf(ckzRow.getOrDefault("ckz", ""));
            Object ckzgx = ckzRow == null ? null : ckzRow.get("ckzgx");
            Object ckzdx = ckzRow == null ? null : ckzRow.get("ckzdx");
            Object bjzgx = ckzRow == null ? null : ckzRow.get("bjzgx");
            Object bjzdx = ckzRow == null ? null : ckzRow.get("bjzdx");

            String gdbj = computeHighLowFlag(jyjg, ckzgx, ckzdx);

            jyjgMapper.insertResult(brxxId, xmid, jyjg, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj);
        }
    }

    @Transactional
    public Map<String, Object> saveResultItem(Integer brxxId, Map<String, Object> payload) {
        if (brxxId == null) {
            throw new IllegalArgumentException("\u7f3a\u5c11\u6837\u672cID");
        }
        if (payload == null) {
            throw new IllegalArgumentException("\u7ed3\u679c\u6570\u636e\u4e0d\u80fd\u4e3a\u7a7a");
        }

        checkResultEditable(brxxId, toInt(payload.get("sb_djid")));

        Integer xmid = resolveXmid(payload);
        if (xmid == null) {
            throw new IllegalArgumentException("\u672a\u5339\u914d\u5230\u9700\u8981\u4fdd\u5b58\u7684\u68c0\u9a8c\u9879\u76ee");
        }

        String jyjg = payload.get("result") == null ? "" : String.valueOf(payload.get("result"));
        Integer sbDjid = toInt(payload.get("sb_djid"));
        Map<String, Object> ckzRow = findReferenceRange(brxxId, xmid, sbDjid, payload);

        String ckz = ckzRow == null ? "" : String.valueOf(ckzRow.getOrDefault("ckz", ""));
        Object ckzgx = ckzRow == null ? null : ckzRow.get("ckzgx");
        Object ckzdx = ckzRow == null ? null : ckzRow.get("ckzdx");
        Object bjzgx = ckzRow == null ? null : ckzRow.get("bjzgx");
        Object bjzdx = ckzRow == null ? null : ckzRow.get("bjzdx");
        String gdbj = computeHighLowFlag(jyjg, ckzgx, ckzdx);

        int affected = jyjgMapper.updateResultDetailByBrxxIdAndXmid(
                brxxId, xmid, jyjg, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj);
        if (affected == 0) {
            int inserted = jyjgMapper.insertResult(
                    brxxId, xmid, jyjg, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj);
            if (inserted == 0) {
                throw new IllegalArgumentException("\u9879\u76ee\u914d\u7f6e\u4e0d\u5b58\u5728\uff0c\u7ed3\u679c\u4fdd\u5b58\u5931\u8d25");
            }
        }

        Map<String, Object> resp = new HashMap<>();
        resp.put("success", true);
        resp.put("message", "\u7ed3\u679c\u5df2\u81ea\u52a8\u4fdd\u5b58");
        resp.put("xmid", xmid);
        resp.put("flag", gdbj);
        return resp;
    }
    Integer resolveXmid(Map<String, Object> r) {
        Object xmidObj = r.get("xmid");
        if (xmidObj != null) {
            try {
                Integer xmid = Integer.parseInt(xmidObj.toString());
                log.info("Using xmid from frontend: {}", xmid);
                return xmid;
            } catch (NumberFormatException e) {
                log.info("Invalid xmid format: {}", xmidObj);
            }
        }

        Object codeObj = r.get("code");
        if (codeObj != null) {
            String xmdm = codeObj.toString();
            log.debug("Trying to find xmid for xmdm: {}", xmdm);
            Integer xmid = findXmidByCode(xmdm);
            if (xmid != null) {
                return xmid;
            }
        }

        if (xmidObj != null) {
            try {
                return Integer.parseInt(xmidObj.toString());
            } catch (NumberFormatException ignored) {
            }
        }

        return null;
    }

    Integer findXmidByCode(String xmdm) {
        if (xmdm == null || xmdm.trim().isEmpty()) {
            return null;
        }
        try {
            QueryWrapper<com.lis.entity.SysJyxm> wrapper = new QueryWrapper<>();
            wrapper.eq("xmdm", xmdm);
            com.lis.entity.SysJyxm item = sysJyxmMapper.selectOne(wrapper);
            return item != null ? item.getXmid() : null;
        } catch (Exception e) {
            log.info("Not found in sys_jyxm for xmdm: {}", xmdm);
            return null;
        }
    }

    private Map<String, Object> findReferenceRange(Integer brxxId, Integer xmid, Integer sbDjid, Map<String, Object> r) {
        if (xmid != null && xmid > 0) {
            Map<String, Object> result = matchReferenceRange(brxxId, xmid, sbDjid);
            if (result != null) {
                return result;
            }
        }

        Object codeObj = r.get("code");
        if (codeObj != null) {
            String xmdm = codeObj.toString();
            try {
                QueryWrapper<com.lis.entity.SysJyxm> wrapper = new QueryWrapper<>();
                wrapper.eq("xmdm", xmdm).last("LIMIT 1");
                com.lis.entity.SysJyxm item = sysJyxmMapper.selectOne(wrapper);
                Integer realXmid = item != null ? item.getXmid() : null;
                if (realXmid != null) {
                    return matchReferenceRange(brxxId, realXmid, sbDjid);
                }
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    Map<String, Object> matchReferenceRange(Integer brxxId, Integer xmid, Integer sbDjid) {
        if (xmid == null) {
            return null;
        }
        return referenceRangeService.resolve(brxxId, xmid, sbDjid);
    }

    private String computeHighLowFlag(String jyjg, Object ckzgx, Object ckzdx) {
        Map<String, Object> range = new HashMap<>();
        range.put("ckzgx", ckzgx);
        range.put("ckzdx", ckzdx);
        return referenceRangeService.computeHighLowFlag(jyjg, range);
    }

    private String generateBarcode() {
        String dateStr = LocalDate.now().format(DateTimeFormatter.BASIC_ISO_DATE);
        String prefix = "TM" + dateStr;
        Integer maxSeq = brxxMapper.selectMaxBarcodeSeq(prefix);
        int nextSeq = (maxSeq == null ? 0 : maxSeq) + 1;
        return prefix + String.format("%04d", nextSeq);
    }

    private Integer resolveSex(String sexStr) {
        if ("男".equals(sexStr) || "M".equalsIgnoreCase(sexStr)) {
            return 1;
        } else if ("女".equals(sexStr) || "F".equalsIgnoreCase(sexStr)) {
            return 2;
        }
        return null;
    }

    private Integer resolveAge(Object ageObj) {
        if (ageObj == null) {
            return null;
        }
        try {
            return Integer.parseInt(ageObj.toString());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private int resolveNllx(String ageUnit) {
        if ("M".equalsIgnoreCase(ageUnit)) {
            return 2;
        } else if ("D".equalsIgnoreCase(ageUnit)) {
            return 3;
        }
        return 1;
    }

    private Integer resolveBrlb(String type) {
        if (type.contains("门诊")) {
            return 1;
        } else if (type.contains("住院")) {
            return 2;
        } else if (type.contains("体检")) {
            return 3;
        } else if (type.contains("其他")) {
            return 4;
        } else if (type.contains("科研")) {
            return 5;
        }
        return null;
    }

    private int resolveSyqk(String experimentStatus) {
        if ("紧急".equals(experimentStatus)) {
            return 2;
        } else if ("危急".equals(experimentStatus)) {
            return 3;
        }
        return 1;
    }

    Integer mapSampleTypeToBbzl(String sampleType) {
        if (sampleType == null || sampleType.trim().isEmpty()) {
            return null;
        }
        String trimmed = sampleType.trim();
        try {
            return Integer.parseInt(trimmed);
        } catch (NumberFormatException e) {
            try {
                try {
                    QueryWrapper<com.lis.entity.SysBbzlDict> wrapper = new QueryWrapper<>();
                    wrapper.eq("bmsm", trimmed).last("LIMIT 1");
                    com.lis.entity.SysBbzlDict item = sysBbzlDictMapper.selectOne(wrapper);
                    if (item != null) return item.getBm();
                } catch (Exception ignored) {
                }
                try {
                    QueryWrapper<com.lis.entity.SysBbzlDict> wrapper = new QueryWrapper<>();
                    wrapper.like("bmsm", trimmed).last("LIMIT 1");
                    com.lis.entity.SysBbzlDict item = sysBbzlDictMapper.selectOne(wrapper);
                    if (item != null) return item.getBm();
                } catch (Exception ignored) {
                }
                try {
                    QueryWrapper<com.lis.entity.SysBbzlDict> wrapper = new QueryWrapper<>();
                    wrapper.like("pym", trimmed).last("LIMIT 1");
                    com.lis.entity.SysBbzlDict item = sysBbzlDictMapper.selectOne(wrapper);
                    if (item != null) return item.getBm();
                } catch (Exception ignored) {
                }
                return null;
            } catch (Exception ex) {
                return null;
            }
        }
    }

    public Map<String, Object> nextSampleNo(String date) {
        Map<String, Object> resp = new HashMap<>();
        String targetDate = (date == null || date.isEmpty())
                ? LocalDate.now().toString()
                : date;

        String prefix = LocalDate.parse(targetDate).format(DateTimeFormatter.BASIC_ISO_DATE);

        Integer maxSeq = brxxMapper.selectMaxSampleSeq(prefix + "%", targetDate);
        int nextSeq = (maxSeq == null ? 1 : (maxSeq + 1));
        String sampleNo = prefix + String.format("%04d", nextSeq);

        resp.put("success", true);
        resp.put("date", targetDate);
        resp.put("sampleNo", sampleNo);
        return resp;
    }

    public List<Map<String, Object>> listPatients(String date, String patientType, String sampleNo, String name,
                                                  String barcode, Integer sbDjid) {
        String targetDate = (date == null || date.isEmpty())
                ? LocalDate.now().toString()
                : date;

        String filterSampleNo = (sampleNo != null && !sampleNo.trim().isEmpty()) ? sampleNo.trim() : null;
        String filterName = (name != null && !name.trim().isEmpty()) ? name.trim() : null;
        String filterBarcode = (barcode != null && !barcode.trim().isEmpty()) ? barcode.trim() : null;

        List<Integer> uniqueIds = brxxMapper.selectPatientIdsByFilter(
                targetDate, filterSampleNo, filterName, filterBarcode, sbDjid);

        if (patientType != null && !patientType.trim().isEmpty() && !"所有".equals(patientType.trim())) {
            uniqueIds = filterByPatientType(uniqueIds, patientType.trim());
        }

        if (uniqueIds.isEmpty()) {
            return new ArrayList<>();
        }

        return brxxMapper.selectPatientListByIds(uniqueIds, sbDjid);
    }

    @Transactional
    public Map<String, Object> unbindPatient(Integer brxxId) {
        if (brxxId == null) {
            throw new IllegalArgumentException("样本ID不能为空");
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT brxm, brlb, syh, brxx_tmh, sb_djid, ybzt FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1 FOR UPDATE",
                brxxId
        );
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("样本不存在");
        }
        Map<String, Object> source = rows.get(0);
        String currentPatientName = source.get("brxm") == null ? "" : String.valueOf(source.get("brxm")).trim();
        if (currentPatientName.isEmpty()) {
            // 已经是未绑定样本（没有患者信息），不允许再次解绑，否则会不断复制出同样本号的空样本
            throw new IllegalArgumentException("该样本未绑定患者，无需解绑");
        }
        Integer status = source.get("ybzt") instanceof Number
                ? ((Number) source.get("ybzt")).intValue()
                : null;
        if (status != null && (status == 2 || status == 3 || status == 5 || status == 6)) {
            throw new IllegalArgumentException("样本已审核或已打印，不能解除患者绑定");
        }
        String sourceSampleNo = textValue(source.get("syh"));
        String sourceBarcode = textValue(source.get("brxx_tmh"));

        // 仪器原始数据只保留在采集表中，并标记为未绑定；不再复制一条空患者 bgxt_brxx。
        int unboundEvents = detachCollectorEvents(brxxId, sourceSampleNo, sourceBarcode);

        // 解绑即视为退回未上机：清除仪器路由和本次检验结果，但保留申请单、患者及标本流程。
        jdbcTemplate.update("DELETE FROM bgxt_sample_instrument_route WHERE brxx_id = ?", brxxId);
        jdbcTemplate.update("DELETE FROM bgxt_jyjg WHERE brxx_id = ?", brxxId);
        jdbcTemplate.update(
                "DELETE FROM bgxt_sample_process WHERE brxx_id = ? AND process_code >= ?",
                brxxId,
                SampleProcessStatus.TESTING.getCode()
        );
        jdbcTemplate.update(
                "UPDATE bgxt_brxx SET sb_djid = NULL, ybzt = 0, jyys = NULL, shys = NULL, " +
                        "shrq = NULL, bgrq = NULL WHERE brxx_id = ?",
                brxxId
        );

        Map<String, Object> response = new HashMap<>();
        response.put("success", true);
        response.put("message", "已解除患者与仪器的绑定，样本已恢复为未上机状态");
        response.put("brxxId", brxxId);
        response.put("unboundEvents", unboundEvents);
        return response;
    }

    /**
     * 把当前样本关联的采集批次改为未绑定，保留仪器原始结果供重新绑定。
     * 原始主表的 sample_no/brxm 清空，避免后续采集数据按短样本号再次自动匹配到患者。
     */
    private int detachCollectorEvents(Integer brxxId, String sourceSampleNo, String sourceBarcode) {
        List<Map<String, Object>> events = jdbcTemplate.queryForList(
                "SELECT id, cjid, sample_no FROM sys_cj_event WHERE brxx_id = ? ORDER BY id",
                brxxId
        );
        if (events.isEmpty()) {
            return 0;
        }

        String fallbackSampleNo = !sourceSampleNo.isEmpty() ? sourceSampleNo : sourceBarcode;
        int detached = 0;
        for (Map<String, Object> event : events) {
            Long eventRowId = event.get("id") instanceof Number
                    ? ((Number) event.get("id")).longValue()
                    : null;
            Long cjid = event.get("cjid") instanceof Number
                    ? ((Number) event.get("cjid")).longValue()
                    : null;
            String eventSampleNo = textValue(event.get("sample_no"));
            if (eventSampleNo.isEmpty()) {
                eventSampleNo = fallbackSampleNo;
            }
            if (cjid != null) {
                jdbcTemplate.update(
                        "UPDATE sys_cjysz_zb SET sample_no = NULL, brxm = NULL WHERE cjid = ?",
                        cjid
                );
                jdbcTemplate.update("UPDATE sys_cj_image SET brxx_id = NULL WHERE cjid = ?", cjid);
            }
            jdbcTemplate.update(
                    "UPDATE sys_cj_event SET sample_no = ?, brxx_id = NULL, status = 'UNBOUND', " +
                            "message = 'unbound by: sample-entry', updated_at = NOW() WHERE id = ?",
                    eventSampleNo,
                    eventRowId
            );
            detached++;
        }
        return detached;
    }

    /**
     * 勾选未绑定样本后扫码"绑定上机"：
     * 把未绑定样本的检验项目和结果并入条码对应的样本，并删除这条未绑定样本，
     * 之后对目标样本执行上机，保证不会留下两条同样本号的记录。
     */
    @Transactional
    public Map<String, Object> bindUnboundToBarcode(Integer unboundSampleId, String barcode,
                                                    Integer sbDjid, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        if (unboundSampleId == null || barcode == null || barcode.trim().isEmpty()) {
            resp.put("success", false);
            resp.put("message", "未绑定样本和条码号不能为空");
            return resp;
        }
        String code = barcode.trim();

        List<Map<String, Object>> unboundRows = jdbcTemplate.queryForList(
                "SELECT brxx_id, brxx_tmh, his_apply_no, brxm, syh, sb_djid " +
                        "FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                unboundSampleId
        );
        if (unboundRows.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "未绑定样本不存在");
            return resp;
        }
        String unboundBarcode = unboundRows.get(0).get("brxx_tmh") == null
                ? "" : String.valueOf(unboundRows.get(0).get("brxx_tmh")).trim();
        String unboundApplyNo = unboundRows.get(0).get("his_apply_no") == null
                ? "" : String.valueOf(unboundRows.get(0).get("his_apply_no")).trim();
        if (!unboundBarcode.isEmpty() || !unboundApplyNo.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "所选样本已绑定条码或申请单，不是未绑定样本");
            return resp;
        }
        // 未绑定样本在仪器上的样本号与仪器：绑定上机后目标样本沿用这个号
        Integer unboundInstrumentNo = toInt(unboundRows.get(0).get("syh"));
        Integer unboundInstrumentId = toInt(unboundRows.get(0).get("sb_djid"));

        Map<String, Object> target = brxxMapper.selectByBarcode(code);
        if (target == null) {
            resp.put("success", false);
            resp.put("message", "条码号未匹配到样本：" + code);
            return resp;
        }
        Integer targetId = toInt(target.get("brxx_id"));
        if (targetId == null || targetId.equals(unboundSampleId)) {
            // 条码匹配到的就是这条未绑定样本本身，直接上机即可
            return loadToInstrument(code, sbDjid, czydm);
        }
        String targetSyh = target.get("syh") == null ? null : String.valueOf(target.get("syh")).trim();
        String targetBarcode = target.get("brxx_tmh") == null ? null : String.valueOf(target.get("brxx_tmh")).trim();

        // 合并组合项目（bgxt_his_xm）与检验结果（bgxt_jyjg）到目标样本
        jdbcTemplate.update(
                "DELETE FROM bgxt_his_xm WHERE brxx_id = ? AND zhid IN " +
                        "(SELECT zhid FROM (SELECT zhid FROM bgxt_his_xm WHERE brxx_id = ?) t)",
                targetId,
                unboundSampleId
        );
        jdbcTemplate.update(
                "INSERT INTO bgxt_his_xm (brxx_id, zhid, sf, sfrq, czydm_sfr, zfbz, zfrq, czydm_zfr) " +
                        "SELECT ?, zhid, sf, sfrq, czydm_sfr, zfbz, zfrq, czydm_zfr " +
                        "FROM bgxt_his_xm WHERE brxx_id = ?",
                targetId,
                unboundSampleId
        );
        jdbcTemplate.update(
                "DELETE FROM bgxt_jyjg WHERE brxx_id = ? AND xmdm IN " +
                        "(SELECT xmdm FROM (SELECT xmdm FROM bgxt_jyjg WHERE brxx_id = ?) t)",
                targetId,
                unboundSampleId
        );
        jdbcTemplate.update(
                "INSERT INTO bgxt_jyjg (brxx_id, xmdm, xmzwmc, jyjg, jldw, bjzl, bjzh, ckz, jyri, czy, czri, zhid, " +
                        "ckzgx, ckzdx, bjzgx, bjzdx, gdbj, cjmxid, zfbz) " +
                        "SELECT ?, xmdm, xmzwmc, jyjg, jldw, bjzl, bjzh, ckz, jyri, czy, czri, zhid, " +
                        "ckzgx, ckzdx, bjzgx, bjzdx, gdbj, cjmxid, COALESCE(zfbz, 0) " +
                        "FROM bgxt_jyjg WHERE brxx_id = ?",
                targetId,
                unboundSampleId
        );

        // 删掉已并入的未绑定样本，避免留下两条记录
        jdbcTemplate.update("DELETE FROM bgxt_jyjg WHERE brxx_id = ?", unboundSampleId);
        jdbcTemplate.update("DELETE FROM bgxt_his_xm WHERE brxx_id = ?", unboundSampleId);
        jdbcTemplate.update("DELETE FROM bgxt_sample_process WHERE brxx_id = ?", unboundSampleId);
        jdbcTemplate.update("DELETE FROM bgxt_brxx WHERE brxx_id = ?", unboundSampleId);

        // 仪器上的样本号沿用未绑定样本原来占用的那个号（原号已经释放，不会重复）
        if (unboundInstrumentNo != null && unboundInstrumentId != null) {
            jdbcTemplate.update(
                    "UPDATE sys_cjysz_zb SET syh = ? WHERE sb_djid = ? AND (sample_no = ? OR sample_no = ?)",
                    unboundInstrumentNo,
                    unboundInstrumentId,
                    targetSyh,
                    targetBarcode
            );
        }

        Map<String, Object> loadResult = loadToInstrument(code, sbDjid, czydm);
        if (Boolean.TRUE.equals(loadResult.get("success"))
                && unboundInstrumentNo != null
                && unboundInstrumentId != null) {
            Integer routeInstrumentId = sbDjid != null ? sbDjid : unboundInstrumentId;
            jdbcTemplate.update(
                    "UPDATE bgxt_sample_instrument_route " +
                            "SET instrument_sample_no = ?, updated_at = NOW() " +
                            "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED'",
                    String.valueOf(unboundInstrumentNo),
                    targetId,
                    routeInstrumentId
            );
        }
        loadResult.put("mergedSampleId", targetId);
        loadResult.put("removedUnboundSampleId", unboundSampleId);
        if (Boolean.TRUE.equals(loadResult.get("success"))) {
            loadResult.put("message", "已并入所选样本并完成上机");
        }
        return loadResult;
    }

    /**
     * 重新绑定患者：解除绑定后的样本按关联申请单重新载入患者信息（姓名/性别/年龄/住院号/证件号等），
     * 同时恢复条码号与病人类别，之后可以继续上机、检验、审核。
     */
    @Transactional
    public Map<String, Object> bindPatient(Integer brxxId) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "样本ID不能为空");
            return resp;
        }
        List<Map<String, Object>> samples = jdbcTemplate.queryForList(
                "SELECT brxm, syh, bgbh, brxx_tmh FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                brxxId
        );
        if (samples.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "样本不存在");
            return resp;
        }
        Map<String, Object> sample = samples.get(0);
        String currentName = sample.get("brxm") == null ? "" : String.valueOf(sample.get("brxm")).trim();
        if (!currentName.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "样本已绑定患者，无需重复绑定");
            return resp;
        }
        String sampleNo = sample.get("syh") == null ? "" : String.valueOf(sample.get("syh")).trim();
        String applicationNo = sample.get("bgbh") == null ? "" : String.valueOf(sample.get("bgbh")).trim();
        if (applicationNo.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "样本未关联申请单，无法重新绑定患者");
            return resp;
        }

        List<Map<String, Object>> applications = jdbcTemplate.queryForList(
                "SELECT patient_name, gender, age, patient_id, inpatient_no, outpatient_no, id_number, phone, " +
                        "primary_diagnosis, visit_type " +
                        "FROM bgxt_patient_application WHERE application_no = ? ORDER BY id DESC LIMIT 1",
                applicationNo
        );
        if (applications.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "未找到申请单 " + applicationNo + " 的患者信息");
            return resp;
        }
        Map<String, Object> application = applications.get(0);
        String patientName = application.get("patient_name") == null
                ? "" : String.valueOf(application.get("patient_name")).trim();
        if (patientName.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "申请单缺少患者姓名，无法重新绑定");
            return resp;
        }

        String gender = application.get("gender") == null ? null : String.valueOf(application.get("gender"));
        Integer sex = null;
        if ("男".equals(gender) || "1".equals(gender) || "M".equalsIgnoreCase(gender)) {
            sex = 1;
        } else if ("女".equals(gender) || "2".equals(gender) || "F".equalsIgnoreCase(gender)) {
            sex = 2;
        }

        String age = application.get("age") == null ? null : String.valueOf(application.get("age"));
        String ageUnit = "1";
        if (age != null && age.contains("月")) {
            ageUnit = "2";
        } else if (age != null && age.contains("天")) {
            ageUnit = "3";
        }

        String hisPatientId = application.get("patient_id") == null
                ? null : String.valueOf(application.get("patient_id")).trim();
        String idNumber = application.get("id_number") == null
                ? null : String.valueOf(application.get("id_number")).trim();
        String inpatientNo = application.get("inpatient_no") == null
                ? null : String.valueOf(application.get("inpatient_no")).trim();
        String outpatientNo = application.get("outpatient_no") == null
                ? null : String.valueOf(application.get("outpatient_no")).trim();
        String patientNo = firstText(hisPatientId, idNumber, outpatientNo, inpatientNo, applicationNo);

        String visitType = application.get("visit_type") == null ? null : String.valueOf(application.get("visit_type"));
        Integer patientType = visitType != null && visitType.contains("住院") ? 2 : 1;

        // 科室/床号取住院申请单上的记录
        List<Map<String, Object>> inpatientRows = jdbcTemplate.queryForList(
                "SELECT dept_code, bed_no FROM bgxt_inpatient_application " +
                        "WHERE application_no = ? ORDER BY id DESC LIMIT 1",
                applicationNo
        );
        Map<String, Object> inpatient = inpatientRows.isEmpty() ? Collections.emptyMap() : inpatientRows.get(0);
        String barcode = sample.get("brxx_tmh") == null
                ? "" : String.valueOf(sample.get("brxx_tmh")).trim();
        if (barcode.isEmpty()) {
            List<String> barcodes = jdbcTemplate.queryForList(
                    "SELECT brxx_tmh FROM bgxt_brxx WHERE bgbh = ? AND brxx_id <> ? " +
                            "AND brxx_tmh IS NOT NULL AND TRIM(brxx_tmh) <> '' ORDER BY brxx_id DESC LIMIT 1",
                    String.class,
                    applicationNo,
                    brxxId
            );
            barcode = barcodes.isEmpty() ? "" : barcodes.get(0);
        }

        jdbcTemplate.update(
                "UPDATE bgxt_brxx SET brbh = ?, brxm = ?, brxb = ?, brnl = ?, nllx = ?, brlb = ?, " +
                        "ksdm = ?, brch = ?, lczd = ?, zjhm = ?, lxfs = ?, brxx_tmh = ? WHERE brxx_id = ?",
                patientNo,
                patientName,
                sex,
                age,
                ageUnit,
                patientType,
                inpatient.get("dept_code"),
                inpatient.get("bed_no"),
                application.get("primary_diagnosis"),
                application.get("id_number"),
                application.get("phone"),
                barcode,
                brxxId
        );

        resp.put("success", true);
        resp.put("message", "已重新绑定患者：" + patientName);
        resp.put("brxxId", brxxId);
        resp.put("patientName", patientName);
        resp.put("barcode", barcode);
        return resp;
    }

    @Transactional
    public Map<String, Object> deleteUnboundSample(Integer brxxId) {
        if (brxxId == null) {
            throw new IllegalArgumentException("样本ID不能为空");
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT brxm FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                brxxId
        );
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("样本不存在");
        }
        String patientName = rows.get(0).get("brxm") == null ? "" : String.valueOf(rows.get(0).get("brxm")).trim();
        if (!patientName.isEmpty()) {
            throw new IllegalArgumentException("样本仍绑定患者，不能删除");
        }

        List<Long> cjids = jdbcTemplate.queryForList(
                "SELECT DISTINCT cjid FROM sys_cj_event WHERE brxx_id = ? AND cjid IS NOT NULL",
                Long.class,
                brxxId
        );
        for (Long cjid : cjids) {
            jdbcTemplate.update("DELETE FROM sys_cj_image WHERE cjid = ?", cjid);
            jdbcTemplate.update("DELETE FROM sys_cjysz_mx WHERE cjid = ?", cjid);
            jdbcTemplate.update("DELETE FROM sys_cj_event WHERE cjid = ?", cjid);
            jdbcTemplate.update("DELETE FROM sys_cjysz_zb WHERE cjid = ?", cjid);
        }
        jdbcTemplate.update("DELETE FROM bgxt_sample_instrument_route WHERE brxx_id = ?", brxxId);
        jdbcTemplate.update("DELETE FROM bgxt_jyjg WHERE brxx_id = ?", brxxId);
        jdbcTemplate.update("DELETE FROM bgxt_sample_process WHERE brxx_id = ?", brxxId);
        jdbcTemplate.update("DELETE FROM bgxt_sample_receive_record WHERE brxx_id = ?", brxxId);
        int deleted = jdbcTemplate.update("DELETE FROM bgxt_brxx WHERE brxx_id = ?", brxxId);

        Map<String, Object> response = new HashMap<>();
        response.put("success", deleted > 0);
        response.put("message", deleted > 0 ? "未绑定样本已删除" : "未绑定样本删除失败");
        response.put("deletedSamples", deleted);
        response.put("deletedCollectorResults", cjids.size());
        return response;
    }

    private List<Integer> filterByPatientType(List<Integer> ids, String patientType) {
        if (ids.isEmpty()) return ids;
        List<Integer> filtered = new ArrayList<>();
        for (Integer id : ids) {
            BgxtBrxx brxx = brxxMapper.selectById(id);
            if (brxx == null) continue;
            boolean match = false;
            switch (patientType) {
                case "未审核":
                    match = brxx.getYbzt() == null || brxx.getYbzt() == 0 || brxx.getYbzt() == 1;
                    break;
                case "已出结果":
                    match = brxx.getYbzt() != null && brxx.getYbzt() >= 1;
                    break;
                case "已打印":
                case "已出报告":
                    match = brxx.getYbzt() != null && brxx.getYbzt() == 3;
                    break;
                case "已检验":
                    match = brxx.getYbzt() != null && brxx.getYbzt() == 1;
                    break;
                case "门诊":
                    match = brxx.getBrlb() != null && brxx.getBrlb() == 1;
                    break;
                case "住院":
                    match = brxx.getBrlb() != null && brxx.getBrlb() == 2;
                    break;
                case "体检":
                    match = brxx.getBrlb() != null && brxx.getBrlb() == 3;
                    break;
                case "其他":
                    match = brxx.getBrlb() != null && brxx.getBrlb() == 4;
                    break;
                case "科研":
                    match = brxx.getBrlb() != null && brxx.getBrlb() == 5;
                    break;
                default:
                    match = true;
                    break;
            }
            if (match) filtered.add(id);
        }
        return filtered;
    }

    @Transactional
    public Map<String, Object> inspectSample(Integer brxxId, String czydm) {
        return inspectSample(brxxId, czydm, false, null);
    }

    @Transactional
    public Map<String, Object> inspectSample(Integer brxxId, String czydm, boolean confirmEmpty) {
        return inspectSample(brxxId, czydm, confirmEmpty, null);
    }

    @Transactional
    public Map<String, Object> inspectSample(Integer brxxId, String czydm, boolean confirmEmpty, Integer sbDjid) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        String operatorCode = czydm;
        if (operatorCode == null || operatorCode.trim().isEmpty()) {
            operatorCode = "admin";
        }

        Map<String, Object> reviewRequest = new HashMap<>();
        reviewRequest.put("stage", "FIRST");
        reviewRequest.put("operatorCode", operatorCode);
        reviewRequest.put("operatorName", operatorCode);
        reviewRequest.put("confirmEmpty", confirmEmpty);
        if (sbDjid != null) {
            reviewRequest.put("sbDjid", sbDjid);
        }
        return reportReviewService.review(brxxId, reviewRequest);
    }

    @Transactional
    public Map<String, Object> auditSample(Integer brxxId, String czydm) {
        return auditSample(brxxId, czydm, null);
    }

    @Transactional
    public Map<String, Object> auditSample(Integer brxxId, String czydm, Integer sbDjid) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        if (sbDjid != null) {
            Map<String, Object> reviewRequest = new HashMap<>();
            reviewRequest.put("stage", "FINAL");
            reviewRequest.put("operatorCode", czydm == null || czydm.trim().isEmpty() ? "admin" : czydm);
            reviewRequest.put("operatorName", czydm == null || czydm.trim().isEmpty() ? "admin" : czydm);
            reviewRequest.put("confirmEmpty", true);
            reviewRequest.put("sbDjid", sbDjid);
            return reportReviewService.review(brxxId, reviewRequest);
        }

        List<Map<String, Object>> warnings = auditVerificationService.verify(brxxId, czydm);
        boolean hasError = auditVerificationService.hasErrors(warnings);
        if (hasError) {
            String errorMsg = warnings.stream()
                .filter(w -> "error".equals(w.get("level")))
                .map(w -> String.valueOf(w.get("message")))
                .findFirst().orElse("审核验证失败");
            resp.put("success", false);
            resp.put("message", errorMsg);
            resp.put("warnings", warnings);
            return resp;
        }

        int rowsAffected = brxxMapper.auditById(brxxId, czydm);
        if (rowsAffected == 0) {
            resp.put("success", false);
            resp.put("message", "样本状态已改变，审核失败");
            return resp;
        }
        sampleProcessService.mark(brxxId, SampleProcessStatus.FINAL_REVIEWED, czydm,
            null, java.time.LocalDateTime.now(), "样本审核");
        inpatientApplicationMapper.updateSampleStatusBySampleId(brxxId, 2);

        try {
            // audit log handled by @OperationLog on controller
        } catch (Exception e) {
            log.warn("记录操作日志失败: {}", e.getMessage());
        }

        try {
            String auditContent = "AUDIT:" + brxxId + ":" + czydm + ":" + System.currentTimeMillis();
            String caSignature = caSignatureService.sign(czydm, auditContent);
            resp.put("caSignature", caSignature);
            log.info("CA电子签名已记录: brxxId={}, czydm={}", brxxId, czydm);
        } catch (Exception e) {
            log.warn("CA签名记录失败(不影响审核): brxxId={}, error={}", brxxId, e.getMessage());
        }

        resp.put("success", true);
        resp.put("message", "样本已复审");
        resp.put("warnings", warnings);
        try {
            hisNotificationService.notifySampleStatus(brxxId, 3);
        } catch (Exception e) {
            log.warn("复审完成回写 HIS 状态失败: brxxId={}, error={}", brxxId, e.getMessage());
        }
        return resp;
    }

    @Transactional
    public Map<String, Object> printSample(Integer brxxId) {
        return printSample(brxxId, null, null);
    }

    @Transactional
    public Map<String, Object> printSample(Integer brxxId, String czydm) {
        return printSample(brxxId, czydm, null);
    }

    @Transactional
    public Map<String, Object> printSample(Integer brxxId, String czydm, Integer sbDjid) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        Integer currentStatus = brxxMapper.selectStatusById(brxxId);
        if (currentStatus == null) {
            resp.put("success", false);
            resp.put("message", "样本不存在");
            return resp;
        }
        if (currentStatus != 2 && currentStatus != 3 && currentStatus != 6) {
            resp.put("success", false);
            resp.put("message", "样本尚未复审，无法打印");
            return resp;
        }

        Integer resultCount = jyjgMapper.countByBrxxId(brxxId);
        if (resultCount == null || resultCount == 0) {
            resp.put("success", false);
            resp.put("message", "当前样本尚未产生任何检验结果，不能打印");
            return resp;
        }

        List<Map<String, Object>> reportUnits = getReportInstruments(brxxId);
        if (sbDjid != null) {
            List<Map<String, Object>> selectedUnits = new ArrayList<>();
            for (Map<String, Object> unit : reportUnits) {
                Integer unitSbDjid = firstInteger(unit, "sbDjid", "sb_djid");
                if (sbDjid.equals(unitSbDjid)) {
                    selectedUnits.add(unit);
                }
            }
            reportUnits = selectedUnits;
        }
        if (reportUnits.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "当前仪器没有可打印的报告结果");
            return resp;
        }

        Integer currentPrintCount = brxxMapper.selectPrintCountById(brxxId);
        int newPrintCount = (currentPrintCount == null ? 0 : currentPrintCount) + 1;

        brxxMapper.updatePrintById(brxxId, newPrintCount);

        try {
            jgdybMapper.insertPrintLog(brxxId, null, null, null);
        } catch (Exception e) {
            log.warn("打印日志记录失败: brxxId={}", brxxId, e);
        }
        sampleProcessService.mark(brxxId, SampleProcessStatus.REPORT_PRINTED, czydm,
            null, java.time.LocalDateTime.now(), "打印报告");

        try {
            hisNotificationService.notifySampleStatus(brxxId, 3);
        } catch (Exception e) {
            log.warn("HIS状态通知失败: brxxId={}", brxxId, e);
        }

        resp.put("success", true);
        resp.put("message", "样本已打印（第" + newPrintCount + "次）");
        resp.put("printCount", newPrintCount);
        resp.put("reportUnits", reportUnits);
        resp.put("reportCount", reportUnits.size());
        return resp;
    }

    @Transactional
    public List<Map<String, Object>> listResults(Integer brxxId, Integer sbDjid) {
        if (brxxId == null) {
            return new ArrayList<>();
        }
        Integer existingResultCount = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM bgxt_jyjg WHERE brxx_id = ?",
                Integer.class,
                brxxId
        );
        if (existingResultCount == null || existingResultCount == 0) {
            ensurePatientResultsFromCombos(brxxId);
        }

        Map<String, Object> brxx = null;
        try {
            brxx = brxxMapper.selectPatientContextById(brxxId);
        } catch (Exception ignored) {
        }

        List<Map<String, Object>> list = jyjgMapper.selectResultsByBrxxId(brxxId);

        Integer effectiveSbDjid = sbDjid;
        if (brxx != null) {
            Object sbDjidObj = brxx.get("sb_djid");
            if (effectiveSbDjid == null && sbDjidObj instanceof Integer) {
                effectiveSbDjid = (Integer) sbDjidObj;
            } else if (effectiveSbDjid == null && sbDjidObj != null) {
                effectiveSbDjid = toInt(sbDjidObj);
            }
        }

        List<Map<String, Object>> routeRows = jdbcTemplate.queryForList(
            "SELECT project_type, project_id, sb_djid FROM bgxt_sample_instrument_route " +
                "WHERE brxx_id = ? AND route_status = 'LOADED'",
            brxxId
        );
        Set<Integer> comboIds = new LinkedHashSet<>();
        for (Map<String, Object> route : routeRows) {
            if ("COMBO".equals(textValue(route.get("project_type")))) {
                Integer comboId = toInt(route.get("project_id"));
                if (comboId != null) {
                    comboIds.add(comboId);
                }
            }
        }
        Map<Integer, List<Integer>> comboItemIds = new HashMap<>();
        if (!comboIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(comboIds.size(), "?"));
            List<Map<String, Object>> comboItems = jdbcTemplate.queryForList(
                "SELECT zhid, xmid FROM bgxt_xmzh_mx WHERE zhid IN (" + placeholders + ")",
                comboIds.toArray()
            );
            for (Map<String, Object> comboItem : comboItems) {
                Integer comboId = toInt(comboItem.get("zhid"));
                Integer itemId = toInt(comboItem.get("xmid"));
                if (comboId != null && itemId != null) {
                    comboItemIds.computeIfAbsent(comboId, key -> new ArrayList<>()).add(itemId);
                }
            }
        }

        Map<Integer, Integer> routeInstrumentByItem = new HashMap<>();
        for (Map<String, Object> route : routeRows) {
            String projectType = textValue(route.get("project_type"));
            Integer projectId = toInt(route.get("project_id"));
            Integer routeInstrument = toInt(route.get("sb_djid"));
            if (projectId == null || routeInstrument == null) {
                continue;
            }
            if ("ITEM".equals(projectType)) {
                putPreferredItemInstrument(routeInstrumentByItem, projectId, routeInstrument, effectiveSbDjid);
            } else if ("COMBO".equals(projectType)) {
                for (Integer itemId : comboItemIds.getOrDefault(projectId, Collections.emptyList())) {
                    putPreferredItemInstrument(routeInstrumentByItem, itemId, routeInstrument, effectiveSbDjid);
                }
            }
        }

        if (effectiveSbDjid != null) {
            Set<Integer> routedItemIds = new LinkedHashSet<>();
            Set<Integer> routedComboIds = new LinkedHashSet<>();
            for (Map<String, Object> route : routeRows) {
                if (!effectiveSbDjid.equals(toInt(route.get("sb_djid")))) {
                    continue;
                }
                String projectType = textValue(route.get("project_type"));
                Integer projectId = toInt(route.get("project_id"));
                if (projectId == null) {
                    continue;
                }
                if ("ITEM".equals(projectType)) {
                    routedItemIds.add(projectId);
                } else if ("COMBO".equals(projectType)) {
                    routedComboIds.add(projectId);
                    routedItemIds.addAll(comboItemIds.getOrDefault(projectId, Collections.emptyList()));
                }
            }
            if (!routedItemIds.isEmpty() || !routedComboIds.isEmpty()) {
                list.removeIf(item -> {
                    Integer xmid = toInt(item.get("xmid"));
                    Integer zhid = toInt(item.get("zhid"));
                    return !routedItemIds.contains(xmid) && !routedComboIds.contains(zhid);
                });
            }
        }

        if (effectiveSbDjid != null) {
            appendMissingRouteResults(brxxId, effectiveSbDjid, routeRows, list);
        }

        String patientAge = brxx == null ? "" : textValue(brxx.get("brnl"));
        String patientAgeUnit = brxx == null ? "" : textValue(brxx.get("nllx"));
        Integer patientSex = brxx == null ? null : toInt(brxx.get("brxb"));
        for (Map<String, Object> item : list) {
            Integer xmid = toInt(item.get("xmid"));
            Integer itemInstrument = routeInstrumentByItem.get(xmid);
            if (itemInstrument == null) {
                itemInstrument = effectiveSbDjid;
            }
            Map<String, Object> range = brxx == null
                ? matchReferenceRange(brxxId, xmid, itemInstrument)
                : referenceRangeService.resolve(xmid, itemInstrument, patientAge, patientAgeUnit, patientSex);
            item.put("sbDjid", itemInstrument);
            item.put("refRange", range == null ? "" : textValue(range.get("ckz")));
            item.put("ckzgx", range == null ? null : range.get("ckzgx"));
            item.put("ckzdx", range == null ? null : range.get("ckzdx"));
            item.put("criticalHigh", range == null ? null : range.get("bjzgx"));
            item.put("criticalLow", range == null ? null : range.get("bjzdx"));
            item.put("highLowFlag", referenceRangeService.computeHighLowFlag(
                textValue(item.get("result")), range));
        }

        applyComboResultOrdering(brxxId, effectiveSbDjid, list);
        return list;
    }

    private void putPreferredItemInstrument(Map<Integer, Integer> mappings, Integer xmid,
                                            Integer instrumentId, Integer preferredInstrumentId) {
        Integer current = mappings.get(xmid);
        if (current == null || instrumentId.equals(preferredInstrumentId)) {
            mappings.put(xmid, instrumentId);
        }
    }

    private void appendMissingRouteResults(Integer brxxId, Integer sbDjid,
                                           List<Map<String, Object>> routeRows,
                                           List<Map<String, Object>> results) {
        Set<Integer> existingItemIds = new LinkedHashSet<>();
        for (Map<String, Object> result : results) {
            Integer xmid = toInt(result.get("xmid"));
            if (xmid != null) {
                existingItemIds.add(xmid);
            }
        }

        Set<Integer> orderedRoutedItemIds = new LinkedHashSet<>();
        for (Map<String, Object> route : routeRows) {
            if (!sbDjid.equals(toInt(route.get("sb_djid")))) {
                continue;
            }
            Integer projectId = toInt(route.get("project_id"));
            if (projectId == null) {
                continue;
            }
            String projectType = textValue(route.get("project_type"));
            if ("ITEM".equalsIgnoreCase(projectType)) {
                orderedRoutedItemIds.add(projectId);
            } else if ("COMBO".equalsIgnoreCase(projectType)) {
                for (Map<String, Object> item : bgxtXmzhMxMapper.getComboItems(projectId)) {
                    Integer xmid = toInt(item.get("xmid"));
                    if (xmid != null) {
                        orderedRoutedItemIds.add(xmid);
                    }
                }
            }
        }

        for (Integer xmid : orderedRoutedItemIds) {
            if (existingItemIds.contains(xmid)) {
                continue;
            }
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                    "SELECT xmid, xmdm, xmzwmc, xmywmc, xmdw " +
                            "FROM sys_jyxm_full WHERE xmid = ? LIMIT 1",
                    xmid
            );
            if (rows.isEmpty()) {
                continue;
            }
            Map<String, Object> source = rows.get(0);
            Map<String, Object> row = new LinkedHashMap<>();
            row.put("code", source.get("xmdm"));
            row.put("xmid", xmid);
            row.put("name", source.get("xmzwmc"));
            row.put("shortName", source.get("xmywmc"));
            row.put("xmywmc", source.get("xmywmc"));
            row.put("unit", source.get("xmdw"));
            row.put("result", "");
            row.put("refRange", "");
            row.put("highLowFlag", "");
            row.put("criticalLow", null);
            row.put("criticalHigh", null);
            results.add(row);
            existingItemIds.add(xmid);
        }
    }

    public Map<String, Object> getPatientProjectSelector(Integer brxxId, Integer sbDjid) {
        Map<String, Object> result = new HashMap<>();
        List<Map<String, Object>> existingCombos = new ArrayList<>();
        List<Map<String, Object>> existingItems = new ArrayList<>();
        List<Map<String, Object>> availableCombos = new ArrayList<>();
        List<Map<String, Object>> availableItems = new ArrayList<>();

        if (brxxId == null) {
            result.put("existingCombos", existingCombos);
            result.put("existingItems", existingItems);
            result.put("availableCombos", availableCombos);
            result.put("availableItems", availableItems);
            return result;
        }

        Set<Integer> routedComboIds = new LinkedHashSet<>();
        Set<Integer> routedItemIds = new LinkedHashSet<>();
        if (sbDjid != null) {
            List<Map<String, Object>> routeRows = jdbcTemplate.queryForList(
                "SELECT project_type, project_id FROM bgxt_sample_instrument_route " +
                    "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED'",
                brxxId,
                sbDjid
            );
            for (Map<String, Object> route : routeRows) {
                Integer projectId = toInt(route.get("project_id"));
                if (projectId == null) {
                    continue;
                }
                if ("COMBO".equals(textValue(route.get("project_type")))) {
                    routedComboIds.add(projectId);
                    for (Map<String, Object> item : bgxtXmzhMxMapper.getComboItems(projectId)) {
                        Integer xmid = toInt(item.get("xmid"));
                        if (xmid != null) {
                            routedItemIds.add(xmid);
                        }
                    }
                } else if ("ITEM".equals(textValue(route.get("project_type")))) {
                    routedItemIds.add(projectId);
                }
            }
        }

        for (Map<String, Object> row : bgxtHisXmMapper.selectByBrxxId(brxxId)) {
            Integer zhid = toInt(row.get("zhid"));
            if (zhid == null) {
                continue;
            }
            if (sbDjid == null || routedComboIds.contains(zhid)) {
                existingCombos.add(buildComboRow(zhid, row.get("zhxmmc"), row.get("pym"), row.get("zhxmdm")));
            }
        }

        existingItems = buildPatientItems(brxxId);
        if (sbDjid != null) {
            existingItems.removeIf(row -> !routedItemIds.contains(toInt(row.get("xmid"))));
        }
        if (sbDjid != null) {
            for (Map<String, Object> row : bgxtYqxmzhMapper.findCombosByInstrument(sbDjid)) {
                Integer zhid = toInt(row.get("zhid"));
                if (zhid != null && !routedComboIds.contains(zhid)) {
                    availableCombos.add(buildComboRow(zhid, row.get("zhmc"), row.get("pym"), row.get("his_xmdm")));
                }
            }
            for (Map<String, Object> row : sysCjdzbMapper.findItemsByInstrument(sbDjid)) {
                Integer xmid = toInt(row.get("xmid"));
                if (xmid != null && !routedItemIds.contains(xmid)) {
                    availableItems.add(buildItemRow(row));
                }
            }
        }

        result.put("existingCombos", existingCombos);
        result.put("existingItems", existingItems);
        result.put("availableCombos", availableCombos);
        result.put("availableItems", availableItems);
        return result;
    }

    @Transactional
    public void addPatientCombo(Integer brxxId, Integer zhid) {
        addPatientCombo(brxxId, zhid, null, "", "");
    }

    @Transactional
    public void addPatientCombo(Integer brxxId, Integer zhid, Integer sbDjid,
                                String operatorCode, String operatorName) {
        if (brxxId == null || zhid == null) {
            throw new IllegalArgumentException("样本ID和组合ID不能为空");
        }
        bgxtHisXmMapper.insertPatientCombo(brxxId, zhid);
        ensurePatientResultsFromCombos(brxxId);
        bindProjectToInstrument(brxxId, sbDjid, "COMBO", zhid, operatorCode, operatorName);
    }

    @Transactional
    public void removePatientCombo(Integer brxxId, Integer zhid, String czydm) {
        if (brxxId == null || zhid == null) {
            throw new IllegalArgumentException("样本ID和组合ID不能为空");
        }
        List<Map<String, Object>> comboItems = bgxtXmzhMxMapper.getComboItems(zhid);
        bgxtHisXmMapper.removePatientCombo(brxxId, zhid, czydm);
        boolean hasInsertableItem = false;
        for (Map<String, Object> item : comboItems) {
            Integer xmid = toInt(item.get("xmid"));
            if (xmid == null) {
                continue;
            }
            hasInsertableItem = true;
            if (!isItemInPatientCombos(brxxId, xmid)) {
                jyjgMapper.deleteByBrxxIdAndXmid(brxxId, xmid);
            }
        }
        if (!hasInsertableItem) {
            jyjgMapper.deleteByBrxxIdAndZhid(brxxId, zhid);
        }
    }

    @Transactional
    public void addPatientItem(Integer brxxId, Integer xmid) {
        addPatientItem(brxxId, xmid, null, "", "");
    }

    @Transactional
    public void addPatientItem(Integer brxxId, Integer xmid, Integer sbDjid,
                               String operatorCode, String operatorName) {
        if (brxxId == null || xmid == null) {
            throw new IllegalArgumentException("样本ID和项目ID不能为空");
        }
        Integer count = jyjgMapper.countByBrxxIdAndXmid(brxxId, xmid);
        if (count == null || count == 0) {
            jyjgMapper.insertResultSimple(brxxId, xmid, "");
        }
        bindProjectToInstrument(brxxId, sbDjid, "ITEM", xmid, operatorCode, operatorName);
    }

    private void bindProjectToInstrument(Integer brxxId, Integer sbDjid, String projectType,
                                         Integer projectId, String operatorCode, String operatorName) {
        if (sbDjid == null) {
            throw new IllegalArgumentException("请先选择仪器后再添加项目");
        }

        List<Map<String, Object>> instruments = jdbcTemplate.queryForList(
            "SELECT sbmc FROM sys_sbdjb WHERE sb_djid = ? LIMIT 1",
            sbDjid
        );
        if (instruments.isEmpty()) {
            throw new IllegalArgumentException("当前仪器不存在或已被删除");
        }

        Integer finalizedCount = jdbcTemplate.queryForObject(
            "SELECT COUNT(*) FROM bgxt_sample_instrument_route " +
                "WHERE brxx_id = ? AND sb_djid = ? AND COALESCE(review_status, 4) >= 6",
            Integer.class,
            brxxId,
            sbDjid
        );
        if (finalizedCount != null && finalizedCount > 0) {
            throw new IllegalArgumentException("当前仪器样本已复审，不能再添加检验项目");
        }

        String projectName;
        if ("COMBO".equals(projectType)) {
            if (bgxtYqxmzhMapper.existsBySbDjidAndZhid(sbDjid, projectId).isEmpty()) {
                throw new IllegalArgumentException("当前仪器未配置该组合项目");
            }
            List<Map<String, Object>> combos = jdbcTemplate.queryForList(
                "SELECT zhmc FROM bgxt_xmzh_zb WHERE zhid = ? LIMIT 1",
                projectId
            );
            if (combos.isEmpty()) {
                throw new IllegalArgumentException("组合项目不存在");
            }
            projectName = textValue(combos.get(0).get("zhmc"));
        } else {
            if (sysCjdzbMapper.existsBySbDjidAndXmid(sbDjid, projectId).isEmpty()) {
                throw new IllegalArgumentException("当前仪器未配置该检验项目");
            }
            List<Map<String, Object>> items = jdbcTemplate.queryForList(
                "SELECT xmzwmc FROM sys_jyxm_full WHERE xmid = ? LIMIT 1",
                projectId
            );
            if (items.isEmpty()) {
                throw new IllegalArgumentException("检验项目不存在");
            }
            projectName = textValue(items.get(0).get("xmzwmc"));
        }

        String resolvedOperatorCode = operatorCode == null ? "" : operatorCode.trim();
        if (resolvedOperatorCode.isEmpty()) {
            resolvedOperatorCode = "admin";
        }
        String resolvedOperatorName = operatorName == null ? "" : operatorName.trim();
        if (resolvedOperatorName.isEmpty()) {
            List<String> names = jdbcTemplate.queryForList(
                "SELECT czyxm FROM sys_czydm WHERE czydm = ? LIMIT 1",
                String.class,
                resolvedOperatorCode
            );
            resolvedOperatorName = names.isEmpty() ? resolvedOperatorCode : names.get(0);
        }

        String instrumentSampleNo = null;
        List<String> routeSampleNos = jdbcTemplate.queryForList(
            "SELECT instrument_sample_no FROM bgxt_sample_instrument_route " +
                "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED' " +
                "AND instrument_sample_no IS NOT NULL AND instrument_sample_no <> '' " +
                "ORDER BY id LIMIT 1",
            String.class,
            brxxId,
            sbDjid
        );
        if (!routeSampleNos.isEmpty()) {
            instrumentSampleNo = routeSampleNos.get(0);
        } else {
            List<String> sampleNos = jdbcTemplate.queryForList(
                "SELECT syh FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                String.class,
                brxxId
            );
            if (!sampleNos.isEmpty()) {
                instrumentSampleNo = sampleNos.get(0);
            }
        }

        String instrumentName = textValue(instruments.get(0).get("sbmc"));
        String projectKey = ("COMBO".equals(projectType) ? "C:" : "I:") + projectId;
        jdbcTemplate.update(
            "INSERT INTO bgxt_sample_instrument_route (" +
                "brxx_id, project_key, project_type, project_id, project_name, sb_djid, " +
                "instrument_name, instrument_sample_no, route_status, review_status, message, " +
                "operator_code, operator_name, load_time" +
                ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, 'LOADED', 4, '手工添加检验项目', ?, ?, NOW()) " +
                "ON DUPLICATE KEY UPDATE " +
                "project_type = VALUES(project_type), project_id = VALUES(project_id), " +
                "project_name = VALUES(project_name), sb_djid = VALUES(sb_djid), " +
                "instrument_name = VALUES(instrument_name), " +
                "instrument_sample_no = VALUES(instrument_sample_no), " +
                "route_status = 'LOADED', message = VALUES(message), " +
                "operator_code = VALUES(operator_code), operator_name = VALUES(operator_name), " +
                "load_time = NOW(), updated_at = NOW()",
            brxxId,
            projectKey,
            projectType,
            projectId,
            projectName,
            sbDjid,
            instrumentName,
            instrumentSampleNo,
            resolvedOperatorCode,
            resolvedOperatorName
        );
    }

    @Transactional
    public void removePatientItem(Integer brxxId, Integer xmid) {
        if (brxxId == null || xmid == null) {
            throw new IllegalArgumentException("样本ID和项目ID不能为空");
        }
        if (xmid < 0) {
            removePatientCombo(brxxId, -xmid, "");
            return;
        }
        List<Integer> comboIds = new ArrayList<>();
        for (Map<String, Object> combo : bgxtHisXmMapper.selectByBrxxId(brxxId)) {
            Integer zhid = toInt(combo.get("zhid"));
            if (zhid == null) {
                continue;
            }
            for (Map<String, Object> item : bgxtXmzhMxMapper.getComboItems(zhid)) {
                if (xmid.equals(toInt(item.get("xmid")))) {
                    comboIds.add(zhid);
                    break;
                }
            }
        }
        for (Integer zhid : comboIds) {
            removePatientCombo(brxxId, zhid, "");
        }
        jyjgMapper.deleteByBrxxIdAndXmid(brxxId, xmid);
    }

    private void applyComboResultOrdering(
            Integer brxxId,
            Integer sbDjid,
            List<Map<String, Object>> results) {
        if (results == null || results.isEmpty()) {
            return;
        }

        Map<Integer, ResultComboMeta> itemMetaMap = new HashMap<>();
        Map<Integer, ResultComboMeta> comboMetaMap = new HashMap<>();
        Map<String, Integer> categoryOrderMap = new LinkedHashMap<>();
        ResultComboMeta soleComboMeta = null;
        int soleComboMaxItemOrder = 0;
        int comboSequence = 0;

        List<Map<String, Object>> orderCombos;
        if (sbDjid == null) {
            orderCombos = bgxtHisXmMapper.selectByBrxxId(brxxId);
        } else {
            Map<Integer, Map<String, Object>> hisComboById = new LinkedHashMap<>();
            for (Map<String, Object> combo : bgxtHisXmMapper.selectByBrxxId(brxxId)) {
                Integer zhid = toInt(combo.get("zhid"));
                if (zhid != null) {
                    hisComboById.putIfAbsent(zhid, combo);
                }
            }

            orderCombos = new ArrayList<>();
            List<Map<String, Object>> routeRows = jdbcTemplate.queryForList(
                    "SELECT route.project_type, route.project_id, route.project_name, " +
                            "COALESCE(yq.zhsx, 999999) AS combo_order " +
                            "FROM bgxt_sample_instrument_route route " +
                            "LEFT JOIN bgxt_yqxmzh yq ON yq.zhid = route.project_id " +
                            "AND yq.sb_djid = route.sb_djid AND route.project_type = 'COMBO' " +
                            "WHERE route.brxx_id = ? AND route.sb_djid = ? " +
                            "AND route.route_status = 'LOADED' " +
                            "ORDER BY COALESCE(yq.zhsx, 999999), route.id",
                    brxxId, sbDjid
            );
            for (Map<String, Object> route : routeRows) {
                Integer projectId = toInt(route.get("project_id"));
                if (projectId == null) {
                    continue;
                }
                Map<String, Object> orderCombo = new LinkedHashMap<>();
                String projectType = textValue(route.get("project_type"));
                orderCombo.put("projectType", projectType);
                orderCombo.put("comboOrder", route.get("combo_order"));
                if ("ITEM".equalsIgnoreCase(projectType)) {
                    orderCombo.put("xmid", projectId);
                    orderCombo.put("comboName", route.get("project_name"));
                } else {
                    Map<String, Object> source = hisComboById.get(projectId);
                    orderCombo.put("zhid", projectId);
                    orderCombo.put("zhxmmc", source == null ? route.get("project_name") : source.get("zhxmmc"));
                    orderCombo.put("zhlx", source == null ? "未分类" : source.get("zhlx"));
                }
                orderCombos.add(orderCombo);
            }
        }

        for (Map<String, Object> combo : orderCombos) {
            String orderProjectType = textValue(combo.get("projectType"));
            if ("ITEM".equalsIgnoreCase(orderProjectType)) {
                comboSequence++;
                Integer xmid = toInt(combo.get("xmid"));
                if (xmid == null) {
                    continue;
                }
                int comboOrder = toInt(combo.get("comboOrder")) == null
                        ? 999999 : toInt(combo.get("comboOrder"));
                String comboName = textValue(combo.get("comboName"), "其他项目");
                categoryOrderMap.putIfAbsent("未分类", comboSequence);
                ResultComboMeta itemMeta = new ResultComboMeta(
                        "未分类", comboName, comboOrder, 1,
                        categoryOrderMap.get("未分类"), comboSequence);
                itemMetaMap.putIfAbsent(xmid, itemMeta);
                comboMetaMap.putIfAbsent(-xmid, itemMeta);
                continue;
            }

            Integer zhid = toInt(combo.get("zhid"));
            if (zhid == null) {
                continue;
            }

            comboSequence++;
            String category = textValue(combo.get("zhlx"), "未分类");
            String comboName = textValue(combo.get("zhxmmc"), "其他项目");
            int comboOrder = toInt(combo.get("comboOrder")) == null
                ? 999999
                : toInt(combo.get("comboOrder"));
            categoryOrderMap.putIfAbsent(category, comboSequence);

            ResultComboMeta comboMeta = new ResultComboMeta(
                category,
                comboName,
                comboOrder,
                0,
                categoryOrderMap.get(category),
                comboSequence
            );
            comboMetaMap.putIfAbsent(zhid, comboMeta);
            if (comboMetaMap.size() == 1) {
                soleComboMeta = comboMeta;
                soleComboMaxItemOrder = 0;
            }

            int itemSequence = 0;
            for (Map<String, Object> item : bgxtXmzhMxMapper.getComboItems(zhid)) {
                Integer xmid = toInt(item.get("xmid"));
                if (xmid == null) {
                    continue;
                }
                itemSequence++;
                Integer ordered = toInt(item.get("itemOrder"));
                int itemOrder = ordered == null || ordered <= 0 ? itemSequence : ordered;
                if (comboMetaMap.size() == 1) {
                    soleComboMaxItemOrder = Math.max(soleComboMaxItemOrder, itemOrder);
                }
                itemMetaMap.putIfAbsent(xmid, new ResultComboMeta(
                    category,
                    comboName,
                    comboOrder,
                    itemOrder,
                    categoryOrderMap.get(category),
                    comboSequence
                ));
            }
        }

        boolean hasSoleCombo = comboMetaMap.size() == 1;
        int originalIndex = 0;
        for (Map<String, Object> row : results) {
            ResultComboMeta meta = null;
            Integer xmid = toInt(row.get("xmid"));
            Integer zhid = toInt(row.get("zhid"));
            if (xmid != null) {
                meta = itemMetaMap.get(xmid);
            }
            if (meta == null && zhid != null) {
                meta = comboMetaMap.get(zhid);
            }
            if (meta == null && hasSoleCombo && soleComboMeta != null) {
                soleComboMaxItemOrder++;
                meta = new ResultComboMeta(
                    soleComboMeta.category,
                    soleComboMeta.comboName,
                    soleComboMeta.comboOrder,
                    soleComboMaxItemOrder,
                    soleComboMeta.categoryOrder,
                    soleComboMeta.comboSequence
                );
            }
            if (meta == null) {
                meta = new ResultComboMeta("未分类", "其他项目", 999999, 999999, 999999, 999999);
            }

            row.put("category", meta.category);
            row.put("comboName", meta.comboName);
            row.put("comboOrder", meta.comboOrder);
            row.put("itemOrder", meta.itemOrder);
            row.put("categoryOrder", meta.categoryOrder);
            row.put("comboSequence", meta.comboSequence);
            row.put("originalOrder", originalIndex++);
        }

        results.sort(Comparator
            .comparingInt((Map<String, Object> row) -> toIntOrMax(row.get("categoryOrder")))
            .thenComparingInt(row -> toIntOrMax(row.get("comboOrder")))
            .thenComparingInt(row -> toIntOrMax(row.get("comboSequence")))
            .thenComparingInt(row -> toIntOrMax(row.get("itemOrder")))
            .thenComparingInt(row -> toIntOrMax(row.get("originalOrder"))));
    }

    private static int toIntOrMax(Object value) {
        if (value == null) {
            return Integer.MAX_VALUE;
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return Integer.MAX_VALUE;
        }
    }

    private static String textValue(Object value, String fallback) {
        if (value == null) {
            return fallback;
        }
        String text = String.valueOf(value).trim();
        return text.isEmpty() ? fallback : text;
    }

    private static final class ResultComboMeta {
        private final String category;
        private final String comboName;
        private final int comboOrder;
        private final int itemOrder;
        private final int categoryOrder;
        private final int comboSequence;

        private ResultComboMeta(
                String category,
                String comboName,
                int comboOrder,
                int itemOrder,
                int categoryOrder,
                int comboSequence) {
            this.category = category;
            this.comboName = comboName;
            this.comboOrder = comboOrder;
            this.itemOrder = itemOrder;
            this.categoryOrder = categoryOrder;
            this.comboSequence = comboSequence;
        }
    }

    private List<Map<String, Object>> buildPatientItems(Integer brxxId) {
        Map<Integer, Map<String, Object>> itemMap = new LinkedHashMap<>();
        for (Map<String, Object> combo : bgxtHisXmMapper.selectByBrxxId(brxxId)) {
            Integer zhid = toInt(combo.get("zhid"));
            if (zhid == null) {
                continue;
            }
            boolean hasInsertableItem = false;
            for (Map<String, Object> item : bgxtXmzhMxMapper.getComboItems(zhid)) {
                Integer xmid = toInt(item.get("xmid"));
                if (xmid == null) {
                    continue;
                }
                hasInsertableItem = true;
                if (!itemMap.containsKey(xmid)) {
                    itemMap.put(xmid, buildItemRow(item));
                }
            }
            if (!hasInsertableItem) {
                Map<String, Object> row = new HashMap<>();
                row.put("xmid", -zhid);
                row.put("zhid", zhid);
                row.put("xmzwmc", combo.get("zhxmmc") == null ? "" : String.valueOf(combo.get("zhxmmc")));
                row.put("xmdm", combo.get("zhxmdm") == null ? "" : String.valueOf(combo.get("zhxmdm")));
                row.put("pym", combo.get("pym") == null ? "" : String.valueOf(combo.get("pym")));
                row.put("xmdw", "");
                itemMap.put(-zhid, row);
            }
        }
        for (Map<String, Object> item : jyjgMapper.selectResultsByBrxxId(brxxId)) {
            Integer xmid = toInt(item.get("xmid"));
            if (xmid != null && !itemMap.containsKey(xmid)) {
                itemMap.put(xmid, buildItemRow(item));
            }
        }
        return new ArrayList<>(itemMap.values());
    }

    private void ensurePatientResultsFromCombos(Integer brxxId) {
        Set<Integer> existing = new LinkedHashSet<>();
        Set<Integer> existingComboIds = new LinkedHashSet<>();

        attachApplicationCombos(brxxId);

        for (Map<String, Object> item : jyjgMapper.selectResultsByBrxxId(brxxId)) {
            Integer xmid = toInt(item.get("xmid"));
            if (xmid != null) {
                existing.add(xmid);
            }
            Integer zhid = toInt(item.get("zhid"));
            if (zhid != null) {
                existingComboIds.add(zhid);
            }
        }
        for (Map<String, Object> combo : bgxtHisXmMapper.selectByBrxxId(brxxId)) {
            Integer zhid = toInt(combo.get("zhid"));
            if (zhid == null) {
                continue;
            }
            boolean hasInsertableItem = false;
            for (Map<String, Object> item : bgxtXmzhMxMapper.getComboItems(zhid)) {
                Integer xmid = toInt(item.get("xmid"));
                if (xmid == null) {
                    continue;
                }
                hasInsertableItem = true;
                if (existing.add(xmid)) {
                    jyjgMapper.insertResultSimple(brxxId, xmid, "");
                }
            }
            if (!hasInsertableItem && existingComboIds.add(zhid)) {
                jyjgMapper.insertComboResultSimple(brxxId, zhid);
            }
        }
    }

    private void attachApplicationCombos(Integer brxxId) {
        if (brxxId == null) {
            return;
        }
        try {
            bgxtHisXmMapper.insertFromApplicationItems(brxxId);
        } catch (Exception e) {
            log.warn("从患者申请项目补全检验组合失败: brxxId={}, error={}", brxxId, e.getMessage());
        }
        try {
            bgxtHisXmMapper.insertFromInpatientApplicationItems(brxxId);
        } catch (Exception e) {
            log.warn("从住院申请项目补全检验组合失败: brxxId={}, error={}", brxxId, e.getMessage());
        }
        try {
            bgxtHisXmMapper.insertFromComboFallback(brxxId);
        } catch (Exception e) {
            log.warn("按样本组合名称补全检验组合失败: brxxId={}, error={}", brxxId, e.getMessage());
        }
    }

    private boolean isItemInPatientCombos(Integer brxxId, Integer xmid) {
        for (Map<String, Object> combo : bgxtHisXmMapper.selectByBrxxId(brxxId)) {
            Integer zhid = toInt(combo.get("zhid"));
            if (zhid == null) {
                continue;
            }
            for (Map<String, Object> item : bgxtXmzhMxMapper.getComboItems(zhid)) {
                if (xmid.equals(toInt(item.get("xmid")))) {
                    return true;
                }
            }
        }
        return false;
    }

    private Map<String, Object> buildComboRow(Integer zhid, Object zhmc, Object pym, Object hisXmdm) {
        Map<String, Object> row = new HashMap<>();
        row.put("zhid", zhid);
        row.put("zhmc", zhmc == null ? "" : String.valueOf(zhmc));
        row.put("pym", pym == null ? "" : String.valueOf(pym));
        row.put("his_xmdm", hisXmdm == null ? "" : String.valueOf(hisXmdm));
        return row;
    }

    private Map<String, Object> buildItemRow(Map<String, Object> item) {
        Map<String, Object> row = new HashMap<>();
        row.put("xmid", toInt(item.get("xmid")));
        row.put("xmzwmc", item.get("xmzwmc") == null ? "" : String.valueOf(item.get("xmzwmc")));
        row.put("xmdm", item.get("xmdm") == null ? "" : String.valueOf(item.get("xmdm")));
        row.put("pym", item.get("pym") == null ? "" : String.valueOf(item.get("pym")));
        row.put("xmdw", item.get("xmdw") == null ? "" : String.valueOf(item.get("xmdw")));
        return row;
    }

    public List<Map<String, Object>> searchSamples(String sampleNo, String name, String barcode, String patientId, String date) {
        return brxxMapper.searchSamples(sampleNo, name, barcode, patientId, date);
    }

    private String resolveChartImage(Integer brxxId, Object sampleNo, Object barcode, Integer sbDjid) {
        return resolveChartImage(brxxId, sampleNo, barcode, sbDjid, null);
    }

    private String resolveChartImage(Integer brxxId, Object sampleNo, Object barcode, Integer sbDjid,
                                     String channelCode) {
        try {
            List<Map<String, Object>> rows;
            if (brxxId != null) {
                if (channelCode == null || channelCode.trim().isEmpty()) {
                    rows = jdbcTemplate.queryForList(
                        "SELECT content_type, format, image_data FROM sys_cj_image WHERE brxx_id = ? ORDER BY id DESC LIMIT 1",
                        brxxId);
                } else {
                    rows = jdbcTemplate.queryForList(
                        "SELECT content_type, format, image_data FROM sys_cj_image WHERE brxx_id = ? AND channel_code = ? ORDER BY id DESC LIMIT 1",
                        brxxId, channelCode);
                }
                if (!rows.isEmpty()) {
                    return toImageDataUri(rows.get(0));
                }
            }

            String sample = sampleNo == null ? "" : String.valueOf(sampleNo).trim();
            String barcodeValue = barcode == null ? "" : String.valueOf(barcode).trim();
            if (!sample.isEmpty() || !barcodeValue.isEmpty()) {
                StringBuilder sql = new StringBuilder(
                    "SELECT content_type, format, image_data FROM sys_cj_image WHERE ");
                List<Object> params = new ArrayList<>();
                if (!sample.isEmpty() && !barcodeValue.isEmpty()) {
                    sql.append("(sample_no = ? OR sample_no = ?) ");
                    params.add(sample);
                    params.add(barcodeValue);
                } else {
                    sql.append("sample_no = ? ");
                    params.add(sample.isEmpty() ? barcodeValue : sample);
                }
                if (sbDjid != null) {
                    sql.append("AND (sb_djid = ? OR sb_djid IS NULL) ");
                    params.add(sbDjid);
                }
                if (channelCode != null && !channelCode.trim().isEmpty()) {
                    sql.append("AND channel_code = ? ");
                    params.add(channelCode);
                }
                sql.append("ORDER BY id DESC LIMIT 1");
                rows = jdbcTemplate.queryForList(sql.toString(), params.toArray());
                if (!rows.isEmpty()) {
                    return toImageDataUri(rows.get(0));
                }
            }
        } catch (Exception e) {
            log.warn("获取报告检验图形失败: brxxId={}", brxxId, e);
        }
        return "";
    }

    private String toImageDataUri(Map<String, Object> row) {
        Object raw = row.get("image_data");
        if (raw == null || String.valueOf(raw).trim().isEmpty()) {
            return "";
        }
        String data = String.valueOf(raw).trim();
        if (data.startsWith("data:image/")) {
            return data;
        }
        String contentType = row.get("content_type") == null ? "" : String.valueOf(row.get("content_type")).trim();
        if (contentType.isEmpty()) {
            String format = row.get("format") == null ? "png" : String.valueOf(row.get("format")).trim().toLowerCase();
            contentType = "image/" + ("jpg".equals(format) || "jpeg".equals(format) ? "jpeg" : format);
        }
        return "data:" + contentType + ";base64," + data;
    }

    /**
     * 按操作员代码或姓名取电子签名，返回可直接写入 img src 的 data URI。
     */
    private String resolveOperatorDisplayName(Object operator) {
        String value = operator == null ? "" : String.valueOf(operator).trim();
        if (value.isEmpty()) {
            return "";
        }
        try {
            List<String> names = jdbcTemplate.queryForList(
                "SELECT czyxm FROM sys_czydm WHERE czydm = ? OR czyxm = ? LIMIT 1",
                String.class,
                value,
                value
            );
            if (!names.isEmpty() && names.get(0) != null && !names.get(0).trim().isEmpty()) {
                return names.get(0).trim();
            }
        } catch (Exception ignored) {
        }
        return value;
    }

    private String patientTypeName(Object patientType) {
        Integer code = toInt(patientType);
        if (code == null) {
            return "";
        }
        switch (code) {
            case 1: return "门诊";
            case 2: return "住院";
            case 3: return "体检";
            case 4: return "其他";
            case 5: return "科研";
            default: return "";
        }
    }

    private String resolveOperatorSignature(Object operator) {
        String code = operator == null ? "" : String.valueOf(operator).trim();
        if (code.isEmpty()) {
            return "";
        }
        try {
            List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT dzqm FROM sys_czydm WHERE czydm = ? OR czyxm = ? LIMIT 1", code, code);
            if (rows.isEmpty()) {
                return "";
            }
            Object raw = rows.get(0).get("dzqm");
            if (!(raw instanceof byte[])) {
                return "";
            }
            byte[] bytes = (byte[]) raw;
            if (bytes.length == 0) {
                return "";
            }
            return "data:" + detectSignatureMimeType(bytes) + ";base64,"
                + Base64.getEncoder().encodeToString(bytes);
        } catch (Exception e) {
            log.warn("获取电子签名失败: operator={}", code, e);
            return "";
        }
    }

    private String detectSignatureMimeType(byte[] data) {
        if (data == null || data.length < 4) {
            return "image/png";
        }
        if (data[0] == (byte) 0x89 && data[1] == (byte) 0x50 && data[2] == (byte) 0x4E && data[3] == (byte) 0x47) {
            return "image/png";
        }
        if (data[0] == (byte) 0xFF && data[1] == (byte) 0xD8 && data[2] == (byte) 0xFF) {
            return "image/jpeg";
        }
        if (data[0] == 0x47 && data[1] == 0x49 && data[2] == 0x46) {
            return "image/gif";
        }
        if (data.length >= 12 && data[8] == 0x57 && data[9] == 0x45 && data[10] == 0x42 && data[11] == 0x50) {
            return "image/webp";
        }
        return "image/png";
    }

    public Map<String, Object> getReportData(Integer brxxId) {
        return getReportData(brxxId, null);
    }

    public Map<String, Object> getReportData(Integer brxxId, Integer sbDjid) {
        Map<String, Object> data = new HashMap<>();
        String firstReviewerCode = "";
        String finalReviewerCode = "";
        Map<String, Object> brxx = brxxMapper.selectReportInfoById(brxxId);
        Integer primarySbDjid = brxx == null ? null : firstInteger(brxx, "sb_djid", "sbDjid");
        Integer effectiveSbDjid = sbDjid != null ? sbDjid : primarySbDjid;
        if (effectiveSbDjid == null) {
            List<Map<String, Object>> instrumentRows = getReportInstruments(brxxId);
            if (!instrumentRows.isEmpty()) {
                effectiveSbDjid = firstInteger(instrumentRows.get(0), "sbDjid", "sb_djid");
            }
        }
        if (brxx != null) {
            data.putAll(brxx);
            data.put("sb_djid", effectiveSbDjid);
            data.put("instrumentId", effectiveSbDjid);
            data.put("patientType", patientTypeName(brxx.get("brlb")));
            data.put("requestDoctor", resolveOperatorDisplayName(brxx.get("sjys")));
            Map<String, Object> reviewInfo = resolveReportReviewInfo(brxxId, effectiveSbDjid);
            firstReviewerCode = textValue(reviewInfo.get("first_reviewer"));
            finalReviewerCode = textValue(reviewInfo.get("final_reviewer"));
            if (firstReviewerCode.isEmpty()) {
                firstReviewerCode = textValue(brxx.get("jyys"));
            }
            if (finalReviewerCode.isEmpty()) {
                finalReviewerCode = textValue(brxx.get("shys"));
            }
            String firstReviewerName = textValue(reviewInfo.get("first_reviewer_name"));
            if (firstReviewerName.isEmpty()) {
                firstReviewerName = resolveOperatorDisplayName(firstReviewerCode);
            }
            String finalReviewerName = textValue(reviewInfo.get("final_reviewer_name"));
            if (finalReviewerName.isEmpty()) {
                finalReviewerName = resolveOperatorDisplayName(finalReviewerCode);
            }
            data.put("firstReviewer", firstReviewerName);
            data.put("firstReviewerName", firstReviewerName);
            data.put("finalReviewer", finalReviewerName);
            data.put("finalReviewerName", finalReviewerName);
            data.put("inspector", firstReviewerName);
            data.put("reviewer", finalReviewerName);
            data.put("firstReviewTime", reviewInfo.get("first_review_time"));
            data.put("finalReviewTime", reviewInfo.get("final_review_time"));
            if (textValue(data.get("shrq")).isEmpty() && reviewInfo.get("final_review_time") != null) {
                data.put("shrq", reviewInfo.get("final_review_time"));
            }
            if (effectiveSbDjid != null) {
                com.lis.entity.Instrument instrument = instrumentMapper.selectById(effectiveSbDjid);
                if (instrument != null) {
                    data.put("instrumentName", instrument.getSbmc());
                    if (data.get("bgbt") == null || String.valueOf(data.get("bgbt")).isEmpty()) {
                        data.put("bgbt", instrument.getBgbt());
                    }
                    if (data.get("bgyj") == null || String.valueOf(data.get("bgyj")).isEmpty()) {
                        data.put("bgyj", instrument.getBgyj());
                    }
                    if (instrument.getBblb() != null && !instrument.getBblb().isEmpty()) {
                        data.put("bblb", instrument.getBblb());
                    }
                }
            }
            try {
                List<Map<String, Object>> hisItems = bgxtHisXmMapper.selectByBrxxId(brxxId);
                if (hisItems != null && !hisItems.isEmpty()) {
                    for (Map<String, Object> item : hisItems) {
                        Object zhidObj = item.get("zhid");
                        if (zhidObj != null) {
                            Integer zhid = ((Number) zhidObj).intValue();
                            com.lis.entity.BgxtXmzhZb combo = bgxtXmzhZbMapper.selectById(zhid);
                            if (combo != null && combo.getReportType() != null && combo.getReportType() != 0) {
                                data.put("reportType", combo.getReportType());
                                break;
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.warn("获取组合项目ReportType失败: {}", e.getMessage());
            }
        }
        List<Map<String, Object>> reportResults = jyjgMapper.selectReportResultsByBrxxId(brxxId);
        Map<Integer, Integer> routeInstrumentByItem = resolveRouteInstrumentByItem(brxxId, primarySbDjid);
        if (effectiveSbDjid != null) {
            Integer selectedSbDjid = effectiveSbDjid;
            reportResults.removeIf(item -> !selectedSbDjid.equals(
                resolveReportResultInstrument(item, routeInstrumentByItem, primarySbDjid)));
        }
        applyResolvedReferenceRanges(brxxId, reportResults, routeInstrumentByItem, primarySbDjid);
        applyComboResultOrdering(brxxId, effectiveSbDjid, reportResults);
        data.put("results", reportResults);
        data.remove("reportType");
        applyReportTypeFromResults(data, reportResults);
        data.put("chartImage", resolveChartImage(
            brxxId,
            data.get("syh"),
            data.get("brxx_tmh"),
            effectiveSbDjid
        ));
        data.put("chartWbc", resolveChartImage(
            brxxId,
            data.get("syh"),
            data.get("brxx_tmh"),
            effectiveSbDjid,
            "12003"
        ));
        data.put("chartRbc", resolveChartImage(
            brxxId,
            data.get("syh"),
            data.get("brxx_tmh"),
            effectiveSbDjid,
            "12053"
        ));
        data.put("chartPlt", resolveChartImage(
            brxxId,
            data.get("syh"),
            data.get("brxx_tmh"),
            effectiveSbDjid,
            "12103"
        ));
        // 电子签优先取当前仪器对应的审核记录，兼容旧版样本级审核字段。
        data.put("firstAuditSignature", resolveOperatorSignature(firstReviewerCode));
        data.put("finalAuditSignature", resolveOperatorSignature(finalReviewerCode));
        return data;
    }

    private Map<String, Object> resolveReportReviewInfo(Integer brxxId, Integer sbDjid) {
        if (brxxId == null || sbDjid == null) {
            return Collections.emptyMap();
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
                "SELECT first_reviewer, first_reviewer_name, first_review_time, " +
                        "final_reviewer, final_reviewer_name, final_review_time " +
                        "FROM bgxt_sample_instrument_route " +
                        "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED' " +
                        "ORDER BY COALESCE(final_review_time, first_review_time) DESC, id DESC LIMIT 1",
                brxxId, sbDjid
        );
        return rows.isEmpty() ? Collections.emptyMap() : rows.get(0);
    }

    public List<Map<String, Object>> getReportInstruments(Integer brxxId) {
        List<Map<String, Object>> result = new ArrayList<>();
        if (brxxId == null) {
            return result;
        }
        Map<String, Object> brxx = brxxMapper.selectReportInfoById(brxxId);
        if (brxx == null) {
            return result;
        }
        Integer primarySbDjid = firstInteger(brxx, "sb_djid", "sbDjid");
        Map<Integer, Integer> routeInstrumentByItem = resolveRouteInstrumentByItem(brxxId, primarySbDjid);
        List<Map<String, Object>> reportResults = jyjgMapper.selectReportResultsByBrxxId(brxxId);
        Map<Integer, Integer> resultCounts = new LinkedHashMap<>();
        for (Map<String, Object> item : reportResults) {
            Integer instrumentId = resolveReportResultInstrument(item, routeInstrumentByItem, primarySbDjid);
            if (instrumentId != null) {
                resultCounts.merge(instrumentId, 1, Integer::sum);
            }
        }
        if (resultCounts.isEmpty() && primarySbDjid != null) {
            resultCounts.put(primarySbDjid, 0);
        }
        for (Map.Entry<Integer, Integer> entry : resultCounts.entrySet()) {
            Map<String, Object> instrumentRow = new LinkedHashMap<>();
            Integer instrumentId = entry.getKey();
            com.lis.entity.Instrument instrument = instrumentMapper.selectById(instrumentId);
            instrumentRow.put("sbDjid", instrumentId);
            instrumentRow.put("instrumentName", instrument == null ? "" : instrument.getSbmc());
            instrumentRow.put("resultCount", entry.getValue());
            instrumentRow.put("primary", instrumentId.equals(primarySbDjid));
            result.add(instrumentRow);
        }
        return result;
    }

    private Map<Integer, Integer> resolveRouteInstrumentByItem(Integer brxxId, Integer preferredSbDjid) {
        Map<Integer, Integer> routeInstrumentByItem = new HashMap<>();
        List<Map<String, Object>> routeRows = jdbcTemplate.queryForList(
            "SELECT project_type, project_id, sb_djid FROM bgxt_sample_instrument_route " +
                "WHERE brxx_id = ? AND route_status = 'LOADED'",
            brxxId
        );
        Set<Integer> comboIds = new LinkedHashSet<>();
        for (Map<String, Object> route : routeRows) {
            if ("COMBO".equals(textValue(route.get("project_type")))) {
                Integer comboId = toInt(route.get("project_id"));
                if (comboId != null) {
                    comboIds.add(comboId);
                }
            }
        }
        Map<Integer, List<Integer>> comboItemIds = new HashMap<>();
        if (!comboIds.isEmpty()) {
            String placeholders = String.join(",", Collections.nCopies(comboIds.size(), "?"));
            List<Map<String, Object>> comboItems = jdbcTemplate.queryForList(
                "SELECT zhid, xmid FROM bgxt_xmzh_mx WHERE zhid IN (" + placeholders + ")",
                comboIds.toArray()
            );
            for (Map<String, Object> comboItem : comboItems) {
                Integer comboId = toInt(comboItem.get("zhid"));
                Integer itemId = toInt(comboItem.get("xmid"));
                if (comboId != null && itemId != null) {
                    comboItemIds.computeIfAbsent(comboId, key -> new ArrayList<>()).add(itemId);
                }
            }
        }
        for (Map<String, Object> route : routeRows) {
            String projectType = textValue(route.get("project_type"));
            Integer projectId = toInt(route.get("project_id"));
            Integer routeInstrument = toInt(route.get("sb_djid"));
            if (projectId == null || routeInstrument == null) {
                continue;
            }
            if ("ITEM".equals(projectType)) {
                putPreferredItemInstrument(routeInstrumentByItem, projectId, routeInstrument, preferredSbDjid);
            } else if ("COMBO".equals(projectType)) {
                for (Integer itemId : comboItemIds.getOrDefault(projectId, Collections.emptyList())) {
                    putPreferredItemInstrument(routeInstrumentByItem, itemId, routeInstrument, preferredSbDjid);
                }
            }
        }

        List<Map<String, Object>> configuredRows = jdbcTemplate.queryForList(
            "SELECT jf.xmid, d.sb_djid, COALESCE(d.zybz, 0) AS zybz, d.dyxh " +
                "FROM bgxt_jyjg j " +
                "JOIN (SELECT xmdm, MAX(xmid) AS xmid FROM sys_jyxm_full GROUP BY xmdm) jf ON jf.xmdm = j.xmdm " +
                "JOIN sys_cjdzb d ON d.xmid = jf.xmid " +
                "LEFT JOIN sys_sbdjb s ON s.sb_djid = d.sb_djid " +
                "WHERE j.brxx_id = ? AND COALESCE(j.zfbz, 0) = 0 AND COALESCE(s.tybz, 0) = 0 " +
                "ORDER BY jf.xmid, COALESCE(d.zybz, 0) DESC, d.dyxh, d.sb_djid",
            brxxId
        );
        Map<Integer, List<Map<String, Object>>> configuredByItem = new LinkedHashMap<>();
        for (Map<String, Object> row : configuredRows) {
            Integer itemId = toInt(row.get("xmid"));
            if (itemId != null) {
                configuredByItem.computeIfAbsent(itemId, key -> new ArrayList<>()).add(row);
            }
        }
        for (Map.Entry<Integer, List<Map<String, Object>>> entry : configuredByItem.entrySet()) {
            Integer itemId = entry.getKey();
            if (routeInstrumentByItem.containsKey(itemId)) {
                continue;
            }
            List<Map<String, Object>> candidates = entry.getValue();
            Map<String, Object> selected = candidates.size() == 1 ? candidates.get(0) : null;
            if (selected == null) {
                List<Map<String, Object>> primaries = new ArrayList<>();
                for (Map<String, Object> candidate : candidates) {
                    if (toBoolean(candidate.get("zybz"))) {
                        primaries.add(candidate);
                    }
                }
                if (primaries.size() == 1) {
                    selected = primaries.get(0);
                }
            }
            Integer configuredInstrument = selected == null ? null : toInt(selected.get("sb_djid"));
            if (configuredInstrument != null) {
                routeInstrumentByItem.put(itemId, configuredInstrument);
            }
        }
        return routeInstrumentByItem;
    }

    private Integer resolveReportResultInstrument(Map<String, Object> item,
                                                  Map<Integer, Integer> routeInstrumentByItem,
                                                  Integer fallbackSbDjid) {
        Integer directInstrument = firstInteger(item, "sb_djid", "sbDjid");
        if (directInstrument != null) {
            return directInstrument;
        }
        Integer itemId = firstInteger(item, "xmid");
        if (itemId != null && routeInstrumentByItem.containsKey(itemId)) {
            return routeInstrumentByItem.get(itemId);
        }
        return fallbackSbDjid;
    }

    private void applyResolvedReferenceRanges(Integer brxxId, List<Map<String, Object>> results,
                                              Map<Integer, Integer> routeInstrumentByItem,
                                              Integer primarySbDjid) {
        for (Map<String, Object> item : results) {
            Integer xmid = firstInteger(item, "xmid");
            if (xmid == null) {
                xmid = findXmidByCode(textValue(item.get("xmdm")));
            }
            Integer instrumentId = resolveReportResultInstrument(item, routeInstrumentByItem, primarySbDjid);
            Map<String, Object> range = xmid == null
                ? null
                : referenceRangeService.resolve(brxxId, xmid, instrumentId);

            item.put("ckz", range == null ? "" : textValue(range.get("ckz")));
            item.put("ckzgx", range == null ? null : range.get("ckzgx"));
            item.put("ckzdx", range == null ? null : range.get("ckzdx"));
            item.put("bjzgx", range == null ? null : range.get("bjzgx"));
            item.put("bjzdx", range == null ? null : range.get("bjzdx"));
            item.put("gdbj", referenceRangeService.computeHighLowFlag(
                textValue(item.get("jyjg")), range));
        }
    }

    private void applyReportTypeFromResults(Map<String, Object> data, List<Map<String, Object>> results) {
        Set<Integer> comboIds = new LinkedHashSet<>();
        for (Map<String, Object> item : results) {
            Integer comboId = firstInteger(item, "zhid");
            if (comboId != null) {
                comboIds.add(comboId);
            }
        }
        for (Integer comboId : comboIds) {
            com.lis.entity.BgxtXmzhZb combo = bgxtXmzhZbMapper.selectById(comboId);
            if (combo != null && combo.getReportType() != null && combo.getReportType() != 0) {
                data.put("reportType", combo.getReportType());
                return;
            }
        }
    }

    private Integer firstInteger(Map<String, Object> row, String... keys) {
        if (row == null) {
            return null;
        }
        for (String key : keys) {
            Integer value = toInt(row.get(key));
            if (value != null) {
                return value;
            }
        }
        return null;
    }

    @Transactional
    public Map<String, Object> batchAudit(List<Integer> brxxIds, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (Integer brxxId : brxxIds) {
            try {
                List<Map<String, Object>> warnings = auditVerificationService.verify(brxxId, czydm);
                if (auditVerificationService.hasErrors(warnings)) {
                    failCount++;
                    String errorMsg = warnings.stream()
                        .filter(w -> "error".equals(w.get("level")))
                        .map(w -> String.valueOf(w.get("message")))
                        .findFirst().orElse("验证失败");
                    errors.add("样本ID " + brxxId + ": " + errorMsg);
                    continue;
                }

                brxxMapper.auditById(brxxId, czydm);
                sampleProcessService.mark(brxxId, SampleProcessStatus.FINAL_REVIEWED, czydm,
                    null, java.time.LocalDateTime.now(), "批量审核");
                inpatientApplicationMapper.updateSampleStatusBySampleId(brxxId, 2);

                try {
                    String auditContent = "AUDIT:" + brxxId + ":" + czydm + ":" + System.currentTimeMillis();
                    caSignatureService.sign(czydm, auditContent);
                } catch (Exception ex) {
                    log.warn("批量审核CA签名失败: brxxId={}", brxxId, ex);
                }

                successCount++;
            } catch (Exception e) {
                failCount++;
                errors.add("样本ID " + brxxId + " 审核失败: " + e.getMessage());
            }
        }

        resp.put("success", failCount == 0);
        resp.put("message", "批量审核完成：成功 " + successCount + " 条，失败 " + failCount + " 条");
        resp.put("successCount", successCount);
        resp.put("failCount", failCount);
        resp.put("errors", errors);
        return resp;
    }

    @Transactional
    public Map<String, Object> batchPrint(List<Integer> brxxIds, String czydm, Boolean skipPrinted, Integer templateId) {
        return batchPrint(brxxIds, czydm, skipPrinted, templateId, null);
    }

    @Transactional
    public Map<String, Object> batchPrint(List<Integer> brxxIds, String czydm, Boolean skipPrinted,
                                          Integer templateId, Integer sbDjid) {
        Map<String, Object> resp = new HashMap<>();
        int successCount = 0;
        int failCount = 0;
        List<Map<String, Object>> results = new ArrayList<>();

        for (Integer brxxId : brxxIds) {
            try {
                Integer currentStatus = brxxMapper.selectStatusById(brxxId);
                if (currentStatus == null) {
                    failCount++;
                    Map<String, Object> error = new HashMap<>();
                    error.put("brxxId", brxxId);
                    error.put("success", false);
                    error.put("message", "样本不存在");
                    results.add(error);
                    continue;
                }

                if (currentStatus != 2 && currentStatus != 3 && currentStatus != 6) {
                    failCount++;
                    Map<String, Object> error = new HashMap<>();
                    error.put("brxxId", brxxId);
                    error.put("success", false);
                    error.put("message", "样本尚未复审，无法打印");
                    results.add(error);
                    continue;
                }

                if (currentStatus == 3 && Boolean.TRUE.equals(skipPrinted)) {
                    Map<String, Object> skipped = new HashMap<>();
                    skipped.put("brxxId", brxxId);
                    skipped.put("success", true);
                    skipped.put("message", "已打印样本已跳过");
                    skipped.put("skipped", true);
                    results.add(skipped);
                    continue;
                }

                Integer resultCount = jyjgMapper.countByBrxxId(brxxId);
                if (resultCount == null || resultCount == 0) {
                    failCount++;
                    Map<String, Object> error = new HashMap<>();
                    error.put("brxxId", brxxId);
                    error.put("success", false);
                    error.put("message", "样本没有检验结果");
                    results.add(error);
                    continue;
                }

                List<Map<String, Object>> reportUnits = getReportInstruments(brxxId);
                if (sbDjid != null) {
                    List<Map<String, Object>> selectedUnits = new ArrayList<>();
                    for (Map<String, Object> unit : reportUnits) {
                        Integer unitSbDjid = firstInteger(unit, "sbDjid", "sb_djid");
                        if (sbDjid.equals(unitSbDjid)) {
                            selectedUnits.add(unit);
                        }
                    }
                    reportUnits = selectedUnits;
                }
                if (reportUnits.isEmpty()) {
                    failCount++;
                    Map<String, Object> error = new HashMap<>();
                    error.put("brxxId", brxxId);
                    error.put("success", false);
                    error.put("message", "当前仪器没有可打印的报告结果");
                    results.add(error);
                    continue;
                }

                Integer currentPrintCount = brxxMapper.selectPrintCountById(brxxId);
                int newPrintCount = (currentPrintCount == null ? 0 : currentPrintCount) + 1;
                brxxMapper.updatePrintById(brxxId, newPrintCount);

                try {
                    jgdybMapper.insertPrintLog(brxxId, czydm, null, null);
                } catch (Exception e) {
                    log.warn("批量打印日志记录失败: brxxId={}", brxxId, e);
                }
                sampleProcessService.mark(brxxId, SampleProcessStatus.REPORT_PRINTED, czydm,
                    null, java.time.LocalDateTime.now(), "批量打印报告");

                try {
                    hisNotificationService.notifySampleStatus(brxxId, 3);
                } catch (Exception e) {
                    log.warn("批量打印HIS通知失败: brxxId={}", brxxId, e);
                }

                Map<String, Object> primaryUnit = reportUnits.stream()
                    .filter(unit -> Boolean.TRUE.equals(unit.get("primary")))
                    .findFirst()
                    .orElse(reportUnits.isEmpty() ? Collections.emptyMap() : reportUnits.get(0));
                successCount++;
                Map<String, Object> result = new HashMap<>();
                result.put("brxxId", brxxId);
                result.put("success", true);
                result.put("printCount", newPrintCount);
                result.put("sbDjid", primaryUnit.get("sbDjid"));
                result.put("instrumentName", primaryUnit.get("instrumentName"));
                result.put("reportCount", reportUnits.size());
                result.put("message", currentStatus == 3 ? "重新打印成功（第" + newPrintCount + "次）" : "打印成功（第" + newPrintCount + "次）");

                try {
                    Map<String, Object> reportData = getReportData(brxxId);
                    String reportHtml = templateRenderService.renderReport(templateId, reportData);
                    result.put("reportHtml", reportHtml);
                } catch (Exception e) {
                    log.warn("生成报告HTML失败: brxxId={}", brxxId, e);
                    result.put("reportHtml", null);
                }

                results.add(result);
                for (Map<String, Object> unit : reportUnits) {
                    Integer unitSbDjid = firstInteger(unit, "sbDjid", "sb_djid");
                    if (unitSbDjid == null || unitSbDjid.equals(firstInteger(primaryUnit, "sbDjid", "sb_djid"))) {
                        continue;
                    }
                    Map<String, Object> unitResult = new HashMap<>(result);
                    unitResult.put("sbDjid", unitSbDjid);
                    unitResult.put("instrumentName", unit.get("instrumentName"));
                    try {
                        Map<String, Object> unitData = getReportData(brxxId, unitSbDjid);
                        unitResult.put("reportHtml", templateRenderService.renderReport(templateId, unitData));
                        results.add(unitResult);
                        successCount++;
                    } catch (Exception e) {
                        failCount++;
                        unitResult.put("success", false);
                        unitResult.put("message", e.getMessage());
                        results.add(unitResult);
                    }
                }
            } catch (Exception e) {
                failCount++;
                Map<String, Object> error = new HashMap<>();
                error.put("brxxId", brxxId);
                error.put("success", false);
                error.put("message", e.getMessage());
                results.add(error);
            }
        }

        resp.put("success", failCount == 0);
        resp.put("message", "批量打印完成：成功 " + successCount + " 条，失败 " + failCount + " 条");
        resp.put("successCount", successCount);
        resp.put("failCount", failCount);
        resp.put("results", results);
        return resp;
    }

    @Transactional
    public Map<String, Object> batchInvalidate(List<Integer> brxxIds, String reason) {
        Map<String, Object> resp = new HashMap<>();
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (Integer brxxId : brxxIds) {
            try {
                Integer currentStatus = brxxMapper.selectStatusById(brxxId);
                if (currentStatus != null && currentStatus == 3) {
                    failCount++;
                    errors.add("样本ID " + brxxId + " 已打印，无法作废");
                    continue;
                }

                brxxMapper.invalidateById(brxxId, reason != null ? reason : "");
                successCount++;
            } catch (Exception e) {
                failCount++;
                errors.add("样本ID " + brxxId + " 作废失败: " + e.getMessage());
            }
        }

        resp.put("success", failCount == 0);
        resp.put("message", "批量作废完成：成功 " + successCount + " 条，失败 " + failCount + " 条");
        resp.put("successCount", successCount);
        resp.put("failCount", failCount);
        resp.put("errors", errors);
        return resp;
    }

    @Transactional
    public Map<String, Object> batchUnaudit(List<Integer> brxxIds, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();

        for (Integer brxxId : brxxIds) {
            try {
                Integer currentStatus = brxxMapper.selectStatusById(brxxId);
                if (currentStatus == null) {
                    failCount++;
                    errors.add("样本ID " + brxxId + " 不存在");
                    continue;
                }
                boolean canCancelAudit = currentStatus == 2 || currentStatus == 3
                    || currentStatus == 5 || currentStatus == 6;
                if (!canCancelAudit) {
                    failCount++;
                    errors.add("样本ID " + brxxId + " 当前状态不允许取消审核(状态:" + currentStatus + ")");
                    continue;
                }

                brxxMapper.unauditById(brxxId);
                sampleProcessService.mark(brxxId, SampleProcessStatus.AUDIT_CANCELLED, czydm,
                    null, java.time.LocalDateTime.now(), "取消审核");
                inpatientApplicationMapper.updateSampleStatusBySampleId(brxxId, 1);
                try {
                    hisNotificationService.notifySampleStatus(brxxId, 2);
                } catch (Exception e) {
                    log.warn("撤销审核回写 HIS 状态失败: brxxId={}, error={}", brxxId, e.getMessage());
                }
                // audit log handled by @OperationLog on controller
                successCount++;
            } catch (Exception e) {
                failCount++;
                errors.add("样本ID " + brxxId + " 取消审核失败: " + e.getMessage());
            }
        }

        resp.put("success", failCount == 0);
        resp.put("message", "批量取消审核完成：成功 " + successCount + " 条，失败 " + failCount + " 条");
        resp.put("successCount", successCount);
        resp.put("failCount", failCount);
        resp.put("errors", errors);
        return resp;
    }

    @Transactional
    public Map<String, Object> batchUnauditInstrument(List<Integer> brxxIds, Integer sbDjid, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        int successCount = 0;
        int failCount = 0;
        List<String> errors = new ArrayList<>();
        for (Integer brxxId : brxxIds) {
            try {
                List<Map<String, Object>> routes = jdbcTemplate.queryForList(
                        "SELECT COUNT(*) AS route_count, COALESCE(MAX(review_status), 1) AS review_status " +
                                "FROM bgxt_sample_instrument_route " +
                                "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED'",
                        brxxId, sbDjid
                );
                if (routes.isEmpty() || toInt(routes.get(0).get("route_count")) == null
                        || toInt(routes.get(0).get("route_count")) == 0) {
                    failCount++;
                    errors.add("\u6837\u672cID " + brxxId + " \u5f53\u524d\u4eea\u5668\u65e0\u4e0a\u673a\u8bb0\u5f55");
                    continue;
                }
                Integer currentStatus = toInt(routes.get(0).get("review_status"));
                if (currentStatus == null || (currentStatus != 5 && currentStatus != 6)) {
                    failCount++;
                    errors.add("\u6837\u672cID " + brxxId + " \u5f53\u524d\u4eea\u5668\u672a\u521d\u5ba1\u6216\u672a\u590d\u5ba1\uff0c\u65e0\u9700\u53d6\u6d88\u5ba1\u6838");
                    continue;
                }

                jdbcTemplate.update(
                        "UPDATE bgxt_sample_instrument_route SET review_status = 4, " +
                                "first_reviewer = NULL, first_reviewer_name = NULL, first_review_time = NULL, " +
                                "final_reviewer = NULL, final_reviewer_name = NULL, final_review_time = NULL " +
                                "WHERE brxx_id = ? AND sb_djid = ? AND route_status = 'LOADED'",
                        brxxId, sbDjid
                );
                refreshInstrumentOverallReviewStatus(brxxId);
                sampleProcessService.mark(brxxId, SampleProcessStatus.AUDIT_CANCELLED, czydm,
                        null, java.time.LocalDateTime.now(), "\u53d6\u6d88\u4eea\u5668\u5ba1\u6838");
                inpatientApplicationMapper.updateSampleStatusBySampleId(brxxId, 1);
                try {
                    hisNotificationService.notifySampleStatus(brxxId, 2);
                } catch (Exception e) {
                    log.warn("HIS status rollback failed: brxxId={}, error={}", brxxId, e.getMessage());
                }
                successCount++;
            } catch (Exception e) {
                failCount++;
                errors.add("\u6837\u672cID " + brxxId + " \u53d6\u6d88\u5ba1\u6838\u5931\u8d25: " + e.getMessage());
            }
        }
        resp.put("success", failCount == 0);
        resp.put("message", "\u53d6\u6d88\u5ba1\u6838\u5b8c\u6210\uff1a\u6210\u529f " + successCount + " \u6761\uff0c\u5931\u8d25 " + failCount + " \u6761");
        resp.put("successCount", successCount);
        resp.put("failCount", failCount);
        resp.put("errors", errors);
        return resp;
    }

    private int refreshInstrumentOverallReviewStatus(Integer brxxId) {
        Integer currentStatus = brxxMapper.selectStatusById(brxxId);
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
        int total = toInt(rows.get(0).get("total_count")) == null ? 0 : toInt(rows.get(0).get("total_count"));
        int first = toInt(rows.get(0).get("first_count")) == null ? 0 : toInt(rows.get(0).get("first_count"));
        int fin = toInt(rows.get(0).get("final_count")) == null ? 0 : toInt(rows.get(0).get("final_count"));
        if (total == 0) {
            return currentStatus == null ? 4 : currentStatus;
        }
        int overallStatus = fin == total
                ? (Integer.valueOf(3).equals(currentStatus) ? 3 : 6)
                : (first == total ? 5 : 4);
        jdbcTemplate.update("UPDATE bgxt_brxx SET ybzt = ? WHERE brxx_id = ?", overallStatus, brxxId);
        return overallStatus;
    }

    @Transactional
    public Map<String, Object> cancelSample(Integer brxxId, String czydm, String reason) {
        Map<String, Object> result = new HashMap<>();
        try {
            brxxMapper.insertBrxxLog(brxxId, czydm);
            jyjgMapper.insertJyjgLog(brxxId);
            result.put("success", true);
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "日志保存失败：" + e.getMessage());
        }
        return result;
    }

    public List<Map<String, Object>> refreshSamples(Integer sbDjid, String date, Integer brlb) {
        return brxxMapper.selectRefreshList(sbDjid, date, brlb);
    }

    @Transactional
     public Map<String, Object> extractFromInstrument(Integer sbDjid, String beginDate, String czydm, Integer bz) {
         return extractFromInstrument(sbDjid, beginDate, czydm, bz, null);
     }

     public Map<String, Object> extractFromInstrument(Integer sbDjid, String beginDate, String czydm, Integer bz, String patientName) {
        Map<String, Object> result = new HashMap<>();
        try {
            if (sbDjid == null) {
                result.put("success", false);
                result.put("message", "仪器ID不能为空");
                return result;
            }

            List<Map<String, Object>> rawList = sysCjyszMxMapper.selectExtractData(sbDjid, beginDate, bz, patientName);
            int updated = 0;
            int skipped = 0;
            for (Map<String, Object> raw : rawList) {
                Integer xmid = toInt(raw.get("xmid"));
                Integer syh = toInt(raw.get("syh"));
                String rawResult = String.valueOf(raw.get("jyjg"));
                java.math.BigDecimal xs = raw.get("xs") != null ? new java.math.BigDecimal(String.valueOf(raw.get("xs"))) : java.math.BigDecimal.ONE;
                Integer xmjd = raw.get("xmjd") != null ? toInt(raw.get("xmjd")) : 3;
                String converted = convertResult(rawResult, xs, xmjd);
                Integer brxxId = null;
                if (patientName != null && !patientName.isEmpty()) {
                    brxxId = brxxMapper.selectIdByBrxm(patientName);
                }
                if (brxxId == null) {
                    brxxId = brxxMapper.selectIdBySyhAndSbdjid(syh, sbDjid);
                }
                if (brxxId == null) {
                    log.warn("提取跳过：未匹配到样本 syh={}, sbDjid={}, patientName={}", syh, sbDjid, patientName);
                    skipped++;
                    continue;
                }

                Map<String, Object> ckzRow = matchReferenceRange(brxxId, xmid, sbDjid);
                String ckz = ckzRow == null ? "" : String.valueOf(ckzRow.getOrDefault("ckz", ""));
                Object ckzgx = ckzRow == null ? null : ckzRow.get("ckzgx");
                Object ckzdx = ckzRow == null ? null : ckzRow.get("ckzdx");
                Object bjzgx = ckzRow == null ? null : ckzRow.get("bjzgx");
                Object bjzdx = ckzRow == null ? null : ckzRow.get("bjzdx");
                String gdbj = computeHighLowFlag(converted, ckzgx, ckzdx);

                Integer existing = jyjgMapper.countByBrxxIdAndXmid(brxxId, xmid);
                if (existing != null && existing > 0) {
                    jyjgMapper.updateExtractResult(brxxId, xmid, converted, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj, raw.get("cjid"));
                } else {
                    jyjgMapper.insertExtractResult(brxxId, xmid, converted, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj, raw.get("cjid"));
                }
                updateSampleDateFromRaw(brxxId, raw.get("cjrq"));
                updated++;
            }
            if (updated > 0 && patientName != null && !patientName.isEmpty()) {
                Integer brxxIdForStatus = brxxMapper.selectIdByBrxm(patientName);
                if (brxxIdForStatus != null) {
                    BgxtBrxx current = brxxMapper.selectById(brxxIdForStatus);
                    if (current != null && (current.getYbzt() == null || current.getYbzt() == 0)) {
                        current.setYbzt(1);
                        brxxMapper.updateById(current);
                    }
                }
            }
            result.put("success", true);
            result.put("message", "提取完成，更新 " + updated + " 条结果");
            result.put("count", updated);
            if (skipped > 0) {
                result.put("message", "提取完成，更新 " + updated + " 条结果，跳过 " + skipped + " 条（未匹配到样本）");
            }
            if (updated == 0 && skipped > 0) {
                result.put("success", false);
                result.put("message", "未找到匹配的样本记录，请先在样本录入中录入患者信息");
            }
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "提取失败：" + e.getMessage());
        }
        return result;
    }

    private String convertResult(String raw, java.math.BigDecimal xs, int xmjd) {
        try {
            java.math.BigDecimal val = new java.math.BigDecimal(raw);
            val = val.multiply(xs);
            int scale = Math.max(0, xmjd - 1);
            return val.setScale(scale, java.math.BigDecimal.ROUND_HALF_UP).toPlainString();
        } catch (Exception e) {
            return raw;
        }
    }

    private Integer toInt(Object val) {
        if (val == null) return null;
        try { return Integer.parseInt(String.valueOf(val)); } catch (Exception e) { return null; }
    }

    private void updateSampleDateFromRaw(Integer brxxId, Object rawTime) {
        if (brxxId == null || rawTime == null) {
            return;
        }
        brxxMapper.updateSampleTime(brxxId, String.valueOf(rawTime).replace('T', ' '), null);
    }

    @Transactional
    public Map<String, Object> handleSpecimen(Integer brxxId, Map<String, Object> data) {
        Map<String, Object> result = new HashMap<>();
        try {
            Integer yczt = data.get("errorType") != null ? Integer.parseInt(data.get("errorType").toString()) : null;
            String remark = (String) data.get("remark");
            if (yczt == null || yczt <= 0) {
                result.put("success", false);
                result.put("message", "错误类型不能为空");
                return result;
            }
            brxxMapper.updateYcztById(brxxId, yczt);

            BgxtSampleReject reject = new BgxtSampleReject();
            reject.setBrxxId(brxxId);
            reject.setErrorReason((String) data.get("errorReason"));
            reject.setHandlingMeasures((String) data.get("handlingMeasures"));
            reject.setHandlingMeasuresOther((String) data.get("handlingMeasuresOther"));
            reject.setNotes(remark);
            reject.setRecipient((String) data.get("recipient"));
            reject.setOperatorCode((String) data.get("operatorCode"));
            reject.setOperatorName((String) data.get("operatorName"));
            reject.setTestBarcode((String) data.get("testBarcode"));
            reject.setPatientName((String) data.get("patientName"));
            reject.setSex((String) data.get("sex"));
            reject.setAge((String) data.get("age"));
            reject.setPatientType(data.get("patientType") != null ? Integer.parseInt(data.get("patientType").toString()) : null);
            reject.setDepartment((String) data.get("department"));
            reject.setBedNumber((String) data.get("bedNumber"));
            reject.setSampleType((String) data.get("sampleType"));
            reject.setItemName((String) data.get("itemName"));
            reject.setClassGroup((String) data.get("classGroup"));
            reject.setGroupName((String) data.get("groupName"));
            sampleRejectMapper.insert(reject);
            sampleProcessService.mark(brxxId, SampleProcessStatus.REJECTED,
                (String) data.get("operatorCode"), (String) data.get("operatorName"),
                java.time.LocalDateTime.now(),
                reject.getErrorReason() == null ? remark : reject.getErrorReason());

            result.put("success", true);
            result.put("message", "标本错误处理成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "处理失败：" + e.getMessage());
        }
        return result;
    }

    @Transactional
    public Map<String, Object> reportIncorrect(Integer brxxId, String reason) {
        Map<String, Object> result = new HashMap<>();
        try {
            brxxMapper.updateReportIncorrect(brxxId, reason != null ? reason : "");
            result.put("success", true);
            result.put("message", "报告不正确标记成功");
        } catch (Exception e) {
            result.put("success", false);
            result.put("message", "标记失败：" + e.getMessage());
        }
        return result;
    }

    public Map<String, Object> getProgressStats(String date) {
        Map<String, Object> resp = new HashMap<>();
        String targetDate = (date == null || date.isEmpty())
                ? LocalDate.now().toString()
                : date;

        Map<String, Object> stats = brxxMapper.selectProgressStats(targetDate);

        resp.put("success", true);
        resp.put("date", targetDate);
        resp.put("stats", stats);
        return resp;
    }

    public Map<String, Object> getDailyWorkload(String beginDate, String endDate) {
        Map<String, Object> result = new HashMap<>();
        String today = LocalDate.now().toString();
        String start = (beginDate != null && !beginDate.isEmpty()) ? beginDate : today;
        String end = (endDate != null && !endDate.isEmpty()) ? endDate : today;

        result.put("byStatus", brxxMapper.selectStatsByStatusWithDate(start, end));
        result.put("byDepartment", brxxMapper.selectStatsByDepartment(start, end));
        result.put("byPatientType", brxxMapper.selectStatsByPatientTypeWithDate(start, end));
        result.put("total", brxxMapper.selectTotalStats(start, end));
        result.put("success", true);
        result.put("beginDate", start);
        result.put("endDate", end);
        return result;
    }

    public List<Map<String, Object>> getSampleIssues(String date) {
        String targetDate = (date == null || date.isEmpty())
                ? LocalDate.now().toString()
                : date;
        return brxxMapper.selectSampleIssues(targetDate);
    }

    @Transactional
    public Map<String, Object> handleSampleIssue(Map<String, Object> payload) {
        Map<String, Object> resp = new HashMap<>();
        Integer brxxId = null;
        Object brxxIdObj = payload.get("brxxId");
        if (brxxIdObj != null) {
            brxxId = Integer.parseInt(brxxIdObj.toString());
        }

        String action = (String) payload.get("action");
        String remarks = (String) payload.getOrDefault("remarks", "");

        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        if ("cancelInvalid".equals(action)) {
            brxxMapper.cancelInvalidById(brxxId, remarks);
            resp.put("message", "已取消作废");
        } else if ("updateRemarks".equals(action)) {
            brxxMapper.updateRemarksById(brxxId, remarks);
            resp.put("message", "备注已更新");
        } else if ("delete".equals(action)) {
            Integer currentStatus = brxxMapper.selectStatusById(brxxId);
            if (currentStatus != null && currentStatus == 3) {
                resp.put("success", false);
                resp.put("message", "已打印的样本无法删除");
                return resp;
            }
            jyjgMapper.deleteByBrxxId(brxxId);
            brxxMapper.deleteById(brxxId);
            resp.put("message", "样本已删除");
        } else {
            resp.put("success", false);
            resp.put("message", "无效的操作类型");
            return resp;
        }

        resp.put("success", true);
        return resp;
    }

    public List<Map<String, Object>> listCombos(Integer sbDjid, String keyword) {
        Map<String, Object> params = new HashMap<>();
        params.put("sbDjid", sbDjid);
        params.put("keyword", keyword);
        return bgxtXmzhZbMapper.listCombos(params);
    }

    public List<Map<String, Object>> listComboItems(Integer zhid, Integer sbDjid) {
        if (zhid == null) {
            return new ArrayList<>();
        }

        QueryWrapper<com.lis.entity.BgxtXmzhMx> wrapper = new QueryWrapper<>();
        wrapper.eq("zhid", zhid).orderByAsc("xh", "id");
        List<com.lis.entity.BgxtXmzhMx> mxList = bgxtXmzhMxMapper.selectList(wrapper);

        Map<Integer, com.lis.entity.BgxtXmzhMx> dedupMap = new java.util.LinkedHashMap<>();
        List<com.lis.entity.BgxtXmzhMx> noXmidList = new ArrayList<>();

        for (com.lis.entity.BgxtXmzhMx mx : mxList) {
            Integer xmid = mx.getXmid();
            if (xmid != null && xmid > 0) {
                if (!dedupMap.containsKey(xmid)) {
                    dedupMap.put(xmid, mx);
                }
            } else if (mx.getXmdm() != null && !mx.getXmdm().trim().isEmpty()) {
                String xmdm = mx.getXmdm().trim();
                Integer resolvedXmid = findXmidByCode(xmdm);
                if (resolvedXmid != null && !dedupMap.containsKey(resolvedXmid)) {
                    mx.setXmid(resolvedXmid);
                    dedupMap.put(resolvedXmid, mx);
                }
            }
        }

        List<Map<String, Object>> result = new ArrayList<>();

        for (Map.Entry<Integer, com.lis.entity.BgxtXmzhMx> entry : dedupMap.entrySet()) {
            com.lis.entity.BgxtXmzhMx mx = entry.getValue();
            Integer xmid = entry.getKey();
            Map<String, Object> row = buildComboItemRowFromEntity(mx, xmid, sbDjid);
            result.add(row);
        }

        for (com.lis.entity.BgxtXmzhMx mx : noXmidList) {
            String xmzwmc = mx.getXmzwmc() != null ? mx.getXmzwmc().trim() : "";
            String xmdm = mx.getXmdm() != null ? mx.getXmdm().trim() : "";
            String xmdw = mx.getXmdw() != null ? mx.getXmdw().trim() : "";
            Map<String, Object> row = new HashMap<>();
            row.put("id", mx.getId());
            row.put("zhid", mx.getZhid());
            row.put("code", xmdm);
            row.put("name", xmzwmc.isEmpty() ? xmdm : xmzwmc);
            row.put("unit", xmdw);
            row.put("refRange", "");
            row.put("xmid", null);
            result.add(row);
        }

        return result;
    }

    private Map<String, Object> buildComboItemRowFromEntity(com.lis.entity.BgxtXmzhMx mx, Integer xmid, Integer sbDjid) {
        Map<String, Object> row = new HashMap<>();
        row.put("id", mx.getId());
        row.put("zhid", mx.getZhid());
        row.put("xmid", xmid);

        String xmzwmc = mx.getXmzwmc() != null ? mx.getXmzwmc().trim() : "";
        String xmdm = mx.getXmdm() != null ? mx.getXmdm().trim() : "";
        String xmdw = mx.getXmdw() != null ? mx.getXmdw().trim() : "";

        if (xmzwmc.isEmpty() || xmdm.isEmpty()) {
            try {
                QueryWrapper<com.lis.entity.SysJyxm> w = new QueryWrapper<>();
                w.eq("xmid", xmid).last("LIMIT 1");
                com.lis.entity.SysJyxm jyxm = sysJyxmMapper.selectOne(w);
                if (jyxm != null) {
                    if (xmzwmc.isEmpty() && jyxm.getXmzwmc() != null && !jyxm.getXmzwmc().trim().isEmpty()) {
                        xmzwmc = jyxm.getXmzwmc().trim();
                    }
                    if (xmdm.isEmpty() && jyxm.getXmdm() != null && !jyxm.getXmdm().trim().isEmpty()) {
                        xmdm = jyxm.getXmdm().trim();
                    }
                    if (xmdw.isEmpty() && jyxm.getXmdw() != null && !jyxm.getXmdw().trim().isEmpty()) {
                        xmdw = jyxm.getXmdw().trim();
                    }
                }
            } catch (Exception ignored) {}
        }

        row.put("code", xmdm);
        row.put("name", xmzwmc.isEmpty() ? xmdm : xmzwmc);
        row.put("unit", xmdw);

        Map<String, Object> range = referenceRangeService.resolve(xmid, sbDjid, null, null, null);
        String refRange = range == null ? "" : textValue(range.get("ckz"));
        row.put("refRange", refRange);

        return row;
    }

    public Integer getExtractPendingCount(Integer sbDjid, String extractDate, String patientName) {
        try {
            return sysCjyszZbMapper.countPending(sbDjid, extractDate);
        } catch (Exception e) {
            return 0;
        }
    }

    public List<Map<String, Object>> getExtractPreviewData(Integer sbDjid, String beginDate, String patientName) {
        try {
            return sysCjyszMxMapper.selectExtractData(sbDjid, null, 1, patientName);
        } catch (Exception e) {
            log.error("获取提取预览数据失败", e);
            return new ArrayList<>();
        }
    }

    public List<Map<String, Object>> getHistoryRecords(String date) {
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            QueryWrapper<BgxtBrxx> wrapper = new QueryWrapper<>();
            wrapper.ge("jyrq", date + " 00:00:00")
                   .le("jyrq", date + " 23:59:59")
                   .orderByDesc("jyrq")
                   .last("LIMIT 100");

            List<BgxtBrxx> list = brxxMapper.selectList(wrapper);
            for (BgxtBrxx brxx : list) {
                Map<String, Object> record = new HashMap<>();
                record.put("id", brxx.getBrxxId());
                record.put("sampleNo", brxx.getSyh());
                record.put("name", brxx.getBrxm());
                record.put("oldStatus", brxx.getYbzt());
                record.put("newStatus", brxx.getYbzt());
                record.put("operator", brxx.getShys() != null ? brxx.getShys() : brxx.getJyys());
                record.put("operateTime", brxx.getShrq() != null ? brxx.getShrq() : brxx.getCzrq());
                record.put("remarks", brxx.getBz() != null ? brxx.getBz() : "");
                records.add(record);
            }
        } catch (Exception e) {
            log.error("获取历史记录失败", e);
        }
        return records;
    }

    public List<Map<String, Object>> getApplicationInfo(String date) {
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            QueryWrapper<BgxtBrxx> wrapper = new QueryWrapper<>();
            wrapper.ge("jyrq", date + " 00:00:00")
                   .le("jyrq", date + " 23:59:59")
                   .orderByDesc("jyrq")
                   .last("LIMIT 100");

            List<BgxtBrxx> list = brxxMapper.selectList(wrapper);
            for (BgxtBrxx brxx : list) {
                Map<String, Object> record = new HashMap<>();
                record.put("id", brxx.getBrxxId());
                record.put("applyNo", brxx.getBrbh() != null ? brxx.getBrbh() : "");
                record.put("patientName", brxx.getBrxm());
                record.put("dept", brxx.getKsdm() != null ? brxx.getKsdm() : "");
                record.put("doctor", brxx.getJyys() != null ? brxx.getJyys() : "");
                record.put("applyDate", brxx.getJyrq());
                record.put("status", getStatusText(brxx.getYbzt()));
                records.add(record);
            }
        } catch (Exception e) {
            log.error("获取申请信息失败", e);
        }
        return records;
    }

    public List<Map<String, Object>> getWarningInfo(String date) {
        List<Map<String, Object>> records = new ArrayList<>();
        try {
            QueryWrapper<BgxtBrxx> wrapper = new QueryWrapper<>();
            wrapper.ge("jyrq", date + " 00:00:00")
                   .le("jyrq", date + " 23:59:59")
                   .isNotNull("yczt")
                   .ne("yczt", 0)
                   .orderByDesc("jyrq")
                   .last("LIMIT 100");

            List<BgxtBrxx> list = brxxMapper.selectList(wrapper);
            for (BgxtBrxx brxx : list) {
                Map<String, Object> record = new HashMap<>();
                record.put("id", brxx.getBrxxId());
                record.put("sampleNo", brxx.getSyh());
                record.put("patientName", brxx.getBrxm());

                String warningType = getWarningType(brxx.getYczt());
                record.put("type", warningType);
                record.put("message", getWarningMessage(brxx));
                record.put("createTime", brxx.getJyrq());
                records.add(record);
            }
        } catch (Exception e) {
            log.error("获取警示信息失败", e);
        }
        return records;
    }

    private String getStatusText(Integer ybzt) {
        return SampleStatus.getDesc(ybzt);
    }

    private String getWarningType(Integer yczt) {
        if (yczt == null || yczt == 0) return "正常";
        if (yczt == 1) return "异常值";
        if (yczt == 2) return "危急值";
        return "其他异常";
    }

    private String getWarningMessage(BgxtBrxx brxx) {
        if (brxx.getYczt() == null || brxx.getYczt() == 0) {
            return "";
        }
        StringBuilder msg = new StringBuilder();
        msg.append("样本[").append(brxx.getSyh()).append("]");
        if (brxx.getBz() != null && !brxx.getBz().isEmpty()) {
            msg.append(": ").append(brxx.getBz());
        }
        return msg.toString();
    }

    public List<Map<String, Object>> getErrorTypes() {
        List<Map<String, Object>> types = new ArrayList<>();
        String[][] items = {{"1","溶血"},{"2","脂血"},{"3","黄疸"},{"4","标本量不足"},{"5","标本凝集"},{"6","标本污染"},{"7","信息不符"},{"8","其他"}};
        for (String[] item : items) {
            Map<String, Object> m = new HashMap<>();
            m.put("code", Integer.parseInt(item[0]));
            m.put("name", item[1]);
            types.add(m);
        }
        return types;
    }

    public List<Map<String, Object>> getHandlingMeasures() {
        List<Map<String, Object>> measures = new ArrayList<>();
        String[][] items = {{"recollect","重采"},{"reject","拒收"},{"concession","让步检验"},{"other","其他"}};
        for (String[] item : items) {
            Map<String, Object> m = new HashMap<>();
            m.put("code", item[0]);
            m.put("name", item[1]);
            measures.add(m);
        }
        return measures;
    }

    public List<Map<String, Object>> queryRejectRecords(String beginDate, String endDate) {
        String start = (beginDate != null && !beginDate.isEmpty()) ? beginDate : LocalDate.now().toString();
        String end = (endDate != null && !endDate.isEmpty()) ? endDate : LocalDate.now().toString();
        return sampleRejectMapper.selectByDateRange(start, end);
    }

    public Map<String, Object> getRejectInfo(Integer brxxId) {
        Map<String, Object> result = new HashMap<>();
        Map<String, Object> reject = sampleRejectMapper.selectByBrxxId(brxxId);
        result.put("reject", reject);
        result.put("success", true);
        return result;
    }

    @Transactional
    public Map<String, Object> invalidateSample(Integer brxxId, String reason, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        Integer currentStatus = brxxMapper.selectStatusById(brxxId);
        if (currentStatus != null && currentStatus == 3) {
            resp.put("success", false);
            resp.put("message", "样本已打印，无法作废");
            return resp;
        }

        int rows = brxxMapper.invalidateById(brxxId, reason != null ? reason : "");
        if (rows > 0) {
            resp.put("success", true);
            resp.put("message", "样本已作废");
        } else {
            resp.put("success", false);
            resp.put("message", "样本作废失败");
        }
        return resp;
    }

    @Transactional
    public Map<String, Object> updateSampleTime(Integer brxxId, Map<String, Object> times) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        String jyrq = times.get("jyrq") != null ? times.get("jyrq").toString() : null;
        String shrq = times.get("shrq") != null ? times.get("shrq").toString() : null;

        int rows = brxxMapper.updateSampleTime(brxxId, jyrq, shrq);
        if (rows >= 0) {
            resp.put("success", true);
            resp.put("message", "时间已更新");
        } else {
            resp.put("success", false);
            resp.put("message", "时间更新失败");
        }
        return resp;
    }

    @Transactional
    public Map<String, Object> transferReportDate(Integer brxxId, String targetDate) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            throw new IllegalArgumentException("缺少样本ID");
        }

        LocalDate parsedTargetDate;
        try {
            parsedTargetDate = LocalDate.parse(textValue(targetDate));
        } catch (Exception e) {
            throw new IllegalArgumentException("请选择有效的报告转移日期");
        }

        List<Map<String, Object>> sampleRows = jdbcTemplate.queryForList(
                "SELECT DATE_FORMAT(jyrq, '%Y-%m-%d %H:%i:%s') AS currentDate " +
                        "FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1 FOR UPDATE",
                brxxId
        );
        if (sampleRows.isEmpty()) {
            throw new IllegalArgumentException("报告对应的样本不存在");
        }

        String normalizedDate = parsedTargetDate.toString();
        int sampleRowsUpdated = jdbcTemplate.update(
                "UPDATE bgxt_brxx SET jyrq = TIMESTAMP(?, TIME(COALESCE(jyrq, '00:00:00'))) " +
                        "WHERE brxx_id = ?",
                normalizedDate, brxxId
        );
        if (sampleRowsUpdated == 0) {
            throw new IllegalArgumentException("报告转移失败，样本日期未更新");
        }

        // 常规检验列表同时按样本检验日期和结果日期检索，两处一起迁移以避免报告在旧日期重复出现。
        int resultRowsUpdated = jdbcTemplate.update(
                "UPDATE bgxt_jyjg SET jyri = ?, " +
                        "czri = TIMESTAMP(?, TIME(COALESCE(czri, '00:00:00'))) WHERE brxx_id = ?",
                normalizedDate, normalizedDate, brxxId
        );

        resp.put("success", true);
        resp.put("message", "报告已转移至 " + normalizedDate);
        resp.put("currentDate", sampleRows.get(0).get("currentDate"));
        resp.put("targetDate", normalizedDate);
        resp.put("resultRows", resultRowsUpdated);
        return resp;
    }

    @Transactional
    public Map<String, Object> resolveAutoInstrument(Integer brxxId) {
        Map<String, Object> result = new LinkedHashMap<>();
        if (brxxId == null) {
            result.put("success", false);
            result.put("message", "\u7f3a\u5c11\u6837\u672cID");
            return result;
        }

        attachApplicationCombos(brxxId);
        List<Map<String, Object>> comboRows = jdbcTemplate.queryForList(
            "SELECT h.zhid, COALESCE(z.zhmc, CONCAT('combo#', h.zhid)) AS combo_name, " +
                "yq.sb_djid, s.sbmc, COALESCE(yq.zybz, 0) AS zybz, COALESCE(s.tybz, 0) AS tybz " +
                "FROM bgxt_his_xm h " +
                "LEFT JOIN bgxt_xmzh_zb z ON z.zhid = h.zhid " +
                "LEFT JOIN bgxt_yqxmzh yq ON yq.zhid = h.zhid " +
                "LEFT JOIN sys_sbdjb s ON s.sb_djid = yq.sb_djid " +
                "WHERE h.brxx_id = ? AND COALESCE(h.zfbz, 0) = 0 " +
                "ORDER BY h.zhid, yq.zybz DESC, yq.zhsx, yq.sb_djid",
            brxxId
        );

        Map<Integer, List<Map<String, Object>>> comboGroups = new LinkedHashMap<>();
        for (Map<String, Object> row : comboRows) {
            Integer zhid = toInt(row.get("zhid"));
            if (zhid != null) {
                comboGroups.computeIfAbsent(zhid, key -> new ArrayList<>()).add(row);
            }
        }

        List<Map<String, Object>> routes = new ArrayList<>();
        Set<Integer> comboItemIds = new LinkedHashSet<>();

        for (Map.Entry<Integer, List<Map<String, Object>>> entry : comboGroups.entrySet()) {
            List<Map<String, Object>> candidates = new ArrayList<>();
            String comboName = "combo#" + entry.getKey();
            for (Map<String, Object> row : entry.getValue()) {
                comboName = textValue(row.get("combo_name"));
                Integer sbDjid = toInt(row.get("sb_djid"));
                if (sbDjid != null && !toBoolean(row.get("tybz"))) {
                    candidates.add(row);
                }
            }
            Map<String, Object> selected = null;
            String failureMessage = null;
            if (candidates.isEmpty()) {
                failureMessage = "\u672a\u914d\u7f6e\u542f\u7528\u7684\u4e0a\u673a\u4eea\u5668";
            } else if (candidates.size() == 1) {
                selected = candidates.get(0);
            } else {
                List<Map<String, Object>> primaries = new ArrayList<>();
                for (Map<String, Object> row : candidates) {
                    if (toBoolean(row.get("zybz"))) {
                        primaries.add(row);
                    }
                }
                if (primaries.size() == 1) {
                    selected = primaries.get(0);
                } else {
                    failureMessage = "\u7ed1\u5b9a\u4e86\u591a\u53f0\u4eea\u5668\uff0c\u4f46\u672a\u552f\u4e00\u914d\u7f6e\u4e3b\u4eea\u5668";
                }
            }
            routes.add(createAutoRoute("C:" + entry.getKey(), "COMBO", entry.getKey(),
                comboName, selected, failureMessage));
        }

        comboItemIds.addAll(jdbcTemplate.queryForList(
            "SELECT DISTINCT mx.xmid FROM bgxt_his_xm h " +
                "JOIN bgxt_xmzh_mx mx ON mx.zhid = h.zhid " +
                "WHERE h.brxx_id = ? AND COALESCE(h.zfbz, 0) = 0 AND mx.xmid IS NOT NULL",
            Integer.class,
            brxxId
        ));

        List<Integer> resultItemIds = jdbcTemplate.queryForList(
            "SELECT DISTINCT jf.xmid FROM bgxt_jyjg j " +
                "JOIN sys_jyxm_full jf ON jf.xmdm = j.xmdm " +
                "WHERE j.brxx_id = ? AND COALESCE(j.zfbz, 0) = 0 AND jf.xmid IS NOT NULL",
            Integer.class,
            brxxId
        );
        for (Integer xmid : resultItemIds) {
            if (xmid == null || comboItemIds.contains(xmid)) {
                continue;
            }
            List<Map<String, Object>> itemCandidates = jdbcTemplate.queryForList(
                "SELECT d.sb_djid, s.sbmc, COALESCE(d.zybz, 0) AS zybz, COALESCE(s.tybz, 0) AS tybz " +
                    "FROM sys_cjdzb d " +
                    "LEFT JOIN sys_sbdjb s ON s.sb_djid = d.sb_djid " +
                    "WHERE d.xmid = ? ORDER BY d.zybz DESC, d.dyxh, d.sb_djid",
                xmid
            );
            List<Map<String, Object>> activeCandidates = new ArrayList<>();
            for (Map<String, Object> row : itemCandidates) {
                Integer sbDjid = toInt(row.get("sb_djid"));
                if (sbDjid != null && !toBoolean(row.get("tybz"))) {
                    activeCandidates.add(row);
                }
            }
            String itemName = resolveItemName(xmid);
            Map<String, Object> selected = null;
            String failureMessage = null;
            if (activeCandidates.isEmpty()) {
                failureMessage = "\u672a\u914d\u7f6e\u542f\u7528\u7684\u4e0a\u673a\u4eea\u5668";
            } else if (activeCandidates.size() == 1) {
                selected = activeCandidates.get(0);
            } else {
                List<Map<String, Object>> primaries = new ArrayList<>();
                for (Map<String, Object> row : activeCandidates) {
                    if (toBoolean(row.get("zybz"))) {
                        primaries.add(row);
                    }
                }
                if (primaries.size() == 1) {
                    selected = primaries.get(0);
                } else {
                    failureMessage = "\u7ed1\u5b9a\u4e86\u591a\u53f0\u4eea\u5668\uff0c\u4f46\u672a\u552f\u4e00\u914d\u7f6e\u4e3b\u4eea\u5668";
                }
            }
            routes.add(createAutoRoute("I:" + xmid, "ITEM", xmid, itemName, selected, failureMessage));
        }

        if (routes.isEmpty()) {
            result.put("success", false);
            result.put("message", "\u672a\u8bc6\u522b\u5230\u53ef\u4e0a\u673a\u9879\u76ee");
            return result;
        }

        int successCount = 0;
        List<String> failedProjectNames = new ArrayList<>();
        Map<Integer, String> instrumentNames = new LinkedHashMap<>();
        for (Map<String, Object> route : routes) {
            if ("READY".equals(textValue(route.get("routeStatus")))) {
                successCount++;
                Integer instrumentId = toInt(route.get("sbDjid"));
                if (instrumentId != null) {
                    instrumentNames.putIfAbsent(instrumentId, textValue(route.get("instrumentName")));
                }
            } else {
                failedProjectNames.add(textValue(route.get("projectName")));
            }
        }

        result.put("success", !routes.isEmpty());
        result.put("routes", routes);
        result.put("successCount", successCount);
        result.put("failCount", routes.size() - successCount);
        result.put("instruments", new ArrayList<>(instrumentNames.keySet()));
        result.put("instrumentNames", new ArrayList<>(instrumentNames.values()));
        result.put("failedProjectNames", failedProjectNames);
        if (successCount == 0) {
            result.put("message", "\u6240\u6709\u9879\u76ee\u90fd\u672a\u627e\u5230\u552f\u4e00\u4e3b\u4eea\u5668\uff0c\u672a\u6267\u884c\u4e0a\u673a");
        } else if (!failedProjectNames.isEmpty()) {
            result.put("message", "\u90e8\u5206\u9879\u76ee\u4e0a\u673a\u5931\u8d25\uff1a" + String.join("\u3001", failedProjectNames));
        } else {
            result.put("message", "\u5df2\u8bc6\u522b\u5168\u90e8\u4e0a\u673a\u4eea\u5668");
        }
        if (!instrumentNames.isEmpty()) {
            Integer firstInstrumentId = instrumentNames.keySet().iterator().next();
            result.put("instrumentId", firstInstrumentId);
            result.put("instrumentName", instrumentNames.get(firstInstrumentId));
        }
        return result;
    }

    private Map<String, Object> createAutoRoute(String projectKey, String projectType, Integer projectId,
                                                String projectName, Map<String, Object> instrument,
                                                String failureMessage) {
        Map<String, Object> route = new LinkedHashMap<>();
        route.put("projectKey", projectKey);
        route.put("projectType", projectType);
        route.put("projectId", projectId);
        route.put("projectName", projectName);
        if (instrument != null) {
            Integer instrumentId = toInt(instrument.get("sb_djid"));
            String instrumentName = textValue(instrument.get("sbmc"));
            route.put("sbDjid", instrumentId);
            route.put("instrumentName", instrumentName == null || instrumentName.isEmpty()
                ? "instrument#" + instrumentId : instrumentName);
            route.put("routeStatus", "READY");
            route.put("message", "");
        } else {
            route.put("routeStatus", "FAILED");
            route.put("message", failureMessage == null ? "\u672a\u627e\u5230\u5bf9\u5e94\u4e3b\u4eea\u5668" : failureMessage);
        }
        return route;
    }

    @Transactional
    public Map<String, Object> loadAutoToInstruments(String barcode, String czydm) {
        Map<String, Object> resp = new LinkedHashMap<>();
        String normalizedBarcode = barcode == null ? null : barcode.trim();
        if (normalizedBarcode == null || normalizedBarcode.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "\u6761\u7801\u53f7\u4e0d\u80fd\u4e3a\u7a7a");
            return resp;
        }

        Map<String, Object> sample = brxxMapper.selectByBarcode(normalizedBarcode);
        if (sample == null) {
            resp.put("success", false);
            resp.put("message", "\u672a\u627e\u5230\u5bf9\u5e94\u6837\u672c");
            return resp;
        }
        Integer brxxId = toInt(sample.get("brxx_id"));
        Integer currentStatus = toInt(sample.get("ybzt"));
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "\u6837\u672c\u6570\u636e\u5f02\u5e38\uff0c\u7f3a\u5c11\u6837\u672cID");
            return resp;
        }
        if (currentStatus != null && (currentStatus < 0 || currentStatus == 2 || currentStatus == 3
                || currentStatus == 5 || currentStatus == 6)) {
            resp.put("success", false);
            resp.put("message", "\u5f53\u524d\u6837\u672c\u72b6\u6001\u4e0d\u5141\u8bb8\u4e0a\u673a");
            return resp;
        }
        if (!sampleProcessService.hasProcess(brxxId, SampleProcessStatus.RECEIVED)
                && (currentStatus == null || currentStatus != 4)) {
            resp.put("success", false);
            resp.put("message", "\u8be5\u6837\u672c\u5c1a\u672a\u6838\u6536\uff0c\u4e0d\u80fd\u4e0a\u673a");
            return resp;
        }

        Map<String, Object> routeResult = resolveAutoInstrument(brxxId);
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> routes = (List<Map<String, Object>>) routeResult.get("routes");
        if (routes == null || routes.isEmpty()) {
            resp.putAll(routeResult);
            resp.put("success", false);
            return resp;
        }

        String operatorCode = czydm == null || czydm.trim().isEmpty() ? "admin" : czydm.trim();
        List<String> operatorNames = jdbcTemplate.queryForList(
            "SELECT czyxm FROM sys_czydm WHERE czydm = ? LIMIT 1",
            String.class,
            operatorCode
        );
        String operatorName = operatorNames.isEmpty() ? operatorCode : operatorNames.get(0);

        jdbcTemplate.update("DELETE FROM bgxt_sample_instrument_route WHERE brxx_id = ?", brxxId);
        Map<Integer, String> instrumentSampleNos = new LinkedHashMap<>();
        Map<Integer, String> instrumentNames = new LinkedHashMap<>();
        int loadedCount = 0;
        int failedCount = 0;
        for (Map<String, Object> route : routes) {
            Integer instrumentId = toInt(route.get("sbDjid"));
            String instrumentName = textValue(route.get("instrumentName"));
            String routeStatus = "FAILED";
            String message = textValue(route.get("message"));
            String instrumentSampleNo = null;
            if ("READY".equals(textValue(route.get("routeStatus"))) && instrumentId != null) {
                instrumentSampleNo = instrumentSampleNos.computeIfAbsent(instrumentId,
                    key -> ensureInstrumentSampleMapping(sample, key));
                instrumentNames.putIfAbsent(instrumentId, instrumentName);
                routeStatus = "LOADED";
                message = "";
                loadedCount++;
            } else {
                failedCount++;
            }
            jdbcTemplate.update(
                "INSERT INTO bgxt_sample_instrument_route (" +
                    "brxx_id, project_key, project_type, project_id, project_name, sb_djid, " +
                    "instrument_name, instrument_sample_no, route_status, review_status, message, operator_code, " +
                    "operator_name, load_time" +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, CASE WHEN ? = 'LOADED' THEN 4 ELSE 1 END, ?, ?, ?, NOW()) " +
                    "ON DUPLICATE KEY UPDATE " +
                    "project_type = VALUES(project_type), project_id = VALUES(project_id), " +
                    "project_name = VALUES(project_name), sb_djid = VALUES(sb_djid), " +
                    "instrument_name = VALUES(instrument_name), " +
                    "instrument_sample_no = VALUES(instrument_sample_no), " +
                    "route_status = VALUES(route_status), message = VALUES(message), " +
                    "operator_code = VALUES(operator_code), operator_name = VALUES(operator_name), " +
                    "load_time = NOW(), updated_at = NOW()",
                brxxId,
                textValue(route.get("projectKey")),
                textValue(route.get("projectType")),
                toInt(route.get("projectId")),
                textValue(route.get("projectName")),
                instrumentId,
                instrumentName,
                instrumentSampleNo,
                routeStatus,
                routeStatus,
                message,
                operatorCode,
                operatorName
            );
        }

        resp.put("success", loadedCount > 0);
        resp.put("brxxId", brxxId);
        resp.put("routes", routes);
        resp.put("loadedCount", loadedCount);
        resp.put("failedCount", failedCount);
        resp.put("instrumentNames", new ArrayList<>(instrumentNames.values()));
        if (loadedCount > 0) {
            Integer firstInstrumentId = instrumentNames.keySet().iterator().next();
            String firstInstrumentNo = instrumentSampleNos.get(firstInstrumentId);
            jdbcTemplate.update(
                "UPDATE bgxt_brxx SET sb_djid = ?, ybzt = 4, jyys = ?, jyrq = NOW() " +
                    "WHERE brxx_id = ? AND COALESCE(sfbz, 0) = 0",
                firstInstrumentId,
                operatorCode,
                brxxId
            );
            sampleProcessService.mark(brxxId, SampleProcessStatus.TESTING, operatorCode,
                operatorName, java.time.LocalDateTime.now(), "\u6309\u9879\u76ee\u5206\u914d\u4eea\u5668\u4e0a\u673a");
            resp.put("instrumentId", firstInstrumentId);
            resp.put("instrumentName", instrumentNames.get(firstInstrumentId));
            resp.put("instrumentSampleNo", firstInstrumentNo);
            resp.put("message", failedCount == 0
                ? "\u6837\u672c\u5df2\u6309\u9879\u76ee\u5206\u914d\u81f3 " + instrumentNames.size() + " \u53f0\u4eea\u5668\u5e76\u4e0a\u673a"
                : "\u6837\u672c\u90e8\u5206\u4e0a\u673a\u6210\u529f\uff0c\u6210\u529f " + loadedCount + " \u9879\uff0c\u5931\u8d25 " + failedCount + " \u9879");
        } else {
            jdbcTemplate.update("UPDATE bgxt_brxx SET sb_djid = NULL WHERE brxx_id = ?", brxxId);
            resp.put("message", "\u6240\u6709\u9879\u76ee\u5747\u672a\u627e\u5230\u552f\u4e00\u4e3b\u4eea\u5668\uff0c\u6837\u672c\u4fdd\u6301\u5df2\u6838\u6536\u72b6\u6001");
        }
        List<Map<String, Object>> samples = brxxMapper.selectPatientListByIds(
            Collections.singletonList(brxxId), null);
        if (samples != null && !samples.isEmpty()) {
            resp.put("sample", samples.get(0));
        }
        return resp;
    }

    private String resolveItemName(Integer xmid) {
        if (xmid == null) {
            return "";
        }
        List<String> names = jdbcTemplate.queryForList(
            "SELECT COALESCE(NULLIF(xmzwmc, ''), CONCAT('item#', xmid)) FROM sys_jyxm_full WHERE xmid = ? LIMIT 1",
            String.class,
            xmid
        );
        return names.isEmpty() ? "item#" + xmid : names.get(0);
    }

    private boolean toBoolean(Object value) {
        if (value == null) {
            return false;
        }
        if (value instanceof Boolean) {
            return (Boolean) value;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue() != 0;
        }
        String text = String.valueOf(value);
        return "1".equals(text) || "true".equalsIgnoreCase(text);
    }

    @Transactional
    public Map<String, Object> loadToInstrument(String barcode, Integer sbDjid, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        String normalizedBarcode = barcode == null ? null : barcode.trim();
        if (normalizedBarcode == null || normalizedBarcode.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "条码号不能为空");
            return resp;
        }
        if (sbDjid == null) {
            resp.put("success", false);
            resp.put("message", "请先选择仪器");
            return resp;
        }

        Map<String, Object> sample = brxxMapper.selectByBarcode(normalizedBarcode);
        if (sample == null) {
            resp.put("success", false);
            resp.put("message", "未找到对应样本");
            return resp;
        }

        Integer brxxId = toInt(sample.get("brxx_id"));
        Integer currentStatus = toInt(sample.get("ybzt"));
        Integer currentInstrumentId = toInt(sample.get("sb_djid"));
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "样本数据异常，缺少样本ID");
            return resp;
        }
        attachApplicationCombos(brxxId);
        if (currentStatus != null && currentStatus < 0) {
            resp.put("success", false);
            resp.put("message", "已作废样本不能上机");
            return resp;
        }
        if (currentStatus != null && (currentStatus == 2 || currentStatus == 3
                || currentStatus == 5 || currentStatus == 6)) {
            resp.put("success", false);
            resp.put("message", "样本已审核，不能重复上机");
            return resp;
        }
        if (currentStatus != null && currentStatus == 4 && currentInstrumentId != null
                && !currentInstrumentId.equals(sbDjid)) {
            resp.put("success", false);
            resp.put("message", "样本已在其他仪器上机");
            return resp;
        }
        if (!sampleProcessService.hasProcess(brxxId, SampleProcessStatus.RECEIVED)) {
            resp.put("success", false);
            resp.put("message", "该样本尚未核收，不能上机");
            return resp;
        }

        String jyys = czydm == null || czydm.trim().isEmpty() ? "admin" : czydm.trim();
        int rows = brxxMapper.loadToInstrument(brxxId, sbDjid, jyys);
        if (rows == 0) {
            resp.put("success", false);
            resp.put("message", "样本状态已变化，上机失败");
            return resp;
        }

        String instrumentSampleNo = ensureInstrumentSampleMapping(sample, sbDjid);

        sampleProcessService.mark(brxxId, SampleProcessStatus.TESTING, jyys,
            null, java.time.LocalDateTime.now(), "样本扫码上机");

        List<Map<String, Object>> samples = brxxMapper.selectPatientListByIds(
            Collections.singletonList(brxxId), null);
        resp.put("success", true);
        resp.put("message", "样本已上机，状态为检验中");
        resp.put("brxxId", brxxId);
        resp.put("instrumentSampleNo", instrumentSampleNo);
        if (samples != null && !samples.isEmpty()) {
            resp.put("sample", samples.get(0));
        }
        return resp;
    }

    private String ensureInstrumentSampleMapping(Map<String, Object> sample, Integer sbDjid) {
        String lisSampleNo = textValue(sample.get("syh"));
        String barcode = textValue(sample.get("brxx_tmh"));
        String patientName = textValue(sample.get("brxm"));
        Integer brxxId = toInteger(sample.get("brxx_id"));
        if (lisSampleNo.isEmpty() && barcode.isEmpty()) {
            return "";
        }

        // 仪器短样本号按仪器、日期递增，sample_no 保留 LIS 样本编号用于回查。
        List<Map<String, Object>> existing = jdbcTemplate.queryForList(
                "SELECT cjid, syh FROM sys_cjysz_zb " +
                        "WHERE (hb_sb_djid = ? OR sb_djid = ?) " +
                        "AND (sample_no = ? OR sample_no = ?) " +
                        "ORDER BY cjid DESC LIMIT 1",
                sbDjid,
                sbDjid,
                lisSampleNo,
                barcode
        );
        if (!existing.isEmpty()) {
            Map<String, Object> row = existing.get(0);
            Integer currentSyh = toInteger(row.get("syh"));
            // 该仪器号已经被"解绑生成的未绑定样本"占用时，重新分配一个新号，避免样本号重复
            if (currentSyh != null && currentSyh > 0 && !instrumentNoTakenByUnbound(sbDjid, currentSyh, brxxId)) {
                return String.valueOf(currentSyh);
            }

            int nextSyh = nextInstrumentSampleNo(sbDjid);
            jdbcTemplate.update(
                    "UPDATE sys_cjysz_zb SET sb_djid = ?, syh = ?, brxm = ?, cjrq = NOW() WHERE cjid = ?",
                    sbDjid,
                    nextSyh,
                    patientName,
                    ((Number) row.get("cjid")).longValue()
            );
            return String.valueOf(nextSyh);
        }

        int nextSyh = nextInstrumentSampleNo(sbDjid);
        jdbcTemplate.update(
                "INSERT INTO sys_cjysz_zb (hb_sb_djid, sb_djid, syh, sample_no, brxm, cjrq, zkbz) " +
                        "VALUES (?, ?, ?, ?, ?, NOW(), 0)",
                sbDjid,
                sbDjid,
                nextSyh,
                lisSampleNo.isEmpty() ? barcode : lisSampleNo,
                patientName
        );
        return String.valueOf(nextSyh);
    }

    private int nextInstrumentSampleNo(Integer sbDjid) {
        Integer maxSeq = jdbcTemplate.queryForObject(
                "SELECT COALESCE(MAX(seq), 0) FROM (" +
                        "SELECT syh AS seq FROM sys_cjysz_zb " +
                        "WHERE (hb_sb_djid = ? OR sb_djid = ?) AND DATE(cjrq) = ? " +
                        "UNION ALL " +
                        "SELECT CAST(syh AS UNSIGNED) AS seq FROM bgxt_brxx " +
                        "WHERE sb_djid = ? AND (brxm IS NULL OR TRIM(brxm) = '') AND DATE(jyrq) = ?" +
                        ") t",
                Integer.class,
                sbDjid,
                sbDjid,
                LocalDate.now().toString(),
                sbDjid,
                LocalDate.now().toString()
        );
        return (maxSeq == null ? 0 : maxSeq) + 1;
    }

    /** 该仪器样本号是否已经被"解绑生成的未绑定样本"占用（用于避免样本号重复） */
    private boolean instrumentNoTakenByUnbound(Integer sbDjid, Integer instrumentNo, Integer exceptBrxxId) {
        if (sbDjid == null || instrumentNo == null) {
            return false;
        }
        List<Integer> ids = jdbcTemplate.queryForList(
                "SELECT brxx_id FROM bgxt_brxx WHERE sb_djid = ? AND syh = ? " +
                        "AND brxx_id <> ? AND (brxm IS NULL OR TRIM(brxm) = '')",
                Integer.class,
                sbDjid,
                String.valueOf(instrumentNo),
                exceptBrxxId == null ? -1 : exceptBrxxId
        );
        return !ids.isEmpty();
    }

    private String textValue(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private Integer toInteger(Object value) {
        if (value == null) return null;
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    @Transactional
    public Map<String, Object> acceptSample(String barcode, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        if (barcode == null || barcode.trim().isEmpty()) {
            resp.put("success", false);
            resp.put("message", "条码号不能为空");
            return resp;
        }

        Map<String, Object> sample = brxxMapper.selectByBarcode(barcode);
        if (sample == null) {
            resp.put("success", false);
            resp.put("message", "未找到对应样本");
            return resp;
        }

        Integer brxxId = (Integer) sample.get("brxx_id");
        Integer currentStatus = (Integer) sample.get("ybzt");

        Integer patientType = toInt(sample.get("brlb"));
        if (patientType != null && patientType == 1) {
            if (sampleProcessService.hasProcess(brxxId, SampleProcessStatus.RECEIVED)) {
                resp.put("success", false);
                resp.put("message", "样本已核收，无需重复操作");
                return resp;
            }
            if (!sampleProcessService.hasProcess(brxxId, SampleProcessStatus.SENT_OUT)) {
                resp.put("success", false);
                resp.put("message", "该标本尚未送出，无法核收");
                return resp;
            }
        } else if (currentStatus != null && currentStatus >= 1) {
            resp.put("success", false);
            resp.put("message", "样本已核收，无需重复操作");
            return resp;
        }

        int rows = brxxMapper.acceptByBarcode(barcode);
        if (rows > 0) {
            sampleProcessService.mark(brxxId, SampleProcessStatus.RECEIVED, czydm,
                null, java.time.LocalDateTime.now(), "样本核收");
            resp.put("success", true);
            resp.put("message", "样本已核收");
            resp.put("brxxId", brxxId);
        } else {
            resp.put("success", false);
            resp.put("message", "核收失败，样本状态可能已改变");
        }
        return resp;
    }

    @Transactional
    public Map<String, Object> rejectSample(Integer brxxId, String reason, String czydm) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        // 拒收规则：先取消审核；只校验仪器绑定及上机状态，不要求解除患者绑定
        Map<String, Object> rejectState = brxxMapper.selectRejectStateById(brxxId);
        if (rejectState == null) {
            resp.put("success", false);
            resp.put("message", "样本不存在");
            return resp;
        }
        if (isAuditedSample(rejectState)) {
            resp.put("success", false);
            resp.put("message", "标本已审核，不能拒收；请先取消审核");
            return resp;
        }
        if (!flagOn(rejectState.get("notOnInstrument"))) {
            resp.put("success", false);
            resp.put("message", "标本仍绑定仪器或已上机，不能拒收；请先解绑仪器后再拒收");
            return resp;
        }

        String barcode = null;
        String patientName = null;
        List<Map<String, Object>> sampleRows = jdbcTemplate.queryForList(
                "SELECT brxx_tmh, brxm FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
                brxxId
        );
        if (!sampleRows.isEmpty()) {
            Map<String, Object> sample = sampleRows.get(0);
            barcode = sample.get("brxx_tmh") == null ? null : String.valueOf(sample.get("brxx_tmh"));
            patientName = sample.get("brxm") == null ? null : String.valueOf(sample.get("brxm"));
        }

        BgxtSampleReject reject = new BgxtSampleReject();
        reject.setBrxxId(brxxId);
        reject.setTestBarcode(barcode);
        reject.setPatientName(patientName);
        reject.setErrorReason(reason);
        reject.setOperatorCode(czydm);
        reject.setNotes("拒收");
        sampleRejectMapper.insert(reject);

        brxxMapper.updateYcztById(brxxId, 8);
        sampleProcessService.mark(brxxId, SampleProcessStatus.REJECTED, czydm,
            null, java.time.LocalDateTime.now(), reason);

        resp.put("success", true);
        resp.put("message", "样本已拒收");
        return resp;
    }

    /**
     * 判断标本是否处于已审核/已打印/已复核状态。
     *
     * 撤销审核会把 ybzt 回退到 4（检验中）并清空审核人、审核时间，此时不应再视为已审核。
     * 早期实现依赖流程表里的"取消审核"记录来判断，该记录一旦缺失（历史数据、数据迁移、
     * 流程记录被清理等）就会把检验中的标本误判为已审核；这里改为直接判断标本自身的
     * 状态与审核签名。
     */
    private boolean isAuditedSample(Map<String, Object> rejectState) {
        Integer status = toInt(rejectState.get("ybzt"));
        if (status != null && (status == 2 || status == 3 || status == 5 || status == 6)) {
            return true;
        }
        return flagOn(rejectState.get("auditSigned"));
    }

    private boolean flagOn(Object value) {
        Integer flag = toInt(value);
        return flag != null && flag > 0;
    }

    @Transactional
    public Map<String, Object> acceptWithSign(Integer brxxId, String czydm, String signature) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        Map<String, Object> fullInfo = brxxMapper.selectFullById(brxxId);
        if (fullInfo == null) {
            resp.put("success", false);
            resp.put("message", "未找到对应样本");
            return resp;
        }

        Object tmhObj = fullInfo.get("brxx_tmh");
        if (tmhObj == null) {
            resp.put("success", false);
            resp.put("message", "样本条码号为空");
            return resp;
        }

        Integer patientType = toInt(fullInfo.get("brlb"));
        if (patientType != null && patientType == 1) {
            if (sampleProcessService.hasProcess(brxxId, SampleProcessStatus.RECEIVED)) {
                resp.put("success", false);
                resp.put("message", "样本已核收，无需重复操作");
                return resp;
            }
            if (!sampleProcessService.hasProcess(brxxId, SampleProcessStatus.SENT_OUT)) {
                resp.put("success", false);
                resp.put("message", "该标本尚未送出，无法核收");
                return resp;
            }
        }

        String jyys = czydm;
        if (jyys == null || jyys.trim().isEmpty()) {
            jyys = "admin";
        }
        brxxMapper.inspectById(brxxId, jyys);
        sampleProcessService.mark(brxxId, SampleProcessStatus.RECEIVED, jyys,
            null, java.time.LocalDateTime.now(), "核收签名");

        try {
            String signContent = "ACCEPT:" + brxxId + ":" + czydm + ":" + System.currentTimeMillis();
            String caSignature = caSignatureService.sign(czydm, signContent);
            resp.put("caSignature", caSignature);
        } catch (Exception e) {
            log.warn("CA签名记录失败: brxxId={}, error={}", brxxId, e.getMessage());
        }

        resp.put("success", true);
        resp.put("message", "样本已核收并签名");
        return resp;
    }

    public Map<String, Object> getRawData(Integer brxxId) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        List<Map<String, Object>> rawData = brxxMapper.selectRawDataByBrxxId(brxxId);
        resp.put("success", true);
        resp.put("data", rawData);
        resp.put("count", rawData != null ? rawData.size() : 0);
        return resp;
    }

    @Transactional
    public Map<String, Object> transferSample(Integer brxxId, Map<String, Object> transferInfo) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        String targetDate = (String) transferInfo.get("targetDate");
        Integer targetInstrument = transferInfo.get("targetInstrument") != null
            ? Integer.parseInt(transferInfo.get("targetInstrument").toString()) : null;
        String targetSyh = (String) transferInfo.get("targetSyh");
        String startNo = (String) transferInfo.get("startNo");

        if (targetDate == null || targetInstrument == null || targetSyh == null) {
            resp.put("success", false);
            resp.put("message", "转移信息不完整");
            return resp;
        }

        Integer currentStatus = brxxMapper.selectStatusById(brxxId);
        if (currentStatus != null && currentStatus >= 2) {
            resp.put("success", false);
            resp.put("message", "已审核样本无法转移");
            return resp;
        }

        int rows = brxxMapper.updateTransferInfo(brxxId, targetDate, targetInstrument, targetSyh, startNo);
        if (rows >= 0) {
            resp.put("success", true);
            resp.put("message", "样本已转移");
        } else {
            resp.put("success", false);
            resp.put("message", "样本转移失败");
        }
        return resp;
    }

    @Transactional
    public Map<String, Object> quickExtract(Integer brxxId) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        BgxtBrxx brxx = brxxMapper.selectById(brxxId);
        if (brxx == null) {
            resp.put("success", false);
            resp.put("message", "样本不存在");
            return resp;
        }

        Integer sbDjid = brxx.getSbDjid();
        if (sbDjid == null) {
            resp.put("success", false);
            resp.put("message", "样本未关联仪器");
            return resp;
        }

        String sampleNo = brxx.getSyh();
        if (sampleNo == null || sampleNo.isEmpty()) {
            resp.put("success", false);
            resp.put("message", "样本号为空");
            return resp;
        }

        try {
            List<Map<String, Object>> rawList = sysCjyszMxMapper.selectExtractData(sbDjid, LocalDate.now().toString(), 1, null);
            int updated = 0;
            for (Map<String, Object> raw : rawList) {
                Integer xmid = toInt(raw.get("xmid"));
                Integer syh = toInt(raw.get("syh"));
                String rawResult = String.valueOf(raw.get("jyjg"));
                java.math.BigDecimal xs = raw.get("xs") != null ? new java.math.BigDecimal(String.valueOf(raw.get("xs"))) : java.math.BigDecimal.ONE;
                Integer xmjd = raw.get("xmjd") != null ? toInt(raw.get("xmjd")) : 3;
                String converted = convertResult(rawResult, xs, xmjd);

                Integer rawSyh = brxxMapper.selectIdBySyhAndSbdjid(syh, sbDjid);
                if (rawSyh != null && rawSyh.equals(brxxId)) {
                    Map<String, Object> ckzRow = matchReferenceRange(brxxId, xmid, sbDjid);
                    String ckz = ckzRow == null ? "" : String.valueOf(ckzRow.getOrDefault("ckz", ""));
                    Object ckzgx = ckzRow == null ? null : ckzRow.get("ckzgx");
                    Object ckzdx = ckzRow == null ? null : ckzRow.get("ckzdx");
                    Object bjzgx = ckzRow == null ? null : ckzRow.get("bjzgx");
                    Object bjzdx = ckzRow == null ? null : ckzRow.get("bjzdx");
                    String gdbj = computeHighLowFlag(converted, ckzgx, ckzdx);

                    Integer existing = jyjgMapper.countByBrxxIdAndXmid(brxxId, xmid);
                    if (existing != null && existing > 0) {
                        jyjgMapper.updateExtractResult(brxxId, xmid, converted, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj, raw.get("cjid"));
                    } else {
                        jyjgMapper.insertExtractResult(brxxId, xmid, converted, ckz, ckzgx, ckzdx, bjzgx, bjzdx, gdbj, raw.get("cjid"));
                    }
                    updateSampleDateFromRaw(brxxId, raw.get("cjrq"));
                    updated++;
                }
            }
            resp.put("success", true);
            resp.put("message", "快捷提取完成，更新 " + updated + " 条结果");
            resp.put("count", updated);
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "快捷提取失败：" + e.getMessage());
        }
        return resp;
    }

    @Transactional
    public Map<String, Object> convertToQC(Integer brxxId) {
        Map<String, Object> resp = new HashMap<>();
        if (brxxId == null) {
            resp.put("success", false);
            resp.put("message", "缺少样本ID");
            return resp;
        }

        Integer resultCount = jyjgMapper.countByBrxxId(brxxId);
        if (resultCount == null || resultCount == 0) {
            resp.put("success", false);
            resp.put("message", "样本没有检验结果，无法转为质控");
            return resp;
        }

        try {
            brxxMapper.insertToQc(brxxId);
            resp.put("success", true);
            resp.put("message", "已转为质控数据");
        } catch (Exception e) {
            resp.put("success", false);
            resp.put("message", "转质控失败：" + e.getMessage());
        }
        return resp;
    }

    private String firstText(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) {
                return value.trim();
            }
        }
        return "";
    }
}
