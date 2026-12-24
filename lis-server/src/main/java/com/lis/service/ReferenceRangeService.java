package com.lis.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

@Service
public class ReferenceRangeService {

    private static final BigDecimal MONTHS_PER_YEAR = BigDecimal.valueOf(12);
    private static final BigDecimal DAYS_PER_MONTH = BigDecimal.valueOf(30.4375);
    private static final BigDecimal HOURS_PER_MONTH = BigDecimal.valueOf(730.5);

    @Autowired
    private JdbcTemplate jdbcTemplate;

    public Map<String, Object> resolve(Integer brxxId, Integer xmid, Integer sbDjid) {
        if (xmid == null) {
            return null;
        }
        PatientContext patient = loadPatient(brxxId);
        return resolve(xmid, sbDjid, patient == null ? null : patient.age,
            patient == null ? null : patient.ageUnit, patient == null ? null : patient.sex);
    }

    public Map<String, Object> resolve(Integer xmid, Integer sbDjid, String ageValue,
                                       String ageUnit, Integer sex) {
        if (xmid == null) {
            return null;
        }

        String sql = "SELECT id, xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid, " +
            "COALESCE(brxb, 0) AS brxb, COALESCE(nlsgbz, 0) AS nlsgbz, " +
            "nllx, nlsx, nlxx FROM sys_xmckz WHERE xmid = ? AND " +
            (sbDjid == null
                ? "(sb_djid IS NULL OR sb_djid = 0)"
                : "(sb_djid = ? OR sb_djid IS NULL OR sb_djid = 0)") +
            " ORDER BY id";

        List<Map<String, Object>> rows = sbDjid == null
            ? jdbcTemplate.queryForList(sql, xmid)
            : jdbcTemplate.queryForList(sql, xmid, sbDjid);

        BigDecimal patientAgeMonths = toMonths(ageValue, ageUnit);
        List<Candidate> exactCandidates = new ArrayList<>();
        List<Candidate> defaultCandidates = new ArrayList<>();

        for (Map<String, Object> row : rows) {
            if (!hasRange(row)) {
                continue;
            }
            Candidate candidate = toCandidate(row, sbDjid, patientAgeMonths, sex);
            if (candidate == null) {
                continue;
            }
            if (candidate.exactInstrument) {
                exactCandidates.add(candidate);
            } else {
                defaultCandidates.add(candidate);
            }
        }

        Candidate selected = select(exactCandidates);
        if (selected == null) {
            selected = select(defaultCandidates);
        }
        return selected == null ? null : resultMap(selected.row);
    }

    public String computeHighLowFlag(String resultValue, Map<String, Object> range) {
        if (range == null || !StringUtils.hasText(resultValue)) {
            return "";
        }
        BigDecimal value = toDecimal(resultValue);
        if (value == null) {
            return "";
        }
        BigDecimal high = toDecimal(range.get("ckzgx"));
        BigDecimal low = toDecimal(range.get("ckzdx"));
        if (high != null && value.compareTo(high) > 0) {
            return "H";
        }
        if (low != null && value.compareTo(low) < 0) {
            return "L";
        }
        return "";
    }

    private PatientContext loadPatient(Integer brxxId) {
        if (brxxId == null) {
            return null;
        }
        List<Map<String, Object>> rows = jdbcTemplate.queryForList(
            "SELECT brnl, nllx, brxb FROM bgxt_brxx WHERE brxx_id = ? LIMIT 1",
            brxxId
        );
        if (rows.isEmpty()) {
            return null;
        }
        Map<String, Object> row = rows.get(0);
        return new PatientContext(text(row.get("brnl")), text(row.get("nllx")),
            toSex(row.get("brxb")));
    }

    private Candidate toCandidate(Map<String, Object> row, Integer requestedInstrument,
                                  BigDecimal patientAgeMonths, Integer patientSex) {
        Integer rowInstrument = toInteger(row.get("sb_djid"));
        boolean exactInstrument = requestedInstrument != null && requestedInstrument.equals(rowInstrument);
        boolean unscopedInstrument = rowInstrument == null || rowInstrument == 0;
        if (requestedInstrument != null && !exactInstrument && !unscopedInstrument) {
            return null;
        }

        int sexRule = toInt(row.get("brxb"), 0);
        boolean sexSpecific = sexRule == 1 || sexRule == 2;
        if (sexSpecific && (patientSex == null || !patientSex.equals(sexRule))) {
            return null;
        }

        boolean ageSpecific = toInt(row.get("nlsgbz"), 0) == 1;
        if (ageSpecific && !matchesAge(row, patientAgeMonths)) {
            return null;
        }

        Candidate candidate = new Candidate();
        candidate.row = row;
        candidate.exactInstrument = exactInstrument;
        candidate.sexSpecific = sexSpecific;
        candidate.ageSpecific = ageSpecific;
        candidate.specificity = (sexSpecific ? 2 : 0) + (ageSpecific ? 1 : 0);
        candidate.ageSpan = ageSpan(row);
        candidate.id = toInt(row.get("id"), Integer.MAX_VALUE);
        return candidate;
    }

    private boolean matchesAge(Map<String, Object> row, BigDecimal patientAgeMonths) {
        if (patientAgeMonths == null) {
            return false;
        }
        String unit = text(row.get("nllx"));
        BigDecimal start = toMonths(row.get("nlsx"), unit);
        BigDecimal end = toMonths(row.get("nlxx"), unit);
        if (start == null && end == null) {
            return false;
        }
        if (start != null && end != null && start.compareTo(end) > 0) {
            return false;
        }
        if (start != null && patientAgeMonths.compareTo(start) < 0) {
            return false;
        }
        return end == null || patientAgeMonths.compareTo(end) <= 0;
    }

