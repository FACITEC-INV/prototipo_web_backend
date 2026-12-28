# Physical database schema in English

This decision replaces the earlier compatibility mapping to Spanish SQL names.
Entity properties and physical tables/columns now use English. Legacy names
occur in migration scripts and legacy input fixtures, not active SQL mappings.

| Domain | PostgreSQL table | SQLite table |
| --- | --- | --- |
| Device | devices | not stored as a separate local entity |
| Reading | readings | readings |
| Subscription | subscriptions | not stored locally |
| DeviceDiagnostic | device_diagnostics | not stored as a separate local entity |

Columns include `river_name`, `location`, `sync_interval_minutes`,
`last_connected_at`, `device_id`, `batch_id`, `measured_at`, `ph`, `do`, `ec`,
`tds`, `turb`, `temp`. Local delivery state is `is_sent`. The virtual terminal's
`batches` table also uses `is_sent`. Existing UUID/numeric ID choices, units,
null semantics, timestamps and immutable serialized batch payloads are preserved.

Java uses normal Spring snake_case naming. For example:

```java
@Column(nullable = false)
private String riverName;
```

This creates/reads `river_name`; there is no `name = "rio"` mapping. `DO` retains
an explicit quoted English column `do` because Java reserves the word `do`.
The same six parameter abbreviations appear in PostgreSQL, SQLite and JSON.

## Existing PostgreSQL databases

Stop writers and take a backup before changing a deployed database. The actual
versioned migration is [V20261228__english_schema.sql](../db/migrations/V20261228__english_schema.sql).
For the intended host/database/schema, run:

```text
pg_dump -Fc -d <database> -f before_english_schema.dump
psql -v ON_ERROR_STOP=1 -d <database> -f db/migrations/V20261228__english_schema.sql
```

The migration targets `current_schema()` on the selected connection. It uses a
transaction, renames tables/columns/sequences/indexes, preserves sequence state
and dependencies, records the migration, and safely permits a repeated run.
It refuses ambiguous schemas containing both legacy and canonical objects.
It does not copy rows into parallel tables or reset identifiers.

The application defaults to `SPRING_JPA_HIBERNATE_DDL_AUTO=validate`, in both
the base and development configurations. Migrate existing databases before
starting this version; Hibernate `update` is not a rename mechanism.
For a completely empty database, initialize once using `create`, then return
to `validate`. Never initialize an existing database using `create`.

No remote PostgreSQL migration was executed during this workspace change.
Tests run the real SQL on populated isolated PostgreSQL schemas, verify all
rows, null/zero values, foreign keys and sequence state, repeat the migration,
test rollback on conflict, and validate/read the migrated schema using the
actual Hibernate models with `hbm2ddl.auto=validate`.

## Existing SQLite databases

Both terminals contain an independent standard-library `schema_migration.py`.
Their initialization calls it before using the canonical schema. It performs
physical `ALTER TABLE ... RENAME` operations, not alias mapping. A migration:

- Checks the complete plan and rejects conflicting tables/columns.
- Locks out concurrent writers, makes and verifies a consistent SQLite backup.
- Renames in one transaction and checks row counts, value hashes, integrity and foreign keys.
- Leaves a backup and JSON evidence under `schema_backups` next to the database.
- Does nothing, and creates no further backups, once the schema is canonical.

Stop the relevant terminal before a manual migration. Preview and apply with:

```text
python schema_migration.py <database> --kind physical
python schema_migration.py <database> --kind physical --apply
python schema_migration.py data/virtual.db --kind virtual
python schema_migration.py data/virtual.db --kind virtual --apply
```

The local virtual database was migrated after validating a copy: 6,172 readings
and 360 batches were retained with identical ordered-value hashes. Existing
CSV, JSON snapshots and raw logs were not modified by the schema migration.
The earlier header-only CSV migration remains a separate historical operation.

No physical-terminal SQLite database was present in this checkout; startup
migration and fresh schemas were tested with disposable populated databases.

## Repeating verification

The backend's `scripts/run-communication-tests.ps1` runs the physical-terminal
tests, Node frontend tests, populated PostgreSQL migration tests, real Hibernate
schema validation, and HTTP communication through the actual services/stores.
Run the virtual terminal's own `python -B -m unittest discover -s tests -v`
for its generator, schema, migration and communication tests.
