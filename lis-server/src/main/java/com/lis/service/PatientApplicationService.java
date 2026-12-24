package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.BgxtPatientApplication;
import com.lis.entity.BgxtPatientApplicationItem;
import com.lis.entity.BgxtBrxx;
import com.lis.entity.BgxtInpatientApplication;
import com.lis.mapper.BgxtBrxxMapper;
import com.lis.mapper.BgxtInpatientApplicationMapper;
import com.lis.mapper.BgxtPatientApplicationItemMapper;
import com.lis.mapper.BgxtPatientApplicationMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class PatientApplicationService {

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    @Autowired
    private BgxtPatientApplicationMapper applicationMapper;

    @Autowired
    private BgxtPatientApplicationItemMapper itemMapper;

    @Autowired
    private BgxtBrxxMapper brxxMapper;

    @Autowired
    private BgxtInpatientApplicationMapper inpatientApplicationMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<Map<String, Object>> list(Map<String, Object> query) {
        return applicationMapper.selectApplicationList(
            text(query, "beginDate"),
            text(query, "endDate"),
            text(query, "keyword")
        );
    }

    @Transactional
    public Map<String, Object> save(Map<String, Object> data) {
        validate(data);
        Long id = longValue(data.get("id"));
        String applicationNo = text(data, "applicationNo");
        QueryWrapper<BgxtPatientApplication> duplicate = new QueryWrapper<>();
        duplicate.eq("application_no", applicationNo);
        if (id != null) {
            duplicate.ne("id", id);
        }
        if (applicationMapper.selectCount(duplicate) > 0) {
            throw new IllegalArgumentException("申请单号已存在");
        }

        BgxtPatientApplication entity = new BgxtPatientApplication();
        entity.setId(id);
        entity.setApplicationNo(applicationNo);
        entity.setVisitType(text(data, "visitType"));
        entity.setIdType(text(data, "idType"));
        entity.setIdNumber(text(data, "idNumber"));
        entity.setPatientName(text(data, "patientName"));
        entity.setGender(text(data, "gender"));
        entity.setAge(text(data, "age"));
        entity.setEthnicity(text(data, "ethnicity"));
        entity.setBirthDate(parseDate(data.get("birthDate")));
        entity.setHeight(decimal(data.get("height")));
        entity.setWeight(decimal(data.get("weight")));
        entity.setPhone(text(data, "phone"));
        entity.setAboBlood(text(data, "aboBlood"));
        entity.setRhBlood(text(data, "rhBlood"));
        entity.setPrimaryDiagnosis(text(data, "primaryDiagnosis"));
        entity.setAttention(text(data, "attention"));
        String outpatientNo = text(data, "outpatientNo");
        String inpatientNo = text(data, "inpatientNo");
        entity.setOutpatientNo(outpatientNo);
        entity.setInpatientNo(inpatientNo);
        entity.setPatientId(firstNonBlank(text(data, "patientId"), text(data, "idNumber")));
        entity.setVisitNo(firstNonBlank(text(data, "visitNo"), outpatientNo, inpatientNo));
        entity.setUpdatedAt(LocalDateTime.now());

        if (id == null) {
            // 新申请单默认有效，否则住院采样"申请单项目"查不到（该列表要求 status = 1）
            entity.setStatus(1);
            entity.setApplicationTime(LocalDateTime.now());
            entity.setCreatedAt(LocalDateTime.now());
            applicationMapper.insert(entity);
        } else {
            BgxtPatientApplication existing = applicationMapper.selectById(id);
            if (existing == null) {
                throw new IllegalArgumentException("申请单不存在");
            }
            entity.setStatus(existing.getStatus() == null ? 1 : existing.getStatus());
            entity.setApplicationTime(existing.getApplicationTime());
            entity.setCreatedAt(existing.getCreatedAt());
            applicationMapper.updateById(entity);
            updatePendingSample(existing.getApplicationNo(), entity);
        }

        Map<String, Object> result = success(id == null ? "申请单新增成功" : "申请单修改成功");
        result.put("id", entity.getId());
        result.put("applicationNo", entity.getApplicationNo());
        return result;
    }

    @Transactional
    public Map<String, Object> delete(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("申请单ID不能为空");
        }
        BgxtPatientApplication application = applicationMapper.selectById(id);
        if (application != null) {
            BgxtBrxx sample = findPendingSample(application.getApplicationNo());
            if (sample != null && (sample.getBrxxTmh() == null || sample.getBrxxTmh().trim().isEmpty())) {
                brxxMapper.deleteById(sample.getBrxxId());
            }
            inpatientApplicationMapper.delete(
                new QueryWrapper<BgxtInpatientApplication>().eq("application_no", application.getApplicationNo())
            );
        }
        itemMapper.delete(new QueryWrapper<BgxtPatientApplicationItem>().eq("application_id", id));
        applicationMapper.deleteById(id);
        return success("申请单已删除");
    }

    public List<Map<String, Object>> items(Long applicationId) {
        if (applicationId == null) {
            return Collections.emptyList();
        }
        return applicationMapper.selectApplicationItems(applicationId);
    }

    @Transactional
    public Map<String, Object> addItems(Long applicationId, List<Integer> comboIds) {
        if (applicationId == null) {
            throw new IllegalArgumentException("请先选择患者申请单");
        }
        if (comboIds == null || comboIds.isEmpty()) {
            throw new IllegalArgumentException("请选择需要添加的项目");
        }
        if (applicationMapper.selectById(applicationId) == null) {
            throw new IllegalArgumentException("申请单不存在");
        }

        List<Integer> distinctIds = new ArrayList<>(new LinkedHashSet<>(comboIds));
        List<Map<String, Object>> combos = applicationMapper.selectCombosByIds(distinctIds);
        int added = 0;
        for (Map<String, Object> combo : combos) {
            Integer comboId = integer(combo.get("comboId"));
            Long exists = itemMapper.selectCount(new QueryWrapper<BgxtPatientApplicationItem>()
                .eq("application_id", applicationId)
                .eq("combo_id", comboId));
            if (exists != null && exists > 0) {
                continue;
            }

            BgxtPatientApplicationItem item = new BgxtPatientApplicationItem();
            item.setApplicationId(applicationId);
            item.setComboId(comboId);
            item.setProjectName(string(combo.get("projectName")));
            item.setSpecimenType(string(combo.get("specimenType")));
            item.setUrgent(0);
            item.setProjectCode(string(combo.get("projectCode")));
            item.setStatusCode(string(combo.get("statusCode")));
            item.setCategory(string(combo.get("category")));
            item.setAmount(decimal(combo.get("amount")));
            item.setPrintBarcode(0);
            item.setCreatedAt(LocalDateTime.now());
            itemMapper.insert(item);
            added++;
        }

        refreshPendingSampleItems(applicationId);

        Map<String, Object> result = success("已添加 " + added + " 个申请项目");
        result.put("added", added);
        return result;
    }

    @Transactional
    public Map<String, Object> deleteItem(Long itemId) {
        if (itemId == null) {
            throw new IllegalArgumentException("项目ID不能为空");
        }
        itemMapper.deleteById(itemId);
        return success("项目已删除");
    }

    @Transactional
    public Map<String, Object> togglePrintBarcode(Long itemId, Integer enabled) {
        BgxtPatientApplicationItem item = itemMapper.selectById(itemId);
        if (item == null) {
            throw new IllegalArgumentException("申请项目不存在");
        }
        item.setPrintBarcode(enabled != null && enabled == 1 ? 1 : 0);
        itemMapper.updateById(item);
        return success(item.getPrintBarcode() == 1 ? "已开启待打印条码" : "已关闭待打印条码");
    }

    public List<Map<String, Object>> availableCombos(
            Long applicationId,
            String category,
            String keyword) {
        List<Integer> excludedIds = new ArrayList<>();
        if (applicationId != null) {
            List<BgxtPatientApplicationItem> items = itemMapper.selectList(
                new QueryWrapper<BgxtPatientApplicationItem>().eq("application_id", applicationId)
            );
            for (BgxtPatientApplicationItem item : items) {
                if (item.getComboId() != null) {
                    excludedIds.add(item.getComboId());
                }
            }
        }
        return applicationMapper.selectAvailableCombos(category, keyword, excludedIds);
    }

    public List<Map<String, Object>> comboCategories() {
        return applicationMapper.selectComboCategories();
    }

    private void validate(Map<String, Object> data) {
        String[] requiredFields = {
            "applicationNo", "visitType", "idType", "idNumber", "patientName",
            "gender", "age", "phone", "primaryDiagnosis"
        };
        String[] labels = {
            "申请单号", "就诊类别", "证件类型", "证件号码", "姓名",
            "性别", "年龄", "联系电话", "主诊断"
        };
        for (int index = 0; index < requiredFields.length; index++) {
            if (text(data, requiredFields[index]) == null) {
                throw new IllegalArgumentException(labels[index] + "不能为空");
            }
        }
    }

    private void createPendingSample(BgxtPatientApplication application) {
        BgxtBrxx sample = findPendingSample(application.getApplicationNo());
        boolean isNew = sample == null;
        if (isNew) {
            sample = new BgxtBrxx();
        }
        sample.setBrbh(firstNonBlank(application.getPatientId(), application.getIdNumber(),
            application.getOutpatientNo(), application.getInpatientNo()));
        sample.setBrxm(application.getPatientName());
        sample.setBrxb(resolveSex(application.getGender()));
        sample.setBrnl(application.getAge());
        sample.setNllx(String.valueOf(resolveAgeUnit(application.getAge())));
        sample.setBrlb(resolvePatientType(application.getVisitType()));
        sample.setSyqk(0);
        sample.setBbzl(null);
        sample.setYbzt(0);
        sample.setJyrq(application.getApplicationTime());
        sample.setSfbz(0);
        sample.setLczd(application.getPrimaryDiagnosis());
        sample.setZjhm(application.getIdNumber());
        sample.setLxfs(application.getPhone());
        sample.setBgmc("");
        sample.setBgbh(application.getApplicationNo());
        if (isNew) {
            brxxMapper.insert(sample);
        } else {
            brxxMapper.updateById(sample);
        }

        if (isNew && sample.getBrlb() == 2) {
            BgxtInpatientApplication inpatient = new BgxtInpatientApplication();
            inpatient.setApplicationNo(application.getApplicationNo());
            inpatient.setSampleId(sample.getBrxxId());
            inpatient.setPatientId(application.getInpatientNo());
            inpatient.setVisitNo(firstNonBlank(application.getInpatientNo(), application.getIdNumber()));
            inpatient.setPatientName(application.getPatientName());
            inpatient.setGender(application.getGender());
            inpatient.setAge(application.getAge());
            inpatient.setIdCard(application.getIdNumber());
            inpatient.setApplicationTime(application.getApplicationTime());
            inpatient.setInvalidFlag(0);
            inpatient.setSampleStatus(0);
            inpatient.setCreatedAt(LocalDateTime.now());
            inpatient.setUpdatedAt(LocalDateTime.now());
            inpatientApplicationMapper.insert(inpatient);
        }
    }

    private void updatePendingSample(String originalApplicationNo, BgxtPatientApplication application) {
        BgxtBrxx sample = findPendingSample(originalApplicationNo);
        if (sample == null) {
            return;
        }
        sample.setBrbh(firstNonBlank(application.getPatientId(), application.getIdNumber(),
            application.getOutpatientNo(), application.getInpatientNo()));
        sample.setBrxm(application.getPatientName());
        sample.setBrxb(resolveSex(application.getGender()));
        sample.setBrnl(application.getAge());
        sample.setNllx(String.valueOf(resolveAgeUnit(application.getAge())));
        sample.setBrlb(resolvePatientType(application.getVisitType()));
        sample.setLczd(application.getPrimaryDiagnosis());
        sample.setZjhm(application.getIdNumber());
        sample.setLxfs(application.getPhone());
        sample.setBgbh(application.getApplicationNo());
        brxxMapper.updateById(sample);

        inpatientApplicationMapper.delete(
            new QueryWrapper<BgxtInpatientApplication>().eq("application_no", originalApplicationNo)
        );
        if (sample.getBrlb() == 2) {
            BgxtInpatientApplication inpatient = new BgxtInpatientApplication();
            inpatient.setApplicationNo(application.getApplicationNo());
            inpatient.setSampleId(sample.getBrxxId());
            inpatient.setPatientId(application.getInpatientNo());
            inpatient.setVisitNo(firstNonBlank(application.getInpatientNo(), application.getIdNumber()));
            inpatient.setPatientName(application.getPatientName());
            inpatient.setGender(application.getGender());
            inpatient.setAge(application.getAge());
            inpatient.setIdCard(application.getIdNumber());
            inpatient.setApplicationTime(application.getApplicationTime());
            inpatient.setInvalidFlag(0);
            inpatient.setSampleStatus(0);
            inpatient.setCreatedAt(LocalDateTime.now());
            inpatient.setUpdatedAt(LocalDateTime.now());
            inpatientApplicationMapper.insert(inpatient);
        }
    }

    private void refreshPendingSampleItems(Long applicationId) {
        BgxtPatientApplication application = applicationMapper.selectById(applicationId);
        if (application == null) {
            return;
        }
        BgxtBrxx sample = findPendingSample(application.getApplicationNo());
        if (sample == null || (sample.getBrxxTmh() != null && !sample.getBrxxTmh().trim().isEmpty())) {
            return;
        }
        List<Map<String, Object>> items = applicationMapper.selectApplicationItems(applicationId);
        String projectNames = items.stream()
            .map(item -> string(item.get("projectName")))
            .filter(Objects::nonNull)
            .collect(Collectors.joining("、"));
        sample.setBgmc(projectNames);
        if (!items.isEmpty()) {
            String specimenType = string(items.get(0).get("specimenType"));
            sample.setBbzl(resolveSpecimenCode(specimenType));
        }
        brxxMapper.updateById(sample);
    }

    private BgxtBrxx findPendingSample(String applicationNo) {
        if (applicationNo == null || applicationNo.trim().isEmpty()) {
            return null;
        }
        return brxxMapper.selectOne(new QueryWrapper<BgxtBrxx>()
            .eq("bgbh", applicationNo)
            .orderByDesc("brxx_id")
            .last("LIMIT 1"));
    }

    private Integer resolveSex(String gender) {
        if ("男".equals(gender) || "1".equals(gender) || "M".equalsIgnoreCase(gender)) return 1;
        if ("女".equals(gender) || "2".equals(gender) || "F".equalsIgnoreCase(gender)) return 2;
        return null;
    }

    private int resolveAgeUnit(String age) {
        if (age != null && age.contains("月")) return 2;
        if (age != null && age.contains("天")) return 3;
        return 1;
    }

    private int resolvePatientType(String visitType) {
        return visitType != null && visitType.contains("住院") ? 2 : 1;
    }

    private Integer resolveSpecimenCode(String specimenType) {
        if (specimenType == null || specimenType.trim().isEmpty()) return 1;
        List<Integer> codes = jdbcTemplate.queryForList(
            "SELECT bm FROM sys_bbzl_dict WHERE bmsm = ? LIMIT 1",
            Integer.class,
            specimenType
        );
        return codes.isEmpty() ? 1 : codes.get(0);
    }

    private String firstNonBlank(String... values) {
        for (String value : values) {
            if (value != null && !value.trim().isEmpty()) return value;
        }
        return null;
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

    private Long longValue(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (Exception ignored) {
            return null;
        }
    }

    private Integer integer(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Number) {
            return ((Number) value).intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(value));
        } catch (Exception ignored) {
            return null;
        }
    }

    private BigDecimal decimal(Object value) {
        if (value == null || String.valueOf(value).trim().isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(String.valueOf(value));
        } catch (Exception ignored) {
            return null;
        }
    }

    private LocalDate parseDate(Object value) {
        if (value == null || String.valueOf(value).trim().isEmpty()) {
            return null;
        }
        try {
            return LocalDate.parse(String.valueOf(value).trim(), DATE_FORMATTER);
        } catch (Exception ignored) {
            return null;
        }
    }
}
