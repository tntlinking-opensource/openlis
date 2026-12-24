INSERT INTO sys_sbdjb (sb_djid, sbdm, sbmc, sbbm, yqdzbm, ksdm, gzzdm, pym, zxbz, tybz)
VALUES (8, 'I2900', 'I2900 Analyzer', 'I2900', 'I2900', '01', '01', 'I2900', 1, 0)
ON DUPLICATE KEY UPDATE
    sbdm = VALUES(sbdm),
    sbmc = VALUES(sbmc),
    sbbm = VALUES(sbbm),
    yqdzbm = VALUES(yqdzbm),
    zxbz = 1,
    tybz = 0;

INSERT INTO sys_jyxm_full (xmdm, xmzwmc, xmjd, xmdw, tybz)
SELECT '25OHVD', '25-羟基维生素D', 3, 'ng/mL', 0
WHERE NOT EXISTS (SELECT 1 FROM sys_jyxm_full WHERE UPPER(xmdm) = '25OHVD');

INSERT INTO sys_jyxm_full (xmdm, xmzwmc, xmjd, xmdw, tybz)
SELECT 'PTH', '甲状旁腺激素', 3, 'pg/mL', 0
WHERE NOT EXISTS (SELECT 1 FROM sys_jyxm_full WHERE UPPER(xmdm) = 'PTH');

INSERT INTO sys_cjdzb (
    sb_djid, xmid, xmdm, jstdz, xdtd, xs, dyxh, yqxmdw, xmjc
)
SELECT
    8,
    jf.xmid,
    '25OHVD',
    '25-OH VD',
    '25-OH VD',
    1.00,
    1,
    'ng/mL',
    '25-羟基维生素D'
FROM sys_jyxm_full jf
WHERE UPPER(jf.xmdm) = '25OHVD'
ON DUPLICATE KEY UPDATE
    xmdm = VALUES(xmdm),
    jstdz = VALUES(jstdz),
    xdtd = VALUES(xdtd),
    yqxmdw = VALUES(yqxmdw),
    xmjc = VALUES(xmjc);

INSERT INTO sys_cjdzb (
    sb_djid, xmid, xmdm, jstdz, xdtd, xs, dyxh, yqxmdw, xmjc
)
SELECT
    8,
    jf.xmid,
    'PTH',
    'PTH',
    'PTH',
    1.00,
    2,
    'pg/mL',
    '甲状旁腺激素'
FROM sys_jyxm_full jf
WHERE UPPER(jf.xmdm) = 'PTH'
ON DUPLICATE KEY UPDATE
    xmdm = VALUES(xmdm),
    jstdz = VALUES(jstdz),
    xdtd = VALUES(xdtd),
    yqxmdw = VALUES(yqxmdw),
    xmjc = VALUES(xmjc);
