package org.com.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.browser.document
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import org.com.model.*
import org.com.ui.components.LiveRouteSummaryCard
import kotlin.js.ExperimentalWasmJsInterop
import org.w3c.dom.events.Event
import org.com.i18n.*
import org.com.network.ApiClient


/*
 * ============================================================
 * MAP CONTAINER
 * ============================================================
 */

private fun ensureMapContainer() {

    val existing =
        document.getElementById(
            "google-map-container"
        )

    if (existing != null) {
        return
    }

    val container =
        document.createElement(
            "div"
        )

    container.id =
        "google-map-container"

    // Default styles for the map container
    container.setAttribute(
        "style",
        """
        position:fixed;
        top:0;
        left:0;
        width:100vw;
        height:100vh;
        display:block;
        visibility:visible;
        opacity:1;
        touch-action:none;
        z-index:1;
        """.trimIndent()
    )

    document.body?.appendChild(
        container
    )
}


@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.roomifyShowMap === 'function') { window.roomifyShowMap(); } }")
private external fun showMapLayer()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.roomifyHideMap === 'function') { window.roomifyHideMap(); } else { var map = document.getElementById('google-map-container'); if (map) { map.style.display = 'none'; map.style.visibility = 'hidden'; map.style.opacity = '0'; map.style.zIndex = '-1'; } console.log('Roomify: Fallback map hide used'); } }")
private external fun hideMapLayer()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.roomifyShowMapDirect === 'function') { window.roomifyShowMapDirect(); } else { var map = document.getElementById('google-map-container'); if (map) { map.style.display = 'block'; map.style.visibility = 'visible'; map.style.opacity = '1'; map.style.zIndex = '1'; } console.log('Roomify: Fallback map show direct used'); } }")
private external fun showMapLayerDirect()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { return typeof window.google !== 'undefined' && typeof window.google.maps !== 'undefined'; }")
private external fun googleMapsReady(): Boolean

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { return typeof window.roomifyMap !== 'undefined' && window.roomifyMap !== null; }")
private external fun roomifyMapReady(): Boolean

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.roomifyCreateMap === 'function') { window.roomifyCreateMap(); } }")
private external fun initializeMap()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.roomifyResizeMap === 'function') { window.roomifyResizeMap(); } else if (window.roomifyMap && window.google && window.google.maps) { window.google.maps.event.trigger(window.roomifyMap, 'resize'); } }")
private external fun triggerMapResize()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(roomsJson) => { if (typeof window.roomifyUpdateMarkers === 'function') { window.roomifyUpdateMarkers(roomsJson); } }")
private external fun updateMarkers(roomsJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(latitude, longitude) => { if (typeof window.roomifyMoveToRoom === 'function') { window.roomifyMoveToRoom(latitude, longitude); } }")
private external fun moveToRoom(latitude: Double, longitude: Double)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(event) => { return event.detail ? String(event.detail) : null; }")
private external fun getEventDetail(event: Event): String?

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(role, name, email, initials, profileImage) => { if (typeof window.roomifyUpdateUser === 'function') { window.roomifyUpdateUser(role, name, email, initials, profileImage); } }")
private external fun updateSidebarUser(role: String?, name: String?, email: String?, initials: String?, profileImage: String?)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(localizationJson) => { if (typeof window.roomifyUpdateLocalization === 'function') { window.roomifyUpdateLocalization(localizationJson); } }")
private external fun updateSidebarLocalization(localizationJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(originLat, originLng, destLat, destLng, destTitle, destAddress) => { if (typeof window.showRoute === 'function') { window.showRoute(originLat, originLng, destLat, destLng, destTitle, destAddress); } }")
private external fun showRoute(originLat: Double, originLng: Double, destLat: Double, destLng: Double, destTitle: String, destAddress: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.clearRoute === 'function') { window.clearRoute(); } }")
private external fun clearRoute()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(callback) => { if (navigator.geolocation) { navigator.geolocation.getCurrentPosition(function(pos) { callback(pos.coords.latitude, pos.coords.longitude); }, function(err) { callback(-6.7924, 39.2083); }, { enableHighAccuracy: true }); } else { callback(-6.7924, 39.2083); } }")
private external fun fetchBrowserLocation(callback: (Double, Double) -> Unit)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(currency) => { if (typeof window.roomifySetCurrency === 'function') { window.roomifySetCurrency(currency); } }")
private external fun jsSetCurrency(currency: String)


/*
 * ============================================================
 * HELPERS
 * ============================================================
 */

private fun List<Room>.toJsonString(): String {
    return this.joinToString(
        separator = ",",
        prefix = "[",
        postfix = "]"
    ) { room ->

        val title =
            (
                    room.title
                        ?: "Room"
                    )
                .replace(
                    "\\",
                    "\\\\"
                )
                .replace(
                    "\"",
                    "\\\""
                )
                .replace(
                    "\n",
                    "\\n"
                )
                .replace(
                    "\r",
                    "\\r"
                )

        val status =
            room.status
                .replace(
                    "\\",
                    "\\\\"
                )
                .replace(
                    "\"",
                    "\\\""
                )
                .replace(
                    "\n",
                    "\\n"
                )
                .replace(
                    "\r",
                    "\\r"
                )

        val address =
            (
                    room.address
                        ?: ""
                    )
                .replace(
                    "\\",
                    "\\\\"
                )
                .replace(
                    "\"",
                    "\\\""
                )
                .replace(
                    "\n",
                    "\\n"
                )
                .replace(
                    "\r",
                    "\\r"
                )

        val propertyType =
            (
                    room.propertyType
                        ?: ""
                    )
                .replace(
                    "\\",
                    "\\\\"
                )
                .replace(
                    "\"",
                    "\\\""
                )
                .replace(
                    "\n",
                    "\\n"
                )
                .replace(
                    "\r",
                    "\\r"
                )

        val roomsCount =
            room.roomsCount

        val bathroomsCount =
            room.bathroomsCount

        val area =
            room.area

        val imagesList = room.fullImageUrls.ifEmpty { room.images }
        val imagesJson = imagesList.joinToString(prefix = "[", postfix = "]", separator = ",") {
            "\"${it.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        }
        val neighbourhoodJson = room.neighbourhoodPlaces.joinToString(prefix = "[", postfix = "]", separator = ",") {
            "\"${it.replace("\\", "\\\\").replace("\"", "\\\"")}\""
        }

        fun esc(v: String?): String = (v ?: "")
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n")
            .replace("\r", "\\r")

        val unitNumber = esc(room.unitNumber)
        val areaName = esc(room.mtaa ?: room.district ?: room.region)
        val city = esc(room.region)
        val description = esc(room.description)
        val ownerName = esc(room.ownerName)
        val contactPhone = esc(room.contactPhone)
        val category = esc(room.effectiveCategory)
        val listingType = esc(room.listingType)
        val roadCondition = esc(room.roadConditionLabel)
        val amenitiesJson = room.amenities.joinToString(prefix = "[", postfix = "]", separator = ",") {
            "\"${esc(it)}\""
        }
        val propertyIdJson = room.propertyId?.toString() ?: "null"
        val floorNumberJson = room.floorNumber?.toString() ?: "null"

        """
        {
            "id":"${room.id}",
            "propertyId":$propertyIdJson,
            "floorNumber":$floorNumberJson,
            "unitNumber":"$unitNumber",
            "lat":${room.latitude},
            "lng":${room.longitude},
            "title":"$title",
            "category":"$category",
            "description":"$description",
            "ownerName":"$ownerName",
            "contactPhone":"$contactPhone",
            "listingType":"$listingType",
            "isDirectByOwner":${room.isDirectByOwner},
            "facilitationFee":${room.effectiveFacilitationFee},
            "rentAdvanceMonths":${room.rentAdvanceMonths},
            "roadCondition":"$roadCondition",
            "isFloodSafe":${room.isFloodSafe},
            "amenities":$amenitiesJson,
            "status":"$status",
            "verificationStatus":"${room.verificationStatus}",
            "price":${room.price},
            "address":"$address",
            "areaName":"$areaName",
            "city":"$city",
            "propertyType":"$propertyType",
            "roomsCount":$roomsCount,
            "bathroomsCount":$bathroomsCount,
            "area":$area,
            "images":$imagesJson,
            "fullImageUrls":$imagesJson,
            "neighbourhoodPlaces":$neighbourhoodJson,
            "image":"${esc(room.firstImageUrl)}"
        }
        """.trimIndent()
    }
}


