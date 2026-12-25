# Start Here — Project Handover

This folder preserves the planning and audit state for Surat Desa Manusup Hilir v2.9.9. It does not approve implementation.

## Required reading order

1. Read this file.
2. Read `PROJECT_STATUS.md`.
3. Read `AUDIT_HISTORY.md` and `TECHNICAL_FINDINGS.md`.
4. Read `DOCUMENT_CATALOG.md` and `LEGAL_VERIFICATION.md`.
5. Read `NEXT_STEPS.md`.

## Before doing work

- Check the repository name, active branch, remote refs, latest commit, and working-tree changes.
- The v2.9.8 source archive was found on `origin/HARD` at commit `3ef007e`; the current `main` branch contains the older v2.9.4.1 archive. Do not assume the active checkout contains v2.9.8.
- The handover branch was based on the inspected `main` commit. It does not include the v2.9.8 source archive.
- Do not repeat completed read-only checks unless new evidence or a specific question warrants it.
- Treat all proposed templates as planning only. Legal scope, number formats, fonts, margins, officials, and authorities marked `PERLU VERIFIKASI` are unresolved.
- Do not change source, database, application version, or APK without explicit user approval.
- `DESIGN APPROVED = BELUM`; `IMPLEMENTATION APPROVED = BELUM`.

## Privacy and evidence

- Do not put resident data, personal identifiers, credentials, tokens, private keys, cookies, or account secrets in this repository.
- A source text scan previously reported possible personnel-name strings. Their values were redacted; do not reproduce them.
- No official legal source was successfully retrieved in the prior audit. Do not turn a candidate regulation into a verified legal basis without obtaining its official text and checking status, scope, and amendments.

## Handover branch

This documentation is prepared on `docs/v2.9.9-project-handover`, based on `main`. The source branch for the v2.9.8 ZIP remains `HARD`. Review the final commit and remote push status before describing this handover as published.
