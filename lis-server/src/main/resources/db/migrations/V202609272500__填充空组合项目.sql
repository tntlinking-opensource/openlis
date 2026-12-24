-- Fill empty HIS combo items with medically meaningful component items.

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

CREATE TEMPORARY TABLE tmp_combo_item_fill (
    zhid INT NOT NULL,
    xmid INT NOT NULL,
    xh INT NOT NULL,
    PRIMARY KEY (zhid, xmid)
) ENGINE=InnoDB;

INSERT INTO tmp_combo_item_fill (zhid, xmid, xh) VALUES
-- Blood routine and analyzer channels
(3, 1007001, 1), (3, 1007002, 2), (3, 1007003, 3), (3, 1007004, 4),
(3, 1007005, 5), (3, 1007006, 6), (3, 1007007, 7), (3, 1007008, 8),
(3, 1007010, 9), (3, 1007012, 10), (3, 1007014, 11), (3, 1007016, 12),
(3, 1007018, 13), (3, 1007009, 14), (3, 1007011, 15), (3, 1007013, 16),
(3, 1007015, 17), (3, 1007017, 18), (3, 1007098, 19), (3, 1007099, 20),
(3, 1007100, 21), (3, 1007101, 22), (3, 1007102, 23), (3, 1007103, 24),
(3, 1007104, 25), (3, 1007105, 26), (3, 1007106, 27), (3, 1007107, 28),
(3, 1007053, 29),
-- Urine routine
(4, 3584115, 1), (4, 3584116, 2), (4, 3584117, 3), (4, 3584118, 4),
(4, 3584119, 5), (4, 3584120, 6), (4, 3584121, 7), (4, 3584122, 8),
(4, 3584123, 9), (4, 3584124, 10), (4, 3584125, 11),
-- Single and special combos
(29, 101, 1),
(35, 1042089, 1), (35, 1042090, 2), (35, 1042091, 3), (35, 1042092, 4),
(35, 3587155, 5), (35, 1042094, 6), (35, 1042095, 7), (35, 3587153, 8),
(35, 3587152, 9), (35, 3587154, 10), (35, 3587151, 11),
(38, 115, 1),
(40, 161, 1),
(41, 81, 1),
(42, 75, 1),
(43, 68, 1),
(44, 159, 1),
(45, 2725, 1), (45, 2726, 2), (45, 2727, 3), (45, 2728, 4),
(46, 17, 1), (46, 2734, 2), (46, 2733, 3), (46, 2735, 4),
(47, 110, 1),
(48, 160, 1),
(49, 89, 1),
(50, 73, 1),
(51, 50, 1),
(52, 121, 1),
(53, 162, 1),
(54, 163, 1),
(55, 48, 1), (55, 3587140, 2), (55, 3587141, 3), (55, 3587142, 4),
(55, 2731, 5), (55, 49, 6), (55, 2732, 7),
(56, 76, 1);

INSERT INTO bgxt_xmzh_mx (zhid, xmdm, xmzwmc, xmdw, xh, xmid, sb_djid)
SELECT f.zhid,
       j.xmdm,
       j.xmzwmc,
       j.xmdw,
       f.xh,
       j.xmid,
       (SELECT MIN(d.sb_djid) FROM sys_cjdzb d WHERE d.xmid = j.xmid)
FROM tmp_combo_item_fill f
JOIN sys_jyxm_full j ON j.xmid = f.xmid
WHERE NOT EXISTS (
    SELECT 1
    FROM bgxt_xmzh_mx mx
    WHERE mx.zhid = f.zhid
      AND mx.xmid = f.xmid
);

DROP TEMPORARY TABLE IF EXISTS tmp_combo_item_fill;
