# Audit report — Surat Desa Manusup Hilir v2.9.7

## Source reviewed
The supplied `Surat_Desa_Manusup_Hilir_v2.9.6_Professional_PDF_Layout_SOURCE.zip` (67 entries, ZIP integrity valid).

## Root causes confirmed
1. The image picker accepted `image/*`, but PDF export rejected every signature/stamp that was not a pure SVG path document.
2. The importer only recognized SVG, PNG, WebP, and JPEG extensions and treated all other image formats as unsupported.
3. Backup serialized every preference as text and explicitly omitted the image asset directory.

## Changes
- Added decoding-based image acceptance for raster formats supported by the Android device.
- Raster inputs are preserved byte-for-byte inside a standalone SVG data-URI wrapper. This is an SVG container, not a claim that raster pixels have become editable vector paths.
- PDF draws pure SVG assets as vectors and raster-backed assets as high-quality fitted bitmaps; the government crest continues to require a genuine SVG path source or falls back to the bundled government SVG.
- PDF preview reads raster-backed SVG wrappers.
- Backup format v3 retains Boolean, Int, Long, Float, String, and StringSet types and includes image assets. Restore supports both v2 and v3.
- Existing signer grid, pagination, Gaya 1/Gaya 2, and PDF lifecycle paths are retained.

## Validation status
- Static v2.9.7 regression script: run as part of source preparation.
- ZIP integrity: to be checked after packaging.
- Android clean assembleDebug, emulator/device tests, real PDF visual comparison, and GitHub Actions: not run in this local environment (Android SDK and Gradle executable are unavailable).
