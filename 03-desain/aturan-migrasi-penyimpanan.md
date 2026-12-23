# Aturan Migrasi, Validasi & Penyimpanan Data Lokal — MOPO

> **Catatan Dokumen Internal:** Dokumen ini disusun oleh **Raka Pratama (Spesialis Data Lokal)** dalam **Bahasa Indonesia** sebagai pelengkap `skema-data-lokal.md` pada **Tahap 3 (Desain)**. Dokumen ini menjadi pedoman wajib bagi `android-developer` (Tahap 4), `qa-tester` (Tahap 5), dan `security-devops` (Tahap 6) agar data lokal pengguna MOPO tetap aman, bebas korupsi, dan mudah dipelihara pada **Android 8.0 (`minSdk = 26`)** ke atas secara **100% offline-first**.

---

## 1. Aturan Versioning Room & Export Schema

### 1.1. Pemisahan Tegas: Versi Skema vs. Versi Konten Katalog
MOPO memisahkan dua jenis versi agar pembaruan daftar tempat makan Yogyakarta tidak memaksa perubahan struktur database:

| Jenis Versi | Lokasi Penyimpanan | Kapan Dinaikkan | Dampak ke Data Pengguna |
| :--- | :--- | :--- | :--- |
| **Versi Skema Database (`MopoDatabase.version`)** | Anotasi `@Database(version = 1, exportSchema = true)` | **Hanya** saat ada perubahan struktur tabel: tambah/ubah/hapus tabel, kolom, indeks, atau Foreign Key. | Wajib disertai objek `Migration(old, new)` agar data pengguna (`food_expenses`, `user_profile`, `favorites`, `decision_history`) 100% tetap utuh. |
| **Versi Konten Katalog (`catalog_seed_version`)** | JSON `assets/seed/mopo_catalog_jogja.json` & DataStore Preferences | Setiap kali daftar tempat makan, card menu, atau link review diperbarui (mis. dari **Dummy Jogja v1** → **Dataset Riset Direktur v2**). | **Tidak perlu menaikkan `MopoDatabase.version`.** Dijalankan aman oleh `CatalogSeedManager` secara transaksional tanpa merusak data pengguna. |

### 1.2. Wajib `exportSchema = true`
1. `MopoDatabase` **wajib** mengaktifkan `exportSchema = true`.
2. Konfigurasi KSP / Room Gradle Plugin di modul `:app` wajib mengarahkan ekspor skema ke folder `app/schemas/` (misalnya `schemas/com.sentatsentut.mopo.data.local.MopoDatabase/1.json`).
3. File JSON skema hasil ekspor **wajib di-commit** ke repositori khusus proyek MOPO (`https://github.com/TokDETok/MOPO.git`) setiap kali versi skema naik agar riwayat struktur tabel dapat diaudit dan diuji otomatis menggunakan `MigrationTestHelper`.

---

## 2. Larangan `fallbackToDestructiveMigration()` untuk Data Pengguna

> **ATURAN WAJIB (TIDAK BOLEH DILANGGAR):**
> **DILARANG** menambahkan `.fallbackToDestructiveMigration()` atau `.fallbackToDestructiveMigrationFrom(...)` pada builder `MopoDatabase` untuk build aplikasi yang diinstal dan dipakai oleh pengguna, penguji, Direktur, maupun klien (termasuk **APK Debug serah terima**).

### Alasan Teknis & Risiko Bisnis
- MOPO adalah aplikasi **100% lokal (Opsi A)** tanpa sinkronisasi server/cloud.
- Jika `fallbackToDestructiveMigration()` diaktifkan dan versi database naik, Room akan menjalankan `DROP TABLE` pada seluruh tabel, sehingga **catatan pengeluaran makan pribadi (`food_expenses`), profil & batas bujet (`user_profile`), favorit (`favorites`), dan riwayat keputusan (`decision_history`) hilang permanen tanpa bisa dipulihkan**.
- **Satu-satunya pengecualian yang diizinkan:** Database sementara di RAM (`Room.inMemoryDatabaseBuilder(...)`) khusus di dalam unit test / instrumented test yang memang dibuat ulang setiap skenario uji.

