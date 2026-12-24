-- HIS 报告结果查询：保存申请单明细号，并创建只暴露已复审结果的只读视图。
SET NAMES utf8mb4;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'bgxt_patient_application_item'
      AND COLUMN_NAME = 'his_order_item_no'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE bgxt_patient_application_item ADD COLUMN his_order_item_no VARCHAR(100) NULL AFTER application_id',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'bgxt_patient_application_item'
      AND INDEX_NAME = 'idx_patient_application_item_his_item'
);
SET @ddl = IF(@index_exists = 0,
    'CREATE INDEX idx_patient_application_item_his_item ON bgxt_patient_application_item (his_order_item_no)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE bgxt_patient_application_item i
JOIN bgxt_patient_application a ON a.id = i.application_id
JOIN lis_interface_order_combo o
  ON CONVERT(o.his_order_no USING utf8mb4) COLLATE utf8mb4_unicode_ci =
     CONVERT(a.application_no USING utf8mb4) COLLATE utf8mb4_unicode_ci
 AND o.lis_combo_id = i.combo_id
SET i.his_order_item_no = COALESCE(i.his_order_item_no, o.his_order_item_no)
WHERE i.his_order_item_no IS NULL OR TRIM(i.his_order_item_no) = '';

DROP VIEW IF EXISTS v_lis_report_result;
CREATE VIEW v_lis_report_result AS
SELECT DISTINCT
    COALESCE(NULLIF(o.patient_id, ''), NULLIF(b.brbh, ''), NULLIF(a.outpatient_no, ''), NULLIF(a.inpatient_no, '')) AS patient_id,
    COALESCE(NULLIF(o.patient_name, ''), NULLIF(b.brxm, ''), NULLIF(a.patient_name, '')) AS patient_name,
    CASE COALESCE(NULLIF(o.gender, ''), CAST(b.brxb AS CHAR))
        WHEN '1' THEN CONVERT(0xE794B7 USING utf8mb4)
        WHEN '2' THEN CONVERT(0xE5A5B3 USING utf8mb4)
        WHEN CONVERT(0xE794B7 USING utf8mb4) THEN CONVERT(0xE794B7 USING utf8mb4)
        WHEN CONVERT(0xE5A5B3 USING utf8mb4) THEN CONVERT(0xE5A5B3 USING utf8mb4)
        ELSE COALESCE(NULLIF(o.gender, ''), '')
    END AS gender,
    COALESCE(NULLIF(o.age, ''), NULLIF(b.brnl, ''), NULLIF(a.age, '')) AS age,
    COALESCE(NULLIF(o.age_unit, ''), NULLIF(b.nllx, ''), '') AS age_unit,
    COALESCE(NULLIF(o.visit_type, ''), NULLIF(a.visit_type, ''), '') AS visit_type,
    o.his_order_no AS application_no,
    o.his_order_item_no AS order_item_no,
    o.his_combo_code AS combo_code,
    o.his_combo_name AS combo_name,
    b.brxx_id AS report_id,
    COALESCE(NULLIF(b.bgbh, ''), CONCAT('R', b.brxx_id)) AS report_no,
    COALESCE(NULLIF(b.brxx_tmh, ''), '') AS barcode,
    COALESCE(NULLIF(b.syh, ''), '') AS sample_no,
    COALESCE(NULLIF(k.ksmc, ''), NULLIF(a.outpatient_no, ''), NULLIF(a.inpatient_no, ''), b.ksdm, '') AS department,
    COALESCE(NULLIF(s.sbmc, ''), '') AS instrument_name,
    COALESCE(NULLIF(d.bmsm, ''), '') AS specimen_type,
    o.application_time AS application_time,
    b.shrq AS final_review_time,
    COALESCE(b.shrq, b.bgrq, jg.czri) AS result_update_time,
    CONVERT(0xE5B7B2E5A48DE5AEA1 USING utf8mb4) AS report_status,
    1 AS reviewed_flag,
    COALESCE(NULLIF((
        SELECT rl.operator_name FROM bgxt_report_review_log rl
        WHERE rl.brxx_id = b.brxx_id AND rl.review_stage = 'FIRST'
        ORDER BY rl.review_time DESC, rl.id DESC LIMIT 1
    ), ''), NULLIF(b.jyys, ''), '') AS first_reviewer,
    COALESCE(NULLIF((
        SELECT rl.operator_name FROM bgxt_report_review_log rl
        WHERE rl.brxx_id = b.brxx_id AND rl.review_stage = 'FINAL'
        ORDER BY rl.review_time DESC, rl.id DESC LIMIT 1
    ), ''), NULLIF(b.shys, ''), '') AS final_reviewer,
    COALESCE(mx.xh, 0) AS item_order,
    jg.xmdm AS test_item_code,
    COALESCE(NULLIF(jf.xmzwmc, ''), NULLIF(jg.xmzwmc, ''), jg.xmdm, '') AS test_item_name,
    COALESCE(NULLIF(jf.pym, ''), jg.xmdm, '') AS test_item_short_name,
    COALESCE(jg.jyjg, '') AS result_value,
    COALESCE(NULLIF(jf.xmdw, ''), NULLIF(jg.jldw, ''), '') AS result_unit,
    COALESCE(jg.ckz, '') AS reference_range,
    COALESCE(jg.gdbj, '') AS abnormal_flag,
    CASE WHEN EXISTS (
        SELECT 1 FROM bgxt_CriticalValue cv
        WHERE cv.report_id = b.brxx_id
          AND cv.cancel_date IS NULL
          AND CONVERT(CAST(cv.xmid AS CHAR) USING utf8mb4) COLLATE utf8mb4_unicode_ci =
              CONVERT(jg.xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci
    ) THEN 1 ELSE 0 END AS critical_flag,
    jg.czri AS test_time
FROM lis_interface_order_combo o
LEFT JOIN bgxt_patient_application a
  ON CONVERT(o.his_order_no USING utf8mb4) COLLATE utf8mb4_unicode_ci =
     CONVERT(a.application_no USING utf8mb4) COLLATE utf8mb4_unicode_ci
JOIN bgxt_brxx b
  ON CONVERT(b.bgbh USING utf8mb4) COLLATE utf8mb4_unicode_ci =
     CONVERT(o.his_order_no USING utf8mb4) COLLATE utf8mb4_unicode_ci
JOIN bgxt_his_xm hx
  ON hx.brxx_id = b.brxx_id
 AND hx.zhid = o.lis_combo_id
 AND COALESCE(hx.zfbz, 0) = 0
JOIN (
    SELECT brxx_id, xmdm, MAX(id) AS latest_id
    FROM bgxt_jyjg
    GROUP BY brxx_id, xmdm
) latest
  ON latest.brxx_id = b.brxx_id
JOIN bgxt_jyjg jg
  ON jg.id = latest.latest_id
 AND (
   EXISTS (
     SELECT 1 FROM bgxt_xmzh_mx mx0
     WHERE mx0.zhid = hx.zhid
       AND CONVERT(mx0.xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci =
           CONVERT(jg.xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci
   )
   OR NOT EXISTS (
     SELECT 1 FROM bgxt_xmzh_mx mx1 WHERE mx1.zhid = hx.zhid
   )
 )
LEFT JOIN bgxt_xmzh_mx mx
  ON mx.zhid = hx.zhid
 AND CONVERT(mx.xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci =
     CONVERT(jg.xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci
LEFT JOIN (
    SELECT xmdm, MAX(xmzwmc) AS xmzwmc, MAX(pym) AS pym, MAX(xmdw) AS xmdw
    FROM sys_jyxm_full
    GROUP BY xmdm
) jf ON CONVERT(jf.xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci =
        CONVERT(jg.xmdm USING utf8mb4) COLLATE utf8mb4_unicode_ci
LEFT JOIN sys_bbzl_dict d ON b.bbzl = d.bm
LEFT JOIN sys_sbdjb s ON b.sb_djid = s.sb_djid
LEFT JOIN (
    SELECT CAST(ksdm AS CHAR) AS ksdm_key, MAX(ksmc) AS ksmc
    FROM sys_kssz
    GROUP BY CAST(ksdm AS CHAR)
) k ON CAST(b.ksdm AS CHAR) = k.ksdm_key
WHERE b.ybzt IN (3, 6)
  AND o.lis_combo_id IS NOT NULL
  AND o.his_order_item_no IS NOT NULL
  AND TRIM(o.his_order_item_no) != '';
