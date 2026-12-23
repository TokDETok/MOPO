# Panduan Desain (Design System & Microcopy Guide) — MOPO

> **Catatan Dokumen Internal:** Panduan ini ditujukan untuk memastikan konsistensi visual, aksesibilitas, dan kesiapan implementasi **Jetpack Compose (Material 3)** pada minimum **Android 8.0 (`minSdk = 26`)** secara **100% offline-first**. Dokumen ditulis dalam Bahasa Indonesia, sedangkan **Bagian 8** memuat kamus *microcopy* antarmuka lengkap dalam **2 bahasa (English & Bahasa Indonesia)**.

---

## 1. Prinsip Desain MOPO

1. **Cepat Diputuskan (< 60 dtk Solo, < 3 mnt Grup):** Hierarki visual menonjolkan filter inti, tombol aksi utama (*Pilihkan Cepat!* & *Mulai Voting*), dan harga riil agar mengurangi *choice overload*.
2. **Jujur & Transparan:** Harga makanan ditampilkan apa adanya (*Harga Riil • Tanpa Mark-up*) dalam format integer Rupiah (`Rp 15.000`), sementara data katalog awal diberi penanda transparan **`Data Dummy Jogja`** sampai dataset riset Direktur masuk.
3. **Ramah Jempol & Aksesibel:** Seluruh tombol utama diletakkan di area bawah yang mudah dijangkau jempol, dengan area sentuh minimal **`48dp x 48dp`** dan rasio kontras teks minimum WCAG AA (**`4.5:1`**).
4. **Ringan & 100% Offline Material 3:** Memakai komponen standar Material 3, ikon vektor lokal (`Material Icons`), dan font bawaan sistem Android (`Roboto` / *Default Sans-Serif*) tanpa mengunduh gambar/font dari internet maupun memakai library pihak ketiga berbayar.

---

## 2. Palet Warna Material 3 (*Color Scheme*)

Nuansa warna utama MOPO memadukan **Terakota Hangat** (*Primary* — menggugah selera dan khas hangatnya kuliner Yogyakarta) dengan **Hijau Pandan** (*Secondary* — menyimbolkan harga riil jujur & kondisi bujet sehat) serta **Kuning Kunyit** (*Tertiary* — aksen kategori & peringatan lembut).

### A. Token Warna Utama (Mode Terang — Default & Mode Gelap — Opsional)

| Token Material 3 | Mode Terang (Light — Utama) | Mode Gelap (Dark — Opsional) | Penggunaan Utama di MOPO |
| :--- | :--- | :--- | :--- |
| `primary` | `#C84B1D` | `#FFB59C` | Tombol CTA utama (*Pilihkan Cepat*, *Simpan*, *Mulai Voting*), tab aktif |
| `onPrimary` | `#FFFFFF` | `#5E1700` | Teks & ikon di atas warna `primary` |
| `primaryContainer` | `#FFDBD0` | `#872704` | Kartu Pemenang Group Poll (`SCR-06`), badge filter aktif, FAB container |
| `onPrimaryContainer` | `#3A0B00` | `#FFDBD0` | Teks & ikon di atas `primaryContainer` |
| `secondary` | `#2E6B46` | `#96D5AA` | Badge *Harga Riil*, status bujet aman (`< 75%`), ikon lokasi/offline |
| `onSecondary` | `#FFFFFF` | `#00391C` | Teks di atas `secondary` |
| `secondaryContainer` | `#B2F1C5` | `#125230` | Latar badge *Harga Riil*, info mode offline, kartu sumber keputusan |
| `onSecondaryContainer` | `#00210E` | `#B2F1C5` | Teks di atas `secondaryContainer` |
| `tertiary` | `#8C5000` | `#FFB86B` | Aksen peringatan lembut, tombol *Tie-Breaker* / Acak |
| `onTertiary` | `#FFFFFF` | `#4A2800` | Teks di atas `tertiary` |
| `tertiaryContainer` | `#FFDCBC` | `#6A3B00` | Latar banner fallback GPS, peringatan bujet `75%–99%` |
| `onTertiaryContainer` | `#2D1600` | `#FFDCBC` | Teks di atas `tertiaryContainer` |
| `background` | `#FFFBF9` | `#1A120F` | Latar belakang utama seluruh layar |
| `onBackground` | `#201A18` | `#F0DFD9` | Teks judul dan isi utama |
| `surface` | `#FFFBF9` | `#1A120F` | Latar TopAppBar, BottomSheet, dan permukaan dasar |
| `surfaceContainerLow` | `#FAF1ED` | `#231A17` | Latar `ElevatedCard` restoran & transaksi pengeluaran |
| `surfaceVariant` | `#F4E0D8` | `#53433E` | Latar chip non-aktif, track progress bar, kotak info dummy |
| `onSurface` | `#201A18` | `#F0DFD9` | Teks primer di atas kartu/permukaan |
| `onSurfaceVariant` | `#53433E` | `#D8C2BA` | Teks sekunder (jarak, jam buka, keterangan waktu, placeholder) |
| `outline` | `#85736D` | `#A08C85` | Garis tepi `OutlinedTextField` & `OutlinedButton` |
| `outlineVariant` | `#D8C2BA` | `#53433E` | Garis pemisah (*Divider*) tipis antar item |
| `error` | `#BA1A1A` | `#FFB4AB` | Validasi error input, tombol hapus, status bujet terlampaui (`≥ 100%`) |
| `onError` | `#FFFFFF` | `#690005` | Teks di atas `error` |
| `errorContainer` | `#FFDAD6` | `#93000A` | Latar banner melebihi batas bujet & peringatan konfirmasi hapus |
| `onErrorContainer` | `#410002` | `#FFDAD6` | Teks di atas `errorContainer` |

