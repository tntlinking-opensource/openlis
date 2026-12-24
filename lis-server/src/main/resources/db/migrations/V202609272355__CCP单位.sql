-- Anti-CCP is quantitative and reports in U/mL.

UPDATE sys_jyxm_full
SET xmdw = 'U/mL'
WHERE xmdm = 'Z1060306608';

UPDATE bgxt_xmzh_mx mx
JOIN sys_jyxm_full f ON f.xmid = mx.xmid
SET mx.xmdw = f.xmdw
WHERE f.xmdm = 'Z1060306608';

UPDATE sys_bbzl b
JOIN sys_jyxm_full f ON f.xmid = b.bmid
SET b.xmdw = f.xmdw,
    b.xmdw2 = f.xmdw
WHERE f.xmdm = 'Z1060306608';
