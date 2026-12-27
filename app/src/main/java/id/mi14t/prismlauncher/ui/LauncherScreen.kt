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
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.unit.IntOffset
import kotlin.math.abs
import kotlin.math.roundToInt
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
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Home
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
    val effectiveOverlayAlpha = remember(settings, activeTheme) { settings.resolveOverlayAlpha(activeTheme) }

    LaunchedEffect(activeTheme.isLight, settings.syncSystemDarkMode) {
        onSystemBarContrastChanged(activeTheme.isLight)
        if (settings.syncSystemDarkMode) {
            SystemSyncHelper.applySystemDarkMode(context, useDarkMode = !activeTheme.isLight)
        }
    }

    var wallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaperReloadTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeWallpaperPreset, effectiveBlur, wallpaperReloadTick) {
        wallpaperBitmap = WallpaperManagerHelper.loadWallpaperBitmap(
            context = context,
            preset = activeWallpaperPreset,
            blurStrength = effectiveBlur
        )
    }

    var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(Unit) {
        val loaded = AppRepository.loadInstalledApps(context)
        allApps = loaded
        if (!settings.defaultsInitialized && loaded.isNotEmpty()) {
            val dock = AppRepository.pickDefaultDock(loaded)
            val page1 = AppRepository.pickDefaultHome(loaded, dock)
            val folders = AppRepository.pickDefaultFolders(loaded)
            val excluded = (dock + page1).toSet()
            val page2 = AppRepository.pickDefaultPage2(loaded, excluded)
            settingsRepo.initializeDefaultApps(dock, page1, page2, folders)
        }
    }

    val appMap = remember(allApps) { allApps.associateBy { it.packageName } }
    val dockApps = remember(settings.dockPackages, appMap) {
        settings.dockPackages.mapNotNull { appMap[it] }
    }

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
                    Toast.makeText(context, "Wallpaper galeri diterapkan!", Toast.LENGTH_SHORT).show()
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
    var manageFolder by remember { mutableStateOf<AppFolder?>(null) }
    var createFolderDialogForPkg by remember { mutableStateOf<String?>(null) }
    var showCreateFolderDialog by remember { mutableStateOf(false) }
    var folderNameDraft by remember { mutableStateOf("") }
    var renamingFolder by remember { mutableStateOf<AppFolder?>(null) }
    var selectedAppForAction by remember { mutableStateOf<AppEntry?>(null) }
    var actionFromHomePage by remember { mutableIntStateOf(0) } // 0 = drawer/dock, 1..3 = home page
    var draggingHomeApp by remember { mutableStateOf<AppEntry?>(null) }
    var dragOffsetX by remember { mutableStateOf(0f) }
    var dragOffsetY by remember { mutableStateOf(0f) }
    var pickFolderForApp by remember { mutableStateOf<AppEntry?>(null) }
    var renameTargetApp by remember { mutableStateOf<AppEntry?>(null) }
    var renameDraft by remember { mutableStateOf("") }
    var showBackupDialog by remember { mutableStateOf(false) }
    var backupDraft by remember { mutableStateOf("") }

    val homePagerState = rememberPagerState(initialPage = 0, pageCount = { settings.homePageCount })
    val homeAlpha by animateFloatAsState(targetValue = if (showAppDrawer) 0f else 1f, label = "homeAlpha")

    val hasAnyModalOpen = showBackupDialog || showCreateFolderDialog || renamingFolder != null ||
        renameTargetApp != null || pickFolderForApp != null || manageFolder != null ||
        selectedAppForAction != null || openFolder != null || showThemePicker ||
        showPopupMenu || showAppDrawer || draggingHomeApp != null

    BackHandler(enabled = hasAnyModalOpen) {
        when {
            draggingHomeApp != null -> draggingHomeApp = null
            showBackupDialog -> showBackupDialog = false
            showCreateFolderDialog -> showCreateFolderDialog = false
            renamingFolder != null -> renamingFolder = null
            renameTargetApp != null -> renameTargetApp = null
            pickFolderForApp != null -> pickFolderForApp = null
            manageFolder != null -> manageFolder = null
            selectedAppForAction != null -> selectedAppForAction = null
            openFolder != null -> openFolder = null
            showThemePicker -> showThemePicker = false
            showPopupMenu -> showPopupMenu = false
            showAppDrawer -> showAppDrawer = false
        }
    }

    fun handleSwipeDownNotifications() {
        tickHaptic()
        if (!SystemSyncHelper.expandNotificationShade(context)) {
            Toast.makeText(
                context,
                "Aktifkan 'Prism Launcher Gestures' di Aksesibilitas untuk panel notifikasi",
                Toast.LENGTH_SHORT
            ).show()
        }
    }

    fun handleSwipeDownControlCenter() {
        tickHaptic()
        if (!SystemSyncHelper.expandQuickSettings(context)) {
            Toast.makeText(
                context,
                "Aktifkan 'Prism Launcher Gestures' di Aksesibilitas untuk Pusat Kontrol",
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
                .pointerInput(hasAnyModalOpen) {
                    if (hasAnyModalOpen) return@pointerInput
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        val startX = down.position.x
                        val startY = down.position.y
                        val halfWidth = size.width / 2f
                        var triggered = false

                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) break
                            val dx = change.position.x - startX
                            val dy = change.position.y - startY

                            // Trigger strictly on vertical drags so HorizontalPager & taps keep working smoothly
                            if (!triggered && abs(dy) > 72f && abs(dy) > abs(dx) * 1.35f) {
                                triggered = true
                                if (dy < 0f) {
                                    // Swipe UP anywhere on Home -> App Drawer
                                    tickHaptic()
                                    showAppDrawer = true
                                } else {
                                    // Swipe DOWN split: Left half -> Notifications, Right half -> Control Center
                                    if (startX < halfWidth) {
                                        handleSwipeDownNotifications()
                                    } else {
                                        handleSwipeDownControlCenter()
                                    }
                                }
                                break
                            }
                        }
                    }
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

            // Custom adjustable overlay tint so personal photos shine brightly!
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(activeTheme.backgroundOverlay.copy(alpha = effectiveOverlayAlpha))
            )

            // Main Multi-Page Home Layout (smoothly hides behind App Drawer to eliminate ghost text!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = homeAlpha }
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                // Swipeable 1 / 2 / 3 Home Screens
                HorizontalPager(
                    state = homePagerState,
                    modifier = Modifier.weight(1f).fillMaxWidth()
                ) { pageIndex ->
                    val pageNumber = pageIndex + 1
                    val pageItems = remember(
                        pageNumber, settings.homePage1Packages, settings.homePage2Packages,
                        settings.homePage3Packages, settings.folders, settings.hiddenPackages, appMap
                    ) {
                        val folderItems = settings.folders
                            .filter { it.homePage == pageNumber && it.packages.any { p -> appMap.containsKey(p) } }
                            .map { HomeGridItem.Folder(it) }
                        val appItems = settings.homePackagesForPage(pageIndex)
                            .filterNot { settings.hiddenPackages.contains(it) }
                            .mapNotNull { appMap[it] }
                            .map { HomeGridItem.App(it) }
                        appItems + folderItems
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 2.dp)
                    ) {
                        // Show Header + Widget Stack on Page 1 so Page 2+ stays clean & spacious!
                        if (pageIndex == 0) {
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
                                        Text(periodText, color = activeTheme.textPrimary, fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.8.sp)
                                        Text(dateText, color = activeTheme.textSecondary, fontSize = 10.sp, fontWeight = FontWeight.Medium)
                                    }
                                }

                                if (settings.showQuickPills) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        ThemedIconPill(activeTheme, size = 38.dp, onClick = { handleSwipeDownNotifications() }) {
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
                        } else {
                            // Subtle label + settings shortcut on Page 2 / Page 3
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Layar $pageNumber",
                                    color = activeTheme.textSecondary.copy(alpha = 0.75f),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                ThemedIconPill(activeTheme, size = 34.dp, onClick = { tickHaptic(); showThemePicker = true }) {
                                    PaletteGlyph(activeTheme.textPrimary, Modifier.size(15.dp))
                                }
                            }
                        }

                        Spacer(modifier = Modifier.height(12.dp))

                        LazyVerticalGrid(
                            columns = GridCells.Fixed(settings.gridColumns),
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(top = 6.dp, bottom = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.Bottom),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            items(pageItems, key = { it.key }) { item ->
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
                                            onLongClick = { tickHaptic(); actionFromHomePage = pageNumber; selectedAppForAction = app }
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
                                            onClick = { tickHaptic(); openFolder = f },
                                            onLongClick = { tickHaptic(); manageFolder = f }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Page dots + subtle swipe-up drawer handle right above Dock!
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 5.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (settings.homePageCount > 1) {
                        repeat(settings.homePageCount) { idx ->
                            val active = homePagerState.currentPage == idx
                            Box(
                                modifier = Modifier
                                    .padding(horizontal = 3.dp)
                                    .height(5.dp)
                                    .width(if (active) 16.dp else 5.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (active) activeTheme.accentColor
                                        else activeTheme.textPrimary.copy(alpha = 0.35f)
                                    )
                            )
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .size(width = 36.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(activeTheme.textPrimary.copy(alpha = 0.35f))
                        )
                    }
                }

                // Clean Bottom Dock (NO App Grid button — swipe up anywhere to open App Drawer!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            var dragSum = 0f
                            detectVerticalDragGestures(
                                onDragStart = { dragSum = 0f },
                                onVerticalDrag = { _, dy ->
                                    dragSum += dy
                                    if (dragSum < -50f) {
                                        tickHaptic()
                                        showAppDrawer = true
                                        dragSum = 0f
                                    }
                                }
                            )
                        }
                        .themedSurface(
                            theme = activeTheme,
                            cornerRadius = activeTheme.dockCornerDp.dp,
                            inset = true,
                            shadowScale = 0.72f
                        )
                        .padding(horizontal = 10.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    val dockTileSize = if (dockApps.size >= 5) 50.dp else 54.dp
                    dockApps.take(5).forEach { app ->
                        val badge = if (settings.showNotificationDots) (badgeCounts[app.packageName] ?: 0) else 0
                        AppIconTile(
                            theme = activeTheme,
                            app = app,
                            displayLabel = settings.displayLabel(app.packageName, app.label),
                            wrapIcon = settings.wrapIcons,
                            showLabel = false,
                            iconShape = settings.iconShape,
                            badgeCount = badge,
                            tileSize = dockTileSize,
                            onClick = { tickHaptic(); AppRepository.launchApp(context, app.packageName) },
                            onLongClick = { tickHaptic(); actionFromHomePage = 0; selectedAppForAction = app }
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
                    .padding(top = 60.dp, end = 16.dp)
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
                        .background(Color.Black.copy(alpha = 0.44f))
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
                            .padding(horizontal = 24.dp)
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
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                ThemedIconPill(activeTheme, size = 34.dp, onClick = {
                                    openFolder = null
                                    manageFolder = freshFolder
                                }) {
                                    Icon(Icons.Rounded.Settings, "Atur Folder", tint = activeTheme.textPrimary, modifier = Modifier.size(16.dp))
                                }
                                ThemedIconPill(activeTheme, size = 34.dp, onClick = { openFolder = null }) {
                                    Icon(Icons.Rounded.Close, "Tutup", tint = activeTheme.textPrimary, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        if (folderApps.isEmpty()) {
                            Text(
                                "Folder kosong. Tekan-tahan ikon aplikasi di App Drawer untuk memasukkannya ke sini.",
                                color = activeTheme.textSecondary,
                                fontSize = 12.sp
                            )
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(4),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                        tileSize = 54.dp,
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
            }

            // Swipe-Up App Drawer (custom folders at top + bottom Search pill + "+ Folder")
            AnimatedVisibility(
                visible = showAppDrawer,
                enter = fadeIn() + slideInVertically { it / 4 },
                exit = fadeOut() + slideOutVertically { it / 4 }
            ) {
                AppDrawerOverlay(
                    theme = activeTheme,
                    apps = allApps,
                    appMap = appMap,
                    folders = settings.folders,
                    customLabels = settings.customLabels,
                    hiddenPackages = settings.hiddenPackages,
                    showHiddenApps = settings.showHiddenAppsInDrawer,
                    badgeCounts = badgeCounts,
                    showNotifDots = settings.showNotificationDots,
                    iconShape = settings.iconShape,
                    drawerDimPercent = settings.drawerDimPercent,
                    gridColumns = settings.gridColumns,
                    wrapIcons = settings.wrapIcons,
                    showLabels = settings.showDrawerLabels,
                    onLaunchApp = { app ->
                        tickHaptic()
                        showAppDrawer = false
                        AppRepository.launchApp(context, app.packageName)
                    },
                    onLongPressApp = { app -> tickHaptic(); actionFromHomePage = 0; selectedAppForAction = app },
                    onOpenFolder = { f -> tickHaptic(); openFolder = f },
                    onLongPressFolder = { f -> tickHaptic(); manageFolder = f },
                    onCreateFolderClick = {
                        tickHaptic()
                        folderNameDraft = ""
                        createFolderDialogForPkg = null
                        showCreateFolderDialog = true
                    },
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
                    onChangeOverlayPercent = { settingsRepo.setWallpaperOverlayPercent(it) },
                    onChangeDrawerDim = { settingsRepo.setDrawerDimPercent(it) },
                    onSelectHomePageCount = { tickHaptic(); settingsRepo.setHomePageCount(it) },
                    onSelectIconShape = { tickHaptic(); settingsRepo.setIconShape(it) },
                    onChangeIconSize = { settingsRepo.setIconSizeDp(it) },
                    onChangeBlur = { settingsRepo.setBlurOverride(it) },
                    onChangeDockGap = { settingsRepo.setDockBottomGapDp(it) },
                    onToggleDrawerLabels = { settingsRepo.setShowDrawerLabels(it) },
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
                val isOnAnyHome = settings.homePage1Packages.contains(app.packageName) ||
                    settings.homePage2Packages.contains(app.packageName) ||
                    settings.homePage3Packages.contains(app.packageName)
                val pinnedDock = settings.dockPackages.contains(app.packageName)
                val isHidden = settings.hiddenPackages.contains(app.packageName)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.44f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            selectedAppForAction = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(276.dp)
                            .themedSurface(theme = activeTheme, cornerRadius = 24.dp, elevated = true, shadowScale = 1f)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = settings.displayLabel(app.packageName, app.label),
                            color = activeTheme.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        if (actionFromHomePage == 0) {
                            // Clean single button from App Drawer / Dock!
                            PopupMenuItemRow(
                                activeTheme,
                                if (isOnAnyHome) "Hapus dari Layar Utama" else "Tambah ke Layar Utama",
                                leading = {
                                    Icon(Icons.Rounded.Home, null, tint = activeTheme.textPrimary, modifier = Modifier.size(17.dp))
                                }
                            ) {
                                if (isOnAnyHome) {
                                    settingsRepo.removeFromHome(app.packageName)
                                } else {
                                    val target = (homePagerState.currentPage + 1).coerceIn(1, 3)
                                    settingsRepo.moveAppToPage(app.packageName, target)
                                    Toast.makeText(context, "Ditambahkan ke Layar $target", Toast.LENGTH_SHORT).show()
                                }
                                selectedAppForAction = null
                            }
                        } else {
                            // From Home: Slide/Move smoothly between Layar 1 <-> Layar 2!
                            val targetPage = if (actionFromHomePage == 1) 2 else 1
                            PopupMenuItemRow(
                                activeTheme,
                                if (actionFromHomePage == 1) "Geser / Pindah ke Layar 2" else "Geser / Pindah ke Layar 1",
                                leading = {
                                    Icon(Icons.Rounded.Home, null, tint = activeTheme.accentColor, modifier = Modifier.size(17.dp))
                                }
                            ) {
                                settingsRepo.moveAppToPage(app.packageName, targetPage)
                                selectedAppForAction = null
                                scope.launch {
                                    homePagerState.animateScrollToPage((targetPage - 1).coerceIn(0, settings.homePageCount - 1))
                                }
                            }
                            PopupMenuItemRow(
                                activeTheme,
                                "Seret Ikon ke Tepi Layar…",
                                leading = {
                                    PaletteGlyph(activeTheme.textPrimary, Modifier.size(17.dp))
                                }
                            ) {
                                dragOffsetX = 0f
                                dragOffsetY = 0f
                                draggingHomeApp = app
                                selectedAppForAction = null
                            }
                            PopupMenuItemRow(
                                activeTheme,
                                "Hapus dari Layar Utama",
                                leading = {
                                    Icon(Icons.Rounded.Close, null, tint = activeTheme.textSecondary, modifier = Modifier.size(17.dp))
                                }
                            ) {
                                settingsRepo.removeFromHome(app.packageName)
                                selectedAppForAction = null
                            }
                        }
                        PopupMenuItemRow(activeTheme, if (pinnedDock) "Lepas dari Dock" else "Sematkan ke Dock", leading = {
                            PaletteGlyph(activeTheme.textPrimary, Modifier.size(17.dp))
                        }) { settingsRepo.toggleDockPin(app.packageName); selectedAppForAction = null }
                        PopupMenuItemRow(activeTheme, "Pilih / Tambah Folder", leading = {
                            Icon(Icons.Rounded.Add, null, tint = activeTheme.textPrimary, modifier = Modifier.size(18.dp))
                        }) { pickFolderForApp = app; selectedAppForAction = null }
                        PopupMenuItemRow(activeTheme, "Ganti Nama Label", leading = {
                            Icon(Icons.Rounded.Edit, null, tint = activeTheme.textPrimary, modifier = Modifier.size(17.dp))
                        }) { renameDraft = settings.displayLabel(app.packageName, app.label); renameTargetApp = app; selectedAppForAction = null }
                        PopupMenuItemRow(activeTheme, if (isHidden) "Tampilkan Lagi" else "Sembunyikan (Hide)", leading = {
                            Icon(Icons.Rounded.Settings, null, tint = activeTheme.textSecondary, modifier = Modifier.size(17.dp))
                        }) { settingsRepo.toggleHiddenApp(app.packageName); selectedAppForAction = null }
                        PopupMenuItemRow(activeTheme, "Info Aplikasi", leading = {
                            Icon(Icons.Rounded.Info, null, tint = activeTheme.textPrimary, modifier = Modifier.size(17.dp))
                        }) { AppRepository.openAppInfo(context, app.packageName); selectedAppForAction = null }
                        PopupMenuItemRow(activeTheme, "Hapus Aplikasi", leading = {
                            Icon(Icons.Rounded.Delete, null, tint = activeTheme.dangerColor, modifier = Modifier.size(17.dp))
                        }) { AppRepository.uninstallApp(context, app.packageName); selectedAppForAction = null }
                        PopupMenuItemRow(activeTheme, "Batal", leading = {
                            Icon(Icons.Rounded.Close, null, tint = activeTheme.textSecondary, modifier = Modifier.size(17.dp))
                        }) { selectedAppForAction = null }
                    }
                }
            }

            // Interactive Edge-Drag Overlay to physically slide an app between Layar 1 and Layar 2!
            draggingHomeApp?.let { dragApp ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.48f))
                        .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {
                            draggingHomeApp = null
                        },
                    contentAlignment = Alignment.Center
                ) {
                    // Left edge zone: Layar 1
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 10.dp)
                            .width(86.dp)
                            .height(180.dp)
                            .themedSurface(
                                theme = activeTheme,
                                cornerRadius = 22.dp,
                                highlighted = dragOffsetX < -160f,
                                elevated = true,
                                shadowScale = 0.7f
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("←\nLayar 1", color = activeTheme.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    // Right edge zone: Layar 2
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 10.dp)
                            .width(86.dp)
                            .height(180.dp)
                            .themedSurface(
                                theme = activeTheme,
                                cornerRadius = 22.dp,
                                highlighted = dragOffsetX > 160f,
                                elevated = true,
                                shadowScale = 0.7f
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Text("→\nLayar 2", color = activeTheme.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }

                    // Draggable app icon in center
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier = Modifier
                            .offset { IntOffset(dragOffsetX.roundToInt(), dragOffsetY.roundToInt()) }
                            .pointerInput(dragApp.packageName) {
                                detectDragGestures(
                                    onDragEnd = {
                                        val dest = when {
                                            dragOffsetX < -160f -> 1
                                            dragOffsetX > 160f -> 2
                                            else -> 0
                                        }
                                        if (dest > 0) {
                                            tickHaptic()
                                            settingsRepo.moveAppToPage(dragApp.packageName, dest)
                                            Toast.makeText(context, "${dragApp.label} dipindah ke Layar $dest", Toast.LENGTH_SHORT).show()
                                            scope.launch {
                                                homePagerState.animateScrollToPage((dest - 1).coerceIn(0, 1))
                                            }
                                        }
                                        draggingHomeApp = null
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                    },
                                    onDragCancel = {
                                        draggingHomeApp = null
                                        dragOffsetX = 0f
                                        dragOffsetY = 0f
                                    },
                                    onDrag = { change, amount ->
                                        change.consume()
                                        dragOffsetX += amount.x
                                        dragOffsetY += amount.y
                                    }
                                )
                            }
                    ) {
                        AppIconTile(
                            theme = activeTheme,
                            app = dragApp,
                            displayLabel = settings.displayLabel(dragApp.packageName, dragApp.label),
                            wrapIcon = settings.wrapIcons,
                            showLabel = true,
                            iconShape = settings.iconShape,
                            badgeCount = 0,
                            tileSize = 72.dp,
                            onClick = {},
                            onLongClick = {}
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            "Geser kiri / kanan untuk pindah layar",
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium
                        )
                    }
                }
            }

            // Pick Folder for App modal
            pickFolderForApp?.let { targetApp ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { pickFolderForApp = null },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(280.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                            .themedSurface(theme = activeTheme, cornerRadius = 24.dp, elevated = true, shadowScale = 1f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text("Pilih Folder: ${targetApp.label}", color = activeTheme.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        settings.folders.forEach { folder ->
                            val inside = folder.packages.contains(targetApp.packageName)
                            PopupMenuItemRow(
                                theme = activeTheme,
                                title = if (inside) "✓ ${folder.name} (keluarkan)" else folder.name,
                                highlighted = inside,
                                leading = { AppGridIcon(activeTheme.textPrimary, Modifier.size(16.dp)) }
                            ) {
                                settingsRepo.toggleAppInFolder(folder.id, targetApp.packageName)
                            }
                        }
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "+ Buat Folder Baru",
                            leading = { Icon(Icons.Rounded.Add, null, tint = activeTheme.accentColor, modifier = Modifier.size(18.dp)) }
                        ) {
                            folderNameDraft = ""
                            createFolderDialogForPkg = targetApp.packageName
                            pickFolderForApp = null
                            showCreateFolderDialog = true
                        }
                        PopupMenuItemRow(activeTheme, "Selesai", leading = {
                            Icon(Icons.Rounded.Close, null, tint = activeTheme.textSecondary, modifier = Modifier.size(17.dp))
                        }) { pickFolderForApp = null }
                    }
                }
            }

            // Manage Folder dialog (Rename / Show in Drawer / Pin to Home Page 1-3 / Delete)
            manageFolder?.let { f ->
                val fresh = settings.folders.firstOrNull { it.id == f.id } ?: f
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { manageFolder = null },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(280.dp)
                            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                            .themedSurface(theme = activeTheme, cornerRadius = 24.dp, elevated = true, shadowScale = 1f)
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        Text("Folder: ${fresh.name}", color = activeTheme.textPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                        PopupMenuItemRow(activeTheme, "Ganti Nama Folder", leading = {
                            Icon(Icons.Rounded.Edit, null, tint = activeTheme.textPrimary, modifier = Modifier.size(17.dp))
                        }) { folderNameDraft = fresh.name; renamingFolder = fresh; manageFolder = null }
                        PopupMenuItemRow(activeTheme, "Tampil di Drawer: ${if (fresh.showInDrawer) "ON" else "OFF"}", leading = {
                            AppGridIcon(activeTheme.textPrimary, Modifier.size(16.dp))
                        }) { settingsRepo.toggleFolderInDrawer(fresh.id) }
                        PopupMenuItemRow(activeTheme, if (fresh.homePage == 1) "✓ Di Home Layar 1" else "Tampilkan di Home Layar 1", highlighted = fresh.homePage == 1, leading = {
                            Icon(Icons.Rounded.Home, null, tint = activeTheme.textPrimary, modifier = Modifier.size(17.dp))
                        }) { settingsRepo.setFolderHomePage(fresh.id, if (fresh.homePage == 1) 0 else 1) }
                        PopupMenuItemRow(activeTheme, if (fresh.homePage == 2) "✓ Di Home Layar 2" else "Tampilkan di Home Layar 2", highlighted = fresh.homePage == 2, leading = {
                            Icon(Icons.Rounded.Home, null, tint = activeTheme.textSecondary, modifier = Modifier.size(17.dp))
                        }) { settingsRepo.setFolderHomePage(fresh.id, if (fresh.homePage == 2) 0 else 2) }
                        PopupMenuItemRow(activeTheme, "Hapus Folder", leading = {
                            Icon(Icons.Rounded.Delete, null, tint = activeTheme.dangerColor, modifier = Modifier.size(17.dp))
                        }) { settingsRepo.deleteFolder(fresh.id); manageFolder = null }
                        PopupMenuItemRow(activeTheme, "Tutup", leading = {
                            Icon(Icons.Rounded.Close, null, tint = activeTheme.textSecondary, modifier = Modifier.size(17.dp))
                        }) { manageFolder = null }
                    }
                }
            }

            // Create / Rename Folder Dialog
            if (showCreateFolderDialog || renamingFolder != null) {
                val isRename = renamingFolder != null
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.5f))
                        .clickable { showCreateFolderDialog = false; renamingFolder = null },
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
                        Text(if (isRename) "Ganti Nama Folder" else "Buat Folder Baru", color = activeTheme.textPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .themedSurface(theme = activeTheme, cornerRadius = 14.dp, inset = true, shadowScale = 0.5f)
                                .padding(horizontal = 14.dp, vertical = 12.dp)
                        ) {
                            if (folderNameDraft.isEmpty()) {
                                Text("Contoh: Game, Kerja, Streaming", color = activeTheme.textSecondary.copy(alpha = 0.65f), fontSize = 13.sp)
                            }
                            BasicTextField(
                                value = folderNameDraft,
                                onValueChange = { folderNameDraft = it },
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
                                        if (isRename) {
                                            settingsRepo.renameFolder(renamingFolder!!.id, folderNameDraft)
                                            renamingFolder = null
                                        } else {
                                            val pkgs = createFolderDialogForPkg?.let { listOf(it) } ?: emptyList()
                                            settingsRepo.createFolder(folderNameDraft, pkgs, showInDrawer = true, homePage = 0)
                                            showCreateFolderDialog = false
                                            createFolderDialogForPkg = null
                                        }
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(if (isRename) "Simpan" else "Buat", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { showCreateFolderDialog = false; renamingFolder = null }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text("Batal", color = activeTheme.textSecondary, fontSize = 13.sp)
                            }
                        }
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
