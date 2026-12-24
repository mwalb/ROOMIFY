package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.com.model.Furniture
import org.com.model.PromoCampaign
import org.com.model.Shop
import org.com.model.User
import org.com.model.canManageMarketplace
import org.com.model.isFundi
import org.com.network.RoomifyApi
import org.com.ui.components.AIRoomArrangerDialog
import org.com.ui.components.SeasonalPromoBanner
import org.com.ui.components.rememberActiveSeasonalCampaign
import org.com.ui.components.roomifyAmbientBackground

private val BrandNavy = Color(0xFF142170)
private val BrandIndigo = Color(0xFF283593)
private val BrandAmber = Color(0xFFD97706)
private val BorderColor = Color(0xFFE2E8F0)
private val SurfaceLight = Color(0xFFF8FAFC)

enum class MarketSection(val displayName: String, val searchPlaceholder: String) {
    OVERVIEW("Market Overview", "Tafuta kwenye Market..."),
    PRODUCTS("Bidhaa", "Tafuta samani, maua, mapambo..."),
    SHOPS("Maduka & Mafundi", "Tafuta maduka, mafundi, au watoa huduma..."),
    MARKET_MAP("Ramani ya Maduka", "Tafuta kwenye ramani ya maduka..."),
    AI_ARRANGER("AI Panga Chumba", "Tafuta vyumba na mipango..."),
    MY_LISTINGS("Bidhaa Zangu", "Tafuta bidhaa zako...")
}

