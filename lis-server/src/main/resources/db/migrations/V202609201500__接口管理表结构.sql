-- HIS 接口管理与同步镜像表
CREATE TABLE IF NOT EXISTS lis_interface_datasource (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_name VARCHAR(100) NOT NULL,
    db_type VARCHAR(30) DEFAULT 'SQLSERVER',
    host VARCHAR(255),
    port INT,
    instance_name VARCHAR(100),
    database_name VARCHAR(100),
    username VARCHAR(100),
    password VARCHAR(255),
    timeout_seconds INT DEFAULT 10,
    combo_view_name VARCHAR(150) DEFAULT 'V_HIS_COMBO_PROJECT',
    item_view_name VARCHAR(150) DEFAULT 'V_HIS_ITEM_PROJECT',
    user_view_name VARCHAR(150) DEFAULT 'V_HIS_USER',
    dept_view_name VARCHAR(150) DEFAULT 'V_HIS_DEPT',
    patient_view_name VARCHAR(150) DEFAULT 'V_HIS_PATIENT',
    enabled TINYINT DEFAULT 1,
    last_test_status VARCHAR(20),
    last_test_message VARCHAR(500),
    last_test_time DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_combo (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    his_combo_code VARCHAR(100) NOT NULL,
    his_combo_name VARCHAR(255),
    amount DECIMAL(12,2) NOT NULL DEFAULT 0,
    source_update_time DATETIME,
    sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    extra_json TEXT,
    UNIQUE KEY uk_interface_combo (source_id, his_combo_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    his_item_code VARCHAR(100) NOT NULL,
    his_item_name VARCHAR(255),
    his_combo_code VARCHAR(100),
    unit VARCHAR(60),
    source_update_time DATETIME,
    sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    extra_json TEXT,
    UNIQUE KEY uk_interface_item (source_id, his_item_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    his_user_code VARCHAR(100) NOT NULL,
    user_account VARCHAR(50),
    his_user_name VARCHAR(150),
    his_dept_code VARCHAR(100),
    his_dept_name VARCHAR(150),
    pinyin_code VARCHAR(50),
    title_code VARCHAR(20),
    workgroup_code VARCHAR(20),
    id_card_no VARCHAR(32),
    doctor_flag TINYINT DEFAULT 0,
    operator_flag TINYINT DEFAULT 0,
    enabled TINYINT DEFAULT 1,
    source_update_time DATETIME,
    sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    extra_json TEXT,
    UNIQUE KEY uk_interface_user (source_id, his_user_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_dept (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    his_dept_code VARCHAR(100) NOT NULL,
    his_dept_name VARCHAR(150),
    pinyin_code VARCHAR(50),
    dept_type_code VARCHAR(20),
    dept_type_name VARCHAR(50),
    center_flag TINYINT DEFAULT 0,
    enabled TINYINT DEFAULT 1,
    source_update_time DATETIME,
    sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    extra_json TEXT,
    UNIQUE KEY uk_interface_dept (source_id, his_dept_code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_patient (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    source_id BIGINT NOT NULL,
    his_patient_id VARCHAR(100) NOT NULL,
    patient_name VARCHAR(150),
    patient_sex VARCHAR(20),
    patient_age VARCHAR(30),
    source_update_time DATETIME,
    sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    extra_json TEXT,
    UNIQUE KEY uk_interface_patient (source_id, his_patient_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_task (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_name VARCHAR(120) NOT NULL,
    source_id BIGINT NOT NULL,
    sync_type VARCHAR(30) NOT NULL,
    cron_expression VARCHAR(120) NOT NULL,
    start_time DATETIME,
    end_time DATETIME,
    enabled TINYINT DEFAULT 1,
    timeout_seconds INT DEFAULT 60,
    last_run_time DATETIME,
    last_status VARCHAR(20),
    last_message VARCHAR(1000),
    last_sync_time DATETIME,
    next_run_time DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_interface_task_name (task_name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_task_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_id BIGINT,
    task_name VARCHAR(120),
    source_id BIGINT,
    sync_type VARCHAR(30),
    trigger_type VARCHAR(20),
    start_time DATETIME NOT NULL,
    end_time DATETIME,
    duration_ms BIGINT,
    status VARCHAR(20),
    total_count INT DEFAULT 0,
    insert_count INT DEFAULT 0,
    update_count INT DEFAULT 0,
    skip_count INT DEFAULT 0,
    fail_count INT DEFAULT 0,
    message VARCHAR(1000),
    INDEX idx_interface_task_log_time (start_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS lis_interface_sync_log (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    task_log_id BIGINT,
    task_id BIGINT,
    source_id BIGINT,
    sync_type VARCHAR(30),
    data_key VARCHAR(150),
    operation_type VARCHAR(20),
    status VARCHAR(20),
    message VARCHAR(1000),
    data_json TEXT,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_interface_sync_log_time (created_at),
    INDEX idx_interface_sync_log_type (sync_type, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
