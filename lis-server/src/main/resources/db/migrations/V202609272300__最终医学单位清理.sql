-- Final unit assignment for remaining quantitative laboratory items.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

UPDATE sys_jyxm_full
SET xmdw = CASE xmdm
    WHEN 'Y250403087' THEN 'IU/mL'
    WHEN 'Y99900030' THEN 'ng/mL'
    WHEN 'Y250305021' THEN 'mL/min'
    WHEN 'Y4250101017' THEN 'min'
    WHEN 'Y250305012' THEN 'ng/mL'
    ELSE xmdw
END
WHERE xmdm IN ('Y250403087', 'Y99900030', 'Y250305021', 'Y4250101017', 'Y250305012');

UPDATE sys_jyxm j
JOIN sys_jyxm_full f ON f.xmid = j.xmid
SET j.xmdw = f.xmdw
WHERE f.xmdm IN ('Y250403087', 'Y99900030', 'Y250305021', 'Y4250101017', 'Y250305012');

UPDATE bgxt_xmzh_mx mx
JOIN sys_jyxm_full f ON f.xmid = mx.xmid
SET mx.xmdw = f.xmdw
WHERE f.xmdm IN ('Y250403087', 'Y99900030', 'Y250305021', 'Y4250101017', 'Y250305012');
