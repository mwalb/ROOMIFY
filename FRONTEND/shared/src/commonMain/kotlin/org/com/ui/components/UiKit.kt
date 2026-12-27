package org.com.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BrokenImage
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.UnfoldMore
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch
import org.com.i18n.LocalRoomifyStrings
import org.com.network.ApiClient
import org.com.ui.theme.LocalReducedMotion
import org.com.ui.theme.RoomifyColors
import org.com.ui.theme.RoomifyMotion
import org.com.ui.theme.pressScale
import org.com.ui.theme.rememberLightHaptic
import kotlin.math.roundToInt

/* ============================================================
   SHIMMER / SKELETON LOADERS
   ============================================================ */

/** Animated shimmer background used for skeleton placeholders. */
fun Modifier.shimmer(): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        return@composed background(RoomifyColors.Skeleton)
    }
    val transition = rememberInfiniteTransition(label = "shimmer")
    val xState = transition.animateFloat(
        initialValue = -400f,
        targetValue = 1400f,
        animationSpec = infiniteRepeatable(tween(1200, easing = LinearEasing), RepeatMode.Restart),
        label = "shimmerX"
    )
    drawBehind {
        val x = xState.value
        drawRect(
            brush = Brush.linearGradient(
                colors = listOf(
                    RoomifyColors.Skeleton,
                    RoomifyColors.SkeletonHighlight,
                    RoomifyColors.Skeleton
                ),
                start = Offset(x, 0f),
                end = Offset(x + 400f, 0f)
            )
        )
    }
}

@Composable
fun SkeletonBox(modifier: Modifier = Modifier, cornerRadius: Int = 12) {
    Box(modifier.clip(RoundedCornerShape(cornerRadius.dp)).shimmer())
}

/** Placeholder that mimics a property card while rooms are loading. */
@Composable
fun SkeletonRoomCard(modifier: Modifier = Modifier) {
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            SkeletonBox(Modifier.fillMaxWidth().height(200.dp), cornerRadius = 0)
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SkeletonBox(Modifier.fillMaxWidth(0.6f).height(18.dp), 6)
                SkeletonBox(Modifier.fillMaxWidth(0.4f).height(12.dp), 6)
                Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    SkeletonBox(Modifier.width(70.dp).height(12.dp), 6)
                    SkeletonBox(Modifier.width(70.dp).height(12.dp), 6)
                }
            }
        }
    }
}

@Composable
fun SkeletonRoomList(count: Int = 3) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        repeat(count) { SkeletonRoomCard() }
    }
}

/* ============================================================
   EMPTY / ERROR STATES
   ============================================================ */

@Composable
fun EmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    modifier: Modifier = Modifier,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Column(
        modifier = modifier.fillMaxWidth().padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterVertically)
    ) {
        Box(
            modifier = Modifier
                .size(72.dp)
                .clip(CircleShape)
                .background(RoomifyColors.Primary.copy(alpha = 0.08f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(icon, contentDescription = null, tint = RoomifyColors.Primary, modifier = Modifier.size(34.dp))
        }
        Text(
            title,
            fontSize = 16.sp,
            fontWeight = FontWeight.Bold,
            color = RoomifyColors.TextStrong,
            textAlign = TextAlign.Center
        )
        if (subtitle != null) {
            Text(
                subtitle,
                fontSize = 13.sp,
                color = RoomifyColors.TextMuted,
                textAlign = TextAlign.Center
            )
        }
        if (actionLabel != null && onAction != null) {
            Spacer(Modifier.height(4.dp))
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = RoomifyColors.Primary)
            ) {
                Text(actionLabel, fontWeight = FontWeight.Bold)
            }
        }
    }
}

/* ============================================================
   IMAGES (shimmer, auto-retry on network hiccup, tap-to-reload)
   ============================================================ */

/**
 * Global signal bus allowing network-recovery listeners (e.g. browser "online" event)
 * and pull/refresh actions to automatically retry any currently failed RoomifyImage
 * instances without flickering images that have already loaded successfully.
 */
object RoomifyImageReloadBus {
    private val _epoch = MutableStateFlow(0L)
    val epoch: StateFlow<Long> = _epoch

    fun triggerReloadAll() {
        _epoch.value = _epoch.value + 1L
    }
}

/**
 * Top-level image resolution helper used across all UI components.
 * Resolves relative, media, data, and absolute image URLs safely.
 */
fun resolveImageUrl(rawUrl: String?): String? = ApiClient.resolveImageUrl(rawUrl)

