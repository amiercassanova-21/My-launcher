package id.mi14t.prismlauncher.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.mi14t.prismlauncher.data.IconShapeOption
import id.mi14t.prismlauncher.data.LauncherSettings
import id.mi14t.prismlauncher.data.SystemSyncHelper
import id.mi14t.prismlauncher.theme.LauncherThemeSpec
import id.mi14t.prismlauncher.theme.ThemeRegistry
import id.mi14t.prismlauncher.theme.WallpaperPresetId
import id.mi14t.prismlauncher.theme.themedSurface

@Composable
fun ThemePickerSheet(
    activeTheme: LauncherThemeSpec,
    settings: LauncherSettings,
    onSelectTheme: (String) -> Unit,
    onToggleAutoTheme: (Boolean) -> Unit,
    onSelectDayTheme: (String) -> Unit,
    onSelectNightTheme: (String) -> Unit,
    onSelectWallpaper: (WallpaperPresetId?) -> Unit,
    onPickGalleryPhoto: () -> Unit,
    onChangeOverlayPercent: (Int) -> Unit,
    onChangeDrawerDim: (Int) -> Unit,
    onSelectHomePageCount: (Int) -> Unit,
    onSelectIconShape: (IconShapeOption) -> Unit,
    onChangeIconSize: (Int) -> Unit,
    onChangeBlur: (Int) -> Unit,
    onChangeDockGap: (Int) -> Unit,
    onToggleDrawerLabels: (Boolean) -> Unit,
    onToggleNotifDots: (Boolean) -> Unit,
    onToggleHaptics: (Boolean) -> Unit,
    onToggleSyncDarkMode: (Boolean) -> Unit,
    onSyncWallpaperNow: () -> Unit,
    onOpenBackupDialog: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hasAdbPermission = remember(settings.syncSystemDarkMode) {
        SystemSyncHelper.hasWriteSecureSettings(context)
    }
    val hasNotifAccess = remember(settings.showNotificationDots) {
        SystemSyncHelper.isNotificationListenerEnabled(context)
    }
    val hasGestureAccess = remember {
        SystemSyncHelper.isAccessibilityEnabled()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (activeTheme.isLight) 0.28f else 0.52f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onDismiss
            ),
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(top = 44.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
                .themedSurface(
                    theme = activeTheme,
                    cornerRadius = 28.dp,
                    elevated = true,
                    shadowScale = 1.0f
                )
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .navigationBarsPadding()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column {
                    Text(
                        text = "Studio Tema",
                        color = activeTheme.textPrimary,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "${ThemeRegistry.themes.size} tema · Custom BG & Multi-Layar v1.2",
                        color = activeTheme.textSecondary,
                        fontSize = 12.sp
                    )
                }
                ThemedIconPill(theme = activeTheme, size = 38.dp, onClick = onDismiss) {
                    Icon(Icons.Rounded.Close, "Tutup", tint = activeTheme.textPrimary, modifier = Modifier.size(18.dp))
                }
            }

            // Custom Background section right near the top for easy access!
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themedSurface(theme = activeTheme, cornerRadius = 20.dp, inset = true, shadowScale = 0.55f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Custom Background / Wallpaper", color = activeTheme.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                ActionStripButton(activeTheme, "Pilih Foto Sendiri dari Galeri HP", onPickGalleryPhoto)
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudioChip(activeTheme, "Ikut Tema", settings.wallpaperOverrideId == null) { onSelectWallpaper(null) }
                    WallpaperPresetId.entries
                        .filter { it != WallpaperPresetId.CUSTOM_GALLERY }
                        .forEach { preset ->
                            StudioChip(activeTheme, preset.label, settings.wallpaperOverrideId == preset.id) {
                                onSelectWallpaper(preset)
                            }
                        }
                }
                PrecisionSliderRow(
                    theme = activeTheme,
                    label = "Overlay Tint Background",
                    valueText = if (settings.wallpaperOverlayPercent < 0) "Auto" else "${settings.wallpaperOverlayPercent}%",
                    value = if (settings.wallpaperOverlayPercent < 0) (activeTheme.backgroundOverlay.alpha * 100f) else settings.wallpaperOverlayPercent.toFloat(),
                    range = 0f..85f,
                    onValueChange = { onChangeOverlayPercent(it.toInt()) }
                )
                PrecisionSliderRow(
                    theme = activeTheme,
                    label = "Blur Background",
                    valueText = if (settings.blurOverride < 0) "Auto" else "${settings.blurOverride}",
                    value = if (settings.blurOverride < 0) (activeTheme.backdropBlurStrength * 20f) else settings.blurOverride.toFloat(),
                    range = 0f..20f,
                    onValueChange = { onChangeBlur(it.toInt()) }
                )
                PrecisionSliderRow(
                    theme = activeTheme,
                    label = "Transparansi Latar App Drawer",
                    valueText = "${settings.drawerDimPercent}%",
                    value = settings.drawerDimPercent.toFloat(),
                    range = 10f..90f,
                    onValueChange = { onChangeDrawerDim(it.toInt()) }
                )
            }

            // Dynamic Theme Registry Cards
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Pilih Konsep Tema", color = activeTheme.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                ThemeRegistry.themes.forEach { candidate ->
                    val isSelected = !settings.autoThemeByTime && settings.selectedThemeId == candidate.id
                    ThemeOptionCard(
                        containerTheme = activeTheme,
                        candidateTheme = candidate,
                        isSelected = isSelected,
                        onClick = { onSelectTheme(candidate.id) }
                    )
                }
            }

            // Home Pages & Icon Precision Sliders
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themedSurface(theme = activeTheme, cornerRadius = 20.dp, inset = true, shadowScale = 0.55f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Layar Home, Bentuk Ikon & Slider", color = activeTheme.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                Text("Jumlah Layar Home", color = activeTheme.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(1, 2, 3).forEach { count ->
                        StudioChip(activeTheme, "$count Layar", settings.homePageCount == count) {
                            onSelectHomePageCount(count)
                        }
                    }
                }
                Text("Bentuk Tile Ikon", color = activeTheme.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    IconShapeOption.entries.forEach { shape ->
                        StudioChip(activeTheme, shape.label, settings.iconShape == shape) {
                            onSelectIconShape(shape)
                        }
                    }
                }
                PrecisionSliderRow(
                    theme = activeTheme,
                    label = "Ukuran Ikon",
                    valueText = "${settings.iconSizeDp} dp",
                    value = settings.iconSizeDp.toFloat(),
                    range = 44f..68f,
                    onValueChange = { onChangeIconSize(it.toInt()) }
                )
                PrecisionSliderRow(
                    theme = activeTheme,
                    label = "Jarak Dock (atas 3-tombol)",
                    valueText = "${settings.dockBottomGapDp} dp",
                    value = settings.dockBottomGapDp.toFloat(),
                    range = 4f..28f,
                    onValueChange = { onChangeDockGap(it.toInt()) }
                )
                ToggleRow(
                    theme = activeTheme,
                    title = "Label Nama di App Drawer",
                    subtitle = "Matikan agar folder & ikon tampil bersih tanpa teks",
                    checked = settings.showDrawerLabels,
                    onCheckedChange = onToggleDrawerLabels
                )
                ToggleRow(
                    theme = activeTheme,
                    title = "Badge Notifikasi",
                    subtitle = if (hasNotifAccess) "Akses notifikasi aktif" else "Perlu izin Akses Notifikasi",
                    checked = settings.showNotificationDots,
                    onCheckedChange = onToggleNotifDots
                )
                ToggleRow(
                    theme = activeTheme,
                    title = "Getaran Halus (Haptic)",
                    subtitle = "Respon getar ringan saat ketuk & geser",
                    checked = settings.enableHaptics,
                    onCheckedChange = onToggleHaptics
                )
            }

            // Auto Day / Night schedule
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themedSurface(theme = activeTheme, cornerRadius = 20.dp, inset = true, shadowScale = 0.55f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ToggleRow(
                    theme = activeTheme,
                    title = "Otomatis Siang / Malam",
                    subtitle = "Ganti tema jam ${settings.dayStartHour}:00 & ${settings.nightStartHour}:00",
                    checked = settings.autoThemeByTime,
                    onCheckedChange = onToggleAutoTheme
                )
                if (settings.autoThemeByTime) {
                    ScheduleThemeRow(activeTheme, "Tema Siang (${settings.dayStartHour}:00)", settings.dayThemeId, onSelectDayTheme)
                    ScheduleThemeRow(activeTheme, "Tema Malam (${settings.nightStartHour}:00)", settings.nightThemeId, onSelectNightTheme)
                }
            }

            // Optional Permissions & Non-Root System Sync
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themedSurface(theme = activeTheme, cornerRadius = 20.dp, inset = true, shadowScale = 0.55f)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text("Izin Gesture, Badge & Sinkronisasi Sistem", color = activeTheme.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                ActionStripButton(
                    activeTheme,
                    if (hasNotifAccess) "Akses Notifikasi: Aktif" else "Aktifkan Akses Notifikasi (Badge)"
                ) { SystemSyncHelper.openNotificationListenerSettings(context) }
                ActionStripButton(
                    activeTheme,
                    if (hasGestureAccess) "Gesture Swipe/Lock: Aktif" else "Aktifkan Gesture (Opsional · Tanpa Baca Layar)"
                ) { SystemSyncHelper.openAccessibilitySettings(context) }

                ToggleRow(
                    theme = activeTheme,
                    title = "Ikut Mode Terang / Gelap HP",
                    subtitle = if (hasAdbPermission) "Izin ADB aktif — app sistem ikut berganti" else "Perlu izin ADB 1x agar tembus ke app sistem",
                    checked = settings.syncSystemDarkMode,
                    onCheckedChange = onToggleSyncDarkMode
                )

                if (!hasAdbPermission) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(activeTheme.backgroundColor.copy(alpha = 0.45f))
                            .border(1.dp, activeTheme.borderColorSubtle, RoundedCornerShape(12.dp))
                            .clickable {
                                val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                                cm.setPrimaryClip(ClipData.newPlainText("ADB", SystemSyncHelper.ADB_GRANT_COMMAND))
                                Toast.makeText(context, "Perintah ADB disalin", Toast.LENGTH_SHORT).show()
                            }
                            .padding(10.dp)
                    ) {
                        Text(
                            text = "${SystemSyncHelper.ADB_GRANT_COMMAND}\n(Ketuk untuk salin)",
                            color = activeTheme.textSecondary,
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            lineHeight = 14.sp
                        )
                    }
                }

                ActionStripButton(activeTheme, "Terapkan Wallpaper ke Sistem (Material You)", onSyncWallpaperNow)
                ActionStripButton(activeTheme, "Backup & Restore JSON Pengaturan", onOpenBackupDialog)
            }
        }
    }
}

