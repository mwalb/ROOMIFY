package org.com.util

actual object PlatformNotifier {
    actual fun requestPermissionIfNeeded() {}
    actual fun notifyIncoming(title: String, body: String, tag: String, isMessage: Boolean) {
        println("RoomifyNotification [$tag]: $title - $body")
    }
    actual fun updateUnreadBadgeCount(unreadCount: Int) {}
    actual fun isAppInBackground(): Boolean = false
}
