package id.mi14t.prismlauncher.theme

import android.graphics.BlurMaskFilter
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

val LocalLauncherTheme = compositionLocalOf { ThemeRegistry.Neumorphism }

/**
 * Draws the active theme's surface material (Neumorphic raised/inset, Frosted Glass,
 * Flat Elevated, or Outline Glow) behind and over the composable content.
 */
fun Modifier.themedSurface(
    theme: LauncherThemeSpec,
    cornerRadius: Dp = theme.cardCornerDp.dp,
    inset: Boolean = false,
    elevated: Boolean = false,
    highlighted: Boolean = false,
    fillOverride: Color? = null,
    borderOverride: Color? = null,
    shadowScale: Float = 1f
): Modifier = when (theme.style) {
    SurfaceStyle.NEUMORPHIC -> neumorphicSurface(
        theme = theme,
        cornerRadius = cornerRadius,
        inset = inset || highlighted,
        elevated = elevated,
        fillOverride = fillOverride,
        borderOverride = borderOverride,
        shadowScale = shadowScale
    )

    SurfaceStyle.FROSTED_GLASS -> frostedGlassSurface(
        theme = theme,
        cornerRadius = cornerRadius,
        inset = inset,
        elevated = elevated,
        highlighted = highlighted,
        fillOverride = fillOverride,
        borderOverride = borderOverride
    )

    SurfaceStyle.FLAT_ELEVATED -> flatElevatedSurface(
        theme = theme,
        cornerRadius = cornerRadius,
        inset = inset,
        elevated = elevated,
        highlighted = highlighted,
        fillOverride = fillOverride,
        borderOverride = borderOverride
    )

    SurfaceStyle.OUTLINE_GLOW -> outlineGlowSurface(
        theme = theme,
        cornerRadius = cornerRadius,
        inset = inset,
        elevated = elevated,
        highlighted = highlighted,
        fillOverride = fillOverride,
        borderOverride = borderOverride
    )

    SurfaceStyle.CLAYMORPHIC -> claymorphicSurface(
        theme = theme,
        cornerRadius = cornerRadius,
        inset = inset,
        elevated = elevated,
        highlighted = highlighted,
        fillOverride = fillOverride,
        borderOverride = borderOverride,
        shadowScale = shadowScale
    )
}

