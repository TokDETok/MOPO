# Skema Data Lokal (Room Database & DataStore) — MOPO

> **Catatan Dokumen Internal:** Dokumen ini disusun oleh **Raka Pratama (Spesialis Data Lokal)** dalam **Bahasa Indonesia** sebagai acuan resmi Tahap 3 (Desain) untuk implementasi Tahap 4 oleh `android-developer` (Dimas Wijaya). Seluruh tabel, kolom, relasi, dan DAO telah dipetakan 100% terhadap 9 layar desain UI/UX (`SCR-01` s.d. `SCR-09`) dan keputusan arsitektur **Opsi A (100% Lokal / Offline-First)**.

---

## 1. Ringkasan Arsitektur Database Lokal

| Properti | Spesifikasi Wajib | Keterangan |
| :--- | :--- | :--- |
| **Nama File Database** | `mopo_local.db` | Disimpan di direktori internal privat aplikasi (`/data/data/<package>/databases/`). |
| **Kelas RoomDatabase** | `MopoDatabase` | Paket saran: `com.sentatsentut.mopo.data.local.MopoDatabase`. |
| **Versi Awal Skema** | `version = 1` | Setiap perubahan skema berikutnya wajib memakai objek `Migration` eksplisit. |
| **Export Schema** | `exportSchema = true` | File JSON skema diekspor ke folder `app/schemas/` untuk audit & pengujian migrasi. |
| **Minimum Android OS** | **Android 8.0 (`minSdk = 26`)** | Mendukung SQLite 3.19+ dan `java.time` API bawaan secara penuh tanpa *desugaring* wajib. |
| **Mode Operasi** | **100% Offline-First** | Nol backend, nol Firebase, nol REST API eksternal, nol layanan berbayar. |
| **Jumlah Entitas Room** | **9 Entitas (Tabel)** | `restaurants`, `menu_items`, `review_links`, `group_sessions`, `group_votes`, `food_expenses`, `user_profile`, `favorites`, `decision_history`. |
| **Preferensi Ringan** | **Jetpack DataStore Preferences** (`mopo_user_prefs`) | Khusus pengaturan non-sensitif: bahasa UI (`id`/`en`), status onboarding, toggle GPS lokal, area filter terakhir, dan versi seed katalog. |
| **Tipe Nominal Uang** | **`Long` (Rupiah bulat)** | **Wajib** di semua kolom harga/bujet/pengeluaran; **dilarang** memakai `Float`/`Double`. |
| **Tipe Tanggal & Waktu** | **`Long` (Epoch Millis UTC)** | Aman lintas bahasa (ID/EN), aman di API 26+, cepat untuk filter rentang Harian/Mingguan/Bulanan. |
| **Perhitungan Jarak** | **Lokal (Rumus Haversine di Kotlin)** | Memakai `latitude` & `longitude` lokal pada `restaurants` + fallback 7 area DIY tanpa GPS dan tanpa Google Maps API. |

---

## 2. Diagram Relasi Entitas (ERD — Mermaid)

```mermaid
erDiagram
    restaurants {
        TEXT id PK
        TEXT name
        TEXT primary_category
        TEXT area
        TEXT address
        REAL latitude
        REAL longitude
        INTEGER min_price_idr
        INTEGER max_price_idr
        TEXT opening_hours
        INTEGER has_real_price_badge
        TEXT signature_menu_name
        INTEGER signature_menu_price_idr
        TEXT description_id
        TEXT description_en
        INTEGER is_dummy
        TEXT data_source
        INTEGER is_active
        INTEGER updated_at
    }

    menu_items {
        TEXT id PK
        TEXT restaurant_id FK
        TEXT name
        TEXT category
        INTEGER price_idr
        TEXT description_id
        TEXT description_en
        INTEGER is_signature
        INTEGER sort_order
        INTEGER is_dummy
        TEXT data_source
    }

    review_links {
        TEXT id PK
        TEXT restaurant_id FK
        TEXT platform
        TEXT creator_handle
        TEXT title_id
        TEXT title_en
        TEXT url
        INTEGER is_dummy
        TEXT data_source
    }

    favorites {
        TEXT restaurant_id PK, FK
        INTEGER created_at
    }

    group_sessions {
        INTEGER id PK
        TEXT session_name
        TEXT member_names
        INTEGER member_count
        INTEGER max_budget_idr
        TEXT selected_area
        TEXT selected_categories
        TEXT candidate_restaurant_ids
        TEXT status
        INTEGER current_voter_index
        TEXT winner_restaurant_id FK
        TEXT winner_restaurant_name_snapshot
        TEXT resolution_method
        INTEGER duration_seconds
        INTEGER created_at
        INTEGER completed_at
    }

    group_votes {
        INTEGER id PK
        INTEGER session_id FK
        INTEGER voter_index
        TEXT voter_name
        TEXT restaurant_id FK
        INTEGER is_random_pick
        INTEGER voted_at
    }

    decision_history {
        INTEGER id PK
        TEXT mode
        TEXT restaurant_id FK
        TEXT restaurant_name_snapshot
        TEXT category_snapshot
        TEXT area_snapshot
        INTEGER estimated_price_idr
        INTEGER group_session_id FK
        INTEGER member_count
        INTEGER decided_at
    }

    food_expenses {
        INTEGER id PK
        INTEGER amount_idr
        TEXT food_name
        TEXT restaurant_id FK
        TEXT restaurant_name
        TEXT category
        TEXT source
        INTEGER decision_history_id FK
        TEXT notes
        INTEGER eaten_at
        INTEGER created_at
        INTEGER updated_at
    }

    user_profile {
        INTEGER id PK
        TEXT display_name
        TEXT default_area
        INTEGER daily_budget_idr
        INTEGER monthly_budget_idr
        INTEGER created_at
        INTEGER updated_at
    }

    restaurants ||--o{ menu_items : "1-to-N (CASCADE)"
    restaurants ||--o{ review_links : "1-to-N (CASCADE)"
    restaurants ||--o| favorites : "1-to-0..1 (CASCADE)"
    restaurants ||--o{ group_sessions : "winner (SET_NULL)"
    restaurants ||--o{ group_votes : "voted (RESTRICT)"
    restaurants ||--o{ decision_history : "chosen (SET_NULL)"
    restaurants ||--o{ food_expenses : "optional ref (SET_NULL)"
    group_sessions ||--o{ group_votes : "1-to-N (CASCADE)"
    group_sessions ||--o| decision_history : "optional ref (SET_NULL)"
    decision_history ||--o{ food_expenses : "optional ref (SET_NULL)"
```

### Ringkasan Alasan Perilaku `onDelete` Foreign Key
- **`CASCADE`** (`menu_items`, `review_links`, `favorites` terhadap `restaurants`; `group_votes` terhadap `group_sessions`): Data anak tidak bermakna tanpa induknya; penghapusan sesi batal atau pembersihan katalog dummy tanpa referensi otomatis membersihkan baris anak tanpa *orphan row*.
- **`SET_NULL`** (`food_expenses`, `decision_history`, dan `group_sessions.winner_restaurant_id` terhadap `restaurants`; `food_expenses` terhadap `decision_history`; `decision_history` terhadap `group_sessions`): **Melindungi data pribadi pengguna.** Saat katalog dummy Jogja diganti dengan dataset riset Direktur — atau saat pengguna menghapus riwayat keputusan di `SCR-09` — seluruh catatan pengeluaran makan (`food_expenses`) dan riwayat tetap utuh berkat kolom `*_snapshot`.
- **`RESTRICT`** (`group_votes.restaurant_id` terhadap `restaurants`): Mencegah penghapusan paksa restoran yang masih tercatat dalam suara sesi polling grup; saat swap katalog, restoran dummy yang masih punya suara cukup di-*soft-archive* (`is_active = 0`).

