package org.com.ui

import androidx.compose.runtime.*
import kotlinx.browser.document
import kotlinx.coroutines.delay
import org.com.i18n.LocalLocalizationManager
import org.com.model.MarketMapMarker
import kotlin.js.ExperimentalWasmJsInterop
import org.w3c.dom.events.Event

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.marketShowMap === 'function') { window.marketShowMap(); } }")
private external fun marketShowMap()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.marketHideMap === 'function') { window.marketHideMap(); } }")
private external fun marketHideMap()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { return typeof window.marketMap !== 'undefined' && window.marketMap !== null; }")
private external fun marketIsMapReady(): Boolean

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(left, top, width, height, visible) => { if (typeof window.marketSetViewport === 'function') { window.marketSetViewport(left, top, width, height, visible); } }")
private external fun marketSetViewport(left: Double, top: Double, width: Double, height: Double, visible: Boolean)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(isLoading, isEmpty, isNearbyActive, radiusKm, count, emptyTitle, emptySubtitle, clearLabel, errorMessage, hasActiveFilters, retryLabel, backToMarketLabel) => { if (typeof window.marketUpdateOverlayState === 'function') { window.marketUpdateOverlayState(isLoading, isEmpty, isNearbyActive, radiusKm, count, emptyTitle, emptySubtitle, clearLabel, errorMessage, hasActiveFilters, retryLabel, backToMarketLabel); } }")
private external fun marketUpdateOverlayState(
    isLoading: Boolean,
    isEmpty: Boolean,
    isNearbyActive: Boolean,
    radiusKm: Double,
    count: Int,
    emptyTitle: String,
    emptySubtitle: String,
    clearLabel: String,
    errorMessage: String,
    hasActiveFilters: Boolean,
    retryLabel: String,
    backToMarketLabel: String
)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(lang) => { if (typeof window.marketSetLanguage === 'function') { window.marketSetLanguage(lang); } }")
private external fun marketSetLanguage(lang: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(currency) => { if (typeof window.marketSetCurrency === 'function') { window.marketSetCurrency(currency); } }")
private external fun jsMarketSetCurrency(currency: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(markersJson) => { if (typeof window.marketUpdateMarkers === 'function') { window.marketUpdateMarkers(markersJson); } }")
private external fun marketUpdateMarkers(markersJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(lat, lng, radiusKm) => { if (typeof window.marketSetUserLocation === 'function') { window.marketSetUserLocation(lat, lng, radiusKm); } }")
private external fun marketSetUserLocation(lat: Double, lng: Double, radiusKm: Double)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.marketClearUserLocation === 'function') { window.marketClearUserLocation(); } }")
private external fun marketClearUserLocation()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(event) => { return event.detail ? String(event.detail) : null; }")
private external fun getMarketEventDetail(event: Event): String?

private fun String.escapeJson(): String =
    this.replace("\\", "\\\\")
        .replace("\"", "\\\"")
        .replace("\n", "\\n")
        .replace("\r", "\\r")
        .replace("\t", "\\t")

private fun List<MarketMapMarker>.toMarketJsonString(): String {
    val items = joinToString(",") { m ->
        val img = m.imageUrl?.let { "\"${it.escapeJson()}\"" } ?: "null"
        val supply = m.supplyType?.let { "\"${it.escapeJson()}\"" } ?: "null"
        val mtaa = m.mtaa?.let { "\"${it.escapeJson()}\"" } ?: "null"
        val phone = m.contactPhone?.let { "\"${it.escapeJson()}\"" } ?: "null"
        val wa = m.whatsappPhone?.let { "\"${it.escapeJson()}\"" } ?: "null"
        "{\"id\":\"${m.id.escapeJson()}\",\"type\":\"${m.type.escapeJson()}\",\"name\":\"${m.name.escapeJson()}\",\"category\":\"${m.category.escapeJson()}\",\"area\":\"${m.area.escapeJson()}\",\"mtaa\":$mtaa,\"latitude\":${m.latitude},\"longitude\":${m.longitude},\"price\":${m.price},\"priceMode\":\"${m.priceMode.escapeJson()}\",\"supplyType\":$supply,\"verified\":${m.verified},\"physicalLocationVerified\":${m.physicalLocationVerified},\"boosted\":${m.boosted},\"imageUrl\":$img,\"shopId\":${m.shopId ?: "null"},\"sellerUserId\":${m.sellerUserId ?: "null"},\"contactPhone\":$phone,\"whatsappPhone\":$wa}"
    }
    return "[$items]"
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
    val currentOnClearFilters by rememberUpdatedState(onClearFilters)
    val currentOnClearNearby by rememberUpdatedState(onClearNearby)
    val currentOnMarkerSelected by rememberUpdatedState(onMarketMarkerSelected)
    val currentOnRetry by rememberUpdatedState(onRetry)
    val currentOnOpenMobileDrawer by rememberUpdatedState(onOpenMobileDrawer)
    val currentOnBackToMarket by rememberUpdatedState(onBackToMarket)
    val currentOnActivateNearby by rememberUpdatedState(onActivateNearby)
    val langCode = LocalLocalizationManager.current.currentLanguage.code
    val activeCurrency = org.com.util.CurrencyManager.selectedCurrency

    LaunchedEffect(langCode) {
        marketSetLanguage(langCode)
    }

    LaunchedEffect(activeCurrency) {
        jsMarketSetCurrency(activeCurrency.name)
    }

    DisposableEffect(Unit) {
        marketShowMap()
        onDispose {
            marketHideMap()
        }
    }

    SideEffect {
        marketSetViewport(
            left = viewportLeftDp.toDouble(),
            top = viewportTopDp.toDouble(),
            width = viewportWidthDp.toDouble(),
            height = viewportHeightDp.toDouble(),
            visible = isViewportVisible
        )
    }

    LaunchedEffect(viewportLeftDp, viewportTopDp, viewportWidthDp, viewportHeightDp, isViewportVisible) {
        marketSetViewport(
            left = viewportLeftDp.toDouble(),
            top = viewportTopDp.toDouble(),
            width = viewportWidthDp.toDouble(),
            height = viewportHeightDp.toDouble(),
            visible = isViewportVisible
        )
    }

    LaunchedEffect(
        isLoading,
        marketMarkers.size,
        isNearbyActive,
        activeRadiusKm,
        emptyTitle,
        emptySubtitle,
        clearFilterLabel,
        errorMessage,
        hasActiveFilters,
        retryLabel,
        backToMarketLabel
    ) {
        marketUpdateOverlayState(
            isLoading = isLoading,
            isEmpty = marketMarkers.isEmpty(),
            isNearbyActive = isNearbyActive,
            radiusKm = activeRadiusKm ?: 5.0,
            count = marketMarkers.size,
            emptyTitle = emptyTitle,
            emptySubtitle = emptySubtitle,
            clearLabel = clearFilterLabel,
            errorMessage = errorMessage ?: "",
            hasActiveFilters = hasActiveFilters,
            retryLabel = retryLabel,
            backToMarketLabel = backToMarketLabel
        )
    }

    LaunchedEffect(marketMarkers) {
        repeat(25) {
            if (marketIsMapReady()) {
                marketUpdateMarkers(marketMarkers.toMarketJsonString())
                return@LaunchedEffect
            }
            marketShowMap()
            delay(200)
        }
        marketUpdateMarkers(marketMarkers.toMarketJsonString())
    }

    LaunchedEffect(userLocationLat, userLocationLng, activeRadiusKm) {
        if (userLocationLat != null && userLocationLng != null) {
            for (attempt in 0 until 15) {
                if (marketIsMapReady()) break
                delay(150)
            }
            marketSetUserLocation(userLocationLat, userLocationLng, activeRadiusKm ?: 5.0)
        } else {
            marketClearUserLocation()
        }
    }

    DisposableEffect(marketMarkers) {
        val markerListener: (Event) -> Unit = { event ->
            val detail = getMarketEventDetail(event)
            if (!detail.isNullOrBlank()) {
                val marker = marketMarkers.find { m -> detail.contains("\"id\":\"${m.id}\"") }
                    ?: marketMarkers.find { m -> detail.contains(m.id) }
                if (marker != null) {
                    currentOnMarkerSelected(marker)
                }
            }
        }
        val clearFiltersListener: (Event) -> Unit = { _ ->
            currentOnClearFilters()
        }
        val clearNearbyListener: (Event) -> Unit = { _ ->
            currentOnClearNearby()
        }
        val retryListener: (Event) -> Unit = { _ ->
            currentOnRetry()
        }
        val openDrawerListener: (Event) -> Unit = { _ ->
            currentOnOpenMobileDrawer()
        }
        val backToOverviewListener: (Event) -> Unit = { _ ->
            currentOnBackToMarket()
        }
        val nearMeListener: (Event) -> Unit = { event ->
            val detail = getMarketEventDetail(event)?.trim().orEmpty()
            val parts = detail.split(",")
            val lat = parts.getOrNull(0)?.toDoubleOrNull()?.takeIf { it.isFinite() }
            val lng = parts.getOrNull(1)?.toDoubleOrNull()?.takeIf { it.isFinite() }
            currentOnActivateNearby(lat, lng)
        }
        document.addEventListener("marketMarkerClicked", markerListener)
        document.addEventListener("marketClearFilters", clearFiltersListener)
        document.addEventListener("marketClearNearby", clearNearbyListener)
        document.addEventListener("marketRetry", retryListener)
        document.addEventListener("marketOpenDrawer", openDrawerListener)
        document.addEventListener("marketBackToOverview", backToOverviewListener)
        document.addEventListener("marketNearMeRequested", nearMeListener)
        onDispose {
            document.removeEventListener("marketMarkerClicked", markerListener)
            document.removeEventListener("marketClearFilters", clearFiltersListener)
            document.removeEventListener("marketClearNearby", clearNearbyListener)
            document.removeEventListener("marketRetry", retryListener)
            document.removeEventListener("marketOpenDrawer", openDrawerListener)
            document.removeEventListener("marketBackToOverview", backToOverviewListener)
            document.removeEventListener("marketNearMeRequested", nearMeListener)
        }
    }
}
