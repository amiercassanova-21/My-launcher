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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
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
import id.mi14t.prismlauncher.data.WeatherState
import id.mi14t.prismlauncher.theme.LauncherThemeSpec
import id.mi14t.prismlauncher.theme.themedSurface

@Composable
fun ThemedIconPill(
    theme: LauncherThemeSpec,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    size: Dp = 42.dp,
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

@Composable
fun ThemedLabelPill(
    theme: LauncherThemeSpec,
    label: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leading: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = modifier
            .height(42.dp)
            .themedSurface(
                theme = theme,
                cornerRadius = 21.dp,
                shadowScale = 0.72f
            )
            .clip(RoundedCornerShape(21.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        leading?.invoke()
        Text(
            text = label,
            color = theme.textPrimary,
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1
        )
    }
}

@Composable
fun WeatherWidgetCard(
    theme: LauncherThemeSpec,
    weather: WeatherState,
    onRefreshClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .themedSurface(
                theme = theme,
                cornerRadius = theme.cardCornerDp.dp,
                shadowScale = 0.9f
            )
            .clip(RoundedCornerShape(theme.cardCornerDp.dp))
            .clickable(onClick = onRefreshClick)
            .padding(horizontal = 18.dp, vertical = 16.dp)
    ) {
        // Location header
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
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = weather.locationName,
                    color = theme.textPrimary,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 0.8.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.Rounded.Refresh,
                contentDescription = "Perbarui cuaca",
                tint = theme.textSecondary.copy(alpha = if (weather.isLoading) 1f else 0.7f),
                modifier = Modifier.size(16.dp)
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Main temp + hourly recessed well
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    WeatherGlyph(
                        code = weather.weatherCode,
                        tint = theme.textPrimary.copy(alpha = 0.85f),
                        modifier = Modifier.size(44.dp)
                    )
                    Text(
                        text = weather.temperatureC?.let { "$it°" } ?: "--°",
                        color = theme.textPrimary,
                        fontSize = 42.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-1).sp
                    )
                }
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = weather.conditionLabel,
                    color = theme.textPrimary,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (weather.hourly.isNotEmpty()) {
                Row(
                    modifier = Modifier
                        .themedSurface(
                            theme = theme,
                            cornerRadius = 16.dp,
                            inset = true,
                            shadowScale = 0.65f
                        )
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    weather.hourly.forEach { slot ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Text(
                                text = slot.hourLabel,
                                color = theme.textSecondary,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium
                            )
                            WeatherGlyph(
                                code = slot.weatherCode,
                                tint = theme.textPrimary.copy(alpha = 0.8f),
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "${slot.tempC}°",
                                color = theme.textPrimary,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Bottom info inset pills: AQI + Rain probability
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .themedSurface(
                        theme = theme,
                        cornerRadius = 14.dp,
                        inset = true,
                        shadowScale = 0.55f
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = weather.aqiLabel(),
                    color = theme.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .themedSurface(
                        theme = theme,
                        cornerRadius = 14.dp,
                        inset = true,
                        shadowScale = 0.55f
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = weather.rainProbability?.let { "Hujan $it%" } ?: "Hujan --%",
                    color = theme.textSecondary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AppIconTile(
    theme: LauncherThemeSpec,
    app: AppEntry,
    wrapIcon: Boolean,
    showLabel: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier,
    tileSize: Dp = 60.dp
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(onClick = onClick, onLongClick = onLongClick)
            .padding(vertical = 4.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(tileSize)
                .then(
                    if (wrapIcon) {
                        Modifier.themedSurface(
                            theme = theme,
                            cornerRadius = theme.iconTileCornerDp.dp,
                            elevated = true,
                            shadowScale = 0.65f
                        )
                    } else {
                        Modifier
                    }
                )
                .clip(RoundedCornerShape(theme.iconTileCornerDp.dp)),
            contentAlignment = Alignment.Center
        ) {
            val iconModifier = if (wrapIcon) {
                Modifier
                    .fillMaxSize()
                    .padding(theme.iconTilePaddingDp.dp)
                    .clip(RoundedCornerShape((theme.iconTileCornerDp * 0.65f).dp))
            } else {
                Modifier
                    .fillMaxSize()
                    .padding(3.dp)
            }
            Image(
                bitmap = app.icon,
                contentDescription = app.label,
                contentScale = ContentScale.Fit,
                modifier = iconModifier
            )
        }

        if (showLabel) {
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = app.label,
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
fun WifiGlyph(tint: Color, modifier: Modifier = Modifier) {
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val stroke = Stroke(width = w * 0.11f, cap = StrokeCap.Round)
        drawArc(
            color = tint,
            startAngle = 220f, sweepAngle = 100f, useCenter = false,
            topLeft = Offset(w * 0.08f, h * 0.22f),
            size = Size(w * 0.84f, h * 0.84f),
            style = stroke
        )
        drawArc(
            color = tint,
            startAngle = 220f, sweepAngle = 100f, useCenter = false,
            topLeft = Offset(w * 0.24f, h * 0.39f),
            size = Size(w * 0.52f, h * 0.52f),
            style = stroke
        )
        drawCircle(
            color = tint,
            radius = w * 0.08f,
            center = Offset(w * 0.5f, h * 0.78f)
        )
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
            drawCircle(
                color = tint,
                radius = w * 0.24f,
                center = Offset(w * 0.5f, h * 0.5f)
            )
            for (i in 0..7) {
                val angle = Math.toRadians(i * 45.0)
                val sx = (w * 0.5f + kotlin.math.cos(angle) * w * 0.33f).toFloat()
                val sy = (h * 0.5f + kotlin.math.sin(angle) * h * 0.33f).toFloat()
                val ex = (w * 0.5f + kotlin.math.cos(angle) * w * 0.43f).toFloat()
                val ey = (h * 0.5f + kotlin.math.sin(angle) * h * 0.43f).toFloat()
                drawLine(tint, Offset(sx, sy), Offset(ex, ey), strokeWidth = w * 0.07f, cap = StrokeCap.Round)
            }
        } else {
            // Soft cloud silhouette matching reference weather card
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
                val dropStroke = StrokeCap.Round
                drawLine(tint, Offset(w * 0.34f, h * 0.78f), Offset(w * 0.28f, h * 0.92f), w * 0.06f, dropStroke)
                drawLine(tint, Offset(w * 0.52f, h * 0.78f), Offset(w * 0.46f, h * 0.92f), w * 0.06f, dropStroke)
                drawLine(tint, Offset(w * 0.70f, h * 0.78f), Offset(w * 0.64f, h * 0.92f), w * 0.06f, dropStroke)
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
                        cornerRadius = 15.dp,
                        inset = true,
                        highlighted = true,
                        shadowScale = 0.55f
                    )
                } else {
                    Modifier
                }
            )
            .clip(RoundedCornerShape(15.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        leading()
        Text(
            text = title,
            color = theme.textPrimary,
            fontSize = 14.sp,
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
    gridColumns: Int,
    showWeather: Boolean,
    onOpenThemePicker: () -> Unit,
    onOpenWallpaperPicker: () -> Unit,
    onToggleWrapIcons: () -> Unit,
    onToggleGridColumns: () -> Unit,
    onToggleWeather: () -> Unit,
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
                shadowScale = 1.05f
            )
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        PopupMenuItemRow(
            theme = theme,
            title = if (autoScheduleActive) "Tema: Auto ($activeThemeName)" else "Tema: $activeThemeName",
            highlighted = true,
            leading = { PaletteGlyph(theme.textPrimary, Modifier.size(19.dp)) },
            onClick = onOpenThemePicker
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Ganti Wallpaper / Galeri",
            leading = {
                Box(
                    modifier = Modifier
                        .size(19.dp)
                        .background(theme.textPrimary.copy(alpha = 0.14f), RoundedCornerShape(5.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .background(theme.textPrimary, RoundedCornerShape(2.dp))
                    )
                }
            },
            onClick = onOpenWallpaperPicker
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Bungkus Ikon: ${if (wrapIcons) "ON" else "OFF"}",
            leading = { AppGridIcon(theme.textPrimary, Modifier.size(18.dp)) },
            onClick = onToggleWrapIcons
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Grid Ikon: $gridColumns Kolom",
            leading = { AppGridIcon(theme.textSecondary, Modifier.size(18.dp)) },
            onClick = onToggleGridColumns
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Widget Cuaca: ${if (showWeather) "ON" else "OFF"}",
            leading = { WeatherGlyph(2, theme.textPrimary, Modifier.size(19.dp)) },
            onClick = onToggleWeather
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Perbarui Cuaca & Lokasi",
            leading = {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = null,
                    tint = theme.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            },
            onClick = onRefreshWeather
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Pengaturan HP",
            leading = {
                Icon(
                    imageVector = Icons.Rounded.Settings,
                    contentDescription = null,
                    tint = theme.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            },
            onClick = onOpenSystemSettings
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Jadikan Launcher Default",
            leading = {
                Icon(
                    imageVector = Icons.Rounded.Home,
                    contentDescription = null,
                    tint = theme.textPrimary,
                    modifier = Modifier.size(19.dp)
                )
            },
            onClick = onSetDefaultHome
        )
        PopupMenuItemRow(
            theme = theme,
            title = "Tutup",
            leading = {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = null,
                    tint = theme.textSecondary,
                    modifier = Modifier.size(19.dp)
                )
            },
            onClick = onDismiss
        )
    }
}