---

## 3. Daftar Lengkap 9 Entitas (Tabel Room)

> **Catatan Konvensi ID:**
> - Tiga tabel katalog (`restaurants`, `menu_items`, `review_links`) menggunakan Primary Key bertipe **`String` (slug deterministik)**, misalnya `"jogja_ugm_001"`, agar pembaruan/penggabungan (*upsert/swap*) dari dataset riset Direktur bersifat idempoten dan tidak bergantung pada urutan `autoGenerate`.
> - Tabel transaksional milik pengguna (`group_sessions`, `group_votes`, `food_expenses`, `decision_history`) menggunakan Primary Key **`Long` (`autoGenerate = true`)**.
> - `user_profile` menggunakan **`Int` konstan (`1`)** (tabel *singleton* untuk 1 pengguna lokal perangkat).
> - `favorites` menggunakan **`restaurant_id: String`** langsung sebagai Primary Key agar 1 restoran tidak pernah tersimpan ganda di daftar favorit.

---

### 3.1. Entity `restaurants` (`RestaurantEntity`)
Menyimpan katalog lokal tempat makan Yogyakarta (25–50 titik dummy awal, siap ditukar/diperbarui dengan data riset Direktur). Dipakai di `SCR-02`, `SCR-03`, `SCR-04`, `SCR-05`, `SCR-06`, `SCR-08` (saran nama tempat), dan `SCR-09`.

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `String` | `TEXT` | `NOT NULL` | **PK** | ID stabil deterministik (mis. `"jogja_ugm_001"`). |
| `name` | `name` | `String` | `TEXT` | `NOT NULL` | — | Nama tempat makan bersih tanpa teks `[DUMMY]` (penanda dummy dirender UI dari kolom `is_dummy`). |
| `primary_category` | `primaryCategory` | `FoodCategory` | `TEXT` | `NOT NULL` | — | Kategori utama: `SOUPY`, `FRIED`, `BOILED`, `GRILLED`. |
| `area` | `area` | `JogjaArea` | `TEXT` | `NOT NULL` | — | Salah satu 7 area DIY (lihat Bagian 5). Fallback offline bila GPS nonaktif. |
| `address` | `address` | `String` | `TEXT` | `NOT NULL` | — | Alamat ringkas Yogyakarta (mis. `"Pogung Baru, Sleman"`). |
| `latitude` | `latitude` | `Double` | `REAL` | `NOT NULL` | — | Lintang WGS84 untuk hitung jarak lokal Haversine *(khusus koordinat, bukan uang)*. |
| `longitude` | `longitude` | `Double` | `REAL` | `NOT NULL` | — | Bujur WGS84 untuk hitung jarak lokal Haversine. |
| `min_price_idr` | `minPriceIdr` | `Long` | `INTEGER` | `NOT NULL` | — | Harga riil terendah per porsi (Rupiah bulat `Long`, `> 0`). Dipakai filter anggaran & sortir termurah. |
| `max_price_idr` | `maxPriceIdr` | `Long` | `INTEGER` | `NOT NULL` | — | Harga riil tertinggi per porsi (Rupiah bulat `Long`, `>= min_price_idr`). |
| `opening_hours` | `openingHours` | `String` | `TEXT` | `NOT NULL` | — | Jam buka teks ringkas (mis. `"06:30 – 16:00 WIB"`). |
| `has_real_price_badge` | `hasRealPriceBadge` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | — | Menampilkan badge *"Harga Riil • Tanpa Mark-up"*. |
| `signature_menu_name` | `signatureMenuName` | `String` | `TEXT` | `NOT NULL` | — | Nama 1 menu andalan untuk ringkasan cepat di card `SCR-02` & `SCR-05`. |
| `signature_menu_price_idr` | `signatureMenuPriceIdr` | `Long` | `INTEGER` | `NOT NULL` | — | Harga riil menu andalan (Rupiah bulat `Long`, `> 0`). |
| `description_id` | `descriptionId` | `String?` | `TEXT` | `NULL` | — | Deskripsi singkat Bahasa Indonesia (opsional). |
| `description_en` | `descriptionEn` | `String?` | `TEXT` | `NULL` | — | Deskripsi singkat Bahasa Inggris (opsional). |
| `is_dummy` | `isDummy` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | — | `true` = data placeholder dummy; `false` = data riset final Direktur. |
| `data_source` | `dataSource` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'DUMMY_JOGJA_V1'` | — | Penanda sumber seed (mis. `"DUMMY_JOGJA_V1"`, `"DIRECTOR_RESEARCH_V1"`). |
| `is_active` | `isActive` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | — | `true` = tampil di katalog & voting; `false` = *soft-archived* saat swap katalog. |
| `updated_at` | `updatedAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis pembaruan terakhir entri katalog. |

**Indeks (`@Entity(indices = [...])`):**
- `idx_restaurants_active_cat_price` pada `(is_active, primary_category, min_price_idr)` — filter kategori + anggaran + sortir termurah (`SCR-02`, `SCR-04`).
- `idx_restaurants_active_area_price` pada `(is_active, area, min_price_idr)` — filter fallback Area DIY + anggaran (`SCR-02`, `SCR-04`).
- `idx_restaurants_dummy_source` pada `(is_dummy, data_source)` — mempercepat proses swap/pembaruan dataset Direktur.

---

