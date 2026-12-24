-- Keep the legacy sys_bbzl/sys_jyxm view aligned with the standardized item
-- master and reference ranges.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

UPDATE sys_bbzl b
JOIN (
    SELECT xmdm, MAX(xmid) AS xmid
    FROM sys_jyxm_full
    GROUP BY xmdm
) m ON UPPER(m.xmdm) COLLATE utf8mb4_unicode_ci =
       UPPER(b.xmdm) COLLATE utf8mb4_unicode_ci
JOIN sys_jyxm_full f ON f.xmid = m.xmid
SET b.xmdw = f.xmdw,
    b.xmdw2 = f.xmdw;

UPDATE sys_bbzl b
JOIN (
    SELECT xmdm, MAX(xmid) AS xmid
    FROM sys_jyxm_full
    GROUP BY xmdm
) m ON UPPER(m.xmdm) COLLATE utf8mb4_unicode_ci =
       UPPER(b.xmdm) COLLATE utf8mb4_unicode_ci
JOIN sys_xmckz c
  ON c.xmid = m.xmid
 AND c.id = (
     SELECT c2.id
     FROM sys_xmckz c2
     WHERE c2.xmid = m.xmid
       AND TRIM(COALESCE(c2.ckz, '')) <> ''
     ORDER BY CASE WHEN c2.sb_djid IS NULL OR c2.sb_djid = 0 THEN 0 ELSE 1 END,
              c2.id
     LIMIT 1
 )
SET b.ckz = LEFT(c.ckz, 20),
    b.ckzdx = LEFT(CAST(c.ckzdx AS CHAR), 20),
    b.ckzgx = LEFT(CAST(c.ckzgx AS CHAR), 20),
    b.bjzdx = LEFT(CAST(c.bjzdx AS CHAR), 20),
    b.bjzgx = LEFT(CAST(c.bjzgx AS CHAR), 20);
