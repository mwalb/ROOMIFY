package org.com.auth

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

private fun requestGoogleIdTokenJs(onResult: (String?) -> Unit) {
    val launch: (dynamic) -> Unit = js(
        """
        function(onResult) {
          var meta = document.querySelector('meta[name="google-signin-client_id"]');
          var clientId = meta ? meta.content : null;
          if (!clientId || clientId.indexOf('YOUR_') === 0) {
            console.error('Roomify Google Sign-In requires a configured web client ID.');
            onResult(null);
            return;
          }

          var settled = false;
          var removeOverlay = function() {
            var existing = document.getElementById('roomify-google-fallback-overlay');
            if (existing) existing.remove();
          };
          var finish = function(token) {
            if (settled) return;
            settled = true;
            removeOverlay();
            onResult(token);
          };

          var showInteractiveButtonFallback = function() {
            removeOverlay();
            var overlay = document.createElement('div');
            overlay.id = 'roomify-google-fallback-overlay';
            overlay.style.cssText = 'position:fixed;inset:0;background:rgba(15,23,42,0.55);display:flex;align-items:center;justify-content:center;z-index:999999;padding:16px;';

            var card = document.createElement('div');
            card.style.cssText = 'background:#fff;border-radius:18px;padding:24px;max-width:340px;width:100%;box-shadow:0 20px 45px rgba(0,0,0,0.25);display:flex;flex-direction:column;align-items:center;gap:14px;font-family:system-ui,-apple-system,sans-serif;text-align:center;';

            var badge = document.createElement('div');
            badge.innerHTML = '<svg width="32" height="32" viewBox="0 0 24 24" xmlns="http://www.w3.org/2000/svg"><path fill="#4285F4" d="M23.745 12.27c0-.7-.06-1.4-.19-2.07H12v4.51h6.6c-.29 1.52-1.14 2.8-2.4 3.65v3.03h3.88c2.27-2.09 3.66-5.17 3.66-9.12z"/><path fill="#34A853" d="M12 24c3.24 0 5.95-1.08 7.93-2.91l-3.88-3.03c-1.08.72-2.45 1.16-4.05 1.16-3.12 0-5.77-2.1-6.72-4.93H1.25v3.13C3.26 21.36 7.33 24 12 24z"/><path fill="#FBBC05" d="M5.28 14.29c-.25-.72-.38-1.49-.38-2.29s.14-1.57.38-2.29V6.57H1.25C.45 8.16 0 9.99 0 12s.45 3.84 1.25 5.43l4.03-3.14z"/><path fill="#EA4335" d="M12 4.75c1.77 0 3.35.61 4.6 1.8l3.42-3.42C17.95 1.19 15.24 0 12 0 7.33 0 3.26 2.64 1.25 6.57l4.03 3.14c.95-2.83 3.6-4.96 6.72-4.96z"/></svg>';
            badge.style.cssText = 'width:52px;height:52px;border-radius:50%;background:#f8fafc;border:1px solid #e2e8f0;display:flex;align-items:center;justify-content:center;';

            var title = document.createElement('div');
            title.textContent = 'Continue with Google';
            title.style.cssText = 'font-size:17px;font-weight:700;color:#0f172a;';

            var btnSlot = document.createElement('div');
            btnSlot.style.cssText = 'min-height:44px;display:flex;align-items:center;justify-content:center;';

            var cancelBtn = document.createElement('button');
            cancelBtn.type = 'button';
            cancelBtn.textContent = 'Cancel';
            cancelBtn.style.cssText = 'margin-top:4px;padding:8px 18px;border-radius:10px;border:1px solid #cbd5e1;background:#fff;color:#475569;font-size:13px;font-weight:600;cursor:pointer;';
            cancelBtn.onclick = function() { finish(null); };

            overlay.onclick = function(ev) {
              if (ev.target === overlay) finish(null);
            };

            card.appendChild(badge);
            card.appendChild(title);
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

          var triggerPrompt = function() {
            if (!window.google || !window.google.accounts || !window.google.accounts.id) {
              console.error('Google Identity Services did not initialize.');
              finish(null);
              return;
            }
            try {
              window.google.accounts.id.initialize({
                client_id: clientId,
                callback: function(response) {
                  if (response && response.credential) {
                    finish(response.credential);
                  } else {
                    finish(null);
                  }
                },
                auto_select: false,
                cancel_on_tap_outside: true
              });

              window.google.accounts.id.prompt(function(notification) {
                if (settled) return;
                if (notification.isNotDisplayed() || notification.isSkippedMoment()) {
                  showInteractiveButtonFallback();
                } else if (notification.isDismissedMoment && notification.isDismissedMoment()) {
                  var reason = notification.getDismissedReason ? notification.getDismissedReason() : '';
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

          if (window.google && window.google.accounts && window.google.accounts.id) {
            triggerPrompt();
            return;
          }

          var script = document.getElementById('google-identity-services');
          if (!script) {
            script = document.createElement('script');
            script.id = 'google-identity-services';
            script.src = 'https://accounts.google.com/gsi/client';
            script.async = true;
            script.onerror = function() {
              console.error('Failed to load Google Identity Services');
              finish(null);
            };
            document.head.appendChild(script);
          }
          script.addEventListener('load', triggerPrompt, { once: true });
        }
        """
    )
    launch(onResult)
}

@Composable
actual fun rememberGoogleSignInLauncher(): GoogleSignInLauncher {
    return remember {
        GoogleSignInLauncher { onResult ->
            requestGoogleIdTokenJs(onResult)
        }
    }
}