### 3.2. Entity `menu_items` (`MenuItemEntity`)
Menyimpan daftar **card pilihan menu makanan** per restoran pada `SCR-03` (termasuk harga riil untuk auto-fill nominal di `SCR-08`).

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `String` | `TEXT` | `NOT NULL` | **PK** | ID stabil (mis. `"menu_jogja_ugm_001_01"`). |
| `restaurant_id` | `restaurantId` | `String` | `TEXT` | `NOT NULL` | **FK** → `restaurants(id)` `ON DELETE CASCADE` | Induk restoran pemilik menu. |
| `name` | `name` | `String` | `TEXT` | `NOT NULL` | — | Nama menu (mis. `"Soto Ayam Kampung"`). |
| `category` | `category` | `FoodCategory` | `TEXT` | `NOT NULL` | — | `SOUPY`, `FRIED`, `BOILED`, `GRILLED`, atau `OTHER`. |
| `price_idr` | `priceIdr` | `Long` | `INTEGER` | `NOT NULL` | — | Harga riil menu dalam Rupiah bulat `Long` (`> 0`). |
| `description_id` | `descriptionId` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | — | Deskripsi 1 baris Bahasa Indonesia (`SCR-03`). |
| `description_en` | `descriptionEn` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | — | Deskripsi 1 baris Bahasa Inggris (`SCR-03`). |
| `is_signature` | `isSignature` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Menampilkan badge `[Unggulan]` / `[Signature]` dan tampil di urutan atas. |
| `sort_order` | `sortOrder` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Urutan tampilan card menu di `SCR-03`. |
| `is_dummy` | `isDummy` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | — | Penanda menu dummy vs menu hasil riset Direktur. |
| `data_source` | `dataSource` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'DUMMY_JOGJA_V1'` | — | Penanda sumber seed menu card. |

**Indeks:**
- `idx_menu_items_restaurant_order` pada `(restaurant_id, is_signature, sort_order)` — indeks FK wajib + pengurutan daftar menu `SCR-03`.
- `idx_menu_items_category_price` pada `(category, price_idr)` — mendukung filter lintas menu bila restoran memiliki menu tambahan kategori lain.

---

### 3.3. Entity `review_links` (`ReviewLinkEntity`)
Menyimpan daftar **link review media sosial** per restoran (`SCR-02` jumlah tautan & `SCR-03` daftar tautan eksternal via `Intent.ACTION_VIEW`).

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `String` | `TEXT` | `NOT NULL` | **PK** | ID stabil (mis. `"rev_jogja_ugm_001_01"`). |
| `restaurant_id` | `restaurantId` | `String` | `TEXT` | `NOT NULL` | **FK** → `restaurants(id)` `ON DELETE CASCADE` | Induk restoran pemilik ulasan. |
| `platform` | `platform` | `ReviewPlatform` | `TEXT` | `NOT NULL` | — | `TIKTOK`, `INSTAGRAM`, `YOUTUBE`, `GOOGLE_MAPS`, `OTHER`. |
| `creator_handle` | `creatorHandle` | `String` | `TEXT` | `NOT NULL`, `DEFAULT ''` | — | Nama akun/kreator (mis. `"@kulinerjogja_dummy"`). |
| `title_id` | `titleId` | `String` | `TEXT` | `NOT NULL` | — | Kutipan/judul review Bahasa Indonesia. |
| `title_en` | `titleEn` | `String` | `TEXT` | `NOT NULL` | — | Kutipan/judul review Bahasa Inggris. |
| `url` | `url` | `String` | `TEXT` | `NOT NULL` | — | URL eksternal wajib diawali `https://` (atau `http://`). Tidak dipanggil lewat API. |
| `is_dummy` | `isDummy` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | — | Menampilkan tag *"Dummy Link"* & memudahkan swap saat URL riset Direktur masuk. |
| `data_source` | `dataSource` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'DUMMY_JOGJA_V1'` | — | Penanda sumber seed link review. |

**Indeks:**
- `idx_review_links_restaurant` pada `(restaurant_id)` — indeks FK wajib + agregasi cepat jumlah link review pada card `SCR-02`.

---

### 3.4. Entity `group_sessions` (`GroupSessionEntity`)
Menyimpan konfigurasi, status estafet, daftar kandidat, dan hasil akhir **Local Group Poll (*Pass-the-Phone Mode*)** pada `SCR-04`, `SCR-05`, dan `SCR-06`.

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `Long` | `INTEGER` | `NOT NULL` | **PK (`autoGenerate = true`)** | ID unik sesi voting grup. |
| `session_name` | `sessionName` | `String` | `TEXT` | `NOT NULL` | — | Nama sesi/acara (mis. `"Makan Siang Panitia Ospek"`). |
| `member_names` | `memberNames` | `List<String>` | `TEXT` | `NOT NULL` | — | Array JSON nama anggota (`2..12` orang) sesuai urutan giliran. |
| `member_count` | `memberCount` | `Int` | `INTEGER` | `NOT NULL` | — | Jumlah anggota (`2..12`) untuk tampilan cepat tanpa parse JSON. |
| `max_budget_idr` | `maxBudgetIdr` | `Long?` | `INTEGER` | `NULL` | — | Batas bujet grup per orang (`Long` Rupiah); `NULL` berarti *"Semua Bujet"*. |
| `selected_area` | `selectedArea` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'ALL_DIY'` | — | `"ALL_DIY"` atau salah satu kode `JogjaArea`. |
| `selected_categories` | `selectedCategories` | `List<FoodCategory>` | `TEXT` | `NOT NULL` | — | Array JSON kategori yang ikut sesi voting. |
| `candidate_restaurant_ids` | `candidateRestaurantIds` | `List<String>` | `TEXT` | `NOT NULL` | — | Array JSON `2..6` ID restoran kandidat (memastikan kandidat dengan 0 suara tetap tampil di `SCR-06` & aman saat rotasi layar di `SCR-05`). |
| `status` | `status` | `GroupSessionStatus` | `TEXT` | `NOT NULL`, `DEFAULT 'ONGOING'` | — | `ONGOING`, `TIE_PENDING`, `COMPLETED`, `CANCELLED`. |
| `current_voter_index` | `currentVoterIndex` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Indeks anggota aktif (`0 .. member_count - 1`) untuk pemulihan state `SCR-05`. |
| `winner_restaurant_id` | `winnerRestaurantId` | `String?` | `TEXT` | `NULL` | **FK** → `restaurants(id)` `ON DELETE SET NULL` | ID tempat makan pemenang setelah voting tuntas. |
| `winner_restaurant_name_snapshot` | `winnerRestaurantNameSnapshot` | `String?` | `TEXT` | `NULL` | — | Snapshot nama pemenang agar tetap terbaca walau katalog dummy berubah. |
| `resolution_method` | `resolutionMethod` | `WinnerResolutionMethod?` | `TEXT` | `NULL` | — | `MAJORITY`, `TIE_RANDOM` (undian adil), atau `TIE_HOST_PICK` (pilihan host). |
| `duration_seconds` | `durationSeconds` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | Total durasi sesi dalam detik (tampil di header `SCR-06`, mis. `02:05`). |
| `created_at` | `createdAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis saat tombol *"Mulai Voting Bergilir"* ditekan. |
| `completed_at` | `completedAt` | `Long?` | `INTEGER` | `NULL` | — | Epoch millis saat pemenang ditetapkan. |

**Indeks:**
- `idx_group_sessions_status_created` pada `(status, created_at)` — memuat sesi aktif atau riwayat sesi grup terbaru.
- `idx_group_sessions_winner` pada `(winner_restaurant_id)` — indeks FK wajib.

---

### 3.5. Entity `group_votes` (`GroupVoteEntity`)
Menyimpan pilihan suara per anggota (1–2 tempat makan per orang — *approval voting*) pada `SCR-05` dan agregasi grafik suara pada `SCR-06`.

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `Long` | `INTEGER` | `NOT NULL` | **PK (`autoGenerate = true`)** | ID unik baris suara. |
| `session_id` | `sessionId` | `Long` | `INTEGER` | `NOT NULL` | **FK** → `group_sessions(id)` `ON DELETE CASCADE` | Sesi polling tempat suara diberikan. |
| `voter_index` | `voterIndex` | `Int` | `INTEGER` | `NOT NULL` | — | Urutan pemilih (`0 .. member_count - 1`). |
| `voter_name` | `voterName` | `String` | `TEXT` | `NOT NULL` | — | Nama anggota pemilih. |
| `restaurant_id` | `restaurantId` | `String` | `TEXT` | `NOT NULL` | **FK** → `restaurants(id)` `ON DELETE RESTRICT` | Tempat makan kandidat yang dipilih anggota ini. |
| `is_random_pick` | `isRandomPick` | `Boolean` | `INTEGER` | `NOT NULL`, `DEFAULT 0` | — | `true` jika dipilih memakai tombol *"Terserah / Pilihkan Acak"* di `SCR-05B`. |
| `voted_at` | `votedAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis saat suara dikirim. |

**Indeks:**
- `idx_group_votes_unique_pick` (**UNIQUE**) pada `(session_id, voter_index, restaurant_id)` — menjamin 1 anggota tidak bisa memberi suara ganda pada kandidat yang sama.
- `idx_group_votes_session_restaurant` pada `(session_id, restaurant_id)` — mempercepat hitung total suara `GROUP BY restaurant_id` di `SCR-06`.
- `idx_group_votes_restaurant` pada `(restaurant_id)` — indeks FK wajib.

---

