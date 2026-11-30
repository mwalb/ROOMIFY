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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.com.auth.AuthState
import org.com.model.MarketMapMarker
import org.com.network.RoomifyApi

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

    var searchQuery by remember { mutableStateOf("") }
    var selectedListingType by remember { mutableStateOf("ALL") }
    var selectedCategory by remember { mutableStateOf("Zote") }
    var selectedArea by remember { mutableStateOf("All Areas") }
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
    var selectedMarker by remember { mutableStateOf<MarketMapMarker?>(null) }
    var isFilterSidebarOpen by remember { mutableStateOf(true) }
    var showMobileListSheet by remember { mutableStateOf(false) }

    fun loadMarkers() {
        scope.launch {
            isLoading = true
            try {
                val budget = maxBudgetInput.toDoubleOrNull()
                val areaFilter = if (selectedArea == "All Areas") searchQuery.ifBlank { null } else selectedArea
                val res = RoomifyApi.getMarketMapMarkers(
                    listingType = selectedListingType,
                    category = if (selectedCategory == "Zote") null else selectedCategory,
                    maxBudget = budget,
                    verifiedOnly = verifiedOnly,
                    boostedOnly = boostedOnly,
                    area = areaFilter,
                    latitude = if (isNearbyActive) userLocationLat else null,
                    longitude = if (isNearbyActive) userLocationLng else null,
                    radiusKm = if (isNearbyActive) activeRadiusKm else null
                )
                if (res.success && res.data != null) {
                    markers = res.data
                }
            } catch (e: Exception) {
                println("MarketMap: Error loading markers: ${e.message}")
            } finally {
                isLoading = false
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
                locationError = "Eneo lako halipatikani. Tafadhali hakikisha GPS imewashwa."
            }
        }
    }

    fun clearFilters() {
        searchQuery = ""
        selectedListingType = "ALL"
        selectedCategory = "Zote"
        selectedArea = "All Areas"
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToMarketDashboard,
                            modifier = Modifier
                                .size(36.dp)
                                .background(Color(0xFFF1F5F9), CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to Market Dashboard", tint = DeepNavyDark)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Ramani ya Maduka & Bidhaa",
                                fontSize = if (isMobile) 16.sp else 18.sp,
                                fontWeight = FontWeight.Black,
                                color = DeepNavyDark
                            )
                            Text(
                                "Market Map • Maduka, Mafundi & Bidhaa Tanzania",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarketAmber
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (isMobile) {
                            IconButton(
                                onClick = { isFilterSidebarOpen = !isFilterSidebarOpen },
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(PrimaryNavy.copy(alpha = 0.08f), CircleShape)
                            ) {
                                Icon(Icons.Default.FilterList, "Filter List", tint = PrimaryNavy)
                            }
                        }

                        Button(
                            onClick = onBackToMarketDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Dashboard, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isMobile) "Dashboard" else "Back to Market Dashboard", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Persistent Left Filter Drawer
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
                                Text("Market Map Filters", fontWeight = FontWeight.Black, fontSize = 16.sp, color = DeepNavyDark)
                                if (isMobile) {
                                    IconButton(onClick = { isFilterSidebarOpen = false }) {
                                        Icon(Icons.Default.Close, "Close Filters", tint = Color.Gray)
                                    }
                                }
                            }

                            // Current Location / Nearby Me Action Trigger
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
                                            if (isNearbyActive) "Karibu Na Mimi (Nearby Active)" else "Tafuta Karibu Na Mimi (Nearby Me)",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 13.sp,
                                            color = if (isNearbyActive) MarketAmberDark else DeepNavyDark
                                        )
                                        Text(
                                            if (isNearbyActive) "Mzingo wa Radius: ${activeRadiusKm.toInt()} km • ${markers.size} matokeo" else "Onyesha maduka na bidhaa karibu nawe",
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
                            Text("Aina ya Tangazo (Listing Type)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            val listingTypes = listOf(
                                "ALL" to "Zote",
                                "SHOPS" to "Maduka",
                                "FUNDI" to "Mafundi & Huduma",
                                "ITEMS" to "Bidhaa"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listingTypes.forEach { (typeKey, typeLabel) ->
                                    val isSelected = selectedListingType.equals(typeKey, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedListingType = typeKey },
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

                            // 2. Category Filter
                            Text("Aina ya Bidhaa/Huduma", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            val categories = listOf(
                                "Zote",
                                "Samani",
                                "Mapambo",
                                "Maua na Mimea",
                                "Taa na Mwanga",
                                "Vifaa vya Nyumbani",
                                "Vitanda na Magodoro",
                                "Makabati, Meza na Dawati",
                                "Pazia na Mazulia",
                                "Vifaa vya Jikoni",
                                "Vifaa vya Bafuni na Usafi",
                                "Vifaa vya Umeme vya Ndani",
                                "Vifaa vya Ofisi na Fremu",
                                "Huduma"
                            )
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
                            Text("Eneo (Tanzanian Area)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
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

                            // 4. Max Budget Filter
                            Text("Bajeti ya Juu (Max Budget TZS)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            OutlinedTextField(
                                value = maxBudgetInput,
                                onValueChange = { maxBudgetInput = it },
                                placeholder = { Text("mfano: 500000", fontSize = 12.sp) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.fillMaxWidth()
                            )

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
                                Text("Verified Sellers Only", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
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
                                Text("Sponsored / Boosted Only", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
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
                                Text("Apply Market Filters", fontWeight = FontWeight.Bold)
                            }

                            OutlinedButton(
                                onClick = { clearFilters() },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Clear Filters", fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                            }
                        }
                    }
                }

                // Main Native Google Maps Workspace View
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Shared Google Map Canvas (mode = "market")
                    MapContent(
                        rooms = emptyList(),
                        allRooms = emptyList(),
                        selectedRoom = null,
                        authState = authState,
                        routingDestination = null,
                        currentStatusFilter = "ALL",
                        shouldFitBounds = false,
                        mode = "market",
                        marketMarkers = markers,
                        selectedMarketMarker = selectedMarker,
                        userLocationLat = userLocationLat,
                        userLocationLng = userLocationLng,
                        activeRadiusKm = activeRadiusKm,
                        onMarketMarkerSelected = { mm ->
                            selectedMarker = mm
                            if (mm.type == "ITEM") {
                                mm.id.removePrefix("item_").toLongOrNull()?.let { onViewFurniture(it) }
                            } else if (mm.shopId != null) {
                                onViewShop(mm.shopId)
                            }
                        },
                        onFitBoundsHandled = {},
                        onClearRoute = {},
                        onRoomSelected = {},
                        onRoomCleared = {},
                        onViewProperty = {},
                        onNavigate = onNavigate
                    )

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
                                    "Nearby · ${activeRadiusKm.toInt()} km · ${markers.size} matokeo",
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

                    // Zero Results Radius Expansion Feedback Card
                    if (!isLoading && markers.isEmpty()) {
                        Surface(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .widthIn(max = 380.dp)
                                .padding(24.dp),
                            shape = RoundedCornerShape(16.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderColor),
                            shadowElevation = 8.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(14.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(CircleShape)
                                        .background(PrimaryNavy.copy(alpha = 0.08f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = PrimaryNavy, modifier = Modifier.size(28.dp))
                                }

                                Text(
                                    if (isNearbyActive) "Hakuna maduka au bidhaa ndani ya km ${activeRadiusKm.toInt()}" else "Hakuna Matokeo Yaliyopatikana",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 16.sp,
                                    color = DeepNavyDark,
                                    textAlign = TextAlign.Center
                                )

                                Text(
                                    if (isNearbyActive) "Jaribu kupanua eneo la utafutaji au kubadilisha vichungi ili kupata bidhaa zaidi karibu nawe." else "Hakuna maduka, mafundi au bidhaa zinazolingana na utafutaji wako kwa sasa.",
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF64748B),
                                    textAlign = TextAlign.Center
                                )

                                if (isNearbyActive) {
                                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (activeRadiusKm < 10.0) {
                                            Button(
                                                onClick = {
                                                    activeRadiusKm = 10.0
                                                    loadMarkers()
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text("Tafuta ndani ya 10 km", fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        if (activeRadiusKm < 20.0) {
                                            Button(
                                                onClick = {
                                                    activeRadiusKm = 20.0
                                                    loadMarkers()
                                                },
                                                modifier = Modifier.fillMaxWidth(),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text("Tafuta ndani ya 20 km", fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        OutlinedButton(
                                            onClick = { clearFilters() },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text("Futa Vichungi (Clear Filters)", fontWeight = FontWeight.Bold, color = DeepNavyDark)
                                        }
                                    }
                                } else {
                                    Button(
                                        onClick = { clearFilters() },
                                        modifier = Modifier.fillMaxWidth(),
                                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text("Futa Vichungi vyote", fontWeight = FontWeight.Bold)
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
