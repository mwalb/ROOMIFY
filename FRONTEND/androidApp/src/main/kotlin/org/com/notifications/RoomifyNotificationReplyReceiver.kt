package org.com.notifications

import android.app.RemoteInput
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.com.auth.initSessionStorage
import org.com.auth.readPersistedSessionToken
import org.com.model.ChatMessage
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.network.RoomifyHotReloadBus
import org.com.util.PlatformNotifier

private const val TAG = "RoomifyQuickReply"

/**
 * Handles WhatsApp-style inline Quick Reply directly from the Android notification shade
 * without requiring the user to open Roomify.
 */
class RoomifyNotificationReplyReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != PlatformNotifier.ACTION_QUICK_REPLY) return

        val replyText = RemoteInput.getResultsFromIntent(intent)
            ?.getCharSequence(PlatformNotifier.KEY_QUICK_REPLY_TEXT)
            ?.toString()
            ?.trim()
            ?: return
        if (replyText.isEmpty()) return

        val receiverId = intent.getLongExtra(PlatformNotifier.EXTRA_SENDER_ID, -1L)
        if (receiverId <= 0L) return
        val senderName = intent.getStringExtra(PlatformNotifier.EXTRA_SENDER_NAME) ?: "Roomify User"
        val roomId = intent.getLongExtra(PlatformNotifier.EXTRA_ROOM_ID, 0L)
        val roomTitle = intent.getStringExtra(PlatformNotifier.EXTRA_ROOM_TITLE)

        val pendingResult = goAsync()
        val appCtx = context.applicationContext

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                PlatformNotifier.init(appCtx)
                initSessionStorage(appCtx)
                val jwt = ApiClient.getToken() ?: readPersistedSessionToken()
                val myUserId = PlatformNotifier.getActiveUserId(appCtx)
                if (jwt.isNullOrBlank() || myUserId == null) {
                    Log.w(TAG, "Cannot send quick reply: no active session")
                    return@launch
                }
                if (ApiClient.getToken().isNullOrBlank()) {
                    ApiClient.setToken(jwt)
                }

                val res = RoomifyApi.sendMessage(
                    ChatMessage(
                        senderId = myUserId,
                        receiverId = receiverId,
                        roomId = roomId,
                        roomTitle = roomTitle,
                        content = replyText
                    )
                )
                if (res.success) {
                    PlatformNotifier.appendSelfReplyToNotification(
                        ctx = appCtx,
                        senderId = receiverId,
                        senderName = senderName,
                        replyText = replyText,
                        roomId = roomId,
                        roomTitle = roomTitle
                    )
                    RoomifyHotReloadBus.notifyMutation("chat")
                } else {
                    Log.w(TAG, "Quick reply failed: ${res.message}")
                }
            } catch (e: Throwable) {
                Log.w(TAG, "Quick reply exception: ${e.message}")
            } finally {
                pendingResult.finish()
            }
        }
    }
}
