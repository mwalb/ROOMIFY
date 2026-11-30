package org.com.ui

import androidx.compose.ui.platform.UriHandler
import kotlinx.coroutines.withTimeoutOrNull

suspend fun navigateToExternalGoogleMaps(
    latitude: Double,
    longitude: Double,
    uriHandler: UriHandler,
    mapController: MapController? = null,
    onError: (String) -> Unit
) {
    if (latitude == 0.0 && longitude == 0.0 || latitude.isNaN() || longitude.isNaN()) {
        onError("Property location coordinates are unavailable.")
        return
    }

    var userLat: Double? = null
    var userLng: Double? = null

    if (mapController != null) {
        try {
            val userLoc = withTimeoutOrNull(3000) { mapController.getCurrentLocation() }
            if (userLoc != null && userLoc.latitude != 0.0 && userLoc.longitude != 0.0 && !userLoc.latitude.isNaN()) {
                userLat = userLoc.latitude
                userLng = userLoc.longitude
            }
        } catch (e: Exception) {
            // Permission denied, timeout, or location service disabled
        }
    }

    val directionsUrl = if (userLat != null && userLng != null) {
        "https://www.google.com/maps/dir/?api=1&origin=$userLat,$userLng&destination=$latitude,$longitude&travelmode=driving"
    } else {
        "https://www.google.com/maps/dir/?api=1&destination=$latitude,$longitude&travelmode=driving"
    }

    try {
        uriHandler.openUri(directionsUrl)
    } catch (e: Exception) {
        onError("Unable to open Google Maps: ${e.message}")
    }
}
