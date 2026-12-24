-- Electronic signatures are stored as decoded image bytes.
-- The legacy BLOB limit (64 KB) is too small for normal signature images.
ALTER TABLE sys_czydm
    MODIFY COLUMN dzqm MEDIUMBLOB NULL;
