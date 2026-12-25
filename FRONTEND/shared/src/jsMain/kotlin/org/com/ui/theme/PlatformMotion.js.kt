package org.com.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window

@Composable
actual fun rememberPrefersReducedMotion(): Boolean {
    return remember {
        runCatching {
            window.matchMedia("(prefers-reduced-motion: reduce)").matches
        }.getOrDefault(false)
    }
}

@Composable
actual fun rememberLightHaptic(): () -> Unit = remember { {} }
