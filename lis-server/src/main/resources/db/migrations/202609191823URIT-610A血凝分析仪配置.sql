-- URIT-610A 血凝分析仪仪器、项目和通道配置
-- 生成时间: 2026-09-19 18:23
-- 仪器对照编码: URIT610A
-- 通道代码: PT, INR, PT%, R, APTT, TT, FIB

INSERT INTO sys_sbdjb (
    sbdm, sbmc, sbbm, yqdzbm, ksdm, gzzdm, pym, zxbz, tybz
)
SELECT
    'URIT610A',
    'URIT-610A 血凝分析仪',
    'URIT610A',
    'URIT610A',
    '01',
    '01',
    'URIT610A',
    1,
    0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_sbdjb WHERE yqdzbm = 'URIT610A'
);

UPDATE sys_sbdjb
SET
    sbdm = 'URIT610A',
    sbmc = 'URIT-610A 血凝分析仪',
    sbbm = 'URIT610A',
    ksdm = '01',
    gzzdm = '01',
    pym = 'URIT610A',
    zxbz = 1,
    tybz = 0
WHERE yqdzbm = 'URIT610A';

SET @sb_djid = (
    SELECT sb_djid
    FROM sys_sbdjb
    WHERE yqdzbm = 'URIT610A'
    ORDER BY sb_djid
    LIMIT 1
);

DROP TEMPORARY TABLE IF EXISTS tmp_urit610a_items;
CREATE TEMPORARY TABLE tmp_urit610a_items (
    seq INT NOT NULL,
    item_code VARCHAR(10) NOT NULL,
    channel_code VARCHAR(20) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    unit VARCHAR(20) NOT NULL
);

INSERT INTO tmp_urit610a_items (seq, item_code, channel_code, item_name, unit) VALUES
(1, 'PT',   'PT',   '凝血酶原时间',         's'),
(2, 'INR',  'INR',  '国际标准化比值',       ''),
(3, 'PTP',  'PT%',  '凝血酶原活动度',       '%'),
(4, 'R',    'R',    '凝血酶原时间比值',     ''),
(5, 'APTT', 'APTT', '活化部分凝血活酶时间', 's'),
(6, 'TT',   'TT',   '凝血酶时间',           's'),
(7, 'FIB',  'FIB',  '纤维蛋白原',           'g/L');

INSERT INTO sys_jyxm_full (xmdm, xmzwmc, xmjd, xmdw, tybz)
SELECT t.item_code, t.item_name, 3, t.unit, 0
FROM tmp_urit610a_items t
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
FROM tmp_urit610a_items t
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

DROP TEMPORARY TABLE IF EXISTS tmp_urit610a_items;
