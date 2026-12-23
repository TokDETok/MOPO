# Notulen Rapat — PT Sentat Sentut

> **Catatan:** Notulen lanjutan/final rapat kick-off proyek MOPO ini disusun dalam Bahasa Indonesia sebagai dokumen internal perusahaan berdasarkan fakta rapat, `proyek/2026-12-mopo/STATUS.md`, dan `proyek/2026-12-mopo/01-kebutuhan/client-requirements.md`. Tidak ada harga, tenggat, atau data rahasia yang ditambahkan di luar keputusan rapat.

---

## 1. Informasi Rapat
- **Judul / Topik Rapat:** Rapat Kick-off Final Proyek MOPO — Penetapan Kebutuhan & Arsitektur (Tahap 1: Kebutuhan)
- **Tanggal & Waktu:** 2026-12-09, 17:38–17:57 WIB *(melanjutkan sesi kick-off awal 16:46–17:39 WIB)*
- **Proyek Terkait:** MOPO (`proyek/2026-12-mopo/`) — Klien: Bapak Andik Budi Cahyo (PT. Web-based Development)
- **Tahap Proyek:** 1. Kebutuhan *(Menunggu Review Direktur sebelum lanjut ke Tahap 2: Proposal)*
- **Peserta:** Direktur (Pak Richard), Manajer Proyek (Budi Santoso), Sekretaris Pribadi / Notulis (Irene)

---

## 2. Ringkasan Eksekutif (Inti Rapat)
- **Klien & Konsep Aplikasi MOPO Disepakati:** Klien adalah **Bapak Andik Budi Cahyo — PT. Web-based Development**. MOPO adalah aplikasi pembuat keputusan tempat/pilihan makan untuk Mahasiswa, Kelompok Pertemanan/Kepanitiaan, dan Pencinta Kuliner yang bimbang di area Yogyakarta/DIY dengan katalog 25–50 titik harga riil tanpa mark-up.
- **Keputusan Final Arsitektur (Opsi A — 100% Lokal/Offline):** Pak Richard memutuskan MOPO tetap berjalan **100% lokal/offline dengan Room Database** sesuai standar `AGENTS.md` (Kotlin, Jetpack Compose Material 3, MVVM, `minSdk 26`, tanpa Firebase/backend/API eksternal/layanan berbayar). Group Decision memakai mode lokal *Pass-the-Phone* (< 3 menit) dan profil pengguna disimpan lokal di Room.
- **5 Fitur Wajib (MVP) & Catatan Data Dummy:** Ruang lingkup MVP mencakup filter kategori makanan (berkuah, gorengan, rebusan, bakaran) + anggaran + jarak/terdekat + Solo Decision < 60 detik dengan card menu dummy & link review media sosial dummy (data dummy/final akan diberikan Direktur kemudian), Local Group Poll < 3 menit, pencatatan & penghitungan pengeluaran makan pribadi (wajib MVP), profil lokal + favorit + riwayat keputusan, serta pengaturan 2 bahasa (English & Bahasa Indonesia).
- **Keputusan Bahasa & Repositori GitHub Mandiri:** Dokumen klien memakai **Bahasa Inggris** (`English`), aplikasi mendukung **2 bahasa (English & Bahasa Indonesia)**, dokumen internal tetap Bahasa Indonesia. Repositori GitHub khusus proyek adalah `https://github.com/TokDETok/MOPO.git` (mandiri di `proyek/2026-12-mopo/`, dilarang push isi `D:\Kantor_Mobile`).
- **Status Tahap 1 & Langkah Berikutnya:** Draf `01-kebutuhan/client-requirements.md` dan `STATUS.md` telah selesai disusun; menunggu review Direktur serta arahan data dummy dan ketentuan komersial untuk lanjut ke Tahap 2 (Proposal).

---

## 3. Pokok Pembahasan
1. **Identitas Klien, Segmen Pengguna & Konsep MOPO**
   - Klien proyek adalah **Bapak Andik Budi Cahyo** dari **PT. Web-based Development**.
   - Segmen pengguna mencakup **Mahasiswa** (uang saku terbatas, jeda kuliah singkat 30–60 menit, harga di aplikasi pesan-antar terbebani biaya antar/layanan), **Kelompok Pertemanan & Kepanitiaan** (sering berdebat 15–30 menit menentukan tempat makan bersama), serta **Pencinta Kuliner yang bimbang** (*choice overload*).
   - Area cakupan awal adalah **Yogyakarta / DIY** dengan katalog 25–50 titik tempat makan yang menampilkan harga riil tanpa mark-up.
   - Masalah bersama lintas segmen yang wajib dijawab: kebingungan memilih ragam makanan sekaligus kesulitan mencatat dan menghitung pengeluaran makan pribadi.
