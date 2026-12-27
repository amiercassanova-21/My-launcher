package id.mi14t.prismlauncher.ui

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import id.mi14t.prismlauncher.data.AppEntry
import id.mi14t.prismlauncher.data.AppFolder
import id.mi14t.prismlauncher.data.AppRepository
import id.mi14t.prismlauncher.data.DeviceStats
import id.mi14t.prismlauncher.data.NotificationBadgeService
import id.mi14t.prismlauncher.data.SettingsRepository
import id.mi14t.prismlauncher.data.SystemSyncHelper
import id.mi14t.prismlauncher.data.WeatherRepository
import id.mi14t.prismlauncher.theme.LocalLauncherTheme
import id.mi14t.prismlauncher.theme.WallpaperManagerHelper
import id.mi14t.prismlauncher.theme.WallpaperPresetId
import id.mi14t.prismlauncher.theme.themedSurface
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

private sealed class HomeGridItem(val key: String) {
    data class App(val entry: AppEntry) : HomeGridItem("app_${entry.packageName}")
    data class Folder(val folder: AppFolder) : HomeGridItem("folder_${folder.id}")
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    settingsRepo: SettingsRepository,
    weatherRepo: WeatherRepository,
    onSystemBarContrastChanged: (isLightTheme: Boolean) -> Unit
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val settings by settingsRepo.settings.collectAsState()
    val badgeCounts by NotificationBadgeService.badgeCounts.collectAsState()

    fun tickHaptic() {
        if (settings.enableHaptics) {
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // Periodic clock + live device stats update
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var timeText by remember { mutableStateOf("") }
    var periodText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }
    var deviceStats by remember { mutableStateOf(DeviceStats()) }

    LaunchedEffect(Unit) {
        val timeFmt = SimpleDateFormat("HH:mm", Locale.getDefault())
        val dateFmt = SimpleDateFormat("d MMM yyyy", Locale("id", "ID"))
        while (true) {
            val now = Date()
            val cal = Calendar.getInstance()
            val hour = cal.get(Calendar.HOUR_OF_DAY)
            currentHour = hour
            timeText = timeFmt.format(now)
            periodText = when (hour) {
                in 4..10 -> "PAGI"
                in 11..14 -> "SIANG"
                in 15..17 -> "SORE"
                else -> "MALAM"
            }
            dateText = dateFmt.format(now).uppercase(Locale("id", "ID"))
            deviceStats = SystemSyncHelper.readDeviceStats(context)
            delay(15_000L)
        }
    }

    val activeTheme = remember(settings, currentHour) { settings.resolveActiveTheme(currentHour) }
    val activeWallpaperPreset = remember(settings, activeTheme) { settings.resolveWallpaperPreset(activeTheme) }
    val effectiveBlur = remember(settings, activeTheme) { settings.resolveBlurStrength(activeTheme) }

    LaunchedEffect(activeTheme.isLight, settings.syncSystemDarkMode) {
        onSystemBarContrastChanged(activeTheme.isLight)
        if (settings.syncSystemDarkMode) {
            SystemSyncHelper.applySystemDarkMode(context, useDarkMode = !activeTheme.isLight)
        }
    }

    // Cached blurred wallpaper off main thread
    var wallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaperReloadTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeWallpaperPreset, effectiveBlur, wallpaperReloadTick) {
        wallpaperBitmap = WallpaperManagerHelper.loadWallpaperBitmap(
            context = context,
            preset = activeWallpaperPreset,
            blurStrength = effectiveBlur
        )
    }

    // Installed apps + smart default seeding (including Keuangan & Hiburan folders!)
    var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(Unit) {
        val loaded = AppRepository.loadInstalledApps(context)
        allApps = loaded
        if (!settings.defaultsInitialized && loaded.isNotEmpty()) {
            val dock = AppRepository.pickDefaultDock(loaded)
            val folders = AppRepository.pickDefaultFolders(loaded)
            val home = AppRepository.pickDefaultHome(loaded, dock)
            settingsRepo.initializeDefaultApps(dock, home, folders)
        }
    }

