package com.lis.service;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.lis.entity.SysRole;
import com.lis.mapper.SysRoleMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
public class RoleManagementService {

    @Autowired
    private SysRoleMapper sysRoleMapper;

    public List<SysRole> listRoles(String keyword, Integer status) {
        return sysRoleMapper.listRoles(keyword == null ? "" : keyword.trim(), status);
    }

    public List<Map<String, Object>> getRoleOptions() {
        List<SysRole> roles = sysRoleMapper.listRoles("", 1);
        List<Map<String, Object>> result = new ArrayList<>();
        for (SysRole role : roles) {
            Map<String, Object> item = new HashMap<>();
            item.put("roleId", role.getRoleId());
            item.put("roleCode", role.getRoleCode());
            item.put("roleName", role.getRoleName());
            result.add(item);
        }
        return result;
    }

    @Transactional
    public SysRole saveRole(SysRole role) {
        if (role == null || role.getRoleCode() == null || role.getRoleCode().trim().isEmpty()) {
            throw new IllegalArgumentException("角色编码不能为空");
        }
        if (role.getRoleName() == null || role.getRoleName().trim().isEmpty()) {
            throw new IllegalArgumentException("角色名称不能为空");
        }
        String code = role.getRoleCode().trim().toUpperCase();
        SysRole existingRole = role.getRoleId() == null ? null : sysRoleMapper.selectById(role.getRoleId());
        if (existingRole != null && "SYS_ADMIN".equalsIgnoreCase(existingRole.getRoleCode())) {
            code = "SYS_ADMIN";
            role.setStatus(1);
        }
        QueryWrapper<SysRole> wrapper = new QueryWrapper<>();
        wrapper.eq("role_code", code);
        if (role.getRoleId() != null) {
            wrapper.ne("role_id", role.getRoleId());
        }
        if (sysRoleMapper.selectCount(wrapper) > 0) {
            throw new IllegalArgumentException("角色编码已存在");
        }

        role.setRoleCode(code);
        role.setRoleName(role.getRoleName().trim());
        role.setStatus(role.getStatus() == null ? 1 : role.getStatus());
        role.setRemark(role.getRemark() == null ? "" : role.getRemark().trim());
        if (role.getRoleId() == null) {
            sysRoleMapper.insert(role);
        } else {
            if (existingRole == null) {
                throw new IllegalArgumentException("角色不存在");
            }
            sysRoleMapper.updateById(role);
        }
        sysRoleMapper.updateAdminFlagByRole(
            role.getRoleId(),
            "SYS_ADMIN".equalsIgnoreCase(role.getRoleCode()) && role.getStatus() == 1
        );
        return sysRoleMapper.selectById(role.getRoleId());
    }

    @Transactional
    public void deleteRole(Long roleId) {
        if (roleId == null) {
            throw new IllegalArgumentException("角色ID不能为空");
        }
        SysRole role = sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        Long userCount = sysRoleMapper.countUsersByRoleId(roleId);
        if (userCount != null && userCount > 0) {
            throw new IllegalArgumentException("该角色已分配给 " + userCount + " 个用户，不能删除");
        }
        sysRoleMapper.deleteMenuPermissions(roleId);
        sysRoleMapper.deleteButtonPermissions(roleId);
        sysRoleMapper.deleteById(roleId);
    }

    public Map<String, Object> getRolePermissions(Long roleId) {
        if (roleId == null || sysRoleMapper.selectById(roleId) == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        Map<String, Object> result = new HashMap<>();
        result.put("menuCodes", sysRoleMapper.selectMenuCodes(roleId));
        result.put("buttonCodes", sysRoleMapper.selectButtonCodes(roleId));
        return result;
    }

    @Transactional
    public void saveRolePermissions(Long roleId, List<String> menuCodes, List<String> buttonCodes) {
        SysRole role = roleId == null ? null : sysRoleMapper.selectById(roleId);
        if (role == null) {
            throw new IllegalArgumentException("角色不存在");
        }
        if ("SYS_ADMIN".equalsIgnoreCase(role.getRoleCode())) {
            throw new IllegalArgumentException("系统管理员始终拥有全部权限，无需也不能修改权限配置");
        }
        sysRoleMapper.deleteMenuPermissions(roleId);
        sysRoleMapper.deleteButtonPermissions(roleId);

        Set<String> uniqueMenus = new LinkedHashSet<>();
        if (menuCodes != null) {
            for (String code : menuCodes) {
                if (code != null && !code.trim().isEmpty()) {
                    uniqueMenus.add(code.trim());
                }
            }
        }
        Set<String> validMenus = new LinkedHashSet<>();
        for (Map<String, Object> menu : sysRoleMapper.getMenuCatalog()) {
            String code = menu.get("xldm") == null ? "" : String.valueOf(menu.get("xldm")).trim();
            if (!code.isEmpty()) {
                validMenus.add(code);
            }
        }
        uniqueMenus.removeIf(code -> !validMenus.contains(code));
        for (String code : uniqueMenus) {
            sysRoleMapper.insertMenuPermission(roleId, code);
        }

        Set<String> uniqueButtons = new LinkedHashSet<>();
        if (buttonCodes != null) {
            for (String code : buttonCodes) {
                if (code != null && !code.trim().isEmpty()) {
                    uniqueButtons.add(code.trim());
                }
            }
        }
        Set<String> validButtons = new LinkedHashSet<>();
        for (Map<String, Object> button : sysRoleMapper.getButtonCatalog()) {
            String code = button.get("action_name") == null ? "" : String.valueOf(button.get("action_name")).trim();
            if (!code.isEmpty()) {
                validButtons.add(code);
            }
        }
        uniqueButtons.removeIf(code -> !validButtons.contains(code));
        for (String code : uniqueButtons) {
            sysRoleMapper.insertButtonPermission(roleId, code);
        }
    }
    public Map<String, Object> getPermissionCatalog() {
        Map<String, Object> result = new HashMap<>();
        result.put("menus", sysRoleMapper.getMenuCatalog());
        result.put("buttons", sysRoleMapper.getButtonCatalog());
        return result;
    }
}
