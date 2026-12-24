-- Align urine routine with 11 dry-chemistry items and 7 microscopy items.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

INSERT INTO sys_jyxm_full
(xmdm, xmzwmc, xmywmc, pym, qtdm, xmdw, xmjd, xmlx, jsbz, xs, sjxhl,
 tybz, dybz, zsbz, sfbz, gzl, item_type, lcyy)
SELECT 'MIC_COLOR', '颜色', '颜色', 'YS', 'MIC_COLOR', '', 3, 0, 0, 1, 0,
       0, 1, 1, 0, 0, 3, 'LOCAL_INSTRUMENT_CHANNEL'
WHERE NOT EXISTS (SELECT 1 FROM sys_jyxm_full WHERE xmdm = 'MIC_COLOR');

INSERT INTO sys_jyxm_full
(xmdm, xmzwmc, xmywmc, pym, qtdm, xmdw, xmjd, xmlx, jsbz, xs, sjxhl,
 tybz, dybz, zsbz, sfbz, gzl, item_type, lcyy)
SELECT 'MIC_TURB', '透明度', '透明度', 'TMD', 'MIC_TURB', '', 3, 0, 0, 1, 0,
       0, 1, 1, 0, 0, 3, 'LOCAL_INSTRUMENT_CHANNEL'
WHERE NOT EXISTS (SELECT 1 FROM sys_jyxm_full WHERE xmdm = 'MIC_TURB');

