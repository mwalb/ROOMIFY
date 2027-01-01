package org.com.util

/**
 * Cross-platform alert & background notification bridge.
 * - Android: High-importance heads-up NotificationChannel (sound + vibration) when backgrounded.
 * - Web (Wasm/JS): Browser Notification API + subtle chime + unread tab title badge.
 */
expect object PlatformNotifier {
    fun requestPermissionIfNeeded()
    fun notifyIncoming(
        title: String,
        body: String,
        tag: String = "roomify_msg",
        isMessage: Boolean = true
    )
    fun updateUnreadBadgeCount(unreadCount: Int)
    fun isAppInBackground(): Boolean
}
