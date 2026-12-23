# MOPO — User Guide

**Application:** MOPO (Meal Decision & Personal Food Expense Tracker — Yogyakarta / DIY)  
**Version:** `v1.0.0-debug` (`versionCode = 1`)  
**Release Date:** `2026-12-23`  
**Prepared For:** Mr. Andik Budi Cahyo — PT. Web-based Development  
**Prepared By:** PT Sentat Sentut (Support & Documentation)  
**In-App Languages:** English & Bahasa Indonesia (switchable anytime)

---

## 1. Welcome to MOPO

**MOPO** is an offline-first Android app built to help **university students**, **friend & committee groups**, and **indecisive food lovers** in **Yogyakarta (DIY)** decide *what* and *where* to eat quickly—while keeping daily, weekly, and monthly meal expenses under control.

### Key Highlights
- **Solo Quick Decision (< 60 seconds):** Filter by food category (*Soupy, Fried, Boiled, Grilled*), precise budget, and DIY area—or tap **Pick For Me!** for an instant recommendation.
- **Local Group Poll — Pass-the-Phone (< 3 minutes):** Settle group lunch debates for 2–12 people on a single phone with private turn-by-turn voting and a fair **Tie-Breaker**.
- **Personal Food Expense Tracker:** Record every meal in integer Rupiah (`Rp`), track spending against daily/weekly/monthly budgets with an adaptive progress bar, and view category breakdowns.
- **Per-Account Isolation & Eating Habits:** Separate accounts with local PBKDF2 password protection, automatic **My Eating Habits** summaries, favorites, and decision history.
- **Bilingual & Theme-Ready:** Instant switching between **English** and **Bahasa Indonesia**, plus **Light**, **Dark**, and **System** themes.
- **100% Local-First Architecture:** Powered by on-device **Room Database v2** with an **optional** sync to the bundled Python local backend (`04-backend-lokal/`). **Zero Firebase, zero public cloud servers, zero ad/tracking SDKs, and zero paid third-party APIs.**

---

## 2. Device & System Requirements

