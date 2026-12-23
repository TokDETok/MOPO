# Laporan Audit Keamanan (Tahap 6) — MOPO

- **Proyek:** MOPO (Aplikasi Pembuat Keputusan Tempat Makan & Pencatat Pengeluaran Makan — Area Yogyakarta / DIY)
- **Kode Proyek:** `2026-12-mopo`
- **Versi yang Diaudit:** `v1.0.0-debug` (`versionCode = 1`, `Room v2`, Backend Lokal `MopoLocalBackend/2.0`, `preview-mopo.html`)
- **Tanggal Audit:** `2026-12-23`
- **Auditor:** Fajar Hidayat (`security-devops`) — PT Sentat Sentut
- **Acuan Khusus Direktur:** Pengecualian khusus MOPO (`2026-12-16`): Login/Daftar/Logout + Backend Lokal Python stdlib (`04-backend-lokal/data/`) dengan izin `INTERNET` & `network_security_config.xml` loopback-only + fallback 100% offline Room v2. Tetap **wajib 0 Firebase, 0 cloud/API pihak ketiga, 0 SDK iklan/pelacak, 0 layanan berbayar, 0 Retrofit/OkHttp**.

---

## 1. Ringkasan Eksekutif

Audit berbasis bukti nyata telah dijalankan terhadap seluruh kode sumber Android (`04-aplikasi/`), backend lokal (`04-backend-lokal/`), pratinjau browser (`04-aplikasi/preview-mopo.html`), dan konfigurasi repositori (`proyek/2026-12-mopo/.gitignore`).

| Tingkat Risiko | Jumlah Temuan Terbuka | Keterangan |
| :--- | :---: | :--- |
| **Kritis** | **0** | Tidak ada rahasia/API key/keystore produksi bocor, tidak ada `fallbackToDestructiveMigration()`, tidak ada SQL injection, tidak ada SDK terlarang. |
| **Tinggi** | **0** | Tidak ada celah eskalasi izin, cleartext terbuka ke publik, ataupun penyimpanan password/token plaintext di Android maupun Backend Lokal. |
| **Sedang** | **0** | Seluruh bug keamanan/validasi Tahap 5 (`BUG-008`, `BUG-009`, `BUG-011`) telah diperbaiki & diverifikasi ulang. |
| **Rendah** | **4** | Penguatan minor (*defense-in-depth*): kredensial simulasi `password123` di pratinjau browser lokal (`preview-mopo.html`), `Origin: null` pada CORS backend lokal, tidak adanya rate limiting login lokal, dan tidak adanya validasi host loopback pada `fetch()` di `preview-mopo.html`. |
| **Info** | **4** | Penguatan kebersihan kode/header: komentar usang di `ExternalLinkHelper.kt`, `instanceFollowRedirects` & batas ukuran baca respons di `LocalBackendClient.kt`, header `X-Content-Type-Options: nosniff` di `server.py`, serta status `is_dummy` khusus nama kolom internal Room. |
| **Total** | **8** | **Tidak ada pemblokir (blocker) untuk maju ke Gerbang Persetujuan 3.** |

> **Kesimpulan Keamanan:** **LAYAK diajukan ke Gerbang Persetujuan 3 (APK Debug)** dari sisi audit statis & konfigurasi keamanan. Catatan jujur: uji perangkat/emulator Android fisik (`connectedDebugAndroidTest`, Android Keystore perangkat nyata, live sync emulator ↔ `server.py`) masih berstatus **`belum diuji`** (dirinci di `catatan-build-apk.md` dan `daftar-periksa-rilis.md`).

---

## 2. Hasil Secret Scan Nyata & Zero Secrets

Pemindaian dilakukan dengan PowerShell (`Select-String` dan `Get-ChildItem -Recurse -Force`) pada `04-aplikasi/`, `04-backend-lokal/`, `preview-mopo.html`, `STATUS.md`, `01-kebutuhan/`, `02-proposal/`, `03-desain/`, dan `05-pengujian/` (mengecualikan `build/`, `.gradle/`, `__pycache__/`, dan `res/drawable*`).

