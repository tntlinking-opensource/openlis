-- Keep urine analyzer item codes aligned with the combo detail codes.

UPDATE sys_cjdzb d
JOIN bgxt_xmzh_mx mx ON mx.xmid = d.xmid AND mx.zhid = 4
SET d.xmdm = mx.xmdm,
    d.yqxmdw = COALESCE(mx.xmdw, '');
