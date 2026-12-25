#!/usr/bin/env python3
"""Static regression checks for v2.9.5 Kotlin/build selection and both letter styles."""
from pathlib import Path
import re

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()
GRADLE = (ROOT / "app/build.gradle.kts").read_text()
WORKFLOW = (ROOT / ".github/workflows/android-debug.yml").read_text()

checks = {
    "application versionName 2.9.5": 'versionName = "2.9.5"' in GRADLE,
    "application versionCode 15": "versionCode = 15" in GRADLE,
    "delegated preview snapshotted to immutable local": "val previewResult = preview" in MAIN,
    "null branch checks snapshot": "if (previewResult == null)" in MAIN,
    "bitmap rendering uses snapshot": "bitmap = previewResult.bitmap.asImageBitmap()" in MAIN,
    "page count uses snapshot": "if (previewResult.pageCount > 1)" in MAIN,
    "no unsafe delegated preview member access remains": not re.search(r"preview\.(?:bitmap|pageCount)", MAIN),
    "Gaya 1 and Gaya 2 selector remains": 'listOf("Gaya 1", "Gaya 2")' in MAIN,
    "Gaya 2 centered formal title remains": 'letter.style == "Gaya 2"' in MAIN and 'textAlign = Paint.Align.CENTER' in MAIN,
    "Gaya 2 number under title remains": 'Nomor : ${letter.number.trim()}' in MAIN,
    "Gaya 1 standard metadata remains": '"Nomor" to if (letter.style == "Gaya 2") "" else letter.number' in MAIN,
    "style persistence remains": '.put("style", letter.style)' in MAIN and 'json.optString("style", "Gaya 1")' in MAIN,
    "workflow names exact v2.9.5 ZIP": 'SOURCE_ZIP_NAME: Surat_Desa_Manusup_Hilir_v2.9.5_Dynamic_Signature_Grid_SOURCE.zip' in WORKFLOW,
    "workflow requires exactly one archive": '[[ ${#archives[@]} -ne 1 ]]' in WORKFLOW,
    "workflow validates source versionName": 'versionName = "2.9.5"' in WORKFLOW,
    "workflow validates source versionCode": 'versionCode = 15' in WORKFLOW,
    "workflow validates Kotlin fix": 'val previewResult = preview' in WORKFLOW,
    "workflow executes clean assembleDebug": 'clean assembleDebug' in WORKFLOW,
    "workflow verifies final APK package and version": "com.aimusic.surat' versionCode='15' versionName='2.9.5'" in WORKFLOW,
    "workflow publishes verified APK": "Surat_Desa_Manusup_Hilir_v2.9.5-debug.apk" in WORKFLOW,
}
for label, ok in checks.items():
    print(("PASS" if ok else "FAIL") + "  " + label)
print(f"{sum(checks.values())}/{len(checks)} checks passed")
raise SystemExit(0 if all(checks.values()) else 1)
