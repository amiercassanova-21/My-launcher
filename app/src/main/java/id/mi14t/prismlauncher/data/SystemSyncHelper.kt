package id.mi14t.prismlauncher.data

import android.Manifest
import android.app.ActivityManager
import android.app.AlarmManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.os.BatteryManager
import android.os.Environment
import android.os.StatFs
import android.provider.Settings
import androidx.core.content.ContextCompat
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class DeviceStats(
    val batteryPercent: Int = 0,
    val isCharging: Boolean = false,
    val ramUsedGb: Float = 0f,
    val ramTotalGb: Float = 0f,
    val storageFreeGb: Int = 0,
    val storageTotalGb: Int = 0,
    val nextAlarmLabel: String = "Tidak ada alarm"
)

/**
 * Helper for optional non-root system synchronization (Light/Dark Mode sync via ADB
 * WRITE_SECURE_SETTINGS), Notification/Accessibility settings shortcuts, and live
 * device metrics for the Widget Stack.
 */
object SystemSyncHelper {

    const val ADB_GRANT_COMMAND =
        "adb shell pm grant id.mi14t.prismlauncher android.permission.WRITE_SECURE_SETTINGS"

    fun hasWriteSecureSettings(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

    fun isNotificationListenerEnabled(context: Context): Boolean {
        val enabled = Settings.Secure.getString(
            context.contentResolver,
            "enabled_notification_listeners"
        ) ?: return false
        return enabled.contains(context.packageName)
    }

    fun isAccessibilityEnabled(): Boolean = LauncherAccessibilityService.isConnected()

    /**
     * Switches Android/HyperOS system Light/Dark mode so Settings, WhatsApp, Chrome, etc.
     * follow the launcher's active theme polarity.
     * Requires WRITE_SECURE_SETTINGS (one-time ADB grant).
     */
    fun applySystemDarkMode(context: Context, useDarkMode: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return try {
            Settings.Secure.putInt(
                context.contentResolver,
                "ui_night_mode",
                if (useDarkMode) 2 else 1
            )
        } catch (_: Exception) {
            false
        }
    }

    fun readDeviceStats(context: Context): DeviceStats {
        val batteryIntent = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
        val level = batteryIntent?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
        val scale = batteryIntent?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
        val status = batteryIntent?.getIntExtra(BatteryManager.EXTRA_STATUS, -1) ?: -1
        val pct = if (level >= 0 && scale > 0) ((level * 100f) / scale).toInt() else 0
        val charging = status == BatteryManager.BATTERY_STATUS_CHARGING ||
            status == BatteryManager.BATTERY_STATUS_FULL

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am.getMemoryInfo(memInfo)
        val totalRamGb = memInfo.totalMem / (1024f * 1024f * 1024f)
        val usedRamGb = (memInfo.totalMem - memInfo.availMem) / (1024f * 1024f * 1024f)

        val stat = StatFs(Environment.getDataDirectory().path)
        val totalBytes = stat.blockCountLong * stat.blockSizeLong
        val freeBytes = stat.availableBlocksLong * stat.blockSizeLong
        val gb = 1024.0 * 1024.0 * 1024.0

        val alarmLabel = try {
            val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
            val next = alarmManager.nextAlarmClock
            if (next != null) {
                val fmt = SimpleDateFormat("EEE HH:mm", Locale("id", "ID"))
                "Alarm: ${fmt.format(Date(next.triggerTime))}"
            } else "Tidak ada alarm"
        } catch (_: Exception) {
            "Tidak ada alarm"
        }

        return DeviceStats(
            batteryPercent = pct,
            isCharging = charging,
            ramUsedGb = usedRamGb,
            ramTotalGb = totalRamGb,
            storageFreeGb = (freeBytes / gb).toInt(),
            storageTotalGb = (totalBytes / gb).toInt(),
            nextAlarmLabel = alarmLabel
        )
    }

    @android.annotation.SuppressLint("WrongConstant")
    fun expandNotificationShade(context: Context): Boolean {
        if (LauncherAccessibilityService.openNotifications()) return true
        return try {
            val sbService = context.getSystemService("statusbar")
            val sbManager = Class.forName("android.app.StatusBarManager")
            sbManager.getMethod("expandNotificationsPanel").invoke(sbService)
            true
        } catch (_: Exception) {
            false
        }
    }

    @android.annotation.SuppressLint("WrongConstant")
    fun expandQuickSettings(context: Context): Boolean {
        if (LauncherAccessibilityService.openQuickSettings()) return true
        return try {
            val sbService = context.getSystemService("statusbar")
            val sbManager = Class.forName("android.app.StatusBarManager")
            sbManager.getMethod("expandSettingsPanel").invoke(sbService)
            true
        } catch (_: Exception) {
            false
        }
    }

    fun lockScreen(): Boolean = LauncherAccessibilityService.lockScreen()

    fun isDefaultHomeLauncher(context: Context): Boolean {
        return try {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as android.app.role.RoleManager
            rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
        } catch (_: Exception) {
            false
        }
    }

    fun createHomeRoleIntent(context: Context): Intent? {
        return try {
            val rm = context.getSystemService(Context.ROLE_SERVICE) as android.app.role.RoleManager
            if (rm.isRoleAvailable(android.app.role.RoleManager.ROLE_HOME) &&
                !rm.isRoleHeld(android.app.role.RoleManager.ROLE_HOME)
            ) {
                rm.createRequestRoleIntent(android.app.role.RoleManager.ROLE_HOME)
            } else null
        } catch (_: Exception) {
            null
        }
    }

    fun openHomeSettings(context: Context) {
        val intent = Intent(Settings.ACTION_HOME_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            startSafe(context, Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS)
        }
    }
    fun openWifiSettings(context: Context) = startSafe(context, Settings.ACTION_WIFI_SETTINGS)
    fun openNotificationListenerSettings(context: Context) =
        startSafe(context, Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
    fun openAccessibilitySettings(context: Context) =
        startSafe(context, Settings.ACTION_ACCESSIBILITY_SETTINGS)
    fun openSystemSettings(context: Context) = startSafe(context, Settings.ACTION_SETTINGS)

    private fun startSafe(context: Context, action: String) {
        try {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
