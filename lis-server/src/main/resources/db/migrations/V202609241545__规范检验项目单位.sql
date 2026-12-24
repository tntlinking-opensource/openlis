-- 检验项目单位标准化
-- 将 HIS 收费计量单位从检验结果的“单位”中移除，并补齐常见医学单位。
SET NAMES utf8mb4;

-- 1. 收费/操作类计量字段不是医学检验结果单位，统一清空。
UPDATE sys_jyxm_full
SET xmdw = ''
WHERE TRIM(COALESCE(xmdw, '')) IN (
    '项', '次', '套', '例', '组', '单位', '二次',
    '每试验项目', '每种药', '每种药物', '每个取材部位', '每侧', '每测',
    '每个标本，每种染色', '每种病毒', '每个部位', '每指、每肢（趾）'
);

-- 2. 血细胞计数单位统一写法。
UPDATE sys_jyxm_full SET xmdw = '10^9/L'
WHERE TRIM(COALESCE(xmdw, '')) IN ('10*9/L', '10⁹/L');

UPDATE sys_jyxm_full SET xmdw = '10^12/L'
WHERE TRIM(COALESCE(xmdw, '')) IN ('10*12/L', '10¹²/L');

-- 3. 尿液分析定量/半定量项目使用医学常用单位。
UPDATE sys_jyxm_full SET xmdw = '个/μL'
WHERE TRIM(COALESCE(xmdw, '')) IN ('Cell/uL', '个/uL');

UPDATE sys_jyxm_full SET xmdw = 'mmol/L'
WHERE xmdm IN ('URIT_GLU', 'URIT_VC', 'URIT_KET')
   OR xmzwmc IN ('葡萄糖', '维生素C', '酮体', '甘油', '甘油三酯', '总胆固醇',
                 '高密度脂蛋白胆固醇', '低密度脂蛋白胆固醇', '尿素', '血氨')
   OR xmdm IN ('Y15001231', 'Y17250403017', 'Y250303016', 'Y250305010',
               'Y250305022', 'Y250305023', 'Y7250307001', 'Y4250302001');

UPDATE sys_jyxm_full SET xmdw = 'umol/L'
WHERE xmzwmc IN ('总胆红素', '直接胆红素', '间接胆红素', '结合胆红素',
                 '总胆汁酸', '尿酸', '肌酐', '血氨')
   OR xmdm IN ('Y13250305031', 'Y250305013', 'Y250305014', 'Y250305015',
               'Y250305016', 'Y250305017', 'Y250305020', 'Y2503070002',
               'Y250305010');

UPDATE sys_jyxm_full SET xmdw = 'U/L'
WHERE xmzwmc IN ('丙氨酸氨基转移酶', '天门冬氨酸氨基转移酶',
                 '血清丙氨酸氨基转移酶', '血清γ-谷氨酰基转移酶',
                 '天门冬安酸氨基转移酶', '碱性磷酸酶', '血清碱性磷酸酶',
                 'γ-谷氨酰基转移酶', '乳酸脱氢酶', 'α-羟丁酸脱氢酶',
                 '肌酸激酶', '肌酸激酶MB', '淀粉酶')
   OR xmdm IN ('Y250305008', 'Y250305009', 'Y250305011', 'Y250305018',
               'Y250305024', 'Y250305027', 'Y250305028', 'Y250306007',
               'Y250306074', 'Y250306075', 'Y250308004', 'Y93256656',
               'LEGACY_143', 'LEGACY_144');

UPDATE sys_jyxm_full SET xmdw = 'g/L'
WHERE xmzwmc IN ('总蛋白', '白蛋白', '纤维蛋白原', '血浆纤维蛋白抗原')
   OR xmdm IN ('Y17250403017', 'Y17250403018', 'Y25036590001', 'Y00000338');

UPDATE sys_jyxm_full SET xmdw = 'mmol/L'
WHERE xmzwmc IN ('钾', '钠', '氯', '钙')
   OR xmdm IN ('Y00000331', 'Y00000332', 'Y00000333', 'Y00000334');

-- 4. 免疫、内分泌、肿瘤标志物单位。
UPDATE sys_jyxm_full SET xmdw = 'ng/mL'
WHERE xmzwmc IN ('游离前列腺特异性抗原', '总前列腺特异性抗原',
                 '游离前列腺特异抗原', '前列腺特异性抗原',
                 '肌红蛋白', '肌钙蛋白I', '甲胎蛋白', '癌胚抗原',
                 '降钙素原', '25羟维生素D', '25-羟基维生素D')
   OR xmdm IN ('Y1260002', 'Y250306010', 'Y250404001_01', 'Y310507007',
               'Y51250404002', 'Y68250310054', 'Y99900018', 'Y99900027',
               'Y99900028');

UPDATE sys_jyxm_full SET xmdw = 'pg/mL'
WHERE xmzwmc IN ('B型钠尿肽前体', '甲状旁腺激素', '白介素')
   OR xmdm IN ('Y52503060132047', 'Y99900028', 'Y99900029');

UPDATE sys_jyxm_full SET xmdw = 'mIU/L'
WHERE xmzwmc = '促甲状腺激素' OR xmdm = 'Y51250310001';

UPDATE sys_jyxm_full SET xmdw = 'pmol/L'
WHERE xmzwmc IN ('游离甲状腺素', '游离三碘甲状腺原氨酸')
   OR xmdm IN ('Y51250310013_02', 'Y51250310014');

UPDATE sys_jyxm_full SET xmdw = 'nmol/L'
WHERE xmzwmc IN ('甲状腺素T4', '三碘甲状腺原氨酸')
   OR xmdm IN ('Y12545001', 'Y99900024');

UPDATE sys_jyxm_full SET xmdw = 'IU/mL'
WHERE xmzwmc IN ('类风湿因子', '甲状腺球蛋白抗体', '甲状腺微粒体抗体')
   OR xmdm IN ('Y1260001', 'Y99900025', 'Y99900026');

UPDATE sys_jyxm_full SET xmdw = 'mg/L'
WHERE xmzwmc = 'C反应蛋白' OR xmdm = 'Y250401025';

UPDATE sys_jyxm_full SET xmdw = 'ng/mL'
WHERE xmzwmc IN ('肌酸激酶MB质量', 'B型钠尿肽前体')
   OR xmdm IN ('Y92503060031');

-- 5. 凝血相关单位。
UPDATE sys_jyxm_full SET xmdw = 's'
WHERE xmzwmc IN ('凝血酶原时间', '凝血酶时间', '活化部分凝血活酶时间')
   OR xmdm IN ('Y2501450001', 'Y250203035', 'Y00000337');

UPDATE sys_jyxm_full SET xmdw = 'mg/L FEU'
WHERE xmzwmc = 'D-二聚体';

UPDATE sys_jyxm_full SET xmdw = 'mm/h'
WHERE xmzwmc = '红细胞沉降率' OR xmdm = 'Y3250101008';

UPDATE sys_jyxm_full SET xmdw = '%'
WHERE xmzwmc = '糖化血红蛋白' OR xmdm = 'Y26250302003';

-- 6. 组合项目明细同步检验项目单位。
UPDATE bgxt_xmzh_mx mx
JOIN sys_jyxm_full j ON j.xmid = mx.xmid
SET mx.xmdw = j.xmdw;
