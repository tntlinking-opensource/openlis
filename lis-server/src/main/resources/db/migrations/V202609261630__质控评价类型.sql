-- Add evaluation type and QC item binding to QC evaluations.

SET @qc_eval_pjlx_sql = (
  SELECT IF(COUNT(*) = 0,
            'ALTER TABLE zk_nykpj ADD COLUMN pjlx VARCHAR(20) NULL AFTER zkpid',
            'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'zk_nykpj'
    AND COLUMN_NAME = 'pjlx'
);
PREPARE qc_eval_pjlx_stmt FROM @qc_eval_pjlx_sql;
EXECUTE qc_eval_pjlx_stmt;
DEALLOCATE PREPARE qc_eval_pjlx_stmt;

SET @qc_eval_zkxmid_sql = (
  SELECT IF(COUNT(*) = 0,
            'ALTER TABLE zk_nykpj ADD COLUMN zkxmid INT NULL AFTER pjlx',
            'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'zk_nykpj'
    AND COLUMN_NAME = 'zkxmid'
);
PREPARE qc_eval_zkxmid_stmt FROM @qc_eval_zkxmid_sql;
EXECUTE qc_eval_zkxmid_stmt;
DEALLOCATE PREPARE qc_eval_zkxmid_stmt;

ALTER TABLE zk_nykpj
  MODIFY COLUMN pjmd VARCHAR(255) NULL,
  MODIFY COLUMN pjjg TEXT NULL;

UPDATE zk_nykpj
SET pjlx = CONVERT(0xE8B4A8E68EA7E8AF84E4BBB7 USING utf8mb4)
WHERE pjlx IS NULL OR pjlx = '';

ALTER TABLE zk_nykpj
  MODIFY COLUMN pjlx VARCHAR(20) NOT NULL;
