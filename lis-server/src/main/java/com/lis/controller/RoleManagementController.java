package com.lis.controller;

import com.lis.annotation.OperationLog;
import com.lis.entity.SysRole;
import com.lis.service.RoleManagementService;
import lombok.Data;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/system/role")
@Slf4j
public class RoleManagementController {

    @Autowired
    private RoleManagementService roleManagementService;

    @GetMapping("/list")
    public ResponseEntity<List<SysRole>> list(@RequestParam(required = false) String keyword,
                                              @RequestParam(required = false) Integer status) {
        return ResponseEntity.ok(roleManagementService.listRoles(keyword, status));
    }

    @GetMapping("/options")
    public ResponseEntity<List<Map<String, Object>>> options() {
        return ResponseEntity.ok(roleManagementService.getRoleOptions());
    }

    @GetMapping("/catalog")
    public ResponseEntity<Map<String, Object>> catalog() {
        return ResponseEntity.ok(roleManagementService.getPermissionCatalog());
    }

    @OperationLog(value = "保存角色", module = "权限管理")
    @PostMapping("/save")
    public ResponseEntity<Map<String, Object>> save(@RequestBody SysRole role) {
        Map<String, Object> result = new HashMap<>();
        try {
            SysRole saved = roleManagementService.saveRole(role);
            result.put("success", true);
            result.put("message", "保存成功");
            result.put("data", saved);
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        } catch (Exception e) {
            log.error("保存角色失败", e);
            result.put("success", false);
            result.put("message", "保存失败：" + e.getMessage());
        }
        return ResponseEntity.ok(result);
    }

    @OperationLog(value = "删除角色", module = "权限管理")
    @DeleteMapping("/{roleId}")
    public ResponseEntity<Map<String, Object>> delete(@PathVariable Long roleId) {
        Map<String, Object> result = new HashMap<>();
        try {
            roleManagementService.deleteRole(roleId);
            result.put("success", true);
            result.put("message", "删除成功");
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        } catch (Exception e) {
            log.error("删除角色失败", e);
            result.put("success", false);
            result.put("message", "删除失败：" + e.getMessage());
        }
        return ResponseEntity.ok(result);
    }

    @GetMapping("/{roleId}/permissions")
    public ResponseEntity<Map<String, Object>> permissions(@PathVariable Long roleId) {
        try {
            return ResponseEntity.ok(roleManagementService.getRolePermissions(roleId));
        } catch (IllegalArgumentException e) {
            Map<String, Object> result = new HashMap<>();
            result.put("success", false);
            result.put("message", e.getMessage());
            return ResponseEntity.ok(result);
        }
    }

    @OperationLog(value = "保存角色权限", module = "权限管理")
    @PostMapping("/{roleId}/permissions")
    public ResponseEntity<Map<String, Object>> savePermissions(@PathVariable Long roleId,
                                                               @RequestBody SavePermissionsRequest request) {
        Map<String, Object> result = new HashMap<>();
        try {
            roleManagementService.saveRolePermissions(roleId, request.getMenuCodes(), request.getButtonCodes());
            result.put("success", true);
            result.put("message", "权限保存成功");
        } catch (IllegalArgumentException e) {
            result.put("success", false);
            result.put("message", e.getMessage());
        } catch (Exception e) {
            log.error("保存角色权限失败", e);
            result.put("success", false);
            result.put("message", "保存失败：" + e.getMessage());
        }
        return ResponseEntity.ok(result);
    }

    @Data
    public static class SavePermissionsRequest {
        private List<String> menuCodes;
        private List<String> buttonCodes;
    }
}