2. **Keputusan Arsitektur — Penyelesaian Konflik Firebase & Live Poll (Opsi A)**
   - Sempat teridentifikasi konflik antara kebutuhan awal (Firebase Auth & Live Poll lintas perangkat) dengan standar offline PT Sentat Sentut pada `AGENTS.md`.
   - Direktur memutuskan **Opsi A**: aplikasi tetap **100% lokal/offline** menggunakan **Room Database** (Kotlin, Jetpack Compose Material 3, MVVM, minimal Android 8.0 / `minSdk 26`), tanpa backend, Firebase, API eksternal, maupun layanan berbayar.
   - Group Decision disesuaikan ke mode lokal ***Pass-the-Phone*** di satu perangkat (< 3 menit) dan autentikasi/akun diganti menjadi **profil lokal** di Room Database.
3. **5 Fitur Wajib (MVP) & Catatan Khusus Data Dummy**
   - **(1) Filter Kategori Makanan & Solo Decision (< 60 detik):** Filter kategori (*berkuah, gorengan, rebusan, bakaran*), anggaran, dan jarak/terdekat (area Yogyakarta/DIY) dengan tampilan **card pilihan menu makanan dummy** dan **link review media sosial dummy** (dibuka eksternal via browser/aplikasi bawaan perangkat saat diklik, tanpa panggilan API).
   - **(2) Local Group Sync / Group Poll (< 3 menit):** Sesi pemungutan suara kelompok lokal (*Pass-the-Phone*) di satu perangkat tanpa internet/server.
   - **(3) Pencatatan & Penghitungan Pengeluaran Makan Pribadi (Wajib MVP):** Mencatat harga makanan yang dibeli dan menghitung ringkasan pengeluaran harian/mingguan/bulanan terhadap anggaran pribadi (disimpan di Room sebagai bilangan bulat `Long` Rupiah).
   - **(4) Profil Lokal, Favorit & Riwayat Keputusan:** Menyimpan profil lokal pengguna, daftar tempat makan favorit, dan riwayat keputusan solo maupun kelompok di Room.
   - **(5) Pengaturan 2 Bahasa (English & Bahasa Indonesia):** Pengaturan ganti bahasa tampilan aplikasi secara langsung antara **English** dan **Bahasa Indonesia**.
   - Direktur mencatat bahwa card pilihan menu makanan dan link review media sosial menggunakan **data dummy**, dan data dummy/final tambahan akan diberikan Direktur kemudian.
4. **Bahasa Dokumen & Repositori GitHub Khusus Proyek**
   - Dokumen menghadap klien disusun dalam **Bahasa Inggris** (`01-kebutuhan/client-requirements.md`), tampilan aplikasi mendukung **English & Bahasa Indonesia**, sementara dokumen internal (termasuk notulen ini dan `STATUS.md`) tetap **Bahasa Indonesia**.
   - Repositori GitHub khusus proyek adalah `https://github.com/TokDETok/MOPO.git`, dipasang mandiri di `proyek/2026-12-mopo/` (dilarang push seluruh isi `D:\Kantor_Mobile`). Inisialisasi dan `git push` tetap menunggu izin eksplisit Direktur.
5. **Kesiapan Dokumen Tahap 1 Menuju Tahap 2 (Proposal)**
   - Folder proyek `proyek/2026-12-mopo/`, `STATUS.md`, dan draf `01-kebutuhan/client-requirements.md` telah disiapkan oleh Manajer Proyek.
   - Menunggu review Direktur atas draf kebutuhan klien dan penetapan ketentuan komersial untuk memulai Tahap 2 (Proposal).

---

