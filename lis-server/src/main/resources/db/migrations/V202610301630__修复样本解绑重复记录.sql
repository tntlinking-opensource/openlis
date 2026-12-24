-- 修复解绑后同时保留患者样本和空患者副本的问题。
-- 原始仪器数据仍保留在 sys_cjysz_zb/sys_cjysz_mx，通过 sys_cj_event 显示为未绑定样本。

DROP TEMPORARY TABLE IF EXISTS tmp_unbind_duplicate_brxx;
CREATE TEMPORARY TABLE tmp_unbind_duplicate_brxx (
    brxx_id INT PRIMARY KEY
) ENGINE=InnoDB;

INSERT IGNORE INTO tmp_unbind_duplicate_brxx (brxx_id)
SELECT empty_sample.brxx_id
FROM bgxt_brxx empty_sample
WHERE (empty_sample.brxm IS NULL OR TRIM(empty_sample.brxm) = '')
  AND NOT EXISTS (
      SELECT 1
      FROM sys_cj_event event_row
      WHERE event_row.brxx_id = empty_sample.brxx_id
  )
  AND (
      EXISTS (
          SELECT 1
          FROM bgxt_brxx patient_sample
          WHERE patient_sample.brxx_id <> empty_sample.brxx_id
            AND patient_sample.brxm IS NOT NULL
            AND TRIM(patient_sample.brxm) <> ''
            AND patient_sample.syh = empty_sample.syh
            AND (
                (empty_sample.sb_djid IS NOT NULL AND patient_sample.sb_djid = empty_sample.sb_djid)
                OR (
                    empty_sample.sb_djid IS NOT NULL
                    AND EXISTS (
                        SELECT 1
                        FROM bgxt_sample_instrument_route route
                        WHERE route.brxx_id = patient_sample.brxx_id
                          AND route.sb_djid = empty_sample.sb_djid
                    )
                )
            )
      )
      OR EXISTS (
          SELECT 1
          FROM bgxt_jyjg empty_result
          JOIN bgxt_jyjg patient_result ON patient_result.xmdm = empty_result.xmdm
          JOIN bgxt_brxx patient_sample ON patient_sample.brxx_id = patient_result.brxx_id
          WHERE empty_result.brxx_id = empty_sample.brxx_id
            AND patient_sample.brxm IS NOT NULL
            AND TRIM(patient_sample.brxm) <> ''
            AND patient_sample.syh = empty_sample.syh
      )
  );

DELETE result_row
FROM bgxt_jyjg result_row
JOIN tmp_unbind_duplicate_brxx duplicate_row ON duplicate_row.brxx_id = result_row.brxx_id;

DELETE combo_row
FROM bgxt_his_xm combo_row
JOIN tmp_unbind_duplicate_brxx duplicate_row ON duplicate_row.brxx_id = combo_row.brxx_id;

DELETE process_row
FROM bgxt_sample_process process_row
JOIN tmp_unbind_duplicate_brxx duplicate_row ON duplicate_row.brxx_id = process_row.brxx_id;

DELETE route_row
FROM bgxt_sample_instrument_route route_row
JOIN tmp_unbind_duplicate_brxx duplicate_row ON duplicate_row.brxx_id = route_row.brxx_id;

DELETE receive_row
FROM bgxt_sample_receive_record receive_row
JOIN tmp_unbind_duplicate_brxx duplicate_row ON duplicate_row.brxx_id = receive_row.brxx_id;

DELETE sample_row
FROM bgxt_brxx sample_row
JOIN tmp_unbind_duplicate_brxx duplicate_row ON duplicate_row.brxx_id = sample_row.brxx_id;

DROP TEMPORARY TABLE IF EXISTS tmp_unbind_duplicate_brxx;

-- 未绑定采集数据的展示样本号保留在事件表，原始主表不再保留样本号，避免下一批数据自动回绑。
UPDATE sys_cj_event event_row
LEFT JOIN sys_cjysz_zb raw_master ON raw_master.cjid = event_row.cjid
SET event_row.sample_no = COALESCE(
        NULLIF(event_row.sample_no, ''),
        NULLIF(raw_master.sample_no, ''),
        CAST(NULLIF(raw_master.syh, 0) AS CHAR)
    )
WHERE event_row.brxx_id IS NULL
  AND event_row.status = 'UNBOUND'
  AND (event_row.sample_no IS NULL OR TRIM(event_row.sample_no) = '');

UPDATE sys_cjysz_zb raw_master
JOIN sys_cj_event event_row ON event_row.cjid = raw_master.cjid
SET raw_master.sample_no = NULL,
    raw_master.brxm = NULL
WHERE event_row.brxx_id IS NULL
  AND event_row.status = 'UNBOUND';
