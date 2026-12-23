# Catatan Pengembangan Android (CATATAN-DEV) — MOPO

- **Proyek:** MOPO (Aplikasi Pembuat Keputusan Tempat Makan & Pencatat Pengeluaran Makan — Area Yogyakarta / DIY)
- **Pelaksana Tahap 4 & 4b:** Dimas Wijaya (`android-developer`) — PT Sentat Sentut
- **Package Name:** `com.sentatsentut.mopo`
- **Arsitektur:** MVVM Bersih (`Compose UI -> ViewModel + StateFlow UiState -> Repository -> Room v2 DAO/Entity + DataStore Preferences + HttpURLConnection Local Sync`), Manual DI (`MopoAppContainer`)
- **Mode Operasi:** **Local-First, Sync-Second (100% Fungsional Offline + Sinkronisasi Opsional ke Backend Lokal `04-backend-lokal/server.py`)**
  - Pengecualian resmi khusus MOPO di `STATUS.md`: izin `android.permission.INTERNET` dengan `network_security_config.xml` ketat (`<base-config cleartextTrafficPermitted="false" />`, cleartext HTTP hanya untuk `10.0.2.2`, `127.0.0.1`, `localhost`).
  - **0 Firebase, 0 cloud/server publik, 0 Retrofit, 0 OkHttp, 0 Coil/Glide, 0 layanan berbayar, `android:allowBackup="false"`, 0 izin penyimpanan eksternal.**

---

## 1. Versi SDK, Toolchain & Dependensi

| Komponen | Versi / Konfigurasi |
| :--- | :--- |
| **Gradle Wrapper** | `9.5.0` |
| **Android Gradle Plugin (AGP)** | `9.3.3` *(built-in Kotlin; tanpa plugin `org.jetbrains.kotlin.android` terpisah)* |
| **Kotlin** | `2.2.10` (`jvmTarget = JVM_17`, `sourceCompatibility/targetCompatibility = Java 17`) |
| **KSP** | `2.2.10-2.0.2` *(dengan `android.disallowKotlinSourceSets=false` di `gradle.properties` untuk kompatibilitas AGP 9.3.3)* |
| **JDK Lokal Saat Build** | JDK `24` (`C:\Program Files\Java\jdk-24`) |
| **`minSdk`** | `26` (Android 8.0 Oreo) |
| **`compileSdk`** | `37` (`platforms/android-37.0`) |
| **`targetSdk`** | `36` |
| **`buildToolsVersion`** | `36.0.0` |
| **Jetpack Compose BOM** | `2025.08.01` (`material3`, `ui`, `material-icons-extended`) |
| **Navigation Compose** | `2.9.3` |
| **Room Database** | `2.7.2` (`room-runtime`, `room-ktx`, `room-compiler` via KSP; `version = 2`, `exportSchema = true`) |
| **Jetpack DataStore Preferences** | `1.1.7` |
| **Lifecycle Runtime / ViewModel Compose** | `2.9.2` |
| **Activity Compose** | `1.10.1` |
| **Core KTX** | `1.16.0` |
| **Kotlinx Coroutines Android** | `1.10.2` |
| **Klien HTTP Backend Lokal** | `java.net.HttpURLConnection` + `org.json` bawaan Android SDK *(tanpa Retrofit/OkHttp)* |
| **Keamanan Lokal** | `PBKDF2WithHmacSHA256` (`120.000` iterasi, 256-bit, 16-byte salt) & Android Keystore `AES/GCM/NoPadding` |
| **JUnit (JVM Unit Test)** | `4.13.2` |

---

## 2. Ringkasan Struktur Paket (`com.sentatsentut.mopo`)

