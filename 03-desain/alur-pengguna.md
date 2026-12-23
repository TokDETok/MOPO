# Alur Pengguna (User Flow) — MOPO

> **Catatan Dokumen Internal:** Dokumen ini disusun dalam **Bahasa Indonesia** sebagai acuan kerja tim PT Sentat Sentut pada **Tahap 3 (Desain)**. Antarmuka aplikasi MOPO sendiri mendukung **2 bahasa (English & Bahasa Indonesia)** yang dapat diganti langsung di dalam aplikasi.
>
> **Status Data Katalog:** Seluruh contoh tempat makan, card pilihan menu, dan link review media sosial Yogyakarta dalam dokumen desain ini bersifat **DATA DUMMY / PLACEHOLDER** sementara sambil menunggu hasil riset dataset dari Direktur (Pak Richard).

---

## 1. Ringkasan Konteks & Batasan Desain

- **Nama Aplikasi:** MOPO (Aplikasi Pembuat Keputusan Tempat Makan & Pencatat Pengeluaran Makan Pribadi — Area Yogyakarta / DIY)
- **Klien:** Bapak Andik Budi Cahyo — PT. Web-based Development
- **Standar Teknologi:** Kotlin, Jetpack Compose (**Material 3**), MVVM, **Room Database** (+ DataStore Preferences untuk pengaturan ringan seperti bahasa & area default), minimum **Android 8.0 (`minSdk = 26`)**.
- **Arsitektur Wajib (Opsi A — 100% Offline-First):**
  - **Tanpa** login akun server, **tanpa** Firebase (Auth/Firestore/Analytics), **tanpa** backend/cloud sync, **tanpa** API eksternal berbayar (seperti Google Maps/Places API).
  - **Jarak/Terdekat:** Menggunakan koordinat GPS lokal perangkat (via Android `LocationManager` secara opsional) yang dihitung secara lokal terhadap koordinat katalog Room (rumus jarak Haversine), dengan *fallback* penuh ke **pilihan area kampus/populer DIY** jika izin GPS ditolak atau GPS nonaktif.
  - **Link Review Media Sosial (Dummy):** Dibuka secara eksternal melalui `Intent.ACTION_VIEW` menuju browser/aplikasi bawaan perangkat. Aplikasi MOPO sendiri tidak melakukan panggilan API jaringan apa pun.

---

## 2. Daftar Persona / Pengguna Utama

| No | Segmen Pengguna | Masalah Utama | Tujuan di MOPO | Target Kecepatan |
| :--- | :--- | :--- | :--- | :--- |
| 1 | **Mahasiswa Yogyakarta** *(Area UGM/Pogung, Gejayan, Jakal, Seturan, UMY, dll.)* | Uang saku harian/bulanan terbatas; jeda kuliah sempit (30–60 menit); harga aplikasi pesan-antar membengkak karena ongkir & biaya layanan; kesulitan memantau total uang makan. | Menemukan warung/resto terdekat sesuai kategori & uang saku dengan **harga riil tanpa mark-up**, lalu langsung mencatat nominal pengeluaran makan hari itu. | Keputusan solo **< 60 detik**; catat pengeluaran **< 15 detik**. |
| 2 | **Kelompok Pertemanan & Kepanitiaan** *(2–12 orang di 1 lokasi)* | Sering berdebat 15–30 menit soal tempat makan bersama yang cocok dengan selera dan kantong semua anggota. | Melakukan voting cepat di **1 ponsel bergantian (*Pass-the-Phone*)** tanpa perlu kuota/sinyal/daftar akun, menghasilkan 1 pemenang adil. | Konsensus grup **< 3 menit**. |
| 3 | **Pencinta Kuliner Bimbang (*Indecisive Food Lovers*)** | Mengalami *choice overload* saat melihat daftar tempat makan yang terlalu banyak, akhirnya menunda makan atau kembali ke tempat yang sama terus-menerus. | Menyaring selera olahan (**Berkuah, Gorengan, Rebusan, Bakaran**), memakai tombol **Acak Cerdas**, mengecek referensi menu & link review sosmed, dan menyimpan favorit. | Keputusan solo **< 60 detik**. |

