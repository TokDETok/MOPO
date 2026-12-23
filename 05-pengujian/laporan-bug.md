# Laporan Bug — PT Sentat Sentut

> **Aturan Wajib QA:**
> - Laporkan hanya bug yang benar-benar ditemukan melalui eksekusi tes nyata atau pemeriksaan kode yang dapat diverifikasi.
> - Jika sebuah area/fitur belum dijalankan tesnya, tulis jujur **`belum diuji`** (jangan mengarang hasil tes).
> - Dokumen internal ini ditulis dalam **Bahasa Indonesia**.

---

## 1. Informasi Pengujian
- **Nama Proyek:** MOPO (Aplikasi Pembuat Keputusan Tempat Makan & Pencatat Pengeluaran Makan — Area Yogyakarta / DIY)
- **Versi / Commit yang Diuji:** Build lokal Tahap 4b (`v1.0.0-debug`, Room `version = 2`, Backend Lokal `MopoLocalBackend/2.0`, `preview-mopo.html`)
- **Tanggal Pengujian:** `2026-12-16` (putaran 1), `2026-12-23` (putaran 2 - uji ulang regresi)
- **Penguji:** `qa-tester` (Siti Rahma)
- **Lingkungan Uji:**
  - Unit Test Gradle (`testDebugUnitTest`, JDK 24, Gradle 9.5.0): **Gagal** (`31/35` LULUS, **`4` GAGAL** mengekspos bug nyata + crash native JVM `0xC0000409` saat runtime load `MopoStrings`)
  - Pengujian Backend Lokal (`py -m unittest test_backend.py -v` + probing edge cases): `test_backend.py` **Lulus (`4/4`)**, probing edge cases mengungkap `BUG-011`
  - Validasi Sintaks `preview-mopo.html` (`node --check`): **Lulus (`exit 0`)**, audit fungsional mengungkap `BUG-012`
  - Emulator / Perangkat Android (min Android 8.0 / API 26): **`belum diuji`**

---

## 2. Ringkasan Temuan Bug
| Tingkat Keparahan | Jumlah Terbuka | Jumlah Selesai |
| :--- | :---: | :---: |
| **Kritis** (aplikasi crash / kehilangan data / celah keamanan fatal) | 0 | 2 |
| **Tinggi** (fitur utama tidak berjalan sesuai kebutuhan) | 0 | 2 |
| **Sedang** (fitur berjalan tetapi ada kesalahan tampilan/validasi) | 0 | 8 |
| **Rendah** (typo minor / kerapian kecil) | 0 | 1 |
| **Total** | **0** | **13** |

---

## 3. Detail Daftar Bug

### `BUG-001` — `data class MopoStrings` Memiliki 266 Parameter Konstruktor (Melampaui Batas JVM 255 Slot), Memicu Crash Fatal JVM `0xC0000409`
- **Tingkat Keparahan:** Kritis
- **Status:** Selesai
- **Ditemukan Lewat:** Unit Test + Inspeksi Bytecode (`javap`)
- **Layar / Fitur Terkait:** Seluruh Antarmuka Aplikasi (Kamus Dwibahasa ID/EN dipanggil pertama kali pada `MainActivity.onCreate`)
- **File / Lokasi Kode (jika diketahui):** `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/ui/i18n/MopoStrings.kt` (baris `12–300`, `357–893`)
- **Langkah Reproduksi:**
  1. Buka `MopoStrings.kt` dan hitung jumlah properti konstruktor `data class MopoStrings` (`1` field `language` + `265` field `String` = `266` parameter).
  2. Jalankan `javap -p` pada `MopoStrings.class` hasil kompilasi Debug.
  3. Muat `IndonesianStrings` atau `EnglishStrings` pada runtime JVM melalui unit test (atau saat aplikasi dimulai di runtime ART/Layoutlib).
- **Hasil Aktual:**
  - Bytecode `MopoStrings.<init>` dan `MopoStrings.copy` memiliki `266` parameter (`+ 1` slot `this` = **`267` slot**), dan `copy$default` memiliki ~`277` slot — melampaui batas keras **JVM Specification §4.3.3 (maksimal 255 slot parameter)**.
  - Saat dimuat oleh `BilingualStringsQaTest` di JVM JDK 24, proses test worker langsung crash fatal (`NTSTATUS 0xC0000409` — stack buffer overrun).
  - Test `BilingualStringsQaTest > mopoStringsConstructorDoesNotExceedJvm255ParameterSlotLimit` GAGAL (`266 > 254`).
