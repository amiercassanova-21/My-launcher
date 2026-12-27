package id.mi14t.prismlauncher.data

import android.content.Context
import android.content.SharedPreferences
import id.mi14t.prismlauncher.theme.LauncherThemeSpec
import id.mi14t.prismlauncher.theme.ThemeRegistry
import id.mi14t.prismlauncher.theme.WallpaperPresetId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import java.util.Calendar

data class AppFolder(
    val id: String,
    val name: String,
    val packages: List<String>
)

enum class IconShapeOption(val id: String, val label: String) {
    SQUIRCLE("squircle", "Squircle"),
    ROUNDED("rounded", "Rounded"),
    CIRCLE("circle", "Circle");

    fun cornerFraction(): Float = when (this) {
        SQUIRCLE -> 0.30f
        ROUNDED -> 0.22f
        CIRCLE -> 0.50f
    }

    companion object {
        fun fromId(id: String): IconShapeOption =
            entries.firstOrNull { it.id == id } ?: SQUIRCLE
    }
}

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
    // Golden Setup v1.1 precision options
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val iconSizeDp: Int = 58,
    /** -1 = follow active theme blurStrength automatically; 0..20 = manual override */
    val blurOverride: Int = -1,
    val dockBottomGapDp: Int = 10,
    val showNotificationDots: Boolean = true,
    val enableHaptics: Boolean = true,
    val showHiddenAppsInDrawer: Boolean = false,
    val hiddenPackages: Set<String> = emptySet(),
    val customLabels: Map<String, String> = emptyMap(),
    val folders: List<AppFolder> = emptyList(),
    // Non-root system sync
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

    fun resolveBlurStrength(activeTheme: LauncherThemeSpec): Float {
        return if (blurOverride >= 0) (blurOverride / 20f).coerceIn(0f, 1f) else activeTheme.backdropBlurStrength
    }

    fun displayLabel(packageName: String, fallback: String): String =
        customLabels[packageName]?.takeIf { it.isNotBlank() } ?: fallback
}

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences =
        context.getSharedPreferences("prism_launcher_prefs", Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(load())
    val settings: StateFlow<LauncherSettings> = _settings.asStateFlow()

    private fun load(): LauncherSettings {
        val dockRaw = prefs.getString("dock_packages", "") ?: ""
        val homeRaw = prefs.getString("home_packages", "") ?: ""
        val hiddenRaw = prefs.getString("hidden_packages", "") ?: ""
        val labelsRaw = prefs.getString("custom_labels_json", "{}") ?: "{}"
        val foldersRaw = prefs.getString("folders_json", "[]") ?: "[]"

        val customLabels = parseLabelsMap(labelsRaw)
        val folders = parseFoldersList(foldersRaw)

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
            iconShape = IconShapeOption.fromId(prefs.getString("icon_shape", "squircle") ?: "squircle"),
            iconSizeDp = prefs.getInt("icon_size_dp", 58).coerceIn(44, 68),
            blurOverride = prefs.getInt("blur_override", -1).coerceIn(-1, 20),
            dockBottomGapDp = prefs.getInt("dock_bottom_gap_dp", 10).coerceIn(4, 28),
            showNotificationDots = prefs.getBoolean("show_notification_dots", true),
            enableHaptics = prefs.getBoolean("enable_haptics", true),
            showHiddenAppsInDrawer = prefs.getBoolean("show_hidden_in_drawer", false),
            hiddenPackages = hiddenRaw.split(",").filter { it.isNotBlank() }.toSet(),
            customLabels = customLabels,
            folders = folders,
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
        save(next)
    }

    private fun save(next: LauncherSettings) {
        val labelsJson = JSONObject().apply {
            next.customLabels.forEach { (k, v) -> put(k, v) }
        }.toString()
        val foldersJson = JSONArray().apply {
            next.folders.forEach { folder ->
                put(JSONObject().apply {
                    put("id", folder.id)
                    put("name", folder.name)
                    put("packages", JSONArray(folder.packages))
                })
            }
        }.toString()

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
            .putString("icon_shape", next.iconShape.id)
            .putInt("icon_size_dp", next.iconSizeDp)
            .putInt("blur_override", next.blurOverride)
            .putInt("dock_bottom_gap_dp", next.dockBottomGapDp)
            .putBoolean("show_notification_dots", next.showNotificationDots)
            .putBoolean("enable_haptics", next.enableHaptics)
            .putBoolean("show_hidden_in_drawer", next.showHiddenAppsInDrawer)
            .putString("hidden_packages", next.hiddenPackages.joinToString(","))
            .putString("custom_labels_json", labelsJson)
            .putString("folders_json", foldersJson)
            .putBoolean("sync_system_dark_mode", next.syncSystemDarkMode)
            .putBoolean("sync_material_you", next.syncMaterialYouWallpaper)
            .putString("dock_packages", next.dockPackages.joinToString(","))
            .putString("home_packages", next.homePackages.joinToString(","))
            .putBoolean("defaults_initialized", next.defaultsInitialized)
            .apply()
    }

    fun selectTheme(themeId: String) = update {
        it.copy(selectedThemeId = themeId, autoThemeByTime = false, wallpaperOverrideId = null, blurOverride = -1)
    }

    fun setAutoThemeByTime(enabled: Boolean) = update {
        it.copy(autoThemeByTime = enabled, wallpaperOverrideId = if (enabled) null else it.wallpaperOverrideId)
    }

    fun setDayTheme(themeId: String) = update { it.copy(dayThemeId = themeId) }
    fun setNightTheme(themeId: String) = update { it.copy(nightThemeId = themeId) }
    fun setWallpaperOverride(presetId: WallpaperPresetId?) = update { it.copy(wallpaperOverrideId = presetId?.id) }
    fun setWrapIcons(enabled: Boolean) = update { it.copy(wrapIcons = enabled) }
    fun setShowAppLabels(enabled: Boolean) = update { it.copy(showAppLabels = enabled) }
    fun setShowWeatherWidget(enabled: Boolean) = update { it.copy(showWeatherWidget = enabled) }
    fun setGridColumns(columns: Int) = update { it.copy(gridColumns = columns.coerceIn(4, 5)) }
    fun setIconShape(shape: IconShapeOption) = update { it.copy(iconShape = shape) }
    fun setIconSizeDp(sizeDp: Int) = update { it.copy(iconSizeDp = sizeDp.coerceIn(44, 68)) }
    fun setBlurOverride(blur: Int) = update { it.copy(blurOverride = blur.coerceIn(-1, 20)) }
    fun setDockBottomGapDp(gapDp: Int) = update { it.copy(dockBottomGapDp = gapDp.coerceIn(4, 28)) }
    fun setShowNotificationDots(enabled: Boolean) = update { it.copy(showNotificationDots = enabled) }
    fun setEnableHaptics(enabled: Boolean) = update { it.copy(enableHaptics = enabled) }
    fun setShowHiddenAppsInDrawer(enabled: Boolean) = update { it.copy(showHiddenAppsInDrawer = enabled) }
    fun setSyncSystemDarkMode(enabled: Boolean) = update { it.copy(syncSystemDarkMode = enabled) }

    fun initializeDefaultApps(
        dock: List<String>,
        home: List<String>,
        folders: List<AppFolder> = emptyList()
    ) = update {
        if (it.defaultsInitialized) it
        else it.copy(
            dockPackages = dock,
            homePackages = home,
            folders = folders,
            defaultsInitialized = true
        )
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

    fun toggleHiddenApp(packageName: String) = update { current ->
        val set = current.hiddenPackages.toMutableSet()
        if (set.contains(packageName)) set.remove(packageName) else set.add(packageName)
        current.copy(hiddenPackages = set)
    }

    fun setCustomLabel(packageName: String, label: String) = update { current ->
        val map = current.customLabels.toMutableMap()
        val trimmed = label.trim()
        if (trimmed.isEmpty()) map.remove(packageName) else map[packageName] = trimmed
        current.copy(customLabels = map)
    }

    fun toggleAppInFolder(folderId: String, packageName: String) = update { current ->
        val updated = current.folders.map { folder ->
            if (folder.id == folderId) {
                val pkgs = folder.packages.toMutableList()
                if (pkgs.contains(packageName)) pkgs.remove(packageName) else pkgs.add(packageName)
                folder.copy(packages = pkgs)
            } else folder
        }
        current.copy(folders = updated)
    }

    fun createFolder(name: String, initialPackage: String) = update { current ->
        val id = "f_${System.currentTimeMillis()}"
        val folder = AppFolder(id = id, name = name.trim().ifEmpty { "Folder" }, packages = listOf(initialPackage))
        current.copy(folders = current.folders + folder)
    }

    fun exportBackupJson(): String {
        val s = _settings.value
        val root = JSONObject().apply {
            put("version", "1.1.0-golden")
            put("selectedThemeId", s.selectedThemeId)
            put("autoThemeByTime", s.autoThemeByTime)
            put("dayThemeId", s.dayThemeId)
            put("nightThemeId", s.nightThemeId)
            put("dayStartHour", s.dayStartHour)
            put("nightStartHour", s.nightStartHour)
            put("wallpaperOverrideId", s.wallpaperOverrideId ?: JSONObject.NULL)
            put("wrapIcons", s.wrapIcons)
            put("showAppLabels", s.showAppLabels)
            put("showWeatherWidget", s.showWeatherWidget)
            put("gridColumns", s.gridColumns)
            put("iconShape", s.iconShape.id)
            put("iconSizeDp", s.iconSizeDp)
            put("blurOverride", s.blurOverride)
            put("dockBottomGapDp", s.dockBottomGapDp)
            put("showNotificationDots", s.showNotificationDots)
            put("enableHaptics", s.enableHaptics)
            put("dockPackages", JSONArray(s.dockPackages))
            put("homePackages", JSONArray(s.homePackages))
            put("hiddenPackages", JSONArray(s.hiddenPackages.toList()))
            put("customLabels", JSONObject().apply { s.customLabels.forEach { (k, v) -> put(k, v) } })
            put("folders", JSONArray().apply {
                s.folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("packages", JSONArray(f.packages))
                    })
                }
            })
        }
        return root.toString(2)
    }

    fun importBackupJson(rawJson: String): Boolean {
        return try {
            val o = JSONObject(rawJson)
            update { current ->
                val dockArr = o.optJSONArray("dockPackages")
                val homeArr = o.optJSONArray("homePackages")
                val hiddenArr = o.optJSONArray("hiddenPackages")
                val labelsObj = o.optJSONObject("customLabels")
                val foldersArr = o.optJSONArray("folders")

                val wp = if (o.isNull("wallpaperOverrideId")) null else o.optString("wallpaperOverrideId", "").takeIf { it.isNotBlank() }

                current.copy(
                    selectedThemeId = o.optString("selectedThemeId", current.selectedThemeId),
                    autoThemeByTime = o.optBoolean("autoThemeByTime", current.autoThemeByTime),
                    dayThemeId = o.optString("dayThemeId", current.dayThemeId),
                    nightThemeId = o.optString("nightThemeId", current.nightThemeId),
                    dayStartHour = o.optInt("dayStartHour", current.dayStartHour),
                    nightStartHour = o.optInt("nightStartHour", current.nightStartHour),
                    wallpaperOverrideId = wp,
                    wrapIcons = o.optBoolean("wrapIcons", current.wrapIcons),
                    showAppLabels = o.optBoolean("showAppLabels", current.showAppLabels),
                    showWeatherWidget = o.optBoolean("showWeatherWidget", current.showWeatherWidget),
                    gridColumns = o.optInt("gridColumns", current.gridColumns).coerceIn(4, 5),
                    iconShape = IconShapeOption.fromId(o.optString("iconShape", current.iconShape.id)),
                    iconSizeDp = o.optInt("iconSizeDp", current.iconSizeDp).coerceIn(44, 68),
                    blurOverride = o.optInt("blurOverride", current.blurOverride).coerceIn(-1, 20),
                    dockBottomGapDp = o.optInt("dockBottomGapDp", current.dockBottomGapDp).coerceIn(4, 28),
                    showNotificationDots = o.optBoolean("showNotificationDots", current.showNotificationDots),
                    enableHaptics = o.optBoolean("enableHaptics", current.enableHaptics),
                    dockPackages = dockArr?.toStringList() ?: current.dockPackages,
                    homePackages = homeArr?.toStringList() ?: current.homePackages,
                    hiddenPackages = hiddenArr?.toStringList()?.toSet() ?: current.hiddenPackages,
                    customLabels = labelsObj?.let { parseLabelsMap(it.toString()) } ?: current.customLabels,
                    folders = foldersArr?.let { parseFoldersList(it.toString()) } ?: current.folders
                )
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    private fun JSONArray.toStringList(): List<String> =
        (0 until length()).mapNotNull { optString(it).takeIf { s -> s.isNotBlank() } }

    private fun parseLabelsMap(raw: String): Map<String, String> = try {
        val obj = JSONObject(raw)
        val out = mutableMapOf<String, String>()
        val keys = obj.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            val v = obj.optString(k)
            if (v.isNotBlank()) out[k] = v
        }
        out
    } catch (_: Exception) {
        emptyMap()
    }

    private fun parseFoldersList(raw: String): List<AppFolder> = try {
        val arr = JSONArray(raw)
        (0 until arr.length()).mapNotNull { i ->
            val f = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = f.optString("id").takeIf { it.isNotBlank() } ?: return@mapNotNull null
            val name = f.optString("name", "Folder")
            val pkgs = f.optJSONArray("packages")?.toStringList() ?: emptyList()
            AppFolder(id = id, name = name, packages = pkgs)
        }
    } catch (_: Exception) {
        emptyList()
    }
}