---

## 3. Kerangka Standar `Migration(1, 2)` & Kompatibilitas `minSdk = 26`

Setiap perubahan struktur skema setelah `version = 1` wajib mengikuti alur berikut:
1. Naikkan `version` pada `@Database` (mis. `1` → `2`).
2. Tambahkan objek `Migration(1, 2)` dan daftarkan di `Room.databaseBuilder(...).addMigrations(MIGRATION_1_2)`.
3. Pastikan file `schemas/.../2.json` terekspor dan cocok 100% dengan deklarasi Entity.
4. Uji migrasi menggunakan `MigrationTestHelper` di `androidTest` dengan menyisipkan data simulasi pada versi 1 (`food_expenses`, `user_profile`, `favorites`, `restaurants`) lalu memverifikasi seluruh baris tetap utuh dan terbaca benar setelah migrasi ke versi 2.

### Contoh Kerangka Migrasi Standar (Ilustrasi Umum)

> **Pembaruan Penting (`2026-12-16`):** Untuk **DDL SQL `MIGRATION_1_2` resmi proyek MOPO** (penambahan tabel `user_accounts`, `account_settings`, `user_habits`, dan isolasi `account_id` per akun pada `food_expenses`, `decision_history`, `group_sessions`, serta upgrade PK komposit `favorites`), rujuk langsung **Bagian 9** di bawah dan dokumen **`03-desain/skema-akun-kebiasaan-backend-lokal.md`**. Contoh di bawah ini hanyalah pola ilustrasi umum.

```kotlin
// Acuan kerangka desain untuk Tahap 4+ (BUKAN kode produksi di 04-aplikasi/)
val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        // Skenario A: Menambah kolom baru pada tabel yang sudah ada (wajib beri DEFAULT bila NOT NULL)
        db.execSQL(
            """
            ALTER TABLE food_expenses
            ADD COLUMN payment_label TEXT NOT NULL DEFAULT 'CASH'
            """.trimIndent()
        )

        // Skenario B: Menambah indeks baru untuk optimasi query
        db.execSQL(
            """
            CREATE INDEX IF NOT EXISTS idx_food_expenses_source_eaten
            ON food_expenses (source, eaten_at)
            """.trimIndent()
        )
    }
}
```

### Catatan Khusus Kompatibilitas SQLite pada Android 8.0 (`minSdk = 26`)
Android 8.0 (API 26) menggunakan **SQLite 3.19**, yang **BELUM mendukung** perintah `ALTER TABLE ... DROP COLUMN` maupun `ALTER TABLE ... RENAME COLUMN` (baru hadir di SQLite 3.25+ / 3.35+ pada versi Android jauh lebih baru).

Oleh karena itu, apabila di masa depan perlu **mengubah tipe kolom, mengganti nama kolom, mengubah constraint FK, atau menghapus kolom**, `android-developer` **WAJIB** menggunakan pola aman 4 langkah SQLite di dalam `Migration.migrate(db)`:
1. `CREATE TABLE <nama_tabel>_new (...)` dengan definisi skema baru yang persis sama dengan Entity Room.
2. `INSERT INTO <nama_tabel>_new (...) SELECT ... FROM <nama_tabel>` untuk menyalin seluruh data pengguna secara aman.
3. `DROP TABLE <nama_tabel>` lalu `ALTER TABLE <nama_tabel>_new RENAME TO <nama_tabel>`.
4. Buat ulang seluruh indeks (`CREATE INDEX ...`) yang sebelumnya dimiliki tabel tersebut.

