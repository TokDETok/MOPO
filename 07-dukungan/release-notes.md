# MOPO — Release Notes

**Application:** MOPO (Meal Decision & Personal Food Expense Tracker — Yogyakarta / DIY)  
**Version:** `v1.0.0-debug` (`versionName = "1.0.0"`, `versionCode = 1`)  
**Release Date:** `2026-12-23`  
**Package Name:** `com.sentatsentut.mopo`  
**Vendor:** PT Sentat Sentut (Director: Richard)  
**Client:** Mr. Andik Budi Cahyo — PT. Web-based Development  
**Build Type:** Local Debug APK (non-Play Store prototype/evaluation build)

---

## 1. Release Artifact Details

| Property | Value |
| :--- | :--- |
| **APK File Path** | `06-keamanan-rilis/apk/mopo-v1.0.0-debug.apk` |
| **File Size** | `26,878,592` bytes (`25.63 MiB` / `26.88 MB`) |
| **SHA-256 Checksum** | `EC87BE56055FB7F7DBF7929D92FBF291C316E71FEA5834B4C02E213169AFC1EC` |
| **Minimum Android OS** | Android **8.0 Oreo (`minSdk = 26`)** |
| **Build Timestamp** | `2026-12-23 13:14:26` *(synchronized with 100% of `app/src/main/` production code)* |
| **Source Repository** | `https://github.com/TokDETok/MOPO.git` *(project folder `2026-12-mopo/`)* |

---

## 2. What's Included in `v1.0.0-debug`

This initial debug release delivers all **10 Jetpack Compose Material 3 screens (`SCR-00` – `SCR-09`)**, offline-first persistence, per-account isolation, an optional local Python backend, and a clean standalone browser preview:

### Core Features
1. **Account Sign In, Registration & Isolation (`SCR-00` & `SCR-09`):**
   - Local registration, sign-in, and logout with inline bilingual validation.
   - Local password hashing using **`PBKDF2WithHmacSHA256`** (`120,000` iterations, 256-bit key, random 16-byte salt, constant-time comparison).
   - Session bearer token encryption using **Android Keystore (`AES/GCM/NoPadding`, 256-bit key)** with fail-closed handling (never falls back to plaintext).
   - Complete per-account data isolation across expenses, favorites (composite primary key `(account_id, restaurant_id)`), decision history, group poll sessions, budgets, language, theme, and eating habits.
2. **Initial Setup / Onboarding (`SCR-01`):**
   - First-launch language choice, nickname, default DIY area, and daily/monthly budget configuration, plus a **Skip** option for instant entry.
3. **Solo Quick Decision & Curated Yogyakarta Catalog (`SCR-02` & `SCR-03`):**
   - **28 curated Yogyakarta eateries** (7 *Soupy*, 7 *Fried*, 7 *Boiled*, 7 *Grilled* — evenly distributed across 7 DIY areas: *UGM/Pogung, Gejayan, Jakal, Seturan, UMY/Kasihan, Condongcatur, Malioboro/Kota*).
   - **84 menu items** (3 per eatery) with real dine-in/warung prices, **42 bundled offline food photos**, and **37 curated TikTok review links** (strict `https://` validation, opened externally via `Intent.ACTION_VIEW`).
   - Category filters, budget preset chips & slider (`Rp 10,000`–`Rp 40,000`), DIY area selector, local Haversine **Nearest** / **Cheapest** sorting, **Pick For Me!** Quick Pick sheet, and multi-select menu auto-summing on `SCR-03`.
4. **Local Group Poll — Pass-the-Phone (`SCR-04` → `SCR-05` → `SCR-06`):**
   - Single-device offline polling for **2–12 members** with 3–5 eatery candidates, recent/ongoing session management, privacy handoff screens, **Any / Surprise Me** voting, visual vote breakdown bars, and a fair **Tie-Breaker** (random draw or manual host pick).
5. **Personal Food Expense Tracker (`SCR-07`):**
   - **Daily**, **Weekly**, and **Monthly** summaries stored as precise integer `Long` Rupiah values.
   - Adaptive budget progress bar (*Safe `< 75%`*, *Warning `75%–99%`*, *Over Budget `≥ 100%`*), category breakdown, quick-add chips, local eatery autocomplete, date/time pickers, inline edit, and confirmation-guarded delete.