```text
app/src/main/
├── AndroidManifest.xml                   # INTERNET (local sync) + networkSecurityConfig, allowBackup=false, queries https
├── assets/
│   ├── images/                           # 42 foto makanan lokal (100% offline)
│   └── seed/
│       └── mopo_catalog_jogja.json       # 28 tempat makan terkurasi Yogyakarta (84 menu, link TikTok terverifikasi, 0 teks dummy)
├── res/
│   ├── drawable/ & mipmap-anydpi-v26/    # Adaptive vector launcher icon MOPO (terakota hangat)
│   ├── drawable-nodpi/                   # 42 foto makanan lokal (food_*) untuk native Compose Preview & runtime
│   ├── values/strings.xml                # English resource strings (0 teks dummy)
│   ├── values-in/strings.xml             # Bahasa Indonesia resource strings (0 teks dummy)
│   └── xml/
│       ├── network_security_config.xml   # base-config cleartext=false; cleartext hanya 10.0.2.2, 127.0.0.1, localhost
│       ├── backup_rules.xml              # Exclude database & DataStore
│       └── data_extraction_rules.xml     # Exclude database & DataStore
└── java/com/sentatsentut/mopo/
    ├── MopoApplication.kt                # Inisialisasi MopoAppContainer + CatalogSeedManager di Dispatchers.IO
    ├── MainActivity.kt                   # MopoTheme + Bahasa ID/EN + routing awal (SCR-00 Auth -> SCR-01 -> SCR-02)
    ├── di/MopoAppContainer.kt            # Manual DI (Database v2, DataStore, SeedManager, LocalBackendClient, 5 Repositories)
    ├── domain/
    │   ├── model/                        # MopoEnums.kt (termasuk MealSlot, HabitEventType, BackendSyncStatus), DomainModels.kt
    │   └── util/                         # LocationHelper.kt, Formatters.kt, InputValidators.kt, ExternalLinkHelper.kt, HabitsAggregator.kt
    ├── data/
    │   ├── security/
    │   │   ├── PasswordHasher.kt         # PBKDF2WithHmacSHA256 (120k iter, 256-bit, 16-byte salt, constant-time verify)
    │   │   └── SessionTokenCipher.kt     # Enkripsi/dekripsi Bearer token memakai Android Keystore AES/GCM/NoPadding
    │   ├── remote/
    │   │   └── LocalBackendClient.kt     # HttpURLConnection + org.json (connect 1500ms, read 2500ms; 8 endpoint lokal)
    │   ├── local/
    │   │   ├── MopoDatabase.kt           # mopo_local.db, version = 2, exportSchema = true (NO fallbackToDestructiveMigration)
    │   │   ├── MopoMigrations.kt         # MIGRATION_1_2 eksplisit (kompatibel SQLite 3.19 API 26, data v1 100% utuh)
    │   │   ├── MopoTypeConverters.kt     # Enum (.name) & List JSON via org.json.JSONArray bawaan Android
    │   │   ├── entity/                   # 12 Entitas Room (9 entitas v1 + user_accounts, account_settings, user_habits)
    │   │   ├── dao/                      # 9 DAO reaktif (termasuk AccountDao; isolasi data penuh berdasarkan account_id)
    │   │   ├── prefs/                    # MopoPreferencesDataStore.kt (sesi aktif, token terenkripsi, URL backend, bahasa, tema)
    │   │   └── seed/                     # CatalogSeedLoader.kt & CatalogSeedManager.kt (@Upsert + soft-archive isActive = false)
    │   └── repository/                   # AuthRepository, CatalogRepository, GroupPollRepository, ExpenseRepository, UserRepository
    └── ui/
        ├── i18n/MopoStrings.kt           # Kamus dwibahasa ID & EN reaktif instan (termasuk Auth, Kebiasaan, Sync; 0 dummy)
        ├── theme/                        # Color.kt, Type.kt, Shape.kt, Theme.kt (Terakota #C84B1D, Pandan #2E6B46, Kunyit #8C5000)
        ├── components/                   # LocalFoodImage.kt (42 drawable-nodpi + assets fallback), MopoCommonComponents.kt, ExpenseFormSheet.kt
        ├── navigation/                   # MopoRoutes.kt, MopoNavHost.kt (SCR-00 Auth + 4 Tab Bottom Bar + 9 layar inti)
        ├── preview/                      # MopoScreenPreviews.kt (10 @Preview Compose untuk Android Studio Split/Design)
        └── screens/
            ├── auth/                     # SCR-00 Masuk & Daftar Akun (AuthViewModel, AuthScreen)
            ├── onboarding/               # SCR-01 Onboarding & Profil Awal per Akun
            ├── solo/                     # SCR-02 Solo Quick Decision (< 60 dtk) + Quick Pick Modal Sheet
            ├── detail/                   # SCR-03 Detail Tempat Makan, Menu Multi-Pilih, & Review TikTok
            ├── group/                    # SCR-04 Setup Grup, SCR-05 Oper Ponsel (Pass-the-Phone), SCR-06 Hasil & Tie-Breaker
            ├── expense/                  # SCR-07 Pencatatan Pengeluaran Makan (Harian/Mingguan/Bulanan + Modal Tambah/Edit)
            ├── favhistory/               # SCR-08 Favorit (Undo) & Riwayat Keputusan (Filter Solo/Grup)
            └── profile/                  # SCR-09 Akun Aktif & Logout, Kebiasaan Makan Saya, Sync Backend Lokal, Profil, ID/EN, Tema
```