### B. Warna Semantik Khusus MOPO (Bujet & 4 Kategori Makanan)

| Kategori / Status | Warna Latar (Light) | Warna Teks / Ikon (Light) | Paduan Non-Warna (Aksesibilitas) |
| :--- | :--- | :--- | :--- |
| **Bujet Aman (`< 75%`)** | `#E4F5E8` | `#1E5631` | Ikon centang + teks *"Bujet masih aman"* |
| **Bujet Hampir Batas (`75%–99%`)** | `#FFF3D6` | `#7A4D00` | Ikon peringatan segitiga + persentase |
| **Bujet Melebihi (`≥ 100%`)** | `#FFDAD6` | `#BA1A1A` | Ikon seru lingkaran + nominal selisih berlebih |
| **Kategori: Berkuah (*Soupy*)** | `#E0F2F1` | `#004D40` | Ikon mangkuk kuah (`RamenDining` / `SoupKitchen`) |
| **Kategori: Gorengan (*Fried*)** | `#FFF3D6` | `#6D4200` | Ikon wajan/makanan goreng (`LocalFireDepartment` / `Fastfood`) |
| **Kategori: Rebusan (*Boiled*)** | `#E4F5E8` | `#1B5E20` | Ikon panci/daun sehat (`Eco` / `RiceBowl`) |
| **Kategori: Bakaran (*Grilled*)** | `#FFE5DC` | `#8B2600` | Ikon panggangan (`OutdoorGrill`) |
| **Tag Data Dummy Sementara** | `#EDE7F6` | `#4527A0` | Label teks eksplisit *"Data Dummy"* |

---

## 3. Skala Tipografi Material 3

Menggunakan font bawaan sistem Android (`FontFamily.Default` / Roboto) agar aplikasi 100% offline, ukuran APK ringkas, dan kompatibel penuh pada `minSdk 26`.

| Skala Material 3 | Ukuran / Line Height | Bobot (*Weight*) | Contoh Pemakaian di MOPO |
| :--- | :--- | :--- | :--- |
| `headlineLarge` | `32sp` / `40sp` | Bold (`700`) | Nama pemilih pada Layar Oper Ponsel (`SCR-05A`: **"BELA"**), nominal total besar |
| `headlineMedium` | `26sp` / `32sp` | Bold (`700`) | Total pengeluaran di `SCR-07` (`Rp 42.000`), nama pemenang di `SCR-06` |
| `titleLarge` | `22sp` / `28sp` | SemiBold (`600`) | Judul layar di `TopAppBar`, nama restoran di `SCR-03` |
| `titleMedium` | `16sp` / `24sp` | SemiBold (`600`) | Nama warung di card (`SCR-02`), judul sub-bagian (*Card Menu*, *Link Review*) |
| `titleSmall` | `14sp` / `20sp` | Medium (`500`) | Nama menu di daftar detail, judul item pengeluaran di `SCR-07` |
| `bodyLarge` | `16sp` / `24sp` | Regular (`400`) | Teks isi utama, input `OutlinedTextField`, pesan dialog konfirmasi |
| `bodyMedium` | `14sp` / `20sp` | Regular (`400`) | Deskripsi singkat menu, alamat/area Jogja, keterangan mode *Pass-the-Phone* |
| `labelLarge` | `14sp` / `20sp` | SemiBold (`600`) | Teks tombol CTA (`Button`, `OutlinedButton`, `FAB`), nominal harga pada kartu |
| `labelMedium` | `12sp` / `16sp` | Medium (`500`) | Label Bottom Navigation Bar, teks `FilterChip`, badge *Harga Riil* |
| `labelSmall` | `11sp` / `16sp` | Medium (`500`) | Label sumber (`Solo`/`Grup`/`Manual`), jam transaksi, tag `Data Dummy` |

---

## 4. Sistem Jarak (*Spacing*) & Bentuk Sudut (*Shapes*)

