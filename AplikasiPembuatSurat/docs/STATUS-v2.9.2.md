# Status v2.9.2 – PDF Lifecycle & Asset Stability

## Implemented in source
- PDF page lifecycle guarded with an active-page reference and safe cleanup.
- Preview PDF rendering moved to an IO coroutine worker.
- Renderer input snapshots use immutable `List`/`Map` interfaces.
- Bundled `logo_daerah_manusup.svg` is the default vector crest when no valid custom SVG is available.
- SVG viewBox normalization based on intrinsic width/height.
- Bounded image import (25 MB) and SVG parsing (10 MB).
- PNG/JPG are not interpreted as SVG; when selected as crest, the vector PDF uses the bundled SVG fallback.
- Version metadata updated to 2.9.2 / versionCode 12.

## Validation still required
- Android Gradle build and APK installation.
- Device test for repeated Compose recomposition and PDF preview.
- Gallery PNG/JPG selection, SVG selection where supported, and invalid/oversized asset handling.
- Confirm regional logo appears in PDF and does not overlap text.
- Inspect exported PDF with `pdfimages -list`, `pdffonts`, and visual print preview.

No APK is claimed as built in this environment.
