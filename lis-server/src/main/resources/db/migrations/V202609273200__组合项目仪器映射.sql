-- Map every existing combo to its medical instrument(s).

SET NAMES utf8mb4;
SET SESSION sql_safe_updates = 0;

CREATE TEMPORARY TABLE tmp_combo_instrument (
    zhid INT NOT NULL,
    sb_djid INT NOT NULL,
    zhsx INT NOT NULL,
    zybz TINYINT NOT NULL DEFAULT 0,
    PRIMARY KEY (zhid, sb_djid)
) ENGINE=InnoDB;

INSERT INTO tmp_combo_instrument (zhid, sb_djid, zhsx, zybz) VALUES
(3, 7, 1, 1),
(4, 2584, 1, 1),
(4, 2588, 2, 0),
(10, 2585, 1, 1),
(26, 2585, 1, 1),
(27, 2588, 1, 1),
(28, 2588, 1, 1),
(29, 2585, 1, 1),
(30, 8, 1, 1),
(31, 2588, 1, 1),
(32, 2587, 1, 1),
(33, 2585, 1, 1),
(34, 2588, 1, 1),
(35, 2588, 1, 1),
(36, 2585, 1, 1),
(37, 8, 1, 1),
(37, 2588, 2, 0),
(38, 2588, 1, 1),
(39, 2586, 1, 1),
(40, 8, 1, 1),
(41, 8, 1, 1),
(42, 2585, 1, 1),
(43, 2585, 1, 1),
(44, 8, 1, 1),
(45, 2586, 1, 1),
(46, 2588, 1, 1),
(47, 8, 1, 1),
(48, 8, 1, 1),
(49, 2588, 1, 1),
(50, 8, 1, 1),
(51, 2587, 1, 1),
(52, 8, 1, 1),
(53, 2587, 1, 1),
(54, 2587, 1, 1),
(55, 2587, 1, 1),
(56, 2585, 1, 1);

DELETE FROM bgxt_yqxmzh
WHERE zhid IN (SELECT DISTINCT zhid FROM tmp_combo_instrument);

INSERT INTO bgxt_yqxmzh (sb_djid, zhid, zhsx, zybz)
SELECT sb_djid, zhid, zhsx, zybz
FROM tmp_combo_instrument
ORDER BY zhid, zhsx, sb_djid;

UPDATE bgxt_xmzh_mx mx
JOIN tmp_combo_instrument ci
  ON ci.zhid = mx.zhid
 AND ci.zybz = 1
SET mx.sb_djid = ci.sb_djid
WHERE mx.sb_djid IS NULL;

DROP TEMPORARY TABLE IF EXISTS tmp_combo_instrument;