### A. Token Jarak (Kelipatan `4dp` / `8dp`)
- **`4dp` (XS):** Jarak antar ikon kecil dan teks badge, jarak teks judul & subjudul di dalam baris padat.
- **`8dp` (S):** Jarak antar chip filter dalam `LazyRow`/`FlowRow`, jarak antar elemen di dalam card.
- **`12dp` (M):** Jarak vertikal antar kartu restoran (`SCR-02`) atau kartu item pengeluaran (`SCR-07`), *padding* dalam kartu kecil.
- **`16dp` (L):** *Horizontal screen margin* (kiri & kanan seluruh layar), *padding* standar kartu utama (`SCR-03`, `SCR-06`, `SCR-07`), jarak antar seksi form.
- **`24dp` (XL):** Pemisah antar blok utama (mis. antara Kartu Ringkasan Bujet dan Daftar Transaksi), *padding* atas/bawah Bottom Sheet.
- **`32dp` (XXL):** Ruang lega pada *Empty State* dan Layar Privasi Oper Ponsel (`SCR-05A`).

### B. Bentuk Sudut (*Corner Radius*)
- **Chip & Badge (`8dp`):** `FilterChip`, `AssistChip`, badge *Harga Riil*, tag kategori.
- **Input & Kartu Daftar (`12dp`):** `OutlinedTextField`, kartu restoran (`SCR-02`), kartu menu (`SCR-03`), kartu item pengeluaran (`SCR-07`).
- **Kartu Sorotan & Dialog (`16dp`):** Kartu Ringkasan Bujet (`SCR-07`), Kartu Pemenang (`SCR-06`), Kartu Profil Lokal (`SCR-09`), `AlertDialog`.
- **Bottom Sheet (`24dp` sudut atas):** Modal Rekomendasi Cepat (`SCR-02`), Edit Profil (`SCR-09`), Pilih Area/Kandidat.
- **Tombol Utama & Avatar (`Full / 24dp–50%`):** Pill `Button` tinggi `48dp–52dp`, `ExtendedFloatingActionButton`, avatar inisial profil lokal.

---

## 5. Panduan Komponen Jetpack Compose (Material 3)

| Komponen Material 3 | Aturan Pemakaian di MOPO |
| :--- | :--- |
| **`TopAppBar`** | Tinggi standar `64dp`, tanpa gradien berat. Gunakan ikon navigasi kembali (`ArrowBack`) pada sub-layar (`SCR-03`, `SCR-08`), atau tombol batal (`Close`) pada `SCR-05`. |
| **`NavigationBar`** | Tepat **4 tab** (`Solo`, `Grup`, `Pengeluaran`, `Profil`) pada `SCR-02`, `SCR-04`, `SCR-07`, `SCR-09`. Label **selalu tampil** (jangan hanya ikon) agar langsung dipahami pengguna baru. |
| **`Button` (Primary CTA)** | Tinggi minimum `48dp` (disarankan `52dp` untuk CTA utama seperti *Pilihkan Cepat!*, *Mulai Voting*, *Simpan Pengeluaran*). Maksimal 1 tombol *filled primary* dominan per layar. |
| **`OutlinedButton` & `TextButton`** | Untuk aksi sekunder (*Pilih Makan di Sini*, *Lihat Detail*, *Acak Lagi*, *Lewati*) dan tombol *Batal* di dialog. |
| **`ExtendedFloatingActionButton`** | Dipakai eksklusif di `SCR-07` (**"+ Catat Makan"**) agar aksi pencatatan pengeluaran selalu cepat diakses. |
| **`ElevatedCard` / `OutlinedCard`** | Kartu restoran memakai `ElevatedCard` (`elevation = 1dp`, sudut `12dp`); kartu link review dan kandidat voting memakai `OutlinedCard` dengan garis tepi `2dp primary` saat dipilih. |
| **`FilterChip` & `InputChip`** | Tinggi target sentuh minimal `48dp` (padding luar memadai). Dipakai untuk 4 kategori makanan, preset bujet, area DIY, dan daftar nama anggota grup. |
| **`SingleChoiceSegmentedButtonRow`** | Dipakai untuk pilihan 2–3 opsi eksklusif: pemilih bahasa (`B. Indonesia` | `English`) di `SCR-01`/`SCR-09` dan periode pengeluaran (`Harian` | `Mingguan` | `Bulanan`) di `SCR-07`. |
| **`OutlinedTextField`** | Selalu memiliki label jelas, *supportingText* untuk pesan validasi error (warna `error`), dan `KeyboardType.Number` khusus input nominal Rupiah (dengan prefix `"Rp "`). |
| **`LinearProgressIndicator`** | Dipakai untuk progres voting anggota (`SCR-05`) dan progres serapan bujet makan (`SCR-07`), sudut membulat (`4dp`), tinggi `8dp–10dp`. |
| **`AlertDialog`** | Wajib dipakai sebelum setiap aksi destruktif permanen: **Hapus Pengeluaran**, **Hapus Riwayat Keputusan**, **Hapus Semua Riwayat**, dan **Batalkan Sesi Group Poll**. |
| **`Snackbar`** | Untuk umpan balik ringan non-mengganggu: *"Disimpan ke Favorit"*, *"Dihapus dari Favorit — [Urungkan]"*, *"Pengeluaran berhasil dicatat"*, *"Keputusan disimpan ke Riwayat"*. |