| Requirement | Details |
| :--- | :--- |
| **Operating System** | **Android 8.0 (API 26) or newer** |
| **Internet Connection** | **Not required** for core features (works fully offline, including Airplane Mode). Internet is only used when you tap a TikTok review link (opens your device's browser/TikTok app) or optionally sync to the local Python backend on your own computer. |
| **Location / GPS (Optional)** | Uses `ACCESS_COARSE_LOCATION` only when you choose **Nearest** sorting and enable local GPS. Coordinates are processed briefly in RAM and are **never stored** on disk. If denied or turned off, MOPO smoothly falls back to DIY campus/area filters. |
| **Storage & Database** | On-device **Room Database v2** (`mopo_local.db`) + Jetpack DataStore Preferences. |
| **Distribution Type** | Local **Debug APK** (not published on Google Play Store). |

> **Important Data Safety Notice:**  
> All app data (accounts, meal expenses, favorites, decision history, group polls, eating habits, and preferences) is stored locally on your device with Android cloud backup disabled (`android:allowBackup="false"`). **Uninstalling MOPO or clearing app storage permanently deletes all local Room data** (unless your account profile, settings, and eating habits have been synced to the optional local backend).

---

## 3. Installing the Debug APK

1. Locate the release debug APK file:
   - Path: `06-keamanan-rilis/apk/mopo-v1.0.0-debug.apk`
   - Package ID: `com.sentatsentut.mopo`
   - Size: `26,878,592` bytes (`25.63 MiB`)
   - SHA-256 Checksum: `EC87BE56055FB7F7DBF7929D92FBF291C316E71FEA5834B4C02E213169AFC1EC`
2. *(Optional)* Verify the file checksum on Windows PowerShell before copying it to your phone:
   ```powershell
   Get-FileHash '06-keamanan-rilis\apk\mopo-v1.0.0-debug.apk' -Algorithm SHA256
   ```
3. Transfer `mopo-v1.0.0-debug.apk` to your Android phone (via USB cable or local transfer).
4. On your Android device, open your **Files** / file manager app and tap `mopo-v1.0.0-debug.apk`.
5. If prompted with *"For your security, your phone is not allowed to install unknown apps from this source"*:
   - Tap **Settings** → toggle on **Allow from this source** (*Install unknown apps*).
   - Press **Back** and tap **Install**.
6. Wait for installation to finish, then tap **Open** to launch **MOPO**.

*(If you are testing on an Android Emulator / AVD, you can drag and drop the APK directly onto the emulator window or run `adb install 06-keamanan-rilis/apk/mopo-v1.0.0-debug.apk`.)*

---

## 4. Optional Setup: Local Backend Sync & Browser Preview

MOPO works **100% offline** out of the box. You only need to start the local backend if you want to test account, settings, and eating-habits synchronization on your own computer.

- **Technology:** Python 3 standard library only (no `pip install`, no external cloud).
- **Local Storage:** SQLite database at `04-backend-lokal/data/mopo_backend.db` and readable, secret-free JSON mirrors at `04-backend-lokal/data/accounts/<username>.json` (never containing passwords, hashes, salts, or tokens).
- **Loopback-Only Security:** For safety, Android's `network_security_config.xml` and URL validation block HTTP traffic to public domains and Wi-Fi/LAN IPs—only `10.0.2.2`, `127.0.0.1`, and `localhost` are allowed.

### 4.1 Start the Local Backend Server
Open **PowerShell** and run:
```powershell
cd D:\Kantor_Mobile\proyek\2026-12-mopo\04-backend-lokal
py server.py
```
The server listens on **`http://127.0.0.1:8085`** by default. Keep the terminal window open while syncing.

### 4.2 Connection Guide by Environment

| Environment | Preparation | URL to Enter in MOPO |
| :--- | :--- | :--- |
| **Android Emulator (AVD)** | Run `py server.py` | `http://10.0.2.2:8085` *(default in app)* |
| **Physical Android Phone (USB)** | Enable **USB Debugging**, connect via USB, run `py server.py`, then run:<br>`adb reverse tcp:8085 tcp:8085` | `http://127.0.0.1:8085` *(set in `SCR-09` → **Local Server URL** → **Save URL**)* |
| **Browser Preview** (`04-aplikasi/preview-mopo.html`) | Run `py server.py` and open `preview-mopo.html` in a desktop browser | `http://127.0.0.1:8085` |

When finished testing on a physical phone via USB, you can remove the port forward with:
```powershell
adb reverse --remove tcp:8085
```

---

## 5. Step-by-Step App Guide (`SCR-00` – `SCR-09`)

MOPO features **10 screens (`SCR-00` through `SCR-09`)** organized around a **4-tab Bottom Navigation Bar**: **Solo**, **Group**, **Expenses**, and **Profile**.

### 5.1 Sign In / Register (`SCR-00`)
When opening MOPO without an active session, you arrive at the authentication screen.
- Switch between the **Sign In** and **Register** tabs.
- Status badge at the top shows either **Local Backend Connected** or **Local Offline Mode • 100% Active**.
- **Register a new account:**
  1. Enter **Username** (3–30 characters: lowercase letters, numbers, dots, or underscores).
  2. Enter **Password** (6–72 characters; tap the eye icon to **Show password** / **Hide password**).
  3. *(Optional)* Enter **Email (Optional)**.
  4. Tap **Create Account**.
- **Sign In** to an existing account using your **Username** and **Password**, then tap **Sign In**.
- Your password is hashed locally using **PBKDF2-SHA256** (120,000 iterations, random 16-byte salt). No Firebase or public cloud server is used.

> **Tip:** To enable local backend sync for an account created while offline, log out and sign in again while `py server.py` is running and connected.

---

### 5.2 Initial Setup / Onboarding (`SCR-01`)
New accounts see the quick setup screen (*"Not Sure What to Eat in Jogja?"*):
1. Under **Choose Language / Pilih Bahasa**, select **English** or **Bahasa Indonesia** (labels update immediately).
2. Fill in your **Nickname**, **Default Campus / Jogja Area**, **Daily Food Budget Limit (Rp)** (minimum `Rp 5,000`), and **Monthly Food Budget Limit (Rp)** (must be greater than or equal to your daily limit).
3. Tap **Start Using MOPO** to save and continue to the home screen—or tap **Skip** to start immediately with default settings (editable anytime in **Profile**).

---

### 5.3 Solo Quick Decision (`SCR-02` — Tab: *Solo*)
Designed to help you decide where to eat in **under 60 seconds**.
- At the top, view your greeting and **Today's remaining budget** (or **Today's budget exceeded by** if you crossed your daily limit).
- **Filter your options:**
  - **Food Category:** **All**, **Soupy**, **Fried**, **Boiled**, or **Grilled**.
  - **Max Budget / Meal:** Choose **Any Budget**, a preset chip, or slide precisely from `Rp 10,000` to `Rp 40,000`.
  - **DIY Area & Sort:** Select **All DIY** or one of the 7 Yogyakarta areas (*UGM / Pogung, Gejayan, Jakal, Seturan, UMY / Kasihan, Condongcatur, Malioboro / Kota*). Sort by **Nearest** (local Haversine distance) or **Cheapest**.
