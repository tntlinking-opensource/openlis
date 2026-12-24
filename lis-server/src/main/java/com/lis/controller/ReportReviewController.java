package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.service.ReportReviewService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/report-review")
@Slf4j
public class ReportReviewController {

    @Autowired
    private ReportReviewService reportReviewService;

    @PostMapping("/list")
    public ResponseEntity<Map<String, Object>> list(@RequestBody(required = false) Map<String, Object> query) {
        try {
            return ResponseEntity.ok(reportReviewService.list(query));
        } catch (Exception e) {
            log.error("加载报告审核列表失败", e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "加载报告审核列表失败: " + e.getMessage()));
        }
    }

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options() {
        return ResponseEntity.ok(reportReviewService.options());
    }

    @GetMapping("/detail/{id}")
    public ResponseEntity<Map<String, Object>> detail(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(reportReviewService.detail(id));
    }

    @GetMapping("/results/{id}")
    public ResponseEntity<Map<String, Object>> results(
            @PathVariable("id") Integer id,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "20") Integer pageSize) {
        return ResponseEntity.ok(reportReviewService.results(id, page, pageSize));
    }

    @GetMapping("/process/{id}")
    public ResponseEntity<Object> process(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(reportReviewService.process(id));
    }

    @GetMapping("/history/{id}")
    public ResponseEntity<Object> history(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(reportReviewService.history(id));
    }

    @GetMapping("/patient-history/{id}")
    public ResponseEntity<Map<String, Object>> patientHistory(@PathVariable("id") Integer id) {
        return ResponseEntity.ok(reportReviewService.patientHistory(id));
    }

    @OperationLog(value = "提交报告审核", module = "报告审核")
    @PostMapping("/review/{id}")
    public ResponseEntity<Map<String, Object>> review(
            @PathVariable("id") Integer id,
            @RequestBody(required = false) Map<String, Object> payload) {
        try {
            Map<String, Object> result = reportReviewService.review(id, payload);
            if (Boolean.TRUE.equals(result.get("success"))) {
                return ResponseEntity.ok(result);
            }
            return ResponseEntity.badRequest().body(result);
        } catch (Exception e) {
            log.error("提交报告审核失败: brxxId={}", id, e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "提交审核失败: " + e.getMessage()));
        }
    }

    @GetMapping("/ai/{id}")
    public ResponseEntity<Map<String, Object>> ai(@PathVariable("id") Integer id) {
        try {
            return ResponseEntity.ok(reportReviewService.aiInterpretation(id));
        } catch (Exception e) {
            log.error("生成AI解读失败: brxxId={}", id, e);
            return ResponseEntity.internalServerError().body(Map.of(
                    "success", false,
                    "message", "AI解读失败: " + e.getMessage()));
        }
    }
}