---

## 3. Fitur yang Telah Diimplementasikan

1. **Autentikasi Akun, Isolasi Data & Sinkronisasi Backend Lokal (`SCR-00` & `SCR-09` — Tahap 4b):**
   - **Masuk (Login), Daftar (Register) & Keluar Akun (Logout):** Tab Masuk/Daftar dengan validasi inline dwibahasa (Username, Nama Panggilan, Email opsional, Kata Sandi + tombol tampil/sembunyi), hashing kata sandi lokal `PBKDF2WithHmacSHA256` (`120.000` iterasi, 256-bit, salt 16-byte) identik dengan `04-backend-lokal/server.py`, serta penyimpanan token sesi terenkripsi via **Android Keystore (`AES/GCM/NoPadding`)**.
   - **100% Tetap Jalan Offline:** Jika server `04-backend-lokal` sedang tidak dinyalakan, Daftar, Login, Logout, Pengaturan per Akun, dan Kebiasaan Makan tetap berjalan 100% di Room v2 tanpa error maupun freeze.
   - **Isolasi Penuh per Akun (`account_id`):** Pengeluaran makan (`food_expenses`), favorit (`favorites` PK komposit `(account_id, restaurant_id)`), riwayat keputusan (`decision_history`), sesi grup (`group_sessions`), bahasa, tema, bujet, area default, dan kebiasaan makan otomatis berganti saat pengguna Logout lalu Login ke akun lain.
   - **Kebiasaan Makan Saya (*My Eating Habits*):** `HabitsAggregator` menghitung ulang secara otomatis setiap kali pengguna mencatat pengeluaran, memilih tempat Solo, menyelesaikan Group Poll, atau memfavoritkan warung (menampilkan kategori favorit, area DIY tersering, rata-rata pengeluaran per makan, jam makan tersering WIB, total Solo/Grup/Transaksi, serta tempat makan tersering).
   - **Sinkronisasi Backend Lokal (`LocalBackendClient`):** Menggunakan `HttpURLConnection` + `org.json` bawaan Android SDK (`connectTimeout = 1500ms`, `readTimeout = 2500ms`) untuk `/api/health`, `/api/auth/register`, `/api/auth/login`, `/api/auth/logout`, `/api/account/me`, `/api/account/settings`, `/api/account/habits/event`, dan `/api/account/sync`, lengkap dengan pengaturan alamat server lokal (default `http://10.0.2.2:8085`), indikator status (*Terhubung* / *Mode Offline Lokal*), waktu sinkronisasi terakhir, dan tombol **Sinkronkan Sekarang** di `SCR-09`.
   - **Upgrade Room `v1 -> v2` (`MIGRATION_1_2`):** Eksplisit tanpa `fallbackToDestructiveMigration()`, mempertahankan seluruh data v1 ke akun `local_default`, dan mengekspor skema `1.json` & `2.json`.
