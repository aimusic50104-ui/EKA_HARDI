# Data Migration Plan — v2.9.8 to v2.9.9 SQLite

Status: FROZEN BASELINE FOR IMPLEMENTATION PLANNING
Revision: 1.0
Date: 2026-12-26

## 1. Verified source storage shape

The v2.9.8 source uses Android `SharedPreferences`:
- Draft preferences: `surat_draft`.
- Archive preferences: `surat_archive`, key `records` containing a JSON array.
- Each archive item contains `id`, `title`, `letter`, signer/layout data, signature/stamp URI maps, paper size, orientation, margins, and signature mode.
- Letter number is stored inside the serialized letter payload (`letter.number`).
- Archive IDs are generated from `System.currentTimeMillis().toString()`.
- `saveArchive()` writes `records.take(200)`, so the active source retains at most 200 records.
- `readArchive()` catches parse errors and returns an empty list. Migration must not call this lossy helper as its only source; it must read and validate the raw preference string directly.
- Backup format supports `surat-desa-backup-v2` and `surat-desa-backup-v3`; v3 includes typed preference values and Base64 assets.
- Asset files reside in app-private `filesDir/letter-assets`.

## 2. Pre-migration freeze and backup

1. Stop all mutating operations and acquire an application-level migration lock.
2. Read raw SharedPreferences files/values directly; record key names, value types, byte lengths, and hashes.
3. Copy raw preference data and the complete `letter-assets` directory to a versioned immutable staging backup.
4. Generate a manifest containing source app version, timestamp, record counts, per-file sizes and SHA-256 hashes.
5. Verify backup readability and hashes before any database write.
6. Do not clear or rewrite SharedPreferences during migration.

If any source read or backup verification fails, abort before importing.

## 3. Import phases

### Phase A — Drafts
- Import every preference key, including unknown keys, into a lossless typed payload.
- Preserve original key, type, raw value representation, and legacy source marker.
- Do not infer missing values or overwrite unknown keys.

### Phase B — Archives
- Parse the raw `records` JSON array independently of the legacy UI helper.
- Validate each JSON element separately and record parse failures with byte/element context where possible.
- Preserve every successfully parsed record and its full raw JSON.
- Assign a new UUID as internal primary key; retain original `id` as `legacy_id`.
- Preserve all letter and layout fields, including signature/stamp maps and formatting parameters.
- No record is silently discarded because it is older than the first 200 or because an ID duplicates another ID.

### Phase C — Historical numbers
- Extract `letter.number` exactly as stored.
- Do not infer official code or period by subject text.
- Do not assume that a draft number was issued.
- Exact duplicate numbers and unparsable values are preserved and flagged `NEEDS_REVIEW`.
- Numbers in archived records are candidates for `USED` only after review of issuance evidence and source consistency.
- Any legacy number that could collide with a future sequence must be blocked pending reconciliation; never treat ambiguous history as an available number.

### Phase D — Assets and file references
- Copy every asset file, not only files referenced by a currently visible record.
- Validate safe filenames, regular-file status, bounded size, and SHA-256.
- Reconcile stored URI/file references against copied files.
- Preserve unresolved references and report them; do not replace with blank values.
- Do not trust a backup's asset path or filename without path validation.

## 4. Reconciliation report

Before activation, produce counts and exception lists for:
- draft preference keys by type;
- raw archive array length;
- successfully parsed archive rows;
- malformed archive elements;
- duplicate legacy IDs;
- duplicate/empty/unparseable letter numbers;
- candidate issued numbers and `NEEDS_REVIEW` numbers;
- asset files copied, missing references, and unreferenced files;
- total source and target byte sizes and hashes.

The operator must be able to inspect exceptions. Any unexplained count mismatch blocks activation.

## 5. Atomic activation and rollback

- Build/import into a new staging database, never in-place over the legacy source.
- Run SQLite integrity check, foreign-key check, schema checks, row-count checks, payload round-trip checks, and asset hash checks.
- Close staging database cleanly and create an activation marker only after all checks pass.
- Switch the repository/data layer to SQLite only after validation succeeds.
- Keep legacy preferences and pre-migration backup untouched.
- If import, validation, activation, or first-open verification fails, disable SQLite activation and reopen the legacy SharedPreferences path.
- If any post-activation integrity test fails, stop writes, preserve the SQLite file for diagnosis, and restore the legacy mode from the untouched source; do not automatically merge uncertain data.
- Keep a migration journal with phase, timestamps, result, counts, and failure reason.

## 6. Post-migration verification

- Open all migrated drafts and archives through application screens.
- Compare selected source and target records field-by-field, including long text and non-ASCII characters.
- Verify signature, stamp, crest, and asset references.
- Verify no archive limit truncates migrated history.
- Verify offline create/edit/archive/reopen flows.
- Test restart/power interruption at each migration phase using fault injection.
- Verify backup and restore of SQLite plus PDFs/assets as one consistent set.

## 7. Rollback boundary

A direct rollback to untouched v2.9.8 SharedPreferences is safe only before new user writes are accepted into SQLite. After SQLite has accepted new records, reverting to v2.9.8 requires a separately tested reverse-export/reconciliation process; never simply reopen the stale legacy preferences and pretend no post-migration data exists. Until reverse migration is implemented and tested, post-activation rollback means restore from a known consistent v2.9.9 backup or perform a controlled recovery that preserves all SQLite changes.

## 8. Acceptance gates

- Source backup verified before import.
- No source SharedPreferences are cleared or modified by migration.
- All source drafts, archive rows, raw payloads, and assets are accounted for.
- All malformed or ambiguous data is retained and reported.
- No numbering inference is applied to historical values.
- SQLite integrity and foreign key checks pass.
- Migration failure before activation leaves v2.9.8 data untouched and usable.
- Post-activation rollback/recovery never discards SQLite-only writes.
- Offline regression, backup/restore, and device tests pass before release.
