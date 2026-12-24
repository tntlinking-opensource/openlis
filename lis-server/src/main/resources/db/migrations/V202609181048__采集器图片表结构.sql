-- EH-8500 and other HL7 analyzers embed histogram images in OBX ED fields.
-- Run once against an existing database before deploying the updated server.

CREATE TABLE IF NOT EXISTS sys_cj_image (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    event_id VARCHAR(64) NOT NULL,
    cjid INT,
    brxx_id INT,
    sb_djid INT,
    sample_no VARCHAR(50),
    channel_code VARCHAR(64),
    channel_name VARCHAR(200),
    image_type VARCHAR(100),
    format VARCHAR(20),
    content_type VARCHAR(64),
    image_size INT DEFAULT 0,
    image_data LONGTEXT NOT NULL,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_sys_cj_image_event_channel (event_id, channel_code),
    KEY idx_sys_cj_image_cjid (cjid),
    KEY idx_sys_cj_image_brxx (brxx_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
