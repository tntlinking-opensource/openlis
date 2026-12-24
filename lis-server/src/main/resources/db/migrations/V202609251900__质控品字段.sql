-- 质控品补充字段：对齐质控品维护界面
SET @qc_product_fields_sql = (
  SELECT CONCAT('ALTER TABLE sys_zkpd ', GROUP_CONCAT(CONCAT('ADD COLUMN ', f.column_name, ' ', f.column_def) SEPARATOR ', '))
  FROM (
    SELECT 'qyrq' AS column_name, 'DATE NULL COMMENT ''启用日期''' AS column_def
    UNION ALL SELECT 'sp', 'VARCHAR(50) NULL COMMENT ''质控水平'''
    UNION ALL SELECT 'gysmc', 'VARCHAR(100) NULL COMMENT ''供应商名称'''
    UNION ALL SELECT 'zbbh', 'VARCHAR(50) NULL COMMENT ''质控标本编号'''
    UNION ALL SELECT 'jyff', 'VARCHAR(100) NULL COMMENT ''检验方法'''
    UNION ALL SELECT 'zkplcs', 'INT NULL COMMENT ''质控频率次数'''
    UNION ALL SELECT 'xczksj', 'DATETIME NULL COMMENT ''下次质控时间'''
    UNION ALL SELECT 'zkplts', 'INT NULL COMMENT ''质控频率天数'''
    UNION ALL SELECT 'tybz', 'TINYINT NOT NULL DEFAULT 0 COMMENT ''停用标志'''
    UNION ALL SELECT 'zkcxsj', 'DATETIME NULL COMMENT ''质控查询时间'''
  ) f
  LEFT JOIN information_schema.COLUMNS c
    ON c.TABLE_SCHEMA = DATABASE()
   AND c.TABLE_NAME = 'sys_zkpd'
   AND c.COLUMN_NAME = f.column_name
  WHERE c.COLUMN_NAME IS NULL
);
SET @qc_product_fields_sql = IFNULL(@qc_product_fields_sql, 'SELECT 1');
PREPARE qc_product_fields_stmt FROM @qc_product_fields_sql;
EXECUTE qc_product_fields_stmt;
DEALLOCATE PREPARE qc_product_fields_stmt;