    val appMap = remember(allApps) { allApps.associateBy { it.packageName } }
    val dockApps = remember(settings.dockPackages, appMap) {
        settings.dockPackages.mapNotNull { appMap[it] }
    }
    val homeItems = remember(settings.homePackages, settings.folders, settings.hiddenPackages, appMap) {
        val folderItems = settings.folders
            .filter { it.packages.any { p -> appMap.containsKey(p) } }
            .map { HomeGridItem.Folder(it) }
        val appItems = settings.homePackages
            .filterNot { settings.hiddenPackages.contains(it) }
            .mapNotNull { appMap[it] }
            .map { HomeGridItem.App(it) }
        appItems + folderItems
    }

    // Weather state (auto GPS)
    var weather by remember { mutableStateOf(weatherRepo.loadCached()) }
    fun refreshWeather() {
        scope.launch {
            weather = weather.copy(isLoading = true)
            val fresh = weatherRepo.fetchFromDeviceLocation()
            weather = fresh ?: weather.copy(isLoading = false)
        }
    }

    val locationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { granted ->
        if (granted.values.any { it }) refreshWeather()
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) refreshWeather()
    }

    val galleryPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val ok = WallpaperManagerHelper.saveCustomWallpaper(context, uri)
                if (ok) {
                    settingsRepo.setWallpaperOverride(WallpaperPresetId.CUSTOM_GALLERY)
                    wallpaperReloadTick++
                    Toast.makeText(context, "Wallpaper diperbarui", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    val homeRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        if (SystemSyncHelper.isDefaultHomeLauncher(context)) {
            Toast.makeText(context, "Prism Launcher aktif sebagai Launcher Utama!", Toast.LENGTH_SHORT).show()
        } else {
            SystemSyncHelper.openHomeSettings(context)
        }
    }

    // Overlays
    var showPopupMenu by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }
    var openFolder by remember { mutableStateOf<AppFolder?>(null) }
    var selectedAppForAction by remember { mutableStateOf<AppEntry?>(null) }
    var renameTargetApp by remember { mutableStateOf<AppEntry?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupDraft by remember { mutableStateOf("") }

    BackHandler(
        enabled = showBackupDialog || renameTargetApp != null || selectedAppForAction != null ||
            openFolder != null || showThemePicker || showPopupMenu || showAppDrawer
    ) {
        when {
            showBackupDialog -> showBackupDialog = false
            renameTargetApp != null -> renameTargetApp = null
            selectedAppForAction != null -> selectedAppForAction = null
            openFolder != null -> openFolder = null
            showThemePicker -> showThemePicker = false
            showPopupMenu -> showPopupMenu = false
            showAppDrawer -> showAppDrawer = false
        }
    }

    fun handleSwipeDown() {
        tickHaptic()
        if (!SystemSyncHelper.expandNotificationShade()) {
            Toast.makeText(
                context,
                "Aktifkan 'Prism Launcher Gestures' di Aksesibilitas untuk swipe notifikasi",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun handleDoubleTapLock() {
        tickHaptic()
        if (!SystemSyncHelper.lockScreen()) {
            Toast.makeText(
                context,
                "Aktifkan 'Prism Launcher Gestures' di Aksesibilitas untuk double-tap kunci layar",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    CompositionLocalProvider(LocalLauncherTheme provides activeTheme) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(activeTheme.backgroundColor)
                .combinedClickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (showPopupMenu) showPopupMenu = false },
                    onDoubleClick = { handleDoubleTapLock() },
                    onLongClick = { tickHaptic(); showPopupMenu = true }
                )
                .pointerInput(Unit) {
                    var totalDrag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            totalDrag += dragAmount
                            if (!showAppDrawer && !showThemePicker && openFolder == null) {
                                if (totalDrag < -110f) {
                                    tickHaptic()
                                    showAppDrawer = true
                                    totalDrag = 0f
                                } else if (totalDrag > 130f) {
                                    handleSwipeDown()
                                    totalDrag = 0f
                                }
                            }
                        }
                    )
                }
        ) {
            wallpaperBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(activeTheme.backgroundOverlay)
            )

            // Main Home Layout (1-hand thumb-zone ergonomics + 3-button nav safe padding!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 12.dp)
            ) {
                // Header: Clock + Notification/Palette/Menu pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = timeText.ifEmpty { "00:00" },
                            color = activeTheme.textPrimary,
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.2).sp
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Column {
                            Text(
                                text = periodText,
                                color = activeTheme.textPrimary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = dateText,
                                color = activeTheme.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (settings.showQuickPills) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemedIconPill(activeTheme, size = 38.dp, onClick = { handleSwipeDown() }) {
                                BellGlyph(activeTheme.textPrimary, Modifier.size(17.dp))
                            }
                            ThemedIconPill(activeTheme, size = 38.dp, onClick = { tickHaptic(); showThemePicker = true }) {
                                PaletteGlyph(activeTheme.textPrimary, Modifier.size(17.dp))
                            }
                            ThemedIconPill(
                                activeTheme,
                                size = 38.dp,
                                highlighted = showPopupMenu,
                                onClick = { tickHaptic(); showPopupMenu = !showPopupMenu }
                            ) {
                                Icon(Icons.Rounded.Settings, "Menu", tint = activeTheme.textPrimary, modifier = Modifier.size(17.dp))
                            }
                        }
                    }
                }

                // Compact swipeable Widget Stack
                if (settings.showWeatherWidget) {
                    Spacer(modifier = Modifier.height(12.dp))
                    WidgetStackCard(
                        theme = activeTheme,
                        weather = weather,
                        stats = deviceStats,
                        timeText = timeText,
                        dateText = dateText,
                        onRefreshWeather = {
                            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) refreshWeather()
                            else locationPermissionLauncher.launch(
                                arrayOf(Manifest.permission.ACCESS_COARSE_LOCATION, Manifest.permission.ACCESS_FINE_LOCATION)
                            )
                        }
                    )
                }

                // Spacer pushes grid comfortably into the bottom thumb zone for 6.67" 20:9
                Spacer(modifier = Modifier.height(12.dp))

                LazyVerticalGrid(
                    columns = GridCells.Fixed(settings.gridColumns),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    items(homeItems, key = { it.key }) { item ->
                        val effectiveTile = if (settings.gridColumns == 5) {
                            settings.iconSizeDp.coerceAtMost(54).dp
                        } else {
                            settings.iconSizeDp.dp
                        }
                        when (item) {
                            is HomeGridItem.App -> {
                                val app = item.entry
                                val label = settings.displayLabel(app.packageName, app.label)
                                val badge = if (settings.showNotificationDots) (badgeCounts[app.packageName] ?: 0) else 0
                                AppIconTile(
                                    theme = activeTheme,
                                    app = app,
                                    displayLabel = label,
                                    wrapIcon = settings.wrapIcons,
                                    showLabel = settings.showAppLabels,
                                    iconShape = settings.iconShape,
                                    badgeCount = badge,
                                    tileSize = effectiveTile,
                                    onClick = { tickHaptic(); AppRepository.launchApp(context, app.packageName) },
                                    onLongClick = { tickHaptic(); selectedAppForAction = app }
                                )
                            }
                            is HomeGridItem.Folder -> {
                                val f = item.folder
                                val preview = f.packages.mapNotNull { appMap[it] }
                                val totalBadge = if (settings.showNotificationDots) {
                                    f.packages.sumOf { badgeCounts[it] ?: 0 }
                                } else 0
                                FolderIconTile(
                                    theme = activeTheme,
                                    folder = f,
                                    previewApps = preview,
                                    iconShape = settings.iconShape,
                                    showLabel = settings.showAppLabels,
                                    badgeCount = totalBadge,
                                    tileSize = effectiveTile,
                                    onClick = { tickHaptic(); openFolder = f }
                                )
                            }
                        }
                    }
                }

                // Bottom Recessed Dock with configurable breathing gap above Xiaomi 3-button bar
                Spacer(modifier = Modifier.height(6.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themedSurface(
                            theme = activeTheme,
                            cornerRadius = activeTheme.dockCornerDp.dp,
                            inset = true,
                            shadowScale = 0.72f
                        )
                        .padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val dockBtnCorner = (54f * settings.iconShape.cornerFraction()).dp
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .themedSurface(
                                theme = activeTheme,
                                cornerRadius = dockBtnCorner,
                                elevated = true,
                                shadowScale = 0.58f
                            )
                            .clip(RoundedCornerShape(dockBtnCorner))
                            .clickable { tickHaptic(); showAppDrawer = true },
                        contentAlignment = Alignment.Center
                    ) {
                        AppGridIcon(activeTheme.textPrimary, Modifier.size(21.dp))
                    }

                    dockApps.take(4).forEach { app ->
                        val badge = if (settings.showNotificationDots) (badgeCounts[app.packageName] ?: 0) else 0
                        AppIconTile(
                            theme = activeTheme,
                            app = app,
                            displayLabel = settings.displayLabel(app.packageName, app.label),
                            wrapIcon = settings.wrapIcons,
                            showLabel = false,
                            iconShape = settings.iconShape,
                            badgeCount = badge,
                            tileSize = 54.dp,
                            onClick = { tickHaptic(); AppRepository.launchApp(context, app.packageName) },
                            onLongClick = { tickHaptic(); selectedAppForAction = app }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(settings.dockBottomGapDp.dp))
            }

            // Popup Menu
            AnimatedVisibility(
                visible = showPopupMenu,
                enter = fadeIn() + slideInVertically { -it / 6 },
                exit = fadeOut() + slideOutVertically { -it / 6 },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 62.dp, end = 18.dp)
            ) {
                LauncherPopupMenu(
                    theme = activeTheme,
                    activeThemeName = activeTheme.name,
                    autoScheduleActive = settings.autoThemeByTime,
                    wrapIcons = settings.wrapIcons,
                    notifDots = settings.showNotificationDots,
                    showHiddenApps = settings.showHiddenAppsInDrawer,
                    gridColumns = settings.gridColumns,
                    onOpenThemePicker = { showPopupMenu = false; showThemePicker = true },
                    onOpenBackupDialog = {
                        showPopupMenu = false
                        backupDraft = settingsRepo.exportBackupJson()
                        showBackupDialog = true
                    },
                    onOpenWallpaperPicker = {
                        showPopupMenu = false
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onToggleWrapIcons = { tickHaptic(); settingsRepo.setWrapIcons(!settings.wrapIcons) },
                    onToggleNotifDots = { tickHaptic(); settingsRepo.setShowNotificationDots(!settings.showNotificationDots) },
                    onToggleHiddenApps = { tickHaptic(); settingsRepo.setShowHiddenAppsInDrawer(!settings.showHiddenAppsInDrawer) },
                    onToggleGridColumns = { tickHaptic(); settingsRepo.setGridColumns(if (settings.gridColumns == 4) 5 else 4) },
                    onRefreshWeather = {
                        showPopupMenu = false
                        refreshWeather()
                        Toast.makeText(context, "Memperbarui cuaca GPS...", Toast.LENGTH_SHORT).show()
                    },
                    onOpenSystemSettings = { showPopupMenu = false; SystemSyncHelper.openSystemSettings(context) },
                    onSetDefaultHome = {
                        showPopupMenu = false
                        val roleIntent = SystemSyncHelper.createHomeRoleIntent(context)
                        if (roleIntent != null) {
                            try {
                                homeRoleLauncher.launch(roleIntent)
                            } catch (_: Exception) {
                                SystemSyncHelper.openHomeSettings(context)
                            }
                        } else if (SystemSyncHelper.isDefaultHomeLauncher(context)) {
                            Toast.makeText(context, "Sudah aktif sebagai Launcher Default!", Toast.LENGTH_SHORT).show()
                        } else {
                            SystemSyncHelper.openHomeSettings(context)
                        }
                    },
                    onDismiss = { showPopupMenu = false }
                )
            }

            // Pop-up Folder Overlay
            openFolder?.let { activeFolder ->
                val freshFolder = settings.folders.firstOrNull { it.id == activeFolder.id } ?: activeFolder
                val folderApps = freshFolder.packages.mapNotNull { appMap[it] }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.42f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { openFolder = null }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 28.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .themedSurface(theme = activeTheme, cornerRadius = 26.dp, elevated = true, shadowScale = 1f)
                            .padding(18.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(freshFolder.name, color = activeTheme.textPrimary, fontSize = 17.sp, fontWeight = FontWeight.Bold)
                            ThemedIconPill(activeTheme, size = 34.dp, onClick = { openFolder = null }) {
                                Icon(Icons.Rounded.Close, "Tutup", tint = activeTheme.textPrimary, modifier = Modifier.size(16.dp))
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(3),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            items(folderApps, key = { it.packageName }) { app ->
                                val label = settings.displayLabel(app.packageName, app.label)
                                val badge = if (settings.showNotificationDots) (badgeCounts[app.packageName] ?: 0) else 0
                                AppIconTile(
                                    theme = activeTheme,
                                    app = app,
                                    displayLabel = label,
                                    wrapIcon = settings.wrapIcons,
                                    showLabel = true,
                                    iconShape = settings.iconShape,
                                    badgeCount = badge,
                                    tileSize = 58.dp,
                                    onClick = {
                                        tickHaptic()
                                        openFolder = null
                                        AppRepository.launchApp(context, app.packageName)
                                    },
                                    onLongClick = {
                                        tickHaptic()
                                        settingsRepo.toggleAppInFolder(freshFolder.id, app.packageName)
                                        Toast.makeText(context, "${app.label} dikeluarkan dari ${freshFolder.name}", Toast.LENGTH_SHORT).show()
                                    }
                                )
                            }
                        }
                    }
                }
            }

            // App Drawer (with Smart Search + safe calculator)
            AnimatedVisibility(
                visible = showAppDrawer,
                enter = fadeIn() + slideInVertically { it / 5 },
                exit = fadeOut() + slideOutVertically { it / 5 }
            ) {
                AppDrawerOverlay(
                    theme = activeTheme,
                    apps = allApps,
                    customLabels = settings.customLabels,
                    hiddenPackages = settings.hiddenPackages,
                    showHiddenApps = settings.showHiddenAppsInDrawer,
                    badgeCounts = badgeCounts,
                    showNotifDots = settings.showNotificationDots,
                    iconShape = settings.iconShape,
                    gridColumns = settings.gridColumns,
                    wrapIcons = settings.wrapIcons,
                    showLabels = true,
                    onLaunchApp = { app ->
                        tickHaptic()
                        showAppDrawer = false
                        AppRepository.launchApp(context, app.packageName)
                    },
                    onLongPressApp = { app -> tickHaptic(); selectedAppForAction = app },
                    onDismiss = { showAppDrawer = false }
                )
            }

            // Studio Tema Sheet
            AnimatedVisibility(
                visible = showThemePicker,
                enter = fadeIn() + slideInVertically { it / 4 },
                exit = fadeOut() + slideOutVertically { it / 4 }
            ) {
                ThemePickerSheet(
                    activeTheme = activeTheme,
                    settings = settings,
                    onSelectTheme = { id -> tickHaptic(); settingsRepo.selectTheme(id); wallpaperReloadTick++ },
                    onToggleAutoTheme = { tickHaptic(); settingsRepo.setAutoThemeByTime(it) },
                    onSelectDayTheme = { settingsRepo.setDayTheme(it) },
                    onSelectNightTheme = { settingsRepo.setNightTheme(it) },
                    onSelectWallpaper = { preset -> settingsRepo.setWallpaperOverride(preset); wallpaperReloadTick++ },
                    onPickGalleryPhoto = {
                        galleryPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                    },
                    onSelectIconShape = { tickHaptic(); settingsRepo.setIconShape(it) },
                    onChangeIconSize = { settingsRepo.setIconSizeDp(it) },
                    onChangeBlur = { settingsRepo.setBlurOverride(it) },
                    onChangeDockGap = { settingsRepo.setDockBottomGapDp(it) },
                    onToggleNotifDots = { tickHaptic(); settingsRepo.setShowNotificationDots(it) },
                    onToggleHaptics = { settingsRepo.setEnableHaptics(it) },
                    onToggleSyncDarkMode = { enabled ->
                        settingsRepo.setSyncSystemDarkMode(enabled)
                        if (enabled && !SystemSyncHelper.hasWriteSecureSettings(context)) {
                            Toast.makeText(context, "Jalankan perintah ADB 1x agar izin aktif", Toast.LENGTH_LONG).show()
                        } else if (enabled) {
                            SystemSyncHelper.applySystemDarkMode(context, !activeTheme.isLight)
                        }
                    },
                    onSyncWallpaperNow = {
                        scope.launch {
                            val ok = WallpaperManagerHelper.syncToSystemWallpaper(context, activeWallpaperPreset)
                            Toast.makeText(
                                context,
                                if (ok) "Wallpaper sistem disinkronkan (Material You)" else "Gagal mengatur wallpaper sistem",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onOpenBackupDialog = {
                        showThemePicker = false
                        backupDraft = settingsRepo.exportBackupJson()
                        showBackupDialog = true
                    },
                    onDismiss = { showThemePicker = false }
                )
            }

            // Long-press app action menu
            selectedAppForAction?.let { app ->
                val pinnedHome = settings.homePackages.contains(app.packageName)
                val pinnedDock = settings.dockPackages.contains(app.packageName)
                val isHidden = settings.hiddenPackages.contains(app.packageName)
                val firstFolder = settings.folders.firstOrNull()
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.44f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { selectedAppForAction = null }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(268.dp)
                            .themedSurface(theme = activeTheme, cornerRadius = 24.dp, elevated = true, shadowScale = 1f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text(
                            text = settings.displayLabel(app.packageName, app.label),
                            color = activeTheme.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = if (pinnedHome) "Lepas dari Home" else "Sematkan ke Home",
                            leading = { AppGridIcon(activeTheme.textPrimary, Modifier.size(17.dp)) },
                            onClick = { settingsRepo.toggleHomePin(app.packageName); selectedAppForAction = null }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = if (pinnedDock) "Lepas dari Dock" else "Sematkan ke Dock",
                            leading = { PaletteGlyph(activeTheme.textPrimary, Modifier.size(17.dp)) },
                            onClick = { settingsRepo.toggleDockPin(app.packageName); selectedAppForAction = null }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = if (firstFolder != null) "Masuk/Keluar: ${firstFolder.name}" else "Buat Folder Baru",
                            leading = { Icon(Icons.Rounded.Add, null, tint = activeTheme.textPrimary, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                if (firstFolder != null) {
                                    settingsRepo.toggleAppInFolder(firstFolder.id, app.packageName)
                                } else {
                                    settingsRepo.createFolder("Favorit", app.packageName)
                                }
                                selectedAppForAction = null
                            }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "Ganti Nama Label",
                            leading = { Icon(Icons.Rounded.Edit, null, tint = activeTheme.textPrimary, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                renameDraft = settings.displayLabel(app.packageName, app.label)
                                renameTargetApp = app
                                selectedAppForAction = null
                            }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = if (isHidden) "Tampilkan Lagi di Drawer" else "Sembunyikan (Hide App)",
                            leading = { Icon(Icons.Rounded.Settings, null, tint = activeTheme.textSecondary, modifier = Modifier.size(18.dp)) },
                            onClick = {
                                settingsRepo.toggleHiddenApp(app.packageName)
                                selectedAppForAction = null
                            }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "Info Aplikasi",
                            leading = { Icon(Icons.Rounded.Info, null, tint = activeTheme.textPrimary, modifier = Modifier.size(18.dp)) },
                            onClick = { AppRepository.openAppInfo(context, app.packageName); selectedAppForAction = null }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "Hapus Aplikasi",
                            leading = { Icon(Icons.Rounded.Delete, null, tint = activeTheme.dangerColor, modifier = Modifier.size(18.dp)) },
                            onClick = { AppRepository.uninstallApp(context, app.packageName); selectedAppForAction = null }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "Batal",
                            leading = { Icon(Icons.Rounded.Close, null, tint = activeTheme.textSecondary, modifier = Modifier.size(18.dp)) },
                            onClick = { selectedAppForAction = null }
                        )
                    }
                }
            }

            // Rename App Dialog
            renameTargetApp?.let { target ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { renameTargetApp = null },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(290.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                            .themedSurface(theme = activeTheme, cornerRadius = 24.dp, elevated = true, shadowScale = 1f)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text("Ganti Nama Label", color = activeTheme.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themedSurface(theme = activeTheme, cornerRadius = 14.dp, inset = true, shadowScale = 0.5f)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            BasicTextField(
                                value = renameDraft,
                                onValueChange = { renameDraft = it },
                                singleLine = true,
                                textStyle = TextStyle(color = activeTheme.textPrimary, fontSize = 14.sp),
                                cursorBrush = SolidColor(activeTheme.accentColor),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(activeTheme.accentColor)
                                    .clickable {
                                        settingsRepo.setCustomLabel(target.packageName, renameDraft)
                                        renameTargetApp = null
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Simpan", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { renameTargetApp = null }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Batal", color = activeTheme.textSecondary, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }

            // Backup & Restore JSON Dialog
            if (showBackupDialog) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .clickable { showBackupDialog = false },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 22.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                            .themedSurface(theme = activeTheme, cornerRadius = 24.dp, elevated = true, shadowScale = 1f)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text("Backup & Restore JSON", color = activeTheme.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Text("Salin JSON untuk backup, atau tempel JSON lama lalu tekan Pulihkan.", color = activeTheme.textSecondary, fontSize = 11.sp)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(200.dp)
                                .themedSurface(theme = activeTheme, cornerRadius = 14.dp, inset = true, shadowScale = 0.45f)
                                .padding(10.dp)
                                .verticalScroll(rememberScrollState())
                        ) {
                            BasicTextField(
                                value = backupDraft,
                                onValueChange = { backupDraft = it },
                                textStyle = TextStyle(color = activeTheme.textPrimary, fontSize = 10.sp, fontFamily = FontFamily.Monospace),
                                cursorBrush = SolidColor(activeTheme.accentColor),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(activeTheme.accentColor)
                                    .clickable {
                                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                        cm.setPrimaryClip(ClipData.newPlainText("PrismBackup", backupDraft))
                                        Toast.makeText(context, "Backup JSON disalin", Toast.LENGTH_SHORT).show()
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Salin JSON", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .themedSurface(activeTheme, cornerRadius = 12.dp, elevated = true, shadowScale = 0.4f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable {
                                        val ok = settingsRepo.importBackupJson(backupDraft)
                                        Toast.makeText(
                                            context,
                                            if (ok) "Pengaturan dipulihkan!" else "Format JSON tidak valid",
                                            Toast.LENGTH_SHORT
                                        ).show()
                                        if (ok) { wallpaperReloadTick++; showBackupDialog = false }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Pulihkan", color = activeTheme.textPrimary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