private fun appendImageRetryParam(url: String, attempt: Int, epoch: Long): String {
    if (attempt <= 0) return url
    if (!url.startsWith("http://", ignoreCase = true) && !url.startsWith("https://", ignoreCase = true)) {
        return url
    }
    val separator = if ('?' in url) '&' else '?'
    return "$url${separator}_imgRetry=${attempt}_${epoch}"
}

@Composable
fun RoomifyImage(
    url: String?,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
    placeholderIcon: ImageVector = Icons.Default.BrokenImage,
    fallbackContent: (@Composable (onRetry: () -> Unit) -> Unit)? = null
) {
    val resolvedUrl = remember(url) { resolveImageUrl(url)?.trim() }
    if (resolvedUrl.isNullOrBlank()) {
        if (fallbackContent != null) {
            Box(modifier = modifier, contentAlignment = Alignment.Center) {
                fallbackContent {}
            }
        } else {
            Box(
                modifier = modifier.background(RoomifyColors.Skeleton),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    placeholderIcon,
                    contentDescription = contentDescription ?: "Image unavailable",
                    tint = RoomifyColors.TextMuted,
                    modifier = Modifier.size(28.dp)
                )
            }
        }
        return
    }

    val reducedMotion = LocalReducedMotion.current
    val fadeDuration = if (reducedMotion) RoomifyMotion.Fast else RoomifyMotion.Medium
    val globalEpoch by RoomifyImageReloadBus.epoch.collectAsState()

    val maxAutoRetries = 3
    var autoRetryCount by remember(resolvedUrl) { mutableIntStateOf(0) }
    var manualRetryCount by remember(resolvedUrl) { mutableIntStateOf(0) }
    var failedAtAttempt by remember(resolvedUrl) { mutableIntStateOf(-1) }
    var lastHandledEpoch by remember(resolvedUrl) { mutableStateOf(globalEpoch) }

    val totalAttempt = autoRetryCount + manualRetryCount
    val effectiveUrl = remember(resolvedUrl, totalAttempt, globalEpoch) {
        appendImageRetryParam(resolvedUrl, totalAttempt, globalEpoch)
    }

    // If a global reload signal arrives while this image is stuck in failure state,
    // automatically reset retries and fetch it again.
    LaunchedEffect(globalEpoch) {
        if (globalEpoch != lastHandledEpoch) {
            lastHandledEpoch = globalEpoch
            if (failedAtAttempt == totalAttempt) {
                autoRetryCount = 0
                manualRetryCount += 1
            }
        }
    }

    key(effectiveUrl) {
        KamelImage(
            resource = { asyncPainterResource(effectiveUrl) },
            contentDescription = contentDescription,
            modifier = modifier,
            contentScale = contentScale,
            animationSpec = RoomifyMotion.fadeSpec(fadeDuration),
            onLoading = { Box(Modifier.fillMaxSize().shimmer()) },
            onFailure = { exception ->
                println("RoomifyImage failed ($effectiveUrl): ${exception.message}")
                if (autoRetryCount < maxAutoRetries) {
                    // Self-heal transient failures (e.g. net::ERR_NETWORK_CHANGED, slow network, cold start)
                    LaunchedEffect(effectiveUrl) {
                        val backoffMs = when (autoRetryCount) {
                            0 -> 1200L
                            1 -> 2500L
                            else -> 4500L
                        }
                        delay(backoffMs)
                        autoRetryCount += 1
                    }
                    Box(Modifier.fillMaxSize().shimmer())
                } else {
                    LaunchedEffect(effectiveUrl) {
                        failedAtAttempt = totalAttempt
                    }
                    val triggerManualRetry = {
                        failedAtAttempt = -1
                        autoRetryCount = 0
                        manualRetryCount += 1
                    }
                    if (fallbackContent != null) {
                        Box(
                            modifier = Modifier.fillMaxSize().clickable { triggerManualRetry() },
                            contentAlignment = Alignment.Center
                        ) {
                            fallbackContent(triggerManualRetry)
                        }
                    } else {
                        BoxWithConstraints(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(RoomifyColors.Skeleton)
                                .clickable { triggerManualRetry() },
                            contentAlignment = Alignment.Center
                        ) {
                            val isCompactBox = maxWidth < 96.dp || maxHeight < 84.dp
                            if (isCompactBox) {
                                Icon(
                                    Icons.Default.Refresh,
                                    contentDescription = "Reload image",
                                    tint = RoomifyColors.Primary,
                                    modifier = Modifier.size(22.dp)
                                )
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.padding(8.dp)
                                ) {
                                    Surface(
                                        shape = CircleShape,
                                        color = Color.White.copy(alpha = 0.9f),
                                        shadowElevation = 2.dp
                                    ) {
                                        Icon(
                                            Icons.Default.Refresh,
                                            contentDescription = "Reload image",
                                            tint = RoomifyColors.Primary,
                                            modifier = Modifier.padding(8.dp).size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.height(6.dp))
                                    Text(
                                        text = "Tap to reload",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = RoomifyColors.TextSecondary,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
            }
        )
    }
}

/* ============================================================
   BEFORE / AFTER COMPARISON SLIDER
   ============================================================ */

@Composable
fun BeforeAfterSlider(
    beforeUrl: String,
    afterUrl: String,
    modifier: Modifier = Modifier
) {
    var fraction by remember { mutableStateOf(0.5f) }

    BoxWithConstraints(
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .background(RoomifyColors.Skeleton)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    fraction = (offset.x / size.width).coerceIn(0f, 1f)
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    fraction = (change.position.x / size.width).coerceIn(0f, 1f)
                }
            }
    ) {
        val handleX = maxWidth * fraction

        // AFTER (full width, underneath)
        RoomifyImage(
            url = afterUrl,
            contentDescription = "After",
            modifier = Modifier.fillMaxSize(),
            contentScale = ContentScale.Crop
        )

        // BEFORE (clipped to the left of the handle)
        Box(
            Modifier
                .fillMaxSize()
                .drawWithContent {
                    clipRect(right = size.width * fraction) {
                        this@drawWithContent.drawContent()
                    }
                }
        ) {
            RoomifyImage(
                url = beforeUrl,
                contentDescription = "Before",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        }

        // Divider line + knob
        Box(
            Modifier
                .offset(x = handleX - 1.dp)
                .width(2.dp)
                .fillMaxSize()
                .background(Color.White)
        )
        Surface(
            modifier = Modifier
                .align(Alignment.CenterStart)
                .offset(x = handleX - 20.dp)
                .size(40.dp),
            shape = CircleShape,
            color = Color.White,
            shadowElevation = 6.dp,
            border = BorderStroke(1.dp, RoomifyColors.Primary.copy(alpha = 0.2f))
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    Icons.Default.UnfoldMore,
                    contentDescription = "Drag to compare",
                    tint = RoomifyColors.Primary,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // Labels
        LabelChip("BEFORE", Modifier.align(Alignment.TopStart).padding(12.dp))
        LabelChip("AFTER", Modifier.align(Alignment.TopEnd).padding(12.dp))
    }
}

@Composable
private fun LabelChip(text: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.Black.copy(alpha = 0.55f),
        shape = RoundedCornerShape(50)
    ) {
        Text(
            text,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

/* ============================================================
   BRAND AMBIENT BACKGROUND & MOTION MODIFIERS
   ============================================================ */

/**
 * Applies the signature Roomify soft indigo-pearl gradient background with
 * gently breathing ambient light orbs in the corners so every screen feels
 * alive while keeping cards crisp and readable.
 */
fun Modifier.roomifyAmbientBackground(): Modifier = composed {
    val reducedMotion = LocalReducedMotion.current
    if (reducedMotion) {
        return@composed this.background(RoomifyColors.PageBackgroundBrush)
    }
    val transition = rememberInfiniteTransition(label = "ambientBg")
    val driftState = transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 7000, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "ambientDrift"
    )
    this
        .background(RoomifyColors.PageBackgroundBrush)
        .drawWithContent {
            val drift = driftState.value
            val topGlowCenter = Offset(
                x = size.width * (0.85f - 0.08f * drift),
                y = size.height * (0.10f + 0.05f * drift)
            )
            val bottomGlowCenter = Offset(
                x = size.width * (0.12f + 0.08f * drift),
                y = size.height * (0.88f - 0.05f * drift)
            )
            val radius = size.minDimension * 0.65f.coerceAtLeast(1f)
            if (radius > 10f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(RoomifyColors.AmbientGlowIndigo, Color.Transparent),
                        center = topGlowCenter,
                        radius = radius
                    ),
                    radius = radius,
                    center = topGlowCenter
                )
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(RoomifyColors.AmbientGlowAmber, Color.Transparent),
                        center = bottomGlowCenter,
                        radius = radius * 0.85f
                    ),
                    radius = radius * 0.85f,
                    center = bottomGlowCenter
                )
            }
            drawContent()
        }
}

/**
 * Smooth entrance fade + slight upward slide rendered via graphicsLayer when a composable
 * first enters composition. Degrades to a short fade under reduced motion.
 */
@Composable
fun AnimatedEntrance(
    delayMillis: Int = 0,
    modifier: Modifier = Modifier,
    index: Int? = null,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    val resolvedDelay = index?.let { RoomifyMotion.staggerDelay(it) } ?: delayMillis
    val slidePx = with(LocalDensity.current) { 16.dp.toPx() }
    val alphaAnim = remember { Animatable(0f) }
    val offsetYAnim = remember { Animatable(if (reducedMotion) 0f else slidePx) }

    LaunchedEffect(Unit) {
        if (resolvedDelay > 0 && !reducedMotion) {
            delay(resolvedDelay.toLong())
        }
        val duration = if (reducedMotion) RoomifyMotion.Fast else RoomifyMotion.Medium
        launch {
            alphaAnim.animateTo(1f, RoomifyMotion.fadeSpec(duration))
        }
        if (!reducedMotion) {
            launch {
                offsetYAnim.animateTo(0f, RoomifyMotion.fadeSpec(duration))
            }
        } else {
            offsetYAnim.snapTo(0f)
        }
    }

    Box(
        modifier = modifier.graphicsLayer {
            alpha = alphaAnim.value
            translationY = offsetYAnim.value
        }
    ) {
        content()
    }
}

/** Crossfades smoothly between a skeleton placeholder and loaded content instead of a hard swap. */
@Composable
fun SkeletonCrossfade(
    isLoading: Boolean,
    modifier: Modifier = Modifier,
    skeleton: @Composable () -> Unit,
    content: @Composable () -> Unit
) {
    val reducedMotion = LocalReducedMotion.current
    Crossfade(
        targetState = isLoading,
        animationSpec = RoomifyMotion.fadeSpec(
            if (reducedMotion) RoomifyMotion.Fast else RoomifyMotion.Medium
        ),
        modifier = modifier,
        label = "skeletonCrossfade"
    ) { loading ->
        if (loading) skeleton() else content()
    }
}

/**
 * Animated status/feedback banner that slides in from top or bottom and optionally
 * auto-dismisses after [autoDismissMillis]. Honors reduced motion.
 */
@Composable
fun AnimatedStatusBanner(
    message: String?,
    isError: Boolean = false,
    modifier: Modifier = Modifier,
    fromTop: Boolean = true,
    autoDismissMillis: Long = 3500L,
    onDismiss: (() -> Unit)? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val strings = LocalRoomifyStrings.current
    val visible = !message.isNullOrBlank()

    LaunchedEffect(message, autoDismissMillis) {
        if (visible && autoDismissMillis > 0L && onDismiss != null) {
            delay(autoDismissMillis)
            onDismiss()
        }
    }

    val enterSpec = if (reducedMotion) {
        fadeIn(RoomifyMotion.fadeSpec(RoomifyMotion.Fast))
    } else {
        fadeIn(RoomifyMotion.fadeSpec(RoomifyMotion.Medium)) +
            slideInVertically(RoomifyMotion.slideOffsetSpec(RoomifyMotion.Medium)) { fullHeight ->
                if (fromTop) -fullHeight else fullHeight
            }
    }
    val exitSpec = if (reducedMotion) {
        fadeOut(RoomifyMotion.fadeSpec(RoomifyMotion.Fast))
    } else {
        fadeOut(RoomifyMotion.fadeSpec(RoomifyMotion.Fast)) +
            slideOutVertically(RoomifyMotion.slideOffsetSpec(RoomifyMotion.Fast)) { fullHeight ->
                if (fromTop) -fullHeight else fullHeight
            }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = modifier,
        enter = enterSpec,
        exit = exitSpec
    ) {
        val containerColor = if (isError) Color(0xFFFEF2F2) else Color(0xFFECFDF5)
        val accentColor = if (isError) RoomifyColors.Error else RoomifyColors.Success
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = containerColor,
            border = BorderStroke(1.dp, accentColor.copy(alpha = 0.25f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isError) Icons.Default.ErrorOutline else Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = accentColor,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = message.orEmpty(),
                    color = accentColor,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    modifier = Modifier.weight(1f)
                )
                if (onDismiss != null) {
                    IconButton(
                        onClick = onDismiss,
                        modifier = Modifier.size(28.dp).pressScale()
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = strings.dismissLabel,
                            tint = accentColor,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }
    }
}

/**
 * Favourite heart toggle with spring pop animation, smooth color change, accessible
 * content description, and Android-only light haptic feedback.
 */
@Composable
fun AnimatedFavouriteHeart(
    isFavourite: Boolean,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
    activeTint: Color = Color(0xFFEF4444),
    inactiveTint: Color = Color(0xFF64748B),
    iconSize: Dp = 22.dp,
    containerColor: Color? = null
) {
    val reducedMotion = LocalReducedMotion.current
    val strings = LocalRoomifyStrings.current
    val lightHaptic = rememberLightHaptic()
    val scaleAnim = remember { Animatable(1f) }
    var initialized by remember { mutableStateOf(false) }

    val tint by animateColorAsState(
        targetValue = if (isFavourite) activeTint else inactiveTint,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Fast),
        label = "heartTint"
    )

    LaunchedEffect(isFavourite) {
        if (!initialized) {
            initialized = true
            return@LaunchedEffect
        }
        if (!reducedMotion && isFavourite) {
            scaleAnim.snapTo(1f)
            scaleAnim.animateTo(1.28f, tween(RoomifyMotion.Fast / 2, easing = RoomifyMotion.StandardEasing))
            scaleAnim.animateTo(1f, RoomifyMotion.bounceSpring())
        } else {
            scaleAnim.snapTo(1f)
        }
    }

    val iconContent: @Composable () -> Unit = {
        Icon(
            imageVector = if (isFavourite) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
            contentDescription = if (isFavourite) strings.unsave else strings.save,
            tint = tint,
            modifier = Modifier
                .size(iconSize)
                .graphicsLayer {
                    val s = scaleAnim.value
                    scaleX = s
                    scaleY = s
                }
        )
    }

    if (containerColor != null) {
        Box(
            modifier = modifier
                .clip(CircleShape)
                .background(containerColor)
                .pressScale()
                .clickable {
                    lightHaptic()
                    onToggle()
                }
                .padding(8.dp),
            contentAlignment = Alignment.Center
        ) {
            iconContent()
        }
    } else {
        IconButton(
            onClick = {
                lightHaptic()
                onToggle()
            },
            modifier = modifier.pressScale()
        ) {
            iconContent()
        }
    }
}

/**
 * Counts up smoothly on first display / value change for dashboard KPI stats.
 * Displays immediately under reduced motion.
 */
@Composable
fun AnimatedCounterText(
    targetValue: Int,
    modifier: Modifier = Modifier,
    color: Color = RoomifyColors.TextStrong,
    fontSize: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    formatter: (Int) -> String = { it.toString() }
) {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember { Animatable(if (reducedMotion) targetValue.toFloat() else 0f) }

    LaunchedEffect(targetValue, reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(targetValue.toFloat())
        } else {
            anim.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Slow)
            )
        }
    }

    Text(
        text = formatter(anim.value.roundToInt()),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight
    )
}

