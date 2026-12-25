#!/usr/bin/env python3
"""Static regression checks for v2.9.6 professional PDF layout refinement."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()
GRADLE = (ROOT / "app/build.gradle.kts").read_text()

checks = {
    "versionName 2.9.7": 'versionName = "2.9.7"' in GRADLE,
    "versionCode 17": "versionCode = 17" in GRADLE,
    "crest size reduced": "val logoSize = 54f" in MAIN,
    "kop heading uses tighter baseline": "headingY += 17f" in MAIN,
    "kop contact baseline tightened": "var contactY = headerTop + 64f" in MAIN,
    "header measurement matches renderer": "var contentBottom = headerTop + 57f" in MAIN and "maxOf(headerTop + 61f, contentBottom + 2.5f)" in MAIN,
    "metadata uses fixed colon column": "val colonX = left + 100f" in MAIN and "val valueX = left + 110f" in MAIN,
    "date text reduced": "textSize = 9f\n        textAlign = Paint.Align.RIGHT" in MAIN,
    "body line spacing tightened": "val lineHeight = 13.2f" in MAIN,
    "paragraph spacing tightened": "y += 4.5f" in MAIN,
    "body field labels use fixed colon column": "BODY_LABEL_COLON_OFFSET = 116f" in MAIN and "BODY_LABEL_VALUE_OFFSET = 126f" in MAIN,
    "wrapped body labels supported": "BODY_LABEL_MARKER" in MAIN and "labelPattern.matchEntire(paragraph)" in MAIN,
    "empty labeled body values omitted": "if (value.isNotBlank())" in MAIN,
    "signer vertical gap reduced": "row * 96f" in MAIN,
    "signature image bounds compact": "imageTop + 22f" in MAIN,
    "signer reserves compacted": "pdfSignerCount <= 3 -> 110f" in MAIN and "else -> 205f" in MAIN,
    "role line 2 remains independent": 'drawCenteredLines(signer.roleLine2' in MAIN,
    "two independent signer role form fields retained": 'label = { Text("Jabatan – baris 1") }' in MAIN and 'label = { Text("Jabatan – baris 2 (opsional)") }' in MAIN,
    "three-column unlimited signer pagination retained": "val columns = 3" in MAIN and "val extraSignerPages = if (pdfSignerCount > 6)" in MAIN,
    "archive retains role line 2": '.put("roleLine2", it.roleLine2)' in MAIN and 'value.optString("roleLine2")' in MAIN,
    "sakral header toggle retained": "letter.sakralHeader" in MAIN,
    "dynamic header address retained": "letter.address" in MAIN,
    "SVG remains direct vector renderer": "svg.renderToCanvas(canvas)" in MAIN,
    "PDF renderer lifecycle cleanup retained": "document.close()" in MAIN and "activePage?.let" in MAIN,
    "Gaya 1 and Gaya 2 retained": 'listOf("Gaya 1", "Gaya 2")' in MAIN,
    "preview uses same PDF generator": "createLetterPdf(" in MAIN and "renderPdfFirstPage(context, file)" in MAIN,
}
for label, ok in checks.items():
    print(("PASS" if ok else "FAIL") + "  " + label)
print(f"{sum(checks.values())}/{len(checks)} checks passed")
raise SystemExit(0 if all(checks.values()) else 1)
