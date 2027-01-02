package org.com.util

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.com.currentTimeMillis

/**
 * Target route metadata carried by an OS push notification tap so Roomify opens
 * directly into the exact chat conversation or dashboard alert.
 */
data class NotificationLaunchTarget(
    val type: String = "GENERAL",
    val senderId: Long? = null,
    val senderName: String? = null,
    val roomId: Long? = null,
    val roomTitle: String? = null,
    val notificationId: Long? = null
)

/**
 * Cross-platform bus delivering OS notification tap targets to the root Compose App.
 */
object NotificationDeepLinkBus {
    private val _pendingTarget = MutableStateFlow<NotificationLaunchTarget?>(null)
    val pendingTarget: StateFlow<NotificationLaunchTarget?> = _pendingTarget

    fun publish(target: NotificationLaunchTarget) {
        _pendingTarget.value = target
    }

    fun clear() {
        _pendingTarget.value = null
    }
}

/**
 * Shared live unread notification + message counter observed by minimal top-bar avatars
 * and the Profile Notification Hub across Android and Web.
 */
object NotificationBadgeBus {
    private val _unreadCount = MutableStateFlow(0)
    val unreadCount: StateFlow<Int> = _unreadCount

    fun update(count: Int) {
        _unreadCount.value = count.coerceAtLeast(0)
    }
}

/**
 * Cross-platform alert & background notification bridge.
 * - Android: High-importance WhatsApp-style MessagingStyle notifications with circular avatars,
 *   inline Quick Reply, monochrome status-bar icon, FCM push token sync, and WorkManager fallback.
 * - Web (Wasm/JS): Browser Notification API + two-tone chime + unread tab title badge.
 */
expect object PlatformNotifier {
    fun requestPermissionIfNeeded()
    fun notifyIncoming(
        title: String,
        body: String,
        tag: String = "roomify_msg",
        isMessage: Boolean = true
    )
    fun notifyIncomingChat(
        senderId: Long,
        senderName: String,
        message: String,
        roomId: Long = 0L,
        roomTitle: String? = null,
        timestampMs: Long = currentTimeMillis()
    )
    fun onAuthenticatedUserChanged(userId: Long?, userName: String? = null)
    fun updateUnreadBadgeCount(unreadCount: Int)
    fun isAppInBackground(): Boolean
}
