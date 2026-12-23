# Hasil Pengujian (Test Execution Report) — MOPO

- **Proyek:** MOPO (Aplikasi Pembuat Keputusan Tempat Makan & Pencatat Pengeluaran Makan — Area Yogyakarta / DIY)
- **Tahap:** Tahap 5 — Pengujian QA
- **Penguji:** Siti Rahma (`qa-tester`) — PT Sentat Sentut
- **Tanggal Pengujian:** `2026-12-16`
- **Lingkungan Pengujian Aktual:**
  - **OS Host:** Windows (`PowerShell 5.1`)
  - **JDK:** JDK 24 (`C:\Program Files\Java\jdk-24`)
  - **Gradle:** Gradle `9.5.0` lokal (`--no-daemon`)
  - **Android SDK:** `C:\Users\ASUS\AppData\Local\Android\Sdk` (`compileSdk 37`, `targetSdk 36`, `minSdk 26`)
  - **Python:** Python 3 (`py`, SQLite `3.45.3`)
  - **Node.js:** `node --check`
  - **Emulator / Perangkat Android Fisik (min. Android 8.0 / API 26):** **`belum diuji`** *(tidak tersedia perangkat/emulator aktif pada sesi terminal QA ini)*
  - **Uji UI Instrumented (`connectedDebugAndroidTest`):** **`belum diuji`**

---

## 0. HASIL UJI ULANG REGRESI — PUTARAN 2 (2026-12-23) — *terkini*

> Bagian 1–2 di bawah adalah arsip hasil **putaran 1 (2026-12-16)**. Angka terkini ada di bagian ini.

### 0.1. Ringkasan Numerik

| Alat / Suite | Dieksekusi | LULUS | GAGAL | Catatan |
| :--- | :---: | :---: | :---: | :--- |
| `assembleDebug testDebugUnitTest --no-daemon` | 41 tes (10 kelas) | **41** | **0** | BUILD SUCCESSFUL 4m 13s, 0 error, 0 skip. Log: `gradle-putaran2.log` |
| Kompilasi ulang paksa `:app:compileDebugKotlin --rerun` | 1 | 1 | 0 | **0 warning** Kotlin (sebelumnya 3 deprecation). Log: `gradle-kotlin-warnings-putaran2.log` |
| Ukuran `app-debug.apk` | — | — | — | **26.878.592 byte (~25,6 MiB)** |
| Backend `py -m unittest test_backend.py -v` | 10 | **10** | 0 | OK, 90,97 dtk (termasuk test_05/06 BUG-011) |
| `node --check` script `preview-mopo.html` | 1 | 1 | 0 | exit 0; `dummy` = 0 |
| Audit `dummy` UI/XML (`BilingualStringsQaTest`) + preview | 2 | 2 | 0 | 0 kemunculan |
| Uji UI / emulator / HP fisik / instrumented | 0 | 0 | 0 | **`belum diuji`** |

Rincian per kelas (jumlah tes / gagal): BilingualStringsQaTest 5/0, BugFixVerificationTest 3/0, CatalogSeedIntegrityTest 3/0, ExternalLinkValidationQaTest 4/0, FormattersAndValidatorsQaTest 8/0, HabitsAggregatorTest 3/0, InputValidatorsTest 6/0, LocationHelperTest 3/0, MopoMigrationsSchemaQaTest 3/0, PasswordHasherTest 3/0 = **41/0**.

### 0.2. Catatan Tes QA yang Diperbarui
Build Manajer Proyek sebelumnya: 39 tes, 2 gagal di `BilingualStringsQaTest` karena tes membaca source lama (`data class MopoStrings(`). Ini **cacat tes QA yang usang**, bukan bug produksi. `BilingualStringsQaTest.kt` ditulis ulang (tanpa mengubah `src/main/`) dengan pemeriksaan yang tidak dilemahkan: (1) `MopoStrings` harus `interface`; (2) `IndonesianStrings`/`EnglishStrings` termuat & terinisialisasi di JVM; (3) tidak ada konstruktor >254 parameter dan source tidak memuat `data class MopoStrings(`; (4) refleksi getter String: kunci antarmuka = ID = EN, >200 properti, semua tidak kosong, 0 kata `dummy`; (5) bahasa ID ≠ EN; (6) 0 `dummy` di seluruh `ui/` & `strings.xml`. Total kelas ini kini 5 tes (sebelumnya 3).

