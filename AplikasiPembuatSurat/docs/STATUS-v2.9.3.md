# Status v2.9.3 – Professional Letter Layout & Logo Rendering Fix

## Implemented in source
- SVG rendering now parses the SVG, requires a valid viewBox, computes a proportional fit, clips to the logo/signature bounds, and renders vector paths directly to the PDF Canvas without creating a Bitmap.
- If a selected crest fails during PDF rendering, the renderer retries with the bundled `logo_daerah_manusup.svg`; fallback failure is surfaced rather than silently omitting the crest.
- Metadata labels use a measured shared column width, so colons and values align for Nomor, Sifat, Lampiran, and Perihal.
- Kop address-to-rule gap reduced from 6 pt to 3 pt; date text reduced to 9.5 pt.
- Metadata row spacing reduced to 14 pt; body line height reduced to 14.5 pt.
- Signer reserve and signer block geometry compacted for one-row and two-row signature layouts.
- Content-based pagination and continuation-page rendering are retained.
- Version metadata updated to 2.9.3 / versionCode 13.

## Validation performed
- Static regression checks in `tools/check-v293-layout.py`.
- SVG source checks: bundled crest contains vector paths and is normalized with an explicit viewBox at runtime.
- Source-level checks confirm that PDF SVG rendering does not create a Bitmap.

## Validation still required
- Android Gradle assembleDebug/assembleRelease and APK installation.
- Device test with Sakral Kop ON/OFF and custom SVG, PNG, and JPG crest selections.
- Visual inspection of one-page short letters and multi-page long letters on F4/A4/Letter.
- Verify logo visibility, signer spacing, metadata alignment, and preview/export parity on the target Android device.

No APK is claimed as built or device-tested in this environment.
