# Panduan manual: memasang Something TV

Panduan ini untuk yang mengerjakan sendiri tanpa AI agent. Kalau punya AI agent,
lihat [AGENTS.md](../AGENTS.md) — agent akan menuntun langkah yang sama.

> [!WARNING]
> **Risiko ditanggung sendiri.** Langkah-langkah di sini mengubah pengaturan TV kamu.
> Proyek ini diberikan apa adanya tanpa jaminan; segala akibatnya sepenuhnya tanggung
> jawab kamu. Cek dulu bagian **Kompatibilitas** di [README](../README.md#kompatibilitas)
> untuk tahu apakah TV kamu sudah pernah dites.

**Isi**
1. [Kenali jenis TV kamu](#1-kenali-jenis-tv-kamu)
2. [Nyalakan USB debugging di TV](#2-nyalakan-usb-debugging-di-tv)
3. [Siapkan PC](#3-siapkan-pc)
4. [Pasang dan jadikan Home](#4-pasang-dan-jadikan-home)
5. [Debloat (opsional)](#5-debloat-opsional)
6. [Atur di TV](#6-atur-di-tv)
7. [Tanpa PC](#tanpa-pc)
8. [Mengembalikan seperti semula](#mengembalikan-seperti-semula)
9. [Masalah yang sering terjadi](#masalah-yang-sering-terjadi)

Waktu yang dibutuhkan: sekitar 20–30 menit.

---

## 1. Kenali jenis TV kamu

Ada dua jenis, dan caranya sedikit berbeda:

| | **Android TV** | **Google TV** |
|---|---|---|
| Ciri layar utama | Baris aplikasi + kanal rekomendasi, tulisan "Apps" | Tab **Beranda / Untuk Anda / Aplikasi**, logo "Google TV" di pojok |
| Contoh | TCL BeyondTV, Sharp, Philips lama | Chromecast with Google TV, Xiaomi TV A, TCL/Hisense terbaru, Sony |
| Cara jadi Home | Launcher bawaan dimatikan | Layanan **Something TV Home button** |

Cek versi Android: **Setelan → Sistem (atau Preferensi Perangkat) → Tentang**.
Something TV butuh **Android 9 atau lebih baru**.

## 2. Nyalakan USB debugging di TV

Nama menu bisa sedikit berbeda per merek.

**Google TV**
1. **Setelan → Sistem → Tentang**, scroll ke **Build OS Android TV**, klik **7 kali**
   sampai muncul "Anda sekarang adalah developer".
2. Kembali ke **Setelan → Sistem → Opsi developer**, nyalakan **Debugging USB**.

**Android TV (misalnya TCL)**
1. **Setelan → Preferensi Perangkat → Tentang**, klik **Build** **7 kali**.
2. **Setelan → Preferensi Perangkat → Opsi developer**, nyalakan **Debugging USB**
   (di TCL kadang bernama *ADB debugging*).

**Catat alamat IP TV:** **Setelan → Jaringan & Internet → (nama Wi-Fi)**, misalnya
`192.168.1.20`. PC dan TV harus tersambung ke **Wi-Fi / router yang sama**.

## 3. Siapkan PC

1. **Unduh repo ini:** tombol hijau **Code → Download ZIP**, lalu ekstrak.
2. **Unduh APK:** buka halaman **Releases** repo ini, unduh `SomethingTV-x.y.z.apk`
   ke folder **Downloads**.
3. **Unduh adb (Platform-Tools)** dari
   <https://developer.android.com/tools/releases/platform-tools>
   - **Windows:** unduh versi Windows, ekstrak sehingga ada folder
     `platform-tools` **di dalam folder repo** (sejajar dengan `README.md`).
   - **macOS:** `brew install android-platform-tools`, atau ekstrak seperti di atas.
   - **Linux:** `sudo apt install adb`, atau ekstrak seperti di atas.

## 4. Pasang dan jadikan Home

**Windows:** buka folder `scripts\windows`, klik dua kali **`setup.bat`**.
Kalau muncul "Windows protected your PC", klik **More info → Run anyway**.

**macOS / Linux:** buka Terminal di folder repo, lalu:

```bash
chmod +x scripts/mac-linux/*.sh
```

```bash
./scripts/mac-linux/setup.sh
```

Skrip akan:
1. Menanyakan **IP TV**.
2. Menyambung ke TV. **Di TV muncul "Izinkan debugging USB?"** → centang
   **Selalu izinkan dari komputer ini** → **OK**.
3. Memasang APK.
4. Mengecek jenis TV:
   - **Google TV:** menanyakan izin menyalakan layanan *Something TV Home button*.
     Google TV tetap terpasang di belakang supaya **mic Google Assistant tetap jalan**.
   - **Android TV:** menanyakan izin mematikan launcher bawaan, lalu menjadikan
     Something TV sebagai Home. Kalau gagal, launcher bawaan otomatis dinyalakan lagi.

Selesai: tekan **Home** di remote, Something TV muncul.

## 5. Debloat (opsional)

Debloat mematikan aplikasi bawaan yang memakan RAM (telemetri, iklan, demo toko,
aplikasi yang tidak dipakai). Aplikasi **tidak dihapus**, hanya dinonaktifkan, dan
bisa dikembalikan kapan saja.

1. Lihat apakah TV kamu ada di folder [`debloat-lists`](../debloat-lists).
   Kalau tidak ada, **jangan pakai daftar TV lain** — baca [DEBLOAT.md](DEBLOAT.md).
2. Jalankan `scripts\windows\debloat.bat` atau `./scripts/mac-linux/debloat.sh`.
3. Pilih daftar, ketik IP TV, baca daftarnya, jawab `y` untuk lanjut.
4. Baris **opsional** ditanyakan satu per satu. Contoh: mematikan Google Assistant
   akan membuat **tombol mic tidak jalan** — jawab `N` kalau masih dipakai.
5. **Restart TV** sekali setelah selesai.

## 6. Atur di TV

- **Jadwal sholat:** pilih kartu **Prayer times** di Home → **Location** → pilih kota.
  Waktu dihitung di TV (tanpa internet); bisa beda 1–3 menit dari jadwal masjid.
- **Urutan aplikasi:** **tahan OK** pada aplikasi → **Move in app row** → kiri/kanan → OK.
- **Sembunyikan widget, tema terang, ikon asli:** tombol **Customize** di Home.
- **Screensaver jam:** Customize → **Screen saver** → pilih **Something clock**
  (di sebagian TV menu ini tidak ada).
- **Media library:** saat pertama dibuka, pilih **Izinkan** akses media.

## Tanpa PC

Bisa, tanpa debloat.

> Jalur ini sudah dites di Google TV. Di Android TV (TCL dsb.) secara teori sama,
> tapi **belum dites**.

1. Izinkan pemasangan aplikasi:
   **Setelan → Aplikasi → Keamanan & batasan → Sumber tidak dikenal** → nyalakan untuk
   aplikasi yang akan dipakai memasang (Downloader atau file manager).
2. Pasang APK, pilih salah satu:
   - **Downloader** (Play Store, gratis): ketik link APK dari halaman Releases.
   - **Flashdisk:** salin APK ke flashdisk, buka dengan file manager di TV
     (misalnya *File Commander* atau *X-plore* dari Play Store).
3. Nyalakan **Setelan → Sistem (atau Preferensi Perangkat) → Aksesibilitas →
   Something TV Home button**.
4. Tekan **Home** di remote.

## Mengembalikan seperti semula

- **Tampilan:** jalankan `restore-launcher.bat` / `restore-launcher.sh`. Skrip ini
  menyalakan lagi launcher bawaan, mematikan layanan Home button, dan (kalau kamu mau)
  meng-uninstall Something TV.
  Tanpa PC: matikan layanan di Setelan → Aksesibilitas, lalu uninstall aplikasinya.
- **Debloat:** jalankan `restore.bat` / `restore.sh` dengan daftar yang sama.

## Masalah yang sering terjadi

| Masalah | Solusi |
|---|---|
| `unauthorized` / TV tidak menampilkan pop-up | Matikan lalu nyalakan lagi Debugging USB, jalankan skrip lagi, perhatikan layar TV. |
| `Could not connect` | PC dan TV harus satu Wi-Fi. Cek IP TV lagi (bisa berubah setelah router restart). |
| `adb was not found` | Folder `platform-tools` harus ada di dalam folder repo (lihat langkah 3). |
| Tombol Home masih ke layar Google TV | Cek Setelan → Aksesibilitas → *Something TV Home button* masih **Aktif**. Sebagian TV mematikannya setelah update. |
| Layar Google TV terlihat sekejap saat TV menyala | Normal di Google TV: Something TV langsung menggantikannya. |
| Mic tidak jalan | Jangan matikan Google Assistant (`katniss`) saat debloat. Pulihkan dengan `restore`. |
| Di Live TV antena, tombol BACK malah ganti channel | Itu perilaku aplikasi TV antena (kembali ke channel sebelumnya). Tekan **Home** untuk keluar. |
| Tombol Live TV langsung membuka aplikasi TV | Normal di TV yang menyimpan channel di aplikasinya sendiri (misalnya Xiaomi). |
| Baris aplikasi kosong sesaat | Daftar aplikasi dimuat beberapa detik setelah TV menyala. |
| Logo aplikasi tidak muncul | Hanya aplikasi populer yang punya logo monokrom; lainnya tampil abu-abu. Customize → App icons → **Original** untuk ikon asli. |
