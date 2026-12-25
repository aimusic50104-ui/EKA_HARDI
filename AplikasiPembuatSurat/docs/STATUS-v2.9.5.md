# Status Pengembangan v2.9.5

## Dynamic Signature Forms & Grid Layout

### Implementasi
- `SignerData` menambahkan `roleLine2` sebagai field terpisah.
- Formulir setiap pejabat memiliki `Jabatan – baris 1` dan `Jabatan – baris 2 (opsional)`.
- Baris kedua hanya digambar bila diisi. Data lama tetap kompatibel karena `roleLine2` yang tidak ada dibaca sebagai string kosong.
- Preferensi lokal dan arsip JSON menyimpan serta memulihkan `roleLine2`.
- Renderer PDF menggunakan grid tetap tiga kolom. Pejabat 1, 2, dan 3 berada pada kolom kiri, tengah, dan kanan; pejabat 4–6 berada pada baris kedua.
- Penandatangan di atas enam orang diteruskan ke halaman tanda tangan berikutnya dalam kelompok enam (tiga kolom x dua baris).
- Pratinjau aplikasi tetap merender halaman dari PDF native yang sama dengan ekspor.

### Pemeriksaan statis
- `tools/check-v295-build-fix.py`: 20/20 lulus.
- `tools/check-v293-layout.py`: 24/24 lulus.
- `tools/check-signature-grid-v295.py`: 16/16 lulus.

### Identitas build
- applicationId: `com.aimusic.surat`
- versionName: `2.9.5`
- versionCode: `15`
- Workflow: `.github/workflows/android-debug.yml`
- Source ZIP yang diharapkan workflow: `Surat_Desa_Manusup_Hilir_v2.9.5_Dynamic_Signature_Grid_SOURCE.zip`

### Status kompilasi
Kompilasi Android belum dapat dijalankan di lingkungan penyusunan ini karena Android SDK dan Gradle executable tidak tersedia, serta proyek tidak menyertakan Gradle Wrapper JAR. Workflow GitHub Actions sudah disiapkan untuk menjalankan `clean assembleDebug`, memverifikasi APK dengan AAPT dari Android SDK Build Tools, memeriksa identitas APK, membuat SHA-256, dan mengunggah artifact jika semua langkah berhasil.

### Uji perangkat yang masih diperlukan
1. Uji satu pejabat: tampil pada kolom kiri.
2. Uji dua pejabat: pejabat kedua pada kolom tengah.
3. Uji tiga pejabat: kiri, tengah, kanan.
4. Uji empat sampai enam pejabat: baris kedua mulai dari kiri.
5. Uji tujuh atau lebih pejabat: halaman tanda tangan lanjutan.
6. Kosongkan `Jabatan – baris 2`: tidak boleh ada teks atau baris kosong tercetak.
7. Isi `Jabatan – baris 2`: harus tampil tepat di bawah baris jabatan pertama.
8. Uji simpan, arsip, backup, dan pulihkan data untuk memastikan baris kedua tetap tersimpan.
9. Bandingkan pratinjau dengan seluruh halaman PDF hasil ekspor.
