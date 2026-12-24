package com.lis.controller;

import com.lis.entity.ZkGzDict;
import com.lis.entity.ZkGzt;
import com.lis.entity.ZkGzmx;
import com.lis.service.QcRuleSetService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 质控规则套接口。
 */
@RestController
@RequestMapping({"/qc", "/api/qc"})
@Slf4j
public class QcRuleSetController {

    @Autowired
    private QcRuleSetService qcRuleSetService;

    @GetMapping("/rule-sets")
    public ResponseEntity<List<ZkGzt>> listRuleSets() {
        try {
            return ResponseEntity.ok(qcRuleSetService.listRuleSets());
        } catch (Exception e) {
            log.error("查询质控规则套失败", e);
            return ResponseEntity.status(500).body(new ArrayList<>());
        }
    }

    @GetMapping("/rule-sets/{gztid}")
    public ResponseEntity<ZkGzt> getRuleSet(@PathVariable Integer gztid) {
        ZkGzt set = qcRuleSetService.getRuleSet(gztid);
        if (set == null) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(set);
    }

    @PostMapping("/rule-sets")
    public ResponseEntity<Map<String, Object>> addRuleSet(@RequestBody Map<String, Object> payload) {
        Map<String, Object> result = qcRuleSetService.addRuleSet(payload);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }

    @PutMapping("/rule-sets/{gztid}")
    public ResponseEntity<Map<String, Object>> updateRuleSet(@PathVariable Integer gztid,
                                                             @RequestBody Map<String, Object> payload) {
        Map<String, Object> result = qcRuleSetService.updateRuleSet(gztid, payload);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }

    @DeleteMapping("/rule-sets/{gztid}")
    public ResponseEntity<Map<String, Object>> deleteRuleSet(@PathVariable Integer gztid) {
        return ResponseEntity.ok(qcRuleSetService.deleteRuleSet(gztid));
    }

    @GetMapping("/rule-sets/{gztid}/rules")
    public ResponseEntity<List<ZkGzmx>> listRules(@PathVariable Integer gztid) {
        return ResponseEntity.ok(qcRuleSetService.listRules(gztid));
    }

    @PostMapping("/rule-sets/{gztid}/rules")
    public ResponseEntity<Map<String, Object>> addRule(@PathVariable Integer gztid,
                                                       @RequestBody Map<String, Object> payload) {
        Map<String, Object> result = qcRuleSetService.addRule(gztid, payload);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }

    @PutMapping("/rules/{gzid}")
    public ResponseEntity<Map<String, Object>> updateRule(@PathVariable Integer gzid,
                                                          @RequestBody Map<String, Object> payload) {
        Map<String, Object> result = qcRuleSetService.updateRule(gzid, payload);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }

    @DeleteMapping("/rules/{gzid}")
    public ResponseEntity<Map<String, Object>> deleteRule(@PathVariable Integer gzid) {
        return ResponseEntity.ok(qcRuleSetService.deleteRule(gzid));
    }

    @GetMapping("/rule-templates")
    public ResponseEntity<List<Map<String, String>>> listRuleTemplates() {
        return ResponseEntity.ok(qcRuleSetService.listRuleTemplates());
    }

    @GetMapping("/rule-dict")
    public ResponseEntity<List<ZkGzDict>> listRuleDictionary() {
        return ResponseEntity.ok(qcRuleSetService.listRuleDictionary());
    }

    @PostMapping("/rule-dict")
    public ResponseEntity<Map<String, Object>> addRuleDictionary(@RequestBody Map<String, Object> payload) {
        Map<String, Object> result = qcRuleSetService.addRuleDictionary(payload);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }

    @DeleteMapping("/rule-dict/{djid}")
    public ResponseEntity<Map<String, Object>> deleteRuleDictionary(@PathVariable Integer djid) {
        Map<String, Object> result = qcRuleSetService.deleteRuleDictionary(djid);
        if (Boolean.TRUE.equals(result.get("success"))) {
            return ResponseEntity.ok(result);
        }
        return ResponseEntity.badRequest().body(result);
    }
}