private data class CategoryChipItem(val name: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FurnitureDashboard(
    furnitures: List<Furniture>,
    shops: List<Shop> = emptyList(),
    rooms: List<org.com.model.Room> = emptyList(),
    currentUser: User? = null,
    onBack: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onViewShop: (Shop) -> Unit = {},
    onEditFurniture: ((Furniture) -> Unit)? = null,
    onDeleteFurniture: ((Furniture) -> Unit)? = null,
    onToggleStatus: ((Furniture) -> Unit)? = null,
    onChatWithFundi: ((Shop) -> Unit)? = null,
    onNavigate: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeSection by remember { mutableStateOf(MarketSection.OVERVIEW) }
    var selectedCategory by remember { mutableStateOf("Zote") }
    var searchQuery by remember { mutableStateOf("") }
    var selectedArea by remember { mutableStateOf("All Areas") }
    var isMobileDrawerOpen by remember { mutableStateOf(false) }

    var itemToEdit by remember { mutableStateOf<Furniture?>(null) }
    var itemToDelete by remember { mutableStateOf<Furniture?>(null) }
    var itemToBoost by remember { mutableStateOf<Furniture?>(null) }

    var showSellerOnboardingDialog by remember { mutableStateOf(false) }
    var sellerProfile by remember { mutableStateOf<Shop?>(null) }

    // Fetch seller profile for current user
    LaunchedEffect(currentUser?.id) {
        if (currentUser != null && currentUser.id > 0) {
            try {
                val res = RoomifyApi.getShopByOwner(currentUser.id)
                if (res.success && res.data != null) {
                    sellerProfile = res.data
                }
            } catch (_: Exception) {}
        }
    }

    val categories = listOf(
        CategoryChipItem("Zote", Icons.Rounded.AutoAwesome),
        CategoryChipItem("Samani", Icons.Rounded.Chair),
        CategoryChipItem("Mapambo", Icons.Rounded.CropOriginal),
        CategoryChipItem("Maua na Mimea", Icons.Rounded.LocalFlorist),
        CategoryChipItem("Taa na Mwanga", Icons.Rounded.Lightbulb),
        CategoryChipItem("Vifaa vya Nyumbani", Icons.Rounded.Countertops),
        CategoryChipItem("Vitanda na Magodoro", Icons.Rounded.Bed),
        CategoryChipItem("Makabati, Meza na Dawati", Icons.Rounded.TableRestaurant),
        CategoryChipItem("Pazia na Mazulia", Icons.Rounded.Curtains),
        CategoryChipItem("Vifaa vya Jikoni", Icons.Rounded.Flatware),
        CategoryChipItem("Vifaa vya Bafuni na Usafi", Icons.Rounded.Bathtub),
        CategoryChipItem("Vifaa vya Umeme vya Ndani", Icons.Rounded.Tv),
        CategoryChipItem("Vifaa vya Ofisi na Fremu", Icons.Rounded.BusinessCenter)
    )

    val availableAreas = remember {
        listOf("All Areas", "Mikocheni", "Sinza", "Kariakoo", "Masaki", "Kinondoni", "Mbezi Beach", "Kijitonyama", "Tabata", "Upanga", "Msasani", "Dodoma", "Arusha", "Mwanza")
    }

    fun handlePostProductClick() {
        when {
            currentUser?.isFundi() == true -> onNavigate("fundi_dashboard")
            currentUser?.canManageMarketplace() == true -> onNavigate("seller_dashboard")
        }
    }

    val isOfficialFundi = currentUser?.isFundi() == true
    val isOfficialSeller = currentUser?.canManageMarketplace() == true
    val sellerListingCount = remember(furnitures, currentUser, sellerProfile) {
        if (currentUser == null) 0
        else furnitures.count {
            it.postedBy == currentUser.id || (sellerProfile?.id != null && it.shopId == sellerProfile?.id)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
    ) {
        val width = maxWidth
        val isMobile = width < 600.dp
        val isExpanded = width >= 840.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Sidebar Navigation (Desktop / Tablet)
            if (!isMobile) {
                Surface(
                    modifier = Modifier
                        .width(if (isExpanded) 260.dp else 220.dp)
                        .fillMaxHeight(),
                    color = BrandNavy,
                    shadowElevation = 4.dp
                ) {
                    MarketSidebarContent(
                        activeSection = activeSection,
                        currentUser = currentUser,
                        myListingsCount = sellerListingCount,
                        onSelectSection = { section ->
                            when (section) {
                                MarketSection.MARKET_MAP -> onNavigate("market_map")
                                MarketSection.MY_LISTINGS -> when {
                                    isOfficialFundi -> onNavigate("fundi_dashboard")
                                    isOfficialSeller -> onNavigate("seller_dashboard")
                                    else -> activeSection = section
                                }
                                else -> activeSection = section
                            }
                        },
                        onPostProductClick = { handlePostProductClick() },
                        onCustomerDashboardClick = onBack
                    )
                }
            }

            // Main Content Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .roomifyAmbientBackground()
            ) {
                // Top Global Market Toolbar / Header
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
                            if (isMobile) {
                                IconButton(
                                    onClick = { isMobileDrawerOpen = true },
                                    modifier = Modifier.size(36.dp).background(BrandNavy.copy(alpha = 0.08f), CircleShape)
                                ) {
                                    Icon(Icons.Default.Menu, "Toggle Menu", tint = BrandNavy, modifier = Modifier.size(20.dp))
                                }
                                Spacer(Modifier.width(10.dp))
                            }
                            Column {
                                Text(
                                    "Roomify Market",
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (isMobile) 16.sp else 18.sp,
                                    color = BrandNavy
                                )
                                Text(
                                    activeSection.displayName,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = BrandAmber
                                )
                            }
                        }

                        // Official Workspace Trigger Button (Fundi Workspace or Seller Dashboard)
                        if (isOfficialSeller) {
                            Button(
                                onClick = { handlePostProductClick() },
                                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                            ) {
                                Icon(
                                    if (isOfficialFundi) Icons.Rounded.Handyman else Icons.Rounded.Storefront,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = when {
                                        isOfficialFundi && isMobile -> "Fundi Hub"
                                        isOfficialFundi -> "Fundi Workspace"
                                        isMobile -> "Seller Hub"
                                        else -> "Seller Dashboard"
                                    },
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderColor)

                // Workspace Content View
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(16.dp)
                ) {
                    when (activeSection) {
                        MarketSection.OVERVIEW -> {
                            MarketOverviewView(
                                furnitures = furnitures,
                                shops = shops,
                                currentUser = currentUser,
                                sellerProfile = sellerProfile,
                                onViewDetail = onViewDetail,
                                onViewShop = onViewShop,
                                onNavigateSection = { activeSection = it },
                                onPostProductClick = { handlePostProductClick() },
                                onPromoClick = { promo ->
                                    if (!promo.targetCategory.isNullOrBlank()) {
                                        selectedCategory = promo.targetCategory
                                        activeSection = MarketSection.PRODUCTS
                                    } else if (promo.targetRoute.equals("map", ignoreCase = true)) {
                                        onNavigate("map")
                                    } else {
                                        activeSection = MarketSection.PRODUCTS
                                    }
                                }
                            )
                        }
                        MarketSection.PRODUCTS -> {
                            MarketProductsView(
                                products = furnitures,
                                categories = categories,
                                selectedCategory = selectedCategory,
                                onSelectCategory = { selectedCategory = it },
                                searchQuery = searchQuery,
                                selectedArea = selectedArea,
                                onClearFilters = {
                                    selectedCategory = "Zote"
                                    searchQuery = ""
                                    selectedArea = "All Areas"
                                },
                                onViewDetail = onViewDetail
                            )
                        }
                        MarketSection.SHOPS -> {
                            MarketShopsView(
                                shops = shops,
                                onViewShop = onViewShop,
                                onChatWithFundi = onChatWithFundi,
                                onOpenMarketMap = { onNavigate("market_map") }
                            )
                        }
                        MarketSection.MARKET_MAP -> {
                            onNavigate("market_map")
                        }
                        MarketSection.AI_ARRANGER -> {
                            MarketAIArrangerView(
                                furnitures = furnitures,
                                availableRooms = rooms,
                                onViewDetail = onViewDetail,
                                onOpenAiArranger = { onNavigate("ai_arranger") }
                            )
                        }
                        MarketSection.MY_LISTINGS -> {
                            if (isOfficialSeller) {
                                MarketMyListingsView(
                                    myListings = furnitures.filter {
                                        currentUser != null && (it.postedBy == currentUser.id || (sellerProfile?.id != null && it.shopId == sellerProfile?.id))
                                    },
                                    currentUser = currentUser,
                                    sellerProfile = sellerProfile,
                                    onPostNewProduct = { handlePostProductClick() },
                                    onViewDetail = onViewDetail,
                                    onEdit = { itemToEdit = it },
                                    onDelete = { itemToDelete = it },
                                    onBoost = { itemToBoost = it },
                                    onToggleStatus = { item -> onToggleStatus?.invoke(item) }
                                )
                            } else {
                                MarketOverviewView(
                                    furnitures = furnitures,
                                    shops = shops,
                                    currentUser = currentUser,
                                    sellerProfile = sellerProfile,
                                    onViewDetail = onViewDetail,
                                    onViewShop = onViewShop,
                                    onNavigateSection = { activeSection = it },
                                    onPostProductClick = { handlePostProductClick() },
                                    onPromoClick = { promo ->
                                        if (!promo.targetCategory.isNullOrBlank()) {
                                            selectedCategory = promo.targetCategory
                                            activeSection = MarketSection.PRODUCTS
                                        } else if (promo.targetRoute.equals("map", ignoreCase = true)) {
                                            onNavigate("map")
                                        } else {
                                            activeSection = MarketSection.PRODUCTS
                                        }
                                    }
                                )
                            }
                        }
                        else -> {
                            MarketOverviewView(
                                furnitures = furnitures,
                                shops = shops,
                                currentUser = currentUser,
                                sellerProfile = sellerProfile,
                                onViewDetail = onViewDetail,
                                onViewShop = onViewShop,
                                onNavigateSection = { activeSection = it },
                                onPostProductClick = { handlePostProductClick() },
                                onPromoClick = { promo ->
                                    if (!promo.targetCategory.isNullOrBlank()) {
                                        selectedCategory = promo.targetCategory
                                        activeSection = MarketSection.PRODUCTS
                                    } else if (promo.targetRoute.equals("map", ignoreCase = true)) {
                                        onNavigate("map")
                                    } else {
                                        activeSection = MarketSection.PRODUCTS
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }

        // Mobile Drawer Overlay
        if (isMobile && isMobileDrawerOpen) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { isMobileDrawerOpen = false }
            ) {
                Surface(
                    modifier = Modifier
                        .width(280.dp)
                        .fillMaxHeight()
                        .align(Alignment.CenterStart),
                    color = BrandNavy
                ) {
                    MarketSidebarContent(
                        activeSection = activeSection,
                        currentUser = currentUser,
                        myListingsCount = sellerListingCount,
                        onSelectSection = { section ->
                            isMobileDrawerOpen = false
                            when (section) {
                                MarketSection.MARKET_MAP -> onNavigate("market_map")
                                MarketSection.MY_LISTINGS -> when {
                                    isOfficialFundi -> onNavigate("fundi_dashboard")
                                    isOfficialSeller -> onNavigate("seller_dashboard")
                                    else -> activeSection = section
                                }
                                else -> activeSection = section
                            }
                        },
                        onPostProductClick = {
                            isMobileDrawerOpen = false
                            handlePostProductClick()
                        },
                        onCustomerDashboardClick = {
                            isMobileDrawerOpen = false
                            onBack()
                        }
                    )
                }
            }
        }
    }

    // Edit Modal Dialog
    itemToEdit?.let { item ->
        var editTitle by remember(item.id) { mutableStateOf(item.title) }
        var editPrice by remember(item.id) { mutableStateOf(item.price.toLong().toString()) }
        var editDesc by remember(item.id) { mutableStateOf(item.description) }
        AlertDialog(
            onDismissRequest = { itemToEdit = null },
            title = { Text("Hariri Bidhaa", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text("Jina") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editPrice, onValueChange = { editPrice = it.filter { c -> c.isDigit() } }, label = { Text("Bei (TZS)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text("Maelezo") }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onEditFurniture?.invoke(
                            item.copy(
                                title = editTitle.trim(),
                                price = editPrice.toDoubleOrNull() ?: item.price,
                                description = editDesc.trim()
                            )
                        )
                        itemToEdit = null
                    },
                    enabled = editTitle.isNotBlank() && editPrice.isNotBlank(),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                ) { Text("Hifadhi") }
            },
            dismissButton = { OutlinedButton(onClick = { itemToEdit = null }) { Text("Ghairi") } }
        )
    }

    // Delete Confirmation Dialog
    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text("Futa Bidhaa?", fontWeight = FontWeight.Bold) },
            text = { Text("Una uhakika unataka kufuta '${item.title}'?") },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFurniture?.invoke(item)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text("Futa") }
            },
            dismissButton = { OutlinedButton(onClick = { itemToDelete = null }) { Text("Ghairi") } }
        )
    }

    // Boost Modal Dialog
    itemToBoost?.let { item ->
        BoostPromotionModal(
            item = item,
            onDismiss = { itemToBoost = null },
            onBoostConfirmed = { durationDays, payRef ->
                scope.launch {
                    try {
                        val res = RoomifyApi.boostFurnitureItem(item.id ?: 0L, durationDays, payRef)
                        if (res.success && res.data != null) {
                            onEditFurniture?.invoke(res.data!!)
                        }
                        itemToBoost = null
                    } catch (e: Exception) {
                        println("Boost error: ${e.message}")
                    }
                }
            }
        )
    }

    // Seller Profile Onboarding Modal
    if (showSellerOnboardingDialog && currentUser != null && isOfficialSeller) {
        SellerProfileOnboardingModal(
            currentUser = currentUser,
            onDismiss = { showSellerOnboardingDialog = false },
            onProfileSaved = { createdShop ->
                sellerProfile = createdShop
                showSellerOnboardingDialog = false
                onNavigate("post_furniture")
            }
        )
    }
}

