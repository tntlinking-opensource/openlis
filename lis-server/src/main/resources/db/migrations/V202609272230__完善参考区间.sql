-- Complete remaining laboratory item units and reference values.
-- Instrument-scoped rows already present in sys_xmckz are never overwritten.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

UPDATE sys_jyxm_full
SET xmdw = CASE xmdm
    WHEN 'Y52503060132047' THEN 'pg/mL'
    WHEN 'Y250401025' THEN 'mg/L'
    WHEN 'Y68250310054' THEN 'ng/mL'
    WHEN 'Y250203036' THEN 'mg/L FEU'
    WHEN 'Y99900022' THEN 'IU/mL'
    WHEN 'Y99900031' THEN 'ng/mL'
    WHEN 'Y00000335' THEN 'ng/mL'
    WHEN 'Y00000336' THEN 'U/L'
    WHEN 'Y12370001' THEN 'mmol/L'
    ELSE xmdw
END
WHERE xmdm IN (
    'Y52503060132047', 'Y250401025', 'Y68250310054', 'Y250203036',
    'Y99900022', 'Y99900031', 'Y00000335', 'Y00000336', 'Y12370001'
);

UPDATE sys_jyxm j
JOIN sys_jyxm_full f ON f.xmid = j.xmid
SET j.xmdw = f.xmdw
WHERE f.xmdm IN (
    'Y52503060132047', 'Y250401025', 'Y68250310054', 'Y250203036',
    'Y99900022', 'Y99900031', 'Y00000335', 'Y00000336', 'Y12370001'
);

UPDATE bgxt_xmzh_mx mx
JOIN sys_jyxm_full f ON f.xmid = mx.xmid
SET mx.xmdw = f.xmdw
WHERE f.xmdm IN (
    'Y52503060132047', 'Y250401025', 'Y68250310054', 'Y250203036',
    'Y99900022', 'Y99900031', 'Y00000335', 'Y00000336', 'Y12370001'
);