- **Use Quick Pick:**
  1. Tap the hero button **Pick For Me!**.
  2. In the **Quick Recommendation for You!** bottom sheet, choose:
     - **Pick Again** to roll another matching spot.
     - **View Details** to inspect the menu and TikTok reviews (`SCR-03`).
     - **Pick This Place** to save the choice to your Decision History.
     - **Pick This & Log Expense** to save the decision and open the expense form pre-filled with the eatery and estimated price.
- **No matches?** Tap **Budget +Rp 10k** or **Reset Filters** on the empty state screen.
- You can also tap any eatery card directly to open its details, or tap the **TikTok Review** chip for quick review access.

---

### 5.4 Eatery Details, Menu & TikTok Reviews (`SCR-03`)
- View the eatery's photo, operating hours (**Open**), and **Real price range** (dine-in/warung prices without delivery mark-ups).
- Tap the **heart icon** to save or remove the eatery from your **Favorites**.
- **Food Menu Choice Cards:** Tap one or more menu cards (signature dishes are marked **Signature**). Selected items are highlighted (**Selected**) and **auto-summed** so your meal amount is automatically filled when you tap **Pick This & Log Expense**.
- **Jogja Food TikTok Reviews:** Tap any review card or **Open on TikTok** to open the curated `https://` link in the TikTok app or your device's default browser. *(MOPO makes zero background API calls; if no browser/TikTok app is installed, a safe message is shown without crashing.)*
- Tap **Pick This Place** to record the choice to your Decision History without logging an expense yet.

---

### 5.5 Local Group Poll — Pass-the-Phone (`SCR-04` → `SCR-05` → `SCR-06` — Tab: *Group*)
Reach group consensus for **2–12 people** in **under 3 minutes**, completely offline on a single device.

#### Step A: Group Poll Setup (`SCR-04`)
1. *(Optional)* Enter a **Session / Event Name** (e.g., *"Committee Lunch"*).
2. Under **Group Members (2–12 people)**, type each friend's name and tap **+ Add**, or use the quick-set buttons (**Or quick-set:**).
3. Set **Group Max Budget / Person**, **Agreed Yogyakarta Area**, and **Categories Included in Poll**.
4. Under **Select 3–5 Candidate Eateries**, pick 2 to 5 spots (3–5 recommended for the best poll experience).
5. Tap **Start Pass-the-Phone Poll**.
6. You can also view **Recent Group Poll Sessions** or tap **Resume Active Poll Session** if a poll is still in progress.

#### Step B: Turn-by-Turn Private Voting (`SCR-05`)
1. The privacy handoff screen displays **"Pass the phone now to: [Member Name]"**, keeping previous voters' selections hidden.
2. When that person holds the phone, they tap **I'm ready to vote — [Name]**.
3. Pick **1 to 2 spots** they agree to eat at—or tap **Any / Surprise Me**.
4. Tap **Submit & Pass to [Next Member]**, or **Submit & See Winner** for the final voter.
5. Need to stop early? Tap the close button and confirm **Yes, Cancel** in the **Cancel Group Poll Session?** dialog (or **Keep Voting** to continue).

