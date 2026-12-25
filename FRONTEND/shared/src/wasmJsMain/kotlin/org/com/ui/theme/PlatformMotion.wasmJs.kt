package org.com.ui.theme

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { try { return !!(window.matchMedia && window.matchMedia('(prefers-reduced-motion: reduce)').matches); } catch (e) { return false; } }")
private external fun jsPrefersReducedMotion(): Boolean

@Composable
actual fun rememberPrefersReducedMotion(): Boolean {
    return remember {
        runCatching { jsPrefersReducedMotion() }.getOrDefault(false)
    }
}

@Composable
actual fun rememberLightHaptic(): () -> Unit = remember { {} }
