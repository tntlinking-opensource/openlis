-- Auto-instrument routing fixes:
-- 1. Keep a primary instrument when no explicit primary was configured.
-- 2. Put newly received samples into the instrument queue for the processing date.

UPDATE bgxt_yqxmzh y
JOIN (
    SELECT zhid, MIN(sb_djid) AS sb_djid
    FROM bgxt_yqxmzh
    GROUP BY zhid
    HAVING SUM(CASE WHEN COALESCE(zybz, 0) = 1 THEN 1 ELSE 0 END) = 0
) d ON d.zhid = y.zhid AND d.sb_djid = y.sb_djid
SET y.zybz = 1;

UPDATE sys_cjdzb d
JOIN (
    SELECT xmid, MIN(sb_djid) AS sb_djid
    FROM sys_cjdzb
    GROUP BY xmid
    HAVING SUM(CASE WHEN COALESCE(zybz, 0) = 1 THEN 1 ELSE 0 END) = 0
) p ON p.xmid = d.xmid AND p.sb_djid = d.sb_djid
SET d.zybz = 1;

UPDATE bgxt_brxx b
JOIN bgxt_sample_receive_record r
  ON r.brxx_id = b.brxx_id
 AND COALESCE(r.canceled, 0) = 0
SET b.jyrq = r.receive_time
WHERE b.sb_djid IS NOT NULL
  AND b.ybzt IN (4, 5, 6)
  AND DATE(b.jyrq) <> DATE(r.receive_time);
