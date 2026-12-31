package org.com.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MyLocation
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.*
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.MarketMapMarker
import org.com.util.CurrencyManager

private val MarketNavy = Color(0xFF142170)

private fun createAndroidMarketMarkerIcon(
    marker: MarketMapMarker,
    selected: Boolean
): BitmapDescriptor? {
    return try {
        val activeCurrency = CurrencyManager.selectedCurrency
        val isItem = marker.type.equals("ITEM", ignoreCase = true)
        val isFundi = marker.type.equals("FUNDI", ignoreCase = true)
        val primaryColor = if (isFundi) 0xFF3949AB.toInt() else 0xFF1E296B.toInt()
        val whiteColor = 0xFFFFFFFF.toInt()

        if (isItem && marker.price > 0) {
            val priceTxt = CurrencyManager.formatCompactMapPrice(marker.price, activeCurrency)
            val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = whiteColor
                textSize = if (selected) 34f else 28f
                isFakeBoldText = true
                textAlign = Paint.Align.CENTER
            }
            val textWidth = textPaint.measureText(priceTxt)
            val paddingH = 32f
            val tagW = (textWidth + paddingH).coerceAtLeast(100f).toInt()
            val tagH = if (selected) 68 else 58
            val arrowH = 14
            val bitmap = createSafeArgbBitmap(tagW, tagH + arrowH)
            val canvas = Canvas(bitmap)

            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x380F172A
                style = Paint.Style.FILL
            }
            val tagRect = RectF(4f, 4f, tagW - 4f, tagH - 4f)
            canvas.drawRoundRect(RectF(6f, 6f, tagW - 2f, tagH - 2f), 16f, 16f, shadowPaint)

            val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                style = Paint.Style.FILL
            }
            canvas.drawRoundRect(tagRect, 14f, 14f, bgPaint)

            val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = whiteColor
                style = Paint.Style.STROKE
                strokeWidth = 4f
            }
            canvas.drawRoundRect(tagRect, 14f, 14f, strokePaint)

            val arrowPath = Path().apply {
                moveTo(tagW / 2f - 12f, tagH - 4f)
                lineTo(tagW / 2f + 12f, tagH - 4f)
                lineTo(tagW / 2f, (tagH + arrowH - 2).toFloat())
                close()
            }
            canvas.drawPath(arrowPath, bgPaint)

            val textY = tagH / 2f - (textPaint.descent() + textPaint.ascent()) / 2f
            canvas.drawText(priceTxt, tagW / 2f, textY, textPaint)

            safeBitmapDescriptorFromBitmap(bitmap, BitmapDescriptorFactory.HUE_AZURE)
        } else {
            val width = if (selected) 124 else 104
            val height = if (selected) 144 else 122
            val bitmap = createSafeArgbBitmap(width, height)
            val canvas = Canvas(bitmap)

            val cx = width / 2f
            val headCy = width * 0.44f
            val outerR = width * 0.36f
            val tipY = height - 8f

            val shadowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = 0x380F172A
                style = Paint.Style.FILL
            }
            val teardropShadow = Path().apply {
                addCircle(cx, headCy + 4f, outerR, Path.Direction.CW)
                moveTo(cx - outerR * 0.88f, headCy + outerR * 0.38f)
                lineTo(cx, tipY + 3f)
                lineTo(cx + outerR * 0.88f, headCy + outerR * 0.38f)
                close()
            }
            canvas.drawPath(teardropShadow, shadowPaint)

            val shellPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = whiteColor
                style = Paint.Style.FILL
            }
            val teardrop = Path().apply {
                addCircle(cx, headCy, outerR, Path.Direction.CW)
                moveTo(cx - outerR * 0.88f, headCy + outerR * 0.38f)
                lineTo(cx, tipY)
                lineTo(cx + outerR * 0.88f, headCy + outerR * 0.38f)
                close()
            }
            canvas.drawPath(teardrop, shellPaint)

            val innerR = outerR * 0.82f
            val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = primaryColor
                style = Paint.Style.FILL
            }
            canvas.drawCircle(cx, headCy, innerR, innerPaint)

            val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                color = whiteColor
                style = Paint.Style.FILL
                strokeWidth = (width * 0.036f)
                strokeCap = Paint.Cap.ROUND
            }
            val iconHalf = innerR * 0.48f

            if (isFundi) {
                canvas.drawLine(
                    cx - iconHalf * 0.7f, headCy + iconHalf * 0.7f,
                    cx + iconHalf * 0.7f, headCy - iconHalf * 0.7f,
                    glyphPaint
                )
                canvas.drawCircle(cx + iconHalf * 0.65f, headCy - iconHalf * 0.65f, iconHalf * 0.35f, glyphPaint)
            } else {
                val roof = Path().apply {
                    moveTo(cx - iconHalf, headCy - iconHalf * 0.1f)
                    lineTo(cx, headCy - iconHalf * 0.9f)
                    lineTo(cx + iconHalf, headCy - iconHalf * 0.1f)
                    close()
                }
                canvas.drawPath(roof, glyphPaint)
                canvas.drawRect(
                    RectF(cx - iconHalf * 0.78f, headCy - iconHalf * 0.1f, cx + iconHalf * 0.78f, headCy + iconHalf * 0.78f),
                    glyphPaint
                )
            }

            if (marker.productCount > 0) {
                val countR = outerR * 0.32f
                val countCx = cx + outerR * 0.72f
                val countCy = headCy - outerR * 0.72f
                val countBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = 0xFF0F172A.toInt()
                    style = Paint.Style.FILL
                }
                val countStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = whiteColor
                    style = Paint.Style.STROKE
                    strokeWidth = 3f
                }
                val countTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = whiteColor
                    textSize = countR * 1.2f
                    isFakeBoldText = true
                    textAlign = Paint.Align.CENTER
                }
                canvas.drawCircle(countCx, countCy, countR, countBg)
                canvas.drawCircle(countCx, countCy, countR, countStroke)
                val cStr = if (marker.productCount > 99) "99+" else marker.productCount.toString()
                val textY = countCy - (countTextPaint.descent() + countTextPaint.ascent()) / 2f
                canvas.drawText(cStr, countCx, textY, countTextPaint)
            }

            safeBitmapDescriptorFromBitmap(bitmap, BitmapDescriptorFactory.HUE_AZURE)
        }
    } catch (_: Throwable) {
        null
    }
}

