package org.com.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.com.auth.AuthState
import org.com.i18n.LocalRoomifyStrings
import org.com.model.MarketMapMarker
import org.com.network.RoomifyApi
import org.com.Platform
import org.com.getPlatform

private val PrimaryNavy = Color(0xFF1E298B)
private val DeepNavyDark = Color(0xFF142170)
private val MarketAmber = Color(0xFFD97706)
private val MarketAmberDark = Color(0xFFB45309)
private val BorderColor = Color(0xFFE2E8F0)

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

    fun loadMarkers() {
        val reqId = ++latestRequestId
        scope.launch {
            isLoading = true
            apiError = null
            try {
                val minBudget = minBudgetInput.toDoubleOrNull()
                val maxBudget = maxBudgetInput.toDoubleOrNull()
                val areaFilter = if (selectedArea == "All Areas") searchQuery.ifBlank { null } else selectedArea
                val catFilter = if (selectedCategory == strings.catAll || selectedCategory == "Zote" || selectedCategory.equals("All", ignoreCase = true)) null else selectedCategory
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
                // Default coordinates if GPS unavailable: Dar es Salaam Center (-6.7924, 39.2083)
                val lat = -6.7924
                val lng = 39.2083
                userLocationLat = lat
                userLocationLng = lng
                isNearbyActive = true
                activeRadiusKm = 5.0
                loadMarkers()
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC))) {
        val width = maxWidth
        val isMobile = width < 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        IconButton(
                            onClick = onBackToMarketDashboard,
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color(0xFFF1F5F9), CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to Market Dashboard", tint = DeepNavyDark)
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.marketMapTitle,
                                fontSize = if (isMobile) 15.sp else 18.sp,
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

                    Spacer(Modifier.width(8.dp))

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        if (isMobile) {
                            IconButton(
                                onClick = { isFilterSidebarOpen = !isFilterSidebarOpen },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(PrimaryNavy.copy(alpha = 0.08f), CircleShape)
                            ) {
                                Icon(Icons.Default.FilterList, strings.filters, tint = PrimaryNavy)
                            }
                        }

                        Button(
                            onClick = onBackToMarketDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = if (isMobile) 10.dp else 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Dashboard, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isMobile) "Market" else "Back to Market Dashboard", fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                        }
                    }
                }
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Dedicated Left Filter Sidebar for Market
                if (!isMobile || isFilterSidebarOpen) {
                    Surface(
                        modifier = Modifier
                            .width(if (isMobile) width else 310.dp)
                            .fillMaxHeight(),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderColor),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(strings.marketMapFilters, fontWeight = FontWeight.Black, fontSize = 16.sp, color = DeepNavyDark)
                                if (isMobile) {
                                    IconButton(onClick = { isFilterSidebarOpen = false }) {
                                        Icon(Icons.Default.Close, "Close Filters", tint = Color.Gray)
                                    }
                                }
                            }

                            // Nearby Me Action Trigger
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(12.dp))
                                    .clickable { triggerNearbyMe() },
                                color = if (isNearbyActive) MarketAmber.copy(alpha = 0.12f) else Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, if (isNearbyActive) MarketAmber else Color(0xFFCBD5E1))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = if (isNearbyActive) MarketAmberDark else PrimaryNavy, modifier = Modifier.size(20.dp))
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            strings.nearbyMe,
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isNearbyActive) MarketAmberDark else DeepNavyDark
                                        )
                                        Text(
                                            if (isNearbyActive) "${activeRadiusKm.toInt()} km • ${markers.size} results" else "Discover furniture & shops nearby",
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B)
                                        )
                                    }
                                }
                            }

                            if (!locationError.isNullOrBlank()) {
                                Text(locationError!!, color = Color(0xFFDC2626), fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 1. Listing Type Filter
                            Text(strings.listingType, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            val listingTypes = listOf(
                                "ALL" to strings.catAll,
                                "ITEMS" to strings.products,
                                "SHOPS" to strings.shops,
                                "FUNDI" to strings.craftsmenAndServices
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listingTypes.forEach { (typeKey, typeLabel) ->
                                    val isSelected = selectedListingType.equals(typeKey, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable {
                                                selectedListingType = typeKey
                                                selectedCategory = strings.catAll
                                            },
                                        color = if (isSelected) PrimaryNavy.copy(alpha = 0.1f) else Color.Transparent,
                                        border = if (isSelected) BorderStroke(1.dp, PrimaryNavy) else null
                                    ) {
                                        Text(
                                            typeLabel,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) PrimaryNavy else Color(0xFF475569),
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 2. Context-Sensitive Category Filter
                            Text(strings.categoryProductService, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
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
                                    val isSelected = selectedCategory.equals(cat, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedCategory = cat },
                                        color = if (isSelected) PrimaryNavy.copy(alpha = 0.1f) else Color.Transparent,
                                        border = if (isSelected) BorderStroke(1.dp, PrimaryNavy) else null
                                    ) {
                                        Text(
                                            cat,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) PrimaryNavy else Color(0xFF475569),
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 3. Eneo / Area Filter
                            Text(strings.areaLocation, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            val areas = listOf("All Areas", "Kariakoo", "Mwenge", "Sinza", "Mikocheni", "Kinondoni", "UDSM", "Masaki", "Mbezi Beach", "Arusha", "Mwanza")
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                areas.forEach { areaItem ->
                                    val isSelected = selectedArea.equals(areaItem, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedArea = areaItem },
                                        color = if (isSelected) PrimaryNavy.copy(alpha = 0.1f) else Color.Transparent,
                                        border = if (isSelected) BorderStroke(1.dp, PrimaryNavy) else null
                                    ) {
                                        Text(
                                            areaItem,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) PrimaryNavy else Color(0xFF475569),
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 4. Budget Range Filter
                            Text(strings.maxBudget, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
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
                                    modifier = Modifier.weight(1f)
                                )
                                OutlinedTextField(
                                    value = maxBudgetInput,
                                    onValueChange = { maxBudgetInput = it },
                                    placeholder = { Text("Max TZS", fontSize = 11.5.sp) },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    modifier = Modifier.weight(1f)
                                )
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 5. Checkbox Filters: Verified & Boosted Only
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { verifiedOnly = !verifiedOnly },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = verifiedOnly,
                                    onCheckedChange = { verifiedOnly = it },
                                    colors = CheckboxDefaults.colors(checkedColor = PrimaryNavy)
                                )
                                Text(strings.verifiedSellersOnly, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { boostedOnly = !boostedOnly },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = boostedOnly,
                                    onCheckedChange = { boostedOnly = it },
                                    colors = CheckboxDefaults.colors(checkedColor = PrimaryNavy)
                                )
                                Text(strings.sponsoredOnly, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                            }

                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = {
                                    if (isMobile) isFilterSidebarOpen = false
                                    loadMarkers()
                                },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(strings.applyMarketFilters, fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { clearFilters() },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(strings.clearFilter, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            }
                        }
                    }
                }

                // Main Native Google Maps Workspace View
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
                        marketMarkers = markers,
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
                            LinearProgressIndicator(modifier = Modifier.fillMaxWidth().align(Alignment.TopCenter), color = MarketAmber)
                        }

                        // Floating Nearby Status Bar
                        if (isNearbyActive) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopCenter)
                                    .padding(top = 16.dp),
                                shape = RoundedCornerShape(20.dp),
                                color = DeepNavyDark,
                                shadowElevation = 6.dp
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = MarketAmber, modifier = Modifier.size(16.dp))
                                    Text(
                                        "Nearby • ${activeRadiusKm.toInt()} km • ${markers.size} results",
                                        color = Color.White,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 12.5.sp
                                    )
                                    Text(
                                        "✕",
                                        color = Color.White.copy(alpha = 0.7f),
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

                        // Zero Results / Error Feedback Card (non-blocking at bottom so map stays visible)
                        if (!isLoading && (markers.isEmpty() || apiError != null)) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .widthIn(max = 380.dp)
                                    .padding(20.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White.copy(alpha = 0.96f),
                                border = BorderStroke(1.dp, BorderColor),
                                shadowElevation = 8.dp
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
                                        color = Color(0xFF64748B),
                                        textAlign = TextAlign.Center
                                    )

                                    Button(
                                        onClick = { clearFilters() },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                                        shape = RoundedCornerShape(10.dp)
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