### 2.1. Pemindaian File Rahasia / Keystore Terlarang
Pola file: `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `*.pfx`, `.env*`, `google-services.json`, `secrets.properties`, `service-account.json`.
- **Hasil:** **`0` file ditemukan.**

### 2.2. Pemindaian Pola Token / API Key Sensitif
Pola regex: `AIza[0-9A-Za-z\-_]{10,}`, `sk-[A-Za-z0-9]{16,}`, `ghp_[A-Za-z0-9]{20,}`, `github_pat_[A-Za-z0-9_]{20,}`, `BEGIN (RSA |EC |DSA |OPENSSH |)PRIVATE KEY`, `xox[baprs]-[A-Za-z0-9-]+`, `AKIA[0-9A-Z]{16}`, `ya29\.[0-9A-Za-z\-_]+`.
- **Hasil di kode Android (`04-aplikasi/app/`), `04-backend-lokal/`, dan seluruh dokumen `.md`:** **`0` temuan (case-sensitive).**
- **Catatan *False Positive* di `preview-mopo.html:1872`:** Pencarian awal *case-insensitive* menghasilkan 1 baris (`const FOOD_IMAGES = {"angkringan.jpg": "data:image/jpeg;base64,..."`) berisi string base64 gambar JPEG lokal (mis. fragmen acak `AkiAjS9...`, `aIzAp95...`, `AiZaPoE...`). Setelah diverifikasi dengan `-CaseSensitive`, hasilnya **`0` temuan.**

### 2.3. Pemindaian Kata Kunci Kredensial (`password=`, `api_key`, `client_secret`, `password123`)
- **Kode Produksi Android (`04-aplikasi/app/src/main/`):**
  - **`0` password/token/API key tertanam.**
  - Kemunculan kata kunci hanya berupa konstanta label UI (`MopoStrings.kt:414-415, 687-688`), field kosong `password = ""` di `MopoScreenPreviews.kt:369,378` dan pengosongan state form di `AuthViewModel.kt:108`.
- **Backend Lokal (`04-backend-lokal/server.py`):**
  - **`0` kredensial tertanam.**
- **File Tes (`04-backend-lokal/test_backend.py`):**
  - `17` kemunculan `"password123"` — **seluruhnya adalah *test fixture* otomatis** di unit test lokal (baris 65, 85, 93, 102, 111, 125, 249, 257, 268, 275, 284, 294, 303, 439, 502, 514, 546).
- **Dokumen (`05-pengujian/laporan-bug.md:245`):**
  - `1` kemunculan `"password123"` sebagai contoh payload reproduksi `BUG-011`.
- **Pratinjau Browser (`04-aplikasi/preview-mopo.html:3281, 3991`):**
  - **`2` kemunculan `password: "password123"`** untuk akun simulasi offline browser (`rina_ugm`) dan fallback `snapshotCurrentLocalAccount()`. Dicatat jujur sebagai temuan **`SEC-001` (Rendah)** — bukan kredensial layanan nyata dan tidak masuk ke APK Android.
- **Folder Data Runtime Backend (`04-backend-lokal/data/`):**
  - Hanya berisi `.gitkeep` (0 byte). Tidak ada `mopo_backend.db` maupun file `accounts/*.json` saat audit dilakukan.

---

## 3. Audit `AndroidManifest.xml`, `network_security_config.xml`, & Backup Rules

| Pemeriksaan | File & Baris | Nilai Aktual | Status |
| :--- | :--- | :--- | :---: |
| Izin `INTERNET` | `AndroidManifest.xml:5` | Ada — **pengecualian khusus MOPO** yang disetujui Direktur (`2026-12-16`) untuk sinkronisasi opsional ke backend lokal loopback. | **LULUS (Pengecualian)** |
| Izin Lokasi | `AndroidManifest.xml:6` | Hanya `ACCESS_COARSE_LOCATION` (tanpa `ACCESS_FINE_LOCATION`). Dicek *just-in-time* di `LocationHelper.kt:60-64`; koordinat hanya di RAM, tidak disimpan ke Room/DataStore/Logcat. | **LULUS** |
| Izin Berbahaya Lain | `AndroidManifest.xml:1-39` | Tidak ada izin penyimpanan eksternal (`READ/WRITE_EXTERNAL_STORAGE`), kamera, mikrofon, kontak, SMS, maupun telepon. | **LULUS** |
| `<queries>` | `AndroidManifest.xml:8-14` | Terbatas hanya `ACTION_VIEW` + `BROWSABLE` + skema `https`. | **LULUS** |
| `android:allowBackup` | `AndroidManifest.xml:18` | `false` | **LULUS** |
| `data_extraction_rules.xml` | `res/xml/data_extraction_rules.xml:1-13` | Mengecualikan `database`, `file/datastore`, dan `sharedpref` dari `cloud-backup` **dan** `device-transfer`. | **LULUS** |
| `backup_rules.xml` | `res/xml/backup_rules.xml:1-6` | Mengecualikan `database`, `file/datastore`, dan `sharedpref`. | **LULUS** |
| `android:usesCleartextTraffic` | `AndroidManifest.xml:16-26` | Tidak diset `true`; mengandalkan `network_security_config.xml` (baris 23). | **LULUS** |
| `network_security_config.xml` | `res/xml/network_security_config.xml:3-8` | `<base-config cleartextTrafficPermitted="false" />`; cleartext HTTP **hanya** diizinkan untuk `10.0.2.2`, `127.0.0.1`, `localhost` (`includeSubdomains="false"`). | **LULUS** |
| `android:exported` | `AndroidManifest.xml:28-36` | Hanya 1 komponen: `.MainActivity` dengan `MAIN`/`LAUNCHER` (`exported="true"` wajib pada Android 12+). Tidak ada `Service`, `BroadcastReceiver`, maupun `ContentProvider`. | **LULUS** |
| Versi SDK & Signing | `app/build.gradle.kts:12-33` | `compileSdk = 37`, `targetSdk = 36`, `minSdk = 26`, `versionCode = 1`, `versionName = "1.0.0"`. Tidak ada `signingConfigs` produksi maupun konfigurasi Google Play Store. | **LULUS** |

---

## 4. Audit Dependensi & Kode Sumber Android (`04-aplikasi/app/`)

### 4.1. Audit Dependensi (`app/build.gradle.kts` & `gradle/libs.versions.toml`)
- Seluruh dependensi hanya pustaka resmi AndroidX (`core-ktx`, `lifecycle-*`, `activity-compose`, `compose-bom 2025.08.01`, `material3`, `material-icons-extended`, `navigation-compose`, `room 2.7.2`, `datastore-preferences 1.1.7`), `kotlinx-coroutines-android 1.10.2`, dan `junit 4.13.2` (khusus `testImplementation`).
- Pemindaian `firebase|retrofit|okhttp|admob|google\.ads|play-services-ads|play-services-maps|analytics|crashlytics|sentry|mixpanel|amplitude|billing|purchases|onesignal|appsflyer|adjust` di file build & `src/main/`:
  - **Hasil dependensi terlarang: `0`** (hanya komentar/teks UI `"Zero Firebase"`, `"ZERO Retrofit, ZERO OkHttp"`, serta `TemporalAdjusters` bawaan Java).
- Tidak ada `WebView`, `addJavascriptInterface`, `PendingIntent`, `Runtime.getRuntime`, `ProcessBuilder`, `MODE_WORLD_*`, maupun `getExternalStorage*`.

### 4.2. Audit Keamanan Room Database & Migrasi
- `MopoDatabase.kt:45-46`: `version = 2`, **`exportSchema = true`**. File skema `1.json` (`9` entitas, `34.065` byte) dan `2.json` (`12` entitas, `46.666` byte) tersedia di `app/schemas/com.sentatsentut.mopo.data.local.MopoDatabase/`.
- `fallbackToDestructiveMigration`, `allowMainThreadQueries`, `rawQuery`, `SimpleSQLiteQuery`, `OnConflictStrategy.REPLACE`: **`0` kemunculan** di `src/main/`.
- Seluruh **`67` anotasi `@Query`** pada 9 file DAO (`AccountDao`: 18, `DecisionHistoryDao`: 8, `FavoriteDao`: 5, `FoodExpenseDao`: 6, `GroupPollDao`: 10, `MenuItemDao`: 2, `RestaurantDao`: 12, `ReviewLinkDao`: 3, `UserProfileDao`: 3) memiliki **`0` interpolasi string (`$`)** — seluruhnya memakai parameter terikat (`:param`).
- `MopoMigrations.kt:136`: `DROP TABLE favorites` hanya dipakai pada pola migrasi 4 langkah aman SQLite API 26 (`CREATE TABLE ..._new` → `INSERT SELECT` → `DROP` → `RENAME`) untuk upgrade PK komposit `(account_id, restaurant_id)`.

### 4.3. Audit Kriptografi, Token & Penyimpanan Sesi
- **`PasswordHasher.kt:19-59`:** `PBKDF2WithHmacSHA256`, **`120.000` iterasi**, key 256-bit, salt acak 16 byte via `SecureRandom`, pembersihan memori `spec.clearPassword()` pada blok `finally`, verifikasi *constant-time* menggunakan `MessageDigest.isEqual(...)`.
- **`SessionTokenCipher.kt:21-67`:** Enkripsi token Bearer dengan **Android Keystore (`AES/GCM/NoPadding`, kunci 256-bit, tag GCM 128-bit)**. Di `AuthRepository.kt:194-202, 305-313`, bila enkripsi gagal, disimpan string kosong (`.orEmpty()` — *fail-closed*, **tidak pernah** jatuh ke plaintext).
- **`MopoPreferencesDataStore.kt:123-164`:** `setActiveSession` mereset `LAST_SYNC_AT = lastSyncAt ?: 0L`, `clearActiveSession` menghapus ID akun/username/token/IV serta mereset `LAST_SYNC_AT = 0L` dan `LAST_SELECTED_AREA = ALL_DIY_CODE`, dan `clearSessionToken` membersihkan token saat HTTP `401` (`AuthRepository.kt:528`).

### 4.4. Audit Logging (`Log.*`, `println`, `printStackTrace`)
- Pemindaian `\bLog\.(v|d|i|w|e|wtf)\b|\bprintln\s*\(|\bprintStackTrace\s*\(|System\.out|System\.err` di seluruh `src/main/`:
  - **Hasil: `0` temuan.** Tidak ada pencetakan password, hash, token, nominal pengeluaran, maupun koordinat GPS ke Logcat.

### 4.5. Audit Keamanan Tautan Eksternal & URL Backend Lokal
- **`ExternalLinkHelper.kt:20-40`:** Hanya menerima `https://` yang lolos `InputValidators.isSafeHttpsUrl()`, membungkus `startActivity` dalam `try/catch (ActivityNotFoundException | SecurityException)`.
- **`InputValidators.kt:74-132, 222-234`:** Menolak whitespace & karakter kontrol (`\r`, `\n`, `\t`, `< 0x20`, `0x7F`), menolak `userInfo`, memvalidasi rentang port `1..65535`, menolak host malformed (`..`, `.com`), dan membatasi `isSafeLocalBackendUrl()` untuk skema `http://` hanya ke `LOOPBACK_HOSTS = {"10.0.2.2", "127.0.0.1", "localhost"}` serta skema `https://` hanya ke loopback, IPv4 privat RFC1918, atau `.local`/`.lan`.
- **`assets/seed/mopo_catalog_jogja.json`:** `37` URL review, **`0` non-`https://`**.

### 4.6. Audit Kebersihan Teks `dummy`
- **`04-aplikasi/app/src/main/res/` & `ui/` & `assets/seed/`:** **`0` kemunculan.**
- **`04-backend-lokal/`:** **`0` kemunculan.**
- **`04-aplikasi/preview-mopo.html`:** **`0` kemunculan.**
- **`04-aplikasi/app/src/main/java/.../data/`:** `11` kemunculan internal saja — seluruhnya nama kolom skema Room `is_dummy` / `val isDummy: Boolean = false` (`MenuItemEntity.kt:63-64`, `RestaurantEntity.kt:22-23,77-78`, `ReviewLinkEntity.kt:50-51`, `CatalogSeedLoader.kt:84,109,130`). Tidak pernah ditampilkan di antarmuka pengguna (`SEC-008`, Info).

---

## 5. Audit Keamanan Backend Lokal (`04-backend-lokal/server.py`)

| Aspek Keamanan | Bukti Kode (`server.py`) | Status |
| :--- | :--- | :---: |
| Default binding | Baris `1263, 1272`: default `127.0.0.1:8085` (loopback-only; panduan `README.md` memakai `adb reverse`). | **LULUS** |
| Kriptografi password | Baris `33-35, 70-89`: PBKDF2-HMAC-SHA256 `120.000` iterasi, salt 16 byte (`secrets.token_bytes`), `hmac.compare_digest`. | **LULUS** |
| Token sesi & masa berlaku | Baris `36, 92-93, 614-625, 702-714, 838-846`: `secrets.token_urlsafe(32)`, disimpan sebagai hash SHA-256 di tabel `sessions`, TTL 30 hari, dicabut (`revoked_at`) saat logout. | **LULUS** |
| Mirror JSON bebas rahasia & atomik | Baris `523-532, 591-612`: `_row_to_account` tidak menyertakan `password_hash`/`password_salt`; penulisan atomik via file `.json.tmp` + `os.replace`. | **LULUS** |
| Proteksi *Path Traversal* | Baris `583-589`: validasi `USERNAME_RE`, tolak `".."`, cek `target.parent != self.accounts_dir.resolve()`. | **LULUS** |
| SQL Parameterized Query | Seluruh query `conn.execute(...)` menggunakan placeholder `?` (tidak ada f-string / penggabungan string SQL). `PRAGMA foreign_keys = ON` & `WAL` aktif (baris `435-436`). | **LULUS** |
| Batas Ukuran Payload | Baris `37, 1157-1163`: `MAX_BODY_BYTES = 65_536` (64 KB) → HTTP `413 PAYLOAD_TOO_LARGE`. | **LULUS** |
| Validasi Ketat Input Sync | Baris `181-415, 959-990`: validasi penuh sebelum mutasi SQLite/JSON (angka negatif `categoryCounts` & `avgMealSpendIdr > 50_000_000` ditolak; `displayName: null` fallback ke `username`). | **LULUS** |
| Kebersihan Log & Error | Baris `1115-1118` (log tanpa header/body/token), baris `1211, 1238, 1257` (`INTERNAL_ERROR` generik tanpa stack trace), baris `1136` (`Cache-Control: no-store`). | **LULUS** |
| Kebijakan CORS | Baris `1100-1108`: bukan `*`, membatasi ke `127.0.0.1` / `localhost` **dan** `"null"` (dicatat di `SEC-002`). | **LULUS dengan catatan** |
| Kondisi `04-backend-lokal/data/` | Hanya berisi `.gitkeep` (0 DB, 0 mirror akun tersisa). | **LULUS** |

---

## 6. Audit `.gitignore` & Kesiapan Repositori GitHub

Target repositori mandiri proyek: `https://github.com/TokDETok/MOPO.git`.
- **Status `.git` lokal:**
  - `D:\Kantor_Mobile\proyek\2026-12-mopo\.git`: **`False`** (belum diinisialisasi).
  - `D:\Kantor_Mobile\.git`: **`False`**.
  - *(Tidak ada perintah `git init`, `git add`, `git commit`, atau `git push` yang dijalankan.)*
- **Audit isi `proyek/2026-12-mopo/.gitignore` (67 baris):**
  - Build/sementara: `*.iml`, `.gradle/`, `**/build/`, `**/captures/`, `.externalNativeBuild/`, `.cxx/`, `local.properties` — **LULUS**.
  - Paket sementara: `*.apk`, `*.ap_`, `*.aab`, `*.dex`, `*.class` — **LULUS**.
  - Pengecualian APK rilis terkontrol: `!06-keamanan-rilis/apk/*.apk` (baris `23`) — **LULUS**.
  - Rahasia: `*.jks`, `*.keystore`, `*.p12`, `*.pem`, `*.key`, `.env`, `.env.*`, `secrets.properties`, `google-services.json` — **LULUS**.
  - Backend runtime: `04-backend-lokal/__pycache__/`, `04-backend-lokal/data/*.db`, `*.db-wal`, `*.db-shm`, `04-backend-lokal/data/accounts/*.json`, `!04-backend-lokal/data/.gitkeep` — **LULUS**.
  - Catatan: folder `04-backend-lokal/__pycache__/` yang ada saat ini (`server.cpython-313.pyc`, `test_backend.cpython-313.pyc`) sudah otomatis terlindungi oleh `.gitignore` baris `53`.

---

## 7. Audit Statis `04-aplikasi/preview-mopo.html`

- **Skrip/CSS/CDN Eksternal:** **`0` tag `<script src>`, `<link href="https://...">`, atau `@import url(...)`.** Foto makanan seluruhnya tertanam offline sebagai *data URI* JPEG base64 (`FOOD_IMAGES`).
- **Tautan eksternal `https://`:** `39` tautan (review kuliner TikTok/data katalog); `0` API pihak ketiga.
- **Panggilan jaringan (`fetch`):** Hanya `1` lokasi (`baris 3962`, fungsi `apiFetchLocal`) menuju `state.backend.baseUrl` (default `http://127.0.0.1:8085`). Tidak memvalidasi host loopback sebelum memanggil `fetch()` — dicatat di `SEC-004`.
- **Sanitasi XSS:** Fungsi `esc()` (baris `3512-3519`, meng-escape `&`, `<`, `>`, `"`, `'`) dipanggil **`316` kali** pada rendering template string. Tidak ada `eval()`, `new Function()`, maupun `document.write()` (`0` temuan).
- **Kebersihan `dummy`:** `0` kemunculan.
- **Kredensial simulasi lokal:** `password: "password123"` pada baris `3281` & `3991` — dicatat di `SEC-001`.

---

## 8. Tabel Temuan Keamanan & Rekomendasi

| ID | Tingkat | Area / File & Baris | Deskripsi Temuan | Rekomendasi Konkret | Status / Pemblokir Gerbang 3 |
| :--- | :---: | :--- | :--- | :--- | :--- |
| **`SEC-001`** | **Rendah** | `04-aplikasi/preview-mopo.html:3281, 3991` | Pratinjau HTML offline menyimpan `password: "password123"` untuk akun simulasi lokal `rina_ugm` dan fallback `snapshotCurrentLocalAccount()`. Bukan kredensial layanan nyata & tidak masuk ke APK Android. | Beri komentar tegas bahwa akun simulasi hanya untuk pratinjau UI lokal atau ganti mekanisme fallback agar meminta input ulang / tidak menyimpan password literal. | Terbuka (Non-pemblokir) |
| **`SEC-002`** | **Rendah** | `04-backend-lokal/server.py:1103-1104` | Fungsi `is_allowed_cors_origin()` mengizinkan `Origin: null` (dibutuhkan jika `preview-mopo.html` dibuka langsung via `file://`). Halaman HTML/iframe sandboxed lokal dapat mengirim `Origin: null`. | Pertahankan hanya untuk mode preview lokal `127.0.0.1`; bila kelak dipakai di luar loopback, tambahkan flag CLI opsional `--allow-null-origin` (default `false`). | Terbuka (Non-pemblokir) |
| **`SEC-003`** | **Rendah** | `04-backend-lokal/server.py:800-820` | Tidak ada pembatasan laju (*rate limiting*) percobaan login gagal pada `/api/auth/login`. Risiko minimal selama terikat ke `127.0.0.1`. | Tambahkan jeda/backoff sederhana per username/IP bila backend pernah dijalankan dengan `--host 0.0.0.0` di LAN bersama. | Terbuka (Non-pemblokir) |
| **`SEC-004`** | **Rendah** | `04-aplikasi/preview-mopo.html:3961-3962` | `apiFetchLocal()` memanggil `fetch(base + path)` tanpa memvalidasi bahwa `state.backend.baseUrl` terbatas ke host loopback (`127.0.0.1` / `localhost`). | Tambahkan pengecekan regex/URL loopback di `apiFetchLocal()` agar konsisten dengan `InputValidators.isSafeLocalBackendUrl()` di Android. | Terbuka (Non-pemblokir) |
| **`SEC-005`** | **Info** | `04-aplikasi/.../ExternalLinkHelper.kt:18` | Komentar KDoc masih menyebut *"or requires INTERNET permission"*, belum selaras dengan pengecualian Tahap 4b (`INTERNET` dipakai untuk backend lokal loopback). | Perbarui komentar KDoc pada siklus pemeliharaan berikutnya. | Info |
| **`SEC-006`** | **Info** | `04-aplikasi/.../LocalBackendClient.kt:249-271` | `HttpURLConnection` belum mematikan `instanceFollowRedirects = false` secara eksplisit dan belum membatasi ukuran maksimum pembacaan `responseText`. | Set `instanceFollowRedirects = false` dan batasi pembacaan respons (mis. maks. 256 KB) sebagai *defense-in-depth*. | Info |
| **`SEC-007`** | **Info** | `04-backend-lokal/server.py:1130-1138` | Respons JSON belum menyertakan header `X-Content-Type-Options: nosniff` dan `server_version` menampilkan `"MopoLocalBackend/2.0"`. | Tambahkan `self.send_header("X-Content-Type-Options", "nosniff")` dan samarkan versi bila diperlukan. | Info |
| **`SEC-008`** | **Info** | `04-aplikasi/.../data/local/entity/*.kt` & `CatalogSeedLoader.kt` | Terdapat `11` kemunculan internal `is_dummy` / `isDummy = false` pada kolom Room untuk kompatibilitas migrasi/seed; `0` tampil di UI. | Pertahankan demi kompatibilitas skema Room `1.json`/`2.json`. | Info |
