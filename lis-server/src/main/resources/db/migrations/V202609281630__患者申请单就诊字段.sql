-- 保留 HIS 的患者ID和就诊号，避免门诊采样把两个业务字段合并展示。
SET @patient_column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'bgxt_patient_application'
      AND COLUMN_NAME = 'patient_id'
);
SET @ddl = IF(@patient_column_exists = 0,
    'ALTER TABLE bgxt_patient_application ADD COLUMN patient_id VARCHAR(64) AFTER attention',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @visit_column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'bgxt_patient_application'
      AND COLUMN_NAME = 'visit_no'
);
SET @ddl = IF(@visit_column_exists = 0,
    'ALTER TABLE bgxt_patient_application ADD COLUMN visit_no VARCHAR(64) AFTER patient_id',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @patient_index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'bgxt_patient_application'
      AND INDEX_NAME = 'idx_patient_application_patient'
);
SET @ddl = IF(@patient_index_exists = 0,
    'ALTER TABLE bgxt_patient_application ADD INDEX idx_patient_application_patient (patient_id)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

SET @visit_index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'bgxt_patient_application'
      AND INDEX_NAME = 'idx_patient_application_visit'
);
SET @ddl = IF(@visit_index_exists = 0,
    'ALTER TABLE bgxt_patient_application ADD INDEX idx_patient_application_visit (visit_no)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

UPDATE bgxt_patient_application a
JOIN (
    SELECT his_order_no,
           MAX(NULLIF(patient_id, '')) AS patient_id,
           MAX(NULLIF(visit_no, '')) AS visit_no
    FROM lis_interface_order_combo
    GROUP BY his_order_no
) src ON CONVERT(src.his_order_no USING utf8mb4) COLLATE utf8mb4_general_ci =
         CONVERT(a.application_no USING utf8mb4) COLLATE utf8mb4_general_ci
SET a.patient_id = COALESCE(NULLIF(a.patient_id, ''), src.patient_id),
    a.visit_no = COALESCE(NULLIF(a.visit_no, ''), src.visit_no)
WHERE a.patient_id IS NULL OR a.patient_id = '' OR a.visit_no IS NULL OR a.visit_no = '';
