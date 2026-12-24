-- 维护组合项目的医学分类和标本类型，避免 HIS 同步/历史数据生成后
-- 在门诊采样、住院采样等页面显示为 HIS 或空白。
SET NAMES utf8mb4;
START TRANSACTION;

UPDATE bgxt_xmzh_zb
SET zhlx = CASE
        WHEN zhmc LIKE '%血常规%' THEN '血液'
        WHEN zhmc LIKE '%血型%' THEN '血液'
        WHEN zhmc LIKE '%输血前%' THEN '免疫'
        WHEN zhmc LIKE '%尿%' THEN '体液'
        WHEN zhmc LIKE '%粪便%' OR zhmc LIKE '%大便%' OR zhmc LIKE '%隐血%' THEN '体液'
        WHEN zhmc LIKE '%真菌%' OR zhmc LIKE '%涂片%' OR zhmc LIKE '%培养%' OR zhmc LIKE '%特殊介质%' THEN '微生物'
        WHEN zhmc LIKE '%凝血%' THEN '凝血'
        WHEN zhmc LIKE '%肝%' OR zhmc LIKE '%肾%' OR zhmc LIKE '%血脂%' OR zhmc LIKE '%血糖%'
          OR zhmc LIKE '%心肌酶%' OR zhmc LIKE '%电解质%' OR zhmc LIKE '%胆红素%'
          OR zhmc LIKE '%胆固醇%' OR zhmc LIKE '%甘油三酯%' OR zhmc LIKE '%淀粉酶%' THEN '生化'
        WHEN zhmc LIKE '%甲功%' OR zhmc LIKE '%甲状腺%' OR zhmc LIKE '%感染%' OR zhmc LIKE '%免疫%'
          OR zhmc LIKE '%风湿%' OR zhmc LIKE '%C反应蛋白%' OR zhmc LIKE '%肿瘤%'
          OR zhmc LIKE '%抗体%' OR zhmc LIKE '%抗原%' THEN '免疫'
        ELSE '其他'
    END,
    bbzl = CASE
        WHEN zhmc LIKE '%血常规%' OR zhmc LIKE '%血型%' THEN 18
        WHEN zhmc LIKE '%尿%' THEN 17
        WHEN zhmc LIKE '%粪便%' OR zhmc LIKE '%大便%' OR zhmc LIKE '%隐血%' THEN 26
        WHEN zhmc LIKE '%凝血%' THEN 2
        WHEN zhmc LIKE '%真菌%' OR zhmc LIKE '%涂片%' OR zhmc LIKE '%分泌物%' THEN 38
        WHEN zhmc LIKE '%特殊介质%' THEN 102
        ELSE 1
    END
WHERE COALESCE(zhlx, '') IN ('', 'HIS', '其他')
   OR bbzl IS NULL OR bbzl = 0;

UPDATE bgxt_patient_application_item i
JOIN bgxt_xmzh_zb z ON z.zhid = i.combo_id
JOIN sys_bbzl_dict d ON d.bm = z.bbzl
SET i.category = z.zhlx,
    i.specimen_type = d.bmsm
WHERE COALESCE(i.category, '') IN ('', 'HIS', '其他')
   OR COALESCE(i.specimen_type, '') IN ('', '标本类型');

UPDATE bgxt_patient_application_item i
JOIN bgxt_xmzh_zb z
  ON CONVERT(z.his_xmdm USING utf8mb4) COLLATE utf8mb4_general_ci =
     CONVERT(i.project_code USING utf8mb4) COLLATE utf8mb4_general_ci
JOIN sys_bbzl_dict d ON d.bm = z.bbzl
SET i.category = z.zhlx,
    i.specimen_type = d.bmsm
WHERE z.his_xmdm IS NOT NULL AND z.his_xmdm <> ''
  AND (COALESCE(i.category, '') IN ('', 'HIS', '其他')
       OR COALESCE(i.specimen_type, '') IN ('', '标本类型'));

