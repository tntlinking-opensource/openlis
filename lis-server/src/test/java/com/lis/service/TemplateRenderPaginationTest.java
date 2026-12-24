package com.lis.service;

import org.junit.jupiter.api.Test;

import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TemplateRenderPaginationTest {

    private final TemplateRenderService service = new TemplateRenderService();

    @Test
    void keepsComboHeaderWithItsFirstItemAtColumnBoundary() throws Exception {
        Map<String, Object> component = new LinkedHashMap<>();
        component.put("fontSize", 11);
        component.put("width", 773);

        List<Map<String, Object>> columns = List.of(
            Map.of("key", "name", "width", 120),
            Map.of("key", "result", "width", 30),
            Map.of("key", "reference", "width", 60)
        );
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int index = 0; index < 5; index++) {
            rows.add(row("Combo A"));
        }
        rows.add(row("Combo B"));

        Method method = TemplateRenderService.class.getDeclaredMethod(
            "takeRowsWithinHeight",
            List.class,
            int.class,
            Map.class,
            List.class,
            int.class,
            boolean.class
        );
        method.setAccessible(true);

        int leftEnd = (int) method.invoke(service, rows, 0, component, columns, 128, true);

        assertEquals(5, leftEnd);
        assertEquals("Combo B", rows.get(leftEnd).get("comboName"));
    }

    @Test
    void carriesComboNameForwardForContinuationRows() throws Exception {
        Map<String, Object> reportData = new LinkedHashMap<>();
        reportData.put("results", List.of(row("Combo A"), row("")));

        Method method = TemplateRenderService.class.getDeclaredMethod(
            "getResultsWithForwardFilledComboNames",
            Map.class
        );
        method.setAccessible(true);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> rows = (List<Map<String, Object>>) method.invoke(service, reportData);

        assertEquals("Combo A", rows.get(1).get("comboName"));
    }

    @Test
    void rendersComboNameOnlyOnceWhenComboContinuesInRightColumn() throws Exception {
        Map<String, Object> component = new LinkedHashMap<>();
        component.put("fontSize", 11);
        component.put("width", 773);
        component.put("columns", List.of(
            Map.of("key", "name", "label", "Item", "width", 120)
        ));

        Map<String, Object> reportData = new LinkedHashMap<>();
        reportData.put("results", List.of(row("Combo A"), row("Combo A"), row("Combo A")));
        reportData.put("doubleColumnLeftSize", 1);
        reportData.put("resultOffset", 0);
        reportData.put("doubleColumnInitialCombo", "");

        Method method = TemplateRenderService.class.getDeclaredMethod(
            "renderDoubleColumnResultTableGroupedFromComponents",
            Map.class,
            Map.class
        );
        method.setAccessible(true);

        String html = (String) method.invoke(service, reportData, component);

        assertEquals(1, html.split("Combo A", -1).length - 1);
    }

    private Map<String, Object> row(String comboName) {
        Map<String, Object> row = new LinkedHashMap<>();
        row.put("comboName", comboName);
        row.put("xmzwmc", "Test item");
        row.put("jyjg", "1.0");
        row.put("ckz", "0-2");
        return row;
    }
}
