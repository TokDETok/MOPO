# Project Proposal — MOPO (Android Local Decision & Food Expense App)

---

## 1. Proposal Identity
- **Project Code:** `2026-12-mopo`
- **Proposal Date:** 2026-12-09
- **Prepared By:** PT Sentat Sentut (Director: Richard)
- **Addressed To:** Mr. Andik Budi Cahyo — PT. Web-based Development
- **Client Document Language:** English
- **In-App Interface Language:** Bilingual — English & Bahasa Indonesia

---

## 2. Solution Summary
**MOPO** is an offline-first Android application built to eliminate meal-choice indecisiveness and help users control daily food expenses across Yogyakarta (DIY). Targeting **university students**, **friend & committee groups**, and **indecisive food lovers**, MOPO delivers:
- Fast **Solo Quick Decisions (< 60 seconds)** via food-category filters (*Soupy/Berkuah, Fried/Gorengan, Boiled/Rebusan, Grilled/Bakaran*), precise budget filtering, nearest Yogyakarta area/distance matching, dummy food menu cards, and dummy social media review links.
- Fast **Local Group Decisions (< 3 minutes)** using a single-device *Pass-the-Phone* Group Poll mode without requiring internet or external servers.
- A mandatory **Personal Food Expense Tracker** so users can log meal purchases and monitor daily, weekly, and monthly food spending against their personal budget.
- Persistent **Local User Profile, Favorites, Decision History**, and a built-in **English / Bahasa Indonesia** language switcher—powered entirely by local **Room Database** storage on **Android 8.0 (API 26)+**.

---

## 3. Scope of Work

### A. In Scope
1. **UI/UX Design & Local Data Architecture (Stage 3):**
   - Complete user flows, text wireframes, and Material 3 design guide (using structured Yogyakarta placeholder dummy data during design; final dummy menu cards & review links will be integrated once provided by the Director after research).
   - Room Database schema (`restaurants`, `menu_items`, `review_links`, `group_sessions`, `group_votes`, `food_expenses`, `user_profile`, `favorites`, `decision_history`), DAO contracts, and migration rules.
2. **Android Application Development (Stage 4):**
   - Built with **Kotlin**, **Jetpack Compose (Material 3)**, **MVVM**, and **Room Database**, supporting **Android 8.0 (`minSdk = 26`)** and above.
   - Five mandatory MVP modules:
     1. Food Category Filter (*Soupy, Fried, Boiled, Grilled*), budget filter, nearest-spot matching (25–50 curated Yogyakarta dummy listings at real prices without delivery mark-up), Solo Decision (< 60s), dummy menu cards, and dummy social media review links (opened externally via device browser intent).
     2. Local Group Poll (*Pass-the-Phone* mode, < 3 minutes).
     3. Personal Food Expense Tracker (record meal prices, edit/delete entries, daily/weekly/monthly totals stored in integer `Long` Rupiah).
     4. Local User Profile, Favorites, and Decision History.
     5. In-app Bilingual Switcher (**English** & **Bahasa Indonesia**).
3. **Quality Testing & Local Security Audit (Stages 5 & 6):**
   - Test scenarios, local unit tests, bug reporting, offline security audit (zero secrets, no unnecessary permissions, Room safety).
4. **Debug APK Build & Client Documentation (Stages 7 & 8):**
   - Local **debug APK** build, release checklist, **English** User Guide, Release Notes, and Project Handover document.

### B. Out of Scope
- External backend servers, cloud database sync, or multi-device real-time internet Live Poll.
- Firebase (Auth, Firestore, Realtime DB, Analytics, Crashlytics) or any paid third-party services/APIs (including paid Google Maps/Places API).
- Google Play Store account setup, production release signing, or Play Store publishing.
- Features outside Section 3A (require a separate agreement).

---

## 4. Work Stages Plan
1. **Design (UI/UX & Local Room Data)** — requires Director approval (**Gate 2**) before coding begins.
2. **Application Development** — Kotlin, Jetpack Compose, MVVM, and Room implementation in Android Studio.
3. **Testing & Local Security Check** — QA test scenarios/unit testing and local security verification.
4. **Debug APK Build & Support Documentation** — debug APK verification (**Gate 3**), followed by User Guide, Release Notes, and Handover.

---

## 5. Service Fee & Estimated Timeline
> **Note:** Per PT Sentat Sentut policy, figures below are filled exclusively by the Director (Richard) and are never fabricated.

- **Service Fee:** `[AWAITING DIRECTOR DECISION]`
- **Estimated Timeline:** `[AWAITING DIRECTOR DECISION]`

**Complexity Reference (for Director's estimation):**
- 5 MVP modules (Solo Decision + Yogyakarta Dummy Catalog, Local Pass-the-Phone Group Poll, Personal Food Expense Tracker, Local Profile/Favorites/History, Bilingual ID/EN Switcher).
- Estimated ~7–9 main Jetpack Compose screens and ~6–8 Room tables (pre-populated with 25–50 Yogyakarta dummy listings; menu cards & review links swappable once Director's research dataset arrives).
- 100% offline Android 8.0+ build with local unit tests, security review, debug APK, and English documentation.

---

## 6. Deliverables
- Installable **debug APK** for Android 8.0 (API 26)+ devices.
- Full Android Studio project source code stored locally and pushed to the dedicated project GitHub repository (`https://github.com/TokDETok/MOPO.git`) upon Director approval.
- Client-facing **User Guide**, **Release Notes**, and **Project Handover** document in **English**.

---

## 7. Approval Gate 1 (Proposal)
- **Director Decision (Richard):** `[ ] PENDING` / `[x] APPROVED` / `[ ] REVISION`
- **Service Fee Confirmed by Director:** `[To be filled by Director in personal Word document]`
- **Estimated Timeline Confirmed by Director:** `[To be filled by Director in personal Word document]`
- **Decision Date:** `2026-12-09`
- **Director Notes:** `Approved to proceed to Stage 3 (Design). Service fee and timeline will be updated directly by Director using Word on personal desktop. Yogyakarta placeholder examples are permitted during Design; final dummy menu card & review link dataset will be provided after Director's research.`
