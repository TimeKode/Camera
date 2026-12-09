# Kamera

Aplikasi kamera Android berbasis **Kotlin + Jetpack Compose + CameraX** dengan gaya antarmuka **Mornye Beta** (`minSdk 31`, `com.time.kamera`). Seluruh proses build dilakukan lewat **GitHub Actions**.

## Cara Mengambil APK dari GitHub Actions

1. Push kode ke branch `main` (atau buka Pull Request ke `main`).
2. Buka tab **Actions** di repository GitHub.
3. Pilih workflow **Android CI** terbaru yang berstatus hijau.
4. Gulir ke bagian **Artifacts**, lalu unduh **app-debug**.
5. Ekstrak file ZIP dan instal file `.apk` di perangkat Android (Android 12+).

## Font Inter Opsional

Untuk mengaktifkan font **Inter** lokal secara langsung, letakkan file `Inter-Regular.ttf`, `Inter-Medium.ttf`, `Inter-SemiBold.ttf`, dan `Inter-Bold.ttf` di `app/src/main/assets/fonts/`. Jika belum tersedia, aplikasi otomatis jatuh ke font sans-serif sistem tanpa error.
