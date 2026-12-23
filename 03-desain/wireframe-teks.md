# Wireframe Teks (Text Wireframes) — MOPO

> **Catatan Dokumen Internal:** Wireframe ini dirancang untuk target perangkat Android (**`minSdk = 26` / Android 8.0+**, lebar acuan potret `360dp`, Jetpack Compose **Material 3**). Seluruh tata letak didesain ramah satu jempol (*thumb-friendly*), area sentuh minimum `48dp x 48dp`, dan **100% offline-first** (Room Database + DataStore).
>
> **Status Placeholder Yogyakarta:** Seluruh nama tempat makan, daftar menu, harga contoh, dan link review media sosial bertanda **`[DUMMY]`** merupakan placeholder area Yogyakarta (DIY) sementara menunggu dataset riset dari Direktur (Pak Richard).

---

## Ringkasan Komponen Navigasi Bersama (Bottom Navigation Bar)

Ditampilkan pada 4 layar utama (`SCR-02`, `SCR-04`, `SCR-07`, `SCR-09`) dan disembunyikan pada sub-layar fokus (`SCR-01`, `SCR-03`, `SCR-05`, `SCR-06`, `SCR-08`):

```text
+--------------------------------------------------+
|  [Solo]      [Grup]     [Pengeluaran]   [Profil] |
|  (Home)     (Groups)     (Expenses)    (Profile) |
+--------------------------------------------------+
```

---

## SCR-01: Setup Awal Profil Lokal & Bahasa (*Local Profile & Language Setup*)

- **Tujuan Layar:** Mengonfigurasi bahasa aplikasi (ID/EN), nama panggilan lokal, area kampus Yogyakarta default, dan target batas bujet makan pada peluncuran pertama — **tanpa login akun, tanpa email/password, tanpa Firebase**.

### Tata Letak Visual (ASCII)

```text
+--------------------------------------------------+
|  MOPO                              [Lewati/Skip] |
+--------------------------------------------------+
|                                                  |
|   [ Ikon Mangkuk / Logo MOPO (Lokal Vector) ]    |
|                                                  |
|   Bingung Mau Makan Apa di Jogja?                |
|   Putuskan cepat & catat uang makanmu — 100%     |
|   offline di ponselmu.                           |
|                                                  |
|   Pilih Bahasa / Choose Language                 |
|   +--------------------+  +--------------------+ |
|   | [●] B. Indonesia   |  | [ ] English        | |
|   +--------------------+  +--------------------+ |
|                                                  |
|   Profil Lokal (Tersimpan hanya di HP ini)       |
|   +--------------------------------------------+ |
|   | Nama Panggilan (Opsional)                  | |
|   | Contoh: Rina                               | |
|   +--------------------------------------------+ |
|                                                  |
|   Area Kampus / Jogja Default                    |
|   [UGM/Pogung*] [Gejayan] [Jakal] [Seturan]      |
|   [UMY/Kasihan] [Condongcatur] [Semua DIY]       |
|                                                  |
|   Batas Bujet Makan Harian (Rp)                  |
|   +--------------------------------------------+ |
|   | Rp  50000                                  | |
|   +--------------------------------------------+ |
|   Preset: [Rp 30rb] [Rp 50rb*] [Rp 75rb]         |
|                                                  |
|   Batas Bujet Makan Bulanan (Rp)                 |
|   +--------------------------------------------+ |
|   | Rp  1500000                                | |
|   +--------------------------------------------+ |
|                                                  |
|   +--------------------------------------------+ |
|   |         Mulai Gunakan MOPO  ->             | |
|   +--------------------------------------------+ |
|   * Tanpa login. Data tidak dikirim ke server.   |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **Top Row:** Teks merek `MOPO` (`titleLarge`) + `TextButton` **"Lewati"** (*Skip*).
2. **Pemilih Bahasa (`SingleChoiceSegmentedButtonRow`):** `Bahasa Indonesia` | `English`.
3. **Nama Panggilan (`OutlinedTextField`):** Maks. 30 karakter, opsional (default: `"Pengguna MOPO"` / `"MOPO User"`).
4. **Area Default (`FlowRow` + `FilterChip`):** `UGM / Pogung`, `Gejayan`, `Jakal`, `Seturan`, `UMY / Kasihan`, `Condongcatur`, `Malioboro / Kota`, `Semua DIY`.
5. **Bujet Harian & Bulanan (`OutlinedTextField` numerik + `AssistChip` preset):** Prefix `"Rp "`, hanya angka bulat (`Long`).
6. **Tombol CTA (`Button` penuh lebar, tinggi `52dp`):** **"Mulai Gunakan MOPO"** (*Get Started*).

### Interaksi Klik
- **Ketuk Chip Bahasa:** Seluruh teks pada `SCR-01` langsung berubah seketika antara Bahasa Indonesia dan English dan disimpan ke DataStore.
- **Ketuk Preset Bujet (`Rp 30rb` / `Rp 50rb` / `Rp 75rb`):** Mengisi otomatis kolom bujet harian dan menyarankan bujet bulanan (`30 x harian`).
- **Ketuk "Mulai Gunakan MOPO":** Validasi -> simpan ke tabel `user_profile` -> navigasi ke `SCR-02` (hapus `SCR-01` dari *back stack*).
- **Ketuk "Lewati":** Simpan nilai bawaan (`Nama: Pengguna MOPO`, `Area: Semua DIY`, `Harian: Rp 50.000`, `Bulanan: Rp 1.500.000`) -> langsung ke `SCR-02`.

### Empty State, Validasi Error & Konfirmasi Hapus
- **Empty State:** Tidak berlaku (form awal sudah diisi nilai saran default agar pengguna dapat lanjut dalam 1 ketukan).
- **Error Validasi:**
  - Jika Bujet Harian kosong atau `<= 0` → teks merah di bawah kolom: *"Masukkan batas harian minimal Rp 5.000"* (`"Enter a daily budget of at least Rp 5,000"`).
  - Jika Bujet Bulanan `< Bujet Harian` → peringatan inline: *"Bujet bulanan sebaiknya tidak lebih kecil dari bujet harian"*.
- **Konfirmasi Hapus:** Tidak ada aksi hapus pada layar ini.

---

## SCR-02: Beranda & Solo Quick Decision (< 60 Detik) (*Home & Solo Quick Decision*)

- **Tujuan Layar:** Layar utama (Tab 1) agar pengguna solo bisa menyaring makanan berdasarkan **kategori olahan**, **anggaran presisi**, dan **area/jarak terdekat Jogja**, lalu memilih tempat makan (manual atau via **Acak Cerdas**) dalam **< 60 detik**.

### Tata Letak Visual (ASCII)

```text
+--------------------------------------------------+
|  Halo, Rina!  [📍 UGM/Pogung v]    [📡 Offline]  |
+--------------------------------------------------+
|  [Sisa bujet hari ini: Rp 32.000 / 50.000   >]   |
+--------------------------------------------------+
|  Kategori Makanan:                               |
|  [Semua] [Berkuah*] [Gorengan] [Rebusan] [Bakar] |
|                                                  |
|  Anggaran Maks/Porsi:  [<=15rb] [<=25rb*] [Lain] |
|  Urutkan: [Terdekat (GPS)] [Harga Termurah]      |
+--------------------------------------------------+
|  +--------------------------------------------+  |
|  |  🎲  PILIHKAN CEPAT! (Acak Cerdas <60 dtk) |  |
|  |      Sesuai filter: Berkuah • <=Rp 25rb    |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
|  Rekomendasi Jogja (14 tempat)  [Data Dummy]     |
|                                                  |
|  +--------------------------------------------+  |
|  | [🍲] Soto Bathok Mbah Katro [DUMMY]   [♡]  |  |
|  |      Berkuah • 0,6 km • UGM / Pogung       |  |
|  |      Menu: Soto Ayam Kampung — Rp 12.000   |  |
|  |      [✓ Harga Riil]  [🔗 2 Review Sosmed]  |  |
|  +--------------------------------------------+  |
|                                                  |
|  +--------------------------------------------+  |
|  | [🍜] Bakso & Mie Ayam Mas Tri [DUMMY] [♥]  |  |
|  |      Berkuah • 1,2 km • UGM / Pogung       |  |
|  |      Menu: Bakso Urat Komplit — Rp 17.000  |  |
|  |      [✓ Harga Riil]  [🔗 3 Review Sosmed]  |  |
|  +--------------------------------------------+  |
|                                                  |
|  +--------------------------------------------+  |
|  | [🍲] Soto Kadipiro Cab. Jakal [DUMMY] [♡]  |  |
|  |      Berkuah • 2,1 km • Jakal              |  |
|  |      Menu: Soto Ayam Pisah — Rp 18.000     |  |
|  |      [✓ Harga Riil]  [🔗 2 Review Sosmed]  |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
| [Solo*]      [Grup]     [Pengeluaran]   [Profil] |
+--------------------------------------------------+
```

### Sub-Komponen Modal: Bottom Sheet "Pilihkan Cepat! (Acak Cerdas)"

```text
+--------------------------------------------------+
|               ---- (Handle) ----                 |
|  Rekomendasi Cepat Untukmu!   [Data Dummy]       |
|                                                  |
|  +--------------------------------------------+  |
|  |  [🍲]  Soto Bathok Mbah Katro [DUMMY]      |  |
|  |        Berkuah • UGM / Pogung (0,6 km)     |  |
|  |        Kisaran: Rp 10.000 – Rp 18.000      |  |
|  |        Menu Populer: Soto Ayam (Rp 12.000) |  |
|  |        [✓ Harga Riil Tanpa Mark-up]        |  |
|  +--------------------------------------------+  |
|                                                  |
|  [  Acak Lagi  ]   [      Lihat Detail      ]    |
|  +--------------------------------------------+  |
|  |        Pilih Ini & Catat Pengeluaran       |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **Top Bar Ringkas:** Sapaan nama lokal, chip pemilih area (`📍 UGM/Pogung ▾` membuka Bottom Sheet pilih area DIY / aktifkan GPS lokal), badge indikator `Offline`.
2. **Kartu Mini Sisa Bujet Hari Ini (`Surface` klikabel):** Menampilkan `Sisa bujet hari ini` dari total `food_expenses` hari ini dibanding batas harian `user_profile`.
3. **Baris Filter Kategori (`LazyRow` + `FilterChip`):** `Semua`, `Berkuah` (*Soupy*), `Gorengan` (*Fried*), `Rebusan` (*Boiled*), `Bakaran` (*Grilled*).
4. **Baris Filter Anggaran Presisi (`LazyRow` + `FilterChip`):** `Semua Bujet`, `≤ Rp 15rb`, `≤ Rp 25rb`, `≤ Rp 35rb`, `≤ Rp 50rb`, `Atur Sendiri` (membuka dialog slider presisi Rp 5.000 – Rp 100.000 kelipatan Rp 1.000).
5. **Baris Filter Jarak / Urutkan (`Row` + `AssistChip`):** `Terdekat (GPS Lokal)` / `Area Terpilih` dan `Harga Termurah`.
6. **Tombol Hero CTA (`FilledTonalButton` / `Button` Primary):** **"Pilihkan Cepat! (Acak Cerdas)"** dengan sub-label ringkasan filter aktif.
7. **Header Daftar + Badge Transparan:** Jumlah hasil cocok + chip info `Data Dummy Jogja`.
8. **Daftar Card Tempat Makan (`LazyColumn` + `ElevatedCard`):** Ikon kategori lokal, nama warung `[DUMMY]`, tombol Favorit (`♡`/`♥`, min `48dp`), kategori + jarak/area, 1 menu andalan + **harga riil**, badge `Harga Riil` (tanpa mark-up), dan jumlah link review dummy.

