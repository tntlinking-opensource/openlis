-- 将患者“黄菊”统一更名为“韩佳佳”。
-- 说明：
-- 1. 仅更新当前业务表及其同步快照，不修改命名为 bak_* 或 *_backup_* 的历史备份表。
-- 2. v_lis_report_result 为视图，patient_name 会随 bgxt_brxx 自动更新，无需单独维护。
-- 3. 脚本可重复执行。

START TRANSACTION;

UPDATE bgxt_brxx
SET brxm = '韩佳佳'
WHERE BINARY brxm = BINARY '黄菊';

UPDATE bgxt_brxx_log
SET brxm = '韩佳佳'
WHERE BINARY brxm = BINARY '黄菊';

UPDATE bgxt_inpatient_application
SET patient_name = '韩佳佳'
WHERE BINARY patient_name = BINARY '黄菊';

UPDATE bgxt_patient_application
SET patient_name = '韩佳佳'
WHERE BINARY patient_name = BINARY '黄菊';

UPDATE bgxt_sample_receive_record
SET patient_name = '韩佳佳'
WHERE BINARY patient_name = BINARY '黄菊';

UPDATE bgxt_sample_reject
SET patient_name = '韩佳佳'
WHERE BINARY patient_name = BINARY '黄菊';

UPDATE his_inpatient_application_stage
SET patient_name = '韩佳佳'
WHERE BINARY patient_name = BINARY '黄菊';

UPDATE lis_interface_patient
SET patient_name = '韩佳佳'
WHERE BINARY patient_name = BINARY '黄菊';

UPDATE lis_interface_order_combo
SET patient_name = '韩佳佳'
WHERE BINARY patient_name = BINARY '黄菊';

UPDATE lis_interface_order_combo
SET extra_json = REPLACE(extra_json, '黄菊', '韩佳佳')
WHERE BINARY extra_json LIKE BINARY '%黄菊%';

UPDATE lis_interface_sync_log
SET data_json = REPLACE(data_json, '黄菊', '韩佳佳')
WHERE BINARY data_json LIKE BINARY '%黄菊%';

UPDATE sys_cjysz_zb
SET brxm = '韩佳佳'
WHERE BINARY brxm = BINARY '黄菊';

COMMIT;
