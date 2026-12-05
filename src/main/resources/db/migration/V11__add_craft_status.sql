ALTER TABLE craft ADD COLUMN status VARCHAR(20);

UPDATE craft SET status = CASE WHEN is_active THEN 'ACTIVE' ELSE 'DEACTIVATED' END;

ALTER TABLE craft
    ALTER COLUMN status SET DEFAULT 'ACTIVE',
    ALTER COLUMN status SET NOT NULL,
    ADD CONSTRAINT chk_craft_status CHECK (status IN ('ACTIVE', 'DEACTIVATED', 'SUSPENDED'));

CREATE INDEX idx_craft_status_created_at ON craft (status, created_at DESC, id DESC);

ALTER TABLE craft DROP COLUMN is_active;
