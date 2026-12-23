# STATUS PROYEK — MOPO

> File ini adalah pusat informasi tunggal (*single source of truth*) proyek **MOPO**. **Manajer Proyek (Budi Santoso)** memperbarui file ini setiap ada perubahan tahap, keputusan Direktur, perpindahan tugas antaragen, atau tugas tertunda.

---

## 1. Identitas Proyek
- **Kode Folder Proyek:** `2026-12-mopo`
- **Nama Aplikasi:** MOPO
- **Klien & Organisasi:** Bapak Andik Budi Cahyo — PT. Web-based Development
- **Segmen Pengguna:** Mahasiswa, Kelompok Pertemanan & Kepanitiaan, Pencinta Kuliner (Yogyakarta / DIY)
- **Bahasa Dokumen Klien:** **English** (Bahasa Inggris)
- **Bahasa Antarmuka Aplikasi:** **Dwibahasa — English & Bahasa Indonesia** (dapat diganti di dalam aplikasi)
- **Tanggal Mulai:** `2026-12-09`
- **Tahap Aktif Saat Ini:** `8. Dukungan & Serah Terima (Selesai — Siap Push GitHub MOPO)`
- **Status Umum:** `Seluruh Tahap 1–8 Selesai; Gerbang 1, 2, & 3 DISETUJUI — Menjalankan Inisialisasi & Push Repo Khusus MOPO`
- **Repo GitHub Khusus Proyek:** `https://github.com/TokDETok/MOPO.git` *(mandiri khusus folder `proyek/2026-12-mopo/` — DILARANG push seluruh isi `D:\Kantor_Mobile`)*

---

## 2. Pelacak Alur Proyek & Gerbang Persetujuan

| Tahap | Pelaksana | Folder Output | Status | Tanggal Selesai |
| :--- | :--- | :--- | :--- | :--- |
| **1. Kebutuhan** | Manajer Proyek + Direktur | `01-kebutuhan/` | `Selesai` | `2026-12-09` |
| **2. Proposal** | Manajer Proyek + Direktur | `02-proposal/` | `Selesai` | `2026-12-09` |
| **GERBANG 1: Persetujuan Proposal** | **Direktur (Richard)** | `02-proposal/` | `DISETUJUI` | `2026-12-09` |
| **3. Desain (UI/UX & Data Lokal)** | `ui-ux-designer`, `data-lokal` | `03-desain/` | `Selesai` | `2026-12-16` |
| **GERBANG 2: Persetujuan Desain** | **Direktur (Richard)** | `03-desain/` | `DISETUJUI` | `2026-12-16` |
| **4. Pengembangan** | `android-developer` | `04-aplikasi/` | `Selesai` | `2026-12-16` |
| **5. Pengujian** | `qa-tester` | `05-pengujian/` | `Selesai (Putaran 2 Lolos — 13/13 Bug Selesai)`  | `-` |
| **6. Keamanan** | `security-devops` | `06-keamanan-rilis/` | `Selesai` | `2026-12-23` |
| **7. APK Debug** | `security-devops` | `06-keamanan-rilis/` | `Selesai` | `2026-12-23` |
| **GERBANG 3: Persetujuan APK Debug** | **Direktur (Richard)** | `06-keamanan-rilis/` | `DISETUJUI` | `2026-12-23` |
| **8. Dukungan & Serah Terima** | `support-dokumentasi`, Manajer Proyek | `07-dukungan/` | `Selesai` | `2026-12-23` |

---

