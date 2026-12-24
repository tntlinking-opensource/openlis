-- The manual instrument contains two different LIS items with the same raw
-- channel COLOR. Restore the microscopy item to its canonical MIC_COLOR code
-- before enforcing uniqueness for each instrument's parsing channel.

UPDATE sys_cjdzb d
JOIN sys_jyxm_full jf ON jf.xmid = d.xmid
SET d.xmdm = jf.xmdm,
    d.jstdz = CASE
        WHEN d.jstdz IS NULL OR TRIM(d.jstdz) = '' OR UPPER(TRIM(d.jstdz)) = 'COLOR'
            THEN jf.xmdm
        ELSE d.jstdz
    END,
    d.xdtd = CASE
        WHEN d.xdtd IS NULL OR TRIM(d.xdtd) = '' OR UPPER(TRIM(d.xdtd)) = 'COLOR'
            THEN jf.xmdm
        ELSE d.xdtd
    END
WHERE d.sb_djid = (
        SELECT sb_djid FROM sys_sbdjb
        WHERE UPPER(TRIM(yqdzbm)) = 'SGYQ'
        ORDER BY sb_djid LIMIT 1
      )
  AND d.xmid = 3587160
  AND jf.xmdm = 'MIC_COLOR';

SET @index_exists = (
    SELECT COUNT(*) FROM information_schema.STATISTICS
    WHERE TABLE_SCHEMA = DATABASE()
      AND TABLE_NAME = 'sys_cjdzb'
      AND INDEX_NAME = 'uk_sys_cjdzb_instrument_channel'
);
SET @ddl = IF(@index_exists = 0,
    'ALTER TABLE sys_cjdzb ADD UNIQUE KEY uk_sys_cjdzb_instrument_channel (sb_djid, jstdz)',
    'SELECT 1');
PREPARE stmt FROM @ddl;
EXECUTE stmt;
DEALLOCATE PREPARE stmt;
