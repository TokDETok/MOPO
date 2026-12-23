# Project Handover — MOPO

---

## 1. Project Information
- **Project / Application Name:** MOPO (Meal Decision & Personal Food Expense Tracker — Yogyakarta / DIY)
- **Project Folder Code:** `2026-12-mopo`
- **Package Name:** `com.sentatsentut.mopo`
- **Client:** Mr. Andik Budi Cahyo — PT. Web-based Development
- **Vendor / Service Provider:** PT Sentat Sentut (Director: Richard)
- **Delivered Version:** `v1.0.0-debug` (`versionName = "1.0.0"`, `versionCode = 1`)
- **Handover Date:** `2026-12-23`
- **Client Document Language:** English
- **In-App Interface Languages:** Bilingual — English & Bahasa Indonesia (user-selectable inside the app)
- **Dedicated Project GitHub Repository:** `https://github.com/TokDETok/MOPO.git` *(scoped exclusively to `2026-12-mopo/`; scheduled for initial commit & push upon completion of Stage 8)*

---

## 2. Deliverables Checklist

| No | Deliverable Item | Location / Format | Status |
| :--- | :--- | :--- | :--- |
| 1 | **Installable Debug APK** (`25.63 MiB`, SHA-256 `EC87BE56055FB7F7DBF7929D92FBF291C316E71FEA5834B4C02E213169AFC1EC`) | `06-keamanan-rilis/apk/mopo-v1.0.0-debug.apk` | `[x] Ready` |
| 2 | **Android Source Code** (Kotlin `2.2.10`, Jetpack Compose M3, MVVM, Room v2, DataStore, 10 `@Preview` screens) | `04-aplikasi/` (`CATATAN-DEV.md` included) | `[x] Ready` |
| 3 | **Optional Local Backend** (Python 3 stdlib, loopback-only SQLite + secret-free JSON mirrors, automated test suite) | `04-backend-lokal/` (`README.md`, `server.py`, `test_backend.py`) | `[x] Ready` |
| 4 | **Standalone Offline Browser Preview** (10 screens, embedded food photos, zero external CDNs) | `04-aplikasi/preview-mopo.html` | `[x] Ready` |
| 5 | **User Guide (English)** | `07-dukungan/user-guide.md` | `[x] Ready` |
| 6 | **Release Notes (English)** | `07-dukungan/release-notes.md` | `[x] Ready` |
| 7 | **Project Handover (English)** | `07-dukungan/project-handover.md` | `[x] Ready` |
| 8 | **QA Test Plan, Execution Report & Bug Tracker** (Round 1 & Round 2) | `05-pengujian/` (`skenario-uji.md`, `hasil-tes.md`, `laporan-bug.md`) | `[x] Ready` |
| 9 | **Security Audit, APK Build Notes & Release Checklist** | `06-keamanan-rilis/` (`laporan-keamanan.md`, `catatan-build-apk.md`, `daftar-periksa-rilis.md`) | `[x] Ready` |
| 10 | **Design Specs & Local Database Schema** | `03-desain/` (`alur-pengguna.md`, wireframes, design guide, Room v1 & v2 schemas) | `[x] Ready` |
| 11 | **Dedicated GitHub Repository Package** | `https://github.com/TokDETok/MOPO.git` | `[ ] Pending push after Stage 8 QC` |

---

## 3. Summary of Completed Features

All MVP modules agreed in `01-kebutuhan/client-requirements.md`, `02-proposal/proposal.md`, and Director's approved Stage 4b enhancements have been implemented across **10 screens (`SCR-00` – `SCR-09`)**:

1. **Local Account Authentication & Isolation (`SCR-00`, `SCR-09`):** Sign In, Register, and Log Out with PBKDF2-HMAC-SHA256 (`120,000` iterations, 16-byte salt), Android Keystore `AES/GCM/NoPadding` session token encryption, and complete per-account isolation in Room v2.
2. **Initial Setup / Onboarding (`SCR-01`):** Quick setup for language, nickname, default DIY area, and daily/monthly meal budgets, with a **Skip** shortcut.
3. **Solo Quick Decision & Curated Yogyakarta Catalog (`SCR-02`, `SCR-03`):**
   - Filters for food category (*Soupy, Fried, Boiled, Grilled*), budget (`Any Budget` / slider), DIY area (7 areas), and sorting (*Nearest* via local Haversine / *Cheapest*).
   - **Pick For Me!** quick recommendation sheet, multi-select menu auto-sum on Eatery Details, **28 curated eateries**, **84 menu items**, **42 bundled offline food photos**, and **37 TikTok review links** (`https://`, opened externally via browser/app).
