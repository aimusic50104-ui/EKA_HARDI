# Surat Desa Manusup Hilir v2.9.0 — Empty field rendering patch

## Build
- Nama versi tetap `2.9.0`; `versionCode` dinaikkan dari 9 ke 10 agar dapat dipasang sebagai pembaruan di atas build 2.9.0 sebelumnya.

## Perubahan
- Kolom metadata Nomor, Sifat, Lampiran, dan Perihal hanya dicetak bila nilainya tidak kosong/whitespace.
- Blok Kepada Yth., penerima, dan di Tempat hanya dicetak bila kolom Kepada diisi.
- Tanggal dan baris tanggal tidak lagi memakai fallback saat input tanggal kosong.
- Baris kop identitas yang kosong tidak dicetak.
- Isi surat kosong tidak menghasilkan teks placeholder.
- Blok penandatangan yang seluruh identitas dan asetnya kosong dilewati.
- Halaman lanjutan tidak mencetak judul kosong.

## Aturan nilai
- String kosong atau hanya spasi dianggap kosong dan tidak ditampilkan.
- Nilai eksplisit seperti `-`, `—`, `/`, atau teks lain dianggap terisi dan tetap dicetak.
- Pengosongan satu kolom tidak membatalkan seluruh surat; hanya elemen yang kosong yang dihilangkan.

## Verifikasi
- Pemeriksaan statis v2.9.0: 17 pemeriksaan.
- Regresi format halaman v2.8.0: 20 pemeriksaan.
- Regresi pengosongan field: 11 pemeriksaan.
- Build Android belum dapat dilakukan pada lingkungan ini karena Gradle, Kotlin compiler, Android SDK, dan Gradle Wrapper JAR tidak tersedia.


## Audit lanjutan berdasarkan PDF uji

- Perbaikan: `drawSvgContained` sekarang menerapkan `Canvas.clipRect(bounds)` sebelum merender SVG.
- Tujuan: membatasi seluruh path/transformasi SVG lambang, tanda tangan, dan stempel agar tidak keluar dari kotak aset dan menimpa teks atau elemen surat.
- Ukuran logo kop tetap 66 × 66 pt dan ditempatkan pada sisi kiri area kop.
- Validasi PDF uji: 1 halaman, ukuran F4 potret 609 × 935 pt; teks kop, metadata, isi, dan tanda tangan dapat diekstrak sebagai teks PDF.
- Batas verifikasi: belum dapat menjalankan build Android karena paket source tidak menyertakan `gradlew`/Gradle wrapper JAR dan lingkungan ini tidak menyediakan Android SDK. Pengujian pada perangkat tetap diperlukan.