> **Penting:** Untuk mengubah tabel yang direferensikan oleh Foreign Key pada migrasi 4 langkah, jalankan dalam transaksi dengan `PRAGMA foreign_keys = OFF` hanya bila diperlukan, dan aktifkan kembali `PRAGMA foreign_keys = ON` + verifikasi `PRAGMA foreign_key_check` di akhir migrasi.

---

## 4. Mekanisme Pre-Populate & Swap/Merge Data Dummy Yogyakarta → Dataset Riset Direktur

Bagian ini menjawab langsung kebutuhan Direktur agar **data dummy Yogyakarta (25–50 titik)** dapat digunakan sejak awal pengembangan, lalu **mudah ditukar atau digabungkan** begitu data menu card & link review hasil riset Direktur tersedia — **tanpa merusak pengeluaran makan, favorit, profil, maupun riwayat pengguna**.

### 4.1. Mengapa Tidak Hanya Memakai `RoomDatabase.Callback.onCreate()`?
- `Callback.onCreate()` hanya dijalankan **satu kali seumur hidup** saat file `mopo_local.db` pertama kali diciptakan.
- Jika pengguna sudah memasang MOPO v1 (katalog dummy) lalu memperbarui APK yang membawa dataset riset Direktur, `onCreate()` **tidak akan terpanggil lagi**.
- Oleh karena itu, MOPO menggunakan **`CatalogSeedManager.syncCatalogIfNeeded()`** yang dipanggil sekali saat aplikasi start di background (`Dispatchers.IO`) dan mengecek `seedVersion` JSON terhadap `catalog_seed_version` di DataStore Preferences.

### 4.2. Alur Kerja Transaksional `CatalogSeedManager`

```mermaid
flowchart TD
    A["Startup Aplikasi (Dispatchers.IO)"] --> B["Baca seedVersion di assets/seed/mopo_catalog_jogja.json"]
    B --> C{"json.seedVersion > DataStore.catalog_seed_version ATAU countActive() == 0?"}
    C -- "Tidak" --> Z["Selesai cepat (< 5 ms), lewati proses seed"]
    C -- "Ya" --> D["Parse & Validasi seluruh item JSON (harga Long > 0, koordinat DIY, URL https)"]
    D --> E{"Validasi JSON lolos?"}
    E -- "Gagal (data cacat)" --> F["Batalkan sinkronisasi; pertahankan katalog lama agar app tidak crash"]
    E -- "Lolos" --> G["Mulai @Transaction Room: sinkronisasi katalog"]
    G --> H["1. @Upsert restaurants, menu_items, review_links dari JSON"]
    H --> I{"Apakah mode FULL_SWAP (dataset riset menggantikan dummy)?"}
    I -- "Ya (FULL_SWAP)" --> J["2. Hapus menu_items & review_links lama berlabel is_dummy=1 milik restoran yang diperbarui"]
    J --> K["3. Cari restoran dummy lama (is_dummy=1) yang ID-nya tidak ada di JSON baru"]
    K --> L["4a. Hapus bersih dummy lama yang TIDAK direferensi favorites/group_votes"]
    L --> M["4b. Soft-Archive (is_active=0) dummy lama yang MASIH direferensi favorites/group_votes"]
    I -- "Tidak (MERGE_ONLY)" --> N["2. Pertahankan data aktif lama + tambahkan/perbarui entri dari JSON"]
    M --> O["5. Commit transaksi Room"]
    N --> O
    O --> P["6. Update DataStore: catalog_seed_version & is_dummy_catalog_active"]
```

### 4.3. Alasan Wajib Memakai `@Upsert` (Bukan `OnConflictStrategy.REPLACE`)
- Pada SQLite/Room, `@Insert(onConflict = OnConflictStrategy.REPLACE)` **melakukan `DELETE` lalu `INSERT`** apabila Primary Key sudah ada.
- Jika dilakukan pada tabel induk `restaurants`, aksi `DELETE` internal tersebut akan memicu **`ON DELETE CASCADE`** pada `favorites` (menghapus favorit pengguna!) dan **`ON DELETE SET NULL`** pada `food_expenses` / `decision_history`!
- Sebaliknya, anotasi **`@Upsert`** (tersedia sejak Room 2.5+) menjalankan `INSERT` jika baru dan **`UPDATE` di tempat** jika ID sudah ada — sehingga **relasi `favorites`, `food_expenses`, `decision_history`, dan `group_votes` 100% utuh tak tersentuh**!

