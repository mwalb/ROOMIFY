package org.com.ui

import androidx.compose.runtime.Composable
import org.com.model.MarketMapMarker

@Composable
expect fun MarketMapComponent(
    marketMarkers: List<MarketMapMarker> = emptyList(),
    selectedMarketMarker: MarketMapMarker? = null,
    userLocationLat: Double? = null,
    userLocationLng: Double? = null,
    activeRadiusKm: Double? = null,
    onMarketMarkerSelected: (MarketMapMarker) -> Unit = {},
    onNavigate: (String) -> Unit = {}
)
