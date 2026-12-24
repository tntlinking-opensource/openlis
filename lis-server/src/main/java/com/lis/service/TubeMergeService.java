package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.BgxtBrxx;
import com.lis.entity.BgxtPatientApplication;
import com.lis.mapper.BgxtBrxxMapper;
import com.lis.mapper.BgxtPatientApplicationMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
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
public class TubeMergeService {

    private static final DateTimeFormatter BARCODE_DATE = DateTimeFormatter.ofPattern("yyyyMMdd");

    @Autowired
    private BgxtBrxxMapper brxxMapper;

    @Autowired
    private BgxtPatientApplicationMapper applicationMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public List<Map<String, Object>> generateByTubeRules(Integer sampleId, String collectorCode) {
        return generateByTubeRules(sampleId, collectorCode, Collections.emptyList());
    }

    @Transactional
    public List<Map<String, Object>> generateByTubeRules(
            Integer sampleId,
            String collectorCode,
            List<Long> selectedItemIds) {
        return generateByTubeRules(sampleId, collectorCode, selectedItemIds, true);
    }

    @Transactional
    public List<Map<String, Object>> generateByTubeRules(
            Integer sampleId,
            String collectorCode,
            List<Long> selectedItemIds,
            boolean sampled) {
        BgxtBrxx baseSample = brxxMapper.selectById(sampleId);
        if (baseSample == null) {
            throw new IllegalArgumentException("待采样标本不存在");
        }
        if (baseSample.getBrxxTmh() != null && !baseSample.getBrxxTmh().trim().isEmpty()
                && (selectedItemIds == null || selectedItemIds.isEmpty())) {
            return queryGeneratedTubes(baseSample.getBgbh());
        }

        BgxtPatientApplication application = findApplication(baseSample.getBgbh());
        if (application == null) {
            // 兼容旧样本：没有关联患者申请单时，直接使用样本自身的项目和标本类型。
            String barcode = generateBarcode(baseSample.getBrlb());
            baseSample.setBrxxTmh(barcode);
            baseSample.setSyh(barcode);
            baseSample.setYbzt(1);
            baseSample.setCzy(collectorCode);
            baseSample.setCzrq(LocalDateTime.now());
            brxxMapper.updateById(baseSample);
            return Collections.singletonList(singleTubeResult(
                baseSample.getBrxxId(),
                barcode,
                baseSample.getBbzl() == null ? "默认管" : String.valueOf(baseSample.getBbzl()),
                baseSample.getBgmc()
            ));
        }

        List<Map<String, Object>> items = queryApplicationItems(application.getId());
        if (items.isEmpty()) {
            throw new IllegalArgumentException("申请单没有可采样项目");
        }
        if (selectedItemIds != null && !selectedItemIds.isEmpty()) {
            Set<Long> selectedIds = new HashSet<>(selectedItemIds);
            items = items.stream()
                .filter(item -> selectedIds.contains(longValue(item.get("itemId"))))
                .filter(item -> !"1".equals(String.valueOf(item.get("printBarcode"))))
                .collect(Collectors.toList());
            if (items.isEmpty()) {
                throw new IllegalArgumentException("没有可采样的申请项目");
            }
        } else {
            items = items.stream()
                .filter(item -> !"1".equals(String.valueOf(item.get("printBarcode"))))
                .collect(Collectors.toList());
        }

        Map<String, List<Map<String, Object>>> groups = new LinkedHashMap<>();
        for (Map<String, Object> item : items) {
            Object tubeId = item.get("tubeId");
            String key = tubeId == null
                ? "SINGLE:" + item.get("itemId")
                : "TUBE:" + tubeId;
            groups.computeIfAbsent(key, ignored -> new ArrayList<>()).add(item);
        }

        List<Map<String, Object>> generated = new ArrayList<>();
        int index = 0;
        for (Map.Entry<String, List<Map<String, Object>>> entry : groups.entrySet()) {
            List<Map<String, Object>> groupItems = entry.getValue();
            BgxtBrxx target = cloneSample(baseSample);
            String barcode = generateBarcode(baseSample.getBrlb());
            Map<String, Object> first = groupItems.get(0);
            String projectNames = groupItems.stream()
                .map(item -> string(item.get("projectName")))
                .filter(Objects::nonNull)
                .collect(Collectors.joining("、"));
            Integer specimenCode = resolveSpecimenCode(first.get("specimenType"));

            target.setBrxxTmh(barcode);
            target.setSyh(barcode);
            target.setBgmc(projectNames);
            target.setBbzl(specimenCode);
            target.setYbzt(sampled ? 1 : 0);
            target.setCzy(collectorCode);
            target.setCzrq(LocalDateTime.now());
            if (target.getJyrq() == null) {
                target.setJyrq(LocalDateTime.now());
            }

            target.setBrxxId(null);
            brxxMapper.insert(target);

            generated.add(singleTubeResult(
                target.getBrxxId(),
                barcode,
                string(first.get("containerName")),
                projectNames
            ));
            index++;
        }

        for (Map<String, Object> item : items) {
            jdbcTemplate.update(
                "UPDATE bgxt_patient_application_item SET print_barcode = 1, status_code = '已采样' WHERE id = ?",
                item.get("itemId")
            );
        }
        List<Map<String, Object>> remainingItems = queryApplicationItems(application.getId()).stream()
            .filter(item -> !"1".equals(String.valueOf(item.get("printBarcode"))))
            .collect(Collectors.toList());
        if (remainingItems.isEmpty()) {
            jdbcTemplate.update(
                "UPDATE bgxt_inpatient_application SET sample_id = ?, barcode_no = ?, sample_status = ?, updated_at = NOW() " +
                    "WHERE application_no = ?",
                generated.isEmpty() ? null : generated.get(0).get("sampleId"),
                generated.isEmpty() ? null : generated.get(0).get("barcode"),
                sampled ? 1 : 0,
                application.getApplicationNo()
            );
            if (baseSample.getBrxxTmh() == null || baseSample.getBrxxTmh().trim().isEmpty()) {
                brxxMapper.deleteById(baseSample.getBrxxId());
            }
        } else {
            String remainingNames = remainingItems.stream()
                .map(item -> string(item.get("projectName")))
                .filter(Objects::nonNull)
                .collect(Collectors.joining("、"));
            baseSample.setBgmc(remainingNames);
            brxxMapper.updateById(baseSample);
        }
        jdbcTemplate.update(
            "UPDATE bgxt_patient_application SET status = ?, updated_at = NOW() WHERE id = ?",
            sampled && remainingItems.isEmpty() ? 1 : 0,
            application.getId()
        );
        return generated;
    }