### 4.4. Jaminan Keselamatan Data Pengguna Saat Swap Katalog

| Tabel Pengguna | Dampak Saat Swap Dummy → Riset Direktur | Mekanisme Pengaman |
| :--- | :--- | :--- |
| `food_expenses` | **0% hilang / 0% berubah teksnya** | FK `restaurant_id` memakai `ON DELETE SET NULL` + nama tempat tersimpan di kolom `restaurant_name`. |
| `decision_history` | **0% hilang / 0% rusak tampilannya** | FK `restaurant_id` memakai `ON DELETE SET NULL` + kolom `restaurant_name_snapshot`, `category_snapshot`, `area_snapshot`. |
| `user_profile` | **0% terpengaruh** | Berdiri sendiri (tidak memiliki FK ke katalog). |
| `favorites` | **0% crash FK** | Restoran dummy yang masih difavoritkan tidak dihapus paksa, melainkan di-*soft-archive* (`is_active = 0`), atau otomatis diperbarui bila memakai `id` yang sama. |
| `group_sessions` & `group_votes` | **0% crash FK** | `group_votes.restaurant_id` dilindungi `ON DELETE RESTRICT`; mekanisme *soft-archive* (`is_active = 0`) menjaga riwayat suara grup tetap valid. |

### 4.5. Checklist Saat Direktur Menyerahkan Dataset Menu Card & Link Review Final
1. Siapkan data dalam format `assets/seed/mopo_catalog_jogja.json` (25–50 titik Jogja).
2. Set `seedVersion` lebih tinggi dari versi sebelumnya (mis. `1` → `2`), `dataSource = "DIRECTOR_RESEARCH_V1"`, dan `isDummyDataset = false` (serta `isDummy = false` pada restoran/menu/review yang sudah final).
3. Pastikan setiap restoran memiliki `id` stabil unik, `minPriceIdr > 0`, `maxPriceIdr >= minPriceIdr`, `signatureMenuPriceIdr > 0`, koordinat dalam batas DIY, dan semua URL review valid diawali `https://`.
4. Jalankan unit test validator seed (`CatalogSeedValidationTest`) dan tes upgrade di emulator/perangkat yang sebelumnya berisi data dummy + catatan pengeluaran + favorit, lalu pastikan catatan pengeluaran tetap utuh 100% dan tag `"Data Dummy Jogja"` hilang serempak.

---

## 5. Aturan Validasi Data Sebelum Insert / Update

Validasi wajib dijalankan pada layer **Domain / Repository** sebelum memanggil DAO (sebagai lapisan pengaman kedua setelah validasi UI Compose):