@Composable
private fun MarketSidebarContent(
    activeSection: MarketSection,
    currentUser: User?,
    myListingsCount: Int,
    onSelectSection: (MarketSection) -> Unit,
    onPostProductClick: () -> Unit,
    onCustomerDashboardClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
            // Logo Header
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier.size(38.dp).background(Color.White.copy(alpha = 0.15f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Chair, contentDescription = null, tint = Color.White, modifier = Modifier.size(20.dp))
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text("ROOMIFY", color = Color.White, fontWeight = FontWeight.Black, fontSize = 15.sp)
                    Text("Market Dashboard", color = Color.White.copy(alpha = 0.7f), fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                SidebarNavItem(
                    title = "Overview",
                    icon = Icons.Rounded.Dashboard,
                    isActive = activeSection == MarketSection.OVERVIEW,
                    onClick = { onSelectSection(MarketSection.OVERVIEW) }
                )
                SidebarNavItem(
                    title = "Bidhaa",
                    icon = Icons.Rounded.Chair,
                    isActive = activeSection == MarketSection.PRODUCTS,
                    onClick = { onSelectSection(MarketSection.PRODUCTS) }
                )
                SidebarNavItem(
                    title = "Maduka & Mafundi",
                    icon = Icons.Rounded.Handyman,
                    isActive = activeSection == MarketSection.SHOPS,
                    onClick = { onSelectSection(MarketSection.SHOPS) }
                )
                SidebarNavItem(
                    title = "Ramani ya Maduka",
                    icon = Icons.Rounded.Map,
                    isActive = activeSection == MarketSection.MARKET_MAP,
                    badgeText = "MAP",
                    onClick = { onSelectSection(MarketSection.MARKET_MAP) }
                )
                SidebarNavItem(
                    title = "AI Panga Chumba",
                    icon = Icons.Rounded.AutoAwesome,
                    isActive = activeSection == MarketSection.AI_ARRANGER,
                    badgeText = "AI",
                    onClick = { onSelectSection(MarketSection.AI_ARRANGER) }
                )
                if (currentUser?.canManageMarketplace() == true) {
                    val isFundiUser = currentUser.isFundi()
                    SidebarNavItem(
                        title = if (isFundiUser) "Fundi Workspace ($myListingsCount)" else "Seller Dashboard ($myListingsCount)",
                        icon = if (isFundiUser) Icons.Rounded.Handyman else Icons.Rounded.Storefront,
                        isActive = activeSection == MarketSection.MY_LISTINGS,
                        badgeText = if (isFundiUser) "FUNDI" else "PRO",
                        onClick = { onSelectSection(MarketSection.MY_LISTINGS) }
                    )
                }
            }
        }

        Surface(
            modifier = Modifier.fillMaxWidth().clickable { onCustomerDashboardClick() },
            color = Color.White.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(10.dp))
                Text("Customer Panel", color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    title: String,
    icon: ImageVector,
    isActive: Boolean,
    badgeText: String? = null,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        color = if (isActive) Color.White.copy(alpha = 0.2f) else Color.Transparent,
        shape = RoundedCornerShape(10.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(12.dp))
            Text(title, color = Color.White, fontSize = 13.sp, fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium, modifier = Modifier.weight(1f))
            if (badgeText != null) {
                Surface(color = BrandAmber, shape = RoundedCornerShape(4.dp)) {
                    Text(badgeText, color = BrandNavy, fontSize = 9.sp, fontWeight = FontWeight.Black, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                }
            }
        }
    }
}

