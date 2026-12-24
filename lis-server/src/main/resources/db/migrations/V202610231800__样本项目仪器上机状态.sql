-- 同一标本的不同组合项目允许分别上机到不同仪器。
CREATE TABLE IF NOT EXISTS bgxt_sample_instrument_route (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    brxx_id INT NOT NULL,
    project_key VARCHAR(64) NOT NULL,
    project_type VARCHAR(16) NOT NULL,
    project_id INT NOT NULL,
    project_name VARCHAR(200) NOT NULL,
    sb_djid INT,
    instrument_name VARCHAR(100),
    instrument_sample_no VARCHAR(64),
    route_status VARCHAR(20) NOT NULL,
    message VARCHAR(500),
    operator_code VARCHAR(64),
    operator_name VARCHAR(100),
    load_time DATETIME,
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sample_instrument_project (brxx_id, project_key),
    INDEX idx_sample_instrument_brxx (brxx_id),
    INDEX idx_sample_instrument_device (sb_djid),
    INDEX idx_sample_instrument_status (route_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
