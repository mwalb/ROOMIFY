package org.com.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.com.auth.AuthState
import org.com.getPlatform
import org.com.i18n.LocalRoomifyStrings
import org.com.model.MarketMapMarker
import org.com.network.RoomifyApi
import org.com.network.RoomifyDataCache
import org.com.network.RoomifyHotReloadBus
import org.com.ui.components.MarketFilterState
import org.com.ui.components.RoomifyMarketSidebar
import org.com.ui.components.marketCategoryLabel
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val DeepNavyDark = Color(0xFF1A237E)
private val MarketAmber = Color(0xFFD97706)
private val BorderColor = RoomifyColors.CardBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketMapScreen(
    authState: AuthState = AuthState.LoggedOut,
    onBackToMarketDashboard: () -> Unit,
    onViewShop: (Long) -> Unit,
    onViewFurniture: (Long) -> Unit,
    onSelectMarketSection: ((MarketSection) -> Unit)? = null,
    onBackToRooms: (() -> Unit)? = null,
    onLogout: () -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val strings = LocalRoomifyStrings.current
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val isWasmWeb = remember { getPlatform().name.contains("Wasm", ignoreCase = true) }
    val currentUser = (authState as? AuthState.Authenticated)?.user

    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember { mutableStateOf(MarketFilterState()) }

    var userLocationLat by remember { mutableStateOf<Double?>(null) }
    var userLocationLng by remember { mutableStateOf<Double?>(null) }
    var activeRadiusKm by remember { mutableStateOf(5.0) }

    fun markerFilterKey(targetState: MarketFilterState): String =
        listOf(
            targetState.lookingFor,
            targetState.selectedCategory,
            targetState.locationQuery,
            targetState.parseMinBudget(),
            targetState.parseMaxBudget(),
            targetState.verifiedOnly,
            targetState.freeDeliveryOnly,
            targetState.payOnDeliveryOnly,
            targetState.installmentsOnly,
            targetState.isNearbyActive,
            if (targetState.isNearbyActive) userLocationLat else null,
            if (targetState.isNearbyActive) userLocationLng else null,
            if (targetState.isNearbyActive) activeRadiusKm else null
        ).joinToString("|")

    val initialDefaultMarkers = remember { RoomifyDataCache.getCachedMarketMarkers(markerFilterKey(MarketFilterState())) }
    var markers by remember { mutableStateOf(initialDefaultMarkers ?: emptyList()) }
    var isLoading by remember { mutableStateOf(initialDefaultMarkers == null) }
    var apiError by remember { mutableStateOf<String?>(null) }
    var latestRequestId by remember { mutableStateOf(0) }
    var selectedMarker by remember { mutableStateOf<MarketMapMarker?>(null) }
    var isDesktopSidebarOpen by remember { mutableStateOf(true) }
    var isMobileDrawerOpen by remember { mutableStateOf(false) }

    var viewportLeftDp by remember { mutableStateOf(0f) }
    var viewportTopDp by remember { mutableStateOf(0f) }
    var viewportWidthDp by remember { mutableStateOf(0f) }
    var viewportHeightDp by remember { mutableStateOf(0f) }

    val filteredMarkers = remember(markers, searchQuery) {
        val q = searchQuery.trim().lowercase()
        if (q.isEmpty()) markers
        else markers.filter { m ->
            m.name.lowercase().contains(q) ||
                m.category.lowercase().contains(q) ||
                m.area.lowercase().contains(q) ||
                (m.mtaa?.lowercase()?.contains(q) == true) ||
                m.type.lowercase().contains(q)
        }
    }

    fun loadMarkers(targetState: MarketFilterState = filterState, silent: Boolean = false) {
        val key = markerFilterKey(targetState)
        val cached = RoomifyDataCache.getCachedMarketMarkers(key)
        if (cached != null) {
            markers = cached
            if (silent && RoomifyDataCache.isMarketMarkersFresh(key)) {
                isLoading = false
                return
            }
        }
        val reqId = ++latestRequestId
        scope.launch {
            if (!silent && cached == null && markers.isEmpty()) {
                isLoading = true
            }
            apiError = null
            try {
                val listingTypeParam = when (targetState.lookingFor.uppercase()) {
                    "SHOPS" -> "SHOPS"
                    "MAFUNDI", "FUNDI" -> "FUNDI"
                    "READY_MADE" -> "READY_MADE"
                    "CUSTOM_FUNDI" -> "CUSTOM_FUNDI"
                    "USED_MOVING_OUT" -> "USED_MOVING_OUT"
                    else -> null
                }
                val supplyTypeParam = when (targetState.lookingFor.uppercase()) {
                    "READY_MADE" -> "READY_MADE"
                    "CUSTOM_FUNDI" -> "CUSTOM_FUNDI"
                    "USED_MOVING_OUT" -> "USED_MOVING_OUT"
                    else -> null
                }
                val areaFilter = targetState.locationQuery.trim().takeIf {
                    it.isNotEmpty() && !it.equals("All Areas", ignoreCase = true) && !it.equals("Maeneo Yote", ignoreCase = true)
                }
                val catKey = targetState.selectedCategory.trim().uppercase()
                val catFilter = if (catKey.isEmpty() || catKey == "ALL" || catKey == "ZOTE") null else catKey
                val res = RoomifyApi.getMarketMapMarkers(
                    listingType = listingTypeParam,
                    supplyType = supplyTypeParam,
                    category = catFilter,
                    minBudget = targetState.parseMinBudget(),
                    maxBudget = targetState.parseMaxBudget(),
                    verifiedOnly = targetState.verifiedOnly,
                    freeDelivery = targetState.freeDeliveryOnly,
                    payOnDelivery = targetState.payOnDeliveryOnly,
                    installments = targetState.installmentsOnly,
                    area = areaFilter,
                    latitude = if (targetState.isNearbyActive) userLocationLat else null,
                    longitude = if (targetState.isNearbyActive) userLocationLng else null,
                    radiusKm = if (targetState.isNearbyActive) activeRadiusKm else null
                )
                if (reqId == latestRequestId) {
                    if (res.success && res.data != null) {
                        RoomifyDataCache.putMarketMarkers(key, res.data)
                        if (res.data != markers) {
                            markers = res.data
                        }
                    } else if (markers.isEmpty()) {
                        println("[MARKET MAP] Failed to load markers: ${res.message}")
                        apiError = res.message.ifBlank { strings.marketMapErrorSubtitle }
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (reqId == latestRequestId && markers.isEmpty()) {
                    println("[MARKET MAP] Exception loading markers: ${e.message}")
                    apiError = e.message ?: strings.marketMapErrorSubtitle
                }
            } finally {
                if (reqId == latestRequestId) {
                    isLoading = false
                }
            }
        }
    }

    val foregroundEpoch by RoomifyHotReloadBus.foregroundEpoch.collectAsState()
    val mutationEpoch by RoomifyHotReloadBus.mutationEpoch.collectAsState()

    LaunchedEffect(filterState) {
        loadMarkers(filterState, silent = true)
    }

    LaunchedEffect(foregroundEpoch, mutationEpoch) {
        if (foregroundEpoch > 0L || mutationEpoch > 0L) {
            val key = markerFilterKey(filterState)
            if (!RoomifyDataCache.isMarketMarkersFresh(key)) {
                loadMarkers(filterState, silent = true)
            }
        }
    }

    fun activateNearbyLocation(lat: Double? = null, lng: Double? = null) {
        val resolved = if (lat != null && lat.isFinite() && lng != null && lng.isFinite()) {
            lat to lng
        } else {
            PlaceSuggestionEngine.findCoordinatesForPlace(filterState.locationQuery)
                ?: (-6.7924 to 39.2083)
        }
        val wasActive = filterState.isNearbyActive
        userLocationLat = resolved.first
        userLocationLng = resolved.second
        activeRadiusKm = 5.0
        val next = filterState.copy(isNearbyActive = true)
        filterState = next
        if (wasActive) {
            loadMarkers(next)
        }
    }

    fun triggerNearbyMe() {
        if (filterState.isNearbyActive) {
            userLocationLat = null
            userLocationLng = null
            filterState = filterState.copy(isNearbyActive = false)
        } else {
            activateNearbyLocation()
        }
    }

    fun clearFilters() {
        searchQuery = ""
        userLocationLat = null
        userLocationLng = null
        filterState = MarketFilterState()
    }

    fun handleSelectSection(section: MarketSection) {
        when (section) {
            MarketSection.MARKET_MAP -> Unit
            MarketSection.MY_LISTINGS -> {
                onNavigate("furniture_dashboard")
            }
            else -> {
                if (onSelectMarketSection != null) {
                    onSelectMarketSection(section)
                } else {
                    onBackToMarketDashboard()
                }
            }
        }
    }

    val hasActiveFilter = filterState.hasActiveFilters || searchQuery.isNotBlank()

    BoxWithConstraints(
        modifier = if (isWasmWeb) {
            Modifier.fillMaxSize().background(Color.Transparent)
        } else {
            Modifier.fillMaxSize().roomifyAmbientBackground()
        }
    ) {
        val width = maxWidth
        val isMobile = width < 840.dp

        org.com.ui.components.PlatformBackHandler(enabled = isMobile && isMobileDrawerOpen) {
            isMobileDrawerOpen = false
        }

        // Main Split: Full Height Left Sidebar + Simple Right Map Workspace (Exact Clone of Rooms Map)
        Box(modifier = Modifier.fillMaxSize()) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Desktop / Tablet Collapsible Unified Market Sidebar (Left Side)
                if (!isMobile && isDesktopSidebarOpen) {
                    Surface(
                        modifier = Modifier
                            .width(400.dp)
                            .fillMaxHeight(),
                        shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderColor),
                        shadowElevation = 4.dp
                    ) {
                        RoomifyMarketSidebar(
                            activeSection = MarketSection.MARKET_MAP,
                            filterState = filterState,
                            user = currentUser,
                            onSelectSection = ::handleSelectSection,
                            onApplyFilters = { next ->
                                filterState = next
                                loadMarkers(next)
                            },
                            onClearFilters = ::clearFilters,
                            onNearbyClick = ::triggerNearbyMe,
                            onBackToRooms = {
                                onBackToMarketDashboard()
                            },
                            onSellOrRegisterFundi = {
                                onNavigate("post_furniture_moving_out")
                            },
                            onNavigate = onNavigate,
                            onLogout = onLogout,
                            onClose = { isDesktopSidebarOpen = false },
                            showCloseButton = false
                        )
                    }
                }

                // Map Viewport (Right Side - No Top Header Bar & No Filter Bars)
                val isMapViewportVisible = !isMobile || !isMobileDrawerOpen
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .onGloballyPositioned { coords ->
                            val pos = coords.positionInWindow()
                            viewportLeftDp = pos.x / density
                            viewportTopDp = pos.y / density
                            viewportWidthDp = coords.size.width / density
                            viewportHeightDp = coords.size.height / density
                        }
                ) {
                    MarketMapComponent(
                        marketMarkers = filteredMarkers,
                        selectedMarketMarker = selectedMarker,
                        userLocationLat = userLocationLat,
                        userLocationLng = userLocationLng,
                        activeRadiusKm = activeRadiusKm,
                        isLoading = isLoading,
                        isNearbyActive = filterState.isNearbyActive,
                        isViewportVisible = isMapViewportVisible,
                        viewportLeftDp = viewportLeftDp,
                        viewportTopDp = viewportTopDp,
                        viewportWidthDp = viewportWidthDp,
                        viewportHeightDp = viewportHeightDp,
                        emptyTitle = strings.marketMapEmptyTitle,
                        emptySubtitle = strings.tryChangingMarketFilters,
                        clearFilterLabel = strings.marketMapClearFilterCta,
                        errorMessage = if (apiError != null) strings.marketMapErrorSubtitle else null,
                        isMobileViewport = isMobile,
                        hasActiveFilters = hasActiveFilter,
                        retryLabel = strings.marketMapRetryCta,
                        backToMarketLabel = strings.marketMapBackPill,
                        onRetry = { loadMarkers(filterState) },
                        onOpenMobileDrawer = { isMobileDrawerOpen = true },
                        onBackToMarket = onBackToMarketDashboard,
                        onActivateNearby = { lat, lng -> activateNearbyLocation(lat, lng) },
                        onClearFilters = { clearFilters() },
                        onClearNearby = {
                            userLocationLat = null
                            userLocationLng = null
                            filterState = filterState.copy(isNearbyActive = false)
                        },
                        onMarketMarkerSelected = { mm ->
                            selectedMarker = mm
                            if (mm.type == "ITEM") {
                                mm.id.removePrefix("item_").toLongOrNull()?.let { onViewFurniture(it) }
                            } else if (mm.shopId != null) {
                                onViewShop(mm.shopId)
                            }
                        },
                        onNavigate = onNavigate
                    )

                    // 1. Floating Top-Left Bar (Mobile non-Wasm) vs. Desktop Floating Search Bar
                    if (isMobile && !isWasmWeb) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .statusBarsPadding()
                                .padding(top = 12.dp, start = 12.dp)
                                .zIndex(20f)
                        ) {
                            Surface(
                                onClick = { isMobileDrawerOpen = true },
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                shadowElevation = 6.dp,
                                border = BorderStroke(1.dp, BorderColor)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.Menu,
                                        contentDescription = strings.filters,
                                        tint = Color(0xFF1E296B),
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                            if (hasActiveFilter) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(9.dp)
                                        .clip(CircleShape)
                                        .background(MarketAmber)
                                )
                            }
                        }
                    } else if (!isMobile) {
                        Row(
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .statusBarsPadding()
                                .padding(top = 12.dp, start = 12.dp, end = 12.dp)
                                .widthIn(max = 560.dp)
                                .fillMaxWidth()
                                .zIndex(10f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (!isDesktopSidebarOpen) {
                                Box {
                                    Surface(
                                        onClick = { isDesktopSidebarOpen = true },
                                        modifier = Modifier.size(48.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = Color.White,
                                        shadowElevation = 6.dp,
                                        border = BorderStroke(1.dp, BorderColor)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Rounded.Menu,
                                                contentDescription = strings.filters,
                                                tint = DeepNavyDark,
                                                modifier = Modifier.size(22.dp)
                                            )
                                        }
                                    }
                                    if (hasActiveFilter) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .padding(4.dp)
                                                .size(9.dp)
                                                .clip(CircleShape)
                                                .background(MarketAmber)
                                        )
                                    }
                                }
                            }

                            Surface(
                                modifier = Modifier.weight(1f).height(48.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                shadowElevation = 6.dp,
                                border = BorderStroke(1.dp, BorderColor)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                if (!isMobile && isDesktopSidebarOpen) {
                                    IconButton(
                                        onClick = { isDesktopSidebarOpen = false },
                                        modifier = Modifier.size(36.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.MenuOpen,
                                            contentDescription = strings.filters,
                                            tint = DeepNavyDark,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(4.dp))
                                }

                                Icon(
                                    Icons.Default.Search,
                                    contentDescription = null,
                                    tint = DeepNavyDark,
                                    modifier = Modifier.size(20.dp)
                                )

                                Spacer(Modifier.width(8.dp))

                                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                    if (searchQuery.isEmpty()) {
                                        Text(
                                            "Search shops, furniture, fundi or area...",
                                            fontSize = 13.sp,
                                            color = RoomifyColors.TextMuted,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    BasicTextField(
                                        value = searchQuery,
                                        onValueChange = { searchQuery = it },
                                        singleLine = true,
                                        textStyle = TextStyle(
                                            color = DeepNavyDark,
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.SemiBold
                                        ),
                                        cursorBrush = SolidColor(DeepNavyDark),
                                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                        keyboardActions = KeyboardActions(onSearch = { loadMarkers() }),
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }

                                if (searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { searchQuery = "" },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = null,
                                            tint = RoomifyColors.TextMuted,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                    }

                    // 2. Small Floating Pin Legend in Top-Right Corner (Desktop non-Wasm only; moved into mobile drawer on < 840.dp)
                    if (!isMobile && !isWasmWeb) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .statusBarsPadding()
                                .padding(top = 124.dp, end = 12.dp)
                                .zIndex(10f),
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White.copy(alpha = 0.95f),
                            shadowElevation = 4.dp,
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                                    Text(strings.marketMapLegendShopsItems, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = DeepNavyDark)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF7C3AED)))
                                    Text(strings.marketMapLegendSponsored, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = DeepNavyDark)
                                }
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF16A34A)))
                                    Text(strings.marketMapLegendVerified, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = DeepNavyDark)
                                }
                            }
                        }
                    }

                    if (!isWasmWeb) {
                        if (isLoading) {
                            LinearProgressIndicator(
                                modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter).zIndex(20f),
                                color = DeepNavyDark,
                                trackColor = RoomifyColors.CardBorder
                            )
                        }

                        if (filterState.isNearbyActive) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .statusBarsPadding()
                                    .padding(top = if (isMobile) 66.dp else 76.dp, start = 12.dp)
                                    .zIndex(10f),
                                shape = RoundedCornerShape(999.dp),
                                color = DeepNavyDark,
                                shadowElevation = 4.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(14.dp))
                                    Text(
                                        "${strings.nearbyMe} • ${activeRadiusKm.toInt()} km",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp
                                    )
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = strings.clearFilter,
                                        tint = Color.White.copy(alpha = 0.85f),
                                        modifier = Modifier.size(13.dp).clickable {
                                            userLocationLat = null
                                            userLocationLng = null
                                            filterState = filterState.copy(isNearbyActive = false)
                                        }
                                    )
                                }
                            }
                        }

                        if (!isLoading && (filteredMarkers.isEmpty() || apiError != null)) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .navigationBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 16.dp)
                                    .widthIn(max = 420.dp)
                                    .fillMaxWidth()
                                    .zIndex(15f),
                                shape = RoundedCornerShape(18.dp),
                                color = Color.White.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, BorderColor),
                                shadowElevation = 10.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    val isError = apiError != null
                                    Text(
                                        if (isError) strings.marketMapErrorTitle else strings.marketMapEmptyTitle,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 15.sp,
                                        color = DeepNavyDark,
                                        textAlign = TextAlign.Center
                                    )
                                    Text(
                                        if (isError) strings.marketMapErrorSubtitle else strings.tryChangingMarketFilters,
                                        fontSize = 12.sp,
                                        color = RoomifyColors.TextMuted,
                                        textAlign = TextAlign.Center
                                    )
                                    Button(
                                        onClick = {
                                            if (isError) loadMarkers(filterState) else clearFilters()
                                        },
                                        modifier = Modifier.fillMaxWidth().height(42.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavyDark),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(
                                            if (isError) strings.marketMapRetryCta else strings.marketMapClearFilterCta,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Mobile Collapsible Filter Drawer Overlay (same RoomifyMarketSidebar) with smooth slide-in / slide-out transition
            AnimatedVisibility(
                visible = isMobile && isMobileDrawerOpen,
                enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
                exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it }),
                modifier = Modifier.fillMaxSize().zIndex(30f)
            ) {
                val safeDrawerWidth = if (width.value.isFinite() && width > 0.dp) {
                    minOf(width * 0.80f, 300.dp)
                } else {
                    290.dp
                }
                val drawerInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color(0xFF0F172A).copy(alpha = 0.24f))
                        .clickable { isMobileDrawerOpen = false }
                ) {
                    Surface(
                        modifier = Modifier
                            .widthIn(max = 300.dp)
                            .width(safeDrawerWidth)
                            .fillMaxHeight()
                            .align(Alignment.CenterStart)
                            .clickable(
                                interactionSource = drawerInteractionSource,
                                indication = null
                            ) {},
                        shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                        color = Color.White,
                        shadowElevation = 12.dp
                    ) {
                        RoomifyMarketSidebar(
                            activeSection = MarketSection.MARKET_MAP,
                            filterState = filterState,
                            user = currentUser,
                            onSelectSection = { section ->
                                isMobileDrawerOpen = false
                                handleSelectSection(section)
                            },
                            onApplyFilters = { next ->
                                isMobileDrawerOpen = false
                                filterState = next
                                loadMarkers(next)
                            },
                            onClearFilters = {
                                isMobileDrawerOpen = false
                                clearFilters()
                            },
                            onNearbyClick = {
                                isMobileDrawerOpen = false
                                triggerNearbyMe()
                            },
                            onBackToRooms = {
                                isMobileDrawerOpen = false
                                onBackToMarketDashboard()
                            },
                            onSellOrRegisterFundi = {
                                isMobileDrawerOpen = false
                                onNavigate("post_furniture_moving_out")
                            },
                            onNavigate = { route ->
                                isMobileDrawerOpen = false
                                onNavigate(route)
                            },
                            onLogout = {
                                isMobileDrawerOpen = false
                                onLogout()
                            },
                            onClose = { isMobileDrawerOpen = false },
                            showCloseButton = true
                        )
                    }
                }
            }
        }
    }
}
