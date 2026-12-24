-- Instrument match code used by collector uploads.
-- Safe to run once on an existing database.

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_sbdjb'
      AND COLUMN_NAME = 'yqdzbm'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_sbdjb ADD COLUMN yqdzbm VARCHAR(64) NULL AFTER sbbm',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE sys_sbdjb
SET yqdzbm = sbdm
WHERE (yqdzbm IS NULL OR yqdzbm = '')
  AND sbdm IS NOT NULL
  AND sbdm <> '';

SET @index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_sbdjb'
      AND INDEX_NAME = 'uk_sys_sbdjb_yqdzbm'
);
SET @ddl = IF(@index_exists = 0,
    'ALTER TABLE sys_sbdjb ADD UNIQUE KEY uk_sys_sbdjb_yqdzbm (yqdzbm)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
