-- 质控规则套与规则明细：支持自定义质控规则
-- 配套：sys_zkpd.gztid 绑定规则套

CREATE TABLE IF NOT EXISTS zk_gzt (
    gztid INT PRIMARY KEY AUTO_INCREMENT,
    gztbh VARCHAR(50) DEFAULT NULL COMMENT '规则套编号',
    gztmc VARCHAR(200) NOT NULL COMMENT '规则套名称',
    gzsm VARCHAR(500) DEFAULT NULL COMMENT '规则套说明',
    xh INT NOT NULL DEFAULT 0 COMMENT '排序号',
    sybz TINYINT NOT NULL DEFAULT 1 COMMENT '使用标志: 1=启用, 0=停用',
    cjsj DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    xgsj DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    UNIQUE KEY uk_gztbh (gztbh)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控规则套';

CREATE TABLE IF NOT EXISTS zk_gzmx (
    gzid INT PRIMARY KEY AUTO_INCREMENT,
    gztid INT NOT NULL COMMENT '规则套ID',
    gzdm VARCHAR(50) NOT NULL COMMENT '规则代码',
    gzmc VARCHAR(100) NOT NULL COMMENT '规则名称',
    gzms VARCHAR(500) DEFAULT NULL COMMENT '规则描述',
    xh INT NOT NULL DEFAULT 0 COMMENT '排序号',
    sybz TINYINT NOT NULL DEFAULT 1 COMMENT '使用标志: 1=启用, 0=停用',
    INDEX idx_gztid (gztid),
    UNIQUE KEY uk_gztid_gzdm (gztid, gzdm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控规则明细';

SET @zkpd_col_exists = (
  SELECT COUNT(*) FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_zkpd' AND COLUMN_NAME = 'gztid'
);
SET @zkpd_col_sql = IF(
  @zkpd_col_exists = 0,
  'ALTER TABLE sys_zkpd ADD COLUMN gztid INT DEFAULT NULL COMMENT ''绑定质控规则套ID''',
  'SELECT 1'
);
PREPARE zkpd_col_stmt FROM @zkpd_col_sql;
EXECUTE zkpd_col_stmt;
DEALLOCATE PREPARE zkpd_col_stmt;

INSERT IGNORE INTO zk_gzt (gztbh, gztmc, gzsm, xh, sybz) VALUES
('QC01', '1-2S/4-1S', '基础单规则与4-1S组合', 1, 1),
('QC02', '1-3S/2-2S/R-4S/4-1S/10X (Westgard)', 'Westgard经典多规则，10X同侧', 2, 1),
('QC03', '1-3S/2-2S/R-4S/4-1S 或 12X', 'Westgard多规则，12X作为可选规则', 3, 1),
('QC04', '1-3S/2-2S/R-4S/4-1S/8X 或 12X', 'Westgard多规则，8X/12X同侧', 4, 1),
('QC05', '1-3S/2-2S/R-4S/4-1S/12X', 'Westgard多规则，强制12X同侧', 5, 1);

INSERT IGNORE INTO zk_gzmx (gztid, gzdm, gzmc, gzms, xh, sybz)
SELECT g.gztid, r.gzdm, r.gzdm, r.gzms, r.xh, 1
FROM zk_gzt g
JOIN (
  SELECT 'QC01' AS gztbh, '1-2S' AS gzdm, '连续1个结果超过2倍标准差' AS gzms, 1 AS xh
  UNION ALL SELECT 'QC01', '4-1S', '四个连续的质控测定值同时超过 X-1S 或 X+1S', 2
  UNION ALL SELECT 'QC02', '1-3S', '连续1个结果超过3倍标准差', 1
  UNION ALL SELECT 'QC02', '2-2S', '连续2个结果超过2倍标准差', 2
  UNION ALL SELECT 'QC02', 'R-4S', '同批两个结果之差超过4倍标准差，为违背此规则', 3
  UNION ALL SELECT 'QC02', '4-1S', '四个连续的质控测定值同时超过 X-1S 或 X+1S', 4
  UNION ALL SELECT 'QC02', '10X', '十个连续的质控测定值落在平均数同一侧', 5
  UNION ALL SELECT 'QC03', '1-3S', '连续1个结果超过3倍标准差', 1
  UNION ALL SELECT 'QC03', '2-2S', '连续2个结果超过2倍标准差', 2
  UNION ALL SELECT 'QC03', 'R-4S', '同批两个结果之差超过4倍标准差，为违背此规则', 3
  UNION ALL SELECT 'QC03', '4-1S', '四个连续的质控测定值同时超过 X-1S 或 X+1S', 4
  UNION ALL SELECT 'QC03', '12X', '十二个连续的质控测定值落在平均数(X)的同一侧', 5
  UNION ALL SELECT 'QC04', '1-3S', '连续1个结果超过3倍标准差', 1
  UNION ALL SELECT 'QC04', '2-2S', '连续2个结果超过2倍标准差', 2
  UNION ALL SELECT 'QC04', 'R-4S', '同批两个结果之差超过4倍标准差，为违背此规则', 3
  UNION ALL SELECT 'QC04', '4-1S', '四个连续的质控测定值同时超过 X-1S 或 X+1S', 4
  UNION ALL SELECT 'QC04', '8X', '八个连续的质控测定值落在平均数同一侧', 5
  UNION ALL SELECT 'QC04', '12X', '十二个连续的质控测定值落在平均数(X)的同一侧', 6
  UNION ALL SELECT 'QC05', '1-3S', '连续1个结果超过3倍标准差', 1
  UNION ALL SELECT 'QC05', '2-2S', '连续2个结果超过2倍标准差', 2
  UNION ALL SELECT 'QC05', 'R-4S', '同批两个结果之差超过4倍标准差，为违背此规则', 3
  UNION ALL SELECT 'QC05', '4-1S', '四个连续的质控测定值同时超过 X-1S 或 X+1S', 4
  UNION ALL SELECT 'QC05', '12X', '十二个连续的质控测定值落在平均数(X)的同一侧', 5
) r ON r.gztbh = g.gztbh;
