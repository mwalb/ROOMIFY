package org.com.ui

import androidx.compose.runtime.*
import kotlinx.browser.document
import kotlinx.coroutines.delay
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
private external fun isMarketMapReady(): Boolean

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(markersJson) => { if (typeof window.marketUpdateMarkers === 'function') { window.marketUpdateMarkers(markersJson); } }")
private external fun marketUpdateMarkers(markersJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(lat, lng) => { if (typeof window.marketSetUserLocation === 'function') { window.marketSetUserLocation(lat, lng); } }")
private external fun marketSetUserLocation(lat: Double, lng: Double)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.marketClearUserLocation === 'function') { window.marketClearUserLocation(); } }")
private external fun marketClearUserLocation()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(event) => { return event.detail ? String(event.detail) : null; }")
private external fun getMarketEventDetail(event: Event): String?

private fun List<MarketMapMarker>.toMarketJsonString(): String {
    val items = joinToString(",") { m ->
        val img = m.imageUrl?.let { "\"${it.replace("\"", "\\\"")}\"" } ?: "null"
        "{\"id\":\"${m.id}\",\"type\":\"${m.type}\",\"name\":\"${m.name.replace("\"", "\\\"")}\",\"category\":\"${m.category.replace("\"", "\\\"")}\",\"area\":\"${m.area.replace("\"", "\\\"")}\",\"latitude\":${m.latitude},\"longitude\":${m.longitude},\"price\":${m.price},\"verified\":${m.verified},\"boosted\":${m.boosted},\"imageUrl\":$img,\"shopId\":${m.shopId ?: "null"}}"
    }
    return "[$items]"
}

@Composable
fun MarketMapContentView(
    marketMarkers: List<MarketMapMarker>,
    selectedMarketMarker: MarketMapMarker?,
    userLocationLat: Double?,
    userLocationLng: Double?,
    onMarketMarkerSelected: (MarketMapMarker) -> Unit
) {
    DisposableEffect(Unit) {
        marketShowMap()
        onDispose {
            marketHideMap()
        }
    }

    LaunchedEffect(marketMarkers) {
        repeat(20) {
            marketShowMap()
            marketUpdateMarkers(marketMarkers.toMarketJsonString())
            delay(200)
        }
    }

    LaunchedEffect(userLocationLat, userLocationLng) {
        if (userLocationLat != null && userLocationLng != null) {
            marketSetUserLocation(userLocationLat, userLocationLng)
        } else {
            marketClearUserLocation()
        }
    }

    DisposableEffect(marketMarkers) {
        val listener: (Event) -> Unit = { event ->
            val detail = getMarketEventDetail(event)
            if (!detail.isNullOrBlank()) {
                val marker = marketMarkers.find { m -> detail.contains(m.id) }
                if (marker != null) {
                    onMarketMarkerSelected(marker)
                }
            }
        }
        document.addEventListener("marketMarkerClicked", listener)
        onDispose {
            document.removeEventListener("marketMarkerClicked", listener)
        }
    }
}