- **Hasil yang Diharapkan:** Kamus `MopoStrings` tidak melampaui batas 254 parameter konstruktor (disarankan memecah menjadi sub-data class per modul atau mengubah `MopoStrings` menjadi `interface` yang diimplementasikan oleh `object IndonesianStrings : MopoStrings` dan `object EnglishStrings : MopoStrings`) sehingga aman 100% di JVM, Android Studio `@Preview`, dan Android ART API 26+.
- **Bukti / Pesan Error:**
  ```text
  Process 'Gradle Test Executor 1' finished with non-zero exit value -1073740791 (NTSTATUS 0xC0000409)
  javap: public com.sentatsentut.mopo.ui.i18n.MopoStrings(... [len=4869]
  BilingualStringsQaTest > mopoStringsConstructorDoesNotExceedJvm255ParameterSlotLimit FAILED
  ```
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - BilingualStringsQaTest 5/5 LULUS (refleksi: MopoStrings adalah interface, IndonesianStrings/EnglishStrings termuat di JVM tanpa crash, 0 konstruktor >254 parameter, kunci String ID=EN identik >200 properti, tidak kosong, 0 'dummy'; sumber tidak lagi memuat 'data class MopoStrings('). Source: MopoStrings.kt baris 16 (interface), 367 (object IndonesianStrings), 640 (object EnglishStrings). testDebugUnitTest tidak crash 0xC0000409.

---

