-- Channel value settings and collector ingestion support.
-- Safe to run once on the local database before starting the updated server.

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjdzb' AND COLUMN_NAME = 'jstdz'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjdzb ADD COLUMN jstdz VARCHAR(50) NULL AFTER xmdm',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjdzb' AND COLUMN_NAME = 'xdtd'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjdzb ADD COLUMN xdtd VARCHAR(50) NULL AFTER jstdz',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjdzb' AND COLUMN_NAME = 'xmjc'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjdzb ADD COLUMN xmjc VARCHAR(50) NULL AFTER yqxmdw',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE sys_cjdzb
SET jstdz = xmdm
WHERE (jstdz IS NULL OR jstdz = '')
  AND xmdm IS NOT NULL
  AND xmdm <> '';

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjysz_zb' AND COLUMN_NAME = 'sample_no'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjysz_zb ADD COLUMN sample_no VARCHAR(50) NULL AFTER syh, ADD INDEX idx_sys_cjysz_zb_sample (hb_sb_djid, sample_no)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_cjysz_zb' AND COLUMN_NAME = 'brxm'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cjysz_zb ADD COLUMN brxm VARCHAR(50) NULL AFTER sample_no',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

CREATE TABLE IF NOT EXISTS sys_cj_event (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id VARCHAR(64) NOT NULL,
    sb_djid INT NULL,
    sample_no VARCHAR(50) NULL,
    brxx_id INT NULL,
    cjid INT NULL,
    status VARCHAR(20) NOT NULL,
    message VARCHAR(500) NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_cj_event_event_id (event_id),
    KEY idx_sys_cj_event_sample (sample_no, sb_djid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
