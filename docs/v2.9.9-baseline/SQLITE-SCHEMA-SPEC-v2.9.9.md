# SQLite Schema Specification — v2.9.9

Status: FROZEN BASELINE FOR IMPLEMENTATION PLANNING
Revision: 1.0
Date: 2026-12-26
Target: single primary Android device; offline-first

## 1. Design principles

1. SQLite is the authoritative store after a successful migration.
2. Use AndroidX Room as the preferred persistence abstraction, subject to Gradle/Kotlin compatibility and successful dependency resolution. SQL constraints remain authoritative.
3. Use foreign keys, explicit transactions, stable UUID identifiers for new entities, and versioned schema migrations.
4. Preserve source representations and raw legacy payloads for audit/recovery.
5. Keep file payloads (PDFs and image assets) in app-private files; store metadata, relative managed paths, and SHA-256 hashes in SQLite.
6. No network/server dependency is introduced; all normal operations work offline.
7. No legal numbering, retention, or issuer rule is invented by the application.

## 2. Proposed tables

### `schema_migrations`
- `version INTEGER PRIMARY KEY`
- `name TEXT NOT NULL`
- `applied_at TEXT NOT NULL` (UTC ISO-8601)
- `checksum TEXT NOT NULL`

### `drafts`
- `id TEXT PRIMARY KEY` (UUID for new records; legacy identifier retained in a separate field)
- `legacy_key TEXT UNIQUE NULL`
- `title TEXT NOT NULL DEFAULT ''`
- `payload_json TEXT NOT NULL` (lossless typed draft snapshot)
- `created_at TEXT NULL`, `updated_at TEXT NULL`
- `schema_version INTEGER NOT NULL`

### `archive_records`
- `id TEXT PRIMARY KEY`
- `legacy_id TEXT NULL`
- `title TEXT NOT NULL DEFAULT ''`
- `letter_payload_json TEXT NOT NULL` (complete legacy-compatible letter data)
- `layout_payload_json TEXT NOT NULL` (signers, paper, orientation, margins, signature mode)
- `document_status TEXT NOT NULL` CHECK in (`DRAFT`,`FINAL`,`CANCELLED`,`NEEDS_REVIEW`)
- `number_reservation_id TEXT NULL`
- `created_at TEXT NULL`
- `legacy_raw_json TEXT NULL`
- `schema_version INTEGER NOT NULL`

### `number_reservations`
- `id TEXT PRIMARY KEY`
- `official_code TEXT NOT NULL`
- `numbering_period TEXT NOT NULL`
- `sequence_number INTEGER NOT NULL CHECK(sequence_number > 0)`
- `formatted_number TEXT NOT NULL`
- `status TEXT NOT NULL` CHECK in (`RESERVED`,`USED`,`CANCELLED`,`NEEDS_REVIEW`)
- `archive_record_id TEXT NULL`
- `reserved_at TEXT NOT NULL`
- `used_at TEXT NULL`
- `cancelled_at TEXT NULL`
- `legacy_source_id TEXT NULL`
- `legacy_raw_number TEXT NULL`
- `reconciliation_note TEXT NULL`
- UNIQUE (`official_code`,`numbering_period`,`sequence_number`)
- Index on (`status`,`numbering_period`)

### `document_types`
- `id TEXT PRIMARY KEY`
- `type_code TEXT NOT NULL UNIQUE`
- `display_name TEXT NOT NULL`
- `authority_status TEXT NOT NULL` CHECK in (`VERIFIED`,`PENDING`,`INACTIVE`)
- `source_reference TEXT NULL`
- `effective_from TEXT NULL`, `effective_until TEXT NULL`

### `archive_classifications`
- `id TEXT PRIMARY KEY`
- `classification_code TEXT NOT NULL UNIQUE`
- `description TEXT NOT NULL`
- `legal_source TEXT NULL`
- `verification_status TEXT NOT NULL` CHECK in (`VERIFIED`,`PENDING`,`INACTIVE`)

