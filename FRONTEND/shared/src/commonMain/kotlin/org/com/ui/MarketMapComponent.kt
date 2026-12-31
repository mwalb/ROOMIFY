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
    isLoading: Boolean = false,
    isNearbyActive: Boolean = false,
    isViewportVisible: Boolean = true,
    viewportLeftDp: Float = 0f,
    viewportTopDp: Float = 0f,
    viewportWidthDp: Float = 0f,
    viewportHeightDp: Float = 0f,
    emptyTitle: String = "",
    emptySubtitle: String = "",
    clearFilterLabel: String = "",
    errorMessage: String? = null,
    isMobileViewport: Boolean = false,
    hasActiveFilters: Boolean = false,
    retryLabel: String = "Retry",
    backToMarketLabel: String = "← Market",
    onRetry: () -> Unit = {},
    onOpenMobileDrawer: () -> Unit = {},
    onBackToMarket: () -> Unit = {},
    onActivateNearby: (Double?, Double?) -> Unit = { _, _ -> },
    onClearFilters: () -> Unit = {},
    onClearNearby: () -> Unit = {},
    onMarketMarkerSelected: (MarketMapMarker) -> Unit = {},
    onNavigate: (String) -> Unit = {}
)
