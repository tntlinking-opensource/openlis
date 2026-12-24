-- 定性质控项目维护：保存可选的定性值顺序，靶值/在控低值/在控高值均从该序列中选择。
SET @qc_dx_fanwei_sql = (
    SELECT IF(
        COUNT(*) = 0,
        'ALTER TABLE zk_nyzkxm ADD COLUMN dx_fanwei VARCHAR(255) NULL COMMENT ''定性值范围，使用|分隔，例如 -|+/-|1+|2+|3+|4+'' AFTER dx_lx',
        'SELECT 1'
    )
    FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'zk_nyzkxm'
      AND COLUMN_NAME = 'dx_fanwei'
);
PREPARE qc_dx_fanwei_stmt FROM @qc_dx_fanwei_sql;
EXECUTE qc_dx_fanwei_stmt;
DEALLOCATE PREPARE qc_dx_fanwei_stmt;

UPDATE zk_nyzkxm
SET dx_fanwei = '-|+/-|1+|2+|3+|4+'
WHERE dx_lx = 1
  AND (dx_fanwei IS NULL OR dx_fanwei = '');
