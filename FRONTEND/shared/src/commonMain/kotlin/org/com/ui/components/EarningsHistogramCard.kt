package org.com.ui.components

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material3.Icon
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.round

private val HistogramNavy = Color(0xFF142170)
private val HistogramIndigoBright = Color(0xFF3B5BFF)
private val HistogramIndigoSoft = Color(0xFF6366F1)
private val HistogramSkyAccent = Color(0xFF0EA5E9)
private val HistogramEmerald = Color(0xFF059669)
private val HistogramSlateText = Color(0xFF0F172A)
private val HistogramMutedText = Color(0xFF64748B)
private val HistogramBorder = Color(0xFFE2E8F0)
private val HistogramTrack = Color(0xFFF8FAFC)
private val HistogramSelectedTrack = Color(0xFFEEF2FF)

private fun formatCompactDecimal(value: Float): String {
    val scaled = round(value * 10f).toInt()
    val whole = scaled / 10
    val frac = abs(scaled % 10)
    return if (frac == 0) "$whole" else "$whole.$frac"
}

private fun formatOneDecimal(value: Float): String {
    val scaled = round(value * 10f).toInt()
    val whole = scaled / 10
    val frac = abs(scaled % 10)
    return "$whole.$frac"
}

private fun computeNiceYAxisMax(rawMax: Float): Float {
    val safeMax = rawMax.coerceAtLeast(0.5f)
    val step = when {
        safeMax <= 1.2f -> 0.5f
        safeMax <= 2.8f -> 1.0f
        safeMax <= 4.3f -> 1.5f
        safeMax <= 5.8f -> 2.0f
        safeMax <= 8.5f -> 3.0f
        safeMax <= 14.0f -> 5.0f
        else -> ceil(safeMax / 3f)
    }
    return step * 3f
}

/**
 * Interactive, executive-style Histogram + trend overlay card used across
 * Owner, Dalali, and Admin dashboards for monthly earnings/commission/activity.
 */
