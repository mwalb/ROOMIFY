package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.com.auth.AuthState
import org.com.getPlatform
import org.com.i18n.LocalRoomifyStrings
import org.com.model.MarketMapMarker
import org.com.network.RoomifyApi
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val PrimaryNavy = RoomifyColors.Primary
private val DeepNavyDark = Color(0xFF142170)
private val MarketAmber = Color(0xFFD97706)
private val MarketAmberDark = Color(0xFFB45309)
private val BorderColor = RoomifyColors.CardBorder

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketMapScreen(
    authState: AuthState = AuthState.LoggedOut,
    onBackToMarketDashboard: () -> Unit,
    onViewShop: (Long) -> Unit,
    onViewFurniture: (Long) -> Unit,
    onNavigate: (String) -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val strings = LocalRoomifyStrings.current
    val density = LocalDensity.current.density.coerceAtLeast(1f)
    val isWasmWeb = remember { getPlatform().name.contains("Wasm", ignoreCase = true) }

    var searchQuery by remember { mutableStateOf("") }
    var selectedListingType by remember { mutableStateOf("ALL") }
    var selectedCategory by remember { mutableStateOf(strings.catAll) }
    var selectedArea by remember { mutableStateOf("All Areas") }
    var minBudgetInput by remember { mutableStateOf("") }
    var maxBudgetInput by remember { mutableStateOf("") }
    var verifiedOnly by remember { mutableStateOf(false) }
    var boostedOnly by remember { mutableStateOf(false) }

    // Nearby Me Location State
    var isNearbyActive by remember { mutableStateOf(false) }
    var userLocationLat by remember { mutableStateOf<Double?>(null) }
    var userLocationLng by remember { mutableStateOf<Double?>(null) }
    var activeRadiusKm by remember { mutableStateOf(5.0) }
    var locationError by remember { mutableStateOf<String?>(null) }

    var markers by remember { mutableStateOf<List<MarketMapMarker>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var apiError by remember { mutableStateOf<String?>(null) }
    var latestRequestId by remember { mutableStateOf(0) }
    var selectedMarker by remember { mutableStateOf<MarketMapMarker?>(null) }
    var isFilterSidebarOpen by remember { mutableStateOf(false) }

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
                m.type.lowercase().contains(q)
        }
    }

    val shopsCount = remember(filteredMarkers) { filteredMarkers.count { it.type.equals("SHOP", ignoreCase = true) } }
    val itemsCount = remember(filteredMarkers) { filteredMarkers.count { it.type.equals("ITEM", ignoreCase = true) } }
    val fundiCount = remember(filteredMarkers) { filteredMarkers.count { it.type.equals("FUNDI", ignoreCase = true) } }

    fun loadMarkers() {
        val reqId = ++latestRequestId
        scope.launch {
            isLoading = true
            apiError = null
            try {
                val minBudget = minBudgetInput.toDoubleOrNull()
                val maxBudget = maxBudgetInput.toDoubleOrNull()
                val areaFilter = if (selectedArea == "All Areas") null else selectedArea
                val catFilter = if (
                    selectedCategory == strings.catAll ||
                    selectedCategory == "Zote" ||
                    selectedCategory.equals("All", ignoreCase = true)
                ) null else selectedCategory
                val res = RoomifyApi.getMarketMapMarkers(
                    listingType = selectedListingType,
                    category = catFilter,
                    minBudget = minBudget,
                    maxBudget = maxBudget,
                    verifiedOnly = verifiedOnly,
                    boostedOnly = boostedOnly,
                    area = areaFilter,
                    latitude = if (isNearbyActive) userLocationLat else null,
                    longitude = if (isNearbyActive) userLocationLng else null,
                    radiusKm = if (isNearbyActive) activeRadiusKm else null
                )
                if (reqId == latestRequestId) {
                    if (res.success && res.data != null) {
                        markers = res.data
                    } else {
                        apiError = res.message.ifBlank { "Failed to load market map" }
                    }
                }
            } catch (e: Exception) {
                if (reqId == latestRequestId) {
                    apiError = e.message ?: "Failed to load market map"
                }
                println("MarketMap: Error loading markers: ${e.message}")
            } finally {
                if (reqId == latestRequestId) {
                    isLoading = false
                }
            }
        }
    }

    LaunchedEffect(selectedListingType, selectedCategory, selectedArea, verifiedOnly, boostedOnly, isNearbyActive, activeRadiusKm) {
        loadMarkers()
    }

    fun triggerNearbyMe() {
        locationError = null
        scope.launch {
            try {
                if (isNearbyActive) {
                    isNearbyActive = false
                    userLocationLat = null
                    userLocationLng = null
                    loadMarkers()
                } else {
                    val lat = -6.7924
                    val lng = 39.2083
                    userLocationLat = lat
                    userLocationLng = lng
                    isNearbyActive = true
                    activeRadiusKm = 5.0
                    loadMarkers()
                }
            } catch (e: Exception) {
                locationError = "Location unavailable. Please check GPS permissions."
            }
        }
    }

    fun clearFilters() {
        searchQuery = ""
        selectedListingType = "ALL"
        selectedCategory = strings.catAll
        selectedArea = "All Areas"
        minBudgetInput = ""
        maxBudgetInput = ""
        verifiedOnly = false
        boostedOnly = false
        isNearbyActive = false
        userLocationLat = null
        userLocationLng = null
        activeRadiusKm = 5.0
        loadMarkers()
    }

    val hasActiveFilter = selectedListingType != "ALL" ||
        selectedArea != "All Areas" ||
        minBudgetInput.isNotBlank() ||
        maxBudgetInput.isNotBlank() ||
        verifiedOnly ||
        boostedOnly ||
        isNearbyActive ||
        searchQuery.isNotBlank()

    BoxWithConstraints(modifier = Modifier.fillMaxSize().roomifyAmbientBackground()) {
        val width = maxWidth
        val isMobile = width < 600.dp
        val isExpanded = width >= 900.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Unified Roomify Header Toolbar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isMobile) 12.dp else 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        IconButton(
                            onClick = onBackToMarketDashboard,
                            modifier = Modifier
                                .size(38.dp)
                                .background(RoomifyColors.SurfaceTint, CircleShape)
                                .border(1.dp, BorderColor, CircleShape)
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to Market Dashboard",
                                tint = DeepNavyDark,
                                modifier = Modifier.size(19.dp)
                            )
                        }

                        // Brand Emblem + Title
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = if (isExpanded) Modifier.widthIn(max = 270.dp) else Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(11.dp))
                                    .background(RoomifyColors.HeroNavyBrush),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                Text(
                                    strings.marketMapTitle,
                                    fontSize = if (isMobile) 15.sp else 17.sp,
                                    fontWeight = FontWeight.Black,
                                    color = DeepNavyDark,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    strings.marketMapSubtitle,
                                    fontSize = 11.sp,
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
                                placeholder = if (strings.language == "Swahili")
                                    "Tafuta maduka, bidhaa, mafundi au eneo..."
                                else
                                    "Search shops, furniture, fundi or area...",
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
                                        "${filteredMarkers.size} ${if (strings.language == "Swahili") "Zinapatikana" else "Available"}",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DeepNavyDark,
                                        maxLines = 1
                                    )
                                }
                            }
                        }

                        if (isMobile) {
                            Box {
                                IconButton(
                                    onClick = { isFilterSidebarOpen = !isFilterSidebarOpen },
                                    modifier = Modifier
                                        .size(38.dp)
                                        .background(
                                            if (isFilterSidebarOpen) DeepNavyDark else RoomifyColors.SurfaceTint,
                                            CircleShape
                                        )
                                        .border(1.dp, BorderColor, CircleShape)
                                ) {
                                    Icon(
                                        Icons.Default.Tune,
                                        contentDescription = strings.filters,
                                        tint = if (isFilterSidebarOpen) Color.White else DeepNavyDark,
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
                        }

                        Button(
                            onClick = onBackToMarketDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = DeepNavyDark),
                            shape = RoundedCornerShape(11.dp),
                            contentPadding = PaddingValues(horizontal = if (isMobile) 10.dp else 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Dashboard, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                if (isMobile) "Market" else "Market Dashboard",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }

                    // Mobile Search Bar + Quick Type Filter Bar (matches Roomify Map Header strip)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(RoomifyColors.SurfaceTint.copy(alpha = 0.72f))
                            .padding(horizontal = if (isMobile) 12.dp else 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (isMobile) {
                            MarketMapSearchBox(
                                query = searchQuery,
                                onQueryChange = { searchQuery = it },
                                onSubmit = { loadMarkers() },
                                placeholder = if (strings.language == "Swahili")
                                    "Tafuta maduka, bidhaa, eneo..."
                                else
                                    "Search shops, items, area...",
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            Row(
                                modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val quickTypes = listOf(
                                    Triple("ALL", strings.catAll, Icons.Rounded.GridView),
                                    Triple("SHOPS", "${strings.shops} ($shopsCount)", Icons.Rounded.Storefront),
                                    Triple("ITEMS", "${strings.products} ($itemsCount)", Icons.Rounded.Chair),
                                    Triple("FUNDI", "${strings.craftsmenAndServices} ($fundiCount)", Icons.Rounded.Handyman)
                                )
                                quickTypes.forEach { (key, label, icon) ->
                                    val active = selectedListingType.equals(key, ignoreCase = true)
                                    QuickFilterPill(
                                        label = label,
                                        icon = icon,
                                        selected = active,
                                        onClick = {
                                            selectedListingType = key
                                            selectedCategory = strings.catAll
                                        }
                                    )
                                }

                                QuickFilterPill(
                                    label = strings.nearbyMe,
                                    icon = Icons.Rounded.MyLocation,
                                    selected = isNearbyActive,
                                    accentColor = MarketAmberDark,
                                    onClick = { triggerNearbyMe() }
                                )

                                QuickFilterPill(
                                    label = if (strings.language == "Swahili") "Waliothibitishwa" else "Verified",
                                    icon = Icons.Rounded.Verified,
                                    selected = verifiedOnly,
                                    accentColor = Color(0xFF15803D),
                                    onClick = { verifiedOnly = !verifiedOnly }
                                )

                                QuickFilterPill(
                                    label = if (strings.language == "Swahili") "Imedhaminiwa" else "Sponsored",
                                    icon = Icons.Rounded.Star,
                                    selected = boostedOnly,
                                    accentColor = MarketAmberDark,
                                    onClick = { boostedOnly = !boostedOnly }
                                )
                            }

                            if (hasActiveFilter) {
                                TextButton(
                                    onClick = { clearFilters() },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text(
                                        strings.clearFilter,
                                        color = Color(0xFFDC2626),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    if (isMobile) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(Color.White)
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 12.dp, vertical = 6.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            QuickFilterPill(
                                label = "${strings.catAll} (${filteredMarkers.size})",
                                icon = Icons.Rounded.GridView,
                                selected = selectedListingType == "ALL",
                                onClick = { selectedListingType = "ALL"; selectedCategory = strings.catAll }
                            )
                            QuickFilterPill(
                                label = strings.shops,
                                icon = Icons.Rounded.Storefront,
                                selected = selectedListingType == "SHOPS",
                                onClick = { selectedListingType = "SHOPS"; selectedCategory = strings.catAll }
                            )
                            QuickFilterPill(
                                label = strings.products,
                                icon = Icons.Rounded.Chair,
                                selected = selectedListingType == "ITEMS",
                                onClick = { selectedListingType = "ITEMS"; selectedCategory = strings.catAll }
                            )
                            QuickFilterPill(
                                label = strings.craftsmenAndServices,
                                icon = Icons.Rounded.Handyman,
                                selected = selectedListingType == "FUNDI",
                                onClick = { selectedListingType = "FUNDI"; selectedCategory = strings.catAll }
                            )
                            QuickFilterPill(
                                label = strings.nearbyMe,
                                icon = Icons.Rounded.MyLocation,
                                selected = isNearbyActive,
                                accentColor = MarketAmberDark,
                                onClick = { triggerNearbyMe() }
                            )
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderColor)

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Dedicated Roomify Filter Sidebar for Ramani ya Maduka
                if (!isMobile || isFilterSidebarOpen) {
                    Surface(
                        modifier = Modifier
                            .width(if (isMobile) width else 310.dp)
                            .fillMaxHeight(),
                        color = RoomifyColors.Background,
                        border = BorderStroke(1.dp, BorderColor),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(14.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            // Roomify Hero Header Card matching MarketSidebar & RoomifySidebar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(RoomifyColors.HeroNavyBrush)
                                    .padding(14.dp)
                            ) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Rounded.Map,
                                                contentDescription = null,
                                                tint = Color(0xFFFBBF24),
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(Modifier.width(7.dp))
                                            Text(
                                                strings.marketMapFilters,
                                                fontWeight = FontWeight.Black,
                                                fontSize = 14.5.sp,
                                                color = Color.White
                                            )
                                        }
                                        if (isMobile) {
                                            IconButton(
                                                onClick = { isFilterSidebarOpen = false },
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .background(Color.White.copy(alpha = 0.16f), CircleShape)
                                            ) {
                                                Icon(Icons.Default.Close, "Close Filters", tint = Color.White, modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        SidebarStatBadge("Maduka", shopsCount, Modifier.weight(1f))
                                        SidebarStatBadge("Bidhaa", itemsCount, Modifier.weight(1f))
                                        SidebarStatBadge("Mafundi", fundiCount, Modifier.weight(1f))
                                    }
                                }
                            }

                            // Nearby Me Action Card
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(14.dp))
                                    .clickable { triggerNearbyMe() },
                                color = if (isNearbyActive) Color(0xFFFFFBEB) else Color.White,
                                border = BorderStroke(1.dp, if (isNearbyActive) MarketAmber else BorderColor),
                                shadowElevation = 1.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isNearbyActive) MarketAmber.copy(alpha = 0.18f)
                                                else DeepNavyDark.copy(alpha = 0.08f)
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.MyLocation,
                                            contentDescription = null,
                                            tint = if (isNearbyActive) MarketAmberDark else DeepNavyDark,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            strings.nearbyMe,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isNearbyActive) MarketAmberDark else DeepNavyDark
                                        )
                                        Text(
                                            if (isNearbyActive) "${activeRadiusKm.toInt()} km • ${filteredMarkers.size} results"
                                            else "Discover furniture & shops nearby",
                                            fontSize = 11.sp,
                                            color = RoomifyColors.TextMuted
                                        )
                                    }
                                }
                            }

                            if (!locationError.isNullOrBlank()) {
                                Text(locationError!!, color = RoomifyColors.Error, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }

                            // 1. Listing Type Card
                            FilterSectionCard(title = strings.listingType) {
                                val listingTypes = listOf(
                                    "ALL" to strings.catAll,
                                    "ITEMS" to strings.products,
                                    "SHOPS" to strings.shops,
                                    "FUNDI" to strings.craftsmenAndServices
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    listingTypes.forEach { (typeKey, typeLabel) ->
                                        val isSelected = selectedListingType.equals(typeKey, ignoreCase = true)
                                        FilterOptionRow(
                                            label = typeLabel,
                                            selected = isSelected,
                                            onClick = {
                                                selectedListingType = typeKey
                                                selectedCategory = strings.catAll
                                            }
                                        )
                                    }
                                }
                            }

                            // 2. Category Card
                            FilterSectionCard(title = strings.categoryProductService) {
                                val categories = when (selectedListingType.uppercase()) {
                                    "ITEMS" -> listOf(
                                        strings.catAll,
                                        strings.catBedsMattresses,
                                        strings.catSofasSeating,
                                        strings.catTablesDesks,
                                        strings.catWardrobesStorage,
                                        strings.catCurtainsCarpets,
                                        strings.catKitchenware,
                                        strings.catBathroomSanitary,
                                        strings.catLighting,
                                        strings.catElectronicsAppliances,
                                        strings.catOfficeWorkspace
                                    )
                                    "SHOPS" -> listOf(
                                        strings.catAll,
                                        strings.catBedsMattresses,
                                        strings.catSofasSeating,
                                        strings.catKitchenware,
                                        strings.catLighting,
                                        strings.catOfficeWorkspace
                                    )
                                    "FUNDI" -> listOf(
                                        strings.catAll,
                                        strings.catCraftsmenServices,
                                        strings.catLighting,
                                        strings.catCurtainsCarpets
                                    )
                                    else -> listOf(
                                        strings.catAll,
                                        strings.catBedsMattresses,
                                        strings.catSofasSeating,
                                        strings.catTablesDesks,
                                        strings.catWardrobesStorage,
                                        strings.catCurtainsCarpets,
                                        strings.catKitchenware,
                                        strings.catBathroomSanitary,
                                        strings.catLighting,
                                        strings.catElectronicsAppliances,
                                        strings.catOfficeWorkspace,
                                        strings.catCraftsmenServices
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    categories.forEach { cat ->
                                        FilterOptionRow(
                                            label = cat,
                                            selected = selectedCategory.equals(cat, ignoreCase = true),
                                            onClick = { selectedCategory = cat }
                                        )
                                    }
                                }
                            }

                            // 3. Area Card
                            FilterSectionCard(title = strings.areaLocation) {
                                val areas = listOf("All Areas", "Kariakoo", "Mwenge", "Sinza", "Mikocheni", "Kinondoni", "UDSM", "Masaki", "Mbezi Beach", "Arusha", "Mwanza")
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    areas.forEach { areaItem ->
                                        FilterOptionRow(
                                            label = areaItem,
                                            selected = selectedArea.equals(areaItem, ignoreCase = true),
                                            onClick = { selectedArea = areaItem }
                                        )
                                    }
                                }
                            }

                            // 4. Budget & Quality Card
                            FilterSectionCard(title = strings.maxBudget) {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedTextField(
                                            value = minBudgetInput,
                                            onValueChange = { minBudgetInput = it },
                                            placeholder = { Text("Min TZS", fontSize = 11.5.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                        OutlinedTextField(
                                            value = maxBudgetInput,
                                            onValueChange = { maxBudgetInput = it },
                                            placeholder = { Text("Max TZS", fontSize = 11.5.sp) },
                                            singleLine = true,
                                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                            shape = RoundedCornerShape(10.dp),
                                            modifier = Modifier.weight(1f)
                                        )
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { verifiedOnly = !verifiedOnly },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = verifiedOnly,
                                            onCheckedChange = { verifiedOnly = it },
                                            colors = CheckboxDefaults.colors(checkedColor = DeepNavyDark)
                                        )
                                        Text(strings.verifiedSellersOnly, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = RoomifyColors.TextPrimary)
                                    }

                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { boostedOnly = !boostedOnly },
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Checkbox(
                                            checked = boostedOnly,
                                            onCheckedChange = { boostedOnly = it },
                                            colors = CheckboxDefaults.colors(checkedColor = DeepNavyDark)
                                        )
                                        Text(strings.sponsoredOnly, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = RoomifyColors.TextPrimary)
                                    }
                                }
                            }

                            Button(
                                onClick = {
                                    if (isMobile) isFilterSidebarOpen = false
                                    loadMarkers()
                                },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DeepNavyDark),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(strings.applyMarketFilters, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { clearFilters() },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, BorderColor)
                            ) {
                                Text(strings.clearFilter, fontWeight = FontWeight.Bold, color = RoomifyColors.TextSecondary)
                            }
                        }
                    }
                }

                // Main Map Workspace View
                val isMapViewportVisible = !isMobile || !isFilterSidebarOpen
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
                        isNearbyActive = isNearbyActive,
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
                            isNearbyActive = false
                            userLocationLat = null
                            userLocationLng = null
                            loadMarkers()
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

                        // Floating Nearby Status Pill
                        if (isNearbyActive) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 14.dp),
                                shape = RoundedCornerShape(999.dp),
                                color = DeepNavyDark,
                                shadowElevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = Color(0xFFFBBF24), modifier = Modifier.size(16.dp))
                                    Text(
                                        "Nearby • ${activeRadiusKm.toInt()} km • ${filteredMarkers.size} results",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        "✕",
                                        color = Color.White.copy(alpha = 0.75f),
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.sp,
                                        modifier = Modifier.clip(CircleShape).clickable {
                                            isNearbyActive = false
                                            userLocationLat = null
                                            userLocationLng = null
                                            loadMarkers()
                                        }.padding(4.dp)
                                    )
                                }
                            }
                        }

                        // Zero Results / Error Feedback Card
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
                                        if (apiError != null) "Connection Issue" else strings.noMarketResults,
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
                        contentDescription = "Clear search",
                        tint = RoomifyColors.TextMuted,
                        modifier = Modifier.size(15.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun QuickFilterPill(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    selected: Boolean,
    accentColor: Color = DeepNavyDark,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = if (selected) accentColor else Color.White,
        border = BorderStroke(1.dp, if (selected) accentColor else BorderColor),
        shadowElevation = if (selected) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                icon,
                contentDescription = null,
                tint = if (selected) Color.White else accentColor,
                modifier = Modifier.size(14.dp)
            )
            Text(
                label,
                fontSize = 11.5.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                color = if (selected) Color.White else RoomifyColors.TextPrimary,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SidebarStatBadge(label: String, count: Int, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = Color.White.copy(alpha = 0.14f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                "$count",
                color = Color.White,
                fontSize = 13.5.sp,
                fontWeight = FontWeight.Black
            )
            Text(
                label,
                color = Color.White.copy(alpha = 0.78f),
                fontSize = 10.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun FilterSectionCard(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = 12.sp,
                color = DeepNavyDark
            )
            content()
        }
    }
}

@Composable
private fun FilterOptionRow(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(9.dp))
            .clickable(onClick = onClick),
        color = if (selected) DeepNavyDark.copy(alpha = 0.09f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, DeepNavyDark.copy(alpha = 0.35f)) else null
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = if (selected) DeepNavyDark else RoomifyColors.TextSecondary,
                fontSize = 12.5.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = DeepNavyDark,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}