#### Step C: Poll Winner & Tie-Breaker (`SCR-06`)
- Displays **GROUP POLL WINNER!**, agreement count, and the **Vote Breakdown** bar chart. The result is automatically saved to Decision History.
- **If votes tie:** The screen announces **IT'S A TIE! (Top Votes Tied)**. Either:
  - Tap **Spin Fair Tie-Breaker (Random)** to let MOPO draw one fair winner, **or**
  - Tap one of the tied eateries directly to select it manually (*Manually Selected by Host*).
- From the winner card, tap **Log My Expense Here** to pre-fill the expense form with the winning eatery, or tap **New Poll** to start another round.

---

### 5.6 Food Expense Tracker (`SCR-07` — Tab: *Expenses*)
Track every Rupiah you spend on food across **Daily**, **Weekly**, and **Monthly** views.
- **Adaptive Budget Progress Bar:**
  - **Green (< 75%):** *Your food budget is on track*
  - **Amber / Yellow (75%–99%):** *Approaching your budget limit!*
  - **Red (≥ 100%):** *Over budget by Rp ...*
- Tap **Edit Budget** to update your daily or monthly spending limit anytime.
- Review **Spending by Category** and your chronological **Expense History** (labeled **Solo**, **Group**, or **Manual**).
- **Add an Expense:** Tap the **+ Log Meal** floating button (or **+ Log Your First Meal** when empty) to open **Log Food Expense**:
  - **Amount Paid (Rp • Required)** — use the **Quick add:** chips for faster entry (stored as precise integer `Long` Rupiah; must be > `Rp 0`).
  - **Meal / Food Name (Required)**
  - **Eatery / Place Name (Optional)** — suggests matching local catalog spots as you type.
  - **Food Category**, **Meal Date & Time**, and **Additional Notes (Optional)**.
  - Tap **Save Expense**.
- **Edit or Delete an Expense:** Tap any item in **Expense History** to open **Edit Food Expense**. Update fields and tap **Save Changes**, or tap **Delete** and confirm inside **Delete Expense Entry?**.

---

### 5.7 Favorites & Decision History (`SCR-08`)
Open this screen from **Profile (`SCR-09`)** → **Favorites & Decision History**.
- **Favorites tab:** Lists every eatery you hearted. Tap a card to view details (`SCR-03`), or tap the heart icon to remove it—a snackbar with **Undo** lets you restore it immediately.
- **Decision History tab:** Filter by **All**, **Solo**, or **Group** decisions.
  - Tap **+ Log Expense** to turn any past decision into an expense record.
  - Decisions already linked to an expense display a **Logged** badge.
  - Delete individual entries (via **Delete Decision History?**) or tap **Clear All** (via **Clear All Decision History?**)—clearing decision history keeps your food expense records completely safe.

---

### 5.8 Profile, Eating Habits, Language, Theme & Local Sync (`SCR-09` — Tab: *Profile*)
- **Active Account & Log Out:** Shows your active account and nickname. Tap **Log Out** (confirm **Yes, Log Out**) to close your session safely; all saved expenses, favorites, habits, and settings stay isolated under your account so another person can sign in cleanly on the same phone.
- **My Eating Habits:** Automatically aggregates your **Top Category**, **Most Frequent Area**, **Avg Spend / Meal**, **Peak Meal Time**, **Go-To Eatery**, and counts for **Solo**, **Group**, and **Expenses**.
- **Favorites & Decision History:** Shortcut to `SCR-08`.
- **App Language / Bahasa Aplikasi:** Switch instantaneously between **English** and **Bahasa Indonesia** (saved per account).
- **Theme Appearance:** Choose **Light**, **Dark**, or **System** theme (saved per account).
- **Edit Account Profile & Budget Limits:** Update your nickname, default DIY area, daily/monthly budgets, and toggle **Use Local GPS when available**. Tap **Save Profile**.
- **Local Backend Sync:**
  - Shows status (**Connected**, **Local Offline Mode**, or **Syncing...**) and **Last synced** timestamp.
  - Enter your loopback address under **Local Server URL** (`http://10.0.2.2:8085` for Emulator, or `http://127.0.0.1:8085` for physical phone with `adb reverse`) and tap **Save URL**.
  - Tap **Sync Now** to perform two-way *Last-Write-Wins* sync of your profile, settings, and eating habits with the Python local backend.
