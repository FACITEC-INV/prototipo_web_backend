-- Run with psql --set=ON_ERROR_STOP=1 --file=<this file> after taking a backup.
-- This is a real, transactional rename. It does not create parallel empty tables.
BEGIN;
SELECT pg_advisory_xact_lock(26720261228);

CREATE OR REPLACE FUNCTION pg_temp.rename_relation(old_name text, new_name text, kind text)
RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    old_oid regclass := to_regclass(format('%I.%I', current_schema(), old_name));
    new_oid regclass := to_regclass(format('%I.%I', current_schema(), new_name));
BEGIN
    IF old_oid IS NULL THEN RETURN; END IF;
    IF new_oid IS NOT NULL THEN
        RAISE EXCEPTION 'Both legacy object % and canonical object % exist; refusing to merge', old_name, new_name;
    END IF;
    IF kind NOT IN ('TABLE', 'SEQUENCE') THEN RAISE EXCEPTION 'Invalid relation kind'; END IF;
    EXECUTE format('ALTER %s %I.%I RENAME TO %I', kind, current_schema(), old_name, new_name);
END;
$$;

CREATE OR REPLACE FUNCTION pg_temp.rename_column(table_name text, old_name text, new_name text)
RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    relation regclass := to_regclass(format('%I.%I', current_schema(), table_name));
BEGIN
    IF relation IS NULL THEN RETURN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_attribute WHERE attrelid = relation AND attname = old_name AND NOT attisdropped) THEN RETURN; END IF;
    IF EXISTS (SELECT 1 FROM pg_attribute WHERE attrelid = relation AND attname = new_name AND NOT attisdropped) THEN
        RAISE EXCEPTION 'Both columns %.% and %.% exist; refusing to overwrite', table_name, old_name, table_name, new_name;
    END IF;
    EXECUTE format('ALTER TABLE %I.%I RENAME COLUMN %I TO %I', current_schema(), table_name, old_name, new_name);
END;
$$;

SELECT pg_temp.rename_relation('dispositivos', 'devices', 'TABLE');
SELECT pg_temp.rename_relation('lecturas', 'readings', 'TABLE');
SELECT pg_temp.rename_relation('suscripciones', 'subscriptions', 'TABLE');
SELECT pg_temp.rename_relation('diagnosticos', 'device_diagnostics', 'TABLE');

SELECT pg_temp.rename_column('devices', 'rio', 'river_name');
SELECT pg_temp.rename_column('devices', 'ubicacion', 'location');
SELECT pg_temp.rename_column('devices', 'intervalo_actualizacion', 'sync_interval_minutes');
SELECT pg_temp.rename_column('devices', 'ultima_conexion', 'last_connected_at');
SELECT pg_temp.rename_column('readings', 'dispositivo_id', 'device_id');
SELECT pg_temp.rename_column('readings', 'lote_id', 'batch_id');
SELECT pg_temp.rename_column('readings', 'fecha', 'measured_at');
SELECT pg_temp.rename_column('readings', 'od', 'do');
SELECT pg_temp.rename_column('readings', 'con', 'ec');
SELECT pg_temp.rename_column('readings', 'tsd', 'tds');
SELECT pg_temp.rename_column('readings', 'tur', 'turb');
SELECT pg_temp.rename_column('readings', 'tem', 'temp');
SELECT pg_temp.rename_column('subscriptions', 'nombre', 'name');
SELECT pg_temp.rename_column('subscriptions', 'correo', 'email');
SELECT pg_temp.rename_column('subscriptions', 'organizacion', 'organization');
SELECT pg_temp.rename_column('device_diagnostics', 'dispositivo_id', 'device_id');
SELECT pg_temp.rename_column('device_diagnostics', 'fecha', 'measured_at');

-- Preserve sequence state and increments, including the reading allocation of 50.
SELECT pg_temp.rename_relation('lecturas_seq', 'readings_seq', 'SEQUENCE');
SELECT pg_temp.rename_relation('suscripciones_seq', 'subscriptions_seq', 'SEQUENCE');
SELECT pg_temp.rename_relation('diagnostico_seq', 'device_diagnostics_seq', 'SEQUENCE');

CREATE OR REPLACE FUNCTION pg_temp.rename_reading_index(old_name text, new_name text)
RETURNS void LANGUAGE plpgsql AS $$
DECLARE
    old_oid regclass := to_regclass(format('%I.%I', current_schema(), old_name));
BEGIN
    IF old_oid IS NULL THEN RETURN; END IF;
    IF NOT EXISTS (SELECT 1 FROM pg_index WHERE indexrelid = old_oid
        AND indrelid = to_regclass(format('%I.readings', current_schema()))) THEN
        RAISE EXCEPTION 'Index % does not belong to readings', old_name;
    END IF;
    IF to_regclass(format('%I.%I', current_schema(), new_name)) IS NOT NULL THEN
        RAISE EXCEPTION 'Both index names exist: %, %', old_name, new_name;
    END IF;
    EXECUTE format('ALTER INDEX %I.%I RENAME TO %I', current_schema(), old_name, new_name);
END;
$$;
SELECT pg_temp.rename_reading_index('idx_fecha', 'idx_readings_measured_at');
SELECT pg_temp.rename_reading_index('idx_dispositivo', 'idx_readings_device');
SELECT pg_temp.rename_reading_index('idx_dispositivo_lote', 'idx_readings_device_batch');

-- Rename conventional constraint names as well; hashed Hibernate names need no translation.
DO $$
DECLARE
    item record;
BEGIN
    FOR item IN SELECT * FROM (VALUES
        ('devices', 'dispositivos_pkey', 'devices_pkey'),
        ('devices', 'dispositivos_ubicacion_key', 'devices_location_key'),
        ('readings', 'lecturas_pkey', 'readings_pkey'),
        ('readings', 'fk_lecturas_dispositivo', 'fk_readings_device'),
        ('subscriptions', 'suscripciones_pkey', 'subscriptions_pkey'),
        ('subscriptions', 'suscripciones_nombre_key', 'subscriptions_name_key'),
        ('subscriptions', 'suscripciones_correo_key', 'subscriptions_email_key'),
        ('device_diagnostics', 'diagnosticos_pkey', 'device_diagnostics_pkey'),
        ('device_diagnostics', 'fk_diagnosticos_dispositivo', 'fk_device_diagnostics_device')
    ) AS names(table_name, old_name, new_name)
    LOOP
        IF EXISTS (SELECT 1 FROM pg_constraint
            WHERE conrelid = to_regclass(format('%I.%I', current_schema(), item.table_name))
              AND conname = item.old_name) THEN
            EXECUTE format('ALTER TABLE %I.%I RENAME CONSTRAINT %I TO %I',
                current_schema(), item.table_name, item.old_name, item.new_name);
        END IF;
    END LOOP;
END;
$$;

CREATE TABLE IF NOT EXISTS schema_migrations (
    version text PRIMARY KEY,
    applied_at timestamp with time zone NOT NULL DEFAULT now()
);
INSERT INTO schema_migrations(version) VALUES ('20261228_english_schema') ON CONFLICT DO NOTHING;
COMMIT;