    private BigDecimal ageSpan(Map<String, Object> row) {
        String unit = text(row.get("nllx"));
        BigDecimal start = toMonths(row.get("nlsx"), unit);
        BigDecimal end = toMonths(row.get("nlxx"), unit);
        if (start == null || end == null) {
            return new BigDecimal("999999");
        }
        return end.subtract(start).abs();
    }

    private Candidate select(List<Candidate> candidates) {
        if (candidates.isEmpty()) {
            return null;
        }
        List<Candidate> specific = new ArrayList<>();
        List<Candidate> general = new ArrayList<>();
        for (Candidate candidate : candidates) {
            if (candidate.specificity > 0) {
                specific.add(candidate);
            } else {
                general.add(candidate);
            }
        }
        if (!specific.isEmpty()) {
            specific.sort(Comparator.comparingInt((Candidate c) -> c.specificity).reversed()
                .thenComparing(Candidate::ageSpanForSort)
                .thenComparingInt(c -> c.id));
            return specific.get(0);
        }
        general.sort(Comparator.comparingInt(c -> c.id));
        return general.get(0);
    }

    private boolean hasRange(Map<String, Object> row) {
        return StringUtils.hasText(text(row.get("ckz"))) ||
            toDecimal(row.get("ckzgx")) != null ||
            toDecimal(row.get("ckzdx")) != null;
    }

    private Map<String, Object> resultMap(Map<String, Object> row) {
        Map<String, Object> result = new LinkedHashMap<>();
        result.put("id", row.get("id"));
        result.put("sb_djid", row.get("sb_djid"));
        result.put("brxb", row.get("brxb"));
        result.put("nlsgbz", row.get("nlsgbz"));
        result.put("nllx", row.get("nllx"));
        result.put("nlsx", row.get("nlsx"));
        result.put("nlxx", row.get("nlxx"));
        BigDecimal high = toDecimal(row.get("ckzgx"));
        BigDecimal low = toDecimal(row.get("ckzdx"));
        String display = text(row.get("ckz"));
        if (!StringUtils.hasText(display) && (high != null || low != null)) {
            display = (low == null ? "" : low.toPlainString()) + "-" +
                (high == null ? "" : high.toPlainString());
        }
        result.put("ckz", display);
        result.put("ckzgx", high);
        result.put("ckzdx", low);
        result.put("bjzgx", toDecimal(row.get("bjzgx")));
        result.put("bjzdx", toDecimal(row.get("bjzdx")));
        return result;
    }

    private BigDecimal toMonths(Object value, String unit) {
        BigDecimal numeric = toDecimal(value);
        if (numeric == null) {
            return null;
        }
        String normalized = normalizeAgeUnit(unit);
        if ("day".equals(normalized)) {
            return numeric.divide(DAYS_PER_MONTH, 6, RoundingMode.HALF_UP);
        }
        if ("hour".equals(normalized)) {
            return numeric.divide(HOURS_PER_MONTH, 6, RoundingMode.HALF_UP);
        }
        if ("year".equals(normalized)) {
            return numeric.multiply(MONTHS_PER_YEAR);
        }
        return numeric;
    }

    private String normalizeAgeUnit(String unit) {
        String value = text(unit).toLowerCase(Locale.ROOT);
        if (value.isEmpty() || "1".equals(value) || "y".equals(value) || "year".equals(value)
            || "years".equals(value) || "岁".equals(value) || "年".equals(value)
            || "周岁".equals(value)) {
            return "year";
        }
        if ("2".equals(value) || "m".equals(value) || "month".equals(value)
            || "months".equals(value) || "月".equals(value)) {
            return "month";
        }
        if ("3".equals(value) || "d".equals(value) || "day".equals(value)
            || "days".equals(value) || "天".equals(value) || "日".equals(value)) {
            return "day";
        }
        if ("4".equals(value) || "h".equals(value) || "hour".equals(value)
            || "hours".equals(value) || "小时".equals(value) || "时".equals(value)) {
            return "hour";
        }
        return "year";
    }

    private BigDecimal toDecimal(Object value) {
        if (value == null) {
            return null;
        }
        String text = String.valueOf(value).trim();
        if (text.isEmpty()) {
            return null;
        }
        try {
            return new BigDecimal(text);
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Integer toInteger(Object value) {
        if (value == null) {
            return null;
        }
        if (value instanceof Boolean) {
            return ((Boolean) value) ? 1 : 0;
        }
        try {
            return Integer.valueOf(String.valueOf(value));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Integer toSex(Object value) {
        String raw = text(value);
        if ("男".equals(raw) || "M".equalsIgnoreCase(raw) || "MALE".equalsIgnoreCase(raw)) {
            return 1;
        }
        if ("女".equals(raw) || "F".equalsIgnoreCase(raw) || "FEMALE".equalsIgnoreCase(raw)) {
            return 2;
        }
        return toInteger(value);
    }

    private int toInt(Object value, int defaultValue) {
        Integer parsed = toInteger(value);
        return parsed == null ? defaultValue : parsed;
    }

    private String text(Object value) {
        return value == null ? "" : String.valueOf(value).trim();
    }

    private static class Candidate {
        private Map<String, Object> row;
        private boolean exactInstrument;
        private boolean sexSpecific;
        private boolean ageSpecific;
        private int specificity;
        private BigDecimal ageSpan;
        private int id;

        private BigDecimal ageSpanForSort() {
            return ageSpan;
        }
    }

    private static class PatientContext {
        private final String age;
        private final String ageUnit;
        private final Integer sex;

        private PatientContext(String age, String ageUnit, Integer sex) {
            this.age = age;
            this.ageUnit = ageUnit;
            this.sex = sex;
        }
    }
}
