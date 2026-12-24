package com.lis.controller;

import com.lis.service.CollectDataService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/query/collect")
@Slf4j
public class CollectDataController {

    @Autowired
    private CollectDataService collectDataService;

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options() {
        return ResponseEntity.ok(collectDataService.options());
    }

    @GetMapping("/list")
    public ResponseEntity<Map<String, Object>> list(
            @RequestParam(required = false) Integer instrumentId,
            @RequestParam(required = false) String groupId,
            @RequestParam(required = false) String collectDate,
            @RequestParam(required = false) String sampleNo,
            @RequestParam(required = false) String channelValue,
            @RequestParam(defaultValue = "1") Integer page,
            @RequestParam(defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(collectDataService.list(
                instrumentId, groupId, collectDate, sampleNo, channelValue, page, pageSize));
    }

    @GetMapping("/detail/{detailId}")
    public ResponseEntity<Map<String, Object>> detail(@PathVariable("detailId") Integer detailId) {
        return ResponseEntity.ok(collectDataService.detail(detailId));
    }
}
