# Aplikasi Pembuat Surat Desa Manusup Hilir — v2.9.5

Aplikasi Android native menggunakan Kotlin dan Jetpack Compose.

## Fitur
- Identitas pemerintah desa
- Template surat umum, undangan, keterangan, tugas, dan pengantar
- Editor nomor surat, Sifat, Lampiran, penerima, perihal, dan isi surat
- Pratinjau surat ukuran F4
- Penandatangan dinamis tanpa batas tetap, dengan formulir per pejabat: teks pengantar, jabatan baris 1 dan 2 terpisah, nama, dan NIP/identitas
- Penyimpanan draf lokal
- Ekspor PDF multi-halaman dengan pemenggalan teks berdasarkan lebar font
- Tanggal surat dapat diatur manual
- Identitas awal Kabupaten Kapuas, Kecamatan Mantangai, Desa Manusup Hilir
- Pratinjau tanggal mengikuti data surat
- Grid tanda tangan tetap tiga kolom: pejabat 1 kiri, pejabat 2 tengah, pejabat 3 kanan; pejabat ke-4 dan seterusnya mengisi baris berikutnya dari kiri ke kanan
- Jabatan setiap pejabat mendukung dua baris independen; baris kedua kosong tidak dicetak
- Cetak PDF mendeteksi jumlah halaman dokumen
- Arsip hingga 200 surat dengan penyimpanan identitas penandatangan dan pengaturan halaman
- Pencarian arsip berdasarkan judul, nomor, perihal, dan penerima
- Penomoran otomatis dari arsip (nomor dapat diedit)
- Backup/pemulihan data draf dan arsip dalam JSON
- Pemilihan lambang, tanda tangan, dan stempel SVG melalui Storage Access Framework
- PDF strict-vector: SVG digambar langsung pada Canvas PDF; PNG/JPG lama diblokir dari ekspor sampai diganti
- Teks kop dipusatkan terhadap bidang surat; Sifat dan Lampiran disimpan pada draf/arsip
- Cetak melalui Android Print Framework

## v2.9.5 — Dynamic Signature Forms & Grid Layout
- Setiap penandatangan memiliki dua kolom jabatan terpisah. Baris jabatan kedua opsional dan tidak dicetak jika kosong.
- Grid tanda tangan selalu memakai tiga kolom: indeks 1 di kiri, indeks 2 di tengah, indeks 3 di kanan. Indeks 4–6 mengisi baris kedua dari kiri ke kanan.
- Indeks di atas 6 diteruskan ke halaman lanjutan dalam pola tiga kolom yang sama.
- Pratinjau dan ekspor PDF memakai renderer PDF native yang sama.
- Version name `2.9.5`, version code `15`.

## Build melalui GitHub Actions

1. Buat repository baru di GitHub.
2. Unggah seluruh isi folder proyek ini ke repository (folder `.github/workflows` harus ikut diunggah).
3. Buka tab **Actions** di repository.
4. Pilih workflow **Android APK Build** lalu klik **Run workflow**, atau lakukan push ke branch `main`/`master`.
5. Setelah proses selesai, buka hasil workflow dan unduh artifact **Surat-Desa-Manusup-Hilir-v2.9.5-APK**. Artifact berisi APK debug.

## Build lokal
Buka folder proyek ini di Android Studio, gunakan JDK 17 dan Android SDK 35, lalu jalankan task `assembleDebug`. File Gradle Wrapper JAR tidak disertakan dalam arsip sumber ini; gunakan Gradle 8.9 terpasang atau pulihkan wrapper melalui Android Studio.

## Persyaratan proyek
- Android Gradle Plugin 8.7.3
- Gradle 8.9
- Kotlin 2.0.21
- Android SDK 35
- Minimum Android: API 26 (Android 8.0)

## Catatan backup
Backup JSON mencakup data draf dan arsip, tetapi tidak menanamkan file gambar. Pada perangkat baru, lambang, tanda tangan, dan stempel perlu dipilih ulang.

