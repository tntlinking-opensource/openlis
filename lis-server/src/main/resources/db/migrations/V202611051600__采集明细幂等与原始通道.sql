-- Prevent repeated unmatched collector results from creating duplicate raw details.
-- Existing rows are intentionally left unchanged because the old table did not retain
-- the original channel identity, so historical duplicates cannot be removed safely.

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjysz_mx' AND COLUMN_NAME = 'raw_channel_code'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjysz_mx ADD COLUMN raw_channel_code VARCHAR(100) NULL AFTER xmid',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjysz_mx' AND COLUMN_NAME = 'raw_channel_name'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjysz_mx ADD COLUMN raw_channel_name VARCHAR(200) NULL AFTER raw_channel_code',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjysz_mx' AND COLUMN_NAME = 'source_order'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjysz_mx ADD COLUMN source_order INT NULL AFTER raw_channel_name',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjysz_mx' AND COLUMN_NAME = 'dedupe_key'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjysz_mx ADD COLUMN dedupe_key VARCHAR(255) NULL AFTER source_order',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjysz_mx' AND INDEX_NAME = 'uk_cjysz_mx_dedupe'
);
SET @ddl = IF(@index_exists = 0,
    'ALTER TABLE sys_cjysz_mx ADD UNIQUE KEY uk_cjysz_mx_dedupe (cjid, dedupe_key)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
