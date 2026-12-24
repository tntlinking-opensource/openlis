-- 为历史拒收样本补录标本进程，保证标本进程可以展示“已拒收”。
-- 同一标本存在多条拒收记录时，以最新一条记录的时间和操作人作为拒收节点。

INSERT IGNORE INTO bgxt_sample_process
  (brxx_id, process_code, process_name, operator_code, operator_name, operate_time, remark)
SELECT r.brxx_id,
       9,
       '已拒收',
       r.operator_code,
       COALESCE(NULLIF(r.operator_name, ''), c.czyxm, r.operator_code),
       COALESCE(r.create_time, NOW()),
       COALESCE(NULLIF(r.error_reason, ''), '历史拒收数据回填')
FROM bgxt_sample_reject r
JOIN (
  SELECT brxx_id, MAX(id) AS latest_id
  FROM bgxt_sample_reject
  WHERE brxx_id IS NOT NULL
  GROUP BY brxx_id
) latest ON latest.latest_id = r.id
LEFT JOIN sys_czydm c
  ON CONVERT(r.operator_code USING utf8mb4) COLLATE utf8mb4_unicode_ci
   = CONVERT(c.czydm USING utf8mb4) COLLATE utf8mb4_unicode_ci;