### 0.3. Edge-case BUG-011 (backend)
`test_05` (`displayName: null`/kosong → fallback `username`) dan `test_06` (`categoryCounts` `-5` ditolak, `avgMealSpendIdr` `999999999` ditolak, batas `50_000_000` diterima, mirror JSON tanpa rahasia) **LULUS**.

### 0.4. Cek BUG-012 (`preview-mopo.html`)
`TEXT.en.scrNames["SCR-00"]` baris 1627; `state.backend.token = tokenStr || ""` baris 4016; `computeDynamicPeakMealSlot()` baris 3466 dipakai di 4089/4173; `validateBudgetPair` baris 3403–3421 (min, maks, `monthly < daily`) dipakai di 5833 & 6084; label panel "10 Layar (SCR-00 – SCR-09)" baris 1375/1377/1617/1619. LULUS statis; interaksi browser `belum diuji`.

### 0.5. Audit Statis Ulang (bukti baris kode)
| Bug | Bukti |
| :--- | :--- |
| BUG-002 | `AuthRepository.kt:266` (`localExisting`), `:283` (`reconcileFromId`); `AccountDao.kt:104-115` `@Transaction reassignAccountId` memindahkan `food_expenses`, `decision_history`, `group_sessions`, `favorites` lalu menghapus akun lama |
| BUG-003 | `AccountDao.kt:121` `@Transaction claimLegacyData`; dipanggil `AuthRepository.kt:362` |
| BUG-004 | `AuthRepository.kt:54` `enum SyncStatus {SYNCED, AUTH_REQUIRED, OFFLINE, FAILED}`; `ProfileSettingsScreen.kt:119-122` pesan per status |
| BUG-005 | `MopoPreferencesDataStore.kt:143` (`lastSyncAt ?: 0L`), `:153-154` reset `LAST_SYNC_AT`/`LAST_SELECTED_AREA`; `UserRepository.kt:54-56` tanpa cache singleton saat logout |
| BUG-010 | `GroupPollResultScreen.kt:392` `decisionHistoryId = view.decisionHistoryId`; `GroupPollRepository.kt:33,275` |

### 0.6. Rekomendasi Akhir (Putaran 2)
**LAYAK lanjut ke Tahap 6 dengan syarat jujur:** 13/13 bug Selesai berdasarkan bukti tes otomatis/audit statis; 41/41 tes JVM, 10/10 tes backend, 0 warning Kotlin; **BUG-014 dst.: tidak ada**. Risiko tersisa: perbaikan BUG-002/003/004/005/010 hanya diverifikasi statis, dan seluruh uji UI/emulator/HP fisik/instrumented (12 skenario) **`belum diuji`** — disarankan uji manual 10 menit (bagian 3) oleh Direktur/penguji perangkat sebelum rilis.

---

## 1. Ringkasan Numerik Jujur (ARSIP Putaran 1)

### 1.1. Ringkasan Skenario Uji (`skenario-uji.md`: `TC-001` – `TC-038`)

| Status Skenario | Jumlah | Persentase dari 38 Skenario | Keterangan Faktual |
| :--- | :---: | :---: | :--- |
| **LULUS** | **15** | 39,5% | Benar-benar dieksekusi & lulus nyata via Gradle JVM, Python unittest, SQLite, & audit statis terverifikasi |
| **GAGAL** | **11** | 28,9% | Ditemukan bug/cacat nyata melalui eksekusi unit test QA (4 fail JVM), probing backend (1 fail), atau inspeksi kode statis mendalam (6 fail) |
| **`belum diuji`** | **12** | 31,6% | Seluruh skenario interaksi UI manual, *force-stop* perangkat, Android 8.0 fisik, & integrasi live emulator ↔ backend lokal |
| **TOTAL SKENARIO** | **38** | **100%** | — |

### 1.2. Ringkasan Eksekusi Tes Otomatis per Lapisan