## 3. Log Keputusan Direktur (Richard)
| Tanggal | Topik / Gerbang | Keputusan | Catatan |
| :--- | :--- | :--- | :--- |
| `2026-12-09` | Repo GitHub Proyek | Menggunakan `https://github.com/TokDETok/MOPO.git` khusus proyek MOPO | Mandiri di `proyek/2026-12-mopo/`; dilarang push isi `D:\Kantor_Mobile` |
| `2026-12-09` | Arsitektur (Opsi A vs B) | Memilih **Opsi A (100% lokal / offline dengan Room)** sesuai `AGENTS.md` | Tanpa Firebase/backend; Group Decision memakai mode lokal (*Pass-the-Phone*); Profil lokal di Room |
| `2026-12-09` | Data Katalog & Link Review | Menggunakan **data dummy** untuk card pilihan menu makanan & link review sosmed | Data dummy/final tambahan akan diberikan Direktur kemudian |
| `2026-12-09` | Fitur Pencatatan Pengeluaran | **Wajib masuk MVP** | Menjawab masalah pengguna mengelola keuangan pribadi & menghitung pengeluaran makanan yang dibeli |
| `2026-12-09` | Bahasa Proyek | Dokumen klien: **English**; Aplikasi: **2 bahasa (English & Bahasa Indonesia)** | Dokumen internal kantor tetap Bahasa Indonesia |
| `2026-12-09` | Kebutuhan & Format Proposal | Tahap 1 disetujui tanpa revisi; Proposal hanya memuat biaya jasa & estimasi waktu (tanpa skema pembayaran & batas revisi) | Placeholder Jogja diizinkan untuk Tahap 3 Desain; data menu card menyusul setelah riset Direktur |
| `2026-12-09` | **Gerbang Persetujuan 1 (Proposal)** | **DISETUJUI** — lanjut ke Tahap 3 (Desain) | Harga & estimasi waktu akan diisi langsung oleh Direktur melalui Word di desktop pribadi |
| `2026-12-09` | Prototipe Visual Tahap 3 | Memilih **Opsi A (Prototipe Interaktif HTML + CSS + JS 100% offline)** oleh `ui-ux-designer` | Khusus pratinjau visual Gerbang 2; aplikasi Android final Tahap 4 tetap Kotlin + Jetpack Compose Material 3 |
| `2026-12-16` | **Gerbang Persetujuan 2 (Desain)** | **DISETUJUI** — lanjut ke **Tahap 4 (Pengembangan)** | Direktur menyukai desain UI; wajib **menghilangkan seluruh tulisan `dummy` / `[DUMMY]`** pada aplikasi Android Tahap 4 agar bersih & siap dipresentasikan ke klien |
| `2026-12-16` | Login/Logout & Backend Lokal MOPO | **DISETUJUI DIREKTUR (Pengecualian Khusus MOPO):** Tambahkan **Login, Daftar & Logout** + **Backend Lokal** di `proyek/2026-12-mopo/04-backend-lokal/` yang menyimpan data pengaturan & kebiasaan per akun di folder `04-backend-lokal/data/` | Tetap **0 Firebase, 0 cloud, 0 layanan berbayar**; Android memakai `Room v2` (`Migration(1, 2)`) dengan sinkronisasi opsional ke backend lokal (`HttpURLConnection` + fallback 100% offline) |
| `2026-12-23` | **Gerbang Persetujuan 3 (APK Debug & Izin GitHub)** | **DISETUJUI** — 4 temuan keamanan Rendah/4 Info diterima untuk kemudahan presentasi klien; lanjut **Tahap 8** (dokumentasi klien English); **izin `git push`** khusus `proyek/2026-12-mopo/` ke `https://github.com/TokDETok/MOPO.git` setelah seluruh proses selesai | Tidak boleh push `D:\Kantor_Mobile` root |

---