private fun createBlueLocationDotIcon(): BitmapDescriptor? {
    return try {
        val size = 56
        val bitmap = createSafeArgbBitmap(size, size)
        val canvas = Canvas(bitmap)
        val cx = size / 2f
        val cy = size / 2f
        val haloPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x442563EB
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, size * 0.44f, haloPaint)
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, size * 0.24f, borderPaint)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFF2563EB.toInt()
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, size * 0.17f, dotPaint)
        safeBitmapDescriptorFromBitmap(bitmap, BitmapDescriptorFactory.HUE_AZURE)
    } catch (_: Throwable) {
        null
    }
}

@Composable
actual fun MarketMapComponent(
    marketMarkers: List<MarketMapMarker>,
    selectedMarketMarker: MarketMapMarker?,
    userLocationLat: Double?,
    userLocationLng: Double?,
    activeRadiusKm: Double?,
    isLoading: Boolean,
    isNearbyActive: Boolean,
    isViewportVisible: Boolean,
    viewportLeftDp: Float,
    viewportTopDp: Float,
    viewportWidthDp: Float,
    viewportHeightDp: Float,
    emptyTitle: String,
    emptySubtitle: String,
    clearFilterLabel: String,
    errorMessage: String?,
    isMobileViewport: Boolean,
    hasActiveFilters: Boolean,
    retryLabel: String,
    backToMarketLabel: String,
    onRetry: () -> Unit,
    onOpenMobileDrawer: () -> Unit,
    onBackToMarket: () -> Unit,
    onActivateNearby: (Double?, Double?) -> Unit,
    onClearFilters: () -> Unit,
    onClearNearby: () -> Unit,
    onMarketMarkerSelected: (MarketMapMarker) -> Unit,
    onNavigate: (String) -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    remember(context) {
        AndroidMapsInitializer.ensureInitialized(context)
    }

    val defaultPos = LatLng(-6.7924, 39.2083) // Dar es Salaam
    val cameraPositionState = rememberCameraPositionState {
        position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(defaultPos, 12f)
    }
    var hasLocationPermission by rememberLocationPermissionState(context)
    var isMapLoaded by remember { mutableStateOf(false) }
    var mapViewportSize by remember { mutableStateOf(IntSize.Zero) }
    val marketPinCache = remember { mutableMapOf<String, BitmapDescriptor>() }
    var previewMarker by remember(marketMarkers) { mutableStateOf(selectedMarketMarker) }
    var isSatelliteMode by remember { mutableStateOf(false) }

    // Enforce maxZoom = 14 on initial load and filter updates (1:1 parity with market-map.js)
    LaunchedEffect(isMapLoaded, marketMarkers, userLocationLat, userLocationLng) {
        if (!isMapLoaded) return@LaunchedEffect
        val validPoints = marketMarkers
            .filter { isValidMapCoordinate(it.latitude, it.longitude) }
            .map { LatLng(it.latitude, it.longitude) }
        val hasValidUserLoc = userLocationLat != null && userLocationLng != null &&
            isValidMapCoordinate(userLocationLat, userLocationLng)
        cameraPositionState.safeFramePoints(
            points = validPoints,
            viewportWidthPx = mapViewportSize.width,
            viewportHeightPx = mapViewportSize.height,
            desiredPaddingPx = 140,
            emptyFallbackCenter = if (hasValidUserLoc) LatLng(userLocationLat!!, userLocationLng!!) else defaultPos,
            emptyFallbackZoom = if (hasValidUserLoc) 13f else 12f,
            singleOrMaxZoom = 14f,
            animate = validPoints.size <= 1
        )
    }

    LaunchedEffect(isMapLoaded, isNearbyActive, userLocationLat, userLocationLng) {
        if (!isMapLoaded || !isNearbyActive) return@LaunchedEffect
        if (userLocationLat != null && userLocationLng != null &&
            isValidMapCoordinate(userLocationLat, userLocationLng)
        ) {
            try {
                cameraPositionState.animate(
                    CameraUpdateFactory.newLatLngZoom(LatLng(userLocationLat, userLocationLng), 13.5f),
                    durationMs = 450
                )
            } catch (_: Throwable) {}
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { mapViewportSize = it }
    ) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                mapType = if (isSatelliteMode) MapType.HYBRID else MapType.NORMAL,
                isMyLocationEnabled = isMapLoaded && hasLocationPermission && hasAndroidLocationPermission(context),
                minZoomPreference = 10f
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                mapToolbarEnabled = false,
                myLocationButtonEnabled = false,
                zoomGesturesEnabled = true,
                scrollGesturesEnabled = true,
                rotationGesturesEnabled = true,
                tiltGesturesEnabled = true
            ),
            onMapLoaded = {
                isMapLoaded = true
            },
            onMapClick = {
                previewMarker = null
            }
        ) {
            if (isMapLoaded) {
                if (userLocationLat != null && userLocationLng != null &&
                    isValidMapCoordinate(userLocationLat, userLocationLng)
                ) {
                    val userLatLng = LatLng(userLocationLat, userLocationLng)
                    Circle(
                        center = userLatLng,
                        radius = (activeRadiusKm ?: 5.0) * 1000.0,
                        fillColor = Color(0x222563EB),
                        strokeColor = Color(0xFF2563EB),
                        strokeWidth = 3f
                    )
                    val blueDotIcon = remember { createBlueLocationDotIcon() }
                    Marker(
                        state = remember(userLocationLat, userLocationLng) { MarkerState(position = userLatLng) },
                        anchor = Offset(0.5f, 0.5f),
                        icon = blueDotIcon,
                        zIndex = 10f
                    )
                }

                marketMarkers
                    .filter { isValidMapCoordinate(it.latitude, it.longitude) }
                    .forEach { mm ->
                        val uniqueMarkerKey = mm.id.ifBlank { "${mm.type}_${mm.latitude}_${mm.longitude}_${mm.name}" }
                        key(uniqueMarkerKey) {
                            val pos = LatLng(mm.latitude, mm.longitude)
                            val isSelected = previewMarker?.id == mm.id
                            val activeCurr = CurrencyManager.selectedCurrency
                            val priceText = CurrencyManager.formatCompactMapPrice(mm.price, activeCurr)
                            val cacheKey = "${mm.type}_${mm.productCount}_${priceText}_${isSelected}_${activeCurr.name}"
                            val iconDescriptor = marketPinCache[cacheKey] ?: run {
                                if (marketPinCache.size >= 256) marketPinCache.clear()
                                createAndroidMarketMarkerIcon(mm, isSelected)?.also {
                                    marketPinCache[cacheKey] = it
                                }
                            }
                            Marker(
                                state = remember(uniqueMarkerKey) { MarkerState(position = pos) }.apply {
                                    if (position != pos) position = pos
                                },
                                title = mm.name,
                                snippet = mm.category,
                                icon = iconDescriptor,
                                onClick = {
                                    previewMarker = mm
                                    true
                                }
                            )
                        }
                    }
            }
        }

        // Satellite / Map Layers Toggle Button
        val strings = LocalRoomifyStrings.current
        Button(
            onClick = { isSatelliteMode = !isSatelliteMode },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = if (isMobileViewport) 12.dp else 72.dp, end = 12.dp)
                .height(if (isMobileViewport) 44.dp else 40.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isSatelliteMode) Color(0xFF0F172A) else MarketNavy,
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
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold
            )
        }

        // Bottom-Right Floating Circular Near Me GPS Re-center Button (Mobile < 840.dp)
        if (isMobileViewport) {
            val hasBottomCard = previewMarker != null || (!isLoading && (marketMarkers.isEmpty() || errorMessage != null))
            Surface(
                onClick = { onActivateNearby(null, null) },
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .navigationBarsPadding()
                    .padding(end = 12.dp, bottom = if (hasBottomCard) 184.dp else 20.dp)
                    .size(44.dp),
                shape = CircleShape,
                color = Color.White,
                shadowElevation = 6.dp,
                border = BorderStroke(1.dp, Color(0xFFD5E0F0))
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.MyLocation,
                        contentDescription = strings.nearbyMe,
                        tint = if (isNearbyActive) Color(0xFF2563EB) else Color(0xFF1E296B),
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }

        // Compact Market Marker Preview Card (1:1 parity with market-map.js — zero cluttered buttons)
        previewMarker?.let { mm ->
            MarketMarkerPreviewCard(
                marker = mm,
                onClose = { previewMarker = null },
                onViewDetails = {
                    previewMarker = null
                    onMarketMarkerSelected(mm)
                },
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .widthIn(max = 320.dp)
                    .padding(horizontal = 14.dp, vertical = 16.dp)
            )
        }
    }
}

