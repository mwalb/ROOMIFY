package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Celebration
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.LocalFlorist
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlinx.datetime.Instant
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import org.com.currentTimeMillis
import org.com.model.PromoCampaign
import org.com.model.SeasonalTheme
import org.com.network.RoomifyApi
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

object SeasonalCalendarFallback {

    private data class AnnualHolidaySeed(
        val startMonth: Int,
        val startDay: Int,
        val endMonth: Int,
        val endDay: Int,
        val campaign: PromoCampaign
    )

    private val annualHolidays = listOf(
        AnnualHolidaySeed(
            startMonth = 12, startDay = 20, endMonth = 12, endDay = 26,
            campaign = PromoCampaign(
                id = -101L,
                title = "Merry Christmas & Home Deals",
                subtitle = "Celebrate the festive season with warm lighting, sofas, decor & cozy spaces across Tanzania.",
                badgeText = "CHRISTMAS SPECIAL",
                ctaLabel = "Explore Deals",
                targetRoute = "furniture_dashboard",
                targetCategory = "Samani",
                themeKey = "CHRISTMAS",
                primaryHex = "#14532D",
                accentHex = "#DC2626",
                placement = "ALL",
                recurrenceType = "ANNUAL_FIXED_DATE",
                startMonthDay = "12-20",
                endMonthDay = "12-26",
                priority = 100
            )
        ),
        AnnualHolidaySeed(
            startMonth = 12, startDay = 27, endMonth = 1, endDay = 5,
            campaign = PromoCampaign(
                id = -102L,
                title = "Happy New Year Fresh Spaces",
                subtitle = "Welcome the new year with verified rooms & fresh furniture setups ready for move-in.",
                badgeText = "NEW YEAR",
                ctaLabel = "Browse Spaces",
                targetRoute = "map",
                themeKey = "NEW_YEAR",
                primaryHex = "#1E1B4B",
                accentHex = "#F59E0B",
                placement = "ALL",
                recurrenceType = "ANNUAL_FIXED_DATE",
                startMonthDay = "12-27",
                endMonthDay = "01-05",
                priority = 95
            )
        ),
        AnnualHolidaySeed(
            startMonth = 2, startDay = 10, endMonth = 2, endDay = 15,
            campaign = PromoCampaign(
                id = -103L,
                title = "Cozy Living & Floral Gift Season",
                subtitle = "Refresh your home with flowers, indoor plants, lighting & soft decor.",
                badgeText = "SEASONAL PICK",
                ctaLabel = "Shop Decor",
                targetRoute = "furniture_dashboard",
                targetCategory = "Maua na Mimea",
                themeKey = "VALENTINE",
                primaryHex = "#881337",
                accentHex = "#FB7185",
                placement = "ALL",
                recurrenceType = "ANNUAL_FIXED_DATE",
                startMonthDay = "02-10",
                endMonthDay = "02-15",
                priority = 80
            )
        ),
        AnnualHolidaySeed(
            startMonth = 9, startDay = 15, endMonth = 10, endDay = 31,
            campaign = PromoCampaign(
                id = -104L,
                title = "Back-to-Campus Rooms & Study Desks",
                subtitle = "Moving near UDSM, ARU or UDOM? Explore student rooms, beds and study desks.",
                badgeText = "STUDENT INTAKE",
                ctaLabel = "Find Rooms",
                targetRoute = "map",
                targetCategory = "Makabati, Meza na Dawati",
                themeKey = "STUDENT_INTAKE",
                primaryHex = "#1A237E",
                accentHex = "#0EA5E9",
                placement = "ALL",
                recurrenceType = "ANNUAL_FIXED_DATE",
                startMonthDay = "09-15",
                endMonthDay = "10-31",
                priority = 85
            )
        ),
        AnnualHolidaySeed(
            startMonth = 11, startDay = 22, endMonth = 11, endDay = 30,
            campaign = PromoCampaign(
                id = -105L,
                title = "Black Friday Home & Furniture Week",
                subtitle = "Limited-time offers on sofas, beds, electronics and complete home bundles.",
                badgeText = "BLACK FRIDAY",
                ctaLabel = "View Offers",
                targetRoute = "furniture_dashboard",
                themeKey = "BLACK_FRIDAY",
                primaryHex = "#111827",
                accentHex = "#F59E0B",
                placement = "ALL",
                recurrenceType = "ANNUAL_FIXED_DATE",
                startMonthDay = "11-22",
                endMonthDay = "11-30",
                priority = 90
            )
        )
    )

    fun currentMonthAndDay(): Pair<Int, Int> {
        return try {
            val ldt = Instant.fromEpochMilliseconds(currentTimeMillis())
                .toLocalDateTime(TimeZone.currentSystemDefault())
            ldt.monthNumber to ldt.dayOfMonth
        } catch (_: Exception) {
            1 to 1
        }
    }