---

## 3. Arsitektur Navigasi & Inventaris Layar (*Screen Inventory*)

MOPO menggunakan **9 layar utama (`SCR-01` s.d. `SCR-09`)** dengan navigasi **Bottom Navigation Bar (4 Tab)** untuk akses cepat satu jempol pada layar utama (`SCR-02`, `SCR-04`, `SCR-07`, `SCR-09`).

| ID Layar | Nama Layar (ID / EN) | Tab / Lokasi | Modul MVP | Fungsi Utama | Tabel Room / Lokal Terkait |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `SCR-01` | **Setup Awal Profil Lokal & Bahasa** / *Local Profile & Language Setup* | Muncul 1x saat pertama buka | (d) Profil Lokal, (e) 2 Bahasa | Pilih bahasa (ID/EN), nama panggilan lokal, area kampus DIY default, dan batas bujet makan awal (bisa dilewati). | `user_profile`, DataStore (`language`, `default_area`) |
| `SCR-02` | **Beranda & Solo Quick Decision** / *Home & Solo Quick Decision* | **Tab 1: Solo** *(BottomBar)* | (a) Solo Quick Decision | Filter kategori (Berkuah, Gorengan, Rebusan, Bakaran), filter anggaran presisi, filter terdekat (GPS lokal / area DIY), tombol **Acak Cerdas (< 60 dtk)**, & daftar card tempat makan/menu dummy Jogja. | `restaurants`, `menu_items`, `favorites`, `food_expenses` (ringkasan sisa bujet hari ini) |
| `SCR-03` | **Detail Restoran, Menu & Review** / *Restaurant Detail, Menu & Reviews* | Sub-layar dari `SCR-02`, `SCR-06`, `SCR-09` | (a) Solo Quick Decision, (d) Favorit | Detail harga riil tanpa mark-up, daftar **card menu dummy**, **link review media sosial dummy** (buka browser eksternal), simpan favorit, konfirmasi pilih makan, & tombol cepat **Catat Pengeluaran**. | `restaurants`, `menu_items`, `review_links`, `favorites`, `decision_history` |
| `SCR-04` | **Persiapan Local Group Poll** / *Group Poll Setup* | **Tab 2: Grup** *(BottomBar)* | (b) Local Group Poll | Mengatur sesi *Pass-the-Phone* di 1 ponsel: nama sesi, daftar nama anggota (2–12 orang), batas bujet grup per orang, area DIY, dan kategori/kandidat tempat makan. | `restaurants`, `group_sessions` |
| `SCR-05` | **Voting Bergilir (Pass-the-Phone)** / *Pass-the-Phone Voting Turn* | Sub-layar dari `SCR-04` *(BottomBar disembunyikan)* | (b) Local Group Poll | Alur estafet 1 ponsel dengan layar privasi **"Oper ponsel ke [Nama]"** dilanjutkan pemilihan suara cepat (1–2 kandidat cocok atau "Terserah/Acak") per anggota. | `group_sessions`, `group_votes`, `restaurants` |
| `SCR-06` | **Hasil Pemenang Group Poll** / *Group Poll Winner* | Sub-layar dari `SCR-05` | (b) Local Group Poll, (c) Pengeluaran | Menampilkan 1 tempat pemenang, persentase suara, mekanisme **Tie-Breaker** (undi adil jika seri), peringkat kandidat, simpan otomatis ke riwayat, & tombol cepat **Catat Pengeluaran Saya**. | `group_sessions`, `group_votes`, `decision_history` |
| `SCR-07` | **Ringkasan & Riwayat Pengeluaran Makan** / *Food Expense Tracker* | **Tab 3: Pengeluaran** *(BottomBar)* | (c) Pencatatan Pengeluaran (Wajib MVP) | Rekap pengeluaran **Harian / Mingguan / Bulanan** dibanding batas bujet pribadi (progress bar warna adaptif), ringkasan per kategori, daftar transaksi makan (Rupiah `Long`), edit & hapus dengan konfirmasi. | `food_expenses`, `user_profile` |
| `SCR-08` | **Tambah / Edit Pengeluaran Makan** / *Add / Edit Food Expense* | Sub-layar dari `SCR-07`, `SCR-03`, `SCR-06`, `SCR-09` | (c) Pencatatan Pengeluaran (Wajib MVP) | Form cepat (< 15 dtk) untuk input/ubah harga beli (`Long` Rupiah), nama menu/tempat (*pre-filled* bila dari Solo/Grup), kategori, tanggal/jam, dan catatan; dilengkapi tombol hapus (mode edit). | `food_expenses`, `restaurants` (saran otomatis lokal) |
| `SCR-09` | **Profil Lokal, Favorit, Riwayat & Bahasa** / *Local Profile, Favorites, History & Settings* | **Tab 4: Profil** *(BottomBar)* | (d) Profil Lokal, Favorit & Riwayat, (e) 2 Bahasa | Info profil lokal (tanpa login server), pengaturan ganti bahasa **ID ↔ EN** instan, pengaturan area DIY & batas bujet, sub-tab daftar **Favorit** & **Riwayat Keputusan (Solo/Grup)**. | `user_profile`, `favorites`, `decision_history`, DataStore |

