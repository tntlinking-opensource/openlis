ALTER TABLE lis_interface_sync_config
    ADD COLUMN IF NOT EXISTS catchup_hours INT DEFAULT 72 AFTER overlap_seconds;

UPDATE lis_interface_sync_config
SET catchup_hours = 72
WHERE catchup_hours IS NULL OR catchup_hours < 1;
