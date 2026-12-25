#!/usr/bin/env python3
"""Static regression checks for v2.9.2 fixes based on the v2.9.1 device bug report."""
from pathlib import Path
ROOT = Path(__file__).resolve().parents[1]
SRC = ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt"
GRADLE = ROOT / "app/build.gradle.kts"
ASSET = ROOT / "app/src/main/assets/logo_daerah_manusup.svg"
src = SRC.read_text(encoding="utf-8")
gradle = GRADLE.read_text(encoding="utf-8")
checks = {
    "versionName 2.9.2": 'versionName = "2.9.2"' in gradle,
    "versionCode 12": "versionCode = 12" in gradle,
    "PDF preview runs on IO dispatcher": "withContext(Dispatchers.IO)" in src,
    "PDF page lifecycle tracks active page": "var activePage: PdfDocument.Page? = null" in src,
    "unfinished page cleanup before close": "activePage?.let { page -> runCatching { document.finishPage(page) } }" in src,
    "document close cannot mask render failure": "runCatching { document.close() }" in src,
    "partial PDF removed on error": "outputFile?.delete()" in src,
    "default bundled crest is available": "private fun bundledCrestUri(context: Context)" in src and ASSET.exists(),
    "SVG viewBox normalization": "private fun ensureSvgViewBox(source: String)" in src,
    "PNG/JPG never parsed as SVG text": 'if (extension == "svg")' in src,
    "bounded import size": "total <= maxBytes" in src,
    "bounded SVG validation": "10 * 1024 * 1024" in src,
}
for label, ok in checks.items():
    print(("PASS" if ok else "FAIL") + " - " + label)
failed = [label for label, ok in checks.items() if not ok]
print(f"\n{len(checks)-len(failed)}/{len(checks)} checks passed")
raise SystemExit(1 if failed else 0)
