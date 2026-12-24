package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.OutpatientSamplingService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/outpatient-sampling", "/api/outpatient-sampling"})
@Slf4j
public class OutpatientSamplingController {

    @Autowired
    private OutpatientSamplingService outpatientSamplingService;

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options() {
        return ResponseEntity.ok(outpatientSamplingService.getOptions());
    }

    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> list(@RequestParam Map<String, Object> query) {
        return execute(() -> outpatientSamplingService.list(query));
    }

    @OperationLog(value = "同步门诊检验申请", module = "门诊采样")
    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> sync() {
        return execute(outpatientSamplingService::syncFromInterfaceMirror);
    }

    @GetMapping("/items")
    public ResponseEntity<List<Map<String, Object>>> samplingItems(@RequestParam Map<String, Object> query) {
        return ResponseEntity.ok(outpatientSamplingService.listSamplingItems(query));
    }

    @OperationLog(value = "门诊项目采样", module = "门诊采样")
    @PostMapping("/sample-items")
    public ResponseEntity<Map<String, Object>> sampleItems(@RequestBody Map<String, Object> payload) {
        return execute(() -> outpatientSamplingService.sampleItems(
            parseLongIds(payload.get("itemIds")),
            payload
        ));
    }

    @GetMapping("/scan")
    public ResponseEntity<Map<String, Object>> scan(@RequestParam("barcode") String barcode) {
        return execute(() -> outpatientSamplingService.scan(barcode));
    }

    @OperationLog(value = "门诊采样登记", module = "门诊采样")
    @PostMapping("/sampling")
    public ResponseEntity<Map<String, Object>> sampling(@RequestBody Map<String, Object> payload) {
        return execute(() -> outpatientSamplingService.markSampled(
            parseIds(payload.get("sampleIds")),
            payload
        ));
    }

    @OperationLog(value = "修改门诊采样登记", module = "门诊采样")
    @PutMapping("/{sampleId}/registration")
    public ResponseEntity<Map<String, Object>> modifyRegistration(
            @PathVariable("sampleId") Integer sampleId,
            @RequestBody Map<String, Object> payload) {
        return execute(() -> outpatientSamplingService.modifyRegistration(sampleId, payload));
    }

    @PostMapping("/dispatch")
    public ResponseEntity<Map<String, Object>> dispatch(@RequestBody Map<String, Object> payload) {
        return execute(() -> outpatientSamplingService.dispatch(
            parseIds(payload.get("sampleIds")),
            payload
        ));
    }

    @GetMapping("/{sampleId}/details")
    public ResponseEntity<Map<String, Object>> details(@PathVariable("sampleId") Integer sampleId) {
        return execute(() -> outpatientSamplingService.details(sampleId));
    }

    @SuppressWarnings("unchecked")
    private List<Integer> parseIds(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        return ((List<Object>) value).stream()
            .map(item -> item instanceof Number
                ? ((Number) item).intValue()
                : Integer.parseInt(String.valueOf(item)))
            .collect(java.util.stream.Collectors.toList());
    }

    private List<Long> parseLongIds(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        return ((List<Object>) value).stream()
            .map(item -> item instanceof Number
                ? ((Number) item).longValue()
                : Long.parseLong(String.valueOf(item)))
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
            log.error("门诊采样操作失败", e);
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
