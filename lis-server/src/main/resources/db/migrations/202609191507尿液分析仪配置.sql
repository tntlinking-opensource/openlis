-- URIT-180 尿液分析仪仪器、项目和通道配置
-- 生成时间: 2026-09-19 15:07
-- 仪器对照编码: URIT180
-- 通道代码: pH, NIT, GLU, Vc, SG, BLD, PRO, BIL, URO, KET, WBC

INSERT INTO sys_sbdjb (
    sbdm, sbmc, sbbm, yqdzbm, ksdm, gzzdm, pym, zxbz, tybz
)
SELECT
    'URIT180',
    'URIT-180 尿液分析仪',
    'URIT180',
    'URIT180',
    '01',
    '01',
    'URIT180',
    1,
    0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_sbdjb WHERE yqdzbm = 'URIT180'
);

UPDATE sys_sbdjb
SET
    sbdm = 'URIT180',
    sbmc = 'URIT-180 尿液分析仪',
    sbbm = 'URIT180',
    ksdm = '01',
    gzzdm = '01',
    pym = 'URIT180',
    zxbz = 1,
    tybz = 0
WHERE yqdzbm = 'URIT180';

SET @sb_djid = (
    SELECT sb_djid
    FROM sys_sbdjb
    WHERE yqdzbm = 'URIT180'
    ORDER BY sb_djid
    LIMIT 1
);

DROP TEMPORARY TABLE IF EXISTS tmp_urit180_items;
CREATE TEMPORARY TABLE tmp_urit180_items (
    seq INT NOT NULL,
    item_code VARCHAR(30) NOT NULL,
    channel_code VARCHAR(30) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    unit VARCHAR(30) NOT NULL
);

INSERT INTO tmp_urit180_items (seq, item_code, channel_code, item_name, unit) VALUES
(1, 'URIT_PH', 'pH', '酸碱度', ''),
(2, 'URIT_NIT', 'NIT', '亚硝酸盐', ''),
(3, 'URIT_GLU', 'GLU', '葡萄糖', 'mmol/L'),
(4, 'URIT_VC', 'Vc', '维生素C', 'mmol/L'),
(5, 'URIT_SG', 'SG', '比重', ''),
(6, 'URIT_BLD', 'BLD', '隐血', 'Cell/uL'),
(7, 'URIT_PRO', 'PRO', '蛋白质', 'g/L'),
(8, 'URIT_BIL', 'BIL', '胆红素', 'umol/L'),
(9, 'URIT_URO', 'URO', '尿胆原', ''),
(10, 'URIT_KET', 'KET', '酮体', 'mmol/L'),
(11, 'URIT_WBC', 'WBC', '白细胞', 'Cell/uL');

INSERT INTO sys_jyxm_full (xmdm, xmzwmc, xmjd, xmdw, tybz)
SELECT t.item_code, t.item_name, 3, t.unit, 0
FROM tmp_urit180_items t
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_jyxm_full jf
    WHERE UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
          UPPER(t.item_code) COLLATE utf8mb4_general_ci
);

UPDATE sys_jyxm_full jf
JOIN tmp_urit180_items t
  ON UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
     UPPER(t.item_code) COLLATE utf8mb4_general_ci
SET
    jf.xmzwmc = t.item_name,
    jf.xmjd = 3,
    jf.xmdw = t.unit,
    jf.tybz = 0;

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
FROM tmp_urit180_items t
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

DROP TEMPORARY TABLE IF EXISTS tmp_urit180_items;