| Suite / Alat Pengujian | Dieksekusi | LULUS | GAGAL | `belum diuji` | Exit Code |
| :--- | :---: | :---: | :---: | :---: | :---: |
| **Unit Test Android JVM (`testDebugUnitTest`)** — 9 kelas (5 eksisting + 4 kelas QA baru) | 35 | **31** | **4** | 0 | `1` *(4 bug terekspos)* |
| **Backend Lokal Python (`04-backend-lokal/test_backend.py`)** | 4 | **4** | **0** | 0 | `0` |
| **Verifikasi Migrasi SQLite Nyata (`1.json` + 26 SQL `MIGRATION_1_2` → `2.json`)** | 1 | **1** | **0** | 0 | `0` |
| **Verifikasi Edge Case & Keamanan Backend Lokal (`server.py`)** | 11 | **9** | **2** *(catatan bug validasi)* | 0 | `0` *(script audit)* |
| **Cek Sintaks JS `preview-mopo.html` (`node --check`)** | 1 | **1** | **0** | 0 | `0` |
| **Audit Teks `dummy` (UI Android, XML, Seed JSON, Backend, `preview-mopo.html`)** | 1 | **1** | **0** | 0 | `0` |
| **Uji Instrumented UI (`connectedDebugAndroidTest`) & HP Fisik API 26+** | 0 | 0 | 0 | **Seluruhnya `belum diuji`** | `-` |

> **Keputusan Rekomendasi QA Saat Ini:** **BELUM LAYAK RILIS / PERLU PERBAIKAN WAJIB (`HOLD` sebelum Tahap 6/7)** karena ditemukan **2 bug Kritis (`BUG-001` & `BUG-002`)** dan **2 bug Tinggi (`BUG-003` & `BUG-004`)**. Khususnya **`BUG-001` (`MopoStrings` memiliki 266 parameter konstruktor, melampaui batas JVM 255 slot)** telah terbukti menyebabkan **crash fatal `NTSTATUS 0xC0000409` pada JVM** saat `MopoStrings` dimuat ke memori!

---

## 2. Perintah Tes Asli & Output Aktual

### 2.1. Unit Test Android JVM (`testDebugUnitTest`) — 9 Kelas (35 Tes)

File unit test QA baru yang ditambahkan di `04-aplikasi/app/src/test/java/com/sentatsentut/mopo/` *(tanpa mengubah 1 baris pun kode produksi `src/main/`)*:
1. `MopoMigrationsSchemaQaTest.kt` (`3` tes)
2. `FormattersAndValidatorsQaTest.kt` (`8` tes)
3. `BilingualStringsQaTest.kt` (`3` tes)
4. `ExternalLinkValidationQaTest.kt` (`4` tes)

#### A. Eksekusi Pertama (Bukti Crash Fatal Runtime `MopoStrings` — `BUG-001`):
Saat `BilingualStringsQaTest` memuat `IndonesianStrings` & `EnglishStrings` secara langsung di JVM:
```text
> Task :app:compileDebugUnitTestKotlin
> Task :app:testDebugUnitTest FAILED
FAILURE: Build failed with an exception.
> Process 'Gradle Test Executor 1' finished with non-zero exit value -1073740791 (NTSTATUS 0xC0000409)
```
Bukti bytecode `javap -p MopoStrings.class`:
```text
public com.sentatsentut.mopo.ui.i18n.MopoStrings(com.sentatsentut.mopo.domain.model.AppLanguage, java.lang.String, ... [len=4869]
public final com.sentatsentut.mopo.ui.i18n.MopoStrings copy(com.sentatsentut.mopo.domain.model.AppLanguage, java.lang.String, ... [len=4880]
```
*(Konstruktor memiliki **266 parameter** + `this` = **267 slot**, melampaui batas spesifikasi JVM §4.3.3 = **255 slot**.)*

#### B. Eksekusi Penuh Seluruh 9 Kelas (35 Tes) Setelah `BilingualStringsQaTest` Memeriksa Batas Parameter Secara Deterministik:

**Perintah Asli:**
```powershell
$env:JAVA_HOME = 'C:\Program Files\Java\jdk-24'
$env:ANDROID_HOME = 'C:\Users\ASUS\AppData\Local\Android\Sdk'
Set-Location 'D:\Kantor_Mobile\proyek\2026-12-mopo\04-aplikasi'
& 'C:\Users\ASUS\.gradle\wrapper\dists\gradle-9.5.0-bin\bvnork1r7n8i6kp5cnkibsc9q\gradle-9.5.0\bin\gradle.bat' testDebugUnitTest --no-daemon --rerun-tasks
```