- Tap **Re-open Initial Setup Screen** anytime if you want to walk through `SCR-01` again.

---

## 6. About the Curated Yogyakarta Catalog

MOPO comes pre-loaded with a **curated Yogyakarta (DIY) culinary catalog** ready for immediate offline use:
- **28 local eateries** evenly balanced across 4 food categories (**7 Soupy, 7 Fried, 7 Boiled, 7 Grilled**) and 7 DIY areas (**4 eateries each** in *UGM/Pogung, Gejayan, Jakal, Seturan, UMY/Kasihan, Condongcatur, Malioboro/Kota*).
- **84 menu items** (3 menu items per eatery) displaying real warung/dine-in prices without delivery mark-ups.
- **42 bundled offline food photos** packaged directly inside the APK.
- **37 curated TikTok review links** (all `https://`, opened externally via your device browser or TikTok app).

**Updating the Catalog Safely:**  
All catalog entries live separately from user records in `04-aplikasi/app/src/main/assets/seed/mopo_catalog_jogja.json` (with images in `assets/images/` and `res/drawable-nodpi/`). When an updated dataset is prepared, bumping `seedVersion` updates the catalog in a single Room transaction (`@Upsert` + soft-archiving removed spots that are still referenced) **without deleting any user accounts, expenses, favorites, group polls, or decision history**.

---

## 7. FAQ & Troubleshooting

| Question / Issue | Solution |
| :--- | :--- |
| **Can I use MOPO completely without internet?** | Yes. Solo Quick Decision, Group Poll, Food Expenses, Favorites, Decision History, Eating Habits, Bilingual Switch, Theme Switch, and offline login/registration all run locally on Room Database v2. |
| **Will uninstalling MOPO erase my data?** | **Yes.** Uninstalling the app or clearing app storage permanently deletes the local Room database on your phone. Syncing to the optional Python local backend only backs up account profiles, settings, and eating-habit summaries—meal expense rows remain stored locally on the device. |
| **Why does the app say "This account is not linked to the local server yet" when I tap Sync Now?** | That account was registered while the local backend was offline. Start `py server.py`, ensure the right **Local Server URL** is saved in `SCR-09`, then **Log Out** and **Sign In** again while the server is running to obtain a local session token. |
| **Sync Now says "Local server offline — all data remains safe on device."** | Check that `py server.py` is still running on your PC. On an **Android Emulator**, use `http://10.0.2.2:8085`. On a **physical phone via USB**, confirm `adb reverse tcp:8085 tcp:8085` is active and use `http://127.0.0.1:8085`. Wi-Fi/LAN IP addresses are intentionally rejected for security. |
| **Tapping a TikTok review shows "No browser or TikTok app found on this device."** | Install a web browser (such as Chrome) or the TikTok app on the device. MOPO handles missing external apps safely without crashing. |
| **Why does "Nearest" show area filters instead of GPS distance?** | Either location permission was denied, GPS is turned off, or **Use Local GPS when available** is disabled in `SCR-09`. Enable GPS if you want Haversine distance sorting, or continue using the 7 DIY area filters. |
| **Can two people share one phone with separate budgets and expenses?** | Yes! Tap **Log Out** in **Profile (`SCR-09`)** and register or sign in with a separate username. Each account has isolated expenses, favorites, decision history, group sessions, habits, language, and theme. |
| **Why is this APK not on the Google Play Store?** | `mopo-v1.0.0-debug.apk` is a **debug build** produced for local testing, client evaluation, and prototype presentation. Play Store signing and publishing are outside the scope of this release. |