private fun Modifier.neumorphicSurface(
    theme: LauncherThemeSpec,
    cornerRadius: Dp,
    inset: Boolean,
    elevated: Boolean,
    fillOverride: Color?,
    borderOverride: Color?,
    shadowScale: Float
): Modifier = this
    .drawBehind {
        val radiusPx = cornerRadius.toPx()
        val offsetPx = (theme.shadowOffsetDp * shadowScale).dp.toPx()
        val blurPx = (theme.shadowBlurDp * shadowScale).dp.toPx().coerceAtLeast(1f)
        val fill = fillOverride ?: when {
            inset -> theme.surfaceInsetColor
            elevated -> theme.surfaceElevatedColor
            else -> theme.surfaceColor
        }

        if (!inset && shadowScale > 0.05f) {
            // Dual outer soft shadows: highlight top-left, cool dark shadow bottom-right
            drawIntoCanvas { canvas ->
                val darkPaint = Paint().apply {
                    isAntiAlias = true
                    asFrameworkPaint().apply {
                        color = theme.shadowDarkColor.toArgb()
                        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                }
                val lightPaint = Paint().apply {
                    isAntiAlias = true
                    asFrameworkPaint().apply {
                        color = theme.shadowLightColor.toArgb()
                        maskFilter = BlurMaskFilter(blurPx, BlurMaskFilter.Blur.NORMAL)
                    }
                }

                canvas.drawRoundRect(
                    left = offsetPx * 0.85f,
                    top = offsetPx,
                    right = size.width + offsetPx * 0.85f,
                    bottom = size.height + offsetPx,
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = darkPaint
                )
                canvas.drawRoundRect(
                    left = -offsetPx * 0.85f,
                    top = -offsetPx * 0.85f,
                    right = size.width - offsetPx * 0.85f,
                    bottom = size.height - offsetPx * 0.85f,
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = lightPaint
                )
            }
        }

        // Base surface fill
        drawRoundRect(
            color = fill,
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )

        if (inset) {
            // Painted inner shadow illusion using clipped outer shadows
            val clipPath = Path().apply {
                addRoundRect(
                    RoundRect(
                        rect = Rect(0f, 0f, size.width, size.height),
                        cornerRadius = CornerRadius(radiusPx, radiusPx)
                    )
                )
            }
            drawIntoCanvas { canvas ->
                canvas.save()
                canvas.clipPath(clipPath)

                val strokeW = (offsetPx * 1.1f).coerceAtLeast(3f)
                val innerBlur = (blurPx * 0.65f).coerceAtLeast(2f)

                val topDarkPaint = Paint().apply {
                    isAntiAlias = true
                    asFrameworkPaint().apply {
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = strokeW
                        color = theme.shadowDarkColor.copy(alpha = 0.58f).toArgb()
                        maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
                    }
                }
                val bottomLightPaint = Paint().apply {
                    isAntiAlias = true
                    asFrameworkPaint().apply {
                        style = android.graphics.Paint.Style.STROKE
                        strokeWidth = strokeW
                        color = theme.shadowLightColor.copy(alpha = 0.92f).toArgb()
                        maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
                    }
                }

                val insetOffset = strokeW * 0.42f
                canvas.drawRoundRect(
                    left = insetOffset,
                    top = insetOffset,
                    right = size.width + insetOffset * 1.6f,
                    bottom = size.height + insetOffset * 1.6f,
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = topDarkPaint
                )
                canvas.drawRoundRect(
                    left = -insetOffset * 1.6f,
                    top = -insetOffset * 1.6f,
                    right = size.width - insetOffset,
                    bottom = size.height - insetOffset,
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = bottomLightPaint
                )
                canvas.restore()
            }
        }

        // Crisp subtle edge sheen matching reference Neumorphism
        val edgeColor = borderOverride ?: if (inset) {
            theme.borderColorSubtle
        } else {
            theme.borderColor.copy(alpha = 0.72f)
        }
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = if (inset) {
                    listOf(edgeColor, theme.borderColor.copy(alpha = 0.85f))
                } else {
                    listOf(edgeColor, theme.borderColorSubtle.copy(alpha = 0.14f))
                },
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = theme.borderWidthDp.dp.toPx())
        )
    }

private fun Modifier.frostedGlassSurface(
    theme: LauncherThemeSpec,
    cornerRadius: Dp,
    inset: Boolean,
    elevated: Boolean,
    highlighted: Boolean,
    fillOverride: Color?,
    borderOverride: Color?
): Modifier = this
    .drawBehind {
        val radiusPx = cornerRadius.toPx()

        if (!inset && !highlighted) {
            drawIntoCanvas { canvas ->
                val shadowPaint = Paint().apply {
                    isAntiAlias = true
                    asFrameworkPaint().apply {
                        color = theme.shadowDarkColor.copy(alpha = 0.35f).toArgb()
                        maskFilter = BlurMaskFilter(12.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                    }
                }
                canvas.drawRoundRect(
                    left = 0f,
                    top = 4.dp.toPx(),
                    right = size.width,
                    bottom = size.height + 4.dp.toPx(),
                    radiusX = radiusPx,
                    radiusY = radiusPx,
                    paint = shadowPaint
                )
            }
        }

        val topFill = fillOverride ?: when {
            highlighted -> Color.White.copy(alpha = 0.28f)
            elevated -> Color.White.copy(alpha = (theme.glassAlpha + 0.06f).coerceAtMost(0.36f))
            inset -> Color(0xFF080E1A).copy(alpha = 0.44f)
            else -> Color.White.copy(alpha = theme.glassAlpha)
        }
        val bottomFill = fillOverride?.copy(alpha = (fillOverride.alpha * 0.78f)) ?: when {
            highlighted -> Color(0xFF141E30).copy(alpha = 0.36f)
            inset -> Color(0xFF080E1A).copy(alpha = 0.50f)
            else -> Color(0xFF10182A).copy(alpha = 0.46f)
        }

        // Translucent frosted gradient layer with subtle dark scrim for legibility
        drawRoundRect(
            brush = Brush.verticalGradient(colors = listOf(topFill, bottomFill)),
            cornerRadius = CornerRadius(radiusPx, radiusPx)
        )

        // Subtle liquid-glass top edge sheen
        drawLine(
            brush = Brush.horizontalGradient(
                colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = if (highlighted) 0.70f else 0.42f),
                    Color.Transparent
                )
            ),
            start = Offset(radiusPx * 0.4f, 1.dp.toPx()),
            end = Offset(size.width - radiusPx * 0.4f, 1.dp.toPx()),
            strokeWidth = 1.dp.toPx()
        )

        // Crisp specular hairline glass border
        val strokeWidth = if (highlighted) (theme.borderWidthDp + 0.6f).dp.toPx() else theme.borderWidthDp.dp.toPx()
        val borderStart = borderOverride ?: if (highlighted) Color.White.copy(alpha = 0.85f) else theme.borderColor
        val borderEnd = borderOverride?.copy(alpha = 0.45f) ?: theme.borderColorSubtle

        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(borderStart, borderEnd, borderStart.copy(alpha = 0.32f)),
                start = Offset.Zero,
                end = Offset(size.width, size.height)
            ),
            cornerRadius = CornerRadius(radiusPx, radiusPx),
            style = Stroke(width = strokeWidth)
        )
    }

