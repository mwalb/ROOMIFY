package org.com.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.pm.PackageManager
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.os.Build
import android.util.Log
import kotlin.concurrent.Volatile

private const val TAG = "RoomifyNotifier"
private const val CHANNEL_MESSAGES_ID = "roomify_messages_high"
private const val CHANNEL_ALERTS_ID = "roomify_alerts_high"

actual object PlatformNotifier {
    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var inForeground: Boolean = true

    fun init(context: Context) {
        appContext = context.applicationContext
        ensureNotificationChannels(context.applicationContext)
    }

    fun setAppInForeground(foreground: Boolean) {
        inForeground = foreground
    }

    actual fun isAppInBackground(): Boolean = !inForeground

    actual fun requestPermissionIfNeeded() {
        // Handled cleanly in MainActivity for Android 13+ (API 33+)
    }

    actual fun updateUnreadBadgeCount(unreadCount: Int) {
        // Android launcher badges update automatically from active notifications on API 26+
    }

    actual fun notifyIncoming(
        title: String,
        body: String,
        tag: String,
        isMessage: Boolean
    ) {
        val ctx = appContext ?: return
        try {
            ensureNotificationChannels(ctx)

            // Play a subtle notification sound even in foreground; post full OS heads-up banner
            // in the notification shade whenever permitted so users notice alerts immediately.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = ctx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    playSubtleRingtone(ctx)
                    return
                }
            }

            val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val launchIntent = ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.apply {
                flags = android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP or
                    android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            val pendingFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) PendingIntent.FLAG_IMMUTABLE else 0
            val contentIntent = launchIntent?.let {
                PendingIntent.getActivity(ctx, tag.hashCode(), it, pendingFlags)
            }

            val channelId = if (isMessage) CHANNEL_MESSAGES_ID else CHANNEL_ALERTS_ID
            val smallIconRes = ctx.applicationInfo.icon

            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(ctx, channelId)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(ctx)
                    .setPriority(Notification.PRIORITY_HIGH)
                    .setDefaults(Notification.DEFAULT_ALL)
            }

            val notification = builder
                .setSmallIcon(smallIconRes)
                .setContentTitle(title)
                .setContentText(body)
                .setStyle(Notification.BigTextStyle().bigText(body))
                .setAutoCancel(true)
                .setCategory(if (isMessage) Notification.CATEGORY_MESSAGE else Notification.CATEGORY_SOCIAL)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .apply {
                    if (contentIntent != null) setContentIntent(contentIntent)
                }
                .build()

            val notificationId = (tag.hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
            manager.notify(notificationId, notification)
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to show Android notification: ${e.message}")
        }
    }

    private fun playSubtleRingtone(ctx: Context) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(ctx, uri)?.play()
        } catch (_: Throwable) {
        }
    }

    private fun ensureNotificationChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION_COMMUNICATION_INSTANT)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        val msgChannel = NotificationChannel(
            CHANNEL_MESSAGES_ID,
            "Messages",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Incoming chat messages from property owners, agents, and customers"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 180L, 100L, 180L)
            enableLights(true)
            setShowBadge(true)
            setSound(soundUri, audioAttrs)
        }

        val alertChannel = NotificationChannel(
            CHANNEL_ALERTS_ID,
            "Bookings & Notifications",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Booking updates and Roomify account alerts"
            enableVibration(true)
            vibrationPattern = longArrayOf(0L, 150L)
            setShowBadge(true)
            setSound(soundUri, audioAttrs)
        }

        manager.createNotificationChannel(msgChannel)
        manager.createNotificationChannel(alertChannel)
    }
}
