package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.PatientApplicationService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/patient-application", "/api/patient-application"})
@Slf4j
public class PatientApplicationController {

    @Autowired
    private PatientApplicationService patientApplicationService;

    @GetMapping("/list")
    public ResponseEntity<List<Map<String, Object>>> list(@RequestParam Map<String, Object> query) {
        return ResponseEntity.ok(patientApplicationService.list(query));
    }

    @OperationLog(value = "保存患者申请单", module = "患者申请单")
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> save(@RequestBody Map<String, Object> data) {
        return execute(() -> patientApplicationService.save(data));
    }

    @OperationLog(value = "删除患者申请单", module = "患者申请单")
    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable("id") Long id) {
        return execute(() -> patientApplicationService.delete(id));
    }

    @GetMapping("/{applicationId}/items")
    public ResponseEntity<List<Map<String, Object>>> items(@PathVariable("applicationId") Long applicationId) {
        return ResponseEntity.ok(patientApplicationService.items(applicationId));
    }

    @OperationLog(value = "添加申请单项目", module = "患者申请单")
    @PostMapping("/{applicationId}/items")
    public ResponseEntity<Map<String, Object>> addItems(
            @PathVariable("applicationId") Long applicationId,
            @RequestBody Map<String, Object> payload) {
        return execute(() -> patientApplicationService.addItems(
            applicationId,
            parseIds(payload.get("comboIds"))
        ));
    }

    @OperationLog(value = "删除申请单项目", module = "患者申请单")
    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Map<String, Object>> deleteItem(@PathVariable("itemId") Long itemId) {
        return execute(() -> patientApplicationService.deleteItem(itemId));
    }

    @OperationLog(value = "修改待打印条码状态", module = "患者申请单")
    @PutMapping("/items/{itemId}/print-barcode")
    public ResponseEntity<Map<String, Object>> togglePrintBarcode(
            @PathVariable("itemId") Long itemId,
            @RequestBody Map<String, Object> payload) {
        Integer enabled = payload.get("enabled") instanceof Number
            ? ((Number) payload.get("enabled")).intValue()
            : Boolean.TRUE.equals(payload.get("enabled")) ? 1 : 0;
        return execute(() -> patientApplicationService.togglePrintBarcode(itemId, enabled));
    }

    @GetMapping("/combos")
    public ResponseEntity<List<Map<String, Object>>> combos(
            @RequestParam(value = "applicationId", required = false) Long applicationId,
            @RequestParam(value = "category", required = false) String category,
            @RequestParam(value = "keyword", required = false) String keyword) {
        return ResponseEntity.ok(patientApplicationService.availableCombos(applicationId, category, keyword));
    }

    @GetMapping("/combo-categories")
    public ResponseEntity<List<Map<String, Object>>> comboCategories() {
        return ResponseEntity.ok(patientApplicationService.comboCategories());
    }

    @SuppressWarnings("unchecked")
    private List<Integer> parseIds(Object value) {
        if (!(value instanceof List)) {
            return java.util.Collections.emptyList();
        }
        return ((List<Object>) value).stream()
            .map(item -> item instanceof Number
                ? ((Number) item).intValue()
                : Integer.parseInt(String.valueOf(item)))
            .collect(java.util.stream.Collectors.toList());
    }

    private ResponseEntity<Map<String, Object>> execute(ServiceCall call) {
        try {
            return ResponseEntity.ok(call.get());
        } catch (IllegalArgumentException e) {
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.badRequest().body(result);
        } catch (Exception e) {
            log.error("患者申请单操作失败", e);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    @FunctionalInterface
    private interface ServiceCall {
        Map<String, Object> get();
    }
}
