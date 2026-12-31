package org.com.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.graphics.Typeface
import android.location.Location
import org.com.util.CurrencyManager
import androidx.compose.ui.layout.ContentScale
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlin.math.roundToInt
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.ArrowDropDown
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material.icons.filled.Bathtub
import androidx.compose.material.icons.filled.Bed
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Directions
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Map
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.MyLocation
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SquareFoot
import androidx.compose.material.icons.rounded.Menu
import androidx.compose.ui.geometry.Offset
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import org.com.network.DirectionTravelMode
import org.com.network.RoadDirectionsService
import org.com.network.RoadRouteOption
import org.com.network.RoomifyApi
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.key
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.i18n.LocalRoomifyStrings
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.Language
import kotlin.math.*
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import org.com.model.*
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.Polyline
import com.google.maps.android.compose.rememberCameraPositionState
import com.google.android.gms.location.LocationServices
import com.google.android.gms.maps.model.LatLngBounds
import kotlinx.coroutines.suspendCancellableCoroutine
import org.com.auth.AuthState
import kotlin.coroutines.resume
import kotlin.math.roundToInt

/*
 * ============================================================
 * ROOMIFY COLORS
 * ============================================================
 */

private const val ROOMIFY_BLUE = 0xFF1976D2
private const val ROOMIFY_GREEN = 0xFF16A34A
private val RoomifyGradientStart = Color(0xFF1A237E)
private val RoomifyGradientEnd = Color(0xFF3949AB)
private val RoomifyWhite = Color(0xFFFFFFFF)
private val RoomifyWhite95 = Color(0xF2FFFFFF)
private val RoomifyWhite90 = Color(0xE6FFFFFF)
private val RoomifyWhite80 = Color(0xCCFFFFFF)
private val RoomifyWhite70 = Color(0xB3FFFFFF)
private val RoomifyWhite55 = Color(0x8CFFFFFF)
private val RoomifyGreen = Color(0xFF16A34A)
private val RoomifyYellow = Color(0xFFFACC15)
private val RoomifyRed = Color(0xFFDC2626)
private val RoomifyViewedGray = Color(0xFF16A34A)
private val RoomifySavedPink = Color(0xFFE91E63)

private const val ROOMIFY_VIEWED_GRAY = 0xFF16A34A
private const val ROOMIFY_SAVED_PINK = 0xFFE91E63
private const val ROOMIFY_YELLOW = 0xFFFACC15
private const val ROOMIFY_RED = 0xFFDC2626
private const val ROOMIFY_ORANGE = 0xFFD97706

private fun normalizeRoomMapStatus(status: String?): String {
    return when (status?.uppercase()?.trim() ?: "AVAILABLE") {
        "PENDING", "IN_PROCESS", "IN PROCESS", "PROCESSING", "PROCESSED", "RESERVED" -> "PENDING"
        "RENTED", "BOOKED", "OCCUPIED" -> "RENTED"
        else -> "AVAILABLE"
    }
}

/*
 * ============================================================
 * STATUS COLOR
 * ============================================================
 */

private fun statusColor(
    status: String?,
    selected: Boolean,
    isSaved: Boolean = false,
    isViewed: Boolean = false
): Int {
    return when (normalizeRoomMapStatus(status)) {
        "PENDING" -> ROOMIFY_YELLOW.toInt()
        "RENTED" -> ROOMIFY_RED.toInt()
        else -> ROOMIFY_GREEN.toInt()
    }
}

/*
 * ============================================================
 * STATUS TEXT
 * ============================================================
 */

private fun statusText(status: String?): String {
    return when (normalizeRoomMapStatus(status)) {
        "AVAILABLE" -> "Available"
        "PENDING" -> "In Process"
        "RENTED" -> "Rented"
        else -> status?.lowercase()?.replaceFirstChar { it.uppercase() } ?: "Available"
    }
}

/*
 * ============================================================
 * FULL PRICE
 * ============================================================
 */

private fun formatFullPrice(price: Double): String {
    if (!price.isFinite() || price <= 0.0) {
        return "Price on request"
    }
    return CurrencyManager.formatPrice(price)
}

/*
 * ============================================================
 * COMPACT PRICE
 * ============================================================
 */

private fun formatCompactPrice(price: Double): String {
    if (!price.isFinite() || price <= 0.0) {
        return "Price on request"
    }
    return CurrencyManager.formatCompactMapPrice(price)
}

/*
 * ============================================================
 * NUMBER FORMAT HELPERS
 * ============================================================
 */

private fun Int.toStringWithCommas(): String {
    return toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()
}

private fun Double.removeTrailingZeros(): String {
    return if (this % 1.0 == 0.0) {
        toInt().toString()
    } else {
        toString()
    }
}

/*
 * ============================================================
 * ALWAYS-VISIBLE VERTICAL COMPACT PRICE PIN MARKER (1:1 WEB PARITY)
 * ============================================================
 */

private fun drawVerticalPricePinMarker(
    text: String,
    fillColorInt: Int,
    contentColorInt: Int,
    selected: Boolean,
    isBuilding: Boolean,
    countBadgeText: String? = null,
    alpha: Float = 1.0f
): BitmapDescriptor? {
    return try {
        val scale = if (selected) 2.45f else 2.2f

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = contentColorInt
            this.alpha = (255 * alpha).toInt().coerceIn(0, 255)
            textSize = 11.5f * scale
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val padX = 10f * scale
        val rawTextWidth = textPaint.measureText(text)
        val textWidth = if (rawTextWidth.isFinite() && rawTextWidth >= 0f) rawTextWidth else 0f
        val minCardW = if (isBuilding) 48f * scale else 42f * scale
        val cardW = maxOf(minCardW, textWidth + padX * 2f)
        val cardH = 36f * scale
        val tipH = 7f * scale
        val rx = 8f * scale
        val strokeW = if (selected) 3.0f * scale else 1.8f * scale

        val hasBadge = !countBadgeText.isNullOrBlank()
        val marginX = strokeW + (if (hasBadge) 10f * scale else 5f * scale)
        val marginTop = strokeW + (if (hasBadge) 9f * scale else 4f * scale)
        val marginBottom = strokeW + 3f * scale

        val totalW = (cardW + marginX * 2f).roundToInt().coerceAtLeast(100)
        val totalH = (cardH + tipH + marginTop + marginBottom).roundToInt().coerceAtLeast(96)

        val bitmap = createSafeArgbBitmap(totalW, totalH)
        val canvas = Canvas(bitmap)

        val x = (totalW - cardW) / 2f
        val y = marginTop
        val centerX = totalW / 2f
        val cardRight = x + cardW
        val cardBottom = y + cardH
        val tipBottom = cardBottom + tipH

        fun buildPinPath(dy: Float = 0f): Path = Path().apply {
            val top = y + dy
            val bottom = cardBottom + dy
            val tipY = tipBottom + dy
            moveTo(x + rx, top)
            lineTo(cardRight - rx, top)
            arcTo(RectF(cardRight - 2 * rx, top, cardRight, top + 2 * rx), -90f, 90f, false)
            lineTo(cardRight, bottom - rx)
            arcTo(RectF(cardRight - 2 * rx, bottom - 2 * rx, cardRight, bottom), 0f, 90f, false)
            lineTo(centerX + 5f * scale, bottom)
            lineTo(centerX, tipY)
            lineTo(centerX - 5f * scale, bottom)
            lineTo(x + rx, bottom)
            arcTo(RectF(x, bottom - 2 * rx, x + 2 * rx, bottom), 90f, 90f, false)
            lineTo(x, top + rx)
            arcTo(RectF(x, top, x + 2 * rx, top + 2 * rx), 180f, 90f, false)
            close()
        }

        // Drop shadow
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb(((if (selected) 96 else 68) * alpha).toInt().coerceIn(0, 255), 15, 23, 42)
            style = Paint.Style.FILL
        }
        canvas.drawPath(buildPinPath(dy = 2.5f * scale), shadowPaint)

        // Pin body fill
        val bodyPath = buildPinPath(dy = 0f)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColorInt
            this.alpha = (255 * alpha).toInt().coerceIn(0, 255)
            style = Paint.Style.FILL
        }
        canvas.drawPath(bodyPath, fillPaint)

        // Crisp white border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.argb((255 * alpha).toInt().coerceIn(0, 255), 255, 255, 255)
            style = Paint.Style.STROKE
            strokeWidth = strokeW
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(bodyPath, borderPaint)

        // Top row: formatted compact price text
        val textY = y + 14.8f * scale
        canvas.drawText(text, centerX, textY, textPaint)

        // Bottom row: crisp house or multi-unit building icon centered below price
        val iconPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = contentColorInt
            this.alpha = (255 * alpha).toInt().coerceIn(0, 255)
            style = Paint.Style.FILL
        }
        val cutoutPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = fillColorInt
            this.alpha = (255 * alpha).toInt().coerceIn(0, 255)
            style = Paint.Style.FILL
        }

        val iconTop = y + 19.2f * scale
        if (isBuilding) {
            val bw = 10.5f * scale
            val bh = 12.5f * scale
            val bLeft = centerX - bw / 2f
            canvas.drawRoundRect(RectF(bLeft, iconTop, bLeft + bw, iconTop + bh), 1.2f * scale, 1.2f * scale, iconPaint)
            // Base line
            canvas.drawRect(bLeft - 1.2f * scale, iconTop + bh - 1.0f * scale, bLeft + bw + 1.2f * scale, iconTop + bh, iconPaint)
            // Windows grid (3 rows x 2 cols)
            val ww = 2.1f * scale
            val wh = 2.1f * scale
            for (row in 0..2) {
                for (col in 0..1) {
                    val wx = bLeft + 2.0f * scale + col * 4.4f * scale
                    val wy = iconTop + 1.8f * scale + row * 3.2f * scale
                    canvas.drawRect(wx, wy, wx + ww, wy + wh, cutoutPaint)
                }
            }
        } else {
            val hw = 11.5f * scale
            val hh = 7.2f * scale
            val hLeft = centerX - hw / 2f
            val hBottom = iconTop + 12.5f * scale
            val hTop = hBottom - hh
            val roofPath = Path().apply {
                moveTo(centerX, iconTop)
                lineTo(centerX - hw / 2f - 1.6f * scale, hTop + 0.8f * scale)
                lineTo(centerX + hw / 2f + 1.6f * scale, hTop + 0.8f * scale)
                close()
            }
            canvas.drawPath(roofPath, iconPaint)
            canvas.drawRoundRect(RectF(hLeft, hTop + 0.6f * scale, hLeft + hw, hBottom), 1.2f * scale, 1.2f * scale, iconPaint)
            // Door cutout
            canvas.drawRect(centerX - 1.6f * scale, hBottom - 4.2f * scale, centerX + 1.6f * scale, hBottom, cutoutPaint)
        }

        // Top-right unit count badge for multi-unit buildings
        if (hasBadge) {
            val bx = cardRight - 2f * scale
            val by = y + 2f * scale
            val outerR = 9f * scale
            val innerR = 7.5f * scale

            val whiteRingPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                style = Paint.Style.FILL
            }
            canvas.drawCircle(bx, by, outerR, whiteRingPaint)

            val badgeFillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0xFF0F172A.toInt()
                style = Paint.Style.FILL
            }
            canvas.drawCircle(bx, by, innerR, badgeFillPaint)

            val countPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = android.graphics.Color.WHITE
                textSize = 8.5f * scale
                typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                textAlign = Paint.Align.CENTER
            }
            val bTextY = by - ((countPaint.descent() + countPaint.ascent()) / 2f)
            canvas.drawText(countBadgeText!!, bx, bTextY, countPaint)
        }

        safeBitmapDescriptorFromBitmap(bitmap)
    } catch (_: Throwable) {
        null
    }
}