**Ringkasan Output Aktual (durasi `3m 59s`, exit code `1`):**
```text
> Task :app:compileDebugKotlin
w: file:///D:/Kantor_Mobile/proyek/2026-12-mopo/04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/Formatters.kt:101:62 'constructor(p0: String!, p1: String!): Locale' is deprecated. Deprecated in Java.
w: file:///D:/Kantor_Mobile/proyek/2026-12-mopo/04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/Formatters.kt:128:62 'constructor(p0: String!, p1: String!): Locale' is deprecated. Deprecated in Java.
w: file:///D:/Kantor_Mobile/proyek/2026-12-mopo/04-aplikasi/app/src/main/java/com/sentatsentut/mopo/domain/util/Formatters.kt:140:62 'constructor(p0: String!, p1: String!): Locale' is deprecated. Deprecated in Java.

> Task :app:testDebugUnitTest

BilingualStringsQaTest > mopoStringsConstructorDoesNotExceedJvm255ParameterSlotLimit FAILED
    java.lang.AssertionError at BilingualStringsQaTest.kt:55

ExternalLinkValidationQaTest > isSafeHttpsUrlRejectsMalformedDotOnlyHostsAndControlChars FAILED
    java.lang.AssertionError at ExternalLinkValidationQaTest.kt:57

FormattersAndValidatorsQaTest > parsePositiveRupiahHandlesBlankAndRejectsNegativeStrings FAILED
    java.lang.AssertionError at FormattersAndValidatorsQaTest.kt:110

FormattersAndValidatorsQaTest > budgetValidationHandlesExactBoundsAndReportsAccurateErrorWhenAboveMaximum FAILED
    java.lang.AssertionError at FormattersAndValidatorsQaTest.kt:126

35 tests completed, 4 failed
```

**Rincian per Kelas Unit Test Android JVM:**

| Kelas Unit Test | Total | LULUS | GAGAL | Catatan |
| :--- | :---: | :---: | :---: | :--- |
| `CatalogSeedIntegrityTest` *(eksisting)* | 3 | 3 | 0 | 28 tempat, 42 foto, `https://`, `allowBackup="false"`, `network_security_config.xml` |
| `HabitsAggregatorTest` *(eksisting)* | 3 | 3 | 0 | 5 slot WIB, agregasi `Long`, round-trip JSON |
| `InputValidatorsTest` *(eksisting)* | 5 | 5 | 0 | Validasi dasar pengeluaran, profil, grup, auth, URL |
| `LocationHelperTest` *(eksisting)* | 3 | 3 | 0 | Haversine & batas koordinat DIY |
| `PasswordHasherTest` *(eksisting)* | 3 | 3 | 0 | PBKDF2 120k iterasi + paritas Python |
| `MopoMigrationsSchemaQaTest` *(QA baru)* | 3 | 3 | 0 | DDL `MIGRATION_1_2` vs `1.json`/`2.json`, PK komposit `favorites`, API 26 safe |
| `BilingualStringsQaTest` *(QA baru)* | 3 | 2 | 1 | 265 field ID/EN & 0 `dummy` LULUS; **GAGAL** pada batas 254 param JVM (`BUG-001`) |
| `FormattersAndValidatorsQaTest` *(QA baru)* | 8 | 6 | 2 | Format & batas dasar LULUS; **GAGAL** pada negatif `parsePositiveRupiah` (`BUG-006`) & error batas atas bujet (`BUG-007`) |
| `ExternalLinkValidationQaTest` *(QA baru)* | 4 | 3 | 1 | Skema berbahaya & guard `ExternalLinkHelper` LULUS; **GAGAL** pada host `..`/`.com`/`\n` (`BUG-008`) |
| **TOTAL** | **35** | **31** | **4** | — |

---

### 2.2. Pengujian Otomatis Backend Lokal (`04-backend-lokal/test_backend.py`)

**Perintah Asli:**
```powershell
Set-Location 'D:\Kantor_Mobile\proyek\2026-12-mopo\04-backend-lokal'
py -m unittest test_backend.py -v
```

