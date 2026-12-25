# Surat Desa Manusup Hilir v2.9.7

## Professional PDF Layout Refinement

- Reduced regional crest size and tightened government letterhead vertical rhythm.
- Aligned Nomor/Sifat/Lampiran/Perihal labels to a fixed colon/value column.
- Reduced date text size.
- Added fixed-column rendering for common identity labels in the body (Nama, Jabatan, NIK, etc.).
- Tightened body line height and paragraph spacing while retaining justified paragraphs.
- Reduced signer grid vertical gaps and signature/stamp image bounds.
- Kept the existing three-column signer grid, two independent role lines, overflow signer pages, and native SVG-to-PDF rendering.
- Kept the existing Gaya 1/Gaya 2 layouts, dynamic government identity, sacred header ON/OFF, manual margins, archive, backup, and PDF preview pipeline.

## Version
- applicationId: `com.aimusic.surat`
- versionName: `2.9.7`
- versionCode: `16`

## Build
GitHub Actions workflow: `.github/workflows/android-debug.yml`
- JDK 17, Android SDK 35, Gradle 8.9
- Static PDF layout regression checks
- `clean assembleDebug`
- AAPT package/version validation and SHA-256 checksum
