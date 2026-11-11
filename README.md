# Something TV — Nothing-inspired launcher

Launcher Android TV / Google TV bergaya **Nothing OS**: hitam-putih, huruf dot-matrix,
aksen merah, tanpa rekomendasi film dan tanpa iklan di layar utama. Ringan untuk TV
dengan RAM kecil. Ditambah skrip **debloat** yang aman untuk membuat TV lebih lega.

> *English summary at the bottom.*

<!-- Screenshots: docs/images/home.png etc. (diambil dari TV asli) -->

## Fitur

- **Home** gaya Nothing: jam analog, tanggal dot-matrix, jadwal sholat, status Wi-Fi,
  pintasan Input/HDMI, Sleep timer, dan deretan aplikasi favorit.
- **Logo aplikasi monokrom** (Netflix, YouTube, Disney+, Vidio, dan lain-lain). Aplikasi
  lain otomatis ditampilkan abu-abu supaya tetap serasi.
- **All apps**, **Search**, **Quick settings** (volume, Wi-Fi, Bluetooth, input, gambar),
  **Live TV guide**, **Media library** & **pemutar video/musik/foto**.
- **Jadwal sholat offline** untuk 40 kota di Indonesia (metode Kemenag RI dan lainnya).
- **Tahan OK** pada aplikasi: pin ke Home, pindah urutan, info aplikasi.
- Tema gelap/terang, ikon monokrom/asli, screensaver jam.
- Ukuran APK sekitar 2 MB, memakai RAM jauh lebih sedikit dari layar utama Google TV.
- **Mic Google Assistant tetap jalan.**

> [!WARNING]
> **Gunakan dengan risiko sendiri.** Proyek ini dibuat oleh penggemar dan dibagikan apa
> adanya, tanpa jaminan apa pun. Mengaktifkan USB debugging, memasang aplikasi dari luar
> Play Store, mengganti layar utama, dan debloat **mengubah pengaturan TV kamu**. Segala
> risiko — termasuk TV bermasalah, fitur yang berhenti jalan, hilangnya garansi, atau
> kerugian lain — **sepenuhnya ditanggung oleh kamu sendiri**, bukan oleh pembuat atau
> kontributor proyek ini. Baca panduannya sampai selesai sebelum mulai, dan jangan
> lanjut kalau ragu.

## Kompatibilitas

**Sudah dites**

| TV | Sistem | Cara jadi Home | Debloat list |
|---|---|---|---|
| TCL BeyondTV2 (4K, 2 GB RAM) | Android TV 9 | Launcher bawaan dimatikan | [tcl-beyondtv2-androidtv9.txt](debloat-lists/tcl-beyondtv2-androidtv9.txt) |
| Xiaomi MiTV-MOSR4 (HD, 1,4 GB RAM) | Google TV (Android 11) | Layanan *Home button* | [xiaomi-mosr4-googletv11.txt](debloat-lists/xiaomi-mosr4-googletv11.txt) |

**Kemungkinan bisa, belum dites**

- TV lain dengan **Android TV 9 ke atas** atau **Google TV** yang memakai layar utama
  bawaan Google (tulisan "Apps", atau tab "Beranda / Aplikasi").
- Jalur **tanpa PC** di Android TV biasa (layanan *Home button* di Aksesibilitas).
- **Google TV versi baru (Android 12–14):** sebagian update dikabarkan membatasi aplikasi
  pengganti tombol Home. Kalau tombol Home tetap ke Google TV, laporkan di Issues.
- Tombol **Input, Picture, Live TV** di merek selain TCL dan Xiaomi akan membuka menu
  Setelan umum, bukan menu khusus merek.

**Mungkin tidak lancar**

- TV dengan **layar utama buatan merek sendiri** (misalnya Xiaomi PatchWall non-Google TV,
  sebagian Sharp/Philips): tombol Home kemungkinan jalan, tapi saat TV baru menyala layar
  merek itu yang muncul.

**Tidak didukung**

- **Android 8 ke bawah** (aplikasi tidak bisa dipasang).
- TV yang **bukan Android**: Samsung (Tizen), LG (webOS), Fire TV, Roku, Vidaa.

**Debloat** hanya untuk model yang ada di folder [`debloat-lists`](debloat-lists).
Jangan memakai daftar TV lain: buat daftar sendiri (lihat [docs/DEBLOAT.md](docs/DEBLOAT.md))
atau minta AI agent membuatkannya dengan aturan di [AGENTS.md](AGENTS.md).

**Bantu tambah daftar ini:** setelah mencoba, buka **Issues** dan tulis merek, tipe,
versi Android, cara yang dipakai, dan hasilnya (jalan / bermasalah).

## Cara pasang — pilih salah satu

### A. Pakai AI agent (Claude Code, Codex/ChatGPT, dsb.)

