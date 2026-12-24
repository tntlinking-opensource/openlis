-- Resolve report reviewer codes to actual operator names.

INSERT INTO sys_czydm (czydm, czyxm, pym, ksdm, czymm, sybz, ysbz, czybz, glybz, role_id)
VALUES ('0001', '管理员', 'gly', '01', '123456', 1, 0, 1, 0, 1)
ON DUPLICATE KEY UPDATE
    czyxm = VALUES(czyxm),
    pym = VALUES(pym),
    sybz = 1;

UPDATE bgxt_report_review_log rl
JOIN sys_czydm c
  ON c.czydm COLLATE utf8mb4_unicode_ci =
     rl.operator_code COLLATE utf8mb4_unicode_ci
SET rl.operator_name = c.czyxm
WHERE rl.operator_name IS NULL
   OR TRIM(rl.operator_name) = ''
   OR rl.operator_name = rl.operator_code;
