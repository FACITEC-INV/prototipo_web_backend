-- Adds source identity to the existing table; historical measurements are untouched.
BEGIN;
ALTER TABLE readings ADD COLUMN IF NOT EXISTS source_id uuid;
CREATE UNIQUE INDEX IF NOT EXISTS uq_readings_device_source ON readings(device_id, source_id);
COMMIT;
