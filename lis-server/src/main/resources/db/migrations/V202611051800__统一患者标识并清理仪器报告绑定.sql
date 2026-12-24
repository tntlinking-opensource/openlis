-- Normalize patient identity stored in bgxt_brxx. Sample numbers, barcodes and
-- application numbers must not be reused as the patient identifier. Only
-- obviously polluted values are replaced so legitimate historical patient IDs
-- are left untouched.
UPDATE bgxt_brxx b
JOIN bgxt_patient_application a
  ON CONVERT(a.application_no USING utf8mb4) COLLATE utf8mb4_unicode_ci =
     CONVERT(b.bgbh USING utf8mb4) COLLATE utf8mb4_unicode_ci
SET b.brbh = COALESCE(
        NULLIF(a.patient_id, ''),
        NULLIF(a.id_number, ''),
        NULLIF(a.outpatient_no, ''),
        NULLIF(a.inpatient_no, '')
    ),
    b.zjhm = COALESCE(NULLIF(b.zjhm, ''), NULLIF(a.id_number, ''))
WHERE b.brbh IS NULL
   OR TRIM(b.brbh) = ''
   OR b.brbh = b.syh
   OR b.brbh = b.brxx_tmh
   OR b.brbh REGEXP '^(ZY|MZ)[0-9]{8,}$';

UPDATE bgxt_sample_receive_record r
JOIN bgxt_brxx b ON b.brxx_id = r.brxx_id
SET r.patient_id = b.brbh,
    r.id_number = COALESCE(NULLIF(r.id_number, ''), NULLIF(b.zjhm, ''))
WHERE b.brbh IS NOT NULL
  AND TRIM(b.brbh) <> '';

-- Instrument-level report number/name and the instrument template selector are
-- legacy. Instrument-to-template binding now lives in the web report designer.
UPDATE sys_sbdjb
SET bgbh = NULL,
    bgmc = NULL;
