-- 尿常规镜检项目
-- 新增检验项目并绑定到组合项目“尿常规”，不修改尿液分析仪现有通道。
SET NAMES utf8mb4;

INSERT INTO sys_jyxm_full
    (xmdm, xmzwmc, xmywmc, pym, xmdw, xmjd, xmlx, jsbz, xs, sjxhl, tybz, dybz, zsbz, sfbz, gzl, item_type, lcyy)
VALUES
    ('URIT_MIC_RBC',  '镜检红细胞',   'MICROSCOPIC RBC',       'JJHXB', '个/HPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检'),
    ('URIT_MIC_WBC',  '镜检白细胞',   'MICROSCOPIC WBC',       'JJHXB', '个/HPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检'),
    ('URIT_MIC_EPI',  '镜检上皮细胞', 'MICROSCOPIC EPITHELIAL', 'JJSBXB', '个/HPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检'),
    ('URIT_MIC_CAST', '镜检管型',     'MICROSCOPIC CAST',      'JJGX',  '个/LPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检'),
    ('URIT_MIC_CRY',  '镜检结晶',     'MICROSCOPIC CRYSTAL',   'JJJJ',  '个/HPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检'),
    ('URIT_MIC_MUC',  '镜检黏液丝',   'MICROSCOPIC MUCOUS',    'JJNYS', '个/LPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检'),
    ('URIT_MIC_FUNG', '镜检真菌',     'MICROSCOPIC FUNGUS',    'JJZJ',  '个/HPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检'),
    ('URIT_MIC_BACT', '镜检细菌',     'MICROSCOPIC BACTERIA',  'JJXJ',  '个/HPF', 1, NULL, 0, 0, 0, 0, 0, 0, 0, 0, NULL, '尿常规镜检')
ON DUPLICATE KEY UPDATE
    xmzwmc = VALUES(xmzwmc),
    xmywmc = VALUES(xmywmc),
    pym = VALUES(pym),
    xmdw = VALUES(xmdw),
    tybz = 0,
    dybz = 0,
    zsbz = 0,
    lcyy = VALUES(lcyy);

INSERT INTO bgxt_xmzh_mx (zhid, xmdm, xmzwmc, xmdw, xh, xmid, mrjg, sb_djid, bz)
SELECT 4,
       j.xmdm,
       j.xmzwmc,
       j.xmdw,
       CASE j.xmdm
           WHEN 'URIT_MIC_RBC' THEN 101
           WHEN 'URIT_MIC_WBC' THEN 102
           WHEN 'URIT_MIC_EPI' THEN 103
           WHEN 'URIT_MIC_CAST' THEN 104
           WHEN 'URIT_MIC_CRY' THEN 105
           WHEN 'URIT_MIC_MUC' THEN 106
           WHEN 'URIT_MIC_FUNG' THEN 107
           WHEN 'URIT_MIC_BACT' THEN 108
           ELSE 999
       END,
       j.xmid,
       '',
       NULL,
       '尿常规镜检'
FROM sys_jyxm_full j
LEFT JOIN bgxt_xmzh_mx mx ON mx.zhid = 4 AND mx.xmid = j.xmid
WHERE j.xmdm IN (
    'URIT_MIC_RBC',
    'URIT_MIC_WBC',
    'URIT_MIC_EPI',
    'URIT_MIC_CAST',
    'URIT_MIC_CRY',
    'URIT_MIC_MUC',
    'URIT_MIC_FUNG',
    'URIT_MIC_BACT'
)
AND mx.id IS NULL;
