ASET VEKTOR SURAT DESA MANUSUP HILIR — v2.9.0

Aplikasi menerima aset SVG mandiri untuk PDF vektor penuh:
- Lambang Kabupaten/Kota (SVG)
- Tanda tangan setiap pejabat (SVG)
- Stempel setiap pejabat (SVG)

SVG harus berisi path/shape/text vektor asli. Jangan hanya membungkus PNG/JPG ke dalam tag <svg>.
Jangan gunakan elemen <image>, data:image, referensi gambar eksternal, atau url() ke file gambar.
Gunakan path/vector yang bersih, viewBox yang benar, dan ukuran proporsional. Ubah seluruh teks menjadi path/outline sebelum ekspor; elemen text, filter, dan fitur non-statis ditolak demi konsistensi vektor.

Penggantian aset lama:
1. Siapkan ulang logo dari master resmi dalam SVG. Jangan tracing otomatis dari PNG kecil jika tersedia file master.
2. Tanda tangan: pindai/ambil tanda tangan dengan izin pejabat, lalu trace menjadi path SVG dan verifikasi bentuknya.
3. Stempel: minta master digital atau gambar ulang secara sah menjadi path SVG.
4. Unggah tiap SVG melalui tombol aset yang sesuai di tab Format.
5. Ekspor akan menolak aset PNG/JPG lama yang masih terpasang. Hapus/ganti aset lama terlebih dahulu.

Catatan: SVG hanya dirasterisasi untuk pratinjau layar. Generator PDF merender SVG langsung ke Canvas PDF.
