-- 角色统一授权迁移
-- 1. 保留旧个人权限数据快照
-- 2. 将管理员标志同步为 SYS_ADMIN 角色
-- 3. 停止使用个人菜单、个人模块和角色模块权限表

SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        'CREATE TABLE IF NOT EXISTS sys_czyqx_backup_20261105 LIKE sys_czyqx',
        'SELECT 1'
    )
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_czyqx'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        'INSERT IGNORE INTO sys_czyqx_backup_20261105 SELECT * FROM sys_czyqx',
        'SELECT 1'
    )
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_czyqx'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        'CREATE TABLE IF NOT EXISTS sys_czymkqx_backup_20261105 LIKE sys_czymkqx',
        'SELECT 1'
    )
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_czymkqx'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        'INSERT IGNORE INTO sys_czymkqx_backup_20261105 SELECT * FROM sys_czymkqx',
        'SELECT 1'
    )
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_czymkqx'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        'CREATE TABLE IF NOT EXISTS sys_role_module_backup_20261105 LIKE sys_role_module',
        'SELECT 1'
    )
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_role_module'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @sql = (
    SELECT IF(
        COUNT(*) > 0,
        'INSERT IGNORE INTO sys_role_module_backup_20261105 SELECT * FROM sys_role_module',
        'SELECT 1'
    )
    FROM information_schema.TABLES
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_role_module'
);
PREPARE stmt FROM @sql;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE sys_czydm c
LEFT JOIN sys_role r ON r.role_id = c.role_id
SET c.glybz = CASE
    WHEN r.role_code = 'SYS_ADMIN' AND r.status = 1 THEN 1
    ELSE 0
END;

DROP TABLE IF EXISTS sys_czyqx;
DROP TABLE IF EXISTS sys_czymkqx;
DROP TABLE IF EXISTS sys_role_module;
