-- Keep patient category labels aligned with bgxt_brxx.brlb and UI filters.

SET NAMES utf8mb4;

INSERT INTO sys_brlb (bm, bmsm, pym, xh, tybz) VALUES
(1, '门诊病人', 'mzbr', 1, 0),
(2, '住院病人', 'zybr', 2, 0),
(3, '体检人员', 'tjry', 3, 0),
(4, '其他病人', 'qtbr', 4, 0),
(5, '科研人员', 'kyry', 5, 0)
ON DUPLICATE KEY UPDATE
    bmsm = VALUES(bmsm),
    pym = VALUES(pym),
    xh = VALUES(xh),
    tybz = VALUES(tybz);
