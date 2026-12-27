package org.com.ui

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
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import kotlinx.coroutines.launch
import org.com.auth.AuthState
import org.com.getCurrentLocation
import org.com.getPlatform
import org.com.i18n.LocalRoomifyStrings
import org.com.model.MarketMapMarker
import org.com.network.RoomifyApi
import org.com.ui.components.MarketFilterState
import org.com.ui.components.RoomifyMarketSidebar
import org.com.ui.components.marketCategoryLabel
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val DeepNavyDark = Color(0xFF142170)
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

    var markers by remember { mutableStateOf<List<MarketMapMarker>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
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

    fun loadMarkers(targetState: MarketFilterState = filterState) {
        val reqId = ++latestRequestId
        scope.launch {
            isLoading = true
            apiError = null
            try {
                val (listingTypeParam, supplyTypeParam) = when (targetState.lookingFor.uppercase()) {
                    "SHOPS" -> "SHOPS" to null
                    "MAFUNDI", "FUNDI" -> "FUNDI" to null
                    "READY_MADE" -> "READY_MADE" to "READY_MADE"
                    "CUSTOM_FUNDI" -> "CUSTOM_FUNDI" to "CUSTOM_FUNDI"
                    "USED_MOVING_OUT" -> "USED_MOVING_OUT" to "USED_MOVING_OUT"
                    else -> "ALL" to null
                }
                val areaFilter = targetState.locationQuery.trim().takeIf {
                    it.isNotEmpty() && !it.equals("All Areas", ignoreCase = true)
                }
                val catFilter = if (targetState.selectedCategory.equals("ALL", ignoreCase = true)) {
                    null
                } else {
                    marketCategoryLabel(targetState.selectedCategory, strings)
                }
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
                        markers = res.data
                    } else {
                        apiError = res.message.ifBlank { strings.marketConnectionIssue }
                    }
                }
            } catch (e: Exception) {
                if (reqId == latestRequestId) {
                    apiError = e.message ?: strings.marketConnectionIssue
                }
            } finally {
                if (reqId == latestRequestId) {
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(filterState) {
        loadMarkers(filterState)
    }

    fun triggerNearbyMe() {
        scope.launch {
            if (filterState.isNearbyActive) {
                userLocationLat = null
                userLocationLng = null
                filterState = filterState.copy(isNearbyActive = false)
            } else {
                val pos = try {
                    getCurrentLocation()
                } catch (_: Exception) {
                    null
                }
                val coords = pos?.let { it.latitude to it.longitude }
                    ?: PlaceSuggestionEngine.findCoordinatesForPlace(filterState.locationQuery)
                    ?: (-6.7924 to 39.2083)
                userLocationLat = coords.first
                userLocationLng = coords.second
                activeRadiusKm = 5.0
                filterState = filterState.copy(isNearbyActive = true)
            }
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize().roomifyAmbientBackground()) {
        val width = maxWidth
        val isMobile = width < 720.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Single Clean Top Header Bar (duplicate horizontal filter bar removed!)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = if (isMobile) 12.dp else 16.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Collapsible Sidebar Drawer Toggle (works on Desktop & Mobile)
                    Box {
                        IconButton(
                            onClick = {
                                if (isMobile) isMobileDrawerOpen = !isMobileDrawerOpen
                                else isDesktopSidebarOpen = !isDesktopSidebarOpen
                            },
                            modifier = Modifier
                                .size(38.dp)
                                .background(
                                    if (isMobileDrawerOpen) DeepNavyDark else RoomifyColors.SurfaceTint,
                                    CircleShape
                                )
                                .border(1.dp, BorderColor, CircleShape)
                        ) {
                            Icon(
                                Icons.Default.Tune,
                                contentDescription = strings.filters,
                                tint = if (isMobileDrawerOpen) Color.White else DeepNavyDark,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (hasActiveFilter) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(MarketAmber)
                                    .border(1.5.dp, Color.White, CircleShape)
                            )
                        }
                    }

                    // Brand Emblem + Localized Title
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = if (isMobile) Modifier.weight(1f) else Modifier.widthIn(max = 260.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(RoomifyColors.HeroNavyBrush),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        Spacer(Modifier.width(9.dp))
                        Column(modifier = Modifier.weight(1f, fill = false)) {
                            Text(
                                strings.marketMapTitle,
                                fontSize = if (isMobile) 14.5.sp else 16.5.sp,
                                fontWeight = FontWeight.Black,
                                color = DeepNavyDark,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                strings.marketMapSubtitle,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarketAmber,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    // Inline Search Field (Tablet / Desktop)
                    if (!isMobile) {
                        MarketMapSearchBox(
                            query = searchQuery,
                            onQueryChange = { searchQuery = it },
                            onSubmit = { loadMarkers() },
                            placeholder = strings.marketMapSearchPlaceholder,
                            modifier = Modifier.weight(1f).widthIn(max = 420.dp)
                        )
                    }

                    // Live Count Pill
                    if (!isMobile) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = RoomifyColors.SurfaceTint,
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(8.dp)
                                        .clip(CircleShape)
                                        .background(if (filteredMarkers.isNotEmpty()) Color(0xFF16A34A) else Color(0xFF94A3B8))
                                )
                                Text(
                                    "${filteredMarkers.size} ${strings.marketAvailableSuffix}",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DeepNavyDark,
                                    maxLines = 1
                                )
                            }
                        }
                    }

                    Button(
                        onClick = onBackToMarketDashboard,
                        colors = ButtonDefaults.buttonColors(containerColor = DeepNavyDark),
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = if (isMobile) 10.dp else 13.dp, vertical = 8.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(15.dp))
                        if (!isMobile) {
                            Spacer(Modifier.width(5.dp))
                            Text(
                                strings.marketTitle,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderColor)

            // Main Split: Collapsible RoomifyMarketSidebar + Map Workspace
            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                Row(modifier = Modifier.fillMaxSize()) {
                    // Desktop / Tablet Collapsible Unified Market Sidebar
                    if (!isMobile && isDesktopSidebarOpen) {
                        Surface(
                            modifier = Modifier
                                .width(315.dp)
                                .fillMaxHeight(),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderColor),
                            shadowElevation = 2.dp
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
                                    onBackToRooms?.invoke() ?: onNavigate("map")
                                },
                                onSellOrRegisterFundi = {
                                    onNavigate("post_furniture_moving_out")
                                },
                                onNavigate = onNavigate,
                                onLogout = onLogout,
                                onClose = { isDesktopSidebarOpen = false }
                            )
                        }
                    }

                    // Map Viewport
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
                            emptyTitle = strings.noMarketResults,
                            emptySubtitle = strings.tryChangingMarketFilters,
                            clearFilterLabel = strings.clearFilter,
                            errorMessage = apiError,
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

                        if (!isWasmWeb) {
                            if (isLoading) {
                                LinearProgressIndicator(
                                    modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter),
                                    color = DeepNavyDark,
                                    trackColor = RoomifyColors.CardBorder
                                )
                            }

                            if (filterState.isNearbyActive) {
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.TopStart)
                                        .padding(top = 14.dp, start = 14.dp),
                                    shape = RoundedCornerShape(999.dp),
                                    color = DeepNavyDark,
                                    shadowElevation = 6.dp
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(15.dp))
                                        Text(
                                            "${strings.nearbyMe} • ${activeRadiusKm.toInt()} km • ${filteredMarkers.size} ${strings.marketResultsSuffix}",
                                            color = Color.White,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 12.sp
                                        )
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = strings.clearFilter,
                                            tint = Color.White.copy(alpha = 0.85f),
                                            modifier = Modifier.size(14.dp).clickable {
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
                                        .widthIn(max = 380.dp)
                                        .padding(20.dp),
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
                                        Text(
                                            if (apiError != null) strings.marketConnectionIssue else strings.noMarketResults,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 15.sp,
                                            color = DeepNavyDark,
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            apiError ?: strings.tryChangingMarketFilters,
                                            fontSize = 12.sp,
                                            color = RoomifyColors.TextMuted,
                                            textAlign = TextAlign.Center
                                        )
                                        Button(
                                            onClick = { clearFilters() },
                                            modifier = Modifier.fillMaxWidth().height(42.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavyDark),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Text(strings.clearFilter, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Mobile Collapsible Filter Drawer Overlay (same RoomifyMarketSidebar)
                if (isMobile && isMobileDrawerOpen) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.5f))
                            .clickable { isMobileDrawerOpen = false }
                    ) {
                        Surface(
                            modifier = Modifier
                                .width(minOf(315.dp, width * 0.88f))
                                .fillMaxHeight()
                                .align(Alignment.CenterStart)
                                .clickable(enabled = false) {},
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
                                    onBackToRooms?.invoke() ?: onNavigate("map")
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
                                onClose = { isMobileDrawerOpen = false }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketMapSearchBox(
    query: String,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(12.dp),
        color = RoomifyColors.SurfaceTint,
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier.fillMaxSize().padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                Icons.Default.Search,
                contentDescription = null,
                tint = DeepNavyDark,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(8.dp))
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                if (query.isEmpty()) {
                    Text(
                        placeholder,
                        fontSize = 12.5.sp,
                        color = RoomifyColors.TextMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                BasicTextField(
                    value = query,
                    onValueChange = onQueryChange,
                    singleLine = true,
                    textStyle = TextStyle(
                        color = DeepNavyDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold
                    ),
                    cursorBrush = SolidColor(DeepNavyDark),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                    keyboardActions = KeyboardActions(onSearch = { onSubmit() }),
                    modifier = Modifier.fillMaxWidth()
                )
            }
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(24.dp)
                ) {
                    Icon(
                        Icons.Default.Close,
                        contentDescription = null,
                        tint = RoomifyColors.TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}