## Ikon aplikasi dan animasi loading
- Ikon launcher PNG tersedia pada seluruh folder `app/src/main/res/mipmap-*`.
- Master ikon PNG: `ikon-apk-manusup-hilir.png` dan `app-icon.png`.
- GIF loading: `app/src/main/res/drawable-nodpi/loading_surat_desa.gif`.
- Komponen Compose siap pakai: `GifLoadingIndicator` pada package `com.aimusic.surat.ui`.
- Dependensi GIF ditambahkan pada `app/build.gradle.kts`; lakukan Gradle Sync setelah membuka proyek.


## Pembaruan v2.4.0 — Header aplikasi
- Area judul aplikasi menerapkan `statusBarsPadding()` agar tidak tertutup status bar Android (jam, notifikasi, sinyal, dan baterai), termasuk perangkat dengan edge-to-edge pada Android 15 / target SDK 35.
- Header menampilkan identitas tambahan: “EKA PUSPITAWATI - SEKRETARIS DESA MANUSUP HILIR” tepat di bawah judul aplikasi, dengan ukuran lebih kecil dan warna putih lembut.
- Versi aplikasi dinaikkan menjadi 2.4.0 (versionCode 4).


## Versi 2.6.0
- Tipografi kop diperbesar dan logo diperkecil untuk keseimbangan visual.
- Penyesuaian diterapkan pada pratinjau dan PDF.


## Versi 2.7.0 — Penandatangan Dinamis Tanpa Batas
- Tombol tambah/hapus pejabat menggantikan pilihan tetap satu, dua, atau tiga penandatangan.
- Formulir per pejabat berisi teks pengantar bebas (opsional), jabatan, nama, dan NIP/identitas.
- Teks pengantar dicetak di atas jabatan penandatangan; contoh: Mengetahui, Membuat Pernyataan, atau Disahkan.
- Pratinjau menata penandatangan maksimal tiga kolom per baris.
- PDF menampilkan maksimal enam blok penandatangan per halaman; pejabat berikutnya dilanjutkan pada halaman tanda tangan tambahan.
- Data teks pengantar, jabatan, nama, identitas, tanda tangan, dan stempel disimpan dan dipulihkan melalui arsip.
- Versi aplikasi: versionCode 7, versionName 2.7.0.


## Versi 2.8.0 — Audit dan Penyempurnaan Format Halaman
- Ukuran halaman F4 (609 × 935 pt), A4 (595 × 842 pt), dan Letter (612 × 792 pt) memakai model geometri bersama.
- Orientasi Potret/Lanskap mengubah dimensi halaman dan rasio pratinjau.
- Margin atas, kanan, bawah, dan kiri menerima 0,0–5,0 cm; desimal titik dan koma didukung tanpa batas minimum tersembunyi.
- Validasi margin menolak nilai kosong, bukan angka, tak hingga, negatif, atau di atas 5 cm, serta area isi yang terlalu kecil.
- Pratinjau memakai rasio halaman terpilih dan inset margin yang diskalakan; konten dapat digulir di dalam bidang kertas.
- Ekspor PDF dan halaman lanjutan memakai nilai margin yang sama; footer multipage ditempatkan di dalam batas margin bawah.
- Pencetakan menggunakan dimensi media yang berasal dari pilihan ukuran dan orientasi; margin PDF tidak diterapkan ulang oleh Print Framework.
- Perubahan margin disimpan langsung ke preferensi dan ikut terbawa dalam backup/arsip.
- Catatan: printer fisik dapat memiliki area non-cetak meskipun margin PDF diatur 0 cm.
- Versi aplikasi: versionCode 8, versionName 2.8.0.


