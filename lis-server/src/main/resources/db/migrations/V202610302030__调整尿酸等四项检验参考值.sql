-- 按 EC9300 生化分析仪的性别和年龄规则调整四项参考值。
-- 女孩与成年女性 HDL-C 不同，儿童边界按 18 周岁以下处理。
SET @ec9300_id = (
    SELECT sb_djid
    FROM sys_sbdjb
    WHERE yqdzbm = 'EC9300' AND (tybz = 0 OR tybz IS NULL)
    ORDER BY sb_djid
    LIMIT 1
);

START TRANSACTION;

-- 清理这些项目在目标仪器上的旧规则，以及会参与兼容回退的旧通用规则。
DELETE c
FROM sys_xmckz c
JOIN sys_jyxm_full x ON x.xmid = c.xmid
WHERE x.xmdm IN ('Y250305020', 'Y250305024', 'Y250305022', 'Y15001231')
  AND (c.sb_djid = @ec9300_id OR c.sb_djid = 0 OR c.sb_djid IS NULL);

INSERT INTO sys_xmckz (
    xmid, xmdm, sb_djid, brxb, nlsgbz, nllx, nlsx, nlxx,
    ckz, ckzdx, ckzgx, bjzdx, bjzgx
)
SELECT
    x.xmid,
    r.xmdm,
    @ec9300_id,
    r.brxb,
    r.nlsgbz,
    r.nllx,
    r.nlsx,
    r.nlxx,
    r.ckz,
    r.ckzdx,
    r.ckzgx,
    NULL,
    NULL
FROM (
    -- 尿酸：男性 40~420，女性 40~360，通用 40~420。
    SELECT 'Y250305020' AS xmdm, 0 AS brxb, 0 AS nlsgbz, NULL AS nllx,
           NULL AS nlsx, NULL AS nlxx, '40~420' AS ckz,
           40.000 AS ckzdx, 420.000 AS ckzgx
    UNION ALL
    SELECT 'Y250305020', 1, 0, NULL, NULL, NULL, '40~420', 40.000, 420.000
    UNION ALL
    SELECT 'Y250305020', 2, 0, NULL, NULL, NULL, '40~360', 40.000, 360.000

    -- 乳酸脱氢酶：男性 135~225，女性 135~214，通用 135~225。
    UNION ALL
    SELECT 'Y250305024', 0, 0, NULL, NULL, NULL, '135~225', 135.000, 225.000
    UNION ALL
    SELECT 'Y250305024', 1, 0, NULL, NULL, NULL, '135~225', 135.000, 225.000
    UNION ALL
    SELECT 'Y250305024', 2, 0, NULL, NULL, NULL, '135~214', 135.000, 214.000

    -- 高密度脂蛋白胆固醇：女孩 0.90~2.19，成年女性 1.15~2.19。
    UNION ALL
    SELECT 'Y250305022', 0, 0, NULL, NULL, NULL, '0.90~2.19', 0.900, 2.190
    UNION ALL
    SELECT 'Y250305022', 1, 0, NULL, NULL, NULL, '0.90~2.19', 0.900, 2.190
    UNION ALL
    SELECT 'Y250305022', 2, 1, '1', 0.000, 17.999, '0.90~2.19', 0.900, 2.190
    UNION ALL
    SELECT 'Y250305022', 2, 1, '1', 18.000, NULL, '1.15~2.19', 1.150, 2.190

    -- 甘油三酯：男性 0.50~1.88，女性 0.45~1.70，通用 0.45~1.88。
    UNION ALL
    SELECT 'Y15001231', 0, 0, NULL, NULL, NULL, '0.45~1.88', 0.450, 1.880
    UNION ALL
    SELECT 'Y15001231', 1, 0, NULL, NULL, NULL, '0.50~1.88', 0.500, 1.880
    UNION ALL
    SELECT 'Y15001231', 2, 0, NULL, NULL, NULL, '0.45~1.70', 0.450, 1.700
) r
JOIN (
    SELECT xmdm, MIN(xmid) AS xmid
    FROM sys_jyxm_full
    WHERE xmdm IN ('Y250305020', 'Y250305024', 'Y250305022', 'Y15001231')
    GROUP BY xmdm
) x ON x.xmdm = r.xmdm
WHERE @ec9300_id IS NOT NULL;

COMMIT;
