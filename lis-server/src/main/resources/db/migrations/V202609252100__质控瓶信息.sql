-- 质控瓶信息：按质控品维护每一瓶的批次、开瓶日期、失效日期和启停状态

CREATE TABLE IF NOT EXISTS qc_bottle (
    bottle_id INT PRIMARY KEY AUTO_INCREMENT,
    zkpid INT NOT NULL,
    sb_djid INT NULL,
    qc_batch VARCHAR(50) NOT NULL,
    qc_level VARCHAR(50) NULL,
    bottle_no VARCHAR(50) NULL,
    open_date DATE NULL,
    expiry_date DATE NULL,
    reagent_id INT NULL,
    reagent_batch VARCHAR(50) NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ACTIVE/STOPPED/EXPIRED',
    activate_time DATETIME NULL,
    stop_time DATETIME NULL,
    operator_id VARCHAR(50) NULL,
    operator_name VARCHAR(100) NULL,
    remark VARCHAR(500) NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_qc_bottle_product (zkpid, status),
    INDEX idx_qc_bottle_batch (zkpid, qc_batch),
    INDEX idx_qc_bottle_expiry (expiry_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控瓶信息';

CREATE TABLE IF NOT EXISTS qc_bottle_item (
    item_id INT PRIMARY KEY AUTO_INCREMENT,
    bottle_id INT NOT NULL,
    zkxmid INT NOT NULL,
    target_bz VARCHAR(30) NULL,
    target_bzc VARCHAR(30) NULL,
    zkdz VARCHAR(30) NULL,
    zkgz VARCHAR(30) NULL,
    batch_mean VARCHAR(30) NULL,
    batch_sd VARCHAR(30) NULL,
    remark VARCHAR(500) NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_qc_bottle_item_bottle (bottle_id),
    INDEX idx_qc_bottle_item_project (zkxmid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控瓶项目靶值';

SET @qc_version_bottle_column = (
  SELECT IF(COUNT(*) = 0,
            'ALTER TABLE qc_lot_version ADD COLUMN bottle_id INT NULL COMMENT ''质控瓶ID'' AFTER change_id',
            'SELECT 1')
  FROM information_schema.COLUMNS
  WHERE TABLE_SCHEMA = DATABASE()
    AND TABLE_NAME = 'qc_lot_version'
    AND COLUMN_NAME = 'bottle_id'
);
PREPARE qc_version_bottle_stmt FROM @qc_version_bottle_column;
EXECUTE qc_version_bottle_stmt;
DEALLOCATE PREPARE qc_version_bottle_stmt;
