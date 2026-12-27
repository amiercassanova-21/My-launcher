package id.mi14t.prismlauncher.data

import android.content.Context
import android.content.SharedPreferences
import id.mi14t.prismlauncher.theme.LauncherThemeSpec
import id.mi14t.prismlauncher.theme.ThemeRegistry
import id.mi14t.prismlauncher.theme.WallpaperPresetId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Calendar

data class LauncherSettings(
    val selectedThemeId: String = ThemeRegistry.Neumorphism.id,
    val autoThemeByTime: Boolean = false,
    val dayThemeId: String = ThemeRegistry.defaultDayTheme.id,
    val nightThemeId: String = ThemeRegistry.defaultNightTheme.id,
    val dayStartHour: Int = 6,
    val nightStartHour: Int = 18,
    /** When null, the launcher automatically uses the active theme's default wallpaper. */
    val wallpaperOverrideId: String? = null,
    val wrapIcons: Boolean = true,
    val showAppLabels: Boolean = true,
    val showWeatherWidget: Boolean = true,
    val showQuickPills: Boolean = true,
    val gridColumns: Int = 4,
    val syncSystemDarkMode: Boolean = false,
    val syncMaterialYouWallpaper: Boolean = false,
    val dockPackages: List<String> = emptyList(),
    val homePackages: List<String> = emptyList(),
    val defaultsInitialized: Boolean = false
) {
    fun resolveActiveTheme(hourOfDay: Int = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)): LauncherThemeSpec {
        val targetId = if (autoThemeByTime) {
            val isDay = hourOfDay in dayStartHour until nightStartHour
            if (isDay) dayThemeId else nightThemeId
        } else {
            selectedThemeId
        }
        return ThemeRegistry.byId(targetId)
    }

    fun resolveWallpaperPreset(activeTheme: LauncherThemeSpec): WallpaperPresetId {
        return wallpaperOverrideId?.let { WallpaperPresetId.fromId(it) } ?: activeTheme.defaultWallpaper
    }
}

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("prism_launcher_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun load(): LauncherSettings {
        val dockRaw = prefs.getString("dock_packages", "") ?: ""
        val homeRaw = prefs.getString("home_packages", "") ?: ""
        return LauncherSettings(
            selectedThemeId = prefs.getString("selected_theme_id", ThemeRegistry.Neumorphism.id)
                ?: ThemeRegistry.Neumorphism.id,
            autoThemeByTime = prefs.getBoolean("auto_theme_by_time", false),
            dayThemeId = prefs.getString("day_theme_id", ThemeRegistry.defaultDayTheme.id)
                ?: ThemeRegistry.defaultDayTheme.id,
            nightThemeId = prefs.getString("night_theme_id", ThemeRegistry.defaultNightTheme.id)
                ?: ThemeRegistry.defaultNightTheme.id,
            dayStartHour = prefs.getInt("day_start_hour", 6),
            nightStartHour = prefs.getInt("night_start_hour", 18),
            wallpaperOverrideId = prefs.getString("wallpaper_override_id", null),
            wrapIcons = prefs.getBoolean("wrap_icons", true),
            showAppLabels = prefs.getBoolean("show_app_labels", true),
            showWeatherWidget = prefs.getBoolean("show_weather_widget", true),
            showQuickPills = prefs.getBoolean("show_quick_pills", true),
            gridColumns = prefs.getInt("grid_columns", 4).coerceIn(4, 5),
            syncSystemDarkMode = prefs.getBoolean("sync_system_dark_mode", false),
            syncMaterialYouWallpaper = prefs.getBoolean("sync_material_you", false),
            dockPackages = dockRaw.split(",").filter { it.isNotBlank() },
            homePackages = homeRaw.split(",").filter { it.isNotBlank() },
            defaultsInitialized = prefs.getBoolean("defaults_initialized", false)
        )
    }

    private fun update(transform: (LauncherSettings) -> LauncherSettings) {
        val next = transform(_settings.value)
        _settings.value = next
        prefs.edit()
            .putString("selected_theme_id", next.selectedThemeId)
            .putBoolean("auto_theme_by_time", next.autoThemeByTime)
            .putString("day_theme_id", next.dayThemeId)
            .putString("night_theme_id", next.nightThemeId)
            .putInt("day_start_hour", next.dayStartHour)
            .putInt("night_start_hour", next.nightStartHour)
            .putString("wallpaper_override_id", next.wallpaperOverrideId)
            .putBoolean("wrap_icons", next.wrapIcons)
            .putBoolean("show_app_labels", next.showAppLabels)
            .putBoolean("show_weather_widget", next.showWeatherWidget)
            .putBoolean("show_quick_pills", next.showQuickPills)
            .putInt("grid_columns", next.gridColumns)
            .putBoolean("sync_system_dark_mode", next.syncSystemDarkMode)
            .putBoolean("sync_material_you", next.syncMaterialYouWallpaper)
            .putString("dock_packages", next.dockPackages.joinToString(","))
            .putString("home_packages", next.homePackages.joinToString(","))
            .putBoolean("defaults_initialized", next.defaultsInitialized)
            .apply()
    }

    fun selectTheme(themeId: String) = update {
        it.copy(selectedThemeId = themeId, autoThemeByTime = false, wallpaperOverrideId = null)
    }

    fun setAutoThemeByTime(enabled: Boolean) = update {
        it.copy(autoThemeByTime = enabled, wallpaperOverrideId = if (enabled) null else it.wallpaperOverrideId)
    }

    fun setDayTheme(themeId: String) = update { it.copy(dayThemeId = themeId) }
    fun setNightTheme(themeId: String) = update { it.copy(nightThemeId = themeId) }
    fun setScheduleHours(dayStart: Int, nightStart: Int) = update {
        it.copy(dayStartHour = dayStart.coerceIn(4, 11), nightStartHour = nightStart.coerceIn(16, 22))
    }

    fun setWallpaperOverride(presetId: WallpaperPresetId?) = update {
        it.copy(wallpaperOverrideId = presetId?.id)
    }

    fun setWrapIcons(enabled: Boolean) = update { it.copy(wrapIcons = enabled) }
    fun setShowAppLabels(enabled: Boolean) = update { it.copy(showAppLabels = enabled) }
    fun setShowWeatherWidget(enabled: Boolean) = update { it.copy(showWeatherWidget = enabled) }
    fun setShowQuickPills(enabled: Boolean) = update { it.copy(showQuickPills = enabled) }
    fun setGridColumns(columns: Int) = update { it.copy(gridColumns = columns.coerceIn(4, 5)) }
    fun setSyncSystemDarkMode(enabled: Boolean) = update { it.copy(syncSystemDarkMode = enabled) }
    fun setSyncMaterialYouWallpaper(enabled: Boolean) = update { it.copy(syncMaterialYouWallpaper = enabled) }

    fun initializeDefaultApps(dock: List<String>, home: List<String>) = update {
        if (it.defaultsInitialized) it
        else it.copy(dockPackages = dock, homePackages = home, defaultsInitialized = true)
    }

    fun toggleHomePin(packageName: String) = update { current ->
        val list = current.homePackages.toMutableList()
        if (list.contains(packageName)) list.remove(packageName) else list.add(packageName)
        current.copy(homePackages = list)
    }

    fun toggleDockPin(packageName: String) = update { current ->
        val list = current.dockPackages.toMutableList()
        if (list.contains(packageName)) {
            list.remove(packageName)
        } else {
            if (list.size >= 4) list.removeAt(0)
            list.add(packageName)
        }
        current.copy(dockPackages = list)
    }
}
