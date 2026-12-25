#!/usr/bin/env python3
"""Static integration checks for Surat Desa Manusup Hilir v2.9.2."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()
GRADLE = (ROOT / "app/build.gradle.kts").read_text()

checks = {
    "versionName 2.9.2": 'versionName = "2.9.2"' in GRADLE,
    "versionCode 12": "versionCode = 12" in GRADLE,
    "Gallery picker for crest": 'crestLauncher.launch("image/*")' in MAIN,
    "Gallery picker for signatures": 'signatureLauncher.launch("image/*")' in MAIN,
    "Gallery picker for stamps": 'stampLauncher.launch("image/*")' in MAIN,
    "Image assets copied to app-private storage": 'File(context.filesDir, "letter-assets")' in MAIN,
    "Backup still uses document picker": 'ActivityResultContracts.OpenDocument()' in MAIN,
    "Sakral ON has bundled SVG fallback": 'bundledCrestUri(context)' in MAIN,
    "All supplied visual assets validated as SVG": 'isGenuineSvg(context, uri)' in MAIN,
    "Native SVG renderer retained": 'svg.renderToCanvas(canvas, bounds)' in MAIN,
    "PDF body uses justified lines": 'drawJustifiedLine(canvas, line, bodyPaint' in MAIN,
    "Paragraph final line remains left aligned": 'continuesParagraph' in MAIN,
    "Compact body leading": 'val lineHeight = 15f' in MAIN,
    "Identity placeholders replaced": 'resolveTemplatePlaceholders(letter.body, letter)' in MAIN,
    "Preview rendered from native PDF": 'renderPdfFirstPage(context, file)' in MAIN,
    "Preview uses same createLetterPdf renderer": 'val generated = createLetterPdf(' in MAIN,
    "Preview generation runs off main thread": 'withContext(Dispatchers.IO)' in MAIN,
    "PdfDocument active page cleanup": 'activePage?.let { page -> runCatching { document.finishPage(page) } }' in MAIN,
    "PdfDocument close safely guarded": 'runCatching { document.close() }' in MAIN,
    "Bundled crest asset exists": (ROOT / "app/src/main/assets/logo_daerah_manusup.svg").exists(),
    "SVG viewBox normalized": 'private fun ensureSvgViewBox(source: String)' in MAIN,
    "No bitmap PDF embedding": 'canvas.drawBitmap' not in MAIN,
    "Metadata includes Sifat and Lampiran": '"Sifat" to letter.nature' in MAIN and '"Lampiran" to letter.attachment' in MAIN,
    "Signer list remains dynamic": 'signers: SnapshotStateList<SignerData>' in MAIN,
    "PDF print uses selected paper format": 'PageFormatSpec.forSelection(paperSize, orientation)' in MAIN,
}
for name, ok in checks.items():
    print(("PASS" if ok else "FAIL") + " - " + name)
if not all(checks.values()):
    raise SystemExit(1)
print(f"\n{len(checks)} v2.9.2 static integration checks passed.")
