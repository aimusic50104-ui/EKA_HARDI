# PDF Vektor Penuh v2.9.0 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Menghasilkan PDF surat desa 100% vektor dengan kop terpusat, formulir Sifat/Lampiran, dan aset grafis SVG tanpa merusak fitur v2.8.0.

**Architecture:** Pertahankan aplikasi Kotlin/Compose dan `PdfDocument` selama audit membuktikan font dapat di-embed dan PDF dapat bebas image XObject. Tambahkan lapisan asset SVG untuk validasi/render ke Canvas PDF, dan perluas model `LetterData` untuk Sifat/Lampiran. Jika uji font atau rendering SVG gagal pada `PdfDocument`, hentikan klaim penuh dan evaluasi backend PDF vektor dengan font embedding sebelum lanjut.

**Tech Stack:** Kotlin 2.0.21, Android Gradle Plugin 8.7.3, Jetpack Compose, Android `PdfDocument`, AndroidSVG, Android SDK 35, JDK 17.

**Spec:** `docs/superpowers/specs/2026-12-25-pdf-vektor-penuh-v2.9.0-design.md`

## Global Constraints
- `versionCode = 9`, `versionName = "2.9.0"`.
- Pertahankan minSdk 26 dan seluruh perilaku v2.8.0.
- Ukuran halaman F4 609×935 pt, A4 595×842 pt, Letter 612×792 pt; orientasi dan margin manual tidak berubah.
- PNG/JPG tidak boleh tertanam dalam PDF yang dinyatakan 100% vektor.
- Arsip/backup lama harus terbaca; nilai Sifat/Lampiran lama menggunakan default `Biasa` dan `-`.

## Review Focus
- SVG malformed, SVG dengan fitur/filter/teks/font yang tidak didukung, `<image>`, `foreignObject`, script, atau referensi eksternal: harus ditolak dengan pesan jelas, bukan fallback raster.
- SVG transparan dan rasio ekstrem: harus diposisikan proporsional tanpa terpotong.
- Arsip lama tanpa `sifat`/`lampiran`: harus pulih dengan default.
- Pengguna masih memakai logo/tanda tangan/stempel PNG: ekspor harus menjelaskan aset mana yang perlu diganti.
- Multi-halaman dan halaman lanjutan tanda tangan: seluruh margin, teks, dan aset SVG tetap vektor.

---

### Task 1: Audit backend PDF dan tetapkan bukti vektor

**Files:**
- Modify: `tools/check-v280-integration.py` (atau ganti dengan pemeriksaan v2.9 yang sesuai)
- Create: `tools/audit-pdf-vector.sh`
- Test: PDF sampel yang dihasilkan pada perangkat/emulator

**Interfaces:**
- Produces: pemeriksaan audit PDF berbasis `pdfimages`, `pdffonts`, dan `pdftotext`.

- [ ] Buat skrip audit yang menerima path PDF dan gagal jika `pdfimages -list` menemukan image XObject.
- [ ] Jalankan baseline pada PDF v2.8.0; catat raster logo/tanda tangan/stempel yang ditemukan.
- [ ] Periksa `pdffonts`; tentukan apakah teks font tertanam dan tetap selectable.
- [ ] Jika backend `PdfDocument` tidak dapat memenuhi font embedding, dokumentasikan blocker dan hentikan implementasi klaim 100% vektor sampai backend alternatif dipilih.

### Task 2: Tambahkan dukungan aset SVG

**Files:**
- Modify: `app/build.gradle.kts`
- Modify: `app/src/main/java/com/aimusic/surat/MainActivity.kt`
- Create: `app/src/main/java/com/aimusic/surat/VectorAsset.kt`
- Test: `app/src/test/java/com/aimusic/surat/VectorAssetTest.kt` (atau tes unit setara yang tersedia)

**Interfaces:**
- `VectorAsset` memuat URI, MIME type, status vektor/raster, dan ukuran intrinsik.
- `loadSvg(context: Context, uri: Uri): SVG` memvalidasi dan membaca SVG.
- `drawSvgContained(canvas: Canvas, svg: SVG, bounds: RectF)` menggambar SVG secara proporsional ke Canvas PDF.
- `validateVectorAssets(...)` mengembalikan daftar aset yang tidak memenuhi syarat ekspor.