## Versi 2.9.0 — PDF vektor penuh (source implementation)
- Generator PDF tidak lagi memanggil `drawBitmap`; logo, tanda tangan, dan stempel yang digunakan harus SVG mandiri dan dirender langsung ke Canvas PDF melalui AndroidSVG.
- SVG dengan `<image>`, `<text>`, filter, `foreignObject`, script, data URI raster, atau referensi eksternal ditolak; ubah teks SVG menjadi path/outline terlebih dahulu. PNG/JPG lama tetap dapat dipakai sebagai sumber arsip/preview tetapi harus diganti atau dilepas sebelum ekspor/cetak PDF vektor.
- Pratinjau layar boleh merasterisasi SVG untuk Compose; hasil raster pratinjau tidak dipakai oleh generator PDF.
- Seluruh baris teks kop menggunakan titik tengah bidang konten halaman; zona lebar teks dibatasi agar tidak bertabrakan dengan logo di kiri.
- Form Sifat (default `Biasa`) dan Lampiran (default `-`) tersedia pada tab Dokumen, tampil di pratinjau/PDF, dan disimpan pada draf serta arsip. Arsip lama otomatis memakai nilai default.
- Panduan penggantian aset tersedia di `app/src/main/assets/vector/README.txt`.
- Pemeriksaan statis: `python3 tools/check-v290-integration.py`. Regresi geometri halaman: `tools/test-page-format.sh`.
- Audit hasil PDF perangkat: `tools/audit-pdf-vector.sh path/to/surat.pdf` (memerlukan Poppler).
- Status build: APK belum dihasilkan pada sesi pengembangan ini karena Android SDK dan Gradle executable/Gradle Wrapper JAR tidak tersedia di lingkungan. Jangan menganggap implementasi telah lolos build atau audit PDF runtime sebelum dijalankan melalui Android Studio/CI.


## v2.9.1 notes
Image assets are now selected through the Android image picker/Gallery and copied into app-private storage. The backup and PDF document flows remain separate. Strict vector export requires a standalone SVG crest whenever Sakral Kop is ON; PNG/JPG assets are not embedded into the PDF. See `docs/STATUS-v2.9.1.md` for verification and known limitations.


## v2.9.2 – PDF lifecycle and asset stability
The v2.9.1 device bug report showed repeated `IllegalStateException: Current page not finished!` exceptions in `PdfDocument.close()` from the PDF preview path. v2.9.2 now guards active-page cleanup, renders previews on an IO dispatcher, bundles the official crest as SVG fallback, normalizes SVG viewBox, and bounds image/SVG import sizes. PNG/JPG selections are handled as raster assets and never parsed as SVG; vector PDF output uses the bundled SVG crest when a raster crest is selected. See `docs/AUDIT-v2.9.1-PDF-BUGREPORT.md` and `docs/STATUS-v2.9.2.md`.


## v2.9.4 – Professional Letter Layout & Logo Rendering Fix
The PDF renderer now draws SVG assets directly to the PDF canvas using an explicit proportional viewport, retries a failing custom crest with the bundled vector crest, aligns metadata colons using measured label widths, tightens header/date/body spacing, and compacts signer blocks. Page splitting remains content-driven with signer space reserved. See `docs/STATUS-v2.9.4.md` and `tools/check-v293-layout.py`. Android Gradle/device validation is still required before an APK can be considered release-ready.


## Pilihan Gaya Surat (dipertahankan pada v2.9.5)
- Gaya 1: surat dinas standar.
- Gaya 2: judul dan nomor surat terpusat di bawah kop, tanggal di atas blok tanda tangan, dan penandatangan tunggal ditempatkan di sisi kanan.


## v2.9.7 — Image asset handling

- Pilih gambar melalui tombol Unggah Tanda Tangan / Unggah Stempel.
- Gambar raster yang dapat didekode Android dibungkus menjadi berkas SVG mandiri dengan data URI; piksel sumber tetap dipertahankan.
- SVG vektor murni digambar sebagai vektor. PNG/JPG/WebP dan format raster lain yang didukung perangkat digambar dengan kualitas bitmap pada PDF.
- SVG pembungkus raster bukan hasil tracing path. Untuk tanda tangan/stempel, pendekatan ini menjaga goresan, warna, dan detail sumber tanpa distorsi tracing.
- Backup v3 mencakup preferensi bertipe, arsip, dan folder aset gambar; pemulihan tetap menerima backup v2.
- Jalankan `python3 tools/check-v296-layout.py` dan `python3 tools/check-v297-integrity.py` sebelum build.
- Build APK melalui GitHub Actions workflow `.github/workflows/android-debug.yml` atau dengan Gradle 8.9 dan Android SDK 35.