### 3.6. Entity `food_expenses` (`FoodExpenseEntity`)
Menyimpan seluruh catatan pengeluaran makan pribadi (**Fitur Wajib MVP**) pada `SCR-02` (sisa bujet hari ini), `SCR-07` (ringkasan harian/mingguan/bulanan & riwayat), `SCR-08` (tambah/edit/hapus), dan `SCR-09` (indikator *"Sudah dicatat ✓"*).

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `Long` | `INTEGER` | `NOT NULL` | **PK (`autoGenerate = true`)** | ID unik transaksi pengeluaran. |
| `amount_idr` | `amountIdr` | `Long` | `INTEGER` | `NOT NULL` | — | **Nominal dibayar dalam Rupiah bulat (`Long`)**, wajib `> 0` dan `<= 50_000_000L`. **Dilarang `Float`/`Double`.** |
| `food_name` | `foodName` | `String` | `TEXT` | `NOT NULL` | — | Nama makanan/menu (wajib di `SCR-08`, mis. `"Soto Ayam Kampung + Es Teh"`). |
| `restaurant_id` | `restaurantId` | `String?` | `TEXT` | `NULL` | **FK** → `restaurants(id)` `ON DELETE SET NULL` | Referensi opsional ke katalog; `NULL` jika input manual warung luar katalog atau katalog lama dihapus. |
| `restaurant_name` | `restaurantName` | `String?` | `TEXT` | `NULL` | — | Nama tempat makan opsional (sekaligus *snapshot* aman bila katalog berubah). |
| `category` | `category` | `FoodCategory` | `TEXT` | `NOT NULL` | — | `SOUPY`, `FRIED`, `BOILED`, `GRILLED`, atau `OTHER` (untuk ringkasan per kategori di `SCR-07`). |
| `source` | `source` | `ExpenseSource` | `TEXT` | `NOT NULL`, `DEFAULT 'MANUAL'` | — | `SOLO`, `GROUP`, atau `MANUAL` (badge sumber pada kartu transaksi `SCR-07`). |
| `decision_history_id` | `decisionHistoryId` | `Long?` | `INTEGER` | `NULL` | **FK** → `decision_history(id)` `ON DELETE SET NULL` | Menautkan pengeluaran dengan keputusan Solo/Grup asal agar `SCR-09` menampilkan *"Sudah dicatat ✓"*, namun tetap aman jika riwayat dihapus. |
| `notes` | `notes` | `String?` | `TEXT` | `NULL` | — | Catatan tambahan opsional (maks. 120 karakter). |
| `eaten_at` | `eatenAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis tanggal & jam makan (`SCR-08` DatePicker & TimePicker). Kunci agregasi Harian/Mingguan/Bulanan. |
| `created_at` | `createdAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis catatan dibuat. |
| `updated_at` | `updatedAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis catatan terakhir diubah. |

**Indeks:**
- `idx_food_expenses_eaten_at` pada `(eaten_at)` — mengoptimalkan query rentang Harian/Mingguan/Bulanan & urutan kronologis terbaru.
- `idx_food_expenses_category_eaten` pada `(category, eaten_at)` — mengoptimalkan agregasi pengeluaran per kategori di `SCR-07`.
- `idx_food_expenses_restaurant` pada `(restaurant_id)` — indeks FK wajib.
- `idx_food_expenses_decision` pada `(decision_history_id)` — indeks FK wajib + cek cepat status sudah dicatat di `SCR-09`.

---

### 3.7. Entity `user_profile` (`UserProfileEntity`)
Menyimpan profil 100% lokal (pengganti Firebase Auth sesuai Opsi A) dan target batas bujet makan pada `SCR-01`, `SCR-02`, `SCR-07`, dan `SCR-09`.

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `Int` | `INTEGER` | `NOT NULL`, `DEFAULT 1` | **PK (konstan `1`, non-autoGenerate)** | Tabel *singleton*: selalu maksimal 1 baris profil lokal di perangkat. |
| `display_name` | `displayName` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'Pengguna MOPO'` | — | Nama panggilan lokal (1–30 karakter). |
| `default_area` | `defaultArea` | `String` | `TEXT` | `NOT NULL`, `DEFAULT 'ALL_DIY'` | — | Area kampus/wilayah DIY bawaan (`"ALL_DIY"` atau kode `JogjaArea`). |
| `daily_budget_idr` | `dailyBudgetIdr` | `Long` | `INTEGER` | `NOT NULL`, `DEFAULT 50000` | — | Batas bujet makan harian dalam Rupiah bulat `Long` (min. `5_000L`). Batas mingguan di `SCR-07` dihitung otomatis `daily_budget_idr * 7L`. |
| `monthly_budget_idr` | `monthlyBudgetIdr` | `Long` | `INTEGER` | `NOT NULL`, `DEFAULT 1500000` | — | Batas bujet makan bulanan dalam Rupiah bulat `Long` (`>= daily_budget_idr`). |
| `created_at` | `createdAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis profil dibuat. |
| `updated_at` | `updatedAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis profil/bujet terakhir diubah. |

> **Jaminan Privasi:** Tidak ada kolom `email`, `password`, `phone_number`, `token`, maupun pengenal akun server apa pun.

---