## 4. Keputusan Final Direktur (Pak Richard)
| No | Topik | Keputusan | Catatan |
| :--- | :--- | :--- | :--- |
| 1 | Identitas Klien & Konsep MOPO | Menetapkan klien **Bapak Andik Budi Cahyo — PT. Web-based Development** dengan konsep pembuat keputusan makan area Yogyakarta/DIY (25–50 titik harga riil tanpa mark-up). | Segmen: Mahasiswa, Kelompok Pertemanan/Kepanitiaan, Pencinta Kuliner bimbang. |
| 2 | Arsitektur Aplikasi (Opsi A vs B) | Memilih **Opsi A: 100% lokal/offline dengan Room Database** sesuai `AGENTS.md`. | Tanpa Firebase/backend/API eksternal/layanan berbayar; Group Decision memakai mode lokal *Pass-the-Phone* (< 3 menit); Profil lokal di Room. |
| 3 | Data Card Menu & Link Review Sosmed | Menggunakan **data dummy** untuk card pilihan menu makanan dan link review media sosial. | Data dummy/final tambahan akan diberikan Direktur kemudian; link review dibuka lewat browser/intent perangkat tanpa API. |
| 4 | Fitur Wajib (MVP) | Menetapkan **5 fitur wajib (MVP)** termasuk fitur **pencatatan & penghitungan pengeluaran makan pribadi** sebagai fitur wajib. | Mencakup: (1) Filter kategori/anggaran/jarak + Solo Decision < 60 detik + card menu & link review dummy, (2) Local Group Poll < 3 menit, (3) Pengeluaran makan pribadi, (4) Profil lokal, favorit & riwayat, (5) Pengaturan 2 bahasa. |
| 5 | Bahasa Dokumen & Aplikasi | Dokumen klien dalam **Bahasa Inggris**; antarmuka aplikasi mendukung **2 bahasa (English & Bahasa Indonesia)**. | Dokumen internal kantor tetap menggunakan Bahasa Indonesia. |
| 6 | Repositori GitHub Khusus Proyek | Menggunakan `https://github.com/TokDETok/MOPO.git` khusus dan mandiri untuk `proyek/2026-12-mopo/`. | Dilarang melakukan `git push` seluruh isi `D:\Kantor_Mobile`; `git push` wajib menunggu izin eksplisit Direktur. |

---

## 5. Daftar Tindak Lanjut (Action Items)
| No | Tugas / Tindak Lanjut | Penanggung Jawab | Status |
| :--- | :--- | :--- | :--- |
| 1 | Meninjau dan mengonfirmasi `proyek/2026-12-mopo/01-kebutuhan/client-requirements.md` serta memberi arahan untuk lanjut ke Tahap 2 (Proposal). | Direktur (Pak Richard) | `[ ] Belum` |
| 2 | Memberikan informasi/arahan terkait data dummy/final card pilihan menu makanan & link review media sosial. | Direktur (Pak Richard) | `[ ] Belum` |
| 3 | Menetapkan ketentuan komersial untuk Tahap 2 (Proposal): biaya jasa, skema pembayaran, estimasi tenggat, dan batas revisi. | Direktur (Pak Richard) | `[ ] Belum` |
| 4 | Menyusun dokumen Tahap 2 (Proposal) dan memperbarui `proyek/2026-12-mopo/STATUS.md` setelah review serta arahan Direktur diterima. | Manajer Proyek (Budi Santoso) | `[ ] Belum` |
| 5 | Menyusun notulen rapat review Gerbang Persetujuan 1 (Proposal) setelah dokumen proposal selesai ditinjau bersama Direktur. | Irene (`sekretaris-direktur`) | `[ ] Belum` |

---

## 6. Pertanyaan Terbuka / Hal Tertunda
- `[ ]` **Data Dummy Menu & Link Review Media Sosial dari Direktur:** Konfirmasi apakah Tahap 3 (Desain) dan Tahap 4 (Pengembangan) dapat menggunakan data placeholder dummy Yogyakarta yang terstruktur terlebih dahulu lalu ditukar/digabung ketika daftar dari Direktur tersedia, atau menunggu dataset dari Direktur sebelum masuk Tahap 4.
- `[ ]` **Ketentuan Komersial Tahap 2 (Proposal):** Biaya jasa, skema pembayaran, estimasi tenggat waktu pengerjaan, dan batas revisi — `[MENUNGGU PENETAPAN DIREKTUR]`.
- `[ ]` **Izin Git & Push ke GitHub:** Inisialisasi repo lokal mandiri di `proyek/2026-12-mopo/` dan `git push` ke `https://github.com/TokDETok/MOPO.git` menunggu izin eksplisit Direktur.

---

## 7. Dokumen & File Terkait
- `proyek/2026-12-mopo/notulen/2026-12-09-kickoff-mopo-final.md` *(notulen final rapat kick-off ini)*
- `notulen/2026-12-09-kickoff-mopo.md` *(notulen awal rapat kick-off MOPO)*
- `proyek/2026-12-mopo/STATUS.md` *(pusat informasi tunggal status proyek MOPO)*
- `proyek/2026-12-mopo/01-kebutuhan/client-requirements.md` *(dokumen kebutuhan klien MOPO dalam Bahasa Inggris)*
- `templates/notulen-rapat.md` *(templat standar notulen rapat PT Sentat Sentut)*
- `kantor-ui/status.json` *(status dashboard proyek & tim PT Sentat Sentut)*