    fun getBuiltInCampaignForDate(month: Int, dayOfMonth: Int): PromoCampaign? {
        val currentCode = month * 100 + dayOfMonth
        return annualHolidays.firstOrNull { seed ->
            val startCode = seed.startMonth * 100 + seed.startDay
            val endCode = seed.endMonth * 100 + seed.endDay
            if (startCode <= endCode) {
                currentCode in startCode..endCode
            } else {
                currentCode >= startCode || currentCode <= endCode
            }
        }?.campaign
    }

    fun resolveEffectiveCampaign(
        remoteCampaigns: List<PromoCampaign>,
        placement: String,
        month: Int? = null,
        dayOfMonth: Int? = null
    ): PromoCampaign? {
        val matchingRemote = remoteCampaigns
            .filter { c ->
                c.active && (placement.equals("ALL", ignoreCase = true) ||
                        c.placement.equals("ALL", ignoreCase = true) ||
                        c.placement.equals(placement, ignoreCase = true))
            }
            .sortedWith(compareByDescending<PromoCampaign> { it.priority }.thenByDescending { it.id ?: 0L })
            .firstOrNull()

        if (matchingRemote != null) return matchingRemote

        val (resolvedMonth, resolvedDay) = if (month != null && dayOfMonth != null) {
            month to dayOfMonth
        } else {
            currentMonthAndDay()
        }
        return getBuiltInCampaignForDate(resolvedMonth, resolvedDay)
    }
}

@Composable
fun rememberActiveSeasonalCampaign(placement: String): PromoCampaign? {
    val fallback = remember(placement) {
        SeasonalCalendarFallback.resolveEffectiveCampaign(emptyList(), placement)
    }
    var effectiveCampaign by remember(placement) { mutableStateOf(fallback) }

    LaunchedEffect(placement) {
        val remote = try {
            withTimeoutOrNull(2500L) {
                val res = RoomifyApi.getActiveCampaigns(placement)
                if (res.success && res.data != null) res.data else emptyList()
            } ?: emptyList()
        } catch (_: Exception) {
            emptyList()
        }
        effectiveCampaign = SeasonalCalendarFallback.resolveEffectiveCampaign(remote, placement)
    }

    return effectiveCampaign
}

/* ============================================================
   ANIMATED SEASONAL RAINFALL (FLOWERS / SNOWFLAKES / PETALS)
   ============================================================ */

private data class RainfallParticle(
    val xFraction: Float,
    val yOffset: Float,
    val speedPerSec: Float,
    val radiusDp: Float,
    val swayAmplitudeDp: Float,
    val swayFrequency: Float,
    val swayPhase: Float,
    val rotationSpeedDeg: Float,
    val shapeKind: Int, // 0 = 5-petal flower, 1 = 6-point crystal/star, 2 = tilted petal, 3 = soft sparkle
    val colorIdx: Int,
    val alpha: Float
)

