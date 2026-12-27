package id.mi14t.prismlauncher.theme

import androidx.compose.ui.graphics.Color

/**
 * Central pluggable registry for all launcher themes.
 *
 * Cara menambah tema baru di kemudian hari:
 * 1. Buat `val NamaTema = LauncherThemeSpec(...)` di bawah ini.
 * 2. Daftarkan `NamaTema` ke dalam list `themes`.
 * 3. Tema baru akan otomatis muncul di menu "Pilih Tema" & jadwal Auto Siang/Malam!
 */
object ThemeRegistry {

    val Neumorphism = LauncherThemeSpec(
        id = "neumorphism",
        name = "Neumorphism",
        subtitle = "Lembut, timbul & bayangan halus",
        isLight = true,
        style = SurfaceStyle.NEUMORPHIC,
        defaultWallpaper = WallpaperPresetId.SKYLINE_DAY_LIGHT,
        backgroundColor = Color(0xFFECEAE4),
        backgroundOverlay = Color(0xBAEBE9E2),
        surfaceColor = Color(0xFFEDEBE5),
        surfaceElevatedColor = Color(0xFFF3F1EC),
        surfaceInsetColor = Color(0xFFE4E1DA),
        textPrimary = Color(0xFF282D33),
        textSecondary = Color(0xFF5D646E),
        accentColor = Color(0xFF3E638E),
        borderColor = Color(0xFFFFFFFF),
        borderColorSubtle = Color(0x408E8A80),
        shadowLightColor = Color(0xDDFDFCF9),
        shadowDarkColor = Color(0x99BEB9AE),
        cardCornerDp = 24f,
        iconTileCornerDp = 18f,
        iconTilePaddingDp = 10f,
        dockCornerDp = 28f,
        menuCornerDp = 24f,
        borderWidthDp = 0.8f,
        shadowOffsetDp = 4.5f,
        shadowBlurDp = 9f,
        backdropBlurStrength = 0.15f,
        glassAlpha = 0.90f,
        defaultWrapIcons = true,
        previewSwatches = listOf(Color(0xFFECEAE4), Color(0xFFF7F6F2), Color(0xFF282D33))
    )

    val FrostedGlass = LauncherThemeSpec(
        id = "frosted_glass",
        name = "Frosted Glass",
        subtitle = "Kaca buram transparan & border kilap",
        isLight = false,
        style = SurfaceStyle.FROSTED_GLASS,
        defaultWallpaper = WallpaperPresetId.SKYLINE_NIGHT_TWILIGHT,
        backgroundColor = Color(0xFF141B29),
        backgroundOverlay = Color(0x400E1420),
        surfaceColor = Color(0x2EFFFFFF),
        surfaceElevatedColor = Color(0x42FFFFFF),
        surfaceInsetColor = Color(0x240F1726),
        textPrimary = Color(0xFFF8FAFC),
        textSecondary = Color(0xFFD5DCE7),
        accentColor = Color(0xFF7EC8FF),
        borderColor = Color(0x7AFFFFFF),
        borderColorSubtle = Color(0x36FFFFFF),
        shadowLightColor = Color(0x33FFFFFF),
        shadowDarkColor = Color(0x66060B14),
        cardCornerDp = 24f,
        iconTileCornerDp = 18f,
        iconTilePaddingDp = 10f,
        dockCornerDp = 28f,
        menuCornerDp = 24f,
        borderWidthDp = 1f,
        shadowOffsetDp = 0f,
        shadowBlurDp = 12f,
        backdropBlurStrength = 0.85f,
        glassAlpha = 0.18f,
        defaultWrapIcons = true,
        previewSwatches = listOf(Color(0xFF1C2942), Color(0x55FFFFFF), Color(0xFF7EC8FF))
    )

