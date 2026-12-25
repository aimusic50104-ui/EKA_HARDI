# Audit PDF dan Bug Report v2.9.1

Tanggal laporan perangkat: 25 Desember 2026. Perangkat: Infinix X6853, Android 16.
Paket: `com.aimusic.surat`, versi terpasang 2.9.1.

## Bukti PDF
- 1 halaman, ukuran 609 x 935 pt (F4 portrait), PDF 1.4, 55.181 byte.
- `pdfimages -list` tidak menemukan image XObject. Lambang daerah tidak tertanam pada PDF yang diuji.
- Font tertanam: Roboto Type 3, NotoSerif CID TrueType, NotoSerif-Bold Type 3.
- Teks kop rata tengah; alamat kop relatif kecil; metadata/titik dua perlu jarak konsisten; blok tanda tangan dan area bawah terlalu longgar.
- Tidak ada bukti bahwa logo PNG/SVG masuk sebagai gambar raster di PDF ini.

## Bukti bug report
Sembilan FATAL EXCEPTION untuk `com.aimusic.surat` pada 25 Desember 2026 memiliki akar yang sama:
`java.lang.IllegalStateException: Current page not finished!`
Stack trace menunjuk `PdfDocument.close()` -> `createLetterPdf(MainActivity.kt:1553)` -> `LetterPreview(MainActivity.kt:1000)`.

Akar masalah: jalur error saat menggambar halaman dapat keluar sebelum `finishPage(page)`, tetapi blok `finally` tetap memanggil `document.close()` tanpa menyelesaikan halaman aktif. Pembuatan PDF pratinjau juga berjalan langsung di dalam `remember` pada main thread Compose.

## Perbaikan v2.9.2
- Lacak halaman aktif dan selesaikan dengan `finishPage()` secara aman sebelum `close()`.
- `close()` dibungkus cleanup defensif; file parsial dihapus jika render gagal.
- Pratinjau PDF dibuat melalui `produceState` pada `Dispatchers.IO`, bukan saat komposisi UI di main thread.
- Renderer menerima `List`/`Map` snapshot biasa, bukan membaca state Compose dari worker thread.
- Logo SVG bawaan Kabupaten Kapuas dibundel sebagai aset aplikasi. Jika logo belum dipilih atau PNG/JPG dipilih, PDF tetap memakai logo SVG bawaan agar keluaran tetap vektor dan aplikasi tidak crash.
- SVG yang tidak memiliki `viewBox` dinormalisasi dari lebar/tinggi intrinsiknya.
- Impor gambar dibatasi 25 MB; SVG divalidasi maksimal 10 MB. PNG/JPG diperlakukan sebagai gambar raster, tidak pernah dibaca sebagai XML.

## Batas verifikasi
Build APK dan uji perangkat Android belum dijalankan pada lingkungan ini. Pemeriksaan source-level bukan pengganti uji build, ekspor PDF, Galeri, dan cetak pada perangkat nyata.