@Composable
private fun ToggleRow(
    theme: LauncherThemeSpec,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
            Text(title, color = theme.textPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
            Text(subtitle, color = theme.textSecondary, fontSize = 10.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = theme.accentColor
            )
        )
    }
}

@Composable
private fun PrecisionSliderRow(
    theme: LauncherThemeSpec,
    label: String,
    valueText: String,
    value: Float,
    range: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text(label, color = theme.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.Medium)
            Text(valueText, color = theme.textPrimary, fontSize = 11.sp, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = range,
            colors = SliderDefaults.colors(
                thumbColor = theme.accentColor,
                activeTrackColor = theme.accentColor,
                inactiveTrackColor = theme.textSecondary.copy(alpha = 0.25f)
            )
        )
    }
}

@Composable
private fun ActionStripButton(theme: LauncherThemeSpec, text: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .themedSurface(theme = theme, cornerRadius = 13.dp, elevated = true, shadowScale = 0.45f)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 10.dp, horizontal = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(text, color = theme.textPrimary, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
private fun ThemeOptionCard(
    containerTheme: LauncherThemeSpec,
    candidateTheme: LauncherThemeSpec,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .themedSurface(theme = containerTheme, cornerRadius = 18.dp, highlighted = isSelected, shadowScale = 0.6f)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick)
            .padding(11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Box(
            modifier = Modifier
                .size(width = 60.dp, height = 50.dp)
                .clip(RoundedCornerShape(13.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            candidateTheme.previewSwatches.getOrElse(0) { candidateTheme.backgroundColor },
                            candidateTheme.backgroundColor
                        )
                    )
                )
                .border(1.dp, candidateTheme.borderColor.copy(alpha = 0.65f), RoundedCornerShape(13.dp))
                .padding(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(12.dp)
                    .background(candidateTheme.surfaceColor, RoundedCornerShape(4.dp))
                    .border(0.6.dp, candidateTheme.borderColorSubtle, RoundedCornerShape(4.dp))
            )
            Row(
                modifier = Modifier.align(Alignment.BottomStart).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .size(11.dp)
                            .background(candidateTheme.previewSwatches.getOrElse(idx) { candidateTheme.accentColor }, CircleShape)
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(candidateTheme.name, color = containerTheme.textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(candidateTheme.subtitle, color = containerTheme.textSecondary, fontSize = 11.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }

        if (isSelected) {
            Box(
                modifier = Modifier.size(26.dp).background(containerTheme.accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Check, "Aktif", tint = Color.White, modifier = Modifier.size(15.dp))
            }
        } else {
            Spacer(modifier = Modifier.width(26.dp))
        }
    }
}

@Composable
private fun ScheduleThemeRow(
    containerTheme: LauncherThemeSpec,
    label: String,
    selectedId: String,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(label, color = containerTheme.textSecondary, fontSize = 11.sp, fontWeight = FontWeight.SemiBold)
        Row(
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeRegistry.themes.forEach { t ->
                StudioChip(containerTheme, t.name, t.id == selectedId) { onSelect(t.id) }
            }
        }
    }
}

@Composable
private fun StudioChip(theme: LauncherThemeSpec, label: String, selected: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .themedSurface(theme = theme, cornerRadius = 13.dp, elevated = !selected, highlighted = selected, shadowScale = 0.42f)
            .clip(RoundedCornerShape(13.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 7.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) theme.accentColor else theme.textPrimary,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
