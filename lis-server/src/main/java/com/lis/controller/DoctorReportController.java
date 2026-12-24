package com.lis.controller;

import com.lis.service.DoctorReportService;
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
@RequestMapping({"/doctor-report", "/api/doctor-report"})
@Slf4j
public class DoctorReportController {

    @Autowired
    private DoctorReportService doctorReportService;

    @PostMapping("/patients")
    public ResponseEntity<Map<String, Object>> patients(
            @RequestBody(required = false) Map<String, Object> query) {
        return ResponseEntity.ok(doctorReportService.patients(query));
    }

    @PostMapping("/reports")
    public ResponseEntity<Map<String, Object>> reports(
            @RequestBody(required = false) Map<String, Object> query) {
        return ResponseEntity.ok(doctorReportService.reports(query));
    }

    @GetMapping("/reports/{id}/results")
    public ResponseEntity<Map<String, Object>> results(
            @PathVariable("id") Integer id,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "100") Integer pageSize) {
        Map<String, Object> result = doctorReportService.results(id, page, pageSize);
        if (Boolean.TRUE.equals(result.get("notFound"))) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/options")
    public ResponseEntity<Map<String, Object>> options() {
        return ResponseEntity.ok(doctorReportService.options());
    }

    @GetMapping(value = "/reports/{id}/preview", produces = "application/json;charset=UTF-8")
    public ResponseEntity<Map<String, Object>> preview(@PathVariable("id") Integer id) {
        Map<String, Object> result = doctorReportService.preview(id);
        if (Boolean.TRUE.equals(result.get("notFound"))) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(result);
    }
}
