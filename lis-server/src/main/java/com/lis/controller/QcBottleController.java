package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.QcBottleService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/** 质控瓶信息接口。 */
@RestController
@RequestMapping({"/qc", "/api/qc"})
public class QcBottleController {

    @Autowired
    private QcBottleService qcBottleService;

    @GetMapping("/bottles")
    public ResponseEntity<List<Map<String, Object>>> listBottles(
            @RequestParam(required = false) Integer zkpid,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(qcBottleService.listBottles(zkpid, status));
    }

    @GetMapping("/bottles/{bottleId}")
    public ResponseEntity<Map<String, Object>> getBottle(@PathVariable Integer bottleId) {
        Map<String, Object> detail = qcBottleService.getBottleDetail(bottleId);
        if (detail == null || detail.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(detail);
    }

    @PostMapping("/bottles")
    @OperationLog(value = "新增质控瓶", module = "质控管理")
    public ResponseEntity<Map<String, Object>> createBottle(@RequestBody Map<String, Object> payload) {
        return handle(qcBottleService.createBottle(payload));
    }

    @PutMapping("/bottles/{bottleId}")
    @OperationLog(value = "修改质控瓶", module = "质控管理")
    public ResponseEntity<Map<String, Object>> updateBottle(@PathVariable Integer bottleId,
                                                            @RequestBody Map<String, Object> payload) {
        return handle(qcBottleService.updateBottle(bottleId, payload));
    }

    @DeleteMapping("/bottles/{bottleId}")
    @OperationLog(value = "删除质控瓶", module = "质控管理")
    public ResponseEntity<Map<String, Object>> deleteBottle(@PathVariable Integer bottleId) {
        return handle(qcBottleService.deleteBottle(bottleId));
    }

    @PostMapping("/bottles/{bottleId}/activate")
    @OperationLog(value = "启用质控瓶", module = "质控管理")
    public ResponseEntity<Map<String, Object>> activateBottle(@PathVariable Integer bottleId,
                                                              @RequestBody(required = false) Map<String, Object> payload) {
        return handle(qcBottleService.activateBottle(bottleId, payload));
    }

    @PostMapping("/bottles/{bottleId}/stop")
    @OperationLog(value = "停用质控瓶", module = "质控管理")
    public ResponseEntity<Map<String, Object>> stopBottle(@PathVariable Integer bottleId,
                                                          @RequestBody(required = false) Map<String, Object> payload) {
        return handle(qcBottleService.stopBottle(bottleId, payload));
    }

    private ResponseEntity<Map<String, Object>> handle(Map<String, Object> result) {
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }
}
