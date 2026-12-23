# Skema Room v2 (Akun, Pengaturan, Kebiasaan) & Kontrak Backend Lokal — MOPO

> **Catatan Dokumen Internal:** Dokumen ini disusun oleh **Raka Pratama (Spesialis Data Lokal)** dalam **Bahasa Indonesia** sebagai revisi resmi skema penyimpanan MOPO berdasarkan **Keputusan Direktur tanggal `2026-12-16` (Pengecualian Khusus MOPO)**: penambahan fitur **Login, Daftar & Logout per akun**, pencatatan **pengaturan & kebiasaan pengguna per akun**, serta **Backend Lokal** di dalam hierarki proyek (`D:\Kantor_Mobile\proyek\2026-12-mopo\04-backend-lokal\data\`).
>
> **Batas Arsitektur Tetap Patuh:** **0 Firebase, 0 cloud/server publik, 0 layanan berbayar, 0 dependensi Python pihak ketiga**, serta **fallback 100% offline** di Android (`minSdk = 26`, Room `version = 2`, `exportSchema = true`, **TANPA `fallbackToDestructiveMigration()`**).

---

## Ringkasan Perubahan Arsitektur Data (v1 → v2)

| Aspek | Versi 1 (`1.json`) | Versi 2 (`2.json`) |
| :--- | :--- | :--- |
| **Jumlah Entitas Room** | 9 Entitas | **12 Entitas** (+`user_accounts`, +`account_settings`, +`user_habits`) |
| **Versi Room & Schema** | `version = 1`, `exportSchema = true` | `version = 2`, `exportSchema = true` (wajib menghasilkan `2.json`) |
| **Migrasi Wajib** | `ALL_MIGRATIONS = emptyArray()` | `MopoMigrations.MIGRATION_1_2` eksplisit (100% kompatibel SQLite 3.19 / API 26, nol data v1 hilang) |
| **Isolasi Data Per Akun** | Tunggal (1 pengguna perangkat) | Kolom `account_id` (`DEFAULT 'local_default'`) + indeks pada `food_expenses`, `decision_history`, `group_sessions`, dan PK komposit `(account_id, restaurant_id)` pada `favorites` |
| **Penyimpanan Pengaturan & Kebiasaan** | DataStore global + `user_profile` singleton | `account_settings` & `user_habits` per `account_id` di Room v2 + sinkronisasi opsional ke Backend Lokal (`04-backend-lokal/data/`) |
| **Autentikasi & Kredensial** | Tanpa login | Login / Daftar / Logout lokal + Backend Lokal memakai **PBKDF2-HMAC-SHA256 + salt acak 16-byte** & **SHA-256 session token hash** (**nol password plaintext**) |
| **Nominal Uang & Tanggal** | `Long` Rupiah bulat & `Long` epoch millis | Tetap wajib **`Long` Rupiah bulat** (termasuk `avg_meal_spend_idr`, `daily_budget_idr`, `monthly_budget_idr`) & **`Long` epoch millis** |

---

## BAGIAN A — Skema Room `MopoDatabase` v2 & `Migration(1, 2)`

### A.1. Diagram Relasi Entitas Tambahan & Isolasi Akun (ERD — Mermaid)

```mermaid
erDiagram
    user_accounts {
        TEXT account_id PK
        TEXT username UK
        TEXT email
        TEXT display_name
        TEXT password_hash
        TEXT password_salt
        INTEGER created_at
        INTEGER last_login_at
    }

    account_settings {
        TEXT account_id PK, FK
        TEXT language_code
        TEXT theme_mode
        TEXT default_area
        INTEGER daily_budget_idr
        INTEGER monthly_budget_idr
        INTEGER use_gps
        INTEGER onboarding_completed
        INTEGER updated_at
    }

    user_habits {
        TEXT account_id PK, FK
        TEXT top_category
        TEXT favorite_area
        INTEGER avg_meal_spend_idr
        INTEGER total_solo_decisions
        INTEGER total_group_decisions
        INTEGER total_expenses_count
        TEXT peak_meal_slot
        TEXT category_counts_json
        TEXT top_restaurant_id
        TEXT top_restaurant_name
        INTEGER updated_at
    }

    food_expenses {
        INTEGER id PK
        TEXT account_id
        INTEGER amount_idr
        TEXT food_name
        TEXT restaurant_id FK
        TEXT category
        INTEGER eaten_at
    }

    favorites {
        TEXT account_id PK
        TEXT restaurant_id PK, FK
        INTEGER created_at
    }

    decision_history {
        INTEGER id PK
        TEXT account_id
        TEXT mode
        TEXT restaurant_id FK
        INTEGER decided_at
    }

    group_sessions {
        INTEGER id PK
        TEXT account_id
        TEXT session_name
        TEXT status
        INTEGER created_at
    }

    user_accounts ||--|| account_settings : "1-to-1 (CASCADE)"
    user_accounts ||--|| user_habits : "1-to-1 (CASCADE)"
    user_accounts ||--o{ food_expenses : "logical account_id"
    user_accounts ||--o{ favorites : "logical account_id"
    user_accounts ||--o{ decision_history : "logical account_id"
    user_accounts ||--o{ group_sessions : "logical account_id"
```

> **Catatan Relasi `account_id` pada 4 Tabel Eksisting v1:**
> `food_expenses`, `decision_history`, `group_sessions`, dan `favorites` menggunakan kepemilikan logis `account_id` terindeks (tanpa hard FK ke `user_accounts`) agar:
> 1. Migrasi `ALTER TABLE ADD COLUMN` berjalan 100% aman di **SQLite 3.19 (`minSdk = 26`)** tanpa risiko gagal constraint.
> 2. Catatan pengeluaran (`food_expenses`) dan riwayat keputusan pengguna tidak pernah terhapus tak sengaja oleh `CASCADE` saat berpindah akun atau pemulihan sesi.

---

### A.2. Definisi 3 Entitas Room Baru

#### 1. Entity `user_accounts` (`UserAccountEntity`)
Menyimpan identitas akun lokal untuk fitur **Daftar, Login, dan Logout** (dapat berjalan 100% offline maupun tersinkronisasi dengan Backend Lokal).

| Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / `@ColumnInfo(defaultValue)` | Constraint | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `account_id` | `accountId` | `String` | `TEXT` | `NOT NULL` | **PK** | UUID v4 / ID akun stabil (mis. `"acc_..."`; `"local_default"` khusus migrasi warisan v1). |
| `username` | `username` | `String` | `TEXT` | `NOT NULL` | **UNIQUE Index** | Lowercase trimmed (`3..30` karakter `[a-z0-9_.]`). |
| `email` | `email` | `String?` | `TEXT` | `NULL` | Index biasa | Email opsional (lowercase; string kosong disimpan `null`). |
| `display_name` | `displayName` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'Pengguna MOPO'` | — | Nama panggilan tampil (`1..30` karakter). |
| `password_hash` | `passwordHash` | `String` | `TEXT` | `NOT NULL` | — | **PBKDF2-HMAC-SHA256** (`120.000` iterasi, 32-byte key, Hex lowercase 64 char). **Dilarang plaintext.** *(String kosong `""` khusus akun tamu warisan `local_default` agar tidak bisa login dengan password kosong.)* |
| `password_salt` | `passwordSalt` | `String` | `TEXT` | `NOT NULL` | — | **Salt acak 16-byte** (Hex lowercase 32 char) yang unik per akun. |
| `created_at` | `createdAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis UTC saat akun didaftarkan. |
| `last_login_at` | `lastLoginAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis UTC login terakhir. |

**Indeks:**
- `idx_user_accounts_username` (**UNIQUE**) pada `(username)`
- `idx_user_accounts_email` pada `(email)`

---

#### 2. Entity `account_settings` (`AccountSettingsEntity`)
Menyimpan seluruh pengaturan & target bujet makan secara terpisah **per akun** (menggantikan peran pengaturan global DataStore saat akun aktif).

| Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / `@ColumnInfo(defaultValue)` | Constraint | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `account_id` | `accountId` | `String` | `TEXT` | `NOT NULL` | **PK**, **FK** → `user_accounts(account_id)` `ON DELETE CASCADE` | 1 baris pengaturan per akun. |
| `language_code` | `languageCode` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'id'` | — | `"id"` atau `"en"` (selaras `AppLanguage.code`). |
| `theme_mode` | `themeMode` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'light'` | — | `"light"`, `"dark"`, atau `"system"` (selaras `ThemeMode.code`). |
| `default_area` | `defaultArea` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'ALL_DIY'` | — | `"ALL_DIY"` atau salah satu 7 kode `JogjaArea.name`. |
| `daily_budget_idr` | `dailyBudgetIdr` | `Long` | `INTEGER` | `NOT NULL`, `DEFAULT 50000` | — | Batas bujet makan harian dalam **Rupiah bulat `Long`** (`>= 5_000L`). |
| `monthly_budget_idr` | `monthlyBudgetIdr` | `Long` | `INTEGER` | `NOT NULL`, `DEFAULT 1500000` | — | Batas bujet makan bulanan dalam **Rupiah bulat `Long`** (`>= daily_budget_idr`). |
| `use_gps` | `useGps` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | — | Preferensi GPS lokal (`1 = true`, `0 = false`). |
| `onboarding_completed` | `onboardingCompleted` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Status selesainya setup awal untuk akun ini. |
| `updated_at` | `updatedAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis UTC perubahan terakhir (dipakai resolusi *last-write-wins* saat sync). |

---

#### 3. Entity `user_habits` (`UserHabitsEntity`)
Menyimpan ringkasan **kebiasaan makan & keputusan per akun** (diperbarui otomatis setiap kali akun memutuskan tempat makan Solo/Grup atau mencatat pengeluaran, serta disinkronkan ke `04-backend-lokal/data/`).

| Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / `@ColumnInfo(defaultValue)` | Constraint | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `account_id` | `accountId` | `String` | `TEXT` | `NOT NULL` | **PK**, **FK** → `user_accounts(account_id)` `ON DELETE CASCADE` | 1 baris ringkasan kebiasaan per akun. |
| `top_category` | `topCategory` | `String?` | `TEXT` | `NULL` | — | Kode `FoodCategory.name` paling sering dipilih/dibeli (`SOUPY`/`FRIED`/`BOILED`/`GRILLED`/`OTHER`), `NULL` jika belum ada aktivitas. |
| `favorite_area` | `favoriteArea` | `String?` | `TEXT` | `NULL` | — | Kode `JogjaArea.name` paling sering dikunjungi/dipilih, `NULL` jika belum ada aktivitas. |
| `avg_meal_spend_idr` | `avgMealSpendIdr` | `Long` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Rata-rata pengeluaran per makan dalam **Rupiah bulat `Long`** (`SUM(amount_idr) / COUNT(*)`, bukan `Float`/`Double`). |
| `total_solo_decisions` | `totalSoloDecisions` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Total keputusan mode Solo yang tercatat. |
| `total_group_decisions` | `totalGroupDecisions` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Total keputusan Group Poll selesai. |
| `total_expenses_count` | `totalExpensesCount` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Total transaksi `food_expenses` akun ini. |
| `peak_meal_slot` | `peakMealSlot` | `String?` | `TEXT` | `NULL` | — | Slot jam makan paling aktif: `BREAKFAST` (`05:00–10:59`), `LUNCH` (`11:00–14:59`), `SNACK` (`15:00–17:59`), `DINNER` (`18:00–21:59`), `LATE_NIGHT` (`22:00–04:59`). |
| `category_counts_json` | `categoryCountsJson` | `String` | `TEXT` | `NOT NULL`, `DEFAULT '{}'` | — | JSON object frekuensi per kategori (mis. `{"SOUPY":6,"FRIED":3}`), memakai `org.json.JSONObject`. |
| `top_restaurant_id` | `topRestaurantId` | `String?` | `TEXT` | `NULL` | — | ID restoran tersering dipilih/dicatat *(tanpa FK keras agar tahan sync lintas versi katalog)*. |
| `top_restaurant_name` | `topRestaurantName` | `String?` | `TEXT` | `NULL` | — | Snapshot nama tempat makan tersering. |
| `updated_at` | `updatedAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis UTC pembaruan terakhir ringkasan kebiasaan. |

---

### A.3. Perubahan pada 4 Tabel Eksisting v1 (Pemisahan Data Per Akun)

| Tabel Eksisting | Perubahan Kolom & PK di v2 | Indeks Baru di v2 | Catatan Kompatibilitas v1 → v2 |
| :--- | :--- | :--- | :--- |
| `food_expenses` | Tambah `@ColumnInfo(name = "account_id", defaultValue = "'local_default'") val accountId: String = "local_default"` | `idx_food_expenses_account` (`account_id`), `idx_food_expenses_account_eaten` (`account_id`, `eaten_at`) | Memakai `ALTER TABLE ADD COLUMN` murni; 100% catatan pengeluaran v1 utuh di bawah `'local_default'`. |
| `decision_history` | Tambah `@ColumnInfo(name = "account_id", defaultValue = "'local_default'") val accountId: String = "local_default"` | `idx_decision_history_account` (`account_id`), `idx_decision_history_account_decided` (`account_id`, `decided_at`) | Memakai `ALTER TABLE ADD COLUMN` murni; 100% riwayat keputusan v1 utuh. |
| `group_sessions` | Tambah `@ColumnInfo(name = "account_id", defaultValue = "'local_default'") val accountId: String = "local_default"` | `idx_group_sessions_account` (`account_id`), `idx_group_sessions_account_status_created` (`account_id`, `status`, `created_at`) | Memakai `ALTER TABLE ADD COLUMN` murni; `group_votes` otomatis terisolasi melalui FK `session_id -> group_sessions.id`. |
| `favorites` | **Upgrade PK ke komposit `primaryKeys = ["account_id", "restaurant_id"]`** + `@ColumnInfo(name = "account_id", defaultValue = "'local_default'")` | `idx_favorites_account` (`account_id`), `idx_favorites_restaurant` (`restaurant_id`) *(pertahankan `idx_favorites_created_at`)* | **Penting:** Pada v1, `favorites` ber-PK tunggal `restaurant_id`. Jika tidak diubah ke PK komposit `(account_id, restaurant_id)`, dua akun di perangkat yang sama tidak dapat memfavoritkan tempat yang sama! Direkonstruksi aman dengan **pola 4 langkah SQLite API 26** (tidak ada tabel lain yang merujuk FK ke `favorites`), 100% favorit v1 disalin ke `'local_default'`. |

> **Catatan `user_profile` (v1):** Tabel `user_profile` **TIDAK dihapus** pada v2 demi keamanan kompatibilitas mundur. Saat `Migration(1, 2)` berjalan, isi `user_profile` (`id = 1`) disalin otomatis ke `user_accounts` (`'local_default'`) dan `account_settings` (`'local_default'`). Untuk operasi v2, `account_settings` + `user_accounts` menjadi *Single Source of Truth* (SSOT) per akun, sementara `user_profile` boleh tetap disinkronkan sebagai cache profil aktif jika diperlukan oleh komponen lama.

---

### A.4. DDL SQL Persis untuk `MopoMigrations.MIGRATION_1_2` (SQLite 3.19 / `minSdk = 26`)

> **Penting untuk `android-developer` (Dimas Wijaya):**
> - Jalankan **persis** seluruh statement SQL di bawah ini secara berurutan di dalam `val MIGRATION_1_2 = object : Migration(1, 2)` pada `MopoMigrations.kt`, lalu daftarkan pada `ALL_MIGRATIONS = arrayOf(MIGRATION_1_2)`.
> - Ubah `@Database(..., version = 2, exportSchema = true)` pada `MopoDatabase.kt` sehingga KSP mengekspor `app/schemas/com.sentatsentut.mopo.data.local.MopoDatabase/2.json`.
> - **DILARANG** memakai `fallbackToDestructiveMigration()`.

```sql
-- ============================================================================
-- MOPO Room Database MIGRATION_1_2 (SQLite 3.19 / minSdk 26 Compatible)
-- ============================================================================

-- 1. Buat tabel baru: user_accounts + indeks
CREATE TABLE IF NOT EXISTS `user_accounts` (
    `account_id` TEXT NOT NULL,
    `username` TEXT NOT NULL,
    `email` TEXT,
    `display_name` TEXT NOT NULL DEFAULT 'Pengguna MOPO',
    `password_hash` TEXT NOT NULL,
    `password_salt` TEXT NOT NULL,
    `created_at` INTEGER NOT NULL,
    `last_login_at` INTEGER NOT NULL,
    PRIMARY KEY(`account_id`)
);
CREATE UNIQUE INDEX IF NOT EXISTS `idx_user_accounts_username`
    ON `user_accounts` (`username`);
CREATE INDEX IF NOT EXISTS `idx_user_accounts_email`
    ON `user_accounts` (`email`);

-- 2. Buat tabel baru: account_settings
CREATE TABLE IF NOT EXISTS `account_settings` (
    `account_id` TEXT NOT NULL,
    `language_code` TEXT NOT NULL DEFAULT 'id',
    `theme_mode` TEXT NOT NULL DEFAULT 'light',
    `default_area` TEXT NOT NULL DEFAULT 'ALL_DIY',
    `daily_budget_idr` INTEGER NOT NULL DEFAULT 50000,
    `monthly_budget_idr` INTEGER NOT NULL DEFAULT 1500000,
    `use_gps` INTEGER NOT NULL DEFAULT 1,
    `onboarding_completed` INTEGER NOT NULL DEFAULT 0,
    `updated_at` INTEGER NOT NULL,
    PRIMARY KEY(`account_id`),
    FOREIGN KEY(`account_id`) REFERENCES `user_accounts`(`account_id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

-- 3. Buat tabel baru: user_habits
CREATE TABLE IF NOT EXISTS `user_habits` (
    `account_id` TEXT NOT NULL,
    `top_category` TEXT,
    `favorite_area` TEXT,
    `avg_meal_spend_idr` INTEGER NOT NULL DEFAULT 0,
    `total_solo_decisions` INTEGER NOT NULL DEFAULT 0,
    `total_group_decisions` INTEGER NOT NULL DEFAULT 0,
    `total_expenses_count` INTEGER NOT NULL DEFAULT 0,
    `peak_meal_slot` TEXT,
    `category_counts_json` TEXT NOT NULL DEFAULT '{}',
    `top_restaurant_id` TEXT,
    `top_restaurant_name` TEXT,
    `updated_at` INTEGER NOT NULL,
    PRIMARY KEY(`account_id`),
    FOREIGN KEY(`account_id`) REFERENCES `user_accounts`(`account_id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);

-- 4. Isolasi per akun pada food_expenses (mempertahankan 100% data v1)
ALTER TABLE `food_expenses`
    ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default';
CREATE INDEX IF NOT EXISTS `idx_food_expenses_account`
    ON `food_expenses` (`account_id`);
CREATE INDEX IF NOT EXISTS `idx_food_expenses_account_eaten`
    ON `food_expenses` (`account_id`, `eaten_at`);

-- 5. Isolasi per akun pada decision_history (mempertahankan 100% data v1)
ALTER TABLE `decision_history`
    ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default';
CREATE INDEX IF NOT EXISTS `idx_decision_history_account`
    ON `decision_history` (`account_id`);
CREATE INDEX IF NOT EXISTS `idx_decision_history_account_decided`
    ON `decision_history` (`account_id`, `decided_at`);

-- 6. Isolasi per akun pada group_sessions (mempertahankan 100% data v1)
ALTER TABLE `group_sessions`
    ADD COLUMN `account_id` TEXT NOT NULL DEFAULT 'local_default';
CREATE INDEX IF NOT EXISTS `idx_group_sessions_account`
    ON `group_sessions` (`account_id`);
CREATE INDEX IF NOT EXISTS `idx_group_sessions_account_status_created`
    ON `group_sessions` (`account_id`, `status`, `created_at`);

-- 7. Upgrade favorites ke PK komposit (account_id, restaurant_id) via pola 4 langkah API 26
CREATE TABLE IF NOT EXISTS `favorites_new` (
    `account_id` TEXT NOT NULL DEFAULT 'local_default',
    `restaurant_id` TEXT NOT NULL,
    `created_at` INTEGER NOT NULL,
    PRIMARY KEY(`account_id`, `restaurant_id`),
    FOREIGN KEY(`restaurant_id`) REFERENCES `restaurants`(`id`)
        ON UPDATE NO ACTION ON DELETE CASCADE
);
INSERT INTO `favorites_new` (`account_id`, `restaurant_id`, `created_at`)
    SELECT 'local_default', `restaurant_id`, `created_at` FROM `favorites`;
DROP TABLE `favorites`;
ALTER TABLE `favorites_new` RENAME TO `favorites`;
CREATE INDEX IF NOT EXISTS `idx_favorites_created_at`
    ON `favorites` (`created_at`);
CREATE INDEX IF NOT EXISTS `idx_favorites_account`
    ON `favorites` (`account_id`);
CREATE INDEX IF NOT EXISTS `idx_favorites_restaurant`
    ON `favorites` (`restaurant_id`);

-- 8. Backfill akun warisan 'local_default' dari user_profile v1 (jika ada) + fallback aman
INSERT OR IGNORE INTO `user_accounts` (
    `account_id`, `username`, `email`, `display_name`,
    `password_hash`, `password_salt`, `created_at`, `last_login_at`
)
SELECT
    'local_default', 'local_default', NULL, `display_name`,
    '', '', `created_at`, `updated_at`
FROM `user_profile`
WHERE `id` = 1;

INSERT OR IGNORE INTO `user_accounts` (
    `account_id`, `username`, `email`, `display_name`,
    `password_hash`, `password_salt`, `created_at`, `last_login_at`
)
VALUES (
    'local_default', 'local_default', NULL, 'Pengguna MOPO',
    '', '',
    CAST(strftime('%s', 'now') AS INTEGER) * 1000,
    CAST(strftime('%s', 'now') AS INTEGER) * 1000
);

INSERT OR IGNORE INTO `account_settings` (
    `account_id`, `language_code`, `theme_mode`, `default_area`,
    `daily_budget_idr`, `monthly_budget_idr`, `use_gps`, `onboarding_completed`, `updated_at`
)
SELECT
    'local_default', 'id', 'light', `default_area`,
    `daily_budget_idr`, `monthly_budget_idr`, 1, 1, `updated_at`
FROM `user_profile`
WHERE `id` = 1;

INSERT OR IGNORE INTO `account_settings` (
    `account_id`, `language_code`, `theme_mode`, `default_area`,
    `daily_budget_idr`, `monthly_budget_idr`, `use_gps`, `onboarding_completed`, `updated_at`
)
VALUES (
    'local_default', 'id', 'light', 'ALL_DIY',
    50000, 1500000, 1, 0,
    CAST(strftime('%s', 'now') AS INTEGER) * 1000
);

INSERT OR IGNORE INTO `user_habits` (
    `account_id`, `top_category`, `favorite_area`, `avg_meal_spend_idr`,
    `total_solo_decisions`, `total_group_decisions`, `total_expenses_count`,
    `peak_meal_slot`, `category_counts_json`, `top_restaurant_id`, `top_restaurant_name`, `updated_at`
)
VALUES (
    'local_default',
    NULL,
    NULL,
    COALESCE(
        (SELECT CASE WHEN COUNT(*) > 0 THEN SUM(`amount_idr`) / COUNT(*) ELSE 0 END
         FROM `food_expenses` WHERE `account_id` = 'local_default'),
        0
    ),
    (SELECT COUNT(*) FROM `decision_history` WHERE `account_id` = 'local_default' AND `mode` = 'SOLO'),
    (SELECT COUNT(*) FROM `decision_history` WHERE `account_id` = 'local_default' AND `mode` = 'GROUP'),
    (SELECT COUNT(*) FROM `food_expenses` WHERE `account_id` = 'local_default'),
    NULL,
    '{}',
    NULL,
    NULL,
    CAST(strftime('%s', 'now') AS INTEGER) * 1000
);
```

---

### A.5. Kontrak DAO Baru & Penyesuaian DAO Eksisting (v2)

#### 1. `AccountDao` (Baru — Mengelola `user_accounts`, `account_settings`, `user_habits`)
| Metode | Tipe Return | Operasi |
| :--- | :--- | :--- |
| `observeAccountById(accountId: String)` | `Flow<UserAccountEntity?>` | Memantau profil akun aktif di `SCR-09` & header `SCR-02`. |
| `getAccountByUsername(username: String)` | `suspend UserAccountEntity?` | Pencarian akun saat proses Login / validasi duplikasi Daftar. |
| `getAccountById(accountId: String)` | `suspend UserAccountEntity?` | Mengambil detail akun untuk verifikasi atau sync. |
| `upsertAccount(account: UserAccountEntity)` | `suspend Unit` | Menyimpan akun baru atau hasil sinkronisasi backend. |
| `updateDisplayName(accountId: String, displayName: String)` | `suspend Unit` | Pembaruan nama panggilan lokal. |
| `updateLastLogin(accountId: String, lastLoginAt: Long)` | `suspend Unit` | Pembaruan waktu login terakhir. |
| `observeSettings(accountId: String)` | `Flow<AccountSettingsEntity?>` | Memantau pengaturan bahasa, tema, area, GPS, dan bujet akun aktif. |
| `getSettingsOnce(accountId: String)` | `suspend AccountSettingsEntity?` | Pembacaan cepat saat login/sync. |
| `upsertSettings(settings: AccountSettingsEntity)` | `suspend Unit` | Simpan/perbarui pengaturan akun (menggunakan `@Upsert`, bukan `REPLACE`). |
| `updateBudgets(accountId: String, dailyBudgetIdr: Long, monthlyBudgetIdr: Long, updatedAt: Long)` | `suspend Unit` | Pembaruan cepat bujet harian & bulanan dari `SCR-07`. |
| `observeHabits(accountId: String)` | `Flow<UserHabitsEntity?>` | Memantau kartu ringkasan **Kebiasaan Makan Saya** di `SCR-09`. |
| `getHabitsOnce(accountId: String)` | `suspend UserHabitsEntity?` | Pembacaan kebiasaan saat sync ke backend lokal. |
| `upsertHabits(habits: UserHabitsEntity)` | `suspend Unit` | Simpan hasil rekalkulasi kebiasaan lokal atau snapshot dari backend. |
| `registerAccountWithDefaults(account, settings, habits)` | `@Transaction suspend Unit` | Membuat akun + pengaturan bawaan + kebiasaan awal secara atomik. |

#### 2. Penyesuaian Filter `accountId` pada 4 DAO Eksisting
- **`FoodExpenseDao`:** Semua query baca/agregasi (`observeExpensesInRange`, `observeTotalInRange`, `observeCategoryBreakdownInRange`) menambahkan parameter `accountId: String` dengan filter `WHERE account_id = :accountId AND eaten_at BETWEEN :startMillis AND :endMillis`.
- **`FavoriteDao`:** Semua query (`observeFavoriteRestaurants`, `observeIsFavorite`, `observeFavoriteCount`, `deleteByAccountAndRestaurant`) menyertakan `accountId: String` (`WHERE account_id = :accountId`).
- **`DecisionHistoryDao`:** Semua query (`observeAllWithExpenseFlag`, `observeByModeWithExpenseFlag`, `getRestaurantIdsDecidedSince`, `deleteAllByAccount`) menyertakan `accountId: String`.
- **`GroupPollDao`:** `getOngoingSession(accountId: String)` dan riwayat sesi menyertakan `WHERE account_id = :accountId`.
- **`RestaurantDao`:** Subquery `EXISTS(SELECT 1 FROM favorites f WHERE f.account_id = :accountId AND f.restaurant_id = r.id)` pada `observeFilteredRestaurants` menyertakan `:accountId`.

#### 3. Penambahan Key pada `MopoPreferencesDataStore` (`mopo_user_prefs`)
| Key DataStore | Tipe | Default | Fungsi |
| :--- | :--- | :--- | :--- |
| `active_account_id` | `String` | `""` | ID akun yang sedang login (kosong `""` berarti belum login → arahkan ke layar Login/Daftar). |
| `active_username` | `String` | `""` | Username akun aktif untuk tampilan cepat saat startup. |
| `backend_base_url` | `String` | `"http://10.0.2.2:8085"` | Alamat Backend Lokal (`10.0.2.2:8085` untuk Android Emulator; dapat diatur ke `127.0.0.1:8085` atau IP LAN lokal saat uji perangkat fisik). |
| `last_sync_at` | `Long` | `0L` | Epoch millis sinkronisasi terakhir berhasil ke Backend Lokal. |
| `encrypted_session_token` & `encrypted_session_iv` | `String` | `""` | Token Bearer sesi yang **wajib dienkripsi via Android Keystore (`AES/GCM/NoPadding`, API 26+)** sebelum ditulis — **dilarang plaintext**; dihapus tuntas saat Logout. |

---

## BAGIAN B — Struktur Penyimpanan & Kontrak REST API Backend Lokal (`04-backend-lokal/`)

### B.1. Hierarki Folder & Lokasi Data (Di Dalam Folder Proyek MOPO)

Seluruh kode dan data Backend Lokal disimpan mandiri di dalam hierarki proyek MOPO:

```text
D:\Kantor_Mobile\proyek\2026-12-mopo\04-backend-lokal\
├── server.py                        # HTTP REST Server (100% Python Standard Library, 127.0.0.1:8085)
├── README.md                        # Cara menjalankan & menguji backend lokal
└── data/
    ├── mopo_backend.db              # Database SQLite utama backend lokal (PRAGMA journal_mode=WAL; foreign_keys=ON)
    └── accounts/
        └── <username>.json          # Mirror JSON per akun yang rapi dibaca (ZERO password/hash/salt/token!)
```

- **Teknologi Wajib:** 100% **Python 3 Standard Library** (`http.server`, `sqlite3`, `hashlib`, `hmac`, `secrets`, `json`, `pathlib`, `re`, `time`, `uuid`, `urllib.parse`) — **tanpa `pip install`**, tanpa Flask/FastAPI, tanpa database server luar.
- **Host & Port Default:** `http://127.0.0.1:8085` (loopback lokal saja secara default).

---

### B.2. Skema SQLite Backend Lokal (`04-backend-lokal/data/mopo_backend.db`)

```sql
PRAGMA foreign_keys = ON;
PRAGMA journal_mode = WAL;

CREATE TABLE IF NOT EXISTS accounts (
    account_id    TEXT PRIMARY KEY,
    username      TEXT NOT NULL UNIQUE,
    email         TEXT,
    display_name  TEXT NOT NULL,
    password_hash TEXT NOT NULL,
    password_salt TEXT NOT NULL,
    created_at    INTEGER NOT NULL,
    last_login_at INTEGER NOT NULL
);

CREATE TABLE IF NOT EXISTS sessions (
    token_hash    TEXT PRIMARY KEY,
    account_id    TEXT NOT NULL,
    device_label  TEXT NOT NULL DEFAULT 'android',
    created_at    INTEGER NOT NULL,
    expires_at    INTEGER NOT NULL,
    revoked_at    INTEGER,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_sessions_account ON sessions(account_id);

CREATE TABLE IF NOT EXISTS account_settings (
    account_id           TEXT PRIMARY KEY,
    language_code        TEXT NOT NULL DEFAULT 'id',
    theme_mode           TEXT NOT NULL DEFAULT 'light',
    default_area         TEXT NOT NULL DEFAULT 'ALL_DIY',
    daily_budget_idr     INTEGER NOT NULL DEFAULT 50000,
    monthly_budget_idr   INTEGER NOT NULL DEFAULT 1500000,
    use_gps              INTEGER NOT NULL DEFAULT 1,
    onboarding_completed INTEGER NOT NULL DEFAULT 0,
    updated_at           INTEGER NOT NULL,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS user_habits (
    account_id            TEXT PRIMARY KEY,
    top_category          TEXT,
    favorite_area         TEXT,
    avg_meal_spend_idr    INTEGER NOT NULL DEFAULT 0,
    total_solo_decisions  INTEGER NOT NULL DEFAULT 0,
    total_group_decisions INTEGER NOT NULL DEFAULT 0,
    total_expenses_count  INTEGER NOT NULL DEFAULT 0,
    peak_meal_slot        TEXT,
    category_counts_json  TEXT NOT NULL DEFAULT '{}',
    top_restaurant_id     TEXT,
    top_restaurant_name   TEXT,
    updated_at            INTEGER NOT NULL,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS habit_events (
    id              INTEGER PRIMARY KEY AUTOINCREMENT,
    account_id      TEXT NOT NULL,
    client_event_id TEXT,
    event_type      TEXT NOT NULL,
    category        TEXT,
    area            TEXT,
    restaurant_id   TEXT,
    restaurant_name TEXT,
    amount_idr      INTEGER,
    meal_slot       TEXT,
    occurred_at     INTEGER NOT NULL,
    FOREIGN KEY (account_id) REFERENCES accounts(account_id) ON DELETE CASCADE
);
CREATE INDEX IF NOT EXISTS idx_habit_events_account_time
    ON habit_events(account_id, occurred_at);
CREATE UNIQUE INDEX IF NOT EXISTS idx_habit_events_idempotent
    ON habit_events(account_id, client_event_id)
    WHERE client_event_id IS NOT NULL;
```

---

### B.3. Spesifikasi Mirror JSON Per Akun (`04-backend-lokal/data/accounts/<username>.json`)

Setiap kali terjadi operasi tulis (`register`, `login`, `PUT /settings`, `POST /habits/event`, `PUT /sync`), server menulis ulang file `04-backend-lokal/data/accounts/<username>.json` secara **atomik** (tulis ke `<username>.json.tmp` lalu `os.replace()`).

> **ATURAN KEAMANAN KERAS (ZERO SECRETS DI FILE JSON):**
> File `<username>.json` **WAJIB TIDAK MENGANDUNG** field `password`, `password_hash`, `password_salt`, `token`, maupun `token_hash`! Nama file hanya boleh berasal dari `username` yang telah lolos regex `^[a-z0-9_.]{3,30}$` (anti *path traversal*).

```json
{
  "schemaVersion": 2,
  "account": {
    "accountId": "acc_9f1b2c3d4e5f",
    "username": "rina_ugm",
    "email": "rina@mopo.local",
    "displayName": "Rina",
    "createdAt": 1765837500000,
    "lastLoginAt": 1765837600000
  },
  "settings": {
    "languageCode": "id",
    "themeMode": "light",
    "defaultArea": "UGM_POGUNG",
    "dailyBudgetIdr": 50000,
    "monthlyBudgetIdr": 1500000,
    "useGps": true,
    "onboardingCompleted": true,
    "updatedAt": 1765837600000
  },
  "habits": {
    "topCategory": "SOUPY",
    "favoriteArea": "UGM_POGUNG",
    "avgMealSpendIdr": 16500,
    "totalSoloDecisions": 8,
    "totalGroupDecisions": 2,
    "totalExpensesCount": 10,
    "peakMealSlot": "LUNCH",
    "categoryCounts": {
      "SOUPY": 6,
      "FRIED": 2,
      "BOILED": 1,
      "GRILLED": 1,
      "OTHER": 0
    },
    "topRestaurantId": "jogja_ugm_001",
    "topRestaurantName": "Soto Bathok Mbah Katro",
    "updatedAt": 1765837650000
  },
  "recentEvents": [
    {
      "clientEventId": "evt_1765837650000_01",
      "eventType": "EXPENSE_LOGGED",
      "category": "SOUPY",
      "area": "UGM_POGUNG",
      "restaurantId": "jogja_ugm_001",
      "restaurantName": "Soto Bathok Mbah Katro",
      "amountIdr": 12000,
      "mealSlot": "LUNCH",
      "occurredAt": 1765837650000
    }
  ]
}
```

---

### B.4. Kontrak Lengkap 9 Endpoint REST JSON Lokal (`http://127.0.0.1:8085`)

#### Format Envelope Respons Standar
- **Sukses:** `{ "ok": true, "data": { ... } }`
- **Gagal:** `{ "ok": false, "error": { "code": "<ERROR_CODE>", "messageId": "...", "messageEn": "..." } }`
- **Header Wajib (Endpoint Terautentikasi):** `Authorization: Bearer <session_token>`
- **Header CORS Lokal:** Mengizinkan `OPTIONS`, `GET`, `POST`, `PUT`, header `Content-Type, Authorization` khusus origin lokal (`http://127.0.0.1:*`, `http://localhost:*`, dan `null` untuk `preview-mopo.html` yang dibuka langsung via `file://`).

---

#### 1. `GET /api/health` *(Publik)*
Mengecek apakah Backend Lokal sedang aktif sebelum Android / `preview-mopo.html` melakukan sinkronisasi.
- **Response `200 OK`:**
  ```json
  {
    "ok": true,
    "data": {
      "service": "mopo-local-backend",
      "status": "healthy",
      "schemaVersion": 2,
      "storage": "04-backend-lokal/data/mopo_backend.db",
      "serverTime": 1765837650000
    }
  }
  ```

#### 2. `POST /api/auth/register` *(Publik)*
Mendaftarkan akun baru, membuat pengaturan & kebiasaan awal, menerbitkan token sesi Bearer, dan menulis `data/accounts/<username>.json`.
- **Request Body:**
  ```json
  {
    "username": "rina_ugm",
    "password": "rahasiaku123",
    "displayName": "Rina",
    "email": "rina@mopo.local",
    "deviceLabel": "android",
    "initialSettings": {
      "languageCode": "id",
      "themeMode": "light",
      "defaultArea": "UGM_POGUNG",
      "dailyBudgetIdr": 50000,
      "monthlyBudgetIdr": 1500000,
      "useGps": true,
      "onboardingCompleted": true
    }
  }
  ```
  *(Field `email`, `deviceLabel`, dan `initialSettings` bersifat opsional.)*
- **Response `201 Created`:**
  ```json
  {
    "ok": true,
    "data": {
      "token": "<32-byte-urlsafe-random-token>",
      "expiresAt": 1768429650000,
      "account": { "accountId": "acc_...", "username": "rina_ugm", "email": "rina@mopo.local", "displayName": "Rina", "createdAt": 1765837650000, "lastLoginAt": 1765837650000 },
      "settings": { "...": "..." },
      "habits": { "...": "..." }
    }
  }
  ```
- **Error Umum:** `400 VALIDATION_ERROR`, `409 USERNAME_TAKEN`.

#### 3. `POST /api/auth/login` *(Publik)*
Memverifikasi username + password (PBKDF2-HMAC-SHA256 + `hmac.compare_digest`), memperbarui `last_login_at`, dan mengembalikan sesi token + data profil, pengaturan, serta kebiasaan akun.
- **Request Body:**
  ```json
  {
    "username": "rina_ugm",
    "password": "rahasiaku123",
    "deviceLabel": "android"
  }
  ```
- **Response `200 OK`:** Struktur sama dengan `register` (`token`, `expiresAt`, `account`, `settings`, `habits`).
- **Error Umum:** `400 VALIDATION_ERROR`, `401 INVALID_CREDENTIALS` *(pesan generik tanpa membocorkan apakah username ada atau tidak)*.

#### 4. `POST /api/auth/logout` *(Auth Bearer)*
Menghapus/mencabut sesi aktif pada tabel `sessions` berdasarkan `SHA-256(token)`.
- **Request Body:** `{}` (kosong diperbolehkan).
- **Response `200 OK`:**
  ```json
  { "ok": true, "data": { "loggedOut": true } }
  ```
- **Error Umum:** `401 UNAUTHORIZED`.

#### 5. `GET /api/account/me` *(Auth Bearer)*
Mengambil data akun (tanpa hash/salt), pengaturan aktif, dan ringkasan kebiasaan terbaru.
- **Response `200 OK`:**
  ```json
  {
    "ok": true,
    "data": {
      "account": { "...": "..." },
      "settings": { "...": "..." },
      "habits": { "...": "..." }
    }
  }
  ```

#### 6. `PUT /api/account/settings` *(Auth Bearer)*
Memperbarui nama panggilan (opsional) dan pengaturan/bujet per akun (`Long` Rupiah), lalu memperbarui `data/accounts/<username>.json`.
- **Request Body:**
  ```json
  {
    "displayName": "Rina Jogja",
    "languageCode": "en",
    "themeMode": "dark",
    "defaultArea": "GEJAYAN",
    "dailyBudgetIdr": 60000,
    "monthlyBudgetIdr": 1800000,
    "useGps": false,
    "onboardingCompleted": true,
    "updatedAt": 1765837700000
  }
  ```
- **Response `200 OK`:** `{ "ok": true, "data": { "account": { ... }, "settings": { ... } } }`.
- **Error Umum:** `400 VALIDATION_ERROR`, `401 UNAUTHORIZED`.

#### 7. `GET /api/account/habits` *(Auth Bearer)*
Mengambil ringkasan kebiasaan akun (`user_habits`) beserta maksimal 20 `recentEvents` terbaru.
- **Response `200 OK`:**
  ```json
  {
    "ok": true,
    "data": {
      "habits": { "...": "..." },
      "recentEvents": [ ... ]
    }
  }
  ```

#### 8. `POST /api/account/habits/event` *(Auth Bearer)*
Mencatat 1 aktivitas baru (`SOLO_DECISION`, `GROUP_DECISION`, `EXPENSE_LOGGED`, atau `FAVORITE_ADDED`) secara **idempoten** (memakai `clientEventId`), menghitung ulang `user_habits`, dan memperbarui `data/accounts/<username>.json`.
- **Request Body:**
  ```json
  {
    "clientEventId": "evt_1765837750000_a1b2",
    "eventType": "EXPENSE_LOGGED",
    "category": "SOUPY",
    "area": "UGM_POGUNG",
    "restaurantId": "jogja_ugm_001",
    "restaurantName": "Soto Bathok Mbah Katro",
    "amountIdr": 12000,
    "mealSlot": "LUNCH",
    "occurredAt": 1765837750000
  }
  ```
- **Response `201 Created`** *(atau `200 OK` bila `clientEventId` sudah pernah tercatat — tidak dihitung ulang)*:
  ```json
  {
    "ok": true,
    "data": {
      "deduplicated": false,
      "habits": { "...": "..." }
    }
  }
  ```

#### 9. `PUT /api/account/sync` *(Auth Bearer)*
Sinkronisasi menyeluruh *offline-first* antara Room v2 Android dan Backend Lokal (dipanggil saat login, setelah kembali terhubung ke backend lokal, atau saat pengguna menekan tombol *"Sinkronkan"* di `SCR-09`).
- **Request Body:**
  ```json
  {
    "displayName": "Rina",
    "settings": {
      "languageCode": "id",
      "themeMode": "light",
      "defaultArea": "UGM_POGUNG",
      "dailyBudgetIdr": 50000,
      "monthlyBudgetIdr": 1500000,
      "useGps": true,
      "onboardingCompleted": true,
      "updatedAt": 1765837800000
    },
    "habits": {
      "topCategory": "SOUPY",
      "favoriteArea": "UGM_POGUNG",
      "avgMealSpendIdr": 16000,
      "totalSoloDecisions": 5,
      "totalGroupDecisions": 1,
      "totalExpensesCount": 6,
      "peakMealSlot": "LUNCH",
      "categoryCounts": { "SOUPY": 4, "FRIED": 2 },
      "topRestaurantId": "jogja_ugm_001",
      "topRestaurantName": "Soto Bathok Mbah Katro",
      "updatedAt": 1765837800000
    },
    "pendingEvents": [ ... ]
  }
  ```
- **Aturan Resolusi Konflik:**
  1. **`settings`:** *Last-Write-Wins* — jika `client.settings.updatedAt >= server.settings.updatedAt`, server menerima nilai klien; jika lebih lama, server mempertahankan nilainya dan mengirim balik ke klien.
  2. **`pendingEvents` & `habits`:** Server memasukkan semua `pendingEvents` baru (idempoten via `clientEventId`), lalu merekalkulasi `user_habits`. Jika `pendingEvents` kosong namun `client.habits.updatedAt > server.habits.updatedAt` dan total aktivitas klien lebih besar, server menerima snapshot `habits` klien.
  3. Server menulis ulang `<username>.json` dan mengembalikan snapshot final `{ "account", "settings", "habits", "syncedAt" }` dengan status `200 OK`.

---

## BAGIAN C — Aturan Keamanan, Validasi & Fallback 100% Offline

### C.1. Kriptografi & Perlindungan Kredensial (Android & Backend Lokal)

| Aspek | Standar Wajib | Implementasi |
| :--- | :--- | :--- |
| **Password Hashing** | **PBKDF2-HMAC-SHA256** (`120.000` iterasi, panjang kunci `32 byte` / `64` hex char) + **Salt acak `16 byte`** (`32` hex char) | Python: `hashlib.pbkdf2_hmac("sha256", pw.encode("utf-8"), salt_bytes, 120_000, dklen=32).hex()`<br>Android (API 26+): `SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")` + `PBEKeySpec(..., 120_000, 256)` + `SecureRandom().nextBytes(16)`. |
| **Verifikasi Hash** | Perbandingan *constant-time* | Python: `hmac.compare_digest(computed, stored)`<br>Android: `MessageDigest.isEqual(computedBytes, storedBytes)`. |
| **Token Sesi Bearer** | Token acak kriptografis 32-byte (`secrets.token_urlsafe(32)`), masa berlaku 30 hari | Backend hanya menyimpan **`SHA-256(token)`** di tabel `sessions.token_hash`. Android mengenkripsi token memakai **Android Keystore (`AES/GCM/NoPadding`)** dan menghapusnya tuntas saat Logout. |
| **Mirror JSON (`<username>.json`)** | Bebas rahasia 100% | **Dilarang keras** memuat `password`, `password_hash`, `password_salt`, `token`, atau `token_hash`. |
| **Logcat & Console Log** | Sanitasi wajib | Dilarang mencetak password, hash, salt, header `Authorization`, atau token ke Logcat Android maupun stdout server Python. |
| **Cleartext & Jaringan Android** | Terbatas ke localhost saja | `network_security_config.xml` hanya membuka cleartext HTTP untuk `10.0.2.2` dan `127.0.0.1` (`base-config cleartextTrafficPermitted="false"`). Nol panggilan ke internet publik / Firebase. |

### C.2. Aturan Validasi Input Ketat (Sinkron di Android & Backend Python)

| Field | Aturan Validasi Wajib |
| :--- | :--- |
| `username` | Trim → lowercase; regex `^[a-z0-9_.]{3,30}$`; tolak kata tercadang (`local_default`, `admin`, `root`, `system`, `null`, `undefined`) dan tolak `..`. |
| `password` | Panjang `6..72` karakter, tidak boleh seluruhnya spasi. |
| `displayName` | Trim `1..30` karakter (tidak boleh blank). |
| `email` | Opsional; bila tidak kosong, maks. `100` karakter & lolos regex email dasar (`^[^@\s]+@[^@\s]+\.[^@\s]+$`), lowercase. |
| `dailyBudgetIdr` | **Wajib integer bulat `Long`** (di Python: `isinstance(v, int) and not isinstance(v, bool)`), rentang `5_000 .. 50_000_000`. |
| `monthlyBudgetIdr` | **Wajib integer bulat `Long`**, `>= dailyBudgetIdr` dan `<= 500_000_000`. |
| `amountIdr` *(event `EXPENSE_LOGGED`)* | **Wajib integer bulat `Long`**, rentang `1 .. 50_000_000`. |
| `languageCode` | Hanya `"id"` atau `"en"`. |
| `themeMode` | Hanya `"light"`, `"dark"`, atau `"system"`. |
| `defaultArea` | `"ALL_DIY"` atau salah satu 7 nilai `JogjaArea`. |
| `eventType` | Hanya `"SOLO_DECISION"`, `"GROUP_DECISION"`, `"EXPENSE_LOGGED"`, atau `"FAVORITE_ADDED"`. |
| `mealSlot` | Opsional; jika ada hanya `"BREAKFAST"`, `"LUNCH"`, `"SNACK"`, `"DINNER"`, atau `"LATE_NIGHT"`. |
| **Ukuran Body HTTP** | Maksimal `65.536` bytes (`64 KB`); tolak dengan `413 PAYLOAD_TOO_LARGE` jika melebihi. |

### C.3. Mekanisme Fallback 100% Offline di Android

1. **Local-First, Sync-Second:** Setiap aksi pengguna (Daftar, Login, Ubah Bahasa/Tema/Bujet, Catat Pengeluaran, Keputusan Solo/Grup, Favorit) **selalu disimpan ke Room v2 lebih dulu**.
2. **Timeout Cepat & Non-Blocking:** Klien `HttpURLConnection` di Android berjalan di `Dispatchers.IO` dengan `connectTimeout = 1500 ms` dan `readTimeout = 2500 ms`.
3. **Jika Backend Lokal Sedang Mati (`ConnectException` / `SocketTimeoutException`):**
   - **Daftar & Login:** Tetap berjalan 100% menggunakan `user_accounts` lokal di Room v2 dengan algoritma **PBKDF2-HMAC-SHA256** yang persis sama!
   - **Pengaturan & Kebiasaan:** Tetap tersimpan penuh di `account_settings` & `user_habits` Room v2; status sinkronisasi ditandai *"Lokal / Menunggu Backend"* tanpa menampilkan dialog error yang memblokir pengguna.
   - **Sinkronisasi Otomatis Berikutnya:** Begitu Backend Lokal kembali aktif (terdeteksi lewat `GET /api/health`), Android memanggil `PUT /api/account/sync` untuk menyamakan `account_settings` & `user_habits` ke `04-backend-lokal/data/mopo_backend.db` dan `accounts/<username>.json`.
4. **Aturan Logout Aman:**
   - Hapus `active_account_id`, `active_username`, dan token terenkripsi di DataStore; kirim `POST /api/auth/logout` secara *best-effort* jika backend aktif.
   - **JANGAN pernah menghapus** baris `food_expenses`, `favorites`, `decision_history`, `group_sessions`, `account_settings`, maupun `user_habits` milik akun tersebut di Room agar saat pengguna login kembali (baik online ke backend lokal maupun offline), seluruh datanya utuh 100%.

### C.4. Rumus Rekalkulasi `user_habits` (Konsisten di Android & Backend Lokal)
- **`avg_meal_spend_idr`:** Pembagian integer bulat `Long` (`total_amount_idr / total_expenses_count`, atau `0L` bila `0` transaksi) — **nol `Float`/`Double`**.
- **`peak_meal_slot`:** Ditentukan dari jam lokal `eaten_at` / `occurred_at` (`05..10 = BREAKFAST`, `11..14 = LUNCH`, `15..17 = SNACK`, `18..21 = DINNER`, `22..04 = LATE_NIGHT`); ambil slot dengan frekuensi terbanyak.
- **`top_category` & `category_counts_json`:** Dihitung dari gabungan seluruh `decision_history` dan `food_expenses` milik `account_id` tersebut; kategori dengan hitungan tertinggi menjadi `top_category`.
- **`favorite_area`:** Area DIY dengan frekuensi tertinggi pada `decision_history` (fallback: `account_settings.default_area` bila bukan `ALL_DIY`).
- **`top_restaurant_id` & `top_restaurant_name`:** Restoran dengan frekuensi kemunculan terbanyak pada gabungan `decision_history` & `food_expenses` milik akun tersebut.
