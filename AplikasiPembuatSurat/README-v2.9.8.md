# Surat Desa Manusup Hilir v2.9.8

## Official Government Signature & Stamp Placement

Versi 2.9.8 memusatkan revisi pada blok pengesahan dokumen:

- Satu penandatangan ditata di kanan bawah.
- Beberapa penandatangan ditata adaptif dalam dua kolom; urutan mengikuti urutan pejabat pada panel Format.
- Area cap tunggal disediakan di sebelah kiri blok penandatangan pertama. Lingkaran 4 cm merupakan panduan tata letak umum, bukan penetapan ukuran resmi cap Pemerintah Desa Manusup Hilir.
- Ruang tanda tangan diperbesar.
- Mode **Cetak + tanda tangan basah** menyediakan ruang kosong untuk tanda tangan basah dan cap fisik setelah dokumen dicetak. Gambar tanda tangan/cap yang diunggah tidak ditempelkan ke PDF.
- Mode **Dokumen elektronik / TTE** tidak menampilkan gambar tanda tangan atau cap dan memberi peringatan bahwa PDF belum ditandatangani secara elektronik.
- Aplikasi ini belum terintegrasi dengan penyelenggara TTE tersertifikasi; mode TTE adalah persiapan dokumen, bukan penerbitan TTE yang sah.
- Mode pengesahan ikut disimpan dalam arsip; arsip lama otomatis dibaca sebagai mode cetak basah.

## Kompatibilitas dan batasan

- Version code: 18; version name: 2.9.8.
- Struktur arsip lama tetap kompatibel; field `signatureMode` bersifat opsional dan memiliki default `CETAK_BASAH`.
- Data gambar tanda tangan dan cap lama tetap disimpan untuk menjaga kompatibilitas arsip/backup, tetapi tidak dicetak dalam kedua mode.
- Penandatanganan TTE yang sah memerlukan integrasi dengan layanan/penyelenggara TTE resmi dan sertifikat elektronik yang berlaku.
- Urutan pejabat adalah urutan yang diatur pengguna pada daftar pejabat; aplikasi tidak menebak hierarki jabatan atau jenis surat secara otomatis.

Catatan tata letak: susunan otomatis saat ini beradaptasi menurut jumlah penandatangan (1 orang di kanan bawah; lebih dari satu memakai dua kolom). Urutan jabatan dapat diubah dengan tombol Naikkan/Turunkan pada panel Format. Aplikasi tidak mengklasifikasikan jenis surat secara otomatis karena belum ada katalog jenis surat dan matriks pejabat penandatangan yang ditetapkan desa. Untuk penerapan per jenis surat, gunakan aturan/matriks kewenangan desa yang telah disahkan.