### Daftar Ikon Lokal (Material Icons — Tanpa Aset Internet)
- Navigasi: `Restaurant` (Solo), `Groups` (Grup), `AccountBalanceWallet` (Pengeluaran), `Person` (Profil).
- Kategori: `SoupKitchen` (Berkuah), `Fastfood` / `LocalFireDepartment` (Gorengan), `RiceBowl` / `Eco` (Rebusan), `OutdoorGrill` (Bakaran), `LunchDining` (Lainnya).
- Aksi & Status: `Casino` / `Shuffle` (Acak Cerdas / Undian), `LocationOn` / `MyLocation` (Area & GPS Lokal), `Favorite` / `FavoriteBorder` (Favorit), `OpenInNew` (Link Review Eksternal), `Add` (Catat Makan), `DeleteOutline` (Hapus), `Edit` (Edit), `CloudOff` (Indikator 100% Offline), `EmojiEvents` (Pemenang Grup), `Translate` (Pengaturan Bahasa).

---

## 6. Aturan Aksesibilitas & Pemformatan Data Lokal

1. **Area Sentuh Minimum:** Semua elemen interaktif (ikon favorit, tombol hapus, chip filter, navigasi tanggal `[<]`/`[>]`) wajib memiliki area sentuh minimal **`48dp x 48dp`**.
2. **Deskripsi Konten (*Content Description*):** Setiap tombol ikon wajib menyertakan `contentDescription` yang mengikuti bahasa aktif (ID/EN).
3. **Skala Font Pengguna:** Hindari tinggi kartu tetap (*fixed height*) pada teks panjang agar tata letak tidak terpotong saat pengguna mengaktifkan *Font Scale 1.3x* di pengaturan Android.
4. **Format Mata Uang Rupiah:**
   - Seluruh angka harga dan pengeluaran disimpan di Room sebagai integer **`Long`** (satuan Rupiah penuh).
   - Format tampilan seragam di Bahasa Indonesia maupun English: pemisah ribuan titik untuk ID (`Rp 15.000`) dan koma atau titik konsisten sesuai locale (disarankan seragam `Rp 15.000` di ID dan `Rp 15,000` di EN).
5. **Format Jarak:** Jika GPS lokal aktif, tampilkan 1 angka desimal (ID: `0,6 km`, EN: `0.6 km`); jika GPS nonaktif, tampilkan label Area DIY (`UGM / Pogung`).

---

## 7. Panduan Placeholder Data Dummy Yogyakarta (Sementara)

Sebelum dataset riset final dari Direktur (Pak Richard) diterima, desain dan pengembangan awal menggunakan katalog dummy lokal (25–50 titik) yang tersebar di **7 area populer Yogyakarta/DIY**:
1. `UGM / Pogung`
2. `Gejayan`
3. `Jakal (Jl. Kaliurang)`
4. `Seturan`
5. `UMY / Kasihan`
6. `Condongcatur`
7. `Malioboro / Kota`

**Aturan Visual Data Dummy:**
- Setiap kartu/detail menampilkan penanda halus **`Data Dummy`** (dikelola melalui 1 flag konfigurasi lokal seperti `isDummyDataset = true`) agar mudah dimatikan atau diperbarui secara serempak begitu data final/riset dari Direktur masuk.
- Link review media sosial dummy mencantumkan platform (`TikTok`, `Instagram`, `YouTube`, `Google Maps`) dengan label jelas bahwa tautan adalah contoh placeholder sampai URL riset Direktur diisikan.

---

## 8. Kamus Microcopy Dwibahasa Lengkap (Bahasa Indonesia & English)

Tabel berikut menjadi sumber tunggal teks UI untuk implementasi **Pengaturan 2 Bahasa (`id` & `en`)** pada Android (`strings.xml` / `values-in`).

