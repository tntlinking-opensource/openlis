-- Complete reference values for legacy local-channel aliases used by sys_bbzl.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

CREATE TEMPORARY TABLE tmp_legacy_ref (
    xmid INT PRIMARY KEY,
    ref_text VARCHAR(100) NOT NULL,
    ref_low DECIMAL(12,3) NULL,
    ref_high DECIMAL(12,3) NULL
) ENGINE=InnoDB;

INSERT INTO tmp_legacy_ref (xmid, ref_text, ref_low, ref_high) VALUES
(100021, '41-111', 41.000, 111.000),
(100025, '20-35', 20.000, 35.000),
(100028, '10-60', 10.000, 60.000),
(100036, '1.0-1.6', 1.000, 1.600),
(100037, '0.6-1.1', 0.600, 1.100),
(100038, '0-300', 0.000, 300.000),
(100039, '0.10-0.90', 0.100, 0.900),
(100043, '28-100', 28.000, 100.000),
(100044, '13-60', 13.000, 60.000),
(100048, '2.11-2.52', 2.110, 2.520),
(100049, '0.81-1.45', 0.810, 1.450),
(100050, '0.75-1.02', 0.750, 1.020),
(100143, '0-40', 0.000, 40.000),
(100144, '0-40', 0.000, 40.000),
(1006079, '阴性', NULL, NULL),
(1006080, '阴性', NULL, NULL),
(1006081, '阴性', NULL, NULL),
(1006082, '阴性', NULL, NULL),
(1006083, '阴性', NULL, NULL),
(1006084, '阴性', NULL, NULL),
(1006085, '阴性', NULL, NULL),
(1006086, '阴性', NULL, NULL),
(1006087, '1.003-1.030', 1.003, 1.030),
(1006088, '4.6-8.0', 4.600, 8.000),
(1013068, '0-35', 0.000, 35.000),
(1013069, '0-37', 0.000, 37.000),
(1025052, '0-3', 0.000, 3.000),
(1042094, '未见寄生虫卵', NULL, NULL),
(1042095, '未检出真菌', NULL, NULL);

INSERT INTO sys_xmckz (xmid, xmdm, ckz, ckzgx, ckzdx, bjzgx, bjzdx, sb_djid)
SELECT j.xmid, j.xmdm, r.ref_text, r.ref_high, r.ref_low, NULL, NULL, 0
FROM tmp_legacy_ref r
JOIN sys_jyxm_full j ON j.xmid = r.xmid
WHERE NOT EXISTS (
    SELECT 1 FROM sys_xmckz c WHERE c.xmid = j.xmid
);

UPDATE sys_bbzl b
JOIN tmp_legacy_ref r ON r.xmid = b.bmid
SET b.ckz = LEFT(r.ref_text, 20),
    b.ckzdx = LEFT(CAST(r.ref_low AS CHAR), 20),
    b.ckzgx = LEFT(CAST(r.ref_high AS CHAR), 20);

DROP TEMPORARY TABLE IF EXISTS tmp_legacy_ref;
