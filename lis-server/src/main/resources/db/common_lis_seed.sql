-- Common LIS dictionary seed.
-- This script is idempotent: it only inserts missing rows and canonicalizes
-- the common item definitions used by the built-in panels.

CREATE TABLE IF NOT EXISTS bgxt_sample_process (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    brxx_id INT NOT NULL,
    process_code TINYINT NOT NULL,
    process_name VARCHAR(30) NOT NULL,
    operator_code VARCHAR(64),
    operator_name VARCHAR(64),
    operate_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_bgxt_sample_process (brxx_id, process_code),
    INDEX idx_bgxt_sample_process_time (brxx_id, operate_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- ---------------------------------------------------------------------------
-- Professional groups
-- ---------------------------------------------------------------------------
INSERT INTO sys_gzzd (gzdm, gzmc, pym, sybz, zxbz)
SELECT s.gzdm, s.gzmc, s.pym, 1, 1
FROM (
  SELECT '01' gzdm, '生化组' gzmc, 'shz' pym, 1 xh
  UNION ALL SELECT '02', '免疫组', 'myz', 2
  UNION ALL SELECT '03', '常规组', 'cgz', 3
  UNION ALL SELECT '04', '微生物组', 'wswz', 4
  UNION ALL SELECT '05', '分子组', 'fzz', 5
  UNION ALL SELECT '06', '输血组', 'sxz', 6
  UNION ALL SELECT '09', '外送组', 'wsz', 9
) s
WHERE NOT EXISTS (SELECT 1 FROM sys_gzzd g WHERE g.gzdm = s.gzdm);

INSERT INTO sys_sbdjb (sbdm, sbmc, sbbm, ksdm, gzzdm, pym, zxbz, tybz)
SELECT s.sbdm, s.sbmc, s.sbbm, s.ksdm, s.gzzdm, s.pym, 1, 0
FROM (
  SELECT 'INS001' sbdm, '生化分析仪' sbmc, 'SH-001' sbbm, '01' ksdm, '01' gzzdm, 'shfxy' pym
  UNION ALL SELECT 'INS002', '血常规分析仪', 'XC-001', '01', '03', 'xcgfxy'
  UNION ALL SELECT 'INS003', '尿液分析仪', 'NY-001', '02', '03', 'nyfxy'
  UNION ALL SELECT 'SF-8200', '凝血分析仪', 'NX-8200', '01', '03', 'nxfxy'
  UNION ALL SELECT 'FA280', '粪便分析仪', 'FB-280', '01', '03', 'fbfxy'
  UNION ALL SELECT 'BECKMAN', '免疫分析仪', 'MY-BECKMAN', '02', '02', 'myfxy'
  UNION ALL SELECT 'PA120', '特定蛋白分析仪', 'TDDB-120', '02', '02', 'tddbfxy'
  UNION ALL SELECT '输血科', '输血检验', 'SX-001', '03', '06', 'sxjy'
  UNION ALL SELECT '外送检验项目', '外送检验', 'WS-001', '01', '09', 'wsjy'
) s
WHERE NOT EXISTS (SELECT 1 FROM sys_sbdjb d WHERE d.sbdm = s.sbdm);

UPDATE sys_sbdjb s
JOIN (
  SELECT 'BC5800' sbdm, '03' gzzdm
  UNION ALL SELECT 'AU-400', '01'
  UNION ALL SELECT 'LX-5000', '03'
  UNION ALL SELECT 'INS001', '01'
  UNION ALL SELECT 'INS002', '03'
  UNION ALL SELECT 'INS003', '03'
  UNION ALL SELECT 'AU680', '01'
  UNION ALL SELECT 'SF-8000', '03'
  UNION ALL SELECT 'BC-3200', '03'
  UNION ALL SELECT 'BC-5180', '03'
  UNION ALL SELECT 'LX_7860', '03'
  UNION ALL SELECT 'BECKMAN', '02'
  UNION ALL SELECT '微生物-手工', '04'
  UNION ALL SELECT 'sg', '04'
  UNION ALL SELECT 'IS-1200', '02'
  UNION ALL SELECT 'Accte400', '01'
  UNION ALL SELECT 'AVE761', '03'
  UNION ALL SELECT 'KX-21N', '03'
  UNION ALL SELECT 'BC-6600', '03'
  UNION ALL SELECT 'PA120', '02'
  UNION ALL SELECT 'LX-8000R', '03'
  UNION ALL SELECT 'DXI800', '02'
  UNION ALL SELECT 'ABL80', '03'
  UNION ALL SELECT 'D7-CRP', '03'
  UNION ALL SELECT 'DL-96II', '04'
  UNION ALL SELECT 'AU5800', '01'
  UNION ALL SELECT 'FUS-2000', '03'
  UNION ALL SELECT 'SF-8200', '03'
  UNION ALL SELECT 'FA280', '03'
  UNION ALL SELECT '天隆Gentier-96E', '05'
  UNION ALL SELECT 'CL6000i', '02'
  UNION ALL SELECT 'H9', '01'
  UNION ALL SELECT '输血科', '06'
  UNION ALL SELECT '达安AGS8830-16', '05'
  UNION ALL SELECT '安图Molec-3000', '05'
  UNION ALL SELECT 'MA-600', '05'
  UNION ALL SELECT 'GEM-5000', '01'
  UNION ALL SELECT 'Q20', '02'
  UNION ALL SELECT '外送检验项目', '09'
) m ON m.sbdm = s.sbdm
SET s.gzzdm = m.gzzdm,
    s.zxbz = COALESCE(s.zxbz, 1);

-- ---------------------------------------------------------------------------
-- Common item dictionary
-- ---------------------------------------------------------------------------
INSERT INTO sys_jyxm_full
  (xmdm, xmzwmc, xmywmc, pym, xmdw, xmjd, xmlx, jsbz, xs, sjxhl, tybz, dybz, zsbz, sfbz, gzl)
SELECT s.xmdm, s.xmzwmc, s.xmzwmc, s.pym, s.xmdw, s.xmjd, s.xmlx, 0, 1.000, 0.000, 0, 1, 0, 0.00, 0.00
FROM (
  SELECT 'WBC' xmdm, '白细胞计数' xmzwmc, 'bxbjs' pym, '10^9/L' xmdw, 2 xmjd, 1 xmlx
  UNION ALL SELECT 'RBC', '红细胞计数', 'hxbjs', '10^12/L', 2, 1
  UNION ALL SELECT 'HGB', '血红蛋白', 'xgdb', 'g/L', 0, 1
  UNION ALL SELECT 'HCT', '红细胞压积', 'hxbjz', '%', 1, 1
  UNION ALL SELECT 'MCV', '平均红细胞体积', 'pjhxbj', 'fL', 1, 1
  UNION ALL SELECT 'MCH', '平均红细胞血红蛋白量', 'pjhxbhdb', 'pg', 1, 1
  UNION ALL SELECT 'MCHC', '平均红细胞血红蛋白浓度', 'pjhxbhdbnd', 'g/L', 0, 1
  UNION ALL SELECT 'PLT', '血小板计数', 'xxbjs', '10^9/L', 0, 1
  UNION ALL SELECT 'NEU#', '中性粒细胞计数', 'zxlxbbjs', '10^9/L', 2, 1
  UNION ALL SELECT 'NEU%', '中性粒细胞百分比', 'zxlxbbbfb', '%', 1, 1
  UNION ALL SELECT 'LYM#', '淋巴细胞计数', 'lxbxbbjs', '10^9/L', 2, 1
  UNION ALL SELECT 'LYM%', '淋巴细胞百分比', 'lxbxbbbfb', '%', 1, 1
  UNION ALL SELECT 'MON#', '单核细胞计数', 'dhxbbjs', '10^9/L', 2, 1
  UNION ALL SELECT 'MON%', '单核细胞百分比', 'dhxbbbfb', '%', 1, 1
  UNION ALL SELECT 'EOS#', '嗜酸性粒细胞计数', 'ssxlbxbbjs', '10^9/L', 2, 1
  UNION ALL SELECT 'EOS%', '嗜酸性粒细胞百分比', 'ssxlbxbbbfb', '%', 1, 1
  UNION ALL SELECT 'BAS#', '嗜碱性粒细胞计数', 'sjxlbxbbjs', '10^9/L', 2, 1
  UNION ALL SELECT 'BAS%', '嗜碱性粒细胞百分比', 'sjxlbxbbbfb', '%', 1, 1
  UNION ALL SELECT 'GLU', '葡萄糖', 'ptt', 'mmol/L', 2, 1
  UNION ALL SELECT 'BUN', '尿素氮', 'nsd', 'mmol/L', 2, 1
  UNION ALL SELECT 'CREA', '肌酐', 'jg', 'umol/L', 1, 1
  UNION ALL SELECT 'UA', '尿酸', 'ns', 'umol/L', 0, 1
  UNION ALL SELECT 'TP', '总蛋白', 'zdb', 'g/L', 1, 1
  UNION ALL SELECT 'ALB', '白蛋白', 'bd', 'g/L', 1, 1
  UNION ALL SELECT 'GLOB', '球蛋白', 'qdb', 'g/L', 1, 1
  UNION ALL SELECT 'ALT', '谷丙转氨酶', 'gbzms', 'U/L', 1, 1
  UNION ALL SELECT 'AST', '谷草转氨酶', 'gszms', 'U/L', 1, 1
  UNION ALL SELECT 'GGT', '谷氨酰转肽酶', 'gaxzms', 'U/L', 1, 1
  UNION ALL SELECT 'ALP', '碱性磷酸酶', 'jxlsm', 'U/L', 1, 1
  UNION ALL SELECT 'TBIL', '总胆红素', 'zdhs', 'umol/L', 1, 1
  UNION ALL SELECT 'DBIL', '直接胆红素', 'zjhs', 'umol/L', 1, 1
  UNION ALL SELECT 'TC', '总胆固醇', 'zdgc', 'mmol/L', 2, 1
  UNION ALL SELECT 'TG', '甘油三酯', 'gysz', 'mmol/L', 2, 1
  UNION ALL SELECT 'HDL-C', '高密度脂蛋白胆固醇', 'gmdzdbdgc', 'mmol/L', 2, 1
  UNION ALL SELECT 'LDL-C', '低密度脂蛋白胆固醇', 'dmdzdbdgc', 'mmol/L', 2, 1
  UNION ALL SELECT 'APOA1', '载脂蛋白A1', 'zzdba1', 'g/L', 2, 1
  UNION ALL SELECT 'APOB', '载脂蛋白B', 'zzdbb', 'g/L', 2, 1
  UNION ALL SELECT 'LPA', '脂蛋白(a)', 'zdbA', 'mg/L', 0, 1
  UNION ALL SELECT 'NEFA', '游离脂肪酸', 'ylzfm', 'mmol/L', 2, 1
  UNION ALL SELECT 'CK', '肌酸激酶', 'jsjm', 'U/L', 1, 1
  UNION ALL SELECT 'CK-MB', '肌酸激酶同工酶', 'jsjmtgm', 'U/L', 1, 1
  UNION ALL SELECT 'LDH', '乳酸脱氢酶', 'rstqm', 'U/L', 1, 1
  UNION ALL SELECT 'AMY', '淀粉酶', 'dfm', 'U/L', 1, 1
  UNION ALL SELECT 'LPS', '脂肪酶', 'zfm', 'U/L', 1, 1
  UNION ALL SELECT 'K', '钾', 'j', 'mmol/L', 2, 1
  UNION ALL SELECT 'NA', '钠', 'n', 'mmol/L', 1, 1
  UNION ALL SELECT 'CL', '氯', 'l', 'mmol/L', 1, 1
  UNION ALL SELECT 'CA', '钙', 'g', 'mmol/L', 2, 1
  UNION ALL SELECT 'P', '无机磷', 'wjl', 'mmol/L', 2, 1
  UNION ALL SELECT 'MG', '镁', 'm', 'mmol/L', 2, 1
  UNION ALL SELECT 'CRP', 'C反应蛋白', 'cfydb', 'mg/L', 2, 1
  UNION ALL SELECT 'hs-CRP', '超敏C反应蛋白', 'cmcfydb', 'mg/L', 2, 1
  UNION ALL SELECT 'PCT', '降钙素原', 'jgsy', 'ng/mL', 2, 1
  UNION ALL SELECT 'PT', '凝血酶原时间', 'nxymsj', 's', 1, 1
  UNION ALL SELECT 'APTT', '活化部分凝血活酶时间', 'hhbfnxhmsj', 's', 1, 1
  UNION ALL SELECT 'FIB', '纤维蛋白原', 'xwdby', 'g/L', 2, 1
  UNION ALL SELECT 'TT', '凝血酶时间', 'nxmsj', 's', 1, 1
  UNION ALL SELECT 'D-DIMER', 'D-二聚体', 'dejt', 'mg/L', 2, 1
  UNION ALL SELECT 'TSH', '促甲状腺素', 'cjzxs', 'uIU/mL', 3, 1
  UNION ALL SELECT 'FT3', '游离三碘甲状腺原氨酸', 'ylsdjzxyas', 'pmol/L', 2, 1
  UNION ALL SELECT 'FT4', '游离甲状腺素', 'yljzxs', 'pmol/L', 2, 1
  UNION ALL SELECT 'T3', '三碘甲状腺原氨酸', 'sdjzxyas', 'nmol/L', 2, 1
  UNION ALL SELECT 'T4', '甲状腺素', 'jzxs', 'nmol/L', 2, 1
  UNION ALL SELECT 'TG-Ab', '甲状腺球蛋白抗体', 'jzxqdbkt', 'IU/mL', 2, 1
  UNION ALL SELECT 'TPO-Ab', '甲状腺过氧化物酶抗体', 'jzxgyhwmkt', 'IU/mL', 2, 1
  UNION ALL SELECT 'AFP', '甲胎蛋白', 'jtdb', 'ng/mL', 2, 1
  UNION ALL SELECT 'CEA', '癌胚抗原', 'apky', 'ng/mL', 2, 1
  UNION ALL SELECT 'CA125', '糖类抗原125', 'tlky125', 'U/mL', 2, 1
  UNION ALL SELECT 'CA199', '糖类抗原19-9', 'tlky199', 'U/mL', 2, 1
  UNION ALL SELECT 'PSA', '前列腺特异性抗原', 'qlxtyxky', 'ng/mL', 3, 1
  UNION ALL SELECT 'HBsAg', '乙肝表面抗原', 'ygbmky', 'S/CO', 2, 0
  UNION ALL SELECT 'Anti-HBs', '乙肝表面抗体', 'ygbmkt', 'mIU/mL', 2, 1
  UNION ALL SELECT 'HBeAg', '乙肝e抗原', 'ygeky', 'S/CO', 2, 0
  UNION ALL SELECT 'Anti-HBe', '乙肝e抗体', 'ygekt', 'S/CO', 2, 0
  UNION ALL SELECT 'Anti-HBc', '乙肝核心抗体', 'yghxkt', 'S/CO', 2, 0
  UNION ALL SELECT 'Anti-HCV', '丙肝抗体', 'bgkt', 'S/CO', 2, 0
  UNION ALL SELECT 'HIV-Ab', '艾滋病抗体', 'azbkt', 'S/CO', 2, 0
  UNION ALL SELECT 'TP-Ab', '梅毒螺旋体抗体', 'mdlxtkt', 'S/CO', 2, 0
  UNION ALL SELECT 'URO', '尿胆原', 'ndy', 'umol/L', 2, 0
  UNION ALL SELECT 'UBIL', '尿胆红素', 'ndhs', '', 0, 0
  UNION ALL SELECT 'KET', '尿酮体', 'ntt', '', 0, 0
  UNION ALL SELECT 'BLD', '尿隐血', 'nyx', '', 0, 0
  UNION ALL SELECT 'PRO', '尿蛋白', 'ndb', '', 0, 0
  UNION ALL SELECT 'NIT', '亚硝酸盐', 'yxysy', '', 0, 0
  UNION ALL SELECT 'LEU', '白细胞酯酶', 'bxbzm', '', 0, 0
  UNION ALL SELECT 'UGLU', '尿葡萄糖', 'nptt', '', 0, 0
  UNION ALL SELECT 'USG', '尿比重', 'nbz', '', 3, 1
  UNION ALL SELECT 'UPH', '尿酸碱度', 'nsjd', '', 1, 1
  UNION ALL SELECT 'FCOLOR', '粪便颜色', 'fbys', '', 0, 0
  UNION ALL SELECT 'FCONS', '粪便性状', 'fbxz', '', 0, 0
  UNION ALL SELECT 'FWBC', '粪便白细胞', 'fbbxb', '', 0, 0
  UNION ALL SELECT 'FRBC', '粪便红细胞', 'fbhxb', '', 0, 0
  UNION ALL SELECT 'FOB', '粪便隐血', 'fbyx', '', 0, 0
  UNION ALL SELECT 'FPARA', '粪寄生虫', 'fjsc', '', 0, 0
  UNION ALL SELECT 'FFUNG', '粪便真菌', 'fbzj', '', 0, 0
  UNION ALL SELECT 'ABO', 'ABO血型', 'aboxx', '', 0, 0
  UNION ALL SELECT 'RH', 'Rh血型', 'Rhxx', '', 0, 0
) s
WHERE NOT EXISTS (SELECT 1 FROM sys_jyxm_full x WHERE x.xmdm = s.xmdm);

UPDATE sys_jyxm_full x
JOIN (
  SELECT 'WBC' xmdm, '白细胞计数' xmzwmc, 'bxbjs' pym, '10^9/L' xmdw, 2 xmjd
  UNION ALL SELECT 'RBC', '红细胞计数', 'hxbjs', '10^12/L', 2
  UNION ALL SELECT 'HGB', '血红蛋白', 'xgdb', 'g/L', 0
  UNION ALL SELECT 'HCT', '红细胞压积', 'hxbjz', '%', 1
  UNION ALL SELECT 'MCV', '平均红细胞体积', 'pjhxbj', 'fL', 1
  UNION ALL SELECT 'MCH', '平均红细胞血红蛋白量', 'pjhxbhdb', 'pg', 1
  UNION ALL SELECT 'MCHC', '平均红细胞血红蛋白浓度', 'pjhxbhdbnd', 'g/L', 0
  UNION ALL SELECT 'PLT', '血小板计数', 'xxbjs', '10^9/L', 0
  UNION ALL SELECT 'NEU#', '中性粒细胞计数', 'zxlxbbjs', '10^9/L', 2
  UNION ALL SELECT 'NEU%', '中性粒细胞百分比', 'zxlxbbbfb', '%', 1
  UNION ALL SELECT 'LYM#', '淋巴细胞计数', 'lxbxbbjs', '10^9/L', 2
  UNION ALL SELECT 'LYM%', '淋巴细胞百分比', 'lxbxbbbfb', '%', 1
  UNION ALL SELECT 'MON#', '单核细胞计数', 'dhxbbjs', '10^9/L', 2
  UNION ALL SELECT 'MON%', '单核细胞百分比', 'dhxbbbfb', '%', 1
  UNION ALL SELECT 'EOS#', '嗜酸性粒细胞计数', 'ssxlbxbbjs', '10^9/L', 2
  UNION ALL SELECT 'EOS%', '嗜酸性粒细胞百分比', 'ssxlbxbbbfb', '%', 1
  UNION ALL SELECT 'BAS#', '嗜碱性粒细胞计数', 'sjxlbxbbjs', '10^9/L', 2
  UNION ALL SELECT 'BAS%', '嗜碱性粒细胞百分比', 'sjxlbxbbbfb', '%', 1
  UNION ALL SELECT 'GLU', '葡萄糖', 'ptt', 'mmol/L', 2
  UNION ALL SELECT 'BUN', '尿素氮', 'nsd', 'mmol/L', 2
  UNION ALL SELECT 'CREA', '肌酐', 'jg', 'umol/L', 1
  UNION ALL SELECT 'UA', '尿酸', 'ns', 'umol/L', 0
  UNION ALL SELECT 'TP', '总蛋白', 'zdb', 'g/L', 1
  UNION ALL SELECT 'ALB', '白蛋白', 'bd', 'g/L', 1
  UNION ALL SELECT 'GLOB', '球蛋白', 'qdb', 'g/L', 1
  UNION ALL SELECT 'ALT', '谷丙转氨酶', 'gbzms', 'U/L', 1
  UNION ALL SELECT 'AST', '谷草转氨酶', 'gszms', 'U/L', 1
  UNION ALL SELECT 'GGT', '谷氨酰转肽酶', 'gaxzms', 'U/L', 1
  UNION ALL SELECT 'ALP', '碱性磷酸酶', 'jxlsm', 'U/L', 1
  UNION ALL SELECT 'TBIL', '总胆红素', 'zdhs', 'umol/L', 1
  UNION ALL SELECT 'DBIL', '直接胆红素', 'zjhs', 'umol/L', 1
) s ON s.xmdm = x.xmdm
SET x.xmzwmc = s.xmzwmc,
    x.xmywmc = s.xmzwmc,
    x.pym = s.pym,
    x.xmdw = s.xmdw,
    x.xmjd = s.xmjd,
    x.tybz = 0,
    x.dybz = 1;

-- ---------------------------------------------------------------------------
-- Common panels
-- ---------------------------------------------------------------------------
INSERT INTO bgxt_xmzh_zb (zhmc, pym, zhlx, zxbz, sybz, qybz)
SELECT s.zhmc, s.pym, s.zhlx, 1, 1, 1
FROM (
  SELECT '血常规三分类' zhmc, 'XCGSFL' pym, '常规' zhlx
  UNION ALL SELECT '血常规五分类', 'XCGWFL', '常规'
  UNION ALL SELECT '血常规', 'XCG', '常规'
  UNION ALL SELECT '尿常规', 'NCG', '常规'
  UNION ALL SELECT '粪便常规', 'FBCG', '常规'
  UNION ALL SELECT '粪便常规+隐血试验', 'FBCGYXSY', '常规'
  UNION ALL SELECT '肝功能', 'GGN', '生化'
  UNION ALL SELECT '肾功能', 'SGN', '生化'
  UNION ALL SELECT '血脂', 'XZ', '生化'
  UNION ALL SELECT '血脂四项', 'XZSX', '生化'
  UNION ALL SELECT '血糖血脂九项', 'XTXZJX', '生化'
  UNION ALL SELECT '血糖血脂五项', 'XTXZWX', '生化'
  UNION ALL SELECT '心肌酶三项（生化）', 'XJMSXSH', '生化'
  UNION ALL SELECT '电解质', 'DJZ', '生化'
  UNION ALL SELECT '凝血筛查四项', 'NXSCSX', '常规'
  UNION ALL SELECT '凝血筛查六项', 'NXSCLX', '常规'
  UNION ALL SELECT '凝血筛查两项', 'NXSCLX2', '常规'
  UNION ALL SELECT '甲功五项', 'JGWX', '免疫'
  UNION ALL SELECT '甲功七项', 'JGQX', '免疫'
  UNION ALL SELECT '甲状腺功能（三项）', 'JZXGN3', '免疫'
  UNION ALL SELECT '感染八项', 'GRBX', '免疫'
  UNION ALL SELECT '血型', 'XX', '常规'
  UNION ALL SELECT '高敏C反应蛋白', 'GMCFYDB', '免疫'
) s
WHERE NOT EXISTS (SELECT 1 FROM bgxt_xmzh_zb z WHERE z.zhmc = s.zhmc);

-- ---------------------------------------------------------------------------
-- Panel details. Each row is panel name, item code, display order, instrument.
-- ---------------------------------------------------------------------------
DELETE m
FROM bgxt_xmzh_mx m
JOIN bgxt_xmzh_zb z ON z.zhid = m.zhid
WHERE z.zhmc = '甲功七项'
  AND z.zhid = (SELECT MIN(z2.zhid) FROM (SELECT zhid, zhmc FROM bgxt_xmzh_zb) z2 WHERE z2.zhmc = z.zhmc)
  AND m.xmdm IN ('AFP', 'CEA');

INSERT INTO bgxt_xmzh_mx (zhid, xmdm, xmzwmc, xmdw, xh, xmid, sb_djid)
SELECT z.zhid, s.xmdm, x.xmzwmc, x.xmdw, s.xh, x.xmid, s.sb_djid
FROM (
  SELECT '血常规三分类' zhmc, 'WBC' xmdm, 1 xh, 5 sb_djid
  UNION ALL SELECT '血常规三分类', 'RBC', 2, 5
  UNION ALL SELECT '血常规三分类', 'HGB', 3, 5
  UNION ALL SELECT '血常规三分类', 'HCT', 4, 5
  UNION ALL SELECT '血常规三分类', 'MCV', 5, 5
  UNION ALL SELECT '血常规三分类', 'MCH', 6, 5
  UNION ALL SELECT '血常规三分类', 'MCHC', 7, 5
  UNION ALL SELECT '血常规三分类', 'PLT', 8, 5
  UNION ALL SELECT '血常规三分类', 'LYM%', 9, 5
  UNION ALL SELECT '血常规三分类', 'MON%', 10, 5
  UNION ALL SELECT '血常规三分类', 'NEU%', 11, 5
  UNION ALL SELECT '血常规五分类', 'WBC', 1, 5
  UNION ALL SELECT '血常规五分类', 'RBC', 2, 5
  UNION ALL SELECT '血常规五分类', 'HGB', 3, 5
  UNION ALL SELECT '血常规五分类', 'HCT', 4, 5
  UNION ALL SELECT '血常规五分类', 'MCV', 5, 5
  UNION ALL SELECT '血常规五分类', 'MCH', 6, 5
  UNION ALL SELECT '血常规五分类', 'MCHC', 7, 5
  UNION ALL SELECT '血常规五分类', 'PLT', 8, 5
  UNION ALL SELECT '血常规五分类', 'NEU#', 9, 5
  UNION ALL SELECT '血常规五分类', 'NEU%', 10, 5
  UNION ALL SELECT '血常规五分类', 'LYM#', 11, 5
  UNION ALL SELECT '血常规五分类', 'LYM%', 12, 5
  UNION ALL SELECT '血常规五分类', 'MON#', 13, 5
  UNION ALL SELECT '血常规五分类', 'MON%', 14, 5
  UNION ALL SELECT '血常规五分类', 'EOS#', 15, 5
  UNION ALL SELECT '血常规五分类', 'EOS%', 16, 5
  UNION ALL SELECT '血常规五分类', 'BAS#', 17, 5
  UNION ALL SELECT '血常规五分类', 'BAS%', 18, 5
  UNION ALL SELECT '血常规', 'WBC', 1, 5
  UNION ALL SELECT '血常规', 'RBC', 2, 5
  UNION ALL SELECT '血常规', 'HGB', 3, 5
  UNION ALL SELECT '血常规', 'HCT', 4, 5
  UNION ALL SELECT '血常规', 'MCV', 5, 5
  UNION ALL SELECT '血常规', 'MCH', 6, 5
  UNION ALL SELECT '血常规', 'MCHC', 7, 5
  UNION ALL SELECT '血常规', 'PLT', 8, 5
  UNION ALL SELECT '尿常规', 'URO', 1, 6
  UNION ALL SELECT '尿常规', 'UBIL', 2, 6
  UNION ALL SELECT '尿常规', 'KET', 3, 6
  UNION ALL SELECT '尿常规', 'BLD', 4, 6
  UNION ALL SELECT '尿常规', 'PRO', 5, 6
  UNION ALL SELECT '尿常规', 'NIT', 6, 6
  UNION ALL SELECT '尿常规', 'LEU', 7, 6
  UNION ALL SELECT '尿常规', 'UGLU', 8, 6
  UNION ALL SELECT '尿常规', 'USG', 9, 6
  UNION ALL SELECT '尿常规', 'UPH', 10, 6
  UNION ALL SELECT '粪便常规', 'FCOLOR', 1, 42
  UNION ALL SELECT '粪便常规', 'FCONS', 2, 42
  UNION ALL SELECT '粪便常规', 'FWBC', 3, 42
  UNION ALL SELECT '粪便常规', 'FRBC', 4, 42
  UNION ALL SELECT '粪便常规', 'FPARA', 5, 42
  UNION ALL SELECT '粪便常规', 'FFUNG', 6, 42
  UNION ALL SELECT '粪便常规+隐血试验', 'FCOLOR', 1, 42
  UNION ALL SELECT '粪便常规+隐血试验', 'FCONS', 2, 42
  UNION ALL SELECT '粪便常规+隐血试验', 'FWBC', 3, 42
  UNION ALL SELECT '粪便常规+隐血试验', 'FRBC', 4, 42
  UNION ALL SELECT '粪便常规+隐血试验', 'FPARA', 5, 42
  UNION ALL SELECT '粪便常规+隐血试验', 'FFUNG', 6, 42
  UNION ALL SELECT '粪便常规+隐血试验', 'FOB', 7, 42
  UNION ALL SELECT '肝功能', 'ALT', 1, 4
  UNION ALL SELECT '肝功能', 'AST', 2, 4
  UNION ALL SELECT '肝功能', 'GGT', 3, 4
  UNION ALL SELECT '肝功能', 'ALP', 4, 4
  UNION ALL SELECT '肝功能', 'TBIL', 5, 4
  UNION ALL SELECT '肝功能', 'DBIL', 6, 4
  UNION ALL SELECT '肝功能', 'TP', 7, 4
  UNION ALL SELECT '肝功能', 'ALB', 8, 4
  UNION ALL SELECT '肝功能', 'GLOB', 9, 4
  UNION ALL SELECT '肾功能', 'BUN', 1, 4
  UNION ALL SELECT '肾功能', 'CREA', 2, 4
  UNION ALL SELECT '肾功能', 'UA', 3, 4
  UNION ALL SELECT '血脂', 'TC', 1, 4
  UNION ALL SELECT '血脂', 'TG', 2, 4
  UNION ALL SELECT '血脂', 'HDL-C', 3, 4
  UNION ALL SELECT '血脂', 'LDL-C', 4, 4
  UNION ALL SELECT '血脂四项', 'TC', 1, 4
  UNION ALL SELECT '血脂四项', 'TG', 2, 4
  UNION ALL SELECT '血脂四项', 'HDL-C', 3, 4
  UNION ALL SELECT '血脂四项', 'LDL-C', 4, 4
  UNION ALL SELECT '血糖血脂九项', 'GLU', 1, 4
  UNION ALL SELECT '血糖血脂九项', 'TC', 2, 4
  UNION ALL SELECT '血糖血脂九项', 'TG', 3, 4
  UNION ALL SELECT '血糖血脂九项', 'HDL-C', 4, 4
  UNION ALL SELECT '血糖血脂九项', 'LDL-C', 5, 4
  UNION ALL SELECT '血糖血脂九项', 'APOA1', 6, 4
  UNION ALL SELECT '血糖血脂九项', 'APOB', 7, 4
  UNION ALL SELECT '血糖血脂九项', 'LPA', 8, 4
  UNION ALL SELECT '血糖血脂九项', 'NEFA', 9, 4
  UNION ALL SELECT '血糖血脂五项', 'GLU', 1, 4
  UNION ALL SELECT '血糖血脂五项', 'TC', 2, 4
  UNION ALL SELECT '血糖血脂五项', 'TG', 3, 4
  UNION ALL SELECT '血糖血脂五项', 'HDL-C', 4, 4
  UNION ALL SELECT '血糖血脂五项', 'LDL-C', 5, 4
  UNION ALL SELECT '心肌酶三项（生化）', 'CK', 1, 4
  UNION ALL SELECT '心肌酶三项（生化）', 'CK-MB', 2, 4
  UNION ALL SELECT '心肌酶三项（生化）', 'LDH', 3, 4
  UNION ALL SELECT '电解质', 'K', 1, 4
  UNION ALL SELECT '电解质', 'NA', 2, 4
  UNION ALL SELECT '电解质', 'CL', 3, 4
  UNION ALL SELECT '电解质', 'CA', 4, 4
  UNION ALL SELECT '电解质', 'P', 5, 4
  UNION ALL SELECT '电解质', 'MG', 6, 4
  UNION ALL SELECT '凝血筛查四项', 'PT', 1, 38
  UNION ALL SELECT '凝血筛查四项', 'APTT', 2, 38
  UNION ALL SELECT '凝血筛查四项', 'FIB', 3, 38
  UNION ALL SELECT '凝血筛查四项', 'TT', 4, 38
  UNION ALL SELECT '凝血筛查六项', 'PT', 1, 38
  UNION ALL SELECT '凝血筛查六项', 'APTT', 2, 38
  UNION ALL SELECT '凝血筛查六项', 'FIB', 3, 38
  UNION ALL SELECT '凝血筛查六项', 'TT', 4, 38
  UNION ALL SELECT '凝血筛查六项', 'D-DIMER', 5, 38
  UNION ALL SELECT '凝血筛查两项', 'PT', 1, 38
  UNION ALL SELECT '凝血筛查两项', 'APTT', 2, 38
  UNION ALL SELECT '甲功五项', 'TSH', 1, 13
  UNION ALL SELECT '甲功五项', 'FT3', 2, 13
  UNION ALL SELECT '甲功五项', 'FT4', 3, 13
  UNION ALL SELECT '甲功五项', 'T3', 4, 13
  UNION ALL SELECT '甲功五项', 'T4', 5, 13
  UNION ALL SELECT '甲功七项', 'TSH', 1, 13
  UNION ALL SELECT '甲功七项', 'FT3', 2, 13
  UNION ALL SELECT '甲功七项', 'FT4', 3, 13
  UNION ALL SELECT '甲功七项', 'T3', 4, 13
  UNION ALL SELECT '甲功七项', 'T4', 5, 13
  UNION ALL SELECT '甲功七项', 'TG-Ab', 6, 13
  UNION ALL SELECT '甲功七项', 'TPO-Ab', 7, 13
  UNION ALL SELECT '甲状腺功能（三项）', 'TSH', 1, 13
  UNION ALL SELECT '甲状腺功能（三项）', 'FT3', 2, 13
  UNION ALL SELECT '甲状腺功能（三项）', 'FT4', 3, 13
  UNION ALL SELECT '感染八项', 'HBsAg', 1, 13
  UNION ALL SELECT '感染八项', 'Anti-HBs', 2, 13
  UNION ALL SELECT '感染八项', 'HBeAg', 3, 13
  UNION ALL SELECT '感染八项', 'Anti-HBe', 4, 13
  UNION ALL SELECT '感染八项', 'Anti-HBc', 5, 13
  UNION ALL SELECT '感染八项', 'Anti-HCV', 6, 13
  UNION ALL SELECT '感染八项', 'HIV-Ab', 7, 13
  UNION ALL SELECT '感染八项', 'TP-Ab', 8, 13
  UNION ALL SELECT '血型', 'ABO', 1, 40
  UNION ALL SELECT '血型', 'RH', 2, 40
  UNION ALL SELECT '高敏C反应蛋白', 'hs-CRP', 1, 25
) s
JOIN bgxt_xmzh_zb z ON z.zhid = (SELECT MIN(z2.zhid) FROM bgxt_xmzh_zb z2 WHERE z2.zhmc = s.zhmc)
JOIN sys_jyxm_full x ON x.xmid = (SELECT MIN(x2.xmid) FROM sys_jyxm_full x2 WHERE x2.xmdm = s.xmdm)
LEFT JOIN bgxt_xmzh_mx m ON m.zhid = z.zhid AND m.xmdm = s.xmdm
WHERE m.id IS NULL;

-- ---------------------------------------------------------------------------
-- Instrument to panel mappings
-- ---------------------------------------------------------------------------
INSERT INTO bgxt_yqxmzh (sb_djid, zhid, zhsx)
SELECT d.sb_djid, z.zhid, s.zhsx
FROM (
  SELECT 'INS002' sbdm, '血常规三分类' zhmc, 1 zhsx
  UNION ALL SELECT 'INS002', '血常规五分类', 1
  UNION ALL SELECT 'INS002', '血常规', 3
  UNION ALL SELECT 'INS003', '尿常规', 1
  UNION ALL SELECT 'FA280', '粪便常规', 1
  UNION ALL SELECT 'FA280', '粪便常规+隐血试验', 2
  UNION ALL SELECT 'INS001', '肝功能', 1
  UNION ALL SELECT 'INS001', '肾功能', 1
  UNION ALL SELECT 'INS001', '血脂', 1
  UNION ALL SELECT 'INS001', '血脂四项', 2
  UNION ALL SELECT 'INS001', '血糖血脂九项', 1
  UNION ALL SELECT 'INS001', '血糖血脂五项', 2
  UNION ALL SELECT 'INS001', '心肌酶三项（生化）', 1
  UNION ALL SELECT 'INS001', '电解质', 1
  UNION ALL SELECT 'SF-8200', '凝血筛查四项', 1
  UNION ALL SELECT 'SF-8200', '凝血筛查六项', 2
  UNION ALL SELECT 'SF-8200', '凝血筛查两项', 3
  UNION ALL SELECT 'BECKMAN', '甲功五项', 1
  UNION ALL SELECT 'BECKMAN', '甲功七项', 2
  UNION ALL SELECT 'BECKMAN', '甲状腺功能（三项）', 3
  UNION ALL SELECT 'BECKMAN', '感染八项', 1
  UNION ALL SELECT 'BECKMAN', '血型', 4
  UNION ALL SELECT 'PA120', '高敏C反应蛋白', 1
) s
JOIN sys_sbdjb d ON d.sbdm = s.sbdm
JOIN bgxt_xmzh_zb z ON z.zhid = (SELECT MIN(z2.zhid) FROM bgxt_xmzh_zb z2 WHERE z2.zhmc = s.zhmc)
LEFT JOIN bgxt_yqxmzh y ON y.sb_djid = d.sb_djid AND y.zhid = z.zhid
WHERE y.sb_djid IS NULL;

-- ---------------------------------------------------------------------------
-- Common adult reference ranges
-- ---------------------------------------------------------------------------
INSERT INTO sys_xmckz (xmid, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT x.xmid, s.ckz, s.high_value, s.low_value, NULL, NULL, 0
FROM (
  SELECT 'WBC' xmdm, '3.5-9.5' ckz, '9.5' high_value, '3.5' low_value
  UNION ALL SELECT 'RBC', '3.8-5.8', '5.8', '3.8'
  UNION ALL SELECT 'HGB', '115-175', '175', '115'
  UNION ALL SELECT 'HCT', '40-50', '50', '40'
  UNION ALL SELECT 'MCV', '82-100', '100', '82'
  UNION ALL SELECT 'MCH', '27-34', '34', '27'
  UNION ALL SELECT 'MCHC', '316-354', '354', '316'
  UNION ALL SELECT 'PLT', '125-350', '350', '125'
  UNION ALL SELECT 'GLU', '3.9-6.1', '6.1', '3.9'
  UNION ALL SELECT 'BUN', '2.9-8.2', '8.2', '2.9'
  UNION ALL SELECT 'CREA', '41-111', '111', '41'
  UNION ALL SELECT 'UA', '155-428', '428', '155'
  UNION ALL SELECT 'TP', '65-85', '85', '65'
  UNION ALL SELECT 'ALB', '40-55', '55', '40'
  UNION ALL SELECT 'GLOB', '20-35', '35', '20'
  UNION ALL SELECT 'ALT', '0-40', '40', '0'
  UNION ALL SELECT 'AST', '0-40', '40', '0'
  UNION ALL SELECT 'GGT', '10-60', '60', '10'
  UNION ALL SELECT 'ALP', '45-125', '125', '45'
  UNION ALL SELECT 'TBIL', '3.4-20.5', '20.5', '3.4'
  UNION ALL SELECT 'DBIL', '0-6.8', '6.8', '0'
  UNION ALL SELECT 'TC', '2.9-5.2', '5.2', '2.9'
  UNION ALL SELECT 'TG', '0.45-1.70', '1.70', '0.45'
  UNION ALL SELECT 'HDL-C', '1.00-1.90', '1.90', '1.00'
  UNION ALL SELECT 'LDL-C', '0-3.40', '3.40', '0'
  UNION ALL SELECT 'NEFA', '0.10-0.90', '0.90', '0.10'
  UNION ALL SELECT 'CK', '40-200', '200', '40'
  UNION ALL SELECT 'CK-MB', '0-25', '25', '0'
  UNION ALL SELECT 'LDH', '120-250', '250', '120'
  UNION ALL SELECT 'K', '3.5-5.3', '5.3', '3.5'
  UNION ALL SELECT 'NA', '137-147', '147', '137'
  UNION ALL SELECT 'CL', '99-110', '110', '99'
  UNION ALL SELECT 'CA', '2.11-2.52', '2.52', '2.11'
  UNION ALL SELECT 'P', '0.85-1.51', '1.51', '0.85'
  UNION ALL SELECT 'MG', '0.75-1.02', '1.02', '0.75'
  UNION ALL SELECT 'CRP', '0-10', '10', '0'
  UNION ALL SELECT 'hs-CRP', '0-3', '3', '0'
  UNION ALL SELECT 'PCT', '0-0.5', '0.5', '0'
  UNION ALL SELECT 'PT', '11.0-14.5', '14.5', '11.0'
  UNION ALL SELECT 'APTT', '28-42', '42', '28'
  UNION ALL SELECT 'FIB', '2.00-4.00', '4.00', '2.00'
  UNION ALL SELECT 'TT', '14-21', '21', '14'
  UNION ALL SELECT 'D-DIMER', '0-0.5', '0.5', '0'
  UNION ALL SELECT 'TSH', '0.27-4.20', '4.20', '0.27'
  UNION ALL SELECT 'FT3', '3.10-6.80', '6.80', '3.10'
  UNION ALL SELECT 'FT4', '12.0-22.0', '22.0', '12.0'
  UNION ALL SELECT 'T3', '1.30-3.10', '3.10', '1.30'
  UNION ALL SELECT 'T4', '66-181', '181', '66'
  UNION ALL SELECT 'TG-Ab', '0-115', '115', '0'
  UNION ALL SELECT 'TPO-Ab', '0-34', '34', '0'
  UNION ALL SELECT 'AFP', '0-7', '7', '0'
  UNION ALL SELECT 'CEA', '0-5', '5', '0'
  UNION ALL SELECT 'CA125', '0-35', '35', '0'
  UNION ALL SELECT 'CA199', '0-37', '37', '0'
  UNION ALL SELECT 'PSA', '0-4', '4', '0'
  UNION ALL SELECT 'USG', '1.003-1.030', '1.030', '1.003'
  UNION ALL SELECT 'UPH', '4.5-8.0', '8.0', '4.5'
) s
JOIN sys_jyxm_full x ON x.xmid = (SELECT MIN(x2.xmid) FROM sys_jyxm_full x2 WHERE x2.xmdm = s.xmdm)
LEFT JOIN sys_xmckz c ON c.xmid = x.xmid AND COALESCE(c.sb_djid, 0) = 0
WHERE c.id IS NULL;

-- Differential counts, apolipoproteins, pancreatic enzymes and tumor markers
-- used by the built-in panels. Values are common adult ranges and should be
-- reviewed against the laboratory's own SOP before production use.
INSERT INTO sys_xmckz (xmid, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT x.xmid, s.ckz, s.high_value, s.low_value, NULL, NULL, 0
FROM (
  SELECT 'NEU#' xmdm, '1.8-6.3' ckz, '6.3' high_value, '1.8' low_value
  UNION ALL SELECT 'NEU%', '40-75', '75', '40'
  UNION ALL SELECT 'LYM#', '1.1-3.2', '3.2', '1.1'
  UNION ALL SELECT 'LYM%', '20-50', '50', '20'
  UNION ALL SELECT 'MON#', '0.1-0.6', '0.6', '0.1'
  UNION ALL SELECT 'MON%', '3-10', '10', '3'
  UNION ALL SELECT 'EOS#', '0.02-0.52', '0.52', '0.02'
  UNION ALL SELECT 'EOS%', '0.4-8', '8', '0.4'
  UNION ALL SELECT 'BAS#', '0-0.06', '0.06', '0'
  UNION ALL SELECT 'BAS%', '0-1', '1', '0'
  UNION ALL SELECT 'APOA1', '1.0-1.6', '1.6', '1.0'
  UNION ALL SELECT 'APOB', '0.6-1.1', '1.1', '0.6'
  UNION ALL SELECT 'LPA', '0-300', '300', '0'
  UNION ALL SELECT 'AMY', '28-100', '100', '28'
  UNION ALL SELECT 'LPS', '13-60', '60', '13'
  UNION ALL SELECT 'CRP', '0-10', '10', '0'
  UNION ALL SELECT 'PCT', '0-0.5', '0.5', '0'
  UNION ALL SELECT 'AFP', '0-7', '7', '0'
  UNION ALL SELECT 'CEA', '0-5', '5', '0'
  UNION ALL SELECT 'CA125', '0-35', '35', '0'
  UNION ALL SELECT 'CA199', '0-37', '37', '0'
  UNION ALL SELECT 'PSA', '0-4', '4', '0'
) s
JOIN sys_jyxm_full x ON x.xmid = (SELECT MIN(x2.xmid) FROM sys_jyxm_full x2 WHERE x2.xmdm = s.xmdm)
LEFT JOIN sys_xmckz c ON c.xmid = x.xmid AND COALESCE(c.sb_djid, 0) = 0
WHERE c.id IS NULL;

-- ---------------------------------------------------------------------------
-- Keep the combo item's instrument aligned with the primary combo instrument.
-- ---------------------------------------------------------------------------
UPDATE bgxt_xmzh_mx m
SET m.sb_djid = (
  SELECT y.sb_djid
  FROM bgxt_yqxmzh y
  WHERE y.zhid = m.zhid
  ORDER BY y.zhsx, y.sb_djid
  LIMIT 1
)
WHERE EXISTS (SELECT 1 FROM bgxt_yqxmzh y WHERE y.zhid = m.zhid);

-- ---------------------------------------------------------------------------
-- Item-to-instrument relations used by instrument setup and result entry.
-- ---------------------------------------------------------------------------
INSERT IGNORE INTO sys_cjdzb (sb_djid, xmid, xmdm, xs, dyxh)
SELECT m.sb_djid, m.xmid, MIN(m.xmdm), 1.00, 0
FROM bgxt_xmzh_mx m
WHERE m.sb_djid IS NOT NULL
  AND m.xmid IS NOT NULL
GROUP BY m.sb_djid, m.xmid;

-- Standalone common items that are not part of a built-in panel.
INSERT IGNORE INTO sys_cjdzb (sb_djid, xmid, xmdm, xs, dyxh)
SELECT d.sb_djid, x.xmid, x.xmdm, 1.00, 0
FROM (
  SELECT 'AMY' xmdm, 'INS001' sbdm
  UNION ALL SELECT 'LPS', 'INS001'
  UNION ALL SELECT 'CRP', 'PA120'
  UNION ALL SELECT 'PCT', 'BECKMAN'
  UNION ALL SELECT 'AFP', 'BECKMAN'
  UNION ALL SELECT 'CEA', 'BECKMAN'
  UNION ALL SELECT 'CA125', 'BECKMAN'
  UNION ALL SELECT 'CA199', 'BECKMAN'
  UNION ALL SELECT 'PSA', 'BECKMAN'
) s
JOIN sys_jyxm x ON x.xmdm = s.xmdm
JOIN sys_sbdjb d ON d.sbdm = s.sbdm;

INSERT IGNORE INTO bgxt_xmssyq (xmid, sb_djid, zhid, gxrq)
SELECT m.xmid, m.sb_djid, MIN(m.zhid), NOW()
FROM bgxt_xmzh_mx m
WHERE m.sb_djid IS NOT NULL
  AND m.xmid IS NOT NULL
GROUP BY m.xmid, m.sb_djid;

-- ---------------------------------------------------------------------------
-- Common specimen types and tube colors.
-- ---------------------------------------------------------------------------
INSERT INTO bgxt_sgyssz (sgys, pym)
SELECT s.sgys, s.pym
FROM (
  SELECT '紫色' sgys, 'ZS' pym
  UNION ALL SELECT '红色', 'HS'
  UNION ALL SELECT '蓝色', 'LAN'
  UNION ALL SELECT '尿管', 'NG'
  UNION ALL SELECT '大便杯', 'DBB'
  UNION ALL SELECT '无菌杯', 'WJB'
) s
LEFT JOIN bgxt_sgyssz c ON c.pym = s.pym
WHERE c.pym IS NULL;

INSERT INTO sys_bbzl_dict (bm, bmsm, pym, xssx, rqlx, cjyq)
SELECT s.bm, s.bmsm, s.pym, s.xssx, s.rqlx, s.cjyq
FROM (
  SELECT 1 bm, '血清' bmsm, 'xq' pym, 1 xssx, '血液' rqlx, '' cjyq
  UNION ALL SELECT 2, '血浆', 'xj', 2, '血液', ''
  UNION ALL SELECT 17, '尿液', 'ny', 17, '尿液', '新鲜中段尿'
  UNION ALL SELECT 18, '全血', 'qx', 18, '血液', 'EDTA抗凝'
  UNION ALL SELECT 26, '粪便', 'fb', 26, '粪便', '新鲜标本'
  UNION ALL SELECT 37, '咽拭子', 'ysz', 37, '其他', ''
  UNION ALL SELECT 38, '分泌物', 'fmw', 38, '其他', ''
  UNION ALL SELECT 102, '其它', 'qt', 102, '其他', ''
) s
LEFT JOIN sys_bbzl_dict d ON d.bm = s.bm
WHERE d.bm IS NULL;

-- ---------------------------------------------------------------------------
-- Division-of-labor groups. sgys is the tube color or collection container.
-- ---------------------------------------------------------------------------
INSERT INTO gzsz_zb (dlid, dlmc, isuse)
SELECT s.dlid, s.dlmc, 1
FROM (
  SELECT 1 dlid, '血液常规' dlmc
  UNION ALL SELECT 2, '生化检验'
  UNION ALL SELECT 3, '免疫检验'
  UNION ALL SELECT 4, '凝血检验'
  UNION ALL SELECT 5, '体液检验'
  UNION ALL SELECT 6, '外送检验'
) s
LEFT JOIN gzsz_zb z ON z.dlid = s.dlid
WHERE z.dlid IS NULL;

INSERT INTO gzsz_mx (xlbh, dlid, xlmc, isuse, yxxh, tmhgs, tmfs, cjyq, zysx, sgys, clfdm, clfmc)
SELECT s.xlbh, s.dlid, s.xlmc, 1, s.yxxh, '12', '连续', s.cjyq, s.zysx, s.sgys, s.clfdm, s.clfmc
FROM (
  SELECT 1 xlbh, 1 dlid, '血常规' xlmc, 1 yxxh, '常规采血' cjyq, 'EDTA抗凝管，采血后立即混匀' zysx, '紫色' sgys, '002' clfdm, 'EDTA抗凝管' clfmc
  UNION ALL SELECT 2, 1, '血型', 2, '常规采血', 'EDTA抗凝管，采血后立即混匀', '紫色', '002', 'EDTA抗凝管'
  UNION ALL SELECT 3, 2, '生化', 1, '空腹采血', '避免剧烈运动，优先使用血清管', '红色', '001', '真空采血管'
  UNION ALL SELECT 4, 3, '免疫', 1, '空腹采血', '避免剧烈运动，优先使用血清管', '红色', '001', '真空采血管'
  UNION ALL SELECT 5, 4, '凝血', 1, '空腹采血', '采集后立即混匀，避免凝血', '蓝色', '003', '枸橼酸钠抗凝管'
  UNION ALL SELECT 6, 5, '尿液', 1, '新鲜中段尿', '避免污染，尽快送检', '尿管', '004', '尿液采集管'
  UNION ALL SELECT 7, 5, '粪便', 1, '新鲜标本', '取异常部分，避免混入尿液', '大便杯', '005', '粪便采集杯'
  UNION ALL SELECT 8, 6, '外送', 1, '按外送项目要求采集', '按要求保存和转运', '红色', '001', '真空采血管'
) s
LEFT JOIN gzsz_mx m ON m.xlbh = s.xlbh
WHERE m.xlbh IS NULL;

INSERT INTO gzsz_zhxm (xlbh, zhid, zhxmmc, yxxh)
SELECT s.xlbh, z.zhid, z.zhmc, s.yxxh
FROM (
  SELECT 1 xlbh, '血常规三分类' zhmc, 1 yxxh
  UNION ALL SELECT 1, '血常规五分类', 2
  UNION ALL SELECT 1, '血常规', 3
  UNION ALL SELECT 2, '血型', 1
  UNION ALL SELECT 3, '肝功能', 1
  UNION ALL SELECT 3, '肾功能', 2
  UNION ALL SELECT 3, '血脂', 3
  UNION ALL SELECT 3, '血脂四项', 4
  UNION ALL SELECT 3, '血糖血脂九项', 5
  UNION ALL SELECT 3, '血糖血脂五项', 6
  UNION ALL SELECT 3, '心肌酶三项（生化）', 7
  UNION ALL SELECT 3, '电解质', 8
  UNION ALL SELECT 4, '甲状腺功能（三项）', 1
  UNION ALL SELECT 4, '甲功五项', 2
  UNION ALL SELECT 4, '甲功七项', 3
  UNION ALL SELECT 4, '感染八项', 4
  UNION ALL SELECT 4, '高敏C反应蛋白', 5
  UNION ALL SELECT 5, '凝血筛查两项', 1
  UNION ALL SELECT 5, '凝血筛查四项', 2
  UNION ALL SELECT 5, '凝血筛查六项', 3
  UNION ALL SELECT 6, '尿常规', 1
  UNION ALL SELECT 7, '粪便常规', 1
  UNION ALL SELECT 7, '粪便常规+隐血试验', 2
) s
JOIN bgxt_xmzh_zb z ON z.zhmc = s.zhmc
LEFT JOIN gzsz_zhxm g ON g.xlbh = s.xlbh AND g.zhid = z.zhid
WHERE g.id IS NULL;

UPDATE bgxt_xmzh_zb z
JOIN gzsz_zhxm g ON g.zhid = z.zhid
JOIN gzsz_mx m ON m.xlbh = g.xlbh
SET z.yssm = m.sgys,
    z.zh_cjyq = m.cjyq,
    z.zh_zy = m.zysx;

-- ---------------------------------------------------------------------------
-- Compatibility rows for legacy sys_jyxm/sys_bbzl lookups.
-- ---------------------------------------------------------------------------
INSERT INTO sys_bbzl (bmid, bmsm, bm, pym, xmdm, xmzwmc, xmdw, bjzdx, bjzgx, ckzdx, ckzgx, ckz, zxbz, sybz)
SELECT x.xmid, x.xmzwmc, x.xmdm, x.pym, x.xmdm, x.xmzwmc, x.xmdw,
       c.ckzdx, c.ckzgx, c.ckzdx, c.ckzgx, c.ckz, 1, 1
FROM sys_jyxm_full x
LEFT JOIN sys_xmckz c ON c.id = (
  SELECT MIN(c2.id)
  FROM sys_xmckz c2
  WHERE c2.xmid = x.xmid
    AND COALESCE(c2.sb_djid, 0) = 0
)
LEFT JOIN sys_bbzl b ON b.bmid = x.xmid
WHERE b.bmid IS NULL;