@Composable
fun AnimatedCounterText(
    targetValue: Long,
    modifier: Modifier = Modifier,
    color: Color = RoomifyColors.TextStrong,
    fontSize: TextUnit = 22.sp,
    fontWeight: FontWeight = FontWeight.ExtraBold,
    formatter: (Long) -> String = { it.toString() }
) {
    val reducedMotion = LocalReducedMotion.current
    val anim = remember { Animatable(if (reducedMotion) targetValue.toFloat() else 0f) }

    LaunchedEffect(targetValue, reducedMotion) {
        if (reducedMotion) {
            anim.snapTo(targetValue.toFloat())
        } else {
            anim.animateTo(
                targetValue = targetValue.toFloat(),
                animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Slow)
            )
        }
    }

    Text(
        text = formatter(anim.value.toLong()),
        modifier = modifier,
        color = color,
        fontSize = fontSize,
        fontWeight = fontWeight
    )
}

/* ============================================================
   AMENITY PILLS & BADGES (CLEAN UN-CHECKED TAGS)
   ============================================================ */

/**
 * Normalizes amenity text by stripping decorative checkmarks, checkmark icons,
 * and leading symbols without modifying actual amenity names or numbers.
 */
fun sanitizeAmenityLabel(label: String?): String {
    if (label.isNullOrBlank()) return ""
    return label.replace(Regex("^[✓✔\u2713\u2714\\[\\]\\*\\-\\+xX]+\\s*"), "").trim()
}

/**
 * Standardized un-checked amenity pill component adhering to Roomify design system.
 */
@Composable
fun AmenityPill(
    label: String,
    modifier: Modifier = Modifier,
    backgroundColor: Color = Color(0xFFF1F5F9),
    textColor: Color = Color(0xFF0F172A),
    borderColor: Color = Color(0xFFE2E8F0)
) {
    val cleanText = sanitizeAmenityLabel(label)
    if (cleanText.isBlank()) return

    Surface(
        modifier = modifier,
        color = backgroundColor,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, borderColor)
    ) {
        Text(
            text = cleanText,
            fontSize = 12.sp,
            fontWeight = FontWeight.SemiBold,
            color = textColor,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
        )
    }
}


