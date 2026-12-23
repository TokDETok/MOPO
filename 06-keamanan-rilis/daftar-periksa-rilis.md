# Daftar Periksa Rilis APK Debug — PT Sentat Sentut

> **Aturan Wajib:**
> - Setiap centang `[x]` harus berdasarkan pemeriksaan atau eksekusi nyata. Jika belum diuji/dijalankan, biarkan `[ ]` dan tulis eksplisit **`belum diuji`**.
> - **GERBANG PERSETUJUAN 3:** APK debug **TIDAK BOLEH** dinyatakan selesai sebelum Direktur (Richard) menyetujui daftar periksa ini.
> - **IZIN GIT PUSH:** Jangan melakukan `git push` ke GitHub sebelum Direktur memberi izin secara eksplisit.

---

## 1. Informasi Build
- **Nama Proyek:** MOPO (`2026-12-mopo`, `com.sentatsentut.mopo`)
- **Versi APK Debug:** `v1.0.0-debug` (`versionCode = 1`, `versionName = "1.0.0"`)
- **Tanggal Pemeriksaan:** `2026-12-23`
- **Penanggung Jawab:** `security-devops` (Fajar Hidayat)
- **Lokasi APK Debug Lokal:** `06-keamanan-rilis/apk/mopo-v1.0.0-debug.apk` *(salinan identik dari `04-aplikasi/app/build/outputs/apk/debug/app-debug.apk`)*
- **Ukuran File APK:** `26.878.592` byte (`25,63 MiB` / `26,88 MB`) — *Aman `< 100 MB` untuk GitHub*
- **SHA-256 Checksum:** `EC87BE56055FB7F7DBF7929D92FBF291C316E71FEA5834B4C02E213169AFC1EC`

---

## 2. Kepatuhan Standar PT Sentat Sentut
- [x] `minSdk` diatur ke **26 (Android 8.0)** sesuai standar perusahaan *(bukti: `app/build.gradle.kts:17` & `output-metadata.json`)*.
- [x] Aplikasi dibangun menggunakan **Kotlin, Jetpack Compose, MVVM, dan Room Database** *(Kotlin `2.2.10`, Compose BOM `2025.08.01`, Room `2.7.2` v2 `exportSchema = true`, `1.json` & `2.json` tersedia)*.
- [x] Tidak ada Firebase, cloud publik, API eksternal berbayar, SDK iklan/pelacak, Retrofit, maupun OkHttp *(pengecualian khusus MOPO disetujui Direktur `2026-12-16`: Backend Lokal Python stdlib `04-backend-lokal/data/` dengan fallback 100% offline Room v2)*.
- [x] Tidak ada izin `INTERNET` yang tidak diperlukan di `AndroidManifest.xml` — *(Pengecualian khusus MOPO disetujui Direktur `2026-12-16`: izin `INTERNET` aktif khusus untuk backend lokal loopback; `network_security_config.xml` memblokir cleartext HTTP ke seluruh domain luar kecuali `10.0.2.2`, `127.0.0.1`, `localhost`; hanya `ACCESS_COARSE_LOCATION` opsional; nol izin penyimpanan eksternal/kamera/kontak)*.
- [x] Tidak ada konfigurasi rilis Google Play Store *(0 `signingConfigs` produksi di `app/build.gradle.kts`)*.

---

## 3. Pemeriksaan Keamanan & Kerahasiaan (Tahap 6)
- [x] Tidak ada password, API key, token, atau rahasia nyata di kode Android (`src/main/`), backend (`server.py`), maupun dokumen *(catatan transparan: `password123` hanya ada sebagai test fixture di `04-backend-lokal/test_backend.py` & reproduksi bug di `laporan-bug.md`, serta akun simulasi UI lokal `rina_ugm` di `preview-mopo.html` → dicatat sebagai `SEC-001` Rendah; 0 temuan regex secret case-sensitive)*.
- [x] Tidak ada file keystore/jks produksi atau `.env` yang ada di proyek maupun akan ter-track di Git *(0 file `.jks`/`.keystore`/`.p12`/`.pem`/`.key`/`.env*`/`google-services.json`; seluruh pola diabaikan `.gitignore`)*.
- [x] Laporan keamanan (`06-keamanan-rilis/laporan-keamanan.md`) sudah dibuat dan tidak ada temuan **Kritis/Tinggi/Sedang** yang terbuka *(0 Kritis, 0 Tinggi, 0 Sedang, 4 Rendah, 4 Info)*.
- [x] Pengaturan `android:allowBackup="false"`, `data_extraction_rules.xml`, `backup_rules.xml`, `android:exported` (hanya `.MainActivity`), dan logging data sensitif (`0` temuan `Log.*`/`println`/`printStackTrace` di `src/main/`) sudah diperiksa.
- [x] Kebersihan teks `dummy`: `0` di UI/res/seed JSON/backend/`preview-mopo.html` *(11 kemunculan hanya nama kolom internal DB Room `is_dummy` / `isDummy = false`)*.