| Entity | Field | Aturan Validasi Wajib | Perilaku Jika Gagal |
| :--- | :--- | :--- | :--- |
| `food_expenses` | `amount_idr` | Wajib `> 0L` dan `<= 50_000_000L` (`Long` bulat, mencegah salah ketik nol berlebih sesuai `SCR-08`). | Tolak insert/update; kembalikan `ValidationError` ke ViewModel (`err_amount_required` / `err_amount_too_large`). |
| `food_expenses` | `food_name` | Setelah `.trim()`, wajib `1..80` karakter (tidak boleh blank). | Kembalikan error `err_food_name_required`. |
| `food_expenses` | `restaurant_name` & `notes` | Trim whitespace; `restaurant_name` maks. `80` karakter, `notes` maks. `120` karakter (string kosong diubah jadi `null`). | Potong/tolak sesuai batas form `SCR-08`. |
| `food_expenses` | `eaten_at` | Wajib `> 0L` (epoch millis valid; tidak boleh tanggal terlalu jauh di masa depan, mis. maks. `now + 24 jam`). | Kembalikan error validasi tanggal. |
| `user_profile` | `display_name` | Setelah `.trim()`, wajib `1..30` karakter. Pada tombol *"Lewati"* di `SCR-01`, isi default `"Pengguna MOPO"` / `"MOPO User"`. | Kembalikan error `err_profile_name_empty`. |
| `user_profile` | `daily_budget_idr` | Wajib `>= 5_000L` dan `<= 50_000_000L` (`Long`). | Kembalikan error `err_budget_min`. |
| `user_profile` | `monthly_budget_idr` | Wajib `>= daily_budget_idr` dan `<= 500_000_000L` (`Long`). | Kembalikan error `err_monthly_less_daily`. |
| `group_sessions` | `member_names` | Minimal `2` anggota, maksimal `12` anggota; tiap nama di-trim `1..25` karakter dan **tidak boleh duplikat** (*case-insensitive*). | Kembalikan error `err_group_min_members`, `err_group_max_members`, atau `err_group_duplicate_name`. |
| `group_sessions` | `candidate_restaurant_ids` | Minimal `2` kandidat, maksimal `6` kandidat, semua ID unik dan berstatus `is_active = 1`. | Kembalikan error `err_group_min_candidates`. |
| `group_sessions` | `max_budget_idr` | Jika tidak `null`, wajib `>= 5_000L`. | Tolak pembuatan sesi. |
| `group_votes` | pilihan per anggota | Setiap `voter_index` wajib memilih **minimal `1` dan maksimal `2`** restoran yang semuanya termasuk dalam `group_sessions.candidate_restaurant_ids`. | Tolak transaksi suara (`err_group_pick_at_least_one` / `err_group_max_two_picks`). |
| `restaurants` *(seed)* | harga & koordinat | `min_price_idr > 0`, `max_price_idr >= min_price_idr`, `signature_menu_price_idr > 0`; `latitude` dalam rentang DIY `[-8.25, -7.50]` dan `longitude` dalam `[110.00, 110.85]`. | Gagalkan *load* item seed cacat & laporkan di unit test. |
| `menu_items` *(seed)* | `name`, `price_idr` | `name` tidak blank, `price_idr > 0L` dan `<= 10_000_000L`. | Gagalkan validasi seed. |
| `review_links` *(seed)* | `url` | Wajib diawali **`https://`** (atau `http://`), memiliki *host* valid, dan dilarang mengandung skema berbahaya (`javascript:`, `file:`, `content:`, `intent:`). | Tolak saat seed & cegah pembukaan `Intent.ACTION_VIEW`. |
| `decision_history` | `restaurant_name_snapshot`, `decided_at` | `restaurant_name_snapshot` tidak blank, `decided_at > 0L`; jika `mode == GROUP`, `member_count >= 2`. | Tolak insert yang tidak konsisten. |

---

## 6. Aturan Privasi, Keamanan Penyimpanan Lokal & Zero Secrets

Sesuai standar PT Sentat Sentut (`AGENTS.md`) dan audit keamanan Tahap 6 (`security-devops`):

1. **Lokasi Penyimpanan Internal Privat:**
   - Database Room (`mopo_local.db`) dan DataStore Preferences (`mopo_user_prefs.preferences_pb`) **wajib** disimpan di direktori internal privat aplikasi (`Context.getDatabasePath(...)` dan `Context.filesDir/datastore/`).
   - Aplikasi **DILARANG** menyimpan file database, preferensi, atau salinan data pengeluaran di penyimpanan eksternal publik (`/sdcard/`, `Environment.getExternalStorageDirectory()`).
   - Aplikasi **DILARANG** meminta izin `READ_EXTERNAL_STORAGE` maupun `WRITE_EXTERNAL_STORAGE`.