2. **Katalog Kuliner Yogyakarta 100% Lokal & Bersih (Tanpa Teks `dummy`):**
   - `28` tempat makan terkurasi Yogyakarta (merata: `7` Berkuah, `7` Gorengan, `7` Rebusan, `7` Bakaran; `4` tempat pada masing-masing `7` area DIY: *UGM/Pogung, Gejayan, Jakal, Seturan, UMY/Kasihan, Condongcatur, Malioboro/Kota*).
   - `84` item menu (`3` menu per tempat) yang seluruhnya menampilkan foto makanan lokal dari `res/drawable-nodpi/food_*` (42 foto) dengan fallback otomatis ke `assets/images/` dan ikon kategori Material 3.
   - Tautan review **TikTok** terverifikasi dibuka eksternal melalui `Intent(Intent.ACTION_VIEW, Uri.parse(url))` dengan validasi ketat `https://` dan penanganan aman `ActivityNotFoundException`.
   - Seluruh UI, resource strings, `@Preview`, dan katalog JSON **bebas 100% dari kata `dummy`** sesuai arahan Direktur.
3. **Solo Quick Decision (`SCR-02` & `SCR-03`, `< 60 dtk`):**
   - Filter 4 kategori makanan, filter bujet (chip preset + slider presisi Rp 10rb–Rp 40rb), filter 7 area DIY, sortir Terdekat (Haversine lokal) & Termurah, tombol hero **"Pilihkan Untukku!"**, kartu foto lokal + pintas Review TikTok + Favorit, *Empty State*, serta `SCR-03` dengan multi-pilih menu untuk auto-total pengeluaran.
4. **Local Group Poll — Pass-the-Phone (`SCR-04` s.d. `SCR-06`, `< 3 mnt`):**
   - Setup sesi (2–12 anggota, preset jumlah cepat, bujet grup, area DIY, kategori, 3–5 kandidat bergambar), riwayat sesi grup per akun, layar privasi oper ponsel (`SCR-05`), voting 1–2 pilihan + tombol *"Terserah / Pilihkan Acak"*, hasil grafik batang suara (`SCR-06`), **Tie-Breaker** acak adil / pilih manual host, dan CTA *"Catat Pengeluaran Saya di Sini"*.
5. **Pencatatan Pengeluaran Makan (`SCR-07` — Fitur Wajib MVP):**
   - Ringkasan **Harian / Mingguan / Bulanan** per akun dengan progress bar adaptif (*Aman `< 75%`*, *Mendekati `75%–99%`*, *Melebihi `≥ 100%`*), ringkasan per kategori, FAB tambah/edit pengeluaran, chip nominal cepat, saran lokal nama tempat dari Room, pemilih Tanggal & Jam Material 3, validasi `Long` positif (`1..50.000.000`), dialog ubah bujet cepat, dan dialog konfirmasi hapus.
6. **Favorit, Riwayat Keputusan, Dwibahasa & Tema (`SCR-01`, `SCR-08`, `SCR-09`):**
   - Favorit dengan Snackbar *Undo*, Riwayat Keputusan Solo/Grup dengan indikator *Sudah dicatat* & konfirmasi hapus, pengalih bahasa **Bahasa Indonesia ↔ English** instan reaktif tersimpan per akun, dan pengalih tema **Terang / Gelap / Sistem** real-time tersimpan per akun.

---

## 4. Status Build & Pengujian Lokal (Faktual)

Perintah yang dijalankan di `D:\Kantor_Mobile\proyek\2026-12-mopo\04-aplikasi`:
```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-24'
$env:ANDROID_HOME = 'C:\Users\ASUS\AppData\Local\Android\Sdk'
& 'C:\Users\ASUS\.gradle\wrapper\dists\gradle-9.5.0-bin\bvnork1r7n8i6kp5cnkibsc9q\gradle-9.5.0\bin\gradle.bat' assembleDebug testDebugUnitTest --no-daemon
```