private fun createRouteEtaMarkerIcon(
    durationText: String,
    distanceText: String,
    pillColorInt: Int
): BitmapDescriptor? {
    return try {
        val durPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            textSize = 32f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val distPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFE2E8F0.toInt()
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.LEFT
        }
        val padX = 24f
        val padY = 16f
        val durWidth = durPaint.measureText(durationText).let { if (it.isFinite() && it >= 0f) it else 0f }
        val distWidth = distPaint.measureText(distanceText).let { if (it.isFinite() && it >= 0f) it else 0f }
        val textWidth = maxOf(durWidth, distWidth)
        val width = (textWidth + padX * 2f).toInt().coerceAtLeast(150)
        val height = 98

        val bitmap = createSafeArgbBitmap(width, height)
        val canvas = Canvas(bitmap)

        val rect = RectF(4f, 4f, width - 4f, height - 12f)
        val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x440F172A
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(RectF(6f, 8f, width - 2f, height - 8f), 22f, 22f, shadowPaint)

        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = pillColorInt
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(rect, 22f, 22f, bgPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
            style = Paint.Style.STROKE
            strokeWidth = 3.5f
        }
        canvas.drawRoundRect(rect, 22f, 22f, borderPaint)

        canvas.drawText(durationText, padX, padY + 26f, durPaint)
        canvas.drawText(distanceText, padX, padY + 56f, distPaint)

        safeBitmapDescriptorFromBitmap(bitmap, BitmapDescriptorFactory.HUE_AZURE)
    } catch (_: Throwable) {
        null
    }
}

private fun createPriceMarker(
    room: Room,
    selected: Boolean,
    isSaved: Boolean = false,
    isViewed: Boolean = false,
    currency: org.com.util.Currency = CurrencyManager.selectedCurrency
): BitmapDescriptor? {
    val normStatus = normalizeRoomMapStatus(room.status)
    val colorInt = when (normStatus) {
        "AVAILABLE" -> ROOMIFY_GREEN.toInt()
        "PENDING" -> ROOMIFY_YELLOW.toInt()
        else -> ROOMIFY_RED.toInt()
    }
    val contentColorInt = if (normStatus == "PENDING") 0xFF0F172A.toInt() else android.graphics.Color.WHITE
    val alpha = if (normStatus == "RENTED") 0.85f else 1.0f
    val priceText = CurrencyManager.formatCompactMapPrice(room.price, currency)

    return drawVerticalPricePinMarker(
        text = priceText,
        fillColorInt = colorInt,
        contentColorInt = contentColorInt,
        selected = selected,
        isBuilding = false,
        countBadgeText = null,
        alpha = alpha
    )
}

/*
 * ============================================================
 * BUILDING PRICE MARKER
 * ============================================================
 */

private fun createBuildingPriceMarker(
    buildingRooms: List<Room>,
    selected: Boolean,
    isSaved: Boolean = false,
    isViewed: Boolean = false,
    currency: org.com.util.Currency = CurrencyManager.selectedCurrency
): BitmapDescriptor? {
    val availableRooms = buildingRooms.filter { normalizeRoomMapStatus(it.status) == "AVAILABLE" }
    val inProgressRooms = buildingRooms.filter { normalizeRoomMapStatus(it.status) == "PENDING" }

    val colorInt = when {
        availableRooms.isNotEmpty() -> ROOMIFY_GREEN.toInt()
        inProgressRooms.isNotEmpty() -> ROOMIFY_YELLOW.toInt()
        else -> ROOMIFY_RED.toInt()
    }

    val contentColorInt = if (availableRooms.isEmpty() && inProgressRooms.isNotEmpty()) {
        0xFF0F172A.toInt()
    } else {
        android.graphics.Color.WHITE
    }

    val alpha = if (availableRooms.isEmpty() && inProgressRooms.isEmpty()) 0.85f else 1.0f
    val badgeText = if (buildingRooms.size > 99) "99+" else buildingRooms.size.toString()

    val relevantRooms = when {
        availableRooms.isNotEmpty() -> availableRooms
        inProgressRooms.isNotEmpty() -> inProgressRooms
        else -> buildingRooms
    }

    val minPrice = relevantRooms.map { it.price }.minOrNull() ?: 0.0
    val maxPrice = relevantRooms.map { it.price }.maxOrNull() ?: 0.0
    val rangeText = CurrencyManager.formatCompactMapRange(minPrice, maxPrice, currency)

    return drawVerticalPricePinMarker(
        text = rangeText,
        fillColorInt = colorInt,
        contentColorInt = contentColorInt,
        selected = selected,
        isBuilding = true,
        countBadgeText = badgeText,
        alpha = alpha
    )
}

/*
 * ============================================================
 * CLUSTER MARKER
 * ============================================================
 */

private fun createClusterMarker(count: Int): BitmapDescriptor? {
    return try {
        val size = 120
        val color = 0xFF1A237E.toInt() // Roomify Blue

        val bitmap = createSafeArgbBitmap(size, size)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // White border
        paint.color = android.graphics.Color.WHITE
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, paint)

        // Blue circle
        paint.color = color
        canvas.drawCircle(size / 2f, size / 2f, size / 2f - 8f, paint)

        // Count text
        paint.color = android.graphics.Color.WHITE
        paint.textSize = 42f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textAlign = Paint.Align.CENTER

        canvas.drawText(count.toString(), size / 2f, size / 2f + 15f, paint)

        safeBitmapDescriptorFromBitmap(bitmap, BitmapDescriptorFactory.HUE_BLUE)
    } catch (_: Throwable) {
        null
    }
}

private fun createMarketMarkerIcon(
    marker: MarketMapMarker,
    selected: Boolean
): BitmapDescriptor? {
    return try {
        val width = 220
        val height = 80
        val bitmap = createSafeArgbBitmap(width, height)
        val canvas = Canvas(bitmap)

        val color = if (selected) 0xFFB45309.toInt() else (if (marker.boosted) 0xFFD97706.toInt() else 0xFFF59E0B.toInt())

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = color
            style = Paint.Style.FILL
        }

        val rect = RectF(4f, 4f, (width - 4).toFloat(), (height - 18).toFloat())
        canvas.drawRoundRect(rect, 16f, 16f, paint)

        val pointerPath = Path().apply {
            moveTo((width / 2 - 10).toFloat(), (height - 18).toFloat())
            lineTo((width / 2).toFloat(), (height - 4).toFloat())
            lineTo((width / 2 + 10).toFloat(), (height - 18).toFloat())
            close()
        }
        canvas.drawPath(pointerPath, paint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = 0xFFFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawRoundRect(rect, 16f, 16f, borderPaint)

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            this.color = 0xFFFFFFFF.toInt()
            textSize = 24f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val text = if (marker.type == "ITEM") {
            if (marker.price.isFinite() && marker.price > 0) "${marker.price.toInt()} TZS" else "Item"
        } else if (marker.type == "FUNDI") {
            "Fundi"
        } else {
            "Duka"
        }

        canvas.drawText(text, (width / 2).toFloat(), (height / 2 - 2).toFloat(), textPaint)

        safeBitmapDescriptorFromBitmap(bitmap, BitmapDescriptorFactory.HUE_ORANGE)
    } catch (_: Throwable) {
        null
    }
}

private fun createUserLocationMarkerIcon(): BitmapDescriptor? {
    return try {
        val size = 56
        val bitmap = createSafeArgbBitmap(size, size)
        val canvas = Canvas(bitmap)

        val outerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x332563EB.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 2f, outerPaint)

        val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2563EB.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 4f, innerPaint)

        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawCircle(size / 2f, size / 2f, size / 4f, borderPaint)

        safeBitmapDescriptorFromBitmap(bitmap, BitmapDescriptorFactory.HUE_AZURE)
    } catch (_: Throwable) {
        null
    }
}

/*
 * ============================================================
 * MAIN ANDROID MAP
 * ============================================================
 */