---

## 4. Pemeriksaan Kualitas & Pengujian (Tahap 5)
- [x] Tidak ada bug **Kritis** atau **Tinggi** yang masih terbuka di `05-pengujian/laporan-bug.md` *(13/13 bug Putaran 1 berstatus `Selesai` pada Putaran 2, 0 terbuka)*.
- [x] Unit test lokal telah dijalankan — Status: **Lulus** *(`41/41` tes JVM lulus, 0 gagal, 0 skip; Backend Lokal `10/10` lulus; `0` warning Kotlin; bukti di `05-pengujian/hasil-tes.md`)*.
- [ ] Uji instalasi & fungsi APK debug di emulator/perangkat Android (min 8.0) — Status: **`belum diuji`**.
- [ ] Persistensi data Room setelah aplikasi ditutup (*force-stop*) & dibuka ulang di perangkat nyata — Status: **`belum diuji`**.

---

## 5. Kesiapan Build & Repositori Lokal
- [x] Build APK debug (`assembleDebug`) berhasil tanpa error — Status: **Berhasil** *(build Putaran 2 `BUILD SUCCESSFUL 4m 13s`; 0 file `app/src/main/` lebih baru dari APK; disalin & diverifikasi identik ke `06-keamanan-rilis/apk/mopo-v1.0.0-debug.apk`)*.
- [x] `.gitignore` aktif dan lengkap mengecualikan `build/`, `.gradle/`, `local.properties`, keystore, `.env`, `__pycache__/`, dan data runtime backend lokal (`*.db*`, `accounts/*.json`), sambil mengizinkan `!06-keamanan-rilis/apk/*.apk`. *(Catatan: `.git` lokal belum diinisialisasi; belum ada staging/commit/push.)*
- [x] Daftar hal yang masih **`belum diuji`** sudah dicantumkan secara jujur:
  - Uji instalasi & interaksi UI penuh pada emulator / HP Android fisik (min. Android 8.0 / API 26+).
  - Uji UI Instrumented (`connectedDebugAndroidTest`) & `MigrationTestHelper` pada SQLite 3.19 perangkat API 26 asli.
  - Uji persistensi Room v2 & DataStore setelah *force-stop* / restart di perangkat nyata.
  - Uji enkripsi/dekripsi Android Keystore (`SessionTokenCipher`) di perangkat nyata.
  - Uji integrasi *live sync* Android Emulator (`http://10.0.2.2:8085`) atau HP fisik (`adb reverse tcp:8085 tcp:8085` → `http://127.0.0.1:8085`) ↔ `04-backend-lokal/server.py`.
  - Uji pembukaan tautan review TikTok (`Intent.ACTION_VIEW`) pada perangkat nyata.
  - Uji visual 10 Compose `@Preview` di Android Studio & interaksi browser `preview-mopo.html`.
  - Verifikasi runtime perbaikan `BUG-002`, `BUG-003`, `BUG-004`, `BUG-005`, dan `BUG-010` *(di Putaran 2 baru terverifikasi statis)*.

---

## 6. Gerbang Persetujuan 3 (APK Debug & Izin GitHub)
- **Persetujuan Penyelesaian APK Debug oleh Direktur (Richard):** `[x] DISETUJUI`
- **Izin `git push` ke Repositori GitHub (`https://github.com/TokDETok/MOPO.git`) oleh Direktur (Richard):** `[x] DIIZINKAN` *(eksekusi setelah seluruh proses akhir/Tahap 8 selesai; khusus folder `proyek/2026-12-mopo/`)*
- **Tanggal Keputusan:** `2026-12-23`
- **Catatan Direktur:** 4 temuan keamanan Rendah dan 4 Info dinilai tidak masalah dan diterima karena mempermudah presentasi prototipe kepada klien. Menyetujui lanjut Tahap 8 (dokumentasi klien berbahasa English oleh Lina Kartika) serta `git init`/`commit`/`push` khusus folder proyek MOPO setelah seluruh proses selesai.
