# Reading synchronization: one contract

The only ingestion endpoint is `POST /api/readings/add`. There is no protocol
selector or alternative whole-batch acceptance path. Every reading must
include its stable source UUID in `id`.

```json
{
  "deviceId": "DEVICE_UUID",
  "batchId": "BATCH_UUID",
  "readings": [
    {"id": "READING_UUID", "measuredAt": "2026-12-31T12:00:00", "ph": 7, "turb": 1}
  ]
}
```

Use actual UUIDs. The response lists only rejected reading UUIDs:

```json
{
  "success": true,
  "data": {"batchId": "BATCH_UUID", "rejectedIds": []}
}
```

A successful HTTP response with an empty list confirms all members of that
request. Every other member outside a nonempty rejection list was inserted
or already stored with identical content. An absent response, timeout,
HTTP error or incomplete acknowledgment confirms nothing locally.

Each valid reading commits independently in the existing `readings` table.
Its source UUID is stored in `readings.source_id`, with a unique index on
`(device_id, source_id)`. Repeating the same UUID and measurement values
confirms the existing row without reinserting or changing it. Conflicting
values under an existing UUID are rejected. Validation does not depend on
an auxiliary table, and rejected readings are not stored on the server.
They are evaluated again from the received data on each retransmission.
Malformed dates/numbers, DTO violations, non-finite values and definite
row-data SQL errors reject only the affected UUID. Infrastructure/unknown
errors fail the request and remain pending for retry, even if earlier
members committed; the source UUID in `readings` prevents reinsertion.

Requests must contain 1–1000 identifiable members with unique UUIDs.
Unidentifiable members, duplicate IDs, invalid envelopes and unauthorized
requests fail as a whole because their members cannot be acknowledged safely.
There are no additional physical range limits; nullable sensor fields remain
allowed. A stored batch whose old rows lack source UUIDs is not silently reimported.

The Raspberry updates accepted records and rejected records atomically.
Accepted records receive `is_sent=true`. Rejected originals stay unchanged
with `is_sent=false` and `is_corrupt=true`. Rejected UUIDs are logged.
These records are excluded from the sendable queue and counted
separately. Subsequent batches continue. Simulated ACK loss defers all local
updates until a valid retransmission acknowledgment arrives.

The 12-hour limit stops acquisition. Synchronization continues until no
sendable readings remain, then exits and reports the retained corrupt count.

Before deployment, back up the target database and apply
`db/migrations/20261231_reading_source_id.sql`. This adds one nullable UUID
column and its unique index to `readings`, preserving historical rows and
their existing IDs, values and timestamps. It creates no new table.
Historical rows keep a null `source_id`; they are not assigned invented UUIDs.
Any previously created auxiliary table is unused and is not deleted by this
migration. Deploy the backend and
terminal together; no older ingestion contract is supported. The client
uses `readings_endpoint: "/readings/add"` with no protocol-version setting.
Do not modify a running experiment or use a historical database for a new run.

Integration tests use a disposable PostgreSQL database on loopback port
55447, a random local HTTP port and temporary SQLite. Their `create-drop`
configuration must not target a retained database. Tests do not deploy or
alter historical experiment data.