- **Status Kompilasi (`assembleDebug`):** **`BUILD SUCCESSFUL`** (46/46 task berhasil, exit code `0`).
- **APK Debug Dihasilkan:** `app/build/outputs/apk/debug/app-debug.apk` (`26.789.468` bytes / `25,55 MB`).
- **Room Schema Exported:**
  - `app/schemas/com.sentatsentut.mopo.data.local.MopoDatabase/1.json` (`34.065` bytes)
  - `app/schemas/com.sentatsentut.mopo.data.local.MopoDatabase/2.json` (`46.666` bytes — terverifikasi 100% cocok dengan `MopoMigrations.MIGRATION_1_2`)
- **Unit Test JVM (`testDebugUnitTest`):** **17/17 tes LULUS** (`0` failures, `0` errors, `0` skipped):
  - `CatalogSeedIntegrityTest`: `3/3` lulus (memverifikasi `28` tempat makan, seluruh file foto lokal tersedia, URL review `https://`, `0` kata `dummy` di JSON/`strings.xml`/`MopoStrings.kt`/`AuthScreen.kt`/`ProfileSettingsScreen.kt`/`MopoScreenPreviews.kt`, `allowBackup="false"`, `network_security_config.xml` dengan `base-config cleartextTrafficPermitted="false"`, serta cleartext terbatas pada `10.0.2.2`, `127.0.0.1`, `localhost`).
  - `PasswordHasherTest`: `3/3` lulus (termasuk verifikasi test vector PBKDF2-HMAC-SHA256 `120.000` iterasi yang identik byte-for-byte dengan `04-backend-lokal/server.py`).
  - `HabitsAggregatorTest`: `3/3` lulus (5 slot jam makan WIB, agregasi kategori/area/rata-rata `Long`/restoran tersering, dan serialisasi `categoryCountsJson`).
  - `InputValidatorsTest`: `5/5` lulus (termasuk validasi username, password, email opsional, dan whitelist URL backend lokal).
  - `LocationHelperTest`: `3/3` lulus.
- **Audit Statis Lokal (`Select-String`):**
  - `0` kemunculan kata `dummy` di seluruh `ui/`, `res/`, dan `assets/seed/mopo_catalog_jogja.json`.
  - `0` dependensi/pemanggilan Firebase, Retrofit, OkHttp, Coil, Glide, atau `fallbackToDestructiveMigration()`.
- **Catatan Kejujuran Pengujian:** Pengujian instrumented UI (`connectedDebugAndroidTest`) serta pengujian interaktif langsung di emulator/perangkat Android fisik (termasuk skenario sinkronisasi live Android Emulator ↔ `04-backend-lokal/server.py`) **belum dijalankan** pada Tahap 4b ini dan diserahkan ke **Tahap 5 (QA — Siti Rahma)**.
- **Catatan Warning Minor (lama):** 3 warning deprecation `Locale("in","ID")` di `Formatters.kt` sudah diganti `Locale.forLanguageTag("id-ID")` (BUG-013).

### 4b. Perbaikan Bug QA (BUG-001..010, 013) — status build: **BELUM DIBUILD / BELUM DIUJI**

> Perubahan kode sudah ditulis, tetapi `assembleDebug testDebugUnitTest` **belum dijalankan** pada sesi ini (izin eksekusi perintah Gradle tidak disetujui/timeout). Jangan menganggap build hijau sebelum dijalankan ulang.

