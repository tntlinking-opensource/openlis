package com.lis.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.lis.entity.SysRole;
import org.apache.ibatis.annotations.Delete;
import org.apache.ibatis.annotations.Insert;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;
import org.apache.ibatis.annotations.Select;
import org.apache.ibatis.annotations.Update;

import java.util.List;
import java.util.Map;

@Mapper
public interface SysRoleMapper extends BaseMapper<SysRole> {

    @Select("<script>" +
            "SELECT role_id, role_code, role_name, status, remark, create_time, update_time " +
            "FROM sys_role WHERE 1 = 1 " +
            "<if test='keyword != null and keyword != \"\"'>" +
            " AND (role_code LIKE CONCAT('%', #{keyword}, '%') OR role_name LIKE CONCAT('%', #{keyword}, '%'))" +
            "</if>" +
            "<if test='status != null'> AND status = #{status}</if>" +
            " ORDER BY status DESC, role_id ASC" +
            "</script>")
    List<SysRole> listRoles(@Param("keyword") String keyword, @Param("status") Integer status);

    @Select("SELECT COUNT(*) FROM sys_czydm WHERE role_id = #{roleId}")
    Long countUsersByRoleId(@Param("roleId") Long roleId);

    @Select("SELECT menu_code FROM sys_role_menu WHERE role_id = #{roleId} ORDER BY menu_code")
    List<String> selectMenuCodes(@Param("roleId") Long roleId);

    @Select("SELECT button_code FROM sys_role_button WHERE role_id = #{roleId} ORDER BY button_code")
    List<String> selectButtonCodes(@Param("roleId") Long roleId);

    @Delete("DELETE FROM sys_role_menu WHERE role_id = #{roleId}")
    void deleteMenuPermissions(@Param("roleId") Long roleId);

    @Delete("DELETE FROM sys_role_button WHERE role_id = #{roleId}")
    void deleteButtonPermissions(@Param("roleId") Long roleId);

    @Insert("INSERT IGNORE INTO sys_role_menu (role_id, menu_code) VALUES (#{roleId}, #{menuCode})")
    void insertMenuPermission(@Param("roleId") Long roleId, @Param("menuCode") String menuCode);

    @Insert("INSERT IGNORE INTO sys_role_button (role_id, button_code) VALUES (#{roleId}, #{buttonCode})")
    void insertButtonPermission(@Param("roleId") Long roleId, @Param("buttonCode") String buttonCode);

    @Update("UPDATE sys_czydm SET glybz = #{adminFlag} WHERE role_id = #{roleId}")
    void updateAdminFlagByRole(@Param("roleId") Long roleId, @Param("adminFlag") boolean adminFlag);

    @Select("SELECT r.role_code FROM sys_czydm c " +
            "JOIN sys_role r ON r.role_id = c.role_id " +
            "WHERE c.czydm = #{czydm} AND r.status = 1 LIMIT 1")
    String selectActiveRoleCode(@Param("czydm") String czydm);

    @Select("SELECT DISTINCT rm.menu_code FROM sys_czydm c " +
            "JOIN sys_role r ON r.role_id = c.role_id AND r.status = 1 " +
            "JOIN sys_role_menu rm ON rm.role_id = r.role_id " +
            "WHERE c.czydm = #{czydm}")
    List<String> selectActiveRoleMenuCodes(@Param("czydm") String czydm);

    @Select("SELECT xldm FROM sys_qxxl WHERE xldm IS NOT NULL AND xldm <> ''")
    List<String> selectAllMenuCodes();

    @Select("SELECT DISTINCT rb.button_code FROM sys_czydm c " +
            "JOIN sys_role r ON r.role_id = c.role_id AND r.status = 1 " +
            "JOIN sys_role_button rb ON rb.role_id = r.role_id " +
            "WHERE c.czydm = #{czydm}")
    List<String> selectActiveRoleButtonCodes(@Param("czydm") String czydm);

    @Select("SELECT DISTINCT action_name FROM sys_mkb " +
            "WHERE action_name IS NOT NULL AND action_name <> ''")
    List<String> selectAllButtonCodes();

    @Select("SELECT z.zxtid, z.zxtjc, z.zxtmc, d.dldm, d.dlmc, x.xldm, x.xlmc, x.parent_xldm, x.bz " +
            "FROM sys_qxxl x " +
            "JOIN sys_qxdl d ON d.dldm = x.dldm " +
            "LEFT JOIN sys_zxtmc z ON z.zxtid = d.zxtid " +
            "ORDER BY z.zxtid, d.dldm, x.xldm")
    List<Map<String, Object>> getMenuCatalog();

    @Select("SELECT m.mkdm, m.zxtid, z.zxtjc, z.zxtmc, m.frm_name, m.frm_caption, " +
            "m.mkfl, m.action_name, m.caption, m.xldm " +
            "FROM sys_mkb m " +
            "LEFT JOIN sys_zxtmc z ON z.zxtid = m.zxtid " +
            "ORDER BY m.zxtid, m.mkfl, m.mkdm")
    List<Map<String, Object>> getButtonCatalog();
}
