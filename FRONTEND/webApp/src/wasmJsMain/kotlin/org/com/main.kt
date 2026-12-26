package org.com

import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.window.ComposeViewport
import kotlinx.browser.document
import kotlinx.browser.window
import org.com.ui.components.RoomifyImageReloadBus

@OptIn(ExperimentalComposeUiApi::class)
fun main() {

    println("Roomify: Kotlin/Wasm main() started")

    // Automatically reload any failed images when browser connectivity recovers
    // (e.g., after net::ERR_NETWORK_CHANGED or offline/online switch)
    window.addEventListener("online") { _ ->
        println("Roomify: Network online detected -> triggering photo reload")
        RoomifyImageReloadBus.triggerReloadAll()
    }
    window.addEventListener("focus") { _ ->
        RoomifyImageReloadBus.triggerReloadAll()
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