---

## 4. Peta Navigasi Global Aplikasi

```mermaid
flowchart TD
    START(["Buka Aplikasi MOPO"]) --> CHECK{"Profil lokal sudah ada di Room?"}
    CHECK -- "Belum (Pertama kali)" --> SCR01["SCR-01: Setup Profil Lokal & Bahasa"]
    SCR01 -- "Simpan / Lewati" --> SCR02
    CHECK -- "Sudah ada" --> SCR02

    subgraph MAIN["Navigasi Utama (Bottom Navigation Bar - 4 Tab)"]
        SCR02["SCR-02: Beranda & Solo Quick Decision"]
        SCR04["SCR-04: Setup Local Group Poll"]
        SCR07["SCR-07: Pengeluaran Makan Pribadi"]
        SCR09["SCR-09: Profil Lokal, Favorit, Riwayat & Bahasa"]
    end

    SCR02 <--> SCR04
    SCR04 <--> SCR07
    SCR07 <--> SCR09
    SCR02 <--> SCR07
    SCR02 <--> SCR09
    SCR04 <--> SCR09

    SCR02 -- "Klik Card / Hasil Acak Cerdas" --> SCR03["SCR-03: Detail Restoran, Menu & Review Dummy"]
    SCR03 -- "Buka Link Review Sosmed" --> BROWSER(["Browser / Aplikasi Bawaan Perangkat (Eksternal)"])
    SCR03 -- "Pilih & Catat Pengeluaran" --> SCR08["SCR-08: Tambah / Edit Pengeluaran"]

    SCR04 -- "Mulai Voting Estafet" --> SCR05["SCR-05: Voting Pass-the-Phone"]
    SCR05 -- "Semua Anggota Selesai Vote" --> SCR06["SCR-06: Pemenang Group Poll"]
    SCR06 -- "Lihat Detail & Review" --> SCR03
    SCR06 -- "Catat Pengeluaran Saya" --> SCR08

    SCR07 -- "FAB Tambah / Klik Item" --> SCR08
    SCR08 -- "Simpan / Hapus" --> SCR07

    SCR09 -- "Klik Favorit / Riwayat" --> SCR03
    SCR09 -- "Catat Pengeluaran dari Riwayat" --> SCR08
```

---

## 5. Detail Alur Pengguna per Tugas Utama (*Happy Path* & *Error/Cancel Path*)

### Alur 1: Peluncuran Pertama & Setup Profil Lokal (`SCR-01` → `SCR-02`)

**Tujuan:** Menyiapkan bahasa, area kampus Yogyakarta, dan target bujet makan secara lokal dalam 15–20 detik tanpa registrasi/login online.