### `numbering_rules`
- `id TEXT PRIMARY KEY`
- `document_type_id TEXT NULL` REFERENCES `document_types(id)`
- `official_code TEXT NOT NULL`
- `period_definition TEXT NOT NULL`
- `format_template TEXT NOT NULL`
- `legal_basis TEXT NOT NULL`
- `verification_status TEXT NOT NULL` CHECK in (`VERIFIED`,`PENDING`,`INACTIVE`)
- `effective_from TEXT NULL`, `effective_until TEXT NULL`

### `publication_records`
- `id TEXT PRIMARY KEY`
- `archive_record_id TEXT NOT NULL` REFERENCES `archive_records(id)`
- `pdf_relative_path TEXT NOT NULL`
- `sha256 TEXT NOT NULL`
- `issued_at TEXT NOT NULL`
- `format_version INTEGER NOT NULL`
- `integrity_status TEXT NOT NULL` CHECK in (`VERIFIED`,`MISMATCH`,`MISSING`,`ERROR`)

### `document_assets`
- `id TEXT PRIMARY KEY`
- `archive_record_id TEXT NULL` REFERENCES `archive_records(id)`
- `asset_role TEXT NOT NULL`
- `relative_path TEXT NOT NULL`
- `original_filename TEXT NULL`
- `mime_type TEXT NULL`
- `byte_size INTEGER NOT NULL CHECK(byte_size >= 0)`
- `sha256 TEXT NOT NULL`

### `audit_events`
- `id TEXT PRIMARY KEY`
- `entity_type TEXT NOT NULL`
- `entity_id TEXT NOT NULL`
- `event_type TEXT NOT NULL`
- `occurred_at TEXT NOT NULL`
- `details_json TEXT NOT NULL`
- `source TEXT NOT NULL` (e.g. `MIGRATION`, `USER_ACTION`, `RESTORE`)

## 3. Relationship and integrity rules

- `archive_records.number_reservation_id` references `number_reservations.id` (implemented as a foreign key in the final DDL; nullable for legacy/unverified records).
- `publication_records.archive_record_id` is unique if the product policy permits one canonical final PDF per issued archive record. If multiple revisions are required, replace this with a non-unique FK and an explicit revision number before implementation.
- Assets are referenced by managed relative path, never arbitrary absolute filesystem paths.
- Foreign keys must be enabled on every database connection.
- `PRAGMA foreign_key_check` and `PRAGMA integrity_check` must pass before activation and after restore.
- Deletion of a historical archive must not cascade-delete number reservation or audit history. Use restricted deletion/soft status changes.
- Keep legacy JSON snapshots until migration acceptance and an approved retention decision.

## 4. Numbering transaction contract

Within one database write transaction:
1. Confirm the relevant `numbering_rules` and `document_types` are `VERIFIED` and effective.
2. Determine the next sequence for the exact verified code and period.
3. Insert a `RESERVED` row.
4. Let the unique constraint reject any collision.
5. Commit before exposing the assigned number to the user.

A transaction failure returns no number. `USED` is set only when the corresponding document is validly issued. `CANCELLED` remains in the register and is not automatically reused. A legacy ambiguity is represented by `NEEDS_REVIEW`; it must not be treated as a free sequence.

## 5. Explicitly unresolved policy decisions

- Official code mapping for each document type.
- Period definition, annual reset, month component, padding, and full number format.
- Whether cancelled numbers may ever be reused under applicable village rules.
- Whether a publication can have multiple canonical final PDF revisions.
- JRA retention and disposition rules.
- Backup encryption and Android Auto Backup policy.

Until verified, numbering tables may store pending catalogue entries, but production reservation must be disabled for them.

## 6. Data preservation requirements

- Keep original legacy ID and raw JSON for every migrated archive record.
- Keep all draft preference keys and original typed values, including unknown keys.
- Do not silently replace null, malformed, or unknown values with empty defaults in the migration record. Preserve raw source and mark the record for review.
- Preserve duplicate legacy IDs and numbers as source facts; assign new internal UUIDs while retaining the original values in legacy fields and audit metadata.
- No hard cap of 200 archive records in SQLite.

## 7. Acceptance criteria

- Schema migration is deterministic and repeatable in tests.
- Unique constraint prevents duplicate reservations under concurrent requests.
- All foreign key and integrity checks pass.
- Unknown legacy values remain recoverable.
- No verified numbering rule means no production number is allocated.
- Database remains usable offline after process restart.
