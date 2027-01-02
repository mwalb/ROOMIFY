package org.com.notifications

import android.content.Context
import android.util.Log
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import com.google.firebase.messaging.FirebaseMessaging
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import org.com.auth.initSessionStorage
import org.com.auth.readPersistedSessionToken
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.util.PlatformNotifier
import java.util.concurrent.TimeUnit

private const val TAG = "RoomifyPushCoord"
private const val WORK_NAME_BG_SYNC = "roomify_background_notification_sync"

/**
 * Coordinates Android push notification reliability:
 * 1. Fetches and uploads the Firebase Cloud Messaging (FCM) token whenever a user logs in or the token rotates.
 * 2. Schedules a lightweight periodic WorkManager fallback while logged in so users still receive
 *    background notifications even on OEMs that restrict idle sockets or before backend FCM secrets are set.
 */
object RoomifyPushCoordinator {
    private val ioScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun syncForUser(context: Context, userId: Long?) {
        val appCtx = context.applicationContext
        if (userId == null || userId <= 0L) {
            cancelBackgroundSync(appCtx)
            return
        }

        scheduleBackgroundSync(appCtx)

        try {
            FirebaseMessaging.getInstance().token
                .addOnSuccessListener { token ->
                    if (!token.isNullOrBlank()) {
                        PlatformNotifier.saveLastFcmToken(appCtx, token)
                        uploadToken(appCtx, userId, token)
                    }
                }
                .addOnFailureListener { err ->
                    Log.w(TAG, "Unable to obtain FCM token right now: ${err.message}")
                    PlatformNotifier.getLastFcmToken(appCtx)?.let { cached ->
                        uploadToken(appCtx, userId, cached)
                    }
                }
        } catch (e: Throwable) {
            Log.w(TAG, "FirebaseMessaging unavailable: ${e.message}")
        }
    }

    fun onTokenRefreshed(context: Context, newToken: String) {
        val appCtx = context.applicationContext
        if (newToken.isBlank()) return
        PlatformNotifier.saveLastFcmToken(appCtx, newToken)
        val userId = PlatformNotifier.getActiveUserId(appCtx) ?: return
        uploadToken(appCtx, userId, newToken)
    }

    private fun uploadToken(appCtx: Context, userId: Long, fcmToken: String) {
        ioScope.launch {
            try {
                initSessionStorage(appCtx)
                if (ApiClient.getToken().isNullOrBlank()) {
                    val savedJwt = readPersistedSessionToken()
                    if (!savedJwt.isNullOrBlank()) {
                        ApiClient.setToken(savedJwt)
                    }
                }
                if (ApiClient.getToken().isNullOrBlank()) {
                    Log.d(TAG, "Skipping FCM upload until JWT session is active")
                    return@launch
                }
                val res = RoomifyApi.registerFcmToken(userId, fcmToken)
                if (res.success) {
                    Log.i(TAG, "FCM device token registered for userId=$userId")
                } else {
                    Log.w(TAG, "FCM token registration returned failure: ${res.message}")
                }
            } catch (e: Throwable) {
                Log.w(TAG, "FCM token upload error: ${e.message}")
            }
        }
    }

    private fun scheduleBackgroundSync(appCtx: Context) {
        try {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()
            val request = PeriodicWorkRequestBuilder<RoomifyBackgroundSyncWorker>(
                15, TimeUnit.MINUTES
            )
                .setConstraints(constraints)
                .build()
            WorkManager.getInstance(appCtx).enqueueUniquePeriodicWork(
                WORK_NAME_BG_SYNC,
                ExistingPeriodicWorkPolicy.KEEP,
                request
            )
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to schedule WorkManager sync: ${e.message}")
        }
    }

    private fun cancelBackgroundSync(appCtx: Context) {
        try {
            WorkManager.getInstance(appCtx).cancelUniqueWork(WORK_NAME_BG_SYNC)
        } catch (_: Throwable) {
        }
    }
}
