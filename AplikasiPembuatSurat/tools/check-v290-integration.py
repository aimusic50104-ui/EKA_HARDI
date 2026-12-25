#!/usr/bin/env python3
"""Static integration checks for Surat Desa Manusup Hilir v2.9.0."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()
GRADLE = (ROOT / "app/build.gradle.kts").read_text()

checks = {
    "versionName 2.9.0": 'versionName = "2.9.0"' in GRADLE,
    "versionCode 10 (upgrade build)": "versionCode = 10" in GRADLE,
    "AndroidSVG dependency": "com.caverock:androidsvg-aar:1.4" in GRADLE,
    "Sifat field in model": "val nature: String = \"Biasa\"" in MAIN,
    "Lampiran field in model": 'val attachment: String = "-"' in MAIN,
    "Sifat form label": 'Text("Sifat surat")' in MAIN,
    "Lampiran form label": 'Text("Lampiran")' in MAIN,
    "Sifat included in PDF metadata": '"Sifat" to letter.nature' in MAIN,
    "Lampiran included in PDF metadata": '"Lampiran" to letter.attachment' in MAIN,
    "Sifat persisted": '.putString("nature", letter.nature)' in MAIN,
    "Lampiran persisted": '.putString("attachment", letter.attachment)' in MAIN,
    "Legacy defaults": 'nature = json.optString("nature", "Biasa")' in MAIN and 'attachment = json.optString("attachment", "-")' in MAIN,
    "Kop centered to page content": "val textCenter = center" in MAIN,
    "SVG vector renderer": "svg.renderToCanvas(canvas, bounds)" in MAIN,
    "SVG asset strict gate": "isGenuineSvg(context, uri)" in MAIN,
    "Raster PDF draw path removed": "drawBitmapContained" not in MAIN and "canvas.drawBitmap" not in MAIN,
    "SVG-only picker": 'arrayOf("image/svg+xml")' in MAIN,
}
for name, ok in checks.items():
    print(("PASS" if ok else "FAIL") + " - " + name)
if not all(checks.values()):
    raise SystemExit(1)
print(f"\n{len(checks)} static integration checks passed.")