4. **Local Group Poll — Pass-the-Phone (`SCR-04` – `SCR-06`):** Single-device offline voting for 2–12 members, privacy handoff screens, *Any / Surprise Me* option, vote breakdown bars, and a fair **Tie-Breaker** (random draw or manual host pick).
5. **Personal Food Expense Tracker (`SCR-07`):** Mandatory MVP feature supporting add/edit/delete in integer `Long` Rupiah, **Daily / Weekly / Monthly** summaries, adaptive budget progress bar, category breakdown, and quick-add amounts.
6. **Favorites, Decision History & Eating Habits (`SCR-08`, `SCR-09`):** Favorites with **Undo**, filterable Decision History with **Logged** badges, and automated **My Eating Habits** tracking.
7. **Bilingual Switch, Theme Modes & Optional Local Sync (`SCR-09`):** Instant **English / Bahasa Indonesia** switch, **Light / Dark / System** themes, and optional two-way *Last-Write-Wins* sync with `04-backend-lokal/server.py`.

---

## 4. Technical Information, Testing Status & Important Limitations

- **Device Requirements:** **Android 8.0 (API 26) or newer** (`targetSdk = 36`, `compileSdk = 37`).
- **Offline-First Architecture:** Runs locally on **Room Database v2** (`12` tables, explicit `MIGRATION_1_2`, exported schemas `1.json` & `2.json`) with optional sync to the bundled Python 3 stdlib local backend (`04-backend-lokal/`). **Zero Firebase, zero public cloud servers, zero ad/tracking SDKs, and zero paid third-party APIs.**
- **Catalog Updateability:** The curated Yogyakarta catalog (28 eateries, 84 menu items, 42 offline photos, 37 TikTok review links) is stored cleanly in `assets/seed/mopo_catalog_jogja.json` and can be refreshed by bumping `seedVersion` without losing user accounts, expenses, favorites, group polls, or history.
- **Local Data Warning:** All on-device data is stored locally with `android:allowBackup="false"`. **Uninstalling the application or clearing app storage permanently deletes local Room data** (unless account profile, settings, and eating habits were synced to the local backend).
- **Distribution Format:** Delivered as a **debug APK** for local testing, client evaluation, and prototype presentation. It is **not** signed for or published on the Google Play Store.
- **Actual Testing Status (as of `2026-12-23`):**
  - Android Debug Build (`assembleDebug`): **Passed (`BUILD SUCCESSFUL`, `0` Kotlin warnings)**
  - Android JVM Unit Tests (`testDebugUnitTest`): **Passed (`41/41` tests, 10 classes, 0 failed, 0 skipped)**
  - Local Backend Automated Tests (`test_backend.py`): **Passed (`10/10` tests)**
  - SQLite Migration Verification (`v1 → v2`): **Passed** (verified against real SQLite in Round 1)
  - Browser Preview Syntax (`preview-mopo.html`): **Passed** (`node --check`, exit `0`)
  - Security Audit: **0 Critical / 0 High / 0 Medium**; 4 Low (`SEC-001`–`SEC-004`) and 4 Info (`SEC-005`–`SEC-008`) accepted by Director for prototype presentation.
  - Physical Device / Android 8.0+ Emulator Install & UI Testing: **`not yet tested`** *(12 QA scenarios remain not yet tested)*
  - Instrumented UI Tests (`connectedDebugAndroidTest`) & `MigrationTestHelper` on SQLite 3.19: **`not yet tested`**
  - Real-device *force-stop* persistence, Android Keystore runtime, live Emulator / `adb reverse` sync, external TikTok intent opening, Compose `@Preview` rendering, and interactive `preview-mopo.html` walkthrough: **`not yet tested`**
  - Runtime checks of `BUG-002`, `BUG-003`, `BUG-004`, `BUG-005`, and `BUG-010`: **Statically verified only (`not yet tested` at runtime)**

---

## 5. Commercial Terms (Service Fee & Estimated Timeline)

> **Policy Note:** Per PT Sentat Sentut policy, commercial figures are never fabricated or estimated in generated documentation.

- **Service Fee:** `[To be filled directly by Director (Richard) in his personal Word document]`
- **Estimated Timeline:** `[To be filled directly by Director (Richard) in his personal Word document]`

---

## 6. Handover Sign-Off

By signing below, both parties acknowledge the handover of the MOPO `v1.0.0-debug` prototype package, source code, local backend, and documentation in accordance with the agreed Proposal scope and the transparent testing status listed above.

| PT Sentat Sentut (Vendor) | PT. Web-based Development (Client) |
| :--- | :--- |
| **Name:** Richard (Director) | **Name:** Mr. Andik Budi Cahyo |
| **Status:** `[ ] Approved / Signed` | **Status:** `[ ] Received / Accepted` |
| **Date:** `[YYYY-MM-DD]` | **Date:** `[YYYY-MM-DD]` |
