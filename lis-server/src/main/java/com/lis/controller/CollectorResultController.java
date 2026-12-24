package com.lis.controller;

import com.fasterxml.jackson.databind.annotation.JsonDeserialize;
import com.lis.config.FlexibleLocalDateTimeDeserializer;
import com.lis.service.CollectorIngestionService;
import lombok.Data;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/collector")
public class CollectorResultController {

    @Autowired
    private CollectorIngestionService collectorIngestionService;

    @PostMapping("/results")
    public ResponseEntity<Map<String, Object>> receive(@RequestBody CollectorResultRequest request) {
        return ResponseEntity.ok(collectorIngestionService.ingest(request));
    }

    @GetMapping("/results/{eventId}/images")
    public ResponseEntity<List<Map<String, Object>>> images(@PathVariable("eventId") String eventId) {
        return ResponseEntity.ok(collectorIngestionService.listImages(eventId));
    }

    @GetMapping("/images/{imageId}")
    public ResponseEntity<byte[]> image(@PathVariable("imageId") Long imageId) {
        CollectorIngestionService.StoredImage image = collectorIngestionService.loadImage(imageId);
        if (image == null) {
            return ResponseEntity.notFound().build();
        }
        MediaType mediaType;
        try {
            mediaType = MediaType.parseMediaType(image.contentType);
        } catch (Exception ignored) {
            mediaType = MediaType.APPLICATION_OCTET_STREAM;
        }
        return ResponseEntity.ok()
                .header(HttpHeaders.CACHE_CONTROL, "no-store")
                .contentType(mediaType)
                .body(image.data);
    }

    @GetMapping("/unbound")
    public ResponseEntity<List<Map<String, Object>>> unbound(
            @org.springframework.web.bind.annotation.RequestParam(required = false) Integer sbDjid,
            @org.springframework.web.bind.annotation.RequestParam(required = false) String date) {
        return ResponseEntity.ok(collectorIngestionService.listUnbound(sbDjid, date));
    }

    @PostMapping("/unbound/{cjid}/bind")
    public ResponseEntity<Map<String, Object>> bindUnbound(
            @PathVariable("cjid") Long cjid,
            @RequestBody BindUnboundRequest request) {
        return ResponseEntity.ok(collectorIngestionService.bindUnbound(
                cjid,
                request == null ? null : request.getBarcode(),
                request == null ? null : request.getOperatorName()
        ));
    }

    @GetMapping("/unbound/{cjid}")
    public ResponseEntity<Map<String, Object>> unboundDetail(@PathVariable("cjid") Long cjid) {
        return ResponseEntity.ok(collectorIngestionService.getUnboundDetail(cjid));
    }

    @DeleteMapping("/unbound/{cjid}")
    public ResponseEntity<Map<String, Object>> deleteUnbound(@PathVariable("cjid") Long cjid) {
        return ResponseEntity.ok(collectorIngestionService.deleteUnbound(cjid));
    }

    @PostMapping("/sample/{brxxId}/unbind")
    public ResponseEntity<Map<String, Object>> unbindSample(
            @PathVariable("brxxId") Integer brxxId,
            @RequestBody(required = false) BindUnboundRequest request) {
        return ResponseEntity.ok(collectorIngestionService.unbindSample(
                brxxId,
                request == null ? null : request.getOperatorName()
        ));
    }

    @GetMapping("/sample/{brxxId}/images")
    public ResponseEntity<List<Map<String, Object>>> sampleImages(@PathVariable("brxxId") Integer brxxId) {
        return ResponseEntity.ok(collectorIngestionService.listSampleImages(brxxId));
    }

    @org.springframework.web.bind.annotation.GetMapping("/health")
    public ResponseEntity<Map<String, Object>> health() {
        Map<String, Object> result = new java.util.LinkedHashMap<>();
        result.put("success", true);
        result.put("service", "collector-results");
        result.put("time", LocalDateTime.now());
        return ResponseEntity.ok(result);
    }

    @Data
    public static class CollectorResultRequest {
        private String eventId;
        private String instrumentMatchCode;
        private Integer sbDjid;
        private String instrumentName;
        private String sampleNo;
        private String patientName;
        private String patientSex;
        @JsonDeserialize(using = FlexibleLocalDateTimeDeserializer.class)
        private LocalDateTime testTime;
        private String protocol;
        private List<CollectorResultItem> results = new ArrayList<>();
        private List<CollectorImageItem> images = new ArrayList<>();
    }

    @Data
    public static class CollectorResultItem {
        private String channelCode;
        private String channelName;
        private String value;
        private String unit;
        private String abnormalFlag;
        private String referenceRange;
        private String mgd;
        private String od;
        private String cutOff;
    }

    @Data
    public static class CollectorImageItem {
        private String channelCode;
        private String channelName;
        private String imageType;
        private String format;
        private String contentType;
        private String base64Data;
    }

    @Data
    public static class BindUnboundRequest {
        private String barcode;
        private String operatorName;
    }
}
