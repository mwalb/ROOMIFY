package org.com.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    (onResult) => {
      const clientId = document.querySelector('meta[name="google-signin-client_id"]')?.content;
      if (!clientId || clientId.startsWith('YOUR_')) {
        console.error('Roomify Google Sign-In requires a configured web client ID.');
        onResult(null);
        return;
      }

      let settled = false;
      const removeOverlay = () => {
        const existing = document.getElementById('roomify-google-fallback-overlay');
        if (existing) existing.remove();
      };
      const finish = (token) => {
        if (settled) return;
        settled = true;
        removeOverlay();
        onResult(token);
      };

      const showInteractiveButtonFallback = () => {
        removeOverlay();
        const overlay = document.createElement('div');
        overlay.id = 'roomify-google-fallback-overlay';
        overlay.style.cssText = 'position:fixed;inset:0;background:rgba(15,23,42,0.55);display:flex;align-items:center;justify-content:center;z-index:999999;padding:16px;';

        const card = document.createElement('div');
        card.style.cssText = 'background:#fff;border-radius:18px;padding:24px;max-width:340px;width:100%;box-shadow:0 20px 45px rgba(0,0,0,0.25);display:flex;flex-direction:column;align-items:center;gap:14px;font-family:system-ui,-apple-system,sans-serif;text-align:center;';

        const title = document.createElement('div');
        title.textContent = 'Continue with Google';
        title.style.cssText = 'font-size:17px;font-weight:700;color:#0f172a;';

        const subtitle = document.createElement('div');
        subtitle.textContent = 'Click the Google button below to select your Google account.';
        subtitle.style.cssText = 'font-size:13px;color:#475569;line-height:1.4;';

        const btnSlot = document.createElement('div');
        btnSlot.style.cssText = 'min-height:44px;display:flex;align-items:center;justify-content:center;';

        const cancelBtn = document.createElement('button');
        cancelBtn.type = 'button';
        cancelBtn.textContent = 'Cancel';
        cancelBtn.style.cssText = 'margin-top:4px;padding:8px 18px;border-radius:10px;border:1px solid #cbd5e1;background:#fff;color:#475569;font-size:13px;font-weight:600;cursor:pointer;';
        cancelBtn.onclick = () => finish(null);

        overlay.onclick = (ev) => {
          if (ev.target === overlay) finish(null);
        };

        card.appendChild(title);
        card.appendChild(subtitle);
        card.appendChild(btnSlot);
        card.appendChild(cancelBtn);
        overlay.appendChild(card);
        document.body.appendChild(overlay);

        window.google.accounts.id.renderButton(btnSlot, {
          type: 'standard',
          theme: 'outline',
          size: 'large',
          text: 'continue_with',
          shape: 'rectangular',
          width: 260
        });
      };

      const triggerPrompt = () => {
        if (!window.google?.accounts?.id) {
          console.error('Google Identity Services did not initialize.');
          finish(null);
          return;
        }

        try {
          window.google.accounts.id.initialize({
            client_id: clientId,
            callback: (response) => {
              if (response && response.credential) {
                finish(response.credential);
              } else {
                finish(null);
              }
            },
            auto_select: false,
            cancel_on_tap_outside: true
          });

          window.google.accounts.id.prompt((notification) => {
            if (settled) return;
            if (notification.isNotDisplayed() || notification.isSkippedMoment()) {
              console.warn('Google OneTap dismissed/not displayed:', notification.getNotDisplayedReason?.() || notification.getSkippedReason?.());
              showInteractiveButtonFallback();
            } else if (notification.isDismissedMoment && notification.isDismissedMoment()) {
              const reason = notification.getDismissedReason?.();
              if (reason !== 'credential_returned') {
                finish(null);
              }
            }
          });
        } catch (e) {
          console.error('Google sign-in error:', e);
          finish(null);
        }
      };

      if (window.google?.accounts?.id) {
        triggerPrompt();
        return;
      }

      let script = document.getElementById('google-identity-services');
      if (!script) {
        script = document.createElement('script');
        script.id = 'google-identity-services';
        script.src = 'https://accounts.google.com/gsi/client';
        script.async = true;
        script.onerror = () => {
          console.error('Failed to load Google Identity Services');
          finish(null);
        };
        document.head.appendChild(script);
      }
      script.addEventListener('load', triggerPrompt, { once: true });
    }
    """
)
private external fun requestGoogleIdToken(onResult: (String?) -> Unit)

@Composable
actual fun rememberGoogleSignInLauncher(): GoogleSignInLauncher {
    return remember {
        GoogleSignInLauncher { onResult ->
            requestGoogleIdToken(onResult)
        }
    }
}