## 4. Pertukaran Dokumen Antaragen (Handoff Log)
| Tanggal | Dari | Ke | Dokumen Rujukan | Ringkasan |
| :--- | :--- | :--- | :--- | :--- |
| `2026-12-09` | `sekretaris-direktur` (Irene) | Manajer Proyek | `notulen/2026-12-09-kickoff-mopo.md` | Notulen awal rapat kick-off MOPO |
| `2026-12-09` | Manajer Proyek (Budi) | Direktur & `sekretaris-direktur` | `01-kebutuhan/client-requirements.md` | Draf dokumen kebutuhan klien MOPO (English) selesai disusun berdasarkan keputusan Opsi A |
| `2026-12-09` | `sekretaris-direktur` (Irene) | Manajer Proyek & Direktur | `notulen/2026-12-09-kickoff-mopo-final.md` | Notulen final rapat kick-off MOPO selesai dan telah diperiksa mutunya |
| `2026-12-09` | Manajer Proyek (Budi) | Direktur | `02-proposal/proposal.md` | Proposal MOPO (English) selesai disusun; menunggu Gerbang Persetujuan 1 + angka biaya jasa & estimasi waktu |
| `2026-12-09` | Manajer Proyek (Budi) | `ui-ux-designer` (Nadia) & `data-lokal` (Raka) | `01-kebutuhan/client-requirements.md`, `02-proposal/proposal.md` | Gerbang 1 disetujui Direktur; penugasan Tahap 3 Desain UI/UX & Skema Data Lokal Room |
| `2026-12-09` | `ui-ux-designer` (Nadia) | Manajer Proyek & `data-lokal` (Raka) | `03-desain/alur-pengguna.md`, `wireframe-teks.md`, `panduan-desain.md` | Desain UI/UX 9 layar (placeholder Jogja & microcopy ID/EN) selesai dan lolos QC |
| `2026-12-09` | `data-lokal` (Raka) | Manajer Proyek & Direktur | `03-desain/skema-data-lokal.md`, `aturan-migrasi-penyimpanan.md` | Skema 9 entitas Room, 8 DAO, DataStore, & strategi swap dummy Jogja selesai dan lolos QC; diajukan ke Gerbang 2 |
| `2026-12-09` | `ui-ux-designer` (Nadia) | Manajer Proyek & Direktur | `03-desain/prototipe-mopo.html` | Prototipe visual interaktif offline (HTML/CSS/JS, 9 layar Material 3, ID/EN, Terang/Gelap, 16 data Jogja `[DUMMY]`) lolos QC sintaks & kepatuhan offline |
| `2026-12-16` | Manajer Proyek (Budi) | `ui-ux-designer` (Nadia) | `03-desain/aset-dummy-media-tiktok.md` | Katalog terverifikasi 43 foto makanan Wikimedia Commons (43/43 HTTP 200) & 25 tautan review TikTok kuliner Jogja untuk seluruh 16 tempat makan |
| `2026-12-16` | `ui-ux-designer` (Nadia) | Manajer Proyek & Direktur | `03-desain/prototipe-mopo.html` | Pembaruan prototipe bergambar penuh (16/16 warung, 48/48 menu, 25 link review TikTok aktif + fallback offline) lolos QC 100% |
| `2026-12-16` | Manajer Proyek (Budi) | `android-developer` (Dimas) | `03-desain/` (5 dok + `aset-dummy-media-tiktok.md` + `prototipe-mopo.html`) | Gerbang 2 disetujui; penugasan Tahap 4 Pengembangan Android (Kotlin, Compose M3, MVVM, Room, `minSdk 26`, ID/EN, 100% offline, tanpa label `dummy` di UI) |
| `2026-12-16` | `android-developer` (Dimas) | Manajer Proyek & `qa-tester` (Siti) | `04-aplikasi/` & `04-aplikasi/CATATAN-DEV.md` | 62 file Kotlin MVVM + Compose M3 + Room 9 tabel (`1.json`) + 28 tempat makan/84 menu/42 foto lokal/37 link TikTok, 0 teks `dummy`, `assembleDebug` `BUILD SUCCESSFUL` (`app-debug.apk` 21,92 MB), 10/10 unit test lulus; lolos QC Tahap 4 |
| `2026-12-16` | `android-developer` (Dimas) & Manajer Proyek | Direktur (Richard) | `04-aplikasi/.../MopoScreenPreviews.kt` & `04-aplikasi/preview-mopo.html` | Opsi 2 pratinjau cepat siap: 8 Compose `@Preview` untuk Android Studio (`BUILD SUCCESSFUL`, 10/10 unit test) + pratinjau browser bersih 28 tempat/84 menu/37 TikTok (0 teks `dummy`, foto lokal offline) |
| `2026-12-16` | `data-lokal` (Raka), Manajer Proyek & `android-developer` (Dimas) | Direktur & `qa-tester` (Siti) | `03-desain/skema-akun-kebiasaan-backend-lokal.md`, `04-backend-lokal/`, `04-aplikasi/`, `04-aplikasi/preview-mopo.html` | Tahap 4b tuntas & lolos QC: Backend Lokal Python Stdlib (`04-backend-lokal/data/`, 4/4 tes lulus), Room v2 (`2.json`, 12 tabel, `MIGRATION_1_2`, PK komposit `favorites`), Login/Daftar/Logout (PBKDF2 + Android Keystore), Kebiasaan per Akun, Sync lokal + fallback 100% offline, 10 `@Preview` (`BUILD SUCCESSFUL`, 17/17 unit test lulus, 0 teks `dummy`) |
| `2026-12-16` | Manajer Proyek (Budi) | `qa-tester` (Siti Rahma) | `01-kebutuhan/`, `03-desain/`, `04-aplikasi/`, `04-backend-lokal/` | Direktur menyetujui masuk Tahap 5 (Pengujian QA): susun `skenario-uji.md`, perluas & jalankan unit test lokal, audit kode statis, serta susun `hasil-tes.md` dan `laporan-bug.md` secara faktual |
| `2026-12-21` | `qa-tester` (Siti Rahma) | Manajer Proyek & Direktur | `05-pengujian/skenario-uji.md`, `hasil-tes.md`, `laporan-bug.md` + 4 kelas unit test QA baru | Pengujian QA Putaran 1 selesai & lolos QC laporan: 38 skenario (`15` LULUS, `11` GAGAL, `12` `belum diuji`), 35 tes JVM (`31` LULUS, `4` GAGAL ekspos bug nyata), Backend `4/4` LULUS (+ 1 bug validasi sync), migrasi SQLite `v1→v2` PASS; ditemukan **13 bug nyata** (**2 Kritis:** `BUG-001` `MopoStrings` 266 param crash JVM & `BUG-002` crash `UNIQUE username`; **2 Tinggi:** `BUG-003` data v1 `local_default` terkunci & `BUG-004` sukses palsu `syncNow()`; **8 Sedang** `BUG-005`–`BUG-012`; **1 Rendah** `BUG-013`). Rekomendasi QA: **HOLD sebelum Tahap 6** hingga bug diperbaiki & diuji ulang |
| `2026-12-23` | `data-lokal`, `ui-ux-designer`, `android-developer`, `qa-tester` | Manajer Proyek & Direktur | `04-backend-lokal/`, `04-aplikasi/preview-mopo.html`, `04-aplikasi/app/`, `05-pengujian/` | Perbaikan 13 bug per divisi & Uji Ulang Regresi Putaran 2 selesai: **13/13 bug `Selesai`**, `assembleDebug testDebugUnitTest` **`BUILD SUCCESSFUL`**, **41/41 tes JVM LULUS**, **0 warning Kotlin**, Backend **10/10 LULUS**, `preview-mopo.html` `node --check` exit 0 & 0 `dummy`; skenario QA 26 LULUS / 0 GAGAL / 12 `belum diuji`. Rekomendasi QA: **LAYAK lanjut Tahap 6** |
| `2026-12-23` | Manajer Proyek (Budi) | `security-devops` (Fajar Hidayat) | `04-aplikasi/`, `04-backend-lokal/`, `05-pengujian/`, `templates/daftar-periksa-rilis.md` | Direktur menyetujui lanjut ke Tahap 6 (Keamanan): penugasan audit keamanan menyeluruh & penyiapan APK Debug + daftar periksa rilis untuk Gerbang Persetujuan 3 |
| `2026-12-23` | `security-devops` (Fajar Hidayat) | Manajer Proyek & Direktur | `06-keamanan-rilis/laporan-keamanan.md`, `catatan-build-apk.md`, `daftar-periksa-rilis.md`, `apk/mopo-v1.0.0-debug.apk` | Tahap 6 selesai & paket Tahap 7 siap (lolos QC): **0 Kritis, 0 Tinggi, 0 Sedang**, 4 Rendah (`SEC-001`–`SEC-004`), 4 Info (`SEC-005`–`SEC-008`); secret scan bersih; APK debug `26.878.592` byte (`25,63 MiB`, SHA-256 `EC87BE56...AFC1EC`) terverifikasi identik. Diajukan ke **Gerbang Persetujuan 3** |
| `2026-12-23` | Manajer Proyek (Budi) | `support-dokumentasi` (Lina Kartika) | `01-kebutuhan/`, `02-proposal/`, `03-desain/`, `04-aplikasi/CATATAN-DEV.md`, `04-backend-lokal/README.md`, `05-pengujian/hasil-tes.md`, `06-keamanan-rilis/` | Gerbang 3 DISETUJUI Direktur; penugasan Tahap 8 menyusun `user-guide.md`, `release-notes.md`, dan `project-handover.md` dalam **English** di `07-dukungan/` |
| `2026-12-23` | `support-dokumentasi` (Lina Kartika) | Manajer Proyek & Direktur | `07-dukungan/user-guide.md`, `release-notes.md`, `project-handover.md` | Tahap 8 selesai & lolos QC: 3 dokumen klien berbahasa **English** (`0` kata `dummy`, `0` rahasia/harga karangan, SHA-256 & status `not yet tested` akurat 100%) siap diserahkan bersama APK debug `v1.0.0` |

