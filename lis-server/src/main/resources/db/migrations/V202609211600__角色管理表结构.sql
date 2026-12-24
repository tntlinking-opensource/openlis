-- Role-based permission management.
-- Menu permissions are stored by sys_qxxl.xldm, button permissions by sys_mkb.mkdm.

CREATE TABLE IF NOT EXISTS sys_role (
    role_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    role_code VARCHAR(64) NOT NULL,
    role_name VARCHAR(100) NOT NULL,
    status TINYINT NOT NULL DEFAULT 1,
    remark VARCHAR(500),
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_role_code (role_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_role_menu (
    role_id BIGINT NOT NULL,
    menu_code VARCHAR(64) NOT NULL,
    PRIMARY KEY (role_id, menu_code),
    KEY idx_sys_role_menu_code (menu_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_role_module (
    role_id BIGINT NOT NULL,
    module_code INT NOT NULL,
    PRIMARY KEY (role_id, module_code),
    KEY idx_sys_role_module_code (module_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_role_button (
    role_id BIGINT NOT NULL,
    button_code VARCHAR(100) NOT NULL,
    PRIMARY KEY (role_id, button_code),
    KEY idx_sys_role_button_code (button_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS sys_czymkqx (
    id INT PRIMARY KEY AUTO_INCREMENT,
    czydm VARCHAR(50) NOT NULL,
    mkdm INT NOT NULL,
    frm_name VARCHAR(200),
    action_name VARCHAR(200),
    caption VARCHAR(200),
    UNIQUE KEY uk_czydm_mkdm (czydm, mkdm)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @role_id_column_exists = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_czydm' AND COLUMN_NAME = 'role_id'
);
SET @role_id_ddl = IF(
    @role_id_column_exists = 0,
    'ALTER TABLE sys_czydm ADD COLUMN role_id BIGINT NULL AFTER gzzdm',
    'SELECT 1'
);
PREPARE role_id_stmt FROM @role_id_ddl;
EXECUTE role_id_stmt;
DEALLOCATE PREPARE role_id_stmt;

SET @role_id_index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_czydm' AND INDEX_NAME = 'idx_sys_czydm_role'
);
SET @role_id_index_ddl = IF(
    @role_id_index_exists = 0,
    'ALTER TABLE sys_czydm ADD INDEX idx_sys_czydm_role (role_id)',
    'SELECT 1'
);
PREPARE role_id_index_stmt FROM @role_id_index_ddl;
EXECUTE role_id_index_stmt;
DEALLOCATE PREPARE role_id_index_stmt;

INSERT INTO sys_role (role_code, role_name, status, remark)
VALUES
('SYS_ADMIN', '系统管理员', 1, '系统内置管理员角色'),
('LAB_TECH', '检验技师', 1, '日常检验、结果录入和初审'),
('LAB_DOCTOR', '检验医师', 1, '报告复核和报告查看')
ON DUPLICATE KEY UPDATE role_name = VALUES(role_name), status = VALUES(status);

UPDATE sys_czydm c
JOIN sys_role r ON r.role_code = 'SYS_ADMIN'
SET c.role_id = r.role_id
WHERE c.czydm = 'admin' AND c.role_id IS NULL;