@Composable
actual fun MapContent(
    rooms: List<Room>,
    allRooms: List<Room>,
    selectedRoom: Room?,
    authState: AuthState,
    routingDestination: Room?,
    currentStatusFilter: String,
    shouldFitBounds: Boolean,
    viewedRoomIds: Set<Long>,
    savedRoomIds: Set<Long>,
    mode: String,
    marketMarkers: List<MarketMapMarker>,
    selectedMarketMarker: MarketMapMarker?,
    userLocationLat: Double?,
    userLocationLng: Double?,
    activeRadiusKm: Double?,
    onMarketMarkerSelected: (MarketMapMarker) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onFiltersChange: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Unit,
    onFitBoundsHandled: () -> Unit,
    onClearRoute: () -> Unit,
    onMenuClick: () -> Unit,
    onRoomSelected: (Room) -> Unit,
    onRoomCleared: () -> Unit,
    onViewProperty: (Room) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = LocalContext.current
    remember(context) {
        AndroidMapsInitializer.ensureInitialized(context)
    }

    var isMapLoaded by remember { mutableStateOf(false) }
    var mapViewportSize by remember { mutableStateOf(IntSize.Zero) }
    var hasFramedInitialRooms by remember { mutableStateOf(false) }
    val pinDescriptorCache = remember { mutableMapOf<String, BitmapDescriptor>() }

    fun getCachedDescriptor(cacheKey: String, create: () -> BitmapDescriptor?): BitmapDescriptor? {
        if (!isMapLoaded) return null
        pinDescriptorCache[cacheKey]?.let { return it }
        if (pinDescriptorCache.size >= 256) {
            pinDescriptorCache.clear()
        }
        val created = create()
        if (created != null) {
            pinDescriptorCache[cacheKey] = created
        }
        return created
    }

    val areaSuggestions = remember { mutableStateListOf<String>() }
    LaunchedEffect(Unit) {
        try {
            val suggestions = RoomifyApi.getAreaSuggestions()
            areaSuggestions.clear()
            areaSuggestions.addAll(suggestions)
        } catch (e: Exception) {}
    }

    val cameraPositionState = rememberCameraPositionState {
        position = CameraPosition.fromLatLngZoom(LatLng(-6.7924, 39.2083), 12f)
    }
    val mapScope = rememberCoroutineScope()

    LaunchedEffect(isMapLoaded, rooms, shouldFitBounds) {
        if (!isMapLoaded) return@LaunchedEffect
        val validPoints = rooms
            .filter { isValidMapCoordinate(it.latitude, it.longitude) }
            .map { LatLng(it.latitude, it.longitude) }
        if (shouldFitBounds) {
            cameraPositionState.safeFramePoints(
                points = validPoints,
                viewportWidthPx = mapViewportSize.width,
                viewportHeightPx = mapViewportSize.height,
                desiredPaddingPx = 140,
                emptyFallbackCenter = LatLng(-6.7924, 39.2083),
                emptyFallbackZoom = 12f,
                singleOrMaxZoom = 14f,
                animate = true
            )
            if (validPoints.isNotEmpty()) hasFramedInitialRooms = true
            onFitBoundsHandled()
        } else if (!hasFramedInitialRooms) {
            if (validPoints.isEmpty()) {
                cameraPositionState.safeFramePoints(
                    points = emptyList(),
                    viewportWidthPx = mapViewportSize.width,
                    viewportHeightPx = mapViewportSize.height,
                    emptyFallbackCenter = LatLng(-6.7924, 39.2083),
                    emptyFallbackZoom = 12f,
                    singleOrMaxZoom = 14f,
                    animate = false
                )
            } else {
                cameraPositionState.safeFramePoints(
                    points = validPoints,
                    viewportWidthPx = mapViewportSize.width,
                    viewportHeightPx = mapViewportSize.height,
                    desiredPaddingPx = 140,
                    singleOrMaxZoom = 14f,
                    animate = false
                )
                hasFramedInitialRooms = true
            }
        }
    }

    var locationPermissionGranted by rememberLocationPermissionState(context)
    var locationMessage by remember { mutableStateOf<String?>(null) }
    val myLocationScope = rememberCoroutineScope()
    val fusedLocationClient = remember(context) { LocationServices.getFusedLocationProviderClient(context) }

    fun fetchAndAnimateToUserLocation() {
        if (!hasAndroidLocationPermission(context)) {
            locationPermissionGranted = false
            return
        }
        myLocationScope.launch {
            try {
                if (!hasAndroidLocationPermission(context)) {
                    locationPermissionGranted = false
                    return@launch
                }
                @Suppress("MissingPermission")
                fusedLocationClient.lastLocation.addOnSuccessListener { loc ->
                    if (loc != null && isValidMapCoordinate(loc.latitude, loc.longitude)) {
                        if (isMapLoaded) {
                            myLocationScope.launch {
                                cameraPositionState.safeAnimateZoom(LatLng(loc.latitude, loc.longitude), 15.5f, 800)
                            }
                        }
                    } else {
                        if (!hasAndroidLocationPermission(context)) {
                            locationPermissionGranted = false
                            return@addOnSuccessListener
                        }
                        try {
                            @Suppress("MissingPermission")
                            fusedLocationClient.getCurrentLocation(
                                com.google.android.gms.location.Priority.PRIORITY_BALANCED_POWER_ACCURACY,
                                null
                            ).addOnSuccessListener { freshLoc ->
                                if (freshLoc != null && isValidMapCoordinate(freshLoc.latitude, freshLoc.longitude)) {
                                    if (isMapLoaded) {
                                        myLocationScope.launch {
                                            cameraPositionState.safeAnimateZoom(
                                                LatLng(freshLoc.latitude, freshLoc.longitude),
                                                15.5f,
                                                800
                                            )
                                        }
                                    }
                                } else {
                                    locationMessage = "Unable to fetch current location."
                                }
                            }.addOnFailureListener {
                                locationMessage = "Location request failed."
                            }
                        } catch (_: SecurityException) {
                            locationPermissionGranted = false
                            locationMessage = "Location permission required."
                        } catch (e: Exception) {
                            locationMessage = "Location request failed."
                        }
                    }
                }.addOnFailureListener {
                    locationMessage = "Location error: ${it.message}"
                }
            } catch (_: SecurityException) {
                locationPermissionGranted = false
                locationMessage = "Location permission required."
            } catch (e: Exception) {
                locationMessage = "Location error: ${e.message}"
            }
        }
    }

    val locationPermissionLauncher = androidx.activity.compose.rememberLauncherForActivityResult(
        contract = androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val isGranted = permissions[android.Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[android.Manifest.permission.ACCESS_COARSE_LOCATION] == true
        locationPermissionGranted = isGranted
        if (isGranted) {
            fetchAndAnimateToUserLocation()
        } else {
            locationMessage = "Location permission denied."
        }
    }

    fun requestLocationOrAnimate() {
        if (locationPermissionGranted) {
            fetchAndAnimateToUserLocation()
        } else {
            locationPermissionLauncher.launch(
                arrayOf(
                    android.Manifest.permission.ACCESS_FINE_LOCATION,
                    android.Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    // React to "Near Me" taps from inside the Hamburger drawer
    LaunchedEffect(MapLocationTrigger.requestCount) {
        if (MapLocationTrigger.requestCount > 0) {
            requestLocationOrAnimate()
        }
    }

    var isSatelliteMode by remember { mutableStateOf(false) }
    var localRouteOverride by remember(routingDestination?.id) { mutableStateOf<Room?>(null) }
    val activeRoutingDest = localRouteOverride ?: routingDestination

    var routeOriginLatLng by remember(activeRoutingDest?.id) { mutableStateOf<LatLng?>(null) }
    var routeDestLatLng by remember(activeRoutingDest?.id) { mutableStateOf<LatLng?>(null) }
    var routeOriginLabel by remember(activeRoutingDest?.id) { mutableStateOf("Your location") }
    var routeDestTitle by remember(activeRoutingDest?.id) { mutableStateOf("Selected Property") }
    var routeDestAddress by remember(activeRoutingDest?.id) { mutableStateOf("") }
    var activeTravelMode by remember(activeRoutingDest?.id) { mutableStateOf(DirectionTravelMode.BEST) }
    var routeOptions by remember(activeRoutingDest?.id) { mutableStateOf<List<RoadRouteOption>>(emptyList()) }
    var selectedRouteIndex by remember(activeRoutingDest?.id) { mutableStateOf(0) }
    var isLoadingRoutes by remember(activeRoutingDest?.id) { mutableStateOf(false) }
    var driveEtaLabel by remember(activeRoutingDest?.id) { mutableStateOf<String?>(null) }
    var walkEtaLabel by remember(activeRoutingDest?.id) { mutableStateOf<String?>(null) }

    LaunchedEffect(activeRoutingDest?.id) {
        if (activeRoutingDest == null) {
            routeOriginLatLng = null
            routeDestLatLng = null
            routeOptions = emptyList()
            selectedRouteIndex = 0
            return@LaunchedEffect
        }
        if (isValidMapCoordinate(activeRoutingDest.latitude, activeRoutingDest.longitude)) {
            routeDestTitle = activeRoutingDest.title ?: "Selected Property"
            routeDestAddress = activeRoutingDest.locationSummary
            routeOriginLabel = "Your location"
            routeDestLatLng = LatLng(activeRoutingDest.latitude, activeRoutingDest.longitude)
            activeTravelMode = DirectionTravelMode.BEST
            selectedRouteIndex = 0

            val fallbackOrigin = if (userLocationLat != null && userLocationLng != null &&
                isValidMapCoordinate(userLocationLat, userLocationLng)
            ) {
                LatLng(userLocationLat, userLocationLng)
            } else {
                LatLng(-6.7924, 39.2083)
            }
            val resolvedOrigin = if (hasAndroidLocationPermission(context)) {
                try {
                    val client = LocationServices.getFusedLocationProviderClient(context)
                    @Suppress("MissingPermission")
                    val loc = suspendCancellableCoroutine<Location?> { continuation ->
                        client.lastLocation.addOnSuccessListener { l ->
                            if (continuation.isActive) continuation.resume(l)
                        }.addOnFailureListener {
                            if (continuation.isActive) continuation.resume(null)
                        }
                    }
                    if (loc != null && isValidMapCoordinate(loc.latitude, loc.longitude)) {
                        LatLng(loc.latitude, loc.longitude)
                    } else {
                        fallbackOrigin
                    }
                } catch (_: SecurityException) {
                    locationPermissionGranted = false
                    fallbackOrigin
                } catch (_: Exception) {
                    fallbackOrigin
                }
            } else {
                fallbackOrigin
            }
            routeOriginLatLng = resolvedOrigin
        }
    }

    LaunchedEffect(routeOriginLatLng, routeDestLatLng, activeTravelMode) {
        val orig = routeOriginLatLng ?: return@LaunchedEffect
        val dest = routeDestLatLng ?: return@LaunchedEffect

        isLoadingRoutes = true
        selectedRouteIndex = 0

        val engineMode = if (activeTravelMode == DirectionTravelMode.BEST) DirectionTravelMode.DRIVING else activeTravelMode
        val fetched = RoadDirectionsService.fetchRoutes(
            originLat = orig.latitude,
            originLng = orig.longitude,
            destLat = dest.latitude,
            destLng = dest.longitude,
            mode = engineMode
        )

        val resolvedRoutes = if (fetched.isNotEmpty()) {
            fetched
        } else if (activeTravelMode == DirectionTravelMode.TRANSIT) {
            emptyList()
        } else {
            listOf(
                RoadDirectionsService.buildFallbackDirectRoute(
                    originLat = orig.latitude,
                    originLng = orig.longitude,
                    destLat = dest.latitude,
                    destLng = dest.longitude,
                    mode = engineMode
                )
            )
        }
        routeOptions = resolvedRoutes
        isLoadingRoutes = false

        if (resolvedRoutes.isNotEmpty() && activeTravelMode != DirectionTravelMode.TRANSIT) {
            val fastest = resolvedRoutes.first()
            if (engineMode == DirectionTravelMode.DRIVING) {
                driveEtaLabel = RoadDirectionsService.formatCompactTabDuration(fastest.durationMinutes)
            } else if (engineMode == DirectionTravelMode.WALKING) {
                walkEtaLabel = RoadDirectionsService.formatCompactTabDuration(fastest.durationMinutes)
            }
        }

        // Prefetch opposite mode ETA for mode tabs
        val secondaryMode = if (engineMode == DirectionTravelMode.WALKING) DirectionTravelMode.DRIVING else DirectionTravelMode.WALKING
        launch {
            val sec = RoadDirectionsService.fetchRoutes(orig.latitude, orig.longitude, dest.latitude, dest.longitude, secondaryMode)
            sec.firstOrNull()?.let { firstSec ->
                val lbl = RoadDirectionsService.formatCompactTabDuration(firstSec.durationMinutes)
                if (secondaryMode == DirectionTravelMode.WALKING) walkEtaLabel = lbl else driveEtaLabel = lbl
            }
        }

        if (isMapLoaded) {
            val allRoutePoints = buildList {
                add(orig)
                add(dest)
                resolvedRoutes.forEach { r ->
                    r.points.forEach { pt -> add(LatLng(pt.latitude, pt.longitude)) }
                }
            }
            cameraPositionState.safeFramePoints(
                points = allRoutePoints,
                viewportWidthPx = mapViewportSize.width,
                viewportHeightPx = mapViewportSize.height,
                desiredPaddingPx = 140,
                singleOrMaxZoom = 16f,
                animate = true
            )
        }
    }

    var searchQuery by remember { mutableStateOf("") }

    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isMapLoaded, selectedRoom?.id) {
        if (!isMapLoaded) return@LaunchedEffect
        selectedRoom?.let { room ->
            if (isValidMapCoordinate(room.latitude, room.longitude)) {
                cameraPositionState.safeAnimateZoom(LatLng(room.latitude, room.longitude), 15.5f, 700)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { mapViewportSize = it }
    ) {
        val isCompactViewport = maxWidth < 840.dp
        val strings = LocalRoomifyStrings.current
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                mapType = if (isSatelliteMode) MapType.HYBRID else MapType.NORMAL,
                isBuildingEnabled = true,
                isIndoorEnabled = true,
                isTrafficEnabled = false,
                isMyLocationEnabled = isMapLoaded && locationPermissionGranted && hasAndroidLocationPermission(context),
                minZoomPreference = 10f,
                mapStyleOptions = null
            ),
            uiSettings = MapUiSettings(
                scrollGesturesEnabled = true,
                zoomGesturesEnabled = true,
                rotationGesturesEnabled = true,
                tiltGesturesEnabled = true,
                zoomControlsEnabled = false,
                compassEnabled = true,
                myLocationButtonEnabled = false,
                mapToolbarEnabled = false
            ),
            onMapLoaded = {
                isMapLoaded = true
            },
            onMapClick = {
                if (activeRoutingDest == null) {
                    onRoomCleared()
                }
            }
        ) {
            if (isMapLoaded) {
                // User Current Location Pulse Marker
                if (userLocationLat != null && userLocationLng != null &&
                    isValidMapCoordinate(userLocationLat, userLocationLng)
                ) {
                    val userPos = LatLng(userLocationLat, userLocationLng)
                    val userIcon = getCachedDescriptor("__user_loc__") {
                        createUserLocationMarkerIcon()
                    }
                    Marker(
                        state = remember { MarkerState(position = userPos) }.apply {
                            if (position != userPos) position = userPos
                        },
                        icon = userIcon,
                        title = "My Location"
                    )
                }

                // Google Maps-style Route Polylines (alternatives + active + midpoint ETA pill)
                val currentOrig = routeOriginLatLng
                val currentDest = routeDestLatLng
                if (activeRoutingDest != null && currentOrig != null && currentDest != null) {
                    val origIcon = getCachedDescriptor("__user_loc__") {
                        createUserLocationMarkerIcon()
                    }
                    Marker(
                        state = remember { MarkerState(position = currentOrig) }.apply {
                            if (position != currentOrig) position = currentOrig
                        },
                        icon = origIcon,
                        title = routeOriginLabel
                    )
                    Marker(
                        state = remember { MarkerState(position = currentDest) }.apply {
                            if (position != currentDest) position = currentDest
                        },
                        title = routeDestTitle
                    )

                    val safeIdx = selectedRouteIndex.coerceIn(0, (routeOptions.size - 1).coerceAtLeast(0))
                    val activeRouteColor = when (activeTravelMode) {
                        DirectionTravelMode.WALKING -> Color(0xFF059669)
                        DirectionTravelMode.TRANSIT -> Color(0xFF0D9488)
                        else -> Color(0xFF1A73E8)
                    }
                    val activePillInt = when (activeTravelMode) {
                        DirectionTravelMode.WALKING -> 0xFF059669.toInt()
                        DirectionTravelMode.TRANSIT -> 0xFF0D9488.toInt()
                        else -> 0xFF1A73E8.toInt()
                    }

                    // Draw alternative routes first
                    routeOptions.forEachIndexed { idx, route ->
                        if (idx != safeIdx && route.points.size >= 2) {
                            val pts = route.points.map { LatLng(it.latitude, it.longitude) }
                            Polyline(
                                points = pts,
                                color = Color(0xFFCBD5E1),
                                width = 16f,
                                zIndex = 2f,
                                clickable = true,
                                onClick = { selectedRouteIndex = idx }
                            )
                            Polyline(
                                points = pts,
                                color = Color(0xFF94A3B8),
                                width = 10f,
                                zIndex = 3f,
                                clickable = true,
                                onClick = { selectedRouteIndex = idx }
                            )
                        }
                    }

                    // Draw active route on top + floating ETA pill
                    val selectedOption = routeOptions.getOrNull(safeIdx)
                    if (selectedOption != null && selectedOption.points.size >= 2) {
                        val activePts = selectedOption.points.map { LatLng(it.latitude, it.longitude) }
                        Polyline(
                            points = activePts,
                            color = Color.White,
                            width = 18f,
                            zIndex = 4f
                        )
                        Polyline(
                            points = activePts,
                            color = activeRouteColor,
                            width = 11f,
                            zIndex = 5f
                        )
                        val midPoint = activePts[activePts.size / 2]
                        val etaKey = "eta_${selectedOption.durationText}_${selectedOption.distanceText}_${activePillInt}"
                        val etaIcon = getCachedDescriptor(etaKey) {
                            createRouteEtaMarkerIcon(
                                durationText = selectedOption.durationText,
                                distanceText = selectedOption.distanceText,
                                pillColorInt = activePillInt
                            )
                        }
                        Marker(
                            state = remember { MarkerState(position = midPoint) }.apply {
                                if (position != midPoint) position = midPoint
                            },
                            icon = etaIcon,
                            zIndex = 10f,
                            title = "${selectedOption.durationText} • ${selectedOption.distanceText}"
                        )
                    }
                }

                if (mode == "market") {
                    marketMarkers.filter { isValidMapCoordinate(it.latitude, it.longitude) }.forEach { mm ->
                        val markerKey = mm.id.ifBlank { "${mm.type}_${mm.latitude}_${mm.longitude}_${mm.name}" }
                        key(markerKey) {
                            val isSelected = selectedMarketMarker?.id == mm.id
                            val mmPos = LatLng(mm.latitude, mm.longitude)
                            val priceKey = if (mm.price.isFinite()) mm.price.toLong() else 0L
                            val mmIcon = getCachedDescriptor("${priceKey}_${mm.type.uppercase()}_1_${isSelected}") {
                                createMarketMarkerIcon(mm, isSelected)
                            }
                            Marker(
                                state = remember(markerKey) { MarkerState(position = mmPos) }.apply {
                                    if (position != mmPos) position = mmPos
                                },
                                icon = mmIcon,
                                title = mm.name,
                                onClick = {
                                    onMarketMarkerSelected(mm)
                                    true
                                }
                            )
                        }
                    }
                } else {
                    // Always-visible vertical compact price pin markers at ALL zoom levels (1:1 Web parity)
                    val buildingMap = rooms.filter { isValidMapCoordinate(it.latitude, it.longitude) }
                        .groupBy { room ->
                            if (room.propertyId != null && room.propertyId > 0L) {
                                "prop_${room.propertyId}"
                            } else {
                                "room_${room.id}"
                            }
                        }

                    val activeCurrency = CurrencyManager.selectedCurrency

                    buildingMap.forEach { (buildingKey, groupRooms) ->
                        if (groupRooms.size > 1 || (groupRooms.firstOrNull()?.propertyId != null && (groupRooms.firstOrNull()?.propertyId ?: 0L) > 0L)) {
                            key(buildingKey) {
                                val first = groupRooms.first()
                                val pos = LatLng(first.latitude, first.longitude)
                                val isSelected = groupRooms.any { it.id == selectedRoom?.id }
                                val isSaved = groupRooms.any { savedRoomIds.contains(it.id ?: -1L) }
                                val isViewed = groupRooms.any { viewedRoomIds.contains(it.id ?: -1L) }
                                val primaryRoom = groupRooms.firstOrNull { it.status.equals("AVAILABLE", ignoreCase = true) } ?: first

                                val availableRooms = groupRooms.filter { normalizeRoomMapStatus(it.status) == "AVAILABLE" }
                                val inProgressRooms = groupRooms.filter { normalizeRoomMapStatus(it.status) == "PENDING" }
                                val buildingStatus = when {
                                    availableRooms.isNotEmpty() -> "AVAILABLE"
                                    inProgressRooms.isNotEmpty() -> "PENDING"
                                    else -> "RENTED"
                                }
                                val relevantRooms = when {
                                    availableRooms.isNotEmpty() -> availableRooms
                                    inProgressRooms.isNotEmpty() -> inProgressRooms
                                    else -> groupRooms
                                }
                                val minPrice = relevantRooms.map { it.price }.minOrNull() ?: 0.0
                                val maxPrice = relevantRooms.map { it.price }.maxOrNull() ?: 0.0
                                val rangeText = CurrencyManager.formatCompactMapRange(minPrice, maxPrice, activeCurrency)
                                val unitCount = groupRooms.size
                                val cacheKey = "${rangeText}_${buildingStatus}_${unitCount}_${isSelected}_${activeCurrency.name}"

                                val markerIcon = getCachedDescriptor(cacheKey) {
                                    createBuildingPriceMarker(groupRooms, isSelected, isSaved, isViewed, activeCurrency)
                                }

                                Marker(
                                    state = remember(buildingKey) { MarkerState(position = pos) }.apply {
                                        if (position != pos) position = pos
                                    },
                                    icon = markerIcon,
                                    anchor = Offset(0.5f, 1.0f),
                                    title = first.title ?: "Building",
                                    onClick = {
                                        onRoomSelected(primaryRoom)
                                        true
                                    }
                                )
                            }
                        } else {
                            val room = groupRooms.first()
                            val singleKey = "single_${room.id ?: "${room.latitude}_${room.longitude}"}"
                            key(singleKey) {
                                val pos = LatLng(room.latitude, room.longitude)
                                val isSelected = selectedRoom?.id == room.id
                                val isSaved = savedRoomIds.contains(room.id ?: -1L)
                                val isViewed = viewedRoomIds.contains(room.id ?: -1L)
                                val normStatus = normalizeRoomMapStatus(room.status)
                                val priceText = CurrencyManager.formatCompactMapPrice(room.price, activeCurrency)
                                val cacheKey = "${priceText}_${normStatus}_1_${isSelected}_${activeCurrency.name}"

                                val markerIcon = getCachedDescriptor(cacheKey) {
                                    createPriceMarker(room, isSelected, isSaved, isViewed, activeCurrency)
                                }

                                Marker(
                                    state = remember(singleKey) { MarkerState(position = pos) }.apply {
                                        if (position != pos) position = pos
                                    },
                                    icon = markerIcon,
                                    anchor = Offset(0.5f, 1.0f),
                                    title = room.title ?: "Room",
                                    onClick = {
                                        onRoomSelected(room)
                                        true
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Satellite / Map Layers Toggle Button (Desktop/Tablet Bottom-Start; mobile uses Row 2 under Search bar)
        if (!isCompactViewport) {
            Button(
                onClick = { isSatelliteMode = !isSatelliteMode },
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .navigationBarsPadding()
                    .padding(
                        bottom = when {
                            activeRoutingDest != null -> 405.dp
                            selectedRoom != null -> 285.dp
                            else -> 18.dp
                        },
                        start = 16.dp
                    )
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = if (isSatelliteMode) Color(0xFF0F172A) else Color(0xFF142170),
                    contentColor = Color.White
                ),
                border = if (isSatelliteMode) BorderStroke(1.5.dp, Color(0xFF38BDF8)) else null,
                elevation = ButtonDefaults.buttonElevation(
                    defaultElevation = 4.dp,
                    pressedElevation = 6.dp
                ),
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = strings.marketMapSatelliteLabel,
                    tint = if (isSatelliteMode) Color(0xFF38BDF8) else Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (isSatelliteMode) strings.marketMapViewLabel else strings.marketMapSatelliteLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    softWrap = false
                )
            }
        }

        // My Location Button
        FloatingActionButton(
            onClick = {
                requestLocationOrAnimate()
            },
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .navigationBarsPadding()
                .padding(
                    bottom = when {
                        activeRoutingDest != null -> 405.dp
                        selectedRoom != null -> 285.dp
                        else -> 18.dp
                    },
                    end = 16.dp
                ),
            containerColor = Color.White,
            contentColor = RoomifyGradientStart,
            shape = CircleShape,
            elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 6.dp)
        ) {
            Icon(
                imageVector = Icons.Default.MyLocation,
                contentDescription = strings.nearbyMe,
                modifier = Modifier.size(24.dp)
            )
        }

        if (activeRoutingDest == null) {
            MapHeader(
                searchQuery = searchQuery,
                currentStatusFilter = currentStatusFilter,
                isSatelliteMode = isSatelliteMode,
                onToggleSatellite = { isSatelliteMode = !isSatelliteMode },
                onStatusFilterChange = onStatusFilterChange,
                onFiltersChange = onFiltersChange,
                onMenuClick = onMenuClick,
                onSearchChange = { searchQuery = it },
                onSearchClick = { searchFocusRequester.requestFocus() },
                onZoomToLocationName = { locationName ->
                    if (locationName.isNotBlank()) {
                        mapScope.launch(kotlinx.coroutines.Dispatchers.IO) {
                            try {
                                val geocoder = android.location.Geocoder(context, java.util.Locale.getDefault())
                                @Suppress("DEPRECATION")
                                val results = geocoder.getFromLocationName("$locationName, Tanzania", 1)
                                    ?.takeIf { it.isNotEmpty() }
                                    ?: geocoder.getFromLocationName(locationName, 1)
                                if (!results.isNullOrEmpty()) {
                                    val target = LatLng(results[0].latitude, results[0].longitude)
                                    kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Main) {
                                        if (isMapLoaded) {
                                            cameraPositionState.safeAnimateZoom(target, 15.5f, 900)
                                        }
                                    }
                                }
                            } catch (_: Exception) {
                            }
                        }
                    }
                },
                onZoomToCoordinates = { targetLat, targetLng ->
                    mapScope.launch {
                        if (isMapLoaded) {
                            cameraPositionState.safeAnimateZoom(LatLng(targetLat, targetLng), 15.5f, 850)
                        }
                    }
                },
                searchFocusRequester = searchFocusRequester
            )
        }

        if (activeRoutingDest == null) {
            selectedRoom?.let { room ->
                val sourceRooms = if (allRooms.isNotEmpty()) allRooms else rooms
                val buildingUnits = remember(room.id, sourceRooms) {
                    val propId = room.propertyId
                    val matching = if (propId != null && propId > 0L) {
                        sourceRooms.filter { it.propertyId == propId }
                    } else {
                        sourceRooms.filter {
                            kotlin.math.abs(it.latitude - room.latitude) < 0.0001 &&
                                kotlin.math.abs(it.longitude - room.longitude) < 0.0001
                        }
                    }
                    if (matching.size > 1) matching else listOf(room)
                }
                RoomPropertyPopup(
                    room = room,
                    buildingRooms = buildingUnits,
                    onClose = { onRoomCleared() },
                    onSelectRoom = { unit -> onRoomSelected(unit) },
                    onViewProperty = { target -> onViewProperty(target) },
                    onDirections = { target ->
                        onRoomCleared()
                        localRouteOverride = target
                    }
                )
            }
        }

        if (activeRoutingDest != null) {
            val origLat = routeOriginLatLng?.latitude ?: -6.7924
            val origLng = routeOriginLatLng?.longitude ?: 39.2083
            val destLat = routeDestLatLng?.latitude ?: activeRoutingDest.latitude
            val destLng = routeDestLatLng?.longitude ?: activeRoutingDest.longitude

            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val isExpanded = maxWidth >= 840.dp
                val cardModifier = if (isExpanded) {
                    Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(top = 14.dp, start = 16.dp)
                        .width(388.dp)
                } else {
                    Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 14.dp, start = 12.dp, end = 12.dp)
                        .fillMaxWidth()
                }

                org.com.ui.components.LiveRouteSummaryCard(
                    originLabel = routeOriginLabel,
                    destinationRoom = activeRoutingDest,
                    originLat = origLat,
                    originLng = origLng,
                    destLat = destLat,
                    destLng = destLng,
                    destinationTitle = routeDestTitle,
                    destinationAddress = routeDestAddress,
                    activeMode = activeTravelMode,
                    routes = routeOptions,
                    selectedRouteIndex = selectedRouteIndex,
                    isLoadingRoutes = isLoadingRoutes,
                    driveEtaLabel = driveEtaLabel,
                    walkEtaLabel = walkEtaLabel,
                    onModeSelected = { newMode ->
                        activeTravelMode = newMode
                    },
                    onSelectRoute = { idx ->
                        selectedRouteIndex = idx
                    },
                    onOriginSubmit = { query ->
                        mapScope.launch {
                            val geocoded = RoadDirectionsService.geocodePlaceTanzania(query)
                            if (geocoded != null) {
                                routeOriginLabel = query
                                routeOriginLatLng = LatLng(geocoded.first, geocoded.second)
                            }
                        }
                    },
                    onUseGpsOrigin = {
                        mapScope.launch {
                            if (!hasAndroidLocationPermission(context)) {
                                locationPermissionGranted = false
                                return@launch
                            }
                            try {
                                val client = LocationServices.getFusedLocationProviderClient(context)
                                @Suppress("MissingPermission")
                                val loc = suspendCancellableCoroutine<Location?> { cont ->
                                    client.lastLocation.addOnSuccessListener { l ->
                                        if (cont.isActive) cont.resume(l)
                                    }.addOnFailureListener {
                                        if (cont.isActive) cont.resume(null)
                                    }
                                }
                                if (loc != null && isValidMapCoordinate(loc.latitude, loc.longitude)) {
                                    routeOriginLabel = "Your location"
                                    routeOriginLatLng = LatLng(loc.latitude, loc.longitude)
                                }
                            } catch (_: SecurityException) {
                                locationPermissionGranted = false
                            } catch (_: Exception) {}
                        }
                    },
                    onSwapEndpoints = {
                        val oldOrig = routeOriginLatLng
                        val oldDest = routeDestLatLng
                        val oldOrigLabel = routeOriginLabel
                        val oldDestTitle = routeDestTitle
                        if (oldOrig != null && oldDest != null) {
                            routeOriginLatLng = oldDest
                            routeDestLatLng = oldOrig
                            routeOriginLabel = oldDestTitle
                            routeDestTitle = oldOrigLabel
                            routeDestAddress = ""
                        }
                    },
                    onPreviewRoute = { idx ->
                        if (isMapLoaded) {
                            val chosen = routeOptions.getOrNull(idx)
                            val pts = buildList {
                                add(LatLng(origLat, origLng))
                                add(LatLng(destLat, destLng))
                                chosen?.points?.forEach { p -> add(LatLng(p.latitude, p.longitude)) }
                            }
                            mapScope.launch {
                                cameraPositionState.safeFramePoints(
                                    points = pts,
                                    viewportWidthPx = mapViewportSize.width,
                                    viewportHeightPx = mapViewportSize.height,
                                    desiredPaddingPx = 120,
                                    singleOrMaxZoom = 16f,
                                    animate = true
                                )
                            }
                        }
                    },
                    onRecenter = {
                        if (isMapLoaded) {
                            val pts = buildList {
                                add(LatLng(origLat, origLng))
                                add(LatLng(destLat, destLng))
                                routeOptions.forEach { r ->
                                    r.points.forEach { p -> add(LatLng(p.latitude, p.longitude)) }
                                }
                            }
                            mapScope.launch {
                                cameraPositionState.safeFramePoints(
                                    points = pts,
                                    viewportWidthPx = mapViewportSize.width,
                                    viewportHeightPx = mapViewportSize.height,
                                    desiredPaddingPx = 120,
                                    singleOrMaxZoom = 16f,
                                    animate = true
                                )
                            }
                        }
                    },
                    onEndRoute = {
                        localRouteOverride = null
                        routeOriginLatLng = null
                        routeDestLatLng = null
                        routeOptions = emptyList()
                        onClearRoute()
                    },
                    modifier = cardModifier
                )
            }
        }
    }
}

/*
 * ============================================================
 * HELPER FOR SEARCH QUERY PARSING
 * ============================================================
 */
fun parseSearchQuery(query: String): Triple<String?, Double?, String?> {
    if (query.isBlank()) return Triple(null, null, null)

    val validTypes = listOf("SINGLE ROOM", "SELF-CONTAINED", "APARTMENT", "HOUSE", "OFFICE / FRAME", "OFFICE", "FRAME", "STUDIO", "ROOM")
    var extractedType: String? = null
    var extractedPrice: Double? = null
    val locationTokens = mutableListOf<String>()

    val parts = if (query.contains(",")) {
        query.split(",").map { it.trim() }
    } else {
        query.split("\\s+".toRegex()).map { it.trim() }
    }

    for (part in parts) {
        if (part.isBlank()) continue

        val matchedType = validTypes.find { it.equals(part, ignoreCase = true) }
        if (matchedType != null && extractedType == null) {
            extractedType = matchedType
            continue
        }

        val cleanPart = part.replace("TZS", "", ignoreCase = true)
            .replace("USD", "", ignoreCase = true)
            .replace("$", "")
            .replace(",", "")
            .trim()

        val parsedPrice = when {
            cleanPart.lowercase().endsWith("k") -> {
                cleanPart.dropLast(1).toDoubleOrNull()?.let { it * 1_000.0 }
            }
            cleanPart.lowercase().endsWith("m") -> {
                cleanPart.dropLast(1).toDoubleOrNull()?.let { it * 1_000_000.0 }
            }
            else -> cleanPart.toDoubleOrNull()
        }

        if (parsedPrice != null && parsedPrice > 0 && extractedPrice == null) {
            extractedPrice = parsedPrice
            continue
        }

        locationTokens.add(part)
    }

    val extractedArea = locationTokens.joinToString(" ").ifBlank { null }
    return Triple(extractedArea, extractedPrice, extractedType)
}

/*
 * ============================================================
 * MAP HEADER
 * ============================================================
 */

@Composable
private fun MapHeader(
    searchQuery: String,
    currentStatusFilter: String,
    isSatelliteMode: Boolean = false,
    onToggleSatellite: () -> Unit = {},
    onStatusFilterChange: (String) -> Unit,
    onFiltersChange: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Unit,
    onMenuClick: () -> Unit,
    onSearchChange: (String) -> Unit,
    onSearchClick: () -> Unit,
    onZoomToLocationName: (String) -> Unit = {},
    onZoomToCoordinates: (Double, Double) -> Unit = { _, _ -> },
    searchFocusRequester: FocusRequester
) {
    val strings = LocalRoomifyStrings.current
    var showSuggestions by remember { mutableStateOf(false) }

    val suggestionBundle = remember(searchQuery) {
        if (searchQuery.isNotBlank()) PlaceSuggestionEngine.suggest(searchQuery)
        else PlaceSuggestionBundle(emptyList(), emptyList(), false)
    }

    val triggerFilter = {
        showSuggestions = false
        val (area, price, type) = parseSearchQuery(searchQuery)
        onFiltersChange(type, area, price, currentStatusFilter)
        if (!area.isNullOrBlank()) {
            val topExact = suggestionBundle.primary.firstOrNull {
                it.name.equals(area, ignoreCase = true)
            }
            if (topExact != null) {
                onZoomToCoordinates(topExact.lat, topExact.lng)
            } else {
                onZoomToLocationName(area)
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(top = 12.dp)
    ) {
        val isCompactMap = maxWidth < 840.dp
        val hasSuggestions = suggestionBundle.primary.isNotEmpty() || suggestionBundle.related.isNotEmpty()
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1 — Hamburger (44dp) + Full-width Search Bar (44dp on mobile, 48dp on tablet/desktop)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(if (isCompactMap) 8.dp else 10.dp)
            ) {
                if (isCompactMap) {
                    Surface(
                        onClick = onMenuClick,
                        modifier = Modifier
                            .size(44.dp)
                            .shadow(elevation = 6.dp, shape = RoundedCornerShape(12.dp)),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Menu,
                                contentDescription = strings.filters,
                                tint = RoomifyGradientStart,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }

                /* SEARCH BAR */
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .height(if (isCompactMap) 44.dp else 48.dp)
                        .shadow(
                            elevation = if (isCompactMap) 6.dp else 8.dp,
                            shape = RoundedCornerShape(if (isCompactMap) 12.dp else 16.dp)
                        ),
                    shape = RoundedCornerShape(if (isCompactMap) 12.dp else 16.dp),
                    color = RoomifyWhite.copy(alpha = 0.96f),
                    border = BorderStroke(1.dp, Color(0xFFBDBDBD))
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = if (isCompactMap) 12.dp else 14.dp)
                            .clickable(onClick = onSearchClick),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.Search,
                            contentDescription = "Search",
                            tint = RoomifyGradientStart.copy(alpha = 0.78f),
                            modifier = Modifier
                                .size(if (isCompactMap) 20.dp else 22.dp)
                                .clickable { triggerFilter() }
                        )

                        Spacer(modifier = Modifier.width(if (isCompactMap) 8.dp else 10.dp))

                        BasicTextField(
                            value = searchQuery,
                            onValueChange = {
                                onSearchChange(it)
                                showSuggestions = it.isNotBlank()
                            },
                            modifier = Modifier
                                .weight(1f)
                                .focusRequester(searchFocusRequester)
                                .focusable(),
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                            keyboardActions = KeyboardActions(onSearch = { triggerFilter() }),
                            textStyle = TextStyle(
                                color = RoomifyGradientStart,
                                fontSize = if (isCompactMap) 13.5.sp else 14.sp,
                                fontWeight = FontWeight.Medium
                            ),
                            decorationBox = { innerTextField ->
                                Box {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            text = strings.searchPlaceholder,
                                            color = RoomifyGradientStart.copy(alpha = 0.52f),
                                            fontSize = 13.sp,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    innerTextField()
                                }
                            }
                        )

                        if (searchQuery.isNotEmpty()) {
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .clickable {
                                        showSuggestions = false
                                        onSearchChange("")
                                        onFiltersChange(null, null, null, currentStatusFilter)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Close,
                                    contentDescription = "Clear search",
                                    tint = RoomifyGradientStart.copy(alpha = 0.70f),
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Row 2 — Right-aligned Satellite pill cleanly below Row 1 (empty space to the left stays draggable)
            if (isCompactMap && !(showSuggestions && hasSuggestions)) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 8.dp, end = 12.dp)
                ) {
                    Button(
                        onClick = onToggleSatellite,
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .height(38.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = if (isSatelliteMode) Color(0xFF0F172A) else Color(0xFF142170),
                            contentColor = Color.White
                        ),
                        border = if (isSatelliteMode) BorderStroke(1.5.dp, Color(0xFF38BDF8)) else null,
                        elevation = ButtonDefaults.buttonElevation(
                            defaultElevation = 4.dp,
                            pressedElevation = 6.dp
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Layers,
                            contentDescription = strings.marketMapSatelliteLabel,
                            tint = if (isSatelliteMode) Color(0xFF38BDF8) else Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = if (isSatelliteMode) strings.marketMapViewLabel else strings.marketMapSatelliteLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (showSuggestions && hasSuggestions) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .heightIn(max = 320.dp)
                    .shadow(elevation = 10.dp, shape = RoundedCornerShape(16.dp)),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, Color(0xFFD5E0F0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(vertical = 6.dp)
                ) {
                    if (suggestionBundle.primary.isNotEmpty()) {
                        Text(
                            text = "MATCHING AREAS & PLACES",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF64748B),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFF8FAFC))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                        suggestionBundle.primary.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSuggestions = false
                                        onSearchChange(item.name)
                                        onFiltersChange(null, item.name, null, currentStatusFilter)
                                        onZoomToCoordinates(item.lat, item.lng)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = RoomifyGradientStart,
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF64748B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }

                    if (suggestionBundle.related.isNotEmpty()) {
                        Text(
                            text = "RELATED & NEARBY AREAS",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF92400E),
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color(0xFFFFFBEB))
                                .padding(horizontal = 14.dp, vertical = 6.dp)
                        )
                        suggestionBundle.related.forEach { item ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        showSuggestions = false
                                        onSearchChange(item.name)
                                        onFiltersChange(null, item.name, null, currentStatusFilter)
                                        onZoomToCoordinates(item.lat, item.lng)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Default.LocationOn,
                                    contentDescription = null,
                                    tint = Color(0xFFD97706),
                                    modifier = Modifier.size(18.dp)
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.name,
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = item.subtitle,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF64748B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
        }
    }
}

/*
 * ============================================================
 * ROOM PROPERTY POPUP
 * ============================================================
 */

@Composable
private fun RoomPropertyPopup(
    room: Room,
    buildingRooms: List<Room> = listOf(room),
    onClose: () -> Unit,
    onSelectRoom: (Room) -> Unit = {},
    onViewProperty: (Room) -> Unit,
    onDirections: (Room) -> Unit = {}
) {
    val isBulkHouse = buildingRooms.size > 1
    val buildingKey = remember(room.propertyId, room.latitude, room.longitude) {
        room.propertyId?.let { "prop_$it" } ?: "${room.latitude}_${room.longitude}"
    }
    var inspectedUnit by remember(buildingKey) { mutableStateOf<Room?>(null) }
    val activeRoom = inspectedUnit ?: room
    val showBuildingList = isBulkHouse && inspectedUnit == null

    val availableCount = remember(buildingRooms) {
        buildingRooms.count { normalizeRoomMapStatus(it.status) == "AVAILABLE" }
    }
    val inProcessCount = remember(buildingRooms) {
        buildingRooms.count { normalizeRoomMapStatus(it.status) == "PENDING" }
    }
    val sortedUnits = remember(buildingRooms) {
        sortBulkyBuildingRooms(buildingRooms)
    }
    var bulkStatusFilter by remember(buildingKey) { mutableStateOf("ALL") }
    val filteredUnits = remember(sortedUnits, bulkStatusFilter) {
        when (bulkStatusFilter) {
            "AVAILABLE" -> sortedUnits.filter { normalizeRoomMapStatus(it.status) == "AVAILABLE" }
            "PENDING" -> sortedUnits.filter { normalizeRoomMapStatus(it.status) == "PENDING" }
            "RENTED" -> sortedUnits.filter { normalizeRoomMapStatus(it.status) == "RENTED" }
            else -> sortedUnits
        }
    }

    val pulseTransition = rememberInfiniteTransition(label = "bulk_badge_pulse")
    val dotAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1.0f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "bulk_dot_alpha"
    )

    Box(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .padding(horizontal = 12.dp, vertical = 16.dp),
        contentAlignment = Alignment.BottomCenter
    ) {
        Card(
            modifier = Modifier
                .widthIn(max = 400.dp)
                .fillMaxWidth(0.95f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 10.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (isBulkHouse && inspectedUnit != null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            modifier = Modifier.clickable { inspectedUnit = null },
                            shape = RoundedCornerShape(999.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                        ) {
                            Text(
                                text = "← All Rooms (${buildingRooms.size})",
                                color = Color(0xFF1D4ED8),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        val unitChipText = buildString {
                            activeRoom.unitNumber?.takeIf { it.isNotBlank() }?.let { append("Unit $it") }
                            if ((activeRoom.floorNumber ?: 0) > 0) {
                                if (isNotEmpty()) append(" • ")
                                append("Floor ${activeRoom.floorNumber}")
                            }
                        }
                        if (unitChipText.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = Color(0xFFEEF2FF),
                                border = BorderStroke(1.dp, Color(0xFFC7D2FE))
                            ) {
                                Text(
                                    text = unitChipText,
                                    color = Color(0xFF142170),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }

                // Header Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        if (showBuildingList) {
                            val bannerDotColor = when {
                                availableCount > 0 -> Color(0xFF22C55E)
                                inProcessCount > 0 -> Color(0xFFFACC15)
                                else -> Color(0xFFEF4444)
                            }
                            val bannerStatusText = when {
                                availableCount > 0 -> "BULK HOUSE • $availableCount/${buildingRooms.size} ROOMS AVAILABLE"
                                inProcessCount > 0 -> "BULK HOUSE • $inProcessCount/${buildingRooms.size} IN PROCESS"
                                else -> "BULK HOUSE • 0/${buildingRooms.size} RENTED"
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = Color(0xFF0F172A),
                                modifier = Modifier.padding(bottom = 6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(8.dp)
                                            .clip(CircleShape)
                                            .background(bannerDotColor.copy(alpha = dotAlpha))
                                    )
                                    Text(
                                        text = bannerStatusText,
                                        color = bannerDotColor,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = 0.5.sp
                                    )
                                }
                            }
                        } else {
                            Text(
                                text = activeRoom.effectiveCategory.uppercase(),
                                color = Color(0xFF142170),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                        }
                        Text(
                            text = activeRoom.title?.takeIf { it.isNotBlank() }
                                ?: activeRoom.unitNumber?.takeIf { it.isNotBlank() }?.let { "Unit $it" }
                                ?: "Modern apartment",
                            color = Color(0xFF0F172A),
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .size(32.dp)
                            .background(Color(0xFFF1F5F9), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Close",
                            tint = Color(0xFF334155),
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }

                if (!showBuildingList) {
                    // Image Preview (150.dp height, RoundedCornerShape(12.dp))
                    val imageUrls = activeRoom.fullImageUrls
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFF1F5F9))
                    ) {
                        if (imageUrls.isNotEmpty()) {
                            org.com.ui.components.RoomifyImage(
                                url = imageUrls.first(),
                                contentDescription = "Property photo",
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )

                            if (imageUrls.size > 1) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(8.dp),
                                    color = Color(0xCC0F172A),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "1 / ${imageUrls.size}",
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        imageVector = Icons.Default.PhotoLibrary,
                                        contentDescription = null,
                                        tint = Color(0xFF94A3B8),
                                        modifier = Modifier.size(36.dp)
                                    )
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = "No photo available",
                                        color = Color(0xFF94A3B8),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }
                        }
                    }
                }

                val location = formatLocationDisplay(
                    activeRoom.address,
                    activeRoom.latitude,
                    activeRoom.longitude,
                    activeRoom.neighbourhoodPlaces
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.LocationOn,
                        contentDescription = "Location",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = location,
                        color = Color(0xFF64748B),
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (showBuildingList) {
                    val minPrice = remember(sortedUnits) { sortedUnits.map { it.price }.filter { it > 0 }.minOrNull() ?: 0.0 }
                    val maxPrice = remember(sortedUnits) { sortedUnits.map { it.price }.filter { it > 0 }.maxOrNull() ?: 0.0 }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(
                                text = "RENT RANGE",
                                color = Color(0xFF64748B),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                text = if (minPrice > 0 && maxPrice > minPrice) {
                                    "${formatCompactPrice(minPrice)} – ${formatFullPrice(maxPrice)}"
                                } else {
                                    formatFullPrice(minPrice)
                                },
                                color = Color(0xFF0F172A),
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Text(
                            text = "ALL ROOMS (${sortedUnits.size})",
                            color = Color(0xFF142170),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }

                    if (sortedUnits.size > 2) {
                        val rentedCount = (sortedUnits.size - availableCount - inProcessCount).coerceAtLeast(0)
                        val chips = buildList {
                            add("ALL" to "All (${sortedUnits.size})")
                            add("AVAILABLE" to "Available ($availableCount)")
                            if (inProcessCount > 0) add("PENDING" to "In Process ($inProcessCount)")
                            if (rentedCount > 0) add("RENTED" to "Rented ($rentedCount)")
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            chips.forEach { (key, label) ->
                                val isFilterSel = bulkStatusFilter == key
                                Surface(
                                    modifier = Modifier.clickable { bulkStatusFilter = key },
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (isFilterSel) Color(0xFF142170) else Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, if (isFilterSel) Color(0xFF142170) else Color(0xFFCBD5E1))
                                ) {
                                    Text(
                                        text = label,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isFilterSel) Color.White else Color(0xFF475569),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 260.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(9.dp)
                    ) {
                        if (filteredUnits.isEmpty()) {
                            Box(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "No rooms match this status filter.",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                        filteredUnits.forEachIndexed { idx, unit ->
                            val normStatus = normalizeRoomMapStatus(unit.status)
                            val isAvail = normStatus == "AVAILABLE"
                            val isPend = normStatus == "PENDING"
                            val accentColor = when {
                                isAvail -> Color(0xFF16A34A)
                                isPend -> Color(0xFFFACC15)
                                else -> Color(0xFFDC2626)
                            }
                            val cardBgColor = when {
                                isAvail -> Color(0xFFDCFCE7)
                                isPend -> Color(0xFFFEF08A)
                                else -> Color(0xFFFEE2E2)
                            }
                            val cardBorderColor = when {
                                isAvail -> Color(0xFF22C55E)
                                isPend -> Color(0xFFEAB308)
                                else -> Color(0xFFEF4444)
                            }
                            val pillTextColor = if (isPend) Color(0xFF422006) else Color.White
                            val unitChipLabel = formatBulkyUnitChip(unit, idx)
                            val unitTitle = formatBulkyUnitTitle(unit, idx)
                            var revealed by remember(buildingKey, unit.id, idx) { mutableStateOf(false) }
                            LaunchedEffect(buildingKey, unit.id, idx) {
                                kotlinx.coroutines.delay((idx.coerceAtMost(8) * 45L))
                                revealed = true
                            }
                            val cardAlpha by animateFloatAsState(
                                targetValue = if (revealed) 1f else 0f,
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                label = "unit_alpha_$idx"
                            )
                            val cardSlide by animateFloatAsState(
                                targetValue = if (revealed) 0f else 18f,
                                animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
                                label = "unit_slide_$idx"
                            )
                            val unitThumb = unit.fullImageUrls.firstOrNull()

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .graphicsLayer {
                                        alpha = cardAlpha
                                        translationY = cardSlide
                                    }
                                    .clickable {
                                        inspectedUnit = unit
                                        onSelectRoom(unit)
                                    },
                                shape = RoundedCornerShape(13.dp),
                                color = cardBgColor,
                                border = BorderStroke(1.8.dp, cardBorderColor),
                                shadowElevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(IntrinsicSize.Min),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .width(6.dp)
                                            .fillMaxHeight()
                                            .background(accentColor)
                                    )
                                    Row(
                                        modifier = Modifier
                                            .weight(1f)
                                            .padding(horizontal = 10.dp, vertical = 9.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(44.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(Color(0xFF1E3A8A)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (!unitThumb.isNullOrBlank()) {
                                                org.com.ui.components.RoomifyImage(
                                                    url = unitThumb,
                                                    contentDescription = unitTitle,
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            } else {
                                                Icon(
                                                    imageVector = Icons.Default.PhotoLibrary,
                                                    contentDescription = null,
                                                    tint = Color.White,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                        Column(
                                            modifier = Modifier.weight(1f),
                                            verticalArrangement = Arrangement.spacedBy(5.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(
                                                    modifier = Modifier.weight(1f),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(6.dp),
                                                        color = Color(0xFF1E3A8A)
                                                    ) {
                                                        Text(
                                                            text = unitChipLabel,
                                                            fontSize = 9.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = Color.White,
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                    Text(
                                                        text = unitTitle,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0F172A),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = "${formatCompactPrice(unit.price)}/mo",
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    color = Color(0xFF142170),
                                                    maxLines = 1
                                                )
                                            }
                                            Row(
                                                modifier = Modifier.fillMaxWidth(),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Text(
                                                    text = buildString {
                                                        if ((unit.floorNumber ?: 0) > 0) append("Floor ${unit.floorNumber} • ")
                                                        else if (unit.floorNumber == 0) append("Ground Flr • ")
                                                        append(if (unit.roomsCount > 0) "${unit.roomsCount} Bed" else (unit.effectiveCategory))
                                                        if (unit.bathroomsCount > 0) append(" • ${unit.bathroomsCount} Bath")
                                                    },
                                                    fontSize = 10.5.sp,
                                                    color = Color(0xFF334155),
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis,
                                                    modifier = Modifier.weight(1f)
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = accentColor,
                                                        border = BorderStroke(1.dp, cardBorderColor)
                                                    ) {
                                                        Row(
                                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                            verticalAlignment = Alignment.CenterVertically,
                                                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                                                        ) {
                                                            Box(
                                                                modifier = Modifier
                                                                    .size(6.dp)
                                                                    .clip(CircleShape)
                                                                    .background(pillTextColor.copy(alpha = if (isAvail || isPend) dotAlpha else 1f))
                                                            )
                                                            Text(
                                                                text = statusText(unit.status),
                                                                fontSize = 9.5.sp,
                                                                fontWeight = FontWeight.ExtraBold,
                                                                color = pillTextColor
                                                            )
                                                        }
                                                    }
                                                    Surface(
                                                        shape = RoundedCornerShape(999.dp),
                                                        color = Color(0xFFDBEAFE)
                                                    ) {
                                                        Text(
                                                            text = "→",
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Black,
                                                            color = Color(0xFF1D4ED8),
                                                            modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    // Rent & Status Row
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = "MONTHLY RENT",
                                color = Color(0xFF64748B),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                letterSpacing = 0.6.sp
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = formatFullPrice(activeRoom.price),
                                color = Color(0xFF0F172A),
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold
                            )
                            if (activeRoom.price > 0 && activeRoom.rentAdvanceMonths > 0) {
                                Text(
                                    text = "Upfront: ${activeRoom.getFormattedAdvanceRent(false)}",
                                    color = Color(0xFF0284C7),
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        StatusBadge(status = activeRoom.status)
                    }

                    activeRoom.description?.takeIf { it.trim().length >= 8 }?.let { desc ->
                        Text(
                            text = desc.trim(),
                            fontSize = 11.5.sp,
                            color = Color(0xFF475569),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    PopupFeatures(room = activeRoom)

                    activeRoom.ownerName?.takeIf { it.isNotBlank() }?.let { owner ->
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = owner,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = if (activeRoom.isDirectByOwner) "Direct Owner" else "Verified Agent",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (activeRoom.isDirectByOwner) Color(0xFF047857) else Color(0xFF1D4ED8)
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onViewProperty(activeRoom) },
                        modifier = Modifier
                            .weight(1f)
                            .height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color(0xFF142170),
                            contentColor = Color.White
                        )
                    ) {
                        Text(
                            text = if (showBuildingList) "View Building & All Units" else "View Details",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current
                    val currentLang = org.com.i18n.LocalLocalizationManager.current.currentLanguage
                    val navLabel = if (currentLang == org.com.i18n.Language.SWAHILI) "Elekeza" else "Navigate"
                    OutlinedButton(
                        onClick = {
                            if (activeRoom.latitude != 0.0 && activeRoom.longitude != 0.0) {
                                uriHandler.openUri("https://www.google.com/maps/dir/?api=1&destination=${activeRoom.latitude},${activeRoom.longitude}")
                            }
                        },
                        modifier = Modifier.height(44.dp),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.5.dp, Color(0xFF1A73E8)),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Default.Navigation,
                            contentDescription = navLabel,
                            tint = Color(0xFF1A73E8),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = navLabel,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1A73E8)
                        )
                    }
                }
            }
        }
    }
}

private fun formatLocationDisplay(
    rawLocation: String?,
    lat: Double? = null,
    lng: Double? = null,
    neighbourhoodPlaces: List<String> = emptyList()
): String {
    if (!rawLocation.isNullOrBlank()) {
        val clean = rawLocation.removePrefix("Coordinates:").trim()
        val isCoords = clean.matches(Regex("^-?\\d+(\\.\\d+)?,\\s*-?\\d+(\\.\\d+)?$"))
        if (!isCoords && clean.isNotBlank()) {
            return clean
        }
    }
    if (neighbourhoodPlaces.isNotEmpty()) {
        return neighbourhoodPlaces.first()
    }
    return "Dar es Salaam, Tanzania"
}

/*
 * ============================================================
 * STATUS BADGE
 * ============================================================
 */

@Composable
private fun StatusBadge(status: String?) {
    val normalized = normalizeRoomMapStatus(status)
    val (bgColor, dotColor, textColor) = when (normalized) {
        "AVAILABLE" -> Triple(Color(0xFF16A34A), Color.White, Color.White)
        "PENDING" -> Triple(Color(0xFFFACC15), Color(0xFF422006), Color(0xFF422006))
        "RENTED" -> Triple(Color(0xFFDC2626), Color.White, Color.White)
        else -> Triple(Color(0xFF16A34A), Color.White, Color.White)
    }

    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(50.dp))
            .background(bgColor)
            .padding(horizontal = 11.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(7.dp)
                .clip(CircleShape)
                .background(dotColor)
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
            text = statusText(status),
            color = textColor,
            fontSize = 11.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

/*
 * ============================================================
 * POPUP FEATURES
 * ============================================================
 */

@Composable
private fun PopupFeatures(room: Room) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(7.dp)
    ) {
        if (room.roomsCount > 0) {
            FeatureItem(
                icon = Icons.Default.Bed,
                value = "${room.roomsCount}",
                label = "Beds"
            )
        }

        if (room.bathroomsCount > 0) {
            FeatureItem(
                icon = Icons.Default.Bathtub,
                value = "${room.bathroomsCount}",
                label = "Baths"
            )
        }

        if (room.area > 0) {
            FeatureItem(
                icon = Icons.Default.SquareFoot,
                value = "${room.area.roundToInt()}",
                label = "m²"
            )
        }
    }
}

/*
 * ============================================================
 * SINGLE FEATURE
 * ============================================================
 */

@Composable
private fun FeatureItem(
    icon: ImageVector,
    value: String,
    label: String
) {
    Row(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(Color(0xFFF1F5F9))
            .border(
                width = 1.dp,
                color = Color(0xFFE2E8F0),
                shape = RoundedCornerShape(8.dp)
            )
            .padding(horizontal = 10.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color(0xFF64748B),
            modifier = Modifier.size(15.dp)
        )
        Spacer(modifier = Modifier.width(5.dp))
        Text(
            text = "$value $label",
            fontSize = 12.sp,
            fontWeight = FontWeight.Medium,
            color = Color(0xFF334155)
        )
    }
}
