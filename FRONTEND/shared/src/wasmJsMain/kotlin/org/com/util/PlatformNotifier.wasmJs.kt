package org.com.util

import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    () => {
      if (typeof window === 'undefined' || !('Notification' in window)) return;
      if (Notification.permission === 'default') {
        const ask = () => {
          try { Notification.requestPermission().catch(() => {}); } catch (_) {}
          window.removeEventListener('pointerdown', ask);
          window.removeEventListener('keydown', ask);
        };
        window.addEventListener('pointerdown', ask, { once: true });
        window.addEventListener('keydown', ask, { once: true });
      }
    }
    """
)
private external fun jsRequestNotificationPermission()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (title, body, tag) => {
      try {
        const AudioCtx = window.AudioContext || window.webkitAudioContext;
        if (AudioCtx) {
          const ctx = new AudioCtx();
          const now = ctx.currentTime;
          const playTone = (freq, start, dur) => {
            const osc = ctx.createOscillator();
            const gain = ctx.createGain();
            osc.type = 'sine';
            osc.frequency.setValueAtTime(freq, start);
            gain.gain.setValueAtTime(0.0001, start);
            gain.gain.exponentialRampToValueAtTime(0.12, start + 0.02);
            gain.gain.exponentialRampToValueAtTime(0.0001, start + dur);
            osc.connect(gain);
            gain.connect(ctx.destination);
            osc.start(start);
            osc.stop(start + dur);
          };
          playTone(880, now, 0.14);
          playTone(1174.66, now + 0.11, 0.18);
          setTimeout(() => { try { ctx.close(); } catch (_) {} }, 500);
        }
      } catch (_) {}

      try {
        if ('Notification' in window && Notification.permission === 'granted') {
          const notif = new Notification(title, {
            body: body,
            icon: 'roomify-logo.svg',
            badge: 'roomify-logo.svg',
            tag: tag,
            renotify: true
          });
          notif.onclick = () => {
            try { window.focus(); } catch (_) {}
            notif.close();
          };
        }
      } catch (_) {}
    }
    """
)
private external fun jsNotifyIncoming(title: String, body: String, tag: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (count) => {
      if (typeof document === 'undefined') return;
      document.title = count > 0 ? ('(' + count + ') New Message · Roomify') : 'Roomify';
    }
    """
)
private external fun jsUpdateDocumentTitle(count: Int)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => typeof document !== 'undefined' && Boolean(document.hidden)")
private external fun jsIsDocumentHidden(): Boolean

actual object PlatformNotifier {
    actual fun requestPermissionIfNeeded() {
        try {
            jsRequestNotificationPermission()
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
            jsNotifyIncoming(title, body, tag)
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
        notifyIncoming(
            title = label,
            body = message,
            tag = "roomify_chat_$senderId",
            isMessage = true
        )
    }

    actual fun onAuthenticatedUserChanged(userId: Long?, userName: String?) {
        // Browser Notification API does not require an Android FCM device token
    }

    actual fun updateUnreadBadgeCount(unreadCount: Int) {
        NotificationBadgeBus.update(unreadCount)
        try {
            jsUpdateDocumentTitle(unreadCount)
        } catch (_: Throwable) {
        }
    }

    actual fun isAppInBackground(): Boolean {
        return try {
            jsIsDocumentHidden()
        } catch (_: Throwable) {
            false
        }
    }
}