### Interaksi Klik
- **Ketuk Mini Banner Bujet:** Pindah langsung ke Tab 3 (`SCR-07`).
- **Ketuk Chip Area / GPS Lokal:** Meminta izin lokasi standar Android (jika belum diizinkan) atau langsung memilih area DIY (`UGM/Pogung`, `Gejayan`, `Jakal`, `Seturan`, `UMY/Kasihan`, `Condongcatur`, `Malioboro/Kota`, `Semua DIY`).
- **Ketuk Filter Kategori / Anggaran:** Daftar tempat makan di Room tersaring instan (< 100ms, lokal).
- **Ketuk "Pilihkan Cepat!":** Menjalankan algoritma acak cerdas (prioritas tempat yang belum dipilih hari ini sesuai filter) dan menampilkan **Bottom Sheet Rekomendasi Cepat**.
- **Ketuk Card Restoran:** Membuka `SCR-03` untuk restoran tersebut.
- **Ketuk Ikon Hati (`♡`/`♥`):** Langsung simpan/hapus dari tabel `favorites` + tampil Snackbar singkat.

### Empty State, Validasi Error & Konfirmasi Hapus
- **Empty State (0 Hasil Cocok):**
  ```text
  +--------------------------------------------+
  |            [ Ikon Mangkuk Kosong ]         |
  |   Belum ada tempat cocok dengan filtermu   |
  |   Coba naikkan batas bujet atau ganti area |
  |   [ Reset Semua Filter ] [ Bujet +Rp 10rb ]|
  +--------------------------------------------+
  ```
- **Error / Fallback GPS:** Jika pengguna memilih `Terdekat (GPS Lokal)` namun izin ditolak atau GPS mati → tampil *Info Banner* kuning lembut (tanpa crash/blokir): *"GPS tidak aktif. Menampilkan tempat berdasarkan area UGM/Pogung."* disertai tombol **"Ganti Area"**.
- **Validasi Anggaran Custom:** Jika pengguna mengetik batas bujet custom `< Rp 5.000` → pesan error: *"Anggaran minimum Rp 5.000"*.
- **Konfirmasi Hapus:** Tidak ada aksi hapus data permanen di layar ini (hapus favorit memakai toggle + Snackbar *Undo*).