@Composable
fun SeasonalRainfallOverlay(
    theme: SeasonalTheme,
    modifier: Modifier = Modifier,
    particleCount: Int = 44,
    alphaMultiplier: Float = 1f,
    minRadiusDp: Float = 4.5f,
    maxRadiusDp: Float = 12.0f,
    flowersOnly: Boolean = false
) {
    val palette = remember(theme) {
        when (theme) {
            SeasonalTheme.CHRISTMAS -> listOf(
                Color(0xFFFFFFFF),
                Color(0xFFFDE68A),
                Color(0xFFF87171),
                Color(0xFF86EFAC)
            )
            SeasonalTheme.NEW_YEAR -> listOf(
                Color(0xFFFACC15),
                Color(0xFFFFFFFF),
                Color(0xFF38BDF8),
                Color(0xFFF472B6)
            )
            SeasonalTheme.VALENTINE -> listOf(
                Color(0xFFFDA4AF),
                Color(0xFFFFFFFF),
                Color(0xFFF43F5E),
                Color(0xFFFECDD3)
            )
            SeasonalTheme.EID -> listOf(
                Color(0xFFFDE047),
                Color(0xFF6EE7B7),
                Color(0xFFFFFFFF),
                Color(0xFFA7F3D0)
            )
            SeasonalTheme.STUDENT_INTAKE -> listOf(
                Color(0xFF7DD3FC),
                Color(0xFFFFFFFF),
                Color(0xFFA5B4FC),
                Color(0xFFFDE68A)
            )
            SeasonalTheme.BLACK_FRIDAY -> listOf(
                Color(0xFFFBBF24),
                Color(0xFFFFFFFF),
                Color(0xFFF87171),
                Color(0xFFCBD5E1)
            )
            SeasonalTheme.CUSTOM -> listOf(
                Color(0xFFFFFFFF),
                Color(0xFFFDE68A),
                Color(0xFF93C5FD),
                Color(0xFFF9A8D4)
            )
        }
    }

    val radiusSpan = (maxRadiusDp - minRadiusDp).coerceAtLeast(0.5f)
    val particles = remember(particleCount, theme, minRadiusDp, maxRadiusDp, flowersOnly) {
        List(particleCount) { idx ->
            val seed = (idx + 1) * 7919
            fun rand(salt: Int): Float {
                val x = sin((seed + salt * 104729).toDouble()) * 10000.0
                return (x - kotlin.math.floor(x)).toFloat()
            }
            RainfallParticle(
                xFraction = rand(1),
                yOffset = rand(2),
                speedPerSec = 0.085f + rand(3) * 0.135f,
                radiusDp = minRadiusDp + rand(4) * radiusSpan,
                swayAmplitudeDp = 8f + rand(5) * 18f,
                swayFrequency = 1.1f + rand(6) * 1.4f,
                swayPhase = rand(7) * (2f * PI.toFloat()),
                rotationSpeedDeg = (if (idx % 2 == 0) 1f else -1f) * (25f + rand(8) * 55f),
                shapeKind = if (flowersOnly) {
                    0
                } else {
                    when (theme) {
                        SeasonalTheme.CHRISTMAS -> idx % 4 // mix of poinsettia flowers, snowflakes, petals, sparkles
                        SeasonalTheme.NEW_YEAR -> if (idx % 3 == 0) 1 else if (idx % 2 == 0) 0 else 2
                        SeasonalTheme.VALENTINE -> if (idx % 3 == 0) 2 else 0 // mostly flowers & petals
                        SeasonalTheme.EID -> if (idx % 2 == 0) 1 else 0
                        else -> idx % 4
                    }
                },
                colorIdx = idx % 4,
                alpha = (0.38f + rand(9) * 0.48f)
            )
        }
    }

    var elapsedSeconds by remember { mutableStateOf(0f) }

    LaunchedEffect(theme, particleCount) {
        var startNanos = -1L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                elapsedSeconds = ((frameNanos - startNanos) / 1_000_000_000.0).toFloat()
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        particles.forEach { p ->
            val progressY = (p.yOffset + elapsedSeconds * p.speedPerSec) % 1.16f - 0.08f
            val baseX = p.xFraction * w
            val swayPx = sin(elapsedSeconds * p.swayFrequency + p.swayPhase) * p.swayAmplitudeDp.dp.toPx()
            val x = (baseX + swayPx).coerceIn(-30f, w + 30f)
            val y = progressY * h
            val r = p.radiusDp.dp.toPx()
            val angle = elapsedSeconds * p.rotationSpeedDeg
            val drawColor = palette[p.colorIdx].copy(alpha = (p.alpha * alphaMultiplier).coerceIn(0f, 1f))

            when (p.shapeKind) {
                0 -> drawFlowerBlossom(Offset(x, y), r, angle, drawColor)
                1 -> drawSnowflakeStar(Offset(x, y), r, angle, drawColor)
                2 -> drawFallingPetal(Offset(x, y), r, angle, drawColor)
                else -> {
                    drawCircle(color = drawColor.copy(alpha = drawColor.alpha * 0.35f), radius = r * 0.9f, center = Offset(x, y))
                    drawCircle(color = drawColor, radius = r * 0.42f, center = Offset(x, y))
                }
            }
        }
    }
}

private fun DrawScope.drawFlowerBlossom(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val petalCount = 5
        val petalRadius = radius * 0.42f
        val orbit = radius * 0.46f
        for (i in 0 until petalCount) {
            val theta = (i * 2.0 * PI / petalCount).toFloat()
            val px = center.x + cos(theta) * orbit
            val py = center.y + sin(theta) * orbit
            drawCircle(
                color = color,
                radius = petalRadius,
                center = Offset(px, py)
            )
        }
        drawCircle(
            color = Color(0xFFFEF08A).copy(alpha = (color.alpha + 0.15f).coerceAtMost(1f)),
            radius = radius * 0.28f,
            center = center
        )
    }
}

private fun DrawScope.drawSnowflakeStar(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val stroke = (radius * 0.22f).coerceAtLeast(1.4f)
        for (i in 0 until 3) {
            val angleRad = (i * PI / 3.0).toFloat()
            val dx = cos(angleRad) * radius
            val dy = sin(angleRad) * radius
            drawLine(
                color = color,
                start = Offset(center.x - dx, center.y - dy),
                end = Offset(center.x + dx, center.y + dy),
                strokeWidth = stroke,
                cap = StrokeCap.Round
            )
        }
        drawCircle(
            color = color,
            radius = radius * 0.24f,
            center = center
        )
    }
}