Clone repo ini, buka di agent kamu, lalu kirim:

```text
Baca AGENTS.md lalu bantu saya memasang Something TV di TV saya. IP TV saya: 192.168.x.x.
Tanyakan dulu sebelum mematikan aplikasi apa pun.
```

Agent akan mengikuti aturan aman di [AGENTS.md](AGENTS.md): cek merek & sistem TV,
pasang APK, jadikan Home dengan cara yang benar, dan debloat hanya setelah kamu setuju.

### B. Manual, dengan PC (Windows / Mac / Linux)

Ringkasnya:

1. Di TV: nyalakan **Developer options → USB debugging**, catat **alamat IP** TV.
2. Di PC: unduh repo ini (**Code → Download ZIP**) dan **SomethingTV-x.y.z.apk** dari
   halaman **Releases**, plus **Platform-Tools** (adb) dari Google.
3. Jalankan `scripts/windows/setup.bat` (klik dua kali) atau `scripts/mac-linux/setup.sh`.
   Skrip menanyakan IP TV, memasang APK, dan menjadikannya Home.
4. Opsional: `debloat.bat` / `debloat.sh` dengan daftar untuk TV kamu.

Langkah lengkap bergambar dan pemecahan masalah: **[docs/PANDUAN-MANUAL.md](docs/PANDUAN-MANUAL.md)**.

### C. Manual, tanpa PC

Bisa, cukup flashdisk atau aplikasi **Downloader** di TV: pasang APK, lalu nyalakan
**Something TV Home button** di Setelan → Aksesibilitas. Tanpa PC, debloat tidak bisa.
Lihat bagian *Tanpa PC* di [docs/PANDUAN-MANUAL.md](docs/PANDUAN-MANUAL.md#tanpa-pc).

## Mengembalikan seperti semula

- Tampilan: `restore-launcher.bat` / `restore-launcher.sh`, atau matikan layanan
  *Something TV Home button* di Setelan → Aksesibilitas, lalu uninstall aplikasinya.
- Debloat: `restore.bat` / `restore.sh` dengan daftar yang sama.

Tidak ada yang dihapus permanen: debloat hanya **menonaktifkan** aplikasi.

## Keamanan

- Debloat menolak paket di [debloat-lists/_never-disable.txt](debloat-lists/_never-disable.txt)
  (Play Services, Settings, remote, antena, dsb.).
- Layanan aksesibilitas hanya mendengar tombol Home dan memantau kapan layar utama
  bawaan muncul. **Tidak membaca isi layar**, tidak butuh internet, tidak mengirim data.
- Izin yang diminta: jaringan (status Wi-Fi), Bluetooth (status saja), data panduan TV,
  dan akses media (hanya saat membuka Media library).

## Build sendiri

Lihat [docs/BUILD.md](docs/BUILD.md).

## Lisensi & catatan

Kode: [MIT](LICENSE). Font Doto & Space Grotesk: SIL OFL 1.1. Proyek penggemar,
**tidak berafiliasi dengan Nothing**. Logo aplikasi milik pemiliknya masing-masing.
Detail: [NOTICE.md](NOTICE.md).

---

## English summary

**Something TV** is a Nothing OS–inspired launcher for Android TV and Google TV: black
and white, dot-matrix type, red accents, no recommendations or ads on Home. It ships with
safe, reversible **debloat** scripts.

- **With an AI coding agent:** clone the repo and ask it to follow [AGENTS.md](AGENTS.md).
- **By hand with a computer:** enable USB debugging on the TV, download the APK from
  Releases and Android Platform-Tools, then run `scripts/windows/setup.bat` or
  `scripts/mac-linux/setup.sh`. Full guide (Indonesian): [docs/PANDUAN-MANUAL.md](docs/PANDUAN-MANUAL.md).
- **Without a computer:** sideload the APK (USB stick or the Downloader app) and turn on
  *Something TV Home button* in Settings → Accessibility.
- **Undo:** `restore-launcher` for the Home screen, `restore` for debloat. Nothing is
  uninstalled by debloat; packages are only disabled.

**Compatibility:** tested on a TCL BeyondTV2 (Android TV 9) and a Xiaomi MiTV-MOSR4
(Google TV 11). Other Android TV 9+ and Google TV sets with Google's stock home screen will
likely work but are untested; TVs with a brand-made home screen may show it briefly at
boot; Android 8 and older, Tizen, webOS, Fire TV and Roku are not supported. Please report
results in Issues.

**Use at your own risk.** This is a fan project provided as is, without any warranty.
Enabling USB debugging, sideloading, replacing the home screen and debloating change your
TV's settings; any resulting problem, loss of features or warranty, or other damage is
entirely your own responsibility, not the authors' or contributors'.

Not affiliated with Nothing. Code MIT, fonts OFL. See [NOTICE.md](NOTICE.md).