### A. Navigasi & Umum (*Navigation & Common*)

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `app_name` | MOPO | MOPO |
| `nav_solo` | Solo | Solo |
| `nav_group` | Grup | Group |
| `nav_expenses` | Pengeluaran | Expenses |
| `nav_profile` | Profil | Profile |
| `action_save` | Simpan | Save |
| `action_cancel` | Batal | Cancel |
| `action_delete` | Hapus | Delete |
| `action_edit` | Edit | Edit |
| `action_skip` | Lewati | Skip |
| `action_done` | Selesai | Done |
| `action_undo` | Urungkan | Undo |
| `action_reset_filter` | Reset Filter | Reset Filters |
| `badge_offline` | 100% Offline | 100% Offline |
| `badge_real_price` | Harga Riil • Tanpa Mark-up | Real Price • No Mark-up |
| `badge_dummy_data` | Data Dummy Jogja | Jogja Dummy Data |
| `label_currency_prefix` | Rp | Rp |

### B. Setup Awal Profil Lokal (`SCR-01`)

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `onboarding_title` | Bingung Mau Makan Apa di Jogja? | Not Sure What to Eat in Jogja? |
| `onboarding_subtitle` | Putuskan tempat makan cepat & catat uang makanmu — 100% offline di ponselmu. | Decide where to eat fast & track your meal spending — 100% offline on your phone. |
| `onboarding_choose_lang` | Pilih Bahasa / Choose Language | Choose Language / Pilih Bahasa |
| `onboarding_profile_section` | Profil Lokal (Hanya tersimpan di HP ini) | Local Profile (Stored on this device only) |
| `onboarding_name_label` | Nama Panggilan (Opsional) | Nickname (Optional) |
| `onboarding_name_placeholder` | Contoh: Rina | e.g., Rina |
| `onboarding_area_label` | Area Kampus / Jogja Default | Default Campus / Jogja Area |
| `onboarding_daily_budget_label` | Batas Bujet Makan Harian (Rp) | Daily Food Budget Limit (Rp) |
| `onboarding_monthly_budget_label` | Batas Bujet Makan Bulanan (Rp) | Monthly Food Budget Limit (Rp) |
| `onboarding_cta_start` | Mulai Gunakan MOPO | Start Using MOPO |
| `onboarding_privacy_note` | Tanpa login. Data tidak dikirim ke server. | No login required. Data stays on your device. |

### C. Kategori Makanan, Filter & Solo Quick Decision (`SCR-02`)

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `home_greeting` | Halo, %1$s! | Hi, %1$s! |
| `home_budget_remaining` | Sisa bujet hari ini: %1$s / %2$s | Today's remaining budget: %1$s / %2$s |
| `home_budget_exceeded` | Bujet hari ini terlampaui %1$s | Today's budget exceeded by %1$s |
| `cat_all` | Semua | All |
| `cat_soupy` | Berkuah | Soupy |
| `cat_fried` | Gorengan | Fried |
| `cat_boiled` | Rebusan | Boiled |
| `cat_grilled` | Bakaran | Grilled |
| `cat_other` | Lainnya | Other |
| `filter_category_title` | Kategori Makanan | Food Category |
| `filter_budget_title` | Anggaran Maks / Porsi | Max Budget / Meal |
| `filter_budget_all` | Semua Bujet | Any Budget |
| `filter_budget_custom` | Atur Sendiri | Custom |
| `filter_sort_nearest_gps` | Terdekat (GPS Lokal) | Nearest (Local GPS) |
| `filter_sort_cheapest` | Harga Termurah | Lowest Price |
| `area_all_diy` | Semua DIY | All Yogyakarta |
| `btn_quick_pick` | Pilihkan Cepat! (Acak Cerdas) | Quick Pick! (Smart Random) |
| `btn_quick_pick_sub` | Sesuai filter aktif • < 60 detik | Matches active filters • < 60s |
| `quick_pick_sheet_title` | Rekomendasi Cepat Untukmu! | Quick Recommendation for You! |
| `btn_reroll` | Acak Lagi | Pick Again |
| `btn_view_detail` | Lihat Detail | View Details |
| `btn_pick_and_log` | Pilih Ini & Catat Pengeluaran | Pick & Log Expense |
| `home_result_count` | Rekomendasi Jogja (%1$d tempat) | Jogja Picks (%1$d spots) |
| `home_review_count` | %1$d Review Sosmed | %1$d Social Reviews |
| `home_gps_fallback_banner` | GPS tidak aktif. Menampilkan tempat di area %1$s. | GPS is off. Showing spots around %1$s. |
| `home_change_area` | Ganti Area | Change Area |
| `empty_home_title` | Belum ada tempat cocok dengan filtermu | No spots match your current filters |
| `empty_home_desc` | Coba naikkan batas bujet atau pilih area Jogja lain. | Try raising your budget limit or choosing another Jogja area. |
| `btn_increase_budget` | Naikkan Bujet +Rp 10rb | Raise Budget +Rp 10k |

