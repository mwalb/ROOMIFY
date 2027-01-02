package org.com.util

actual object PlatformNotifier {
    actual fun requestPermissionIfNeeded() {}
    actual fun notifyIncoming(title: String, body: String, tag: String, isMessage: Boolean) {
        println("RoomifyNotification [$tag]: $title - $body")
    }
    actual fun notifyIncomingChat(
        senderId: Long,
        senderName: String,
        message: String,
        roomId: Long,
        roomTitle: String?,
        timestampMs: Long
    ) {
        println("RoomifyChat [$senderId]: $senderName - $message")
    }
    actual fun onAuthenticatedUserChanged(userId: Long?, userName: String?) {}
    actual fun updateUnreadBadgeCount(unreadCount: Int) {
        NotificationBadgeBus.update(unreadCount)
    }
    actual fun isAppInBackground(): Boolean = false
}
