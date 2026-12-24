-- 根据 LIS 已启用的组合项目补齐本地 HIS 组合项目视图数据。
-- 已有 HIS 编码保持不变；新增编码优先使用 HIS-COMBO-拼音码，
-- 如编码已被其他组合占用，则追加 LIS 组合 ID，避免覆盖现有数据。
SET NAMES utf8mb4;

START TRANSACTION;

DROP TEMPORARY TABLE IF EXISTS tmp_lis_his_combo_generation;
CREATE TEMPORARY TABLE tmp_lis_his_combo_generation (
    zhid INT PRIMARY KEY,
    target_code VARCHAR(100) NOT NULL,
    target_name VARCHAR(255) NOT NULL,
    target_amount DECIMAL(12,2) NOT NULL,
    UNIQUE KEY uk_target_code (target_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

INSERT INTO tmp_lis_his_combo_generation (zhid, target_code, target_name, target_amount)
SELECT z.zhid,
       CASE
           WHEN z.his_xmdm IS NOT NULL AND TRIM(z.his_xmdm) <> '' THEN z.his_xmdm
           WHEN z.pym IS NULL OR TRIM(z.pym) = '' THEN CONCAT('HIS-COMBO-LIS-', z.zhid)
           WHEN NOT EXISTS (
               SELECT 1
               FROM lisdata.bgxt_xmzh_zb used
               WHERE used.zhid <> z.zhid
                 AND UPPER(TRIM(COALESCE(used.his_xmdm, ''))) COLLATE utf8mb4_unicode_ci =
                     UPPER(CONCAT('HIS-COMBO-', TRIM(z.pym))) COLLATE utf8mb4_unicode_ci
           )
           AND NOT EXISTS (
               SELECT 1
               FROM hisdata.his_combo_project h
               WHERE h.his_combo_code COLLATE utf8mb4_unicode_ci =
                     CONCAT('HIS-COMBO-', UPPER(TRIM(z.pym))) COLLATE utf8mb4_unicode_ci
           )
           AND (
               SELECT COUNT(*)
               FROM lisdata.bgxt_xmzh_zb dup
               WHERE COALESCE(dup.qybz, 1) = 1
                 AND UPPER(TRIM(COALESCE(dup.pym, ''))) COLLATE utf8mb4_unicode_ci =
                     UPPER(TRIM(z.pym)) COLLATE utf8mb4_unicode_ci
           ) = 1
           THEN CONCAT('HIS-COMBO-', UPPER(TRIM(z.pym)))
           ELSE CONCAT('HIS-COMBO-', COALESCE(NULLIF(UPPER(TRIM(z.pym)), ''), 'LIS'), '-', z.zhid)
       END AS target_code,
       z.zhmc AS target_name,
       COALESCE(z.sfbz, 0) AS target_amount
FROM lisdata.bgxt_xmzh_zb z
WHERE COALESCE(z.qybz, 1) = 1;

INSERT INTO hisdata.his_combo_project (his_combo_code, his_combo_name, amount, enabled, update_time)
SELECT m.target_code, m.target_name, m.target_amount, 1, NOW()
FROM tmp_lis_his_combo_generation m
LEFT JOIN hisdata.his_combo_project h
       ON h.his_combo_code COLLATE utf8mb4_unicode_ci = m.target_code COLLATE utf8mb4_unicode_ci
WHERE h.id IS NULL;

UPDATE lisdata.bgxt_xmzh_zb z
JOIN tmp_lis_his_combo_generation m ON m.zhid = z.zhid
JOIN hisdata.his_combo_project h
     ON h.his_combo_code COLLATE utf8mb4_unicode_ci = m.target_code COLLATE utf8mb4_unicode_ci
SET z.his_xmdm = h.his_combo_code,
    z.his_zhmc = h.his_combo_name;

COMMIT;

DROP TEMPORARY TABLE IF EXISTS tmp_lis_his_combo_generation;
