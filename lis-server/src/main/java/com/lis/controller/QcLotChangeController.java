package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.QcLotChangeService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 质控品/试剂换批管理接口。 */
@RestController
@RequestMapping({"/qc", "/api/qc"})
@Slf4j
public class QcLotChangeController {

    @Autowired
    private QcLotChangeService qcLotChangeService;

    @GetMapping("/lot-changes")
    public ResponseEntity<List<Map<String, Object>>> listChanges(
            @RequestParam(required = false) Integer zkpid,
            @RequestParam(required = false) String status,
            @RequestParam(required = false) String keyword) {
        return ResponseEntity.ok(qcLotChangeService.listChanges(zkpid, status, keyword));
    }

    @GetMapping("/lot-changes/{changeId}")
    public ResponseEntity<Map<String, Object>> getChange(@PathVariable Integer changeId) {
        Map<String, Object> detail = qcLotChangeService.getChangeDetail(changeId);
        if (detail == null || detail.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(detail);
    }

    @PostMapping("/lot-changes")
    @OperationLog(value = "新增质控换批单", module = "质控管理")
    public ResponseEntity<Map<String, Object>> createChange(@RequestBody Map<String, Object> payload) {
        return handle(qcLotChangeService.createChange(payload));
    }

    @PutMapping("/lot-changes/{changeId}")
    @OperationLog(value = "修改质控换批单", module = "质控管理")
    public ResponseEntity<Map<String, Object>> updateChange(@PathVariable Integer changeId,
                                                            @RequestBody Map<String, Object> payload) {
        return handle(qcLotChangeService.updateChange(changeId, payload));
    }

    @DeleteMapping("/lot-changes/{changeId}")
    @OperationLog(value = "删除质控换批单", module = "质控管理")
    public ResponseEntity<Map<String, Object>> deleteChange(@PathVariable Integer changeId) {
        return handle(qcLotChangeService.deleteChange(changeId));
    }

    @PostMapping("/lot-changes/{changeId}/submit")
    @OperationLog(value = "提交质控换批复核", module = "质控管理")
    public ResponseEntity<Map<String, Object>> submitChange(@PathVariable Integer changeId,
                                                            @RequestBody(required = false) Map<String, Object> payload) {
        return handle(qcLotChangeService.submitChange(changeId, payload));
    }

    @PostMapping("/lot-changes/{changeId}/review")
    @OperationLog(value = "复核质控换批单", module = "质控管理")
    public ResponseEntity<Map<String, Object>> reviewChange(@PathVariable Integer changeId,
                                                            @RequestBody Map<String, Object> payload) {
        return handle(qcLotChangeService.reviewChange(changeId, payload));
    }

    @PostMapping("/lot-changes/{changeId}/activate")
    @OperationLog(value = "执行质控换批", module = "质控管理")
    public ResponseEntity<Map<String, Object>> activateChange(@PathVariable Integer changeId,
                                                              @RequestBody(required = false) Map<String, Object> payload) {
        return handle(qcLotChangeService.activateChange(changeId, payload));
    }

    @GetMapping("/lot-versions")
    public ResponseEntity<List<Map<String, Object>>> listVersions(
            @RequestParam(required = false) Integer zkpid,
            @RequestParam(required = false) Integer zkxmid,
            @RequestParam(required = false) String status) {
        return ResponseEntity.ok(qcLotChangeService.listVersions(zkpid, zkxmid, status));
    }

    private ResponseEntity<Map<String, Object>> handle(Map<String, Object> result) {
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }
}