---

## 5. Tugas Tertunda, Risiko & Catatan Bug
- **Tugas Tertunda:**
  - `[x]` **Gerbang Persetujuan 2:** Disetujui Direktur (`2026-12-16`) dengan catatan hilangkan tulisan `dummy` pada aplikasi Android Tahap 4.
  - `[x]` **Tahap 4 (Pengembangan):** Selesai & lolos QC di `04-aplikasi/` oleh Dimas Wijaya (`BUILD SUCCESSFUL`, 10/10 unit test JVM lulus, 0 teks `dummy`).
  - `[x]` **Tahap 4b (Penambahan Fitur Direktur):** Selesai & lolos QC — Skema Room `v2` (`12` tabel, `MIGRATION_1_2`), Backend Lokal (`04-backend-lokal/data/`, 4/4 tes lulus), Login/Daftar/Logout & Pengaturan/Kebiasaan per Akun di `04-aplikasi/` (`BUILD SUCCESSFUL`, 17/17 unit test lulus, 10 `@Preview`) dan `preview-mopo.html` (0 teks `dummy`).
  - `[x]` **Tahap 5 (Pengujian QA):** Putaran 2 selesai & lolos — **13/13 bug `Selesai`**, `41/41` tes JVM lulus, `0` warning Kotlin, Backend `10/10` lulus, `preview-mopo.html` lolos.
  - `[x]` **Tahap 6 (Keamanan):** Selesai oleh Fajar Hidayat — `0 Kritis / 0 Tinggi / 0 Sedang`, 4 Rendah, 4 Info (`06-keamanan-rilis/laporan-keamanan.md`).
  - `[x]` **GERBANG PERSETUJUAN 3 (APK Debug & Izin GitHub):** **DISETUJUI** Direktur (`2026-12-23`); `git push` khusus `proyek/2026-12-mopo/` diizinkan setelah seluruh proses selesai.
  - `[x]` **Tahap 8 (Dukungan & Serah Terima):** Selesai & lolos QC — `user-guide.md`, `release-notes.md`, dan `project-handover.md` (English) di `07-dukungan/`.
  - `[ ]` **Inisialisasi Git Lokal, Commit & Push** khusus `proyek/2026-12-mopo/` ke `https://github.com/TokDETok/MOPO.git` (setelah Tahap 8 selesai & lolos QC).
  - `[ ]` Pengisian angka biaya jasa & estimasi waktu oleh Direktur pada salinan Word pribadi.
  - `[ ]` Menunggu data menu card & link review media sosial dari Direktur setelah riset selesai (dapat di-swap ke aset JSON katalog tanpa merusak data pengguna).