    private BgxtPatientApplication findApplication(String applicationNo) {
        if (applicationNo == null || applicationNo.trim().isEmpty()) {
            return null;
        }
        return applicationMapper.selectOne(new QueryWrapper<BgxtPatientApplication>()
            .eq("application_no", applicationNo)
            .last("LIMIT 1"));
    }

    private List<Map<String, Object>> queryApplicationItems(Long applicationId) {
        return jdbcTemplate.queryForList(
            "SELECT i.id AS itemId, i.combo_id AS comboId, i.project_name AS projectName, " +
                "i.specimen_type AS specimenType, i.print_barcode AS printBarcode, gz.xlbh AS tubeId, " +
                "COALESCE(m.xlmc, CONCAT('管型', gz.xlbh), '默认管') AS containerName " +
                "FROM bgxt_patient_application_item i " +
                "LEFT JOIN gzsz_zhxm gz ON i.combo_id = gz.zhid " +
                "LEFT JOIN gzsz_mx m ON gz.xlbh = m.xlbh " +
                "WHERE i.application_id = ? " +
                "ORDER BY COALESCE(gz.xlbh, 999999), i.id",
            applicationId
        );
    }

    private List<Map<String, Object>> queryGeneratedTubes(String applicationNo) {
        if (applicationNo == null || applicationNo.trim().isEmpty()) {
            return Collections.emptyList();
        }
        return jdbcTemplate.queryForList(
            "SELECT brxx_id AS sampleId, brxx_tmh AS barcode, bgmc AS projectName " +
                "FROM bgxt_brxx WHERE bgbh = ? AND brxx_tmh IS NOT NULL ORDER BY brxx_id",
            applicationNo
        );
    }

    private BgxtBrxx cloneSample(BgxtBrxx source) {
        BgxtBrxx clone = new BgxtBrxx();
        clone.setBrbh(source.getBrbh());
        clone.setBrxm(source.getBrxm());
        clone.setBrxb(source.getBrxb());
        clone.setBrnl(source.getBrnl());
        clone.setNllx(source.getNllx());
        clone.setBrlb(source.getBrlb());
        clone.setSyqk(source.getSyqk());
        clone.setKsdm(source.getKsdm());
        clone.setBrch(source.getBrch());
        clone.setJyrq(source.getJyrq());
        clone.setLczd(source.getLczd());
        clone.setSjys(source.getSjys());
        clone.setZjhm(source.getZjhm());
        clone.setLxfs(source.getLxfs());
        clone.setBgbh(source.getBgbh());
        clone.setSfbz(0);
        return clone;
    }

    private Integer resolveSpecimenCode(Object specimenType) {
        String value = string(specimenType);
        if (value == null) {
            return 1;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException ignored) {
        }
        List<Integer> result = jdbcTemplate.queryForList(
            "SELECT bm FROM sys_bbzl_dict WHERE bmsm = ? LIMIT 1",
            Integer.class,
            value
        );
        return result.isEmpty() ? 1 : result.get(0);
    }

    private String generateBarcode(Integer patientType) {
        String datePart = LocalDate.now().format(BARCODE_DATE);
        String prefix = patientType != null && patientType == 2 ? "ZY" : "MZ";
        List<Integer> maxValues = jdbcTemplate.queryForList(
            "SELECT IFNULL(MAX(CAST(SUBSTRING(brxx_tmh, LENGTH(?) + 9, 4) AS UNSIGNED)), 0) " +
                "FROM bgxt_brxx WHERE brxx_tmh LIKE CONCAT(?, ?, '%')",
            Integer.class,
            prefix,
            prefix,
            datePart
        );
        Integer max = maxValues.isEmpty() ? null : maxValues.get(0);
        int next = (max == null ? 0 : max) + 1;
        return prefix + datePart + String.format("%04d", next);
    }

    private Map<String, Object> singleTubeResult(
            Integer sampleId, String barcode, String containerName, String projectName) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("sampleId", sampleId);
        result.put("barcode", barcode);
        result.put("containerName", containerName);
        result.put("projectName", projectName);
        return result;
    }

    private String string(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private Long longValue(Object value) {
        if (value instanceof Number) {
            return ((Number) value).longValue();
        }
        try {
            return value == null ? null : Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }
}
