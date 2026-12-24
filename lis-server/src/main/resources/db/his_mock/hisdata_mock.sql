-- 本地 HIS 模拟数据库：hisdata
-- 仅用于本地联调，不连接正式 HIS 数据库。
SET NAMES utf8mb4;

CREATE DATABASE IF NOT EXISTS hisdata DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
USE hisdata;

CREATE TABLE IF NOT EXISTS his_combo_project (
    id INT PRIMARY KEY AUTO_INCREMENT,
    his_combo_code VARCHAR(100) NOT NULL,
    his_combo_name VARCHAR(255) NOT NULL,
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    enabled TINYINT DEFAULT 1,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_his_combo_code (his_combo_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS his_item_project (
    id INT PRIMARY KEY AUTO_INCREMENT,
    his_item_code VARCHAR(100) NOT NULL,
    his_item_name VARCHAR(255) NOT NULL,
    his_combo_code VARCHAR(100) NOT NULL,
    unit VARCHAR(60),
    enabled TINYINT DEFAULT 1,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_his_item_code (his_item_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS his_user (
    id INT PRIMARY KEY AUTO_INCREMENT,
    his_user_code VARCHAR(100) NOT NULL,
    user_account VARCHAR(50),
    his_user_name VARCHAR(150) NOT NULL,
    his_dept_code VARCHAR(100),
    pinyin_code VARCHAR(50),
    title_code VARCHAR(20),
    workgroup_code VARCHAR(20),
    id_card_no VARCHAR(32),
    doctor_flag TINYINT DEFAULT 0,
    operator_flag TINYINT DEFAULT 0,
    enabled TINYINT DEFAULT 1,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_his_user_code (his_user_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS his_dept (
    id INT PRIMARY KEY AUTO_INCREMENT,
    his_dept_code VARCHAR(100) NOT NULL,
    his_dept_name VARCHAR(150) NOT NULL,
    pinyin_code VARCHAR(50),
    dept_type_code VARCHAR(20),
    dept_type_name VARCHAR(50),
    center_flag TINYINT DEFAULT 0,
    enabled TINYINT DEFAULT 1,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_his_dept_code (his_dept_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS his_patient (
    id INT PRIMARY KEY AUTO_INCREMENT,
    his_patient_id VARCHAR(100) NOT NULL,
    patient_name VARCHAR(150) NOT NULL,
    patient_sex VARCHAR(20),
    patient_age VARCHAR(30),
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_his_patient_id (his_patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

INSERT INTO his_combo_project (his_combo_code, his_combo_name, amount, enabled, update_time) VALUES
('HIS-COMBO-XCG', '血常规', 35.00, 1, '2026-09-20 08:00:00'),
('HIS-COMBO-GGN', '肝功能', 120.00, 1, '2026-09-20 08:01:00'),
('HIS-COMBO-SGN', '肾功能', 95.00, 1, '2026-09-20 08:02:00'),
('HIS-COMBO-XZ', '血脂四项', 80.00, 1, '2026-09-20 08:03:00'),
('HIS-COMBO-NCG', '尿常规', 25.00, 1, '2026-09-20 08:04:00'),
('HIS-COMBO-TNB', '糖化血红蛋白', 68.00, 1, '2026-09-20 08:05:00')
ON DUPLICATE KEY UPDATE his_combo_name = VALUES(his_combo_name), amount = VALUES(amount), update_time = VALUES(update_time), enabled = VALUES(enabled);

INSERT INTO his_item_project (his_item_code, his_item_name, his_combo_code, unit, enabled, update_time) VALUES
('HIS-XCG-WBC', '白细胞计数', 'HIS-COMBO-XCG', '10^9/L', 1, '2026-09-20 08:10:00'),
('HIS-XCG-RBC', '红细胞计数', 'HIS-COMBO-XCG', '10^12/L', 1, '2026-09-20 08:10:01'),
('HIS-XCG-HGB', '血红蛋白', 'HIS-COMBO-XCG', 'g/L', 1, '2026-09-20 08:10:02'),
('HIS-XCG-PLT', '血小板计数', 'HIS-COMBO-XCG', '10^9/L', 1, '2026-09-20 08:10:03'),
('HIS-XCG-NEUT', '中性粒细胞百分比', 'HIS-COMBO-XCG', '%', 1, '2026-09-20 08:10:04'),
('HIS-GGN-ALT', '丙氨酸氨基转移酶', 'HIS-COMBO-GGN', 'U/L', 1, '2026-09-20 08:11:00'),
('HIS-GGN-AST', '天门冬氨酸氨基转移酶', 'HIS-COMBO-GGN', 'U/L', 1, '2026-09-20 08:11:01'),
('HIS-GGN-TBIL', '总胆红素', 'HIS-COMBO-GGN', 'umol/L', 1, '2026-09-20 08:11:02'),
('HIS-GGN-DBIL', '直接胆红素', 'HIS-COMBO-GGN', 'umol/L', 1, '2026-09-20 08:11:03'),
('HIS-GGN-ALB', '白蛋白', 'HIS-COMBO-GGN', 'g/L', 1, '2026-09-20 08:11:04'),
('HIS-SGN-BUN', '尿素', 'HIS-COMBO-SGN', 'mmol/L', 1, '2026-09-20 08:12:00'),
('HIS-SGN-CREA', '肌酐', 'HIS-COMBO-SGN', 'umol/L', 1, '2026-09-20 08:12:01'),
('HIS-SGN-UA', '尿酸', 'HIS-COMBO-SGN', 'umol/L', 1, '2026-09-20 08:12:02'),
('HIS-XZ-TC', '总胆固醇', 'HIS-COMBO-XZ', 'mmol/L', 1, '2026-09-20 08:13:00'),
('HIS-XZ-TG', '甘油三酯', 'HIS-COMBO-XZ', 'mmol/L', 1, '2026-09-20 08:13:01'),
('HIS-XZ-HDL', '高密度脂蛋白胆固醇', 'HIS-COMBO-XZ', 'mmol/L', 1, '2026-09-20 08:13:02'),
('HIS-XZ-LDL', '低密度脂蛋白胆固醇', 'HIS-COMBO-XZ', 'mmol/L', 1, '2026-09-20 08:13:03'),
('HIS-NCG-PH', '尿pH', 'HIS-COMBO-NCG', '', 1, '2026-09-20 08:14:00'),
('HIS-NCG-PRO', '尿蛋白', 'HIS-COMBO-NCG', '', 1, '2026-09-20 08:14:01'),
('HIS-NCG-GLU', '尿葡萄糖', 'HIS-COMBO-NCG', '', 1, '2026-09-20 08:14:02'),
('HIS-NCG-KET', '尿酮体', 'HIS-COMBO-NCG', '', 1, '2026-09-20 08:14:03'),
('HIS-NCG-BLD', '尿隐血', 'HIS-COMBO-NCG', '', 1, '2026-09-20 08:14:04'),
('HIS-TNB-HBA1C', '糖化血红蛋白', 'HIS-COMBO-TNB', '%', 1, '2026-09-20 08:15:00')
ON DUPLICATE KEY UPDATE his_item_name = VALUES(his_item_name), his_combo_code = VALUES(his_combo_code), unit = VALUES(unit), update_time = VALUES(update_time), enabled = VALUES(enabled);

INSERT INTO his_dept (his_dept_code, his_dept_name, pinyin_code, dept_type_code, dept_type_name, center_flag, enabled, update_time) VALUES
('HIS-DEPT-001', '检验科', 'JYK', 'LAB', '检验科室', 1, 1, '2026-09-20 08:20:00'),
('HIS-DEPT-002', '内科', 'NK', 'CLINIC', '临床科室', 0, 1, '2026-09-20 08:20:01'),
('HIS-DEPT-003', '急诊科', 'JZK', 'CLINIC', '临床科室', 0, 1, '2026-09-20 08:20:02'),
('HIS-DEPT-004', '体检中心', 'TJZX', 'MEDTECH', '医技科室', 1, 1, '2026-09-20 08:20:03'),
('HIS-DEPT-005', '儿科', 'EK', 'CLINIC', '临床科室', 0, 1, '2026-09-20 08:20:04')
ON DUPLICATE KEY UPDATE his_dept_name = VALUES(his_dept_name), pinyin_code = VALUES(pinyin_code),
    dept_type_code = VALUES(dept_type_code), dept_type_name = VALUES(dept_type_name),
    center_flag = VALUES(center_flag), update_time = VALUES(update_time), enabled = VALUES(enabled);

INSERT INTO his_user (his_user_code, user_account, his_user_name, his_dept_code, pinyin_code, title_code,
                      workgroup_code, id_card_no, doctor_flag, operator_flag, enabled, update_time) VALUES
('HIS-USER-ADMIN', 'admin', '系统管理员', 'HIS-DEPT-001', 'XTGLY', '9998', '0001', '', 0, 1, 1, '2026-09-20 08:30:00'),
('HIS-USER-ZHANGSAN', 'zhangsan', '张三', 'HIS-DEPT-002', 'ZS', '0001', '0001', '', 1, 0, 1, '2026-09-20 08:30:01'),
('HIS-USER-LISI', 'lisi', '李四', 'HIS-DEPT-001', 'LS', '0010', '0001', '', 0, 1, 1, '2026-09-20 08:30:02'),
('HIS-USER-WANGWU', 'wangwu', '王五', 'HIS-DEPT-003', 'WW', '0032', '0001', '', 1, 0, 1, '2026-09-20 08:30:03'),
('HIS-USER-LIUYI', 'liuyi', '刘一', 'HIS-DEPT-005', 'LY', '0001', '0001', '', 1, 0, 0, '2026-09-20 08:30:04')
ON DUPLICATE KEY UPDATE user_account = VALUES(user_account), his_user_name = VALUES(his_user_name),
    his_dept_code = VALUES(his_dept_code), pinyin_code = VALUES(pinyin_code), title_code = VALUES(title_code),
    workgroup_code = VALUES(workgroup_code), id_card_no = VALUES(id_card_no), doctor_flag = VALUES(doctor_flag),
    operator_flag = VALUES(operator_flag), update_time = VALUES(update_time), enabled = VALUES(enabled);

INSERT INTO his_patient (his_patient_id, patient_name, patient_sex, patient_age, update_time) VALUES
('HIS-P202609200001', '测试患者01', '男', '32岁', '2026-09-20 09:00:00'),
('HIS-P202609200002', '测试患者02', '女', '28岁', '2026-09-20 09:00:01'),
('HIS-P202609200003', '测试患者03', '男', '45岁', '2026-09-20 09:00:02'),
('HIS-P202609200004', '测试患者04', '女', '56岁', '2026-09-20 09:00:03'),
('HIS-P202609200005', '测试患者05', '男', '18岁', '2026-09-20 09:00:04'),
('HIS-P202609200006', '测试患者06', '女', '67岁', '2026-09-20 09:00:05'),
('HIS-P202609200007', '测试患者07', '男', '39岁', '2026-09-20 09:00:06'),
('HIS-P202609200008', '测试患者08', '女', '51岁', '2026-09-20 09:00:07'),
('HIS-P202609200009', '测试患者09', '男', '62岁', '2026-09-20 09:00:08'),
('HIS-P202609200010', '测试患者10', '女', '24岁', '2026-09-20 09:00:09')
ON DUPLICATE KEY UPDATE patient_name = VALUES(patient_name), patient_sex = VALUES(patient_sex), patient_age = VALUES(patient_age), update_time = VALUES(update_time);

CREATE OR REPLACE VIEW V_HIS_COMBO_PROJECT AS
SELECT his_combo_code, his_combo_name, amount, enabled, update_time
FROM his_combo_project
WHERE enabled = 1;

CREATE OR REPLACE VIEW V_HIS_ITEM_PROJECT AS
SELECT his_item_code, his_item_name, his_combo_code, unit, enabled, update_time
FROM his_item_project
WHERE enabled = 1;

CREATE OR REPLACE VIEW V_HIS_USER AS
SELECT
    u.his_user_code,
    u.user_account,
    u.his_user_name,
    u.his_dept_code,
    d.his_dept_name,
    u.pinyin_code,
    u.title_code,
    u.workgroup_code,
    u.id_card_no,
    u.doctor_flag,
    u.operator_flag,
    u.enabled,
    u.update_time
FROM his_user u
LEFT JOIN his_dept d ON d.his_dept_code = u.his_dept_code;

CREATE OR REPLACE VIEW V_HIS_DEPT AS
SELECT
    his_dept_code,
    his_dept_name,
    pinyin_code,
    dept_type_code,
    dept_type_name,
    center_flag,
    enabled,
    update_time
FROM his_dept;

CREATE OR REPLACE VIEW V_HIS_PATIENT AS
SELECT his_patient_id, patient_name, patient_sex, patient_age, update_time
FROM his_patient;

CREATE TABLE IF NOT EXISTS his_combo_order (
    id INT PRIMARY KEY AUTO_INCREMENT,
    his_order_no VARCHAR(100) NOT NULL,
    his_order_item_no VARCHAR(100) NOT NULL,
    his_combo_code VARCHAR(100) NOT NULL,
    his_combo_name VARCHAR(255) NOT NULL,
    patient_id VARCHAR(100) NOT NULL,
    patient_name VARCHAR(150) NOT NULL,
    gender VARCHAR(20),
    age VARCHAR(30),
    age_unit VARCHAR(20),
    visit_type VARCHAR(20) NOT NULL,
    visit_no VARCHAR(100),
    outpatient_no VARCHAR(100),
    inpatient_no VARCHAR(100),
    bed_no VARCHAR(50),
    dept_code VARCHAR(100),
    dept_name VARCHAR(150),
    doctor_code VARCHAR(100),
    doctor_name VARCHAR(150),
    specimen_type_code VARCHAR(50),
    specimen_type VARCHAR(100),
    container_type VARCHAR(100),
    urgency TINYINT DEFAULT 0,
    amount DECIMAL(12,2) DEFAULT 0,
    application_time DATETIME NOT NULL,
    status VARCHAR(20) DEFAULT '1',
    charge_status VARCHAR(20) NOT NULL DEFAULT '0',
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_his_combo_order (his_order_no, his_order_item_no)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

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

INSERT INTO his_combo_order (
    his_order_no, his_order_item_no, his_combo_code, his_combo_name, patient_id, patient_name,
    gender, age, age_unit, visit_type, visit_no, outpatient_no, inpatient_no, bed_no,
    dept_code, dept_name, doctor_code, doctor_name, specimen_type_code, specimen_type,
    container_type, urgency, amount, application_time, status, charge_status, update_time
) VALUES
('PA202609200001', '1', 'HIS-COMBO-XCG', '血常规', 'HIS-P202609200001', '测试患者01', '男', '32', '岁', '门诊', 'MZ202609200001', 'MZ202609200001', NULL, NULL, 'HIS-DEPT-002', '内科', 'HIS-USER-ZHANGSAN', '张三', '1', '全血', 'EDTA抗凝管', 0, 35.00, '2026-09-20 09:10:00', '1', '1', '2026-09-20 09:10:05'),
('PA202609200001', '2', 'HIS-COMBO-GGN', '肝功能', 'HIS-P202609200001', '测试患者01', '男', '32', '岁', '门诊', 'MZ202609200001', 'MZ202609200001', NULL, NULL, 'HIS-DEPT-002', '内科', 'HIS-USER-ZHANGSAN', '张三', '2', '血清', '促凝管', 0, 120.00, '2026-09-20 09:10:00', '1', '1', '2026-09-20 09:10:05'),
('PA202609200002', '1', 'HIS-COMBO-TNB', '糖化血红蛋白', 'HIS-P202609200002', '测试患者02', '女', '28', '岁', '门诊', 'MZ202609200002', 'MZ202609200002', NULL, NULL, 'HIS-DEPT-002', '内科', 'HIS-USER-LISI', '李四', '1', '全血', 'EDTA抗凝管', 0, 68.00, '2026-09-20 09:20:00', '1', '1', '2026-09-20 09:20:03'),
('ZY202609200001', '1', 'HIS-COMBO-XZ', '血脂四项', 'HIS-P202609200003', '测试患者03', '男', '45', '岁', '住院', 'ZY202609200001', NULL, 'ZY202609200001', '12床', 'HIS-DEPT-002', '内科', 'HIS-USER-WANGWU', '王五', '2', '血清', '促凝管', 1, 80.00, '2026-09-20 09:30:00', '1', '1', '2026-09-20 09:30:04'),
('ZY202609200001', '2', 'HIS-COMBO-SGN', '肾功能', 'HIS-P202609200003', '测试患者03', '男', '45', '岁', '住院', 'ZY202609200001', NULL, 'ZY202609200001', '12床', 'HIS-DEPT-002', '内科', 'HIS-USER-WANGWU', '王五', '2', '血清', '促凝管', 0, 95.00, '2026-09-20 09:30:00', '1', '0', '2026-09-20 09:30:04'),
('ZY202609200002', '1', 'HIS-COMBO-NCG', '尿常规', 'HIS-P202609200004', '测试患者04', '女', '56', '岁', '住院', 'ZY202609200002', NULL, 'ZY202609200002', '08床', 'HIS-DEPT-005', '儿科', 'HIS-USER-LIUYI', '刘一', '3', '尿液', '尿杯', 0, 25.00, '2026-09-20 09:40:00', '1', '0', '2026-09-20 09:40:02')
ON DUPLICATE KEY UPDATE
    his_combo_code = VALUES(his_combo_code), his_combo_name = VALUES(his_combo_name),
    patient_id = VALUES(patient_id), patient_name = VALUES(patient_name), gender = VALUES(gender),
    age = VALUES(age), age_unit = VALUES(age_unit), visit_type = VALUES(visit_type),
    visit_no = VALUES(visit_no), outpatient_no = VALUES(outpatient_no), inpatient_no = VALUES(inpatient_no),
    bed_no = VALUES(bed_no), dept_code = VALUES(dept_code), dept_name = VALUES(dept_name),
    doctor_code = VALUES(doctor_code), doctor_name = VALUES(doctor_name),
    specimen_type_code = VALUES(specimen_type_code), specimen_type = VALUES(specimen_type),
    container_type = VALUES(container_type), urgency = VALUES(urgency), amount = VALUES(amount),
    application_time = VALUES(application_time), status = VALUES(status),
    charge_status = VALUES(charge_status), update_time = VALUES(update_time);

CREATE OR REPLACE VIEW V_HIS_COMBO_ORDER AS
SELECT his_order_no, his_order_item_no, his_combo_code, his_combo_name, patient_id, patient_name,
       gender, age, age_unit, visit_type, visit_no, outpatient_no, inpatient_no, bed_no,
       dept_code, dept_name, doctor_code, doctor_name, specimen_type_code, specimen_type,
       container_type, urgency, amount, application_time, status, charge_status, update_time
FROM his_combo_order
WHERE status = '1';

-- Local demo binding: this mirrors the manual HIS-code maintenance performed in 组合项目维护.
UPDATE lisdata.bgxt_xmzh_zb
SET his_xmdm = CASE zhmc
        WHEN '血常规' THEN 'HIS-COMBO-XCG'
        WHEN '肝功能' THEN 'HIS-COMBO-GGN'
        WHEN '肾功能' THEN 'HIS-COMBO-SGN'
        WHEN '血脂四项' THEN 'HIS-COMBO-XZ'
        WHEN '尿常规' THEN 'HIS-COMBO-NCG'
        WHEN '糖化血红蛋白' THEN 'HIS-COMBO-TNB'
        ELSE his_xmdm END,
    his_zhmc = CASE zhmc
        WHEN '血常规' THEN '血常规'
        WHEN '肝功能' THEN '肝功能'
        WHEN '肾功能' THEN '肾功能'
        WHEN '血脂四项' THEN '血脂四项'
        WHEN '尿常规' THEN '尿常规'
        WHEN '糖化血红蛋白' THEN '糖化血红蛋白'
        ELSE his_zhmc END
WHERE zhmc IN ('血常规', '肝功能', '肾功能', '血脂四项', '尿常规', '糖化血红蛋白')
  AND (his_xmdm IS NULL OR his_xmdm = '');