    val MidnightOled = LauncherThemeSpec(
        id = "midnight_oled",
        name = "Midnight OLED",
        subtitle = "Hitam pekat AMOLED hemat baterai",
        isLight = false,
        style = SurfaceStyle.FLAT_ELEVATED,
        defaultWallpaper = WallpaperPresetId.OBSIDIAN_GLOW,
        backgroundColor = Color(0xFF000000),
        backgroundOverlay = Color(0x33000000),
        surfaceColor = Color(0xFF12151C),
        surfaceElevatedColor = Color(0xFF1A1F29),
        surfaceInsetColor = Color(0xFF0A0C10),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFF8E99AB),
        accentColor = Color(0xFF64B5F6),
        borderColor = Color(0xFF2B3445),
        borderColorSubtle = Color(0xFF1D2330),
        shadowLightColor = Color.Transparent,
        shadowDarkColor = Color(0x88000000),
        cardCornerDp = 22f,
        iconTileCornerDp = 17f,
        iconTilePaddingDp = 10f,
        dockCornerDp = 26f,
        menuCornerDp = 22f,
        borderWidthDp = 1f,
        shadowOffsetDp = 0f,
        shadowBlurDp = 0f,
        backdropBlurStrength = 0f,
        glassAlpha = 1f,
        defaultWrapIcons = true,
        previewSwatches = listOf(Color(0xFF000000), Color(0xFF151922), Color(0xFF64B5F6))
    )

    val CyberNeon = LauncherThemeSpec(
        id = "cyber_neon",
        name = "Cyber Neon",
        subtitle = "Futuristik dengan garis neon cyan & magenta",
        isLight = false,
        style = SurfaceStyle.OUTLINE_GLOW,
        defaultWallpaper = WallpaperPresetId.CYBER_GRID,
        backgroundColor = Color(0xFF070B14),
        backgroundOverlay = Color(0x52050812),
        surfaceColor = Color(0xB80E162B),
        surfaceElevatedColor = Color(0xD6152242),
        surfaceInsetColor = Color(0xCC060A15),
        textPrimary = Color(0xFFEAFBFF),
        textSecondary = Color(0xFF8AB4CC),
        accentColor = Color(0xFF00E5FF),
        borderColor = Color(0xCC00E5FF),
        borderColorSubtle = Color(0x55FF3CAC),
        shadowLightColor = Color(0x4400E5FF),
        shadowDarkColor = Color(0xAA000000),
        cardCornerDp = 20f,
        iconTileCornerDp = 16f,
        iconTilePaddingDp = 9f,
        dockCornerDp = 24f,
        menuCornerDp = 20f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 0f,
        shadowBlurDp = 10f,
        backdropBlurStrength = 0.35f,
        glassAlpha = 0.72f,
        defaultWrapIcons = true,
        previewSwatches = listOf(Color(0xFF070B14), Color(0xFF00E5FF), Color(0xFFFF3CAC))
    )

    val Claymorphism = LauncherThemeSpec(
        id = "claymorphism",
        name = "Claymorphism",
        subtitle = "Empuk 3D pastel ala tanah liat modern",
        isLight = true,
        style = SurfaceStyle.CLAYMORPHIC,
        defaultWallpaper = WallpaperPresetId.CLAY_PASTEL,
        backgroundColor = Color(0xFFEBE8FF),
        backgroundOverlay = Color(0x33F2EEFF),
        surfaceColor = Color(0xFFF6F4FF),
        surfaceElevatedColor = Color(0xFFFFFFFF),
        surfaceInsetColor = Color(0xFFE4E0FA),
        textPrimary = Color(0xFF2B2552),
        textSecondary = Color(0xFF6B6593),
        accentColor = Color(0xFF6C5CE7),
        borderColor = Color(0xFFFFFFFF),
        borderColorSubtle = Color(0x449B8FF5),
        shadowLightColor = Color(0xE6FFFFFF),
        shadowDarkColor = Color(0x667C6FD6),
        cardCornerDp = 28f,
        iconTileCornerDp = 22f,
        iconTilePaddingDp = 10f,
        dockCornerDp = 32f,
        menuCornerDp = 28f,
        borderWidthDp = 1.2f,
        shadowOffsetDp = 5f,
        shadowBlurDp = 12f,
        backdropBlurStrength = 0f,
        glassAlpha = 0.96f,
        defaultWrapIcons = true,
        previewSwatches = listOf(Color(0xFFEBE8FF), Color(0xFFFFA8C5), Color(0xFF6C5CE7))
    )

    val SoftSage = LauncherThemeSpec(
        id = "soft_sage",
        name = "Soft Sage",
        subtitle = "Hijau sage organik, tenang & nyaman di mata",
        isLight = true,
        style = SurfaceStyle.NEUMORPHIC,
        defaultWallpaper = WallpaperPresetId.SAGE_BOTANICAL,
        backgroundColor = Color(0xFFE4EAE3),
        backgroundOverlay = Color(0x9CE5EBE3),
        surfaceColor = Color(0xFFEAF0E8),
        surfaceElevatedColor = Color(0xFFF2F6F0),
        surfaceInsetColor = Color(0xFFDAE2D8),
        textPrimary = Color(0xFF223127),
        textSecondary = Color(0xFF566B5D),
        accentColor = Color(0xFF4A7C59),
        borderColor = Color(0xD9FFFFFF),
        borderColorSubtle = Color(0x3D637A69),
        shadowLightColor = Color(0xDDF9FCF7),
        shadowDarkColor = Color(0x8CAAB8A8),
        cardCornerDp = 26f,
        iconTileCornerDp = 19f,
        iconTilePaddingDp = 10f,
        dockCornerDp = 30f,
        menuCornerDp = 24f,
        borderWidthDp = 0.9f,
        shadowOffsetDp = 4f,
        shadowBlurDp = 9f,
        backdropBlurStrength = 0.1f,
        glassAlpha = 0.92f,
        defaultWrapIcons = true,
        previewSwatches = listOf(Color(0xFFE4EAE3), Color(0xFF8CAE94), Color(0xFF4A7C59))
    )

    /**
     * Daftar seluruh tema yang tersedia di menu "Pilih Tema".
     * Cukup tambahkan objek LauncherThemeSpec baru ke list ini!
     */
    val themes: List<LauncherThemeSpec> = listOf(
        Neumorphism,
        FrostedGlass,
        MidnightOled,
        CyberNeon,
        Claymorphism,
        SoftSage
    )

    val defaultDayTheme: LauncherThemeSpec = Neumorphism
    val defaultNightTheme: LauncherThemeSpec = FrostedGlass

    fun byId(id: String): LauncherThemeSpec =
        themes.firstOrNull { it.id == id } ?: Neumorphism

    /*
     * CONTOH TEMPLATE TEMA BARU (tinggal copy, ubah warna, lalu masukkan ke list `themes`):
     *
     * val CyberNeon = LauncherThemeSpec(
     *     id = "cyber_neon",
     *     name = "Cyber Neon",
     *     subtitle = "Garis neon futuristik",
     *     isLight = false,
     *     style = SurfaceStyle.OUTLINE_GLOW,
     *     defaultWallpaper = WallpaperPresetId.OBSIDIAN_GLOW,
     *     backgroundColor = Color(0xFF090B14),
     *     backgroundOverlay = Color(0x4405070E),
     *     surfaceColor = Color(0xAA101528),
     *     surfaceElevatedColor = Color(0xCC161E38),
     *     surfaceInsetColor = Color(0xCC070A12),
     *     textPrimary = Color(0xFFE6F7FF),
     *     textSecondary = Color(0xFF7FA6C9),
     *     accentColor = Color(0xFF00E5FF),
     *     borderColor = Color(0xFF00E5FF),
     *     borderColorSubtle = Color(0x5500E5FF),
     *     shadowLightColor = Color(0x3300E5FF),
     *     shadowDarkColor = Color(0xAA000000),
     * )
     */
}
