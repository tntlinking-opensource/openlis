package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.SampleAcceptanceService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/sample-acceptance", "/api/sample-acceptance"})
@Slf4j
public class SampleAcceptanceController {

    @Autowired
    private SampleAcceptanceService sampleAcceptanceService;

    @GetMapping("/scan")
    public ResponseEntity<Map<String, Object>> scan(@RequestParam("barcode") String barcode) {
        return execute(() -> sampleAcceptanceService.scan(barcode));
    }

    @OperationLog(value = "样本接收", module = "样本核收")
    @PostMapping("/receive")
    public ResponseEntity<Map<String, Object>> receive(@RequestBody Map<String, Object> payload) {
        return execute(() -> sampleAcceptanceService.receive(payload));
    }

    @GetMapping("/accepted-list")
    public ResponseEntity<List<Map<String, Object>>> acceptedList(@RequestParam Map<String, Object> query) {
        return ResponseEntity.ok(sampleAcceptanceService.acceptedList(query));
    }

    @GetMapping("/receive-list")
    public ResponseEntity<List<Map<String, Object>>> receiveList(@RequestParam Map<String, Object> query) {
        return ResponseEntity.ok(sampleAcceptanceService.receiveList(query));
    }

    @GetMapping("/sent-out-list")
    public ResponseEntity<List<Map<String, Object>>> sentOutList(@RequestParam Map<String, Object> query) {
        return ResponseEntity.ok(sampleAcceptanceService.sentOutList(query));
    }

    @OperationLog(value = "取消样本签收", module = "样本核收")
    @PostMapping("/cancel-receive")
    public ResponseEntity<Map<String, Object>> cancelReceive(@RequestBody Map<String, Object> payload) {
        return execute(() -> sampleAcceptanceService.cancelReceive(
            parseIds(payload.get("ids")),
            payload.get("reason") == null ? "" : String.valueOf(payload.get("reason")),
            payload.get("operatorCode") == null ? "admin" : String.valueOf(payload.get("operatorCode"))
        ));
    }

    @OperationLog(value = "样本拒收", module = "样本核收")
    @PostMapping("/reject")
    public ResponseEntity<Map<String, Object>> reject(@RequestBody Map<String, Object> payload) {
        return execute(() -> sampleAcceptanceService.reject(payload));
    }

    @OperationLog(value = "批量拒收样本", module = "样本核收")
    @PostMapping("/reject-batch")
    public ResponseEntity<Map<String, Object>> rejectBatch(@RequestBody Map<String, Object> payload) {
        return execute(() -> sampleAcceptanceService.rejectBatch(payload));
    }

    @GetMapping("/rejected-list")
    public ResponseEntity<List<Map<String, Object>>> rejectedList(@RequestParam Map<String, Object> query) {
        return ResponseEntity.ok(sampleAcceptanceService.rejectedList(query));
    }

    @GetMapping("/reject-photo/{rejectId}")
    public ResponseEntity<Map<String, Object>> rejectPhoto(@PathVariable("rejectId") Integer rejectId) {
        return execute(() -> sampleAcceptanceService.rejectPhoto(rejectId));
    }

    @GetMapping("/routes/{sampleId}")
    public ResponseEntity<Map<String, Object>> instrumentRoutes(@PathVariable("sampleId") Integer sampleId) {
        return execute(() -> sampleAcceptanceService.instrumentRoutes(sampleId));
    }

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options() {
        return ResponseEntity.ok(sampleAcceptanceService.options());
    }

    @SuppressWarnings("unchecked")
    private List<Long> parseIds(Object value) {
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
            log.error("样本核收操作失败", e);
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
