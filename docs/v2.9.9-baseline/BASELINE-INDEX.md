# v2.9.9 SQLite Baseline — Index

Status: FROZEN FOR IMPLEMENTATION PLANNING (not code implementation)
Date: 2026-12-26
Project: Surat Desa Manusup Hilir Android
Source baseline: v2.9.8 official source ZIP

## Controlled documents

1. `SQLITE-SCHEMA-SPEC-v2.9.9.md` — proposed relational schema, constraints, status model, and data ownership.
2. `MIGRATION-PLAN-v2.9.9.md` — source inventory, migration phases, reconciliation, rollback, and acceptance criteria.
3. `BUILD-COMPATIBILITY-REVIEW-v2.9.9.md` — verified Gradle/Kotlin/Android configuration and environment blockers.

## Freeze meaning

These documents are the baseline for implementation planning. They do not mean that source code, database files, application version, Git branch, repository, or APK have been changed. Any material schema change after this freeze must be recorded as a numbered revision with reason, impact, and approval.

## Source identity

Source file: `Surat_Desa_Manusup_Hilir_v2.9.8_Official_Signature_Stamp_Placement_SOURCE.zip`
SHA-256: `4ed520388ab787b858075fc41b689e00664ca251f00e54a6325441f6499a3b4c`
Application metadata in source: `versionName=2.9.8`, `versionCode=18`.

## Non-negotiable invariants

- Offline operation remains supported.
- All readable historical records and source payloads must be preserved; no silent dropping, truncation, or normalization of original values.
- Preserve a byte-for-byte source backup before migration.
- Keep legacy SharedPreferences intact until post-migration verification and a separately approved retirement step.
- Any ambiguous/duplicate historical number is preserved and flagged; never infer it as available.
- No production numbering rule is activated until the village's applicable numbering rules and code catalogue are verified.
- Migration failure must leave the legacy source usable.
- No APK is release-ready without build, device, migration, backup/restore, offline, PDF, and regression evidence.
