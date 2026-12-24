-- EC9300 生化分析仪仪器、项目、通道和参考范围配置
-- 生成时间: 2026-09-19 15:12
-- 仪器对照编码: EC9300
-- HL7 OBX 项目: ALT, AST, TBA, TBIL, DBIL, IBIL, TP, ALB, GLB, A/G,
--              BUN, UA, Cr, GLU, TG, TC, LDL-C, HDL-C, LDH, CK, CK-MB

INSERT INTO sys_sbdjb (
    sbdm, sbmc, sbbm, yqdzbm, ksdm, gzzdm, pym, zxbz, tybz
)
SELECT
    'EC9300',
    'EC9300 生化分析仪',
    'EC9300',
    'EC9300',
    '01',
    '01',
    'EC9300',
    1,
    0
FROM DUAL
WHERE NOT EXISTS (
    SELECT 1 FROM sys_sbdjb WHERE yqdzbm = 'EC9300'
);

UPDATE sys_sbdjb
SET
    sbdm = 'EC9300',
    sbmc = 'EC9300 生化分析仪',
    sbbm = 'EC9300',
    ksdm = '01',
    gzzdm = '01',
    pym = 'EC9300',
    zxbz = 1,
    tybz = 0
WHERE yqdzbm = 'EC9300';

SET @sb_djid = (
    SELECT sb_djid
    FROM sys_sbdjb
    WHERE yqdzbm = 'EC9300'
    ORDER BY sb_djid
    LIMIT 1
);

DROP TEMPORARY TABLE IF EXISTS tmp_ec9300_items;
CREATE TEMPORARY TABLE tmp_ec9300_items (
    seq INT NOT NULL,
    item_code VARCHAR(10) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    unit VARCHAR(20) NOT NULL,
    channel_code VARCHAR(50) NOT NULL,
    digital_code VARCHAR(50) NOT NULL,
    ref_range VARCHAR(100) NOT NULL,
    ref_low DECIMAL(12,3) NULL,
    ref_high DECIMAL(12,3) NULL
);

INSERT INTO tmp_ec9300_items
    (seq, item_code, item_name, unit, channel_code, digital_code, ref_range, ref_low, ref_high)
VALUES
(1,  'ALT',   '谷丙转氨酶',         'U/L',    'ALT',   '182', '9~50',       9.000,   50.000),
(2,  'AST',   '谷草转氨酶',         'U/L',    'AST',   '189', '15~40',      15.000,  40.000),
(3,  'TBA',   '总胆汁酸',           'umol/L', 'TBA',   'TBA', '1.00~15.00',  1.000,  15.000),
(4,  'TBIL',  '总胆红素',           'umol/L', 'TBIL',  '236', '3.4~23.0',    3.400,  23.000),
(5,  'DBIL',  '直接胆红素',         'umol/L', 'DBIL',  '203', '0.4~6.8',     0.400,   6.800),
(6,  'IBIL',  '间接胆红素',         'umol/L', 'IBIL',  'IBIL', '0~18',        0.000,  18.000),
(7,  'TP',    '总蛋白',             'g/L',    'TP',    '238', '60.0~83.0',  60.000,  83.000),
(8,  'ALB',   '白蛋白',             'g/L',    'ALB',   '180', '35.0~55.0',  35.000,  55.000),
(9,  'GLB',   '球蛋白',             'g/L',    'GLB',   '207', '20.00~30.00',20.000,  30.000),
(10, 'A/G',   '白球比',             '',       'A/G',   'A/G', '1.00~2.50',   1.000,   2.500),
(11, 'BUN',   '尿素氮',             'mmol/L', 'BUN',   '167', '1.70~8.30',   1.700,   8.300),
(12, 'UA',    '尿酸',               'umol/L', 'UA',    '240', '150~420',   150.000, 420.000),
(13, 'Cr',    '肌酐',               'umol/L', 'Cr',    '201', '35.0~115.0', 35.000, 115.000),
(14, 'GLU',   '葡萄糖',             'mmol/L', 'GLU',   '210', '3.88~6.11',   3.880,   6.110),
(15, 'TG',    '甘油三酯',           'mmol/L', 'TG',    '237', '0.00~1.50',   0.000,   1.500),
(16, 'TC',    '总胆固醇',           'mmol/L', 'TC',    '194', '2.3~5.2',     2.300,   5.200),
(17, 'LDL-C', '低密度脂蛋白胆固醇', 'mmol/L', 'LDL-C', '227', '0.00~3.12',   0.000,   3.120),
(18, 'HDL-C', '高密度脂蛋白胆固醇', 'mmol/L', 'HDL-C', '218', '0.90~1.70',   0.900,   1.700),
(19, 'LDH',   '乳酸脱氢酶',         'U/L',    'LDH',   'LDH', '109~245',   109.000, 245.000),
(20, 'CK',    '肌酸激酶',           'U/L',    'CK',    'CK',  '24~194',     24.000, 194.000),
(21, 'CK-MB', '肌酸激酶同工酶',     'U/L',    'CK-MB', 'CK-MB','0.0~25.0',  0.000,  25.000);

INSERT INTO sys_jyxm_full (xmdm, xmzwmc, xmjd, xmdw, tybz)
SELECT t.item_code, t.item_name, 3, t.unit, 0
FROM tmp_ec9300_items t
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
    t.digital_code,
    1.00,
    t.seq,
    t.unit,
    t.item_name
FROM tmp_ec9300_items t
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

INSERT INTO sys_xmckz (
    xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid
)
SELECT
    jf.xmid,
    t.item_code,
    t.ref_range,
    t.ref_high,
    t.ref_low,
    t.ref_high,
    t.ref_low,
    @sb_djid
FROM tmp_ec9300_items t
JOIN sys_jyxm_full jf
  ON UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
     UPPER(t.item_code) COLLATE utf8mb4_general_ci
WHERE NOT EXISTS (
    SELECT 1
    FROM sys_xmckz ck
    WHERE ck.xmid = jf.xmid
      AND ck.sb_djid = @sb_djid
);

DROP TEMPORARY TABLE IF EXISTS tmp_ec9300_items;
