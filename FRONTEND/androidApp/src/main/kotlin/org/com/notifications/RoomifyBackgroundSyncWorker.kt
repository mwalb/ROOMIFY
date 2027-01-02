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
 * WorkManager background sync fallback that checks for unread messages, nearby room alerts,
 * booking approvals, payments, and account notices while the app is minimized or closed —
 * keeping both tray notifications and the launcher app-icon badge up to date.
 */
class RoomifyBackgroundSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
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
            val conversations = if (convRes.success) convRes.data.orEmpty() else emptyList()
            val unreadChatTotal = conversations.sumOf { it.unreadCount }

            val notifRes = RoomifyApi.getInAppNotifications(userId)
            val notifications = if (notifRes.success) notifRes.data.orEmpty() else emptyList()
            val unreadNotifTotal = notifications.count { !it.isRead && !it.type.equals("CHAT", ignoreCase = true) }

            val totalUnreadBadge = unreadChatTotal + unreadNotifTotal
            PlatformNotifier.applyLauncherBadgeCount(ctx, totalUnreadBadge)

            for (conv in conversations) {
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
                        roomId = conv.roomId,
                        roomTitle = conv.roomTitle,
                        timestampMs = System.currentTimeMillis(),
                        isSelfReply = false,
                        badgeCount = totalUnreadBadge
                    )
                }
            }

            val lastSeenId = prefs.getLong("last_notif_id_$userId", 0L)
            var maxId = lastSeenId
            for (n in notifications) {
                val id = n.id ?: continue
                if (id > maxId) maxId = id
                if (hasBaseline && !n.isRead && id > lastSeenId && !n.type.equals("CHAT", ignoreCase = true)) {
                    val roomIdExtra = if (
                        n.type.equals("NEARBY_ROOM", true) ||
                        n.type.equals("PROPERTY", true) ||
                        n.type.equals("PROPERTY_WAITLIST", true)
                    ) n.referenceId else null

                    PlatformNotifier.postGeneralNotification(
                        ctx = ctx,
                        title = n.title.ifBlank { "Roomify Alert" },
                        body = n.message.ifBlank { "You have a new notification" },
                        tag = "roomify_alert_$id",
                        isMessage = false,
                        type = n.type.ifBlank { "GENERAL" },
                        notificationIdExtra = id,
                        roomIdExtra = roomIdExtra,
                        badgeCount = totalUnreadBadge
                    )
                }
            }
            editor.putLong("last_notif_id_$userId", maxId)
            editor.putBoolean("baseline_u$userId", true)
            editor.apply()
        } catch (e: Throwable) {
            Log.w(TAG, "Background notification check warning: ${e.message}")
        }

        return Result.success()
    }
}