private fun Modifier.flatElevatedSurface(
    theme: LauncherThemeSpec,
    cornerRadius: Dp,
    inset: Boolean,
    elevated: Boolean,
    highlighted: Boolean,
    fillOverride: Color?,
    borderOverride: Color?
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val fill = fillOverride ?: when {
        highlighted -> theme.accentColor.copy(alpha = 0.18f)
        inset -> theme.surfaceInsetColor
        elevated -> theme.surfaceElevatedColor
        else -> theme.surfaceColor
    }
    drawRoundRect(
        color = fill,
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )
    drawRoundRect(
        color = borderOverride ?: if (highlighted) theme.accentColor else theme.borderColor,
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(width = if (highlighted) 1.5.dp.toPx() else theme.borderWidthDp.dp.toPx())
    )
}

private fun Modifier.outlineGlowSurface(
    theme: LauncherThemeSpec,
    cornerRadius: Dp,
    inset: Boolean,
    elevated: Boolean,
    highlighted: Boolean,
    fillOverride: Color?,
    borderOverride: Color?
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val glowColor = borderOverride ?: if (highlighted) theme.accentColor else theme.borderColorSubtle

    if (highlighted || elevated) {
        drawIntoCanvas { canvas ->
            val paint = Paint().apply {
                isAntiAlias = true
                asFrameworkPaint().apply {
                    style = android.graphics.Paint.Style.STROKE
                    strokeWidth = 3.dp.toPx()
                    color = glowColor.copy(alpha = 0.55f).toArgb()
                    maskFilter = BlurMaskFilter(8.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                }
            }
            canvas.drawRoundRect(
                0f, 0f, size.width, size.height, radiusPx, radiusPx, paint
            )
        }
    }

    val fill = fillOverride ?: if (inset) theme.surfaceInsetColor else theme.surfaceColor
    drawRoundRect(color = fill, cornerRadius = CornerRadius(radiusPx, radiusPx))
    drawRoundRect(
        color = glowColor,
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(width = if (highlighted) 1.5.dp.toPx() else 1.dp.toPx())
    )
}

private fun Modifier.claymorphicSurface(
    theme: LauncherThemeSpec,
    cornerRadius: Dp,
    inset: Boolean,
    elevated: Boolean,
    highlighted: Boolean,
    fillOverride: Color?,
    borderOverride: Color?,
    shadowScale: Float
): Modifier = this.drawBehind {
    val radiusPx = cornerRadius.toPx()
    val offsetPx = (theme.shadowOffsetDp * shadowScale).dp.toPx().coerceAtLeast(1.5f)
    val blurPx = (theme.shadowBlurDp * shadowScale).dp.toPx().coerceAtLeast(2f)

    // Soft colored outer floating shadow for puffy 3D clay feel
    if (!inset && shadowScale > 0.05f) {
        drawIntoCanvas { canvas ->
            val outerShadow = Paint().apply {
                isAntiAlias = true
                asFrameworkPaint().apply {
                    color = theme.shadowDarkColor.copy(alpha = if (elevated) 0.42f else 0.30f).toArgb()
                    maskFilter = BlurMaskFilter(blurPx * 1.1f, BlurMaskFilter.Blur.NORMAL)
                }
            }
            canvas.drawRoundRect(
                left = offsetPx * 0.3f,
                top = offsetPx * 1.15f,
                right = size.width - offsetPx * 0.1f,
                bottom = size.height + offsetPx * 1.15f,
                radiusX = radiusPx,
                radiusY = radiusPx,
                paint = outerShadow
            )
        }
    }

    val topFill = fillOverride ?: when {
        highlighted -> theme.accentColor.copy(alpha = 0.22f)
        inset -> theme.surfaceInsetColor
        elevated -> theme.surfaceElevatedColor
        else -> theme.surfaceColor
    }
    val bottomFill = fillOverride?.copy(alpha = 0.94f) ?: when {
        highlighted -> theme.accentColor.copy(alpha = 0.14f)
        inset -> theme.surfaceInsetColor
        else -> Color.LerpCompat(topFill, theme.shadowDarkColor, 0.10f)
    }

    drawRoundRect(
        brush = Brush.verticalGradient(listOf(topFill, bottomFill)),
        cornerRadius = CornerRadius(radiusPx, radiusPx)
    )

    // Inner puffy highlight (top-left) + inner tint cushion (bottom-right)
    val clipPath = Path().apply {
        addRoundRect(
            RoundRect(Rect(0f, 0f, size.width, size.height), CornerRadius(radiusPx, radiusPx))
        )
    }
    drawIntoCanvas { canvas ->
        canvas.save()
        canvas.clipPath(clipPath)

        val innerStroke = (offsetPx * 1.25f).coerceAtLeast(3.5f)
        val innerBlur = (blurPx * 0.55f).coerceAtLeast(2.5f)

        val innerLight = Paint().apply {
            isAntiAlias = true
            asFrameworkPaint().apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = innerStroke
                color = theme.shadowLightColor.copy(alpha = 0.95f).toArgb()
                maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }
        val innerTint = Paint().apply {
            isAntiAlias = true
            asFrameworkPaint().apply {
                style = android.graphics.Paint.Style.STROKE
                strokeWidth = innerStroke
                color = theme.shadowDarkColor.copy(alpha = 0.24f).toArgb()
                maskFilter = BlurMaskFilter(innerBlur, BlurMaskFilter.Blur.NORMAL)
            }
        }

        val shift = innerStroke * 0.48f
        // Bottom-right inner shade
        canvas.drawRoundRect(
            left = -shift * 1.5f,
            top = -shift * 1.5f,
            right = size.width - shift * 0.7f,
            bottom = size.height - shift * 0.7f,
            radiusX = radiusPx,
            radiusY = radiusPx,
            paint = innerTint
        )
        // Top-left inner gloss
        canvas.drawRoundRect(
            left = shift * 0.7f,
            top = shift * 0.7f,
            right = size.width + shift * 1.5f,
            bottom = size.height + shift * 1.5f,
            radiusX = radiusPx,
            radiusY = radiusPx,
            paint = innerLight
        )
        canvas.restore()
    }

    drawRoundRect(
        color = borderOverride ?: if (highlighted) theme.accentColor.copy(alpha = 0.75f) else theme.borderColor.copy(alpha = 0.8f),
        cornerRadius = CornerRadius(radiusPx, radiusPx),
        style = Stroke(width = theme.borderWidthDp.dp.toPx())
    )
}

private object ColorLerpHelper
private fun Color.Companion.LerpCompat(a: Color, b: Color, t: Float): Color {
    val f = t.coerceIn(0f, 1f)
    return Color(
        red = a.red + (b.red - a.red) * f,
        green = a.green + (b.green - a.green) * f,
        blue = a.blue + (b.blue - a.blue) * f,
        alpha = a.alpha
    )
}
