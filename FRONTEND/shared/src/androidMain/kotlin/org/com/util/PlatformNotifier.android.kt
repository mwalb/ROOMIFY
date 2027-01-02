package org.com.util

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Person
import android.app.RemoteInput
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.Typeface
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.util.Log
import java.util.concurrent.ConcurrentHashMap
import kotlin.concurrent.Volatile

private const val TAG = "RoomifyNotifier"
private const val PREFS_PUSH = "roomify_push_prefs"
private const val KEY_ACTIVE_USER_ID = "active_user_id"
private const val KEY_ACTIVE_USER_NAME = "active_user_name"
private const val KEY_LAST_FCM_TOKEN = "last_fcm_token"
private const val KEY_UNREAD_BADGE_COUNT = "unread_badge_count"

actual object PlatformNotifier {
    // 5 Organized High-Importance Channels (all with app-icon launcher badge enabled)
    const val CHANNEL_MESSAGES_ID = "roomify_messages_high"
    const val CHANNEL_BOOKINGS_ID = "roomify_bookings_high"
    const val CHANNEL_NEARBY_ROOMS_ID = "roomify_nearby_rooms_high"
    const val CHANNEL_PAYMENTS_ID = "roomify_payments_high"
    const val CHANNEL_ACCOUNT_ID = "roomify_account_high"
    const val CHANNEL_ALERTS_ID = CHANNEL_BOOKINGS_ID

    const val GROUP_KEY_MESSAGES = "org.com.ROOMIFY_MESSAGES_GROUP"
    const val GROUP_KEY_ALERTS = "org.com.ROOMIFY_ALERTS_GROUP"
    const val GROUP_SUMMARY_ID = 9000
    const val GROUP_ALERTS_SUMMARY_ID = 9001

    const val ACTION_QUICK_REPLY = "org.com.ACTION_ROOMIFY_QUICK_REPLY"
    const val KEY_QUICK_REPLY_TEXT = "roomify_quick_reply_text"

    const val EXTRA_OPEN_TYPE = "roomify_open_type"
    const val EXTRA_SENDER_ID = "roomify_sender_id"
    const val EXTRA_SENDER_NAME = "roomify_sender_name"
    const val EXTRA_ROOM_ID = "roomify_room_id"
    const val EXTRA_ROOM_TITLE = "roomify_room_title"
    const val EXTRA_NOTIFICATION_ID = "roomify_notification_id"

    private data class CachedChatLine(
        val senderName: String,
        val isSelf: Boolean,
        val text: String,
        val timestampMs: Long
    )

    private val recentMessagesBySender = ConcurrentHashMap<Long, MutableList<CachedChatLine>>()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var inForeground: Boolean = true

    @Volatile
    var onPushTokenSyncRequested: ((Long?) -> Unit)? = null

    @Volatile
    var onRequestPermissionCallback: (() -> Unit)? = null

    fun init(context: Context) {
        val appCtx = context.applicationContext
        appContext = appCtx
        ensureNotificationChannels(appCtx)
        val savedBadge = appCtx.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE)
            .getInt(KEY_UNREAD_BADGE_COUNT, 0)
        NotificationBadgeBus.update(savedBadge)
    }

    fun setAppInForeground(foreground: Boolean) {
        inForeground = foreground
    }

    fun getActiveUserId(context: Context): Long? {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE)
        val id = prefs.getLong(KEY_ACTIVE_USER_ID, -1L)
        return id.takeIf { it > 0L }
    }

    fun getActiveUserName(context: Context): String {
        val prefs = context.applicationContext.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE)
        return prefs.getString(KEY_ACTIVE_USER_NAME, null)?.takeIf { it.isNotBlank() } ?: "You"
    }

    fun saveLastFcmToken(context: Context, token: String) {
        context.applicationContext.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_LAST_FCM_TOKEN, token)
            .apply()
    }

    fun getLastFcmToken(context: Context): String? {
        return context.applicationContext.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE)
            .getString(KEY_LAST_FCM_TOKEN, null)
            ?.takeIf { it.isNotBlank() }
    }

    fun getSavedBadgeCount(context: Context): Int {
        return context.applicationContext.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE)
            .getInt(KEY_UNREAD_BADGE_COUNT, 0)
            .coerceAtLeast(0)
    }

    fun bumpAndApplyBadgeCount(context: Context, serverBadgeCount: Int?): Int {
        val nextCount = if (serverBadgeCount != null && serverBadgeCount >= 0) {
            serverBadgeCount
        } else {
            getSavedBadgeCount(context) + 1
        }
        applyLauncherBadgeCount(context, nextCount)
        return nextCount
    }

    /**
     * Updates the unread notification badge on the Roomify Android launcher icon across
     * Stock Android (notification dot/count), Samsung One UI, Huawei/Honor, Sony, and Xiaomi/OPPO launchers.
     */
    fun applyLauncherBadgeCount(context: Context, count: Int) {
        val safeCount = count.coerceAtLeast(0)
        val appCtx = context.applicationContext
        appCtx.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE)
            .edit()
            .putInt(KEY_UNREAD_BADGE_COUNT, safeCount)
            .apply()
        NotificationBadgeBus.update(safeCount)

        val launchClassName = resolveLauncherClassName(appCtx) ?: "org.com.MainActivity"

        // 1. Samsung TouchWiz / One UI / Apex / Nova standard badge broadcast
        try {
            val samsungIntent = Intent("android.intent.action.BADGE_COUNT_UPDATE").apply {
                putExtra("badge_count", safeCount)
                putExtra("badge_count_package_name", appCtx.packageName)
                putExtra("badge_count_class_name", launchClassName)
            }
            appCtx.sendBroadcast(samsungIntent)
        } catch (_: Throwable) {}

        // 2. Sony / Xperia / Android OEM broadcast
        try {
            val sonyIntent = Intent("com.sonyericsson.home.action.UPDATE_BADGE").apply {
                putExtra("com.sonyericsson.home.intent.extra.badge.ACTIVITY_NAME", launchClassName)
                putExtra("com.sonyericsson.home.intent.extra.badge.SHOW_MESSAGE", safeCount > 0)
                putExtra("com.sonyericsson.home.intent.extra.badge.MESSAGE", safeCount.toString())
                putExtra("com.sonyericsson.home.intent.extra.badge.PACKAGE_NAME", appCtx.packageName)
            }
            appCtx.sendBroadcast(sonyIntent)
        } catch (_: Throwable) {}

        // 3. Huawei / Honor launcher content provider
        try {
            val bundle = Bundle().apply {
                putString("package", appCtx.packageName)
                putString("class", launchClassName)
                putInt("badgenumber", safeCount)
            }
            appCtx.contentResolver.call(
                Uri.parse("content://com.huawei.android.launcher.settings/badge/"),
                "change_badge",
                null,
                bundle
            )
        } catch (_: Throwable) {}

        // 4. Clear stale tray notifications if unread count drops to 0
        if (safeCount == 0) {
            try {
                val manager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                manager?.cancelAll()
                recentMessagesBySender.clear()
            } catch (_: Throwable) {}
        }
    }

    private fun resolveLauncherClassName(ctx: Context): String? {
        return try {
            ctx.packageManager.getLaunchIntentForPackage(ctx.packageName)?.component?.className
        } catch (_: Throwable) {
            null
        }
    }

    fun clearChatNotificationStack(senderId: Long) {
        recentMessagesBySender.remove(senderId)
        val ctx = appContext ?: return
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        manager.cancel(chatNotificationId(senderId))
    }

    fun chatNotificationId(senderId: Long): Int =
        (("roomify_chat_$senderId").hashCode() and 0x7FFFFFFF).coerceAtLeast(2000)

    actual fun isAppInBackground(): Boolean = !inForeground

    actual fun requestPermissionIfNeeded() {
        try {
            onRequestPermissionCallback?.invoke()
        } catch (_: Throwable) {
        }
    }

    actual fun onAuthenticatedUserChanged(userId: Long?, userName: String?) {
        val ctx = appContext
        if (ctx != null) {
            ctx.getSharedPreferences(PREFS_PUSH, Context.MODE_PRIVATE).edit().apply {
                if (userId != null && userId > 0L) {
                    putLong(KEY_ACTIVE_USER_ID, userId)
                    if (!userName.isNullOrBlank()) putString(KEY_ACTIVE_USER_NAME, userName)
                } else {
                    remove(KEY_ACTIVE_USER_ID)
                    remove(KEY_ACTIVE_USER_NAME)
                    recentMessagesBySender.clear()
                    applyLauncherBadgeCount(ctx, 0)
                }
                apply()
            }
        }
        try {
            onPushTokenSyncRequested?.invoke(userId)
        } catch (e: Throwable) {
            Log.w(TAG, "Push token sync callback failed: ${e.message}")
        }
    }

    actual fun updateUnreadBadgeCount(unreadCount: Int) {
        val ctx = appContext
        if (ctx != null) {
            applyLauncherBadgeCount(ctx, unreadCount)
        } else {
            NotificationBadgeBus.update(unreadCount)
        }
    }

    /**
     * Parses notification tap extras from an Android Intent (both local & FCM notifications)
     * and dispatches them into [NotificationDeepLinkBus].
     */
    fun handleLaunchIntent(intent: Intent?): Boolean {
        val extras = intent?.extras ?: return false
        val type = extras.getString(EXTRA_OPEN_TYPE)
            ?: extras.getString("type")
            ?: return false

        val senderId = parseLongExtra(intent, EXTRA_SENDER_ID)
            ?: parseLongExtra(intent, "senderId")
        val senderName = extras.getString(EXTRA_SENDER_NAME)
            ?: extras.getString("senderName")
        val roomId = parseLongExtra(intent, EXTRA_ROOM_ID)
            ?: parseLongExtra(intent, "roomId")
        val roomTitle = extras.getString(EXTRA_ROOM_TITLE)
            ?: extras.getString("roomTitle")
        val notifId = parseLongExtra(intent, EXTRA_NOTIFICATION_ID)
            ?: parseLongExtra(intent, "notificationId")

        if (senderId != null) {
            clearChatNotificationStack(senderId)
        }

        NotificationDeepLinkBus.publish(
            NotificationLaunchTarget(
                type = type,
                senderId = senderId,
                senderName = senderName,
                roomId = roomId,
                roomTitle = roomTitle,
                notificationId = notifId
            )
        )
        return true
    }

    private fun parseLongExtra(intent: Intent, key: String): Long? {
        val extras = intent.extras ?: return null
        if (!extras.containsKey(key)) return null
        @Suppress("DEPRECATION")
        val raw = extras.get(key)
        return when (raw) {
            is Long -> raw.takeIf { it >= 0L }
            is Int -> raw.toLong().takeIf { it >= 0L }
            is String -> raw.trim().toLongOrNull()?.takeIf { it >= 0L }
            else -> null
        }
    }

    fun resolveChannelForType(type: String): String = when (type.trim().uppercase()) {
        "CHAT" -> CHANNEL_MESSAGES_ID
        "BOOKING", "SERVICE_REQUEST" -> CHANNEL_BOOKINGS_ID
        "NEARBY_ROOM", "PROPERTY", "PROPERTY_WAITLIST", "OWNER_BROADCAST" -> CHANNEL_NEARBY_ROOMS_ID
        "PAYMENT", "ORDER" -> CHANNEL_PAYMENTS_ID
        else -> CHANNEL_ACCOUNT_ID
    }

    private fun resolveAccentColorForType(type: String): Int = when (type.trim().uppercase()) {
        "CHAT" -> Color.parseColor("#1A237E")
        "NEARBY_ROOM", "PROPERTY", "PROPERTY_WAITLIST", "OWNER_BROADCAST" -> Color.parseColor("#059669")
        "BOOKING", "SERVICE_REQUEST" -> Color.parseColor("#D97706")
        "PAYMENT", "ORDER" -> Color.parseColor("#0D9488")
        "SECURITY" -> Color.parseColor("#DC2626")
        else -> Color.parseColor("#1A237E")
    }

    private fun resolveCategoryBadgeText(type: String): String = when (type.trim().uppercase()) {
        "NEARBY_ROOM" -> "NR"
        "PROPERTY", "PROPERTY_WAITLIST", "OWNER_BROADCAST" -> "RM"
        "BOOKING" -> "BK"
        "SERVICE_REQUEST" -> "SV"
        "PAYMENT" -> "TS"
        "ORDER" -> "OR"
        "SECURITY" -> "SC"
        else -> "RF"
    }

    actual fun notifyIncoming(
        title: String,
        body: String,
        tag: String,
        isMessage: Boolean
    ) {
        val ctx = appContext ?: return
        postGeneralNotification(
            ctx = ctx,
            title = title,
            body = body,
            tag = tag,
            isMessage = isMessage
        )
    }

    actual fun notifyIncomingChat(
        senderId: Long,
        senderName: String,
        message: String,
        roomId: Long,
        roomTitle: String?,
        timestampMs: Long
    ) {
        val ctx = appContext ?: return
        postWhatsAppStyleChatNotification(
            ctx = ctx,
            senderId = senderId,
            senderName = senderName,
            message = message,
            roomId = roomId,
            roomTitle = roomTitle,
            timestampMs = timestampMs,
            isSelfReply = false
        )
    }

    fun appendSelfReplyToNotification(
        ctx: Context,
        senderId: Long,
        senderName: String,
        replyText: String,
        roomId: Long,
        roomTitle: String?
    ) {
        postWhatsAppStyleChatNotification(
            ctx = ctx.applicationContext,
            senderId = senderId,
            senderName = senderName,
            message = replyText,
            roomId = roomId,
            roomTitle = roomTitle,
            timestampMs = System.currentTimeMillis(),
            isSelfReply = true
        )
    }

    fun postWhatsAppStyleChatNotification(
        ctx: Context,
        senderId: Long,
        senderName: String,
        message: String,
        roomId: Long = 0L,
        roomTitle: String? = null,
        timestampMs: Long = System.currentTimeMillis(),
        isSelfReply: Boolean = false,
        badgeCount: Int? = null
    ) {
        try {
            val appCtx = ctx.applicationContext
            ensureNotificationChannels(appCtx)

            val effectiveBadge = if (!isSelfReply) {
                bumpAndApplyBadgeCount(appCtx, badgeCount)
            } else {
                getSavedBadgeCount(appCtx)
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = appCtx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    if (!isSelfReply) playSubtleRingtone(appCtx)
                    return
                }
            }

            val manager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val safeName = senderName.trim().ifBlank { "Roomify User" }
            val history = recentMessagesBySender.getOrPut(senderId) { mutableListOf() }
            synchronized(history) {
                val duplicateTail = history.lastOrNull()?.let {
                    it.text == message && it.isSelf == isSelfReply && (timestampMs - it.timestampMs) in -2000L..2000L
                } == true
                if (!duplicateTail) {
                    history.add(CachedChatLine(safeName, isSelfReply, message, timestampMs))
                    while (history.size > 6) history.removeAt(0)
                }
            }

            val notifId = chatNotificationId(senderId)
            val smallIconRes = resolveSmallIconRes(appCtx)
            val avatarBitmap = createCircularAvatarBitmap(safeName, senderId)

            val openIntent = appCtx.packageManager.getLaunchIntentForPackage(appCtx.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(EXTRA_OPEN_TYPE, "CHAT")
                putExtra(EXTRA_SENDER_ID, senderId)
                putExtra(EXTRA_SENDER_NAME, safeName)
                putExtra(EXTRA_ROOM_ID, roomId)
                if (!roomTitle.isNullOrBlank()) putExtra(EXTRA_ROOM_TITLE, roomTitle)
            }
            val contentPendingIntent = openIntent?.let {
                PendingIntent.getActivity(
                    appCtx,
                    notifId,
                    it,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(appCtx, CHANNEL_MESSAGES_ID)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(appCtx)
                    .setPriority(Notification.PRIORITY_HIGH)
                    .setDefaults(Notification.DEFAULT_ALL)
            }

            val conversationHeader = if (!roomTitle.isNullOrBlank()) "$safeName · $roomTitle" else safeName
            val myName = getActiveUserName(appCtx)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val selfPerson = Person.Builder()
                    .setName(myName)
                    .setKey("self")
                    .build()
                val senderPerson = Person.Builder()
                    .setName(safeName)
                    .setKey("user_$senderId")
                    .setIcon(Icon.createWithBitmap(avatarBitmap))
                    .build()

                val style = Notification.MessagingStyle(selfPerson)
                if (!roomTitle.isNullOrBlank()) {
                    style.setConversationTitle(conversationHeader)
                }
                val snapshot = synchronized(history) { history.toList() }
                snapshot.forEach { line ->
                    val author = if (line.isSelf) selfPerson else senderPerson
                    style.addMessage(line.text, line.timestampMs, author)
                }
                builder.setStyle(style)
            } else {
                builder.setStyle(Notification.BigTextStyle().bigText(message))
            }

            // WhatsApp-style inline Quick Reply directly inside the notification shade
            val replyIntent = Intent(ACTION_QUICK_REPLY).apply {
                setPackage(appCtx.packageName)
                putExtra(EXTRA_SENDER_ID, senderId)
                putExtra(EXTRA_SENDER_NAME, safeName)
                putExtra(EXTRA_ROOM_ID, roomId)
                if (!roomTitle.isNullOrBlank()) putExtra(EXTRA_ROOM_TITLE, roomTitle)
                putExtra(EXTRA_NOTIFICATION_ID, notifId.toLong())
            }
            val replyFlags = PendingIntent.FLAG_UPDATE_CURRENT or
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
            val replyPendingIntent = PendingIntent.getBroadcast(appCtx, notifId + 17, replyIntent, replyFlags)
            val remoteInput = RemoteInput.Builder(KEY_QUICK_REPLY_TEXT)
                .setLabel("Reply to $safeName…")
                .build()
            val replyAction = Notification.Action.Builder(
                Icon.createWithResource(appCtx, smallIconRes),
                "Reply",
                replyPendingIntent
            )
                .addRemoteInput(remoteInput)
                .setAllowGeneratedReplies(true)
                .build()

            builder
                .setSmallIcon(smallIconRes)
                .setLargeIcon(avatarBitmap)
                .setColor(Color.parseColor("#1A237E"))
                .setContentTitle(conversationHeader)
                .setContentText(message)
                .setNumber(effectiveBadge.coerceAtLeast(1))
                .setWhen(timestampMs)
                .setShowWhen(true)
                .setAutoCancel(true)
                .setCategory(Notification.CATEGORY_MESSAGE)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .setGroup(GROUP_KEY_MESSAGES)
                .setOnlyAlertOnce(isSelfReply)
                .addAction(replyAction)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setBadgeIconType(Notification.BADGE_ICON_SMALL)
                    }
                    if (contentPendingIntent != null) setContentIntent(contentPendingIntent)
                }

            manager.notify(notifId, builder.build())

            if (recentMessagesBySender.size >= 2) {
                val summaryBuilder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    Notification.Builder(appCtx, CHANNEL_MESSAGES_ID)
                } else {
                    @Suppress("DEPRECATION")
                    Notification.Builder(appCtx)
                }
                val summary = summaryBuilder
                    .setSmallIcon(smallIconRes)
                    .setColor(Color.parseColor("#1A237E"))
                    .setContentTitle("Roomify Messages")
                    .setContentText("${recentMessagesBySender.size} active conversations")
                    .setNumber(effectiveBadge.coerceAtLeast(1))
                    .setGroup(GROUP_KEY_MESSAGES)
                    .setGroupSummary(true)
                    .setAutoCancel(true)
                    .setOnlyAlertOnce(true)
                    .build()
                manager.notify(GROUP_SUMMARY_ID, summary)
            }
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to show chat notification: ${e.message}")
        }
    }

    fun postGeneralNotification(
        ctx: Context,
        title: String,
        body: String,
        tag: String = "roomify_alert",
        isMessage: Boolean = false,
        type: String = if (isMessage) "CHAT" else "GENERAL",
        notificationIdExtra: Long? = null,
        roomIdExtra: Long? = null,
        roomTitleExtra: String? = null,
        badgeCount: Int? = null
    ) {
        try {
            val appCtx = ctx.applicationContext
            ensureNotificationChannels(appCtx)

            val effectiveBadge = bumpAndApplyBadgeCount(appCtx, badgeCount)

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val granted = appCtx.checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) ==
                    PackageManager.PERMISSION_GRANTED
                if (!granted) {
                    playSubtleRingtone(appCtx)
                    return
                }
            }

            val manager = appCtx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
                ?: return

            val notifId = (tag.hashCode() and 0x7FFFFFFF).coerceAtLeast(1001)
            val launchIntent = appCtx.packageManager.getLaunchIntentForPackage(appCtx.packageName)?.apply {
                flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_NEW_TASK
                putExtra(EXTRA_OPEN_TYPE, type)
                if (notificationIdExtra != null) putExtra(EXTRA_NOTIFICATION_ID, notificationIdExtra)
                if (roomIdExtra != null && roomIdExtra > 0L) putExtra(EXTRA_ROOM_ID, roomIdExtra)
                if (!roomTitleExtra.isNullOrBlank()) putExtra(EXTRA_ROOM_TITLE, roomTitleExtra)
            }
            val contentIntent = launchIntent?.let {
                PendingIntent.getActivity(
                    appCtx,
                    notifId,
                    it,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            }

            val channelId = if (isMessage) CHANNEL_MESSAGES_ID else resolveChannelForType(type)
            val accentColor = resolveAccentColorForType(type)
            val smallIconRes = resolveSmallIconRes(appCtx)
            val badgeBitmap = createCircularAvatarBitmap(
                label = resolveCategoryBadgeText(type),
                seed = notifId.toLong(),
                explicitBgColor = accentColor
            )

            val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                Notification.Builder(appCtx, channelId)
            } else {
                @Suppress("DEPRECATION")
                Notification.Builder(appCtx)
                    .setPriority(Notification.PRIORITY_HIGH)
                    .setDefaults(Notification.DEFAULT_ALL)
            }

            val subLabel = when (type.trim().uppercase()) {
                "NEARBY_ROOM" -> "Nearby Room"
                "PROPERTY", "PROPERTY_WAITLIST", "OWNER_BROADCAST" -> "Listing Update"
                "BOOKING" -> "Booking"
                "PAYMENT" -> "Payment"
                "ORDER" -> "Order"
                "SECURITY" -> "Security"
                "SERVICE_REQUEST" -> "Service"
                else -> "Roomify"
            }

            val notification = builder
                .setSmallIcon(smallIconRes)
                .setLargeIcon(badgeBitmap)
                .setColor(accentColor)
                .setSubText(subLabel)
                .setContentTitle(title)
                .setContentText(body)
                .setNumber(effectiveBadge.coerceAtLeast(1))
                .setStyle(Notification.BigTextStyle().bigText(body).setSummaryText(subLabel))
                .setShowWhen(true)
                .setAutoCancel(true)
                .setGroup(GROUP_KEY_ALERTS)
                .setCategory(if (isMessage) Notification.CATEGORY_MESSAGE else Notification.CATEGORY_EVENT)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .apply {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        setBadgeIconType(Notification.BADGE_ICON_SMALL)
                    }
                    if (contentIntent != null) setContentIntent(contentIntent)
                }
                .build()

            manager.notify(notifId, notification)
        } catch (e: Throwable) {
            Log.w(TAG, "Unable to show Android notification: ${e.message}")
        }
    }

    private fun resolveSmallIconRes(ctx: Context): Int {
        val statIcon = ctx.resources.getIdentifier("ic_stat_roomify", "drawable", ctx.packageName)
        if (statIcon != 0) return statIcon
        val monoIcon = ctx.resources.getIdentifier("ic_launcher_monochrome", "drawable", ctx.packageName)
        if (monoIcon != 0) return monoIcon
        return android.R.drawable.ic_dialog_email
    }

    private fun createCircularAvatarBitmap(
        label: String,
        seed: Long,
        explicitBgColor: Int? = null
    ): Bitmap {
        val size = 128
        val bitmap = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)

        val palette = intArrayOf(
            Color.parseColor("#1A237E"),
            Color.parseColor("#0D9488"),
            Color.parseColor("#D97706"),
            Color.parseColor("#2563EB"),
            Color.parseColor("#7C3AED"),
            Color.parseColor("#059669")
        )
        val bgColor = explicitBgColor ?: palette[((seed.hashCode() and 0x7FFFFFFF) % palette.size)]

        val circlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = bgColor
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, circlePaint)

        val ringPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#55FFB300")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 2f, ringPaint)

        val parts = label.trim().split(Regex("\\s+")).filter { it.isNotBlank() }
        val initials = when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "R"
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textSize = if (initials.length > 1) 46f else 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }
        val bounds = Rect()
        textPaint.getTextBounds(initials, 0, initials.length, bounds)
        val textY = size / 2f - bounds.exactCenterY()
        canvas.drawText(initials, size / 2f, textY, textPaint)

        return bitmap
    }

    private fun playSubtleRingtone(ctx: Context) {
        try {
            val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
            RingtoneManager.getRingtone(ctx, uri)?.play()
        } catch (_: Throwable) {
        }
    }

    fun ensureNotificationChannels(ctx: Context) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = ctx.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
        val soundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
        val audioAttrs = AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

        fun buildChannel(id: String, name: String, desc: String, colorHex: String): NotificationChannel {
            return NotificationChannel(id, name, NotificationManager.IMPORTANCE_HIGH).apply {
                description = desc
                enableVibration(true)
                vibrationPattern = longArrayOf(0L, 180L, 100L, 180L)
                enableLights(true)
                lightColor = Color.parseColor(colorHex)
                lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                setShowBadge(true)
                setSound(soundUri, audioAttrs)
            }
        }

        manager.createNotificationChannels(
            listOf(
                buildChannel(
                    CHANNEL_MESSAGES_ID,
                    "Messages & Chats",
                    "Incoming chat messages from property owners, agents, and customers",
                    "#1A237E"
                ),
                buildChannel(
                    CHANNEL_BOOKINGS_ID,
                    "Bookings & Approvals",
                    "Booking requests, acceptances, cancellations, and service updates",
                    "#D97706"
                ),
                buildChannel(
                    CHANNEL_NEARBY_ROOMS_ID,
                    "Nearby Rooms & Listings",
                    "New rooms posted nearby, property verifications, and availability alerts",
                    "#059669"
                ),
                buildChannel(
                    CHANNEL_PAYMENTS_ID,
                    "Payments & Orders",
                    "Payment confirmations, escrow releases, and marketplace order updates",
                    "#0D9488"
                ),
                buildChannel(
                    CHANNEL_ACCOUNT_ID,
                    "Account & Security",
                    "Account verification, welcome messages, sign-in alerts, and security updates",
                    "#1A237E"
                )
            )
        )
    }
}
