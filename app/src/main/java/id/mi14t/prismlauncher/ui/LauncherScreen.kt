package id.mi14t.prismlauncher.ui

import android.Manifest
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import id.mi14t.prismlauncher.data.AppEntry
import id.mi14t.prismlauncher.data.AppRepository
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun LauncherScreen(
    settingsRepo: SettingsRepository,
    weatherRepo: WeatherRepository,
    onSystemBarContrastChanged: (isLightTheme: Boolean) -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val settings by settingsRepo.settings.collectAsState()

    // Periodic clock update (keeps auto day/night theme and time fresh)
    var currentHour by remember { mutableIntStateOf(Calendar.getInstance().get(Calendar.HOUR_OF_DAY)) }
    var timeText by remember { mutableStateOf("") }
    var periodText by remember { mutableStateOf("") }
    var dateText by remember { mutableStateOf("") }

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
            delay(15_000L)
        }
    }

    val activeTheme = remember(settings, currentHour) {
        settings.resolveActiveTheme(currentHour)
    }
    val activeWallpaperPreset = remember(settings, activeTheme) {
        settings.resolveWallpaperPreset(activeTheme)
    }

    // Update status/navigation bar icons for Xiaomi 14T Pro's 3-button bar & punch-hole
    LaunchedEffect(activeTheme.isLight, settings.syncSystemDarkMode) {
        onSystemBarContrastChanged(activeTheme.isLight)
        if (settings.syncSystemDarkMode) {
            SystemSyncHelper.applySystemDarkMode(context, useDarkMode = !activeTheme.isLight)
        }
    }

    // Load cached blurred wallpaper bitmap off the UI thread (120–144Hz smooth!)
    var wallpaperBitmap by remember { mutableStateOf<Bitmap?>(null) }
    var wallpaperReloadTick by remember { mutableIntStateOf(0) }
    LaunchedEffect(activeWallpaperPreset, activeTheme.backdropBlurStrength, wallpaperReloadTick) {
        wallpaperBitmap = WallpaperManagerHelper.loadWallpaperBitmap(
            context = context,
            preset = activeWallpaperPreset,
            blurStrength = activeTheme.backdropBlurStrength
        )
    }

    // Installed apps
    var allApps by remember { mutableStateOf<List<AppEntry>>(emptyList()) }
    LaunchedEffect(Unit) {
        val loaded = AppRepository.loadInstalledApps(context)
        allApps = loaded
        if (!settings.defaultsInitialized && loaded.isNotEmpty()) {
            val dock = AppRepository.pickDefaultDock(loaded)
            val home = AppRepository.pickDefaultHome(loaded, dock)
            settingsRepo.initializeDefaultApps(dock, home)
        }
    }

    val appMap = remember(allApps) { allApps.associateBy { it.packageName } }
    val dockApps = remember(settings.dockPackages, appMap) {
        settings.dockPackages.mapNotNull { appMap[it] }
    }
    val homeApps = remember(settings.homePackages, appMap) {
        settings.homePackages.mapNotNull { appMap[it] }
    }

    // Weather state (auto GPS location)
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
        if (granted.values.any { it }) {
            refreshWeather()
        }
    }

    LaunchedEffect(Unit) {
        val hasFine = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val hasCoarse = ContextCompat.checkSelfPermission(
            context, Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (hasFine || hasCoarse) {
            refreshWeather()
        }
    }

    // Gallery photo picker for custom wallpaper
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

    // Overlay states
    var showPopupMenu by remember { mutableStateOf(false) }
    var showThemePicker by remember { mutableStateOf(false) }
    var showAppDrawer by remember { mutableStateOf(false) }
    var selectedAppForAction by remember { mutableStateOf<AppEntry?>(null) }

    BackHandler(enabled = selectedAppForAction != null || showThemePicker || showPopupMenu || showAppDrawer) {
        when {
            selectedAppForAction != null -> selectedAppForAction = null
            showThemePicker -> showThemePicker = false
            showPopupMenu -> showPopupMenu = false
            showAppDrawer -> showAppDrawer = false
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
                    onClick = { showPopupMenu = false },
                    onLongClick = { showPopupMenu = true }
                )
                .pointerInput(Unit) {
                    var totalDrag = 0f
                    detectVerticalDragGestures(
                        onDragStart = { totalDrag = 0f },
                        onVerticalDrag = { _, dragAmount ->
                            totalDrag += dragAmount
                            if (totalDrag < -110f && !showAppDrawer && !showThemePicker) {
                                showAppDrawer = true
                                totalDrag = 0f
                            }
                        }
                    )
                }
        ) {
            // Cached wallpaper layer
            wallpaperBitmap?.let { bmp ->
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }

            // Theme overlay tint for readability & cohesive mood
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(activeTheme.backgroundOverlay)
            )

            // Main Home content (respects punch-hole status bar & 3-button nav bar!)
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = 18.dp, vertical = 14.dp)
            ) {
                // Header: Clock left + Quick theme/settings pills right
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = timeText.ifEmpty { "00:00" },
                            color = activeTheme.textPrimary,
                            fontSize = 40.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = (-1.5).sp
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Column {
                            Text(
                                text = periodText,
                                color = activeTheme.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                letterSpacing = 0.8.sp
                            )
                            Text(
                                text = dateText,
                                color = activeTheme.textSecondary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Medium
                            )
                        }
                    }

                    if (settings.showQuickPills) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            ThemedIconPill(
                                theme = activeTheme,
                                size = 40.dp,
                                onClick = { SystemSyncHelper.openWifiSettings(context) }
                            ) {
                                WifiGlyph(activeTheme.textPrimary, Modifier.size(18.dp))
                            }
                            ThemedIconPill(
                                theme = activeTheme,
                                size = 40.dp,
                                onClick = { showThemePicker = true }
                            ) {
                                PaletteGlyph(activeTheme.textPrimary, Modifier.size(18.dp))
                            }
                            ThemedIconPill(
                                theme = activeTheme,
                                size = 40.dp,
                                highlighted = showPopupMenu,
                                onClick = { showPopupMenu = !showPopupMenu }
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Settings,
                                    contentDescription = "Menu",
                                    tint = activeTheme.textPrimary,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }

                // Weather widget (auto GPS location)
                if (settings.showWeatherWidget) {
                    Spacer(modifier = Modifier.height(16.dp))
                    WeatherWidgetCard(
                        theme = activeTheme,
                        weather = weather,
                        onRefreshClick = {
                            val hasFine = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_FINE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            val hasCoarse = ContextCompat.checkSelfPermission(
                                context, Manifest.permission.ACCESS_COARSE_LOCATION
                            ) == PackageManager.PERMISSION_GRANTED
                            if (hasFine || hasCoarse) {
                                refreshWeather()
                            } else {
                                locationPermissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                        Manifest.permission.ACCESS_FINE_LOCATION
                                    )
                                )
                            }
                        }
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                // Home app grid (pushes dock neatly toward bottom for one-hand Xiaomi 14T Pro use)
                LazyVerticalGrid(
                    columns = GridCells.Fixed(settings.gridColumns),
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(top = 6.dp, bottom = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(homeApps, key = { it.packageName }) { app ->
                        AppIconTile(
                            theme = activeTheme,
                            app = app,
                            wrapIcon = settings.wrapIcons,
                            showLabel = settings.showAppLabels,
                            tileSize = if (settings.gridColumns == 5) 54.dp else 60.dp,
                            onClick = { AppRepository.launchApp(context, app.packageName) },
                            onLongClick = { selectedAppForAction = app }
                        )
                    }
                }

                // Recessed bottom Dock (matches both reference designs!)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themedSurface(
                            theme = activeTheme,
                            cornerRadius = activeTheme.dockCornerDp.dp,
                            inset = true,
                            shadowScale = 0.75f
                        )
                        .padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    // App Drawer button tile
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .themedSurface(
                                theme = activeTheme,
                                cornerRadius = activeTheme.iconTileCornerDp.dp,
                                elevated = true,
                                shadowScale = 0.6f
                            )
                            .clip(RoundedCornerShape(activeTheme.iconTileCornerDp.dp))
                            .clickable { showAppDrawer = true },
                        contentAlignment = Alignment.Center
                    ) {
                        AppGridIcon(activeTheme.textPrimary, Modifier.size(22.dp))
                    }

                    dockApps.take(4).forEach { app ->
                        AppIconTile(
                            theme = activeTheme,
                            app = app,
                            wrapIcon = settings.wrapIcons,
                            showLabel = false,
                            tileSize = 56.dp,
                            onClick = { AppRepository.launchApp(context, app.packageName) },
                            onLongClick = { selectedAppForAction = app }
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))
            }

            // Right-side popup menu (styled like the reference TV launcher dropdown!)
            AnimatedVisibility(
                visible = showPopupMenu,
                enter = fadeIn() + slideInVertically { -it / 6 },
                exit = fadeOut() + slideOutVertically { -it / 6 },
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .statusBarsPadding()
                    .padding(top = 68.dp, end = 18.dp)
            ) {
                LauncherPopupMenu(
                    theme = activeTheme,
                    activeThemeName = activeTheme.name,
                    autoScheduleActive = settings.autoThemeByTime,
                    wrapIcons = settings.wrapIcons,
                    gridColumns = settings.gridColumns,
                    showWeather = settings.showWeatherWidget,
                    onOpenThemePicker = {
                        showPopupMenu = false
                        showThemePicker = true
                    },
                    onOpenWallpaperPicker = {
                        showPopupMenu = false
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onToggleWrapIcons = { settingsRepo.setWrapIcons(!settings.wrapIcons) },
                    onToggleGridColumns = {
                        settingsRepo.setGridColumns(if (settings.gridColumns == 4) 5 else 4)
                    },
                    onToggleWeather = { settingsRepo.setShowWeatherWidget(!settings.showWeatherWidget) },
                    onRefreshWeather = {
                        showPopupMenu = false
                        refreshWeather()
                        Toast.makeText(context, "Memperbarui cuaca dari GPS...", Toast.LENGTH_SHORT).show()
                    },
                    onOpenSystemSettings = {
                        showPopupMenu = false
                        SystemSyncHelper.openSystemSettings(context)
                    },
                    onSetDefaultHome = {
                        showPopupMenu = false
                        SystemSyncHelper.openHomeSettings(context)
                    },
                    onDismiss = { showPopupMenu = false }
                )
            }

            // Full App Drawer overlay
            AnimatedVisibility(
                visible = showAppDrawer,
                enter = fadeIn() + slideInVertically { it / 5 },
                exit = fadeOut() + slideOutVertically { it / 5 }
            ) {
                AppDrawerOverlay(
                    theme = activeTheme,
                    apps = allApps,
                    gridColumns = settings.gridColumns,
                    wrapIcons = settings.wrapIcons,
                    showLabels = true,
                    onLaunchApp = { app ->
                        showAppDrawer = false
                        AppRepository.launchApp(context, app.packageName)
                    },
                    onLongPressApp = { app -> selectedAppForAction = app },
                    onDismiss = { showAppDrawer = false }
                )
            }

            // Dynamic Theme Picker & Wallpaper Studio
            AnimatedVisibility(
                visible = showThemePicker,
                enter = fadeIn() + slideInVertically { it / 4 },
                exit = fadeOut() + slideOutVertically { it / 4 }
            ) {
                ThemePickerSheet(
                    activeTheme = activeTheme,
                    settings = settings,
                    onSelectTheme = { id ->
                        settingsRepo.selectTheme(id)
                        wallpaperReloadTick++
                    },
                    onToggleAutoTheme = { enabled ->
                        settingsRepo.setAutoThemeByTime(enabled)
                    },
                    onSelectDayTheme = { settingsRepo.setDayTheme(it) },
                    onSelectNightTheme = { settingsRepo.setNightTheme(it) },
                    onSelectWallpaper = { preset ->
                        settingsRepo.setWallpaperOverride(preset)
                        wallpaperReloadTick++
                    },
                    onPickGalleryPhoto = {
                        galleryPicker.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    },
                    onToggleSyncDarkMode = { enabled ->
                        settingsRepo.setSyncSystemDarkMode(enabled)
                        if (enabled && !SystemSyncHelper.hasWriteSecureSettings(context)) {
                            Toast.makeText(
                                context,
                                "Jalankan perintah ADB 1x agar izin aktif",
                                Toast.LENGTH_LONG
                            ).show()
                        } else if (enabled) {
                            SystemSyncHelper.applySystemDarkMode(context, !activeTheme.isLight)
                        }
                    },
                    onSyncWallpaperNow = {
                        scope.launch {
                            val ok = WallpaperManagerHelper.syncToSystemWallpaper(
                                context,
                                activeWallpaperPreset
                            )
                            Toast.makeText(
                                context,
                                if (ok) "Wallpaper sistem disinkronkan (Material You)" else "Gagal mengatur wallpaper sistem",
                                Toast.LENGTH_SHORT
                            ).show()
                        }
                    },
                    onDismiss = { showThemePicker = false }
                )
            }

            // Long-press app action menu (pin home / dock / info / uninstall)
            selectedAppForAction?.let { app ->
                val pinnedHome = settings.homePackages.contains(app.packageName)
                val pinnedDock = settings.dockPackages.contains(app.packageName)
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.4f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { selectedAppForAction = null }
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .width(260.dp)
                            .themedSurface(
                                theme = activeTheme,
                                cornerRadius = 24.dp,
                                elevated = true,
                                shadowScale = 1f
                            )
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = app.label,
                            color = activeTheme.textPrimary,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = if (pinnedHome) "Lepas dari Home" else "Sematkan ke Home",
                            leading = { AppGridIcon(activeTheme.textPrimary, Modifier.size(18.dp)) },
                            onClick = {
                                settingsRepo.toggleHomePin(app.packageName)
                                selectedAppForAction = null
                            }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = if (pinnedDock) "Lepas dari Dock" else "Sematkan ke Dock",
                            leading = { PaletteGlyph(activeTheme.textPrimary, Modifier.size(18.dp)) },
                            onClick = {
                                settingsRepo.toggleDockPin(app.packageName)
                                selectedAppForAction = null
                            }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "Info Aplikasi",
                            leading = {
                                Icon(Icons.Rounded.Info, null, tint = activeTheme.textPrimary, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                AppRepository.openAppInfo(context, app.packageName)
                                selectedAppForAction = null
                            }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "Hapus Aplikasi",
                            leading = {
                                Icon(Icons.Rounded.Delete, null, tint = activeTheme.dangerColor, modifier = Modifier.size(18.dp))
                            },
                            onClick = {
                                AppRepository.uninstallApp(context, app.packageName)
                                selectedAppForAction = null
                            }
                        )
                        PopupMenuItemRow(
                            theme = activeTheme,
                            title = "Batal",
                            leading = {
                                Icon(Icons.Rounded.Close, null, tint = activeTheme.textSecondary, modifier = Modifier.size(18.dp))
                            },
                            onClick = { selectedAppForAction = null }
                        )
                    }
                }
            }
        }
    }
}
