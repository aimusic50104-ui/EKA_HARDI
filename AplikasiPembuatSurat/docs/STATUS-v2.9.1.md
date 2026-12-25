# Status v2.9.1 – Final PDF Layout & Vector Integrity

## Implemented
- Asset image selection uses Android GetContent with `image/*` (Gallery/photo picker). Selected assets are copied into the app-private `files/letter-assets` folder to preserve availability across sessions and archive operations.
- Backup import/export continues to use document picker; PDF output/opening flow remains document/PDF-specific.
- Sakral Kop ON requires a non-empty, genuine standalone SVG crest. Any supplied raster or non-vector signature/stamp is rejected before PDF generation.
- PDF body typography and paragraph spacing are compacted; paragraph lines are justified except the final line.
- Metadata and signature block spacing is tightened.
- Known identity placeholders are resolved from the active village identity in preview and PDF.
- App version is 2.9.1 / versionCode 11.

## Important limitations
- Gallery/photo pickers on many Android devices do not expose SVG files. A raster image can be selected from Gallery for preview, but strict vector PDF export will reject it. A valid SVG master crest/signature/stamp is still required for 100% vector output.
- Compose preview and native PdfDocument use corresponding shared content rules and compact metrics, but are not yet a pixel-identical rendering surface. Pixel-perfect parity requires rendering the actual generated PDF page into the preview component.
- The PDF renderer currently reserves room for up to six signers on the final content page; additional signers continue on dedicated signature pages. Long content may still paginate when it exceeds the usable page area.
- APK build was not run: this source package has no `gradle-wrapper.jar` or Unix `gradlew`, and the environment has no installed Gradle executable/Android SDK.

## Verification performed
- Source-level checks for Gallery launchers, SVG validation, mandatory crest, justified body renderer, placeholder replacement, and version metadata.
- Build and on-device PDF rendering remain pending in an Android build environment.
