# Surat Desa Manusup Hilir v2.9.0 — Desain PDF 100% Vektor

## Intent
Menyempurnakan source v2.8.0 agar kop surat benar-benar terpusat pada bidang halaman, formulir dokumen memiliki kolom Sifat dan Lampiran, dan PDF yang diekspor hanya berisi elemen vektor. Tujuan akhirnya adalah dokumen surat pemerintah yang tajam saat diperbesar, dapat dicari/disalin teksnya, dan konsisten pada pratinjau, ekspor, serta cetak.

## Goals
- Semua baris teks kop rata tengah terhadap lebar bidang surat; lambang tetap di kiri dan tidak menggeser pusat teks.
- Tambahkan input Sifat dan Lampiran yang dapat diedit, disimpan, diarsipkan, dicadangkan, dipulihkan, dipratinjau, dan dicetak.
- Render kop, garis, teks, dan seluruh elemen penandatangan dalam PDF sebagai vektor.
- Mendukung aset logo, tanda tangan, dan stempel SVG.
- Menolak ekspor vektor penuh jika aset raster PNG/JPG masih dipakai; tampilkan nama aset yang harus diganti.
- Mempertahankan seluruh fungsi v2.8.0: Sakral Kop ON/OFF, kop dinamis, F4/A4/Letter, Potret/Lanskap, margin manual, multi-halaman, penandatangan tanpa batas, arsip, backup, pemulihan, ekspor dan cetak.

## Non-goals
- Mengubah otomatis PNG/JPG menjadi SVG dengan tracing otomatis; hasil tracing tidak dijamin akurat dan bukan sumber vektor asli.
- Mengubah desain identitas visual atau isi surat yang sudah ada selain perataan kop dan kolom metadata.
- Menjamin printer fisik tanpa area non-cetak.

## Anti-goals
- Tidak boleh menyisipkan bitmap tersembunyi ke PDF vektor penuh.
- Tidak boleh mengklaim PDF 100% vektor bila terdapat image XObject/raster.
- Tidak boleh menghapus atau merusak arsip v2.8.0.

## Approaches considered
1. **SVG-only untuk aset grafis (dipilih):** teks dan garis digambar sebagai vektor melalui Android PDF Canvas; logo, tanda tangan, dan stempel diimpor sebagai SVG dan dirender langsung ke Canvas PDF melalui AndroidSVG. PNG/JPG lama tetap dapat dipratinjau/diarsipkan tetapi memblokir ekspor vektor penuh sampai diganti atau dilepas. Ini paling jujur dan paling dekat dengan tujuan 100% vektor.
2. **Konversi raster otomatis ke path:** mencoba men-trace PNG/JPG saat impor. Ditolak karena bentuk, detail lambang, tulisan kecil, dan tanda tangan bisa berubah; hasil tidak dapat dijamin akurat.
3. **PDF vector-campuran:** mempertahankan PNG/JPG dalam PDF. Ditolak karena bertentangan dengan keputusan 100% vektor.

## Design decisions
- Format aset grafis vektor utama adalah SVG. SVG harus divalidasi sebelum disimpan dan dibatasi pada fitur SVG yang didukung renderer.
- Tambahkan helper terpisah untuk membaca, memvalidasi, mengukur, mempratinjau, dan menggambar SVG ke `android.graphics.Canvas`.
- Pemilih aset logo/tanda tangan/stempel menerima `image/svg+xml` sebagai format yang diizinkan untuk ekspor vektor. Aset raster lama tetap terdeteksi sebagai legacy raster dan diberi status yang jelas.
- Ekspor dan cetak memanggil validasi aset yang sama. Jika aset yang terpasang bukan SVG atau rusak/tidak didukung, proses dihentikan dengan pesan yang menyebutkan jenis aset dan pejabat terkait.
- Audit sampel PDF yang tersedia pada percakapan (versi generator tidak dapat dipastikan): `pdfimages -list` menemukan satu image raster 1318×1193 beserta soft mask; `pdffonts` menunjukkan font yang diperiksa berstatus embedded; `pdftotext` berhasil mengekstrak teks. PDF v2.8.0 belum 100% vektor karena image XObject tersebut.
- PDF audit v2.9.0 menggunakan `pdfimages` untuk memastikan tidak ada gambar raster tertanam dan `pdffonts` untuk memeriksa font. Pengujian juga memeriksa teks hasil ekstraksi serta jumlah halaman.
- Font PDF harus dapat dipertahankan sebagai teks dengan font embedding. Jika Android `PdfDocument` pada perangkat uji tidak mengembed font secara konsisten, evaluasi library PDF vektor yang mendukung embedded TrueType sebelum mengklaim kelulusan.
- Tambahkan `sifat` (default `Biasa`) dan `lampiran` (default `-`) ke `LetterData`, form, preview, PDF, JSON draft, arsip, dan backup; pembacaan arsip lama menggunakan default tersebut.
- Semua teks kop dipusatkan pada `(left + right) / 2`; logo diletakkan di zona kiri yang terpisah dan teks boleh mengecil secara terukur bila nama wilayah panjang.

## Constraints
- Project native Android, Kotlin, Jetpack Compose, minSdk 26, compileSdk 35, JDK 17.
- Pertahankan geometri F4 609×935 pt, A4 595×842 pt, Letter 612×792 pt serta perilaku margin v2.8.0.
- `versionCode` dinaikkan menjadi 9 dan `versionName` menjadi `2.9.0`.
- Format backup dan arsip lama tetap kompatibel.

## Acceptance criteria
- Tiga baris kop mempunyai titik tengah yang sama dengan titik tengah bidang konten; lambang tidak mengubah titik tengah teks.
- Form Dokumen menampilkan Sifat dan Lampiran; nilainya terlihat pada preview/PDF dan tetap ada setelah simpan, arsip, backup, dan pemulihan.
- SVG valid untuk lambang, tanda tangan, dan stempel muncul di preview dan PDF dengan proporsi terjaga.
- Jika salah satu aset yang dipakai masih PNG/JPG atau SVG tidak valid, ekspor/cetak ditolak dengan pesan spesifik; tidak ada fallback bitmap diam-diam.
- PDF uji tidak memiliki raster image XObject (`pdfimages -list` kosong), teks dapat diekstrak (`pdftotext`), dan font diperiksa melalui `pdffonts`.
- Uji regresi membuktikan semua fitur v2.8.0 tetap tersedia dan format halaman/margin konsisten.
