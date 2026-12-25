# Status v2.9.4 – Pilihan Gaya Surat 2

## Fitur baru
- Menambahkan pilihan Gaya 1 (Standar) dan Gaya 2 (Resmi Berjudul) pada panel Template.
- Gaya 2 memusatkan judul surat tebal/kapital di bawah garis kop dan menampilkan nomor surat tepat di bawah judul.
- Tanggal surat dipindahkan ke atas blok tanda tangan di sisi kanan.
- Gaya 2 tidak menggandakan nomor/perihal pada metadata standar.
- Gaya surat disimpan di preferensi, draft, arsip, dan struktur JSON backup yang sudah ada.
- Pratinjau tetap menggunakan renderer PDF native yang sama dengan ekspor/cetak.

## Fitur lama dipertahankan
- Sakral kop ON/OFF, kop dinamis, logo SVG vector, margin manual, format F4/A4/Letter, orientasi, arsip, backup, penandatangan dinamis, dan pagination otomatis.

## Validasi yang dilakukan
- Pemeriksaan sumber statis dan regresi layout.
- Pemeriksaan sinkronisasi style pada draft dan arsip.

## Belum diklaim
- APK belum dinyatakan berhasil dibangun atau diuji pada perangkat Android sampai proses Gradle dan uji perangkat selesai.
