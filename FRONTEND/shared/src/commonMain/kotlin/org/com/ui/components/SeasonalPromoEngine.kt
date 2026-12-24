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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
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
    alphaMultiplier: Float = 1f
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

    val particles = remember(particleCount, theme) {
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
                radiusDp = 4.5f + rand(4) * 7.5f,
                swayAmplitudeDp = 8f + rand(5) * 18f,
                swayFrequency = 1.1f + rand(6) * 1.4f,
                swayPhase = rand(7) * (2f * PI.toFloat()),
                rotationSpeedDeg = (if (idx % 2 == 0) 1f else -1f) * (25f + rand(8) * 55f),
                shapeKind = when (theme) {
                    SeasonalTheme.CHRISTMAS -> idx % 4 // mix of poinsettia flowers, snowflakes, petals, sparkles
                    SeasonalTheme.NEW_YEAR -> if (idx % 3 == 0) 1 else if (idx % 2 == 0) 0 else 2
                    SeasonalTheme.VALENTINE -> if (idx % 3 == 0) 2 else 0 // mostly flowers & petals
                    SeasonalTheme.EID -> if (idx % 2 == 0) 1 else 0
                    else -> idx % 4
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
            SeasonalTheme.CHRISTMAS -> Color(0xFF14532D)
            SeasonalTheme.NEW_YEAR -> Color(0xFF1E1B4B)
            SeasonalTheme.VALENTINE -> Color(0xFF881337)
            SeasonalTheme.EID -> Color(0xFF065F46)
            SeasonalTheme.STUDENT_INTAKE -> Color(0xFF1A237E)
            SeasonalTheme.BLACK_FRIDAY -> Color(0xFF111827)
            SeasonalTheme.CUSTOM -> Color(0xFF1A237E)
        }
        parseHexColorOrDefault(campaign.primaryHex, defaultPrimary)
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
        border = BorderStroke(1.dp, accentColor.copy(alpha = 0.4f)),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(
                    Brush.horizontalGradient(
                        colors = listOf(primaryColor, primaryColor.copy(alpha = 0.88f), accentColor.copy(alpha = 0.78f))
                    )
                )
        ) {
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
