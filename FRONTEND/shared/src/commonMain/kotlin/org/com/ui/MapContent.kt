package org.com.ui

import androidx.compose.runtime.Composable
import org.com.model.Room
import org.com.model.MarketMapMarker

@Composable
expect fun MapContent(
    rooms: List<Room> = emptyList(),
    allRooms: List<Room> = rooms,
    selectedRoom: Room? = null,
    authState: org.com.auth.AuthState,
    routingDestination: Room? = null,
    currentStatusFilter: String = "ALL",
    shouldFitBounds: Boolean = false,
    viewedRoomIds: Set<Long> = emptySet(),
    savedRoomIds: Set<Long> = emptySet(),
    mode: String = "rooms", // "rooms" or "market"
    marketMarkers: List<MarketMapMarker> = emptyList(),
    selectedMarketMarker: MarketMapMarker? = null,
    userLocationLat: Double? = null,
    userLocationLng: Double? = null,
    activeRadiusKm: Double? = null,
    onMarketMarkerSelected: (MarketMapMarker) -> Unit = {},
    onStatusFilterChange: (String) -> Unit = {},
    onFiltersChange: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Unit = { _, _, _, _ -> },
    onFitBoundsHandled: () -> Unit = {},
    onClearRoute: () -> Unit = {},
    onMenuClick: () -> Unit = {},
    onRoomSelected: (Room) -> Unit = {},
    onRoomCleared: () -> Unit = {},
    onViewProperty: (Room) -> Unit = {},
    onNavigate: (String) -> Unit = {}
)
