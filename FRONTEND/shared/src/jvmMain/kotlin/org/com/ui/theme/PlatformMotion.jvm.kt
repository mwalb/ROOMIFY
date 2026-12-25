package org.com.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember

@Composable
actual fun rememberPrefersReducedMotion(): Boolean {
    return remember {
        runCatching {
            System.getProperty("roomify.reducedMotion")?.toBoolean()
                ?: System.getenv("ROOMIFY_REDUCED_MOTION")?.toBoolean()
                ?: false
        }.getOrDefault(false)
    }
}

@Composable
actual fun rememberLightHaptic(): () -> Unit = remember { {} }
