-- Main instrument flag for automatic sample loading.
-- A combo or item can be configured on multiple instruments, but only one may be primary.

SET @combo_col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bgxt_yqxmzh'
    AND COLUMN_NAME = 'zybz'
);
SET @combo_col_sql = IF(
  @combo_col_exists = 0,
  'ALTER TABLE bgxt_yqxmzh ADD COLUMN zybz TINYINT NOT NULL DEFAULT 0 COMMENT ''主仪器标志''',
  'SELECT 1'
);
PREPARE combo_col_stmt FROM @combo_col_sql;
EXECUTE combo_col_stmt;
DEALLOCATE PREPARE combo_col_stmt;

SET @item_col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'sys_cjdzb'
    AND COLUMN_NAME = 'zybz'
);
SET @item_col_sql = IF(
  @item_col_exists = 0,
  'ALTER TABLE sys_cjdzb ADD COLUMN zybz TINYINT NOT NULL DEFAULT 0 COMMENT ''主仪器标志''',
  'SELECT 1'
);
PREPARE item_col_stmt FROM @item_col_sql;
EXECUTE item_col_stmt;
DEALLOCATE PREPARE item_col_stmt;