- **Risiko / Pemblokir (Blocker):**
  - Tidak ada pemblokir keamanan (0 temuan Kritis/Tinggi/Sedang). Catatan jujur tersisa: uji perangkat Android fisik/emulator API 26+, `connectedDebugAndroidTest`, Android Keystore runtime, live sync emulator/`adb reverse` ↔ `server.py`, dan verifikasi runtime `BUG-002/003/004/005/010` masih **`belum diuji`**. 4 temuan keamanan tingkat Rendah (`SEC-001`–`SEC-004`) tercatat untuk perbaikan opsional/lanjutan.
- **Status Pengujian Terakhir (Putaran 2, 2026-12-23):** `assembleDebug testDebugUnitTest: BUILD SUCCESSFUL, 41/41 tes LULUS, 0 warning Kotlin, app-debug.apk 26.878.592 byte; Backend test_backend.py 10/10 LULUS; preview-mopo.html node --check exit 0, 0 dummy; Skenario QA 26 LULUS, 0 GAGAL, 12 belum diuji (6 LULUS hanya via audit statis); BUG-002/003/004/005/010 terverifikasi statis, belum di runtime; UI/emulator/HP fisik: belum diuji.` *(Riwayat Putaran 1: `Unit test JVM Android (testDebugUnitTest, 9 kelas / 35 tes): 31/35 LULUS, 4 GAGAL (BUG-001, BUG-006, BUG-007, BUG-008); Backend Lokal (test_backend.py): 4/4 LULUS (+ probing ekspos BUG-011); Migrasi SQLite v1→v2 nyata: PASS; preview-mopo.html: node --check exit 0 & 0 kata dummy (+ audit ekspos BUG-012); Skenario Uji QA (38 TC): 15 LULUS, 11 GAGAL, 12 belum diuji; Uji UI instrumented (connectedDebugAndroidTest) & perangkat/emulator fisik API 26+: belum diuji`)*
- **Status `git push` ke GitHub:** `Diizinkan Direktur (eksekusi setelah Tahap 8 selesai)` *(khusus `proyek/2026-12-mopo/` ke `https://github.com/TokDETok/MOPO.git`)*
