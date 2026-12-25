#!/usr/bin/env python3
"""Regression checks for v2.9.5 two-line signer forms and three-column unlimited signature grid."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()
GRADLE = (ROOT / "app/build.gradle.kts").read_text()
WORKFLOW = (ROOT / ".github/workflows/android-debug.yml").read_text()

checks = {
    "version 2.9.5 / code 15": 'versionName = "2.9.5"' in GRADLE and "versionCode = 15" in GRADLE,
    "second role line exists in signer model": 'val roleLine2: String = ""' in MAIN,
    "role line 1 form is independent": 'label = { Text("Jabatan – baris 1") }' in MAIN,
    "optional role line 2 form exists": 'label = { Text("Jabatan – baris 2 (opsional)") }' in MAIN,
    "role line 2 stored in preferences": '.put("roleLine2", signer.roleLine2)' in MAIN,
    "role line 2 restored from preferences": 'item.optString("roleLine2")' in MAIN,
    "role line 2 stored in archive": '.put("roleLine2", it.roleLine2)' in MAIN,
    "role line 2 restored from archive": 'value.optString("roleLine2")' in MAIN,
    "role line 2 alone activates signer": 'signer.roleLine2.isNotBlank()' in MAIN,
    "PDF draws role line 2 separately": 'drawCenteredLines(signer.roleLine2' in MAIN,
    "fixed three-column grid": 'val columns = 3' in MAIN,
    "signature rows have readable vertical spacing": "row * 128f" in MAIN,
    "three-column row progression": 'val col = localIndex % columns' in MAIN and 'val row = localIndex / columns' in MAIN,
    "two-row signature page capacity": 'pdfSignerCount.coerceAtMost(6)' in MAIN and 'val extraSignerPages = if (pdfSignerCount > 6)' in MAIN,
    "extra signer pages continue after first six": 'val startIndex = 6 + extraPageIndex * 6' in MAIN,
    "preview and PDF share native PDF renderer": 'createLetterPdf(' in MAIN and 'renderPdfFirstPage(context, file)' in MAIN,
    "workflow runs v2.9.5 signer regression": 'check-signature-grid-v295.py' in WORKFLOW,
}
for label, ok in checks.items():
    print(("PASS" if ok else "FAIL") + "  " + label)
print(f"{sum(checks.values())}/{len(checks)} checks passed")
raise SystemExit(0 if all(checks.values()) else 1)