### D. Detail Restoran, Card Menu Dummy & Link Review (`SCR-03`)

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `detail_title` | Detail Tempat Makan | Eatery Details |
| `detail_open_hours` | Buka: %1$s | Open: %1$s |
| `detail_price_range` | Kisaran: %1$s – %2$s / orang | Range: %1$s – %2$s / person |
| `detail_menu_section` | Card Pilihan Menu Makanan (Data Dummy) | Food Menu Choice Cards (Dummy Data) |
| `detail_menu_hint` | Ketuk menu untuk otomatis isi harga saat catat pengeluaran | Tap menu items to auto-fill your expense amount |
| `detail_menu_signature` | Unggulan | Signature |
| `detail_review_section` | Link Review Media Sosial (Data Dummy) | Social Media Review Links (Dummy Data) |
| `detail_review_hint` | Membuka browser atau aplikasi bawaan perangkat | Opens your device's browser or external app |
| `btn_pick_place` | Pilih Makan di Sini | Pick This Place |
| `btn_pick_log_short` | Pilih & Catat Rp | Pick & Log Expense |
| `btn_pick_log_amount` | Catat %1$s | Log %1$s |
| `empty_detail_menu` | Detail menu belum tersedia (menggunakan kisaran harga). | Menu cards not available yet (using price range). |
| `empty_detail_review` | Belum ada link review media sosial untuk tempat ini. | No social media review links yet for this spot. |
| `snack_decision_saved` | Keputusan disimpan ke Riwayat! | Decision saved to History! |
| `snack_no_browser` | Tidak ditemukan aplikasi browser di perangkat ini. | No browser app found on this device. |
| `snack_dummy_link_invalid` | Link review ini masih berupa placeholder dummy. | This review link is still a dummy placeholder. |

### E. Local Group Poll — Pass-the-Phone Mode (`SCR-04`, `SCR-05`, `SCR-06`)

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `group_setup_title` | Group Poll (Estafet 1 Ponsel) | Group Poll (Pass-the-Phone) |
| `group_history_shortcut` | Riwayat Grup | Group History |
| `group_offline_info` | Tanpa internet! Tiap teman vote bergantian di 1 HP ini. Selesai < 3 menit. | No internet needed! Friends vote taking turns on 1 phone. Done in < 3 min. |
| `group_session_name_label` | Nama Sesi / Acara (Opsional) | Session / Event Name (Optional) |
| `group_session_placeholder` | Contoh: Makan Siang Panitia | e.g., Committee Lunch |
| `group_members_label` | Anggota Grup (%1$d orang • min 2, maks 12) | Group Members (%1$d people • min 2, max 12) |
| `group_member_placeholder` | Ketik nama teman... | Enter friend's name... |
| `group_btn_add_member` | + Tambah | + Add |
| `group_quick_add_members` | + Tambah 4 Peserta Default | + Add 4 Default Members |
| `group_budget_label` | Batas Bujet Grup per Orang | Group Max Budget per Person |
| `group_area_label` | Area Yogyakarta yang Disepakati | Agreed Yogyakarta Area |
| `group_category_label` | Kategori yang Ikut Voting | Categories Included in Poll |
| `group_candidates_summary` | Kandidat Polling: %1$d tempat cocok | Poll Candidates: %1$d matching spots |
| `group_btn_edit_candidates` | Ubah Pilihan | Customize |
| `group_btn_start` | Mulai Voting Bergilir (%1$d Anggota) | Start Pass-the-Phone Poll (%1$d Members) |
| `group_handoff_progress` | Voting Grup: %1$d dari %2$d | Group Poll: %1$d of %2$d |
| `group_handoff_instruction` | Oper ponsel sekarang ke: | Pass the phone now to: |
| `group_handoff_privacy` | Suara anggota sebelumnya sudah disimpan dan disembunyikan agar adil. | Previous votes are saved and hidden to keep voting fair. |
| `group_handoff_cta` | Saya %1$s, Mulai Vote | I'm %1$s, Start Voting |
| `group_vote_turn_title` | Giliran: %1$s (%2$d/%3$d) | Turn: %1$s (%2$d/%3$d) |
| `group_vote_instruction` | Pilih 1 sampai 2 tempat yang kamu setujui: | Pick 1 to 2 spots you'd love to eat at: |
| `group_vote_surprise` | Terserah / Pilihkan Acak | Any / Surprise Me |
| `group_vote_selected_count` | Dipilih: %1$d/2 | Selected: %1$d/2 |
| `group_vote_submit_next` | Kirim Suara & Oper ke %1$s | Submit Vote & Pass to %1$s |
| `group_vote_submit_finish` | Kirim Suara & Lihat Pemenang | Submit Vote & See Winner |
| `group_winner_title` | Hasil Group Poll | Group Poll Result |
| `group_winner_banner` | PEMENANG VOTING GRUP! | GROUP POLL WINNER! |
| `group_winner_votes` | %1$d dari %2$d anggota menyetujui (%3$d%%) | %1$d of %2$d members agreed (%3$d%%) |
| `group_winner_saved_note` | Otomatis tersimpan ke Riwayat | Automatically saved to History |
| `group_tie_title` | HASIL SERI! (%1$d tempat mendapat %2$d suara) | IT'S A TIE! (%1$d spots got %2$d votes) |
| `group_tie_btn_spin` | Putar Undian Penentu (Adil & Acak) | Break Tie Randomly (Fair Draw) |
| `group_tie_hint` | atau ketuk salah satu tempat di atas untuk memilih manual | or tap any tied spot above to pick manually |
| `group_ranking_title` | Perolehan Suara Lainnya | Full Vote Breakdown |
| `group_cta_log_my_expense` | Catat Pengeluaran Saya di Sini | Log My Expense Here |
| `group_cta_view_detail` | Lihat Detail & Link Review | View Details & Reviews |
| `group_cta_new_poll` | Poll Baru | New Poll |

