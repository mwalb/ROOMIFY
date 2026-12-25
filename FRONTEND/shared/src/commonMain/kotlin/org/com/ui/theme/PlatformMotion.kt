package org.com.ui.theme

import androidx.compose.runtime.Composable

/**
 * Returns true when the platform user has requested reduced motion
 * (e.g. Android animator duration scale == 0, iOS Reduce Motion, or CSS prefers-reduced-motion).
 */
@Composable
expect fun rememberPrefersReducedMotion(): Boolean

/**
 * Returns a callback that triggers a light haptic tick on Android and is a no-op on other platforms.
 */
@Composable
expect fun rememberLightHaptic(): () -> Unit