- **BUG-001:** `MopoStrings` kini `interface` + `object IndonesianStrings` / `object EnglishStrings` (konstruktor 0 param); `LocalMopoStrings` bertipe `MopoStrings`. String baru: `errBudgetTooHigh`, `syncAuthRequired`, `syncFailed`, `syncOffline`.
- **BUG-002/003:** `AccountDao.reassignAccountId()` + `claimLegacyData()` (`@Transaction`); `registerAccountWithDefaults()` merekonsiliasi `account_id` lama→baru (expenses, history, group sessions, favorites via INSERT OR IGNORE + DELETE, hapus settings/habits/akun lama) lalu mengklaim data `local_default` ke akun pertama dan menghapusnya.
- **BUG-004:** `SyncStatus {SYNCED, AUTH_REQUIRED, OFFLINE, FAILED}` pada `SyncActionResult`; token kosong/HTTP 401 → `AUTH_REQUIRED` (token dihapus); snackbar SCR-09 jujur.
- **BUG-005:** `clearActiveSession()` reset `LAST_SYNC_AT`/`LAST_SELECTED_AREA`; `setActiveSession()` selalu menulis `LAST_SYNC_AT`; `observeProfile()` tidak fallback ke `user_profile` saat sesi kosong.
- **BUG-006..009:** validator (minus ditolak, `BudgetTooHigh`, host/karakter kontrol, https hanya host lokal `.local/.lan`/RFC1918/loopback); onboarding bulanan kosong di-`coerceAtMost(MAX_MONTHLY)`.
- **BUG-010:** `GroupPollSessionView.decisionHistoryId` diteruskan ke `ExpensePrefill` di SCR-06.
- **BUG-013:** `observeTodayTotal()` dinamis lewat tengah malam; `canNavigateForward` WEEKLY membandingkan Senin; `onboarding_privacy_note` (values & values-in) tidak lagi "Tanpa login".
- Tes baru: `BugFixVerificationTest` (memuat kedua objek string di JVM), `InputValidatorsTest` diperluas. `BilingualStringsQaTest` (regex `val IndonesianStrings = MopoStrings(`) diperkirakan gagal sampai Siti menyesuaikan.

---

## 5. Cara Membuka & Menjalankan di Android Studio

1. Buka **Android Studio** (versi yang mendukung AGP `9.3.3` & Gradle `9.5.0`) lalu pilih **Open** pada folder:
   `D:\Kantor_Mobile\proyek\2026-12-mopo\04-aplikasi`
2. Pastikan **Android SDK** mengarah ke `local.properties` (`compileSdk 37`, `build-tools 36.0.0`, `minSdk 26`).
3. *(Opsional — untuk menguji sinkronisasi Backend Lokal)* Jalankan server lokal di terminal terpisah:
   ```powershell
   python D:\Kantor_Mobile\proyek\2026-12-mopo\04-backend-lokal\server.py
   ```
   - Pada **Android Emulator**, alamat default `http://10.0.2.2:8085` langsung terhubung ke server lokal di komputer host.
   - Jika server **tidak dinyalakan**, aplikasi MOPO tetap berfungsi penuh 100% secara offline memakai Room v2.
4. Tunggu **Gradle Sync** selesai, pilih perangkat Android (API 26+) atau emulator, lalu klik **Run (`app`)**.

### 5.1. Cara Melihat Pratinjau Cepat UI di Android Studio (`@Preview` Compose)

Proyek MOPO menyediakan **10 pratinjau Jetpack Compose** langsung tanpa perlu menjalankan emulator:
1. Buka proyek `D:\Kantor_Mobile\proyek\2026-12-mopo\04-aplikasi` di **Android Studio** dan tunggu **Gradle Sync** selesai.
2. Buka file:
   `app/src/main/java/com/sentatsentut/mopo/ui/preview/MopoScreenPreviews.kt`
