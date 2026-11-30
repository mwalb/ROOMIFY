package org.com.ui

import androidx.compose.runtime.Composable
import org.com.model.MarketMapMarker

@Composable
actual fun MapContent(
    rooms: List<org.com.model.Room>,
    allRooms: List<org.com.model.Room>,
    selectedRoom: org.com.model.Room?,
    authState: org.com.auth.AuthState,
    routingDestination: org.com.model.Room?,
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
    onRoomSelected: (org.com.model.Room) -> Unit,
    onRoomCleared: () -> Unit,
    onViewProperty: (org.com.model.Room) -> Unit,
    onNavigate: (String) -> Unit
) {
}
