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
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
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
): BitmapDescriptor {
    val width = if (selected) 124 else 104
    val height = if (selected) 144 else 122
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)

    val badgeColor = when {
        selected -> 0xFFB45309.toInt()
        marker.boosted -> 0xFFD97706.toInt()
        else -> 0xFFF59E0B.toInt()
    }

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
        color = 0xFFFFFFFF.toInt()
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

    val innerR = outerR * 0.72f
    val innerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = badgeColor
        style = Paint.Style.FILL
    }
    canvas.drawCircle(cx, headCy, innerR, innerPaint)

    // Crisp white glyph inside inner circle
    val glyphPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFFFFFFFF.toInt()
        style = Paint.Style.FILL
        strokeWidth = (width * 0.032f)
        strokeCap = Paint.Cap.ROUND
    }
    val iconHalf = innerR * 0.44f
    when (marker.type.uppercase()) {
        "ITEM" -> {
            canvas.drawRoundRect(
                RectF(cx - iconHalf, headCy - iconHalf * 0.4f, cx + iconHalf, headCy + iconHalf * 0.55f),
                4f, 4f, glyphPaint
            )
            canvas.drawRect(
                RectF(cx - iconHalf * 0.75f, headCy - iconHalf * 0.85f, cx + iconHalf * 0.75f, headCy - iconHalf * 0.42f),
                glyphPaint
            )
        }
        "FUNDI" -> {
            canvas.drawLine(
                cx - iconHalf * 0.7f, headCy + iconHalf * 0.7f,
                cx + iconHalf * 0.7f, headCy - iconHalf * 0.7f,
                glyphPaint
            )
            canvas.drawCircle(cx + iconHalf * 0.65f, headCy - iconHalf * 0.65f, iconHalf * 0.35f, glyphPaint)
        }
        else -> {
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
    }

    if (marker.boosted || marker.verified) {
        val dotR = outerR * 0.28f
        val dotCx = cx + outerR * 0.68f
        val dotCy = headCy - outerR * 0.68f
        val dotBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (marker.boosted) 0xFFF59E0B.toInt() else 0xFF16A34A.toInt()
            style = Paint.Style.FILL
        }
        val dotStroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0xFFFFFFFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 3f
        }
        canvas.drawCircle(dotCx, dotCy, dotR, dotBg)
        canvas.drawCircle(dotCx, dotCy, dotR, dotStroke)
    }

    return BitmapDescriptorFactory.fromBitmap(bitmap)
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
    onClearFilters: () -> Unit,
    onClearNearby: () -> Unit,
    onMarketMarkerSelected: (MarketMapMarker) -> Unit,
    onNavigate: (String) -> Unit
) {
    val defaultPos = LatLng(-6.7924, 39.2083) // Dar es Salaam
    val cameraPositionState = rememberCameraPositionState {
        position = com.google.android.gms.maps.model.CameraPosition.fromLatLngZoom(defaultPos, 12f)
    }
    val context = androidx.compose.ui.platform.LocalContext.current
    val hasLocationPermission = remember(context) {
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_FINE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED ||
        androidx.core.content.ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == android.content.pm.PackageManager.PERMISSION_GRANTED
    }
    var previewMarker by remember(marketMarkers) { mutableStateOf(selectedMarketMarker) }
    var isSatelliteMode by remember { mutableStateOf(false) }

    // Enforce maxZoom = 14 on initial load and filter updates (1:1 parity with market-map.js)
    LaunchedEffect(marketMarkers, userLocationLat, userLocationLng) {
        val validMarkers = marketMarkers.filter { it.latitude != 0.0 && it.longitude != 0.0 }
        when {
            validMarkers.isEmpty() -> {
                val targetPos = if (userLocationLat != null && userLocationLng != null) {
                    LatLng(userLocationLat, userLocationLng)
                } else {
                    LatLng(-6.7924, 39.2083)
                }
                val targetZoom = if (userLocationLat != null && userLocationLng != null) 13f else 12f
                try {
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newLatLngZoom(targetPos, targetZoom),
                        durationMs = 600
                    )
                } catch (_: Exception) {}
            }
            validMarkers.size == 1 -> {
                val targetPos = LatLng(validMarkers.first().latitude, validMarkers.first().longitude)
                try {
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newLatLngZoom(targetPos, 14f),
                        durationMs = 600
                    )
                } catch (_: Exception) {}
            }
            else -> {
                val boundsBuilder = LatLngBounds.builder()
                validMarkers.forEach { mm ->
                    boundsBuilder.include(LatLng(mm.latitude, mm.longitude))
                }
                try {
                    val bounds = boundsBuilder.build()
                    cameraPositionState.move(
                        update = CameraUpdateFactory.newLatLngBounds(bounds, 140)
                    )
                    if (cameraPositionState.position.zoom > 14f) {
                        cameraPositionState.move(
                            update = CameraUpdateFactory.newLatLngZoom(bounds.center, 14f)
                        )
                    }
                } catch (_: Exception) {}
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        GoogleMap(
            modifier = Modifier.fillMaxSize(),
            cameraPositionState = cameraPositionState,
            properties = MapProperties(
                mapType = if (isSatelliteMode) MapType.HYBRID else MapType.NORMAL,
                isMyLocationEnabled = hasLocationPermission,
                minZoomPreference = 10f
            ),
            uiSettings = MapUiSettings(
                zoomControlsEnabled = false,
                myLocationButtonEnabled = false
            ),
            onMapClick = {
                previewMarker = null
            }
        ) {
            if (userLocationLat != null && userLocationLng != null) {
                Circle(
                    center = LatLng(userLocationLat, userLocationLng),
                    radius = (activeRadiusKm ?: 5.0) * 1000.0,
                    fillColor = Color(0x222563EB),
                    strokeColor = Color(0xFF2563EB),
                    strokeWidth = 3f
                )
            }

            marketMarkers.forEach { mm ->
                if (mm.latitude != 0.0 && mm.longitude != 0.0) {
                    val pos = LatLng(mm.latitude, mm.longitude)
                    val isSelected = previewMarker?.id == mm.id
                    Marker(
                        state = remember(mm.id) { MarkerState(position = pos) }.apply { position = pos },
                        title = mm.name,
                        snippet = mm.category,
                        icon = createAndroidMarketMarkerIcon(mm, isSelected),
                        onClick = {
                            previewMarker = mm
                            true
                        }
                    )
                }
            }
        }

        // Satellite / Map Layers Toggle Button (Top-Right below floating search bar)
        val strings = LocalRoomifyStrings.current
        Button(
            onClick = { isSatelliteMode = !isSatelliteMode },
            modifier = Modifier
                .align(Alignment.TopEnd)
                .statusBarsPadding()
                .padding(top = 72.dp, end = 12.dp)
                .height(40.dp),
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
