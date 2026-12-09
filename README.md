# Kamera

Aplikasi kamera Android berbasis **Kotlin + Jetpack Compose + CameraX** dengan gaya antarmuka **Mornye Beta** (`minSdk 31`, `com.time.kamera`). Seluruh proses build dilakukan lewat **GitHub Actions**.

## Cara Mengambil APK dari GitHub Actions

1. Push kode ke branch `main` (atau buka Pull Request ke `main`).
2. Buka tab **Actions** di repository GitHub.
3. Pilih workflow **Android CI** terbaru yang berstatus hijau.
4. Gulir ke bagian **Artifacts**, lalu unduh **app-debug**.
5. Ekstrak file ZIP dan instal file `.apk` di perangkat Android (Android 12+).

## Rilis Bertanda Tangan (Tag `v*`)

Untuk menghasilkan APK dan AAB bertanda tangan saat membuat tag rilis (misalnya `v0.1.0`), tambahkan 4 secrets berikut di **Settings → Secrets and variables → Actions**:

- `KEYSTORE_BASE64`: isi file `.jks`/`.keystore` dalam format Base64 (`base64 -w 0 release.keystore`).
- `KEYSTORE_PASSWORD`: password keystore.
- `KEY_ALIAS`: alias kunci di dalam keystore.
- `KEY_PASSWORD`: password untuk alias kunci tersebut.

Jika secrets belum diatur, workflow tetap berjalan dan menghasilkan artefak rilis tidak bertanda tangan (*unsigned*).
