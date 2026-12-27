package id.mi14t.prismlauncher.data

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.core.content.ContextCompat

/**
 * Helper for optional non-root system synchronization (Light/Dark Mode sync via ADB
 * WRITE_SECURE_SETTINGS) and quick system settings shortcuts on Xiaomi HyperOS.
 */
object SystemSyncHelper {

    const val ADB_GRANT_COMMAND =
        "adb shell pm grant id.mi14t.prismlauncher android.permission.WRITE_SECURE_SETTINGS"

    fun hasWriteSecureSettings(context: Context): Boolean =
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.WRITE_SECURE_SETTINGS
        ) == PackageManager.PERMISSION_GRANTED

    /**
     * Switches Android/HyperOS system Light/Dark mode so Settings, WhatsApp, Chrome, etc.
     * follow the launcher's active theme polarity.
     * Requires WRITE_SECURE_SETTINGS (one-time ADB grant).
     */
    fun applySystemDarkMode(context: Context, useDarkMode: Boolean): Boolean {
        if (!hasWriteSecureSettings(context)) return false
        return try {
            // ui_night_mode: 1 = MODE_NIGHT_NO, 2 = MODE_NIGHT_YES
            Settings.Secure.putInt(
                context.contentResolver,
                "ui_night_mode",
                if (useDarkMode) 2 else 1
            )
        } catch (_: Exception) {
            false
        }
    }

    fun openHomeSettings(context: Context) = startSafe(context, Settings.ACTION_HOME_SETTINGS)
    fun openWifiSettings(context: Context) = startSafe(context, Settings.ACTION_WIFI_SETTINGS)
    fun openBluetoothSettings(context: Context) = startSafe(context, Settings.ACTION_BLUETOOTH_SETTINGS)
    fun openDisplaySettings(context: Context) = startSafe(context, Settings.ACTION_DISPLAY_SETTINGS)
    fun openSoundSettings(context: Context) = startSafe(context, Settings.ACTION_SOUND_SETTINGS)
    fun openSystemSettings(context: Context) = startSafe(context, Settings.ACTION_SETTINGS)

    private fun startSafe(context: Context, action: String) {
        try {
            val intent = Intent(action).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
            context.startActivity(intent)
        } catch (_: Exception) {
        }
    }
}
