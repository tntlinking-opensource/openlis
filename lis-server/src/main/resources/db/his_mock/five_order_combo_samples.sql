-- 本地 HIS 模拟数据：5 个组合项目申请单。
-- 数据包含已收费、整单未收费和部分明细未收费三种情况；
-- 第 5 个申请单包含一个未绑定 LIS 的 HIS 组合项目，用于验证整单拦截。
SET NAMES utf8mb4;
USE hisdata;

SET @column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'his_combo_order'
      AND COLUMN_NAME = 'charge_status'
);
SET @ddl = IF(@column_exists = 0,
    'ALTER TABLE his_combo_order ADD COLUMN charge_status VARCHAR(20) NOT NULL DEFAULT ''0'' AFTER status',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;

-- Remove previously generated LIS business data for these sample orders.
DELETE FROM lisdata.bgxt_patient_application_item
WHERE application_id IN (
    SELECT id FROM lisdata.bgxt_patient_application
    WHERE application_no IN ('PA202609200101','PA202609200102','PA202609200103','PA202609200104')
);

DELETE FROM lisdata.bgxt_patient_application
WHERE application_no IN ('PA202609200101','PA202609200102','PA202609200103','PA202609200104');

DELETE FROM lisdata.bgxt_inpatient_application
WHERE application_no = 'ZY202609200101';

DELETE FROM lisdata.lis_interface_order_combo
WHERE his_order_no IN ('PA202609200101','PA202609200102','PA202609200103','ZY202609200101','PA202609200104');

DELETE FROM lisdata.lis_interface_order_combo_stage
WHERE his_order_no IN ('PA202609200101','PA202609200102','PA202609200103','ZY202609200101','PA202609200104');

DELETE FROM lisdata.lis_interface_order_retry
WHERE his_order_no IN ('PA202609200101','PA202609200102','PA202609200103','ZY202609200101','PA202609200104');

DELETE FROM lisdata.lis_interface_sync_log
WHERE sync_type = 'ORDER_COMBO'
  AND (
      data_key LIKE 'PA202609200101%'
      OR data_key LIKE 'PA202609200102%'
      OR data_key LIKE 'PA202609200103%'
      OR data_key LIKE 'PA202609200104%'
      OR data_key LIKE 'ZY202609200101%'
      OR message LIKE '%PA202609200101%'
      OR message LIKE '%PA202609200102%'
      OR message LIKE '%PA202609200103%'
      OR message LIKE '%PA202609200104%'
      OR message LIKE '%ZY202609200101%'
  );

DELETE FROM hisdata.his_combo_order
WHERE his_order_no IN ('PA202609200101','PA202609200102','PA202609200103','ZY202609200101','PA202609200104');

INSERT INTO his_combo_project (his_combo_code, his_combo_name, amount, enabled, update_time)
VALUES ('HIS-COMBO-TEST-UNBOUND', '待绑定测试项目', 18.88, 1, NOW())
ON DUPLICATE KEY UPDATE
    his_combo_name = VALUES(his_combo_name),
    amount = VALUES(amount),
    enabled = 1,
    update_time = NOW();

INSERT INTO his_combo_order (
    his_order_no, his_order_item_no, his_combo_code, his_combo_name,
    patient_id, patient_name, gender, age, age_unit, visit_type,
    visit_no, outpatient_no, inpatient_no, bed_no,
    dept_code, dept_name, doctor_code, doctor_name,
    specimen_type_code, specimen_type, container_type,
    urgency, amount, application_time, status, charge_status, update_time
) VALUES
('PA202609200101', '1', 'HIS-COMBO-XCG', '血常规',
 'HIS-P202609200101', '张明', '男', '36', '岁', '门诊',
 'MZ202609200101', 'MZ202609200101', NULL, NULL,
 'HIS-DEPT-002', '内科', 'HIS-USER-ZHANGSAN', '张三',
 '1', '全血', 'EDTA抗凝管', 0, 35.00, NOW(), '1', '1', NOW()),
('PA202609200101', '2', 'HIS-COMBO-GGN', '肝功能',
 'HIS-P202609200101', '张明', '男', '36', '岁', '门诊',
 'MZ202609200101', 'MZ202609200101', NULL, NULL,
 'HIS-DEPT-002', '内科', 'HIS-USER-ZHANGSAN', '张三',
 '2', '血清', '促凝管', 0, 120.00, NOW(), '1', '1', NOW()),

('PA202609200102', '1', 'HIS-COMBO-SGN', '肾功能',
 'HIS-P202609200102', '李红', '女', '42', '岁', '门诊',
 'MZ202609200102', 'MZ202609200102', NULL, NULL,
 'HIS-DEPT-002', '内科', 'HIS-USER-LISI', '李四',
 '2', '血清', '促凝管', 0, 95.00, NOW(), '1', '0', NOW()),
('PA202609200102', '2', 'HIS-COMBO-XZ', '血脂四项',
 'HIS-P202609200102', '李红', '女', '42', '岁', '门诊',
 'MZ202609200102', 'MZ202609200102', NULL, NULL,
 'HIS-DEPT-002', '内科', 'HIS-USER-LISI', '李四',
 '2', '血清', '促凝管', 0, 80.00, NOW(), '1', '0', NOW()),

('PA202609200103', '1', 'HIS-COMBO-NCG', '尿常规',
 'HIS-P202609200103', '王强', '男', '29', '岁', '门诊',
 'MZ202609200103', 'MZ202609200103', NULL, NULL,
 'HIS-DEPT-005', '儿科', 'HIS-USER-WANGWU', '王五',
 '3', '尿液', '尿杯', 0, 25.00, NOW(), '1', '1', NOW()),
('PA202609200103', '2', 'HIS-COMBO-FBCG', '粪便常规',
 'HIS-P202609200103', '王强', '男', '29', '岁', '门诊',
 'MZ202609200103', 'MZ202609200103', NULL, NULL,
 'HIS-DEPT-005', '儿科', 'HIS-USER-WANGWU', '王五',
 '4', '粪便', '粪便采集管', 0, 0.00, NOW(), '1', '1', NOW()),
('PA202609200103', '3', 'HIS-COMBO-XX', '血型',
 'HIS-P202609200103', '王强', '男', '29', '岁', '门诊',
 'MZ202609200103', 'MZ202609200103', NULL, NULL,
 'HIS-DEPT-005', '儿科', 'HIS-USER-WANGWU', '王五',
 '1', '全血', 'EDTA抗凝管', 0, 0.00, NOW(), '1', '0', NOW()),

('ZY202609200101', '1', 'HIS-COMBO-NXSCSX', '凝血筛查四项',
 'HIS-P202609200104', '赵敏', '女', '51', '岁', '住院',
 'ZY202609200101', NULL, 'ZY202609200101', '15床',
 'HIS-DEPT-002', '内科', 'HIS-USER-LIUYI', '刘一',
 '2', '血浆', '枸橼酸钠抗凝管', 0, 0.00, NOW(), '1', '1', NOW()),
('ZY202609200101', '2', 'HIS-COMBO-DJZ', '电解质',
 'HIS-P202609200104', '赵敏', '女', '51', '岁', '住院',
 'ZY202609200101', NULL, 'ZY202609200101', '15床',
 'HIS-DEPT-002', '内科', 'HIS-USER-LIUYI', '刘一',
 '2', '血清', '促凝管', 0, 0.00, NOW(), '1', '1', NOW()),

('PA202609200104', '1', 'HIS-COMBO-XTXZJX', '血糖血脂九项',
 'HIS-P202609200105', '陈晨', '男', '34', '岁', '门诊',
 'MZ202609200104', 'MZ202609200104', NULL, NULL,
 'HIS-DEPT-002', '内科', 'HIS-USER-ZHANGSAN', '张三',
 '2', '血清', '促凝管', 1, 0.00, NOW(), '1', '1', NOW()),
('PA202609200104', '2', 'HIS-COMBO-TEST-UNBOUND', '待绑定测试项目',
 'HIS-P202609200105', '陈晨', '男', '34', '岁', '门诊',
 'MZ202609200104', 'MZ202609200104', NULL, NULL,
 'HIS-DEPT-002', '内科', 'HIS-USER-ZHANGSAN', '张三',
 '2', '血清', '促凝管', 1, 18.88, NOW(), '1', '1', NOW())
ON DUPLICATE KEY UPDATE
    his_combo_code = VALUES(his_combo_code),
    his_combo_name = VALUES(his_combo_name),
    patient_id = VALUES(patient_id),
    patient_name = VALUES(patient_name),
    gender = VALUES(gender),
    age = VALUES(age),
    age_unit = VALUES(age_unit),
    visit_type = VALUES(visit_type),
    visit_no = VALUES(visit_no),
    outpatient_no = VALUES(outpatient_no),
    inpatient_no = VALUES(inpatient_no),
    bed_no = VALUES(bed_no),
    dept_code = VALUES(dept_code),
    dept_name = VALUES(dept_name),
    doctor_code = VALUES(doctor_code),
    doctor_name = VALUES(doctor_name),
    specimen_type_code = VALUES(specimen_type_code),
    specimen_type = VALUES(specimen_type),
    container_type = VALUES(container_type),
    urgency = VALUES(urgency),
    amount = VALUES(amount),
    application_time = VALUES(application_time),
    status = VALUES(status),
    charge_status = VALUES(charge_status),
    update_time = VALUES(update_time);
