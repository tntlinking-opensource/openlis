-- 质控规则库：存放可复用的常用质控规则，供规则套快速引用
CREATE TABLE IF NOT EXISTS zk_gz_dict (
    djid INT PRIMARY KEY AUTO_INCREMENT,
    gzdm VARCHAR(50) NOT NULL COMMENT '规则代码',
    gzmc VARCHAR(100) NOT NULL COMMENT '规则名称',
    gzms VARCHAR(500) DEFAULT NULL COMMENT '规则描述',
    xh INT NOT NULL DEFAULT 0 COMMENT '排序号',
    sybz TINYINT NOT NULL DEFAULT 1 COMMENT '使用标志: 1=启用, 0=停用',
    cjsj DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
    xgsj DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '修改时间',
    UNIQUE KEY uk_gzdm (gzdm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控规则库';

INSERT IGNORE INTO zk_gz_dict (gzdm, gzmc, gzms, xh, sybz) VALUES
('1-2S', '1-2S', '连续1个结果超过2倍标准差', 1, 1),
('1-3S', '1-3S', '连续1个结果超过3倍标准差', 2, 1),
('2-2S', '2-2S', '连续2个结果超过2倍标准差', 3, 1),
('R-4S', 'R-4S', '同批两个结果之差超过4倍标准差，为违背此规则', 4, 1),
('4-1S', '4-1S', '四个连续的质控测定值同时超过 X-1S 或 X+1S', 5, 1),
('8X', '8X', '八个连续的质控测定值落在平均数同一侧', 6, 1),
('9X', '9X', '九个连续的质控测定值落在平均数同一侧', 7, 1),
('10X', '10X', '十个连续的质控测定值落在平均数同一侧', 8, 1),
('12X', '12X', '十二个连续的质控测定值落在平均数(X)的同一侧', 9, 1);

-- 已存在于规则套中的自定义规则，回填到规则库，避免历史规则丢失
INSERT IGNORE INTO zk_gz_dict (gzdm, gzmc, gzms, xh, sybz)
SELECT gzdm, MIN(gzmc), MIN(gzms), 100, 1
FROM zk_gzmx
WHERE gzdm IS NOT NULL AND gzdm <> ''
GROUP BY gzdm;