private fun DrawScope.drawFallingPetal(
    center: Offset,
    radius: Float,
    rotationDeg: Float,
    color: Color
) {
    rotate(degrees = rotationDeg, pivot = center) {
        val path = Path().apply {
            moveTo(center.x, center.y - radius)
            cubicTo(
                center.x + radius * 0.85f, center.y - radius * 0.35f,
                center.x + radius * 0.65f, center.y + radius * 0.65f,
                center.x, center.y + radius
            )
            cubicTo(
                center.x - radius * 0.65f, center.y + radius * 0.65f,
                center.x - radius * 0.85f, center.y - radius * 0.35f,
                center.x, center.y - radius
            )
            close()
        }
        drawPath(path = path, color = color)
    }
}

/* ============================================================
   CHRISTMAS SPARK TREE & NIGHT-SKY FIREWORKS ANIMATION
   ============================================================ */

private data class TreeSparkSeed(
    val tier: Int,
    val u: Float,
    val jitterX: Float,
    val jitterY: Float,
    val phase: Float,
    val radiusFactor: Float,
    val isGolden: Boolean
)

private data class FireworkBurstSeed(
    val cxFraction: Float,
    val cyFraction: Float,
    val radiusFraction: Float,
    val periodSec: Float,
    val phaseSec: Float,
    val color: Color
)

