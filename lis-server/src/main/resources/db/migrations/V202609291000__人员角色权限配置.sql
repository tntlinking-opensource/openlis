-- Configure role permissions for all staff using HIS department identity.
SET NAMES utf8mb4;

INSERT INTO sys_qxxl (dldm, parent_xldm, xldm, xlmc, bz)
VALUES
    ('sample', NULL, 'sample_outpatient_sampling', '门诊采样', 0),
    ('sample', NULL, 'sample_inpatient_sampling', '住院采样', 0)
ON DUPLICATE KEY UPDATE
    xlmc = VALUES(xlmc),
    bz = VALUES(bz);

INSERT INTO sys_role (role_code, role_name, status, remark)
VALUES ('NURSE_STATION', '护士站', 1, '门诊采样、住院采样及医生报告查询')
ON DUPLICATE KEY UPDATE
    role_name = VALUES(role_name),
    status = VALUES(status),
    remark = VALUES(remark);

INSERT INTO sys_role (role_code, role_name, status, remark)
VALUES ('LAB_DEPARTMENT', '检验科', 1, '检验工作站、样本核收、质控和检验项目设置')
ON DUPLICATE KEY UPDATE
    role_name = VALUES(role_name),
    status = VALUES(status),
    remark = VALUES(remark);

SET @nurse_role_id = (SELECT role_id FROM sys_role WHERE role_code = 'NURSE_STATION' LIMIT 1);
SET @lab_role_id = (SELECT role_id FROM sys_role WHERE role_code = 'LAB_DEPARTMENT' LIMIT 1);

-- Keep existing common workstation permissions, then append nurse-specific collection permissions.
INSERT IGNORE INTO sys_role_menu (role_id, menu_code)
SELECT @nurse_role_id, menu_code
FROM sys_role_menu
WHERE role_id = 2;

INSERT IGNORE INTO sys_role_menu (role_id, menu_code)
VALUES
    (@nurse_role_id, 'sample_outpatient_sampling'),
    (@nurse_role_id, 'sample_inpatient_sampling'),
    (@nurse_role_id, 'query_doctor_report');

-- Keep common workstation permissions and explicitly add laboratory settings.
INSERT IGNORE INTO sys_role_menu (role_id, menu_code)
SELECT @lab_role_id, menu_code
FROM sys_role_menu
WHERE role_id = 2;

INSERT IGNORE INTO sys_role_menu (role_id, menu_code)
VALUES
    (@lab_role_id, 'sample_entry'),
    (@lab_role_id, 'sample_receive'),
    (@lab_role_id, 'qc_management'),
    (@lab_role_id, 'qc_data'),
    (@lab_role_id, 'qc_evaluation'),
    (@lab_role_id, 'basic_lab_item'),
    (@lab_role_id, 'query_doctor_report');

-- Every active role can open the doctor report page.
INSERT IGNORE INTO sys_role_menu (role_id, menu_code)
SELECT role_id, 'query_doctor_report'
FROM sys_role
WHERE status = 1;

-- Department mapping: 0506 nurse station, 0405 laboratory.
UPDATE sys_czydm SET role_id = @nurse_role_id WHERE ksdm = '0506';
UPDATE sys_czydm SET role_id = @lab_role_id WHERE ksdm = '0405';

-- Any staff without a role receives the doctor role so they can view doctor reports.
UPDATE sys_czydm SET role_id = 5 WHERE role_id IS NULL;
