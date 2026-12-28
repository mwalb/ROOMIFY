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
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Chat
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.LocationOn
import androidx.compose.material.icons.filled.Navigation
import androidx.compose.ui.platform.LocalUriHandler
import org.com.i18n.LocalRoomifyStrings
import androidx.compose.material.icons.rounded.Chair
import androidx.compose.material.icons.rounded.Handyman
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material.icons.rounded.Verified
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
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.com.model.MarketMapMarker
import org.com.ui.theme.RoomifyColors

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
            // Sofa / furniture glyph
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
            // Wrench / craftsmanship diagonal bar
            canvas.drawLine(
                cx - iconHalf * 0.7f, headCy + iconHalf * 0.7f,
                cx + iconHalf * 0.7f, headCy - iconHalf * 0.7f,
                glyphPaint
            )
            canvas.drawCircle(cx + iconHalf * 0.65f, headCy - iconHalf * 0.65f, iconHalf * 0.35f, glyphPaint)
        }
        else -> {
            // Storefront house/shop glyph
            val roof = Path().apply {
                moveTo(cx - iconHalf, headCy - iconHalf * 0.1f)
                lineTo(cx, headCy - iconHalf * 0.9f)
                lineTo(cx + iconHalf, headCy - iconHalf * 0.1f)
                close()
            }
            canvas.drawPath(roof, glyphPaint)
            canvas.drawRect(
                RectF(cx - iconHalf * 0.75f, headCy - iconHalf * 0.12f, cx + iconHalf * 0.75f, headCy + iconHalf * 0.78f),
                glyphPaint
            )
        }
    }

    // Verified / Boosted corner indicator dot
    if (marker.boosted || marker.verified) {
        val dotCx = cx + outerR * 0.72f
        val dotCy = headCy - outerR * 0.72f
        val dotR = width * 0.11f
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
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newLatLngBounds(bounds, 150),
                        durationMs = 800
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
                    fillColor = Color(0x22142170),
                    strokeColor = MarketNavy,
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

        // Satellite / Map Layers Toggle Button (Top-Right)
        val strings = LocalRoomifyStrings.current
        Surface(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(top = 14.dp, end = 14.dp)
                .clickable { isSatelliteMode = !isSatelliteMode },
            shape = RoundedCornerShape(999.dp),
            color = if (isSatelliteMode) Color(0xFF0F172A) else Color.White,
            border = BorderStroke(1.5.dp, if (isSatelliteMode) Color(0xFF38BDF8) else RoomifyColors.CardBorder),
            shadowElevation = 6.dp
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Layers,
                    contentDescription = strings.marketMapSatelliteLabel,
                    tint = if (isSatelliteMode) Color(0xFF38BDF8) else MarketNavy,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = if (isSatelliteMode) strings.marketMapViewLabel else strings.marketMapSatelliteLabel,
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isSatelliteMode) Color.White else Color(0xFF0F172A)
                )
            }
        }

        // Map Legend Pill positioned at Top-Right below Satellite Toggle
        if (marketMarkers.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 60.dp, end = 14.dp),
                shape = RoundedCornerShape(999.dp),
                color = Color.White.copy(alpha = 0.95f),
                border = BorderStroke(1.dp, RoomifyColors.CardBorder),
                shadowElevation = 6.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LegendDot(strings.marketMapLegendShopsItems, Color(0xFFF59E0B))
                    LegendDot(strings.marketMapLegendSponsored, Color(0xFFD97706))
                    LegendDot(strings.marketMapLegendVerified, Color(0xFF16A34A))
                }
            }
        }

        // Roomify Market Marker Preview Popup Card
        previewMarker?.let { mm ->
            MarketMarkerPreviewCard(
                marker = mm,
                onClose = { previewMarker = null },
                onViewDetails = {
                    previewMarker = null
                    onMarketMarkerSelected(mm)
                },
                onRequestService = if (mm.type.equals("FUNDI", ignoreCase = true)) {
                    {
                        previewMarker = null
                        onNavigate("request_fundi:${mm.shopId ?: 0L}")
                    }
                } else null,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 400.dp)
                    .padding(16.dp)
            )
        }
    }
}

@Composable
private fun LegendDot(label: String, color: Color) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(color))
        Text(label, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
    }
}