UPDATE bgxt_patient_application_item
SET category = CASE
        WHEN project_name LIKE '%血常规%' OR project_name LIKE '%血型%' THEN '血液'
        WHEN project_name LIKE '%输血前%' THEN '免疫'
        WHEN project_name LIKE '%尿%' THEN '体液'
        WHEN project_name LIKE '%粪便%' OR project_name LIKE '%大便%' OR project_name LIKE '%隐血%' THEN '体液'
        WHEN project_name LIKE '%真菌%' OR project_name LIKE '%涂片%' OR project_name LIKE '%培养%' OR project_name LIKE '%特殊介质%' THEN '微生物'
        WHEN project_name LIKE '%凝血%' THEN '凝血'
        WHEN project_name LIKE '%肝%' OR project_name LIKE '%肾%' OR project_name LIKE '%血脂%' OR project_name LIKE '%血糖%'
          OR project_name LIKE '%心肌酶%' OR project_name LIKE '%电解质%' OR project_name LIKE '%胆红素%'
          OR project_name LIKE '%胆固醇%' OR project_name LIKE '%甘油三酯%' OR project_name LIKE '%淀粉酶%' THEN '生化'
        WHEN project_name LIKE '%甲功%' OR project_name LIKE '%甲状腺%' OR project_name LIKE '%感染%' OR project_name LIKE '%免疫%'
          OR project_name LIKE '%风湿%' OR project_name LIKE '%C反应蛋白%' OR project_name LIKE '%肿瘤%'
          OR project_name LIKE '%抗体%' OR project_name LIKE '%抗原%' THEN '免疫'
        ELSE COALESCE(NULLIF(category, ''), '其他')
    END,
    specimen_type = CASE
        WHEN project_name LIKE '%血常规%' OR project_name LIKE '%血型%' THEN '全血'
        WHEN project_name LIKE '%尿%' THEN '尿液'
        WHEN project_name LIKE '%粪便%' OR project_name LIKE '%大便%' OR project_name LIKE '%隐血%' THEN '粪便'
        WHEN project_name LIKE '%凝血%' THEN '血浆'
        WHEN project_name LIKE '%真菌%' OR project_name LIKE '%涂片%' OR project_name LIKE '%分泌物%' THEN '分泌物'
        WHEN project_name LIKE '%特殊介质%' THEN '其它'
        ELSE '血清'
    END
WHERE COALESCE(category, '') IN ('', 'HIS', '其他', '常规')
   OR COALESCE(specimen_type, '') IN ('', '标本类型');

UPDATE lis_interface_order_combo l
JOIN bgxt_xmzh_zb z ON z.zhid = l.lis_combo_id
JOIN sys_bbzl_dict d ON d.bm = z.bbzl
SET l.specimen_type_code = CAST(z.bbzl AS CHAR),
    l.specimen_type = d.bmsm
WHERE COALESCE(l.specimen_type_code, '') = ''
   OR COALESCE(l.specimen_type, '') = '';

