package org.com.notifications

import android.content.Context
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import org.com.auth.initSessionStorage
import org.com.auth.readPersistedSessionToken
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.util.PlatformNotifier

private const val TAG = "RoomifyBgSyncWorker"
private const val PREFS_BG_SEEN = "roomify_bg_seen_prefs"

/**
 * Lightweight WorkManager fallback that checks for unread messages and alerts while the app
 * is closed/backgrounded — ensuring reliable background notifications even if FCM credentials
 * are temporarily unavailable on the server.
 */
class RoomifyBackgroundSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        // Avoid duplicating notifications while the app is actively open in the foreground
        if (!PlatformNotifier.isAppInBackground()) return Result.success()

        val ctx = applicationContext
        PlatformNotifier.init(ctx)
        initSessionStorage(ctx)

        val userId = PlatformNotifier.getActiveUserId(ctx) ?: return Result.success()
        val jwt = ApiClient.getToken() ?: readPersistedSessionToken() ?: return Result.success()
        if (ApiClient.getToken().isNullOrBlank()) {
            ApiClient.setToken(jwt)
        }

        val prefs = ctx.getSharedPreferences(PREFS_BG_SEEN, Context.MODE_PRIVATE)
        val editor = prefs.edit()
        val hasBaseline = prefs.getBoolean("baseline_u$userId", false)

        try {
            val convRes = RoomifyApi.getConversations(userId)
            if (convRes.success && convRes.data != null) {
                for (conv in convRes.data!!) {
                    val key = "conv_${userId}_${conv.otherPartyId}"
                    val sig = "${conv.unreadCount}|${conv.lastMessageTime}|${conv.lastMessage}"
                    val prev = prefs.getString(key, null)
                    editor.putString(key, sig)
                    if (hasBaseline && conv.unreadCount > 0 && prev != sig) {
                        PlatformNotifier.postWhatsAppStyleChatNotification(
                            ctx = ctx,
                            senderId = conv.otherPartyId,
                            senderName = conv.otherPartyName.ifBlank { "Roomify User" },
                            message = conv.lastMessage.ifBlank { "Sent you a message" },
                            roomId = conv.roomId ?: 0L,
                            roomTitle = conv.roomTitle,
                            timestampMs = System.currentTimeMillis(),
                            isSelfReply = false
                        )
                    }
                }
            }

            val notifRes = RoomifyApi.getInAppNotifications(userId)
            if (notifRes.success && notifRes.data != null) {
                val lastSeenId = prefs.getLong("last_notif_id_$userId", 0L)
                var maxId = lastSeenId
                for (n in notifRes.data!!) {
                    val id = n.id ?: continue
                    if (id > maxId) maxId = id
                    // Skip CHAT alerts because conversations already posted the richer MessagingStyle notification
                    if (hasBaseline && !n.isRead && id > lastSeenId && !n.type.equals("CHAT", ignoreCase = true)) {
                        PlatformNotifier.postGeneralNotification(
                            ctx = ctx,
                            title = n.title.ifBlank { "Roomify Alert" },
                            body = n.message.ifBlank { "You have a new notification" },
                            tag = "roomify_alert_$id",
                            isMessage = false,
                            type = n.type.ifBlank { "GENERAL" },
                            notificationIdExtra = id
                        )
                    }
                }
                editor.putLong("last_notif_id_$userId", maxId)
            }

            editor.putBoolean("baseline_u$userId", true)
            editor.apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Background notification check warning: ${e.message}")
        }

        return Result.success()
    }
}