```mermaid
flowchart TD
    A["Buka MOPO Pertama Kali"] --> B["SCR-01: Setup Profil Lokal & Bahasa"]
    B --> C["Pilih Bahasa: Bahasa Indonesia / English (Label langsung berubah)"]
    C --> D{"Pengguna isi form atau pilih Lewati?"}
    D -- "Isi Form" --> E["Isi Nama Panggilan, Area Jogja Default, Bujet Harian & Bulanan"]
    E --> F{"Validasi Input Bujet"}
    F -- "Bujet <= 0 atau tidak valid" --> G["Tampil pesan error inline di bawah TextField"]
    G --> E
    F -- "Valid" --> H["Simpan ke Room (user_profile) & DataStore (language)"]
    D -- "Klik Lewati / Mulai Cepat" --> I["Simpan profil default lokal (Nama: Pengguna MOPO, Area: Semua DIY, Bujet Harian Rp 50.000)"]
    H --> J["Masuk ke SCR-02: Beranda Solo"]
    I --> J
```

**Catatan Jalur Error / Batal:**
- Jika pengguna memasukkan angka bujet `0` atau huruf/simbol, input disaring hanya angka (`KeyboardType.Number`) dan tampil pesan validasi jelas di bawah kolom.
- Pengguna tidak terjebak di onboarding; tombol **"Lewati"** selalu tersedia di kanan atas dan nilai bawaan tetap bisa diubah nanti di `SCR-09`.

---

### Alur 2: Solo Quick Decision (< 60 Detik), Detail Restoran & Link Review Dummy (`SCR-02` → `SCR-03`)

**Tujuan:** Membantu pengguna solo menentukan tempat makan berdasarkan kategori, bujet presisi, dan jarak/area Jogja dalam **< 60 detik** (target: 3–4 ketukan).

```mermaid
flowchart TD
    A["SCR-02: Beranda Solo"] --> B["Pilih Filter (Opsional): Kategori (Berkuah/Gorengan/Rebusan/Bakaran), Maks Bujet, Area DIY / GPS Lokal"]
    B --> C{"Apakah pengguna memilih mode 'Terdekat (GPS Lokal)'?"}
    C -- "Ya" --> D{"Izin lokasi & GPS aktif?"}
    D -- "Ya" --> E["Hitung jarak lokal (Haversine) terhadap koordinat Room"]
    D -- "Ditolak / GPS Mati" --> F["Tampil banner ramah + fallback otomatis ke filter Area Kampus DIY (Pogung/UGM, Gejayan, Jakal, Seturan, UMY)"]
    C -- "Tidak (Pilih Area DIY)" --> G["Filter katalog Room sesuai area terpilih"]
    E --> H{"Ada tempat makan cocok di katalog?"}
    F --> H
    G --> H
    H -- "0 Hasil (Empty State)" --> I["Tampil Empty State: Tidak ada warung cocok + tombol 'Reset Filter' / 'Naikkan Bujet +Rp 10rb'"]
    I --> B
    H -- ">= 1 Hasil" --> J{"Cara memilih?"}
    J -- "Klik 'Pilihkan Cepat! (Acak Cerdas)'" --> K["Bottom Sheet Rekomendasi Cepat tampil 1 pilihan teratas (hindari tempat yang dipilih hari ini)"]
    K --> L{"Keputusan di Bottom Sheet?"}
    L -- "Acak Lagi" --> K
    L -- "Lihat Detail" --> M["SCR-03: Detail Restoran, Card Menu & Link Review Dummy"]
    L -- "Pilih Ini!" --> N["Simpan ke decision_history (Solo) + Snackbar tawarkan 'Catat Pengeluaran'"]
    J -- "Klik langsung salah satu Card Restoran" --> M
    M --> O{"Aksi di SCR-03?"}
    O -- "Klik Link Review Sosmed (Dummy)" --> P["Intent.ACTION_VIEW buka browser/app perangkat (MOPO tidak panggil API)"]
    P --> Q{"Perangkat punya browser / offline?"}
    Q -- "Tidak ada app browser" --> R["Tampil Snackbar: 'Tidak ditemukan browser di perangkat ini'"]
    Q -- "Browser terbuka" --> M
    O -- "Klik Ikon Hati" --> S["Toggle simpan/hapus di Room (favorites)"]
    O -- "Klik 'Pilih Makan di Sini'" --> N
    O -- "Klik 'Pilih & Catat Pengeluaran' (atau klik 1 Menu Dummy lalu Catat)" --> T["Simpan decision_history -> Buka SCR-08 (Nama & Harga otomatis terisi)"]
```

