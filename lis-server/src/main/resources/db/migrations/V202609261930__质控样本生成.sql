-- 常规检验生成质控样本，并将样本结果回写到质控图。
-- bgxt_brxx.qc_zkpid 标记该样本来自哪个质控品；zk_nyzkjg.source_brxx_id 防止重复生成。

SET @qc_sample_column_sql = (
  SELECT IF(COUNT(*) = 0,
            'ALTER TABLE bgxt_brxx ADD COLUMN qc_zkpid INT NULL COMMENT ''关联质控品ID'' AFTER source_flag',
            'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bgxt_brxx'
    AND COLUMN_NAME = 'qc_zkpid'
);
PREPARE qc_sample_column_stmt FROM @qc_sample_column_sql;
EXECUTE qc_sample_column_stmt;
DEALLOCATE PREPARE qc_sample_column_stmt;

SET @qc_sample_index_sql = (
  SELECT IF(COUNT(*) = 0,
            'CREATE INDEX idx_bgxt_brxx_qc ON bgxt_brxx (qc_zkpid, sb_djid, jyrq)',
            'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'bgxt_brxx'
    AND INDEX_NAME = 'idx_bgxt_brxx_qc'
);
PREPARE qc_sample_index_stmt FROM @qc_sample_index_sql;
EXECUTE qc_sample_index_stmt;
DEALLOCATE PREPARE qc_sample_index_stmt;

SET @qc_result_source_sql = (
  SELECT IF(COUNT(*) = 0,
            'ALTER TABLE zk_nyzkjg ADD COLUMN source_brxx_id INT NULL COMMENT ''来源质控样本ID'' AFTER zkxmid',
            'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'zk_nyzkjg'
    AND COLUMN_NAME = 'source_brxx_id'
);
PREPARE qc_result_source_stmt FROM @qc_result_source_sql;
EXECUTE qc_result_source_stmt;
DEALLOCATE PREPARE qc_result_source_stmt;

SET @qc_result_unique_sql = (
  SELECT IF(COUNT(*) = 0,
            'CREATE UNIQUE INDEX uk_zk_nyzkjg_source ON zk_nyzkjg (source_brxx_id, zkxmid)',
            'SELECT 1')
  FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'zk_nyzkjg'
    AND INDEX_NAME = 'uk_zk_nyzkjg_source'
);
PREPARE qc_result_unique_stmt FROM @qc_result_unique_sql;
EXECUTE qc_result_unique_stmt;
DEALLOCATE PREPARE qc_result_unique_stmt;