@Composable
fun EarningsHistogramCard(
    title: String,
    data: List<Float>,
    labels: List<String>,
    unitLabel: String,
    valueSuffix: String = "M",
    showSampleBadge: Boolean = false,
    accentColor: Color = HistogramNavy,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty() || labels.isEmpty()) return
    val count = minOf(data.size, labels.size)
    val values = remember(data) { data.take(count) }
    val binLabels = remember(labels) { labels.take(count) }

    val peakIndex = remember(values) {
        values.indices.maxByOrNull { values[it] } ?: 0
    }
    val peakValue = values[peakIndex]
    val totalValue = remember(values) { values.sum() }
    val averageValue = remember(values) { totalValue / values.size.coerceAtLeast(1) }
    val yMax = remember(peakValue) { computeNiceYAxisMax(peakValue) }
    val yStep = yMax / 3f

    var selectedIndex by remember(values) { mutableStateOf(peakIndex) }
    var animateIn by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) { animateIn = true }

    val animProgress by animateFloatAsState(
        targetValue = if (animateIn) 1f else 0f,
        animationSpec = tween(durationMillis = 680, easing = FastOutSlowInEasing),
        label = "histogramProgress"
    )

    val selectedValue = values.getOrElse(selectedIndex) { peakValue }
    val selectedLabel = binLabels.getOrElse(selectedIndex) { "" }

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, HistogramBorder),
        shadowElevation = 1.dp
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val availableWidth = maxWidth
            val isCompact = availableWidth < 460.dp
            val isWide = availableWidth >= 680.dp
            val cardPadding = if (isCompact) 16.dp else 20.dp

            Column(Modifier.fillMaxWidth().padding(cardPadding)) {
                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f, fill = false)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .background(accentColor.copy(alpha = 0.09f), RoundedCornerShape(10.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.BarChart,
                                contentDescription = null,
                                tint = accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = title,
                                fontSize = if (isCompact) 15.sp else 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = HistogramSlateText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Total ${formatOneDecimal(totalValue)}$valueSuffix  •  Avg ${formatOneDecimal(averageValue)}$valueSuffix",
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = HistogramMutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.width(8.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (showSampleBadge) {
                            Surface(
                                color = Color(0xFFFEF3C7),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (isCompact) "Preview" else "Sample / Preview",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFFD97706),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    softWrap = false
                                )
                            }
                        }
                        Surface(
                            color = Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Text(
                                text = unitLabel,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = accentColor,
                                modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                                softWrap = false
                            )
                        }
                    }
                }

                Spacer(Modifier.height(14.dp))

                // Compact Interactive Metric Strip
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = HistogramTrack,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFFEDF2F7))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        HistogramStatPill(
                            dotColor = HistogramIndigoBright,
                            label = if (selectedLabel.isNotEmpty()) selectedLabel else "Selected",
                            value = "${formatOneDecimal(selectedValue)}$valueSuffix"
                        )
                        HistogramVerticalDivider()
                        HistogramStatPill(
                            dotColor = HistogramEmerald,
                            label = "Peak (${binLabels[peakIndex]})",
                            value = "${formatOneDecimal(peakValue)}$valueSuffix"
                        )
                        HistogramVerticalDivider()
                        HistogramStatPill(
                            dotColor = HistogramSkyAccent,
                            label = "Monthly Avg",
                            value = "${formatOneDecimal(averageValue)}$valueSuffix"
                        )
                        if (isWide) {
                            HistogramVerticalDivider()
                            HistogramStatPill(
                                dotColor = accentColor,
                                label = "Period Total",
                                value = "${formatOneDecimal(totalValue)}$valueSuffix"
                            )
                        }
                    }
                }

                Spacer(Modifier.height(16.dp))

                // Histogram Plot (Y-Axis + Grid + Animated Bins + Smooth Density Trend Overlay)
                val yAxisWidth = if (isCompact) 36.dp else 44.dp
                val yAxisGap = 8.dp
                val topHeadroom = 28.dp
                val plotHeight = if (isCompact) 160.dp else 178.dp
                val totalChartHeight = topHeadroom + plotHeight
                val binMaxWidth = when {
                    isWide -> 44.dp
                    isCompact -> 26.dp
                    else -> 36.dp
                }
                val binMinWidth = if (isCompact) 16.dp else 22.dp
                val approxPlotWidth = (availableWidth - cardPadding * 2 - yAxisWidth - yAxisGap).coerceAtLeast(120.dp)
                val barWidth = (approxPlotWidth / count * 0.48f).coerceIn(binMinWidth, binMaxWidth)

                Row(
                    modifier = Modifier.fillMaxWidth().height(totalChartHeight),
                    verticalAlignment = Alignment.Bottom
                ) {
                    // Left Y-Axis Scale
                    Column(
                        modifier = Modifier
                            .width(yAxisWidth)
                            .fillMaxHeight()
                            .padding(top = topHeadroom),
                        verticalArrangement = Arrangement.SpaceBetween,
                        horizontalAlignment = Alignment.End
                    ) {
                        val ticks = listOf(yMax, yStep * 2f, yStep, 0f)
                        ticks.forEach { tick ->
                            val label = if (tick <= 0.01f) "0" else "${formatCompactDecimal(tick)}$valueSuffix"
                            Text(
                                text = label,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Medium,
                                color = HistogramMutedText,
                                textAlign = TextAlign.End,
                                softWrap = false,
                                maxLines = 1
                            )
                        }
                    }

                    Spacer(Modifier.width(yAxisGap))

                    // Main Plot Area
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                    ) {
                        // Layer 1: Horizontal dashed gridlines + baseline + dashed average guide line
                        Canvas(modifier = Modifier.matchParentSize()) {
                            val topPx = topHeadroom.toPx()
                            val plotPx = (size.height - topPx).coerceAtLeast(1f)
                            val dashEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)

                            // Horizontal gridlines at 100%, 66.7%, 33.3%
                            listOf(1f, 2f / 3f, 1f / 3f).forEach { frac ->
                                val y = topPx + plotPx * (1f - frac)
                                drawLine(
                                    color = HistogramBorder,
                                    start = Offset(0f, y),
                                    end = Offset(size.width, y),
                                    strokeWidth = 1.dp.toPx(),
                                    pathEffect = dashEffect
                                )
                            }

                            // Crisp solid baseline (y = 0)
                            drawLine(
                                color = Color(0xFFCBD5E1),
                                start = Offset(0f, size.height - 0.5.dp.toPx()),
                                end = Offset(size.width, size.height - 0.5.dp.toPx()),
                                strokeWidth = 1.2.dp.toPx()
                            )

                            // Dashed Average reference line
                            val avgRatio = (averageValue / yMax).coerceIn(0f, 1f)
                            val avgY = topPx + plotPx * (1f - avgRatio)
                            drawLine(
                                color = HistogramSkyAccent.copy(alpha = 0.55f),
                                start = Offset(0f, avgY),
                                end = Offset(size.width, avgY),
                                strokeWidth = 1.3.dp.toPx(),
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 6f), 0f)
                            )
                        }

                        // Layer 2: Interactive Histogram Bins (evenly spaced slots, sleek proportional width)
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            verticalAlignment = Alignment.Bottom
                        ) {
                            values.forEachIndexed { index, value ->
                                val isSelected = index == selectedIndex
                                val isPeak = index == peakIndex
                                val barRatio = (value / yMax).coerceIn(0f, 1f)
                                val animatedBarHeight = (plotHeight.value * barRatio * animProgress)
                                    .coerceAtLeast(if (value > 0f) 6f else 0f).dp
                                val interactionSource = remember { MutableInteractionSource() }

                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .fillMaxHeight()
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable(
                                            interactionSource = interactionSource,
                                            indication = null
                                        ) { selectedIndex = index },
                                    contentAlignment = Alignment.BottomCenter
                                ) {
                                    // Subtle vertical column track behind each bin
                                    Box(
                                        modifier = Modifier
                                            .padding(top = topHeadroom)
                                            .width(barWidth)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(topStart = 8.dp, topEnd = 8.dp))
                                            .background(
                                                if (isSelected) HistogramSelectedTrack.copy(alpha = 0.85f)
                                                else HistogramTrack.copy(alpha = 0.65f)
                                            )
                                    )

                                    // Floating value badge + Histogram Bar
                                    Column(
                                        modifier = Modifier.fillMaxHeight(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Bottom
                                    ) {
                                        if (isSelected) {
                                            Surface(
                                                color = accentColor,
                                                shape = RoundedCornerShape(6.dp),
                                                shadowElevation = 2.dp
                                            ) {
                                                Text(
                                                    text = "${formatOneDecimal(value)}$valueSuffix",
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White,
                                                    softWrap = false,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        } else {
                                            Text(
                                                text = "${formatOneDecimal(value)}$valueSuffix",
                                                fontSize = 10.sp,
                                                fontWeight = if (isPeak) FontWeight.Bold else FontWeight.SemiBold,
                                                color = if (isPeak) accentColor else HistogramMutedText,
                                                softWrap = false
                                            )
                                        }

                                        Spacer(Modifier.height(5.dp))

                                        val barBrush = if (isSelected) {
                                            Brush.verticalGradient(
                                                listOf(HistogramIndigoBright, accentColor)
                                            )
                                        } else {
                                            Brush.verticalGradient(
                                                listOf(
                                                    HistogramIndigoSoft.copy(alpha = 0.68f),
                                                    accentColor.copy(alpha = 0.86f)
                                                )
                                            )
                                        }

                                        Box(
                                            modifier = Modifier
                                                .width(barWidth)
                                                .height(animatedBarHeight)
                                                .clip(
                                                    RoundedCornerShape(
                                                        topStart = 8.dp,
                                                        topEnd = 8.dp,
                                                        bottomStart = 2.dp,
                                                        bottomEnd = 2.dp
                                                    )
                                                )
                                                .background(barBrush)
                                        ) {
                                            if (isSelected) {
                                                // Subtle top sheen accent on active bin
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .height(3.dp)
                                                        .align(Alignment.TopCenter)
                                                        .background(Color(0xFF93C5FD).copy(alpha = 0.8f))
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Layer 3: Smooth Distribution / Trend Curve Overlay across bin centers
                        Canvas(modifier = Modifier.matchParentSize()) {
                            if (values.size >= 2 && animProgress > 0.05f) {
                                val topPx = topHeadroom.toPx()
                                val plotPx = (size.height - topPx).coerceAtLeast(1f)
                                val slotWidth = size.width / values.size

                                val points = values.mapIndexed { idx, v ->
                                    val x = (idx + 0.5f) * slotWidth
                                    val ratio = (v / yMax).coerceIn(0f, 1f) * animProgress
                                    val y = size.height - plotPx * ratio
                                    Offset(x, y)
                                }

                                val curvePath = Path().apply {
                                    moveTo(points.first().x, points.first().y)
                                    for (i in 0 until points.lastIndex) {
                                        val p0 = points[i]
                                        val p1 = points[i + 1]
                                        val midX = (p0.x + p1.x) / 2f
                                        cubicTo(midX, p0.y, midX, p1.y, p1.x, p1.y)
                                    }
                                }

                                drawPath(
                                    path = curvePath,
                                    color = HistogramSkyAccent.copy(alpha = 0.65f),
                                    style = Stroke(
                                        width = 2.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )

                                points.forEachIndexed { idx, pt ->
                                    val active = idx == selectedIndex
                                    val outerRadius = if (active) 4.5.dp.toPx() else 3.dp.toPx()
                                    val innerRadius = if (active) 2.2.dp.toPx() else 1.5.dp.toPx()
                                    drawCircle(
                                        color = if (active) accentColor else HistogramSkyAccent,
                                        radius = outerRadius,
                                        center = pt
                                    )
                                    drawCircle(
                                        color = Color.White,
                                        radius = innerRadius,
                                        center = pt
                                    )
                                }
                            }
                        }
                    }
                }

                // X-Axis Labels Row (aligned directly beneath plot bins)
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = yAxisWidth + yAxisGap),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    binLabels.forEachIndexed { index, label ->
                        val isSelected = index == selectedIndex
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .pointerHoverIcon(PointerIcon.Hand)
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null
                                ) { selectedIndex = index },
                            contentAlignment = Alignment.Center
                        ) {
                            Surface(
                                color = if (isSelected) HistogramSelectedTrack else Color.Transparent,
                                shape = RoundedCornerShape(6.dp)
                            ) {
                                Text(
                                    text = label,
                                    fontSize = 11.sp,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (isSelected) accentColor else HistogramMutedText,
                                    textAlign = TextAlign.Center,
                                    softWrap = false,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HistogramStatPill(
    dotColor: Color,
    label: String,
    value: String
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .size(8.dp)
                .background(dotColor, CircleShape)
        )
        Spacer(Modifier.width(7.dp))
        Column {
            Text(
                text = label,
                fontSize = 10.sp,
                fontWeight = FontWeight.Medium,
                color = HistogramMutedText,
                maxLines = 1,
                softWrap = false
            )
            Text(
                text = value,
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Bold,
                color = HistogramSlateText,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

@Composable
private fun HistogramVerticalDivider() {
    Box(
        modifier = Modifier
            .width(1.dp)
            .height(22.dp)
            .background(Color(0xFFE2E8F0))
    )
}
