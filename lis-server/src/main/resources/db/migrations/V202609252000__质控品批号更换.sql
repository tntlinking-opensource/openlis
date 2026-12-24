-- 质控品/试剂换批管理：换批单、项目比对明细、批号版本及结果快照

CREATE TABLE IF NOT EXISTS qc_lot_change (
    change_id INT PRIMARY KEY AUTO_INCREMENT,
    change_no VARCHAR(40) NOT NULL,
    change_type VARCHAR(40) NOT NULL COMMENT 'SAME_QC_LOT/NEW_QC_LOT/SAME_REAGENT_LOT/NEW_REAGENT_LOT',
    zkpid INT NOT NULL,
    sb_djid INT NULL,
    old_qc_batch VARCHAR(50) NULL,
    new_qc_batch VARCHAR(50) NOT NULL,
    old_qc_level VARCHAR(50) NULL,
    new_qc_level VARCHAR(50) NULL,
    old_qc_qyrq DATE NULL,
    new_qc_qyrq DATE NULL,
    old_qc_sxrq DATE NULL,
    new_qc_sxrq DATE NULL,
    old_bottle_no VARCHAR(50) NULL,
    new_bottle_no VARCHAR(50) NULL,
    old_reagent_id INT NULL,
    new_reagent_id INT NULL,
    old_reagent_batch VARCHAR(50) NULL,
    new_reagent_batch VARCHAR(50) NULL,
    change_reason VARCHAR(200) NULL,
    change_reason_desc VARCHAR(500) NULL,
    plan_time DATETIME NULL,
    change_time DATETIME NULL,
    operator_id VARCHAR(50) NULL,
    operator_name VARCHAR(100) NULL,
    reviewer_id VARCHAR(50) NULL,
    reviewer_name VARCHAR(100) NULL,
    review_time DATETIME NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'DRAFT',
    conclusion VARCHAR(30) NULL,
    conclusion_remark VARCHAR(500) NULL,
    attachment_url VARCHAR(500) NULL,
    remark VARCHAR(500) NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_qc_lot_change_no (change_no),
    INDEX idx_qc_lot_change_status (status),
    INDEX idx_qc_lot_change_product (zkpid, sb_djid),
    INDEX idx_qc_lot_change_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控品/试剂换批单';

CREATE TABLE IF NOT EXISTS qc_lot_change_item (
    item_id INT PRIMARY KEY AUTO_INCREMENT,
    change_id INT NOT NULL,
    zkxmid INT NOT NULL,
    qc_level VARCHAR(50) NULL,
    old_target_bz VARCHAR(30) NULL,
    old_target_bzc VARCHAR(30) NULL,
    new_target_bz VARCHAR(30) NULL,
    new_target_bzc VARCHAR(30) NULL,
    old_zkdz VARCHAR(30) NULL,
    old_zkgz VARCHAR(30) NULL,
    new_zkdz VARCHAR(30) NULL,
    new_zkgz VARCHAR(30) NULL,
    old_batch_mean VARCHAR(30) NULL,
    old_batch_sd VARCHAR(30) NULL,
    new_batch_mean VARCHAR(30) NULL,
    new_batch_sd VARCHAR(30) NULL,
    bias_value VARCHAR(30) NULL,
    allowed_bias VARCHAR(30) NULL,
    pass_flag TINYINT NULL,
    remark VARCHAR(500) NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_qc_lot_change_item_change (change_id),
    INDEX idx_qc_lot_change_item_project (zkxmid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='换批项目比对明细';

CREATE TABLE IF NOT EXISTS qc_lot_version (
    lot_version_id INT PRIMARY KEY AUTO_INCREMENT,
    zkpid INT NOT NULL,
    sb_djid INT NULL,
    zkxmid INT NOT NULL,
    qc_batch VARCHAR(50) NOT NULL,
    qc_level VARCHAR(50) NULL,
    reagent_id INT NULL,
    reagent_batch VARCHAR(50) NULL,
    bottle_no VARCHAR(50) NULL,
    target_bz VARCHAR(30) NULL,
    target_bzc VARCHAR(30) NULL,
    zkdz VARCHAR(30) NULL,
    zkgz VARCHAR(30) NULL,
    effective_from DATETIME NOT NULL,
    effective_to DATETIME NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'ACTIVE' COMMENT 'PENDING/ACTIVE/CLOSED/REJECTED',
    change_id INT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_qc_lot_version_project (zkxmid, status, effective_from),
    INDEX idx_qc_lot_version_product (zkpid, sb_djid),
    INDEX idx_qc_lot_version_change (change_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='质控品批号版本';

SET @qc_result_columns_sql = (
  SELECT CONCAT('ALTER TABLE zk_nyzkjg ', GROUP_CONCAT(CONCAT('ADD COLUMN ', f.column_name, ' ', f.column_def) SEPARATOR ', '))
  FROM (
    SELECT 'lot_version_id' AS column_name, 'INT NULL COMMENT ''换批版本ID''' AS column_def
    UNION ALL SELECT 'qc_batch', 'VARCHAR(50) NULL COMMENT ''结果录入时质控品批号'''
    UNION ALL SELECT 'qc_level', 'VARCHAR(50) NULL COMMENT ''质控水平'''
    UNION ALL SELECT 'reagent_batch', 'VARCHAR(50) NULL COMMENT ''结果录入时试剂批号'''
    UNION ALL SELECT 'target_bz_snapshot', 'VARCHAR(30) NULL COMMENT ''靶值快照'''
    UNION ALL SELECT 'target_bzc_snapshot', 'VARCHAR(30) NULL COMMENT ''标准差快照'''
    UNION ALL SELECT 'zkdz_snapshot', 'VARCHAR(30) NULL COMMENT ''在控低值快照'''
    UNION ALL SELECT 'zkgz_snapshot', 'VARCHAR(30) NULL COMMENT ''在控高值快照'''
  ) f
  LEFT JOIN information_schema.COLUMNS c
    ON c.TABLE_SCHEMA = DATABASE()
   AND c.TABLE_NAME = 'zk_nyzkjg'
   AND c.COLUMN_NAME = f.column_name
  WHERE c.COLUMN_NAME IS NULL
);
SET @qc_result_columns_sql = IFNULL(@qc_result_columns_sql, 'SELECT 1');
PREPARE qc_result_columns_stmt FROM @qc_result_columns_sql;
EXECUTE qc_result_columns_stmt;
DEALLOCATE PREPARE qc_result_columns_stmt;

