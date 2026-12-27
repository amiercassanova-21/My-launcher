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

/**
 * Custom folder that can live inside the App Drawer, on Home Page 1, or on Home Page 2.
 */
data class AppFolder(
    val id: String,
    val name: String,
    val packages: List<String>,
    val showInDrawer: Boolean = true,
    /** 0 = not pinned on home, 1 = Home Page 1, 2 = Home Page 2, 3 = Home Page 3 */
    val homePage: Int = 0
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
    /** When null, follows the active theme's default wallpaper. */
    val wallpaperOverrideId: String? = null,
    /** -1 = follow theme overlay automatically; 0..85 = custom dim/tint percentage over wallpaper. */
    val wallpaperOverlayPercent: Int = -1,
    /** -1 = follow theme blurStrength automatically; 0..20 = manual blur strength. */
    val blurOverride: Int = -1,
    val drawerBlurStrength: Int = 14,
    val drawerDimPercent: Int = 86,
    val wrapIcons: Boolean = true,
    val showAppLabels: Boolean = true,
    val showDrawerLabels: Boolean = true,
    val showWeatherWidget: Boolean = true,
    val showQuickPills: Boolean = true,
    val gridColumns: Int = 4,
    /** Number of swipeable Home screens (1, 2, or 3). */
    val homePageCount: Int = 2,
    // Precision customization
    val iconShape: IconShapeOption = IconShapeOption.SQUIRCLE,
    val iconSizeDp: Int = 58,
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
    /** Up to 5 favorite apps in the bottom dock (no grid button needed — swipe up anywhere!). */
    val dockPackages: List<String> = emptyList(),
    val homePage1Packages: List<String> = emptyList(),
    val homePage2Packages: List<String> = emptyList(),
    val homePage3Packages: List<String> = emptyList(),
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

    fun resolveOverlayAlpha(activeTheme: LauncherThemeSpec): Float {
        if (wallpaperOverlayPercent >= 0) return (wallpaperOverlayPercent / 100f).coerceIn(0f, 0.9f)
        // When the user picks a personal gallery photo, keep tint gentle so the photo shines through!
        return if (wallpaperOverrideId == WallpaperPresetId.CUSTOM_GALLERY.id) 0.16f
        else activeTheme.backgroundOverlay.alpha
    }

    fun homePackagesForPage(pageIndex: Int): List<String> = when (pageIndex) {
        0 -> homePage1Packages
        1 -> homePage2Packages
        else -> homePage3Packages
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
        // Seamless migration from v1.1 `home_packages` to `home_page1_packages`
        val page1Raw = prefs.getString("home_page1_packages", null)
            ?: prefs.getString("home_packages", "") ?: ""
        val page2Raw = prefs.getString("home_page2_packages", "") ?: ""
        val page3Raw = prefs.getString("home_page3_packages", "") ?: ""
        val hiddenRaw = prefs.getString("hidden_packages", "") ?: ""
        val labelsRaw = prefs.getString("custom_labels_json", "{}") ?: "{}"
        val foldersRaw = prefs.getString("folders_json", "[]") ?: "[]"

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
            wallpaperOverlayPercent = prefs.getInt("wallpaper_overlay_percent", -1).coerceIn(-1, 85),
            blurOverride = prefs.getInt("blur_override", -1).coerceIn(-1, 20),
            drawerBlurStrength = prefs.getInt("drawer_blur_strength", 14).coerceIn(0, 20),
            drawerDimPercent = prefs.getInt("drawer_dim_percent", 86).coerceIn(10, 92),
            wrapIcons = prefs.getBoolean("wrap_icons", true),
            showAppLabels = prefs.getBoolean("show_app_labels", true),
            showDrawerLabels = prefs.getBoolean("show_drawer_labels", true),
            showWeatherWidget = prefs.getBoolean("show_weather_widget", true),
            showQuickPills = prefs.getBoolean("show_quick_pills", true),
            gridColumns = prefs.getInt("grid_columns", 4).coerceIn(4, 5),
            homePageCount = prefs.getInt("home_page_count", 2).coerceIn(1, 3),
            iconShape = IconShapeOption.fromId(prefs.getString("icon_shape", "squircle") ?: "squircle"),
            iconSizeDp = prefs.getInt("icon_size_dp", 58).coerceIn(44, 68),
            dockBottomGapDp = prefs.getInt("dock_bottom_gap_dp", 10).coerceIn(4, 28),
            showNotificationDots = prefs.getBoolean("show_notification_dots", true),
            enableHaptics = prefs.getBoolean("enable_haptics", true),
            showHiddenAppsInDrawer = prefs.getBoolean("show_hidden_in_drawer", false),
            hiddenPackages = hiddenRaw.split(",").filter { it.isNotBlank() }.toSet(),
            customLabels = parseLabelsMap(labelsRaw),
            folders = parseFoldersList(foldersRaw),
            syncSystemDarkMode = prefs.getBoolean("sync_system_dark_mode", false),
            syncMaterialYouWallpaper = prefs.getBoolean("sync_material_you", false),
            dockPackages = dockRaw.split(",").filter { it.isNotBlank() },
            homePage1Packages = page1Raw.split(",").filter { it.isNotBlank() },
            homePage2Packages = page2Raw.split(",").filter { it.isNotBlank() },
            homePage3Packages = page3Raw.split(",").filter { it.isNotBlank() },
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
                    put("showInDrawer", folder.showInDrawer)
                    put("homePage", folder.homePage)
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
            .putInt("wallpaper_overlay_percent", next.wallpaperOverlayPercent)
            .putInt("blur_override", next.blurOverride)
            .putInt("drawer_blur_strength", next.drawerBlurStrength)
            .putInt("drawer_dim_percent", next.drawerDimPercent)
            .putBoolean("wrap_icons", next.wrapIcons)
            .putBoolean("show_app_labels", next.showAppLabels)
            .putBoolean("show_drawer_labels", next.showDrawerLabels)
            .putBoolean("show_weather_widget", next.showWeatherWidget)
            .putBoolean("show_quick_pills", next.showQuickPills)
            .putInt("grid_columns", next.gridColumns)
            .putInt("home_page_count", next.homePageCount)
            .putString("icon_shape", next.iconShape.id)
            .putInt("icon_size_dp", next.iconSizeDp)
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
            .putString("home_page1_packages", next.homePage1Packages.joinToString(","))
            .putString("home_page2_packages", next.homePage2Packages.joinToString(","))
            .putString("home_page3_packages", next.homePage3Packages.joinToString(","))
            .putBoolean("defaults_initialized", next.defaultsInitialized)
            .apply()
    }

    fun selectTheme(themeId: String) = update {
        it.copy(selectedThemeId = themeId, autoThemeByTime = false, blurOverride = -1, wallpaperOverlayPercent = -1)
    }

    fun setAutoThemeByTime(enabled: Boolean) = update {
        it.copy(autoThemeByTime = enabled)
    }

    fun setDayTheme(themeId: String) = update { it.copy(dayThemeId = themeId) }
    fun setNightTheme(themeId: String) = update { it.copy(nightThemeId = themeId) }
    fun setWallpaperOverride(presetId: WallpaperPresetId?) = update {
        val overlay = if (presetId == WallpaperPresetId.CUSTOM_GALLERY) 16 else -1
        it.copy(wallpaperOverrideId = presetId?.id, wallpaperOverlayPercent = overlay)
    }
    fun setWallpaperOverlayPercent(percent: Int) = update { it.copy(wallpaperOverlayPercent = percent.coerceIn(-1, 85)) }
    fun setBlurOverride(blur: Int) = update { it.copy(blurOverride = blur.coerceIn(-1, 20)) }
    fun setDrawerDimPercent(percent: Int) = update { it.copy(drawerDimPercent = percent.coerceIn(10, 90)) }
    fun setWrapIcons(enabled: Boolean) = update { it.copy(wrapIcons = enabled) }
    fun setShowAppLabels(enabled: Boolean) = update { it.copy(showAppLabels = enabled) }
    fun setShowDrawerLabels(enabled: Boolean) = update { it.copy(showDrawerLabels = enabled) }
    fun setShowWeatherWidget(enabled: Boolean) = update { it.copy(showWeatherWidget = enabled) }
    fun setGridColumns(columns: Int) = update { it.copy(gridColumns = columns.coerceIn(4, 5)) }
    fun setHomePageCount(count: Int) = update { it.copy(homePageCount = count.coerceIn(1, 3)) }
    fun setIconShape(shape: IconShapeOption) = update { it.copy(iconShape = shape) }
    fun setIconSizeDp(sizeDp: Int) = update { it.copy(iconSizeDp = sizeDp.coerceIn(44, 68)) }
    fun setDockBottomGapDp(gapDp: Int) = update { it.copy(dockBottomGapDp = gapDp.coerceIn(4, 28)) }
    fun setShowNotificationDots(enabled: Boolean) = update { it.copy(showNotificationDots = enabled) }
    fun setEnableHaptics(enabled: Boolean) = update { it.copy(enableHaptics = enabled) }
    fun setShowHiddenAppsInDrawer(enabled: Boolean) = update { it.copy(showHiddenAppsInDrawer = enabled) }
    fun setSyncSystemDarkMode(enabled: Boolean) = update { it.copy(syncSystemDarkMode = enabled) }

    fun initializeDefaultApps(
        dock: List<String>,
        page1: List<String>,
        page2: List<String>,
        folders: List<AppFolder> = emptyList()
    ) = update {
        if (it.defaultsInitialized) it
        else it.copy(
            dockPackages = dock,
            homePage1Packages = page1,
            homePage2Packages = page2,
            folders = folders,
            defaultsInitialized = true
        )
    }

    fun toggleHomePagePin(pageNumber: Int, packageName: String) = update { current ->
        when (pageNumber) {
            1 -> {
                val list = current.homePage1Packages.toMutableList()
                if (list.contains(packageName)) list.remove(packageName) else list.add(packageName)
                current.copy(homePage1Packages = list)
            }
            2 -> {
                val list = current.homePage2Packages.toMutableList()
                if (list.contains(packageName)) list.remove(packageName) else list.add(packageName)
                current.copy(homePage2Packages = list, homePageCount = maxOf(current.homePageCount, 2))
            }
            else -> {
                val list = current.homePage3Packages.toMutableList()
                if (list.contains(packageName)) list.remove(packageName) else list.add(packageName)
                current.copy(homePage3Packages = list, homePageCount = 3)
            }
        }
    }

    /** Moves an app cleanly to [targetPage] (1, 2, or 3), removing duplicates on other pages. */
    fun moveAppToPage(packageName: String, targetPage: Int) = update { current ->
        val p1 = current.homePage1Packages.filterNot { it == packageName }.toMutableList()
        val p2 = current.homePage2Packages.filterNot { it == packageName }.toMutableList()
        val p3 = current.homePage3Packages.filterNot { it == packageName }.toMutableList()
        val page = targetPage.coerceIn(1, 3)
        when (page) {
            1 -> p1.add(packageName)
            2 -> p2.add(packageName)
            else -> p3.add(packageName)
        }
        current.copy(
            homePage1Packages = p1,
            homePage2Packages = p2,
            homePage3Packages = p3,
            homePageCount = maxOf(current.homePageCount, page)
        )
    }

    fun removeFromHome(packageName: String) = update { current ->
        current.copy(
            homePage1Packages = current.homePage1Packages.filterNot { it == packageName },
            homePage2Packages = current.homePage2Packages.filterNot { it == packageName },
            homePage3Packages = current.homePage3Packages.filterNot { it == packageName }
        )
    }

    fun toggleDockPin(packageName: String) = update { current ->
        val list = current.dockPackages.toMutableList()
        if (list.contains(packageName)) {
            list.remove(packageName)
        } else {
            if (list.size >= 5) list.removeAt(0)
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

    fun createFolder(
        name: String,
        initialPackages: List<String> = emptyList(),
        showInDrawer: Boolean = true,
        homePage: Int = 0
    ) = update { current ->
        val id = "f_${System.currentTimeMillis()}"
        val folder = AppFolder(
            id = id,
            name = name.trim().ifEmpty { "Folder" },
            packages = initialPackages.distinct(),
            showInDrawer = showInDrawer,
            homePage = homePage
        )
        val neededPages = if (homePage > current.homePageCount) homePage else current.homePageCount
        current.copy(folders = current.folders + folder, homePageCount = neededPages)
    }

    fun renameFolder(folderId: String, newName: String) = update { current ->
        val trimmed = newName.trim()
        if (trimmed.isEmpty()) return@update current
        current.copy(folders = current.folders.map { if (it.id == folderId) it.copy(name = trimmed) else it })
    }

    fun setFolderHomePage(folderId: String, homePage: Int) = update { current ->
        val clamped = homePage.coerceIn(0, 3)
        val neededPages = if (clamped > current.homePageCount) clamped else current.homePageCount
        current.copy(
            homePageCount = neededPages,
            folders = current.folders.map { if (it.id == folderId) it.copy(homePage = clamped) else it }
        )
    }

    fun toggleFolderInDrawer(folderId: String) = update { current ->
        current.copy(
            folders = current.folders.map { if (it.id == folderId) it.copy(showInDrawer = !it.showInDrawer) else it }
        )
    }

    fun deleteFolder(folderId: String) = update { current ->
        current.copy(folders = current.folders.filterNot { it.id == folderId })
    }

    fun exportBackupJson(): String {
        val s = _settings.value
        return JSONObject().apply {
            put("version", "1.2.0")
            put("selectedThemeId", s.selectedThemeId)
            put("autoThemeByTime", s.autoThemeByTime)
            put("dayThemeId", s.dayThemeId)
            put("nightThemeId", s.nightThemeId)
            put("dayStartHour", s.dayStartHour)
            put("nightStartHour", s.nightStartHour)
            put("wallpaperOverrideId", s.wallpaperOverrideId ?: JSONObject.NULL)
            put("wallpaperOverlayPercent", s.wallpaperOverlayPercent)
            put("blurOverride", s.blurOverride)
            put("drawerDimPercent", s.drawerDimPercent)
            put("wrapIcons", s.wrapIcons)
            put("showAppLabels", s.showAppLabels)
            put("showDrawerLabels", s.showDrawerLabels)
            put("showWeatherWidget", s.showWeatherWidget)
            put("gridColumns", s.gridColumns)
            put("homePageCount", s.homePageCount)
            put("iconShape", s.iconShape.id)
            put("iconSizeDp", s.iconSizeDp)
            put("dockBottomGapDp", s.dockBottomGapDp)
            put("showNotificationDots", s.showNotificationDots)
            put("enableHaptics", s.enableHaptics)
            put("dockPackages", JSONArray(s.dockPackages))
            put("homePage1Packages", JSONArray(s.homePage1Packages))
            put("homePage2Packages", JSONArray(s.homePage2Packages))
            put("homePage3Packages", JSONArray(s.homePage3Packages))
            put("hiddenPackages", JSONArray(s.hiddenPackages.toList()))
            put("customLabels", JSONObject().apply { s.customLabels.forEach { (k, v) -> put(k, v) } })
            put("folders", JSONArray().apply {
                s.folders.forEach { f ->
                    put(JSONObject().apply {
                        put("id", f.id)
                        put("name", f.name)
                        put("packages", JSONArray(f.packages))
                        put("showInDrawer", f.showInDrawer)
                        put("homePage", f.homePage)
                    })
                }
            })
        }.toString(2)
    }

    fun importBackupJson(rawJson: String): Boolean {
        return try {
            val o = JSONObject(rawJson)
            update { current ->
                val wp = if (o.isNull("wallpaperOverrideId")) null
                else o.optString("wallpaperOverrideId", "").takeIf { it.isNotBlank() }

                current.copy(
                    selectedThemeId = o.optString("selectedThemeId", current.selectedThemeId),
                    autoThemeByTime = o.optBoolean("autoThemeByTime", current.autoThemeByTime),
                    dayThemeId = o.optString("dayThemeId", current.dayThemeId),
                    nightThemeId = o.optString("nightThemeId", current.nightThemeId),
                    wallpaperOverrideId = wp,
                    wallpaperOverlayPercent = o.optInt("wallpaperOverlayPercent", current.wallpaperOverlayPercent).coerceIn(-1, 85),
                    blurOverride = o.optInt("blurOverride", current.blurOverride).coerceIn(-1, 20),
                    drawerDimPercent = o.optInt("drawerDimPercent", current.drawerDimPercent).coerceIn(10, 90),
                    wrapIcons = o.optBoolean("wrapIcons", current.wrapIcons),
                    showAppLabels = o.optBoolean("showAppLabels", current.showAppLabels),
                    showDrawerLabels = o.optBoolean("showDrawerLabels", current.showDrawerLabels),
                    showWeatherWidget = o.optBoolean("showWeatherWidget", current.showWeatherWidget),
                    gridColumns = o.optInt("gridColumns", current.gridColumns).coerceIn(4, 5),
                    homePageCount = o.optInt("homePageCount", current.homePageCount).coerceIn(1, 3),
                    iconShape = IconShapeOption.fromId(o.optString("iconShape", current.iconShape.id)),
                    iconSizeDp = o.optInt("iconSizeDp", current.iconSizeDp).coerceIn(44, 68),
                    dockBottomGapDp = o.optInt("dockBottomGapDp", current.dockBottomGapDp).coerceIn(4, 28),
                    showNotificationDots = o.optBoolean("showNotificationDots", current.showNotificationDots),
                    enableHaptics = o.optBoolean("enableHaptics", current.enableHaptics),
                    dockPackages = o.optJSONArray("dockPackages")?.toStringList() ?: current.dockPackages,
                    homePage1Packages = o.optJSONArray("homePage1Packages")?.toStringList()
                        ?: o.optJSONArray("homePackages")?.toStringList()
                        ?: current.homePage1Packages,
                    homePage2Packages = o.optJSONArray("homePage2Packages")?.toStringList() ?: current.homePage2Packages,
                    homePage3Packages = o.optJSONArray("homePage3Packages")?.toStringList() ?: current.homePage3Packages,
                    hiddenPackages = o.optJSONArray("hiddenPackages")?.toStringList()?.toSet() ?: current.hiddenPackages,
                    customLabels = o.optJSONObject("customLabels")?.let { parseLabelsMap(it.toString()) } ?: current.customLabels,
                    folders = o.optJSONArray("folders")?.let { parseFoldersList(it.toString()) } ?: current.folders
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
            val showInDrawer = f.optBoolean("showInDrawer", true)
            val homePage = f.optInt("homePage", 0).coerceIn(0, 3)
            AppFolder(id = id, name = name, packages = pkgs, showInDrawer = showInDrawer, homePage = homePage)
        }
    } catch (_: Exception) {
        emptyList()
    }
}