/*
 * ============================================================
 * GLOBAL NAVIGATION LISTENER
 * ============================================================
 */

private var globalNavigationListenerRegistered = false
private var latestGlobalOnNavigate: ((String) -> Unit)? = null
private var activeMapContentCount = 0

private fun registerGlobalNavigationListener(
    onNavigate: (String) -> Unit
) {
    // Always refresh the active navigation callback so post-login closures are never stale
    latestGlobalOnNavigate = onNavigate

    if (globalNavigationListenerRegistered) {
        return
    }

    println("Roomify: Registering GLOBAL navigation listener")

    val listener: (Event) -> Unit = { event ->
        val destination = getEventDetail(event)
        println("Roomify: GLOBAL navigation - event received: $destination")

        if (!destination.isNullOrBlank()) {
            println("Roomify: GLOBAL navigation - navigating to: $destination")
            latestGlobalOnNavigate?.invoke(destination)
        }
    }

    document.addEventListener(
        "roomifySidebarNavigation",
        listener
    )

    globalNavigationListenerRegistered = true

    println("Roomify: Global navigation listener registered successfully")
}


/*
 * ============================================================
 * WEB MAP CONTENT
 * ============================================================
 */

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.roomifyResetStatusFilter === 'function') { window.roomifyResetStatusFilter(); } }")
private external fun resetStatusFilter()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(status) => { if (typeof window.roomifyUpdateFilterStatus === 'function') { window.roomifyUpdateFilterStatus(status); } }")
private external fun updateStatusFilter(status: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(roomsJson) => { if (typeof window.roomifyFitMapToRooms === 'function') { window.roomifyFitMapToRooms(roomsJson); } }")
private external fun fitMapToRooms(roomsJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(idsJson) => { if (typeof window.roomifyUpdateViewedRooms === 'function') { window.roomifyUpdateViewedRooms(idsJson); } }")
private external fun updateViewedRooms(idsJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(idsJson) => { if (typeof window.roomifyUpdateSavedRooms === 'function') { window.roomifyUpdateSavedRooms(idsJson); } }")
private external fun updateSavedRooms(idsJson: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.marketShowMap === 'function') { window.marketShowMap(); } }")
private external fun marketShowMap()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.marketHideMap === 'function') { window.marketHideMap(); } }")
private external fun marketHideMap()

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
@JsFun("(lat, lng) => { if (typeof window.roomifySetUserLocation === 'function') { window.roomifySetUserLocation(lat, lng); } }")
private external fun setUserLocation(lat: Double, lng: Double)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { if (typeof window.roomifyClearUserLocation === 'function') { window.roomifyClearUserLocation(); } }")
private external fun clearUserLocation()

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(lat, lng, count) => { if (typeof window.roomifyApplyAdaptiveZoom === 'function') { window.roomifyApplyAdaptiveZoom(lat, lng, count); } }")
private external fun applyAdaptiveZoom(lat: Double, lng: Double, count: Int)

