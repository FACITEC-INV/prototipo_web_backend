# Shared water-quality data contract

Technical names are English. Frontend presentation defaults to Spanish (`es`).
Java and JavaScript use camelCase, Python and SQL use snake_case. Classes use
PascalCase; constants use UPPER_SNAKE_CASE.

## Canonical readings

| JSON / Python | Java | Meaning | Unit |
| --- | --- | --- | --- |
| ph | ph | pH | dimensionless |
| do | DO | Dissolved oxygen | mg/L |
| ec | ec | Electrical conductivity | µS/cm |
| tds | tds | Total dissolved solids | ppm |
| turb | turb | Turbidity | NTU |
| temp | temp | Water temperature | °C |

Java uses `DO` because `do` is reserved; Jackson emits exactly `do`.
All six measurements are nullable. A missing value stays null throughout
SQLite, PostgreSQL, averages and chart series; zero is a valid value.
`measuredAt` is required. Do not change scientific ranges as part of translation.

```json
{
  "deviceId": "<device UUID>",
  "batchId": "<batch UUID>",
  "readings": [
    {"measuredAt": "2026-12-28T10:00:00", "ph": 7.1, "do": 8,
     "ec": 350, "tds": 175, "turb": 0, "temp": null}
  ]
}
```

Other domain names: `Device`, `Reading`, `Subscription`, `DeviceDiagnostic`.
Device properties: `id`, `riverName`, `location`, `syncIntervalMinutes`,
`lastConnectedAt`. Subscription properties: `name`, `email`, `organization`.
Diagnostics: `deviceId`, `diagnostic`, then `temp`, `disk`, `power`, `arduino`,
each with `status`, `value`, `message`. Status codes are English and stable.
Hardware diagnostic values retain their existing string representation; their
units must not be confused with the six numeric water measurements.

## HTTP

- GET `/api/devices/all`
- POST `/api/readings/add` (device Bearer JWT)
- GET `/api/readings/averages?location=...&year=2026[&month=12&day=28]`
- POST `/api/subscriptions/save`
- `/api/admin/devices/*`, `/api/admin/subscriptions/*`, `/api/admin/users/*`
- GET `/api/sync/{deviceId}`, POST `/api/sync/status`, POST `/api/sync/refresh-token`

Successful envelopes contain `success: true`, `data`, `error: null`.
Failed envelopes contain `success: false`, `data: null`, `error: {code: ...}`.
`response` is still included as a compatibility field. Client decisions use
codes, not translated sentences. The frontend maps errors to Spanish.
Batch acknowledgments: `BATCH_STORED`, `BATCH_UPDATED`, `INVALID_BATCH`.

## Bilingual serial input

The reader accepts current Arduino labels and English/Spanish variants:
`DO`/`OD`/`Oxígeno disuelto`/`Dissolved oxygen`,
`COND`/`EC`/`Conductividad`/`Conductivity`, `TDS`/`TSD` and their full names,
`Turbidez`/`Turbidity`/`TURB`, `Temperatura`/`Temperature`/`TEMP`, and `pH`.
Case, accents and repeated spaces are normalized. Parenthesized and bracketed
units are accepted, as are decimal dots/commas, signed values and scientific
notation. Only supported units are accepted; values are not converted.
Malformed, nonfinite and unknown readings are ignored. Raw experimental serial
capture also recognizes both languages and `Voltaje`/`Voltage`.

## Compatibility and rollout

Deploy the backend first, then the Raspberry client and frontend together.
Old request names (`od`, `con`, `tsd`, `tur`, `tem`, `fecha`, `dispositivoId`,
`loteId`, `lecturas`, etc.) are accepted through aliases. Spanish resource paths
remain accepted. Responses use the canonical English names, including on old
paths: this is request compatibility, not an unchanged response contract for
unmodified older clients.

Physical PostgreSQL and SQLite tables/columns now use English: `devices`,
`readings`, `subscriptions`, `device_diagnostics`, `device_id`, `batch_id`,
`measured_at`, `do`, `ec`, `tds`, `turb`, `temp`. Spanish SQL mappings were removed.
Existing databases require the transactional physical rename described in
[the database migration guide](english-database-schema.md). Hibernate defaults
to schema validation and must not be used to infer renames.
SQLite input dictionaries still accept legacy external field names. Local reading IDs
remain UUIDs and server reading IDs remain numeric; batch UUIDs are shared.

Raspberry configuration uses `device_id`, `reading_interval_seconds`,
`sync_interval_minutes`, `windows_serial_port`, `readings_endpoint`,
`sync_endpoint`. Legacy configuration names are normalized when loading.
`SENSOR_CONFIG_PATH` can select an isolated configuration for tests.

Time semantics are preserved: acquisition uses local wall-clock timestamps
without offsets. This refactor does not reinterpret stored times or migrate
to UTC. Such a migration requires a separate data migration and agreement on
the timezone used for daily/monthly grouping.

## Verification

Install Raspberry dependencies in `.venv`, frontend dependencies with the
existing pnpm lockfile, and ensure Java 21 and Docker are available. From the
backend, run `powershell -File scripts/run-communication-tests.ps1`.
The script starts a disposable PostgreSQL on localhost:55439, runs Python and
frontend tests, and runs Maven with `-Dcontract.integration=true`.
The Java integration test launches a real HTTP server and executes the actual
Python services and frontend stores against it. No physical Arduino or
Raspberry Pi is needed. Ordinary `mvnw test` runs the JSON contract tests;
database/integration tests are opt-in and use the `contract` profile.

Frontend production compilation: `pnpm build`. This verifies compilation and
prerendering; it is not a browser interaction test. Future multilingual work
can extend `lib/i18n`; only the Spanish dictionary is currently enabled.
