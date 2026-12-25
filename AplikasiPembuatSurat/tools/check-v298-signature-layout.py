from pathlib import Path
root = Path(__file__).resolve().parents[1]
s = (root / 'app/src/main/java/com/aimusic/surat/MainActivity.kt').read_text()
gradle = (root / 'app/build.gradle.kts').read_text()
checks = {
    'version name 2.9.8': 'versionName = "2.9.8"' in gradle,
    'version code 18': 'versionCode = 18' in gradle,
    'single signer anchored right': 'single -> right - 54f' in s,
    'adaptive two-column layout': 'val columns = when { count == 1 -> 1; else -> 2 }' in s,
    'manual signer reordering callback': 'onMoveSigner = { from, to ->' in s,
    'primary stamp only once in document': 'localIndex == 0 && startIndex == 0' in s,
    '4 cm stamp guide': 'val stampSize = 113.4f' in s,
    'stamp guide positioned left of signature': 'signatureRect.left - stampSize + 12f' in s,
    'wet-signature mode': 'CETAK_BASAH' in s and 'Ruang tanda tangan basah sengaja dibiarkan kosong' in s,
    'no uploaded signature image printed': 'tidak dicetak sebagai pengganti pengesahan fisik' in s,
    'electronic mode disclaims actual TTE': 'BELUM DITANDATANGANI ELEKTRONIK' in s,
    'archive saves signature mode': '.put("signatureMode", record.signatureMode)' in s,
    'archive defaults old records': 'item.optString("signatureMode", "CETAK_BASAH")' in s,
    'preview renders selected mode': 'signatureMode = signatureMode, showToastOnError = false' in s,
    'export passes selected mode': 'signatureMode = signatureMode' in s,
    'signature and stamp image imports retained': 'importImageAsset(context, it, "signature_$key")' in s and 'importImageAsset(context, it, "stamp_$key")' in s,
}
for label, ok in checks.items():
    print(('PASS' if ok else 'FAIL') + ' ' + label)
if not all(checks.values()):
    raise SystemExit(1)
