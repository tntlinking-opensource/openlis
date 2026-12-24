package com.lis.controller;

import com.lis.service.DoctorReportService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/open/his/report")
public class HisReportController {

    @Autowired
    private DoctorReportService doctorReportService;

    @GetMapping("/by-order-item")
    public ResponseEntity<Map<String, Object>> byOrderItem(
            @RequestParam(value = "patientId", required = false) String patientId,
            @RequestParam(value = "orderItemNo", required = false) String orderItemNo,
            @RequestParam(value = "page", defaultValue = "1") Integer page,
            @RequestParam(value = "pageSize", defaultValue = "500") Integer pageSize) {
        return ResponseEntity.ok(doctorReportService.hisReportByOrderItem(
                patientId, orderItemNo, page, pageSize));
    }
}
