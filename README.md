# My Launcher (Prism Launcher) — v1.1 Golden Setup

Launcher Android kustom berbasis **Kotlin + Jetpack Compose** yang dirancang khusus untuk **Xiaomi 14T Pro** (layar 6.67" 20:9 AMOLED 144Hz & navigasi 3-tombol bawah), dengan **Theme Engine modular** sehingga konsep tema baru bisa ditambahkan kapan saja tanpa mengubah UI utama.

## 6 Tema Bawaan (Studio Tema Modular)
1. **Neumorphism** *(Default Siang)* — Lembut, bersih, bayangan halus (~20% lebih ringan untuk layar AMOLED)
2. **Frosted Glass** *(Default Malam)* — Kaca buram transparan dengan *inner dark scrim* & kilap tepi atas
3. **Midnight OLED** — Hitam pekat AMOLED hemat baterai
4. **Cyber Neon** — Futuristik gelap dengan garis neon cyan & magenta berpendar
5. **Claymorphism** — Empuk 3D pastel ala tanah liat modern
6. **Soft Sage** — Hijau sage organik yang tenang & nyaman di mata

## Fitur Utama (Golden Setup v1.1)
- **Widget Stack (Kartu Geser)** — Geser kiri/kanan di satu kartu ringkas: **Cuaca GPS + AQI** ↔ **Status Baterai / RAM / Storage** ↔ **Mode Fokus & Alarm Berikutnya**
- **Pop-up Folder** — Grup aplikasi rapi (otomatis mendeteksi **Keuangan** & **Hiburan** + bisa ditambah/diubah dari tekan-tahan ikon)
- **Notification Dots / Badge** — Badge notifikasi lokal di sudut ikon & folder *(opsional via Akses Notifikasi)*
- **Gesture Layar Utama** — **Swipe bawah** untuk buka panel notifikasi & **Double-tap** untuk kunci layar *(opsional via Accessibility Service, tidak membaca isi layar)*
- **Bentuk Ikon & Slider Presisi** — **Squircle** (default), **Rounded**, **Circle**, ukuran ikon (`44–68dp`), kekuatan blur (`Auto` / `0–20`), & jarak dock di atas 3-tombol navigasi
- **Smart Search + Kalkulator Instan** di App Drawer (mis. ketik `25000*4`, ketuk hasil untuk salin)
- **Hide Apps & Rename Label** — Sembunyikan aplikasi & ganti nama tampilan langsung dari tekan-tahan ikon
- **Backup & Restore JSON** — Ekspor / salin / pulihkan seluruh pengaturan, tema, folder & dock dalam 1 teks JSON
- **Haptic Feedback Halus** saat mengetuk menu, folder, & mengganti tema
- **Sinkronisasi Sistem (Non-Root)**:
  - Ikut **Mode Terang / Gelap HP** via izin ADB 1x (`adb shell pm grant id.mi14t.prismlauncher android.permission.WRITE_SECURE_SETTINGS`)
  - Sinkronisasi wallpaper ke sistem untuk aksen **Material You**
- **Pratinjau Web Interaktif:** buka `preview/index.html` di browser!

## Menambah Tema Baru
Lihat panduan singkat di [ADDING_THEMES.md](ADDING_THEMES.md).

## Build APK Otomatis
Workflow GitHub Actions berada di `.github/workflows/build-apk.yml`. Setiap *push* ke `main` otomatis menghasilkan artifact **`prism-launcher-debug-apk`** di tab **Actions**.