3. Klik tab **Split** atau **Design** di pojok kanan atas editor Android Studio (klik **Build & Refresh** jika diminta).
4. Seluruh 10 pratinjau layar MOPO akan langsung ter-render berdampingan:
   - `PreviewAuthLogin` (`SCR-00` Masuk Akun, Mode Terang, Bahasa Indonesia)
   - `PreviewAuthRegister` (`SCR-00` Daftar Akun Baru, Mode Terang, Bahasa Indonesia)
   - `PreviewSoloHomeLightId` (`SCR-02` Mode Terang, Bahasa Indonesia)
   - `PreviewSoloHomeDarkEn` (`SCR-02` Mode Gelap, English)
   - `PreviewRestaurantDetail` (`SCR-03` Detail Tempat Makan, Menu & Review TikTok)
   - `PreviewGroupPollSetup` (`SCR-04` Setup Group Poll Oper Ponsel)
   - `PreviewGroupPollResult` (`SCR-06` Hasil Voting Grup & Pemenang)
   - `PreviewExpenseTracker` (`SCR-07` Ringkasan & Riwayat Pengeluaran Makan)
   - `PreviewProfileSettings` (`SCR-09` Akun Aktif & Logout, Kebiasaan Makan Saya, Sinkronisasi Backend Lokal, Profil, Bahasa ID/EN & Tema)
   - `PreviewOnboarding` (`SCR-01` Pengaturan Awal & Profil Lokal)
5. Komponen `LocalFoodImage.kt` memetakan seluruh **42 foto makanan lokal** ke resource `res/drawable-nodpi/food_*` via `painterResource` sehingga **seluruh foto makanan tampil penuh secara native di Android Studio Compose `@Preview` (Layoutlib) maupun runtime**, dengan fallback otomatis ke `assets/images/` dan ikon kategori Material 3 jika file tidak ditemukan.

---

## 6. Panduan Memperbarui / Menukar Dataset Katalog Kuliner (Aman Tanpa Menghapus Data Pengguna)

Seluruh data tempat makan, menu, dan tautan review TikTok dipisahkan dari kode database pada file:
- **`app/src/main/assets/seed/mopo_catalog_jogja.json`**
- Foto makanan lokal disimpan di **`app/src/main/assets/images/`** (dan `res/drawable-nodpi/food_*` untuk preview native).

Langkah memperbarui dataset (misalnya saat memasukkan hasil riset tambahan dari Direktur):
1. Perbarui daftar `restaurants`, `menuItems`, dan `reviewLinks` di `app/src/main/assets/seed/mopo_catalog_jogja.json`.
   - Gunakan `id` unik deterministik per restoran (mis. `"jogja_ugm_001"`).
   - Pastikan `minPriceIdr > 0`, `maxPriceIdr >= minPriceIdr`, `signatureMenuPriceIdr > 0`, koordinat berada dalam batas DIY (`lat [-8.25..-7.50]`, `lng [110.00..110.85]`), seluruh `imageAssetName` tersedia di `assets/images/`, dan seluruh URL review diawali `https://`.
2. **Naikkan nilai `seedVersion`** (misalnya dari `1` menjadi `2`) dan perbarui `dataSource` (misalnya `"JOGJA_CURATED_V2"`).
   - Gunakan `"replaceMode": "FULL_SWAP"` untuk mengganti katalog lama secara penuh, atau `"MERGE_ONLY"` untuk hanya menambah/memperbarui tanpa mengarsipkan tempat lama.
3. **Tidak perlu menaikkan `MopoDatabase.version`.** Saat aplikasi dibuka berikutnya, `CatalogSeedManager.syncCatalogIfNeeded()` akan menjalankan `@Upsert` dalam 1 transaksi Room, menghapus tempat lama yang tidak direferensikan, dan melakukan *soft-archive* (`is_active = false`) untuk tempat lama yang masih memiliki favorit atau riwayat suara grup — sehingga **akun (`user_accounts`), pengaturan (`account_settings`), kebiasaan (`user_habits`), catatan pengeluaran makan (`food_expenses`), favorit (`favorites`), dan riwayat keputusan (`decision_history`) pengguna tetap 100% utuh**.
4. Jalankan `testDebugUnitTest` (`CatalogSeedIntegrityTest`) sebelum mem-build APK baru untuk memverifikasi kelengkapan gambar, URL `https://`, dan kebersihan teks katalog.
