package org.com.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.window
import org.w3c.dom.events.Event
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(event) => (event && event.key) ? String(event.key) : ''")
private external fun getKeyboardEventKey(event: Event): String

@Composable
actual fun PlatformBackHandler(enabled: Boolean, onBack: () -> Unit) {
    val currentOnBack by rememberUpdatedState(onBack)

    DisposableEffect(enabled) {
        if (!enabled) {
            return@DisposableEffect onDispose {}
        }
        val keyListener: (Event) -> Unit = { event ->
            if (getKeyboardEventKey(event) == "Escape") {
                currentOnBack()
            }
        }
        window.addEventListener("keydown", keyListener)
        onDispose {
            window.removeEventListener("keydown", keyListener)
        }
    }
}
