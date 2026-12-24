-- Standard medical reference ranges.
-- Existing instrument-scoped rows in sys_xmckz are preserved.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

CREATE TEMPORARY TABLE tmp_lab_ref_standard (
    xmdm VARCHAR(100) NOT NULL,
    scope_sb_djid INT NOT NULL DEFAULT 0,
    ref_text VARCHAR(255) NULL,
    ref_low DECIMAL(12,3) NULL,
    ref_high DECIMAL(12,3) NULL,
    KEY idx_tmp_ref_xmdm (xmdm),
    KEY idx_tmp_ref_scope (scope_sb_djid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO tmp_lab_ref_standard (xmdm, scope_sb_djid, ref_text, ref_low, ref_high) VALUES
-- EH-8500 CBC / differential
('WBC', 7, '3.5-9.5', 3.500, 9.500),
('NEU%', 7, '40-75', 40.000, 75.000),
('LYM%', 7, '20-50', 20.000, 50.000),
('MON%', 7, '3-10', 3.000, 10.000),
('EOS%', 7, '0.4-8', 0.400, 8.000),
('BAS%', 7, '0-1', 0.000, 1.000),
('NEU#', 7, '1.8-6.3', 1.800, 6.300),
('LYM#', 7, '1.1-3.2', 1.100, 3.200),
('MON#', 7, '0.1-0.6', 0.100, 0.600),
('EOS#', 7, '0.02-0.52', 0.020, 0.520),
('BAS#', 7, '0-0.06', 0.000, 0.060),
('ALY#', 7, '0-0.2', 0.000, 0.200),
('ALY%', 7, '0-2', 0.000, 2.000),
('LIC#', 7, '0-0.2', 0.000, 0.200),
('LIC%', 7, '0-2', 0.000, 2.000),
('RBC', 7, '3.8-5.8', 3.800, 5.800),
('HGB', 7, '115-175', 115.000, 175.000),
('HCT', 7, '35-50', 35.000, 50.000),
('MCV', 7, '82-100', 82.000, 100.000),
('MCH', 7, '27-34', 27.000, 34.000),
('MCHC', 7, '316-354', 316.000, 354.000),
('RDW-CV', 7, '11.5-14.5', 11.500, 14.500),
('RDW-SD', 7, '35-56', 35.000, 56.000),
('PLT', 7, '125-350', 125.000, 350.000),
('MPV', 7, '7.5-12', 7.500, 12.000),
('PDW', 7, '9-17', 9.000, 17.000),
('PCT', 7, '0.11-0.28', 0.110, 0.280),
('P-LCR', 7, '19-47', 19.000, 47.000),
('P-LCC', 7, '30-90', 30.000, 90.000),
-- I2900 immunoassay
('Y99900027', 8, '30-100', 30.000, 100.000),
('Y99900028', 8, '15-65', 15.000, 65.000),
-- URIT-180 urine analyzer
('URIT_PH', 2584, '4.6-8.0', 4.600, 8.000),
('URIT_NIT', 2584, '阴性', NULL, NULL),
('URIT_GLU', 2584, '阴性', NULL, NULL),
('URIT_VC', 2584, '阴性', NULL, NULL),
('URIT_SG', 2584, '1.003-1.030', 1.003, 1.030),
('URIT_BLD', 2584, '阴性', NULL, NULL),
('URIT_PRO', 2584, '阴性', NULL, NULL),
('URIT_BIL', 2584, '阴性', NULL, NULL),
('URIT_URO', 2584, '阴性', NULL, NULL),
('URIT_KET', 2584, '阴性', NULL, NULL),
('URIT_WBC', 2584, '阴性', NULL, NULL),
-- AFT-ISE electrolyte analyzer
('Y00000331', 2586, '3.5-5.3', 3.500, 5.300),
('Y00000332', 2586, '137-147', 137.000, 147.000),
('Y00000333', 2586, '98-107', 98.000, 107.000),
('Y00000334', 2586, '2.11-2.52', 2.110, 2.520),
('PH', 2586, '7.35-7.45', 7.350, 7.450),
-- URIT-610A coagulation analyzer
('Y2501450001', 2587, '11.0-14.5', 11.000, 14.500),
('INR', 2587, '0.8-1.2', 0.800, 1.200),
('PTP', 2587, '70-130', 70.000, 130.000),
('R', 2587, '0.8-1.2', 0.800, 1.200),
('Y00000337', 2587, '28-42', 28.000, 42.000),
('Y250203035', 2587, '14-21', 14.000, 21.000),
('Y00000338', 2587, '2.0-4.0', 2.000, 4.000),
-- Common chemistry and immunology tests without instrument-specific ranges
('Y99900029', 0, '0-7', 0.000, 7.000),
('Y99900030', 0, '0-0.8', 0.000, 0.800),
('Y99900031', 0, '0-4.0', 0.000, 4.000),
('Y250203036', 0, '0-0.5', 0.000, 0.500),
('Y1260001', 0, '0-20', 0.000, 20.000),
('Y1260002', 0, '0-0.93', 0.000, 0.930),
('Y99900018', 0, '0-1.4', 0.000, 1.400),
('Y250404001_01', 0, '0-5', 0.000, 5.000),
('Y51250404002', 0, '0-7', 0.000, 7.000),
('Y250403087', 0, '<20', NULL, 20.000),
('Y310507007', 0, '0-0.034', 0.000, 0.034),
('Y92503060031', 0, '0-5', 0.000, 5.000),
('Y26250302003', 0, '4.0-6.0', 4.000, 6.000),
('Y3250101008', 0, '0-20', 0.000, 20.000),
('Y250305010', 0, '11-32', 11.000, 32.000),
('Y250305011', 0, '45-125', 45.000, 125.000),
('Y250305012', 0, '0-130', 0.000, 130.000),
('Y250305018', 0, '10-60', 10.000, 60.000),
('Y250305021', 0, '80-120', 80.000, 120.000),
('Y250305027', 0, '10-60', 10.000, 60.000),
('Y250305028', 0, '45-125', 45.000, 125.000),
('Y250306007', 0, '72-182', 72.000, 182.000),
('Y250303016', 0, '30-150', 30.000, 150.000),
('Y25036590001', 0, '2.0-4.0', 2.000, 4.000),
('Y250308004', 0, '28-100', 28.000, 100.000),
('Y13250305031', 0, '0-6.8', 0.000, 6.800),
('Y250305014', 0, '3.4-20.5', 3.400, 20.500),
('Y99900022', 0, '0-200', 0.000, 200.000),
('Y51250310001', 0, '0.27-4.20', 0.270, 4.200),
('Y51250310013_02', 0, '12-22', 12.000, 22.000),
('Y51250310014', 0, '3.10-6.80', 3.100, 6.800),
('Y12545001', 0, '66-181', 66.000, 181.000),
('Y99900024', 0, '1.30-3.10', 1.300, 3.100),
('Y99900025', 0, '0-115', 0.000, 115.000),
('Y99900026', 0, '0-34', 0.000, 34.000),
('Y250306010', 0, '0-106', 0.000, 106.000),
-- Qualitative and culture tests use the laboratory's conventional expected result.
('Y99900002', 0, '阴性', NULL, NULL),
('Y99900003', 0, '阴性', NULL, NULL),
('Y99900004', 0, '阴性', NULL, NULL),
('Y99900007', 0, '阴性', NULL, NULL),
('Y99900008', 0, '阴性', NULL, NULL),
('Y99900009', 0, '阴性', NULL, NULL),
('Y99900010', 0, '阴性', NULL, NULL),
('Y99900011', 0, '阴性', NULL, NULL),
('Y99900012', 0, '无生长', NULL, NULL),
('Y99900013', 0, '无生长', NULL, NULL),
('Y99900014', 0, '阴性', NULL, NULL),
('Y99900015', 0, '无生长', NULL, NULL),
('Y99900016', 0, '阴性', NULL, NULL),
('Y99900017', 0, '无生长', NULL, NULL),
('Y99900019', 0, '无生长', NULL, NULL),
('Y99900020', 0, '相合', NULL, NULL),
('Y99900021', 0, '未见肿瘤细胞', NULL, NULL),
('Y99900032', 0, '阴性', NULL, NULL),
('Y99900033', 0, '阴性', NULL, NULL),
('Y30250403076', 0, '阴性', NULL, NULL),
('Y12370002', 0, '阴性', NULL, NULL),
('Y12370003', 0, '阴性', NULL, NULL),
('Y12370004', 0, '阴性', NULL, NULL),
('Y12370005', 0, '阴性', NULL, NULL),
('Y12370006', 0, '阴性', NULL, NULL),
('Y12370007', 0, '阴性', NULL, NULL),
('Y17250403015', 0, '阴性', NULL, NULL),
('Y17250403016', 0, '阴性', NULL, NULL),
('Y21250403011', 0, '阴性', NULL, NULL),
('Y21250403012', 0, '阴性', NULL, NULL),
('Y00000339', 0, '阴性', NULL, NULL),
('Y00000340', 0, '阴性', NULL, NULL),
('Y00000341', 0, '阴性', NULL, NULL),
('Y250403102', 0, '阴性', NULL, NULL),
('Y6250103002', 0, '阴性', NULL, NULL),
('Y250501026', 0, '未检出真菌', NULL, NULL),
('Y250501027', 0, '无真菌生长', NULL, NULL),
('Y310507006', 0, '相合', NULL, NULL),
('Z106030411', 0, '阴性', NULL, NULL),
-- Unit-only rows for instrument-mapped HIS items. Existing instrument units are not changed.
('Y250305008', 0, NULL, NULL, NULL),
('Y250305009', 0, NULL, NULL, NULL),
('Y250305013', 0, NULL, NULL, NULL),
('Y250305015', 0, NULL, NULL, NULL),
('Y250305016', 0, NULL, NULL, NULL),
('Y250305017', 0, NULL, NULL, NULL),
('Y17250403017', 0, NULL, NULL, NULL),
('Y17250403018', 0, NULL, NULL, NULL),
('Y7250307001', 0, NULL, NULL, NULL),
('Y250305020', 0, NULL, NULL, NULL),
('Y2503070002', 0, NULL, NULL, NULL),
('Y4250302001', 0, NULL, NULL, NULL),
('Y15001231', 0, NULL, NULL, NULL),
('Y12370001', 0, NULL, NULL, NULL),
('Y250305022', 0, NULL, NULL, NULL),
('Y250305023', 0, NULL, NULL, NULL),
('Y250305024', 0, NULL, NULL, NULL),
('Y250306074', 0, NULL, NULL, NULL),
('Y250306075', 0, NULL, NULL, NULL),
('Y00000335', 0, NULL, NULL, NULL),
('Y00000336', 0, NULL, NULL, NULL),
('Y00000337', 0, NULL, NULL, NULL),
('Y00000338', 0, NULL, NULL, NULL);

CREATE TEMPORARY TABLE tmp_instrument_ref_exists (
    xmid INT PRIMARY KEY
) ENGINE=InnoDB;

INSERT INTO tmp_instrument_ref_exists (xmid)
SELECT DISTINCT xmid
FROM sys_xmckz
WHERE sb_djid IS NOT NULL
  AND sb_djid <> 0;

CREATE TEMPORARY TABLE tmp_default_ref_exists (
    xmid INT PRIMARY KEY
) ENGINE=InnoDB;

INSERT INTO tmp_default_ref_exists (xmid)
SELECT DISTINCT xmid
FROM sys_xmckz
WHERE sb_djid IS NULL
   OR sb_djid = 0;

UPDATE sys_xmckz c
JOIN sys_jyxm_full j
  ON j.xmid = c.xmid
JOIN tmp_lab_ref_standard s
  ON UPPER(j.xmdm) COLLATE utf8mb4_unicode_ci =
     UPPER(s.xmdm) COLLATE utf8mb4_unicode_ci
 AND s.scope_sb_djid = 0
LEFT JOIN tmp_instrument_ref_exists i
  ON i.xmid = c.xmid
SET c.ckz = s.ref_text,
    c.ckzdx = s.ref_low,
    c.ckzgx = s.ref_high
WHERE (c.sb_djid IS NULL OR c.sb_djid = 0)
  AND s.ref_text IS NOT NULL
  AND i.xmid IS NULL;

INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT DISTINCT j.xmid, j.xmdm, s.ref_text, s.ref_high, s.ref_low, NULL, NULL, 0
FROM tmp_lab_ref_standard s
JOIN sys_jyxm_full j
  ON UPPER(j.xmdm) COLLATE utf8mb4_unicode_ci =
     UPPER(s.xmdm) COLLATE utf8mb4_unicode_ci
LEFT JOIN tmp_default_ref_exists d
  ON d.xmid = j.xmid
LEFT JOIN tmp_instrument_ref_exists i
  ON i.xmid = j.xmid
WHERE s.scope_sb_djid = 0
  AND s.ref_text IS NOT NULL
  AND d.xmid IS NULL
  AND i.xmid IS NULL;

INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT DISTINCT j.xmid, j.xmdm, s.ref_text, s.ref_high, s.ref_low, NULL, NULL, s.scope_sb_djid
FROM tmp_lab_ref_standard s
JOIN sys_jyxm_full j
  ON UPPER(j.xmdm) COLLATE utf8mb4_unicode_ci =
     UPPER(s.xmdm) COLLATE utf8mb4_unicode_ci
LEFT JOIN sys_xmckz c
  ON c.xmid = j.xmid
 AND c.sb_djid = s.scope_sb_djid
WHERE s.scope_sb_djid > 0
  AND s.ref_text IS NOT NULL
  AND c.id IS NULL;

DROP TEMPORARY TABLE IF EXISTS tmp_lab_ref_standard;
DROP TEMPORARY TABLE IF EXISTS tmp_instrument_ref_exists;
DROP TEMPORARY TABLE IF EXISTS tmp_default_ref_exists;
