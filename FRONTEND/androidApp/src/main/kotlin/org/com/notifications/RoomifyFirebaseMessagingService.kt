package org.com.notifications

import android.util.Log
import com.google.firebase.messaging.FirebaseMessagingService
import com.google.firebase.messaging.RemoteMessage
import org.com.network.RoomifyHotReloadBus
import org.com.util.PlatformNotifier

private const val TAG = "RoomifyFCMService"

/**
 * Receives real-time Firebase Cloud Messaging (FCM) pushes from the Roomify backend
 * even when the app is minimized or closed, and renders rich WhatsApp-style notifications
 * with circular sender avatars, inline Quick Reply, and instant silent hot-reload.
 */
class RoomifyFirebaseMessagingService : FirebaseMessagingService() {

    override fun onNewToken(token: String) {
        super.onNewToken(token)
        Log.i(TAG, "Received refreshed FCM token")
        PlatformNotifier.init(applicationContext)
        RoomifyPushCoordinator.onTokenRefreshed(applicationContext, token)
    }

    override fun onMessageReceived(remoteMessage: RemoteMessage) {
        super.onMessageReceived(remoteMessage)
        PlatformNotifier.init(applicationContext)

        val data = remoteMessage.data
        val type = data["type"]?.trim().orEmpty().ifBlank { "GENERAL" }
        val title = data["title"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.title
            ?: "Roomify"
        val body = data["body"]?.takeIf { it.isNotBlank() }
            ?: remoteMessage.notification?.body
            ?: "You have a new update"

        // Trigger instant silent UI refresh if the app process is alive
        RoomifyHotReloadBus.notifyMutation(if (type.equals("CHAT", ignoreCase = true)) "chat" else "notifications")

        if (type.equals("CHAT", ignoreCase = true)) {
            val senderId = data["senderId"]?.toLongOrNull()
                ?: data["referenceId"]?.toLongOrNull()
                ?: title.hashCode().toLong()
            val senderName = data["senderName"]?.takeIf { it.isNotBlank() }
                ?: title.removePrefix("New message from ").trim().ifBlank { "Roomify User" }
            val roomId = data["roomId"]?.toLongOrNull() ?: 0L
            val roomTitle = data["roomTitle"]?.takeIf { it.isNotBlank() }

            PlatformNotifier.postWhatsAppStyleChatNotification(
                ctx = applicationContext,
                senderId = senderId,
                senderName = senderName,
                message = body,
                roomId = roomId,
                roomTitle = roomTitle,
                timestampMs = System.currentTimeMillis(),
                isSelfReply = false
            )
        } else {
            val notifId = data["notificationId"]?.toLongOrNull()
                ?: data["referenceId"]?.toLongOrNull()
            val tag = "roomify_alert_${type.lowercase()}_${notifId ?: System.currentTimeMillis()}"
            PlatformNotifier.postGeneralNotification(
                ctx = applicationContext,
                title = title,
                body = body,
                tag = tag,
                isMessage = false,
                type = type,
                notificationIdExtra = notifId
            )
        }
    }
}
