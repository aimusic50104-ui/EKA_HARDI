from pathlib import Path

root = Path(__file__).resolve().parents[1]
source = (root / "app/src/main/java/com/aimusic/surat/MainActivity.kt").read_text(encoding="utf-8")
gradle = (root / "app/build.gradle.kts").read_text(encoding="utf-8")

checks = {
    "decimal keyboard": "KeyboardType.Decimal" in source,
    "margin validation shown": "formatError" in source,
    "selected page dimensions shown": "${selectedPage.widthPt} × ${selectedPage.heightPt} pt" in source,
    "preview receives selected paper": "paperSize = paperSize" in source[source.index("LetterPreview("):],
    "preview receives margins": "margins = previewMargins" in source,
    "preview uses page aspect ratio": ".aspectRatio(pageSpec.aspectRatio)" in source,
    "preview applies scaled margin insets": "margins.leftCm * dpPerCm" in source and "margins.bottomCm * dpPerCm" in source,
    "PDF uses shared page geometry": "PageFormatSpec.forSelection(paperSize, orientation)" in source[source.index("private fun createLetterPdf"):source.index("private fun wrapLetterBody")],
    "print uses shared page dimensions": "PageFormatSpec.forSelection(paperSize, orientation)" in source[source.index("private fun printPdf"):],
    "old hidden top margin clamp removed": "maxOf(2.0f, marginTop" not in source,
    "old hidden right margin clamp removed": "maxOf(2.0f, marginRight" not in source,
    "old hidden bottom margin clamp removed": "maxOf(2.0f, marginBottom" not in source,
    "old hidden left margin clamp removed": "maxOf(2.5f, marginLeft" not in source,
    "margin settings persist immediately": all(f'putString("{key}", it)' in source for key in ("marginTop", "marginRight", "marginBottom", "marginLeft")),
    "archive stores all margin values": all(f'"{key}"' in source[source.index("private fun archiveRecordJson"):source.index("private fun readArchive")] for key in ("marginTop", "marginRight", "marginBottom", "marginLeft")),
    "archive restores all margin values": all(f'optString("{key}"' in source[source.index("private fun readArchive"):source.index("private fun letterJson")] for key in ("marginTop", "marginRight", "marginBottom", "marginLeft")),
    "backup exports preferences": 'prefs.all.forEach' in source and '"draft"' in source,
    "PDF footer follows bottom margin": "bottom - 4f, footer" in source,
    "version name 2.9.0": 'versionName = "2.9.0"' in gradle,
    "version code 10 (2.9.0 patch)": "versionCode = 10" in gradle,
}
failed = [name for name, passed in checks.items() if not passed]
for name, passed in checks.items():
    print(f"{'PASS' if passed else 'FAIL'}: {name}")
if failed:
    raise SystemExit(f"{len(failed)} integration checks failed")
print(f"PASS: {len(checks)} integration checks")