// ============================================================
// WORKSPACE VIEW 1: OVERVIEW VIEW
// ============================================================

@Composable
private fun MarketOverviewView(
    furnitures: List<Furniture>,
    shops: List<Shop>,
    currentUser: User?,
    sellerProfile: Shop?,
    onViewDetail: (Furniture) -> Unit,
    onViewShop: (Shop) -> Unit,
    onNavigateSection: (MarketSection) -> Unit,
    onPostProductClick: () -> Unit,
    onPromoClick: (PromoCampaign) -> Unit
) {
    val activePromo = rememberActiveSeasonalCampaign("FURNITURE_MARKET")

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        if (activePromo != null) {
            SeasonalPromoBanner(
                campaign = activePromo,
                compact = false,
                dismissible = false,
                onActionClick = onPromoClick
            )
        }

        // Banner
        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = BrandNavy)
        ) {
            Box(modifier = Modifier.fillMaxWidth().padding(20.dp)) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = BrandAmber, shape = RoundedCornerShape(4.dp)) {
                        Text("ROOMIFY MARKETPLACE", color = BrandNavy, fontWeight = FontWeight.Black, fontSize = 10.sp, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                    Text("Karibu Roomify Market", fontWeight = FontWeight.Bold, fontSize = 20.sp, color = Color.White)
                    Text("Soko kuu la kisasa la samani, maua, mapambo, na mafundi wa nyumbani Tanzania.", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                }
            }
        }

        // Seller Performance Summary Card (Real Backend Metrics — Sellers/Admins only)
        if (currentUser?.canManageMarketplace() == true && sellerProfile != null) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BorderColor),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text("Muhtasari wa Muuzaji (Seller Summary)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                            Text("Duka: ${sellerProfile.name} • Plan: ${sellerProfile.sellerPlan ?: "FREE_TIER"}", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        }
                        if (sellerProfile.verified) {
                            Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(6.dp)) {
                                Text("✔ Verified Seller", color = Color(0xFF15803D), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp))
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SellerMetricBadge("Bidhaa Zako", "${furnitures.count { it.postedBy == currentUser.id }}", Icons.Rounded.Inventory2, Modifier.weight(1f))
                        SellerMetricBadge("Mitazamo (Views)", "${sellerProfile.viewsCount}", Icons.Rounded.Visibility, Modifier.weight(1f))
                        SellerMetricBadge("WhatsApp", "${sellerProfile.whatsappClicks}", Icons.Rounded.Chat, Modifier.weight(1f))
                        SellerMetricBadge("Simu", "${sellerProfile.callClicks}", Icons.Rounded.Call, Modifier.weight(1f))
                        SellerMetricBadge("Inquiries", "${sellerProfile.inquiriesCount}", Icons.Rounded.MarkEmailUnread, Modifier.weight(1f))
                    }
                }
            }
        }

        // Featured / Sponsored Listings Section
        val sponsoredItems = furnitures.filter { it.isBoosted }
        val displayFeatured = if (sponsoredItems.isNotEmpty()) sponsoredItems else furnitures.take(4)

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Bidhaa Zilizoangaziwa (Featured & Sponsored)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Spacer(Modifier.width(8.dp))
                    Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(6.dp)) {
                        Text("Sponsored", color = BrandAmber, fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
                TextButton(onClick = { onNavigateSection(MarketSection.PRODUCTS) }) {
                    Text("Tazama Zote", color = BrandIndigo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            if (displayFeatured.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(BrandNavy.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(24.dp))
                        }
                        Text("Hakuna Bidhaa Zilizoangaziwa", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                        if (currentUser?.canManageMarketplace() == true) {
                            Text("Hakuna bidhaa zilizodhaminiwa kwa sasa. Unataka kukuza bidhaa yako?", fontSize = 12.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                            Button(
                                onClick = onPostProductClick,
                                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("+ Posta Bidhaa Sasa", fontWeight = FontWeight.Bold)
                            }
                        } else {
                            Text("Hakuna bidhaa zilizodhaminiwa kwa sasa. Angalia bidhaa mpya hapa chini.", fontSize = 12.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(displayFeatured) { item ->
                        FurnitureCard(furniture = item, onClick = { onViewDetail(item) })
                    }
                }
            }
        }

        // Recent Products Section
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("Bidhaa Mpya Zilizochapishwa (Recent Products)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
            val recent = furnitures.sortedByDescending { it.id }.take(6)
            LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(recent) { item ->
                    FurnitureCard(furniture = item, onClick = { onViewDetail(item) })
                }
            }
        }
    }
}

@Composable
private fun SellerMetricBadge(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = SurfaceLight, border = BorderStroke(1.dp, BorderColor)) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(icon, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(16.dp))
            Text(value, fontWeight = FontWeight.Black, fontSize = 15.sp, color = BrandNavy)
            Text(title, fontSize = 9.5.sp, color = Color(0xFF64748B), maxLines = 1, textAlign = TextAlign.Center)
        }
    }
}

