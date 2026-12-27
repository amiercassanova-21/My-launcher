# Cara Menambah Konsep Tema Baru di Prism Launcher

Prism Launcher dirancang dengan **Theme Engine modular**, sehingga setiap kali kamu ingin menambah konsep tema baru (misalnya **Cyber Neon**, **Claymorphism**, **Soft Sage**, atau **Retro Terminal**), kamu **tidak perlu mengubah kode layar Home, App Drawer, atau Menu**.

## Langkah Singkat (3 Langkah)

1. Buka file [`ThemeRegistry.kt`](app/src/main/java/id/mi14t/prismlauncher/theme/ThemeRegistry.kt).
2. Buat objek `LauncherThemeSpec` baru (contoh di bawah).
3. Daftarkan objek tersebut ke dalam list `themes`.

Setelah APK di-build ulang, tema baru akan **otomatis muncul** di:
- Menu **Studio Tema** (lengkap dengan kartu preview mini)
- Opsi **Tema Siang** & **Tema Malam** pada mode Otomatis

---

## Pilihan `SurfaceStyle` yang Sudah Siap Pakai

| `SurfaceStyle` | Efek Visual |
| :--- | :--- |
| `NEUMORPHIC` | Timbul & cekung lembut dengan bayangan ganda (seperti referensi pertama) |
| `FROSTED_GLASS` | Kaca buram transparan dengan border kilap tipis (seperti referensi kedua) |
| `FLAT_ELEVATED` | Kartu solid bersih + border tipis (hemat baterai untuk layar AMOLED) |
| `OUTLINE_GLOW` | Kartu gelap transparan dengan efek garis berpendar (dipakai **Cyber Neon**) |
| `CLAYMORPHIC` | Kartu 3D empuk pastel dengan bayangan luar & kilap dalam (dipakai **Claymorphism**) |

---

## Contoh: Menambah Tema "Cyber Neon"

```kotlin
val CyberNeon = LauncherThemeSpec(
    id = "cyber_neon",
    name = "Cyber Neon",
    subtitle = "Garis neon futuristik",
    isLight = false,
    style = SurfaceStyle.OUTLINE_GLOW,
    defaultWallpaper = WallpaperPresetId.OBSIDIAN_GLOW,
    backgroundColor = Color(0xFF090B14),
    backgroundOverlay = Color(0x4405070E),
    surfaceColor = Color(0xCC101528),
    surfaceElevatedColor = Color(0xCC182240),
    surfaceInsetColor = Color(0xCC070A12),
    textPrimary = Color(0xFFE6F7FF),
    textSecondary = Color(0xFF7FA6C9),
    accentColor = Color(0xFF00E5FF),
    borderColor = Color(0xFF00E5FF),
    borderColorSubtle = Color(0x5500E5FF),
    shadowLightColor = Color(0x3300E5FF),
    shadowDarkColor = Color(0xAA000000),
    backdropBlurStrength = 0.4f,
    previewSwatches = listOf(Color(0xFF090B14), Color(0xFF182240), Color(0xFF00E5FF))
)
```

Lalu masukkan ke `themes`:

```kotlin
val themes: List<LauncherThemeSpec> = listOf(
    Neumorphism,
    FrostedGlass,
    MidnightOled,
    CyberNeon,
    Claymorphism,
    SoftSage,
    TemaBaruMu
)
```

---

## Mengaktifkan Sinkronisasi Mode Terang / Gelap ke Sistem (Opsional, Non-Root)

Agar saat tema berubah terang ↔ gelap, aplikasi sistem (Pengaturan, WhatsApp, Chrome, dll.) ikut berganti Light/Dark Mode secara otomatis di Xiaomi 14T Pro:

```bash
adb shell pm grant id.mi14t.prismlauncher android.permission.WRITE_SECURE_SETTINGS
```

Cukup dijalankan **sekali** lewat laptop (USB Debugging aktif). Setelah itu, aktifkan sakelar **"Ikut Mode Terang / Gelap HP"** di dalam **Studio Tema**.