**Estimasi Waktu Happy Path Solo (< 60 detik):**
1. Ketukan 1 (detik 0–5): Pilih kategori `Berkuah`.
2. Ketukan 2 (detik 5–12): Pilih bujet `≤ Rp 20rb` & area `UGM / Pogung`.
3. Ketukan 3 (detik 12–25): Klik **"Pilihkan Cepat!"** (atau pilih 1 card rekomendasi teratas).
4. Ketukan 4 (detik 25–45): Cek harga menu di `SCR-03` → klik **"Pilih & Catat Pengeluaran"** atau **"Pilih Makan di Sini"**.
Total waktu nyata: **~25–45 detik (< 60 detik)**.

---

### Alur 3: Local Group Poll — *Pass-the-Phone Mode* (< 3 Menit) (`SCR-04` → `SCR-05` → `SCR-06`)

**Tujuan:** Mencapai kesepakatan 1 tempat makan untuk 2–12 orang memakai 1 perangkat secara offline tanpa debat panjang.

```mermaid
flowchart TD
    A["SCR-04: Setup Local Group Poll"] --> B["Isi Nama Sesi (opsional), Tambah Anggota (min 2, maks 12), Batas Bujet Grup, Area DIY, & Kategori"]
    B --> C{"Validasi Setup Sesi"}
    C -- "Anggota < 2 / Nama kosong" --> D["Error inline: 'Tambahkan minimal 2 anggota untuk memulai voting'"]
    D --> B
    C -- "Kandidat cocok < 2 tempat" --> E["Banner peringatan: 'Kandidat kurang dari 2 tempat. Longgarkan bujet atau pilih Semua Area'"]
    E --> B
    C -- "Valid (>= 2 anggota & >= 2 kandidat)" --> F["Buat record group_sessions (status: ONGOING) -> Masuk SCR-05"]

    F --> G["SCR-05A: Layar Oper Ponsel — 'Oper ponsel ke: [Nama Anggota X]' (Privasi terjaga)"]
    G --> H{"Aksi?"}
    H -- "Klik Batal (X)" --> I["Dialog Konfirmasi: 'Batalkan sesi voting grup?'"]
    I -- "Ya, Batalkan" --> A
    I -- "Lanjut Voting" --> G
    H -- "Klik 'Saya [Nama], Mulai Vote'" --> J["SCR-05B: Kartu Voting Anggota (Pilih 1-2 tempat cocok atau klik 'Terserah / Acak')"]
    J --> K{"Minimal 1 pilihan dipilih?"}
    K -- "Belum dipilih" --> L["Tombol Kirim nonaktif + helper teks: 'Pilih minimal 1 tempat atau klik Terserah'"]
    L --> J
    K -- "Sudah dipilih -> Klik Kirim Suara" --> M["Simpan suara ke group_votes"]
    M --> N{"Masih ada anggota berikutnya?"}
    N -- "Ya (Anggota X+1)" --> G
    N -- "Tidak (Semua sudah vote)" --> O["Hitung total suara di lokal -> Masuk SCR-06"]

    O --> P{"Ada hasil seri di peringkat 1?"}
    P -- "Tidak (1 Pemenang Jelas)" --> Q["SCR-06: Tampilkan Pemenang + Persentase Suara + Peringkat Lain"]
    P -- "Ya (Seri >= 2 tempat)" --> R["SCR-06 (Mode Seri): Tampilkan daftar kandidat seri + tombol 'Putar Undian Adil (Acak)' / 'Pilih Manual oleh Host'"]
    R --> Q

    Q --> S["Simpan otomatis pemenang ke group_sessions (COMPLETED) & decision_history (mode: GROUP)"]
    S --> T{"Aksi Lanjutan?"}
    T -- "Lihat Detail & Link Review" --> U["SCR-03: Detail Restoran"]
    T -- "Catat Pengeluaran Saya" --> V["SCR-08: Form Pengeluaran (pre-filled nama resto & estimasi harga)"]
    T -- "Selesai / Buat Sesi Baru" --> A
```

