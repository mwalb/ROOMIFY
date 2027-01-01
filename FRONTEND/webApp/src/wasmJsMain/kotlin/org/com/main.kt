package org.com

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import kotlinx.browser.window
import org.com.network.RoomifyHotReloadBus
import org.com.ui.components.RoomifyImageReloadBus
import org.com.util.PlatformNotifier

@OptIn(ExperimentalComposeUiApi::class)
fun main() {

    println("Roomify: Kotlin/Wasm main() started")

    // Automatically reload stale data & failed images silently when browser connectivity
    // or tab focus recovers (matches Android MainActivity.onStart hot-reload behavior)
    window.addEventListener("online") { _ ->
        println("Roomify: Network online detected -> triggering silent hot reload & photo reload")
        RoomifyImageReloadBus.triggerReloadAll()
        RoomifyHotReloadBus.notifyForeground()
    }
    window.addEventListener("focus") { _ ->
        RoomifyHotReloadBus.notifyForeground()
    }
    document.addEventListener("visibilitychange") { _ ->
        if (!PlatformNotifier.isAppInBackground()) {
            RoomifyHotReloadBus.notifyForeground()
        }
    }

    val composeTarget =
        document.getElementById("ComposeTarget")
            ?: error(
                "Roomify: ComposeTarget not found"
            )

    println(
        "Roomify: Mounting Compose application..."
    )

    ComposeViewport(
        content = {
            App()
        }
    )

    println(
        "Roomify: Compose application mounted"
    )
}