### F. Pencatatan & Penghitungan Pengeluaran Makan (`SCR-07`, `SCR-08`)

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `expense_title` | Pengeluaran Makan | Food Expenses |
| `expense_edit_budget` | Ubah Bujet | Edit Budget |
| `period_daily` | Harian | Daily |
| `period_weekly` | Mingguan | Weekly |
| `period_monthly` | Bulanan | Monthly |
| `expense_total_daily` | Total Pengeluaran Hari Ini | Today's Total Spending |
| `expense_total_weekly` | Total Pengeluaran Minggu Ini | This Week's Total Spending |
| `expense_total_monthly` | Total Pengeluaran Bulan Ini | This Month's Total Spending |
| `expense_budget_limit` | Batas: %1$s | Limit: %1$s |
| `expense_budget_left` | Sisa: %1$s | Left: %1$s |
| `expense_status_safe` | Bujet makanmu masih aman | Your food budget is on track |
| `expense_status_warning` | Hampir mencapai batas bujet! | Almost at your budget limit! |
| `expense_status_over` | Melebihi batas bujet sebesar %1$s! | Over budget by %1$s! |
| `expense_category_breakdown` | Ringkasan per Kategori | Spending by Category |
| `expense_list_title` | Riwayat Makan (%1$d transaksi) | Meal History (%1$d entries) |
| `expense_fab_add` | Catat Makan | Log Meal |
| `expense_source_solo` | Solo | Solo |
| `expense_source_group` | Grup | Group |
| `expense_source_manual` | Manual | Manual |
| `expense_form_add_title` | Catat Pengeluaran Makan | Log Food Expense |
| `expense_form_edit_title` | Edit Pengeluaran | Edit Expense |
| `expense_form_amount_label` | Harga yang Dibayar (Wajib) | Amount Paid (Required) |
| `expense_form_food_label` | Nama Makanan (Wajib) | Meal / Food Name (Required) |
| `expense_form_place_label` | Nama Tempat Makan (Opsional) | Eatery / Place Name (Optional) |
| `expense_form_category_label` | Kategori Makanan | Food Category |
| `expense_form_datetime_label` | Tanggal & Waktu Makan | Meal Date & Time |
| `expense_form_notes_label` | Catatan Tambahan (Opsional) | Additional Notes (Optional) |
| `expense_form_btn_save` | Simpan Pengeluaran | Save Expense |
| `expense_form_btn_update` | Simpan Perubahan | Save Changes |
| `empty_expense_title` | Belum ada pengeluaran makan tercatat | No food expenses logged yet |
| `empty_expense_desc` | Catat setiap makananmu agar uang saku tetap terkontrol! | Log every meal so your pocket money stays under control! |
| `empty_expense_cta` | + Catat Makan Pertama | + Log Your First Meal |
| `snack_expense_saved` | Pengeluaran berhasil dicatat! | Expense saved successfully! |
| `snack_expense_updated` | Perubahan pengeluaran disimpan. | Expense updated. |
| `snack_expense_deleted` | Catatan pengeluaran dihapus. | Expense entry deleted. |

