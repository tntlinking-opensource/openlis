DROP TEMPORARY TABLE IF EXISTS tmp_eh8500_names;
CREATE TEMPORARY TABLE tmp_eh8500_names (
    item_code VARCHAR(20) NOT NULL,
    item_name VARCHAR(100) NOT NULL
);

INSERT INTO tmp_eh8500_names (item_code, item_name) VALUES
('WBC', '白细胞'),
('NEU%', '中性粒细胞百分比'),
('LYM%', '淋巴细胞百分比'),
('MON%', '单核细胞百分比'),
('EOS%', '嗜酸性粒细胞百分比'),
('BAS%', '嗜碱性粒细胞百分比'),
('NEU#', '中性粒细胞数'),
('LYM#', '淋巴细胞数'),
('MON#', '单核细胞数'),
('EOS#', '嗜酸性粒细胞数'),
('BAS#', '嗜碱性粒细胞数'),
('ALY#', '异常淋巴细胞数'),
('ALY%', '异常淋巴细胞百分比'),
('LIC#', '大未成熟细胞数'),
('LIC%', '大未成熟细胞百分比'),
('RBC', '红细胞'),
('HGB', '血红蛋白'),
('HCT', '红细胞压积'),
('MCV', '平均红细胞体积'),
('MCH', '平均红细胞血红蛋白量'),
('MCHC', '平均红细胞血红蛋白浓度'),
('RDW-CV', '红细胞分布宽度-CV'),
('RDW-SD', '红细胞分布宽度-SD'),
('PLT', '血小板'),
('MPV', '平均血小板体积'),
('PDW', '血小板分布宽度'),
('PCT', '血小板压积'),
('P-LCR', '大血小板比率'),
('P-LCC', '大血小板计数');

UPDATE sys_jyxm_full jf
JOIN tmp_eh8500_names t ON UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
                           UPPER(t.item_code) COLLATE utf8mb4_general_ci
SET jf.xmzwmc = t.item_name;

DROP TEMPORARY TABLE IF EXISTS tmp_eh8500_names;
