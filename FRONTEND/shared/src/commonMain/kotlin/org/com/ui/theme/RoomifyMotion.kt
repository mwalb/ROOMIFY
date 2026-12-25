package org.com.ui.theme

import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Easing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp

/**
 * Shared motion tokens and reusable animation specs for ROOMIFY.
 * Every screen should reference these tokens instead of hardcoding tween durations.
 */
object RoomifyMotion {
    /** Press states, toggles, micro-feedback. */
    const val Fast = 150

    /** Cards, sheets, banners, image/skeleton crossfades. */
    const val Medium = 280

    /** Screen transitions, chart draw-ins, stat count-ups. */
    const val Slow = 400

    /** Per-item entrance stagger interval in ms. */
    const val StaggerStep = 40

    /** Maximum number of staggered items per screenful. */
    const val MaxStaggerItems = 8

    /** Minimum splash visibility so the Lottie animation does not flash. */
    const val SplashMinDurationMs = 1200L

    /** Standard slide distance for directional screen transitions. */
    val SlideDistance = 24.dp

    /** Standard easing for enter and exit transitions. */
    val StandardEasing: Easing = FastOutSlowInEasing

    fun staggerDelay(index: Int): Int = index.coerceIn(0, MaxStaggerItems) * StaggerStep

    fun <T> fadeSpec(
        durationMillis: Int = Medium,
        delayMillis: Int = 0
    ): TweenSpec<T> = tween(
        durationMillis = durationMillis,
        delayMillis = delayMillis,
        easing = StandardEasing
    )

    fun slideOffsetSpec(
        durationMillis: Int = Slow,
        delayMillis: Int = 0
    ): TweenSpec<IntOffset> = tween(
        durationMillis = durationMillis,
        delayMillis = delayMillis,
        easing = StandardEasing
    )

    fun pressSpring(): SpringSpec<Float> = spring(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium
    )

    fun bounceSpring(): SpringSpec<Float> = spring(
        dampingRatio = 0.55f,
        stiffness = Spring.StiffnessMedium
    )

    /** Forward navigation: fade + subtle slide in from the right. */
    fun forwardTransition(reducedMotion: Boolean, slideOffsetPx: Int): ContentTransform {
        if (reducedMotion) return crossfadeTransition(reducedMotion = true)
        return (fadeIn(fadeSpec(Slow)) + slideInHorizontally(slideOffsetSpec(Slow)) { slideOffsetPx })
            .togetherWith(
                fadeOut(fadeSpec(Medium)) + slideOutHorizontally(slideOffsetSpec(Medium)) { -slideOffsetPx / 2 }
            )
    }

    /** Back navigation: reverse of forward transition. */
    fun backwardTransition(reducedMotion: Boolean, slideOffsetPx: Int): ContentTransform {
        if (reducedMotion) return crossfadeTransition(reducedMotion = true)
        return (fadeIn(fadeSpec(Slow)) + slideInHorizontally(slideOffsetSpec(Slow)) { -slideOffsetPx })
            .togetherWith(
                fadeOut(fadeSpec(Medium)) + slideOutHorizontally(slideOffsetSpec(Medium)) { slideOffsetPx / 2 }
            )
    }

    /** Top-level tab / sidebar section switch: clean crossfade. */
    fun crossfadeTransition(
        reducedMotion: Boolean,
        durationMillis: Int = Medium
    ): ContentTransform {
        val duration = if (reducedMotion) Fast else durationMillis
        return fadeIn(fadeSpec(duration)).togetherWith(fadeOut(fadeSpec(duration)))
    }

    /** Auth screen navigation: fade + slight upward slide. */
    fun authTransition(reducedMotion: Boolean, slideOffsetPx: Int): ContentTransform {
        if (reducedMotion) return crossfadeTransition(reducedMotion = true)
        return (fadeIn(fadeSpec(Slow)) + slideInVertically(slideOffsetSpec(Slow)) { slideOffsetPx })
            .togetherWith(
                fadeOut(fadeSpec(Medium)) + slideOutVertically(slideOffsetSpec(Medium)) { -slideOffsetPx / 2 }
            )
    }
}

/** Provides the platform reduced-motion preference down the Compose tree. */
val LocalReducedMotion = staticCompositionLocalOf { false }

@Composable
fun ProvideRoomifyMotion(content: @Composable () -> Unit) {
    val reducedMotion = rememberPrefersReducedMotion()
    CompositionLocalProvider(LocalReducedMotion provides reducedMotion) {
        content()
    }
}

/**
 * Subtle tactile press scale (0.97f on press, springs back on release) applied via
 * graphicsLayer so parent composables do not recompose during press frames.
 * Preserves existing ripple and click behavior; automatically disabled under reduced motion.
 */
fun Modifier.pressScale(
    pressedScale: Float = 0.97f,
    enabled: Boolean = true,
    interactionSource: MutableInteractionSource? = null
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (!enabled || reducedMotion) return@composed this

    var pointerPressed by remember { mutableStateOf(false) }
    val sourcePressed by (interactionSource?.collectIsPressedAsState()
        ?: remember { mutableStateOf(false) })
    val isPressed = if (interactionSource != null) sourcePressed else pointerPressed

    val scaleState = animateFloatAsState(
        targetValue = if (isPressed) pressedScale else 1f,
        animationSpec = RoomifyMotion.pressSpring(),
        label = "pressScale"
    )

    val pointerModifier = if (interactionSource == null) {
        Modifier.pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                pointerPressed = true
                try {
                    waitForUpOrCancellation()
                } finally {
                    pointerPressed = false
                }
            }
        }
    } else {
        Modifier
    }

    this
        .then(pointerModifier)
        .graphicsLayer {
            val scale = scaleState.value
            scaleX = scale
            scaleY = scale
        }
}

/**
 * Plays a brief horizontal shake via graphicsLayer whenever [triggerKey] changes to a
 * non-empty / non-null / truthy error value. Skipped when reduced motion is enabled.
 */
fun Modifier.shakeOnError(
    triggerKey: Any?,
    enabled: Boolean = true
): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    val offsetX = remember { Animatable(0f) }

    LaunchedEffect(triggerKey, enabled, reducedMotion) {
        val hasError = when (triggerKey) {
            null -> false
            is Boolean -> triggerKey
            is String -> triggerKey.isNotBlank()
            is Int -> triggerKey != 0
            else -> true
        }
        if (hasError && enabled && !reducedMotion) {
            val keyframes = listOf(-10f, 10f, -7f, 7f, -3f, 0f)
            val stepMs = (RoomifyMotion.Medium / keyframes.size).coerceAtLeast(35)
            for (target in keyframes) {
                offsetX.animateTo(
                    targetValue = target,
                    animationSpec = tween(durationMillis = stepMs, easing = RoomifyMotion.StandardEasing)
                )
            }
        } else {
            offsetX.snapTo(0f)
        }
    }

    this.graphicsLayer {
        translationX = offsetX.value
    }
}