### `BUG-002` — Crash `SQLiteConstraintException (UNIQUE username)` Saat Login Backend untuk Username yang Sebelumnya Terdaftar Offline dengan `account_id` Berbeda
- **Tingkat Keparahan:** Kritis
- **Status:** Selesai
- **Ditemukan Lewat:** Inspeksi Kode
- **Layar / Fitur Terkait:** `SCR-00` Masuk Akun & Sinkronisasi Backend Lokal
- **File / Lokasi Kode (jika diketahui):**
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/repository/AuthRepository.kt` (baris `255–289`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/local/dao/AccountDao.kt` (baris `24–25`, `68–76`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/local/entity/UserAccountEntity.kt` (baris `11–15`)
- **Langkah Reproduksi:**
  1. Matikan backend lokal (`server.py`), lalu daftar akun baru `"rina_ugm"` di Android (Room lokal menghasilkan `account_id = acc_lokal_1`).
  2. Nyalakan `server.py` dan daftarkan username `"rina_ugm"` di backend lokal (mis. dari `preview-mopo.html`), sehingga backend menghasilkan `account_id = acc_server_2`.
  3. Logout di Android, lalu Login kembali dengan `"rina_ugm"` saat backend aktif.
- **Hasil Aktual:** `AuthRepository.login()` mengambil `accountId = payload.account.accountId` (`acc_server_2`) lalu memanggil `accountDao.registerAccountWithDefaults(accountEntity, ...)` (`@Upsert`). Karena PK `account_id` berbeda dari baris lokal `acc_lokal_1`, `@Upsert` mencoba `INSERT` baris baru dengan `username = "rina_ugm"` dan langsung membentur `UNIQUE INDEX idx_user_accounts_username` tanpa `try-catch` → aplikasi **crash (`SQLiteConstraintException`)**. Selain itu, data pengeluaran/favorit/riwayat yang terikat ke `acc_lokal_1` tidak dimigrasikan ke `acc_server_2`.
- **Hasil yang Diharapkan:** Saat `localExisting != null` dan `localExisting.accountId != payload.account.accountId`, rekonsiliasi transaksi dilakukan secara atomik (memperbarui `account_id` pada `food_expenses`, `favorites`, `decision_history`, `group_sessions` atau mempertahankan integritas akun tanpa melanggar `UNIQUE(username)`).
- **Bukti / Pesan Error:** Inspeksi langsung `AuthRepository.kt` baris `257–288` (`val localExisting = accountDao.getAccountByUsername(username)` hanya dibaca untuk `createdAt`, tidak merekonsiliasi konflik `account_id` terhadap `idx_user_accounts_username`).
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - Audit statis: AuthRepository.kt:266 membaca localExisting, :283 reconcileFromId = localExisting.accountId yang berbeda; AccountDao.kt:104-115 @Transaction reassignAccountId() memindahkan food_expenses/decision_history/group_sessions/favorites lalu menghapus baris akun lama sebelum upsert (tidak ada pelanggaran UNIQUE(username)). Uji runtime Room/emulator: belum diuji.

---

### `BUG-003` — Data Warisan Room v1 (`local_default`) Terkunci Permanen & Tidak Dapat Diakses di UI Setelah Upgrade v1 → v2
- **Tingkat Keparahan:** Tinggi
- **Status:** Selesai
- **Ditemukan Lewat:** Inspeksi Kode
- **Layar / Fitur Terkait:** Startup Routing (`MainActivity`) & Upgrade Room v1 → v2
- **File / Lokasi Kode (jika diketahui):**
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/MainActivity.kt` (baris `36–45`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/local/MopoMigrations.kt` (baris `142–222`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/InputValidators.kt` (baris `21`, `27`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/security/PasswordHasher.kt` (baris `49`)
- **Langkah Reproduksi:**
  1. Pada perangkat yang sebelumnya memakai MOPO Room v1 (sudah punya catatan `food_expenses`, `favorites`, `decision_history`, & `user_profile`; DataStore `active_account_id` masih kosong `""`), pasang pembaruan aplikasi Room v2.
  2. Buka aplikasi. `MIGRATION_1_2` menyalin seluruh data v1 ke `account_id = 'local_default'` dengan `password_hash = ''`.
  3. Amati layar awal yang dibuka oleh `MainActivity`.
- **Hasil Aktual:** `MainActivity` melihat `snap.activeAccountId.isBlank()` lalu mengarahkan pengguna ke `SCR-00` (`AuthScreen`). Pengguna tidak bisa login sebagai `local_default` (diblokir `RESERVED_USERNAMES` & hash kosong), sehingga terpaksa mendaftar akun baru (`acc_...`). Akibatnya seluruh data v1 milik pengguna terperangkap di `account_id = 'local_default'` dan tidak pernah tampil lagi di UI.
- **Hasil yang Diharapkan:** Saat upgrade v1 → v2 terdeteksi (baris `local_default` memiliki data v1 dan belum ada akun terdaftar lain), aplikasi menyediakan klaim/pemindahan otomatis data `local_default` ke akun pertama yang didaftarkan pengguna atau opsi melanjutkan sesi warisan sebelum diikat ke akun baru.
- **Bukti / Pesan Error:** `MainActivity.kt:38-41` (`val hasActiveAccount = snap.activeAccountId.isNotBlank() && ...; !hasActiveAccount -> MopoRoutes.AUTH`) tanpa pemeriksaan/migrasi data `LEGACY_DEFAULT_ACCOUNT_ID`.
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - Audit statis: AccountDao.kt:121 @Transaction claimLegacyData() memindahkan data 'local_default' (v1) ke akun pertama + menyalin bujet/onboarding; dipanggil AuthRepository.kt:362 pada alur masuk/daftar. Uji runtime upgrade v1->v2 di perangkat: belum diuji.

---

### `BUG-004` — `syncNow()` Menampilkan Snackbar Sukses Palsu (*False Positive*) untuk Akun Offline (Tanpa Token) & Saat Token Ditolak `401 UNAUTHORIZED`
- **Tingkat Keparahan:** Tinggi
- **Status:** Selesai
- **Ditemukan Lewat:** Inspeksi Kode
- **Layar / Fitur Terkait:** `SCR-09` Profil & Pengaturan (Kartu Sinkronisasi Backend Lokal)
- **File / Lokasi Kode (jika diketahui):**
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/repository/AuthRepository.kt` (baris `468–471`, `497–500`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/ui/screens/profile/ProfileSettingsScreen.kt` (baris `113–121`)
- **Langkah Reproduksi:**
  1. Matikan `server.py`, lalu daftar akun baru di Android (sesi berjalan lokal dengan `encryptedSessionToken == ""`).
  2. Nyalakan `server.py` di host, buka `SCR-09`, lalu ketuk tombol **"Sinkronkan Sekarang"**.
  3. *(Kasus kedua)* Login saat server nyala, lalu hapus/cabut sesi di SQLite backend sehingga token menghasilkan HTTP `401 UNAUTHORIZED`, kemudian ketuk **"Sinkronkan Sekarang"**.
- **Hasil Aktual:** Pada kedua kasus tersebut, `AuthRepository.syncNow()` mengembalikan `SyncActionResult(connected = true, syncedAt = prefsSnap.lastSyncAt)` tanpa pernah berhasil menyimpan data ke backend, lalu `ProfileSettingsScreen` menampilkan Snackbar **`"Data akun & kebiasaan berhasil disinkronkan!"`** (palsu), sementara `04-backend-lokal/data/accounts/<username>.json` tidak dibuat/tidak diperbarui.
- **Hasil yang Diharapkan:** Bedakan status hasil sinkronisasi (`SYNCED`, `AUTH_REQUIRED`, `OFFLINE`): bila token kosong/401, tampilkan pesan yang jujur meminta pengguna masuk ulang untuk mengaktifkan sinkronisasi backend lokal (dan jangan tampilkan pesan berhasil disinkronkan).
- **Bukti / Pesan Error:** `AuthRepository.kt:468-471` (`if (account == null || settings == null || token.isNullOrBlank()) { val healthy = checkBackendHealth(); return@withContext SyncActionResult(connected = healthy, ...) }`) dan baris `497-500` (`is BackendCallResult.ApiError -> SyncActionResult(connected = true, ...)`).
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - Audit statis: AuthRepository.kt:54 enum SyncStatus {SYNCED, AUTH_REQUIRED, OFFLINE, FAILED}; ProfileSettingsScreen.kt:119-122 memetakan snackbar jujur per status (snackSyncSuccess hanya untuk SYNCED). Uji UI: belum diuji.

---

### `BUG-005` — Kebocoran State DataStore Lintas Akun (`last_sync_at` & `last_selected_area`) dan Fallback Profil Singleton `user_profile` Saat Logout / Ganti Akun
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Inspeksi Kode
- **Layar / Fitur Terkait:** `SCR-09` Profil & Pengaturan, `SCR-02` Solo Home (Isolasi Multi-Akun)
- **File / Lokasi Kode (jika diketahui):**
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/local/prefs/MopoPreferencesDataStore.kt` (baris `143–156`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/repository/UserRepository.kt` (baris `52–74`, `110–121`)
- **Langkah Reproduksi:**
  1. Login sebagai Akun A dan lakukan sinkronisasi ke backend (`Keys.LAST_SYNC_AT` terisi timestamp Akun A).
  2. Logout dari Akun A (`clearActiveSession()`).
  3. Daftar/Login Akun B dalam mode offline (`setActiveSession(..., lastSyncAt = null)`), lalu buka `SCR-09`.
- **Hasil Aktual:** `clearActiveSession()` tidak mereset `Keys.LAST_SYNC_AT` ke `0L` maupun `Keys.LAST_SELECTED_AREA` ke `ALL_DIY`. Akun B menampilkan *"Sinkronisasi terakhir: [waktu milik Akun A]"* meski Akun B belum pernah disinkronkan. Selain itu, `UserRepository.saveProfile()` menimpa tabel singleton `user_profile (id = 1)` dan `observeProfile()` melakukan fallback ke baris singleton tersebut saat `activeAccountId` kosong.
- **Hasil yang Diharapkan:** `clearActiveSession()` wajib me-reset `LAST_SYNC_AT = 0L`, `LAST_SELECTED_AREA = ALL_DIY`, dan `setActiveSession()` wajib selalu mengatur `LAST_SYNC_AT` (`lastSyncAt ?: 0L`); `observeProfile()` tidak memancarkan cache singleton akun lama saat sesi sedang keluar.
- **Bukti / Pesan Error:** `MopoPreferencesDataStore.kt:149-156` hanya menghapus `ACTIVE_ACCOUNT_ID`, `ACTIVE_USERNAME`, `ENCRYPTED_SESSION_TOKEN`, dan `ENCRYPTED_SESSION_IV`.
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - Audit statis: MopoPreferencesDataStore.kt:143 setActiveSession memakai lastSyncAt ?: 0L; :153-154 clearActiveSession me-reset LAST_SYNC_AT=0L dan LAST_SELECTED_AREA=ALL_DIY_CODE; UserRepository.kt:54-56 observeProfile tidak memancarkan cache singleton saat accountId kosong.

---

### `BUG-006` — `InputValidators.parsePositiveRupiah()` Diam-Diam Mengubah Input Negatif (`"-15000"`) Menjadi Positif (`+15000L`)
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Unit Test + Inspeksi Kode
- **Layar / Fitur Terkait:** Utilitas Validasi Input Rupiah (`SCR-01`, `SCR-07`/`ExpenseFormSheet`, `SCR-09`)
- **File / Lokasi Kode (jika diketahui):** `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/InputValidators.kt` (baris `85–89`)
- **Langkah Reproduksi:**
  1. Panggil `InputValidators.parsePositiveRupiah("-15000")` (atau jalankan `FormattersAndValidatorsQaTest.parsePositiveRupiahHandlesBlankAndRejectsNegativeStrings`).
- **Hasil Aktual:** Mengembalikan `15000L` (positif) karena `rawInput.trim().filter { it.isDigit() }` menghapus karakter tanda minus `-`.
- **Hasil yang Diharapkan:** Jika string input diawali tanda `-` (angka negatif), `parsePositiveRupiah()` wajib mengembalikan `null` sehingga validasi menolak input negatif dengan jelas.
- **Bukti / Pesan Error:**
  ```text
  FormattersAndValidatorsQaTest > parsePositiveRupiahHandlesBlankAndRejectsNegativeStrings FAILED
      java.lang.AssertionError: Input negatif '-15000' seharusnya ditolak (null), bukan dibersihkan menjadi +15000L expected null, but was:<15000>
  ```
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - FormattersAndValidatorsQaTest 8/8 LULUS (sebelumnya gagal pada parsePositiveRupiah('-15000')).

---

### `BUG-007` — Bujet Harian/Bulanan Melebihi Batas Maksimum Mengembalikan Error Menyesatkan `BudgetTooLow` (*"minimal Rp 5.000"*)
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Unit Test + Inspeksi Kode
- **Layar / Fitur Terkait:** `SCR-01` Onboarding, `SCR-07` Dialog Ubah Bujet, `SCR-09` Edit Profil & Bujet
- **File / Lokasi Kode (jika diketahui):**
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/InputValidators.kt` (baris `107–112`, `123–128`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/ui/screens/onboarding/OnboardingViewModel.kt` (baris `93–95`)
- **Langkah Reproduksi:**
  1. Masukkan bujet harian `50000001` (`> MAX_DAILY_BUDGET_IDR = 50_000_000L`) atau bujet bulanan `600000000` (`> 500_000_000L`) pada `SCR-01` / `SCR-07` / `SCR-09`.
  2. Jalankan `FormattersAndValidatorsQaTest.budgetValidationHandlesExactBoundsAndReportsAccurateErrorWhenAboveMaximum`.
- **Hasil Aktual:** `validateProfile()` dan `validateBudgets()` mengembalikan `ValidationError.BudgetTooLow` yang menampilkan pesan: *"Masukkan batas bujet minimal Rp 5.000."* (sebaliknya dari kesalahan aktual). Selain itu di `OnboardingViewModel.kt:94-95`, bila harian diisi `50.000.000` dan bulanan dikosongkan, `daily * 30L = 1.500.000.000` melampaui batas bulanan dan juga memunculkan `BudgetTooLow`.
- **Hasil yang Diharapkan:** Kembalikan `ValidationError.AmountTooLarge` (atau `BudgetTooHigh` khusus dengan pesan batas maksimal `Rp 50.000.000` harian / `Rp 500.000.000` bulanan).
- **Bukti / Pesan Error:**
  ```text
  FormattersAndValidatorsQaTest > budgetValidationHandlesExactBoundsAndReportsAccurateErrorWhenAboveMaximum FAILED
      java.lang.AssertionError: Bujet di atas maksimum (50.000.001) tidak boleh mengembalikan BudgetTooLow ('minimal Rp 5.000'). Actual: BudgetTooLow
  ```
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - FormattersAndValidatorsQaTest 8/8 LULUS (budget di atas maksimum kini BudgetTooHigh, InputValidators.kt:177,183); OnboardingViewModel.kt:76,95 memakai coerceAtMost(MAX_MONTHLY_BUDGET_IDR) sehingga harian*30 tidak lagi melampaui batas.

---

### `BUG-008` — `InputValidators.isSafeHttpsUrl()` Meloloskan Host Malformed (`https://..`, `https://.com/path`) dan Karakter Kontrol Newline (`\n`)
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Unit Test + Inspeksi Kode
- **Layar / Fitur Terkait:** `SCR-02`, `SCR-03`, `SCR-08` (Validasi Tautan Review Eksternal `ExternalLinkHelper`)
- **File / Lokasi Kode (jika diketahui):** `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/InputValidators.kt` (baris `166–172`)
- **Langkah Reproduksi:**
  1. Jalankan `ExternalLinkValidationQaTest.isSafeHttpsUrlRejectsMalformedDotOnlyHostsAndControlChars` dengan input `"https://.."`, `"https://.com/path"`, dan `"https://example.com\njavascript:alert(1)"`.
- **Hasil Aktual:** Ketiga input tidak valid tersebut mengembalikan `true` karena validasi hanya memeriksa `host.isNotBlank() && host.contains('.') && !host.contains(' ')`.
- **Hasil yang Diharapkan:** Tolak seluruh URL yang mengandung whitespace/karakter kontrol (`\s`, `\r`, `\n`, `\t`), host yang diawali/diakhiri titik, mengandung `..`, atau tidak sesuai format hostname valid.
- **Bukti / Pesan Error:**
  ```text
  ExternalLinkValidationQaTest > isSafeHttpsUrlRejectsMalformedDotOnlyHostsAndControlChars FAILED
      java.lang.AssertionError: Host '..' tidak valid dan wajib ditolak
  ```
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - ExternalLinkValidationQaTest 4/4 LULUS (host '..', '.com', newline ditolak; InputValidators.kt:75 menolak whitespace/karakter kontrol).

---

### `BUG-009` — Ketidakselarasan Akses LAN HP Fisik Antara Panduan `04-backend-lokal/README.md` (`http://192.168.x.x:8085`) dengan Validasi Android & `network_security_config.xml`
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Inspeksi Kode + Unit Test Eksisting (`InputValidatorsTest`)
- **Layar / Fitur Terkait:** `SCR-09` Pengaturan Alamat Server Lokal (Uji Sinkronisasi HP Fisik)
- **File / Lokasi Kode (jika diketahui):**
  - `04-backend-lokal/README.md` (baris `23–27`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/InputValidators.kt` (baris `70–83`)
  - `04-aplikasi/app/src/main/res/xml/network_security_config.xml` (baris `3–8`)
- **Langkah Reproduksi:**
  1. Ikuti instruksi `04-backend-lokal/README.md` baris `23–27`: jalankan `py server.py --host 0.0.0.0 --port 8085`, lalu masukkan `http://192.168.1.10:8085` di kolom **Alamat Server Lokal** `SCR-09` dan klik **Simpan URL**.
- **Hasil Aktual:** `InputValidators.isSafeLocalBackendUrl()` menolak `http://192.168.1.10:8085` (mengembalikan `BackendUrlInvalid`), dan `network_security_config.xml` juga memblokir cleartext HTTP selain `10.0.2.2`, `127.0.0.1`, `localhost`. Di sisi lain, untuk skema `https://`, `isSafeLocalBackendUrl` (baris 80–82) meloloskan domain publik sembarang (`https://evil.example.com`) karena tidak membatasi ke host lokal.
- **Hasil yang Diharapkan:** Selaraskan panduan dan implementasi: rekomendasikan `adb reverse tcp:8085 tcp:8085` dengan `http://127.0.0.1:8085` pada `README.md` (menjaga kepatuhan keamanan cleartext loopback-only yang ketat), serta perketat validasi host pada `isSafeLocalBackendUrl()` agar tidak menerima domain internet publik untuk skema `https://`.
- **Bukti / Pesan Error:** `InputValidatorsTest.kt:69` (`assertFalse(InputValidators.isSafeLocalBackendUrl("http://192.168.1.20:8085"))`) bertentangan langsung dengan contoh `http://192.168.1.10:8085` di `04-backend-lokal/README.md:27`.
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - README.md:21,25,31,39,41 kini memakai adb reverse + http://127.0.0.1:8085 (tanpa 192.168.x.x); InputValidators.kt:23 LOOPBACK_HOSTS = {10.0.2.2, 127.0.0.1, localhost}, isSafeLocalBackendUrl (baris 114) dibatasi ke host lokal. InputValidatorsTest 6/6 LULUS. Uji di HP fisik: belum diuji.

---

### `BUG-010` — Pengeluaran yang Dicatat dari Hasil Group Poll (`SCR-06`) Tidak Meneruskan `decisionHistoryId`, Sehingga Badge "Sudah dicatat" Tidak Muncul di `SCR-08`
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Inspeksi Kode
- **Layar / Fitur Terkait:** `SCR-06` Hasil Group Poll → `SCR-07` Pengeluaran → `SCR-08` Riwayat Keputusan
- **File / Lokasi Kode (jika diketahui):**
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/ui/screens/group/GroupPollResultScreen.kt` (baris `384–393`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/repository/GroupPollRepository.kt` (baris `202–215`)
- **Langkah Reproduksi:**
  1. Selesaikan 1 sesi Group Poll hingga pemenang muncul di `SCR-06` (otomatis tersimpan ke `decision_history`).
  2. Ketuk **"Catat Pengeluaran Saya di Sini"** pada `SCR-06`, lalu simpan pengeluaran di `SCR-07`.
  3. Buka `SCR-08` tab **Riwayat Keputusan**.
- **Hasil Aktual:** `GroupPollResultScreen.kt:385-392` tidak menyertakan `decisionHistoryId` (default `null`), sehingga `food_expenses.decision_history_id` tersimpan `NULL` dan item riwayat Grup di `SCR-08` tetap menampilkan tombol **"+ Catat Pengeluaran"** alih-alih badge **"Sudah dicatat"** (berbeda dengan Solo di `SoloHomeScreen.kt:113` & `RestaurantDetailScreen.kt:157`).
- **Hasil yang Diharapkan:** Sertakan ID `decision_history` untuk sesi grup terkait pada `GroupPollSessionView` dan teruskan ke `ExpensePrefill.decisionHistoryId` saat tombol di `SCR-06` diketuk.
- **Bukti / Pesan Error:** Inspeksi `GroupPollResultScreen.kt:384-393` (field `decisionHistoryId` absen).
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - Audit statis: GroupPollResultScreen.kt:392 decisionHistoryId = view.decisionHistoryId; GroupPollRepository.kt:33 field decisionHistoryId pada view, :275 diisi historyId. Uji UI badge 'Sudah dicatat': belum diuji.

---

### `BUG-011` — Backend Lokal `PUT /api/account/sync` Menerima Nilai Negatif pada `categoryCounts` & `avgMealSpendIdr` Tak Terbatas, serta `POST /api/auth/register` Menolak `displayName: null`
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Pengujian Otomatis Backend (`qa_verify_backend_edges.py`) + Inspeksi Kode
- **Layar / Fitur Terkait:** Backend Lokal `PUT /api/account/sync` & `POST /api/auth/register`
- **File / Lokasi Kode (jika diketahui):** `04-backend-lokal/server.py` (baris `594`, `906–934`)
- **Langkah Reproduksi:**
  1. Login ke backend lokal, lalu kirim `PUT /api/account/sync` dengan `habits.categoryCounts = {"SOUPY": -5, "FRIED": 2}` dan `habits.avgMealSpendIdr = 999999999`.
  2. Kirim `POST /api/auth/register` dengan `{"username": "tester_null", "password": "password123", "displayName": null}`.
- **Hasil Aktual:**
  - `PUT /api/account/sync` mengembalikan `HTTP 200` dan menyimpan `categoryCounts: {"SOUPY": -5, ...}` serta `avgMealSpendIdr: 999999999` ke `mopo_backend.db` dan `data/accounts/<username>.json`.
  - `POST /api/auth/register` dengan `displayName: null` mengembalikan `HTTP 400 VALIDATION_ERROR` alih-alih fallback ke `username` (karena `body.get("displayName", username)` menghasilkan `None`, dan `validate_display_name` dipanggil tanpa argumen `fallback=username`).
- **Hasil yang Diharapkan:** Clamp/tolak nilai negatif pada `categoryCounts` (`>= 0`) dan batasi `avgMealSpendIdr` (`0..50_000_000`); teruskan `fallback=username` pada `validate_display_name(body.get("displayName"), fallback=username)`.
- **Bukti / Pesan Error:**
  ```text
  [PASS] SYNC_NEGATIVE_COUNTS_AND_HUGE_AVG: HTTP 200, habits={..., 'avgMealSpendIdr': 999999999, ..., 'categoryCounts': {'SOUPY': -5, 'FRIED': 2, ...}}
  [PASS] REGISTER_DISPLAYNAME_NULL_BEHAVIOR: HTTP 400: {'ok': False, 'error': {'code': 'VALIDATION_ERROR', ...}}
  ```
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - py -m unittest test_backend.py -v: 10/10 OK (91 dtk). test_05 (displayName null/kosong fallback ke username), test_06 (categoryCounts -5 ditolak, avgMealSpendIdr 999999999 ditolak, batas 50_000_000 lolos, mirror JSON bersih).

---

### `BUG-012` — `preview-mopo.html`: Label `"SCR-00"` Hilang pada Bahasa Inggris (`TEXT.en.scrNames`), `peakMealSlot` Hardcode `"LUNCH"`, Token Lama Tidak Dibersihkan Saat Pindah Akun Lokal, & Validasi Bujet Kurang Lengkap
- **Tingkat Keparahan:** Sedang
- **Status:** Selesai
- **Ditemukan Lewat:** Verifikasi Statis + Inspeksi Kode
- **Layar / Fitur Terkait:** Pratinjau Browser `04-aplikasi/preview-mopo.html` (`SCR-00`, `SCR-07`, `SCR-09`, Panel Kontrol)
- **File / Lokasi Kode (jika diketahui):** `04-aplikasi/preview-mopo.html` (baris `1375–1377`, `1612–1631`, `3898`, `4082`, `5707`, `5958`)
- **Langkah Reproduksi:**
  1. Buka `04-aplikasi/preview-mopo.html`, klik tombol bahasa **EN • English** di panel kontrol. Amati tombol lompat layar `SCR-00`.
  2. Periksa fungsi `applyAccountSession()` (baris 3898), `syncNowWithBackend()` (baris 4082), `saveProfileForm()` (baris 5707), dan `saveQuickBudgetModal()` (baris 5958).
- **Hasil Aktual:**
  - `TEXT.en.scrNames` tidak mendefinisikan kunci `"SCR-00"` (`en_scr00_defined=False`), sehingga tombol `SCR-00` pada mode EN kehilangan teks nama layar.
  - `syncNowWithBackend()` men-hardcode `peakMealSlot: "LUNCH"` alih-alih mengirim slot aktual pengguna.
  - `applyAccountSession()` memakai `if (tokenStr) state.backend.token = tokenStr;` sehingga tidak mengosongkan token akun lama ketika masuk akun demo/lokal (`tokenStr === ""`).
  - `saveProfileForm()` dan `saveQuickBudgetModal()` tidak memeriksa `monthly >= daily` (dan `saveQuickBudgetModal()` tidak memanggil `syncSettingsToBackend()`).
  - Subjudul panel kontrol masih menyebut *"Tahap 3 Desain • Gerbang Persetujuan 2"* & *"Lompat Cepat ke 9 Layar"* (seharusnya 10 layar `SCR-00`..`SCR-09`).
- **Hasil yang Diharapkan:** Lengkapi `"SCR-00": "Sign In & Register"` di `TEXT.en.scrNames`, selalu set `state.backend.token = tokenStr || ""`, hitung `peakMealSlot` dinamis, tambahkan validasi `monthly >= daily`, dan perbarui label 10 layar.
- **Bukti / Pesan Error:** Hasil audit PowerShell: `en_scr00_defined=False` (meski `node --check` exit `0` dan `dummy_in_preview=0`).
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - node --check script preview-mopo.html exit 0; dummy=0. TEXT.en.scrNames['SCR-00'] ada (baris 1627); state.backend.token = tokenStr || '' (baris 4016); peakMealSlot dinamis via computeDynamicPeakMealSlot (baris 3466, 4173-4197); validateBudgetPair (baris 3403-3421, dipakai di 5833 & 6084, termasuk monthly < daily); saveQuickBudgetModal memanggil syncSettingsToBackend (6094); label panel '10 Layar (SCR-00 - SCR-09)' (baris 1375,1377,1617,1619). Uji interaktif di browser: belum diuji.

---

### `BUG-013` — 3 Warning Deprecation `Locale("in", "ID")`, Batas Hari Statis `observeTodayTotal()`, Navigasi Mingguan `canNavigateForward`, & Teks XML Lama
- **Tingkat Keparahan:** Rendah
- **Status:** Selesai
- **Ditemukan Lewat:** Kompilasi Gradle (`:app:compileDebugKotlin`) + Inspeksi Kode
- **Layar / Fitur Terkait:** `SCR-02` Strip Bujet Hari Ini, `SCR-07` Navigator Tanggal/Minggu, & Resource XML
- **File / Lokasi Kode (jika diketahui):**
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/Formatters.kt` (baris `101`, `128`, `140`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/data/repository/ExpenseRepository.kt` (baris `43–48`)
  - `04-aplikasi/app/src/main/java/com/sentatsentut/mopo/ui/screens/expense/ExpenseViewModel.kt` (baris `54`)
  - `04-aplikasi/app/src/main/res/values/strings.xml` & `values-in/strings.xml` (baris `22`)
- **Langkah Reproduksi:**
  1. Jalankan `:app:compileDebugKotlin` — terlihat 3 warning deprecation pada `Formatters.kt`.
  2. Tinjau `ExpenseRepository.observeTodayTotal()` (evaluasi `startOfTodayMillis()`/`endOfTodayMillis()` hanya sekali saat Flow dibuat), `ExpenseTrackerUiState.canNavigateForward` (periode `WEEKLY` tidak membandingkan Senin minggu berjalan), dan `strings.xml` baris 22 (`"No login required."` / `"Tanpa login."`).
- **Hasil Aktual:** Terdapat 3 warning kompilator; strip sisa bujet hari ini di `SCR-02` tidak berganti otomatis jika aplikasi hidup melewati pukul `00:00`; tombol panah maju periode mingguan berpotensi aktif tanpa efek bila `anchorDate` bukan hari ini namun masih di minggu yang sama; teks `onboarding_privacy_note` di `strings.xml` tidak selaras dengan Tahap 4b.
- **Hasil yang Diharapkan:** Ganti `Locale("in", "ID")` menjadi `Locale.forLanguageTag("id-ID")`, hitung ulang batas hari secara dinamis saat resume/hari berganti, bandingkan Senin minggu `anchorDate` vs Senin minggu `today` pada `canNavigateForward`, dan selaraskan `strings.xml`.
- **Bukti / Pesan Error:**
  ```text
  w: Formatters.kt:101:62 'constructor(p0: String!, p1: String!): Locale' is deprecated. Deprecated in Java.
  w: Formatters.kt:128:62 'constructor(p0: String!, p1: String!): Locale' is deprecated. Deprecated in Java.
  w: Formatters.kt:140:62 'constructor(p0: String!, p1: String!): Locale' is deprecated. Deprecated in Java.
  ```
- **Catatan Perbaikan & Uji Ulang (putaran 2, 2026-12-23):** Selesai - Kompilasi ulang paksa :app:compileDebugKotlin --rerun: BUILD SUCCESSFUL, 0 warning 'w:' (log: gradle-kotlin-warnings-putaran2.log). Formatters.kt:17 Locale.forLanguageTag('id-ID'); ExpenseRepository.kt:46-56 todayRangeTicker (batas hari dinamis); ExpenseViewModel.kt:56 canNavigateForward membandingkan mondayOf(anchor) vs mondayOf(today); strings.xml baris 22 diperbarui.

---


## 3b. Hasil Uji Ulang Regresi (Putaran 2 - 2026-12-23)
- `assembleDebug testDebugUnitTest --no-daemon`: BUILD SUCCESSFUL (4m 13s); **41 tes, 41 lulus, 0 gagal, 0 error, 0 skip**; `app-debug.apk` = 26.878.592 byte (~25,6 MiB).
- Kompilasi Kotlin ulang paksa: **0 warning** (`gradle-kotlin-warnings-putaran2.log`).
- Backend `test_backend.py`: **10/10 OK**.
- 13 dari 13 bug dinyatakan **Selesai** berdasarkan bukti tes JVM / Python / node / audit statis di atas. Bug baru **BUG-014 dst.: tidak ditemukan** pada putaran ini.
- Catatan: tes `BilingualStringsQaTest` milik QA sempat usang (membaca source `data class`) - ini cacat tes, bukan cacat produksi; sudah diperbarui ke pemeriksaan refleksi interface/object tanpa melemahkan jaminan BUG-001.
- Perbaikan yang hanya diverifikasi statis (BUG-002, 003, 004, 005, 010) belum teruji di emulator/perangkat - lihat bagian 4.

---
## 4. Cakupan yang Belum Diuji
> Catatan jujur area dan perangkat yang belum dijalankan pada sesi Tahap 5 QA ini sehingga Direktur, Manajer Proyek, dan `security-devops` mengetahui kondisi faktualnya:

- **Uji UI manual & interaksi penuh pada perangkat Android fisik / Emulator Android 8.0 (API 26) hingga Android 15/16 (`TC-007`, `TC-008`, `TC-009`, `TC-011`, `TC-012`, `TC-018`, `TC-019`, `TC-022`, `TC-023`, `TC-024`, `TC-030`)** — status: **`belum diuji`**.
- **Uji Instrumented UI Android (`connectedDebugAndroidTest`) & Room Instrumented `MigrationTestHelper` di SQLite 3.19 perangkat API 26 asli** — status: **`belum diuji`** *(migrasi baru diverifikasi via JVM mock `SupportSQLiteDatabase` + eksekusi nyata di Python SQLite 3.45.3)*.
- **Uji integrasi live sinkronisasi Android Emulator (`http://10.0.2.2:8085`) / HP Fisik ↔ `04-backend-lokal/server.py` serta uji enkripsi/dekripsi Android Keystore (`SessionTokenCipher`) di perangkat nyata (`TC-035`)** — status: **`belum diuji`**.
- **Uji pembukaan tautan review TikTok melalui `Intent.ACTION_VIEW` pada perangkat yang memiliki dan tidak memiliki aplikasi TikTok/browser (`TC-008`)** — status: **`belum diuji`**.
- **Uji *Force-Stop* & *App Restart* untuk persistensi Room v2 & DataStore pada perangkat nyata (`TC-019`)** — status: **`belum diuji`**.
- **Uji visual rendering 10 `@Preview` Compose (`MopoScreenPreviews.kt`) pada panel Split/Design Android Studio serta uji interaktif `preview-mopo.html` di browser desktop/mobile** — status: **`belum diuji`**.

