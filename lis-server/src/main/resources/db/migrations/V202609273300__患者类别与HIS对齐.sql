-- Align patient category labels with HIS visit_type values.

SET NAMES utf8mb4;

INSERT INTO sys_brlb (bm, bmsm, pym, xh, tybz) VALUES
(1, '门诊', 'mz', 1, 0),
(2, '住院', 'zy', 2, 0),
(3, '体检', 'tj', 3, 0),
(4, '其他', 'qt', 4, 0),
(5, '科研', 'ky', 5, 0)
ON DUPLICATE KEY UPDATE
    bmsm = VALUES(bmsm),
    pym = VALUES(pym),
    xh = VALUES(xh),
    tybz = VALUES(tybz);
