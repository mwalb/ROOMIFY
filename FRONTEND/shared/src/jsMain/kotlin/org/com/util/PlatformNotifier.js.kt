package org.com.util

actual object PlatformNotifier {
    actual fun requestPermissionIfNeeded() {
        try {
            js(
                """
                (function() {
                  if (typeof window === 'undefined' || !('Notification' in window)) return;
                  if (Notification.permission === 'default') {
                    var ask = function() {
                      try { Notification.requestPermission(); } catch (_) {}
                      window.removeEventListener('pointerdown', ask);
                      window.removeEventListener('keydown', ask);
                    };
                    window.addEventListener('pointerdown', ask, { once: true });
                    window.addEventListener('keydown', ask, { once: true });
                  }
                })()
                """
            )
        } catch (_: Throwable) {
        }
    }

    actual fun notifyIncoming(
        title: String,
        body: String,
        tag: String,
        isMessage: Boolean
    ) {
        try {
            val notifyFn: dynamic = js(
                """
                (function(t, b, tg) {
                  try {
                    if ('Notification' in window && Notification.permission === 'granted') {
                      var n = new Notification(t, { body: b, icon: 'roomify-logo.svg', tag: tg });
                      n.onclick = function() { try { window.focus(); } catch (_) {} n.close(); };
                    }
                  } catch (_) {}
                })
                """
            )
            notifyFn(title, body, tag)
        } catch (_: Throwable) {
        }
    }

    actual fun notifyIncomingChat(
        senderId: Long,
        senderName: String,
        message: String,
        roomId: Long,
        roomTitle: String?,
        timestampMs: Long
    ) {
        val label = if (!roomTitle.isNullOrBlank()) "$senderName · $roomTitle" else senderName
        notifyIncoming(title = label, body = message, tag = "roomify_chat_$senderId", isMessage = true)
    }

    actual fun onAuthenticatedUserChanged(userId: Long?, userName: String?) {}

    actual fun updateUnreadBadgeCount(unreadCount: Int) {
        NotificationBadgeBus.update(unreadCount)
        try {
            val setTitle: dynamic = js(
                "(function(c) { if (typeof document !== 'undefined') document.title = c > 0 ? ('(' + c + ') New Message · Roomify') : 'Roomify'; })"
            )
            setTitle(unreadCount)
        } catch (_: Throwable) {
        }
    }

    actual fun isAppInBackground(): Boolean {
        return try {
            (js("typeof document !== 'undefined' && Boolean(document.hidden)") as? Boolean) ?: false
        } catch (_: Throwable) {
            false
        }
    }
}