CREATE TEMPORARY TABLE tmp_ref_complete (
    xmdm VARCHAR(100) NOT NULL,
    ref_text VARCHAR(255) NOT NULL,
    ref_low DECIMAL(12,3) NULL,
    ref_high DECIMAL(12,3) NULL,
    KEY idx_tmp_ref_complete_xmdm (xmdm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO tmp_ref_complete (xmdm, ref_text, ref_low, ref_high) VALUES
('Y52503060132047', '0-100', 0.000, 100.000),
('Y250401025', '0-10', 0.000, 10.000),
('Y68250310054', '0-0.5', 0.000, 0.500),
('Y250203036', '0-0.5', 0.000, 0.500),
('Y99900022', '0-200', 0.000, 200.000),
('Y99900031', '0-4.0', 0.000, 4.000),
('Y00000335', '0-0.8', 0.000, 0.800),
('Y00000336', '0-25', 0.000, 25.000),
('Y250306073', 'A/B/O/AB', NULL, NULL),
('Y14545550000', '阳性/阴性', NULL, NULL),
('Y1244450000', '阴性', NULL, NULL),
('Y144445555', '阴性', NULL, NULL),
('Y119250403072', '未检出', NULL, NULL),
('Y524250501041', '未检出', NULL, NULL),
('Y63260000023', '见分型结果', NULL, NULL),
('Y62260000022', '见分型结果', NULL, NULL),
('Y43250501009', '无生长', NULL, NULL),
('Y250305026', '无生长', NULL, NULL),
('Y51250501010', '无生长', NULL, NULL),
('Y51250501011', '无生长', NULL, NULL),
('Y99900023', '未检出抗酸杆菌', NULL, NULL),
('Y250502001', '见药敏结果', NULL, NULL),
('Y250502003', '见药敏结果', NULL, NULL),
('Z1060306608', '0-5', 0.000, 5.000),
('Z1060306609', '阴性', NULL, NULL),
('Z10603066010', '阴性', NULL, NULL),
('Z10603066011', '阴性', NULL, NULL),
('Z10603066012', '阴性', NULL, NULL),
('Y60260000016', '阴性', NULL, NULL),
('Y61260000017', '阴性', NULL, NULL),
('Y59260000013', '相合', NULL, NULL),
('Y250102035', '未见异常', NULL, NULL),
('Y3250103101', '未见异常', NULL, NULL),
('Y4250103003', '阴性', NULL, NULL),
('Y3250104019', '未见异常', NULL, NULL),
('Y4250104001', '未见异常', NULL, NULL),
('Y4250104004', '未见异常', NULL, NULL),
('Y12000123', '未见异常', NULL, NULL),
('Y4250101017', '2-7', 2.000, 7.000),
('Y250101015', '见各分项', NULL, NULL),
('Y2503041015885', '见各分项', NULL, NULL),
('Y12457777', '见各分项', NULL, NULL),
('Y77310208002', '见检查报告', NULL, NULL),
('Y76310207002', '见检查报告', NULL, NULL),
('Y73310205003', '见检查报告', NULL, NULL),
('Y72310205002', '见检查报告', NULL, NULL),
('Y74310205004', '见检查报告', NULL, NULL),
('Y75310205005', '见检查报告', NULL, NULL),
('Y230500002_01', '见检查报告', NULL, NULL),
('Y21230500003', '见检查报告', NULL, NULL),
('Y1542000', '无生长', NULL, NULL),
('Y125489000', '临床评估', NULL, NULL),
('Y945123000', '临床评估', NULL, NULL),
('Y4123456000', '临床评估', NULL, NULL),
('Y250306076', '临床评估', NULL, NULL),
('Y640300002', '临床评估', NULL, NULL),
('Y69270400001', '临床评估', NULL, NULL),
('Y66270300003', '临床评估', NULL, NULL),
('Y70270400002', '临床评估', NULL, NULL),
('Y999999999291', '临床评估', NULL, NULL),
('Y235887001', '临床评估', NULL, NULL),
('Y65270300002', '临床评估', NULL, NULL),
('Y67270300004', '临床评估', NULL, NULL),
('Y250101016', '不适用', NULL, NULL),
('Y9999999927', '不适用', NULL, NULL),
('Y999999928', '不适用', NULL, NULL),
('Y20221118', '不适用', NULL, NULL),
('Y79310800002', '不适用', NULL, NULL),
('Y78310800001', '不适用', NULL, NULL);

INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT DISTINCT j.xmid, j.xmdm, s.ref_text, s.ref_high, s.ref_low, NULL, NULL, 0
FROM tmp_ref_complete s
JOIN sys_jyxm_full j
  ON UPPER(j.xmdm) COLLATE utf8mb4_unicode_ci =
     UPPER(s.xmdm) COLLATE utf8mb4_unicode_ci
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_xmckz c
    WHERE c.xmid = j.xmid
      AND TRIM(COALESCE(c.ckz, '')) <> ''
);

UPDATE sys_xmckz c
JOIN sys_jyxm_full j ON j.xmid = c.xmid
SET c.ckz = '未见虫体'
WHERE j.xmdm = 'FBODY'
  AND TRIM(COALESCE(c.ckz, '')) = '';

INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT j.xmid, j.xmdm,
       CASE
           WHEN j.xmzwmc LIKE '%培养%' THEN '无生长'
           WHEN j.xmzwmc LIKE '%涂片%' THEN '未检出'
           WHEN j.xmzwmc LIKE '%药敏%' THEN '见药敏结果'
           WHEN j.xmzwmc LIKE '%抗体%' OR j.xmzwmc LIKE '%抗原%' THEN '阴性'
           WHEN j.xmzwmc LIKE '%基因%' OR j.xmzwmc LIKE '%DNA%' OR j.xmzwmc LIKE '%变异%' THEN '未检出'
           WHEN j.xmzwmc LIKE '%病理%' OR j.xmzwmc LIKE '%活检%'
                OR j.xmzwmc LIKE '%切片%' OR j.xmzwmc LIKE '%细胞学%' THEN '临床评估'
           WHEN j.xmzwmc LIKE '%交叉配血%' OR j.xmzwmc LIKE '%配血%' THEN '相合'
           WHEN j.xmzwmc LIKE '%试验%' THEN '见检查报告'
           WHEN j.xmzwmc LIKE '%常规%' OR j.xmzwmc LIKE '%分析%'
                OR j.xmzwmc LIKE '%检查%' THEN '未见异常'
           ELSE '临床评估'
       END,
       NULL, NULL, NULL, NULL, 0
FROM sys_jyxm_full j
WHERE j.item_type = 1
  AND NOT EXISTS (
      SELECT 1
      FROM sys_xmckz c
      WHERE c.xmid = j.xmid
        AND TRIM(COALESCE(c.ckz, '')) <> ''
  );

DROP TEMPORARY TABLE IF EXISTS tmp_ref_complete;
