# DOOM END SELLS — Android Native Project

Project Android native Kotlin + Jetpack Compose, offline-first.

## Status saat ini
Ini adalah **starter project Android sungguhan**, bukan file APK siap instal. APK belum dibangun atau diuji pada emulator/perangkat di lingkungan ini.

### Yang sudah diimplementasikan dalam source
- Native Android entry point dan navigasi Compose.
- Katalog produk seed lokal.
- Room database untuk produk, keranjang, dan pesanan.
- Tambah/hapus item keranjang dan checkout demo yang menyimpan order lokal.
- INFRALED software simulator (sensor virtual, deteksi objek virtual, night-vision UI).
- Retrofit API contract untuk unggah order.
- WorkManager periodic worker yang mencoba sinkronisasi order ketika jaringan tersedia.
- Glass-inspired dark luxury UI.

## Penting: konfigurasi backend
`API_BASE_URL` pada `app/build.gradle.kts` masih menggunakan domain placeholder:
`https://api.doomendsells.example/`

Agar sinkronisasi online sungguhan aktif, siapkan backend HTTPS dan endpoint:
- `POST /v1/orders`
- Request JSON: `localOrderId`, `createdAt`, `total`
- Response JSON: `serverOrderId`

Setelah backend siap, ganti `API_BASE_URL`. Jangan masukkan secret/API key ke source code aplikasi.

Saat ini checkout adalah **demo**, bukan pembayaran sungguhan. Belum ada autentikasi, gateway pembayaran, layanan pengiriman, streaming video, atau admin panel.

## Build APK

Alternatif build otomatis: workflow GitHub Actions disediakan di `.github/workflows/android-build.yml`. Setelah project di-push ke branch `main`, atau workflow dijalankan manual, unduh artifact `doom-end-sells-debug-apk` dari tab Actions.

Persyaratan:
- Android Studio versi yang mendukung AGP 9.2.
- JDK 17.
- Android SDK Platform 37 dan Build Tools yang sesuai.
- Koneksi internet saat Gradle pertama kali mengunduh dependencies.

Langkah:
1. Ekstrak ZIP project.
2. Android Studio → Open → pilih folder `DOOM-END-SELLS-Android`.
3. Tunggu Gradle Sync dan instal SDK yang diminta Android Studio.
4. Jalankan pada emulator/perangkat Android melalui Run.
5. Untuk APK: Build → Build Bundle(s) / APK(s) → Build APK(s).
6. APK debug biasanya muncul di `app/build/outputs/apk/debug/app-debug.apk`.

Wrapper properties disertakan. Jika Android Studio meminta wrapper script/JAR, buat wrapper dari instalasi Gradle lokal:
`gradle wrapper --gradle-version 9.4.1`
Lalu buka ulang project.

## Package
`com.doomendsells.app`

## Roadmap
Tahap berikutnya: backend nyata, login/session, sinkronisasi katalog dua arah, wishlist, alamat, checkout gateway, status pesanan, video feed, admin/catalog management, push notification, analytics, dan pengujian otomatis.

800 fitur adalah target backlog yang perlu dirinci, bukan klaim bahwa 800 fitur sudah tersedia.
