package org.com.ui

import androidx.compose.runtime.Composable
import org.com.model.MarketMapMarker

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
    // Placeholder for iOS Market Map
}
