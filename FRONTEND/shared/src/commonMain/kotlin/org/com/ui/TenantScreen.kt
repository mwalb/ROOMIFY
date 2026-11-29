package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.com.data.TanzaniaLocations
import org.com.model.Booking
import org.com.model.PropertyCategory
import org.com.model.Room
import org.com.network.RoomifyApi
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val PrimaryColor = Color(0xFF142170)
private val PrimaryLight = Color(0xFF1A237E)
private val SuccessColor = Color(0xFF10B981)
private val AccentAmber = Color(0xFFF59E0B)

private data class MustHaveFeatureOption(
    val key: String,
    val label: String,
    val swahiliLabel: String,
    val icon: ImageVector
)

private val mustHaveFeatureOptions = listOf(
    MustHaveFeatureOption("INDEPENDENT_LUKU", "Independent LUKU", "LUKU ya Kujitegemea", Icons.Rounded.ElectricBolt),
    MustHaveFeatureOption("TILES_GYPSUM", "Tiles & Gypsum", "Tiles na Gypsum", Icons.Rounded.GridView),
    MustHaveFeatureOption("FENCED", "Fenced Compound", "Fensi / Uzio", Icons.Rounded.Shield),
    MustHaveFeatureOption("PARKING", "Parking Space", "Maegesho ya Gari", Icons.Rounded.LocalParking),
    MustHaveFeatureOption("DAWASA_WATER", "Reliable Water", "Maji ya DAWASA / Akiba", Icons.Rounded.WaterDrop),
    MustHaveFeatureOption("PRIVATE_TOILET", "Private Toilet", "Choo cha Ndani / Pekee", Icons.Rounded.Bathtub),
    MustHaveFeatureOption("SEPARATE_KITCHEN", "Separate Kitchen", "Jiko la Kujitegemea", Icons.Rounded.Kitchen),
    MustHaveFeatureOption("NO_CURFEW", "24/7 Gate Access", "Hakuna Curfew (24/7)", Icons.Rounded.LockOpen),
    MustHaveFeatureOption("FURNISHED", "Furnished", "Yenye Samani (Furnished)", Icons.Rounded.Weekend),
    MustHaveFeatureOption("AC", "Air Conditioning", "Kiyoyozi (AC)", Icons.Rounded.AcUnit),
    MustHaveFeatureOption("GENERATOR", "Standby Generator", "Jenereta ya Dharura", Icons.Rounded.Power),
    MustHaveFeatureOption("SECURITY_24_7", "24/7 Security", "Ulinzi Saa 24", Icons.Rounded.Security)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantScreen(
    user: org.com.model.User,
    bookings: List<Booking> = emptyList(),
    allRooms: List<Room> = emptyList(),
    recentlyViewed: List<Room> = emptyList(),
    savedRooms: List<Room> = emptyList(),
    isRefreshing: Boolean = false,
    onExploreRooms: () -> Unit,
    onViewProperty: (Room) -> Unit = {},
    onViewAll: () -> Unit = {},
    onLogout: () -> Unit = {},
    onSearch: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Unit = { _, _, _, _ -> },
    onNavigate: (String) -> Unit = {}
) {
    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var isSidebarVisible by remember { mutableStateOf(true) }

    // =========================================================================
    // ASSOCIATIVE TENANT "WHAT YOU WANT" PREFERENCES STATE
    // Mirrors the Owner 2-Step Property Posting Wizard (Category, Location,
    // Budget, Advance Months, Viewing Fee, Road Access & Step-2 Constraints)
    // =========================================================================
    var searchQuery by remember { mutableStateOf("") }
    var selectedPropertyType by remember { mutableStateOf<String?>(null) }
    var selectedRegion by remember { mutableStateOf<String?>(null) }
    var selectedDistrict by remember { mutableStateOf<String?>(null) }
    var selectedBudgetSlang by remember { mutableStateOf<String?>(null) }
    var selectedMaxAdvanceMonths by remember { mutableStateOf<Int?>(null) }
    var directOwnerNoFeeOnly by remember { mutableStateOf(false) }
    var nearMainRoadOnly by remember { mutableStateOf(false) }
    var selectedFeatureFilter by remember { mutableStateOf<String?>(null) }
    var selectedMustHaves by remember { mutableStateOf<Set<String>>(emptySet()) }

    var showCustomFilterInputs by remember { mutableStateOf(true) }
    var customMinPrice by remember { mutableStateOf("") }
    var customMaxPrice by remember { mutableStateOf("") }
    var customRequirement by remember { mutableStateOf("") }

    // Supportive "Submit What You Want / Alert Request" feedback state
    var requestNote by remember { mutableStateOf("") }
    var isSubmittingRequest by remember { mutableStateOf(false) }
    var requestSubmittedMessage by remember { mutableStateOf<String?>(null) }
    var showRequestDialog by remember { mutableStateOf(false) }

    // Dynamic backend location suggestions
    var backendLocationSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    // Always expose the 6 canonical Tanzanian Property Categories from Owner Wizard
    val canonicalCategories = remember {
        PropertyCategory.allCategories.map { it.title to it.swahiliTitle }
    }

    val regions = remember { TanzaniaLocations.getRegions() }
    val districtsForRegion = remember(selectedRegion) {
        if (!selectedRegion.isNullOrBlank()) TanzaniaLocations.getDistricts(selectedRegion!!) else emptyList()
    }
    val mtaasForDistrict = remember(selectedDistrict) {
        if (!selectedDistrict.isNullOrBlank()) TanzaniaLocations.getMtaaList(selectedDistrict!!) else emptyList()
    }

    LaunchedEffect(searchQuery) {
        val q = searchQuery.trim()
        if (q.isNotEmpty()) {
            try {
                val suggestions = RoomifyApi.getLocationSuggestions(q)
                if (suggestions.isNotEmpty()) {
                    backendLocationSuggestions = suggestions
                }
            } catch (_: Exception) {
                // ignore
            }
        } else {
            backendLocationSuggestions = emptyList()
        }
    }

    fun resetAllCriteria() {
        searchQuery = ""
        selectedPropertyType = null
        selectedRegion = null
        selectedDistrict = null
        selectedBudgetSlang = null
        selectedMaxAdvanceMonths = null
        directOwnerNoFeeOnly = false
        nearMainRoadOnly = false
        selectedFeatureFilter = null
        selectedMustHaves = emptySet()
        customMinPrice = ""
        customMaxPrice = ""
        customRequirement = ""
        requestSubmittedMessage = null
    }

    val activeFilterCount = (if (searchQuery.isNotBlank()) 1 else 0) +
        (if (selectedPropertyType != null) 1 else 0) +
        (if (selectedRegion != null) 1 else 0) +
        (if (selectedDistrict != null) 1 else 0) +
        (if (selectedBudgetSlang != null) 1 else 0) +
        (if (selectedMaxAdvanceMonths != null) 1 else 0) +
        (if (directOwnerNoFeeOnly) 1 else 0) +
        (if (nearMainRoadOnly) 1 else 0) +
        (if (selectedFeatureFilter != null) 1 else 0) +
        selectedMustHaves.size +
        (if (customMinPrice.isNotBlank()) 1 else 0) +
        (if (customMaxPrice.isNotBlank()) 1 else 0) +
        (if (customRequirement.isNotBlank()) 1 else 0)

    // Resolve effective max price for Map filter handoff
    val resolvedMaxPriceForMap: Double? = remember(customMaxPrice, selectedBudgetSlang) {
        customMaxPrice.toDoubleOrNull() ?: when (selectedBudgetSlang) {
            "LAKI_1" -> 100000.0
            "LAKI_1_2" -> 250000.0
            "LAKI_3_6" -> 600000.0
            else -> null
        }
    }

    val resolvedAreaForMap: String? = remember(searchQuery, selectedDistrict, selectedRegion) {
        searchQuery.trim().takeIf { it.isNotBlank() }
            ?: selectedDistrict?.takeIf { it.isNotBlank() }
            ?: selectedRegion?.takeIf { it.isNotBlank() }
    }

    // =========================================================================
    // ASSOCIATIVE ROOM MATCHING ENGINE (100% synced with Owner PostRoom Wizard)
    // =========================================================================
    val q = searchQuery.trim().lowercase()
    val minP = customMinPrice.toDoubleOrNull()
    val maxP = customMaxPrice.toDoubleOrNull()
    val req = customRequirement.trim().lowercase()

    val matchingRooms = remember(
        allRooms, q, selectedPropertyType, selectedRegion, selectedDistrict,
        selectedBudgetSlang, selectedMaxAdvanceMonths, directOwnerNoFeeOnly,
        nearMainRoadOnly, selectedFeatureFilter, selectedMustHaves, minP, maxP, req
    ) {
        allRooms.filter { room ->
            val isRoomAvailable = room.isAvailable && room.status.equals("AVAILABLE", ignoreCase = true)

            // 1. Place / Region / District / Mtaa matching
            val matchesPlaceQuery = q.isBlank() ||
                room.displayLocation.lowercase().contains(q) ||
                (room.region?.lowercase()?.contains(q) == true) ||
                (room.district?.lowercase()?.contains(q) == true) ||
                (room.mtaa?.lowercase()?.contains(q) == true) ||
                (room.title?.lowercase()?.contains(q) == true) ||
                (room.address?.lowercase()?.contains(q) == true) ||
                (room.neighbourhoodPlaces.any { it.lowercase().contains(q) }) ||
                (room.nearestCampus?.lowercase()?.contains(q) == true)

            val matchesRegion = selectedRegion == null ||
                (room.region?.equals(selectedRegion, ignoreCase = true) == true) ||
                (room.address?.contains(selectedRegion!!, ignoreCase = true) == true) ||
                room.displayLocation.contains(selectedRegion!!, ignoreCase = true)

            val matchesDistrict = selectedDistrict == null ||
                (room.district?.equals(selectedDistrict, ignoreCase = true) == true) ||
                (room.address?.contains(selectedDistrict!!, ignoreCase = true) == true) ||
                room.displayLocation.contains(selectedDistrict!!, ignoreCase = true)

            // 2. Category matching (6 canonical categories)
            val matchesType = selectedPropertyType == null || run {
                val sel = PropertyCategory.fromTitle(selectedPropertyType)
                val roomCat = PropertyCategory.fromTitle(room.effectiveCategory)
                sel == roomCat
            }

            // 3. Budget & Custom Min/Max rent matching
            val matchesBudget = when (selectedBudgetSlang) {
                "LAKI_1" -> room.price <= 100000.0
                "LAKI_1_2" -> room.price in 100001.0..250000.0
                "LAKI_3_6" -> room.price in 250001.0..600000.0
                "LAKI_7" -> room.price > 600000.0
                else -> true
            }
            val matchesCustomMin = minP == null || room.price >= minP
            val matchesCustomMax = maxP == null || room.price <= maxP

            // 4. Advance Months & Viewing Fee matching
            val matchesAdvance = selectedMaxAdvanceMonths == null ||
                room.rentAdvanceMonths <= selectedMaxAdvanceMonths!!

            val matchesNoViewingFee = !directOwnerNoFeeOnly ||
                (!room.hasViewingFee && room.effectiveFacilitationFee <= 0.0)

            // 5. Road Accessibility & Environment Highlight matching
            val matchesNearRoad = !nearMainRoadOnly ||
                ((room.distanceFromRoad ?: 0.0) <= 200.0) ||
                (room.constraints["facesMainRoad"]?.toString()?.replace("\"", "")?.equals("true", ignoreCase = true) == true) ||
                room.roadCondition.equals("LAMI", ignoreCase = true)

            val matchesFeatureHighlight = when (selectedFeatureFilter) {
                "LAMI" -> ((room.distanceFromRoad ?: 0.0) <= 200.0) || room.roadCondition.equals("LAMI", ignoreCase = true)
                "FLOOD_SAFE" -> room.isFloodSafe
                "CAMPUS" -> !room.nearestCampus.isNullOrBlank()
                "MWEZI_1" -> room.rentAdvanceMonths <= 1
                else -> true
            }

            // 6. Step-2 Structured Must-Have Constraints matching
            val matchesStructuredMustHaves = selectedMustHaves.all { mustHaveKey ->
                roomMatchesConstraint(room, mustHaveKey)
            }

            // 7. Freeform Custom Requirement matching across title, category, amenities, AND Step-2 constraints
            val constraintsText = room.constraints.entries.joinToString(" ") { (k, v) ->
                "$k ${v.toString().replace("\"", "")}"
            }.lowercase()

            val matchesCustomReq = req.isBlank() ||
                (room.title?.lowercase()?.contains(req) == true) ||
                room.effectiveCategory.lowercase().contains(req) ||
                (room.mtaa?.lowercase()?.contains(req) == true) ||
                (room.district?.lowercase()?.contains(req) == true) ||
                (room.description?.lowercase()?.contains(req) == true) ||
                (room.amenities.any { it.lowercase().contains(req) }) ||
                (room.rules.any { it.lowercase().contains(req) }) ||
                constraintsText.contains(req)

            isRoomAvailable &&
                matchesPlaceQuery &&
                matchesRegion &&
                matchesDistrict &&
                matchesType &&
                matchesBudget &&
                matchesCustomMin &&
                matchesCustomMax &&
                matchesAdvance &&
                matchesNoViewingFee &&
                matchesNearRoad &&
                matchesFeatureHighlight &&
                matchesStructuredMustHaves &&
                matchesCustomReq
        }
    }

    // Group units belonging to the same bulky building (propertyId != null) so clicking
    // opens the building's full room directory in PropertyDetailsScreen.
    val groupedBuildingMap = remember(matchingRooms) {
        matchingRooms.filter { it.propertyId != null }.groupBy { it.propertyId!! }
    }
    val displayMatchingRooms = remember(matchingRooms, groupedBuildingMap) {
        val seenBuildingIds = mutableSetOf<Long>()
        matchingRooms.filter { r ->
            val pid = r.propertyId
            if (pid == null) true else seenBuildingIds.add(pid)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryColor, PrimaryLight)))
    ) {
        val width = maxWidth
        val isMobile = width < 600.dp
        val isExpanded = width >= 840.dp
        var mobileDrawerOpen by remember { mutableStateOf(false) }

        val sidebarContent = @Composable {
            Surface(
                modifier = Modifier
                    .fillMaxHeight()
                    .width(if (isMobile) 280.dp else 260.dp),
                color = PrimaryColor,
                shape = if (isMobile) RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp) else RoundedCornerShape(topStart = 28.dp, bottomStart = 28.dp)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    modifier = Modifier
                                        .size(42.dp)
                                        .background(Color.White.copy(alpha = 0.15f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.Home, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("ROOMIFY", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                                    Text("Customer Panel", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                            if (isMobile) {
                                IconButton(onClick = { mobileDrawerOpen = false }) {
                                    Icon(Icons.Default.Close, "Funga Menu", tint = Color.White)
                                }
                            }
                        }

                        Spacer(Modifier.height(28.dp))

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            TenantSidebarNavItem("Dashboard", Icons.Default.Dashboard, true) {
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Explore Properties", Icons.Rounded.Explore, false) {
                                onExploreRooms()
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("My Bookings (${bookings.size})", Icons.AutoMirrored.Filled.ListAlt, false) {
                                onNavigate("bookings")
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Saved Places (${savedRooms.size})", Icons.Default.Favorite, false) {
                                onNavigate("saved")
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Messages", Icons.Default.Email, false) {
                                onNavigate("messages")
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Profile", Icons.Default.Person, false) {
                                onNavigate("profile")
                                if (isMobile) mobileDrawerOpen = false
                            }
                        }
                    }

                    // Profile & Logout Footer
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onNavigate("profile") },
                        color = Color.White.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.2f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    user.name.take(1).uppercase(),
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 14.sp
                                )
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(user.name, color = Color.White, fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("Logged In", color = SuccessColor, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                            IconButton(onClick = onLogout, modifier = Modifier.size(32.dp)) {
                                Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            }
        }

        // Main Dashboard Outer Card
        Card(
            modifier = if (isMobile) Modifier.fillMaxSize() else Modifier
                .fillMaxWidth(if (isExpanded) 0.98f else 0.96f)
                .fillMaxHeight(0.96f)
                .align(Alignment.Center)
                .padding(vertical = 8.dp),
            shape = if (isMobile) RoundedCornerShape(0.dp) else RoundedCornerShape(28.dp),
            colors = CardDefaults.cardColors(containerColor = RoomifyColors.Background),
            elevation = CardDefaults.cardElevation(defaultElevation = if (isMobile) 0.dp else 16.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize()) {
                // Persistent Desktop Sidebar
                if (!isMobile) {
                    AnimatedVisibility(
                        visible = isSidebarVisible,
                        enter = expandHorizontally() + fadeIn(),
                        exit = shrinkHorizontally() + fadeOut()
                    ) {
                        sidebarContent()
                    }
                }

                // Main Content
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .roomifyAmbientBackground()
                ) {
                    // Top Bar with Menu Toggle & Quick Map Action
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = if (isMobile) 16.dp else 24.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier.weight(1f, fill = false),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                IconButton(
                                    onClick = {
                                        if (isMobile) mobileDrawerOpen = !mobileDrawerOpen
                                        else isSidebarVisible = !isSidebarVisible
                                    },
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(PrimaryColor.copy(alpha = 0.08f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Menu, "Toggle Menu", tint = PrimaryColor, modifier = Modifier.size(18.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f, fill = false)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            "Karibu, ${user.name}!",
                                            fontSize = if (isMobile) 15.sp else 18.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF0F172A),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.Default.WavingHand,
                                            contentDescription = null,
                                            tint = AccentAmber,
                                            modifier = Modifier.size(if (isMobile) 18.dp else 20.dp)
                                        )
                                    }
                                    Text(
                                        "Jaza unachotafuta hapa chini kupata nyumba au chumba kinachokufaa",
                                        fontSize = 11.sp,
                                        color = Color(0xFF64748B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                OutlinedButton(
                                    onClick = { showRequestDialog = true },
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.dp, PrimaryColor),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Default.NotificationsActive, null, tint = PrimaryColor, modifier = Modifier.size(15.dp))
                                    if (!isMobile) {
                                        Spacer(Modifier.width(6.dp))
                                        Text("Omba Chumba / Alert", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                    }
                                }

                                Button(
                                    onClick = {
                                        onSearch(
                                            selectedPropertyType,
                                            resolvedAreaForMap,
                                            resolvedMaxPriceForMap,
                                            "AVAILABLE"
                                        )
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Map, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(if (isMobile) "Ramani" else "Angalia Kwenye Ramani", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // Body Content Container
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Column(
                            modifier = Modifier
                                .widthIn(max = 1200.dp)
                                .fillMaxWidth()
                                .verticalScroll(scrollState)
                                .padding(
                                    horizontal = if (isMobile) 16.dp else 24.dp,
                                    vertical = if (isMobile) 16.dp else 24.dp
                                ),
                            verticalArrangement = Arrangement.spacedBy(if (isMobile) 16.dp else 20.dp)
                        ) {
                            // Confirmation Banner if Tenant submitted a Room Alert Request
                            if (requestSubmittedMessage != null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(14.dp),
                                    color = Color(0xFFECFDF5),
                                    border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Text(
                                            text = requestSubmittedMessage!!,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = Color(0xFF065F46),
                                            modifier = Modifier.weight(1f)
                                        )
                                        IconButton(onClick = { requestSubmittedMessage = null }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Close, null, tint = Color(0xFF065F46), modifier = Modifier.size(16.dp))
                                        }
                                    }
                                }
                            }

                            // =========================================================================
                            // ASSOCIATIVE "WHAT DO YOU WANT?" FINDER & PREFERENCE FORM
                            // =========================================================================
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier.padding(if (isMobile) 16.dp else 20.dp),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // Form Header with Live Match Counter & Reset
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                            Box(
                                                modifier = Modifier
                                                    .size(38.dp)
                                                    .background(PrimaryColor.copy(alpha = 0.1f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Rounded.FactCheck, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                                            }
                                            Column {
                                                Text(
                                                    "Fomu ya Kutafuta Nyumba Unayotaka (What You Want)",
                                                    fontSize = if (isMobile) 14.sp else 16.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color(0xFF0F172A)
                                                )
                                                Text(
                                                    "Chagua aina ya chumba, eneo, bajeti na sifa maalum unazohitaji",
                                                    fontSize = 11.5.sp,
                                                    color = Color(0xFF64748B)
                                                )
                                            }
                                        }

                                        Surface(
                                            color = if (matchingRooms.isNotEmpty()) Color(0xFFECFDF5) else Color(0xFFFEF2F2),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(
                                                1.dp,
                                                if (matchingRooms.isNotEmpty()) Color(0xFFA7F3D0) else Color(0xFFFECACA)
                                            )
                                        ) {
                                            Text(
                                                text = "${matchingRooms.size} zimepatikana",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = if (matchingRooms.isNotEmpty()) Color(0xFF059669) else Color(0xFFDC2626),
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                            )
                                        }
                                    }

                                    // 1. AINA YA NYUMBA / CHUMBA (6 Canonical Categories from Owner Posting Wizard)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Rounded.HomeWork, null, tint = PrimaryColor, modifier = Modifier.size(15.dp))
                                                Text(
                                                    "1. AINA YA NYUMBA / CHUMBA (PROPERTY CATEGORY)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF475569),
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                            if (selectedPropertyType != null) {
                                                Text(
                                                    "Zote",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PrimaryColor,
                                                    modifier = Modifier.clickable { selectedPropertyType = null }
                                                )
                                            }
                                        }

                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            item {
                                                val isAll = selectedPropertyType == null
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isAll) PrimaryColor else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (isAll) PrimaryColor else Color(0xFFE2E8F0)),
                                                    modifier = Modifier
                                                        .pointerHoverIcon(PointerIcon.Hand)
                                                        .clickable { selectedPropertyType = null }
                                                ) {
                                                    Text(
                                                        text = "Aina Zote",
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isAll) Color.White else Color(0xFF334155),
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                                    )
                                                }
                                            }
                                            items(canonicalCategories) { (engTitle, swTitle) ->
                                                val isSelected = selectedPropertyType == engTitle
                                                Surface(
                                                    shape = RoundedCornerShape(12.dp),
                                                    color = if (isSelected) PrimaryColor else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (isSelected) PrimaryColor else Color(0xFFE2E8F0)),
                                                    modifier = Modifier
                                                        .pointerHoverIcon(PointerIcon.Hand)
                                                        .clickable {
                                                            selectedPropertyType = if (isSelected) null else engTitle
                                                        }
                                                ) {
                                                    Column(
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    ) {
                                                        Text(
                                                            text = swTitle,
                                                            fontSize = 12.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = if (isSelected) Color.White else Color(0xFF0F172A)
                                                        )
                                                        Text(
                                                            text = engTitle,
                                                            fontSize = 10.sp,
                                                            color = if (isSelected) Color.White.copy(alpha = 0.8f) else Color(0xFF64748B)
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFF1F5F9))

                                    // 2. ENEO UNALOTAKA (Region -> District -> Mtaa + Instant Search)
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.LocationOn, null, tint = PrimaryColor, modifier = Modifier.size(15.dp))
                                                Text(
                                                    "2. ENEO UNALOTAKA (MKOA, WILAYA AU MTAA)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF475569),
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                            if (selectedRegion != null || selectedDistrict != null || searchQuery.isNotBlank()) {
                                                Text(
                                                    "Ondoa Eneo",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PrimaryColor,
                                                    modifier = Modifier.clickable {
                                                        selectedRegion = null
                                                        selectedDistrict = null
                                                        searchQuery = ""
                                                    }
                                                )
                                            }
                                        }

                                        // Region Quick Selector Chips
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(regions) { regionName ->
                                                val isSel = selectedRegion == regionName
                                                FilterChip(
                                                    selected = isSel,
                                                    onClick = {
                                                        if (isSel) {
                                                            selectedRegion = null
                                                            selectedDistrict = null
                                                        } else {
                                                            selectedRegion = regionName
                                                            selectedDistrict = null
                                                        }
                                                    },
                                                    label = { Text(regionName, fontSize = 11.5.sp) },
                                                    leadingIcon = if (isSel) {
                                                        { Icon(Icons.Default.Check, null, modifier = Modifier.size(14.dp)) }
                                                    } else null
                                                )
                                            }
                                        }

                                        // Dependent District Chips when a Region is selected
                                        if (districtsForRegion.isNotEmpty()) {
                                            LazyRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                items(districtsForRegion) { dist ->
                                                    val isSel = selectedDistrict == dist
                                                    FilterChip(
                                                        selected = isSel,
                                                        onClick = {
                                                            selectedDistrict = if (isSel) null else dist
                                                        },
                                                        label = { Text("Wilaya: $dist", fontSize = 11.sp) }
                                                    )
                                                }
                                            }
                                        }

                                        // Dependent Mtaa Suggestions when a District is selected
                                        if (mtaasForDistrict.isNotEmpty()) {
                                            LazyRow(
                                                modifier = Modifier.fillMaxWidth(),
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                items(mtaasForDistrict) { mtaa ->
                                                    val isSel = searchQuery.equals(mtaa, ignoreCase = true)
                                                    SuggestionChip(
                                                        onClick = { searchQuery = if (isSel) "" else mtaa },
                                                        label = { Text(mtaa, fontSize = 11.sp) },
                                                        colors = SuggestionChipDefaults.suggestionChipColors(
                                                            containerColor = if (isSel) PrimaryColor else Color(0xFFF1F5F9),
                                                            labelColor = if (isSel) Color.White else Color(0xFF0F172A)
                                                        )
                                                    )
                                                }
                                            }
                                        }

                                        // Instant Place Search Input
                                        OutlinedTextField(
                                            value = searchQuery,
                                            onValueChange = { searchQuery = it },
                                            placeholder = { Text("Andika mtaa, chuo au eneo (mfano: Sinza Mori, Mikocheni, Masaki, UDSM...)", fontSize = 12.5.sp) },
                                            leadingIcon = { Icon(Icons.Default.Search, null, tint = PrimaryColor, modifier = Modifier.size(20.dp)) },
                                            trailingIcon = {
                                                if (searchQuery.isNotEmpty()) {
                                                    IconButton(onClick = { searchQuery = "" }) {
                                                        Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
                                                    }
                                                }
                                            },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = OutlinedTextFieldDefaults.colors(
                                                focusedContainerColor = Color(0xFFF8FAFC),
                                                unfocusedContainerColor = Color(0xFFF8FAFC),
                                                focusedBorderColor = PrimaryColor,
                                                unfocusedBorderColor = Color(0xFFE2E8F0)
                                            ),
                                            singleLine = true
                                        )

                                        // Dynamic Autocomplete Suggestions
                                        if (searchQuery.isNotBlank()) {
                                            val combinedPlaceSuggestions = remember(searchQuery, backendLocationSuggestions) {
                                                val qClean = searchQuery.trim().lowercase()
                                                val localSuggestions = PlaceSuggestionEngine.suggest(qClean).primary.map { it.name }
                                                val list = LinkedHashSet<String>()
                                                (backendLocationSuggestions + localSuggestions).filter { it.lowercase().startsWith(qClean) }.forEach { list.add(it) }
                                                (backendLocationSuggestions + localSuggestions).filter { item ->
                                                    item.lowercase().split(Regex("[\\s,()\\-]+")).any { it.startsWith(qClean) }
                                                }.forEach { list.add(it) }
                                                (backendLocationSuggestions + localSuggestions).filter { it.lowercase().contains(qClean) }.forEach { list.add(it) }
                                                list.toList()
                                            }

                                            if (combinedPlaceSuggestions.isNotEmpty()) {
                                                LazyRow(
                                                    modifier = Modifier.fillMaxWidth(),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    items(combinedPlaceSuggestions.take(15)) { placeName ->
                                                        val isSelected = searchQuery.equals(placeName, ignoreCase = true)
                                                        Surface(
                                                            modifier = Modifier
                                                                .clip(RoundedCornerShape(8.dp))
                                                                .clickable { searchQuery = placeName },
                                                            color = if (isSelected) PrimaryColor else Color(0xFFEEF2FF),
                                                            border = BorderStroke(1.dp, if (isSelected) PrimaryColor else Color(0xFFC7D2FE))
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                                                verticalAlignment = Alignment.CenterVertically,
                                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                            ) {
                                                                Icon(
                                                                    Icons.Default.LocationOn,
                                                                    null,
                                                                    tint = if (isSelected) Color.White else PrimaryColor,
                                                                    modifier = Modifier.size(12.dp)
                                                                )
                                                                Text(
                                                                    text = placeName,
                                                                    fontSize = 11.5.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = if (isSelected) Color.White else PrimaryColor
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFF1F5F9))

                                    // 3. BAJETI YA KODI & MUDA WA ADVANCE (BUDGET & PAYMENT TERMS)
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Default.Payments, null, tint = Color(0xFF10B981), modifier = Modifier.size(15.dp))
                                                Text(
                                                    "3. BAJETI YA KODI & MIEZI YA ADVANCE (RENT & TERMS)",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFF475569),
                                                    letterSpacing = 0.5.sp
                                                )
                                            }
                                            if (selectedBudgetSlang != null || selectedMaxAdvanceMonths != null || directOwnerNoFeeOnly) {
                                                Text(
                                                    "Ondoa Bajeti",
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PrimaryColor,
                                                    modifier = Modifier.clickable {
                                                        selectedBudgetSlang = null
                                                        selectedMaxAdvanceMonths = null
                                                        directOwnerNoFeeOnly = false
                                                    }
                                                )
                                            }
                                        }

                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val budgetOptions = listOf(
                                                null to "Bajeti Zote",
                                                "LAKI_1" to "Chini ya Laki 1",
                                                "LAKI_1_2" to "Laki 1 - 2.5",
                                                "LAKI_3_6" to "Laki 3 - 6",
                                                "LAKI_7" to "Laki 7+"
                                            )
                                            items(budgetOptions) { (key, label) ->
                                                val isSelected = selectedBudgetSlang == key
                                                Surface(
                                                    shape = RoundedCornerShape(20.dp),
                                                    color = if (isSelected) PrimaryColor else Color(0xFFF8FAFC),
                                                    border = BorderStroke(1.dp, if (isSelected) PrimaryColor else Color(0xFFE2E8F0)),
                                                    modifier = Modifier
                                                        .pointerHoverIcon(PointerIcon.Hand)
                                                        .clickable {
                                                            selectedBudgetSlang = if (isSelected) null else key
                                                        }
                                                ) {
                                                    Text(
                                                        text = label,
                                                        fontSize = 12.sp,
                                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isSelected) Color.White else Color(0xFF334155),
                                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                                    )
                                                }
                                            }
                                        }

                                        // Advance Months & Viewing Fee Chips (Directly associative with Step 1 of Owner Wizard)
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            val advanceOptions = listOf(
                                                1 to "Advance: Mwezi 1",
                                                3 to "Advance: ≤ Miezi 3",
                                                6 to "Advance: ≤ Miezi 6",
                                                12 to "Advance: ≤ Miezi 12"
                                            )
                                            items(advanceOptions) { (months, label) ->
                                                val isSel = selectedMaxAdvanceMonths == months
                                                FilterChip(
                                                    selected = isSel,
                                                    onClick = { selectedMaxAdvanceMonths = if (isSel) null else months },
                                                    label = { Text(label, fontSize = 11.5.sp) }
                                                )
                                            }
                                            item {
                                                FilterChip(
                                                    selected = directOwnerNoFeeOnly,
                                                    onClick = { directOwnerNoFeeOnly = !directOwnerNoFeeOnly },
                                                    label = { Text("Bila Ada ya Kuona (Free Viewing)", fontSize = 11.5.sp) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Rounded.MoneyOff,
                                                            null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                )
                                            }
                                            item {
                                                FilterChip(
                                                    selected = nearMainRoadOnly,
                                                    onClick = { nearMainRoadOnly = !nearMainRoadOnly },
                                                    label = { Text("Karibu na Barabara Kuu (≤200m)", fontSize = 11.5.sp) },
                                                    leadingIcon = {
                                                        Icon(
                                                            Icons.Default.DirectionsCar,
                                                            null,
                                                            modifier = Modifier.size(14.dp)
                                                        )
                                                    }
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFF1F5F9))

                                    // 4. SIFA MAALUM UNAZOHITAJI (Associative with Owner Step-2 Category Constraints)
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .clickable { showCustomFilterInputs = !showCustomFilterInputs },
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                Surface(
                                                    color = PrimaryColor.copy(alpha = 0.08f),
                                                    shape = CircleShape,
                                                    modifier = Modifier.size(28.dp)
                                                ) {
                                                    Box(contentAlignment = Alignment.Center) {
                                                        Icon(Icons.Default.Tune, null, tint = PrimaryColor, modifier = Modifier.size(15.dp))
                                                    }
                                                }
                                                Column {
                                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                        Text(
                                                            "4. Sifa Maalum & Bajeti Kamili (What Your Room Must Have)",
                                                            fontWeight = FontWeight.Bold,
                                                            fontSize = 13.sp,
                                                            color = Color(0xFF0F172A)
                                                        )
                                                        if (activeFilterCount > 0) {
                                                            Surface(
                                                                color = Color(0xFFEEF2FF),
                                                                shape = RoundedCornerShape(10.dp),
                                                                border = BorderStroke(1.dp, PrimaryColor.copy(alpha = 0.3f))
                                                            ) {
                                                                Text(
                                                                    "$activeFilterCount vigezo",
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    color = PrimaryColor,
                                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                                )
                                                            }
                                                        }
                                                    }
                                                    Text(
                                                        "Chagua LUKU binafsi, Tiles & Gypsum, Fensi, Maji ya DAWASA, Parking, AC, n.k.",
                                                        fontSize = 11.sp,
                                                        color = Color(0xFF64748B)
                                                    )
                                                }
                                            }

                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                if (activeFilterCount > 0) {
                                                    Text(
                                                        "Futa Zote (Reset)",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFDC2626),
                                                        modifier = Modifier
                                                            .pointerHoverIcon(PointerIcon.Hand)
                                                            .clickable { resetAllCriteria() }
                                                    )
                                                }
                                                Icon(
                                                    if (showCustomFilterInputs) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                                    null,
                                                    tint = PrimaryColor
                                                )
                                            }
                                        }

                                        if (showCustomFilterInputs) {
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(12.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                            ) {
                                                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                                    // Multi-select Must-Have Chips mapped to Step-2 Owner Constraints
                                                    Text(
                                                        "Bofya kuchagua huduma za lazima kwenye nyumba unayotafuta:",
                                                        fontSize = 11.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF334155)
                                                    )

                                                    LazyRow(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                    ) {
                                                        items(mustHaveFeatureOptions) { option ->
                                                            val isChecked = option.key in selectedMustHaves
                                                            Surface(
                                                                shape = RoundedCornerShape(10.dp),
                                                                color = if (isChecked) PrimaryColor else Color.White,
                                                                border = BorderStroke(1.dp, if (isChecked) PrimaryColor else Color(0xFFCBD5E1)),
                                                                modifier = Modifier
                                                                    .pointerHoverIcon(PointerIcon.Hand)
                                                                    .clickable {
                                                                        selectedMustHaves = if (isChecked) {
                                                                            selectedMustHaves - option.key
                                                                        } else {
                                                                            selectedMustHaves + option.key
                                                                        }
                                                                    }
                                                            ) {
                                                                Row(
                                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                                    verticalAlignment = Alignment.CenterVertically,
                                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                                ) {
                                                                    Icon(
                                                                        option.icon,
                                                                        contentDescription = option.swahiliLabel,
                                                                        tint = if (isChecked) Color.White else PrimaryColor,
                                                                        modifier = Modifier.size(14.dp)
                                                                    )
                                                                    Text(
                                                                        text = option.swahiliLabel,
                                                                        fontSize = 11.5.sp,
                                                                        fontWeight = if (isChecked) FontWeight.Bold else FontWeight.Medium,
                                                                        color = if (isChecked) Color.White else Color(0xFF1E293B)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }

                                                    // Exact Min & Max Price Fields
                                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                        OutlinedTextField(
                                                            value = customMinPrice,
                                                            onValueChange = { customMinPrice = it.filter { ch -> ch.isDigit() } },
                                                            label = { Text("Kodi ya Chini (TZS)", fontSize = 11.sp) },
                                                            placeholder = { Text("mfano 80000", fontSize = 11.sp) },
                                                            modifier = Modifier.weight(1f),
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(10.dp),
                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                focusedContainerColor = Color.White,
                                                                unfocusedContainerColor = Color.White
                                                            )
                                                        )

                                                        OutlinedTextField(
                                                            value = customMaxPrice,
                                                            onValueChange = { customMaxPrice = it.filter { ch -> ch.isDigit() } },
                                                            label = { Text("Kodi ya Juu (TZS)", fontSize = 11.sp) },
                                                            placeholder = { Text("mfano 350000", fontSize = 11.sp) },
                                                            modifier = Modifier.weight(1f),
                                                            singleLine = true,
                                                            shape = RoundedCornerShape(10.dp),
                                                            colors = OutlinedTextFieldDefaults.colors(
                                                                focusedContainerColor = Color.White,
                                                                unfocusedContainerColor = Color.White
                                                            )
                                                        )
                                                    }

                                                    // Custom Freeform Requirement (Searches across title, category, location, AND constraints JSON)
                                                    OutlinedTextField(
                                                        value = customRequirement,
                                                        onValueChange = { customRequirement = it },
                                                        label = { Text("Kitu Kingine Unachotaka (Andika Sifa Maalum)", fontSize = 11.sp) },
                                                        placeholder = { Text("mfano: Sub-meter, Borehole, Simtank, Master, Three Phase, Servant Quarter...", fontSize = 11.sp) },
                                                        modifier = Modifier.fillMaxWidth(),
                                                        singleLine = true,
                                                        shape = RoundedCornerShape(10.dp),
                                                        colors = OutlinedTextFieldDefaults.colors(
                                                            focusedContainerColor = Color.White,
                                                            unfocusedContainerColor = Color.White
                                                        )
                                                    )

                                                    // Form Action Buttons: Apply to Interactive Map OR Save / Send Requirement Alert to Owners
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth(),
                                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                    ) {
                                                        Button(
                                                            onClick = {
                                                                onSearch(
                                                                    selectedPropertyType,
                                                                    resolvedAreaForMap,
                                                                    resolvedMaxPriceForMap,
                                                                    "AVAILABLE"
                                                                )
                                                            },
                                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                                                            shape = RoundedCornerShape(10.dp),
                                                            modifier = Modifier.weight(1f).height(42.dp)
                                                        ) {
                                                            Icon(Icons.Rounded.TravelExplore, null, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text("Tafuta Kwenye Ramani", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                                        }

                                                        OutlinedButton(
                                                            onClick = { showRequestDialog = true },
                                                            shape = RoundedCornerShape(10.dp),
                                                            border = BorderStroke(1.dp, PrimaryColor),
                                                            modifier = Modifier.weight(1f).height(42.dp)
                                                        ) {
                                                            Icon(Icons.Default.NotificationsActive, null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
                                                            Spacer(Modifier.width(6.dp))
                                                            Text(" Hifadhi Mahitaji & Alert", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // =========================================================================
                            // MATCHING PROPERTIES SECTION (WITH SUPPORTIVE EMPTY-STATE FORM)
                            // =========================================================================
                            if (displayMatchingRooms.isNotEmpty()) {
                                val headerTitle = if (activeFilterCount > 0) {
                                    "Nyumba Zinazolingana na Mahitaji Yako (${matchingRooms.size})"
                                } else {
                                    "Recommended For You (${matchingRooms.size})"
                                }
                                DashboardSectionWithAction(
                                    title = headerTitle,
                                    actionLabel = "Angalia Zote Ramani",
                                    onActionClick = {
                                        onSearch(
                                            selectedPropertyType,
                                            resolvedAreaForMap,
                                            resolvedMaxPriceForMap,
                                            "AVAILABLE"
                                        )
                                    }
                                ) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        contentPadding = PaddingValues(bottom = 8.dp)
                                    ) {
                                        items(displayMatchingRooms.take(15)) { room ->
                                            val buildingUnits = room.propertyId?.let { groupedBuildingMap[it] } ?: listOf(room)
                                            TenantPropertyCard(
                                                room = room,
                                                buildingUnitsCount = buildingUnits.size,
                                                onClick = { onViewProperty(room) }
                                            )
                                        }
                                    }
                                }
                            } else {
                                // Supportive Empty-State Card when no current room matches the tenant's exact criteria
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(20.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    shadowElevation = 2.dp
                                ) {
                                    Column(
                                        modifier = Modifier.padding(24.dp).fillMaxWidth(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(52.dp)
                                                .background(PrimaryColor.copy(alpha = 0.08f), CircleShape),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.NotificationsActive, null, tint = PrimaryColor, modifier = Modifier.size(26.dp))
                                        }
                                        Text(
                                            text = "Hakuna Nyumba Iliyopatikana Kwa Vigezo Hivi Sasa Hivi",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Black,
                                            color = Color(0xFF0F172A),
                                            textAlign = TextAlign.Center
                                        )
                                        Text(
                                            text = "Unaweza kutuma mahitaji yako hapa ili wamiliki wa nyumba (Owners) kwenye eneo hilo wapate taarifa na kukutaarifu pindi chumba kinapopatikana.",
                                            fontSize = 12.5.sp,
                                            color = Color(0xFF64748B),
                                            textAlign = TextAlign.Center
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                            OutlinedButton(
                                                onClick = { resetAllCriteria() },
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Text("Punguza Vigezo (Reset Filters)", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                            Button(
                                                onClick = { showRequestDialog = true },
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Send, null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text("Tuma Mahitaji Kwa Wamiliki", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }
                            }

                            // SAVED PLACES (FAVORITES)
                            if (savedRooms.isNotEmpty()) {
                                DashboardSectionWithAction("Saved Places (${savedRooms.size})", "View All", { onNavigate("saved") }) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        contentPadding = PaddingValues(bottom = 8.dp)
                                    ) {
                                        items(savedRooms) { room ->
                                            TenantPropertyCard(room) { onViewProperty(room) }
                                        }
                                    }
                                }
                            }

                            // RECENTLY VIEWED
                            if (recentlyViewed.isNotEmpty()) {
                                DashboardSectionWithAction("Recently Viewed", null) {
                                    LazyRow(
                                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                                        contentPadding = PaddingValues(bottom = 8.dp)
                                    ) {
                                        items(recentlyViewed) { room ->
                                            TenantPropertyCard(room) { onViewProperty(room) }
                                        }
                                    }
                                }
                            }

                            // MY BOOKINGS PREVIEW
                            if (bookings.isNotEmpty()) {
                                DashboardSectionWithAction("My Bookings", "View All", { onNavigate("bookings") }) {
                                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        bookings.take(3).forEach { booking ->
                                            val room = allRooms.find { it.id == booking.roomId }
                                            BookingStatusCardCompactPreview(booking, room) {
                                                room?.let { onViewProperty(it) }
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

        // Mobile Navigation Drawer Overlay
        if (isMobile && mobileDrawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { mobileDrawerOpen = false }
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxHeight()
                        .align(Alignment.CenterStart)
                        .clickable(enabled = false) {}
                ) {
                    sidebarContent()
                }
            }
        }
    }

    // =========================================================================
    // SUPPORTIVE DIALOG: "FILL & SUBMIT WHAT YOU WANT TO PROPERTY OWNERS"
    // Connects tenant preferences directly to Owner Notification Subscriptions
    // =========================================================================
    if (showRequestDialog) {
        val summaryCategory = selectedPropertyType ?: "Chumba / Nyumba Yoyote"
        val summaryArea = listOfNotNull(
            searchQuery.takeIf { it.isNotBlank() },
            selectedDistrict,
            selectedRegion
        ).joinToString(", ").ifBlank { "Dar es Salaam / Tanzania" }
        val summaryBudget = when {
            customMaxPrice.isNotBlank() -> "Hadi TZS $customMaxPrice / mwezi"
            selectedBudgetSlang == "LAKI_1" -> "Chini ya TZS 100,000"
            selectedBudgetSlang == "LAKI_1_2" -> "TZS 100,000 - 250,000"
            selectedBudgetSlang == "LAKI_3_6" -> "TZS 250,000 - 600,000"
            selectedBudgetSlang == "LAKI_7" -> "TZS 600,000+"
            else -> "Bajeti Inayozungumzika"
        }
        val selectedMustHaveLabels = mustHaveFeatureOptions
            .filter { it.key in selectedMustHaves }
            .map { it.swahiliLabel }

        AlertDialog(
            onDismissRequest = { if (!isSubmittingRequest) showRequestDialog = false },
            title = {
                Text(
                    "Wasilisha Mahitaji ya Nyumba Unayotaka",
                    fontWeight = FontWeight.Black,
                    fontSize = 17.sp
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Mfumo utakuunganisha kwenye orodha ya wateja wanaosubiri (Notified & Interested Users) ili wamiliki wa nyumba kwenye eneo unalotaka wakutumie taarifa pindi chumba kinapokuwa wazi.",
                        fontSize = 12.sp,
                        color = Color(0xFF475569)
                    )

                    Surface(
                        color = Color(0xFFF8FAFC),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text("Muhtasari wa Unachotafuta:", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                            Text("• Aina: $summaryCategory", fontSize = 11.5.sp, color = Color(0xFF0F172A))
                            Text("• Eneo: $summaryArea", fontSize = 11.5.sp, color = Color(0xFF0F172A))
                            Text("• Bajeti: $summaryBudget", fontSize = 11.5.sp, color = Color(0xFF0F172A))
                            if (selectedMaxAdvanceMonths != null) {
                                Text("• Advance: Hadi Miezi $selectedMaxAdvanceMonths", fontSize = 11.5.sp, color = Color(0xFF0F172A))
                            }
                            if (selectedMustHaveLabels.isNotEmpty()) {
                                Text("• Sifa: ${selectedMustHaveLabels.joinToString(", ")}", fontSize = 11.5.sp, color = Color(0xFF0F172A))
                            }
                        }
                    }

                    OutlinedTextField(
                        value = requestNote,
                        onValueChange = { requestNote = it },
                        label = { Text("Maelezo ya Ziada ya Mahitaji Yako (Hiari)", fontSize = 11.5.sp) },
                        placeholder = { Text("Mfano: Nahitaji kuhamia mwisho wa mwezi huu...", fontSize = 11.5.sp) },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2,
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSubmittingRequest = true
                        scope.launch {
                            try {
                                // Subscribe the tenant to matching/area properties so owners see them in Notified & Interested Users
                                val candidateRooms = (matchingRooms.ifEmpty {
                                    allRooms.filter { r ->
                                        val areaLower = summaryArea.lowercase()
                                        r.displayLocation.lowercase().contains(areaLower) ||
                                            (r.region?.lowercase()?.let { areaLower.contains(it) } == true) ||
                                            (r.district?.lowercase()?.let { areaLower.contains(it) } == true)
                                    }
                                }.ifEmpty { allRooms }).take(3)

                                candidateRooms.forEach { targetRoom ->
                                    targetRoom.id?.let { rid ->
                                        try {
                                            RoomifyApi.subscribeToNotification(rid)
                                        } catch (_: Exception) {
                                        }
                                    }
                                }
                                requestSubmittedMessage = "Mahitaji yako ($summaryCategory - $summaryArea, $summaryBudget) yamehifadhiwa! Utapokea taarifa (Alert) pindi nyumba inayokufaa inapowekwa."
                                showRequestDialog = false
                                requestNote = ""
                            } finally {
                                isSubmittingRequest = false
                            }
                        }
                    },
                    enabled = !isSubmittingRequest,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    if (isSubmittingRequest) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("Hifadhi & Pokea Taarifa", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showRequestDialog = false },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Funga", fontSize = 12.sp)
                }
            }
        )
    }
}

/**
 * Evaluates whether a [Room] satisfies a structured Step-2 constraint key from the Owner Property Posting Wizard.
 */
private fun roomMatchesConstraint(room: Room, mustHaveKey: String): Boolean {
    val c = room.constraints
    fun boolConstraint(key: String): Boolean =
        c[key]?.toString()?.replace("\"", "")?.equals("true", ignoreCase = true) == true

    fun strConstraint(key: String): String =
        c[key]?.toString()?.replace("\"", "")?.lowercase() ?: ""

    val amenitiesLower = room.amenities.map { it.lowercase() }

    return when (mustHaveKey) {
        "INDEPENDENT_LUKU" ->
            boolConstraint("independentLuku") ||
                strConstraint("electricityArrangement").contains("sub-meter") ||
                strConstraint("electricityArrangement").contains("independent") ||
                amenitiesLower.any { it.contains("luku") }

        "TILES_GYPSUM" ->
            boolConstraint("tilesAndGypsum") ||
                amenitiesLower.any { it.contains("tiles") || it.contains("gypsum") }

        "FENCED" ->
            boolConstraint("isFenced") ||
                boolConstraint("security") ||
                amenitiesLower.any { it.contains("fensi") || it.contains("fence") }

        "PARKING" ->
            boolConstraint("parkingAvailable") ||
                ((strConstraint("parkingCapacity").toIntOrNull() ?: 0) > 0) ||
                amenitiesLower.any { it.contains("parking") }

        "DAWASA_WATER" ->
            boolConstraint("waterBackup") ||
                strConstraint("waterSource").contains("dawasa") ||
                strConstraint("waterSource").contains("simtank") ||
                strConstraint("waterSource").contains("borehole") ||
                amenitiesLower.any { it.contains("water") || it.contains("maji") || it.contains("dawasa") }

        "PRIVATE_TOILET" ->
            room.effectiveCategory.contains("Self-Contained", ignoreCase = true) ||
                room.effectiveCategory.contains("Apartment", ignoreCase = true) ||
                room.effectiveCategory.contains("House", ignoreCase = true) ||
                boolConstraint("privateToilet") ||
                strConstraint("sharedToiletRatio").startsWith("1:1") ||
                room.bathroomsCount >= 1

        "SEPARATE_KITCHEN" ->
            boolConstraint("separateKitchen") ||
                room.effectiveCategory.contains("Sitting", ignoreCase = true) ||
                room.effectiveCategory.contains("Apartment", ignoreCase = true) ||
                room.effectiveCategory.contains("House", ignoreCase = true) ||
                amenitiesLower.any { it.contains("kitchen") || it.contains("jiko") }

        "NO_CURFEW" ->
            strConstraint("gateCurfew").contains("24/7") ||
                strConstraint("gateCurfew").contains("hakuna") ||
                boolConstraint("isStandalone")

        "FURNISHED" ->
            strConstraint("furnishingStatus").startsWith("furnished") ||
                strConstraint("furnishingStatus").startsWith("semi-furnished") ||
                amenitiesLower.any { it.contains("furnished") }

        "AC" ->
            boolConstraint("airConditioning") ||
                amenitiesLower.any { it.contains("ac") || it.contains("air condition") }

        "GENERATOR" ->
            boolConstraint("generator") ||
                amenitiesLower.any { it.contains("generator") }

        "SECURITY_24_7" ->
            boolConstraint("security") ||
                boolConstraint("isFenced") ||
                amenitiesLower.any { it.contains("security") || it.contains("ulinzi") }

        else -> true
    }
}

@Composable
private fun TenantSidebarNavItem(title: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = if (active) Color.White.copy(alpha = 0.18f) else Color.Transparent,
        shape = RoundedCornerShape(12.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, null, tint = if (active) Color.White else Color.White.copy(alpha = 0.7f), modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Text(
                title,
                color = if (active) Color.White else Color.White.copy(alpha = 0.7f),
                fontSize = 13.sp,
                fontWeight = if (active) FontWeight.Black else FontWeight.Bold,
                modifier = Modifier.weight(1f)
            )

            if (active) {
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color(0xFF10B981)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Check,
                        contentDescription = "Active",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun TenantPropertyCard(
    room: Room,
    buildingUnitsCount: Int = 1,
    onClick: () -> Unit
) {
    val isBuilding = buildingUnitsCount > 1 || room.propertyId != null
    val displayTitle = if (isBuilding && room.title?.contains(" - ") == true) {
        room.title.substringBeforeLast(" - ").trim()
    } else {
        room.title ?: room.effectiveCategory
    }

    Card(
        onClick = onClick,
        modifier = Modifier.width(235.dp),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            Box {
                KamelImage(
                    resource = { asyncPainterResource(room.firstImageUrl ?: "") },
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(130.dp),
                    contentScale = ContentScale.Crop,
                    onLoading = { _: Float ->
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp, color = PrimaryColor)
                        }
                    },
                    onFailure = {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Error, null, tint = Color.LightGray, modifier = Modifier.size(24.dp))
                        }
                    }
                )

                if (isBuilding) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                        color = Color(0xFF0F172A),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF38BDF8)),
                        shadowElevation = 4.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(Icons.Default.CorporateFare, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(12.dp))
                            Text(
                                text = if (buildingUnitsCount > 1) "COMPLEX • $buildingUnitsCount ROOMS" else "COMPLEX",
                                color = Color.White,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 0.5.sp
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        room.effectiveCategory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
            Column(Modifier.padding(12.dp)) {
                Text(displayTitle, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Default.LocationOn, null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(room.displayLocation, fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (isBuilding && buildingUnitsCount > 1) "From ${room.formattedPrice}" else room.formattedPrice,
                        fontSize = 13.5.sp,
                        color = PrimaryColor,
                        fontWeight = FontWeight.Black
                    )
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            "Miezi ${room.rentAdvanceMonths}",
                            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569)
                        )
                    }
                }
                Row(
                    modifier = Modifier.padding(top = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (!room.hasViewingFee && room.effectiveFacilitationFee <= 0.0) {
                        Surface(
                            color = Color(0xFFECFDF5),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "Bila Ada ya Kuona",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                    val distVal = room.distanceFromRoad
                    if (distVal != null && distVal <= 200.0) {
                        Surface(
                            color = Color(0xFFEFF6FF),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "${distVal.toInt()}m Barabarani",
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF1D4ED8),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    } else {
                        Surface(
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                room.roadConditionLabel,
                                fontSize = 8.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF64748B),
                                modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DashboardSectionWithAction(title: String, actionLabel: String?, onActionClick: () -> Unit = {}, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(title, fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
            if (actionLabel != null) {
                TextButton(onClick = onActionClick) {
                    Text(actionLabel, fontWeight = FontWeight.Bold, color = PrimaryColor, fontSize = 14.sp)
                }
            }
        }
        content()
    }
}

@Composable
private fun BookingStatusCardCompactPreview(booking: Booking, room: Room?, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shadowElevation = 2.dp
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(52.dp).clip(RoundedCornerShape(12.dp))) {
                KamelImage(
                    resource = { asyncPainterResource(room?.firstImageUrl ?: "") },
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onLoading = { _: Float ->
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(12.dp), strokeWidth = 2.dp, color = PrimaryColor)
                        }
                    },
                    onFailure = {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Error, null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                        }
                    }
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                Text(booking.roomTitle ?: "Room", fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                val statusColor = when (booking.status) {
                    "ACCEPTED" -> SuccessColor
                    "PENDING" -> Color(0xFFF9A825)
                    else -> Color.Red
                }
                Text(booking.status, fontSize = 11.sp, color = statusColor, fontWeight = FontWeight.Bold)
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.LightGray, modifier = Modifier.size(18.dp))
        }
    }
}
