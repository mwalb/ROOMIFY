package org.com.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import platform.UIKit.UIAccessibilityIsReduceMotionEnabled

@Composable
actual fun rememberPrefersReducedMotion(): Boolean {
    return remember {
        runCatching { UIAccessibilityIsReduceMotionEnabled() }.getOrDefault(false)
    }
}

@Composable
actual fun rememberLightHaptic(): () -> Unit = remember { {} }
