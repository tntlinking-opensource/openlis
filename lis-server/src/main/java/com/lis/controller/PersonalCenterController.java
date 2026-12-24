package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.entity.SysCzydm;
import com.lis.mapper.SysCzydmMapper;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Base64;
import java.util.HashMap;
import java.util.Map;

/**
 * 当前登录人的个人中心。账号由已登录用户主动提交，所有敏感修改均要求再次校验当前密码。
 */
@RestController
@RequestMapping("/system/personal-center")
@Slf4j
public class PersonalCenterController {

    @Autowired
    private SysCzydmMapper sysCzydmMapper;

    @GetMapping("/profile")
    public ResponseEntity<ApiResponse> profile(@RequestParam String czydm) {
        try {
            SysCzydm user = findUser(czydm);
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.fail("用户不存在"));
            }
            return ResponseEntity.ok(ApiResponse.success("查询成功", buildProfile(user)));
        } catch (Exception e) {
            log.error("读取个人中心资料失败", e);
            return ResponseEntity.ok(ApiResponse.fail("读取个人资料失败：" + e.getMessage()));
        }
    }

    @PostMapping("/verify-password")
    public ResponseEntity<ApiResponse> verifyPassword(@RequestBody PasswordVerifyRequest request) {
        SysCzydm user = findUser(request.getCzydm());
        if (user == null) {
            return ResponseEntity.ok(ApiResponse.fail("用户不存在"));
        }
        if (!passwordMatches(user, request.getPassword())) {
            return ResponseEntity.ok(ApiResponse.fail("当前密码错误"));
        }
        return ResponseEntity.ok(ApiResponse.success("身份校验通过", null));
    }

    @PostMapping("/profile/save")
    @OperationLog(value = "修改个人资料", module = "个人中心")
    @Transactional
    public ResponseEntity<ApiResponse> saveProfile(@RequestBody ProfileSaveRequest request) {
        try {
            SysCzydm user = findUser(request.getCzydm());
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.fail("用户不存在"));
            }
            if (request.getCzyxm() == null || request.getCzyxm().trim().isEmpty()) {
                return ResponseEntity.ok(ApiResponse.fail("姓名不能为空"));
            }
            user.setCzyxm(request.getCzyxm().trim());
            user.setPym(trim(request.getPym()));
            user.setKsdm(trim(request.getKsdm()));
            user.setZcdm(trim(request.getZcdm()));
            user.setGzzdm(trim(request.getGzzdm()));
            user.setCzysfzhm(trim(request.getCzysfzhm()));
            sysCzydmMapper.updateById(user);
            return ResponseEntity.ok(ApiResponse.success("个人信息保存成功", buildProfile(user)));
        } catch (Exception e) {
            log.error("保存个人资料失败", e);
            return ResponseEntity.ok(ApiResponse.fail("保存失败：" + e.getMessage()));
        }
    }

    @PostMapping("/signature/save")
    @OperationLog(value = "更新个人电子签", module = "个人中心")
    @Transactional
    public ResponseEntity<ApiResponse> saveSignature(@RequestBody SignatureSaveRequest request) {
        try {
            SysCzydm user = findUser(request.getCzydm());
            if (user == null) {
                return ResponseEntity.ok(ApiResponse.fail("用户不存在"));
            }
            if (!passwordMatches(user, request.getPassword())) {
                return ResponseEntity.ok(ApiResponse.fail("当前密码错误"));
            }
            if (Boolean.TRUE.equals(request.getClear())) {
                user.setDzqm(new byte[0]);
            } else {
                byte[] image = parseSignatureData(request.getDzqm());
                if (image == null || image.length == 0) {
                    return ResponseEntity.ok(ApiResponse.fail("请先选择电子签名图片"));
                }
                if (image.length > 5 * 1024 * 1024) {
                    return ResponseEntity.ok(ApiResponse.fail("电子签名图片不能超过 5MB"));
                }
                user.setDzqm(image);
            }
            sysCzydmMapper.updateById(user);
            return ResponseEntity.ok(ApiResponse.success("电子签名已更新", buildProfile(user)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.ok(ApiResponse.fail(e.getMessage()));
        } catch (Exception e) {
            log.error("保存个人电子签名失败", e);
            return ResponseEntity.ok(ApiResponse.fail("保存电子签名失败：" + e.getMessage()));
        }
    }

    private SysCzydm findUser(String czydm) {
        if (czydm == null || czydm.trim().isEmpty()) {
            return null;
        }
        return sysCzydmMapper.selectById(czydm.trim());
    }

    private boolean passwordMatches(SysCzydm user, String password) {
        String current = user.getCzymm() != null && !user.getCzymm().isEmpty()
            ? user.getCzymm() : user.getKl();
        return current != null && current.equals(password);
    }

    private Map<String, Object> buildProfile(SysCzydm user) {
        Map<String, Object> result = new HashMap<>();
        result.put("czydm", user.getCzydm());
        result.put("czyxm", user.getCzyxm());
        result.put("pym", user.getPym());
        result.put("ksdm", user.getKsdm());
        result.put("zcdm", user.getZcdm());
        result.put("gzzdm", user.getGzzdm());
        result.put("czysfzhm", user.getCzysfzhm());
        result.put("ysbz", user.getYsbz());
        result.put("czybz", user.getCzybz());
        result.put("glybz", user.getGlybz());
        result.put("roleId", user.getRoleId());
        byte[] signature = user.getDzqm();
        if (signature != null && signature.length > 0) {
            result.put("dzqm", Base64.getEncoder().encodeToString(signature));
            result.put("dzqmMimeType", detectImageMimeType(signature));
            result.put("hasDzqm", true);
        } else {
            result.put("dzqm", "");
            result.put("dzqmMimeType", "");
            result.put("hasDzqm", false);
        }
        return result;
    }

    private String detectImageMimeType(byte[] data) {
        if (data == null || data.length < 4) {
            return "image/png";
        }
        if (data[0] == (byte) 0x89 && data[1] == 0x50 && data[2] == 0x4E && data[3] == 0x47) {
            return "image/png";
        }
        if (data[0] == (byte) 0xFF && data[1] == (byte) 0xD8 && data[2] == (byte) 0xFF) {
            return "image/jpeg";
        }
        if (data[0] == 0x47 && data[1] == 0x49 && data[2] == 0x46) {
            return "image/gif";
        }
        if (data.length >= 12 && data[8] == 0x57 && data[9] == 0x45 && data[10] == 0x42 && data[11] == 0x50) {
            return "image/webp";
        }
        return "image/png";
    }

    private byte[] parseSignatureData(String value) {
        String raw = value == null ? "" : value.trim();
        if (raw.isEmpty()) {
            return null;
        }
        int commaIndex = raw.indexOf(',');
        if (commaIndex >= 0) {
            raw = raw.substring(commaIndex + 1);
        }
        try {
            return Base64.getDecoder().decode(raw);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("电子签名图片数据无效");
        }
    }

    private String trim(String value) {
        return value == null ? "" : value.trim();
    }

    @Data
    public static class PasswordVerifyRequest {
        private String czydm;
        private String password;
    }

    @Data
    public static class ProfileSaveRequest {
        private String czydm;
        private String czyxm;
        private String pym;
        private String ksdm;
        private String zcdm;
        private String gzzdm;
        private String czysfzhm;
    }

    @Data
    public static class SignatureSaveRequest {
        private String czydm;
        private String password;
        private String dzqm;
        private Boolean clear;
    }

    @Data
    public static class ApiResponse {
        private Boolean success;
        private String message;
        private Map<String, Object> data;

        public static ApiResponse success(String message, Map<String, Object> data) {
            ApiResponse response = new ApiResponse();
            response.setSuccess(true);
            response.setMessage(message);
            response.setData(data);
            return response;
        }

        public static ApiResponse fail(String message) {
            ApiResponse response = new ApiResponse();
            response.setSuccess(false);
            response.setMessage(message);
            return response;
        }
    }
}
