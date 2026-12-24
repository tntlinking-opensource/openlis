UPDATE sys_cj_image
SET channel_name = CASE channel_code
    WHEN '12003' THEN '白细胞直方图'
    WHEN '12053' THEN '红细胞直方图'
    WHEN '12103' THEN '血小板直方图'
    ELSE channel_name
END
WHERE channel_code IN ('12003', '12053', '12103');
