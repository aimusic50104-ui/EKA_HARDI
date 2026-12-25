# v2.9.8 — Official Government Signature & Stamp Placement

- Tata letak satu penandatangan di kanan bawah dan beberapa penandatangan adaptif dua kolom.
- Urutan pejabat dapat diubah manual.
- Area panduan cap tunggal 4 cm di kiri penandatangan utama; tidak diulang pada halaman lanjutan.
- Mode cetak basah dan persiapan TTE dipisahkan; gambar tanda tangan/cap tidak ditempelkan ke PDF.
- Mode pengesahan ikut disimpan dalam arsip dan kompatibel dengan arsip lama.
- Catatan: aplikasi belum menerbitkan TTE tersertifikasi.

# Changelog

## v2.9.5 — Dynamic Signature Forms & Grid Layout
- Menambahkan kolom Jabatan baris 1 dan Jabatan baris 2 (opsional) yang independen untuk setiap pejabat.
- Baris jabatan kedua hanya dicetak jika diisi; kolom kosong tidak menghasilkan teks placeholder.
- Memperbarui penyimpanan preferensi dan arsip JSON untuk menyimpan baris jabatan kedua, dengan kompatibilitas data lama.
- Menetapkan grid tanda tangan tiga kolom secara konsisten: pejabat 1 kiri, pejabat 2 tengah, pejabat 3 kanan.
- Pejabat ke-4 sampai ke-6 mengisi baris kedua dari kiri ke kanan; pejabat berikutnya berlanjut ke halaman tanda tangan berikutnya dengan pola grid yang sama.
- Pratinjau dan ekspor PDF tetap menggunakan renderer PDF native yang sama.
- Mempertahankan Gaya Surat 1/2, kop Sakral ON/OFF, kop dinamis, margin manual, backup, arsip, serta tanda tangan dan stempel SVG.


## v2.8.0 — Audit dan Penyempurnaan Format Halaman
- Menyatukan dimensi F4, A4, Letter, orientasi, dan margin dalam model geometri halaman yang dapat diuji.
- Margin manual 0,0–5,0 cm diterapkan persis; desimal titik dan koma diterima.
- Menghapus batas minimum margin tersembunyi dan menambahkan validasi input/area isi.
- Pratinjau mengikuti rasio ukuran kertas dan orientasi serta menampilkan inset margin yang diskalakan.
- Ekspor PDF, halaman lanjutan, footer, dan Print Framework menggunakan geometri halaman yang konsisten.
- Perubahan margin disimpan langsung dan tetap disertakan dalam backup serta arsip.
- Seluruh fitur v2.7.0 dipertahankan.

## v2.7.0 — Penandatangan Dinamis Tanpa Batas
- Mengganti pilihan tetap 1/2/3 pejabat dengan tombol Tambah Pejabat dan Hapus.
- Menambahkan formulir per pejabat: teks pengantar bebas, jabatan, nama, dan NIP/identitas.
- Teks pengantar per pejabat dapat diisi dengan “Mengetahui”, “Membuat Pernyataan”, “Disahkan”, atau teks lain; kolom boleh kosong.
- Pratinjau tanda tangan ditata maksimal tiga kolom per baris.
- PDF mendukung seluruh pejabat; enam blok pertama ditampilkan di halaman akhir isi surat dan sisanya dilanjutkan pada halaman tanda tangan berikutnya.
- Data penandatangan, teks pengantar, tanda tangan, dan stempel disimpan dalam preferensi serta arsip.
- Format arsip lama tetap dibaca; data intro yang tidak ada pada arsip lama dianggap kosong.
- Fitur kop proporsional, kop dinamis, dan Sakral Kop ON/OFF tetap dipertahankan.

## 2.9.0 — PDF vektor penuh (implementasi source)
- PDF strict-vector: lambang, tanda tangan, dan stempel yang digunakan pada PDF harus berupa SVG mandiri; PNG/JPG ditolak dengan pesan aset yang perlu diganti.
- SVG dirender langsung sebagai path/shape ke Canvas PDF. Tidak ada jalur `drawBitmap` pada generator PDF.
- SVG boleh dirasterisasi hanya untuk pratinjau Compose; rasterisasi pratinjau tidak masuk ke PDF.
- Teks kop surat dipusatkan terhadap lebar halaman, sementara lambang tetap berada di sisi kiri.
- Menambahkan form Sifat dan Lampiran pada tab Dokumen; nilainya tampil pada pratinjau/PDF dan disimpan di draft serta arsip.
- Nomor versi Android dinaikkan menjadi 2.9.0 (versionCode 9).
- Build APK belum diverifikasi pada lingkungan ini karena Android SDK dan Gradle executable/wrapper JAR tidak tersedia.


