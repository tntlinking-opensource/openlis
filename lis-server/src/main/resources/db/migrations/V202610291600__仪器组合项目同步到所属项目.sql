-- 补录已分配组合下的检验项目，确保“仪器所属项目”能看到组合内全部项目。
INSERT IGNORE INTO sys_cjdzb (sb_djid, xmid, xmdm, jstdz, xdtd, xs, dyxh)
SELECT y.sb_djid,
       mx.xmid,
       COALESCE(NULLIF(mx.xmdm, ''), jf.xmdm, ''),
       COALESCE(NULLIF(mx.xmdm, ''), jf.xmdm, ''),
       COALESCE(NULLIF(mx.xmdm, ''), jf.xmdm, ''),
       1.00,
       COALESCE(mx.xh, 0)
FROM bgxt_yqxmzh y
JOIN bgxt_xmzh_mx mx ON mx.zhid = y.zhid
LEFT JOIN sys_jyxm_full jf ON jf.xmid = mx.xmid
WHERE y.sb_djid IS NOT NULL
  AND mx.xmid IS NOT NULL;

-- 新增项目如果还没有主仪器，则把当前仪器设为该项目的主仪器。
UPDATE sys_cjdzb d
JOIN (
    SELECT xmid, MIN(sb_djid) AS sb_djid
    FROM sys_cjdzb
    GROUP BY xmid
    HAVING SUM(CASE WHEN COALESCE(zybz, 0) = 1 THEN 1 ELSE 0 END) = 0
) missing_primary ON missing_primary.xmid = d.xmid AND missing_primary.sb_djid = d.sb_djid
SET d.zybz = 1;
