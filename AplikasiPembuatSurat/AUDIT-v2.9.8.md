# Audit v2.9.8 — Signature & Stamp Placement

## Perubahan terverifikasi secara statis

- Version name/code dinaikkan menjadi 2.9.8 / 18.
- Satu penandatangan ditempatkan pada sisi kanan bawah.
- Lebih dari satu penandatangan menggunakan tata letak dua kolom; pengguna dapat mengubah urutan dengan tombol Naikkan/Turunkan.
- Satu panduan cap berbentuk lingkaran 4 cm ditempatkan di kiri blok penandatangan pertama dan tidak diulang pada halaman lanjutan.
- Area tanda tangan diperbesar dan tidak bertumpuk dengan cap.
- Mode cetak basah mengosongkan area tanda tangan/cap untuk pengesahan fisik setelah dicetak.
- Mode elektronik menolak menempelkan gambar tanda tangan/cap dan menampilkan peringatan bahwa dokumen belum memiliki TTE.
- Mode disimpan pada arsip; arsip lama tanpa field tersebut memakai default CETAK_BASAH.
- Data gambar tanda tangan/cap lama tetap dipertahankan pada penyimpanan dan backup untuk kompatibilitas, tetapi tidak ditempelkan ke PDF.

## Batasan yang disengaja

- Aplikasi tidak menerbitkan TTE tersertifikasi dan belum terhubung dengan BSrE/penyelenggara TTE. Mode elektronik hanya menyiapkan PDF untuk proses TTE resmi.
- Diameter 4 cm dipakai sebagai panduan tata letak berdasarkan acuan cap perangkat daerah; ukuran cap Pemerintah Desa Manusup Hilir harus diverifikasi dengan contoh cap/ketentuan desa yang berlaku. Jangan anggap angka ini sebagai ketetapan khusus cap desa.
- Urutan jabatan ditentukan manual oleh operator. Aplikasi tidak menyimpulkan kewenangan berdasarkan nama jabatan.
- Belum ada katalog jenis surat atau matriks pejabat penandatangan, sehingga tata letak tidak diputuskan otomatis berdasarkan jenis surat. Matriks tersebut perlu ditetapkan sebelum fitur otomatis per jenis surat dibuat.

## Pengujian

- `tools/check-v298-signature-layout.py`: pemeriksaan statis perubahan v2.9.8.
- `tools/check-v297-integrity.py` dan `tools/check-v296-layout.py` adalah pemeriksaan regresi lama; beberapa assertion tata letak penandatangan sengaja berubah karena grid tiga kolom lama diganti.
- Build Gradle/Android dan uji perangkat tidak dijalankan karena source archive tidak menyertakan `gradlew` Unix maupun `gradle-wrapper.jar`, dan Gradle tidak tersedia pada lingkungan ini. APK belum diklaim berhasil dibangun.
