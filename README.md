# My Launcher (Prism Launcher)

Launcher Android kustom berbasis **Kotlin + Jetpack Compose** yang dirancang khusus untuk **Xiaomi 14T Pro** (layar 20:9 AMOLED 144Hz & navigasi 3-tombol bawah), dengan **Theme Engine modular** sehingga tema baru bisa ditambahkan kapan saja tanpa mengubah UI utama.

## 6 Tema Bawaan (Bisa Dipilih Bebas di Menu Studio Tema)
1. **Neumorphism** — Putih/abu hangat lembut dengan bayangan timbul & *inner shadow* cekung
2. **Frosted Glass** — Kaca buram transparan dengan *specular border* tipis
3. **Midnight OLED** — Hitam pekat AMOLED hemat baterai
4. **Cyber Neon** — Futuristik gelap dengan garis neon cyan & magenta berpendar
5. **Claymorphism** — Empuk 3D pastel ala tanah liat modern
6. **Soft Sage** — Hijau sage organik yang tenang & nyaman di mata

## Fitur Utama
- **Studio Tema Modular** — Pilih tema secara manual **atau** aktifkan mode **Otomatis Siang / Malam** (bebas pilih tema siang & tema malam)
- **Lokasi GPS Otomatis & Cuaca Real-Time** — Mendeteksi kota dari HP + suhu, ramalan jam, peluang hujan, dan AQI via **Open-Meteo** (gratis tanpa API key)
- **Icon Wrapping Otomatis** — Semua ikon aplikasi (termasuk m-banking & app lokal) dibungkus seragam mengikuti tema aktif (bisa ON/OFF, grid 4 atau 5 kolom)
- **Wallpaper & Cached Blur 120–144Hz** — Pilihan wallpaper bawaan per tema atau foto dari Galeri HP dengan blur *cached StackBlur* yang ringan
- **Sinkronisasi Sistem (Non-Root)**:
  - Ikut **Mode Terang / Gelap HP** via izin ADB 1x (`adb shell pm grant id.mi14t.prismlauncher android.permission.WRITE_SECURE_SETTINGS`)
  - Sinkronisasi wallpaper ke sistem untuk aksen **Material You**
- **Build APK Otomatis** — Sudah dilengkapi workflow **GitHub Actions** (`.github/workflows/build-apk.yml`)

## Menambah Tema Baru
Lihat panduan singkat di [ADDING_THEMES.md](ADDING_THEMES.md).

## Build Manual
```bash
gradle assembleDebug
```
Hasil APK berada di `app/build/outputs/apk/debug/app-debug.apk`.