2. **Nonaktifkan Cloud Auto Backup (`android:allowBackup="false"`):**
   - Pada `AndroidManifest.xml`, set `android:allowBackup="false"` (serta aturan `data_extraction_rules.xml` untuk Android 12+ yang mengecualikan database & DataStore dari cloud backup) agar catatan pengeluaran pribadi pengguna **benar-benar 100% lokal** dan tidak ikut terunggah otomatis ke Google Drive cloud backup.
3. **Zero Secrets (Nol Kredensial Rahasia):**
   - **DILARANG** menyimpan password, PIN, API key, token autentikasi, private key, atau data finansial sensitif (nomor rekening/kartu) di Room, DataStore, file aset JSON, maupun kode sumber.
   - Profil lokal (`user_profile`) hanya menyimpan nama panggilan non-sensitif, area DIY, dan target bujet makan.
4. **Privasi Koordinat GPS Pengguna:**
   - Izin lokasi (`ACCESS_COARSE_LOCATION` / opsional `ACCESS_FINE_LOCATION`) hanya diminta *just-in-time* ketika pengguna secara sadar memilih mode *"Terdekat (GPS Lokal)"*.
   - Koordinat GPS pengguna **TIDAK PERNAH disimpan ke Room Database, DataStore, maupun dicetak ke Logcat** — hanya dipakai sesaat di memori (RAM) untuk rumus Haversine lokal lalu dibuang.
   - Jika izin ditolak, aplikasi langsung beralih mulus ke filter **7 Area DIY** tanpa memblokir fitur apa pun.
5. **Keamanan Pembukaan Link Review Eksternal (`review_links`):**
   - Sebelum memanggil `Intent(Intent.ACTION_VIEW, uri)`, wajib validasi `uri.scheme?.lowercase() in setOf("https", "http")` dan `!uri.host.isNullOrBlank()`.
   - Bungkus `startActivity(intent)` dalam `try / catch (ActivityNotFoundException)` agar perangkat tanpa browser tidak mengalami *crash* (tampilkan Snackbar `snack_no_browser`).
   - MOPO sendiri **tidak pernah** melakukan panggilan HTTP/API ke URL tersebut (0 izin jaringan latar belakang; bahkan `INTERNET` permission **tidak diperlukan** hanya untuk meluncurkan `Intent.ACTION_VIEW` ke aplikasi browser eksternal!).
6. **Sanitasi Logcat:**
   - Dilarang mencetak objek `FoodExpenseEntity`, `UserProfileEntity`, nominal uang pengguna, atau koordinat lokasi pengguna ke `Log.d` / `Log.i` / `Log.e`.

---

## 7. Aturan Kinerja, Konkurensi & Threading (`minSdk = 26`)

1. **Dilarang `.allowMainThreadQueries()`:** Semua operasi Room berjalan di background thread. Query baca reaktif mengembalikan `Flow<T>`, sedangkan operasi tulis menggunakan `suspend fun` (Room otomatis memindahkannya ke executor IO).
2. **Operasi Gabungan Atomik (`@Transaction`):**
   - Pengiriman suara anggota pada `SCR-05` (`insertVotes` + `updateCurrentVoterIndex`) wajib dibungkus `@Transaction`.
   - Penetapan pemenang Group Poll pada `SCR-06` (`completeSession` + `DecisionHistoryDao.insert`) wajib dibungkus `@Transaction`.
   - Proses sinkronisasi/swap katalog pada `CatalogSeedManager` wajib dibungkus `database.withTransaction { ... }` agar UI tidak pernah melihat katalog setengah kosong saat pembaruan berlangsung.
