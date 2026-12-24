package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.InpatientSamplingService;
import com.lis.service.LabelPrintService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping({"/inpatient-sampling", "/api/inpatient-sampling"})
@Slf4j
public class InpatientSamplingController {

    @Autowired
    private InpatientSamplingService inpatientSamplingService;

    @Autowired
    private LabelPrintService labelPrintService;

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options() {
        return ResponseEntity.ok(inpatientSamplingService.getOptions());
    }

    @GetMapping("/applications")
    public ResponseEntity<Map<String, Object>> applications(@RequestParam Map<String, Object> query) {
        return execute(() -> inpatientSamplingService.listApplications(query));
    }

    @GetMapping("/items")
    public ResponseEntity<List<Map<String, Object>>> samplingItems(@RequestParam Map<String, Object> query) {
        return ResponseEntity.ok(inpatientSamplingService.listSamplingItems(query));
    }

    @OperationLog(value = "住院项目采样", module = "住院采样")
    @PostMapping("/sample-items")
    public ResponseEntity<Map<String, Object>> sampleItems(@RequestBody Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.sampleItems(
            parseLongIds(payload.get("itemIds")),
            payload
        ));
    }

    @PostMapping("/prepare-barcodes")
    public ResponseEntity<Map<String, Object>> prepareBarcodes(@RequestBody Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.prepareBarcodes(
            parseLongIds(payload.get("itemIds")),
            payload
        ));
    }

    @GetMapping("/sampling-applications")
    public ResponseEntity<Map<String, Object>> samplingApplications(@RequestParam Map<String, Object> query) {
        return execute(() -> inpatientSamplingService.listSamplingApplications(query));
    }

    @OperationLog(value = "同步住院检验申请", module = "住院采样")
    @PostMapping("/sync")
    public ResponseEntity<Map<String, Object>> sync(@RequestBody(required = false) Map<String, Object> query) {
        return execute(() -> inpatientSamplingService.syncFromHis(query == null ? Collections.emptyMap() : query));
    }

    @OperationLog(value = "打印住院标本条码", module = "住院采样")
    @PostMapping(value = "/print-barcodes", produces = MediaType.APPLICATION_PDF_VALUE)
    public ResponseEntity<byte[]> printBarcodes(@RequestBody Map<String, Object> payload) {
        try {
            @SuppressWarnings("unchecked")
            List<Number> rawIds = (List<Number>) payload.get("ids");
            if (rawIds == null || rawIds.isEmpty()) {
                return ResponseEntity.badRequest().build();
            }
            List<Long> ids = rawIds.stream()
                .map(Number::longValue)
                .distinct()
                .collect(java.util.stream.Collectors.toList());
            List<Integer> sampleIds = inpatientSamplingService.prepareBarcodePrint(ids);
            byte[] pdf = labelPrintService.generateLabelsPdf(sampleIds);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_PDF);
            headers.setContentDisposition(ContentDisposition.inline()
                .filename("inpatient-barcodes.pdf", StandardCharsets.UTF_8)
                .build());
            return ResponseEntity.ok().headers(headers).body(pdf);
        } catch (Exception e) {
            log.error("打印住院标本条码失败", e);
            return ResponseEntity.internalServerError().build();
        }
    }

    @OperationLog(value = "住院标本采样登记", module = "住院采样")
    @PostMapping("/{id}/register")
    public ResponseEntity<Map<String, Object>> register(
            @PathVariable("id") Long id,
            @RequestBody(required = false) Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.registerSampling(id, payload == null ? Collections.emptyMap() : payload));
    }

    @OperationLog(value = "住院样本采样登记", module = "住院采样")
    @PostMapping("/samples/{sampleId}/register")
    public ResponseEntity<Map<String, Object>> registerSample(
            @PathVariable("sampleId") Integer sampleId,
            @RequestBody(required = false) Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.registerSample(
            sampleId,
            payload == null ? Collections.emptyMap() : payload
        ));
    }

    @OperationLog(value = "住院样本批量采样登记", module = "住院采样")
    @PostMapping("/samples/register-batch")
    public ResponseEntity<Map<String, Object>> registerSamplesBatch(
            @RequestBody(required = false) Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.registerSamplesBatch(
            payload == null ? Collections.emptyMap() : payload
        ));
    }

    @OperationLog(value = "住院标本扫码登记", module = "住院采样")
    @PostMapping("/scan-register")
    public ResponseEntity<Map<String, Object>> scanRegister(@RequestBody Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.scanRegister(
            payload.get("barcode") == null ? null : String.valueOf(payload.get("barcode")),
            payload
        ));
    }

    @OperationLog(value = "修改住院标本采样登记", module = "住院采样")
    @PutMapping("/{id}/registration")
    public ResponseEntity<Map<String, Object>> modifyRegistration(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.modifyRegistration(id, payload));
    }

    @OperationLog(value = "修改住院样本采样登记", module = "住院采样")
    @PutMapping("/samples/{sampleId}/registration")
    public ResponseEntity<Map<String, Object>> modifySampleRegistration(
            @PathVariable("sampleId") Integer sampleId,
            @RequestBody Map<String, Object> payload) {
        return execute(() -> inpatientSamplingService.modifySampleRegistration(sampleId, payload));
    }

    @OperationLog(value = "住院标本手工拆管", module = "住院采样")
    @PostMapping("/{id}/split-tubes")
    public ResponseEntity<Map<String, Object>> splitTubes(
            @PathVariable("id") Long id,
            @RequestBody Map<String, Object> payload) {
        Integer tubeCount = payload.get("tubeCount") instanceof Number
            ? ((Number) payload.get("tubeCount")).intValue()
            : null;
        return execute(() -> inpatientSamplingService.splitTubes(id, tubeCount));
    }

    @OperationLog(value = "住院申请追加项目", module = "住院采样")
    @PostMapping("/{id}/items")
    public ResponseEntity<Map<String, Object>> appendItems(
            @PathVariable Long id,
            @RequestBody Map<String, Object> payload) {
        String items = payload.get("items") == null ? null : String.valueOf(payload.get("items"));
        return execute(() -> inpatientSamplingService.appendItems(id, items));
    }

    @GetMapping("/{id}/report")
    public ResponseEntity<Map<String, Object>> report(@PathVariable("id") Long id) {
        return execute(() -> inpatientSamplingService.getReportUrl(id));
    }

    @GetMapping("/samples/{sampleId}/report")
    public ResponseEntity<Map<String, Object>> sampleReport(@PathVariable("sampleId") Integer sampleId) {
        return execute(() -> inpatientSamplingService.getSampleReportUrl(sampleId));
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
            log.error("住院采样操作失败", e);
            Map<String, Object> result = new LinkedHashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.internalServerError().body(result);
        }
    }

    private List<Long> parseLongIds(Object value) {
        if (!(value instanceof List)) {
            return Collections.emptyList();
        }
        @SuppressWarnings("unchecked")
        List<Object> raw = (List<Object>) value;
        return raw.stream()
            .map(item -> item instanceof Number
                ? ((Number) item).longValue()
                : Long.parseLong(String.valueOf(item)))
            .collect(java.util.stream.Collectors.toList());
    }

    @FunctionalInterface
    private interface ServiceCall {
        Map<String, Object> get();
    }
}
