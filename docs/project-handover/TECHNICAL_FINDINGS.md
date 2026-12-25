# Technical Findings

Findings refer to the v2.9.8 source archive on `origin/HARD`, not the older archive on `main`. Source line numbers refer to `AplikasiPembuatSurat/app/src/main/java/com/aimusic/surat/MainActivity.kt` in that ZIP.

## HIGH

- **Placeholder and required-field validation:** generic templates contain unresolved sample tokens; placeholder replacement handles only a small identity subset (`MainActivity.kt:476–508, 1964–1972`). Export/print preflight primarily validates page margins, not required identity, legal basis, number, signer authority, or placeholders.
- **Authority is free-form:** signer roles/order are editable; there is no verified per-document authority matrix or document subtype catalog (`:872–1079`).
- **Gaya 2 drops metadata:** the title/number branch returns before normal metadata and recipient rendering (`:2108–2129`). Sifat/lampiran and recipient do not follow the Gaya 1 path.
- **Signer layout risk:** calculated row heights, signer reserve, names, and footer can place lower signer rows near/outside the content boundary (`:1742–1749, 1812–1828, 2263–2354`). Not visually confirmed.
- **Number duplication risk:** number generation scans archives and infers a code from subject text; no atomic reservation or uniqueness constraint (`:1639–1664`).
- **Restore is not atomic:** preferences are cleared/restored before all assets complete validation; input size is not bounded before full read; no rollback is implemented (`:258–310`).

## MEDIUM

- Backup JSON is not application-encrypted; manifest has `allowBackup="true"`; review threat model and platform backup policy.
- Archives hold data/settings rather than immutable final PDFs/hashes. `readArchive()` returns an empty list on parse failure (`:1476–1509`).
- `NIP.` is prefixed even when the UI accepts a generic identity field (`:1065–1068, 2348–2350`).
- Generic Android `serif`/`sans-serif` aliases are used; no custom font files were found. Font embedding, fallback, and cross-device output were not inspected.
- Long address/name/date/value strings are not uniformly wrapped or constrained.
- Preview displays only page one; multipage output was not visually checked.
- SK, BPD, institution-specific decisions, annex tables, and issuer-specific templates are absent. The existing Surat Tugas and other quick templates are generic.

## Lower-priority/quality

- Footer page numbering appears only for multipage PDFs.
- Source positions are baselines and point coordinates; they are not measured visual bounding boxes.
- Raster assets may be drawn as bitmaps in PDF; no PDF output was inspected.

## Security scan (redacted)

- Local scan covered 58 UTF-8 archive entries. It found possible personnel-name indicators at `AplikasiPembuatSurat/README.md:66` and `AplikasiPembuatSurat/app/src/main/java/com/aimusic/surat/MainActivity.kt:351`; values are `[REDACTED]` and intentionally omitted.
- No pattern matches were reported for API key/token/password/secret/NIK-like/email/phone values.
- This was a pattern scan, not proof of absence; binary OCR and obfuscated values were not evaluated.
- No source or personal data was sent to external services during the local scan.

## Tests and build evidence

- The v2.9.8-specific `tools/check-v298-signature-layout.py` assertions were evaluated against in-memory archive contents: **16/16 pass**. This verifies source-string assertions only.
- The archive contains static checks and `PageFormatChecks.kt`; they were not all executed as an Android build.
- No build was run: Gradle and `kotlinc` were unavailable, Android SDK was unset, and the archive lacks Unix `gradlew` and `gradle-wrapper.jar` (it includes `gradlew.bat`).
- No APK, generated PDF, device test, visual PDF comparison, external-reader test, print test, or backup/restore runtime test was performed.
- Legal/JDIH verification was blocked by DNS failures.

## Regression/compatibility risks

- Changing persistence or numbering can corrupt/duplicate old archive numbers unless migration and rollback are tested.
- New template schemas may break old drafts/archives if defaults and versioned decoding are not preserved.
- Typography, page splitting, signers, tables, and annexes can introduce clipping/regression across page sizes and orientations.
- Changes to issuer profiles must not silently alter existing village identity, logo/header, or signer settings.
- TTE-related code must continue to clearly distinguish prepared PDFs from certified signatures.
