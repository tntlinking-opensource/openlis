-- 补全报告审核与结果查询相关字段。
-- schema.sql 中 bgxt_jyjg、bgxt_criticalvalue 的字段落后于 Mapper，
-- 导致报告审核列表报 Unknown column 'gdbj' / 'report_id'。
-- 本脚本按列存在性判断，可重复执行。

SET NAMES utf8mb4;

-- ---------------------------------------------------------------------------
-- bgxt_jyjg: Mapper 引用但 schema.sql 未定义的字段
-- ---------------------------------------------------------------------------
SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'zhid'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN zhid INT NULL COMMENT ''组合项目ID'' AFTER brxx_id',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'ckzgx'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN ckzgx VARCHAR(50) NULL COMMENT ''参考值上限''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'ckzdx'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN ckzdx VARCHAR(50) NULL COMMENT ''参考值下限''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'bjzgx'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN bjzgx VARCHAR(50) NULL COMMENT ''危急值上限''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'bjzdx'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN bjzdx VARCHAR(50) NULL COMMENT ''危急值下限''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'gdbj'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN gdbj VARCHAR(20) NULL COMMENT ''高低标志''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'cjmxid'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN cjmxid INT NULL COMMENT ''采集明细ID''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND COLUMN_NAME = 'zfbz'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_jyjg ADD COLUMN zfbz TINYINT NOT NULL DEFAULT 0 COMMENT ''作废标志: 0=有效, 1=作废''',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_jyjg' AND INDEX_NAME = 'idx_zhid'
);
SET @ddl = IF(@index_exists = 0,
    'CREATE INDEX idx_zhid ON bgxt_jyjg (zhid)',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- ---------------------------------------------------------------------------
-- bgxt_criticalvalue: 原表用大写列名(ReportId/CancelDate/AddDate/AddOperName)，
-- Mapper 使用下划线列名，需补别名列并同步已有数据。
-- ---------------------------------------------------------------------------
SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_criticalvalue' AND COLUMN_NAME = 'report_id'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_criticalvalue ADD COLUMN report_id INT NULL',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_criticalvalue' AND COLUMN_NAME = 'cancel_date'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_criticalvalue ADD COLUMN cancel_date DATETIME NULL',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_criticalvalue' AND COLUMN_NAME = 'add_date'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_criticalvalue ADD COLUMN add_date DATETIME NULL',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_criticalvalue' AND COLUMN_NAME = 'add_oper_name'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_criticalvalue ADD COLUMN add_oper_name VARCHAR(100) NULL',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'bgxt_criticalvalue' AND COLUMN_NAME = 'xmdm_key'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_criticalvalue ADD COLUMN xmdm_key VARCHAR(50) NULL',
    'SELECT 1');
PREPARE stmt FROM @ddl; EXECUTE stmt; DEALLOCATE PREPARE stmt;

-- 把原大写列的数据同步到新增下划线列
UPDATE bgxt_criticalvalue SET report_id = ReportId WHERE report_id IS NULL AND ReportId IS NOT NULL;
UPDATE bgxt_criticalvalue SET cancel_date = CancelDate WHERE cancel_date IS NULL AND CancelDate IS NOT NULL;
UPDATE bgxt_criticalvalue SET add_date = AddDate WHERE add_date IS NULL AND AddDate IS NOT NULL;
UPDATE bgxt_criticalvalue SET add_oper_name = AddOperName WHERE add_oper_name IS NULL AND AddOperName IS NOT NULL;
