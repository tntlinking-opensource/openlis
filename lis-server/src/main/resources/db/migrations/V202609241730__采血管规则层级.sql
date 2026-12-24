-- 核管规则层级：大规则 -> 小规则（标本类型） -> 检验项目。
-- 大规则用于区分生化、免疫、常规、凝血等业务域，小规则用于落实具体管型。

INSERT INTO gzsz_zb (dlid, dlmc, isuse) VALUES
  (1, '常规检验', 1),
  (2, '生化', 1),
  (3, '免疫', 1),
  (4, '凝血', 1),
  (5, '体液', 1),
  (6, '外送', 1)
ON DUPLICATE KEY UPDATE dlmc = VALUES(dlmc), isuse = VALUES(isuse);

UPDATE gzsz_mx SET dlid = 1, xlmc = '全血', yxxh = 1, isuse = 1 WHERE xlbh = 1;
UPDATE gzsz_mx SET dlid = 1, xlmc = '血清', yxxh = 2, isuse = 1 WHERE xlbh = 2;
UPDATE gzsz_mx SET dlid = 2, xlmc = '血清', yxxh = 1, isuse = 1 WHERE xlbh = 3;
UPDATE gzsz_mx SET dlid = 3, xlmc = '血清', yxxh = 1, isuse = 1 WHERE xlbh = 4;
UPDATE gzsz_mx SET dlid = 4, xlmc = '血浆', yxxh = 1, isuse = 1 WHERE xlbh = 5;
UPDATE gzsz_mx SET dlid = 5, xlmc = '尿液', yxxh = 1, isuse = 1 WHERE xlbh = 6;
UPDATE gzsz_mx SET dlid = 5, xlmc = '粪便', yxxh = 2, isuse = 1 WHERE xlbh = 7;
UPDATE gzsz_mx SET dlid = 6, xlmc = '其他', yxxh = 1, isuse = 1 WHERE xlbh = 8;
UPDATE gzsz_mx SET dlid = 2, xlmc = '血浆', yxxh = 2, isuse = 1 WHERE xlbh = 9;

UPDATE gzsz_mx
SET cjyq = '空腹采血', sgys = '红色', clfdm = '001', clfmc = '真空采血管'
WHERE xlbh IN (2, 3, 4);

UPDATE gzsz_mx
SET cjyq = '抗凝采血', sgys = '蓝色', clfdm = '003', clfmc = '枸橼酸钠抗凝管'
WHERE xlbh IN (5, 9, 10);

INSERT INTO gzsz_mx (
  xlbh, dlid, xlmc, isuse, yxxh, tmhgs, tmfs, sflbz, cjyq, zysx, sgys, clfdm, clfmc
) VALUES (
  10, 1, '血浆', 1, 3, '12', '连续', 0, '抗凝采血', '按要求使用抗凝管并立即混匀', '蓝色', '003', '枸橼酸钠抗凝管'
) ON DUPLICATE KEY UPDATE
  dlid = VALUES(dlid), xlmc = VALUES(xlmc), isuse = VALUES(isuse), yxxh = VALUES(yxxh);

-- 一个检验项目只能归属一个“大规则 + 小规则”。
DELETE g1 FROM gzsz_zhxm g1
JOIN gzsz_zhxm g2 ON g1.zhid = g2.zhid AND g1.id > g2.id;

SET @idx_exists = (
  SELECT COUNT(*) FROM information_schema.STATISTICS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'gzsz_zhxm'
    AND INDEX_NAME = 'uk_gzsz_zhxm_zhid'
);
SET @idx_sql = IF(
  @idx_exists = 0,
  'ALTER TABLE gzsz_zhxm ADD UNIQUE KEY uk_gzsz_zhxm_zhid (zhid)',
  'SELECT 1'
);
PREPARE idx_stmt FROM @idx_sql;
EXECUTE idx_stmt;
DEALLOCATE PREPARE idx_stmt;

-- 常规检验
INSERT INTO gzsz_zhxm (xlbh, zhid, zhxmmc, yxxh) VALUES
  (1, 3, '血常规', 1),
  (1, 27, '血型组合', 2),
  (1, 34, '特殊介质', 3),
  (6, 4, '尿常规', 1),
  (7, 35, '大便常规', 1),
  (7, 38, '大便隐血试验', 2)
ON DUPLICATE KEY UPDATE xlbh = VALUES(xlbh), zhxmmc = VALUES(zhxmmc), yxxh = VALUES(yxxh);

-- 生化：血清
INSERT INTO gzsz_zhxm (xlbh, zhid, zhxmmc, yxxh) VALUES
  (3, 10, '血脂四项', 1),
  (3, 26, '肾功三项', 2),
  (3, 29, '血糖', 3),
  (3, 33, '心肌酶四项', 4),
  (3, 36, '肝功能七项', 5),
  (3, 39, '电解质', 6)
ON DUPLICATE KEY UPDATE xlbh = VALUES(xlbh), zhxmmc = VALUES(zhxmmc), yxxh = VALUES(yxxh);

-- 免疫：血清
INSERT INTO gzsz_zhxm (xlbh, zhid, zhxmmc, yxxh) VALUES
  (4, 28, '输血前四项', 1),
  (4, 30, '免疫', 2),
  (4, 37, '风湿四项', 3)
ON DUPLICATE KEY UPDATE xlbh = VALUES(xlbh), zhxmmc = VALUES(zhxmmc), yxxh = VALUES(yxxh);

-- 凝血：血浆
INSERT INTO gzsz_zhxm (xlbh, zhid, zhxmmc, yxxh) VALUES
  (5, 32, '凝血', 1)
ON DUPLICATE KEY UPDATE xlbh = VALUES(xlbh), zhxmmc = VALUES(zhxmmc), yxxh = VALUES(yxxh);

-- 外送：其他
INSERT INTO gzsz_zhxm (xlbh, zhid, zhxmmc, yxxh) VALUES
  (8, 31, '真菌涂片', 1)
ON DUPLICATE KEY UPDATE xlbh = VALUES(xlbh), zhxmmc = VALUES(zhxmmc), yxxh = VALUES(yxxh);