## v2.9.1 – Final PDF Layout & Vector Integrity
- Pemilihan lambang, tanda tangan, dan stempel dialihkan ke pemilih gambar/Galeri (`image/*`); aset disalin ke penyimpanan privat aplikasi agar tidak bergantung pada izin URI sementara.
- Backup/pemulihan tetap memakai pemilih dokumen; ekspor dan pembukaan PDF tidak diubah.
- Kop Sakral ON sekarang mewajibkan lambang SVG yang valid. PDF tidak lagi diam-diam dibuat tanpa lambang. PNG/JPG tetap tidak diterima pada ekspor PDF vektor.
- Tata letak PDF dipadatkan: ukuran teks isi disesuaikan, spasi paragraf diperkecil, jarak metadata dirapatkan, dan blok tanda tangan dibuat lebih ringkas.
- Isi surat menggunakan perataan kiri-kanan; baris terakhir paragraf tetap rata kiri.
- Placeholder [Nama Desa], [Nama Kecamatan], dan [Nama Kabupaten] otomatis mengambil identitas desa aktif pada pratinjau dan PDF.
- Pratinjau dirapatkan agar lebih dekat dengan ukuran tipografi PDF.
- Versi aplikasi dinaikkan menjadi 2.9.1.

Catatan verifikasi: APK belum dibangun pada lingkungan ini karena Gradle Wrapper JAR, Gradle executable, dan Android SDK tidak tersedia. Source telah diperbarui; pengujian build Android tetap perlu dijalankan pada lingkungan Android/Gradle.


## v2.9.2 – PDF lifecycle, bundled SVG & import stability
- Fixed PdfDocument cleanup so an unfinished page is safely finished before close; partial files are removed after rendering failures.
- Moved PDF preview generation off the Compose main thread to Dispatchers.IO.
- Bundled the village/regional crest as SVG fallback and normalize missing SVG viewBox.
- Added bounded image import and bounded SVG validation; PNG/JPG selection no longer enters the SVG text parser.
- Preserved existing form, archive, backup, margin, Sakral header, and dynamic signer features.


## v2.9.3 – Professional Letter Layout & Logo Rendering Fix
- Logo SVG dirender langsung sebagai vektor ke Canvas PDF dengan viewport dan skala proporsional yang eksplisit.
- Jika SVG logo pilihan tidak dapat dirender, renderer mencoba kembali menggunakan logo SVG bawaan; kegagalan dicatat pada log aplikasi.
- Kolom Nomor, Sifat, Lampiran, dan Perihal menggunakan lebar label terukur sehingga tanda titik dua dan nilai sejajar.
- Jarak alamat ke garis kop dipersempit; ukuran tanggal dikecilkan menjadi 9,5 pt.
- Jarak metadata, baris isi surat, dan blok tanda tangan dipadatkan tanpa menghilangkan pemenggalan halaman otomatis.
- Area tanda tangan dipadatkan dengan penyesuaian posisi aset, nama, NIP, dan jarak antarbaris penandatangan.
- Versi aplikasi dinaikkan menjadi 2.9.3 (versionCode 13).
- Validasi build Android dan uji visual perangkat tetap diperlukan sebelum rilis APK.

## v2.9.4 – Pilihan Gaya Surat 2
- Tambah pilihan layout Standar dan Resmi Berjudul.
- Gaya 2 menampilkan judul dan nomor surat terpusat setelah kop serta tanggal di atas tanda tangan.
- Simpan preferensi gaya ke draft dan arsip.

## v2.9.4.1 – Kotlin Compilation Fix & Build Verification
- Fixed Compose preview smart-cast compilation by snapshotting the delegated `preview` state into immutable local `previewResult` and using that value consistently.
- Hardened GitHub Actions source selection: build now requires the exact v2.9.4 source ZIP and rejects missing/duplicate archives instead of selecting the first ZIP found.
- Added pre-build assertions for `versionName=2.9.4`, `versionCode=14`, and the smart-cast fix.
- Build pipeline runs `clean assembleDebug`, validates APK package/version/size, and uploads the APK with SHA-256 checksum.
- Added static regression checks covering Gaya 1 and Gaya 2 selection, rendering branches, and style persistence.

## v2.9.7 — Final Visual Synchronization & Functional Integrity

- Repaired the full image asset path for officer signatures and stamps.
- Added in-app raster image wrapping to standalone SVG files with embedded data URIs. This preserves source pixels; it is not falsely described as path-traced vector artwork.
- PDF signature/stamp rendering now accepts SVG and Android-decodable raster assets, while government crest remains a true SVG path asset.
- Preview decodes raster-backed SVG wrappers and continues to use the first page of the same generated PDF.
- Backup v3 preserves SharedPreferences value types and includes the private image asset directory; restore remains compatible with v2 backups.
- Preserved three-column signer flow, continuation pages, Gaya 1/Gaya 2, and existing PDF pagination.
- Added v2.9.7 static integrity checks. Device-level rendering and APK build still require GitHub Actions / Android environment validation.
