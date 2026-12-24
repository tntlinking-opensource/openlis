-- Add demographic fields used by instrument reference ranges.
SET @ddl = IF(
    NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_xmckz' AND COLUMN_NAME = 'brxb'
    ),
    'ALTER TABLE sys_xmckz ADD COLUMN brxb TINYINT NOT NULL DEFAULT 0 COMMENT ''0=all,1=male,2=female'' AFTER bjzdx',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_xmckz' AND COLUMN_NAME = 'nlsgbz'
    ),
    'ALTER TABLE sys_xmckz ADD COLUMN nlsgbz TINYINT NOT NULL DEFAULT 0 COMMENT ''age range enabled'' AFTER brxb',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_xmckz' AND COLUMN_NAME = 'nllx'
    ),
    'ALTER TABLE sys_xmckz ADD COLUMN nllx VARCHAR(20) NULL COMMENT ''1=year,2=month,3=day,4=hour'' AFTER nlsgbz',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_xmckz'
          AND COLUMN_NAME = 'nllx' AND DATA_TYPE <> 'varchar'
    ),
    'ALTER TABLE sys_xmckz MODIFY COLUMN nllx VARCHAR(20) NULL COMMENT ''1=year,2=month,3=day,4=hour''',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_xmckz' AND COLUMN_NAME = 'nlsx'
    ),
    'ALTER TABLE sys_xmckz ADD COLUMN nlsx DECIMAL(12,3) NULL COMMENT ''age range start'' AFTER nllx',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    NOT EXISTS (
        SELECT 1 FROM information_schema.STATISTICS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_xmckz'
          AND INDEX_NAME = 'idx_xmid_instrument'
    ),
    'ALTER TABLE sys_xmckz ADD INDEX idx_xmid_instrument (xmid, sb_djid)',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @ddl = IF(
    NOT EXISTS (
        SELECT 1 FROM information_schema.COLUMNS
        WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_xmckz' AND COLUMN_NAME = 'nlxx'
    ),
    'ALTER TABLE sys_xmckz ADD COLUMN nlxx DECIMAL(12,3) NULL COMMENT ''age range end'' AFTER nlsx',
    'SELECT 1'
);
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
