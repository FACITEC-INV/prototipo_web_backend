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

Each reading and its receipt commit in one independent transaction.
`reading_receipts` has a unique `(device_id, reading_uuid)` constraint.
Repeating identical content returns the same outcome without reinsertion;
reusing a reading UUID with changed content is rejected without overwriting
the original. Rejected outcomes are durable as well. Records with malformed
dates/numbers, invalid DTO fields, non-finite values or definite row-data SQL
errors are rejected individually. Infrastructure/unknown errors fail the
request and remain pending for retry, even if earlier members committed;
the receipts prevent duplicate insertion on that retry.

Requests must contain 1–1000 identifiable members with unique UUIDs.
Unidentifiable members, duplicate IDs, invalid envelopes and unauthorized
requests fail as a whole because their members cannot be acknowledged safely.
There are no additional physical range limits; nullable sensor fields remain
allowed. A stored batch lacking source UUID receipts is not silently reimported.

The Raspberry updates accepted records and rejected records atomically.
Accepted records receive `is_sent=true`. Rejected originals stay unchanged
with `is_sent=false`; `corrupt_readings` records their UUID, batch, reason and
timestamp. These records are excluded from the sendable queue and counted
separately. Subsequent batches continue. Simulated ACK loss defers all local
updates until a valid retransmission acknowledgment arrives.

The 12-hour limit stops acquisition. Synchronization continues until no
sendable readings remain, then exits and reports the retained corrupt count.

Before deployment, back up the target database and apply
`db/migrations/20261231_partial_reading_receipts.sql`. Deploy the backend and
terminal together; no older ingestion contract is supported. The client
uses `readings_endpoint: "/readings/add"` with no protocol-version setting.
Do not modify a running experiment or use a historical database for a new run.

Integration tests use a disposable PostgreSQL database on loopback port
55447, a random local HTTP port and temporary SQLite. Their `create-drop`
configuration must not target a retained database. Tests do not deploy or
alter historical experiment data.
