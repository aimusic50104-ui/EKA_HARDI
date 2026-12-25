# Status v2.9.4.1 – Kotlin Compilation Fix & Build Verification

## Perbaikan
- `preview` dari `produceState` disalin ke `val previewResult = preview` sebelum masuk ke konten Card.
- Cabang null, bitmap, dan pageCount seluruhnya menggunakan snapshot immutable tersebut. Ini menghilangkan smart-cast error pada delegated property.
- Workflow tidak lagi memilih ZIP pertama secara alfabetis/acak. Ia hanya menerima satu file bernama `Surat_Desa_Manusup_Hilir_v2.9.4_Pilihan_Gaya_Surat_2_SOURCE.zip`.
- Workflow memvalidasi versionName 2.9.4, versionCode 14, dan keberadaan patch Kotlin sebelum Gradle dijalankan.
- Workflow menjalankan `clean assembleDebug`, memeriksa applicationId/versionName/versionCode dan ukuran APK, lalu mengunggah APK serta checksum SHA-256.

## Regresi gaya surat
- Gaya 1 tetap menggunakan metadata standar.
- Gaya 2 tetap menggunakan judul surat rata tengah dan nomor tepat di bawah judul.
- Penyimpanan/pemulihan gaya pada draft dan arsip tetap aktif.

## Status build
- Pemeriksaan statis lokal dapat dijalankan melalui `python3 tools/check-v294-build-fix.py` dan `python3 tools/check-v293-layout.py`.
- Build Android final hanya dinyatakan berhasil setelah workflow GitHub Actions selesai dan artifact APK terverifikasi. APK belum boleh dianggap tersedia sebelum itu.