---

## SCR-03: Detail Restoran, Card Menu & Link Review Sosmed (*Restaurant Detail, Menu & Reviews*)

- **Tujuan Layar:** Menampilkan detail lengkap 1 tempat makan Yogyakarta (harga riil tanpa mark-up), daftar **card pilihan menu makanan dummy**, dan **link review media sosial dummy** (dibuka di browser eksternal), agar pengguna dapat segera memutuskan dan mencatat pengeluaran dalam 1 ketukan.

### Tata Letak Visual (ASCII)

```text
+--------------------------------------------------+
| [<-]  Detail Tempat Makan               [♥ Fav]  |
+--------------------------------------------------+
|  +--------------------------------------------+  |
|  | [Ilustrasi Kategori: Berkuah]              |  |
|  | [Contoh Data Dummy Jogja]                  |  |
|  +--------------------------------------------+  |
|                                                  |
|  Soto Bathok Mbah Katro [DUMMY]                  |
|  [Berkuah]  [✓ Harga Riil • Tanpa Mark-up]       |
|                                                  |
|  📍 Pogung Baru, Sleman (UGM / Pogung • 0,6 km)  |
|  🕒 Buka: 06:30 – 16:00 WIB                      |
|  💰 Kisaran: Rp 10.000 – Rp 18.000 / orang       |
|                                                  |
|  -- Card Pilihan Menu Makanan (Data Dummy) --    |
|  *Ketuk menu untuk otomatis isi harga catat*     |
|                                                  |
|  +--------------------------------------------+  |
|  | Soto Ayam Kampung [Unggulan]     Rp 12.000 |  |
|  | Berkuah • Kuah bening gurih, porsi pas     |  |
|  +--------------------------------------------+  |
|  +--------------------------------------------+  |
|  | Soto Daging Sapi                 Rp 15.000 |  |
|  | Berkuah • Potongan daging empuk + nasi     |  |
|  +--------------------------------------------+  |
|  +--------------------------------------------+  |
|  | Tempe Garit + Es Teh Kampul       Rp 7.000 |  |
|  | Gorengan • Paket pendamping hemat          |  |
|  +--------------------------------------------+  |
|                                                  |
|  -- Link Review Media Sosial (Data Dummy) --     |
|  *Membuka browser/aplikasi eksternal perangkat*  |
|                                                  |
|  +--------------------------------------------+  |
|  | [▶] TikTok • @kulinerjogja_dummy       [↗] |  |
|  |     "Review soto Rp 12rb dekat UGM"        |  |
|  +--------------------------------------------+  |
|  +--------------------------------------------+  |
|  | [▶] Instagram • @makanjogja_dummy      [↗] |  |
|  |     "Sarapan murah meriah di Pogung"       |  |
|  +--------------------------------------------+  |
|                                                  |
+--------------------------------------------------+
| [ Pilih Makan di Sini ]  [ Pilih & Catat Rp -> ] |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **TopAppBar:** Tombol Kembali (`<-`), judul `Detail Tempat Makan`, ikon Favorit (`♡`/`♥`).
2. **Banner Visual Lokal:** Ilustrasi/ikon besar berdasarkan kategori makanan (vektor lokal, tanpa unduh gambar internet) + label `Contoh Data Dummy Jogja`.
3. **Ringkasan Restoran:** Nama `[DUMMY]`, chip kategori, badge hijau `Harga Riil • Tanpa Mark-up`, alamat area DIY + jarak lokal, jam buka, kisaran harga (`Rp min – Rp max`).
4. **Daftar Card Pilihan Menu Makanan (`Card` dapat dipilih):** Menampilkan nama menu, tag unggulan, kategori olahan, deskripsi 1 baris, dan **harga riil**. Mengetuk salah satu menu menandainya terpilih (*selected border*) agar harga menu tsb dipakai saat klik **"Pilih & Catat Rp"**.
5. **Daftar Link Review Media Sosial Dummy (`OutlinedCard`):** Ikon platform lokal (TikTok / Instagram / YouTube / Maps), judul singkat review, label `Dummy Link`, dan ikon buka eksternal (`↗`).
6. **Sticky Bottom Action Bar (`Surface` elevasi `3dp`):**
   - Tombol Sekunder (`OutlinedButton`): **"Pilih Makan di Sini"**.
   - Tombol Utama (`Button`): **"Pilih & Catat Rp"** (jika menu dipilih, teks berubah dinamis mis. **"Catat Rp 12.000"**).

### Interaksi Klik
- **Ketuk Card Menu:** Menandai menu (bisa multi-pilih untuk menjumlahkan total, mis. Soto Rp 12.000 + Es Teh Rp 4.000 = Rp 16.000) dan memperbarui estimasi nominal pada tombol **"Pilih & Catat"**.
- **Ketuk Card Link Review:** Memanggil `Intent(Intent.ACTION_VIEW, Uri.parse(url))` untuk membuka URL di browser/aplikasi eksternal perangkat (zero API call dari MOPO).
- **Ketuk "Pilih Makan di Sini":** Menyimpan ke `decision_history` (`mode = SOLO`), muncul Snackbar *"Keputusan disimpan ke Riwayat!"* dengan aksi cepat *"Catat Rp"*.
- **Ketuk "Pilih & Catat Rp":** Menyimpan ke `decision_history` (`mode = SOLO`), lalu membuka `SCR-08` dengan nama restoran, menu terpilih, kategori, dan nominal harga **terisi otomatis**.

### Empty State, Validasi Error & Konfirmasi Hapus
- **Empty State Menu / Link Review:**
  - Jika sebuah restoran belum memiliki daftar menu rinci → tampil kotak netral: *"Detail menu belum tersedia (menggunakan kisaran harga restoran)."*
  - Jika belum ada link review sosmed → tampil teks netral: *"Belum ada link review media sosial untuk tempat ini."*
- **Error Link Eksternal / Data Tidak Ditemukan:**
  - Jika perangkat tidak memiliki browser untuk menangani URL → Snackbar: *"Tidak ditemukan aplikasi browser untuk membuka link ini."*
  - Jika URL dummy belum valid/kosong → Snackbar: *"Link review ini masih berupa placeholder dummy."*
- **Konfirmasi Hapus:** Tidak ada aksi hapus restoran (katalog bersifat *read-only* lokal).

---

## SCR-04: Persiapan Local Group Poll (*Pass-the-Phone Setup*)

- **Tujuan Layar:** Mempersiapkan sesi voting kelompok (2–12 orang) secara offline di **1 ponsel** untuk menghasilkan 1 tempat makan pemenang dalam **< 3 menit**.

### Tata Letak Visual (ASCII)

```text
+--------------------------------------------------+
|  Group Poll (Estafet 1 Ponsel)    [Riwayat Grup] |
+--------------------------------------------------+
|  +--------------------------------------------+  |
|  | ℹ️ Mode Offline (Pass-the-Phone)           |  |
|  | Tanpa internet! Tiap teman vote bergantian |  |
|  | di HP ini. Selesai < 3 menit.              |  |
|  +--------------------------------------------+  |
|                                                  |
|  Nama Sesi / Acara (Opsional)                    |
|  +--------------------------------------------+  |
|  | Makan Siang Panitia Ospek                  |  |
|  +--------------------------------------------+  |
|                                                  |
|  Anggota Grup (4 orang • min 2, maks 12)         |
|  +----------------------------------+  +------+  |
|  | Ketik nama teman...              |  | +Add |  |
|  +----------------------------------+  +------+  |
|  [Andi x] [Bela x] [Candra x] [Dina x]           |
|  Cepat: [+ Tambah 4 Peserta Default]             |
|                                                  |
|  Batas Bujet Grup per Orang                      |
|  [<=Rp 15rb] [<=Rp 25rb*] [<=Rp 35rb] [<=Rp 50rb]|
|                                                  |
|  Area Yogyakarta yang Disepakati                 |
|  [Semua DIY] [UGM/Pogung*] [Gejayan] [Jakal] ... |
|                                                  |
|  Kategori yang Ikut Voting (boleh >1)            |
|  [✓ Berkuah] [✓ Gorengan] [Rebusan] [✓ Bakaran]  |
|                                                  |
|  Kandidat Polling: 5 tempat cocok [Ubah Pilihan] |
|  (Soto Bathok, Penyetan Mas Kobis, dll — DUMMY)  |
|                                                  |
|  +--------------------------------------------+  |
|  |   ▶  Mulai Voting Bergilir (4 Anggota)     |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
| [Solo]      [Grup*]     [Pengeluaran]   [Profil] |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **TopAppBar:** Judul `Group Poll (Estafet 1 Ponsel)` + `TextButton` **"Riwayat Grup"** (mengarah ke `SCR-09` filter riwayat Grup).
2. **Info Card:** Penjelasan singkat mode offline *Pass-the-Phone* (< 3 menit).
3. **Nama Sesi (`OutlinedTextField`):** Opsional (default otomatis: `"Sesi Grup [Tanggal]"`).
4. **Input & Daftar Anggota (`OutlinedTextField` + `FilledTonalButton` `+Add` + `InputChip` removable):** Minimal 2 anggota, maksimal 12 anggota; dilengkapi shortcut `"+ Tambah Peserta Cepat"` (menambah `Anggota 1`, `Anggota 2`, dst. jika sedang buru-buru).
5. **Batas Bujet Grup (`FilterChip`):** Preset `≤ Rp 15rb`, `≤ Rp 25rb`, `≤ Rp 35rb`, `≤ Rp 50rb`, `Semua Bujet`.
6. **Area Yogyakarta (`LazyRow` + `FilterChip`):** Pilihan area DIY yang disepakati grup.
7. **Kategori Kandidat (`FlowRow` + `FilterChip` multi-pilih):** `Berkuah`, `Gorengan`, `Rebusan`, `Bakaran`.
8. **Ringkasan Kandidat Otomatis (4–6 tempat):** Menampilkan jumlah kandidat tempat makan yang lolos filter (otomatis diambil 5 kandidat terbaik, atau host dapat ketuk **"Ubah Pilihan"** untuk memilih manual 2–6 kandidat via Bottom Sheet).
9. **Tombol CTA (`Button` penuh lebar):** **"Mulai Voting Bergilir ([N] Anggota)"**.

