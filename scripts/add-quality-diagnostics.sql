-- Apply to an existing installation before running the upgraded backend.
-- No historical data rewrite, new table, or measurement-contract change.
BEGIN;
ALTER TABLE device_diagnostics ADD COLUMN IF NOT EXISTS quality_event_id uuid;
ALTER TABLE device_diagnostics ADD COLUMN IF NOT EXISTS quality_event jsonb;
CREATE UNIQUE INDEX IF NOT EXISTS uq_device_diagnostics_quality_event
    ON device_diagnostics (device_id, quality_event_id);
COMMIT;
