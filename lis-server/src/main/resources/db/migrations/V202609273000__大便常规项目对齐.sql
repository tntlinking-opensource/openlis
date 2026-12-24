-- Align stool routine items and combo 35 with the laboratory's actual setup.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

CREATE TEMPORARY TABLE tmp_stool_items (
    xmid INT PRIMARY KEY,
    old_code VARCHAR(50) NOT NULL,
    new_code VARCHAR(50) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    abbr VARCHAR(50) NOT NULL,
    unit VARCHAR(20) NULL,
    ref_text VARCHAR(100) NULL,
    default_result VARCHAR(30) NULL,
    item_group VARCHAR(30) NOT NULL,
    xh INT NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO tmp_stool_items
(xmid, old_code, new_code, item_name, abbr, unit, ref_text, default_result, item_group, xh)
VALUES
(1042089, 'FCOLOR',   'COLOR',     '颜色',       'COLOR',     '',   '棕黄～黄绿', '黄棕色', '外观性状', 1),
(1042090, 'FCONS',    'SHAPE',     '性状',       'SHAPE',     '',   '有形软便',   '软便',   '外观性状', 2),
(3587151, 'FBODY',    'PARASITE',  '虫体',       'PARASITE',  '',   NULL,         '-',      '镜检',     3),
(1042092, 'FRBC',     'RBC_FEC',   '粪便红细胞', 'RBC_FEC',   'HP', '>0',         '未见',   '镜检',     4),
(1042091, 'FWBC',     'WBC_FEC',   '粪便白细胞', 'WBC_FEC',   'HP', '>0',         '未见',   '镜检',     5),
(3587152, 'FUNDIG',   'UNDIGEST',  '粪未消化食物', 'UNDIGEST', 'HP', '阴性',       '-',      '镜检',     6),
(3587153, 'FFAT',     'FAT_GLOBE', '粪脂肪球',   'FAT_GLOBE', 'HP', '>0',         '-',      '镜检',     7),
(3587154, 'FMUCUS',   'MUCUS',     '粪便黏液',   'MUCUS',     '',   '阴性',       '-',      '镜检',     8),
(3587155, 'FOVA',     'OVUM',      '粪便寄生虫卵', 'OVUM',    'HP', '>0',         '-',      '镜检',     9);

UPDATE sys_jyxm_full j
JOIN tmp_stool_items s ON s.xmid = j.xmid
SET j.xmdm = s.new_code,
    j.xmzwmc = s.item_name,
    j.xmywmc = s.abbr,
    j.qtdm = s.new_code,
    j.xmdw = COALESCE(s.unit, ''),
    j.tybz = 0,
    j.dybz = 1,
    j.zsbz = 1;

UPDATE sys_jyxm_full
SET tybz = 1,
    dybz = 0,
    zsbz = 0
WHERE xmid IN (1042094, 1042095);

UPDATE sys_cjdzb d
JOIN tmp_stool_items s ON s.xmid = d.xmid
SET d.xmdm = s.new_code,
    d.yqxmdw = COALESCE(s.unit, '');

UPDATE bgxt_jyjg j
JOIN tmp_stool_items s
  ON j.xmdm COLLATE utf8mb4_unicode_ci = s.old_code COLLATE utf8mb4_unicode_ci
SET j.xmdm = s.new_code,
    j.xmzwmc = s.item_name,
    j.jldw = COALESCE(s.unit, ''),
    j.ckz = COALESCE(s.ref_text, '');

DELETE FROM bgxt_xmzh_mx
WHERE zhid = 35;

INSERT INTO bgxt_xmzh_mx (zhid, xmdm, xmzwmc, xmdw, xh, xmid, mrjg, bz)
SELECT 35, s.new_code, s.item_name, COALESCE(s.unit, ''), s.xh, s.xmid,
       s.default_result, s.item_group
FROM tmp_stool_items s
ORDER BY s.xh;

DELETE FROM sys_xmckz
WHERE xmid IN (SELECT xmid FROM tmp_stool_items)
  AND (sb_djid IS NULL OR sb_djid = 0);

INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT s.xmid, s.new_code, s.ref_text, NULL, NULL, NULL, NULL, 0
FROM tmp_stool_items s;

INSERT INTO bgxt_xmmrz (xmid, sb_djid, mrz, mr)
SELECT s.xmid, 0, s.default_result, 1
FROM tmp_stool_items s
ON DUPLICATE KEY UPDATE
    mrz = VALUES(mrz),
    mr = VALUES(mr);

UPDATE sys_bbzl b
JOIN tmp_stool_items s ON s.xmid = b.bmid
SET b.xmdm = s.new_code,
    b.xmzwmc = s.item_name,
    b.xmdw = COALESCE(s.unit, ''),
    b.xmdw2 = COALESCE(s.unit, ''),
    b.ckz = s.ref_text,
    b.ckzdx = NULL,
    b.ckzgx = NULL,
    b.bjzdx = NULL,
    b.bjzgx = NULL;

UPDATE sys_zkjl z
JOIN tmp_stool_items s
  ON z.xmdm COLLATE utf8mb4_unicode_ci = s.old_code COLLATE utf8mb4_unicode_ci
SET z.xmdm = s.new_code;

UPDATE sys_zkpd z
JOIN tmp_stool_items s
  ON z.xmdm COLLATE utf8mb4_unicode_ci = s.old_code COLLATE utf8mb4_unicode_ci
SET z.xmdm = s.new_code;

DROP TEMPORARY TABLE IF EXISTS tmp_stool_items;
