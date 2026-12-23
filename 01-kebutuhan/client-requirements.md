# Client Requirements Brief — MOPO

---

## 1. General Project Information
- **Project / App Name:** MOPO
- **Client Name:** Mr. Andik Budi Cahyo
- **Client Organization:** PT. Web-based Development
- **Target User Segments:** University Students, Friend & Committee Groups, and Indecisive Food Lovers (Yogyakarta / DIY area)
- **Client Document Language:** English
- **In-App Interface Language:** Bilingual — English & Bahasa Indonesia (user-selectable in app settings)
- **Requirements Date:** 2026-12-09
- **Prepared By:** Project Manager (Budi Santoso) & Director (Richard) — PT Sentat Sentut

---

## 2. Background & Problems to Solve
Target users face recurring daily challenges when deciding what and where to eat, as well as managing their personal food expenses:

1. **University Students:**
   - Have limited daily pocket money and tight breaks between classes (30–60 minutes).
   - Existing food-delivery apps overwhelm them with hundreds of options without precise budget filtering, while delivery and service fees inflate real dine-in/warung prices.
2. **Friend & Committee Groups:**
   - Spend 15–30 minutes debating in group chats or in person just to agree on one place that fits everyone's food cravings and budget.
3. **Indecisive Food Lovers:**
   - Experience *choice overload* when browsing long lists of saved favorite eateries, leading to delayed meals or repeatedly picking the same place.
4. **Shared Financial Pain Point Across Segments:**
   - Users struggle to choose among too many food variants and cannot track how much money they spend searching for and buying meals that match their cravings.

**Primary Goal of MOPO:** Help users quickly decide where and what to eat based on food category, budget, and proximity—while tracking their personal food spending in a fast, offline-first Android app.

---

## 3. Required Features (MVP Scope — Offline / Local Architecture)

> **Architecture Decision (Approved by Director — Option A):**
> MOPO is built as a **100% local / offline-first Android application** using Kotlin, Jetpack Compose (Material 3), MVVM, and Room Database (minimum **Android 8.0 / API 26**), without external backends, Firebase, paid services, or third-party APIs.

### A. Core Mandatory Features (MVP)

| No | Feature Name | Short Description | Local Data Stored (Room) |
| :--- | :--- | :--- | :--- |
| 1 | **Food Category Filter & Solo Quick Decision (< 60s)** | Main menu provides food category filters (**Soupy / Berkuah**, **Fried / Gorengan**, **Boiled / Rebusan**, **Grilled / Bakaran**), precise budget range filter, and nearest-place sorting (using local coordinates/campus-area matching). Displays curated **dummy food menu cards** and **dummy social media review links** (opening externally via device browser when tapped) to help solo users decide in under 60 seconds. | `restaurants`, `menu_items`, `review_links` (pre-populated local dummy catalog of ~25–50 Yogyakarta spots around campuses & popular DIY areas with real prices without delivery mark-up) |
| 2 | **Local Group Sync / Group Poll (< 3 min — Pass-the-Phone Mode)** | Fast in-person group decision session on a single device (*Pass-the-Phone*): group members take turns entering their preferences/votes (category, budget limit, shortlisted venues) to generate one agreed winning eatery in under 3 minutes without requiring internet or a server. | `group_sessions`, `group_votes` |
| 3 | **Personal Food Expense Tracker (Mandatory)** | Allows users to record the price of food they purchase (either directly after confirming a meal decision or via manual entry) and view spending summaries (daily, weekly, monthly) against their personal food budget to solve personal finance tracking pain points. | `food_expenses` (stored in integer `Long` Rupiah values for precision) |
| 4 | **Local User Profile, Favorites & Decision History** | Local user profile (replaces Firebase Auth under Option A) to persist favorite eateries, past solo/group decisions, and personal settings cleanly on-device. | `user_profile`, `favorites`, `decision_history` |
| 5 | **Bilingual App Settings (English & Bahasa Indonesia)** | Built-in language switch allowing users to toggle the entire app interface between **English** and **Bahasa Indonesia** at any time. | Local preference (DataStore / Room settings) |

### B. Data & Content Note (Per Director's Instruction)
- **Menu Choice Cards & Social Media Review Links:** Initial catalog cards and review links will use **dummy data** (curated Yogyakarta ~25–50 eateries placeholder dataset; specific dummy menu cards and review links will also be provided by the Director).
- **External Review Links Behavior:** Tapping a dummy/real social media review link opens the URL via the device's default browser/app intent. The app itself makes zero API calls and operates fully offline.

---

## 4. Technical Constraints & Scope Boundaries (PT Sentat Sentut Standard)
- **Platform & Minimum OS:** Android **8.0 (API 26)** and above.
- **Tech Stack:** Kotlin, Jetpack Compose (Material 3), Android Studio / Gradle, MVVM architecture, local persistence via **Room Database**.
- **Out of Scope (Explicitly Excluded):**
  - External backend servers or cloud database synchronization.
  - Firebase (Firebase Auth, Firestore, Realtime Database, Analytics, Crashlytics).
  - Real-time multi-device online Live Poll across separate phones (replaced by Local Pass-the-Phone Group Poll under Option A).
  - Paid third-party APIs (e.g., paid Google Maps / Places API) or paid external services.
  - Google Play Store publishing/release configuration.
- **Delivery Format:** Local **debug APK** and source code stored locally and pushed to dedicated project GitHub repository (`https://github.com/TokDETok/MOPO.git`) only after Director's explicit approval.

---

## 5. Acceptance Criteria
MOPO MVP is considered to meet client requirements when:
1. A solo user can filter by food category (*soupy, fried, boiled, grilled*), budget, and nearest Yogyakarta area/distance to choose one eatery with menu cards and review links in **under 60 seconds** offline.
2. A group of users can complete a **Local Group Poll (*Pass-the-Phone*)** session and obtain one agreed winning restaurant in **under 3 minutes** offline.
3. The local catalog provides **25–50 Yogyakarta eateries** (dummy menu cards & dummy review links) displaying real prices with no delivery/service mark-up.
4. Users can log meal purchase amounts, edit/delete expense records, and view accurate personal food spending totals (persisted in Room after app restart).
5. Users can save favorites, view past decision history under their local profile, and switch the UI language seamlessly between **English** and **Bahasa Indonesia**.
6. All core features work on **Android 8.0 (API 26)+** without internet access.

---

## 6. Open Questions / Pending Inputs
- `[ ]` **Dummy Menu Cards & Dummy Review Links from Director:** Please confirm whether Design (Stage 3) and Development (Stage 4) may proceed with structured Yogyakarta placeholder dummy data first and swap/merge the Director's dummy list when delivered, or wait for the Director's dataset before Stage 4.
- `[ ]` **Commercial Terms (for Stage 2 Proposal):** Service fee, payment terms, estimated timeline, and revision limits remain `[AWAITING DIRECTOR DECISION]`.

---

## 7. Requirements Confirmation
- **Status:** `[x] Draft Complete — Ready for Director Review before Stage 2 (Proposal)`
- **Director's Notes (Richard):** `[Pending confirmation to proceed to Stage 2]`
