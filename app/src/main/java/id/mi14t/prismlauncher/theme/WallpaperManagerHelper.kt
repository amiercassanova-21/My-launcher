package id.mi14t.prismlauncher.theme

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.random.Random

/**
 * Generates curated city-skyline wallpapers matching Neumorphism & Frosted Glass references,
 * loads user gallery photos safely, caches blurred bitmaps for 120–144Hz performance,
 * and can sync the active wallpaper to HyperOS so Material You accents follow the theme.
 */
object WallpaperManagerHelper {

    private const val CUSTOM_WALLPAPER_FILE = "custom_wallpaper.jpg"

    private val crispCache = mutableMapOf<String, Bitmap>()
    private val blurCache = mutableMapOf<String, Bitmap>()

    suspend fun saveCustomWallpaper(context: Context, uri: Uri): Boolean = withContext(Dispatchers.IO) {
        try {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, bounds)
            }
            val sample = calculateInSampleSize(bounds.outWidth, bounds.outHeight, 1220, 2712)
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val decoded = context.contentResolver.openInputStream(uri)?.use {
                BitmapFactory.decodeStream(it, null, opts)
            } ?: return@withContext false

            val outFile = File(context.filesDir, CUSTOM_WALLPAPER_FILE)
            FileOutputStream(outFile).use { fos ->
                decoded.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            }
            crispCache.remove(WallpaperPresetId.CUSTOM_GALLERY.id)
            blurCache.keys.filter { it.startsWith(WallpaperPresetId.CUSTOM_GALLERY.id) }.forEach {
                blurCache.remove(it)
            }
            true
        } catch (_: Exception) {
            false
        }
    }

    suspend fun loadWallpaperBitmap(
        context: Context,
        preset: WallpaperPresetId,
        blurStrength: Float
    ): Bitmap = withContext(Dispatchers.Default) {
        val base = crispCache[preset.id] ?: when (preset) {
            WallpaperPresetId.CUSTOM_GALLERY -> loadCustomBitmap(context)
                ?: generateProceduralWallpaper(WallpaperPresetId.SKYLINE_NIGHT_TWILIGHT, 720, 1600)
            else -> generateProceduralWallpaper(preset, 720, 1600)
        }.also { crispCache[preset.id] = it }

        if (blurStrength <= 0.05f) return@withContext base

        val radiusBucket = (blurStrength * 18f).toInt().coerceIn(2, 20)
        val cacheKey = "${preset.id}_blur_$radiusBucket"
        blurCache[cacheKey]?.let { return@withContext it }

        // Downscale before StackBlur for blazing speed & zero jank
        val scaledW = (base.width / 2).coerceAtLeast(180)
        val scaledH = (base.height / 2).coerceAtLeast(400)
        val small = Bitmap.createScaledBitmap(base, scaledW, scaledH, true)
        val blurred = fastStackBlur(small, radiusBucket)
        blurCache[cacheKey] = blurred
        blurred
    }

    suspend fun syncToSystemWallpaper(context: Context, preset: WallpaperPresetId): Boolean =
        withContext(Dispatchers.IO) {
            try {
                val bmp = when (preset) {
                    WallpaperPresetId.CUSTOM_GALLERY -> loadCustomBitmap(context)
                        ?: generateProceduralWallpaper(WallpaperPresetId.SKYLINE_NIGHT_TWILIGHT, 1080, 2400)
                    else -> generateProceduralWallpaper(preset, 1080, 2400)
                }
                WallpaperManager.getInstance(context).setBitmap(bmp)
                true
            } catch (_: Exception) {
                false
            }
        }

    private fun loadCustomBitmap(context: Context): Bitmap? {
        val file = File(context.filesDir, CUSTOM_WALLPAPER_FILE)
        if (!file.exists()) return null
        return BitmapFactory.decodeFile(file.absolutePath)
    }

    private fun generateProceduralWallpaper(
        preset: WallpaperPresetId,
        width: Int,
        height: Int
    ): Bitmap {
        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        when (preset) {
            WallpaperPresetId.SKYLINE_DAY_LIGHT -> drawSkylineDay(canvas, width, height)
            WallpaperPresetId.SKYLINE_NIGHT_TWILIGHT -> drawSkylineNight(canvas, width, height)
            WallpaperPresetId.SOFT_MIST -> drawSoftMist(canvas, width, height)
            WallpaperPresetId.OBSIDIAN_GLOW -> drawObsidianGlow(canvas, width, height)
            WallpaperPresetId.CYBER_GRID -> drawCyberGrid(canvas, width, height)
            WallpaperPresetId.CLAY_PASTEL -> drawClayPastel(canvas, width, height)
            WallpaperPresetId.SAGE_BOTANICAL -> drawSageBotanical(canvas, width, height)
            WallpaperPresetId.CUSTOM_GALLERY -> drawSkylineNight(canvas, width, height)
        }
        return bmp
    }

    private fun drawSkylineDay(canvas: Canvas, w: Int, h: Int) {
        val sky = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFFF0EFEA.toInt(), 0xFFE9E7DF.toInt(), 0xFFD9DEE5.toInt(), 0xFFC5CDD7.toInt()),
                floatArrayOf(0f, 0.45f, 0.78f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sky)

        // Subtle misty sunrise glow
        val sun = Paint().apply {
            shader = RadialGradient(
                w * 0.25f, h * 0.36f, w * 0.8f,
                intArrayOf(0x66FFFFFF, 0x00FFFFFF),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sun)

        // Soft distant towers (matches reference Neumorphism light aesthetic)
        drawBuildings(canvas, w, h, horizonRatio = 0.82f, baseColor = 0x38929DAA, litWindowColor = 0x00FFFFFF, seed = 7)
        drawBuildings(canvas, w, h, horizonRatio = 0.84f, baseColor = 0x4A7D8996, litWindowColor = 0x22FFFFFF, seed = 19)

        // Subtle haze veil over lower half
        val mist = Paint().apply {
            shader = LinearGradient(
                0f, h * 0.55f, 0f, h.toFloat(),
                intArrayOf(0x00ECEAE4, 0x8CECEAE4.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.55f, w.toFloat(), h.toFloat(), mist)
    }

    private fun drawSkylineNight(canvas: Canvas, w: Int, h: Int) {
        val sky = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(
                    0xFF0A1628.toInt(),
                    0xFF142D4C.toInt(),
                    0xFF284366.toInt(),
                    0xFF7B5E6F.toInt(),
                    0xFF20364D.toInt(),
                    0xFF0B1626.toInt()
                ),
                floatArrayOf(0f, 0.28f, 0.56f, 0.72f, 0.82f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), sky)

        // Warm sunset horizon glow behind towers
        val horizonGlow = Paint().apply {
            shader = RadialGradient(
                w * 0.58f, h * 0.71f, w * 0.78f,
                intArrayOf(0x88E59272.toInt(), 0x33B06B88, 0x00000000),
                floatArrayOf(0f, 0.45f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), horizonGlow)

        // Silhouette skyline + glowing city windows
        drawBuildings(canvas, w, h, horizonRatio = 0.79f, baseColor = 0xCC131E32.toInt(), litWindowColor = 0x55FFDCA2, seed = 42)
        drawBuildings(canvas, w, h, horizonRatio = 0.81f, baseColor = 0xEE0B1220.toInt(), litWindowColor = 0x669FD5FF, seed = 99)

        // Water shimmer below horizon
        val water = Paint().apply {
            shader = LinearGradient(
                0f, h * 0.80f, 0f, h.toFloat(),
                intArrayOf(0xFF18314F.toInt(), 0xFF0B192B.toInt(), 0xFF07111F.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, h * 0.80f, w.toFloat(), h.toFloat(), water)

        val rand = Random(123)
        val ripple = Paint().apply { isAntiAlias = true }
        for (i in 0..48) {
            val y = h * (0.81f + rand.nextFloat() * 0.18f)
            val rx = rand.nextFloat() * w
            val rw = 16f + rand.nextFloat() * 68f
            ripple.color = if (i % 3 == 0) 0x26FFCD94 else 0x2084C5F7
            canvas.drawRoundRect(RectF(rx, y, rx + rw, y + 3f), 2f, 2f, ripple)
        }
    }

    private fun drawSoftMist(canvas: Canvas, w: Int, h: Int) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFFF4F1EB.toInt(), 0xFFE6ECEF.toInt(), 0xFFEFEAE2.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)
        val orb1 = Paint().apply {
            shader = RadialGradient(
                w * 0.2f, h * 0.25f, w * 0.7f,
                intArrayOf(0x55DCE7F3, 0x00FFFFFF), null, Shader.TileMode.CLAMP
            )
        }
        val orb2 = Paint().apply {
            shader = RadialGradient(
                w * 0.85f, h * 0.72f, w * 0.65f,
                intArrayOf(0x55F3E3D3, 0x00FFFFFF), null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb1)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb2)
    }

    private fun drawObsidianGlow(canvas: Canvas, w: Int, h: Int) {
        canvas.drawColor(0xFF000000.toInt())
        val glow = Paint().apply {
            shader = RadialGradient(
                w * 0.5f, h * 0.28f, w * 0.85f,
                intArrayOf(0x281D3557, 0x100E1B30, 0x00000000),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), glow)
    }

    private fun drawCyberGrid(canvas: Canvas, w: Int, h: Int) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFF050814.toInt(), 0xFF0C1229.toInt(), 0xFF1A0E2E.toInt(), 0xFF070A17.toInt()),
                floatArrayOf(0f, 0.4f, 0.72f, 1f),
                Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        // Cyan & Magenta neon orbs
        val cyanOrb = Paint().apply {
            shader = RadialGradient(
                w * 0.22f, h * 0.25f, w * 0.75f,
                intArrayOf(0x4400E5FF, 0x0000E5FF), null, Shader.TileMode.CLAMP
            )
        }
        val magOrb = Paint().apply {
            shader = RadialGradient(
                w * 0.82f, h * 0.68f, w * 0.72f,
                intArrayOf(0x44FF3CAC, 0x00FF3CAC), null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), cyanOrb)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), magOrb)

        // Perspective synth grid on lower section
        val gridPaint = Paint().apply {
            color = 0x2E00E5FF
            strokeWidth = 2f
            isAntiAlias = true
        }
        val horizonY = h * 0.66f
        for (i in 0..9) {
            val t = i / 9f
            val y = horizonY + (h - horizonY) * (t * t)
            canvas.drawLine(0f, y, w.toFloat(), y, gridPaint)
        }
        for (i in -5..5) {
            val topX = w * 0.5f + i * (w * 0.04f)
            val botX = w * 0.5f + i * (w * 0.22f)
            canvas.drawLine(topX, horizonY, botX, h.toFloat(), gridPaint)
        }
    }

    private fun drawClayPastel(canvas: Canvas, w: Int, h: Int) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, w.toFloat(), h.toFloat(),
                intArrayOf(0xFFEDE9FF.toInt(), 0xFFFCE9F1.toInt(), 0xFFE3F4FF.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val orb1 = Paint().apply {
            shader = RadialGradient(
                w * 0.18f, h * 0.20f, w * 0.62f,
                intArrayOf(0x88FFD1E3.toInt(), 0x00FFD1E3), null, Shader.TileMode.CLAMP
            )
        }
        val orb2 = Paint().apply {
            shader = RadialGradient(
                w * 0.82f, h * 0.58f, w * 0.68f,
                intArrayOf(0x88C4BFFF.toInt(), 0x00C4BFFF), null, Shader.TileMode.CLAMP
            )
        }
        val orb3 = Paint().apply {
            shader = RadialGradient(
                w * 0.30f, h * 0.86f, w * 0.58f,
                intArrayOf(0x88B8F2E6.toInt(), 0x00B8F2E6), null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb1)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb2)
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), orb3)
    }

    private fun drawSageBotanical(canvas: Canvas, w: Int, h: Int) {
        val bg = Paint().apply {
            shader = LinearGradient(
                0f, 0f, 0f, h.toFloat(),
                intArrayOf(0xFFECF1EA.toInt(), 0xFFE0E8DD.toInt(), 0xFFD4E0D2.toInt()),
                null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), bg)

        val softSun = Paint().apply {
            shader = RadialGradient(
                w * 0.8f, h * 0.18f, w * 0.85f,
                intArrayOf(0x66FFFFFF, 0x00FFFFFF), null, Shader.TileMode.CLAMP
            )
        }
        canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), softSun)

        // Organic layered leaf/hill silhouettes
        val hill1 = Paint().apply { color = 0x337A9A80; isAntiAlias = true }
        val hill2 = Paint().apply { color = 0x425C7E63; isAntiAlias = true }
        canvas.drawOval(RectF(-w * 0.35f, h * 0.68f, w * 0.95f, h * 1.15f), hill1)
        canvas.drawOval(RectF(w * 0.2f, h * 0.74f, w * 1.4f, h * 1.22f), hill2)
    }

    private fun drawBuildings(
        canvas: Canvas,
        w: Int,
        h: Int,
        horizonRatio: Float,
        baseColor: Int,
        litWindowColor: Int,
        seed: Int
    ) {
        val rand = Random(seed)
        val horizonY = h * horizonRatio
        val bPaint = Paint().apply { color = baseColor; isAntiAlias = true }
        val wPaint = Paint().apply { color = litWindowColor; isAntiAlias = true }

        var x = -12f
        while (x < w + 24f) {
            val bw = w * (0.06f + rand.nextFloat() * 0.11f)
            val bh = h * (0.09f + rand.nextFloat() * 0.29f)
            val top = horizonY - bh
            canvas.drawRect(x, top, x + bw, horizonY + 8f, bPaint)

            // Occasional spire
            if (rand.nextFloat() > 0.72f) {
                val cx = x + bw / 2f
                canvas.drawRect(cx - 2.5f, top - h * 0.06f, cx + 2.5f, top, bPaint)
            }

            // Tiny soft windows
            if (litWindowColor ushr 24 > 0) {
                val stepY = 18f
                val stepX = 12f
                var wy = top + 14f
                while (wy < horizonY - 10f) {
                    var wx = x + 6f
                    while (wx < x + bw - 8f) {
                        if (rand.nextFloat() > 0.62f) {
                            canvas.drawRect(wx, wy, wx + 4f, wy + 7f, wPaint)
                        }
                        wx += stepX
                    }
                    wy += stepY
                }
            }
            x += bw - rand.nextFloat() * 8f
        }
    }

    private fun calculateInSampleSize(srcW: Int, srcH: Int, reqW: Int, reqH: Int): Int {
        var inSampleSize = 1
        if (srcH > reqH || srcW > reqW) {
            val halfH = srcH / 2
            val halfW = srcW / 2
            while (halfH / inSampleSize >= reqH && halfW / inSampleSize >= reqW) {
                inSampleSize *= 2
            }
        }
        return inSampleSize
    }

    /** Fast pure-Kotlin StackBlur (zero deprecated RenderScript). */
    private fun fastStackBlur(src: Bitmap, radius: Int): Bitmap {
        val w = src.width
        val h = src.height
        val pix = IntArray(w * h)
        src.getPixels(pix, 0, w, 0, 0, w, h)

        val wm = w - 1
        val hm = h - 1
        val wh = w * h
        val div = radius + radius + 1

        val r = IntArray(wh)
        val g = IntArray(wh)
        val b = IntArray(wh)
        val vmin = IntArray(max(w, h))

        var divsum = (div + 1) shr 1
        divsum *= divsum
        val dv = IntArray(256 * divsum) { it / divsum }

        val stack = Array(div) { IntArray(3) }
        val r1 = radius + 1

        var yi = 0
        var yw = 0
        for (y in 0 until h) {
            var rinsum = 0; var ginsum = 0; var binsum = 0
            var routsum = 0; var goutsum = 0; var boutsum = 0
            var rsum = 0; var gsum = 0; var bsum = 0
            for (i in -radius..radius) {
                val p = pix[yi + min(wm, max(i, 0))]
                val sir = stack[i + radius]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                val rbs = r1 - abs(i)
                rsum += sir[0] * rbs; gsum += sir[1] * rbs; bsum += sir[2] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
            }
            var stackpointer = radius
            for (x in 0 until w) {
                r[yi] = dv[rsum]; g[yi] = dv[gsum]; b[yi] = dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                val stackstart = stackpointer - radius + div
                var sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (y == 0) vmin[x] = min(x + radius + 1, wm)
                val p = pix[yw + vmin[x]]
                sir[0] = (p and 0xff0000) shr 16
                sir[1] = (p and 0x00ff00) shr 8
                sir[2] = p and 0x0000ff
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi++
            }
            yw += w
        }

        for (x in 0 until w) {
            var rinsum = 0; var ginsum = 0; var binsum = 0
            var routsum = 0; var goutsum = 0; var boutsum = 0
            var rsum = 0; var gsum = 0; var bsum = 0
            var yp = -radius * w
            for (i in -radius..radius) {
                yi = max(0, yp) + x
                val sir = stack[i + radius]
                sir[0] = r[yi]; sir[1] = g[yi]; sir[2] = b[yi]
                val rbs = r1 - abs(i)
                rsum += r[yi] * rbs; gsum += g[yi] * rbs; bsum += b[yi] * rbs
                if (i > 0) {
                    rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                } else {
                    routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                }
                if (i < hm) yp += w
            }
            yi = x
            var stackpointer = radius
            for (y in 0 until h) {
                pix[yi] = (0xff000000.toInt() and pix[yi]) or
                    (dv[rsum] shl 16) or (dv[gsum] shl 8) or dv[bsum]
                rsum -= routsum; gsum -= goutsum; bsum -= boutsum
                val stackstart = stackpointer - radius + div
                var sir = stack[stackstart % div]
                routsum -= sir[0]; goutsum -= sir[1]; boutsum -= sir[2]
                if (x == 0) vmin[y] = min(y + r1, hm) * w
                val p = x + vmin[y]
                sir[0] = r[p]; sir[1] = g[p]; sir[2] = b[p]
                rinsum += sir[0]; ginsum += sir[1]; binsum += sir[2]
                rsum += rinsum; gsum += ginsum; bsum += binsum
                stackpointer = (stackpointer + 1) % div
                sir = stack[stackpointer % div]
                routsum += sir[0]; goutsum += sir[1]; boutsum += sir[2]
                rinsum -= sir[0]; ginsum -= sir[1]; binsum -= sir[2]
                yi += w
            }
        }
        return Bitmap.createBitmap(pix, w, h, Bitmap.Config.ARGB_8888)
    }
}
