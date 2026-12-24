-- AFT-ISE 电解质分析仪仪器、项目和通道配置
-- 生成时间: 2026-09-19 17:17
-- 仪器对照编码: AFTISE
-- 通道代码: K, Na, Cl, iCa, pH

INSERT INTO sys_sbdjb (
    sbdm, sbmc, sbbm, yqdzbm, ksdm, gzzdm, pym, zxbz, tybz
)
SELECT
    'AFTISE',
    'AFT-ISE 电解质分析仪',
    'AFTISE',
    'AFTISE',
    '01',
    '01',
    'AFTISE',
    1,
    0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_sbdjb WHERE yqdzbm = 'AFTISE'
);

UPDATE sys_sbdjb
SET
    sbdm = 'AFTISE',
    sbmc = 'AFT-ISE 电解质分析仪',
    sbbm = 'AFTISE',
    ksdm = '01',
    gzzdm = '01',
    pym = 'AFTISE',
    zxbz = 1,
    tybz = 0
WHERE yqdzbm = 'AFTISE';

SET @sb_djid = (
    SELECT sb_djid
    FROM sys_sbdjb
    WHERE yqdzbm = 'AFTISE'
    ORDER BY sb_djid
    LIMIT 1
);

DROP TEMPORARY TABLE IF EXISTS tmp_aftise_items;
CREATE TEMPORARY TABLE tmp_aftise_items (
    seq INT NOT NULL,
    item_code VARCHAR(10) NOT NULL,
    channel_code VARCHAR(20) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    unit VARCHAR(20) NOT NULL
);

INSERT INTO tmp_aftise_items (seq, item_code, channel_code, item_name, unit) VALUES
(1, 'K',   'K',   '钾',     'mmol/L'),
(2, 'NA',  'Na',  '钠',     'mmol/L'),
(3, 'CL',  'Cl',  '氯',     'mmol/L'),
(4, 'ICA', 'iCa', '离子钙', 'mmol/L'),
(5, 'PH',  'pH',  '酸碱度', '');

INSERT INTO sys_jyxm_full (xmdm, xmzwmc, xmjd, xmdw, tybz)
SELECT t.item_code, t.item_name, 3, t.unit, 0
FROM tmp_aftise_items t
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_jyxm_full jf
    WHERE UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
          UPPER(t.item_code) COLLATE utf8mb4_general_ci
);

INSERT INTO sys_cjdzb (
    sb_djid, xmid, xmdm, jstdz, xdtd, xs, dyxh, yqxmdw, xmjc
)
SELECT
    @sb_djid,
    jf.xmid,
    t.item_code,
    t.channel_code,
    t.channel_code,
    1.00,
    t.seq,
    t.unit,
    t.item_name
FROM tmp_aftise_items t
JOIN sys_jyxm_full jf
  ON UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
     UPPER(t.item_code) COLLATE utf8mb4_general_ci
ON DUPLICATE KEY UPDATE
    xmdm = VALUES(xmdm),
    jstdz = VALUES(jstdz),
    xdtd = VALUES(xdtd),
    xs = VALUES(xs),
    dyxh = VALUES(dyxh),
    yqxmdw = VALUES(yqxmdw),
    xmjc = VALUES(xmjc);

DROP TEMPORARY TABLE IF EXISTS tmp_aftise_items;
