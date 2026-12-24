ALTER TABLE bgxt_sample_instrument_route
    MODIFY COLUMN review_status TINYINT NOT NULL DEFAULT 4
        COMMENT '1待审核 4检验中 5已初审 6已复审';

-- LOADED means the project has been loaded onto an instrument and is in testing.
UPDATE bgxt_sample_instrument_route
SET review_status = 4
WHERE route_status = 'LOADED'
  AND review_status = 1;
