#!/usr/bin/env python3
"""Static regression checks for v2.9.7 image import, PDF assets, backup, and legacy layout."""
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
MAIN = (ROOT / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text()
GRADLE = (ROOT / "app/build.gradle.kts").read_text()

checks = {
    "versionName 2.9.7": 'versionName = "2.9.7"' in GRADLE,
    "versionCode 17": "versionCode = 17" in GRADLE,
    "legacy preview shares PDF renderer": "createLetterPdf(" in MAIN and "renderPdfFirstPage(context, file)" in MAIN,
    "image import accepts general Android image decoding": "BitmapFactory.decodeByteArray(bytes, 0, bytes.size)" in MAIN,
    "raster-to-SVG data URI conversion": 'data:$safeMime;base64,$encoded' in MAIN and 'target.writeText(svg' in MAIN,
    "original SVG retained and validated": 'Regex("<svg\\\\b"' in MAIN and "ensureSvgViewBox(raw)" in MAIN,
    "raster signatures/stamps are no longer rejected by PDF": "PDF 100% vektor memerlukan aset SVG" not in MAIN,
    "PDF draws SVG vector and raster assets": "drawAssetContained(context, it, canvas" in MAIN and "drawSvgContained(context, uriString" in MAIN,
    "embedded raster decoder available": "data:(image/" in MAIN and "Base64.decode(data, Base64.DEFAULT)" in MAIN,
    "dynamic signer image assets restore from all preference keys": "prefs.all.forEach" in MAIN and "signatureUri" in MAIN and "stampUri" in MAIN,
    "crest supports raster and vector rendering": "drawAssetContained(context, crestUri, target, logoBounds)" in MAIN,
    "signature and stamp import buttons remain wired": 'onClick = onSignature' in MAIN and 'onClick = onStamp' in MAIN,
    "signature storage persists": 'putString("signatureUri$key", localUri)' in MAIN,
    "stamp storage persists": 'putString("stampUri$key", localUri)' in MAIN,
    "backup v3 includes typed preferences": 'surat-desa-backup-v3' in MAIN and 'string_set' in MAIN,
    "backup v3 includes image assets": '.put("assets", assets)' in MAIN and 'file.readBytes()' in MAIN,
    "restore remains backward-compatible with v2": 'format == "surat-desa-backup-v2" || format == "surat-desa-backup-v3"' in MAIN,
    "restore copies assets into app-private storage": 'File(assetDir, name).writeBytes(bytes)' in MAIN,
    "three-column dynamic signer layout retained": "val columns = 3" in MAIN and "val extraSignerPages = if (pdfSignerCount > 6)" in MAIN,
    "Gaya 1 and Gaya 2 retained": 'listOf("Gaya 1", "Gaya 2")' in MAIN,
    "existing PDF pagination retained": "val chunks = mutableListOf<List<String>>()" in MAIN and "totalPdfPages" in MAIN,
    "PDF lifecycle cleanup retained": "document.close()" in MAIN and "activePage?.let" in MAIN,
    "template placeholder validation retained": "resolveTemplatePlaceholders" in MAIN,
}
for label, ok in checks.items():
    print(("PASS" if ok else "FAIL") + "  " + label)
print(f"{sum(checks.values())}/{len(checks)} checks passed")
raise SystemExit(0 if all(checks.values()) else 1)
