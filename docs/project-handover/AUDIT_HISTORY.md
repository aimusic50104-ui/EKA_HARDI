# Audit History

This file separates source-backed observations from claims that were not independently verified. The v2.9.8 source ZIP was inspected read-only from `origin/HARD`; it was not extracted over repository files.

## Version evidence

| Version | Evidence available | Verification boundary |
|---|---|---|
| v2.9.6 | The v2.9.8 archive contains `AUDIT-v2.9.6.md`, status notes, and legacy static checks. | Historical notes were not independently rebuilt or visually verified in this audit. |
| v2.9.7 | The v2.9.8 archive contains `AUDIT-v2.9.7.md`, README/changelog material, and image/backup static checks. | Historical claims are not proof of runtime behavior in v2.9.8. |
| v2.9.8 | `app/build.gradle.kts` declares version name 2.9.8 and code 18. `AUDIT-v2.9.8.md`, README, and `check-v298-signature-layout.py` are present. | Static source inspected. The v2.9.8-specific assertion script passed 16/16 when evaluated against in-memory archive contents. No Android build or PDF visual test was run. |
| v2.9.9 | Planning specifications were produced in conversation and are summarized in this handover. | No v2.9.9 source, database migration, or APK exists. Both approval states remain false. |

Legacy v2.9.6/v2.9.7 checks contain expectations for earlier version numbers and a three-column signer layout. They are not valid v2.9.8 acceptance tests without deliberate updating; do not treat failures caused by changed intended behavior as current v2.9.8 regressions.

## PDF layout and typography

**Observed in source:**

- `MainActivity.kt` implements the PDF renderer and signer layout; `PageFormat.kt` defines page geometry.
- Page sizes are F4 609×935 pt, A4 595×842 pt, and Letter 612×792 pt; orientation can swap dimensions.
- Default margins are 2.5 cm top/bottom and 3 cm left/right; user-configurable range is 0–5 cm.
- The renderer uses Android generic `serif` and `sans-serif` families, normal/bold variants, and point-sized Canvas text. No custom `.ttf`, `.otf`, or `.ttc` font was found in the archive.
- There is no explicit italic use in the inspected PDF renderer.
- The v2.9.8 code audit identified Gaya 2's early return after title/number rendering; standard metadata and recipient are not drawn on that path. The date is moved to the signer area.
- Metadata values, body text, signer lines, and multi-page footers use different layout calculations. Positions are source coordinates/baselines, not measured glyph bounds.
- The preview calls the same PDF generator but renders only page one and reports the total page count.

**Not verified:** actual PDF fonts/embedding/fallback, glyph metrics, clipping, overlap, print margins, and cross-device rendering. No PDF was generated or opened in an external PDF viewer.

## Signature and stamp

**Observed in source:**

- `CETAK_BASAH` leaves signature/stamp image content off the PDF and provides blank signing space plus one stamp-area guide.
- `SIAP_TTE` displays a disclaimer that the PDF is not electronically signed; the app does not integrate a certified TTE provider.
- Signer order is manually configured; the app has no verified authority matrix.
- The signature block uses one right-anchored signer or a two-column layout for multiple signers.

**Static layout concern:** calculations place the second row of 3–6 signers close to or beyond the content bottom/footer in some cases. This is a source-coordinate risk, not a visually confirmed clipping result.

## Numbering, archives, backup, and restore

**Observed in source:**

- Automatic numbering derives a code from free-text subject and scans archived records; it does not reserve a number transactionally or enforce uniqueness for drafts/unarchived documents.
- Archives store editable document data/settings and asset references, not an immutable final PDF with a verification hash.
- `readArchive()` catches parse errors and returns an empty list.
- Restore clears preference stores and commits restored preferences before all assets are validated; no atomic rollback is implemented.
- Backup JSON contains draft, archive, typed preferences, and image assets. The export is not application-encrypted.
- The manifest sets `allowBackup="true"`.

**Not verified:** data-loss behavior on an actual device, backup compatibility across releases, file recovery, or restore under storage failure.

## Document validation and legal scope

- The app has generic templates for Surat Umum, Undangan, Surat Keterangan, Surat Tugas, Surat Pengantar, Berita Acara, Surat Pernyataan, and Surat Kuasa.
- No subtype-specific SK, BPD decision, or institution-specific authority catalog was found.
- Template placeholders are only partially resolved; several sample placeholders can remain in the generated body.
- Required identity, legal basis, issuer, signer authority, and document-number rules are not enforced as a verified pre-publication matrix.
- No legal authority conclusion is made in this handover.

## Legal research and unavailable verification

- No official regulation text or authoritative template was found in the source ZIP; a text scan found no regulation-reference lines.
- Attempts to retrieve `peraturan.go.id`, Peraturan BPK, JDIH Kapuas, JDIH Kalimantan Tengah, JDIH Palangka Raya, JDIH Kemendagri, and JDIH ANRI failed with DNS resolution errors. Public GitHub searches for apparent JDIH repositories/copies returned no results.
- No pasal, annex, current status, scope, or official example was verified.
- The legal register now lists individual SK, Surat Tugas, BPD, institutional, and other document forms. The matrix is an audit checklist, not a verified legal finding.
- See `LEGAL_VERIFICATION.md`; every legal finding remains `PERLU VERIFIKASI`. The comprehensive audit is not final.

## Security and privacy scan

A local pattern scan examined 58 UTF-8 text entries in the v2.9.8 ZIP and printed no matched values. It reported possible personnel-name indicators in `README.md:66` and `MainActivity.kt:351`; values were redacted and are intentionally not repeated here. No match was reported for API-key/token/password/secret/NIK-like/email/phone patterns. This scan does not cover OCR of binary assets or guarantee detection of obfuscated secrets.
