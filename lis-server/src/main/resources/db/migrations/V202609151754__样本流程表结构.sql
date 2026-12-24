-- Unified specimen process history.
-- Codes: 0 barcode printed, 1 collected, 2 sent out, 3 received,
-- 4 testing, 5 first reviewed, 6 final reviewed, 7 report printed.

CREATE TABLE IF NOT EXISTS bgxt_sample_process (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    brxx_id INT NOT NULL,
    process_code TINYINT NOT NULL,
    process_name VARCHAR(30) NOT NULL,
    operator_code VARCHAR(64),
    operator_name VARCHAR(64),
    operate_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    remark VARCHAR(500),
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_bgxt_sample_process (brxx_id, process_code),
    INDEX idx_bgxt_sample_process_time (brxx_id, operate_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- Backfill existing samples. INSERT IGNORE keeps this script safe to re-run.
INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT b.brxx_id, 0, '已打条码', b.czy, c.czyxm, COALESCE(b.bgrq, b.jyrq, NOW()), '历史数据回填'
FROM bgxt_brxx b
LEFT JOIN sys_czydm c ON CAST(b.czy AS CHAR) = CAST(c.czydm AS CHAR)
WHERE CONVERT(COALESCE(b.brxx_tmh, '') USING utf8mb4) COLLATE utf8mb4_unicode_ci <> '';

INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT b.brxx_id, 1, '已采集', COALESCE(o.collector_code, b.czy),
       COALESCE(o.collector_name, c.czyxm, b.czy), COALESCE(o.sampling_time, b.czrq, b.jyrq, NOW()), '历史数据回填'
FROM bgxt_brxx b
LEFT JOIN bgxt_outpatient_sampling o ON o.sample_id = b.brxx_id
LEFT JOIN sys_czydm c ON CAST(COALESCE(o.collector_code, b.czy) AS CHAR) = CAST(c.czydm AS CHAR)
WHERE CONVERT(COALESCE(o.collector_code, b.czy, '') USING utf8mb4) COLLATE utf8mb4_unicode_ci <> ''
   OR o.sampling_time IS NOT NULL
   OR b.czrq IS NOT NULL;

INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT r.brxx_id, 3, '已核收', r.receiver_code, r.receiver_name, COALESCE(r.receive_time, NOW()), '历史数据回填'
FROM bgxt_sample_receive_record r
WHERE COALESCE(r.canceled, 0) = 0;

INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT b.brxx_id, 4, '检验中', b.jyys, c.czyxm, COALESCE(b.jyrq, NOW()), '历史数据回填'
FROM bgxt_brxx b
LEFT JOIN sys_czydm c ON CAST(b.jyys AS CHAR) = CAST(c.czydm AS CHAR)
WHERE CONVERT(COALESCE(b.jyys, '') USING utf8mb4) COLLATE utf8mb4_unicode_ci <> '' OR b.ybzt IN (4, 5, 6);

INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT b.brxx_id, 5, '已初审', b.jyys, c.czyxm, COALESCE(b.shrq, b.jyrq, NOW()), '历史数据回填'
FROM bgxt_brxx b
LEFT JOIN sys_czydm c ON CAST(b.jyys AS CHAR) = CAST(c.czydm AS CHAR)
WHERE b.ybzt IN (5, 6);

INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT b.brxx_id, 6, '已复审', b.shys, c.czyxm, COALESCE(b.shrq, b.jyrq, NOW()), '历史数据回填'
FROM bgxt_brxx b
LEFT JOIN sys_czydm c ON CAST(b.shys AS CHAR) = CAST(c.czydm AS CHAR)
WHERE b.ybzt IN (6, 3) AND CONVERT(COALESCE(b.shys, '') USING utf8mb4) COLLATE utf8mb4_unicode_ci <> '';

INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT b.brxx_id, 7, '已打印报告', b.shys, c.czyxm, COALESCE(b.bgrq, b.shrq, NOW()), '历史数据回填'
FROM bgxt_brxx b
LEFT JOIN sys_czydm c ON CAST(b.shys AS CHAR) = CAST(c.czydm AS CHAR)
WHERE b.ybzt = 3 OR COALESCE(b.dybz, 0) = 1;
