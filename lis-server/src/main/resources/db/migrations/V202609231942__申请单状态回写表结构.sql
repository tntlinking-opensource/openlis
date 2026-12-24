-- HIS 申请单状态回写配置
-- 默认关闭；启用前必须配置机构ID，并按 HIS 实际存储过程名称调整。
SET NAMES utf8mb4;

SET @schema_name = DATABASE();

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE lis_interface_datasource ADD COLUMN organize_id VARCHAR(50) NULL AFTER order_combo_view_name',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'lis_interface_datasource'
      AND COLUMN_NAME = 'organize_id'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE lis_interface_datasource ADD COLUMN order_status_callback_enabled TINYINT DEFAULT 0 AFTER organize_id',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'lis_interface_datasource'
      AND COLUMN_NAME = 'order_status_callback_enabled'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE lis_interface_datasource ADD COLUMN outpatient_status_procedure VARCHAR(150) DEFAULT ''listohis_Updatemzzt'' AFTER order_status_callback_enabled',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'lis_interface_datasource'
      AND COLUMN_NAME = 'outpatient_status_procedure'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE lis_interface_datasource ADD COLUMN inpatient_status_procedure VARCHAR(150) DEFAULT ''listohis_Updatelsyzzt'' AFTER outpatient_status_procedure',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'lis_interface_datasource'
      AND COLUMN_NAME = 'inpatient_status_procedure'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