@Composable
fun ChristmasSparkTreeCanvas(
    modifier: Modifier = Modifier,
    showTree: Boolean = true,
    showSkyFireworks: Boolean = true,
    compact: Boolean = false
) {
    val treeSparks = remember(compact) {
        val count = if (compact) 110 else 220
        List(count) { idx ->
            val seed = (idx + 17) * 6173
            fun rand(salt: Int): Float {
                val x = sin((seed + salt * 93563).toDouble()) * 10000.0
                return (x - kotlin.math.floor(x)).toFloat()
            }
            TreeSparkSeed(
                tier = idx % 7,
                u = rand(1),
                jitterX = (rand(2) - 0.5f) * 2f,
                jitterY = (rand(3) - 0.5f) * 2f,
                phase = rand(4) * (2f * PI.toFloat()),
                radiusFactor = 0.65f + rand(5) * 0.85f,
                isGolden = idx % 7 == 0 || idx % 11 == 0
            )
        }
    }

    val fireworkBursts = remember {
        listOf(
            FireworkBurstSeed(0.18f, 0.22f, 0.14f, 3.2f, 0.0f, Color(0xFFEF4444)),
            FireworkBurstSeed(0.82f, 0.19f, 0.12f, 3.6f, 1.3f, Color(0xFFFBBF24)),
            FireworkBurstSeed(0.24f, 0.36f, 0.09f, 4.1f, 2.2f, Color(0xFF38BDF8)),
            FireworkBurstSeed(0.76f, 0.34f, 0.10f, 3.8f, 0.7f, Color(0xFFFB7185))
        )
    }

    var elapsedSeconds by remember { mutableStateOf(0f) }

    LaunchedEffect(showTree, showSkyFireworks, compact) {
        var startNanos = -1L
        while (true) {
            withFrameNanos { frameNanos ->
                if (startNanos < 0L) startNanos = frameNanos
                elapsedSeconds = ((frameNanos - startNanos) / 1_000_000_000.0).toFloat()
            }
        }
    }

    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // 1. Twinkling sky stars + chrysanthemum fireworks
        if (showSkyFireworks) {
            val starCount = if (compact) 14 else 32
            for (s in 0 until starCount) {
                val sx = (sin((s * 12989 + 73).toDouble()) * 0.5 + 0.5).toFloat() * w
                val sy = (sin((s * 7823 + 31).toDouble()) * 0.5 + 0.5).toFloat() * (h * 0.65f)
                val twinkle = 0.25f + 0.75f * (0.5f + 0.5f * sin(elapsedSeconds * 2.4f + s * 1.1f))
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f * twinkle),
                    radius = (if (s % 4 == 0) 1.7f else 1.0f).dp.toPx(),
                    center = Offset(sx, sy)
                )
            }

            fireworkBursts.forEach { fw ->
                val cycle = ((elapsedSeconds + fw.phaseSec) % fw.periodSec) / fw.periodSec
                if (cycle < 0.88f) {
                    val expand = (cycle / 0.65f).coerceIn(0f, 1f)
                    val eased = 1f - (1f - expand) * (1f - expand)
                    val fade = if (cycle < 0.55f) 1f else ((0.88f - cycle) / 0.33f).coerceIn(0f, 1f)
                    val cx = fw.cxFraction * w
                    val cy = fw.cyFraction * h
                    val maxR = minOf(w, h) * fw.radiusFraction

                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                fw.color.copy(alpha = 0.28f * fade),
                                Color.Transparent
                            ),
                            center = Offset(cx, cy),
                            radius = (maxR * eased * 1.25f).coerceAtLeast(1f)
                        ),
                        radius = (maxR * eased * 1.25f).coerceAtLeast(1f),
                        center = Offset(cx, cy)
                    )

                    val rings = if (compact) 2 else 3
                    val rays = if (compact) 16 else 24
                    for (ring in 1..rings) {
                        val ringFrac = ring.toFloat() / rings.toFloat()
                        val rDist = maxR * eased * ringFrac
                        val sparkSize = ((2.4f - ring * 0.4f) * (0.6f + 0.4f * fade)).coerceAtLeast(1f).dp.toPx()
                        for (k in 0 until rays) {
                            val angle = (k * 2.0 * PI / rays + ring * 0.17).toFloat()
                            val px = cx + cos(angle) * rDist
                            val py = cy + sin(angle) * rDist + (eased * eased * 8f.dp.toPx())
                            val dotColor = if (ring == 1 && k % 2 == 0) Color(0xFFFEF08A) else fw.color
                            drawCircle(
                                color = dotColor.copy(alpha = 0.88f * fade),
                                radius = sparkSize,
                                center = Offset(px, py)
                            )
                        }
                    }
                }
            }
        }

        if (!showTree) return@Canvas

        // 2. 7-Tier Glowing Particle Christmas Tree
        val treeCenterX = w * 0.5f
        val starY = h * 0.14f
        val baseY = h * 0.80f
        val treeHeight = (baseY - starY).coerceAtLeast(10f)
        val maxHalfWidth = minOf(w * 0.37f, treeHeight * 0.54f)

        // Ambient pine & golden aura behind the tree
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFF10B981).copy(alpha = 0.28f),
                    Color(0xFF065F46).copy(alpha = 0.12f),
                    Color.Transparent
                ),
                center = Offset(treeCenterX, starY + treeHeight * 0.56f),
                radius = (maxHalfWidth * 1.45f).coerceAtLeast(10f)
            ),
            radius = (maxHalfWidth * 1.45f).coerceAtLeast(10f),
            center = Offset(treeCenterX, starY + treeHeight * 0.56f)
        )

        // 7 pine frond spark tiers (tree = sparks.gather(tiers=7))
        val tiers = 7
        val baseDotPx = (if (compact) 1.35f else 2.05f).dp.toPx()
        treeSparks.forEach { sp ->
            val tFrac = (sp.tier + 1).toFloat() / tiers.toFloat()
            val tierYTop = starY + treeHeight * (sp.tier.toFloat() / tiers.toFloat()) * 0.90f
            val tierYBottom = starY + treeHeight * tFrac * 0.96f
            val halfW = maxHalfWidth * (0.14f + 0.86f * tFrac)
            val normX = (sp.u - 0.5f) * 2f // -1..1
            val archDip = (1f - normX * normX) * (treeHeight * 0.045f)
            val px = treeCenterX + normX * halfW + sp.jitterX * 5f.dp.toPx()
            val py = tierYBottom - archDip * (0.5f + 0.5f * sp.u) +
                (tierYTop - tierYBottom) * (1f - kotlin.math.abs(normX)) * 0.35f +
                sp.jitterY * 3.5f.dp.toPx()

            val shimmer = 0.45f + 0.55f * (0.5f + 0.5f * sin(elapsedSeconds * 3.2f + sp.phase))
            val sparkColor = when {
                sp.isGolden -> Color(0xFFFDE68A)
                sp.tier % 2 == 0 -> Color(0xFF4ADE80)
                else -> Color(0xFF22C55E)
            }
            drawCircle(
                color = sparkColor.copy(alpha = 0.25f * shimmer),
                radius = baseDotPx * sp.radiusFactor * 2.2f,
                center = Offset(px, py)
            )
            drawCircle(
                color = sparkColor.copy(alpha = 0.92f * shimmer),
                radius = baseDotPx * sp.radiusFactor,
                center = Offset(px, py)
            )
        }

        // 3. Spiral Golden-White Light Ribbons (tree.wrap(ribbons=2))
        val ribbonSteps = if (compact) 46 else 84
        for (ribbon in 0 until 2) {
            val phaseOffset = ribbon * PI.toFloat()
            for (i in 0..ribbonSteps) {
                val frac = i.toFloat() / ribbonSteps.toFloat() // 0 = bottom, 1 = top
                val y = baseY - frac * treeHeight * 0.93f
                val rWidth = maxHalfWidth * (1f - frac * 0.88f)
                val theta = frac * 3.5f * 2f * PI.toFloat() + phaseOffset - elapsedSeconds * 1.15f
                val depth = sin(theta) // front vs back of cone
                if (depth > -0.25f) {
                    val x = treeCenterX + cos(theta) * rWidth
                    val frontAlpha = ((depth + 0.25f) / 1.25f).coerceIn(0.2f, 1f)
                    val travelWave = 0.5f + 0.5f * sin(frac * 14f - elapsedSeconds * 5.2f + phaseOffset)
                    val ribbonColor = if (ribbon == 0) Color(0xFFFDE047) else Color(0xFFFFFFFF)
                    val dotR = (if (compact) 1.4f else 2.2f).dp.toPx() * (0.75f + 0.6f * travelWave)
                    drawCircle(
                        color = ribbonColor.copy(alpha = 0.28f * frontAlpha),
                        radius = dotR * 2.3f,
                        center = Offset(x, y)
                    )
                    drawCircle(
                        color = ribbonColor.copy(alpha = 0.92f * frontAlpha),
                        radius = dotR,
                        center = Offset(x, y)
                    )
                }
            }
        }

        // 4. Pulsing Ornaments on Beat (for ball in ornaments: ball.pop(on="beat"))
        val beat = 0.5f + 0.5f * sin(elapsedSeconds * 4.4f)
        val ornamentColors = listOf(
            Color(0xFFEF4444),
            Color(0xFFFACC15),
            Color(0xFF38BDF8),
            Color(0xFFF43F5E),
            Color(0xFF34D399)
        )
        for (tier in 1..tiers) {
            val tFrac = tier.toFloat() / tiers.toFloat()
            val ballsInTier = (tier + 1).coerceAtMost(6)
            val y = starY + treeHeight * tFrac * 0.92f
            val halfW = maxHalfWidth * tFrac * 0.88f
            for (b in 0 until ballsInTier) {
                val u = if (ballsInTier == 1) 0f else (b.toFloat() / (ballsInTier - 1).toFloat()) * 2f - 1f
                val x = treeCenterX + u * halfW
                val localBeat = 0.5f + 0.5f * sin(elapsedSeconds * 4.4f + tier * 0.7f + b * 1.3f)
                val color = ornamentColors[(tier + b) % ornamentColors.size]
                val ballR = (if (compact) 2.3f else 3.6f).dp.toPx() * (0.85f + 0.42f * localBeat)
                drawCircle(
                    color = color.copy(alpha = 0.34f * (0.6f + 0.4f * beat)),
                    radius = ballR * 2.2f,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = color,
                    radius = ballR,
                    center = Offset(x, y)
                )
                drawCircle(
                    color = Color.White.copy(alpha = 0.85f),
                    radius = ballR * 0.36f,
                    center = Offset(x - ballR * 0.25f, y - ballR * 0.25f)
                )
            }
        }

        // 5. Radiant Star on Top (tree.star.ignite())
        val starPulse = 0.82f + 0.26f * sin(elapsedSeconds * 3.6f)
        val starCoreR = (if (compact) 5.5f else 9.5f).dp.toPx() * starPulse
        drawCircle(
            brush = Brush.radialGradient(
                colors = listOf(
                    Color(0xFFFFFFFF),
                    Color(0xFFFDE047).copy(alpha = 0.85f),
                    Color(0xFFF59E0B).copy(alpha = 0.35f),
                    Color.Transparent
                ),
                center = Offset(treeCenterX, starY),
                radius = starCoreR * 3.8f
            ),
            radius = starCoreR * 3.8f,
            center = Offset(treeCenterX, starY)
        )
        // Cross flare rays
        val rayLenH = starCoreR * 3.2f
        val rayLenV = starCoreR * 3.6f
        val rayStroke = (if (compact) 1.6f else 2.4f).dp.toPx()
        drawLine(
            color = Color(0xFFFEF9C3),
            start = Offset(treeCenterX - rayLenH, starY),
            end = Offset(treeCenterX + rayLenH, starY),
            strokeWidth = rayStroke,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFEF9C3),
            start = Offset(treeCenterX, starY - rayLenV),
            end = Offset(treeCenterX, starY + rayLenV),
            strokeWidth = rayStroke,
            cap = StrokeCap.Round
        )
        val diag = rayLenH * 0.56f
        drawLine(
            color = Color(0xFFFDE047).copy(alpha = 0.8f),
            start = Offset(treeCenterX - diag, starY - diag),
            end = Offset(treeCenterX + diag, starY + diag),
            strokeWidth = rayStroke * 0.7f,
            cap = StrokeCap.Round
        )
        drawLine(
            color = Color(0xFFFDE047).copy(alpha = 0.8f),
            start = Offset(treeCenterX + diag, starY - diag),
            end = Offset(treeCenterX - diag, starY + diag),
            strokeWidth = rayStroke * 0.7f,
            cap = StrokeCap.Round
        )
        drawCircle(color = Color.White, radius = starCoreR * 0.52f, center = Offset(treeCenterX, starY))

        // 6. Glowing Gift Boxes at Base (tree.gifts.drop())
        val giftSpecs = listOf(
            Triple(-0.56f, Color(0xFFEF4444), Color(0xFFFDE047)),
            Triple(-0.20f, Color(0xFF0EA5E9), Color(0xFFFFFFFF)),
            Triple(0.22f, Color(0xFFF59E0B), Color(0xFFEF4444)),
            Triple(0.56f, Color(0xFF10B981), Color(0xFFFDE047))
        )
        val giftSize = (if (compact) 11f else 18f).dp.toPx()
        val giftY = baseY + (if (compact) 2f else 5f).dp.toPx()
        giftSpecs.forEachIndexed { gIdx, (xFrac, boxColor, ribbonColor) ->
            val gx = treeCenterX + maxHalfWidth * xFrac - giftSize * 0.5f
            val bob = sin(elapsedSeconds * 2.4f + gIdx) * 1.2f.dp.toPx()
            val gy = giftY + bob
            drawRoundRect(
                color = boxColor.copy(alpha = 0.92f),
                topLeft = Offset(gx, gy),
                size = Size(giftSize, giftSize * 0.85f),
                cornerRadius = CornerRadius(3f.dp.toPx(), 3f.dp.toPx())
            )
            // Ribbon cross
            drawRect(
                color = ribbonColor,
                topLeft = Offset(gx + giftSize * 0.42f, gy),
                size = Size(giftSize * 0.16f, giftSize * 0.85f)
            )
            drawRect(
                color = ribbonColor,
                topLeft = Offset(gx, gy + giftSize * 0.34f),
                size = Size(giftSize, giftSize * 0.16f)
            )
            // Subtle box glow outline
            drawRoundRect(
                color = Color.White.copy(alpha = 0.45f),
                topLeft = Offset(gx, gy),
                size = Size(giftSize, giftSize * 0.85f),
                cornerRadius = CornerRadius(3f.dp.toPx(), 3f.dp.toPx()),
                style = Stroke(width = 1f.dp.toPx())
            )
        }

        // 7. Shimmering Water / Floor Reflection Dots Below the Tree
        val reflectionRows = if (compact) 3 else 5
        val reflectionBaseY = baseY + giftSize + (if (compact) 5f else 10f).dp.toPx()
        for (row in 0 until reflectionRows) {
            val ry = reflectionBaseY + row * (if (compact) 4f else 6f).dp.toPx()
            if (ry >= h) break
            val rowAlpha = (1f - row.toFloat() / reflectionRows.toFloat()) * 0.48f
            val dots = 12 - row * 2
            for (d in 0 until dots) {
                val frac = (d.toFloat() / (dots - 1).coerceAtLeast(1).toFloat()) * 2f - 1f
                val rx = treeCenterX + frac * maxHalfWidth * (0.85f - row * 0.1f)
                val flicker = 0.5f + 0.5f * sin(elapsedSeconds * 3.8f + d * 0.9f + row)
                drawCircle(
                    color = (if (d % 2 == 0) Color(0xFFFDE68A) else Color(0xFF86EFAC)).copy(alpha = rowAlpha * flicker),
                    radius = (if (compact) 1.1f else 1.6f).dp.toPx(),
                    center = Offset(rx, ry)
                )
            }
        }
    }
}

