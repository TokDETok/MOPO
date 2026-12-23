# Backend Lokal MOPO (`04-backend-lokal`)

Layanan backend lokal mandiri untuk proyek **MOPO** (PT Sentat Sentut — Klien: Bapak Andik Budi Cahyo, PT. Web-based Development) yang menyimpan akun pengguna, pengaturan per akun, dan kebiasaan makan per akun langsung di dalam hierarki folder proyek ini.

- **Teknologi:** 100% **Python 3 Standard Library** (`http.server`, `sqlite3`, `hashlib`, `hmac`, `secrets`) — **tanpa `pip install`**, tanpa Firebase, tanpa server cloud, tanpa layanan berbayar.
- **Lokasi Penyimpanan Data:**
  - `04-backend-lokal/data/mopo_backend.db` — database SQLite utama (WAL mode, `foreign_keys = ON`).
  - `04-backend-lokal/data/accounts/<username>.json` — salinan JSON per akun yang rapi dibaca (**bebas 100% dari password, hash, salt, maupun token sesi**).

---

## 1. Cara Menjalankan Server Lokal

Buka terminal **PowerShell** di folder `04-backend-lokal`:

```powershell
cd D:\Kantor_Mobile\proyek\2026-12-mopo\04-backend-lokal
py server.py
```

Server aktif secara default pada **`http://127.0.0.1:8085`** (*loopback-only*, tidak terekspos ke jaringan Wi-Fi/LAN).

### Peta URL Backend Lokal (Selaras `network_security_config.xml`)

Sesuai kebijakan keamanan Android **loopback-only** pada `04-aplikasi/app/src/main/res/xml/network_security_config.xml`, lalu lintas HTTP *cleartext* hanya diizinkan ke host lokal (`10.0.2.2`, `127.0.0.1`, dan `localhost`). Alamat IP LAN/Wi-Fi sengaja ditolak oleh konfigurasi keamanan dan validasi aplikasi Android agar data lokal tidak melintas di jaringan nirkabel.

| Lingkungan Pengujian | Persiapan | URL di Aplikasi / Browser |
| :--- | :--- | :--- |
| **Pratinjau Browser** (`preview-mopo.html`) | Jalankan `py server.py` | `http://127.0.0.1:8085` |
| **Emulator Android (AVD)** | Jalankan `py server.py` | `http://10.0.2.2:8085` |
| **HP Android Fisik (USB)** | Jalankan `py server.py` + `adb reverse tcp:8085 tcp:8085` | `http://127.0.0.1:8085` *(diatur di `SCR-09`)* |

### Panduan Pengujian HP Android Fisik via USB (`adb reverse`)

1. Aktifkan **USB Debugging** pada HP Android dan sambungkan ke komputer menggunakan kabel USB.
2. Pastikan server backend lokal tetap berjalan pada loopback default (`py server.py` di `127.0.0.1:8085`).
3. Teruskan port lokal melalui ADB di PowerShell:
   ```powershell
   adb reverse tcp:8085 tcp:8085
   ```
4. Buka layar **`SCR-09` (Profil & Pengaturan)** di aplikasi MOPO, masukkan **`http://127.0.0.1:8085`** pada kolom **Alamat Server Lokal**, lalu ketuk **Simpan URL**.
5. *(Opsional)* Setelah selesai pengujian, hapus penerusan port dengan `adb reverse --remove tcp:8085`.

---

## 2. Cara Menjalankan Pengujian Otomatis Backend

```powershell
cd D:\Kantor_Mobile\proyek\2026-12-mopo\04-backend-lokal
py -m unittest test_backend.py -v
```

---

## 3. Daftar Endpoint REST JSON

| Metode & Path | Auth | Fungsi |
| :--- | :--- | :--- |
| `GET /api/health` | Publik | Cek status server lokal & lokasi penyimpanan |
| `POST /api/auth/register` | Publik | Daftar akun baru + buat pengaturan & kebiasaan awal + terbitkan token Bearer |
| `POST /api/auth/login` | Publik | Masuk akun (verifikasi PBKDF2-HMAC-SHA256 + salt 16-byte) |
| `POST /api/auth/logout` | Bearer | Keluar akun & mencabut token sesi |
| `GET /api/account/me` | Bearer | Ambil profil akun, pengaturan, dan ringkasan kebiasaan terbaru |
| `PUT /api/account/settings` | Bearer | Simpan perubahan bahasa, tema, area DIY default, dan bujet harian/bulanan |
| `GET /api/account/habits` | Bearer | Ambil ringkasan kebiasaan makan & 20 aktivitas terbaru |
| `POST /api/account/habits/event` | Bearer | Catat event keputusan/pengeluaran secara idempoten & hitung ulang kebiasaan |
| `PUT /api/account/sync` | Bearer | Sinkronisasi 2 arah *Last-Write-Wins* antara aplikasi Android (Room v2) & backend lokal |

## 4. Catatan Keamanan
- Server secara default hanya mengikat alamat *loopback* (`127.0.0.1:8085`) dan pengujian HP fisik wajib memakai `adb reverse tcp:8085 tcp:8085` → `http://127.0.0.1:8085` agar selaras dengan kebijakan *cleartext loopback-only* di `network_security_config.xml` Android.
- CORS dibatasi ketat hanya untuk origin lokal (`http(s)://127.0.0.1`, `http(s)://localhost`, atau `null` dari `file://`); origin domain asing tidak mendapat header `Access-Control-Allow-Origin`.
- Kata sandi di-hash menggunakan **PBKDF2-HMAC-SHA256** (`120.000` iterasi, kunci `32 byte`) + **salt acak `16 byte`** per akun (verifikasi *constant-time*).
- Token sesi Bearer disimpan hanya dalam bentuk **hash SHA-256** di tabel `sessions` dengan masa berlaku 30 hari dan pencabutan saat keluar akun.
- Seluruh nilai nominal Rupiah dan metrik kebiasaan divalidasi ketat sebagai bilangan bulat bukan boolean (`dailyBudgetIdr`: `5.000..50.000.000`, `monthlyBudgetIdr`: `daily..500.000.000`, `avgMealSpendIdr`: `0..50.000.000`, `categoryCounts`: `0..1.000.000`).
- Mirror JSON di `data/accounts/<username>.json` ditulis secara atomik (`.tmp` → `os.replace`) dengan validasi path anti *path traversal*, dan tidak pernah memuat kata sandi, hash, salt, atau token.
