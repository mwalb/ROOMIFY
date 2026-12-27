package org.com.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.onGloballyPositioned
import kotlinx.browser.document
import kotlinx.browser.window
import kotlinx.coroutines.*
import kotlinx.coroutines.flow.MutableStateFlow
import org.w3c.dom.HTMLDivElement
import org.w3c.dom.HTMLIFrameElement
import org.w3c.dom.events.Event
import org.w3c.dom.MessageEvent
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.js.ExperimentalWasmJsInterop
import kotlin.js.JsAny
import kotlin.js.JsNumber
import kotlin.js.JsString

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(message) => console.log(message)")
external fun consoleLog(message: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => ({})")
external fun createJsObject(): JsAny

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(obj, key, value) => { obj[key] = value; }")
external fun setJsProperty(obj: JsAny, key: String, value: JsAny?)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(str) => encodeURIComponent(str)")
external fun jsEncodeURIComponent(str: String): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(s) => s")
external fun toJsString(s: String): JsString

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(n) => n")
external fun toJsNumber(n: Double): JsNumber

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(n) => Number(n)")
external fun fromJsNumber(n: JsNumber): Double

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(onSuccess, onError) => { " +
    "if (navigator.geolocation) { " +
    "  navigator.geolocation.getCurrentPosition( " +
    "    (pos) => onSuccess({ lat: pos.coords.latitude, lng: pos.coords.longitude }), " +
    "    (err) => onError(err.message) " +
    "  ); " +
    "} else { onError('Geolocation not supported'); } " +
    "}")
private external fun jsGetCurrentLocation(onSuccess: (JsAny) -> Unit, onError: (JsAny) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
external interface JsLocation : JsAny {
    val lat: JsNumber
    val lng: JsNumber
}

@OptIn(ExperimentalWasmJsInterop::class)
external interface MapMessageData : JsAny {
    val action: JsString?
    val lat: JsNumber?
    val lng: JsNumber?
    val address: JsString?
    val formattedAddress: JsString?
    val placeId: JsString?
    val message: JsString?
    val resultsJson: JsString?
    val name: JsString?
}

@Composable
actual fun createMapController(
    apiKey: String?,
    onLocationSelected: (AddressResult) -> Unit,
    onError: (String) -> Unit
): MapController {
    return remember {
        WebMapController(
            apiKey = apiKey ?: "AIzaSyC5dFWyMxkYrIsNETjiuT4gajRzKEiIngg",
            onLocationSelected = onLocationSelected,
            onError = onError
        )
    }
}

@Composable
@OptIn(ExperimentalWasmJsInterop::class)
actual fun PlatformMap(
    controller: MapController,
    modifier: Modifier,
    onMapClicked: ((Double, Double) -> Unit)?,
    onMapReady: (() -> Unit)?,
    isVisible: Boolean
) {
    val webController = controller as? WebMapController ?: return
    val mapContainerId = remember { "map_${window.performance.now()}" }
    var elementX by remember { mutableStateOf(0f) }
    var elementY by remember { mutableStateOf(0f) }
    var elementWidth by remember { mutableStateOf(0f) }
    var elementHeight by remember { mutableStateOf(0f) }

    val container = remember {
        document.createElement("div").unsafeCast<HTMLDivElement>().apply {
            id = mapContainerId
            style.position = "absolute"
            style.zIndex = "10" 
            style.backgroundColor = "#e5e3df"
            style.display = "none" 
        }
    }

    DisposableEffect(Unit) {
        val composeTarget = document.getElementById("ComposeTarget")
        composeTarget?.appendChild(container)
        
        loadMapHtml(container, webController, onMapClicked, onMapReady)

        onDispose {
            container.remove()
        }
    }

    SideEffect {
        container.style.left = "${elementX}px"
        container.style.top = "${elementY}px"
        container.style.width = "${elementWidth}px"
        container.style.height = "${elementHeight}px"
        if (elementWidth > 0 && elementHeight > 0 && isVisible) {
            container.style.display = "block"
        } else {
            container.style.display = "none"
        }
    }

    Box(
        modifier = modifier.onGloballyPositioned { layoutCoordinates ->
            val position = layoutCoordinates.localToWindow(androidx.compose.ui.geometry.Offset.Zero)
            elementX = position.x
            elementY = position.y
            elementWidth = layoutCoordinates.size.width.toFloat()
            elementHeight = layoutCoordinates.size.height.toFloat()
        }
    )
}

@OptIn(ExperimentalWasmJsInterop::class)
private fun loadMapHtml(
    container: HTMLDivElement,
    controller: WebMapController,
    onMapClicked: ((Double, Double) -> Unit)?,
    onMapReady: (() -> Unit)?
) {
    val iframe = document.createElement("iframe").unsafeCast<HTMLIFrameElement>().apply {
        style.width = "100%"
        style.height = "100%"
        style.border = "none"
        style.position = "absolute"
        style.top = "0"
        style.left = "0"
        style.zIndex = "1"
        style.backgroundColor = "#e5e3df"

        val htmlContent = buildMapHtml(controller.apiKey)
        val dataUrl = "data:text/html;charset=utf-8,${jsEncodeURIComponent(htmlContent)}"
        this.src = dataUrl
    }

    controller.iframe = iframe
    container.appendChild(iframe)

    val messageHandler: (Event) -> Unit = { event ->
        try {
            val messageEvent = event.unsafeCast<MessageEvent>()
            val data = messageEvent.data?.unsafeCast<MapMessageData>()

            if (data != null) {
                val action = data.action?.toString()
                when (action) {
                    "mapClick" -> {
                        val lat = data.lat?.let { fromJsNumber(it) } ?: 0.0
                        val lng = data.lng?.let { fromJsNumber(it) } ?: 0.0
                        controller.handleMapClick(lat, lng)
                        onMapClicked?.invoke(lat, lng)
                    }
                    "addressFound" -> {
                        val address = AddressResult(
                            address = data.name?.toString() ?: data.address?.toString() ?: "Unknown address",
                            latitude = data.lat?.let { fromJsNumber(it) } ?: 0.0,
                            longitude = data.lng?.let { fromJsNumber(it) } ?: 0.0,
                            formattedAddress = data.formattedAddress?.toString() ?: "Unknown address",
                            placeId = data.placeId?.toString()
                        )
                        controller._selectedAddress.value = address
                        controller._selectedLocation.value = LocationResult(
                            latitude = address.latitude,
                            longitude = address.longitude
                        )
                        controller.onLocationSelected(address)
                    }
                    "mapReady" -> {
                        onMapReady?.invoke()
                    }
                    "error" -> {
                        controller.onError(data.message?.toString() ?: "Unknown error")
                    }
                }
            }
        } catch (e: Exception) {
            consoleLog("Message parsing error: ${e.message}")
        }
    }

    window.addEventListener("message", messageHandler, false)
}

private fun buildMapHtml(apiKey: String): String {
    return """
        <!DOCTYPE html>
        <html lang="en">
        <head>
            <meta charset="UTF-8">
            <meta name="viewport" content="width=device-width, initial-scale=1.0">
            <title>Map</title>
            <style>
                * { margin: 0; padding: 0; box-sizing: border-box; }
                html, body { width: 100%; height: 100%; overflow: hidden; background: #e5e3df; }
                #map { width: 100%; height: 100%; }
            </style>
            <script src="https://maps.googleapis.com/maps/api/js?key=$apiKey&libraries=places&loading=async"></script>
        </head>
        <body>
            <div id="map"></div>
            <script>
                let map;
                let marker;
                let geocoder;
                let infoWindow;
                
                function initMap() {
                    const defaultLocation = { lat: -6.7924, lng: 39.2083 };
                    map = new google.maps.Map(document.getElementById('map'), {
                        center: defaultLocation,
                        zoom: 13,
                        zoomControl: true,
                        mapTypeControl: false,
                        streetViewControl: true,
                        fullscreenControl: true
                    });
                    geocoder = new google.maps.Geocoder();
                    infoWindow = new google.maps.InfoWindow();
                    
                    map.addListener('click', function(e) {
                        const lat = e.latLng.lat();
                        const lng = e.latLng.lng();
                        setMarker(lat, lng, 'Selected Location');
                        reverseGeocode(lat, lng);
                        sendMessage('mapClick', { lat: lat, lng: lng });
                    });
                }
                
                function setMarker(lat, lng, title) {
                    if (marker) marker.setMap(null);
                    marker = new google.maps.Marker({
                        position: { lat: lat, lng: lng }, map: map,
                        title: title || 'Selected Location', draggable: true
                    });
                    map.setCenter({ lat: lat, lng: lng });
                }
                
                function reverseGeocode(lat, lng) {
                    geocoder.geocode({ location: { lat: lat, lng: lng } }, function(results, status) {
                        if (status === 'OK' && results[0]) {
                            const result = results[0];
                            const address = result.formatted_address;
                            let name = "";
                            
                            // Try to find a better name from address components
                            for (let component of result.address_components) {
                                if (component.types.includes('point_of_interest') || 
                                    component.types.includes('establishment') ||
                                    component.types.includes('premise')) {
                                    name = component.long_name;
                                    break;
                                }
                            }
                            if (!name) name = address.split(',')[0];

                            sendMessage('addressFound', { 
                                name: name,
                                address: address, 
                                formattedAddress: address, 
                                lat: lat, 
                                lng: lng, 
                                placeId: result.place_id 
                            });
                        }
                    });
                }
                
                function sendMessage(action, data) {
                    window.parent.postMessage({ action: action, ...data }, '*');
                }
                
                window.initMap = initMap;
                
                window.addEventListener('message', function(event) {
                    const data = event.data;
                    if (!data || !data.action) return;
                    switch(data.action) {
                        case 'setCenter': map.setCenter({ lat: data.lat, lng: data.lng }); break;
                        case 'searchAddress':
                            if (!geocoder) return;
                            geocoder.geocode({ address: data.query }, function(results, status) {
                                if (status === 'OK') {
                                    const mapped = results.map(r => {
                                        let name = "";
                                        for (let component of r.address_components) {
                                            if (component.types.includes('point_of_interest') || 
                                                component.types.includes('establishment')) {
                                                name = component.long_name;
                                                break;
                                            }
                                        }
                                        if (!name) name = r.formatted_address.split(',')[0];

                                        return {
                                            address: name,
                                            formattedAddress: r.formatted_address,
                                            latitude: r.geometry.location.lat(),
                                            longitude: r.geometry.location.lng(),
                                            placeId: r.place_id
                                        };
                                    });
                                    sendMessage('searchResults', { resultsJson: JSON.stringify(mapped) });
                                } else {
                                    sendMessage('searchResults', { resultsJson: '[]' });
                                }
                            });
                            break;
                        case 'reverseGeocode': reverseGeocode(data.lat, data.lng); break;
                    }
                });
            </script>
        </body>
        </html>
    """.trimIndent()
}


class WebMapController(
    val apiKey: String,
    val onLocationSelected: (AddressResult) -> Unit,
    val onError: (String) -> Unit
) : MapController {

    var iframe: HTMLIFrameElement? = null
    private val scope = CoroutineScope(Dispatchers.Default + SupervisorJob())

    internal val _selectedLocation = MutableStateFlow<LocationResult?>(null)
    override val selectedLocation: MutableStateFlow<LocationResult?> = _selectedLocation

    internal val _selectedAddress = MutableStateFlow<AddressResult?>(null)
    override val selectedAddress: MutableStateFlow<AddressResult?> = _selectedAddress

    fun handleMapClick(lat: Double, lng: Double) {
        _selectedLocation.value = LocationResult(lat, lng)
    }

    @OptIn(ExperimentalWasmJsInterop::class)
    override suspend fun searchAddress(query: String): List<AddressResult> {
        return suspendCancellableCoroutine { continuation ->
            try {
                val listener = object : (Event) -> Unit {
                    override fun invoke(event: Event) {
                        val messageEvent = event.unsafeCast<MessageEvent>()
                        val data = messageEvent.data?.unsafeCast<MapMessageData>()
                        if (data != null && data.action?.toString() == "searchResults") {
                            window.removeEventListener("message", this)
                            val json = data.resultsJson?.toString() ?: "[]"
                            try {
                                val results = kotlinx.serialization.json.Json.decodeFromString<List<AddressResult>>(json)
                                continuation.resume(results)
                            } catch (e: Exception) {
                                continuation.resume(emptyList())
                            }
                        }
                    }
                }
                window.addEventListener("message", listener)
                val message = createJsObject()
                setJsProperty(message, "action", toJsString("searchAddress"))
                setJsProperty(message, "query", toJsString(query))
                iframe?.contentWindow?.postMessage(message, "*")
                scope.launch {
                    delay(5000)
                    if (continuation.isActive) {
                        window.removeEventListener("message", listener)
                        continuation.resume(emptyList())
                    }
                }
            } catch (e: Exception) { continuation.resumeWithException(e) }
        }
    }

    @OptIn(ExperimentalWasmJsInterop::class)
    override suspend fun reverseGeocode(lat: Double, lng: Double): AddressResult {
        return suspendCancellableCoroutine { continuation ->
            try {
                val listener = object : (Event) -> Unit {
                    override fun invoke(event: Event) {
                        val messageEvent = event.unsafeCast<MessageEvent>()
                        val data = messageEvent.data?.unsafeCast<MapMessageData>()
                        if (data != null && data.action?.toString() == "addressFound") {
                            window.removeEventListener("message", this)
                            val result = AddressResult(
                                address = data.name?.toString() ?: data.address?.toString() ?: "Selected Location",
                                latitude = data.lat?.let { fromJsNumber(it) } ?: lat,
                                longitude = data.lng?.let { fromJsNumber(it) } ?: lng,
                                formattedAddress = data.formattedAddress?.toString() ?: "Selected Location"
                            )
                            continuation.resume(result)
                        }
                    }
                }
                window.addEventListener("message", listener)
                val message = createJsObject()
                setJsProperty(message, "action", toJsString("reverseGeocode"))
                setJsProperty(message, "lat", toJsNumber(lat))
                setJsProperty(message, "lng", toJsNumber(lng))
                iframe?.contentWindow?.postMessage(message, "*")
                scope.launch {
                    delay(3000)
                    if (continuation.isActive) {
                        window.removeEventListener("message", listener)
                        continuation.resume(AddressResult("Selected Location", lat, lng, "Selected Location"))
                    }
                }
            } catch (e: Exception) { continuation.resumeWithException(e) }
        }
    }

    override suspend fun getCurrentLocation(): LocationResult {
        return suspendCancellableCoroutine { continuation ->
            jsGetCurrentLocation(
                { pos ->
                    val loc = pos.unsafeCast<JsLocation>()
                    continuation.resume(LocationResult(fromJsNumber(loc.lat), fromJsNumber(loc.lng)))
                },
                { err -> continuation.resumeWithException(Exception(err.toString())) }
            )
        }
    }

    @OptIn(ExperimentalWasmJsInterop::class)
    override fun setMapCenter(lat: Double, lng: Double) {
        val message = createJsObject()
        setJsProperty(message, "action", toJsString("setCenter"))
        setJsProperty(message, "lat", toJsNumber(lat))
        setJsProperty(message, "lng", toJsNumber(lng))
        iframe?.contentWindow?.postMessage(message, "*")
    }

    override fun setMarker(lat: Double, lng: Double, title: String?) {}
    override fun clearMarkers() {}
    override fun showRoute(origin: org.com.ui.LatLng, destination: org.com.ui.LatLng) {}
    override fun clearRoute() {}
}

@Composable
@OptIn(ExperimentalWasmJsInterop::class)
actual fun PlatformLocationMap(
    latitude: String?,
    longitude: String?,
    modifier: Modifier,
    initialSearch: String?,
    title: String?,
    onLocationSelected: (AddressResult) -> Unit,
    onLocationConfirmed: (AddressResult) -> Unit,
    onDismiss: () -> Unit
) {
    val lat = latitude?.toDoubleOrNull() ?: -6.7924
    val lng = longitude?.toDoubleOrNull() ?: 39.2083
    val isDefaultCoords = (latitude.isNullOrBlank() || latitude == "-6.7924") && (longitude.isNullOrBlank() || longitude == "39.2083")
    val mapId = remember { "full_map_picker_${window.performance.now().toInt()}" }
    val safeInitialSearch = (initialSearch ?: "")
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")
    val safeTitle = (title ?: "Select Property Location")
        .replace("&", "&amp;")
        .replace("\"", "&quot;")
        .replace("<", "&lt;")
        .replace(">", "&gt;")

    val container = remember {
        document.createElement("div").unsafeCast<HTMLDivElement>().apply {
            id = mapId
            style.position = "fixed"
            style.top = "0"
            style.left = "0"
            style.width = "100vw"
            style.height = "100vh"
            style.zIndex = "30000"
            style.backgroundColor = "#F8FAFC"
            style.display = "flex"
            style.flexDirection = "column"
        }
    }

    DisposableEffect(Unit) {
        document.body?.appendChild(container)

        container.innerHTML = """
            <style>
                .pac-container {
                    z-index: 40000 !important;
                    border-radius: 12px !important;
                    box-shadow: 0 12px 28px rgba(20, 33, 112, 0.18) !important;
                    border: 1px solid #D5E0F0 !important;
                    font-family: 'Inter', sans-serif !important;
                    margin-top: 4px !important;
                }
                .pac-item {
                    padding: 10px 14px !important;
                    cursor: pointer !important;
                    font-size: 13px !important;
                }
                .pac-item:hover {
                    background-color: #EEF2FF !important;
                }
                .pac-item-query {
                    font-size: 14px !important;
                    font-weight: 700 !important;
                    color: #142170 !important;
                }
            </style>
            <div id="${mapId}_header" style="padding: 14px 18px; background: white; border-bottom: 1px solid #E2E8F0; display: flex; flex-direction: column; gap: 12px; box-shadow: 0 2px 10px rgba(0,0,0,0.04); z-index: 2;">
                <div style="display: flex; align-items: center; justify-content: space-between;">
                    <div>
                        <h3 style="margin: 0; font-family: 'Inter', sans-serif; font-size: 18px; font-weight: 800; color: #142170;">$safeTitle</h3>
                        <div style="font-family: 'Inter', sans-serif; font-size: 12px; color: #64748B;">Search by place name, choose from live suggestions, or drag the map pin</div>
                    </div>
                    <button id="${mapId}_close" style="background: #F1F5F9; border: none; width: 36px; height: 36px; border-radius: 50%; font-size: 22px; cursor: pointer; color: #334155; display: flex; align-items: center; justify-content: center;">&times;</button>
                </div>
                <div style="display: flex; gap: 8px; flex-wrap: wrap;">
                    <div id="${mapId}_search_wrap" style="flex: 1; min-width: 220px; position: relative;">
                        <input id="${mapId}_search_input" type="text" autocomplete="off" value="$safeInitialSearch" placeholder="Search area, street, or landmark..." 
                            style="width: 100%; height: 44px; padding: 0 16px; border: 1.5px solid #CBD5E1; border-radius: 10px; font-family: 'Inter', sans-serif; font-size: 14px; outline: none; color: #0F172A; font-weight: 600;">
                        <div id="${mapId}_ac_dropdown" style="display: none; position: absolute; top: calc(100% + 4px); left: 0; right: 0; background: #FFFFFF; border: 1px solid #D5E0F0; border-radius: 12px; box-shadow: 0 14px 32px rgba(20,33,112,0.18); max-height: 320px; overflow-y: auto; z-index: 41000; font-family: 'Inter', sans-serif;"></div>
                    </div>
                    <button id="${mapId}_search_btn" 
                        style="height: 44px; padding: 0 20px; background: #142170; color: white; border: none; border-radius: 10px; font-weight: 800; font-size: 13px; cursor: pointer;">
                        Search Place
                    </button>
                    <button id="${mapId}_gps_btn" title="My GPS" 
                        style="height: 44px; width: 44px; background: #EEF2FF; color: #142170; border: 1.5px solid #C7D2FE; border-radius: 10px; cursor: pointer; display: flex; align-items: center; justify-content: center; padding: 0; flex-shrink: 0;">
                        <svg width="20" height="20" viewBox="0 0 24 24" fill="none" stroke="#142170" stroke-width="2.5" stroke-linecap="round" stroke-linejoin="round">
                            <circle cx="12" cy="12" r="8"></circle>
                            <line x1="12" y1="2" x2="12" y2="4"></line>
                            <line x1="12" y1="20" x2="12" y2="22"></line>
                            <line x1="2" y1="12" x2="4" y2="12"></line>
                            <line x1="20" y1="12" x2="22" y2="12"></line>
                            <circle cx="12" cy="12" r="3" fill="#142170"></circle>
                        </svg>
                    </button>
                </div>
                <div id="${mapId}_search_status" style="font-family: 'Inter', sans-serif; font-size: 12px; font-weight: 600; color: #64748B; display: none;"></div>
            </div>
            <div id="${mapId}_canvas" style="flex: 1; background: #e5e3df;"></div>
            <div id="${mapId}_footer" style="padding: 18px 20px; background: white; box-shadow: 0 -4px 18px rgba(20,33,112,0.10); border-top: 1px solid #E2E8F0; z-index: 2;">
                <div style="font-family: 'Inter', sans-serif; font-size: 11px; font-weight: 700; text-transform: uppercase; letter-spacing: 0.6px; color: #64748B; margin-bottom: 4px;">Pinned Location Address</div>
                <div id="${mapId}_address" style="font-family: 'Inter', sans-serif; font-size: 15px; font-weight: 800; min-height: 22px; line-height: 1.35; color: #0F172A; margin-bottom: 12px;">
                    Click on the map or search a place name above...
                </div>
                <div id="${mapId}_coords" style="display: none;"></div>
                <button id="${mapId}_confirm" disabled 
                    style="width: 100%; height: 50px; background: #142170; color: white; border: none; border-radius: 12px; font-weight: 800; font-size: 14px; cursor: pointer; transition: opacity 0.2s;">
                    CONFIRM THIS LOCATION
                </button>
            </div>
        """.trimIndent()

        val script = document.createElement("script")
        script.textContent = """
            (function() {
                const mapCanvas = document.getElementById('${mapId}_canvas');
                const confirmBtn = document.getElementById('${mapId}_confirm');
                const addressText = document.getElementById('${mapId}_address');
                const coordsText = document.getElementById('${mapId}_coords');
                const closeBtn = document.getElementById('${mapId}_close');
                const searchWrap = document.getElementById('${mapId}_search_wrap');
                const searchInput = document.getElementById('${mapId}_search_input');
                const acDropdown = document.getElementById('${mapId}_ac_dropdown');
                const searchBtn = document.getElementById('${mapId}_search_btn');
                const gpsBtn = document.getElementById('${mapId}_gps_btn');
                const searchStatus = document.getElementById('${mapId}_search_status');

                let selectedPos = { lat: $lat, lng: $lng };
                let formattedAddress = "";
                let knownName = "";

                const map = new google.maps.Map(mapCanvas, {
                    center: selectedPos,
                    zoom: 15,
                    zoomControl: true,
                    mapTypeControl: false,
                    streetViewControl: false,
                    fullscreenControl: false,
                    gestureHandling: "greedy"
                });

                const marker = new google.maps.Marker({
                    position: selectedPos,
                    map: map,
                    draggable: true,
                    animation: google.maps.Animation.DROP
                });

                const geocoder = new google.maps.Geocoder();
                const placesService = (google.maps.places && typeof google.maps.places.PlacesService === "function")
                    ? new google.maps.places.PlacesService(map)
                    : null;
                const acService = (google.maps.places && typeof google.maps.places.AutocompleteService === "function")
                    ? new google.maps.places.AutocompleteService()
                    : null;

                let acReqSeq = 0;
                let acTimer = null;

                function escText(str) {
                    return String(str || "").replace(/&/g, "&amp;").replace(/</g, "&lt;").replace(/>/g, "&gt;");
                }

                function pickSuggestion(item) {
                    acDropdown.style.display = "none";
                    if (!item) return;
                    if (item.type === "google" && item.placeId && placesService) {
                        searchStatus.innerText = "Moving pin to " + item.name + "...";
                        searchStatus.style.display = "block";
                        placesService.getDetails(
                            { placeId: item.placeId, fields: ["name", "geometry", "formatted_address"] },
                            function(place, status) {
                                searchStatus.style.display = "none";
                                if (status === google.maps.places.PlacesServiceStatus.OK && place && place.geometry && place.geometry.location) {
                                    if (place.geometry.viewport) map.fitBounds(place.geometry.viewport);
                                    else { map.setCenter(place.geometry.location); map.setZoom(17); }
                                    const title = place.name || item.name;
                                    updateLocation(place.geometry.location, false, title, place.formatted_address || title);
                                } else {
                                    searchInput.value = item.name;
                                    performSearch();
                                }
                            }
                        );
                        return;
                    }
                    if (item.lat && item.lng) {
                        const pos = { lat: Number(item.lat), lng: Number(item.lng) };
                        map.setCenter(pos);
                        map.setZoom(16);
                        searchStatus.style.display = "none";
                        const fullLabel = item.subtitle ? (item.name + ", " + item.subtitle) : item.name;
                        updateLocation(pos, false, item.name, fullLabel);
                    } else {
                        searchInput.value = item.name;
                        performSearch();
                    }
                }

                function renderPickerDropdown(query, localRes, extItems) {
                    acDropdown.innerHTML = "";
                    const seen = {};
                    let count = 0;

                    function addSec(label) {
                        const h = document.createElement("div");
                        h.style.cssText = "padding:6px 14px;font-size:10px;font-weight:800;text-transform:uppercase;letter-spacing:0.6px;color:#64748B;background:#F8FAFC;border-bottom:1px solid #EEF2F6;";
                        h.textContent = label;
                        acDropdown.appendChild(h);
                    }

                    function addOpt(item, icon, tagText) {
                        count++;
                        const el = document.createElement("div");
                        el.style.cssText = "padding:10px 14px;cursor:pointer;display:flex;align-items:center;gap:10px;border-bottom:1px solid #F1F5F9;";
                        el.innerHTML =
                            '<span style="font-size:15px;">' + icon + '</span>' +
                            '<div style="flex:1;min-width:0;">' +
                                '<div style="font-size:13.5px;font-weight:700;color:#0F172A;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">' + escText(item.name) + '</div>' +
                                '<div style="font-size:11.5px;color:#64748B;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;">' + escText(item.subtitle || "Tanzania") + '</div>' +
                            '</div>' +
                            (tagText ? '<span style="font-size:10px;font-weight:700;padding:2px 7px;border-radius:999px;background:#EEF2FF;color:#142170;">' + escText(tagText) + '</span>' : '');
                        el.addEventListener("mouseenter", function() { el.style.background = "#EEF2FF"; });
                        el.addEventListener("mouseleave", function() { el.style.background = "#FFFFFF"; });
                        el.addEventListener("mousedown", function(e) {
                            e.preventDefault();
                            pickSuggestion(item);
                        });
                        acDropdown.appendChild(el);
                    }

                    if (localRes && localRes.primary && localRes.primary.length > 0) {
                        addSec(localRes.isPopularMode ? "Popular Areas in Tanzania" : "Matching Areas & Places");
                        localRes.primary.slice(0, 5).forEach(function(p) {
                            seen[p.name.toLowerCase().split(",")[0].trim()] = true;
                            addOpt(p, p.cat === "university" ? "🎓" : "📍", p.cat === "district" ? "District" : "");
                        });
                    }

                    if (localRes && localRes.related && localRes.related.length > 0) {
                        addSec("Related & Nearby Areas");
                        localRes.related.slice(0, 4).forEach(function(r) {
                            seen[r.name.toLowerCase().split(",")[0].trim()] = true;
                            addOpt(r, "🏘️", "Nearby");
                        });
                    }

                    const filteredExt = (extItems || []).filter(function(ex) {
                        const k = String(ex.name || "").toLowerCase().split(",")[0].trim();
                        if (!k || seen[k]) return false;
                        seen[k] = true;
                        return true;
                    });
                    if (filteredExt.length > 0) {
                        addSec("More Locations on Map");
                        filteredExt.slice(0, 5).forEach(function(ex) {
                            addOpt(ex, "🧭", "Map");
                        });
                    }

                    acDropdown.style.display = count > 0 ? "block" : "none";
                }

                const tzHubs = [
                    { name: "Mikocheni", sub: "Kinondoni, Dar es Salaam", lat: -6.7689, lng: 39.2512, cat: "area" },
                    { name: "Sinza", sub: "Ubungo, Dar es Salaam", lat: -6.7866, lng: 39.2275, cat: "area" },
                    { name: "Masaki", sub: "Kinondoni, Dar es Salaam", lat: -6.7518, lng: 39.2798, cat: "area" },
                    { name: "Oysterbay", sub: "Kinondoni, Dar es Salaam", lat: -6.7764, lng: 39.2792, cat: "area" },
                    { name: "Kinondoni", sub: "Kinondoni, Dar es Salaam", lat: -6.7834, lng: 39.2665, cat: "district" },
                    { name: "Mwenge", sub: "Kinondoni, Dar es Salaam", lat: -6.7689, lng: 39.2286, cat: "area" },
                    { name: "Kijitonyama", sub: "Kinondoni, Dar es Salaam", lat: -6.7785, lng: 39.2422, cat: "area" },
                    { name: "Mbezi Beach", sub: "Kinondoni, Dar es Salaam", lat: -6.7068, lng: 39.2148, cat: "area" },
                    { name: "Ubungo", sub: "Ubungo, Dar es Salaam", lat: -6.7924, lng: 39.2083, cat: "district" },
                    { name: "Kimara", sub: "Ubungo, Dar es Salaam", lat: -6.7918, lng: 39.1665, cat: "area" },
                    { name: "Kariakoo", sub: "Ilala, Dar es Salaam", lat: -6.8211, lng: 39.2747, cat: "area" },
                    { name: "Posta (CBD)", sub: "Ilala, Dar es Salaam", lat: -6.8161, lng: 39.2894, cat: "area" },
                    { name: "Tabata", sub: "Ilala, Dar es Salaam", lat: -6.8286, lng: 39.2163, cat: "area" },
                    { name: "Goba", sub: "Ubungo, Dar es Salaam", lat: -6.7166, lng: 39.1674, cat: "area" },
                    { name: "Tegeta", sub: "Kinondoni, Dar es Salaam", lat: -6.6552, lng: 39.1932, cat: "area" },
                    { name: "Kigamboni", sub: "Kigamboni, Dar es Salaam", lat: -6.8428, lng: 39.3264, cat: "district" },
                    { name: "UDSM", sub: "Ubungo, Dar es Salaam", lat: -6.7795, lng: 39.2055, cat: "university" },
                    { name: "Arusha", sub: "Arusha, Tanzania", lat: -3.3869, lng: 36.6830, cat: "city" },
                    { name: "Dodoma", sub: "Dodoma, Tanzania", lat: -6.1630, lng: 35.7516, cat: "city" },
                    { name: "Mwanza", sub: "Mwanza, Tanzania", lat: -2.5164, lng: 32.9175, cat: "city" },
                    { name: "Morogoro", sub: "Morogoro, Tanzania", lat: -6.8278, lng: 37.6591, cat: "city" },
                    { name: "Zanzibar", sub: "Zanzibar, Tanzania", lat: -6.1659, lng: 39.1990, cat: "city" }
                ];

                function updatePickerAutocomplete(q) {
                    const seq = ++acReqSeq;
                    let localRes = (typeof window.roomifyComputeSmartPlaces === "function")
                        ? window.roomifyComputeSmartPlaces(q)
                        : (typeof window.parent !== "undefined" && typeof window.parent.roomifyComputeSmartPlaces === "function"
                           ? window.parent.roomifyComputeSmartPlaces(q)
                           : null);

                    if (!localRes || (!localRes.primary?.length && !localRes.related?.length)) {
                        const qLower = (q || "").toLowerCase().trim();
                        if (!qLower) {
                            localRes = {
                                isPopularMode: true,
                                primary: tzHubs.slice(0, 6).map(h => ({ name: h.name, subtitle: h.sub, lat: h.lat, lng: h.lng, cat: h.cat })),
                                related: []
                            };
                        } else {
                            const matched = tzHubs.filter(h => h.name.toLowerCase().startsWith(qLower) || h.name.toLowerCase().includes(qLower) || h.sub.toLowerCase().includes(qLower));
                            localRes = {
                                isPopularMode: false,
                                primary: matched.slice(0, 6).map(h => ({ name: h.name, subtitle: h.sub, lat: h.lat, lng: h.lng, cat: h.cat })),
                                related: []
                            };
                        }
                    }

                    renderPickerDropdown(q, localRes, []);

                    if (!q || q.length < 1) return;
                    if (acTimer) clearTimeout(acTimer);
                    acTimer = setTimeout(function() {
                        if (seq !== acReqSeq) return;
                        if (acService) {
                            acService.getPlacePredictions(
                                { input: q, componentRestrictions: { country: "tz" } },
                                function(preds, status) {
                                    if (seq !== acReqSeq) return;
                                    if (status === google.maps.places.PlacesServiceStatus.OK && Array.isArray(preds) && preds.length > 0) {
                                        const gItems = preds.slice(0, 5).map(function(pr) {
                                            return {
                                                type: "google",
                                                name: (pr.structured_formatting && pr.structured_formatting.main_text) || pr.description,
                                                subtitle: (pr.structured_formatting && pr.structured_formatting.secondary_text) || "Tanzania",
                                                placeId: pr.place_id
                                            };
                                        });
                                        renderPickerDropdown(q, localRes, gItems);
                                    } else if (q.length >= 1) {
                                        fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&countrycodes=tz&limit=4&q=" + encodeURIComponent(q))
                                            .then(function(r) { return r.json(); })
                                            .then(function(list) {
                                                if (seq !== acReqSeq || !Array.isArray(list)) return;
                                                const osmItems = list.map(function(o) {
                                                    const parts = String(o.display_name || q).split(",").map(function(s) { return s.trim(); });
                                                    return { type: "osm", name: o.name || parts[0] || q, subtitle: parts.slice(1, 3).join(", "), lat: Number(o.lat), lng: Number(o.lon) };
                                                });
                                                renderPickerDropdown(q, localRes, osmItems);
                                            }).catch(function() {});
                                    }
                                }
                            );
                        } else if (q.length >= 1) {
                            fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&countrycodes=tz&limit=4&q=" + encodeURIComponent(q))
                                .then(function(r) { return r.json(); })
                                .then(function(list) {
                                    if (seq !== acReqSeq || !Array.isArray(list)) return;
                                    const osmItems = list.map(function(o) {
                                        const parts = String(o.display_name || q).split(",").map(function(s) { return s.trim(); });
                                        return { type: "osm", name: o.name || parts[0] || q, subtitle: parts.slice(1, 3).join(", "), lat: Number(o.lat), lng: Number(o.lon) };
                                    });
                                    renderPickerDropdown(q, localRes, osmItems);
                                }).catch(function() {});
                        }
                    }, 50);
                }

                searchInput.addEventListener("input", function() {
                    updatePickerAutocomplete(searchInput.value.trim());
                });
                searchInput.addEventListener("focus", function() {
                    updatePickerAutocomplete(searchInput.value.trim());
                });
                document.addEventListener("click", function(e) {
                    if (searchWrap && !searchWrap.contains(e.target)) {
                        acDropdown.style.display = "none";
                    }
                });

                function updateLocation(latLng, skipGeocode = false, providedName = null, providedFormattedAddress = null) {
                    selectedPos = latLng;
                    marker.setPosition(latLng);
                    confirmBtn.disabled = false;
                    confirmBtn.style.opacity = "1";

                    const latVal = typeof latLng.lat === 'function' ? latLng.lat() : latLng.lat;
                    const lngVal = typeof latLng.lng === 'function' ? latLng.lng() : latLng.lng;
                    coordsText.innerText = "Coordinates: " + latVal.toFixed(6) + ", " + lngVal.toFixed(6);

                    if (skipGeocode) return;

                    if (providedName) {
                        knownName = providedName;
                        formattedAddress = providedFormattedAddress || providedName;
                        const displayCombined = (formattedAddress && formattedAddress.toLowerCase().indexOf(knownName.toLowerCase()) === -1)
                            ? (knownName + ", " + formattedAddress)
                            : formattedAddress;
                        addressText.innerText = displayCombined;
                        confirmBtn.disabled = false;
                        confirmBtn.style.opacity = "1";
                        window.postMessage({
                            action: 'locationUpdated',
                            lat: latVal,
                            lng: lngVal,
                            address: displayCombined,
                            formattedAddress: displayCombined
                        }, '*');
                        return;
                    }

                    confirmBtn.disabled = true;
                    confirmBtn.style.opacity = "0.5";
                    addressText.innerText = "Resolving place name...";

                    geocoder.geocode({ location: latLng }, (results, status) => {
                        confirmBtn.disabled = false;
                        confirmBtn.style.opacity = "1";

                        if (status === "OK" && results && results[0]) {
                            const result = results[0];
                            formattedAddress = result.formatted_address;

                            knownName = "";
                            const namePriority = [
                                'point_of_interest',
                                'establishment',
                                'natural_feature',
                                'neighborhood',
                                'sublocality_level_1',
                                'sublocality',
                                'locality',
                                'route'
                            ];

                            for (let type of namePriority) {
                                for (let component of (result.address_components || [])) {
                                    if (component.types && component.types.includes(type) && !component.long_name.includes('+')) {
                                        knownName = component.long_name;
                                        break;
                                    }
                                }
                                if (knownName) break;
                            }

                            if (!knownName) knownName = formattedAddress.split(',')[0];

                            const cleanDisplay = (formattedAddress && !formattedAddress.trim().startsWith('Coordinates:'))
                                ? formattedAddress
                                : knownName;

                            addressText.innerText = cleanDisplay;

                            window.postMessage({
                                action: 'locationUpdated',
                                lat: latVal,
                                lng: lngVal,
                                address: cleanDisplay,
                                formattedAddress: cleanDisplay
                            }, '*');
                        } else {
                            // Fallback to OpenStreetMap Nominatim reverse geocoding so it NEVER saves raw "Coordinates: ..."
                            fetch("https://nominatim.openstreetmap.org/reverse?format=jsonv2&lat=" + latVal + "&lon=" + lngVal)
                                .then(r => r.json())
                                .then(osm => {
                                    const osmName = (osm && (osm.name || (osm.address && (osm.address.suburb || osm.address.neighbourhood || osm.address.road || osm.address.city)))) || "Dar es Salaam, Tanzania";
                                    const osmFull = (osm && osm.display_name) ? osm.display_name.split(",").slice(0, 3).join(",").trim() : osmName;
                                    knownName = osmName;
                                    formattedAddress = osmFull;
                                    addressText.innerText = osmFull;
                                    window.postMessage({
                                        action: 'locationUpdated',
                                        lat: latVal,
                                        lng: lngVal,
                                        address: osmFull,
                                        formattedAddress: osmFull
                                    }, '*');
                                })
                                .catch(() => {
                                    knownName = searchInput.value.trim() || "Dar es Salaam, Tanzania";
                                    formattedAddress = knownName;
                                    addressText.innerText = formattedAddress;
                                    window.postMessage({
                                        action: 'locationUpdated',
                                        lat: latVal,
                                        lng: lngVal,
                                        address: formattedAddress,
                                        formattedAddress: formattedAddress
                                    }, '*');
                                });
                        }
                    });
                }

                function performSearch() {
                    const query = searchInput.value.trim();
                    if (!query) return;

                    searchStatus.innerText = "Searching for '" + query + "'...";
                    searchStatus.style.display = "block";
                    searchStatus.style.color = "#142170";

                    const tryPlacesFallback = function() {
                        if (google.maps.places && typeof google.maps.places.PlacesService === "function") {
                            const placesService = new google.maps.places.PlacesService(map);
                            placesService.findPlaceFromQuery({
                                query: query,
                                fields: ['name', 'geometry', 'formatted_address']
                            }, (pResults, pStatus) => {
                                if (pStatus === google.maps.places.PlacesServiceStatus.OK && pResults && pResults[0] && pResults[0].geometry) {
                                    const pResult = pResults[0];
                                    const loc = pResult.geometry.location;
                                    map.setCenter(loc);
                                    map.setZoom(17);
                                    updateLocation(loc, false, pResult.name || query, pResult.formatted_address || pResult.name || query);
                                    searchStatus.style.display = "none";
                                } else {
                                    tryNominatimSearchFallback();
                                }
                            });
                        } else {
                            tryNominatimSearchFallback();
                        }
                    };

                    const tryNominatimSearchFallback = function() {
                        fetch("https://nominatim.openstreetmap.org/search?format=jsonv2&limit=1&q=" + encodeURIComponent(query + " Tanzania"))
                            .then(r => r.json())
                            .then(list => {
                                if (Array.isArray(list) && list.length > 0) {
                                    const item = list[0];
                                    const loc = new google.maps.LatLng(Number(item.lat), Number(item.lon));
                                    const cleanTitle = (item.display_name || query).split(",").slice(0, 3).join(",").trim();
                                    map.setCenter(loc);
                                    map.setZoom(16);
                                    updateLocation(loc, false, cleanTitle, cleanTitle);
                                    searchStatus.style.display = "none";
                                } else {
                                    searchStatus.innerText = "Could not find '" + query + "'. Try adding city/area (e.g. " + query + ", Dar es Salaam).";
                                    searchStatus.style.color = "#DC2626";
                                }
                            })
                            .catch(() => {
                                searchStatus.innerText = "Could not find '" + query + "'. You can also click or drag the pin directly on the map.";
                                searchStatus.style.color = "#DC2626";
                            });
                    };

                    geocoder.geocode({ address: query }, (results, status) => {
                        if (status === "OK" && results && results[0] && results[0].geometry) {
                            const result = results[0];
                            const loc = result.geometry.location;
                            map.setCenter(loc);
                            map.setZoom(17);
                            updateLocation(loc, false, result.formatted_address.split(',')[0], result.formatted_address);
                            searchStatus.style.display = "none";
                        } else {
                            tryPlacesFallback();
                        }
                    });
                }

                map.addListener('click', (e) => updateLocation(e.latLng));
                marker.addListener('dragend', () => updateLocation(marker.getPosition()));

                searchBtn.onclick = performSearch;
                searchInput.addEventListener('keydown', (e) => {
                    if (e.key === 'Enter') {
                        e.preventDefault();
                        performSearch();
                    }
                });

                function fetchGPSLocation(isAuto) {
                    if (!navigator.geolocation) {
                        if (isAuto) updateLocation(selectedPos);
                        return;
                    }
                    searchStatus.innerText = "Detecting your current GPS location...";
                    searchStatus.style.display = "block";
                    searchStatus.style.color = "#142170";
                    navigator.geolocation.getCurrentPosition(
                        (pos) => {
                            const loc = new google.maps.LatLng(pos.coords.latitude, pos.coords.longitude);
                            map.setCenter(loc);
                            map.setZoom(17);
                            searchStatus.style.display = "none";
                            updateLocation(loc);
                        },
                        () => {
                            if (isAuto) {
                                searchStatus.innerText = "GPS unavailable. Centered on default location.";
                                searchStatus.style.color = "#64748B";
                                setTimeout(() => { searchStatus.style.display = "none"; }, 3000);
                                updateLocation(selectedPos);
                            } else {
                                searchStatus.innerText = "Unable to read GPS location. Please allow browser location access or search by name.";
                                searchStatus.style.color = "#DC2626";
                            }
                        },
                        { enableHighAccuracy: true, timeout: 8000 }
                    );
                }

                if (gpsBtn) {
                    gpsBtn.onclick = () => fetchGPSLocation(false);
                }

                confirmBtn.onclick = () => {
                    if (selectedPos) {
                        const latVal = typeof selectedPos.lat === 'function' ? selectedPos.lat() : selectedPos.lat;
                        const lngVal = typeof selectedPos.lng === 'function' ? selectedPos.lng() : selectedPos.lng;
                        const finalAddr = formattedAddress || knownName || searchInput.value.trim() || "Dar es Salaam, Tanzania";

                        window.postMessage({
                            action: 'modalLocationConfirmed',
                            lat: latVal,
                            lng: lngVal,
                            address: finalAddr,
                            formattedAddress: finalAddr
                        }, '*');
                    }
                };

                closeBtn.onclick = () => {
                    window.postMessage({ action: 'modalPickerClosed' }, '*');
                };

                if ($isDefaultCoords) {
                    fetchGPSLocation(true);
                } else if (searchInput.value.trim()) {
                    performSearch();
                } else {
                    updateLocation(selectedPos);
                }
            })();
        """.trimIndent()
        document.body?.appendChild(script)

        onDispose {
            container.remove()
            script.remove()
        }
    }

    DisposableEffect(Unit) {
        val messageHandler: (Event) -> Unit = { event ->
            val messageEvent = event.unsafeCast<MessageEvent>()
            val data = messageEvent.data?.unsafeCast<MapMessageData>()
            if (data != null) {
                val action = data.action?.toString()
                val pLat = data.lat?.let { fromJsNumber(it) } ?: 0.0
                val pLng = data.lng?.let { fromJsNumber(it) } ?: 0.0
                val pAddrText = data.address?.toString() ?: ""
                val pFullAddr = data.formattedAddress?.toString() ?: pAddrText

                when (action) {
                    "modalLocationConfirmed" -> {
                        onLocationConfirmed(
                            AddressResult(
                                address = pAddrText.ifBlank { pFullAddr },
                                latitude = pLat,
                                longitude = pLng,
                                formattedAddress = pFullAddr.ifBlank { pAddrText }
                            )
                        )
                    }
                    "locationUpdated" -> {
                        onLocationSelected(
                            AddressResult(
                                address = pAddrText.ifBlank { pFullAddr },
                                latitude = pLat,
                                longitude = pLng,
                                formattedAddress = pFullAddr.ifBlank { pAddrText }
                            )
                        )
                    }
                    "modalPickerClosed" -> {
                        onDismiss()
                    }
                }
            }
        }
        window.addEventListener("message", messageHandler)
        onDispose { window.removeEventListener("message", messageHandler) }
    }

    Box(modifier = modifier)
}

actual fun isMapPickerSupported(): Boolean = true

actual fun isMapTabSupported(): Boolean = false
