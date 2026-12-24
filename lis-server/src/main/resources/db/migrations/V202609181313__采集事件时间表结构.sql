-- Adds instrument test time to collector event logs.
-- Safe to run once on an existing database.

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_cj_event'
      AND COLUMN_NAME = 'test_time'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE sys_cj_event ADD COLUMN test_time DATETIME NULL AFTER message',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE sys_cj_event
SET test_time = created_at
WHERE test_time IS NULL;