### Interaksi Klik
- **Ketuk `+Add` (atau Done di keyboard):** Menambahkan chip nama anggota baru ke daftar.
- **Ketuk `x` pada Chip Anggota:** Menghapus anggota tersebut dari daftar sesi.
- **Ketuk "Ubah Pilihan":** Membuka Bottom Sheet daftar restoran lolos filter agar host bisa mencentang 2–6 kandidat spesifik untuk di-voting.
- **Ketuk "Mulai Voting Bergilir":** Memvalidasi input -> menyimpan `group_sessions` ke Room -> navigasi ke `SCR-05`.

### Empty State, Validasi Error & Konfirmasi Hapus
- **Empty State Anggota:** Saat daftar anggota masih kosong → teks panduan: *"Belum ada anggota. Tambahkan minimal 2 teman untuk mulai voting."*
- **Error Validasi:**
  - Anggota `< 2` → tombol Mulai nonaktif + teks error merah: *"Minimal 2 anggota diperlukan untuk Group Poll."*
  - Nama anggota duplikat persis → teks error: *"Nama sudah ada di daftar, tambahkan pembeda (mis. Budi A)."*
  - Jumlah kandidat tempat yang cocok `< 2` → banner peringatan kuning: *"Hanya ditemukan [0/1] tempat yang cocok. Naikkan batas bujet atau pilih area lebih luas."*
- **Konfirmasi Hapus:** Menghapus chip anggota sebelum voting dimulai langsung terjadi tanpa dialog agar cepat; jika seluruh form ingin di-reset, tombol reset (opsional) tidak menghapus riwayat lama.

---

## SCR-05: Voting Bergilir (*Pass-the-Phone Voting Turn*)

- **Tujuan Layar:** Memungkinkan tiap anggota memilih tempat makan favorit mereka secara bergiliran di 1 ponsel dengan privasi suara terjaga dan waktu per orang ~20 detik. Bottom Navigation Bar disembunyikan agar fokus.

### Sub-State 5A: Layar Privasi Oper Ponsel (*Hand-off Screen*)

```text
+--------------------------------------------------+
| [X Batal]     Voting Grup: 2 dari 4              |
| [================>-----------------------] 50%   |
+--------------------------------------------------+
|                                                  |
|                                                  |
|                  [ 📱  ->  👤 ]                  |
|                                                  |
|               Oper ponsel sekarang ke:           |
|                                                  |
|                       BELA                       |
|                                                  |
|      Suara anggota sebelumnya sudah disimpan     |
|           dan disembunyikan agar adil.           |
|                                                  |
|                                                  |
|  +--------------------------------------------+  |
|  |         Saya Bela, Mulai Vote  ->          |  |
|  +--------------------------------------------+  |
|                                                  |
+--------------------------------------------------+
```

### Sub-State 5B: Kartu Voting Anggota Aktif (*Active Voter Card*)