6. **Favorites, Decision History & Eating Habits (`SCR-08` & `SCR-09`):**
   - Favorites management with Snackbar **Undo**, Decision History with mode filtering (**All** / **Solo** / **Group**) and **Logged** badges.
   - Automatic **My Eating Habits** aggregator (*Top Category, Most Frequent Area, Avg Spend / Meal, Peak Meal Time, Go-To Eatery*, and Solo/Group/Expense counts).
7. **Bilingual UI & Theme Support:**
   - Instant runtime switching between **English** and **Bahasa Indonesia** (`MopoStrings` refactored to `interface` + `IndonesianStrings` / `EnglishStrings` objects to prevent JVM constructor parameter limit issues).
   - **Light**, **Dark**, and **System** Material 3 themes.
8. **Optional Local Python Backend (`04-backend-lokal/`):**
   - Built with 100% Python 3 standard library (`http.server`, `sqlite3`, `hashlib`, `hmac`, `secrets`) — zero `pip install`.
   - Loopback-only binding (`127.0.0.1:8085`), SQLite WAL storage (`data/mopo_backend.db`), atomic secret-free JSON mirrors (`data/accounts/<username>.json`), and **9 REST JSON endpoints** (8 integrated by the Android `LocalBackendClient` using `HttpURLConnection` + `org.json`).
   - Explicit sync status reporting (`SYNCED`, `AUTH_REQUIRED`, `OFFLINE`, `FAILED`) and safe offline fallback.
9. **Client Browser Preview & Compose Previews:**
   - Clean offline standalone browser preview at `04-aplikasi/preview-mopo.html` (all 10 screens, embedded offline food photos, zero external CDNs).
   - **10 Jetpack Compose `@Preview` functions** in `MopoScreenPreviews.kt` for quick inspection in Android Studio.

---

## 3. Technical Specifications & Architecture

| Component | Version / Configuration |
| :--- | :--- |
| **Architecture** | MVVM (`Compose UI → ViewModel + StateFlow → Repository → Room v2 / DataStore / HttpURLConnection`) with Manual DI (`MopoAppContainer`) |
| **Gradle Wrapper** | `9.5.0` |
| **Android Gradle Plugin (AGP)** | `9.3.3` |
| **Kotlin / KSP** | Kotlin `2.2.10` (JVM 17 target) / KSP `2.2.10-2.0.2` |
| **SDK Levels** | `minSdk = 26`, `targetSdk = 36`, `compileSdk = 37`, `buildToolsVersion = "36.0.0"` |
| **Jetpack Compose BOM** | `2025.08.01` (Material 3, UI, Material Icons Extended) |
| **Navigation Compose** | `2.9.3` |
| **Room Database** | `2.7.2` — `version = 2`, 12 tables, explicit `MIGRATION_1_2` (no `fallbackToDestructiveMigration()`), exported schemas `1.json` & `2.json` |
| **DataStore Preferences** | `1.1.7` |
| **Lifecycle / Activity / Core KTX** | `2.9.2` / `1.10.1` / `1.16.0` |
| **Coroutines** | `1.10.2` |
| **Cloud / Paid Dependencies** | **Zero** Firebase, zero public cloud backend, zero Retrofit/OkHttp, zero Coil/Glide, zero ad/tracking SDKs, zero paid APIs |
| **Backup & Network Security** | `android:allowBackup="false"`, database/DataStore excluded from backup & transfer, `network_security_config.xml` blocks cleartext globally except `10.0.2.2`, `127.0.0.1`, `localhost` |

---

## 4. Quality & Security Summary

### QA Testing (Round 2 — `2026-12-23`)
Full evidence: `05-pengujian/hasil-tes.md` & `05-pengujian/laporan-bug.md`

