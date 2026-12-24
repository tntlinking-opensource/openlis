-- A5 双列报告模板：支持一个报告模板绑定多台仪器。
-- 保留 sys_report_template.sb_djid 作为旧逻辑兼容字段，新逻辑以关联表为准。

-- Ensure the template table has the columns used by the A5 designer and renderer.
SET @has_html_content = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_report_template' AND COLUMN_NAME = 'html_content'
);
SET @add_html_content = IF(@has_html_content = 0,
    'ALTER TABLE sys_report_template ADD COLUMN html_content LONGTEXT NULL',
    'SELECT 1');
PREPARE stmt_html_content FROM @add_html_content;
EXECUTE stmt_html_content;
DEALLOCATE PREPARE stmt_html_content;

SET @has_bbzl = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_report_template' AND COLUMN_NAME = 'bbzl'
);
SET @add_bbzl = IF(@has_bbzl = 0,
    'ALTER TABLE sys_report_template ADD COLUMN bbzl VARCHAR(50) NULL',
    'SELECT 1');
PREPARE stmt_bbzl FROM @add_bbzl;
EXECUTE stmt_bbzl;
DEALLOCATE PREPARE stmt_bbzl;

SET @has_sb_djid = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_report_template' AND COLUMN_NAME = 'sb_djid'
);
SET @add_sb_djid = IF(@has_sb_djid = 0,
    'ALTER TABLE sys_report_template ADD COLUMN sb_djid INT NULL',
    'SELECT 1');
PREPARE stmt_sb_djid FROM @add_sb_djid;
EXECUTE stmt_sb_djid;
DEALLOCATE PREPARE stmt_sb_djid;

SET @has_bgbh = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_report_template' AND COLUMN_NAME = 'bgbh'
);
SET @add_bgbh = IF(@has_bgbh = 0,
    'ALTER TABLE sys_report_template ADD COLUMN bgbh VARCHAR(50) NULL',
    'SELECT 1');
PREPARE stmt_bgbh FROM @add_bgbh;
EXECUTE stmt_bgbh;
DEALLOCATE PREPARE stmt_bgbh;

SET @has_bgmc = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'sys_report_template' AND COLUMN_NAME = 'bgmc'
);
SET @add_bgmc = IF(@has_bgmc = 0,
    'ALTER TABLE sys_report_template ADD COLUMN bgmc VARCHAR(100) NULL',
    'SELECT 1');
PREPARE stmt_bgmc FROM @add_bgmc;
EXECUTE stmt_bgmc;
DEALLOCATE PREPARE stmt_bgmc;
CREATE TABLE IF NOT EXISTS sys_report_template_instrument (
    template_id INT NOT NULL,
    sb_djid INT NOT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (template_id, sb_djid),
    KEY idx_report_template_instrument_sb (sb_djid)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

SET @has_legacy_sb_djid = (
    SELECT COUNT(*) FROM information_schema.COLUMNS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_report_template'
      AND COLUMN_NAME = 'sb_djid'
);

SET @backfill_sql = IF(
    @has_legacy_sb_djid > 0,
    'INSERT IGNORE INTO sys_report_template_instrument (template_id, sb_djid) SELECT template_id, sb_djid FROM sys_report_template WHERE sb_djid IS NOT NULL',
    'SELECT 1'
);

PREPARE backfill_stmt FROM @backfill_sql;
EXECUTE backfill_stmt;
DEALLOCATE PREPARE backfill_stmt;