**Estimasi Waktu Happy Path Group Poll (< 3 menit untuk 4–5 orang):**
1. Setup sesi di `SCR-04` (tambah 4 nama + pilih bujet `≤ Rp 25rb` + area `Gejayan`): **~30 detik**.
2. Voting bergilir 4 anggota di `SCR-05` (@ ~20 detik/orang: terima HP → tap 1–2 kartu → kirim): **~80 detik**.
3. Lihat hasil pemenang (termasuk 1 klik undian bila seri) di `SCR-06`: **~15 detik**.
Total waktu nyata: **~2 menit 5 detik (< 3 menit)**.

---

### Alur 4: Pencatatan, Edit, Hapus & Pemantauan Pengeluaran Makan (`SCR-07` ↔ `SCR-08`)

**Tujuan:** Memudahkan pengguna mencatat setiap transaksi makan (manual maupun *1-tap* dari keputusan Solo/Grup) dan langsung melihat dampak terhadap batas bujet harian/mingguan/bulanan.

```mermaid
flowchart TD
    SRC1["Dari SCR-03 (Solo) atau SCR-06 (Grup): Klik 'Catat Pengeluaran'"] --> PRE["Buka SCR-08 dengan Nama Tempat, Kategori, & Estimasi Harga terisi otomatis"]
    SRC2["Dari SCR-07 (Tab Pengeluaran): Klik FAB '+ Catat Makan'"] --> BLANK["Buka SCR-08 kosong (Tanggal/Jam default sekarang)"]
    SRC3["Dari SCR-07: Klik salah satu item pengeluaran"] --> EDIT["Buka SCR-08 (Mode Edit) terisi data lama"]

    PRE --> FORM["SCR-08: Isi/Sesuaikan Nominal (Rp Long), Nama Menu/Tempat, Kategori, Tanggal/Jam, Catatan"]
    BLANK --> FORM
    EDIT --> FORM

    FORM --> ACT{"Aksi Pengguna?"}
    ACT -- "Klik Hapus (hanya Mode Edit)" --> DELCONF["Dialog Konfirmasi: 'Hapus catatan pengeluaran ini?'"]
    DELCONF -- "Batal" --> FORM
    DELCONF -- "Ya, Hapus" --> DELDB["Hapus dari Room (food_expenses) -> Kembali ke SCR-07 + Snackbar 'Pengeluaran dihapus'"]

    ACT -- "Klik Simpan" --> VAL{"Validasi: Nominal > 0 & Nama tidak kosong?"}
    VAL -- "Tidak Valid" --> ERR["Tampil error inline (mis. 'Masukkan harga lebih dari Rp 0' / 'Nama menu wajib diisi')"]
    ERR --> FORM
    VAL -- "Valid" --> SAVEDB["Simpan/Update ke Room (food_expenses dalam Long Rupiah)"]
    SAVEDB --> BACK["Kembali ke SCR-07 -> Total Harian/Mingguan/Bulanan & Progress Bar Bujet langsung diperbarui"]
    BACK --> WARN{"Total periode >= 100% batas bujet?"}
    WARN -- "Ya" --> ALERT["Kartu ringkasan berubah warna merah + pesan peringatan kelebihan bujet"]
    WARN -- "Tidak" --> OK["Kartu ringkasan hijau (<75%) atau kuning (75-99%)"]
```

---

### Alur 5: Profil Lokal, Favorit & Riwayat Keputusan (`SCR-09`)

**Tujuan:** Menyediakan kontrol penuh atas data lokal tanpa akun cloud — edit profil/bujet, kelola daftar tempat makan favorit, dan tinjau/hapus riwayat keputusan.