private fun List<org.com.model.MarketMapMarker>.toMarketJsonString(): String {
    val items = joinToString(",") { m ->
        val img = m.imageUrl?.let { "\"${it.replace("\"", "\\\"")}\"" } ?: "null"
        "{\"id\":\"${m.id}\",\"type\":\"${m.type}\",\"name\":\"${m.name.replace("\"", "\\\"")}\",\"category\":\"${m.category.replace("\"", "\\\"")}\",\"area\":\"${m.area.replace("\"", "\\\"")}\",\"latitude\":${m.latitude},\"longitude\":${m.longitude},\"price\":${m.price},\"verified\":${m.verified},\"boosted\":${m.boosted},\"imageUrl\":$img,\"shopId\":${m.shopId ?: "null"}}"
    }
    return "[$items]"
}

@Composable
actual fun MapContent(
    rooms: List<Room>,
    allRooms: List<Room>,
    selectedRoom: Room?,
    authState: org.com.auth.AuthState,
    routingDestination: Room?,
    currentStatusFilter: String,
    shouldFitBounds: Boolean,
    viewedRoomIds: Set<Long>,
    savedRoomIds: Set<Long>,
    mode: String,
    marketMarkers: List<org.com.model.MarketMapMarker>,
    selectedMarketMarker: org.com.model.MarketMapMarker?,
    userLocationLat: Double?,
    userLocationLng: Double?,
    activeRadiusKm: Double?,
    onMarketMarkerSelected: (org.com.model.MarketMapMarker) -> Unit,
    onStatusFilterChange: (String) -> Unit,
    onFiltersChange: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Unit,
    onFitBoundsHandled: () -> Unit,
    onClearRoute: () -> Unit,
    onMenuClick: () -> Unit,
    onRoomSelected: (Room) -> Unit,
    onRoomCleared: () -> Unit,
    onViewProperty: (Room) -> Unit,
    onNavigate: (String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val localizationManager = LocalLocalizationManager.current
    val activeCurrency = org.com.util.CurrencyManager.selectedCurrency

    LaunchedEffect(activeCurrency) {
        jsSetCurrency(activeCurrency.name)
    }

    LaunchedEffect(mode) {
        if (mode == "market") {
            hideMapLayer()
            marketShowMap()
        } else {
            marketHideMap()
            showMapLayerDirect()
        }
    }

    LaunchedEffect(mode, marketMarkers) {
        if (mode == "market") {
            marketUpdateMarkers(marketMarkers.toMarketJsonString())
        }
    }

    LaunchedEffect(userLocationLat, userLocationLng, mode, rooms.size, marketMarkers.size) {
        if (userLocationLat != null && userLocationLng != null) {
            if (mode == "market") {
                marketSetUserLocation(userLocationLat, userLocationLng)
            } else {
                setUserLocation(userLocationLat, userLocationLng)
                applyAdaptiveZoom(userLocationLat, userLocationLng, rooms.size)
            }
        } else {
            if (mode == "market") {
                marketClearUserLocation()
            } else {
                clearUserLocation()
            }
        }
    }

    /*
     * ========================================================
     * AUTOMATIC FIT BOUNDS
     * ========================================================
     */

    LaunchedEffect(rooms, shouldFitBounds) {
        if (shouldFitBounds && rooms.isNotEmpty()) {
            println("Roomify: Fitting map to ${rooms.size} rooms")
            
            // Check if map is ready
            repeat(20) {
                if (roomifyMapReady()) {
                    val roomsJson = rooms.toJsonString()
                    fitMapToRooms(roomsJson)
                    onFitBoundsHandled()
                    return@LaunchedEffect
                }
                delay(200)
            }
        }
    }

    /*
     * ========================================================
     * SYNC VIEWED/SAVED STATES TO JS
     * ========================================================
     */

    LaunchedEffect(viewedRoomIds) {
        val json = viewedRoomIds.joinToString(prefix = "[", postfix = "]", separator = ",")
        updateViewedRooms(json)
    }

    LaunchedEffect(savedRoomIds) {
        val json = savedRoomIds.joinToString(prefix = "[", postfix = "]", separator = ",")
        updateSavedRooms(json)
    }

    /*
     * ========================================================
     * SYNC LOCALIZATION TO JS
     * ========================================================
     */

    LaunchedEffect(strings, localizationManager.currentLanguage) {
        val json = """
            {
                "explore": "${strings.explore}",
                "dashboard": "${strings.dashboard}",
                "savedRooms": "${strings.savedRooms}",
                "myBookings": "${strings.myBookings}",
                "messages": "${strings.messages}",
                "ownerDashboard": "${strings.ownerDashboard}",
                "postARoom": "${strings.postARoom}",
                "adminPanel": "${strings.adminPanel}",
                "account": "${strings.account}",
                "search": "${strings.search}",
                "filters": "${strings.filters}",
                "profile": "${strings.profile}",
                "logout": "${strings.logout}",
                "loginRegister": "${strings.loginRegister}",
                "searchPlaceholder": "${strings.searchPlaceholder}",
                "mySearches": "${strings.mySearches}",
                "language": "${strings.language}",
                "languageCode": "${localizationManager.currentLanguage.code}",
                "nearbyMe": "${strings.nearbyMe}",
                "preferences": "${strings.preferences}",
                "location": "${strings.location}",
                "whatAreYouLookingFor": "${strings.whatAreYouLookingFor}",
                "all": "${strings.all}",
                "rooms": "${strings.rooms}",
                "maxBudget": "${strings.maxBudget}",
                "status": "${strings.status}",
                "singleRoom": "${strings.singleRoom}",
                "selfContained": "${strings.selfContained}",
                "apartment": "${strings.apartment}",
                "house": "${strings.house}",
                "officeFrame": "${strings.officeFrame}",
                "available": "${strings.available}",
                "pending": "${strings.pending}",
                "rented": "${strings.rented}",
                "applyFilter": "${strings.applyFilter}",
                "clearFilter": "${strings.clearFilter}",
                "clearFilters": "${strings.clearFilters}",
                "noPropertiesFound": "${strings.noPropertiesFound}",
                "tryChangingFilters": "${strings.tryChangingFilters}",
                "furnitureHub": "${strings.furnitureHub}",
                "furnishYourSpace": "${strings.furnishYourSpace}",
                "myDashboard": "${strings.myDashboard}",
                "overview": "${strings.overview}",
                "management": "${strings.management}",
                "dalaliTools": "${strings.dalaliTools}",
                "administration": "${strings.administration}",
                "accountSettings": "${strings.accountSettings}",
                "yourLivingSpacePartner": "${strings.yourLivingSpacePartner}",
                "propertyType": "${strings.propertyType}",
                "amenities": "${strings.amenities}",
                "amenitiesAndFeatures": "${strings.amenitiesAndFeatures}"
            }
        """.trimIndent()
        updateSidebarLocalization(json)
    }

    /*
     * ========================================================
     * HANDLE LANGUAGE CHANGE FROM JS
     * ========================================================
     */

    DisposableEffect(Unit) {
        val listener: (Event) -> Unit = { event ->
            val langCode = getEventDetail(event)
            if (langCode != null) {
                localizationManager.changeLanguage(Language.fromCode(langCode))
            }
        }

        val currencyListener: (Event) -> Unit = { event ->
            val code = getEventDetail(event)
            if (code != null) {
                org.com.util.CurrencyManager.selectedCurrency = if (code.uppercase() == "USD") org.com.util.Currency.USD else org.com.util.Currency.TZS
            }
        }

        document.addEventListener("roomifyLanguageChange", listener)
        document.addEventListener("roomify-currency-change", currencyListener)
        document.addEventListener("roomifyCurrencyChange", currencyListener)
        onDispose {
            document.removeEventListener("roomifyLanguageChange", listener)
            document.removeEventListener("roomify-currency-change", currencyListener)
            document.removeEventListener("roomifyCurrencyChange", currencyListener)
        }
    }

    /*
     * ========================================================
     * UPDATE SIDEBAR USER STATE
     * ========================================================
     */

    LaunchedEffect(authState) {
        val user = (authState as? org.com.auth.AuthState.Authenticated)?.user
        if (user != null) {
            val profileImg = ApiClient.resolveUrl(user.profileImage)
            
            updateSidebarUser(
                role = user.role.uppercase(),
                name = user.name,
                email = user.email,
                initials = user.initials,
                profileImage = profileImg
            )
        } else {
            updateSidebarUser(null, null, null, null, null)
        }
    }

    LaunchedEffect(routingDestination?.id) {
        if (routingDestination == null) {
            clearRoute()
            return@LaunchedEffect
        }

        val dest = routingDestination
        if (dest.latitude != 0.0 && dest.longitude != 0.0) {
            repeat(30) {
                if (roomifyMapReady()) return@repeat
                delay(120)
            }
            fetchBrowserLocation { lat, lng ->
                showRoute(
                    lat,
                    lng,
                    dest.latitude,
                    dest.longitude,
                    dest.title ?: "Selected Property",
                    dest.locationSummary
                )
            }
        }
    }

    DisposableEffect(onClearRoute) {
        val routeClearedListener: (Event) -> Unit = {
            onClearRoute()
        }
        document.addEventListener("roomifyRouteCleared", routeClearedListener)
        onDispose {
            document.removeEventListener("roomifyRouteCleared", routeClearedListener)
        }
    }

    /*
     * ========================================================
     * LIFECYCLE: SHOW MAP ON MOUNT (VISIBILITY CONTROLLED BY APP ROUTE SYNC)
     * ========================================================
     */

    LaunchedEffect(Unit) {
        if (mode == "market") return@LaunchedEffect
        println("Roomify: MapContent rendering - ensuring map container")
        ensureMapContainer()
        showMapLayerDirect()
        resetStatusFilter()
        delay(100)
        triggerMapResize()
    }

    /*
     * ========================================================
     * REGISTER GLOBAL NAVIGATION LISTENER
     * ========================================================
     */

    SideEffect {
        latestGlobalOnNavigate = onNavigate
    }

    LaunchedEffect(Unit) {
        registerGlobalNavigationListener(onNavigate)
    }


    /*
     * ========================================================
     * INITIALIZE MAP
     * ========================================================
     */

    LaunchedEffect(Unit) {
        if (mode == "market") return@LaunchedEffect

        println("Roomify: MapContent initialized")

        ensureMapContainer()

        repeat(40) {

            if (
                googleMapsReady()
            ) {

                println("Roomify: Google Maps ready")

                if (
                    !roomifyMapReady()
                ) {

                    println("Roomify: Creating Google Map")

                    initializeMap()

                    delay(300)
                }

                showMapLayer()

                delay(100)

                triggerMapResize()

                println("Roomify: Map layer displayed")

                return@LaunchedEffect
            }

            delay(250)
        }

        println("Roomify: Google Maps was not ready")
    }


    /*
     * ========================================================
     * UPDATE MARKERS
     * ========================================================
     */

    LaunchedEffect(rooms) {
        if (mode == "market") return@LaunchedEffect

        // Keep the persistent DOM layer visible while new room markers load.
        ensureMapContainer()
        showMapLayer()
        delay(100)
        triggerMapResize()

        repeat(40) {

            if (
                !roomifyMapReady()
            ) {

                if (
                    googleMapsReady()
                ) {

                    initializeMap()
                }

                delay(250)

            } else {

                val roomsJson = rooms.toJsonString()

                println("Roomify: sending ${rooms.size} rooms to map")

                updateMarkers(
                    roomsJson
                )

                showMapLayer()

                delay(100)

                triggerMapResize()

                return@LaunchedEffect
            }
        }

        println("Roomify: map was not ready for markers")
    }


    /*
     * ========================================================
     * MARKER CLICK EVENT
     * ========================================================
     */

    DisposableEffect(allRooms, rooms) {

        val listener: (Event) -> Unit =
            { event ->

                val roomId =
                    getEventDetail(
                        event
                    )

                println("Roomify: marker interaction: $roomId")

                if (
                    !roomId.isNullOrBlank()
                ) {

                    val room =
                        allRooms.find { candidate ->
                            candidate.id?.toString() == roomId
                        } ?: rooms.find { candidate ->

                            candidate.id
                                ?.toString() ==
                                    roomId
                        }

                    room?.let {

                        println("Roomify: selecting room ${it.id}")

                        onRoomSelected(
                            it
                        )
                    }
                }
            }

        document.addEventListener(
            "roomMarkerClicked",
            listener
        )

        onDispose {

            document.removeEventListener(
                "roomMarkerClicked",
                listener
            )
        }
    }


    /*
     * ========================================================
     * VIEW DETAILS EVENT
     * ========================================================
     */

    DisposableEffect(allRooms, rooms) {

        val listener: (Event) -> Unit =
            listener@{ event ->

                val roomId =
                    getEventDetail(
                        event
                    )

                println("Roomify: View Details event received: $roomId")

                if (
                    roomId.isNullOrBlank()
                ) {
                    println("Roomify: View Details event has no room ID")
                    return@listener
                }

                val cleanId = roomId.replace("\"", "").trim()
                val roomIdLong = cleanId.toLongOrNull()

                var room = allRooms.find { candidate ->
                    candidate.id?.toString() == cleanId || (roomIdLong != null && candidate.id == roomIdLong)
                } ?: rooms.find { candidate ->
                    candidate.id?.toString() == cleanId || (roomIdLong != null && candidate.id == roomIdLong)
                }

                if (room == null && selectedRoom?.id?.toString() == cleanId) {
                    room = selectedRoom
                }

                if (
                    room == null
                ) {
                    println("Roomify: View Details room not found: $cleanId in list of ${allRooms.size} all rooms (filtered: ${rooms.size})")
                    return@listener
                }

                println("Roomify: View Details -> room ${room.id}")

                // Trigger navigation; App-level route sync manages map layer visibility
                onViewProperty(
                    room
                )
            }

        document.addEventListener(
            "roomViewDetails",
            listener
        )

        val filterListener: (Event) -> Unit = { event ->
            val detail = getEventDetail(event)
            if (detail != null) {
                try {
                    val json = Json.decodeFromString<JsonObject>(detail)
                    val maxPrice = json["maxPrice"]?.toString()?.toDoubleOrNull()
                    val status = json["status"]?.toString()?.replace("\"", "")
                    val propertyType = json["propertyType"]?.toString()?.replace("\"", "")
                    val area = json["area"]?.toString()?.replace("\"", "")?.ifBlank { null }
                    onFiltersChange(propertyType, area, maxPrice, status)
                } catch (e: Exception) {
                    println("Roomify: Error parsing sidebar filter: ${e.message}")
                }
            }
        }

        document.addEventListener("roomifySidebarFilter", filterListener)

        onDispose {
            document.removeEventListener(
                "roomViewDetails",
                listener
            )
            document.removeEventListener("roomifySidebarFilter", filterListener)
        }
    }


    /*
     * ========================================================
     * MOVE TO SELECTED ROOM
     * ========================================================
     */

    LaunchedEffect(
        selectedRoom?.id
    ) {

        selectedRoom?.let { room ->

            if (
                room.latitude != 0.0 &&
                room.longitude != 0.0
            ) {

                repeat(20) {

                    if (
                        roomifyMapReady()
                    ) {

                        moveToRoom(
                            room.latitude,
                            room.longitude
                        )

                        return@LaunchedEffect
                    }

                    delay(250)
                }
            }
        }
    }


    /*
     * ========================================================
     * CLEANUP
     * ========================================================
     */

    DisposableEffect(Unit) {

        onDispose {

            println("Roomify: MapContent disposed - hiding web map layers")
            hideMapLayer()
            marketHideMap()
        }
    }


    /*
     * ========================================================
     * NATIVE GOOGLE MAPS LAYER (ZERO COMPOSE OVERLAY)
     * ========================================================
     */

    var mapIsReady by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        while(!roomifyMapReady()) {
            delay(500)
        }
        mapIsReady = true
    }

    LaunchedEffect(mapIsReady, mode) {
        if (mapIsReady && mode != "market") {
            println("Roomify: Map is ready - showing native JS layer")
            showMapLayer()
            delay(100)
            triggerMapResize()
        }
    }
}
