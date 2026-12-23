# Catatan Build APK Debug (Tahap 7) — MOPO

- **Proyek:** MOPO (`com.sentatsentut.mopo`)
- **Versi Aplikasi:** `versionName = "1.0.0"`, `versionCode = 1` *(rujukan: `04-aplikasi/app/build.gradle.kts:19-20` & `output-metadata.json`)*
- **Varian Build:** `debug` (lokal, **bukan** rilis Google Play Store, tanpa keystore produksi)
- **Tanggal Penyiapan Paket:** `2026-12-23`
- **Penanggung Jawab:** Fajar Hidayat (`security-devops`) — PT Sentat Sentut

---

## 1. Verifikasi Kesegaran APK vs Kode Sumber

Sesuai arahan, dilakukan pengecekan *timestamp* (`LastWriteTime`) terhadap seluruh file sumber Android dibandingkan `04-aplikasi/app/build/outputs/apk/debug/app-debug.apk`:

- **Waktu APK Sumber (`app-debug.apk`):** `2026-12-23 13:14:26`
- **File di `04-aplikasi/app/src/main/` lebih baru dari APK:** **`0` file.**
- **File Gradle (`app/build.gradle.kts`, `gradle/libs.versions.toml`) lebih baru dari APK:** **`0` file.**
- **File di `04-aplikasi/app/src/test/` lebih baru dari APK:** `1` file (`BilingualStringsQaTest.kt`, `2026-12-23 13:16:39`). File unit test **tidak** ikut dikemas ke dalam `app-debug.apk`.
- **Keputusan Build:** **Tidak dilakukan build ulang `assembleDebug`**, karena biner `app-debug.apk` hasil build Putaran 2 oleh Siti Rahma (`BUILD SUCCESSFUL 4m 13s`, `41/41` tes JVM lulus, `0` warning Kotlin) sudah **100% sinkron** dengan seluruh kode produksi `app/src/main/`.

---

## 2. Identitas, Ukuran & Checksum APK Debug Final

File disalin (**copy**, tidak dipindahkan) ke folder rilis proyek:

| Properti | APK Asal (Output Gradle) | APK Paket Rilis (Salinan Gerbang 3) |
| :--- | :--- | :--- |
| **Lokasi File** | `04-aplikasi/app/build/outputs/apk/debug/app-debug.apk` | `06-keamanan-rilis/apk/mopo-v1.0.0-debug.apk` |
| **Ukuran (Byte)** | `26.878.592` byte | `26.878.592` byte |
| **Ukuran (MiB / MB)** | `25,63 MiB` (`26,88 MB`) | `25,63 MiB` (`26,88 MB`) |
| **Batas GitHub (`< 100 MB`)** | Aman | **Aman (`< 100 MB`)** |
| **LastWriteTime** | `12/23/2026 13:14:26` | `12/23/2026 13:14:26` |
| **SHA-256 Checksum** | `EC87BE56055FB7F7DBF7929D92FBF291C316E71FEA5834B4C02E213169AFC1EC` | `EC87BE56055FB7F7DBF7929D92FBF291C316E71FEA5834B4C02E213169AFC1EC` |
| **Verifikasi Identik** | — | **UKURAN MATCH (`True`) & SHA-256 MATCH (`True`)** |

---

## 3. Metadata Build (`output-metadata.json`)

```json
{
  "version": 3,
  "artifactType": { "type": "APK", "kind": "Directory" },
  "applicationId": "com.sentatsentut.mopo",
  "variantName": "debug",
  "elements": [
    {
      "type": "SINGLE",
      "filters": [],
      "attributes": [],
      "versionCode": 1,
      "versionName": "1.0.0",
      "outputFile": "app-debug.apk"
    }
  ],
  "elementType": "File",
  "minSdkVersionForDexing": 26
}
```

- **Konfigurasi SDK (`app/build.gradle.kts`):** `minSdk = 26` (Android 8.0), `targetSdk = 36`, `compileSdk = 37`, `buildToolsVersion = "36.0.0"`.
- **Konfigurasi Stack:** Kotlin `2.2.10`, AGP `9.3.3`, KSP `2.2.10-2.0.2`, Jetpack Compose BOM `2025.08.01`, Room `2.7.2` (`version = 2`, `exportSchema = true`), DataStore Preferences `1.1.7`.

---

## 4. Ringkasan Hasil Uji & Cakupan yang Belum Diuji

| Jenis Pengujian | Status Aktual | Sumber Bukti |
| :--- | :--- | :--- |
| Build Debug (`assembleDebug`) | **Berhasil** *(Putaran 2)* | `05-pengujian/hasil-tes.md` (`BUILD SUCCESSFUL 4m 13s`, 0 warning Kotlin) |
| Unit Test JVM (`testDebugUnitTest`) | **Lulus (`41/41`)** | `05-pengujian/hasil-tes.md` (10 kelas tes, 0 gagal, 0 skip) |
| Backend Lokal (`test_backend.py`) | **Lulus (`10/10`)** | `05-pengujian/hasil-tes.md` (`90,97 dtk`) |
| Uji UI Instrumented (`connectedDebugAndroidTest`) | **`belum diuji`** | Tidak tersedia emulator/perangkat Android aktif di terminal |
| Uji Instalasi & Fungsi di HP Fisik (Android 8.0+ / API 26+) | **`belum diuji`** | Menunggu uji perangkat nyata oleh Direktur/tim |
| Uji Persistensi *Force-Stop* Perangkat Nyata | **`belum diuji`** | — |
| Uji Android Keystore (`SessionTokenCipher`) di Perangkat Nyata | **`belum diuji`** | — |
| Uji Live Sync Emulator (`10.0.2.2:8085`) / HP USB (`adb reverse`) ↔ `server.py` | **`belum diuji`** | — |
| Uji Buka Link Review TikTok (`ACTION_VIEW`) di Perangkat Nyata | **`belum diuji`** | — |

---

## 5. Cara Verifikasi Integritas Lokal

Untuk memeriksa ulang integritas APK yang diserahkan (Windows PowerShell):

```powershell
Get-FileHash 'D:\Kantor_Mobile\proyek\2026-12-mopo\06-keamanan-rilis\apk\mopo-v1.0.0-debug.apk' -Algorithm SHA256
# Hash wajib sama persis dengan:
# EC87BE56055FB7F7DBF7929D92FBF291C316E71FEA5834B4C02E213169AFC1EC
```

> **Catatan Gerbang Persetujuan 3:** APK debug ini **BELUM dinyatakan selesai** dan **BELUM diizinkan untuk `git push`** ke `https://github.com/TokDETok/MOPO.git` hingga disetujui secara eksplisit oleh **Direktur (Pak Richard)** pada `daftar-periksa-rilis.md`.
