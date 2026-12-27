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
import id.mi14t.prismlauncher.data.LauncherSettings
import id.mi14t.prismlauncher.data.SystemSyncHelper
import id.mi14t.prismlauncher.theme.LauncherThemeSpec
import id.mi14t.prismlauncher.theme.ThemeRegistry
import id.mi14t.prismlauncher.theme.WallpaperPresetId
import id.mi14t.prismlauncher.theme.themedSurface

/**
 * Extensible Theme Picker & Wallpaper Studio sheet.
 * Every theme added to [ThemeRegistry.themes] automatically appears as a preview card here.
 */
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
    onToggleSyncDarkMode: (Boolean) -> Unit,
    onSyncWallpaperNow: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val hasAdbPermission = remember(settings.syncSystemDarkMode) {
        SystemSyncHelper.hasWriteSecureSettings(context)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = if (activeTheme.isLight) 0.25f else 0.50f))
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
                .padding(top = 48.dp)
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
            verticalArrangement = Arrangement.spacedBy(16.dp)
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
                        text = "${ThemeRegistry.themes.size} konsep tema terdaftar (siap ditambah)",
                        color = activeTheme.textSecondary,
                        fontSize = 12.sp
                    )
                }
                ThemedIconPill(
                    theme = activeTheme,
                    size = 38.dp,
                    onClick = onDismiss
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Tutup",
                        tint = activeTheme.textPrimary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Theme Cards list (dynamically rendered from ThemeRegistry.themes!)
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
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

            // Auto Day / Night schedule (user picks WHICH theme for Day and Night!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themedSurface(
                        theme = activeTheme,
                        cornerRadius = 20.dp,
                        inset = true,
                        shadowScale = 0.6f
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Otomatis Siang / Malam",
                            color = activeTheme.textPrimary,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = "Ganti tema otomatis jam ${settings.dayStartHour}:00 & ${settings.nightStartHour}:00",
                            color = activeTheme.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.autoThemeByTime,
                        onCheckedChange = onToggleAutoTheme,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = activeTheme.accentColor
                        )
                    )
                }

                if (settings.autoThemeByTime) {
                    ScheduleThemeRow(
                        containerTheme = activeTheme,
                        label = "Tema Siang (${settings.dayStartHour}:00)",
                        selectedId = settings.dayThemeId,
                        onSelect = onSelectDayTheme
                    )
                    ScheduleThemeRow(
                        containerTheme = activeTheme,
                        label = "Tema Malam (${settings.nightStartHour}:00)",
                        selectedId = settings.nightThemeId,
                        onSelect = onSelectNightTheme
                    )
                }
            }

            // Wallpaper section
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Background / Wallpaper",
                    color = activeTheme.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    WallpaperChip(
                        theme = activeTheme,
                        label = "Ikut Tema",
                        selected = settings.wallpaperOverrideId == null,
                        onClick = { onSelectWallpaper(null) }
                    )
                    WallpaperPresetId.entries
                        .filter { it != WallpaperPresetId.CUSTOM_GALLERY }
                        .forEach { preset ->
                            WallpaperChip(
                                theme = activeTheme,
                                label = preset.label,
                                selected = settings.wallpaperOverrideId == preset.id,
                                onClick = { onSelectWallpaper(preset) }
                            )
                        }
                    WallpaperChip(
                        theme = activeTheme,
                        label = "Pilih Foto Galeri",
                        selected = settings.wallpaperOverrideId == WallpaperPresetId.CUSTOM_GALLERY.id,
                        onClick = onPickGalleryPhoto
                    )
                }
            }

            // System Sync (Non-root bridges to HyperOS Settings & Material You!)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .themedSurface(
                        theme = activeTheme,
                        cornerRadius = 20.dp,
                        inset = true,
                        shadowScale = 0.6f
                    )
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "Sinkronisasi Sistem (Non-Root)",
                    color = activeTheme.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Ikut Mode Terang / Gelap HP",
                            color = activeTheme.textPrimary,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Medium
                        )
                        Text(
                            text = if (hasAdbPermission) {
                                "Izin aktif — Pengaturan & app ikut berganti"
                            } else {
                                "Perlu izin ADB 1x agar tembus ke app sistem"
                            },
                            color = activeTheme.textSecondary,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.syncSystemDarkMode,
                        onCheckedChange = onToggleSyncDarkMode,
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = activeTheme.accentColor
                        )
                    )
                }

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

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .themedSurface(
                            theme = activeTheme,
                            cornerRadius = 14.dp,
                            elevated = true,
                            shadowScale = 0.5f
                        )
                        .clip(RoundedCornerShape(14.dp))
                        .clickable(onClick = onSyncWallpaperNow)
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Terapkan Wallpaper ke Sistem (Aksen Material You)",
                        color = activeTheme.textPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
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
            .themedSurface(
                theme = containerTheme,
                cornerRadius = 20.dp,
                highlighted = isSelected,
                shadowScale = 0.65f
            )
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Live mini preview tile using the candidate theme's own palette & style!
        Box(
            modifier = Modifier
                .size(width = 64.dp, height = 54.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(
                    Brush.linearGradient(
                        listOf(
                            candidateTheme.previewSwatches.getOrElse(0) { candidateTheme.backgroundColor },
                            candidateTheme.backgroundColor
                        )
                    )
                )
                .border(1.dp, candidateTheme.borderColor.copy(alpha = 0.65f), RoundedCornerShape(14.dp))
                .padding(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(14.dp)
                    .background(candidateTheme.surfaceColor, RoundedCornerShape(5.dp))
                    .border(0.6.dp, candidateTheme.borderColorSubtle, RoundedCornerShape(5.dp))
            )
            Row(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                repeat(3) { idx ->
                    Box(
                        modifier = Modifier
                            .size(12.dp)
                            .background(
                                candidateTheme.previewSwatches.getOrElse(idx) { candidateTheme.accentColor },
                                CircleShape
                            )
                    )
                }
            }
        }

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = candidateTheme.name,
                color = containerTheme.textPrimary,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = candidateTheme.subtitle,
                color = containerTheme.textSecondary,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        if (isSelected) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .background(containerTheme.accentColor, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = "Aktif",
                    tint = Color.White,
                    modifier = Modifier.size(16.dp)
                )
            }
        } else {
            Spacer(modifier = Modifier.width(28.dp))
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
        Text(
            text = label,
            color = containerTheme.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.SemiBold
        )
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ThemeRegistry.themes.forEach { t ->
                WallpaperChip(
                    theme = containerTheme,
                    label = t.name,
                    selected = t.id == selectedId,
                    onClick = { onSelect(t.id) }
                )
            }
        }
    }
}

@Composable
private fun WallpaperChip(
    theme: LauncherThemeSpec,
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .themedSurface(
                theme = theme,
                cornerRadius = 14.dp,
                elevated = !selected,
                highlighted = selected,
                shadowScale = 0.45f
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = if (selected) theme.accentColor else theme.textPrimary,
            fontSize = 12.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1
        )
    }
}
