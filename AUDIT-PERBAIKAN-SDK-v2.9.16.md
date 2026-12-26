# Audit dan perbaikan Android SDK — v2.9.16

## Temuan dari logs_140224878650.zip

Workflow gagal pada langkah `Set up Android SDK`, sebelum langkah Gradle/build Kotlin dijalankan.

Log menunjukkan konfigurasi paket:

```text
packages: tools platform-tools
```

Kemudian `setup-android@v3` menjalankan:

```text
sdkmanager tools
```

SDK Manager mengembalikan:

```text
Warning: Failed to find package 'tools'
sdkmanager failed with exit code 1
```

## Akar masalah

`android-actions/setup-android@v3` menggunakan daftar paket default yang mencakup `tools`. Paket SDK lama tersebut tidak tersedia di repository SDK yang dipakai runner. Ini bukan error dari Kotlin, font, atau format SK.

## Perubahan

Pada langkah `Set up Android SDK`, tetapkan daftar paket eksplisit:

- `platform-tools`
- `platforms;android-35`
- `build-tools;35.0.0`

Langkah instalasi SDK manual yang redundan dihapus karena paket ditangani oleh action tersebut. JDK 17, Gradle 8.9, validasi source v2.9.16, validasi kedua font, dan `assembleDebug` tetap dipertahankan.

## Status

- [x] Log dibaca dan akar masalah teridentifikasi.
- [x] YAML diperbarui untuk tidak meminta paket `tools`.
- [x] File workflow dan paket ZIP dibuat.
- [ ] Workflow belum dijalankan ulang di GitHub.
- [ ] Kompilasi APK belum terkonfirmasi.

Perbaikan ini mengatasi kegagalan SDK yang terlihat pada log. Hasil build berikutnya masih perlu diperiksa karena kemungkinan error kompilasi baru hanya akan terlihat setelah tahap SDK berhasil.
