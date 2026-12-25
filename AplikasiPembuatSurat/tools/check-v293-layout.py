#!/usr/bin/env python3
from pathlib import Path
import re
root = Path(__file__).resolve().parents[1]
source = (root / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()
gradle = (root / "app/build.gradle.kts").read_text()
svg = (root / "app/src/main/assets/logo_daerah_manusup.svg").read_text()
checks = {
    "versionName 2.9.5": 'versionName = "2.9.5"' in gradle,
    "versionCode 15": "versionCode = 15" in gradle,
    "bundled SVG crest exists": '<svg' in svg and '<path' in svg,
    "SVG viewBox normalized": "ensureSvgViewBox(raw)" in source,
    "SVG uses explicit viewBox": "svg.documentViewBox" in source,
    "SVG renders directly to PDF canvas": "svg.renderToCanvas(canvas)" in source,
    "SVG renderer does not rasterize": "Bitmap.createBitmap" not in source[source.index("private fun drawSvgContained"):source.index("private fun drawSigners")],
    "custom crest failure retries bundled crest": "Logo pilihan gagal dirender; memakai SVG bawaan" in source,
    "metadata column measured dynamically": "rows.maxOfOrNull { labelPaint.measureText(it.first) }" in source,
    "colon column shared": "val colonX = left + labelWidth + 7f" in source,
    "date size 9.5pt": "textSize = 9.5f\n        textAlign = Paint.Align.RIGHT" in source,
    "address gap tightened": "contentBottom + 3f" in source,
    "compact body line height": "val lineHeight = 14.5f" in source,
    "compact signer row": "row * 128f" in source,
    "signer reserve adapts to two signature rows": "pdfSignerCount <= 3 -> 136f" in source and "bottom - if (pdfSignerCount <= 3) 136f else 264f" in source,
    "content-driven page chunks retained": "while (offset < bodyLines.size)" in source,
    "continuation pages retained": "chunks.forEachIndexed" in source and "top + 45f" in source,
    "PDF lifecycle cleanup retained": "activePage?.let" in source and "document.close()" in source,
    "Gaya 2 selector exposed": 'listOf("Gaya 1", "Gaya 2")' in source,
    "Gaya 2 title centered": 'textAlign = Paint.Align.CENTER' in source and 'SURAT KETERANGAN' in source,
    "Gaya 2 number below title": 'Nomor : ${letter.number.trim()}' in source,
    "Gaya 2 date above signature": 'letter.style == "Gaya 2" && letter.date.isNotBlank()' in source,
    "style persisted to archive": '.put("style", letter.style)' in source,
    "style restored from archive": 'json.optString("style", "Gaya 1")' in source,
}
for name, ok in checks.items():
    print(("PASS" if ok else "FAIL") + "  " + name)
print(f"{sum(checks.values())}/{len(checks)} checks passed")
raise SystemExit(0 if all(checks.values()) else 1)