@Composable
private fun MarketMarkerPreviewCard(
    marker: MarketMapMarker,
    onClose: () -> Unit,
    onViewDetails: () -> Unit,
    modifier: Modifier = Modifier
) {
    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
    val activeCurrency = CurrencyManager.selectedCurrency
    val kindIcon = when (marker.type.uppercase()) {
        "ITEM" -> Icons.Rounded.Chair
        "FUNDI" -> Icons.Rounded.Handyman
        else -> Icons.Rounded.Storefront
    }

    val rawPrice = if (marker.price > 0) CurrencyManager.formatPrice(marker.price, activeCurrency) else ""
    val priceDisplay = if (rawPrice.isNotBlank() && marker.priceMode.equals("STARTING_FROM", ignoreCase = true)) {
        (if (isSwahili) "Kuanzia " else "From ") + rawPrice
    } else {
        rawPrice
    }
    val areaDisplay = marker.mtaa?.takeIf { it.isNotBlank() } ?: marker.area.ifBlank { "Dar es Salaam" }
    val tapCue = if (isSwahili) "Bofya kuona" else "Tap to view"

    Surface(
        onClick = onViewDetails,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Square 56dp thumbnail
            val imgUrl = marker.fullImageUrl
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFEEF2FF)),
                contentAlignment = Alignment.Center
            ) {
                if (!imgUrl.isNullOrBlank()) {
                    org.com.ui.components.RoomifyImage(
                        url = imgUrl,
                        contentDescription = marker.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                        fallbackContent = {
                            Icon(kindIcon, contentDescription = null, tint = MarketNavy, modifier = Modifier.size(24.dp))
                        }
                    )
                } else {
                    Icon(kindIcon, contentDescription = null, tint = MarketNavy, modifier = Modifier.size(24.dp))
                }
            }

            // Title + Price + Neighborhood + Tap-to-open cue
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = marker.name.ifBlank { if (isSwahili) "Muuzaji wa Roomify" else "Roomify Seller" },
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (priceDisplay.isNotBlank()) {
                    Text(
                        text = priceDisplay,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MarketNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.LocationOn,
                        contentDescription = null,
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(12.dp)
                    )
                    Text(
                        text = "$areaDisplay • $tapCue",
                        fontSize = 11.5.sp,
                        color = Color(0xFF2563EB),
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(30.dp)
                    .background(Color(0xFFF1F5F9), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close",
                    tint = Color(0xFF475569),
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
