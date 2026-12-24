-- Role permission hierarchy: big menu -> small menu -> page -> page buttons.
-- sys_qxxl.parent_xldm links a page permission to its small menu.
-- sys_mkb.xldm links an action button to its page permission.

SET @parent_xldm_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_qxxl' AND COLUMN_NAME = 'parent_xldm'
);
SET @parent_xldm_ddl = IF(
    @parent_xldm_exists = 0,
    'ALTER TABLE sys_qxxl ADD COLUMN parent_xldm VARCHAR(50) NULL AFTER dldm',
    'SELECT 1'
);
PREPARE parent_xldm_stmt FROM @parent_xldm_ddl;
EXECUTE parent_xldm_stmt;
DEALLOCATE PREPARE parent_xldm_stmt;

SET @button_xldm_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_mkb' AND COLUMN_NAME = 'xldm'
);
SET @button_xldm_ddl = IF(
    @button_xldm_exists = 0,
    'ALTER TABLE sys_mkb ADD COLUMN xldm VARCHAR(50) NULL AFTER mkfl',
    'SELECT 1'
);
PREPARE button_xldm_stmt FROM @button_xldm_ddl;
EXECUTE button_xldm_stmt;
DEALLOCATE PREPARE button_xldm_stmt;

INSERT INTO sys_qxdl (zxtid, dldm, dlmc, kmjs)
SELECT 1, 'system', '系统设置', 0
WHERE NOT EXISTS (SELECT 1 FROM sys_qxdl WHERE dldm = 'system');

INSERT INTO sys_qxxl (dldm, parent_xldm, xldm, xlmc, bz)
VALUES
('system', NULL, 'system_interface', '接口管理', 0),
('system', 'system_interface', 'interface_source', '接口信息来源', 0),
('system', 'system_interface', 'interface_combo', '接口组合项目信息', 0),
('system', 'system_interface', 'interface_item', '接口检验信息', 0),
('system', 'system_interface', 'interface_user', '接口用户信息', 0),
('system', 'system_interface', 'interface_dept', '接口科室信息', 0),
('system', 'system_interface', 'interface_task', '接口定时任务管理', 0),
('system', 'system_interface', 'interface_task_log', '接口定时任务日志', 0),
('system', 'system_interface', 'interface_log', '接口日志查询', 0)
ON DUPLICATE KEY UPDATE
    parent_xldm = VALUES(parent_xldm),
    xlmc = VALUES(xlmc),
    bz = VALUES(bz);

INSERT INTO sys_mkb (mkdm, zxtid, frm_name, frm_caption, mkfl, xldm, action_name, caption, bz)
VALUES
(26, 1, 'InterfaceSource', '接口信息来源', '系统设置', 'interface_source', 'addInterfaceSource', '新增', 0),
(27, 1, 'InterfaceSource', '接口信息来源', '系统设置', 'interface_source', 'editInterfaceSource', '编辑', 0),
(28, 1, 'InterfaceSource', '接口信息来源', '系统设置', 'interface_source', 'testInterfaceSource', '测试连接', 0),
(29, 1, 'InterfaceSource', '接口信息来源', '系统设置', 'interface_source', 'deleteInterfaceSource', '删除', 0),
(30, 1, 'InterfaceMirror', '接口组合项目信息', '系统设置', 'interface_combo', 'interfaceMirrorSync', '手动同步', 0),
(31, 1, 'InterfaceMirror', '接口检验信息', '系统设置', 'interface_item', 'interfaceMirrorAdd', '新增', 0),
(32, 1, 'InterfaceMirror', '接口组合项目信息', '系统设置', 'interface_combo', 'interfaceMirrorEdit', '编辑', 0),
(33, 1, 'InterfaceMirror', '接口组合项目信息', '系统设置', 'interface_combo', 'interfaceMirrorDelete', '删除', 0),
(34, 1, 'InterfaceTask', '接口定时任务管理', '系统设置', 'interface_task', 'interfaceTaskAdd', '新增任务', 0),
(35, 1, 'InterfaceTask', '接口定时任务管理', '系统设置', 'interface_task', 'interfaceTaskRun', '立即执行', 0),
(36, 1, 'InterfaceTask', '接口定时任务管理', '系统设置', 'interface_task', 'interfaceTaskEdit', '编辑', 0),
(37, 1, 'InterfaceTask', '接口定时任务管理', '系统设置', 'interface_task', 'interfaceTaskDelete', '删除', 0),
(38, 1, 'InterfaceConfig', '接口同步参数配置', '系统设置', 'interface_task', 'interfaceSyncConfigAdd', '新增配置', 0),
(39, 1, 'InterfaceConfig', '接口同步参数配置', '系统设置', 'interface_task', 'interfaceSyncConfigEdit', '编辑', 0),
(40, 1, 'InterfaceOrderRetry', '失败重试', '系统设置', 'interface_log', 'interfaceOrderRetry', '立即重试', 0),
(41, 1, 'InterfaceOrderRetry', '失败重试', '系统设置', 'interface_log', 'interfaceOrderIgnore', '忽略', 0)
ON DUPLICATE KEY UPDATE
    frm_name = VALUES(frm_name),
    frm_caption = VALUES(frm_caption),
    mkfl = VALUES(mkfl),
    xldm = VALUES(xldm),
    action_name = VALUES(action_name),
    caption = VALUES(caption),
    bz = VALUES(bz);

UPDATE sys_mkb SET xldm = CASE mkdm
    WHEN 1 THEN 'sample_entry'
    WHEN 2 THEN 'sample_entry'
    WHEN 3 THEN 'report_review'
    WHEN 4 THEN 'query_report'
    WHEN 5 THEN 'report_print'
    WHEN 6 THEN 'result_entry'
    WHEN 7 THEN 'qc_management'
    WHEN 8 THEN 'query_stat'
    WHEN 9 THEN 'fee_confirm'
    WHEN 10 THEN 'basic_instrument'
    WHEN 11 THEN 'basic_lab_item'
    WHEN 12 THEN 'basic_specimen'
    WHEN 14 THEN 'basic_dept'
    WHEN 15 THEN 'basic_staff'
    WHEN 16 THEN 'basic_template'
    WHEN 17 THEN 'basic_highlow'
    WHEN 18 THEN 'query_stat'
    WHEN 19 THEN 'fee_confirm'
    WHEN 20 THEN 'system_permission'
    WHEN 21 THEN 'basic_system_log'
    WHEN 22 THEN 'qc_evaluation'
    WHEN 23 THEN 'qc_data'
    ELSE xldm
END
WHERE mkdm BETWEEN 1 AND 23;