- **Bug Resolution:** **13/13 bugs** found in Round 1 resolved (`Selesai`), including 2 Critical (`BUG-001` `MopoStrings` 266-parameter JVM crash, `BUG-002` `UNIQUE username` collision) and 2 High (`BUG-003` legacy `local_default` data claim, `BUG-004` honest `syncNow()` status reporting).
- **Android Build (`assembleDebug`):** **`BUILD SUCCESSFUL`** (4m 13s), **`0` Kotlin compiler warnings** (verified via `:app:compileDebugKotlin --rerun`).
- **Android JVM Unit Tests (`testDebugUnitTest`):** **`41/41` PASSED** across 10 test classes (0 failed, 0 skipped).
- **Local Backend Unit Tests (`test_backend.py`):** **`10/10` PASSED** (90.97s), including `BUG-011` validation edge cases.
- **SQLite Migration (`v1 → v2`):** Verified against real SQLite in Round 1 (26 SQL statements from `MopoMigrations.kt`, 12 tables, matching `2.json`, existing v1 data preserved).
- **Browser Preview (`preview-mopo.html`):** JS syntax verified via `node --check` (exit `0`).
- **Catalog & UI Text Cleanliness:** Clean client-ready catalog and UI labels across Android UI/resources, seed JSON, backend, and `preview-mopo.html`.
- **QA Test Scenarios (38 total):** **`26` PASSED**, **`0` FAILED**, **`12` not yet tested** (runtime UI/device tests).

### Security Audit (`2026-12-23`)
Full evidence: `06-keamanan-rilis/laporan-keamanan.md`

| Severity | Open Count | Notes |
| :--- | :---: | :--- |
| **Critical** | **0** | No leaked secrets/keystores, no SQL injection, no destructive migrations, no prohibited SDKs |
| **High** | **0** | No open cleartext traffic, no plaintext password/token storage, no excessive permissions |
| **Medium** | **0** | All Stage 5 security/validation bugs resolved and re-verified |
| **Low** | **4** | `SEC-001` (offline simulation credential in `preview-mopo.html`, excluded from APK), `SEC-002` (`Origin: null` CORS for local `file://` preview), `SEC-003` (no login rate limiting on loopback-only server), `SEC-004` (no loopback host check before `fetch()` in `preview-mopo.html`) |
| **Info** | **4** | `SEC-005` (outdated KDoc comment in `ExternalLinkHelper.kt`), `SEC-006` (explicit `instanceFollowRedirects = false` & response cap suggestion in `LocalBackendClient.kt`), `SEC-007` (`X-Content-Type-Options: nosniff` header suggestion in `server.py`), `SEC-008` (internal Room schema column retained for `1.json`/`2.json` migration compatibility; never shown in UI) |

All **4 Low** and **4 Info** observations were reviewed and **accepted by Director (Richard)** on `2026-12-23` as non-blocking for prototype presentation.

---

## 5. Known Limitations & Items Not Yet Tested

In the interest of full transparency, the following items have **not yet been tested** in the command-line build environment and should be checked on a real Android device or emulator before wider distribution:

- **Physical Android device / Android 8.0+ (API 26+) Emulator installation & interactive UI testing** (12 QA scenarios remain **not yet tested**).
- **Instrumented Android UI tests (`connectedDebugAndroidTest`).**
- **`MigrationTestHelper` execution on native Android 8.0 SQLite 3.19.**
- **Real-device persistence after *force-stop* / app restart** (Room v2 & DataStore).
- **Real-device Android Keystore encryption/decryption (`SessionTokenCipher`).**
- **Live end-to-end sync between Android Emulator (`http://10.0.2.2:8085`) or physical phone via USB (`adb reverse tcp:8085 tcp:8085` → `http://127.0.0.1:8085`) and `04-backend-lokal/server.py`.**
- **External TikTok review link launching (`Intent.ACTION_VIEW`) on a real device.**
- **Visual rendering check of the 10 Compose `@Preview` screens in Android Studio and interactive browser walkthrough of `preview-mopo.html`.**
- **Runtime verification of `BUG-002`, `BUG-003`, `BUG-004`, `BUG-005`, and `BUG-010`** (verified via static code audit in Round 2; not yet exercised at runtime on Android).
- **Distribution constraint:** This is a **debug APK** (`non-Play Store`, signed with the local debug keystore). Production signing and Google Play Store publishing are not included in this scope.
- **Data loss warning:** Uninstalling MOPO or clearing app storage deletes all local Room data on the device.