UPDATE sys_jyxm_full
SET item_type = CASE
        WHEN xmzwmc LIKE '%抗体%' OR xmzwmc LIKE '%抗原%' OR xmzwmc LIKE '%免疫%'
          OR xmzwmc LIKE '%肝炎%' OR xmzwmc LIKE '%乙肝%' OR xmzwmc LIKE '%病毒%'
          OR xmzwmc LIKE '%甲胎蛋白%' OR xmzwmc LIKE '%癌胚抗原%' OR xmzwmc LIKE '%糖类抗原%'
          OR xmzwmc LIKE '%前列腺特异性抗原%' OR xmzwmc LIKE '%甲状腺%' OR xmzwmc LIKE '%促甲状腺%'
          OR xmzwmc LIKE '%激素%' OR xmzwmc LIKE '%C反应蛋白%' OR xmzwmc LIKE '%降钙素原%'
          OR xmzwmc LIKE '%类风湿%' OR xmzwmc LIKE '%抗链%' OR xmzwmc LIKE '%抗CCP%'
          OR xmzwmc LIKE '%抗核%' OR xmzwmc LIKE '%HLA%' OR xmzwmc LIKE '%结核%'
          OR xmzwmc LIKE '%梅毒%' OR xmzwmc LIKE '%肺炎衣原体%' OR xmzwmc LIKE '%支原体%'
          OR xmzwmc LIKE '%衣原体%' OR xmzwmc LIKE '%肥达%' OR xmzwmc LIKE '%冷凝集%'
          OR xmzwmc LIKE '%嗜异性%' OR xmzwmc LIKE '%轮状病毒%' OR xmzwmc LIKE '%呼吸道合胞病毒%'
          OR xmzwmc LIKE '%副流感病毒%' OR xmzwmc LIKE '%胰岛素%' OR xmzwmc LIKE '%甲状旁腺%'
          OR xmzwmc LIKE '%白介素%' THEN 2
        WHEN xmzwmc LIKE '%血细胞%' OR xmzwmc LIKE '%血红蛋白%' OR xmzwmc LIKE '%红细胞%'
          OR xmzwmc LIKE '%白细胞%' OR xmzwmc LIKE '%血小板%' OR xmzwmc LIKE '%中性粒%'
          OR xmzwmc LIKE '%淋巴%' OR xmzwmc LIKE '%单核%' OR xmzwmc LIKE '%嗜酸%'
          OR xmzwmc LIKE '%嗜碱%' OR xmzwmc LIKE '%红细胞压积%' OR xmzwmc LIKE '%分布宽度%'
          OR xmzwmc LIKE '%平均血小板体积%' OR xmzwmc LIKE '%血型%' OR xmzwmc LIKE '%交叉配血%'
          OR xmzwmc LIKE '%凝血%' OR xmzwmc LIKE '%纤维蛋白%' OR xmzwmc LIKE '%D-二聚体%'
          OR xmzwmc LIKE '%出血时间%' OR xmzwmc LIKE '%红细胞沉降率%' OR xmzwmc LIKE '%骨髓%'
          OR xmdm IN ('WBC','RBC','HGB','HCT','MCV','MCH','MCHC','PLT','NEU#','NEU%','LYM#','LYM%',
                      'MON#','MON%','EOS#','EOS%','BAS#','BAS%','PCT','RDW-CV','RDW-SD','MPV','PDW',
                      'P-LCR','P-LCC','INR','PTP') THEN 3
        WHEN xmzwmc LIKE '%培养%' OR xmzwmc LIKE '%涂片%' OR xmzwmc LIKE '%药敏%'
          OR xmzwmc LIKE '%真菌%' OR xmzwmc LIKE '%细菌%' OR xmzwmc LIKE '%念珠菌%'
          OR xmzwmc LIKE '%结核菌%' OR xmdm = 'Y250502001' THEN 4
        WHEN xmzwmc LIKE '%尿液%' OR xmzwmc LIKE '%粪便%' OR xmzwmc LIKE '%大便%'
          OR xmzwmc LIKE '%镜检%' OR xmzwmc LIKE '%穿刺液%' OR xmzwmc LIKE '%胸腹水%'
          OR xmzwmc LIKE '%脑脊液%' OR xmzwmc LIKE '%体液%'
          OR xmdm IN ('URO','UBIL','KET','BLD','PRO','NIT','LEU','UGLU','USG','UPH',
                      'URIT_PH','URIT_NIT','URIT_GLU','URIT_VC','URIT_SG','URIT_BLD',
                      'URIT_PRO','URIT_BIL','URIT_URO','URIT_KET','URIT_WBC',
                      'FCOLOR','FCONS','FWBC','FRBC','FPARA','FFUNG','FBODY','FUNDIG',
                      'FFAT','FMUCUS','FOVA') THEN 0
        WHEN xmzwmc LIKE '%胆固醇%' OR xmzwmc LIKE '%甘油三酯%' OR xmzwmc LIKE '%胆红素%'
          OR xmzwmc LIKE '%转氨酶%' OR xmzwmc LIKE '%磷酸酶%' OR xmzwmc LIKE '%转肽酶%'
          OR xmzwmc LIKE '%蛋白%' OR xmzwmc LIKE '%葡萄糖%' OR xmzwmc LIKE '%血糖%'
          OR xmzwmc LIKE '%肌酐%' OR xmzwmc LIKE '%尿素%' OR xmzwmc LIKE '%尿酸%'
          OR xmzwmc LIKE '%电解质%' OR xmzwmc LIKE '%淀粉酶%' OR xmzwmc LIKE '%肌酸激酶%'
          OR xmzwmc LIKE '%乳酸脱氢酶%' OR xmzwmc LIKE '%钠%' OR xmzwmc LIKE '%钾%'
          OR xmzwmc LIKE '%氯%' OR xmzwmc LIKE '%钙%' OR xmzwmc LIKE '%磷%'
          OR xmzwmc LIKE '%镁%' OR xmzwmc LIKE '%糖化血红蛋白%' THEN 1
        ELSE item_type
    END
WHERE item_type IS NULL OR item_type IN (0, 1, 2, 3, 4);

COMMIT;