### G. Profil Lokal, Favorit, Riwayat & Pengaturan Bahasa (`SCR-09`)

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `profile_title` | Profil & Pengaturan Lokal | Local Profile & Settings |
| `profile_offline_badge` | 100% Offline • Data Tersimpan Lokal | 100% Offline • Stored Locally |
| `profile_btn_edit` | Edit Profil | Edit Profile |
| `profile_edit_sheet_title` | Edit Profil & Preferensi Lokal | Edit Local Profile & Preferences |
| `profile_gps_toggle` | Gunakan GPS Lokal jika tersedia | Use Local GPS when available |
| `profile_lang_section` | Pengaturan Bahasa / App Language | App Language / Pengaturan Bahasa |
| `profile_tab_favorites` | Favorit (%1$d) | Favorites (%1$d) |
| `profile_tab_history` | Riwayat Keputusan | Decision History |
| `profile_history_clear_all` | Hapus Semua | Clear All |
| `profile_history_log_cta` | + Catat Pengeluaran | + Log Expense |
| `profile_history_logged` | Sudah dicatat ✓ | Expense logged ✓ |
| `empty_favorites_title` | Belum ada tempat makan favorit | No favorite spots yet |
| `empty_favorites_desc` | Ketuk ikon hati pada tempat makan untuk menyimpannya di sini. | Tap the heart icon on any eatery to save it here. |
| `empty_favorites_cta` | Jelajahi Tempat Makan | Explore Eateries |
| `empty_history_title` | Belum ada riwayat keputusan makan | No meal decision history yet |
| `empty_history_desc` | Coba Solo Quick Decision atau Group Poll untuk mulai. | Try Solo Quick Decision or Group Poll to get started. |
| `snack_fav_added` | Disimpan ke Favorit | Saved to Favorites |
| `snack_fav_removed` | Dihapus dari Favorit | Removed from Favorites |
| `snack_profile_saved` | Profil lokal diperbarui | Local profile updated |
| `footer_app_info` | MOPO v1.0 (Offline MVP) • Katalog Jogja menggunakan Data Dummy sementara. | MOPO v1.0 (Offline MVP) • Jogja catalog currently uses temporary Dummy Data. |

### H. Pesan Validasi Error & Dialog Konfirmasi Hapus / Batal

| Kunci (*String Key*) | Bahasa Indonesia (`id`) | English (`en`) |
| :--- | :--- | :--- |
| `err_budget_min` | Masukkan batas bujet minimal Rp 5.000. | Enter a budget limit of at least Rp 5,000. |
| `err_monthly_less_daily` | Bujet bulanan sebaiknya tidak lebih kecil dari bujet harian. | Monthly budget should not be lower than daily budget. |
| `err_amount_required` | Masukkan nominal harga lebih dari Rp 0. | Enter an amount greater than Rp 0. |
| `err_amount_too_large` | Nominal terlalu besar, periksa kembali angka Rupiah. | Amount is too large, please double-check the Rupiah figure. |
| `err_food_name_required` | Nama makanan wajib diisi (contoh: Soto Ayam). | Meal name is required (e.g., Chicken Soto). |
| `err_profile_name_empty` | Nama panggilan minimal 1 karakter. | Nickname must be at least 1 character. |
| `err_group_min_members` | Tambahkan minimal 2 anggota untuk memulai Group Poll. | Add at least 2 members to start a Group Poll. |
| `err_group_max_members` | Maksimal 12 anggota per sesi Group Poll. | Maximum 12 members per Group Poll session. |
| `err_group_duplicate_name` | Nama anggota sudah ada, tambahkan pembeda. | Member name already exists, please differentiate it. |
| `err_group_min_candidates` | Minimal 2 tempat cocok diperlukan. Longgarkan bujet atau area. | At least 2 matching spots are needed. Relax budget or area filters. |
| `err_group_pick_at_least_one` | Pilih minimal 1 tempat atau ketuk 'Terserah / Pilihkan Acak'. | Select at least 1 spot or tap 'Any / Surprise Me'. |
| `err_group_max_two_picks` | Maksimal 2 pilihan per anggota. | Maximum 2 choices per member. |
| `dialog_cancel_poll_title` | Batalkan Sesi Group Poll? | Cancel Group Poll Session? |
| `dialog_cancel_poll_msg` | Suara yang sudah masuk pada sesi ini tidak akan disimpan. | Votes entered in this session will not be saved. |
| `dialog_cancel_poll_confirm` | Ya, Batalkan | Yes, Cancel |
| `dialog_cancel_poll_dismiss` | Lanjut Voting | Keep Voting |
| `dialog_delete_expense_title` | Hapus Catatan Pengeluaran? | Delete Expense Entry? |
| `dialog_delete_expense_msg` | "%1$s — %2$s" akan dihapus permanen dari riwayat lokal. | "%1$s — %2$s" will be permanently deleted from local history. |
| `dialog_delete_history_title` | Hapus Riwayat Keputusan? | Delete Decision History? |
| `dialog_delete_history_msg` | Riwayat ini akan dihapus. Catatan pengeluaranmu tidak ikut terhapus. | This history item will be deleted. Your saved expenses remain safe. |
| `dialog_clear_history_title` | Hapus Semua Riwayat Keputusan? | Clear All Decision History? |
| `dialog_clear_history_msg` | Seluruh riwayat keputusan Solo & Grup akan dihapus permanen. Catatan pengeluaranmu tetap aman. | All Solo & Group decision history will be permanently cleared. Your saved expenses remain safe. |
| `dialog_confirm_delete` | Ya, Hapus | Yes, Delete |
