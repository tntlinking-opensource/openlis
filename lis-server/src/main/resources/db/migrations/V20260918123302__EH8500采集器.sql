-- EH-8500 CBC+DIFF collector profile and channel mapping.
-- Safe to run once on the seeded local database. Review instrument id 7
-- before running in an existing production database.

INSERT INTO sys_sbdjb (sb_djid, sbdm, sbmc, sbbm, yqdzbm, ksdm, gzzdm, pym, zxbz, tybz)
VALUES (7, 'EH8500', 'EH-8500 Blood Cell Analyzer', 'EH8500', 'EH8500', '01', '01', 'EH8500', 1, 0)
ON DUPLICATE KEY UPDATE
    sbdm = VALUES(sbdm),
    sbmc = VALUES(sbmc),
    sbbm = VALUES(sbbm),
    yqdzbm = VALUES(yqdzbm),
    pym = VALUES(pym),
    zxbz = 1,
    tybz = 0;

DROP TEMPORARY TABLE IF EXISTS tmp_eh8500_items;
CREATE TEMPORARY TABLE tmp_eh8500_items (
    seq INT NOT NULL,
    loinc VARCHAR(30) NOT NULL,
    item_code VARCHAR(20) NOT NULL,
    item_name VARCHAR(100) NOT NULL,
    unit VARCHAR(20) NOT NULL
);

INSERT INTO tmp_eh8500_items (seq, loinc, item_code, item_name, unit) VALUES
(1, '6690-2', 'WBC', 'White Blood Cell Count', '10*9/L'),
(2, '770-8', 'NEU%', 'Neutrophil Percent', '%'),
(3, '736-9', 'LYM%', 'Lymphocyte Percent', '%'),
(4, '5905-5', 'MON%', 'Monocyte Percent', '%'),
(5, '713-8', 'EOS%', 'Eosinophil Percent', '%'),
(6, '706-2', 'BAS%', 'Basophil Percent', '%'),
(7, '751-8', 'NEU#', 'Neutrophil Count', '10*9/L'),
(8, '731-0', 'LYM#', 'Lymphocyte Count', '10*9/L'),
(9, '742-7', 'MON#', 'Monocyte Count', '10*9/L'),
(10, '711-2', 'EOS#', 'Eosinophil Count', '10*9/L'),
(11, '704-7', 'BAS#', 'Basophil Count', '10*9/L'),
(12, '26477-0', 'ALY#', 'Atypical Lymphocyte Count', '10*9/L'),
(13, '13046-8', 'ALY%', 'Atypical Lymphocyte Percent', '%'),
(14, '11001', 'LIC#', 'Large Immature Cell Count', '10*9/L'),
(15, '11002', 'LIC%', 'Large Immature Cell Percent', '%'),
(16, '789-8', 'RBC', 'Red Blood Cell Count', '10*12/L'),
(17, '718-7', 'HGB', 'Hemoglobin', 'g/L'),
(18, '4544-3', 'HCT', 'Hematocrit', '%'),
(19, '787-2', 'MCV', 'Mean Corpuscular Volume', 'fL'),
(20, '785-6', 'MCH', 'Mean Corpuscular Hemoglobin', 'pg'),
(21, '786-4', 'MCHC', 'Mean Corpuscular Hemoglobin Concentration', 'g/L'),
(22, '788-0', 'RDW-CV', 'Red Cell Distribution Width-CV', '%'),
(23, '21000-5', 'RDW-SD', 'Red Cell Distribution Width-SD', 'fL'),
(24, '777-3', 'PLT', 'Platelet Count', '10*9/L'),
(25, '32623-1', 'MPV', 'Mean Platelet Volume', 'fL'),
(26, '32207-3', 'PDW', 'Platelet Distribution Width', 'fL'),
(27, '11003', 'PCT', 'Plateletcrit', '%'),
(28, '48386-7', 'P-LCR', 'Large Platelet Ratio', '%'),
(29, '34167-7', 'P-LCC', 'Large Platelet Count', '10*9/L');

INSERT INTO sys_jyxm_full (xmdm, xmzwmc, xmjd, xmdw, tybz)
SELECT t.item_code, t.item_name, 3, t.unit, 0
FROM tmp_eh8500_items t
WHERE NOT EXISTS (
    SELECT 1 FROM sys_jyxm_full jf
    WHERE UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
          UPPER(t.item_code) COLLATE utf8mb4_general_ci
);

INSERT INTO sys_cjdzb (
    sb_djid, xmid, xmdm, jstdz, xdtd, xs, dyxh, yqxmdw, xmjc
)
SELECT
    7,
    jf.xmid,
    t.item_code,
    t.loinc,
    t.loinc,
    1.00,
    t.seq,
    t.unit,
    t.item_name
FROM tmp_eh8500_items t
JOIN sys_jyxm_full jf
  ON UPPER(jf.xmdm) COLLATE utf8mb4_general_ci =
     UPPER(t.item_code) COLLATE utf8mb4_general_ci
ON DUPLICATE KEY UPDATE
    xmdm = VALUES(xmdm),
    jstdz = VALUES(jstdz),
    xdtd = VALUES(xdtd),
    yqxmdw = VALUES(yqxmdw),
    xmjc = VALUES(xmjc);

DROP TEMPORARY TABLE IF EXISTS tmp_eh8500_items;