CREATE TEMPORARY TABLE tmp_urine_items (
    xmid INT PRIMARY KEY,
    code VARCHAR(50) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    abbr VARCHAR(50) NOT NULL,
    unit VARCHAR(20) NULL,
    ref_text VARCHAR(100) NULL,
    default_result VARCHAR(30) NULL,
    item_group VARCHAR(30) NOT NULL,
    xh INT NOT NULL,
    sb_djid INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO tmp_urine_items
(xmid, code, item_name, abbr, unit, ref_text, default_result, item_group, xh, sb_djid)
VALUES
(3584125, 'WBC',     '白细胞',       'WBC',     'cells/uL', NULL,       '-',         '干化学', 1,  2584),
(3584124, 'KET',     '酮体',         'KET',     'mmol/L',   NULL,       '-',         '干化学', 2,  2584),
(3584122, 'BIL',     '胆红素',       'BIL',     'umol/L',   '0~72',     '-',         '干化学', 3,  2584),
(3584121, 'PRO',     '蛋白质',       'PRO',     'g/L',      NULL,       '-',         '干化学', 4,  2584),
(3584116, 'NIT',     '亚硝酸盐',     'NIT',     '',         NULL,       '-',         '干化学', 5,  2584),
(3584117, 'GLU',     '葡萄糖',       'GLU',     'mmol/L',   NULL,       '-',         '干化学', 6,  2584),
(3584115, 'PH',      '酸碱度',       'PH',      '',         '4~8',      '6.0',       '干化学', 7,  2584),
(3584119, 'SG',      '比重',         'SG',      '',         '1.005~1.03', '1.015',   '干化学', 8,  2584),
(3584120, 'BLD',     '潜血',         'BID',     'cells/uL', '阴性～阴性', '-',       '干化学', 9,  2584),
(3584123, 'URO',     '尿胆原',       'URO',     'umol/L',   NULL,       'Nor',       '干化学', 10, 2584),
(3584118, 'VC',      '维生素 C',     'VC',      'mmol/L',   NULL,       '-',         '干化学', 11, 2584),
(3587143, 'RBC',     '红细胞',       'RBC',     'HP',       '0~3',      '0',         '镜检',   14, 2588),
(3587144, 'WBC_M',   '白细胞（镜检）', 'WBC',   'hp',       '0~5',      '0',         '镜检',   15, 2588),
(3587146, 'CAST',    '管型',         '管型',    'LP',       NULL,       '-',         '镜检',   16, 2588),
(3587147, 'CRYSTAL', '结晶',         '结晶',    '',         NULL,       '-',         '镜检',   17, 2588),
(3587148, 'MUCIN',   '黏液丝',       '黏液丝',  '',         NULL,       '-',         '镜检',   18, 2588);

INSERT INTO tmp_urine_items
(xmid, code, item_name, abbr, unit, ref_text, default_result, item_group, xh, sb_djid)
SELECT xmid, 'COLOR', '颜色', '颜色', '', '淡黄～黄色', '淡黄色', '镜检', 12, 2588
FROM sys_jyxm_full
WHERE xmdm = 'MIC_COLOR'
LIMIT 1;

INSERT INTO tmp_urine_items
(xmid, code, item_name, abbr, unit, ref_text, default_result, item_group, xh, sb_djid)
SELECT xmid, 'TURB', '透明度', '透明度', '', NULL, '清晰透明', '镜检', 13, 2588
FROM sys_jyxm_full
WHERE xmdm = 'MIC_TURB'
LIMIT 1;

UPDATE sys_jyxm_full j
JOIN tmp_urine_items s ON s.xmid = j.xmid
SET j.xmzwmc = s.item_name,
    j.xmywmc = s.abbr,
    j.qtdm = s.code,
    j.xmdw = COALESCE(s.unit, ''),
    j.tybz = 0,
    j.dybz = 1,
    j.zsbz = 1;

UPDATE sys_cjdzb d
JOIN tmp_urine_items s ON s.xmid = d.xmid
SET d.yqxmdw = COALESCE(s.unit, '');

DELETE FROM bgxt_xmzh_mx
WHERE zhid = 4;

INSERT INTO bgxt_xmzh_mx (zhid, xmdm, xmzwmc, xmdw, xh, xmid, mrjg, sb_djid, bz)
SELECT 4, s.code, s.item_name, COALESCE(s.unit, ''), s.xh, s.xmid,
       s.default_result, s.sb_djid, s.item_group
FROM tmp_urine_items s
ORDER BY s.xh;

DELETE FROM sys_xmckz
WHERE xmid IN (SELECT xmid FROM tmp_urine_items)
  AND (sb_djid IS NULL OR sb_djid = 0);

INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT s.xmid, s.code, s.ref_text, NULL, NULL, NULL, NULL, 0
FROM tmp_urine_items s;

INSERT INTO bgxt_xmmrz (xmid, sb_djid, mrz, mr)
SELECT s.xmid, 0, s.default_result, 1
FROM tmp_urine_items s
ON DUPLICATE KEY UPDATE mrz = VALUES(mrz), mr = VALUES(mr);

UPDATE sys_bbzl b
JOIN tmp_urine_items s ON s.xmid = b.bmid
SET b.xmdm = s.code,
    b.xmzwmc = s.item_name,
    b.xmdw = COALESCE(s.unit, ''),
    b.xmdw2 = COALESCE(s.unit, ''),
    b.ckz = s.ref_text,
    b.ckzdx = NULL,
    b.ckzgx = NULL,
    b.bjzdx = NULL,
    b.bjzgx = NULL;

INSERT INTO sys_bbzl
(bmid, bmsm, bm, pym, xmdm, xmzwmc, xmdw, xmdw2, ckz, zxbz, sybz)
SELECT s.xmid, s.item_name, s.code, s.code, s.code, s.item_name,
       COALESCE(s.unit, ''), COALESCE(s.unit, ''), s.ref_text, 1, 1
FROM tmp_urine_items s
WHERE NOT EXISTS (SELECT 1 FROM sys_bbzl b WHERE b.bmid = s.xmid);

UPDATE sys_jyxm_full
SET tybz = 1,
    dybz = 0,
    zsbz = 0
WHERE xmid IN (3587145, 3587149, 3587150);

DROP TEMPORARY TABLE IF EXISTS tmp_urine_items;
