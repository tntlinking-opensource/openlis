-- 质控试剂主数据：质控品通过 sjid 关联试剂
CREATE TABLE IF NOT EXISTS qc_reagent (
    sjid INT PRIMARY KEY AUTO_INCREMENT,
    sjmc VARCHAR(100) NOT NULL COMMENT '试剂名称',
    ph VARCHAR(50) NOT NULL COMMENT '试剂批号',
    qyrq DATE NOT NULL COMMENT '启用日期',
    sxrq DATE NOT NULL COMMENT '失效日期',
    sccj VARCHAR(100) DEFAULT NULL COMMENT '生产厂家',
    bz VARCHAR(500) DEFAULT NULL COMMENT '备注',
    sybz TINYINT NOT NULL DEFAULT 1 COMMENT '使用标志: 1=启用, 0=停用',
    cjsj DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    xgsj DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    UNIQUE KEY uk_reagent_name_batch (sjmc, ph),
    INDEX idx_reagent_expiry (sxrq)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控试剂信息';

SET @zkpd_sjid_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_zkpd' AND COLUMN_NAME = 'sjid'
);
SET @zkpd_sjid_sql = IF(
  @zkpd_sjid_exists = 0,
  'ALTER TABLE sys_zkpd ADD COLUMN sjid INT DEFAULT NULL COMMENT ''关联质控试剂ID''',
  'SELECT 1'
);
PREPARE zkpd_sjid_stmt FROM @zkpd_sjid_sql;
EXECUTE zkpd_sjid_stmt;
DEALLOCATE PREPARE zkpd_sjid_stmt;

INSERT IGNORE INTO qc_reagent (sjmc, ph, qyrq, sxrq, sccj, bz, sybz) VALUES
('生化质控试剂（水平2）', 'BIO-QC-202601', '2026-01-01', '2027-12-31', 'Randox', '生化项目日常质控试剂', 1),
('血常规质控试剂', 'HEMA-QC-202601', '2026-01-01', '2027-12-31', 'Sysmex', '血常规项目日常质控试剂', 1),
('免疫质控试剂', 'IMM-QC-202601', '2026-01-01', '2027-12-31', 'Bio-Rad', '免疫项目日常质控试剂', 1);