```text
+--------------------------------------------------+
| [X Batal]   Giliran: Bela (2/4)       [⏱ 01:12]  |
| [================>-----------------------] 50%   |
+--------------------------------------------------+
|  Pilih 1 sampai 2 tempat yang kamu setujui:      |
|  *Batas bujet grup: <= Rp 25.000 • UGM/Pogung*   |
|                                                  |
|  +--------------------------------------------+  |
|  | [✓] Soto Bathok Mbah Katro [DUMMY]         |  |
|  |     Berkuah • Rp 10rb–18rb • 0,6 km        |  |
|  |     Menu: Soto Ayam Kampung (Rp 12.000)    |  |
|  +--------------------------------------------+  |
|                                                  |
|  +--------------------------------------------+  |
|  | [ ] Penyetan Mas Kobis Pogung [DUMMY]      |  |
|  |     Gorengan • Rp 11rb–20rb • 0,8 km       |  |
|  |     Menu: Ayam Geprek Sambal (Rp 16.000)   |  |
|  +--------------------------------------------+  |
|                                                  |
|  +--------------------------------------------+  |
|  | [✓] Angkringan & Bakaran Mas Bagus [DUMMY] |  |
|  |     Bakaran • Rp 10rb–20rb • 1,1 km        |  |
|  |     Menu: Nasi Bakar Tuna (Rp 15.000)      |  |
|  +--------------------------------------------+  |
|                                                  |
|  +--------------------------------------------+  |
|  | [ ] Warmindo & Rebusan Mbak Yanti [DUMMY]  |  |
|  |     Rebusan • Rp 10rb–16rb • 1,3 km        |  |
|  +--------------------------------------------+  |
|                                                  |
|  Bimbang?  [ 🎲 Terserah / Pilihkan Acak ]       |
+--------------------------------------------------+
|  Dipilih: 2/2                                    |
|  +--------------------------------------------+  |
|  |     Kirim Suara & Oper ke Candra  ->       |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **Top Bar & Progress Bar (`LinearProgressIndicator`):** Tombol `[X Batal]`, status giliran (`Giliran: Bela (2/4)`), stopwatch pasif ringan (`01:12` untuk memacu target < 3 menit tanpa memaksa gagal).
2. **Layar 5A (Hand-off):** Ikon oper ponsel, nama pemilih besar (`headlineLarge`), keterangan privasi, dan tombol **"Saya [Nama], Mulai Vote"**.
3. **Layar 5B (Daftar Kandidat — `LazyColumn` + `OutlinedCard` selektabel):** 2–6 kandidat tempat makan dengan checkbox/border aktif, kategori, kisaran harga riil, jarak, dan menu andalan. Setiap anggota memilih **1–2 tempat** (*approval voting* agar cepat menemukan irisan suara).
4. **Tombol "Terserah / Pilihkan Acak" (`TextButton` / `OutlinedButton`):** Otomatis memilih 1 kandidat acak untuk anggota yang bimbang.
5. **Tombol Utama (`Button`):** **"Kirim Suara & Oper ke [Nama Berikutnya]"** — atau **"Kirim Suara & Lihat Pemenang"** pada anggota terakhir.

### Interaksi Klik
- **Ketuk "Saya [Nama], Mulai Vote":** Beralih dari Sub-State 5A ke Sub-State 5B.
- **Ketuk Card Kandidat:** Toggle pilih/batal pilih (maksimal 2 pilihan; jika sudah 2 dan ketuk ke-3, tampil pesan singkat *"Maksimal 2 pilihan per anggota"*).
- **Ketuk "Terserah / Pilihkan Acak":** Memilih 1 kandidat acak secara langsung agar anggota tidak membuang waktu.
- **Ketuk "Kirim Suara":** Simpan ke `group_votes` -> lanjut ke anggota berikutnya (Sub-State 5A) atau langsung hitung pemenang dan masuk ke `SCR-06`.
- **Ketuk `[X Batal]` atau tombol Back Android:** Membuka **Dialog Konfirmasi Batal Sesi**.

### Empty State, Validasi Error & Konfirmasi Hapus/Batal
- **Empty State:** Tidak mungkin terjadi karena `SCR-04` mewajibkan minimal 2 kandidat sebelum memulai voting.
- **Error Validasi:**
  - Jika anggota belum memilih 1 pun tempat → tombol "Kirim Suara" nonaktif + teks panduan: *"Pilih minimal 1 tempat atau ketuk 'Terserah / Pilihkan Acak'."*
- **Dialog Konfirmasi Batal Sesi (AlertDialog):**
  ```text
  +----------------------------------------+
  |  Batalkan Sesi Group Poll?             |
  |  Suara yang sudah masuk pada sesi ini  |
  |  tidak akan disimpan.                  |
  |                                        |
  |      [ Lanjut Voting ]  [ Ya, Batal ]  |
  +----------------------------------------+
  ```

---

## SCR-06: Hasil Pemenang Group Poll (*Group Poll Winner & Tie-Breaker*)

- **Tujuan Layar:** Mengumumkan 1 tempat makan pemenang secara tegas beserta perolehan suara, menyelesaikan seri (*tie-breaker*) dalam 1 klik, menyimpan otomatis ke riwayat, dan memberi tombol cepat ke **Detail (`SCR-03`)** maupun **Catat Pengeluaran (`SCR-08`)**.

### Tata Letak Visual (ASCII) — Mode Pemenang Tunggal

```text
+--------------------------------------------------+
|  Hasil Group Poll                 [Selesai]      |
+--------------------------------------------------+
|  Makan Siang Panitia Ospek • 4 Anggota • 02:05   |
|                                                  |
|  +--------------------------------------------+  |
|  |         🏆  PEMENANG VOTING GRUP!          |  |
|  |                                            |  |
|  |     Soto Bathok Mbah Katro [DUMMY]         |  |
|  |     Berkuah • UGM / Pogung (0,6 km)        |  |
|  |     Kisaran: Rp 10.000 – Rp 18.000         |  |
|  |     [✓ Harga Riil • Tanpa Mark-up]         |  |
|  |                                            |  |
|  |     3 dari 4 anggota menyetujui (75%)      |  |
|  |     ✓ Otomatis tersimpan ke Riwayat        |  |
|  +--------------------------------------------+  |
|                                                  |
|  Perolehan Suara Lainnya:                        |
|  1. Soto Bathok Mbah Katro [DUMMY]  [███░] 3     |
|  2. Penyetan Mas Kobis [DUMMY]      [██░░] 2     |
|  3. Angkringan Mas Bagus [DUMMY]    [█░░░] 1     |
|  4. Warmindo Mbak Yanti [DUMMY]     [░░░░] 0     |
|                                                  |
|  +--------------------------------------------+  |
|  |       💰  Catat Pengeluaran Saya di Sini   |  |
|  +--------------------------------------------+  |
|  [  Lihat Detail & Link Review  ]  [ Poll Baru ] |
+--------------------------------------------------+
```

### Varian Mode Seri (*Tie-Breaker Banner* — jika peringkat 1 imbang)

```text
+--------------------------------------------------+
|  +--------------------------------------------+  |
|  |  ⚖️ HASIL SERI! (2 Tempat Mendapat 2 Suara)|  |
|  |  1. Soto Bathok Mbah Katro [DUMMY]         |  |
|  |  2. Penyetan Mas Kobis Pogung [DUMMY]      |  |
|  |                                            |  |
|  |  [ 🎲 Putar Undian Penentu (Adil & Acak) ] |  |
|  |  atau ketuk salah satu tempat untuk pilih  |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **Header Sesi:** Nama sesi, jumlah anggota, durasi voting (`02:05`).
2. **Winner Highlight Card (`Card` PrimaryContainer):** Ikon piala lokal, nama pemenang `[DUMMY]`, kategori, area & jarak, kisaran harga riil, persentase kesepakatan suara, indikator tersimpan ke `decision_history`.
3. **Banner Tie-Breaker (kondisional saat seri):** Daftar kandidat dengan suara tertinggi sama + tombol **"Putar Undian Penentu"** (mengacak 1 pemenang di antara kandidat seri) atau tap manual oleh host.
4. **Grafik Bar Sederhana Perolehan Suara:** Bar horizontal Compose murni (`Box` / `LinearProgressIndicator`) tanpa library pihak ketiga.
5. **Aksi Cepat:**
   - CTA Utama (`Button`): **"Catat Pengeluaran Saya di Sini"** -> membuka `SCR-08` (pre-filled nama pemenang, kategori, estimasi harga, `source = GROUP`).
   - CTA Sekunder (`OutlinedButton`): **"Lihat Detail & Link Review"** -> membuka `SCR-03`.
   - Tombol **"Poll Baru"** / **"Selesai"** -> kembali ke `SCR-04` atau `SCR-02`.

