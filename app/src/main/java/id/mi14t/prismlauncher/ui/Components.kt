package id.mi14t.prismlauncher.ui

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import id.mi14t.prismlauncher.data.AppEntry
import id.mi14t.prismlauncher.data.AppFolder
import id.mi14t.prismlauncher.data.DeviceStats
import id.mi14t.prismlauncher.data.IconShapeOption
import id.mi14t.prismlauncher.data.WeatherState
import id.mi14t.prismlauncher.theme.LauncherThemeSpec
import id.mi14t.prismlauncher.theme.SurfaceStyle
import id.mi14t.prismlauncher.theme.themedSurface
import java.util.Locale

@Composable
fun ThemedIconPill(
    theme: LauncherThemeSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 40.dp,
    highlighted: Boolean = false,
    content: @Composable () -> Unit
) {
    Box(
        modifier = modifier
            .size(size)
            .themedSurface(
                theme = theme,
                cornerRadius = (size / 2),
                highlighted = highlighted,
                shadowScale = 0.72f
            )
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        content()
    }
}

/**
 * Compact swipeable Widget Stack (Smart Launcher 6 inspired):
 * Page 0: Live GPS Weather + 3-hour forecast + AQI + Rain probability
 * Page 1: Live Device Stats (Battery, RAM, Internal Storage)
 * Page 2: Focus Clock & Next Alarm
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun WidgetStackCard(
    theme: LauncherThemeSpec,
    weather: WeatherState,
    stats: DeviceStats,
    timeText: String,
    dateText: String,
    onRefreshWeather: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pagerState = rememberPagerState(initialPage = 0, pageCount = { 3 })

    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurface(
                theme = theme,
                cornerRadius = theme.cardCornerDp.dp,
                shadowScale = 0.85f
            )
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier.fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> WeatherStackPage(theme, weather, onRefreshWeather)
                1 -> DeviceStatsStackPage(theme, stats)
                else -> FocusClockStackPage(theme, timeText, dateText, stats.nextAlarmLabel)
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            repeat(3) { idx ->
                val active = pagerState.currentPage == idx
                Box(
                    modifier = Modifier
                        .padding(horizontal = 3.dp)
                        .height(5.dp)
                        .width(if (active) 16.dp else 5.dp)
                        .clip(CircleShape)
                        .background(
                            if (active) theme.accentColor else theme.textSecondary.copy(alpha = 0.35f)
                        )
                )
            }
        }
    }
}

@Composable
private fun WeatherStackPage(
    theme: LauncherThemeSpec,
    weather: WeatherState,
    onRefreshClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onRefreshClick)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = theme.textSecondary,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = weather.locationName,
                    color = theme.textPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.7.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Perbarui cuaca",
                tint = theme.textSecondary.copy(alpha = if (weather.isLoading) 1f else 0.7f),
                modifier = Modifier.size(15.dp)
            )
        }

        Spacer(modifier = Modifier.height(6.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.weight(1f)
            ) {
                WeatherGlyph(
                    code = weather.weatherCode,
                    tint = theme.textPrimary.copy(alpha = 0.88f),
                    modifier = Modifier.size(34.dp)
                )
                Column {
                    Text(
                        text = weather.temperatureC?.let { "$it°" } ?: "--°",
                        color = theme.textPrimary,
                        fontSize = 30.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = 32.sp
                    )
                    Text(
                        text = weather.conditionLabel,
                        color = theme.textSecondary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            if (weather.hourly.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .themedSurface(
                            theme = theme,
                            cornerRadius = 12.dp,
                            inset = true,
                            shadowScale = 0.55f
                        )
                        .padding(horizontal = 9.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    weather.hourly.forEach { slot ->
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = slot.hourLabel,
                                color = theme.textSecondary,
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Medium
                            )
                            Text(
                                text = "${slot.tempC}°",
                                color = theme.textPrimary,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(8.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            InfoInsetChip(theme, weather.aqiLabel(), Modifier.weight(1f))
            InfoInsetChip(theme, weather.rainProbability?.let { "Hujan $it%" } ?: "Hujan --%", Modifier.weight(1f))
        }
    }
}

@Composable
private fun DeviceStatsStackPage(
    theme: LauncherThemeSpec,
    stats: DeviceStats
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "STATUS PERANGKAT",
                color = theme.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.7.sp
            )
            Text(
                text = if (stats.isCharging) "Mengisi daya" else "Mode Siaga",
                color = theme.accentColor,
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val ramRatio = if (stats.ramTotalGb > 0f) (stats.ramUsedGb / stats.ramTotalGb).coerceIn(0f, 1f) else 0f
            StatBox(
                theme = theme,
                title = "Baterai",
                value = "${stats.batteryPercent}%",
                progress = stats.batteryPercent / 100f,
                modifier = Modifier.weight(1f)
            )
            StatBox(
                theme = theme,
                title = "RAM Terpakai",
                value = String.format(Locale.US, "%.1f GB", stats.ramUsedGb),
                progress = ramRatio,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        InfoInsetChip(
            theme = theme,
            text = "Ruang tersedia: ${stats.storageFreeGb} GB dari ${stats.storageTotalGb} GB",
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun FocusClockStackPage(
    theme: LauncherThemeSpec,
    timeText: String,
    dateText: String,
    alarmLabel: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column {
            Text(
                text = "MODE FOKUS",
                color = theme.textSecondary,
                fontSize = 10.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = 0.8.sp
            )
            Text(
                text = timeText.ifEmpty { "00:00" },
                color = theme.textPrimary,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1).sp
            )
            Text(
                text = dateText,
                color = theme.textSecondary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
        }
        Box(
            modifier = Modifier
                .themedSurface(theme = theme, cornerRadius = 14.dp, inset = true, shadowScale = 0.5f)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "Jadwal",
                    color = theme.textSecondary,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = alarmLabel,
                    color = theme.accentColor,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StatBox(
    theme: LauncherThemeSpec,
    title: String,
    value: String,
    progress: Float,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .themedSurface(theme = theme, cornerRadius = 13.dp, inset = true, shadowScale = 0.5f)
            .padding(horizontal = 10.dp, vertical = 8.dp)
    ) {
        Text(text = title, color = theme.textSecondary, fontSize = 9.sp, fontWeight = FontWeight.Medium)
        Text(text = value, color = theme.textPrimary, fontSize = 18.sp, fontWeight = FontWeight.Bold)
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(5.dp)
                .clip(CircleShape)
                .background(theme.textSecondary.copy(alpha = 0.18f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress.coerceIn(0.05f, 1f))
                    .height(5.dp)
                    .clip(CircleShape)
                    .background(theme.accentColor)
            )
        }
    }
}

@Composable
private fun InfoInsetChip(theme: LauncherThemeSpec, text: String, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .themedSurface(theme = theme, cornerRadius = 11.dp, inset = true, shadowScale = 0.48f)
            .padding(horizontal = 10.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = text,
            color = theme.textSecondary,
            fontSize = 10.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    theme: LauncherThemeSpec,
    app: AppEntry,
    displayLabel: String,
    wrapIcon: Boolean,
    showLabel: Boolean,
    iconShape: IconShapeOption,
    badgeCount: Int,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileSize: Dp = 58.dp
) {
    val cornerDp = (tileSize.value * iconShape.cornerFraction()).dp
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(tileSize)) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (wrapIcon) {
                            Modifier.themedSurface(
                                theme = theme,
                                cornerRadius = cornerDp,
                                elevated = true,
                                shadowScale = 0.62f
                            )
                        } else Modifier
                    )
                    .clip(RoundedCornerShape(cornerDp)),
                contentAlignment = Alignment.Center
            ) {
                val innerCorner = (cornerDp.value * 0.68f).dp
                Image(
                    bitmap = app.icon,
                    contentDescription = displayLabel,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (wrapIcon) theme.iconTilePaddingDp.dp else 2.dp)
                        .clip(RoundedCornerShape(innerCorner))
                )
            }

            if (badgeCount > 0) {
                NotificationBadgePill(
                    theme = theme,
                    count = badgeCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = displayLabel,
                color = theme.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun FolderIconTile(
    theme: LauncherThemeSpec,
    folder: AppFolder,
    previewApps: List<AppEntry>,
    iconShape: IconShapeOption,
    showLabel: Boolean,
    badgeCount: Int,
    tileSize: Dp,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val cornerDp = (tileSize.value * iconShape.cornerFraction()).dp
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 3.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(modifier = Modifier.size(tileSize)) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .themedSurface(
                        theme = theme,
                        cornerRadius = cornerDp,
                        elevated = true,
                        shadowScale = 0.62f
                    )
                    .padding(7.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MiniPreviewSlot(previewApps.getOrNull(0), Modifier.weight(1f).fillMaxSize())
                    MiniPreviewSlot(previewApps.getOrNull(1), Modifier.weight(1f).fillMaxSize())
                }
                Row(
                    modifier = Modifier.weight(1f).fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    MiniPreviewSlot(previewApps.getOrNull(2), Modifier.weight(1f).fillMaxSize())
                    MiniPreviewSlot(previewApps.getOrNull(3), Modifier.weight(1f).fillMaxSize())
                }
            }

            if (badgeCount > 0) {
                NotificationBadgePill(
                    theme = theme,
                    count = badgeCount,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .offset(x = 2.dp, y = (-2).dp)
                )
            }
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = folder.name,
                color = theme.textPrimary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MiniPreviewSlot(app: AppEntry?, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(5.dp))
            .background(Color.White.copy(alpha = 0.14f)),
        contentAlignment = Alignment.Center
    ) {
        if (app != null) {
            Image(
                bitmap = app.icon,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun NotificationBadgePill(
    theme: LauncherThemeSpec,
    count: Int,
    modifier: Modifier = Modifier
) {
    val bg = if (theme.style == SurfaceStyle.OUTLINE_GLOW) Color(0xFFFF3CAC) else Color(0xFFEF4444)
    val label = if (count > 99) "99+" else count.toString()
    Box(
        modifier = modifier
            .height(17.dp)
            .clip(CircleShape)
            .background(bg)
            .padding(horizontal = if (count > 9) 5.dp else 4.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            lineHeight = 9.sp
        )
    }
}

@Composable
fun AppGridIcon(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val gap = size.minDimension * 0.14f
        val cell = (size.minDimension - gap * 2f) / 3f
        val r = CornerRadius(cell * 0.28f, cell * 0.28f)
        for (row in 0..2) {
            for (col in 0..2) {
                drawRoundRect(
                    color = tint,
                    topLeft = Offset(col * (cell + gap), row * (cell + gap)),
                    size = Size(cell, cell),
                    cornerRadius = r
                )
            }
        }
    }
}

@Composable
fun BellGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val bell = Path().apply {
            moveTo(w * 0.2f, h * 0.72f)
            lineTo(w * 0.8f, h * 0.72f)
            cubicTo(w * 0.74f, h * 0.62f, w * 0.74f, h * 0.30f, w * 0.5f, h * 0.20f)
            cubicTo(w * 0.26f, h * 0.30f, w * 0.26f, h * 0.62f, w * 0.2f, h * 0.72f)
            close()
        }
        drawPath(bell, color = tint, style = Stroke(width = w * 0.09f))
        drawCircle(tint, radius = w * 0.08f, center = Offset(w * 0.5f, h * 0.84f))
    }
}

@Composable
fun PaletteGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        drawCircle(
            color = tint,
            radius = w * 0.42f,
            center = Offset(w * 0.5f, h * 0.5f),
            style = Stroke(width = w * 0.1f)
        )
        drawCircle(color = tint, radius = w * 0.075f, center = Offset(w * 0.35f, h * 0.38f))
        drawCircle(color = tint, radius = w * 0.075f, center = Offset(w * 0.56f, h * 0.32f))
        drawCircle(color = tint, radius = w * 0.075f, center = Offset(w * 0.68f, h * 0.5f))
        drawCircle(color = tint, radius = w * 0.075f, center = Offset(w * 0.40f, h * 0.62f))
    }
}

@Composable
fun WeatherGlyph(code: Int, tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val isClear = code == 0 || code == 1
        val isRain = code >= 51
        if (isClear) {
            drawCircle(color = tint, radius = w * 0.24f, center = Offset(w * 0.5f, h * 0.5f))
            for (i in 0..7) {
                val angle = Math.toRadians(i * 45.0)
                val sx = (w * 0.5f + kotlin.math.cos(angle) * w * 0.33f).toFloat()
                val sy = (h * 0.5f + kotlin.math.sin(angle) * h * 0.33f).toFloat()
                val ex = (w * 0.5f + kotlin.math.cos(angle) * w * 0.43f).toFloat()
                val ey = (h * 0.5f + kotlin.math.sin(angle) * h * 0.43f).toFloat()
                drawLine(tint, Offset(sx, sy), Offset(ex, ey), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            }
        } else {
            val cloud = Path().apply {
                moveTo(w * 0.24f, h * 0.72f)
                lineTo(w * 0.78f, h * 0.72f)
                cubicTo(w * 0.92f, h * 0.72f, w * 0.92f, h * 0.46f, w * 0.74f, h * 0.45f)
                cubicTo(w * 0.70f, h * 0.24f, w * 0.40f, h * 0.22f, w * 0.35f, h * 0.44f)
                cubicTo(w * 0.14f, h * 0.44f, w * 0.10f, h * 0.72f, w * 0.24f, h * 0.72f)
                close()
            }
            drawPath(cloud, color = tint)
            if (isRain) {
                val cap = StrokeCap.Round
                drawLine(tint, Offset(w * 0.34f, h * 0.78f), Offset(w * 0.28f, h * 0.92f), w * 0.06f, cap)
                drawLine(tint, Offset(w * 0.52f, h * 0.78f), Offset(w * 0.46f, h * 0.92f), w * 0.06f, cap)
                drawLine(tint, Offset(w * 0.70f, h * 0.78f), Offset(w * 0.64f, h * 0.92f), w * 0.06f, cap)
            }
        }
    }
}

@Composable
fun PopupMenuItemRow(
    theme: LauncherThemeSpec,
    title: String,
    highlighted: Boolean = false,
    leading: @Composable () -> Unit,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(
                if (highlighted) {
                    Modifier.themedSurface(
                        theme = theme,
                        cornerRadius = 14.dp,
                        inset = true,
                        highlighted = true,
                        shadowScale = 0.55f
                    )
                } else Modifier
            )
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading()
        Text(
            text = title,
            color = theme.textPrimary,
            fontSize = 13.sp,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun LauncherPopupMenu(
    theme: LauncherThemeSpec,
    activeThemeName: String,
    autoScheduleActive: Boolean,
    wrapIcons: Boolean,
    notifDots: Boolean,
    showHiddenApps: Boolean,
    gridColumns: Int,
    onOpenThemePicker: () -> Unit,
    onOpenBackupDialog: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onToggleWrapIcons: () -> Unit,
    onToggleNotifDots: () -> Unit,
    onToggleHiddenApps: () -> Unit,
    onToggleGridColumns: () -> Unit,
    onRefreshWeather: () -> Unit,
    onOpenSystemSettings: () -> Unit,
    onSetDefaultHome: () -> Unit,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .width(276.dp)
            .themedSurface(
                theme = theme,
                cornerRadius = theme.menuCornerDp.dp,
                elevated = true,
                shadowScale = 1.0f
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        PopupMenuItemRow(
            theme = theme,
            title = if (autoScheduleActive) "Tema: Auto ($activeThemeName)" else "Tema: $activeThemeName",
            highlighted = true,
            leading = { PaletteGlyph(theme.textPrimary, Modifier.size(18.dp)) },
            onClick = onOpenThemePicker
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Ganti Wallpaper / Galeri",
            leading = { Box(Modifier.size(18.dp).background(theme.textPrimary.copy(alpha = 0.2f), RoundedCornerShape(5.dp))) },
            onClick = onOpenWallpaperPicker
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Badge Notifikasi: ${if (notifDots) "ON" else "OFF"}",
            leading = { BellGlyph(theme.textPrimary, Modifier.size(18.dp)) },
            onClick = onToggleNotifDots
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Bungkus Ikon: ${if (wrapIcons) "ON" else "OFF"} · Grid $gridColumns",
            leading = { AppGridIcon(theme.textPrimary, Modifier.size(17.dp)) },
            onClick = onToggleWrapIcons
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Ganti Grid ($gridColumns → ${if (gridColumns == 4) 5 else 4} Kolom)",
            leading = { AppGridIcon(theme.textSecondary, Modifier.size(17.dp)) },
            onClick = onToggleGridColumns
        )
        PopupMenuItemRow(
            theme = theme,
            title = "App Tersembunyi: ${if (showHiddenApps) "TAMPIL" else "SEMBUNYI"}",
            leading = { Icon(Icons.Rounded.Settings, null, tint = theme.textSecondary, modifier = Modifier.size(18.dp)) },
            onClick = onToggleHiddenApps
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Backup & Restore JSON",
            leading = { Icon(Icons.Rounded.Refresh, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp)) },
            onClick = onOpenBackupDialog
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Perbarui Cuaca GPS",
            leading = { WeatherGlyph(2, theme.textPrimary, Modifier.size(18.dp)) },
            onClick = onRefreshWeather
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Pengaturan HP",
            leading = { Icon(Icons.Rounded.Settings, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp)) },
            onClick = onOpenSystemSettings
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Jadikan Launcher Default",
            leading = { Icon(Icons.Rounded.Home, null, tint = theme.textPrimary, modifier = Modifier.size(18.dp)) },
            onClick = onSetDefaultHome
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Tutup",
            leading = { Icon(Icons.Rounded.Close, null, tint = theme.textSecondary, modifier = Modifier.size(18.dp)) },
            onClick = onDismiss
        )
    }
}
