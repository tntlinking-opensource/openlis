-- 组合项目申请单收费状态：仅 charge_status = 1 的申请单允许同步到 LIS。

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'lis_interface_order_combo'
      AND COLUMN_NAME = 'charge_status'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE lis_interface_order_combo ADD COLUMN charge_status VARCHAR(20) NOT NULL DEFAULT ''0'' AFTER source_status',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE lis_interface_order_combo
SET charge_status = '0'
WHERE charge_status IS NULL OR charge_status = '';