// ============================================================
// WORKSPACE VIEW 2: PRODUCTS VIEW
// ============================================================

@Composable
private fun MarketProductsView(
    products: List<Furniture>,
    categories: List<CategoryChipItem>,
    selectedCategory: String,
    onSelectCategory: (String) -> Unit,
    searchQuery: String,
    selectedArea: String,
    onClearFilters: () -> Unit,
    onViewDetail: (Furniture) -> Unit
) {
    val filtered = products.filter { item ->
        val catMatch = matchesCategory(item.category, selectedCategory)
        val queryMatch = searchQuery.isBlank() || item.title.contains(searchQuery, ignoreCase = true) || item.description.contains(searchQuery, ignoreCase = true)
        catMatch && queryMatch
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(categories) { cat ->
                val isSelected = cat.name.equals(selectedCategory, ignoreCase = true)
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(cat.name) },
                    label = { Text(cat.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                    colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrandNavy, selectedLabelColor = Color.White)
                )
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
            ) {
                Column(
                    modifier = Modifier.padding(28.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .clip(CircleShape)
                            .background(BrandNavy.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                    }
                    Text("Hakuna Bidhaa Zilizopatikana", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
                    Text("Jaribu kubadilisha vichungi au kutafuta kwa jina tofauti la bidhaa.", fontSize = 12.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                    OutlinedButton(
                        onClick = onClearFilters,
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Futa Vichungi Vyote", fontWeight = FontWeight.Bold, color = BrandNavy)
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(filtered) { item ->
                    FurnitureCard(furniture = item, onClick = { onViewDetail(item) })
                }
            }
        }
    }
}

// ============================================================
// WORKSPACE VIEW 3: SHOPS & FUNDI VIEW (SEPARATED MADUKA / MAFUNDI)
// ============================================================

enum class MarketShopsMode {
    MADUKA,
    MAFUNDI
}

@Composable
private fun MarketShopsView(
    shops: List<Shop>,
    onViewShop: (Shop) -> Unit,
    onChatWithFundi: ((Shop) -> Unit)? = null,
    onOpenMarketMap: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var currentMode by remember { mutableStateOf(MarketShopsMode.MADUKA) }
    var shopSearchQuery by remember { mutableStateOf("") }
    var selectedTradeFilter by remember { mutableStateOf("Zote") }

    val uriHandler = androidx.compose.ui.platform.LocalUriHandler.current

    // Partition shops vs mafundi
    val (mafundiList, realShopsList) = remember(shops) {
        shops.partition {
            "Fundi / Service".equals(it.sellerCategory, ignoreCase = true) ||
            (it.sellerCategory?.contains("Fundi", ignoreCase = true) == true) ||
            (it.sellerCategory?.contains("Service", ignoreCase = true) == true)
        }
    }

    val filteredShops = remember(realShopsList, shopSearchQuery) {
        realShopsList.filter {
            shopSearchQuery.isBlank() ||
            it.name.contains(shopSearchQuery, ignoreCase = true) ||
            (it.address?.contains(shopSearchQuery, ignoreCase = true) == true) ||
            (it.sellerCategory?.contains(shopSearchQuery, ignoreCase = true) == true)
        }
    }

    val filteredMafundi = remember(mafundiList, shopSearchQuery, selectedTradeFilter) {
        mafundiList.filter { fundi ->
            val queryMatch = shopSearchQuery.isBlank() ||
                fundi.name.contains(shopSearchQuery, ignoreCase = true) ||
                (fundi.description.contains(shopSearchQuery, ignoreCase = true)) ||
                (fundi.address?.contains(shopSearchQuery, ignoreCase = true) == true)
            val tradeMatch = selectedTradeFilter == "Zote" ||
                (fundi.sellerCategory?.contains(selectedTradeFilter, ignoreCase = true) == true)
            queryMatch && tradeMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Header & Mode Selector
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (currentMode == MarketShopsMode.MADUKA) "Maduka ya Samani & Vitu vya Ndani (${filteredShops.size})" else "Mafundi & Watoa Huduma Tanzania (${filteredMafundi.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = BrandNavy
            )

            Button(
                onClick = onOpenMarketMap,
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Ramani ya Maduka", fontWeight = FontWeight.Bold)
            }
        }

        // Mode Selector Switch Tabs (Maduka vs Mafundi)
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(4.dp)) {
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { currentMode = MarketShopsMode.MADUKA },
                    color = if (currentMode == MarketShopsMode.MADUKA) BrandNavy else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Storefront,
                            contentDescription = null,
                            tint = if (currentMode == MarketShopsMode.MADUKA) Color.White else BrandNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Maduka (${realShopsList.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (currentMode == MarketShopsMode.MADUKA) Color.White else BrandNavy
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { currentMode = MarketShopsMode.MAFUNDI },
                    color = if (currentMode == MarketShopsMode.MAFUNDI) BrandNavy else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Handyman,
                            contentDescription = null,
                            tint = if (currentMode == MarketShopsMode.MAFUNDI) Color.White else BrandNavy,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            "Mafundi (${mafundiList.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (currentMode == MarketShopsMode.MAFUNDI) Color.White else BrandNavy
                        )
                    }
                }
            }
        }

        // Mode 1: MADUKA VIEW
        if (currentMode == MarketShopsMode.MADUKA) {
            if (filteredShops.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape).background(BrandNavy.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                        }
                        Text("Hakuna Maduka Waliopatikana", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
                        Text("Bado hakuna maduka yaliyosajiliwa yanayolingana na utafutaji wako.", fontSize = 12.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 280.dp),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredShops) { shop ->
                        Card(
                            onClick = { onViewShop(shop) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier.size(52.dp).clip(RoundedCornerShape(10.dp)).background(BrandNavy.copy(alpha = 0.1f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (shop.fullImageUrls.isNotEmpty()) {
                                            KamelImage(
                                                resource = { asyncPainterResource(shop.fullImageUrls.first()) },
                                                contentDescription = shop.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(26.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(shop.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy, maxLines = 1)
                                            if (shop.verified) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(Icons.Default.Verified, contentDescription = "Verified", tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Text("📍 ${shop.address ?: "Dar es Salaam"}", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (shop.deliveryAvailable) {
                                        Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(6.dp)) {
                                            Text("Delivery", color = Color(0xFF166534), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                    if (shop.storePickup) {
                                        Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(6.dp)) {
                                            Text("Pickup", color = Color(0xFF92400E), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                                        }
                                    }
                                }

                                Button(
                                    onClick = { onViewShop(shop) },
                                    modifier = Modifier.fillMaxWidth().height(36.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text("Angalia Duka & Katalogi", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // Mode 2: MAFUNDI VIEW
        if (currentMode == MarketShopsMode.MAFUNDI) {
            val trades = listOf("Zote", "Fundi Mbao", "Fundi Umeme", "Fundi Bomba", "Paka Rangi", "Mapambo")
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(trades) { trade ->
                    val isSelected = trade.equals(selectedTradeFilter, ignoreCase = true)
                    FilterChip(
                        selected = isSelected,
                        onClick = { selectedTradeFilter = trade },
                        label = { Text(trade, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrandNavy, selectedLabelColor = Color.White)
                    )
                }
            }

            if (filteredMafundi.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(52.dp).clip(CircleShape).background(BrandNavy.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Handyman, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                        }
                        Text("Hakuna Mafundi Waliopatikana", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
                        Text("Bado hakuna mafundi au watoa huduma waliosajiliwa chini ya vigezo hivi.", fontSize = 12.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 280.dp),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredMafundi) { fundi ->
                        Card(
                            onClick = { onViewShop(fundi) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier.size(52.dp).clip(CircleShape).background(BrandAmber.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (fundi.fullImageUrls.isNotEmpty()) {
                                            KamelImage(
                                                resource = { asyncPainterResource(fundi.fullImageUrls.first()) },
                                                contentDescription = fundi.name,
                                                contentScale = ContentScale.Crop,
                                                modifier = Modifier.fillMaxSize()
                                            )
                                        } else {
                                            Icon(Icons.Rounded.Handyman, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(26.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(fundi.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            if (fundi.verified) {
                                                Spacer(Modifier.width(4.dp))
                                                Icon(Icons.Default.Verified, contentDescription = "Verified Service Provider", tint = Color(0xFF10B981), modifier = Modifier.size(14.dp))
                                            }
                                        }
                                        Text("🔧 ${fundi.sellerCategory ?: "Fundi / Service Provider"}", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandAmber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("📍 ${fundi.address ?: "Dar es Salaam"}", fontSize = 11.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Icon(Icons.Default.ChevronRight, contentDescription = "View Fundi Profile", tint = Color(0xFF94A3B8))
                                }

                                if (fundi.description.isNotBlank()) {
                                    Text(fundi.description, fontSize = 12.sp, color = Color(0xFF475569), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    if (onChatWithFundi != null && fundi.ownerId != null && fundi.ownerId > 0) {
                                        Button(
                                            onClick = { onChatWithFundi(fundi) },
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Rounded.Forum, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Chat", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                        }
                                    }

                                    val phoneNum = fundi.whatsappPhone?.ifBlank { fundi.contactPhone } ?: fundi.contactPhone
                                    if (!phoneNum.isNullOrBlank()) {
                                        val cleanNum = phoneNum.replace("+", "").replace(" ", "").replace("-", "")
                                        Button(
                                            onClick = {
                                                fundi.id?.let { id -> scope.launch { try { RoomifyApi.trackShopEvent(id, "whatsapp") } catch (_: Exception) {} } }
                                                uriHandler.openUri("https://wa.me/$cleanNum?text=Habari%20${fundi.name}%2C%20naomba%20huduma%20yako%20kutoka%20Roomify.")
                                            },
                                            modifier = Modifier.weight(1.1f).height(36.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("WhatsApp", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                        }
                                    }

                                    if (!fundi.contactPhone.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                fundi.id?.let { id -> scope.launch { try { RoomifyApi.trackShopEvent(id, "call") } catch (_: Exception) {} } }
                                                uriHandler.openUri("tel:${fundi.contactPhone}")
                                            },
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, BrandNavy),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Call, null, tint = BrandNavy, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Piga", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy, maxLines = 1)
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
}

// ============================================================
// WORKSPACE VIEW 4: AI ARRANGER VIEW
// ============================================================

@Composable
private fun MarketAIArrangerView(
    furnitures: List<Furniture>,
    availableRooms: List<org.com.model.Room> = emptyList(),
    onViewDetail: (Furniture) -> Unit,
    onOpenAiArranger: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = BrandNavy)) {
            Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("AI Panga Chumba (Room Visualizer)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                }
                Text("Tumia akili mnemba kupanga chumba chako na kuona mwonekano wa samani kabla ya kununua.", fontSize = 13.sp, color = Color.White.copy(alpha = 0.85f))
                Button(onClick = onOpenAiArranger, colors = ButtonDefaults.buttonColors(containerColor = BrandNavy, contentColor = Color.White), shape = RoundedCornerShape(10.dp)) {
                    Text("Anza Kupanga Chumba Sasa", fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================
// WORKSPACE VIEW 5: MY LISTINGS VIEW (WITH PER-ITEM METRICS & BOOST)
// ============================================================

@Composable
private fun MarketMyListingsView(
    myListings: List<Furniture>,
    currentUser: User?,
    sellerProfile: Shop?,
    onPostNewProduct: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onEdit: (Furniture) -> Unit,
    onDelete: (Furniture) -> Unit,
    onBoost: (Furniture) -> Unit,
    onToggleStatus: (Furniture) -> Unit
) {
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
            Text("Bidhaa Zangu Zilizochapishwa (${myListings.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
        }

        if (myListings.isEmpty()) {
            Surface(color = Color.White, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, BorderColor), modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)) {
                Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("Hujaweka bidhaa yoyote bado.", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Button(onClick = onPostNewProduct, colors = ButtonDefaults.buttonColors(containerColor = BrandNavy), shape = RoundedCornerShape(10.dp)) {
                        Text("+ Posta Bidhaa Yako ya Kwanza", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                items(myListings) { item ->
                    MyListingCard(
                        item = item,
                        onViewDetail = { onViewDetail(item) },
                        onEdit = { onEdit(item) },
                        onDelete = { onDelete(item) },
                        onBoost = { onBoost(item) },
                        onToggleStatus = { onToggleStatus(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun MyListingCard(
    item: Furniture,
    onViewDetail: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBoost: () -> Unit,
    onToggleStatus: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(64.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFE2E8F0))) {
                    val imageUrl = item.firstImageUrl
                    if (!imageUrl.isNullOrBlank()) {
                        KamelImage(resource = asyncPainterResource(imageUrl), contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    } else {
                        Icon(Icons.Rounded.Chair, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(30.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = BrandNavy, maxLines = 1)
                    Text(item.formattedPrice, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color(0xFF059669))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(color = if (item.status == "AVAILABLE") Color(0xFFDCFCE7) else Color(0xFFF1F5F9), shape = RoundedCornerShape(4.dp)) {
                            Text(if (item.status == "AVAILABLE") "AVAILABLE" else "SOLD", color = if (item.status == "AVAILABLE") Color(0xFF166534) else Color(0xFF64748B), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                        }
                        if (item.isBoosted) {
                            Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(4.dp)) {
                                Text("⭐ Boosted", color = BrandAmber, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                            }
                        }
                    }
                }

                Button(onClick = onBoost, colors = ButtonDefaults.buttonColors(containerColor = BrandAmber), shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Text("🚀 Boost", fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                }
            }

            HorizontalDivider(color = BorderColor)

            // Per-Item Performance Analytics Summary
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ItemStatItem("Views", "${item.viewsCount}", Icons.Rounded.Visibility)
                ItemStatItem("WhatsApp", "${item.whatsappClicks}", Icons.Rounded.Chat)
                ItemStatItem("Calls", "${item.callClicks}", Icons.Rounded.Call)
                ItemStatItem("Inquiries", "${item.inquiriesCount}", Icons.Rounded.MarkEmailUnread)
            }

            HorizontalDivider(color = BorderColor)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onViewDetail, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Tazama", fontSize = 11.5.sp)
                }
                OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Hariri", fontSize = 11.5.sp, color = BrandNavy, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onToggleStatus, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(if (item.status == "AVAILABLE") "Mark Sold" else "Mark Available", fontSize = 11.5.sp)
                }
                OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text("Futa", fontSize = 11.5.sp, color = Color(0xFFDC2626))
                }
            }
        }
    }
}

@Composable
private fun ItemStatItem(label: String, value: String, icon: ImageVector) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Icon(icon, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
        Text("$label: ", fontSize = 11.sp, color = Color(0xFF64748B))
        Text(value, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
    }
}

@Composable
fun FurnitureCard(furniture: Furniture, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(220.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(130.dp).background(Color(0xFFE2E8F0))) {
                val imageUrl = furniture.firstImageUrl
                if (!imageUrl.isNullOrBlank()) {
                    KamelImage(resource = asyncPainterResource(imageUrl), contentDescription = furniture.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                }
                if (furniture.isBoosted) {
                    Surface(modifier = Modifier.align(Alignment.TopEnd).padding(8.dp), color = Color(0xFFFEF3C7), shape = RoundedCornerShape(6.dp)) {
                        Text("Sponsored", color = BrandAmber, fontSize = 9.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }
            }
            Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(furniture.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(furniture.formattedPrice, fontWeight = FontWeight.Black, fontSize = 13.sp, color = Color(0xFF059669))
                Text("📍 ${furniture.displayLocation}", fontSize = 11.sp, color = Color(0xFF64748B), maxLines = 1)
            }
        }
    }
}

// Boost Modal Dialog
@Composable
private fun BoostPromotionModal(
    item: Furniture,
    onDismiss: () -> Unit,
    onBoostConfirmed: (durationDays: Int, paymentRef: String) -> Unit
) {
    var selectedDays by remember { mutableStateOf(7) }
    var payRef by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Pandisha Tangazo (Boost Listing)", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Ongeza fursa ya kuuzwa kwa kuweka tangazo lako mbele zaidi kwenye Market Overview na Market Map.", fontSize = 12.5.sp, color = Color(0xFF475569))

                val packages = listOf(
                    7 to "Siku 7 — TZS 10,000",
                    14 to "Siku 14 — TZS 18,000 (Punguzo 10%)",
                    30 to "Siku 30 — TZS 35,000 (Punguzo 20%)"
                )

                packages.forEach { (days, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { selectedDays = days },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedDays == days, onClick = { selectedDays = days }, colors = RadioButtonDefaults.colors(selectedColor = BrandAmber))
                        Text(label, fontSize = 13.sp, fontWeight = if (selectedDays == days) FontWeight.Bold else FontWeight.Normal)
                    }
                }

                OutlinedTextField(
                    value = payRef,
                    onValueChange = { payRef = it },
                    label = { Text("Kumbukumbu ya Malipo (Payment Ref)") },
                    placeholder = { Text("Mfano: Mpesa Ref / TigoPesa ID") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onBoostConfirmed(selectedDays, payRef.ifBlank { "BOOST_REF_" + item.id }) },
                colors = ButtonDefaults.buttonColors(containerColor = BrandAmber)
            ) {
                Text("Kamilisha Boost (TZS)", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Ghairi") }
        }
    )
}

// Seller Profile Onboarding Modal
@Composable
private fun SellerProfileOnboardingModal(
    currentUser: User,
    onDismiss: () -> Unit,
    onProfileSaved: (Shop) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(currentUser.name + "'s Shop") }
    var phone by remember { mutableStateOf(currentUser.phone ?: "") }
    var whatsapp by remember { mutableStateOf(currentUser.phone ?: "") }
    var address by remember { mutableStateOf("Kariakoo, Dar es Salaam") }
    var category by remember { mutableStateOf("Furniture") }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Fungua Profile ya Muuzaji / Fundi", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Kabla ya kuweka bidhaa, tafadhali kamilisha taarifa za duka au huduma yako.", fontSize = 12.sp, color = Color(0xFF64748B))

                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Jina la Duka / Fundi") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Namba ya Simu") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text("Namba ya WhatsApp") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Eneo la Biashara") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        isSubmitting = true
                        try {
                            val newShop = Shop(
                                name = name,
                                contactPhone = phone,
                                whatsappPhone = whatsapp,
                                address = address,
                                sellerCategory = category,
                                ownerId = currentUser.id,
                                latitude = -6.8163,
                                longitude = 39.2803
                            )
                            val res = RoomifyApi.createShop(newShop)
                            if (res.success && res.data != null) {
                                onProfileSaved(res.data)
                            }
                        } catch (e: Exception) {
                            println("Seller profile onboarding error: ${e.message}")
                        } finally {
                            isSubmitting = false
                        }
                    }
                },
                enabled = !isSubmitting && name.isNotBlank() && phone.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
            ) {
                Text("Hifadhi na Endelea", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text("Ghairi") } }
    )
}

private fun String.equalsIgnoreCase(other: String): Boolean = this.equals(other, ignoreCase = true)

private fun matchesCategory(itemCategory: String, selectedCategory: String): Boolean {
    if (selectedCategory == "Zote" || selectedCategory.equals("All", ignoreCase = true)) return true
    if (itemCategory.equals(selectedCategory, ignoreCase = true)) return true

    val itemLower = itemCategory.lowercase()
    val selLower = selectedCategory.lowercase()

    return when {
        selLower.contains("samani") || selLower.contains("furniture") -> itemLower.contains("samani") || itemLower.contains("furniture") || itemLower.contains("chair") || itemLower.contains("table") || itemLower.contains("sofa") || itemLower.contains("bed")
        selLower.contains("mapambo") || selLower.contains("decor") -> itemLower.contains("mapambo") || itemLower.contains("decor") || itemLower.contains("flower") || itemLower.contains("plant")
        selLower.contains("vitanda") || selLower.contains("bed") || selLower.contains("magodoro") -> itemLower.contains("kitanda") || itemLower.contains("bed") || itemLower.contains("godoro") || itemLower.contains("mattress")
        selLower.contains("kabati") || selLower.contains("wardrobe") || selLower.contains("meza") || selLower.contains("dawati") || selLower.contains("desk") -> itemLower.contains("kabati") || itemLower.contains("wardrobe") || itemLower.contains("meza") || itemLower.contains("dawati") || itemLower.contains("desk") || itemLower.contains("table")
        selLower.contains("pazia") || selLower.contains("curtain") || selLower.contains("zulia") || selLower.contains("carpet") -> itemLower.contains("pazia") || itemLower.contains("curtain") || itemLower.contains("zulia") || itemLower.contains("carpet") || itemLower.contains("rug")
        selLower.contains("jikoni") || selLower.contains("kitchen") -> itemLower.contains("jiko") || itemLower.contains("kitchen") || itemLower.contains("sahani") || itemLower.contains("cook")
        selLower.contains("bafuni") || selLower.contains("bathroom") || selLower.contains("usafi") || selLower.contains("sanitary") -> itemLower.contains("bafu") || itemLower.contains("bath") || itemLower.contains("sinki") || itemLower.contains("toilet")
        selLower.contains("umeme") || selLower.contains("electronics") || selLower.contains("appliances") -> itemLower.contains("tv") || itemLower.contains("fridge") || itemLower.contains("radio") || itemLower.contains("umeme") || itemLower.contains("electronic") || itemLower.contains("appliances")
        selLower.contains("ofisi") || selLower.contains("office") || selLower.contains("fremu") || selLower.contains("frame") -> itemLower.contains("ofisi") || itemLower.contains("office") || itemLower.contains("fremu") || itemLower.contains("frame")
        else -> itemLower.contains(selLower) || selLower.contains(itemLower)
    }
}