```mermaid
flowchart TD
    A["SCR-09: Tab Profil Lokal"] --> B{"Area interaksi?"}
    B -- "Edit Profil / Batas Bujet" --> C["Bottom Sheet Edit Profil Lokal (Nama, Area DIY Default, Bujet Harian & Bulanan)"]
    C --> D{"Validasi Nama & Bujet > 0?"}
    D -- "Error" --> C
    D -- "Valid" --> E["Update Room (user_profile) & tampil Snackbar 'Profil diperbarui'"]

    B -- "Sub-Tab Favorit" --> F{"Daftar favorit ada isinya?"}
    F -- "Kosong" --> G["Empty State + tombol 'Jelajahi Tempat Makan' -> SCR-02"]
    F -- "Ada" --> H{"Klik Item atau Ikon Hati?"}
    H -- "Klik Card" --> I["Buka SCR-03: Detail Restoran"]
    H -- "Klik Ikon Hati (Hapus Favorit)" --> J["Hapus dari Room (favorites) + Snackbar 'Dihapus dari favorit' dengan tombol 'Urungkan (Undo)'"]

    B -- "Sub-Tab Riwayat Keputusan" --> K{"Daftar riwayat ada isinya?"}
    K -- "Kosong" --> L["Empty State: 'Belum ada riwayat keputusan'"]
    K -- "Ada" --> M{"Aksi pada Riwayat?"}
    M -- "Klik 'Catat Pengeluaran'" --> N["Buka SCR-08 (pre-filled tempat & kategori)"]
    M -- "Klik 'Hapus Item' atau 'Hapus Semua Riwayat'" --> O["Dialog Konfirmasi Hapus (cegah terhapus tak sengaja)"]
    O -- "Ya, Hapus" --> P["Hapus dari Room (decision_history) -> Refresh daftar"]
    O -- "Batal" --> K
```

---

### Alur 6: Pengaturan 2 Bahasa (Bahasa Indonesia ↔ English) (`SCR-01` & `SCR-09`)

**Tujuan:** Mengubah seluruh teks antarmuka aplikasi secara mulus antara **Bahasa Indonesia** dan **English** kapan saja secara 100% offline.

```mermaid
flowchart TD
    A["Pengguna membuka SCR-09 (Pengaturan) atau SCR-01 (Setup Awal)"] --> B["Ketuk pilihan bahasa: 'Bahasa Indonesia' atau 'English'"]
    B --> C["Simpan kode bahasa ('id' / 'en') ke DataStore Preferences lokal"]
    C --> D["Perbarui Locale Aplikasi (AppCompatDelegate / Compose Locale State) secara langsung"]
    D --> E["Seluruh label UI, filter kategori, pesan error, dan navigasi otomatis berganti bahasa tanpa kehilangan data sesi"]
    E --> F["Pilihan bahasa tetap bertahan saat aplikasi ditutup dan dibuka ulang"]
```

---

## 6. Aturan Kepatuhan Offline-First & Penanganan Kondisi Khusus

| Kondisi | Perilaku yang Diharapkan pada UI |
| :--- | :--- |
| **Perangkat dalam Mode Pesawat / Tanpa Internet** | 100% fitur inti (Filter Solo, Acak Cerdas, Detail Restoran, Card Menu Dummy, Pass-the-Phone Group Poll, Pencatatan & Hitung Pengeluaran, Profil Lokal, Favorit, Riwayat, Ganti Bahasa) berjalan **normal tanpa error atau layar loading jaringan**. |
| **Izin GPS Ditolak atau GPS Dimatikan** | Tidak memblokir pengguna. Filter "Terdekat" otomatis beralih dengan mulus ke **pemilih Area Kampus / Wilayah DIY** (*UGM/Pogung, Gejayan, Jakal, Seturan, UMY, Condongcatur, Malioboro/Kota*) disertai banner kecil informatif. |
| **Pengguna Mengetuk Link Review Media Sosial (Dummy)** | Aplikasi memanggil Android `Intent.ACTION_VIEW` untuk menyerahkan URL ke browser/aplikasi eksternal perangkat. Jika tidak ada aplikasi browser yang terpasang, muncul Snackbar aman tanpa *crash*. |
| **Dataset Dummy Sementara** | Setiap kartu/detail menampilkan penanda halus namun transparan (*"Contoh Data Dummy Jogja"*) agar Direktur dan penguji tahu bahwa daftar 25–50 titik & link review akan diganti/diperbarui saat dataset riset Direktur tersedia. |
| **Format Mata Uang Rupiah** | Seluruh angka uang diinput dan disimpan sebagai integer `Long` (tanpa desimal mengambang) dan diformat konsisten di UI (`Rp 15.000`). |