### Interaksi Klik, Empty State, Error & Konfirmasi
- **Interaksi Klik:** Semua aksi sesuai uraian di atas; pemenang otomatis disimpan ke `group_sessions` (`status = COMPLETED`) dan `decision_history`.
- **Empty State:** Tidak berlaku (layar hanya dibuka setelah semua suara masuk).
- **Error / Edge Case:** Jika terjadi seri, tombol **"Catat Pengeluaran Saya"** dan status final menunggu sampai 1 pemenang ditetapkan lewat undian acak atau pilihan host.
- **Konfirmasi Hapus:** Tidak ada tombol hapus di layar hasil; riwayat sesi grup dapat dihapus kemudian dari `SCR-09`.

---

## SCR-07: Ringkasan & Riwayat Pengeluaran Makan Pribadi (*Personal Food Expense Tracker*)

- **Tujuan Layar:** Modul **Wajib MVP** (Tab 3) agar pengguna dapat memantau total uang makan (**Harian / Mingguan / Bulanan**) terhadap batas bujet pribadi serta melihat, mengedit, atau menghapus riwayat pengeluaran makan secara offline (disimpan sebagai integer `Long` Rupiah di Room).

### Tata Letak Visual (ASCII)

```text
+--------------------------------------------------+
|  Pengeluaran Makan               [Ubah Bujet]    |
+--------------------------------------------------+
|  +--------------+--------------+--------------+  |
|  |   Harian*    |   Mingguan   |   Bulanan    |  |
|  +--------------+--------------+--------------+  |
|         [<]   Rabu, 9 Des 2026   [>]             |
+--------------------------------------------------+
|  +--------------------------------------------+  |
|  |  Total Pengeluaran Hari Ini                |  |
|  |  Rp 42.000                                 |  |
|  |  [=======================>-----] 84%       |  |
|  |  Batas Harian: Rp 50.000  •  Sisa Rp 8.000 |  |
|  |  ⚠️ Hampir mencapai batas bujet harian!    |  |
|  +--------------------------------------------+  |
|                                                  |
|  Ringkasan per Kategori (Hari Ini):              |
|  Berkuah  [██████░░░░] Rp 24.000  (2x)           |
|  Gorengan [████░░░░░░] Rp 18.000  (1x)           |
|                                                  |
|  Riwayat Makan (3 transaksi)                     |
|  +--------------------------------------------+  |
|  | [🍲] Soto Ayam Kampung                     |  |
|  |      Soto Bathok Mbah Katro [DUMMY]        |  |
|  |      12:30 • [Solo]             Rp 12.000  |  |
|  +--------------------------------------------+  |
|  +--------------------------------------------+  |
|  | [🍗] Ayam Geprek + Es Teh                  |  |
|  |      Penyetan Mas Kobis [DUMMY]            |  |
|  |      18:15 • [Grup]             Rp 18.000  |  |
|  +--------------------------------------------+  |
|  +--------------------------------------------+  |
|  | [🍲] Bubur Ayam Pagi                       |  |
|  |      Catat Manual • 07:45       Rp 12.000  |  |
|  +--------------------------------------------+  |
|                                 +--------------+ |
|                                 | + Catat Makan| |
|                                 +--------------+ |
+--------------------------------------------------+
| [Solo]      [Grup]    [Pengeluaran*]    [Profil] |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **TopAppBar:** Judul `Pengeluaran Makan` + `TextButton` **"Ubah Bujet"** (membuka dialog cepat ubah batas harian/bulanan).
2. **Pemilih Periode (`SingleChoiceSegmentedButtonRow`):** `Harian` (*Daily*), `Mingguan` (*Weekly*), `Bulanan` (*Monthly*).
3. **Navigasi Rentang Tanggal (`Row`):** Tombol `[<]` periode sebelumnya, teks periode aktif, tombol `[>]` periode berikutnya (nonaktif bila sudah di hari/minggu/bulan berjalan).
4. **Kartu Ringkasan Anggaran (`ElevatedCard`):**
   - Total pengeluaran dalam format `Rp 42.000` (`headlineMedium` tebal).
   - `LinearProgressIndicator` warna adaptif:
     - **Hijau (`< 75%`):** *"Bujet masih aman"*
     - **Kuning/Amber (`75%–99%`):** *"Hampir mencapai batas bujet!"*
     - **Merah (`≥ 100%`):** *"Melebihi batas bujet sebesar Rp [selisih]!"*
   - Info batas bujet periode aktif (Mingguan otomatis dihitung `7 x batas harian`, Bulanan memakai `batas bulanan` profil) & sisa bujet.
5. **Ringkasan Kategori Ringkas:** Bar horizontal sederhana per kategori olahan (`Berkuah`, `Gorengan`, `Rebusan`, `Bakaran`, `Lainnya`).
6. **Daftar Transaksi Pengeluaran (`LazyColumn`):** Tiap item menampilkan ikon kategori, nama menu/makanan, nama tempat makan (jika ada), jam/tanggal, badge sumber (`Solo` / `Grup` / `Manual`), nominal Rupiah tebal, serta tombol ikon kecil opsi edit/hapus.
7. **Extended FAB (`ExtendedFloatingActionButton`):** **"+ Catat Makan"** (*+ Log Meal*) -> membuka `SCR-08`.

### Interaksi Klik
- **Ketuk Segmen Harian/Mingguan/Bulanan atau `[<]`/`[>]`:** Memuat ulang agregasi `SUM(amount)` dari Room `food_expenses` secara instan.
- **Ketuk "Ubah Bujet":** Membuka dialog input cepat Batas Harian & Bulanan tanpa harus pindah ke Profil.
- **Ketuk Item Pengeluaran:** Membuka `SCR-08` dalam **Mode Edit** untuk mengubah atau menghapus catatan tersebut.
- **Ketuk FAB "+ Catat Makan":** Membuka `SCR-08` dalam **Mode Tambah**.

### Empty State, Validasi Error & Konfirmasi Hapus
- **Empty State (Belum ada catatan di periode ini):**
  ```text
  +--------------------------------------------+
  |            [ Ikon Dompet / Catatan ]       |
  |   Belum ada pengeluaran makan tercatat     |
  |   Catat setiap makananmu agar uang saku    |
  |   tetap terkontrol!                        |
  |         [ + Catat Makan Pertama ]          |
  +--------------------------------------------+
  ```
- **Error Validasi Dialog Ubah Bujet:** Jika angka kosong atau `<= 0` → error inline: *"Batas bujet harus lebih dari Rp 0"*.
- **Dialog Konfirmasi Hapus (bila pengguna klik ikon hapus cepat pada item atau tombol hapus di `SCR-08`):**
  ```text
  +----------------------------------------+
  |  Hapus Catatan Pengeluaran?            |
  |  "Soto Ayam Kampung — Rp 12.000" akan  |
  |  dihapus permanen dari riwayat lokal.  |
  |                                        |
  |            [ Batal ]  [ Ya, Hapus ]    |
  +----------------------------------------+
  ```

---

## SCR-08: Tambah / Edit Pengeluaran Makan (*Add / Edit Food Expense*)

- **Tujuan Layar:** Memungkinkan pencatatan atau pengeditan harga makanan yang dibeli dalam **< 15 detik**, baik secara manual maupun terisi otomatis (*pre-filled*) dari hasil keputusan Solo (`SCR-03`) atau Group Poll (`SCR-06`).

### Tata Letak Visual (ASCII)

```text
+--------------------------------------------------+
| [<-]  Catat Pengeluaran Makan      [🗑 Hapus*]   |
+--------------------------------------------------+
|  *Badge jika dari keputusan:*                    |
|  [✓ Dari Keputusan Solo • Soto Bathok [DUMMY]]   |
|                                                  |
|  Harga yang Dibayar (Wajib)                      |
|  +--------------------------------------------+  |
|  | Rp   16000                                 |  |
|  +--------------------------------------------+  |
|  Tambah cepat: [+5rb] [+10rb] [+15rb] [+20rb]    |
|                                                  |
|  Nama Makanan / Tempat Makan (Wajib)             |
|  +--------------------------------------------+  |
|  | Soto Ayam Kampung + Es Teh                 |  |
|  +--------------------------------------------+  |
|                                                  |
|  Nama Tempat Makan (Opsional)                    |
|  +--------------------------------------------+  |
|  | Soto Bathok Mbah Katro [DUMMY]             |  |
|  +--------------------------------------------+  |
|                                                  |
|  Kategori Makanan                                |
|  [Berkuah*] [Gorengan] [Rebusan] [Bakaran]       |
|  [Lainnya]                                       |
|                                                  |
|  Tanggal & Waktu Makan                           |
|  +----------------------+ +-------------------+  |
|  | 📅 09 Des 2026       | | 🕒 12:30          |  |
|  +----------------------+ +-------------------+  |
|                                                  |
|  Catatan Tambahan (Opsional)                     |
|  +--------------------------------------------+  |
|  | Tambah tempe garit 2 potong                |  |
|  +--------------------------------------------+  |
|                                                  |
|  +--------------------------------------------+  |
|  |            Simpan Pengeluaran              |  |
|  +--------------------------------------------+  |
+--------------------------------------------------+
*Tombol [🗑 Hapus] hanya tampil pada Mode Edit.
```

### Daftar Elemen UI
1. **TopAppBar:** Tombol Kembali (`<-`), judul dinamis (`Catat Pengeluaran Makan` / `Edit Pengeluaran`), dan tombol `[🗑 Hapus]` (hanya muncul pada Mode Edit).
2. **Banner Sumber (Kondisional):** Tampil saat datang dari `SCR-03` (Solo) atau `SCR-06` (Grup) sebagai konteks bahwa nama & estimasi harga sudah diisi otomatis.
3. **Input Harga (`OutlinedTextField` ukuran besar, `KeyboardType.Number`):** Prefix `Rp `, nilai disimpan sebagai integer `Long` (tanpa desimal).
4. **Chip Nominal Cepat (`AssistChip`):** `+Rp 5rb`, `+Rp 10rb`, `+Rp 15rb`, `+Rp 20rb` (menambahkan ke nilai saat ini untuk input kilat).
5. **Input Nama Makanan (`OutlinedTextField`, wajib)** & **Nama Tempat Makan (`OutlinedTextField`, opsional dengan saran lokal dari tabel `restaurants`)**.
6. **Kategori Makanan (`FlowRow` + `FilterChip` tunggal):** `Berkuah`, `Gorengan`, `Rebusan`, `Bakaran`, `Lainnya`.
7. **Pemilih Tanggal & Jam (`OutlinedButton`):** Membuka Material 3 `DatePickerDialog` dan `TimePickerDialog` standar.
8. **Catatan Tambahan (`OutlinedTextField`, maks. 120 karakter, opsional).**
9. **Tombol CTA (`Button` penuh lebar):** **"Simpan Pengeluaran"** (Mode Tambah) atau **"Simpan Perubahan"** (Mode Edit).

### Interaksi Klik
- **Ketuk Chip `+Rp 5rb` / `+Rp 10rb` / dst.:** Menambah angka ke kolom nominal secara langsung.
- **Ketuk Tanggal / Jam:** Membuka dialog pemilih tanggal/jam bawaan Material 3.
- **Ketuk "Simpan Pengeluaran":** Validasi -> simpan/update ke Room `food_expenses` -> kembali ke `SCR-07` dengan Snackbar *"Pengeluaran berhasil dicatat!"*.
- **Ketuk `[🗑 Hapus]` (Mode Edit):** Membuka **Dialog Konfirmasi Hapus**.

### Empty State, Validasi Error & Konfirmasi Hapus
- **Empty State:** Tidak berlaku (layar berupa formulir input).
- **Error Validasi Inline:**
  - Harga kosong, `0`, atau bukan angka positif → *"Masukkan nominal harga lebih dari Rp 0."*
  - Harga sangat tidak wajar (mis. `> Rp 50.000.000` untuk cegah typo ketik terlalu banyak nol) → *"Nominal terlalu besar, periksa kembali angka Rupiah."*
  - Nama makanan kosong → *"Nama makanan wajib diisi (contoh: Soto Ayam)."*
- **Dialog Konfirmasi Hapus (Mode Edit — AlertDialog):**
  ```text
  +----------------------------------------+
  |  Hapus Pengeluaran Ini?                |
  |  Data yang dihapus tidak dapat         |
  |  dikembalikan.                         |
  |                                        |
  |            [ Batal ]  [ Ya, Hapus ]    |
  +----------------------------------------+
  ```

---

## SCR-09: Profil Lokal, Favorit, Riwayat Keputusan & Pengaturan Bahasa

- **Tujuan Layar:** Pusat profil 100% lokal (menggantikan Firebase Auth pada Opsi A), tempat mengganti **2 Bahasa (English & Bahasa Indonesia)** secara instan, mengatur area & bujet default, serta mengelola daftar **Favorit** dan **Riwayat Keputusan (Solo & Grup)**.

### Tata Letak Visual (ASCII)

```text
+--------------------------------------------------+
|  Profil & Pengaturan Lokal                       |
+--------------------------------------------------+
|  +--------------------------------------------+  |
|  | ( R )  Rina                                |  |
|  |        Area: UGM / Pogung                  |  |
|  |        Bujet: Rp 50rb/hari • Rp 1,5jt/bln  |  |
|  |        [🔒 100% Offline • Data Lokal]      |  |
|  |                                [Edit Profil]  |
|  +--------------------------------------------+  |
|                                                  |
|  Pengaturan Bahasa / App Language                |
|  +--------------------+  +--------------------+  |
|  | [●] B. Indonesia   |  | [ ] English        |  |
|  +--------------------+  +--------------------+  |
|                                                  |
|  [  Favorit (3)*  ]  |  [  Riwayat Keputusan  ]  |
|  ====================----------------------------|
|                                                  |
|  *(Tampilan saat Sub-Tab Favorit aktif)*         |
|  +--------------------------------------------+  |
|  | [🍲] Soto Bathok Mbah Katro [DUMMY]   [♥]  |  |
|  |      Berkuah • UGM/Pogung • Rp 10rb–18rb   |  |
|  +--------------------------------------------+  |
|  +--------------------------------------------+  |
|  | [🍗] Penyetan Mas Kobis [DUMMY]       [♥]  |  |
|  |      Gorengan • UGM/Pogung • Rp 11rb–20rb  |  |
|  +--------------------------------------------+  |
|                                                  |
|  *(Atau saat Sub-Tab Riwayat Keputusan aktif)*   |
|  |  Riwayat Terbaru           [Hapus Semua]   |  |
|  +--------------------------------------------+  |
|  | [Grup] Soto Bathok Mbah Katro [DUMMY] [🗑] |  |
|  |        09 Des • 12:15 • 4 Anggota          |  |
|  |        [ + Catat Pengeluaran ]             |  |
|  +--------------------------------------------+  |
|  +--------------------------------------------+  |
|  | [Solo] Sate Bakaran Pak Pong [DUMMY]  [🗑] |  |
|  |        08 Des • 19:10 • Sudah dicatat ✓    |  |
|  +--------------------------------------------+  |
|                                                  |
|  Info: MOPO v1.0 (Offline MVP) • Katalog Jogja   |
|        menggunakan Data Dummy sementara.         |
+--------------------------------------------------+
| [Solo]      [Grup]     [Pengeluaran]   [Profil*] |
+--------------------------------------------------+
```

### Sub-Komponen Modal: Bottom Sheet Edit Profil Lokal

```text
+--------------------------------------------------+
|               ---- (Handle) ----                 |
|  Edit Profil & Preferensi Lokal                  |
|                                                  |
|  Nama Panggilan Lokal                            |
|  [ Rina                                       ]  |
|                                                  |
|  Area Kampus / Jogja Default                     |
|  [UGM/Pogung*] [Gejayan] [Jakal] [Seturan] ...   |
|                                                  |
|  Gunakan GPS Lokal jika tersedia        [ ON ]   |
|                                                  |
|  Batas Bujet Harian (Rp)                         |
|  [ 50000                                      ]  |
|                                                  |
|  Batas Bujet Bulanan (Rp)                        |
|  [ 1500000                                    ]  |
|                                                  |
|        [ Batal ]        [ Simpan Profil ]        |
+--------------------------------------------------+
```

### Daftar Elemen UI
1. **Kartu Profil Lokal (`ElevatedCard`):** Avatar inisial lokal (lingkaran huruf depan nama), nama panggilan, area default DIY, ringkasan batas bujet, badge `100% Offline • Data Lokal` (menegaskan tidak ada akun server/Firebase), dan tombol `TextButton` **"Edit Profil"**.
2. **Pengaturan Bahasa (`SingleChoiceSegmentedButtonRow`):** `Bahasa Indonesia` | `English` — langsung mengubah seluruh UI aplikasi.
3. **Sub-Tab (`PrimaryTabRow`):**
   - **Tab Favorit:** Daftar kartu restoran dari `favorites`, klik menuju `SCR-03`, klik `[♥]` menghapus dari favorit (dengan Snackbar *Undo*).
   - **Tab Riwayat Keputusan:** Daftar kronologis dari `decision_history` dengan badge `[Solo]` / `[Grup]`, tombol cepat `+ Catat Pengeluaran` (jika belum ditautkan ke `food_expenses`), tombol hapus per item (`[🗑]`), dan tombol **"Hapus Semua"** di kanan atas daftar.
4. **Footer Info Aplikasi:** Versi MOPO dan keterangan transparan dataset katalog dummy Jogja.

### Interaksi Klik
- **Ketuk "Edit Profil":** Membuka Bottom Sheet Edit Profil Lokal -> simpan ke `user_profile` & DataStore.
- **Ketuk Segmen Bahasa (`B. Indonesia` / `English`):** Mengubah locale aplikasi secara langsung dan persisten.
- **Ketuk Card Favorit / Riwayat:** Membuka `SCR-03` untuk tempat tersebut.
- **Ketuk `+ Catat Pengeluaran` pada item Riwayat:** Membuka `SCR-08` terisi otomatis tempat & kategori.
- **Ketuk `[🗑]` atau "Hapus Semua" pada Riwayat:** Memunculkan **Dialog Konfirmasi Hapus**.

### Empty State, Validasi Error & Konfirmasi Hapus
- **Empty State Sub-Tab Favorit:**
  ```text
  +--------------------------------------------+
  |                [ Ikon Hati ]               |
  |     Belum ada tempat makan favorit         |
  |   Ketuk ikon hati di Beranda untuk simpan  |
  |          [ Jelajahi Tempat Makan ]         |
  +--------------------------------------------+
  ```
- **Empty State Sub-Tab Riwayat Keputusan:**
  ```text
  +--------------------------------------------+
  |               [ Ikon Jam ]                 |
  |      Belum ada riwayat keputusan makan     |
  |   Coba Solo Quick Decision atau Group Poll |
  +--------------------------------------------+
  ```
- **Error Validasi Bottom Sheet Edit Profil:**
  - Nama kosong → *"Nama panggilan minimal 1 karakter."*
  - Bujet harian/bulanan `<= 0` → *"Batas bujet harus lebih dari Rp 0."*
- **Dialog Konfirmasi Hapus Riwayat (AlertDialog):**
  - *Hapus 1 Item:* `"Hapus riwayat keputusan ini? Catatan pengeluaran makan yang sudah kamu simpan tidak ikut terhapus."` (`[Batal]` / `[Ya, Hapus]`).
  - *Hapus Semua Riwayat:* `"Hapus seluruh riwayat keputusan (Solo & Grup)? Aksi ini tidak dapat dibatalkan. Catatan pengeluaranmu tetap aman."` (`[Batal]` / `[Hapus Semua]`).
