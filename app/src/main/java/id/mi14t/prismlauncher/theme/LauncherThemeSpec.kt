package id.mi14t.prismlauncher.theme

import androidx.compose.ui.graphics.Color

/**
 * Surface rendering physics supported by the Prism Launcher Theme Engine.
 * Add new styles here if you invent a brand-new visual material in the future.
 */
enum class SurfaceStyle {
    /** Soft raised/inset dual-shadow surface (classic Neumorphism). */
    NEUMORPHIC,

    /** Translucent glass card with specular hairline border over blurred backdrop. */
    FROSTED_GLASS,

    /** Clean elevated card with subtle hairline border (ideal for OLED / Flat Minimal). */
    FLAT_ELEVATED,

    /** Dark translucent surface with glowing accent border (ideal for Cyberpunk / Neon themes). */
    OUTLINE_GLOW,

    /** Puffy 3D clay surface with soft outer drop shadow + inner glossy highlight & bevel. */
    CLAYMORPHIC
}

/**
 * Built-in procedural wallpapers that pair naturally with themes,
 * plus CUSTOM_GALLERY for any photo chosen by the user.
 */
enum class WallpaperPresetId(val id: String, val label: String, val isLight: Boolean) {
    SKYLINE_DAY_LIGHT("skyline_day", "Skyline Pagi (Lembut)", true),
    SKYLINE_NIGHT_TWILIGHT("skyline_night", "Skyline Senja", false),
    SOFT_MIST("soft_mist", "Kabut Hangat", true),
    OBSIDIAN_GLOW("obsidian_glow", "Obsidian AMOLED", false),
    CYBER_GRID("cyber_grid", "Cyber Grid", false),
    CLAY_PASTEL("clay_pastel", "Clay Pastel", true),
    SAGE_BOTANICAL("sage_botanical", "Sage Organik", true),
    CUSTOM_GALLERY("custom_gallery", "Foto Galeri HP", false);

    companion object {
        fun fromId(id: String): WallpaperPresetId =
            entries.firstOrNull { it.id == id } ?: SKYLINE_DAY_LIGHT
    }
}

/**
 * Self-contained contract describing a complete launcher theme.
 *
 * Adding a new theme concept to Prism Launcher only requires defining a new
 * [LauncherThemeSpec] instance and registering it in [ThemeRegistry.themes].
 */
data class LauncherThemeSpec(
    val id: String,
    val name: String,
    val subtitle: String,
    val author: String = "Built-in",
    val isLight: Boolean,
    val style: SurfaceStyle,
    val defaultWallpaper: WallpaperPresetId,
    // Palette
    val backgroundColor: Color,
    val backgroundOverlay: Color,
    val surfaceColor: Color,
    val surfaceElevatedColor: Color,
    val surfaceInsetColor: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val accentColor: Color,
    val borderColor: Color,
    val borderColorSubtle: Color,
    val shadowLightColor: Color,
    val shadowDarkColor: Color,
    val dangerColor: Color = Color(0xFFE05252),
    // Surface geometry & physics
    val cardCornerDp: Float = 24f,
    val pillCornerDp: Float = 50f,
    val iconTileCornerDp: Float = 20f,
    val iconTilePaddingDp: Float = 10f,
    val dockCornerDp: Float = 28f,
    val menuCornerDp: Float = 26f,
    val borderWidthDp: Float = 1f,
    val shadowOffsetDp: Float = 5f,
    val shadowBlurDp: Float = 10f,
    /** 0f = no blur on backdrop, 1f = strong frosted blur. */
    val backdropBlurStrength: Float = 0f,
    /** Alpha applied to translucent glass cards. */
    val glassAlpha: Float = 0.16f,
    /** Whether this theme wraps app icons into matching card tiles by default. */
    val defaultWrapIcons: Boolean = true,
    /** Preview swatch colors shown inside the Theme Picker card. */
    val previewSwatches: List<Color> = listOf(backgroundColor, surfaceColor, accentColor)
)