@Composable
private fun MarketMarkerPreviewCard(
    marker: MarketMapMarker,
    onClose: () -> Unit,
    onViewDetails: () -> Unit,
    onRequestService: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val kindLabel = when (marker.type.uppercase()) {
        "ITEM" -> strings.marketMapKindItem
        "FUNDI" -> strings.marketMapKindFundi
        else -> strings.marketMapKindShop
    }
    val kindIcon = when (marker.type.uppercase()) {
        "ITEM" -> Icons.Rounded.Chair
        "FUNDI" -> Icons.Rounded.Handyman
        else -> Icons.Rounded.Storefront
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = Color.White,
        border = BorderStroke(1.dp, RoomifyColors.CardBorder),
        shadowElevation = 14.dp
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(RoomifyColors.HeroNavyBrush),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(kindIcon, contentDescription = null, tint = Color.White, modifier = Modifier.size(19.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        marker.category.ifBlank { kindLabel }.uppercase(),
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = MarketNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        marker.name.ifBlank { "Market Listing" },
                        fontSize = 15.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = onClose,
                    modifier = Modifier.size(30.dp).background(Color(0xFFF1F5F9), CircleShape)
                ) {
                    Icon(Icons.Default.Close, contentDescription = "Close", tint = Color(0xFF334155), modifier = Modifier.size(16.dp))
                }
            }

            val imgUrl = marker.fullImageUrl
            if (!imgUrl.isNullOrBlank()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFF1F5F9))
                ) {
                    org.com.ui.components.RoomifyImage(
                        url = imgUrl,
                        contentDescription = marker.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = RoomifyColors.TextMuted, modifier = Modifier.size(15.dp))
                Text(
                    marker.area.ifBlank { "Dar es Salaam" },
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = RoomifyColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = Color(0xFFEEF2FF),
                    border = BorderStroke(1.dp, Color(0xFFC7D2FE))
                ) {
                    Text(
                        kindLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = MarketNavy,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
                if (marker.verified) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFDCFCE7)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Verified, null, tint = Color(0xFF15803D), modifier = Modifier.size(12.dp))
                            Text(
                                if (marker.physicalLocationVerified) strings.physicalShopVerifiedBadge else strings.workshopVerifiedShort,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF15803D),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                if (marker.boosted) {
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = Color(0xFFFEF3C7)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Rounded.Star, null, tint = Color(0xFFB45309), modifier = Modifier.size(12.dp))
                            Text(strings.marketSponsoredBadge, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                        }
                    }
                }
            }

            if (marker.price > 0) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = RoomifyColors.SurfaceTint,
                    border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(strings.totalPriceLabel.uppercase(), fontSize = 10.sp, fontWeight = FontWeight.Bold, color = RoomifyColors.TextMuted)
                        Text(
                            if (marker.priceMode.equals("STARTING_FROM", true)) strings.formatStartingFrom(marker.formattedPrice) else marker.formattedPrice,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = MarketNavy
                        )
                    }
                }
            }

            val rawWa = marker.whatsappPhone?.ifBlank { marker.contactPhone } ?: marker.contactPhone
            if (!rawWa.isNullOrBlank() || !marker.contactPhone.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (!rawWa.isNullOrBlank()) {
                        val digits = rawWa.filter { it.isDigit() }.let { if (it.startsWith("0") && it.length >= 10) "255" + it.drop(1) else it }
                        Button(
                            onClick = { uriHandler.openUri("https://wa.me/$digits") },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                        ) {
                            Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.whatsappLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White)
                        }
                    }
                    if (!marker.contactPhone.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { uriHandler.openUri("tel:${marker.contactPhone}") },
                            modifier = Modifier.weight(1f).height(38.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, MarketNavy)
                        ) {
                            Icon(Icons.Default.Call, null, tint = MarketNavy, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(strings.callNowLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MarketNavy)
                        }
                    }
                }
            }

            if (marker.latitude != 0.0 && marker.longitude != 0.0) {
                val currentLang = org.com.i18n.LocalLocalizationManager.current.currentLanguage
                val navText = if (currentLang == org.com.i18n.Language.SWAHILI) "Elekeza" else "Navigate"
                OutlinedButton(
                    onClick = {
                        uriHandler.openUri("https://www.google.com/maps/dir/?api=1&destination=${marker.latitude},${marker.longitude}")
                    },
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, MarketNavy)
                ) {
                    Icon(
                        imageVector = Icons.Default.Navigation,
                        contentDescription = navText,
                        tint = MarketNavy,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = navText,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = MarketNavy
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (onRequestService != null) {
                    Button(
                        onClick = onRequestService,
                        modifier = Modifier.weight(1f).height(42.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = RoomifyColors.Secondary,
                            contentColor = RoomifyColors.Surface
                        )
                    ) {
                        Icon(Icons.Rounded.Handyman, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.requestService, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
                Button(
                    onClick = onViewDetails,
                    modifier = Modifier.weight(1f).height(42.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MarketNavy)
                ) {
                    Text(strings.marketMapOpenBtn, fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
