-- 修复角色权限目录中的错误编码和重复数据。
-- report_review 统一保留在“样本管理”分类下，只保留一条权限记录。

UPDATE sys_qxxl
SET xlmc = '医生报告查询'
WHERE xldm = 'query_doctor_report';

DELETE FROM sys_qxxl
WHERE dldm = 'report_work' AND xldm = 'report_review';

DELETE FROM sys_qxdl
WHERE dldm = 'report_work';

INSERT INTO sys_qxdl (zxtid, dldm, dlmc, kmjs)
SELECT 1, 'sample', '样本管理', 0
WHERE NOT EXISTS (
    SELECT 1 FROM sys_qxdl WHERE dldm = 'sample'
);

INSERT INTO sys_qxxl (dldm, parent_xldm, xldm, xlmc, bz)
SELECT 'sample', NULL, 'report_review', '报告审核', 0
WHERE NOT EXISTS (
    SELECT 1 FROM sys_qxxl WHERE xldm = 'report_review'
);

UPDATE sys_qxxl
SET dldm = 'sample', parent_xldm = NULL, xlmc = '报告审核'
WHERE xldm = 'report_review';

SET @qxxl_unique_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_qxxl'
      AND INDEX_NAME = 'uk_sys_qxxl_xldm'
);
SET @qxxl_unique_ddl = IF(
    @qxxl_unique_exists = 0,
    'ALTER TABLE sys_qxxl ADD UNIQUE KEY uk_sys_qxxl_xldm (xldm)',
    'SELECT 1'
);
PREPARE qxxl_unique_stmt FROM @qxxl_unique_ddl;
EXECUTE qxxl_unique_stmt;
DEALLOCATE PREPARE qxxl_unique_stmt;

SET @qxdl_unique_exists = (
    SELECT COUNT(*)
    FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_qxdl'
      AND INDEX_NAME = 'uk_sys_qxdl_dldm'
);
SET @qxdl_unique_ddl = IF(
    @qxdl_unique_exists = 0,
    'ALTER TABLE sys_qxdl ADD UNIQUE KEY uk_sys_qxdl_dldm (dldm)',
    'SELECT 1'
);
PREPARE qxdl_unique_stmt FROM @qxdl_unique_ddl;
EXECUTE qxdl_unique_stmt;
DEALLOCATE PREPARE qxdl_unique_stmt;
