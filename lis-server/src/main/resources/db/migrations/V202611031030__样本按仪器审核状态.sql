ALTER TABLE bgxt_sample_instrument_route
    ADD COLUMN review_status TINYINT NOT NULL DEFAULT 1 COMMENT '1待审核 4检验中 5已初审 6已复审' AFTER route_status,
    ADD COLUMN first_reviewer VARCHAR(64) NULL COMMENT '初审人工号' AFTER review_status,
    ADD COLUMN first_reviewer_name VARCHAR(100) NULL COMMENT '初审人姓名' AFTER first_reviewer,
    ADD COLUMN first_review_time DATETIME NULL COMMENT '初审时间' AFTER first_reviewer_name,
    ADD COLUMN final_reviewer VARCHAR(64) NULL COMMENT '复审人工号' AFTER first_review_time,
    ADD COLUMN final_reviewer_name VARCHAR(100) NULL COMMENT '复审人姓名' AFTER final_reviewer,
    ADD COLUMN final_review_time DATETIME NULL COMMENT '复审时间' AFTER final_reviewer_name,
    ADD INDEX idx_sample_instrument_review (brxx_id, sb_djid, review_status);

-- 历史数据只有整条标本状态，按主仪器还原已完成的审核；其他分担仪器保持待审核。
UPDATE bgxt_sample_instrument_route route
JOIN bgxt_brxx sample ON sample.brxx_id = route.brxx_id
SET route.review_status = CASE
        WHEN sample.ybzt IN (2, 3, 6) THEN 6
        WHEN sample.ybzt = 5 THEN 5
        ELSE route.review_status
    END,
    route.first_reviewer = CASE WHEN sample.ybzt IN (2, 3, 5, 6) THEN sample.jyys ELSE route.first_reviewer END,
    route.first_review_time = CASE WHEN sample.ybzt IN (2, 3, 5, 6) THEN sample.jyrq ELSE route.first_review_time END,
    route.final_reviewer = CASE WHEN sample.ybzt IN (2, 3, 6) THEN sample.shys ELSE route.final_reviewer END,
    route.final_review_time = CASE WHEN sample.ybzt IN (2, 3, 6) THEN sample.shrq ELSE route.final_review_time END
WHERE route.route_status = 'LOADED'
  AND route.sb_djid = sample.sb_djid;
