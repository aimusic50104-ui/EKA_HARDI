# Audit log build dan Source-Gabungan v2.9.16

## Kesimpulan
Source ZIP adalah proyek Gradle Android yang terstruktur di root arsip dan menargetkan `versionName 2.9.16`, `versionCode 26`. Pemeriksaan statis font v2.9.16 lulus 8/8.

Build GitHub Actions yang dilampirkan belum mencapai tahap kompilasi. Job bernama `Build APK debug v2.9.4` berhenti pada validasi arsip karena workflow mencari `Surat_Desa_Manusup_Hilir_v2.9.4.1_Kotlin_Build_Fix_SOURCE.zip`, sementara file yang ada bernama `AplikasiPembuatSurat-v2.9.16-times-new-roman.zip`. Workflow juga memeriksa versi lama `2.9.4` / code `14`.

## Temuan
1. Checkout repository berhasil pada branch `HARD`.
2. JDK 17 berhasil disiapkan.
3. Android SDK packages melewati langkah instalasi yang tercatat.
4. Gradle 8.9 berhasil disiapkan dari cache.
5. Validasi source gagal karena nama arsip yang diharapkan tidak ditemukan (`found 0`).
6. Build task `assembleDebug` tidak pernah dijalankan dalam log ini. Jadi log tidak membuktikan ada error Kotlin, resource, atau dependency saat kompilasi.
7. `Source-Gabungan.zip` memiliki `settings.gradle.kts`, `app/build.gradle.kts`, `MainActivity.kt`, dan dua font Times New Roman (Regular + Bold; masing-masing tersalin ke assets dan resources untuk dua renderer).
8. `Source.zip` adalah basis merge. `AplikasiPembuatSurat.zip` berisi proyek lama bersarang di `AplikasiPembuatSurat/` dengan versi 2.9.9. Merge mempertahankan dua file konflik dari Source.zip, yakni `MainActivity.kt` dan `app/build.gradle.kts`, sehingga versi 2.9.16 tidak ditimpa oleh versi 2.9.9.
9. Audit font statis pada hasil gabungan lulus 8/8.
10. Wrapper Gradle di ZIP tidak membawa bit executable pada metadata arsip. Workflow pengganti menggunakan Gradle 8.9 yang dipasang oleh action, sehingga tidak bergantung pada permission `gradlew`.

## Batasan
Build APK belum terverifikasi. Percobaan lokal tidak dapat mengunduh Gradle 8.9 karena DNS/jaringan tidak tersedia, dan lingkungan ini tidak memiliki Android SDK. Keberhasilan kompilasi baru dapat dipastikan setelah workflow diperbarui dan dijalankan di GitHub Actions.

## Perbaikan yang disediakan
File `.github/workflows/android-debug.yml` menggantikan validasi versi 2.9.4 dengan versi 2.9.16/code 26, menerima `Source-Gabungan.zip` (atau ZIP v2.9.16), memvalidasi struktur dan font, menjalankan `clean assembleDebug`, memeriksa APK, lalu mengunggah APK sebagai artifact.