**Output Aktual (exit code `0`):**
```text
test_01_health_and_cors (test_backend.MopoLocalBackendTest.test_01_health_and_cors) ... ok
test_02_register_login_logout_and_zero_secrets_in_mirror (test_backend.MopoLocalBackendTest.test_02_register_login_logout_and_zero_secrets_in_mirror) ... ok
test_03_settings_habits_idempotency_and_multi_account_isolation (test_backend.MopoLocalBackendTest.test_03_settings_habits_idempotency_and_multi_account_isolation) ... ok
test_04_payload_too_large_and_validation (test_backend.MopoLocalBackendTest.test_04_payload_too_large_and_validation) ... ok

----------------------------------------------------------------------
Ran 4 tests in 3.474s

OK
```

---

### 2.3. Verifikasi Eksekusi SQLite Nyata `MIGRATION_1_2` & Probing Edge Case Backend Lokal

**Output Aktual (`qa_verify_migration_sqlite.py` & `qa_verify_backend_edges.py`, exit code `0`):**
```text
SQLite version: 3.45.3
Extracted 26 SQL statements from MopoMigrations.kt
PASS: Real SQLite MIGRATION_1_2 matches 2.json 100% (12 tables, all columns/defaults/PKs/indices, v1 data preserved, composite favorites PK verified, 0 FK issues).
[PASS] CORS_FOREIGN_ORIGIN_BLOCKED: None
[PASS] CORS_LOCALHOST_ALLOWED: http://localhost:3000
[PASS] PATH_TRAVERSAL_AND_RESERVED_REJECTED: all 400
[PASS] REGISTER_DISPLAYNAME_NULL_BEHAVIOR: HTTP 400: {'ok': False, 'error': {'code': 'VALIDATION_ERROR', 'messageId': 'Nama panggilan harus berupa teks (1–30 karakter).', 'messageEn': 'Display name must be text (1–30 characters).'}}
[PASS] BOOL_BUDGET_REJECTED: HTTP 400
[PASS] FLOAT_BUDGET_REJECTED: HTTP 400
[PASS] MONTHLY_LT_DAILY_REJECTED: HTTP 400
[PASS] EXPIRED_TOKEN_REJECTED_401: HTTP 401 UNAUTHORIZED
[PASS] SYNC_NEGATIVE_COUNTS_AND_HUGE_AVG: HTTP 200, habits={'topCategory': 'SOUPY', 'favoriteArea': None, 'avgMealSpendIdr': 999999999, 'totalSoloDecisions': 1, 'totalGroupDecisions': 0, 'totalExpensesCount': 1, 'peakMealSlot': None, 'categoryCounts': {'SOUPY': -5, 'FRIED': 2, 'BOILED': 0, 'GRILLED': 0, 'OTHER': 0}, 'topRestaurantId': None, 'topRestaurantName': None, 'updatedAt': 1797377218781}
[PASS] ZERO_SECRETS_IN_MIRROR_JSON: clean
```
*(Perhatikan: `SYNC_NEGATIVE_COUNTS_AND_HUGE_AVG` menunjukkan `PUT /api/account/sync` menerima angka negatif `-5` pada `categoryCounts` dan `999999999` pada `avgMealSpendIdr` dengan HTTP `200` — dilaporkan sebagai **`BUG-011`**.)*

---

### 2.4. Validasi Sintaks JS `preview-mopo.html` (`node --check`) & Audit Kata `dummy`

**Perintah Asli:**
```powershell
$html = Get-Content 'D:\Kantor_Mobile\proyek\2026-12-mopo\04-aplikasi\preview-mopo.html' -Raw
$m = [regex]::Match($html, '<script>([\s\S]*?)</script>')
$jsPath = 'C:\Users\ASUS\.gemini\antigravity\brain\4e064ef4-098e-4a66-b6d1-ecfab2e12b8a\scratch\preview_mopo_extracted.js'
Set-Content -Path $jsPath -Value $m.Groups[1].Value -Encoding UTF8
node --check $jsPath
Write-Output "node_exit=$LASTEXITCODE"
Write-Output ("dummy_in_preview=" + ([regex]::Matches($html, 'dummy', 'IgnoreCase').Count))
Write-Output ("en_scr00_defined=" + ($html -match 'en:\s*\{[\s\S]*?scrNames:\s*\{[^}]*"SCR-00"'))
```

**Output Aktual:**
```text
node_exit=0
dummy_in_preview=0
en_scr00_defined=False
```

