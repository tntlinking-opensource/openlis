-- Add the doctor report page as an independently assignable role permission.
INSERT INTO sys_qxxl (dldm, parent_xldm, xldm, xlmc, bz)
VALUES ('query', 'query_report', 'query_doctor_report', '医生报告查询', 0)
ON DUPLICATE KEY UPDATE
    parent_xldm = VALUES(parent_xldm),
    xlmc = VALUES(xlmc),
    bz = VALUES(bz);

-- Preserve access for roles that already had the report query page.
INSERT IGNORE INTO sys_role_menu (role_id, menu_code)
SELECT role_id, 'query_doctor_report'
FROM sys_role_menu
WHERE menu_code = 'query_report';
