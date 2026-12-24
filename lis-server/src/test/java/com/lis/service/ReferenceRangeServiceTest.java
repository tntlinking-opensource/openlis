package com.lis.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ReferenceRangeServiceTest {

    @Mock
    private JdbcTemplate jdbcTemplate;

    @InjectMocks
    private ReferenceRangeService service;

    @Test
    void selectsMatchedSexAndAgeRuleBeforeDefaultRule() {
        when(jdbcTemplate.queryForList(anyString(), eq(16), eq(2585))).thenReturn(List.of(
            row(1, 16, 2585, 0, 0, null, null, null, "DEFAULT", "1", "5"),
            row(2, 16, 2585, 2, 1, "1", "18", "100", "FEMALE", "2", "6")
        ));

        Map<String, Object> result = service.resolve(16, 2585, "54", "1", 2);

        assertEquals(2, result.get("id"));
        assertEquals("FEMALE", result.get("ckz"));
    }

    @Test
    void fallsBackToDefaultRuleWhenAgeDoesNotMatch() {
        when(jdbcTemplate.queryForList(anyString(), eq(16), eq(2585))).thenReturn(List.of(
            row(1, 16, 2585, 0, 0, null, null, null, "DEFAULT", "1", "5"),
            row(2, 16, 2585, 2, 1, "1", "18", "20", "YOUNG", "2", "6")
        ));

        Map<String, Object> result = service.resolve(16, 2585, "54", "1", 2);

        assertEquals(1, result.get("id"));
        assertEquals("DEFAULT", result.get("ckz"));
    }

    @Test
    void fallsBackToDefaultRuleWhenSexDoesNotMatch() {
        when(jdbcTemplate.queryForList(anyString(), eq(16), eq(2585))).thenReturn(List.of(
            row(1, 16, 2585, 0, 0, null, null, null, "DEFAULT", "1", "5"),
            row(2, 16, 2585, 2, 0, null, null, null, "FEMALE", "2", "6")
        ));

        Map<String, Object> result = service.resolve(16, 2585, "54", "1", 1);

        assertEquals(1, result.get("id"));
    }

    @Test
    void ignoresReferenceRuleBelongingToAnotherInstrument() {
        when(jdbcTemplate.queryForList(anyString(), eq(16), eq(2585))).thenReturn(List.of(
            row(1, 16, 2586, 0, 0, null, null, null, "OTHER", "1", "5")
        ));

        assertNull(service.resolve(16, 2585, "54", "1", 2));
    }

    @Test
    void exactInstrumentDefaultTakesPrecedenceOverUnscopedDemographicRule() {
        when(jdbcTemplate.queryForList(anyString(), eq(16), eq(2585))).thenReturn(List.of(
            row(1, 16, 0, 2, 1, "1", "18", "100", "GLOBAL", "2", "6"),
            row(2, 16, 2585, 0, 0, null, null, null, "INSTRUMENT", "3", "7")
        ));

        Map<String, Object> result = service.resolve(16, 2585, "54", "1", 2);

        assertEquals(2, result.get("id"));
        assertEquals("INSTRUMENT", result.get("ckz"));
    }

    @Test
    void matchesAgeRuleUsingMonthUnit() {
        when(jdbcTemplate.queryForList(anyString(), eq(16), eq(2585))).thenReturn(List.of(
            row(1, 16, 2585, 0, 1, "2", "0", "24", "INFANT", "1", "5")
        ));

        Map<String, Object> result = service.resolve(16, 2585, "18", "2", 1);

        assertEquals(1, result.get("id"));
    }

    @Test
    void zeroHighLimitStillProducesHighFlag() {
        Map<String, Object> range = new LinkedHashMap<>();
        range.put("ckzdx", BigDecimal.valueOf(-1));
        range.put("ckzgx", BigDecimal.ZERO);

        assertEquals("H", service.computeHighLowFlag("0.1", range));
        assertEquals("L", service.computeHighLowFlag("-1.1", range));
        assertEquals("", service.computeHighLowFlag("0", range));
    }

    @Test
    void noMatchedReferenceProducesNoRangeAndNoFlag() {
        when(jdbcTemplate.queryForList(anyString(), eq(16), eq(2585))).thenReturn(new ArrayList<>());

        Map<String, Object> result = service.resolve(16, 2585, "54", "1", 2);

        assertNull(result);
        assertEquals("", service.computeHighLowFlag("999", result));
    }

    private Map<String, Object> row(int id, int xmid, int instrumentId, int sex, int ageSpecific,
                                    String ageUnit, String ageStart, String ageEnd,
                                    String display, String low, String high) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("id", id);
        row.put("xmid", xmid);
        row.put("sb_djid", instrumentId);
        row.put("brxb", sex);
        row.put("nlsgbz", ageSpecific);
        row.put("nllx", ageUnit);
        row.put("nlsx", ageStart == null ? null : new BigDecimal(ageStart));
        row.put("nlxx", ageEnd == null ? null : new BigDecimal(ageEnd));
        row.put("ckz", display);
        row.put("ckzdx", new BigDecimal(low));
        row.put("ckzgx", new BigDecimal(high));
        row.put("bjzdx", null);
        row.put("bjzgx", null);
        return row;
    }
}