**Output Audit `dummy` pada Seluruh Kode Android & Backend:**
```text
dummy_ui_res_seed=0
dummy_data_layer_internal=11   # (hanya nama kolom internal DB Room is_dummy / isDummy = false, tidak tampil di UI)
dummy_backend=0
```

---

## 3. Panduan Cek Manual Singkat (10 Menit) untuk Direktur di HP Android Fisik

> **Prasyarat Penting:** Mohon pastikan **`BUG-001` (Kritis — `MopoStrings` 266 parameter)** hingga **`BUG-004`** telah diperbaiki terlebih dahulu oleh `android-developer` (`Dimas Wijaya`) dan APK debug terbaru sudah di-build ulang sebelum diuji di HP fisik!

| Menit | Area Uji | Langkah Cepat di HP Android Fisik (min. Android 8.0 / API 26) | Yang Harus Dipastikan Berhasil |
| :---: | :--- | :--- | :--- |
| **0–2** | **Offline Daftar & Onboarding (`SCR-00` → `SCR-01`)** | Aktifkan **Mode Pesawat** di HP. Buka MOPO, daftar Akun A (username mis. `richard_1`, kata sandi `>= 6` char), pilih bahasa Indonesia, isi nama & bujet harian `Rp 50.000`, area `UGM / Pogung`. | Aplikasi tidak crash saat buka (`BUG-001` teratasi), daftar sukses 100% offline tanpa loading error, masuk ke `SCR-02` dengan sapaan nama Anda. |
| **2–4** | **Solo Quick Decision `< 60 dtk` & Review TikTok (`SCR-02` → `SCR-03`)** | Pilih kategori `Berkuah`, geser slider bujet `≤ Rp 20.000`, ketuk **"Pilihkan Untukku!"**, lalu buka **Lihat Detail**. Pilih 2 menu di `SCR-03`, cek total otomatis di tombol bawah, lalu matikan Mode Pesawat sesaat & ketuk 1 kartu **Review TikTok**. | 28 warung & 42 foto tampil tajam (0 teks `dummy`), keputusan `< 60 dtk`, auto-total menu akurat, review terbuka di TikTok/browser tanpa crash. |
| **4–6** | **Group Poll *Pass-the-Phone* `< 3 mnt` (`SCR-04` → `SCR-05` → `SCR-06`)** | Aktifkan kembali Mode Pesawat. Masuk tab **Grup**, set 2 atau 4 anggota, pilih 3 kandidat, mulai voting estafet. Buat suara seri (mis. 1–1), lalu klik **"Putar Undian Tie-Breaker"** di `SCR-06`. | Layar privasi "Oper ponsel ke [Nama]" menyembunyikan pilihan sebelumnya, grafik batang akurat, Tie-Breaker menentukan 1 pemenang adil, masuk ke Riwayat. |
| **6–8** | **Pengeluaran Makan `Long` & Persistensi (`SCR-07`)** | Dari `SCR-06` atau FAB **+ Catat Makan**, simpan 2 transaksi (mis. `Rp 15.000` & `Rp 40.000`). Cek perubahan warna progress bar (hijau → merah > 100%), ubah ke Mingguan/Bulanan, edit 1 item, hapus 1 item via dialog konfirmasi, lalu *Force-Stop* & buka ulang MOPO. | Total Rupiah bulat presisi, progress bar adaptif sesuai batas, hapus wajib konfirmasi, seluruh data tetap utuh setelah *Force-Stop*. |
| **8–10** | **Dwibahasa, Tema, Kebiasaan, Logout & Multi-Akun (`SCR-09`)** | Buka tab **Profil**: lihat kartu **Kebiasaan Makan Saya** terisi otomatis, ganti **English** & tema **Gelap**, lalu klik **Keluar Akun (Logout)**. Daftar Akun B baru (`budi_test`), pastikan pengeluaran/favorit/kebiasaan Akun B kosong (0), lalu Logout & Login kembali ke Akun A. *(Opsional sync: jalankan `py server.py` di laptop & `adb reverse tcp:8085 tcp:8085`, set URL `http://127.0.0.1:8085`, lalu klik **Sinkronkan Sekarang** & cek file `04-backend-lokal/data/accounts/<username>.json`.)* | Bahasa ID ↔ EN & tema Terang/Gelap berganti instan, isolasi data Akun A vs Akun B 100% terpisah, dan file JSON backend bebas dari kata sandi/hash/token. |
