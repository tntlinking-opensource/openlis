package com.lis.controller;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.dto.LoginRequest;
import com.lis.entity.SysCzydm;
import com.lis.mapper.SysCzydmMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping({"/auth", "/api/auth"})
public class ReviewerAuthController {

    @Autowired
    private SysCzydmMapper sysCzydmMapper;

    @PostMapping("/verify-reviewer")
    public ResponseEntity<Map<String, Object>> verifyReviewer(@RequestBody LoginRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        String loginCode = request == null ? null : request.getUsername();
        String password = request == null ? null : request.getPassword();
        if (loginCode == null || loginCode.trim().isEmpty()) {
            response.put("success", false);
            response.put("message", "\u8bf7\u8f93\u5165\u64cd\u4f5c\u4eba\u8d26\u53f7");
            return ResponseEntity.ok(response);
        }
        if (password == null || password.isEmpty()) {
            response.put("success", false);
            response.put("message", "\u8bf7\u8f93\u5165\u5bc6\u7801");
            return ResponseEntity.ok(response);
        }

        QueryWrapper<SysCzydm> wrapper = new QueryWrapper<>();
        wrapper.eq("czydm", loginCode.trim());
        SysCzydm user = sysCzydmMapper.selectOne(wrapper);
        if (user == null) {
            response.put("success", false);
            response.put("message", "\u7528\u6237\u4e0d\u5b58\u5728");
            return ResponseEntity.ok(response);
        }
        if (user.getCzymm() == null || !user.getCzymm().equals(password)) {
            response.put("success", false);
            response.put("message", "\u5bc6\u7801\u9519\u8bef");
            return ResponseEntity.ok(response);
        }

        Map<String, Object> reviewer = new LinkedHashMap<>();
        reviewer.put("code", user.getCzydm());
        reviewer.put("name", user.getCzyxm() == null || user.getCzyxm().trim().isEmpty()
                ? user.getCzydm() : user.getCzyxm().trim());
        response.put("success", true);
        response.put("message", "\u9a8c\u8bc1\u901a\u8fc7");
        response.put("user", reviewer);
        return ResponseEntity.ok(response);
    }
}
