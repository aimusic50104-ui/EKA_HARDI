# Desain v2.8.0 — Audit dan Penyempurnaan Format Halaman

## Intent
Membuat pengaturan ukuran kertas, orientasi, dan margin menjadi satu konfigurasi yang konsisten untuk pratinjau, ekspor PDF, pencetakan, arsip, dan backup. Tujuannya agar nilai yang dimasukkan pengguna benar-benar sama dengan geometri halaman yang dihasilkan.

## Goals
- Mendukung F4 (609 × 935 pt), A4 (595 × 842 pt), dan Letter (612 × 792 pt).
- Mendukung Potret dan Lanskap dengan pertukaran lebar/tinggi.
- Menerapkan margin atas, kanan, bawah, dan kiri secara tepat pada rentang 0,0–5,0 cm.
- Menerima desimal dengan titik maupun koma.
- Menolak input kosong, non-numerik, di luar rentang, dan konfigurasi yang menyisakan area isi tidak layak (lebar ≤120 pt atau tinggi ≤250 pt).
- Membuat pratinjau memakai rasio halaman terpilih dan memperlihatkan margin melalui inset konten yang diskalakan.
- Menggunakan geometri yang sama untuk setiap halaman PDF dan footer berada di dalam batas margin bawah.
- Menyimpan perubahan margin segera, serta mempertahankan pengaturan di arsip dan backup.
- Mempertahankan seluruh fitur v2.7.0, termasuk kop Sakral ON/OFF, kop dinamis, dan penandatangan dinamis.

## Non-goals
- Tidak mengubah isi surat, tipografi kop, model penandatangan, atau alur arsip selain memastikan pengaturan halaman tetap tersimpan.
- Tidak menjamin printer fisik dapat mencetak sampai tepi kertas ketika margin PDF disetel 0 cm; batas area cetak perangkat tetap berlaku.
- Tidak mengubah format media Letter/F4 yang telah digunakan kecuali menyatukan definisinya.

## Approaches
1. **Patch terpisah di UI, PDF, dan print:** perubahan cepat, tetapi rawan perhitungan berbeda dan regresi.
2. **Satu model geometri halaman bersama (dipilih):** fungsi murni Kotlin menghitung dimensi, orientasi, margin, rasio pratinjau, dan validasi; UI, PDF, serta print menggunakan hasil yang sama. Ini paling sesuai untuk konsistensi lintas keluaran dan dapat diuji tanpa Android.
3. **Render pratinjau dari PDF aktual:** paling identik dengan ekspor, tetapi memerlukan pembuatan ulang PDF saat setiap input berubah dan lebih berat untuk perangkat; tidak dipilih untuk versi ini.

## Design decisions
- Tambahkan `PageFormat.kt` berisi model halaman dan parser/validator murni.
- Margin diparse dengan normalisasi koma menjadi titik; tidak ada minimum tersembunyi. Nilai valid inklusif 0,0 sampai 5,0 cm.
- Lebar area isi harus lebih dari 120 pt dan tinggi area isi lebih dari 250 pt.
- Pratinjau menjadi bidang kertas dengan rasio lebar/tinggi sesuai ukuran dan orientasi, konten digulir di dalam bidang, dan padding dihitung dari margin cm terhadap skala lebar pratinjau.
- PDF dan pencetakan memakai ukuran halaman yang sama. PDF menyematkan margin; Print Framework tetap memakai `NO_MARGINS` agar margin tidak diterapkan dua kali.
- Perubahan margin disimpan segera ke SharedPreferences. Format backup JSON yang ada tetap kompatibel.

## Constraints
- Kotlin 2.0.21, Android Gradle Plugin 8.7.3, compileSdk 35, minSdk 26.
- Tidak menambah dependensi runtime.
- Pertahankan source Android Kotlin dan seluruh fitur v2.7.0.
