package org.com.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.*
import org.com.model.MarketMapMarker

private fun createAndroidMarketMarkerIcon(
    marker: MarketMapMarker,
    selected: Boolean
): BitmapDescriptor {
    val width = 220
    val height = 80
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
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
        isFakeBoldText = true
        textAlign = Paint.Align.CENTER
    }

    val displayTitle = if (marker.type == "ITEM") {
        if (marker.price > 0) "${(marker.price / 1000).toInt()}k TZS" else "Item"
    } else if (marker.type == "FUNDI") {
        "Fundi"
    } else {
        "Duka"
    }

    canvas.drawText(displayTitle, (width / 2).toFloat(), (height / 2 - 2).toFloat(), textPaint)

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

    LaunchedEffect(marketMarkers, userLocationLat, userLocationLng) {
        if (marketMarkers.isNotEmpty()) {
            val boundsBuilder = LatLngBounds.builder()
            var hasValid = false
            marketMarkers.forEach { mm ->
                if (mm.latitude != 0.0 && mm.longitude != 0.0) {
                    boundsBuilder.include(LatLng(mm.latitude, mm.longitude))
                    hasValid = true
                }
            }
            if (hasValid) {
                try {
                    val bounds = boundsBuilder.build()
                    cameraPositionState.animate(
                        update = CameraUpdateFactory.newLatLngBounds(bounds, 150),
                        durationMs = 800
                    )
                } catch (_: Exception) {}
            }
        } else if (userLocationLat != null && userLocationLng != null) {
            try {
                cameraPositionState.animate(
                    update = CameraUpdateFactory.newLatLngZoom(LatLng(userLocationLat, userLocationLng), 13f),
                    durationMs = 600
                )
            } catch (_: Exception) {}
        }
    }

    GoogleMap(
        modifier = Modifier.fillMaxSize(),
        cameraPositionState = cameraPositionState,
        uiSettings = MapUiSettings(
            zoomControlsEnabled = false,
            myLocationButtonEnabled = false
        )
    ) {
        if (userLocationLat != null && userLocationLng != null) {
            Circle(
                center = LatLng(userLocationLat, userLocationLng),
                radius = (activeRadiusKm ?: 5.0) * 1000.0,
                fillColor = androidx.compose.ui.graphics.Color(0x22D97706),
                strokeColor = androidx.compose.ui.graphics.Color(0xFFD97706),
                strokeWidth = 3f
            )
        }

        marketMarkers.forEach { mm ->
            if (mm.latitude != 0.0 && mm.longitude != 0.0) {
                val pos = LatLng(mm.latitude, mm.longitude)
                Marker(
                    state = MarkerState(position = pos),
                    title = mm.name,
                    snippet = mm.category,
                    icon = createAndroidMarketMarkerIcon(mm, selectedMarketMarker?.id == mm.id),
                    onClick = {
                        onMarketMarkerSelected(mm)
                        true
                    }
                )
            }
        }
    }
}