### 3.8. Entity `favorites` (`FavoriteEntity`)
Menyimpan tempat makan favorit pengguna pada `SCR-02`, `SCR-03`, dan `SCR-09` (termasuk dukungan aksi cepat *Undo* saat menghapus favorit).

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `restaurant_id` | `restaurantId` | `String` | `TEXT` | `NOT NULL` | **PK**, **FK** → `restaurants(id)` `ON DELETE CASCADE` | Menjamin 1 restoran hanya tersimpan sekali sebagai favorit. |
| `created_at` | `createdAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis saat ditandai favorit (urutan terbaru di atas pada `SCR-09`). |

**Indeks:**
- Primary Key `restaurant_id` otomatis terindeks unik.
- `idx_favorites_created_at` pada `(created_at)` — pengurutan daftar favorit terbaru di `SCR-09`.

---

### 3.9. Entity `decision_history` (`DecisionHistoryEntity`)
Menyimpan riwayat keputusan makan Solo (`SCR-02`/`SCR-03`) maupun Group Poll (`SCR-06`), ditampilkan di `SCR-09` serta digunakan oleh fitur **Acak Cerdas** (`SCR-02`) untuk menghindari tempat yang sudah dipilih pada hari yang sama.

| Nama Kolom SQL | Properti Kotlin | Tipe Kotlin | Tipe SQLite | Nullable / Default | Constraint / Relasi | Keterangan |
| :--- | :--- | :--- | :--- | :--- | :--- | :--- |
| `id` | `id` | `Long` | `INTEGER` | `NOT NULL` | **PK (`autoGenerate = true`)** | ID unik entri riwayat keputusan. |
| `mode` | `mode` | `DecisionMode` | `TEXT` | `NOT NULL` | — | `SOLO` atau `GROUP`. |
| `restaurant_id` | `restaurantId` | `String?` | `TEXT` | `NULL` | **FK** → `restaurants(id)` `ON DELETE SET NULL` | Referensi ke restoran terpilih; `NULL` aman jika katalog dummy lama dibersihkan. |
| `restaurant_name_snapshot` | `restaurantNameSnapshot` | `String` | `TEXT` | `NOT NULL` | — | Snapshot nama restoran saat keputusan dibuat. |
| `category_snapshot` | `categorySnapshot` | `FoodCategory` | `TEXT` | `NOT NULL` | — | Snapshot kategori makanan (memudahkan pre-fill `SCR-08` dari `SCR-09`). |
| `area_snapshot` | `areaSnapshot` | `String` | `TEXT` | `NOT NULL` | — | Snapshot kode area DIY saat keputusan dibuat. |
| `estimated_price_idr` | `estimatedPriceIdr` | `Long?` | `INTEGER` | `NULL` | — | Estimasi nominal Rupiah `Long` (total menu yang dipilih di `SCR-03` atau `min_price_idr` pemenang `SCR-06`) untuk pre-fill `SCR-08`. |
| `group_session_id` | `groupSessionId` | `Long?` | `INTEGER` | `NULL` | **FK** → `group_sessions(id)` `ON DELETE SET NULL` | Terisi bila `mode == GROUP`. |
| `member_count` | `memberCount` | `Int?` | `INTEGER` | `NULL` | — | Jumlah anggota grup (mis. `4` untuk tampilan *"4 Anggota"* di `SCR-09`). |
| `decided_at` | `decidedAt` | `Long` | `INTEGER` | `NOT NULL` | — | Epoch millis keputusan ditetapkan. |

**Indeks:**
- `idx_decision_history_decided_at` pada `(decided_at)` — urutan kronologis `SCR-09` & cek pengecualian Acak Cerdas hari ini di `SCR-02`.
- `idx_decision_history_mode_decided` pada `(mode, decided_at)` — filter shortcut *"Riwayat Grup"* dari `SCR-04`.
- `idx_decision_history_restaurant` pada `(restaurant_id)` — indeks FK wajib.
- `idx_decision_history_group_session` pada `(group_session_id)` — indeks FK wajib.

---

## 4. Kontrak DAO & Query Utama (Reaktif untuk Jetpack Compose + MVVM)

> **Aturan Threading Wajib:**
> - Seluruh query **baca reaktif untuk UI Compose** wajib mengembalikan **`Flow<T>`** agar perubahan data langsung memperbarui UI secara otomatis.
> - Seluruh operasi **tulis** (`insert`, `upsert`, `update`, `delete`, `@Transaction`) dan pembacaan *one-shot* (mis. logika internal *Smart Random* atau *Seed Manager*) wajib menggunakan **`suspend fun`**.

### 4.1. `RestaurantDao`
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `observeFilteredRestaurants(category: FoodCategory?, area: JogjaArea?, maxBudgetIdr: Long?, sortByCheapest: Boolean)` | `Flow<List<RestaurantCardProjection>>` | Query katalog `WHERE r.is_active = 1` + filter opsional kategori (`r.primary_category = :category OR EXISTS (SELECT 1 FROM menu_items m WHERE m.restaurant_id = r.id AND m.category = :category)`), area, `r.min_price_idr <= :maxBudgetIdr`; menggabungkan status favorit (`EXISTS` pada `favorites`) dan jumlah review (`COUNT` pada `review_links`). Sortir jarak Haversine dilakukan di layer Repository/ViewModel saat mode GPS aktif. | `SCR-02` |
| `observeRestaurantById(restaurantId: String)` | `Flow<RestaurantEntity?>` | Mengambil detail 1 restoran secara reaktif. | `SCR-03`, `SCR-06` |
| `getRestaurantsByIds(ids: List<String>)` | `suspend List<RestaurantEntity>` | Mengambil daftar 2–6 kandidat restoran untuk voting `SCR-05` & hasil `SCR-06`. | `SCR-04`, `SCR-05`, `SCR-06` |
| `getGroupPollCandidates(categories: List<FoodCategory>, area: JogjaArea?, maxBudgetIdr: Long?)` | `suspend List<RestaurantEntity>` | Mengambil kandidat restoran aktif yang cocok dengan filter grup (`SCR-04`). | `SCR-04` |
| `searchActiveRestaurantNames(query: String, limit: Int = 8)` | `Flow<List<RestaurantSuggestionProjection>>` | Saran otomatis nama tempat makan lokal (`LIKE '%' || :query || '%'`) saat mengetik manual di `SCR-08`. | `SCR-08` |
| `upsertAll(restaurants: List<RestaurantEntity>)` | `suspend Unit` | `@Upsert` idempoten saat pre-populate awal maupun swap/merge dataset riset Direktur (aman terhadap FK, tidak memicu `DELETE+INSERT` seperti `REPLACE`). | `CatalogSeedManager` |
| `countActive()` | `suspend Int` | Memeriksa apakah katalog aktif sudah terisi. | `CatalogSeedManager` |
| `getDummyIdsNotIn(keepIds: List<String>)` | `suspend List<String>` | Mencari ID restoran dummy lama yang tidak lagi ada di dataset baru saat proses swap. | `CatalogSeedManager` |
| `archiveByIds(ids: List<String>, updatedAt: Long)` | `suspend Unit` | `UPDATE restaurants SET is_active = 0, updated_at = :updatedAt WHERE id IN (:ids)` untuk *soft-archive* restoran dummy yang masih punya referensi favorit/suara. | `CatalogSeedManager` |
| `deleteUnreferencedDummyByIds(ids: List<String>)` | `suspend Unit` | Menghapus restoran dummy lama yang tidak ada di `favorites` maupun `group_votes`. | `CatalogSeedManager` |

**Projection DTO Ringan (`RestaurantCardProjection`):**
Memuat `id`, `name`, `primaryCategory`, `area`, `latitude`, `longitude`, `minPriceIdr`, `maxPriceIdr`, `signatureMenuName`, `signatureMenuPriceIdr`, `hasRealPriceBadge`, `isDummy`, `isFavorite: Boolean`, `reviewCount: Int`.

---

### 4.2. `MenuItemDao`
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `observeByRestaurantId(restaurantId: String)` | `Flow<List<MenuItemEntity>>` | `SELECT * FROM menu_items WHERE restaurant_id = :restaurantId ORDER BY is_signature DESC, sort_order ASC, price_idr ASC`. | `SCR-03` |
| `upsertAll(items: List<MenuItemEntity>)` | `suspend Unit` | `@Upsert` seluruh card menu saat seed/update katalog. | `CatalogSeedManager` |
| `deleteDummyByRestaurantIds(restaurantIds: List<String>)` | `suspend Unit` | Membersihkan card menu dummy lama milik restoran yang sudah diisi menu riset Direktur. | `CatalogSeedManager` |

---

### 4.3. `ReviewLinkDao`
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `observeByRestaurantId(restaurantId: String)` | `Flow<List<ReviewLinkEntity>>` | `SELECT * FROM review_links WHERE restaurant_id = :restaurantId ORDER BY platform ASC`. | `SCR-03` |
| `upsertAll(links: List<ReviewLinkEntity>)` | `suspend Unit` | `@Upsert` seluruh link review media sosial saat seed/update katalog. | `CatalogSeedManager` |
| `deleteDummyByRestaurantIds(restaurantIds: List<String>)` | `suspend Unit` | Membersihkan link review dummy lama saat link review riset Direktur masuk. | `CatalogSeedManager` |

---

### 4.4. `GroupPollDao` (Mengelola `group_sessions` & `group_votes`)
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `insertSession(session: GroupSessionEntity)` | `suspend Long` | Membuat sesi `ONGOING` baru dan mengembalikan `sessionId`. | `SCR-04` |
| `observeSessionById(sessionId: Long)` | `Flow<GroupSessionEntity?>` | Memantau state sesi aktif/selesai secara reaktif. | `SCR-05`, `SCR-06` |
| `getOngoingSession()` | `suspend GroupSessionEntity?` | Mengecek apakah ada sesi voting tertunda (pemulihan bila aplikasi sempat tertutup saat voting). | `SCR-04`, `SCR-05` |
| `insertVotes(votes: List<GroupVoteEntity>)` | `suspend Unit` | Menyimpan 1–2 suara anggota pada giliran aktif. | `SCR-05` |
| `updateCurrentVoterIndex(sessionId: Long, nextIndex: Int)` | `suspend Unit` | Memajukan giliran ke anggota berikutnya. | `SCR-05` |
| `submitVoterTurnTransaction(sessionId: Long, votes: List<GroupVoteEntity>, nextIndex: Int)` | `@Transaction suspend Unit` | Menyimpan suara anggota + memperbarui indeks giliran secara atomik. | `SCR-05` |
| `observeVoteTally(sessionId: Long)` | `Flow<List<VoteTallyProjection>>` | `SELECT restaurant_id, COUNT(*) AS voteCount FROM group_votes WHERE session_id = :sessionId GROUP BY restaurant_id ORDER BY voteCount DESC`. (Digabung di Repository dengan `candidate_restaurant_ids` agar kandidat ber-0 suara tetap muncul.) | `SCR-06` |
| `getVoteTallyOnce(sessionId: Long)` | `suspend List<VoteTallyProjection>` | Hitung suara sekali jalan tepat setelah anggota terakhir selesai memilih (untuk deteksi menang langsung vs seri `TIE_PENDING`). | `SCR-05`, `SCR-06` |
| `markSessionTiePending(sessionId: Long, durationSeconds: Int)` | `suspend Unit` | Menandai sesi perlu *tie-breaker* di `SCR-06`. | `SCR-06` |
| `completeSession(sessionId: Long, winnerId: String, winnerName: String, method: WinnerResolutionMethod, durationSeconds: Int, completedAt: Long)` | `suspend Unit` | Menetapkan pemenang final (`status = COMPLETED`). | `SCR-06` |
| `cancelAndDeleteOngoingSession(sessionId: Long)` | `suspend Unit` | `DELETE FROM group_sessions WHERE id = :sessionId AND status IN ('ONGOING', 'TIE_PENDING')` (otomatis menghapus `group_votes` lewat `CASCADE` sesuai dialog batal `SCR-05`). | `SCR-05` |

---

### 4.5. `FoodExpenseDao`
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `observeExpensesInRange(startMillis: Long, endMillis: Long)` | `Flow<List<FoodExpenseEntity>>` | `SELECT * FROM food_expenses WHERE eaten_at BETWEEN :startMillis AND :endMillis ORDER BY eaten_at DESC, id DESC`. | `SCR-07` |
| `observeTotalInRange(startMillis: Long, endMillis: Long)` | `Flow<Long>` | `SELECT COALESCE(SUM(amount_idr), 0) FROM food_expenses WHERE eaten_at BETWEEN :startMillis AND :endMillis`. Dipakai baik untuk sisa bujet hari ini (`SCR-02`) maupun total Harian/Mingguan/Bulanan (`SCR-07`). | `SCR-02`, `SCR-07` |
| `observeCategoryBreakdownInRange(startMillis: Long, endMillis: Long)` | `Flow<List<CategorySpendingProjection>>` | `SELECT category, COALESCE(SUM(amount_idr), 0) AS totalIdr, COUNT(*) AS txCount FROM food_expenses WHERE eaten_at BETWEEN :startMillis AND :endMillis GROUP BY category ORDER BY totalIdr DESC`. | `SCR-07` |
| `getById(expenseId: Long)` | `suspend FoodExpenseEntity?` | Memuat data pengeluaran lama saat membuka `SCR-08` dalam Mode Edit. | `SCR-08` |
| `insert(expense: FoodExpenseEntity)` | `suspend Long` | Menyimpan catatan pengeluaran baru (`Long` Rupiah). | `SCR-08` |
| `update(expense: FoodExpenseEntity)` | `suspend Unit` | Memperbarui catatan pengeluaran yang diedit. | `SCR-08` |
| `deleteById(expenseId: Long)` | `suspend Unit` | Menghapus 1 catatan pengeluaran permanen setelah konfirmasi `AlertDialog`. | `SCR-07`, `SCR-08` |

---

### 4.6. `UserProfileDao`
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `observeProfile()` | `Flow<UserProfileEntity?>` | `SELECT * FROM user_profile WHERE id = 1`. | `SCR-02`, `SCR-07`, `SCR-09` |
| `getProfileOnce()` | `suspend UserProfileEntity?` | Mengecek keberadaan profil saat startup aplikasi (`SCR-01` vs `SCR-02`). | `SCR-01` |
| `upsert(profile: UserProfileEntity)` | `suspend Unit` | Menyimpan atau memperbarui profil lokal (`id = 1`). | `SCR-01`, `SCR-09` |
| `updateBudgets(dailyBudgetIdr: Long, monthlyBudgetIdr: Long, updatedAt: Long)` | `suspend Unit` | Pembaruan cepat batas harian & bulanan dari dialog *"Ubah Bujet"* di `SCR-07`. | `SCR-07` |

---

### 4.7. `FavoriteDao`
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `observeFavoriteRestaurants()` | `Flow<List<FavoriteRestaurantProjection>>` | `SELECT r.*, f.created_at AS favoritedAt FROM favorites f INNER JOIN restaurants r ON f.restaurant_id = r.id ORDER BY f.created_at DESC`. | `SCR-09` |
| `observeIsFavorite(restaurantId: String)` | `Flow<Boolean>` | `SELECT EXISTS(SELECT 1 FROM favorites WHERE restaurant_id = :restaurantId)`. | `SCR-03` |
| `observeFavoriteCount()` | `Flow<Int>` | `SELECT COUNT(*) FROM favorites` untuk label tab `"Favorit (%d)"` di `SCR-09`. | `SCR-09` |
| `upsert(favorite: FavoriteEntity)` | `suspend Unit` | Menambahkan favorit baru atau mengembalikan favorit saat pengguna menekan **Undo** di Snackbar. | `SCR-02`, `SCR-03`, `SCR-09` |
| `deleteByRestaurantId(restaurantId: String)` | `suspend Unit` | Menghapus restoran dari favorit. | `SCR-02`, `SCR-03`, `SCR-09` |

---

### 4.8. `DecisionHistoryDao`
| Metode | Tipe Return | Operasi / Tujuan Query | Layar Terkait |
| :--- | :--- | :--- | :--- |
| `observeAllWithExpenseFlag()` | `Flow<List<DecisionHistoryItemProjection>>` | `SELECT dh.*, EXISTS(SELECT 1 FROM food_expenses fe WHERE fe.decision_history_id = dh.id) AS isExpenseLogged FROM decision_history dh ORDER BY dh.decided_at DESC`. | `SCR-09` |
| `observeByModeWithExpenseFlag(mode: DecisionMode)` | `Flow<List<DecisionHistoryItemProjection>>` | Sama seperti di atas dengan filter `WHERE dh.mode = :mode` (mendukung shortcut *"Riwayat Grup"* dari `SCR-04`). | `SCR-04` → `SCR-09` |
| `getRestaurantIdsDecidedSince(startOfDayMillis: Long)` | `suspend List<String>` | `SELECT DISTINCT restaurant_id FROM decision_history WHERE restaurant_id IS NOT NULL AND decided_at >= :startOfDayMillis` — dipakai algoritma **Acak Cerdas** (`SCR-02`) untuk memprioritaskan tempat yang belum dipilih hari ini. | `SCR-02` |
| `insert(entry: DecisionHistoryEntity)` | `suspend Long` | Mencatat keputusan Solo atau Grup dan mengembalikan `decisionHistoryId` (untuk diteruskan ke `SCR-08` bila pengguna langsung klik *"Catat Pengeluaran"*). | `SCR-02`, `SCR-03`, `SCR-06` |
| `deleteById(id: Long)` | `suspend Unit` | Menghapus 1 item riwayat (tidak menghapus `food_expenses` karena FK `ON DELETE SET NULL`). | `SCR-09` |
| `deleteAll()` | `suspend Unit` | Menghapus seluruh riwayat keputusan setelah konfirmasi `AlertDialog` (tidak menghapus `food_expenses`). | `SCR-09` |

---

## 5. TypeConverter, Enum Domain & Standar Tipe Khusus

### 5.1. Enum Domain Wajib
Seluruh enum disimpan ke SQLite sebagai **`TEXT` memakai `.name`** (bukan `.ordinal`) agar penambahan urutan enum di masa depan tidak pernah merusak data lama!

1. **`FoodCategory`**:
   - `SOUPY` (Berkuah / *Soupy*)
   - `FRIED` (Gorengan / *Fried*)
   - `BOILED` (Rebusan / *Boiled*)
   - `GRILLED` (Bakaran / *Grilled*)
   - `OTHER` (Lainnya / *Other* — khusus untuk `menu_items` pendamping & pencatatan pengeluaran manual di `SCR-07`/`SCR-08`)
2. **`JogjaArea`** (7 area populer DIY untuk fallback offline tanpa GPS):
   - `UGM_POGUNG` (`UGM / Pogung`)
   - `GEJAYAN` (`Gejayan`)
   - `JAKAL` (`Jakal / Jl. Kaliurang`)
   - `SETURAN` (`Seturan`)
   - `UMY_KASIHAN` (`UMY / Kasihan`)
   - `CONDONGCATUR` (`Condongcatur`)
   - `MALIOBORO_KOTA` (`Malioboro / Kota`)
   *(Catatan: Opsi `"Semua DIY"` / `ALL_DIY` diwakili oleh `null` pada filter query atau konstanta string `"ALL_DIY"` pada preferensi profil/grup.)*
3. **`ReviewPlatform`**: `TIKTOK`, `INSTAGRAM`, `YOUTUBE`, `GOOGLE_MAPS`, `OTHER`.
4. **`GroupSessionStatus`**: `ONGOING`, `TIE_PENDING`, `COMPLETED`, `CANCELLED`.
5. **`WinnerResolutionMethod`**: `MAJORITY`, `TIE_RANDOM`, `TIE_HOST_PICK`.
6. **`ExpenseSource`**: `SOLO`, `GROUP`, `MANUAL`.
7. **`DecisionMode`**: `SOLO`, `GROUP`.

### 5.2. Daftar `MopoTypeConverters`
- **Enum ↔ `String`:** Menggunakan `.name` saat menulis dan fallback aman (`enumValues().firstOrNull { it.name == value } ?: default`) saat membaca agar aplikasi tidak *crash* bila suatu saat terjadi pembacaan nilai lama.
- **`List<String>` ↔ `String` (JSON Array):** Menggunakan **`org.json.JSONArray`** bawaan Android SDK (tersedia sejak API 1, **nol dependency eksternal**). Aman jika nama anggota grup atau string mengandung koma, spasi, atau tanda petik.
- **`List<FoodCategory>` ↔ `String` (JSON Array):** Sama, memakai `org.json.JSONArray` berisi `.name` tiap enum.

### 5.3. Penanganan Nominal Uang (`Long`) & Tanggal (`Long` Epoch Millis)
- **Nominal Rupiah (`Long`):**
  - Disimpan utuh sebagai bilangan bulat Rupiah (`12000L` = Rp 12.000).
  - Operasi penjumlahan (`SUM`), pengurangan sisa bujet, dan perkalian batas mingguan (`dailyBudgetIdr * 7L`) 100% memakai aritmetika integer `Long` sehingga bebas galat pembulatan *floating-point*.
  - Pemformatan tampilan dilakukan hanya di layer UI (`Rp 12.000` untuk `id`, `Rp 12,000` untuk `en`).
- **Tanggal & Waktu (`Long` Epoch Millis UTC):**
  - Disimpan sebagai `System.currentTimeMillis()`.
  - Batas rentang **Harian, Mingguan (Senin–Minggu), dan Bulanan** untuk query `BETWEEN :startMillis AND :endMillis` dihitung memakai `java.time.LocalDate` + `ZoneId.systemDefault()` (tersedia penuh secara native pada `minSdk = 26` / Android 8.0+!).
- **Jarak Terdekat Lokal (Haversine):**
  - Rumus Haversine dijalankan lokal di Kotlin menggunakan koordinat GPS sementara perangkat (RAM) vs `(restaurant.latitude, restaurant.longitude)` dalam satuan kilometer (`Double` khusus geometri, dibulatkan 1 desimal di UI: `0,6 km` / `0.6 km`).

---

## 6. Spesifikasi Jetpack DataStore Preferences (`mopo_user_prefs`)

DataStore digunakan **hanya untuk preferensi ringan non-sensitif** agar tetap cepat, reaktif, dan terpisah rapi dari data relasional Room:

| Key DataStore | Tipe | Default | Fungsi & Alasan di DataStore |
| :--- | :--- | :--- | :--- |
| `app_language` | `String` | `"id"` | Pilihan bahasa aktif (`"id"` atau `"en"`). Wajib dibaca cepat sejak peluncuran `MainActivity` untuk menerapkan Locale dwibahasa tanpa perlu menunggu query Room. |
| `onboarding_completed` | `Boolean` | `false` | Penanda `SCR-01` sudah selesai/dilewati agar navigasi awal langsung menuju `SCR-02` tanpa kedipan layar. |
| `use_local_gps` | `Boolean` | `true` | Toggle *"Gunakan GPS Lokal jika tersedia"* (`SCR-02`, `SCR-09`). Jika `false` atau izin ditolak, otomatis fallback ke filter Area DIY. |
| `last_selected_area` | `String` | `"ALL_DIY"` | Mengingat filter area terakhir yang dipilih di `SCR-02` selama sesi berjalan (terpisah dari `user_profile.default_area`). |
| `catalog_seed_version` | `Int` | `0` | Versi konten katalog lokal yang terakhir berhasil disinkronkan dari aset JSON (`0` = belum pernah seed; `1` = Jogja Dummy v1; `2+` = Dataset Riset Direktur). |
| `is_dummy_catalog_active` | `Boolean` | `true` | Mengontrol penanda transparan *"Data Dummy Jogja"* di header `SCR-02`, detail `SCR-03`, dan footer `SCR-09` secara serempak. Otomatis menjadi `false` saat dataset riset Direktur dimuat. |

---

## 7. Rancangan Pre-Populate & Mekanisme Swap Data Dummy Jogja (25–50 Titik)

Agar Tahap 4 dapat langsung berjalan menggunakan **data dummy Yogyakarta (target awal 35 titik dalam rentang 25–50 titik)** sekaligus **sangat mudah ditukar atau digabung** saat Direktur menyerahkan data menu card & link review hasil risetnya, seluruh data katalog dipisahkan dari kode database inti:

### 7.1. Lokasi & Struktur Aset Seed Lokal
- **File Aset Tunggal:** `app/src/main/assets/seed/mopo_catalog_jogja.json`
- **Loader & Sync Manager:** `data/local/seed/CatalogSeedLoader.kt` (parser `org.json.JSONObject`, nol library eksternal) + `data/local/seed/CatalogSeedManager.kt`.
- **Contoh Struktur JSON Katalog:**
  ```json
  {
    "seedVersion": 1,
    "dataSource": "DUMMY_JOGJA_V1",
    "isDummyDataset": true,
    "replaceDummyMode": "MERGE_OR_SWAP",
    "restaurants": [
      {
        "id": "jogja_ugm_001",
        "name": "Soto Bathok Mbah Katro",
        "primaryCategory": "SOUPY",
        "area": "UGM_POGUNG",
        "address": "Pogung Baru, Sinduadi, Sleman",
        "latitude": -7.7628,
        "longitude": 110.3736,
        "minPriceIdr": 10000,
        "maxPriceIdr": 18000,
        "openingHours": "06:30 – 16:00 WIB",
        "hasRealPriceBadge": true,
        "signatureMenuName": "Soto Ayam Kampung",
        "signatureMenuPriceIdr": 12000,
        "descriptionId": "Soto kuah bening gurih dengan porsi pas untuk mahasiswa.",
        "descriptionEn": "Savory clear-broth chicken soto at student-friendly prices.",
        "isDummy": true,
        "menuItems": [
          {
            "id": "menu_jogja_ugm_001_01",
            "name": "Soto Ayam Kampung",
            "category": "SOUPY",
            "priceIdr": 12000,
            "descriptionId": "Kuah bening gurih, porsi pas",
            "descriptionEn": "Savory clear broth, filling portion",
            "isSignature": true,
            "sortOrder": 1
          }
        ],
        "reviewLinks": [
          {
            "id": "rev_jogja_ugm_001_01",
            "platform": "TIKTOK",
            "creatorHandle": "@kulinerjogja_dummy",
            "titleId": "Review soto Rp 12rb dekat UGM",
            "titleEn": "Rp 12k soto review near UGM",
            "url": "https://www.tiktok.com/"
          }
        ]
      }
    ]
  }
  ```

### 7.2. Panduan Distribusi Dataset Dummy Awal (Target 35 Titik — Rentang 25–50 Titik)
- **Sebaran 7 Area DIY:**
  - `UGM_POGUNG`: 6 titik
  - `GEJAYAN`: 5 titik
  - `JAKAL`: 5 titik
  - `SETURAN`: 5 titik
  - `UMY_KASIHAN`: 5 titik
  - `CONDONGCATUR`: 5 titik
  - `MALIOBORO_KOTA`: 4 titik
  - *(Total: 35 titik, dapat diperluas hingga 50 titik kapan saja di file JSON yang sama.)*
- **Sebaran 4 Kategori Makanan:** Minimal 8–9 titik untuk masing-masing `SOUPY`, `FRIED`, `BOILED`, dan `GRILLED`.
- **Sebaran Harga Riil Mahasiswa:** Dominan `Rp 8.000 – Rp 35.000` (tanpa mark-up ongkir) agar setiap preset bujet (`≤ Rp 15rb`, `≤ Rp 25rb`, `≤ Rp 35rb`, `≤ Rp 50rb`) selalu memiliki minimal 4+ kandidat untuk Solo & Group Poll.
- **Kelengkapan Anak:** Tiap restoran wajib memiliki **2–4 `menu_items`** (min. 1 `isSignature = true`) dan **1–3 `review_links`** (`isDummy = true`).

### 7.3. Cara Menukar / Menggabungkan Data Riset Direktur Tanpa Merusak Data Pengguna
Detail langkah operasional dan alur transaksi lengkap didokumentasikan pada dokumen pendamping **`aturan-migrasi-penyimpanan.md` Bagian 4**. Ringkasnya:
1. Ganti atau perbarui `assets/seed/mopo_catalog_jogja.json` dengan data menu card & link review hasil riset Direktur (`isDummyDataset = false`, `dataSource = "DIRECTOR_RESEARCH_V1"`, naikkan `seedVersion = 2`).
2. Saat aplikasi dibuka, `CatalogSeedManager` mendeteksi `seedVersion > catalog_seed_version`, lalu dalam 1 transaksi Room:
   - Melakukan `@Upsert` seluruh restoran, menu, dan link review baru.
   - Menghapus restoran dummy lama yang tidak direferensikan, dan melakukan **soft-archive (`is_active = 0`)** pada restoran dummy lama yang masih direferensikan oleh `favorites` atau `group_votes`.
   - Memperbarui `catalog_seed_version = 2` dan `is_dummy_catalog_active = false` di DataStore.
3. **Nol kehilangan data pengguna:** Seluruh `food_expenses`, `decision_history`, dan `user_profile` tetap 100% aman utuh tanpa perlu migrasi versi database atau menghapus database!

---

## 8. Pemetaan Lengkap Layar UI (`SCR-01` s.d. `SCR-09`) ke Penyimpanan Lokal

| Layar | Sumber Baca (`Flow` / Prefs) | Operasi Tulis (`suspend`) |
| :--- | :--- | :--- |
| `SCR-01` Setup Awal | DataStore (`app_language`, `onboarding_completed`), `UserProfileDao.getProfileOnce()` | `UserProfileDao.upsert()`, DataStore (`app_language`, `onboarding_completed = true`) |
| `SCR-02` Beranda Solo | `UserProfileDao.observeProfile()`, `FoodExpenseDao.observeTotalInRange(today)`, `RestaurantDao.observeFilteredRestaurants()`, DataStore (`use_local_gps`, `last_selected_area`, `is_dummy_catalog_active`) | `FavoriteDao.upsert/delete`, `DecisionHistoryDao.insert()`, `DecisionHistoryDao.getRestaurantIdsDecidedSince(today)` |
| `SCR-03` Detail Restoran | `RestaurantDao.observeRestaurantById()`, `MenuItemDao.observeByRestaurantId()`, `ReviewLinkDao.observeByRestaurantId()`, `FavoriteDao.observeIsFavorite()` | `FavoriteDao.upsert/delete`, `DecisionHistoryDao.insert()` |
| `SCR-04` Setup Group Poll | `RestaurantDao.getGroupPollCandidates()`, `GroupPollDao.getOngoingSession()` | `GroupPollDao.insertSession()` |
| `SCR-05` Voting Estafet | `GroupPollDao.observeSessionById()`, `RestaurantDao.getRestaurantsByIds()` | `GroupPollDao.submitVoterTurnTransaction()`, `GroupPollDao.cancelAndDeleteOngoingSession()` |
| `SCR-06` Pemenang Grup | `GroupPollDao.observeSessionById()`, `GroupPollDao.observeVoteTally()`, `RestaurantDao.getRestaurantsByIds()` | `GroupPollDao.markSessionTiePending()`, transaksi `completeSession()` + `DecisionHistoryDao.insert()` |
| `SCR-07` Pengeluaran | `UserProfileDao.observeProfile()`, `FoodExpenseDao.observeTotalInRange()`, `FoodExpenseDao.observeCategoryBreakdownInRange()`, `FoodExpenseDao.observeExpensesInRange()` | `UserProfileDao.updateBudgets()`, `FoodExpenseDao.deleteById()` |
| `SCR-08` Tambah/Edit Biaya | `FoodExpenseDao.getById()`, `RestaurantDao.searchActiveRestaurantNames()` | `FoodExpenseDao.insert()`, `FoodExpenseDao.update()`, `FoodExpenseDao.deleteById()` |
| `SCR-09` Profil & Bahasa | `UserProfileDao.observeProfile()`, `FavoriteDao.observeFavoriteRestaurants()`, `DecisionHistoryDao.observeAllWithExpenseFlag()`, DataStore (`app_language`, `use_local_gps`, `is_dummy_catalog_active`) | `UserProfileDao.upsert()`, `FavoriteDao.delete/upsert(Undo)`, `DecisionHistoryDao.deleteById/deleteAll()`, DataStore (`app_language`, `use_local_gps`) |
