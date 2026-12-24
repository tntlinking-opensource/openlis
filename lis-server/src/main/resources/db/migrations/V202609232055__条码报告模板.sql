-- 网页设计器条码模板支持
SET NAMES utf8mb4;
SET @schema_name = DATABASE();

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE sys_report_template ADD COLUMN template_category VARCHAR(20) NOT NULL DEFAULT ''REPORT'' AFTER template_type',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'sys_report_template'
      AND COLUMN_NAME = 'template_category'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE sys_report_template ADD COLUMN paper_width_mm DECIMAL(8,2) NULL AFTER bgmc',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'sys_report_template'
      AND COLUMN_NAME = 'paper_width_mm'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE sys_report_template ADD COLUMN paper_height_mm DECIMAL(8,2) NULL AFTER paper_width_mm',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'sys_report_template'
      AND COLUMN_NAME = 'paper_height_mm'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE sys_report_template ADD INDEX idx_report_template_category (template_category, status, mr)',
        'SELECT 1'
    )
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = @schema_name
      AND TABLE_NAME = 'sys_report_template'
      AND INDEX_NAME = 'idx_report_template_category'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
