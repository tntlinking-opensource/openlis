-- Patient application permission is reserved for the super administrator initially.
INSERT INTO sys_qxxl (dldm, parent_xldm, xldm, xlmc, bz)
VALUES ('sample', NULL, 'patient_application', '患者申请单', 0)
ON DUPLICATE KEY UPDATE
    xlmc = VALUES(xlmc),
    bz = VALUES(bz);

-- Remove this permission from all normal roles; SYS_ADMIN is granted by glybz.
DELETE rm
FROM sys_role_menu rm
JOIN sys_role r ON r.role_id = rm.role_id
WHERE rm.menu_code = 'patient_application'
  AND r.role_code <> 'SYS_ADMIN';
