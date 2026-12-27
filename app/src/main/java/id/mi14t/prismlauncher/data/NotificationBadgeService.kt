package id.mi14t.prismlauncher.data

import android.service.notification.NotificationListenerService
import android.service.notification.StatusBarNotification
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Optional local-only NotificationListenerService providing Notification Dots / Badges
 * on home screen, dock, drawer, and pop-up folder tiles.
 * Never reads, stores, or uploads notification content.
 */
class NotificationBadgeService : NotificationListenerService() {

    override fun onListenerConnected() {
        super.onListenerConnected()
        recount()
    }

    override fun onNotificationPosted(sbn: StatusBarNotification?) {
        recount()
    }

    override fun onNotificationRemoved(sbn: StatusBarNotification?) {
        recount()
    }

    private fun recount() {
        try {
            val active = activeNotifications ?: return
            val counts = mutableMapOf<String, Int>()
            for (n in active) {
                if (n.isOngoing) continue
                val pkg = n.packageName ?: continue
                counts[pkg] = (counts[pkg] ?: 0) + 1
            }
            _badgeCounts.value = counts
        } catch (_: Exception) {
        }
    }

    companion object {
        private val _badgeCounts = MutableStateFlow<Map<String, Int>>(emptyMap())
        val badgeCounts: StateFlow<Map<String, Int>> = _badgeCounts.asStateFlow()
    }
}