3. **Mode Jurnal SQLite (WAL):** Gunakan konfigurasi default Room (`JournalMode.AUTOMATIC` yang mengaktifkan *Write-Ahead Logging* di Android 8.0+) agar pembacaan `Flow` pada UI Compose tetap mulus saat transaksi tulis berlangsung.
4. **Efisiensi Query untuk Skala MVP:**
   - Gunakan *Projection DTO* ringan (`RestaurantCardProjection`, `CategorySpendingProjection`, `DecisionHistoryItemProjection`) untuk daftar `LazyColumn`.
   - Seluruh kolom Foreign Key dan kolom sortir/filter utama (`is_active`, `primary_category`, `area`, `min_price_idr`, `eaten_at`, `decided_at`) telah diindeks untuk memastikan respon filter Solo < 100ms dan agregasi pengeluaran instan.

---

## 8. Catatan Pengembangan di Luar MVP (Opsional Masa Depan)

Apabila di masa mendatang klien atau Direktur menyetujui penambahan fitur **Ekspor / Cadangan Pengeluaran Lokal Manual** (CSV/JSON):
- Fitur tersebut **TIDAK termasuk dalam MVP saat ini** (dicatat agar ruang lingkup tetap patuh pada Proposal Gerbang 1).
- Bila kelak ditambahkan, ekspor wajib memakai Android **Storage Access Framework (`Intent.ACTION_CREATE_DOCUMENT`)** yang bekerja 100% lokal tanpa meminta izin penyimpanan luas dan tanpa mengunggah file ke server/cloud.

---

## 9. Ringkasan Referensi Revisi Room v2 (`Migration(1, 2)`) & Backend Lokal (`2026-12-16`)

Berdasarkan **Keputusan Direktur (`2026-12-16`, Pengecualian Khusus MOPO)**, MOPO diperluas untuk mendukung **Login, Daftar & Logout per akun**, pencatatan **pengaturan & kebiasaan per akun**, serta **Backend Lokal** di folder proyek (`04-backend-lokal/data/`). Rincian lengkap DDL SQL, kontrak DAO, dan 9 endpoint REST terdapat pada **`03-desain/skema-akun-kebiasaan-backend-lokal.md`**.

Ringkasan aturan migrasi & keamanan wajib untuk revisi v2:
1. **Room `version = 2` (`exportSchema = true` → `2.json`):**
   - Menambahkan 3 entitas baru: `user_accounts`, `account_settings`, dan `user_habits` (total **12 entitas**).
   - Mengisolasi data pengguna per akun melalui `ALTER TABLE ... ADD COLUMN account_id TEXT NOT NULL DEFAULT 'local_default'` + indeks pada `food_expenses`, `decision_history`, dan `group_sessions`.
   - Meng-upgrade `favorites` melalui **pola 4 langkah SQLite API 26** menjadi Primary Key komposit `(account_id, restaurant_id)` agar multi-akun pada 1 perangkat tidak bentrok saat memfavoritkan tempat yang sama, sambil menyalin 100% baris v1 ke `'local_default'`.
   - Melakukan *backfill* aman akun warisan `'local_default'` dari `user_profile` v1; tetap **dilarang keras** memakai `fallbackToDestructiveMigration()`.
2. **Backend Lokal (`04-backend-lokal/data/` — 0 Firebase, 0 Cloud, 0 Dependensi Luar):**
   - Server lokal Python Standard Library pada `http://127.0.0.1:8085` dengan penyimpanan SQLite di `04-backend-lokal/data/mopo_backend.db` serta mirror JSON terbaca di `04-backend-lokal/data/accounts/<username>.json`.
   - Password wajib memakai **PBKDF2-HMAC-SHA256 (`120.000` iterasi) + salt acak 16-byte**; token sesi Bearer disimpan sebagai **hash SHA-256** di tabel `sessions` dan dienkripsi via Android Keystore (`AES/GCM/NoPadding`) di perangkat. File `<username>.json` **WAJIB bebas dari `password_hash`, `password_salt`, dan token sesi**.
   - Android tetap beroperasi **100% offline fallback** via Room v2 jika Backend Lokal tidak sedang berjalan, dan `network_security_config.xml` membatasi cleartext HTTP **hanya** untuk `10.0.2.2` dan `127.0.0.1`.