- [x] Tambahkan dependensi AndroidSVG yang kompatibel dengan Android API 26.
- [ ] Tulis tes untuk SVG valid, XML rusak, file PNG, SVG tanpa ukuran intrinsik, dan SVG dengan ukuran ekstrem.
- [ ] Jalankan tes untuk memastikan kasus raster/malformed gagal.
- [x] Implementasikan pemuatan SVG, validasi dasar, pratinjau Compose, dan render langsung ke Canvas PDF.
- [x] Ubah pemilih logo, tanda tangan, dan stempel agar menerima SVG; PNG/JPG lama diblokir dari jalur PDF vektor.
- [ ] Pertahankan pratinjau raster legacy tanpa mengizinkan aset tersebut masuk PDF vektor penuh.

### Task 3: Form Sifat dan Lampiran serta persistensi

**Files:**
- Modify: `app/src/main/java/com/aimusic/surat/MainActivity.kt`
- Test: `tools/check-v290-integration.py`

**Interfaces:**
- `LetterData` menambah `sifat: String = "Biasa"` dan `lampiran: String = "-"`.
- `letterJson` dan `letterFromJson` menyimpan/membaca dua properti tersebut.

- [x] Tambahkan pemeriksaan integrasi statis untuk field Sifat/Lampiran di form, JSON, dan PDF.
- [x] Tambahkan state Compose dan kontrol input Sifat serta Lampiran pada tab Dokumen.
- [x] Sertakan dua nilai pada `LetterData`, simpan draf, arsip, dan pembacaan arsip lama dengan default.
- [ ] Pastikan arsip v2.8.0 yang tidak memiliki field baru memakai default `Biasa` dan `-`.
- [x] Tampilkan nilai dinamis pada preview dan metadata PDF; hapus hardcode `Biasa` dan `-`.

### Task 4: Pusatkan kop dan ganti rendering raster pada PDF

**Files:**
- Modify: `app/src/main/java/com/aimusic/surat/MainActivity.kt`
- Modify: `app/src/main/java/com/aimusic/surat/VectorAsset.kt`

**Interfaces:**
- `drawLetterHeaderAndMetadata(...)` menggunakan pusat bidang konten sebagai pusat seluruh baris kop.
- `drawSigners(...)` menggunakan `drawSvgContained` untuk tanda tangan dan stempel.

- [ ] Tambahkan pemeriksaan sumber untuk memastikan `textCenter == (left + right) / 2f` dan tidak bergantung pada `logoSize`.
- [x] Ubah posisi tiga baris kop ke pusat bidang konten, dengan zona logo kiri dan pengukuran lebar teks.
- [x] Ganti jalur PDF logo dengan render SVG langsung.
- [x] Ganti jalur PDF tanda tangan dan stempel ke SVG langsung untuk semua pejabat.
- [x] Pastikan tidak ada pemanggilan `drawBitmap` pada jalur generator PDF.

### Task 5: Gate ekspor/cetak, audit multi-halaman, dan rilis v2.9.0

**Files:**
- Modify: `app/src/main/java/com/aimusic/surat/MainActivity.kt`
- Modify: `app/build.gradle.kts`
- Modify: `README.md`
- Modify: `CHANGELOG.md`
- Test: `tools/audit-pdf-vector.sh`
- Test: `tools/check-v290-integration.py`

**Interfaces:**
- `validateVectorAssets` dipanggil bersama sebelum ekspor dan cetak.
- Pesan validasi mencantumkan kategori/nomor pejabat untuk setiap aset raster atau SVG tidak valid.

- [x] Tambahkan gate aset SVG pada fungsi PDF yang dipakai bersama oleh ekspor dan cetak.
- [x] Validasi dijalankan melalui generator PDF yang dipakai bersama oleh tombol Ekspor PDF dan Cetak.
- [x] Naikkan versi aplikasi ke `versionCode 9`, `versionName 2.9.0`.
- [x] Perbarui README, changelog, dan panduan aset SVG.
- [x] Jalankan pemeriksaan integrasi statis v2.8.0/v2.9.0 dan uji geometri halaman.
- [ ] Hasilkan PDF sampel dari perangkat/emulator dengan SVG untuk logo, tanda tangan, dan stempel; audit tanpa image XObject, teks dapat diekstrak, font embedding valid, halaman lanjutan dan margin benar. (Menunggu build/perangkat.)
- [ ] Build APK debug. (Tidak dapat dijalankan di lingkungan ini karena Android SDK/Gradle wrapper tidak tersedia.)
