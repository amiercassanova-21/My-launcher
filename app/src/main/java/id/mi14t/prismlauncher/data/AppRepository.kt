package id.mi14t.prismlauncher.data

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.net.Uri
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class AppEntry(
    val packageName: String,
    val label: String,
    val icon: ImageBitmap
)

object AppRepository {

    private val iconCache = mutableMapOf<String, ImageBitmap>()

    suspend fun loadInstalledApps(context: Context): List<AppEntry> = withContext(Dispatchers.IO) {
        val pm = context.packageManager
        val intent = Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
        }
        val selfPackage = context.packageName
        val resolveInfos = pm.queryIntentActivities(intent, PackageManager.MATCH_ALL)

        resolveInfos
            .asSequence()
            .filter { it.activityInfo.packageName != selfPackage }
            .distinctBy { it.activityInfo.packageName }
            .map { info ->
                val pkg = info.activityInfo.packageName
                val label = info.loadLabel(pm).toString()
                val icon = iconCache[pkg] ?: drawableToImageBitmap(info.loadIcon(pm), 144).also {
                    iconCache[pkg] = it
                }
                AppEntry(packageName = pkg, label = label, icon = icon)
            }
            .sortedBy { it.label.lowercase() }
            .toList()
    }

    fun pickDefaultDock(apps: List<AppEntry>): List<String> {
        val preferred = listOf(
            "dialer", "phone", "messaging", "mms", "whatsapp", "chrome", "browser", "camera"
        )
        val picks = mutableListOf<String>()
        for (keyword in preferred) {
            val match = apps.firstOrNull {
                !picks.contains(it.packageName) &&
                    (it.packageName.lowercase().contains(keyword) || it.label.lowercase().contains(keyword))
            }
            if (match != null) picks.add(match.packageName)
            if (picks.size == 5) break
        }
        for (app in apps) {
            if (picks.size >= 5) break
            if (!picks.contains(app.packageName)) picks.add(app.packageName)
        }
        return picks
    }

    fun pickDefaultHome(apps: List<AppEntry>, dock: List<String>): List<String> {
        val preferred = listOf(
            "gallery", "photo", "maps", "calendar", "clock", "calculator", "play", "settings"
        )
        val picks = mutableListOf<String>()
        for (keyword in preferred) {
            val match = apps.firstOrNull {
                !dock.contains(it.packageName) && !picks.contains(it.packageName) &&
                    (it.packageName.lowercase().contains(keyword) || it.label.lowercase().contains(keyword))
            }
            if (match != null) picks.add(match.packageName)
            if (picks.size == 8) break
        }
        for (app in apps) {
            if (picks.size >= 8) break
            if (!dock.contains(app.packageName) && !picks.contains(app.packageName)) {
                picks.add(app.packageName)
            }
        }
        return picks
    }

    fun pickDefaultPage2(apps: List<AppEntry>, excluded: Set<String>): List<String> {
        val preferred = listOf(
            "youtube", "spotify", "netflix", "instagram", "tiktok", "telegram", "files", "notes", "music"
        )
        val picks = mutableListOf<String>()
        for (keyword in preferred) {
            val match = apps.firstOrNull {
                !excluded.contains(it.packageName) && !picks.contains(it.packageName) &&
                    (it.packageName.lowercase().contains(keyword) || it.label.lowercase().contains(keyword))
            }
            if (match != null) picks.add(match.packageName)
            if (picks.size == 8) break
        }
        return picks
    }

    fun pickDefaultFolders(apps: List<AppEntry>): List<AppFolder> {
        fun match(keywords: List<String>): List<String> = apps.filter { app ->
            val lower = "${app.packageName} ${app.label}".lowercase()
            keywords.any { lower.contains(it) }
        }.map { it.packageName }.distinct().take(12)

        val google = match(listOf("com.google.android", "gmail", "drive", "docs", "maps", "youtube", "photos", "keep", "meet"))
        val social = match(listOf("whatsapp", "instagram", "tiktok", "telegram", "facebook", "twitter", "x.", "threads", "discord"))
        val finance = match(listOf("bca", "bri", "mandiri", "bni", "dana", "ovo", "gopay", "gojek", "grab", "shopee", "tokopedia", "jago", "seabank"))
        val media = match(listOf("youtube", "netflix", "spotify", "disney", "vidio", "twitch", "cinema", "hitv", "music"))

        return buildList {
            if (google.size >= 2) add(AppFolder("folder_google", "Google", google, showInDrawer = true, homePage = 0))
            if (social.size >= 2) add(AppFolder("folder_sosmed", "Sosmed", social, showInDrawer = true, homePage = 0))
            if (finance.size >= 2) add(AppFolder("folder_keuangan", "Keuangan", finance, showInDrawer = true, homePage = 2))
            if (media.size >= 2) add(AppFolder("folder_hiburan", "Hiburan", media, showInDrawer = true, homePage = 2))
        }
    }

    fun launchApp(context: Context, packageName: String) {
        try {
            val launchIntent = context.packageManager.getLaunchIntentForPackage(packageName)
            if (launchIntent != null) {
                launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(launchIntent)
            }
        } catch (_: Exception) {
        }
    }

    fun openAppInfo(context: Context, packageName: String) {
        try {
            val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    fun uninstallApp(context: Context, packageName: String) {
        try {
            val intent = Intent(Intent.ACTION_DELETE).apply {
                data = Uri.fromParts("package", packageName, null)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }

    private fun drawableToImageBitmap(drawable: Drawable, sizePx: Int): ImageBitmap {
        val bitmap = Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        drawable.setBounds(0, 0, canvas.width, canvas.height)
        drawable.draw(canvas)
        return bitmap.asImageBitmap()
    }
}
