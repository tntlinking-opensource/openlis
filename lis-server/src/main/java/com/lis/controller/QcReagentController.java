package com.lis.controller;

import com.lis.entity.QcReagent;
import com.lis.service.QcReagentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

/** 质控试剂维护接口。 */
@RestController
@RequestMapping({"/qc", "/api/qc"})
public class QcReagentController {

    @Autowired
    private QcReagentService qcReagentService;

    @GetMapping("/reagents")
    public ResponseEntity<List<QcReagent>> listReagents(
            @RequestParam(defaultValue = "false") boolean available) {
        return ResponseEntity.ok(qcReagentService.list(available));
    }

    @PostMapping("/reagents")
    public ResponseEntity<Map<String, Object>> addReagent(@RequestBody Map<String, Object> payload) {
        Map<String, Object> result = qcReagentService.add(payload);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }

    @PutMapping("/reagents/{sjid}")
    public ResponseEntity<Map<String, Object>> updateReagent(@PathVariable Integer sjid,
                                                             @RequestBody Map<String, Object> payload) {
        Map<String, Object> result = qcReagentService.update(sjid, payload);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }

    @DeleteMapping("/reagents/{sjid}")
    public ResponseEntity<Map<String, Object>> deleteReagent(@PathVariable Integer sjid) {
        Map<String, Object> result = qcReagentService.delete(sjid);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }
}
