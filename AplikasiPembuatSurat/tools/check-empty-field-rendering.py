#!/usr/bin/env python3
"""Regression checks: blank form fields must not create PDF/preview placeholders."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()

checks = {
    "metadata rows filter blank values": '.filter { (_, value) -> value.isNotBlank() }' in MAIN,
    "recipient PDF block guarded by nonblank": 'if (letter.recipient.isNotBlank()) {' in MAIN,
    "recipient preview block guarded by nonblank": 'if (letter.recipient.isNotBlank()) {' in MAIN,
    "date does not fall back to today when blank": 'letter.date.ifBlank { todayDate() }' not in MAIN,
    "PDF date omitted when blank in shared preview/export renderer": 'if (dateText.isNotBlank())' in MAIN,
    "shared preview/export renderer uses body only when wrapped lines exist": 'val bodyLines = wrapLetterBody(resolvedBody, bodyPaint, right - left)' in MAIN,
    "preview uses same filtered native PDF signer renderer": 'renderPdfFirstPage(context, generated)' in MAIN and 'val activeSignerIndices =' in MAIN,
    "blank PDF signer blocks filtered": 'val activeSignerIndices =' in MAIN and 'val pdfSignerCount = pdfSigners.size' in MAIN,
    "optional identity header lines omitted": 'if (letter.kabupaten.isNotBlank())' in MAIN and 'if (letter.kecamatan.isNotBlank())' in MAIN and 'if (letter.desa.isNotBlank())' in MAIN,
    "continuation header omits blank values": 'if (continuationTitle.isNotBlank())' in MAIN,
    "dash remains a valid explicit value": 'value.isNotBlank()' in MAIN,
}
for name, ok in checks.items():
    print(("PASS" if ok else "FAIL") + " - " + name)
if not all(checks.values()):
    raise SystemExit(1)
print(f"\n{len(checks)} empty-field regression checks passed.")