/* ============================================================
   REUSABLE SEASONAL AD BANNER
   ============================================================ */

fun parseHexColorOrDefault(hex: String?, fallback: Color): Color {
    val clean = hex?.trim()?.removePrefix("#").orEmpty()
    if (clean.length != 6 && clean.length != 8) return fallback
    return try {
        val value = clean.toLong(16)
        val argb = if (clean.length == 6) (0xFF000000L or value) else value
        Color(argb)
    } catch (_: Exception) {
        fallback
    }
}

fun seasonalThemeIcon(theme: SeasonalTheme): ImageVector {
    return when (theme) {
        SeasonalTheme.CHRISTMAS -> Icons.Rounded.AutoAwesome
        SeasonalTheme.NEW_YEAR -> Icons.Rounded.Celebration
        SeasonalTheme.EID -> Icons.Rounded.Star
        SeasonalTheme.VALENTINE -> Icons.Rounded.LocalFlorist
        SeasonalTheme.STUDENT_INTAKE -> Icons.Rounded.School
        SeasonalTheme.BLACK_FRIDAY -> Icons.Rounded.ShoppingBag
        SeasonalTheme.CUSTOM -> Icons.Rounded.AutoAwesome
    }
}

@Composable
fun SeasonalPromoBanner(
    campaign: PromoCampaign,
    modifier: Modifier = Modifier,
    compact: Boolean = false,
    dismissible: Boolean = false,
    onDismiss: (() -> Unit)? = null,
    onActionClick: (PromoCampaign) -> Unit
) {
    val theme = remember(campaign.themeKey) { SeasonalTheme.fromKey(campaign.themeKey) }
    val primaryColor = remember(campaign.primaryHex, theme) {
        val defaultPrimary = when (theme) {
            SeasonalTheme.CHRISTMAS -> Color(0xFF07131E)
            SeasonalTheme.NEW_YEAR -> Color(0xFF1E1B4B)
            SeasonalTheme.VALENTINE -> Color(0xFF881337)
            SeasonalTheme.EID -> Color(0xFF065F46)
            SeasonalTheme.STUDENT_INTAKE -> Color(0xFF1A237E)
            SeasonalTheme.BLACK_FRIDAY -> Color(0xFF111827)
            SeasonalTheme.CUSTOM -> Color(0xFF1A237E)
        }
        if (theme == SeasonalTheme.CHRISTMAS) Color(0xFF07131E)
        else parseHexColorOrDefault(campaign.primaryHex, defaultPrimary)
    }
    val accentColor = remember(campaign.accentHex, theme) {
        val defaultAccent = when (theme) {
            SeasonalTheme.CHRISTMAS -> Color(0xFFDC2626)
            SeasonalTheme.NEW_YEAR -> Color(0xFFF59E0B)
            SeasonalTheme.VALENTINE -> Color(0xFFFB7185)
            SeasonalTheme.EID -> Color(0xFFFACC15)
            SeasonalTheme.STUDENT_INTAKE -> Color(0xFF0EA5E9)
            SeasonalTheme.BLACK_FRIDAY -> Color(0xFFF59E0B)
            SeasonalTheme.CUSTOM -> Color(0xFF3949AB)
        }
        parseHexColorOrDefault(campaign.accentHex, defaultAccent)
    }

    LaunchedEffect(campaign.id) {
        val id = campaign.id
        if (id != null && id > 0) {
            try {
                RoomifyApi.trackCampaignEvent(id, "impression")
            } catch (_: Exception) {}
        }
    }

    val coroutineScope = rememberCoroutineScope()
    val handleAction: () -> Unit = {
        val id = campaign.id
        if (id != null && id > 0) {
            coroutineScope.launch {
                try {
                    RoomifyApi.trackCampaignEvent(id, "click")
                } catch (_: Exception) {}
            }
        }
        onActionClick(campaign)
    }

    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { handleAction() },
        shape = RoundedCornerShape(if (compact) 14.dp else 18.dp),
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.45f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    if (theme == SeasonalTheme.CHRISTMAS) {
                        Brush.horizontalGradient(
                            colors = listOf(Color(0xFF050A18), Color(0xFF0B2922), Color(0xFF14532D))
                        )
                    } else {
                        Brush.horizontalGradient(
                            colors = listOf(primaryColor, primaryColor.copy(alpha = 0.88f), accentColor.copy(alpha = 0.78f))
                        )
                    }
                )
        ) {
            if (theme == SeasonalTheme.CHRISTMAS) {
                ChristmasSparkTreeCanvas(
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .width(if (compact) 110.dp else 155.dp)
                        .matchParentSize(),
                    showTree = true,
                    showSkyFireworks = true,
                    compact = true
                )
            }

            // Subtle animated falling petals / snowflakes inside the ad card
            SeasonalRainfallOverlay(
                theme = theme,
                modifier = Modifier.matchParentSize(),
                particleCount = if (compact) 14 else 22,
                alphaMultiplier = 0.55f
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(if (compact) 14.dp else 18.dp),
                verticalArrangement = Arrangement.spacedBy(if (compact) 6.dp else 8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = accentColor,
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = seasonalThemeIcon(theme),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = (campaign.badgeText?.takeIf { it.isNotBlank() } ?: theme.label).uppercase(),
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.6.sp
                            )
                        }
                    }

                    if (dismissible && onDismiss != null) {
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(26.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.16f))
                        ) {
                            Icon(Icons.Rounded.Close, contentDescription = "Dismiss", tint = Color.White, modifier = Modifier.size(14.dp))
                        }
                    }
                }

                Text(
                    text = campaign.title,
                    color = Color.White,
                    fontSize = if (compact) 15.sp else 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                if (!campaign.subtitle.isNullOrBlank()) {
                    Text(
                        text = campaign.subtitle,
                        color = Color.White.copy(alpha = 0.9f),
                        fontSize = if (compact) 12.sp else 13.sp,
                        lineHeight = if (compact) 16.sp else 18.sp,
                        maxLines = if (compact) 2 else 3,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                val cta = campaign.ctaLabel?.takeIf { it.isNotBlank() } ?: "Explore"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = handleAction,
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = primaryColor
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text(cta, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
