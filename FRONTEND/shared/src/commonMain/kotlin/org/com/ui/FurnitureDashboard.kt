package org.com.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.i18n.RoomifyStrings
import org.com.model.*
import org.com.network.RoomifyApi
import org.com.ui.components.AIRoomArrangerDialog
import org.com.ui.components.DashboardAccountMenu
import org.com.ui.components.MarketFilterState
import org.com.ui.components.RoomifyImage
import org.com.ui.components.RoomifyMarketSidebar
import org.com.ui.components.localizedLabel
import org.com.ui.components.marketCategoryLabel
import org.com.ui.components.rememberActiveSeasonalCampaign
import org.com.ui.components.roomifyAmbientBackground
import org.com.util.*

private val BrandNavy = Color(0xFF142170)
private val MarketDarkNavy = Color(0xFF1E296B)
private val BrandIndigo = Color(0xFF283593)
private val BrandAmber = Color(0xFFD97706)
private val BrandGreen = Color(0xFF15803D)
private val WhatsAppGreen = Color(0xFF25D366)
private val BorderColor = Color(0xFFE2E8F0)
private val SurfaceLight = Color(0xFFF8FAFC)

enum class MarketSection(val displayName: String, val searchPlaceholder: String) {
    OVERVIEW("Overview", "Search..."),
    PRODUCTS("Products", "Search products..."),
    SHOPS("Shops & Craftsmen", "Search shops or craftsmen..."),
    MARKET_MAP("Shops Map", "Search map..."),
    MOVE_IN_KITS("Move-In Supplier Kits", "Search kits..."),
    AI_ARRANGER("AI Room Visualizer", "Search templates..."),
    MY_LISTINGS("My Listings", "Search listings...")
}

enum class MarketShopsMode {
    MADUKA,
    MAFUNDI
}

private data class CategoryChipItem(val key: String, val icon: ImageVector)

private data class StarterPackSpec(
    val id: String,
    val kitId: String,
    val title: String,
    val description: String,
    val targetCategoryKey: String,
    val fallbackEstimateTzs: Double,
    val maxBudgetFilter: String,
    val keywords: List<String>,
    val icon: ImageVector,
    val accent: Color
)

private data class AiSampleTemplate(
    val id: String,
    val title: String,
    val itemsSummary: String,
    val roomDimensions: Pair<String, String>,
    val estimatedBudgetTzs: Double,
    val style: String,
    val furnitureSet: Set<String>,
    val beforeImageUrl: String,
    val afterImageUrl: String,
    val icon: ImageVector,
    val accent: Color
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FurnitureDashboard(
    furnitures: List<Furniture>,
    shops: List<Shop> = emptyList(),
    rooms: List<Room> = emptyList(),
    currentUser: User? = null,
    initialSection: MarketSection = MarketSection.OVERVIEW,
    initialAreaFilter: String? = null,
    isLoadingProducts: Boolean = false,
    productsError: String? = null,
    isLoadingShops: Boolean = false,
    shopsError: String? = null,
    onRefreshProducts: () -> Unit = {},
    onRefreshShops: () -> Unit = onRefreshProducts,
    onBack: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onViewShop: (Shop) -> Unit = {},
    onEditFurniture: ((Furniture) -> Unit)? = null,
    onDeleteFurniture: ((Furniture) -> Unit)? = null,
    onToggleStatus: ((Furniture) -> Unit)? = null,
    onChatWithFundi: ((Shop) -> Unit)? = null,
    onLogout: () -> Unit = {},
    onOpenSupplyOnboarding: (String?) -> Unit = {},
    onBuyProduct: ((Furniture) -> Unit)? = null,
    onBuyKit: ((org.com.model.MoveInKit) -> Unit)? = null,
    onNavigate: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val strings = LocalRoomifyStrings.current

    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var shopsMode by remember { mutableStateOf(MarketShopsMode.MADUKA) }
    var searchQuery by remember { mutableStateOf("") }
    var filterState by remember(initialAreaFilter) {
        mutableStateOf(
            MarketFilterState(
                locationQuery = initialAreaFilter?.trim().orEmpty()
            )
        )
    }

    var userLocationLat by remember { mutableStateOf<Double?>(null) }
    var userLocationLng by remember { mutableStateOf<Double?>(null) }

    var isDesktopSidebarOpen by remember { mutableStateOf(true) }
    var isMobileDrawerOpen by remember { mutableStateOf(false) }

    var itemToEdit by remember { mutableStateOf<Furniture?>(null) }
    var itemToDelete by remember { mutableStateOf<Furniture?>(null) }
    var itemToBoost by remember { mutableStateOf<Furniture?>(null) }

    var showSupplyOnboardingModal by remember { mutableStateOf(false) }
    var showSellerOnboardingDialog by remember { mutableStateOf(false) }
    var selectedAiTemplate by remember { mutableStateOf<AiSampleTemplate?>(null) }
    var showBlankAiVisualizer by remember { mutableStateOf(false) }
    var sellerProfile by remember { mutableStateOf<Shop?>(null) }

    LaunchedEffect(initialAreaFilter) {
        if (!initialAreaFilter.isNullOrBlank()) {
            filterState = filterState.copy(locationQuery = initialAreaFilter.trim())
            activeSection = MarketSection.PRODUCTS
        }
    }

    LaunchedEffect(currentUser?.id) {
        if (currentUser != null && currentUser.id > 0) {
            try {
                val res = RoomifyApi.getShopByOwner(currentUser.id)
                if (res.success && res.data != null) {
                    sellerProfile = res.data
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {}
        }
    }

    val categories = remember {
        listOf(
            CategoryChipItem("ALL", Icons.Rounded.AutoAwesome),
            CategoryChipItem("BEDS", Icons.Rounded.Bed),
            CategoryChipItem("SOFAS", Icons.Rounded.Chair),
            CategoryChipItem("TABLES", Icons.Rounded.TableRestaurant),
            CategoryChipItem("WARDROBES", Icons.Rounded.DoorSliding),
            CategoryChipItem("CURTAINS", Icons.Rounded.Curtains),
            CategoryChipItem("KITCHENWARE", Icons.Rounded.Flatware),
            CategoryChipItem("DECOR", Icons.Rounded.CropOriginal),
            CategoryChipItem("LIGHTING", Icons.Rounded.Lightbulb),
            CategoryChipItem("APPLIANCES", Icons.Rounded.Tv),
            CategoryChipItem("OFFICE", Icons.Rounded.BusinessCenter)
        )
    }

    val isOfficialFundi = currentUser?.isFundi() == true
    val isOfficialSeller = currentUser?.canManageMarketplace() == true
    val sellerListingCount = remember(furnitures, currentUser, sellerProfile) {
        if (currentUser == null) 0
        else furnitures.count {
            it.postedBy == currentUser.id || (sellerProfile?.id != null && it.shopId == sellerProfile?.id)
        }
    }

    fun handleSellOrRegisterFundi() {
        when {
            isOfficialFundi -> onNavigate("fundi_dashboard")
            isOfficialSeller -> onNavigate("post_furniture")
            else -> showSupplyOnboardingModal = true
        }
    }

    fun handleApplySidebarFilters(newState: MarketFilterState) {
        filterState = newState
        when (newState.lookingFor.uppercase()) {
            "SHOPS" -> {
                shopsMode = MarketShopsMode.MADUKA
                activeSection = MarketSection.SHOPS
            }
            "MAFUNDI" -> {
                shopsMode = MarketShopsMode.MAFUNDI
                activeSection = MarketSection.SHOPS
            }
            else -> {
                if (activeSection == MarketSection.OVERVIEW || activeSection == MarketSection.AI_ARRANGER) {
                    activeSection = MarketSection.PRODUCTS
                }
            }
        }
        isMobileDrawerOpen = false
    }

    fun handleClearFilters() {
        filterState = MarketFilterState()
        searchQuery = ""
        userLocationLat = null
        userLocationLng = null
    }

    fun handleNearbyToggle() {
        if (filterState.isNearbyActive) {
            filterState = filterState.copy(isNearbyActive = false)
            userLocationLat = null
            userLocationLng = null
            return
        }
        val fallback = PlaceSuggestionEngine.findCoordinatesForPlace(
            filterState.locationQuery.ifBlank { "Sinza" }
        ) ?: (-6.7834 to 39.2665)
        userLocationLat = fallback.first
        userLocationLng = fallback.second
        filterState = filterState.copy(isNearbyActive = true)
        if (activeSection == MarketSection.OVERVIEW) {
            activeSection = MarketSection.PRODUCTS
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xFFF1F5F9))
    ) {
        val width = maxWidth
        val isMobile = width < 840.dp

        org.com.ui.components.PlatformBackHandler(enabled = isMobile && isMobileDrawerOpen) {
            isMobileDrawerOpen = false
        }

        Row(modifier = Modifier.fillMaxSize()) {
            // Unified Collapsible Sidebar (Desktop / Tablet)
            if (!isMobile && isDesktopSidebarOpen) {
                Surface(
                    modifier = Modifier
                        .width(315.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    color = Color.White,
                    shadowElevation = 4.dp,
                    border = BorderStroke(1.dp, BorderColor)
                ) {
                    RoomifyMarketSidebar(
                        activeSection = activeSection,
                        filterState = filterState,
                        user = currentUser,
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
                        onApplyFilters = ::handleApplySidebarFilters,
                        onClearFilters = ::handleClearFilters,
                        onNearbyClick = ::handleNearbyToggle,
                        onBackToRooms = onBack,
                        onSellOrRegisterFundi = ::handleSellOrRegisterFundi,
                        onNavigate = onNavigate,
                        onLogout = onLogout,
                        onClose = { isDesktopSidebarOpen = false },
                        showCloseButton = false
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
                // Top Global Market Toolbar
                Surface(
                    modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                    color = Color.White,
                    shadowElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f)
                        ) {
                            if (isMobile || !isDesktopSidebarOpen) {
                                Box {
                                    IconButton(
                                        onClick = {
                                            if (isMobile) isMobileDrawerOpen = true
                                            else isDesktopSidebarOpen = true
                                        },
                                        modifier = Modifier
                                            .size(48.dp)
                                            .background(BrandNavy.copy(alpha = 0.08f), RoundedCornerShape(12.dp))
                                    ) {
                                        Icon(
                                            Icons.Rounded.Menu,
                                            contentDescription = strings.filters,
                                            tint = BrandNavy,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                    if (filterState.hasActiveFilters) {
                                        Box(
                                            modifier = Modifier
                                                .align(Alignment.TopEnd)
                                                .size(10.dp)
                                                .clip(CircleShape)
                                                .background(BrandAmber)
                                        )
                                    }
                                }
                                Spacer(Modifier.width(10.dp))
                            }
                            Column {
                                Text(
                                    strings.marketTitle,
                                    fontWeight = FontWeight.Black,
                                    fontSize = if (isMobile) 16.sp else 18.sp,
                                    color = BrandNavy,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    activeSection.localizedLabel(strings),
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = BrandAmber,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            if (filterState.locationQuery.isNotBlank()) {
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFEEF2FF),
                                    border = BorderStroke(1.dp, BrandNavy.copy(alpha = 0.25f))
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(Icons.Rounded.LocationOn, null, tint = BrandNavy, modifier = Modifier.size(13.dp))
                                        Text(
                                            filterState.locationQuery,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandNavy,
                                            maxLines = 1
                                        )
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = strings.clearFilter,
                                            tint = BrandNavy,
                                            modifier = Modifier.size(13.dp).clickable {
                                                filterState = filterState.copy(locationQuery = "")
                                            }
                                        )
                                    }
                                }
                            }

                            if (isMobile) {
                                Button(
                                    onClick = ::handleSellOrRegisterFundi,
                                    modifier = Modifier.height(38.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MarketDarkNavy,
                                        contentColor = Color.White
                                    ),
                                    shape = RoundedCornerShape(999.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp)
                                ) {
                                    Icon(
                                        if (isOfficialFundi) Icons.Rounded.Handyman
                                        else if (isOfficialSeller) Icons.Rounded.Storefront
                                        else Icons.Rounded.AddBusiness,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                    Text(
                                        text = strings.marketSellShortCta,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            } else {
                                Button(
                                    onClick = ::handleSellOrRegisterFundi,
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                ) {
                                    Icon(
                                        if (isOfficialFundi) Icons.Rounded.Handyman
                                        else if (isOfficialSeller) Icons.Rounded.Storefront
                                        else Icons.Rounded.AddBusiness,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = when {
                                            isOfficialFundi -> strings.marketNavFundiWorkspace
                                            isOfficialSeller -> strings.marketNavSellerWorkspace
                                            else -> strings.sellOrRegisterFundiCta
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1
                                    )
                                }
                            }

                            if (currentUser != null) {
                                DashboardAccountMenu(
                                    user = currentUser,
                                    compact = isMobile,
                                    onOpenProfile = { onNavigate("profile") },
                                    onLogout = onLogout
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = BorderColor)

                val workspacePadding = when {
                    activeSection == MarketSection.MOVE_IN_KITS -> PaddingValues(0.dp)
                    isMobile && (activeSection == MarketSection.OVERVIEW || activeSection == MarketSection.PRODUCTS || (activeSection == MarketSection.MY_LISTINGS && !isOfficialSeller)) -> PaddingValues(0.dp)
                    isMobile -> PaddingValues(horizontal = 16.dp, vertical = 14.dp)
                    else -> PaddingValues(horizontal = 18.dp, vertical = 14.dp)
                }

                // Active Workspace View
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(workspacePadding)
                ) {
                    when (activeSection) {
                        MarketSection.OVERVIEW -> {
                            MarketOverviewView(
                                furnitures = furnitures,
                                currentUser = currentUser,
                                sellerProfile = sellerProfile,
                                searchQuery = searchQuery,
                                onSearchQueryChange = { searchQuery = it },
                                onSubmitSearch = { activeSection = MarketSection.PRODUCTS },
                                userLat = userLocationLat,
                                userLng = userLocationLng,
                                selectedArea = filterState.locationQuery,
                                isMobile = isMobile,
                                viewportWidth = width,
                                isLoadingProducts = isLoadingProducts,
                                productsError = productsError,
                                onRefreshProducts = onRefreshProducts,
                                onViewDetail = onViewDetail,
                                onNavigateSection = { activeSection = it },
                                onOpenShopsMode = { mode ->
                                    shopsMode = mode
                                    activeSection = MarketSection.SHOPS
                                },
                                onSelectStarterPack = { _ ->
                                    activeSection = MarketSection.MOVE_IN_KITS
                                },
                                onPostProductClick = ::handleSellOrRegisterFundi,
                                onBuyProduct = onBuyProduct,
                                onBuyKit = onBuyKit,
                                onNavigate = onNavigate
                            )
                        }
                        MarketSection.PRODUCTS -> {
                            MarketProductsView(
                                products = furnitures,
                                categories = categories,
                                filterState = filterState,
                                searchQuery = searchQuery,
                                userLat = userLocationLat,
                                userLng = userLocationLng,
                                isLoadingProducts = isLoadingProducts,
                                productsError = productsError,
                                onRefreshProducts = onRefreshProducts,
                                onSearchQueryChange = { searchQuery = it },
                                onUpdateFilterState = { filterState = it },
                                onClearFilters = ::handleClearFilters,
                                onViewDetail = onViewDetail,
                                onBuyProduct = onBuyProduct
                            )
                        }
                        MarketSection.SHOPS -> {
                            MarketShopsView(
                                shops = shops,
                                furnitures = furnitures,
                                initialMode = shopsMode,
                                onModeChange = { shopsMode = it },
                                searchQuery = searchQuery,
                                selectedArea = filterState.locationQuery,
                                verifiedOnly = filterState.verifiedOnly,
                                userLat = userLocationLat,
                                userLng = userLocationLng,
                                isLoadingShops = isLoadingShops,
                                shopsError = shopsError,
                                onRefreshShops = onRefreshShops,
                                onViewShop = onViewShop,
                                onChatWithFundi = onChatWithFundi,
                                onOpenMarketMap = { onNavigate("market_map") }
                            )
                        }
                        MarketSection.MARKET_MAP -> {
                            LaunchedEffect(Unit) { onNavigate("market_map") }
                        }
                        MarketSection.MOVE_IN_KITS -> {
                            MoveInKitsScreen(
                                onBackToMarket = { activeSection = MarketSection.OVERVIEW },
                                onBuyKit = onBuyKit,
                                onNavigate = onNavigate
                            )
                        }
                        MarketSection.AI_ARRANGER -> {
                            MarketAIArrangerView(
                                onUploadRoomPhoto = { showBlankAiVisualizer = true },
                                onSelectTemplate = { template -> selectedAiTemplate = template }
                            )
                        }
                        MarketSection.MY_LISTINGS -> {
                            if (isOfficialSeller) {
                                MarketMyListingsView(
                                    myListings = furnitures.filter {
                                        currentUser != null && (it.postedBy == currentUser.id || (sellerProfile?.id != null && it.shopId == sellerProfile?.id))
                                    },
                                    onPostNewProduct = ::handleSellOrRegisterFundi,
                                    onViewDetail = onViewDetail,
                                    onEdit = { itemToEdit = it },
                                    onDelete = { itemToDelete = it },
                                    onBoost = { itemToBoost = it },
                                    onToggleStatus = { item -> onToggleStatus?.invoke(item) }
                                )
                            } else {
                                MarketOverviewView(
                                    furnitures = furnitures,
                                    currentUser = currentUser,
                                    sellerProfile = sellerProfile,
                                    searchQuery = searchQuery,
                                    onSearchQueryChange = { searchQuery = it },
                                    onSubmitSearch = { activeSection = MarketSection.PRODUCTS },
                                    userLat = userLocationLat,
                                    userLng = userLocationLng,
                                    selectedArea = filterState.locationQuery,
                                    isMobile = isMobile,
                                    viewportWidth = width,
                                    isLoadingProducts = isLoadingProducts,
                                    productsError = productsError,
                                    onRefreshProducts = onRefreshProducts,
                                    onViewDetail = onViewDetail,
                                    onNavigateSection = { activeSection = it },
                                    onOpenShopsMode = { mode ->
                                        shopsMode = mode
                                        activeSection = MarketSection.SHOPS
                                    },
                                    onSelectStarterPack = { pack ->
                                        filterState = filterState.copy(
                                            selectedCategory = pack.targetCategoryKey,
                                            maxBudgetInput = pack.maxBudgetFilter
                                        )
                                        activeSection = MarketSection.PRODUCTS
                                    },
                                    onPostProductClick = ::handleSellOrRegisterFundi,
                                    onBuyProduct = onBuyProduct,
                                    onBuyKit = onBuyKit,
                                    onNavigate = onNavigate
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mobile Drawer Overlay (same RoomifyMarketSidebar) with smooth slide-in / slide-out transition
        AnimatedVisibility(
            visible = isMobile && isMobileDrawerOpen,
            enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
            exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it })
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.5f))
                    .clickable { isMobileDrawerOpen = false }
            ) {
                Surface(
                    modifier = Modifier
                        .width(minOf(320.dp, width * 0.82f))
                        .fillMaxHeight()
                        .align(Alignment.CenterStart)
                        .clickable(enabled = false) {},
                    shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    color = Color.White,
                    shadowElevation = 16.dp
                ) {
                    RoomifyMarketSidebar(
                        activeSection = activeSection,
                        filterState = filterState,
                        user = currentUser,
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
                        onApplyFilters = ::handleApplySidebarFilters,
                        onClearFilters = {
                            handleClearFilters()
                            isMobileDrawerOpen = false
                        },
                        onNearbyClick = {
                            handleNearbyToggle()
                            isMobileDrawerOpen = false
                        },
                        onBackToRooms = {
                            isMobileDrawerOpen = false
                            onBack()
                        },
                        onSellOrRegisterFundi = {
                            isMobileDrawerOpen = false
                            handleSellOrRegisterFundi()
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

    // Supply Onboarding Choice Modal (for guest / tenant / owner / dalali)
    if (showSupplyOnboardingModal) {
        AlertDialog(
            onDismissRequest = { showSupplyOnboardingModal = false },
            title = {
                Column {
                    Text(strings.onboardingModalTitle, fontWeight = FontWeight.Black, color = BrandNavy, fontSize = 18.sp)
                    Spacer(Modifier.height(4.dp))
                    Text(strings.onboardingModalSubtitle, fontSize = 12.5.sp, color = Color(0xFF64748B))
                }
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OnboardingOptionCard(
                        icon = Icons.Rounded.LocalShipping,
                        title = strings.onboardingMovingOutTitle,
                        subtitle = strings.onboardingMovingOutSubtitle,
                        accent = BrandAmber,
                        onClick = {
                            showSupplyOnboardingModal = false
                            onOpenSupplyOnboarding("post_furniture_moving_out")
                            onNavigate("post_furniture_moving_out")
                        }
                    )
                    OnboardingOptionCard(
                        icon = Icons.Rounded.Storefront,
                        title = strings.onboardingShopTitle,
                        subtitle = strings.onboardingShopSubtitle,
                        accent = BrandNavy,
                        onClick = {
                            showSupplyOnboardingModal = false
                            onOpenSupplyOnboarding("register:furniture_seller")
                            onNavigate("register:furniture_seller")
                        }
                    )
                    OnboardingOptionCard(
                        icon = Icons.Rounded.Handyman,
                        title = strings.onboardingFundiTitle,
                        subtitle = strings.onboardingFundiSubtitle,
                        accent = BrandGreen,
                        onClick = {
                            showSupplyOnboardingModal = false
                            onOpenSupplyOnboarding("register:fundi")
                            onNavigate("register:fundi")
                        }
                    )
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showSupplyOnboardingModal = false }) {
                    Text(strings.closeLabel, fontWeight = FontWeight.Bold, color = BrandNavy)
                }
            }
        )
    }

    // AI Visualizer Dialogs
    selectedAiTemplate?.let { tpl ->
        AIRoomArrangerDialog(
            availableRooms = rooms,
            initialFurnitureName = tpl.furnitureSet.firstOrNull(),
            onDismiss = { selectedAiTemplate = null }
        )
    }

    if (showBlankAiVisualizer) {
        AIRoomArrangerDialog(
            availableRooms = rooms,
            onDismiss = { showBlankAiVisualizer = false }
        )
    }

    // Edit Modal Dialog
    itemToEdit?.let { item ->
        var editTitle by remember(item.id) { mutableStateOf(item.title) }
        var editPrice by remember(item.id) { mutableStateOf(item.price.toLong().toString()) }
        var editDesc by remember(item.id) { mutableStateOf(item.description) }
        AlertDialog(
            onDismissRequest = { itemToEdit = null },
            title = { Text(strings.editListingTitle, fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(value = editTitle, onValueChange = { editTitle = it }, label = { Text(strings.itemTitle) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editPrice, onValueChange = { editPrice = it.filter { c -> c.isDigit() } }, label = { Text("${strings.price} (${CurrencyManager.selectedCurrency.name})") }, visualTransformation = CurrencyVisualTransformation(), singleLine = true, modifier = Modifier.fillMaxWidth())
                    OutlinedTextField(value = editDesc, onValueChange = { editDesc = it }, label = { Text(strings.description) }, minLines = 2, maxLines = 4, modifier = Modifier.fillMaxWidth())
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
                ) { Text(strings.saveLabel) }
            },
            dismissButton = { OutlinedButton(onClick = { itemToEdit = null }) { Text(strings.cancel) } }
        )
    }

    // Delete Confirmation Dialog
    itemToDelete?.let { item ->
        AlertDialog(
            onDismissRequest = { itemToDelete = null },
            title = { Text(strings.deleteListingTitle, fontWeight = FontWeight.Bold) },
            text = { Text(strings.deleteListingConfirm(item.title)) },
            confirmButton = {
                Button(
                    onClick = {
                        onDeleteFurniture?.invoke(item)
                        itemToDelete = null
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                ) { Text(strings.delete) }
            },
            dismissButton = { OutlinedButton(onClick = { itemToDelete = null }) { Text(strings.cancel) } }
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
                    } catch (e: CancellationException) {
                        throw e
                    } catch (_: Exception) {}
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
private fun OnboardingOptionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    accent: Color,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(22.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = BrandNavy)
                Text(subtitle, fontSize = 11.5.sp, color = Color(0xFF64748B))
            }
            Icon(Icons.Default.ChevronRight, contentDescription = null, tint = accent)
        }
    }
}

// ============================================================
// WORKSPACE VIEW 1: OVERVIEW VIEW
// ============================================================

@Composable
private fun MarketConnectionErrorCard(
    title: String,
    subtitle: String,
    retryLabel: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, BorderColor),
        modifier = modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFFEE2E2)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Rounded.WifiOff,
                    contentDescription = null,
                    tint = Color(0xFFDC2626),
                    modifier = Modifier.size(24.dp)
                )
            }
            Text(
                title,
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = BrandNavy,
                textAlign = TextAlign.Center
            )
            Text(
                subtitle,
                fontSize = 12.sp,
                color = Color(0xFF64748B),
                textAlign = TextAlign.Center
            )
            Button(
                onClick = onRetry,
                modifier = Modifier.height(38.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MarketDarkNavy,
                    contentColor = Color.White
                ),
                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 0.dp)
            ) {
                Icon(Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(retryLabel, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, maxLines = 1)
            }
        }
    }
}

@Composable
private fun MarketSearchBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onSearchSubmit: (() -> Unit)? = null,
    placeholderText: String = LocalRoomifyStrings.current.marketSearchBarPlaceholder,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(44.dp),
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Search,
                contentDescription = null,
                tint = Color(0xFF64748B),
                modifier = Modifier.size(20.dp)
            )
            Spacer(Modifier.width(8.dp))
            BasicTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { onSearchSubmit?.invoke() }),
                textStyle = TextStyle(
                    fontSize = 13.5.sp,
                    color = BrandNavy,
                    fontWeight = FontWeight.Medium
                ),
                cursorBrush = SolidColor(BrandNavy),
                modifier = Modifier.weight(1f),
                decorationBox = { innerTextField ->
                    Box(contentAlignment = Alignment.CenterStart) {
                        if (query.isEmpty()) {
                            Text(
                                text = placeholderText,
                                fontSize = 13.5.sp,
                                color = Color(0xFF94A3B8),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        innerTextField()
                    }
                }
            )
            if (query.isNotEmpty()) {
                IconButton(
                    onClick = { onQueryChange("") },
                    modifier = Modifier.size(28.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = Color(0xFF64748B),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun MarketOverviewView(
    furnitures: List<Furniture>,
    currentUser: User?,
    sellerProfile: Shop?,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onSubmitSearch: () -> Unit,
    userLat: Double?,
    userLng: Double?,
    selectedArea: String,
    isMobile: Boolean = false,
    viewportWidth: Dp = 1024.dp,
    isLoadingProducts: Boolean = false,
    productsError: String? = null,
    onRefreshProducts: () -> Unit = {},
    onViewDetail: (Furniture) -> Unit,
    onNavigateSection: (MarketSection) -> Unit,
    onOpenShopsMode: (MarketShopsMode) -> Unit = { onNavigateSection(MarketSection.SHOPS) },
    onSelectStarterPack: (StarterPackSpec) -> Unit,
    onPostProductClick: () -> Unit,
    onBuyProduct: ((Furniture) -> Unit)? = null,
    onBuyKit: ((org.com.model.MoveInKit) -> Unit)? = null,
    onNavigate: (String) -> Unit = {}
) {
    val strings = LocalRoomifyStrings.current
    val activeCurrency = CurrencyManager.selectedCurrency
    val activePromo = rememberActiveSeasonalCampaign("FURNITURE_MARKET")
    val sectionHorizontalMod = if (isMobile) Modifier.padding(horizontal = 16.dp) else Modifier

    val sponsoredItems = remember(furnitures) { furnitures.filter { it.isBoosted } }
    val recentItems = remember(furnitures) { furnitures.sortedByDescending { it.id ?: 0L }.take(8) }

    val starterPacks = remember(strings) {
        listOf(
            StarterPackSpec(
                id = "single_room",
                kitId = "kit_1",
                title = strings.marketPackSingleRoom,
                description = strings.marketPackSingleRoomDesc,
                targetCategoryKey = "BEDS",
                fallbackEstimateTzs = 420_000.0,
                maxBudgetFilter = "500000",
                keywords = listOf("bed", "kitanda", "godoro", "mattress", "pazia", "curtain", "meza", "table"),
                icon = Icons.Rounded.SingleBed,
                accent = Color(0xFF1E3A8A)
            ),
            StarterPackSpec(
                id = "self_contained",
                kitId = "kit_2",
                title = strings.marketPackSelfContained,
                description = strings.marketPackSelfContainedDesc,
                targetCategoryKey = "ALL",
                fallbackEstimateTzs = 890_000.0,
                maxBudgetFilter = "1000000",
                keywords = listOf("bed", "kitanda", "kabati", "wardrobe", "desk", "dawati", "jiko", "cooker"),
                icon = Icons.Rounded.Apartment,
                accent = Color(0xFF047857)
            ),
            StarterPackSpec(
                id = "living_room",
                kitId = "kit_3",
                title = strings.marketPackLivingRoom,
                description = strings.marketPackLivingRoomDesc,
                targetCategoryKey = "SOFAS",
                fallbackEstimateTzs = 1_150_000.0,
                maxBudgetFilter = "1500000",
                keywords = listOf("sofa", "meza", "table", "carpet", "zulia", "tv"),
                icon = Icons.Rounded.Weekend,
                accent = Color(0xFFB45309)
            )
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .then(if (isMobile) Modifier.padding(vertical = 14.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Compact Search Bar on Overview (typing switches straight to Products tab)
        MarketSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            onSearchSubmit = onSubmitSearch,
            modifier = Modifier
                .fillMaxWidth()
                .then(sectionHorizontalMod)
        )

        // Single Compact Merged Hero Banner
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .then(sectionHorizontalMod)
                .clip(RoundedCornerShape(18.dp))
                .background(
                    Brush.horizontalGradient(listOf(BrandNavy, BrandIndigo))
                )
                .padding(horizontal = 18.dp, vertical = 16.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = BrandAmber,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        text = strings.marketHeroBadge,
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.5.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = strings.marketHeroTitle,
                    fontWeight = FontWeight.Black,
                    fontSize = 18.sp,
                    color = Color.White,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = strings.marketHeroSubtitle,
                    fontSize = 11.5.sp,
                    color = Color.White.copy(alpha = 0.88f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Mobile Feature Discovery Bar (< 840.dp only)
        if (isMobile) {
            val quickLinks = listOf(
                Triple(strings.marketQuickMap, Icons.Rounded.Map) { onNavigate("market_map") },
                Triple(strings.marketQuickShops, Icons.Rounded.Storefront) { onOpenShopsMode(MarketShopsMode.MADUKA) },
                Triple(strings.marketQuickMafundi, Icons.Rounded.Handyman) { onOpenShopsMode(MarketShopsMode.MAFUNDI) },
                Triple(strings.marketQuickAiVisualizer, Icons.Rounded.AutoAwesome) { onNavigateSection(MarketSection.AI_ARRANGER) }
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(quickLinks) { (label, icon, action) ->
                    Surface(
                        onClick = action,
                        shape = RoundedCornerShape(999.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderColor),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.height(36.dp).padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = null,
                                tint = MarketDarkNavy,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarketDarkNavy,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }

        // Seller Performance Summary Card (Sellers / Fundis / Admins only)
        if (currentUser?.canManageMarketplace() == true && sellerProfile != null) {
            Card(
                modifier = Modifier.fillMaxWidth().then(sectionHorizontalMod),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BorderColor)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text(strings.marketSellerSummaryTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                            Text(sellerProfile.name, fontSize = 11.5.sp, color = Color(0xFF64748B))
                        }
                        if (sellerProfile.verified) {
                            Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = if (sellerProfile.isPhysicalVerified) strings.physicalShopVerifiedBadge else strings.workshopVerifiedShort,
                                    color = BrandGreen,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        SellerMetricBadge(strings.marketMetricYourItems, "${furnitures.count { it.postedBy == currentUser.id }}", Icons.Rounded.Inventory2, Modifier.weight(1f))
                        SellerMetricBadge(strings.marketMetricViews, "${sellerProfile.viewsCount}", Icons.Rounded.Visibility, Modifier.weight(1f))
                        SellerMetricBadge(strings.marketMetricWhatsApp, "${sellerProfile.whatsappClicks}", Icons.Rounded.Chat, Modifier.weight(1f))
                        SellerMetricBadge(strings.marketMetricCalls, "${sellerProfile.callClicks}", Icons.Rounded.Call, Modifier.weight(1f))
                        SellerMetricBadge(strings.marketMetricInquiries, "${sellerProfile.inquiriesCount}", Icons.Rounded.MarkEmailUnread, Modifier.weight(1f))
                    }
                }
            }
        }

        // Featured & Sponsored Section — STRICTLY HIDDEN when sponsored count is 0
        if (sponsoredItems.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().then(sectionHorizontalMod),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(strings.marketFeaturedTitle, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = BrandNavy)
                        Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(6.dp)) {
                            Text(
                                strings.marketSponsoredBadge,
                                color = BrandAmber,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                    TextButton(onClick = { onNavigateSection(MarketSection.PRODUCTS) }) {
                        Text(strings.viewAll, color = BrandIndigo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }

                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = if (isMobile) PaddingValues(horizontal = 16.dp) else PaddingValues(0.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(sponsoredItems) { item ->
                        FurnitureCard(
                            furniture = item,
                            userLat = userLat,
                            userLng = userLng,
                            selectedArea = selectedArea,
                            onBuyNow = onBuyProduct,
                            onClick = { onViewDetail(item) }
                        )
                    }
                }
            }
        }

        // Move-In Starter Packs (Vifurushi vya Kuanzia Maisha)
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().then(sectionHorizontalMod),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(strings.marketStarterPacksTitle, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = BrandNavy)
                    Text(strings.marketStarterPacksSubtitle, fontSize = 12.sp, color = Color(0xFF64748B))
                }
                TextButton(onClick = { onNavigateSection(MarketSection.MOVE_IN_KITS) }) {
                    Text(strings.viewAll, color = BrandIndigo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isWide = maxWidth >= 840.dp
                val kitCardWidth = if (viewportWidth < 330.dp) (viewportWidth - 40.dp).coerceAtLeast(248.dp) else 286.dp

                if (isWide) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        starterPacks.forEach { pack ->
                            val kit = org.com.model.MoveInKitsRepository.getKitById(pack.kitId)
                            val kitPrice = kit?.priceTzs ?: pack.fallbackEstimateTzs

                            Surface(
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, BorderColor),
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(pack.accent.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(pack.icon, contentDescription = null, tint = pack.accent, modifier = Modifier.size(22.dp))
                                        }
                                        Text(pack.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = MarketDarkNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(pack.description, fontSize = 11.5.sp, color = Color(0xFF475569), maxLines = 2, overflow = TextOverflow.Ellipsis)

                                    HorizontalDivider(color = BorderColor)

                                    // Price on its own row
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(strings.marketPackEstimatedTotal, fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(CurrencyManager.formatPrice(kitPrice, activeCurrency), fontWeight = FontWeight.Black, fontSize = 15.sp, color = MarketDarkNavy)
                                    }

                                    // Action buttons on the row below
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { kit?.let { onBuyKit?.invoke(it) } },
                                            modifier = Modifier.weight(1.2f).height(34.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MarketDarkNavy, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 4.dp)
                                        ) {
                                            Icon(Icons.Rounded.ShoppingBag, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                strings.marketKitBuyCta,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { onSelectStarterPack(pack) },
                                            modifier = Modifier.weight(1f).height(34.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MarketDarkNavy),
                                            contentPadding = PaddingValues(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                strings.marketKitViewItemsCta,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MarketDarkNavy,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                } else {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = if (isMobile) PaddingValues(horizontal = 16.dp) else PaddingValues(0.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(starterPacks) { pack ->
                            val kit = org.com.model.MoveInKitsRepository.getKitById(pack.kitId)
                            val kitPrice = kit?.priceTzs ?: pack.fallbackEstimateTzs

                            Surface(
                                modifier = Modifier.width(kitCardWidth),
                                shape = RoundedCornerShape(16.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, BorderColor),
                                shadowElevation = 2.dp
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxWidth().padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Box(
                                            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(12.dp)).background(pack.accent.copy(alpha = 0.12f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(pack.icon, contentDescription = null, tint = pack.accent, modifier = Modifier.size(22.dp))
                                        }
                                        Text(pack.title, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = MarketDarkNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }
                                    Text(pack.description, fontSize = 11.5.sp, color = Color(0xFF475569), maxLines = 2, overflow = TextOverflow.Ellipsis)

                                    HorizontalDivider(color = BorderColor)

                                    // Price on its own row
                                    Column(modifier = Modifier.fillMaxWidth()) {
                                        Text(strings.marketPackEstimatedTotal, fontSize = 10.sp, color = Color(0xFF64748B))
                                        Text(CurrencyManager.formatPrice(kitPrice, activeCurrency), fontWeight = FontWeight.Black, fontSize = 15.sp, color = MarketDarkNavy)
                                    }

                                    // Action buttons on the row below
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Button(
                                            onClick = { kit?.let { onBuyKit?.invoke(it) } },
                                            modifier = Modifier.weight(1.2f).height(34.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MarketDarkNavy, contentColor = Color.White),
                                            contentPadding = PaddingValues(horizontal = 4.dp)
                                        ) {
                                            Icon(Icons.Rounded.ShoppingBag, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                strings.marketKitBuyCta,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }

                                        OutlinedButton(
                                            onClick = { onSelectStarterPack(pack) },
                                            modifier = Modifier.weight(1f).height(34.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, MarketDarkNavy),
                                            contentPadding = PaddingValues(horizontal = 4.dp)
                                        ) {
                                            Text(
                                                strings.marketKitViewItemsCta,
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MarketDarkNavy,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Recent Products Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth().then(sectionHorizontalMod),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.marketRecentProductsTitle, fontWeight = FontWeight.Bold, fontSize = 15.5.sp, color = BrandNavy)
                if (recentItems.isNotEmpty()) {
                    TextButton(onClick = { onNavigateSection(MarketSection.PRODUCTS) }) {
                        Text(strings.viewAll, color = BrandIndigo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }
            if (isLoadingProducts && recentItems.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth().then(sectionHorizontalMod)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MarketDarkNavy,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            } else if (recentItems.isEmpty() && productsError != null) {
                MarketConnectionErrorCard(
                    title = strings.marketConnectionIssue,
                    subtitle = strings.marketMapErrorSubtitle,
                    retryLabel = strings.marketMapRetryCta,
                    onRetry = onRefreshProducts,
                    modifier = sectionHorizontalMod
                )
            } else if (recentItems.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth().then(sectionHorizontalMod)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                                .background(MarketDarkNavy.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Inventory2,
                                contentDescription = null,
                                tint = MarketDarkNavy,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Text(
                            strings.marketNoProductsTitle,
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                            color = MarketDarkNavy,
                            textAlign = TextAlign.Center
                        )
                        Text(
                            strings.marketEmptyOverviewSubtitle,
                            fontSize = 12.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(top = 4.dp)
                        ) {
                            OutlinedButton(
                                onClick = onRefreshProducts,
                                modifier = Modifier.height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.dp, MarketDarkNavy),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    tint = MarketDarkNavy,
                                    modifier = Modifier.size(15.dp)
                                )
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    strings.marketRefreshCta,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarketDarkNavy,
                                    maxLines = 1
                                )
                            }
                            Button(
                                onClick = onPostProductClick,
                                modifier = Modifier.height(38.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MarketDarkNavy,
                                    contentColor = Color.White
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp)
                            ) {
                                Text(
                                    strings.marketPostItemShortCta,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            } else if (isMobile) {
                val columns = if (viewportWidth < 520.dp) 1 else 2
                Column(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    recentItems.chunked(columns).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    FurnitureCard(
                                        furniture = item,
                                        userLat = userLat,
                                        userLng = userLng,
                                        selectedArea = selectedArea,
                                        fillWidth = true,
                                        compactGrid = columns == 2 && viewportWidth < 480.dp,
                                        onBuyNow = onBuyProduct,
                                        onClick = { onViewDetail(item) }
                                    )
                                }
                            }
                            if (columns == 2 && rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(recentItems) { item ->
                        FurnitureCard(
                            furniture = item,
                            userLat = userLat,
                            userLng = userLng,
                            selectedArea = selectedArea,
                            onBuyNow = onBuyProduct,
                            onClick = { onViewDetail(item) }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun SellerMetricBadge(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(modifier = modifier, shape = RoundedCornerShape(10.dp), color = SurfaceLight, border = BorderStroke(1.dp, BorderColor)) {
        Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Icon(icon, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(16.dp))
            Text(value, fontWeight = FontWeight.Black, fontSize = 15.sp, color = BrandNavy)
            Text(title, fontSize = 9.5.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis, textAlign = TextAlign.Center)
        }
    }
}

// ============================================================
// WORKSPACE VIEW 2: PRODUCTS VIEW (with inline compact filter bar)
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketProductsView(
    products: List<Furniture>,
    categories: List<CategoryChipItem>,
    filterState: MarketFilterState,
    searchQuery: String,
    userLat: Double?,
    userLng: Double?,
    isLoadingProducts: Boolean = false,
    productsError: String? = null,
    onRefreshProducts: () -> Unit = {},
    onSearchQueryChange: (String) -> Unit,
    onUpdateFilterState: (MarketFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onBuyProduct: ((Furniture) -> Unit)? = null
) {
    val strings = LocalRoomifyStrings.current
    val isAllSelected = (filterState.selectedCategory.equals("ALL", true) || filterState.selectedCategory.equals("Zote", true)) && searchQuery.isBlank()

    val filtered = remember(products, filterState.selectedCategory, searchQuery) {
        products.filter { item ->
            val catMatch = matchesCategoryKey(item.category, item.title, filterState.selectedCategory)
            val q = searchQuery.trim()
            val qMatch = q.isBlank() ||
                item.title.contains(q, ignoreCase = true) ||
                (item.description?.contains(q, ignoreCase = true) == true) ||
                (item.ownerName?.contains(q, ignoreCase = true) == true) ||
                (item.address?.contains(q, ignoreCase = true) == true) ||
                (item.resolvedMtaa.contains(q, ignoreCase = true)) ||
                (item.category.contains(q, ignoreCase = true))
            catMatch && qMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        // Full-width search bar below header & above category chips
        MarketSearchBar(
            query = searchQuery,
            onQueryChange = onSearchQueryChange,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp)
        )

        // Horizontal Category Pills with responsive scroll arrow (hidden on < 840.dp)
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val isSmallScreen = maxWidth < 840.dp
            val listState = rememberLazyListState()
            val coroutineScope = rememberCoroutineScope()

            if (isSmallScreen) {
                LazyRow(
                    state = listState,
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp)
                ) {
                    items(categories) { cat ->
                        val isSelected = cat.key.equals(filterState.selectedCategory, ignoreCase = true)
                        FilterChip(
                            selected = isSelected,
                            onClick = { onUpdateFilterState(filterState.copy(selectedCategory = cat.key)) },
                            leadingIcon = {
                                Icon(
                                    cat.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = if (isSelected) Color.White else BrandNavy
                                )
                            },
                            label = {
                                Text(
                                    marketCategoryLabel(cat.key, strings),
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    fontSize = 12.sp
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = BrandNavy,
                                selectedLabelColor = Color.White,
                                containerColor = Color.White,
                                labelColor = Color(0xFF334155)
                            )
                        )
                    }
                }
            } else {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    LazyRow(
                        state = listState,
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        contentPadding = PaddingValues(end = 8.dp)
                    ) {
                        items(categories) { cat ->
                            val isSelected = cat.key.equals(filterState.selectedCategory, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { onUpdateFilterState(filterState.copy(selectedCategory = cat.key)) },
                                leadingIcon = {
                                    Icon(
                                        cat.icon,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (isSelected) Color.White else BrandNavy
                                    )
                                },
                                label = {
                                    Text(
                                        marketCategoryLabel(cat.key, strings),
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        fontSize = 12.sp
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = BrandNavy,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color.White,
                                    labelColor = Color(0xFF334155)
                                )
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .clickable {
                                coroutineScope.launch {
                                    try {
                                        val nextIndex = (listState.firstVisibleItemIndex + 2).coerceAtMost(categories.size - 1)
                                        listState.animateScrollToItem(nextIndex)
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (_: Exception) {}
                                }
                            },
                        shape = RoundedCornerShape(10.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = "More categories",
                                tint = BrandNavy,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }

        // Count & Quick Reset Row
        if (filtered.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    strings.marketItemsAvailableCount(filtered.size),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandNavy
                )
                if (!isAllSelected || searchQuery.isNotBlank()) {
                    TextButton(
                        onClick = {
                            onSearchQueryChange("")
                            onClearFilters()
                        },
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp)
                    ) {
                        Text(strings.clearSearch, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            if (isLoadingProducts && products.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(
                            color = MarketDarkNavy,
                            strokeWidth = 2.5.dp,
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            } else if (productsError != null && products.isEmpty()) {
                MarketConnectionErrorCard(
                    title = strings.marketConnectionIssue,
                    subtitle = strings.marketMapErrorSubtitle,
                    retryLabel = strings.marketMapRetryCta,
                    onRetry = onRefreshProducts,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 16.dp)
                )
            } else {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 16.dp)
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
                            Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                        }

                        if (searchQuery.isNotBlank()) {
                            Text(strings.marketNoProductsTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy, textAlign = TextAlign.Center)
                            Text(strings.marketNoProductsSubtitle, fontSize = 12.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                            OutlinedButton(
                                onClick = { onSearchQueryChange("") },
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text(strings.clearSearch, fontWeight = FontWeight.Bold, color = BrandNavy)
                            }
                        } else if (isAllSelected) {
                            Text(strings.marketNoProductsListedYet, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy, textAlign = TextAlign.Center)
                        } else {
                            Text(strings.marketNoProductsTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy, textAlign = TextAlign.Center)
                            Text(strings.marketNoProductsSubtitle, fontSize = 12.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                            OutlinedButton(onClick = onClearFilters, shape = RoundedCornerShape(10.dp)) {
                                Text(strings.clearFilter, fontWeight = FontWeight.Bold, color = BrandNavy)
                            }
                        }
                    }
                }
            }
        } else {
            BoxWithConstraints(modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp)) {
                val gridColumns = when {
                    maxWidth < 520.dp -> GridCells.Fixed(1)
                    maxWidth < 840.dp -> GridCells.Fixed(2)
                    else -> GridCells.Adaptive(minSize = 248.dp)
                }
                val isCompactGrid = maxWidth in 520.dp..640.dp
                LazyVerticalGrid(
                    columns = gridColumns,
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filtered) { item ->
                        FurnitureCard(
                            furniture = item,
                            userLat = userLat,
                            userLng = userLng,
                            selectedArea = filterState.locationQuery,
                            fillWidth = true,
                            compactGrid = isCompactGrid,
                            onBuyNow = onBuyProduct,
                            onClick = { onViewDetail(item) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactNumericField(
    value: String,
    onValueChange: (String) -> Unit,
    placeholder: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.height(36.dp),
        shape = RoundedCornerShape(8.dp),
        color = SurfaceLight,
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Box(
            modifier = Modifier.fillMaxSize().padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            if (value.isEmpty()) {
                Text(placeholder, fontSize = 11.sp, color = Color(0xFF94A3B8), maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            BasicTextField(
                value = value,
                onValueChange = onValueChange,
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                textStyle = TextStyle(color = BrandNavy, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold),
                cursorBrush = SolidColor(BrandNavy),
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

// ============================================================
// WORKSPACE VIEW 3: SHOPS & CRAFTSMEN VIEW
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketShopsView(
    shops: List<Shop>,
    furnitures: List<Furniture>,
    initialMode: MarketShopsMode,
    onModeChange: (MarketShopsMode) -> Unit,
    searchQuery: String,
    selectedArea: String,
    verifiedOnly: Boolean,
    userLat: Double?,
    userLng: Double?,
    isLoadingShops: Boolean = false,
    shopsError: String? = null,
    onRefreshShops: () -> Unit = {},
    onViewShop: (Shop) -> Unit,
    onChatWithFundi: ((Shop) -> Unit)? = null,
    onOpenMarketMap: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    var currentMode by remember(initialMode) { mutableStateOf(initialMode) }
    var selectedTradeKey by remember { mutableStateOf("ALL") }

    val (mafundiList, realShopsList) = remember(shops) {
        shops.partition {
            "Fundi / Service".equals(it.sellerCategory, ignoreCase = true) ||
                (it.sellerCategory?.contains("Fundi", ignoreCase = true) == true) ||
                (it.sellerCategory?.contains("Service", ignoreCase = true) == true)
        }
    }

    val filteredShops = remember(realShopsList, searchQuery, selectedArea, verifiedOnly) {
        realShopsList.filter { shop ->
            val qMatch = searchQuery.isBlank() ||
                shop.name.contains(searchQuery, ignoreCase = true) ||
                shop.resolvedMtaa.contains(searchQuery, ignoreCase = true) ||
                (shop.address?.contains(searchQuery, ignoreCase = true) == true) ||
                (shop.sellerCategory?.contains(searchQuery, ignoreCase = true) == true)
            val aMatch = selectedArea.isBlank() || selectedArea.equals("All Areas", true) ||
                shop.resolvedMtaa.contains(selectedArea, true) ||
                (shop.address?.contains(selectedArea, true) == true)
            val vMatch = !verifiedOnly || shop.verified
            qMatch && aMatch && vMatch
        }
    }

    val filteredMafundi = remember(mafundiList, searchQuery, selectedArea, selectedTradeKey, verifiedOnly) {
        mafundiList.filter { fundi ->
            val qMatch = searchQuery.isBlank() ||
                fundi.name.contains(searchQuery, ignoreCase = true) ||
                fundi.description.contains(searchQuery, ignoreCase = true) ||
                fundi.resolvedMtaa.contains(searchQuery, ignoreCase = true)
            val aMatch = selectedArea.isBlank() || selectedArea.equals("All Areas", true) ||
                fundi.resolvedMtaa.contains(selectedArea, true) ||
                (fundi.address?.contains(selectedArea, true) == true)
            val catLow = fundi.sellerCategory.orEmpty().lowercase()
            val tradeMatch = when (selectedTradeKey) {
                "CARPENTER" -> catLow.contains("mbao") || catLow.contains("carp") || catLow.contains("seremala")
                "ELECTRICIAN" -> catLow.contains("umeme") || catLow.contains("electr")
                "PLUMBER" -> catLow.contains("bomba") || catLow.contains("plumb")
                "PAINTER" -> catLow.contains("rangi") || catLow.contains("paint")
                "DECOR" -> catLow.contains("mapambo") || catLow.contains("decor")
                else -> true
            }
            val vMatch = !verifiedOnly || fundi.verified
            qMatch && aMatch && tradeMatch && vMatch
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (currentMode == MarketShopsMode.MADUKA) "${strings.shopsHeadingTitle} (${filteredShops.size})"
                else "${strings.mafundiHeadingTitle} (${filteredMafundi.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 15.5.sp,
                color = BrandNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            Button(
                onClick = onOpenMarketMap,
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
            ) {
                Icon(Icons.Rounded.Map, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(strings.marketNavMap, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }
        }

        // Mode Selector Tabs
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderColor)
        ) {
            Row(modifier = Modifier.fillMaxWidth().padding(4.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Surface(
                    onClick = {
                        currentMode = MarketShopsMode.MADUKA
                        onModeChange(MarketShopsMode.MADUKA)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = if (currentMode == MarketShopsMode.MADUKA) BrandNavy else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Storefront, null, tint = if (currentMode == MarketShopsMode.MADUKA) Color.White else BrandNavy, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${strings.marketChipShops} (${realShopsList.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (currentMode == MarketShopsMode.MADUKA) Color.White else BrandNavy
                        )
                    }
                }
                Surface(
                    onClick = {
                        currentMode = MarketShopsMode.MAFUNDI
                        onModeChange(MarketShopsMode.MAFUNDI)
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(9.dp),
                    color = if (currentMode == MarketShopsMode.MAFUNDI) BrandNavy else Color.Transparent
                ) {
                    Row(
                        modifier = Modifier.padding(vertical = 10.dp),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Handyman, null, tint = if (currentMode == MarketShopsMode.MAFUNDI) Color.White else BrandNavy, modifier = Modifier.size(17.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "${strings.marketChipMafundi} (${mafundiList.size})",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            color = if (currentMode == MarketShopsMode.MAFUNDI) Color.White else BrandNavy
                        )
                    }
                }
            }
        }

        if (currentMode == MarketShopsMode.MADUKA) {
            if (filteredShops.isEmpty()) {
                if (isLoadingShops && shops.isEmpty()) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MarketDarkNavy,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                } else if (shopsError != null && shops.isEmpty()) {
                    MarketConnectionErrorCard(
                        title = strings.marketConnectionIssue,
                        subtitle = strings.marketMapErrorSubtitle,
                        retryLabel = strings.marketMapRetryCta,
                        onRetry = onRefreshShops,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp).clip(CircleShape).background(BrandNavy.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                            }
                            Text(strings.noShopsFoundTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
                            Text(strings.noShopsFoundSubtitle, fontSize = 12.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 290.dp),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredShops) { shop ->
                        val distanceKm = PlaceSuggestionEngine.estimateDistanceKm(userLat, userLng, selectedArea, shop.address, shop.latitude, shop.longitude)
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
                                            RoomifyImage(url = shop.fullImageUrls.first(), contentDescription = shop.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(26.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(shop.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                            if (shop.verified) {
                                                Icon(Icons.Default.Verified, contentDescription = strings.physicalShopVerifiedBadge, tint = BrandGreen, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Text(
                                            text = buildString {
                                                append(shop.resolvedMtaa)
                                                if (distanceKm != null) append(" • ~$distanceKm km")
                                            },
                                            fontSize = 11.5.sp,
                                            color = Color(0xFF64748B),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }

                                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    if (shop.isPhysicalVerified) {
                                        SmallMarketPill(strings.physicalShopVerifiedBadge, Color(0xFFDCFCE7), BrandGreen)
                                    }
                                    if (shop.freeDelivery) {
                                        SmallMarketPill(strings.deliveryFreeBadge, Color(0xFFDCFCE7), BrandGreen)
                                    } else if (shop.deliveryAvailable) {
                                        SmallMarketPill(strings.deliveryAvailableShort, Color(0xFFF1F5F9), Color(0xFF334155))
                                    }
                                    if (shop.assemblyIncluded) {
                                        SmallMarketPill(strings.assemblyIncludedBadge, Color(0xFFE0F2FE), Color(0xFF0369A1))
                                    }
                                    if (shop.payOnDelivery) {
                                        SmallMarketPill(strings.payOnDeliveryBadge, Color(0xFFFEF3C7), Color(0xFF92400E))
                                    }
                                    if (shop.installmentsAccepted) {
                                        SmallMarketPill(strings.installmentsAcceptedBadge, Color(0xFFF3E8FF), Color(0xFF6B21A8))
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val waUrl = shop.buildWhatsAppUrl(strings, isFundi = false)
                                    if (waUrl != null) {
                                        Button(
                                            onClick = {
                                                shop.id?.let { id -> scope.launch { try { RoomifyApi.trackShopEvent(id, "whatsapp") } catch (e: CancellationException) { throw e } catch (_: Exception) {} } }
                                                uriHandler.openUri(waUrl)
                                            },
                                            modifier = Modifier.weight(1.1f).height(36.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.whatsappLabel, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                        }
                                    }
                                    if (!shop.contactPhone.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                shop.id?.let { id -> scope.launch { try { RoomifyApi.trackShopEvent(id, "call") } catch (e: CancellationException) { throw e } catch (_: Exception) {} } }
                                                uriHandler.openUri("tel:${shop.contactPhone}")
                                            },
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, BrandNavy),
                                            contentPadding = PaddingValues(horizontal = 8.dp)
                                        ) {
                                            Icon(Icons.Default.Call, null, tint = BrandNavy, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.callNowLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandNavy, maxLines = 1)
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            val tradeChips = listOf(
                "ALL" to strings.tradeFilterAll,
                "CARPENTER" to strings.tradeFilterCarpenter,
                "ELECTRICIAN" to strings.tradeFilterElectrician,
                "PLUMBER" to strings.tradeFilterPlumber,
                "PAINTER" to strings.tradeFilterPainter,
                "DECOR" to strings.tradeFilterDecor
            )
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(tradeChips) { (key, label) ->
                    val selected = selectedTradeKey == key
                    FilterChip(
                        selected = selected,
                        onClick = { selectedTradeKey = key },
                        label = { Text(label, fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium) },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = BrandNavy, selectedLabelColor = Color.White, containerColor = Color.White)
                    )
                }
            }

            if (filteredMafundi.isEmpty()) {
                if (isLoadingShops && shops.isEmpty()) {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                    ) {
                        Box(
                            modifier = Modifier.fillMaxWidth().padding(28.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = MarketDarkNavy,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                    }
                } else if (shopsError != null && shops.isEmpty()) {
                    MarketConnectionErrorCard(
                        title = strings.marketConnectionIssue,
                        subtitle = strings.marketMapErrorSubtitle,
                        retryLabel = strings.marketMapRetryCta,
                        onRetry = onRefreshShops,
                        modifier = Modifier.padding(vertical = 16.dp)
                    )
                } else {
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        modifier = Modifier.fillMaxWidth().padding(vertical = 16.dp)
                    ) {
                        Column(
                            modifier = Modifier.padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier.size(52.dp).clip(CircleShape).background(BrandNavy.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Handyman, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                            }
                            Text(strings.noFundisFoundMarketTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
                            Text(strings.noFundisFoundMarketSubtitle, fontSize = 12.5.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                        }
                    }
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 290.dp),
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(filteredMafundi) { fundi ->
                        val distanceKm = PlaceSuggestionEngine.estimateDistanceKm(userLat, userLng, selectedArea, fundi.address, fundi.latitude, fundi.longitude)
                        val portfolioThumbs = (fundi.fullPortfolioUrls + furnitures.filter { it.shopId == fundi.id }.mapNotNull { it.firstImageUrl }).distinct().take(3)
                        Card(
                            onClick = { onViewShop(fundi) },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Color.White),
                            border = BorderStroke(1.dp, BorderColor)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    Box(
                                        modifier = Modifier.size(52.dp).clip(CircleShape).background(BrandAmber.copy(alpha = 0.15f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (fundi.fullImageUrls.isNotEmpty()) {
                                            RoomifyImage(url = fundi.fullImageUrls.first(), contentDescription = fundi.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                        } else {
                                            Icon(Icons.Rounded.Handyman, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(26.dp))
                                        }
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                            Text(fundi.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f, fill = false))
                                            if (fundi.verified) {
                                                Icon(Icons.Default.Verified, contentDescription = strings.physicalShopVerifiedBadge, tint = BrandGreen, modifier = Modifier.size(15.dp))
                                            }
                                        }
                                        Text(fundi.sellerCategory ?: strings.marketChipMafundi, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandAmber, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            text = buildString {
                                                append(fundi.resolvedMtaa)
                                                if (distanceKm != null) append(" • ~$distanceKm km")
                                            },
                                            fontSize = 11.sp,
                                            color = Color(0xFF64748B),
                                            maxLines = 1
                                        )
                                    }
                                }

                                if (fundi.isPhysicalVerified) {
                                    SmallMarketPill(strings.physicalShopVerifiedBadge, Color(0xFFDCFCE7), BrandGreen)
                                }

                                if (fundi.description.isNotBlank()) {
                                    Text(fundi.description, fontSize = 12.sp, color = Color(0xFF475569), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                }

                                // Completed Work Portfolio preview strip
                                if (portfolioThumbs.isNotEmpty()) {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(strings.completedWorkPortfolioTitle, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            portfolioThumbs.forEach { url ->
                                                Box(
                                                    modifier = Modifier.size(54.dp).clip(RoundedCornerShape(8.dp)).background(Color(0xFFF1F5F9))
                                                ) {
                                                    RoomifyImage(url = url, contentDescription = fundi.name, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                                                }
                                            }
                                        }
                                    }
                                }

                                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    val waUrl = fundi.buildWhatsAppUrl(strings, isFundi = true)
                                    if (waUrl != null) {
                                        Button(
                                            onClick = {
                                                fundi.id?.let { id -> scope.launch { try { RoomifyApi.trackShopEvent(id, "whatsapp") } catch (e: CancellationException) { throw e } catch (_: Exception) {} } }
                                                uriHandler.openUri(waUrl)
                                            },
                                            modifier = Modifier.weight(1.1f).height(36.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                            shape = RoundedCornerShape(8.dp),
                                            contentPadding = PaddingValues(horizontal = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.whatsappLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1)
                                        }
                                    }
                                    if (!fundi.contactPhone.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                fundi.id?.let { id -> scope.launch { try { RoomifyApi.trackShopEvent(id, "call") } catch (e: CancellationException) { throw e } catch (_: Exception) {} } }
                                                uriHandler.openUri("tel:${fundi.contactPhone}")
                                            },
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, BrandNavy),
                                            contentPadding = PaddingValues(horizontal = 6.dp)
                                        ) {
                                            Icon(Icons.Default.Call, null, tint = BrandNavy, modifier = Modifier.size(14.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.callNowLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandNavy, maxLines = 1)
                                        }
                                    }
                                    if (onChatWithFundi != null && fundi.ownerId != null && fundi.ownerId > 0) {
                                        IconButton(
                                            onClick = { onChatWithFundi(fundi) },
                                            modifier = Modifier.size(36.dp).background(BrandNavy.copy(alpha = 0.08f), RoundedCornerShape(8.dp))
                                        ) {
                                            Icon(Icons.Rounded.Forum, contentDescription = strings.chatLabel, tint = BrandNavy, modifier = Modifier.size(16.dp))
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
// WORKSPACE VIEW 4: AI ROOM VISUALIZER (CTA + 3 Before/After templates)
// ============================================================

@Composable
private fun MarketAIArrangerView(
    onUploadRoomPhoto: () -> Unit,
    onSelectTemplate: (AiSampleTemplate) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val templates = remember(strings) {
        listOf(
            AiSampleTemplate(
                id = "single_room",
                title = strings.aiTemplateSingleRoom,
                itemsSummary = strings.aiTemplateSingleRoomItems,
                roomDimensions = "3.2" to "3.8",
                estimatedBudgetTzs = 420_000.0,
                style = "Student",
                furnitureSet = setOf("Single Bed", "Study Desk", "Curtains", "Shoe Rack"),
                beforeImageUrl = "https://images.unsplash.com/photo-1513694203232-719a280e022f?w=800",
                afterImageUrl = "https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=800",
                icon = Icons.Rounded.SingleBed,
                accent = Color(0xFF1E3A8A)
            ),
            AiSampleTemplate(
                id = "self_contained",
                title = strings.aiTemplateSelfContained,
                itemsSummary = strings.aiTemplateSelfContainedItems,
                roomDimensions = "4.0" to "4.6",
                estimatedBudgetTzs = 890_000.0,
                style = "Minimalist",
                furnitureSet = setOf("Double Bed", "Wardrobe", "Study Desk", "Curtains"),
                beforeImageUrl = "https://images.unsplash.com/photo-1502672260266-1c1ef2d93688?w=800",
                afterImageUrl = "https://images.unsplash.com/photo-1616594039964-ae9021a400a0?w=800",
                icon = Icons.Rounded.Apartment,
                accent = Color(0xFF047857)
            ),
            AiSampleTemplate(
                id = "living_room",
                title = strings.aiTemplateLivingRoom,
                itemsSummary = strings.aiTemplateLivingRoomItems,
                roomDimensions = "4.5" to "5.5",
                estimatedBudgetTzs = 1_150_000.0,
                style = "Modern",
                furnitureSet = setOf("Sofa", "Coffee Table", "TV Stand", "Curtains", "Plants"),
                beforeImageUrl = "https://images.unsplash.com/photo-1493809842364-78817add7ffb?w=800",
                afterImageUrl = "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=800",
                icon = Icons.Rounded.Weekend,
                accent = Color(0xFFB45309)
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Hero card made fully clickable with chevron icon
        Card(
            onClick = onUploadRoomPhoto,
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.cardColors(containerColor = BrandNavy)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(22.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(44.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            Icons.Rounded.AutoAwesome,
                            contentDescription = null,
                            tint = BrandAmber,
                            modifier = Modifier.size(26.dp)
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    Column {
                        Text(
                            strings.aiVisualizerTitle,
                            fontWeight = FontWeight.Black,
                            fontSize = 19.sp,
                            color = Color.White
                        )
                        Text(
                            strings.aiVisualizerSubtitle,
                            fontSize = 12.5.sp,
                            color = Color.White.copy(alpha = 0.88f)
                        )
                    }
                }
                Spacer(Modifier.width(12.dp))
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.16f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.ChevronRight,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        // 3 Visual Before / After Sample Cards Header
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(strings.aiTemplatesTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
            Text(strings.aiTemplatesSubtitle, fontSize = 12.sp, color = Color(0xFF64748B))
        }

        // 100% full-width grid matching right edge of hero banner
        BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            if (maxWidth >= 768.dp) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    templates.forEach { tpl ->
                        Box(modifier = Modifier.weight(1f)) {
                            AiBeforeAfterTemplateCard(
                                template = tpl,
                                onUseTemplate = { onSelectTemplate(tpl) }
                            )
                        }
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    templates.forEach { tpl ->
                        AiBeforeAfterTemplateCard(
                            template = tpl,
                            onUseTemplate = { onSelectTemplate(tpl) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AiBeforeAfterTemplateCard(
    template: AiSampleTemplate,
    onUseTemplate: () -> Unit
) {
    val strings = LocalRoomifyStrings.current

    Card(
        onClick = onUseTemplate,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(170.dp)
                    .background(template.accent.copy(alpha = 0.1f))
            ) {
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        RoomifyImage(
                            url = template.beforeImageUrl,
                            contentDescription = "${template.title} - ${strings.aiBeforeLabel}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            fallbackContent = {
                                Box(Modifier.fillMaxSize().background(Color(0xFFCBD5E1)), contentAlignment = Alignment.Center) {
                                    Icon(template.icon, null, tint = Color(0xFF475569), modifier = Modifier.size(48.dp))
                                }
                            }
                        )
                        // 'Before' badge pill on the top-left of the left image
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopStart)
                                .padding(8.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = BrandNavy
                        ) {
                            Text(
                                strings.aiBeforeLabel,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.width(2.dp).fillMaxHeight().background(Color.White))

                    Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                        RoomifyImage(
                            url = template.afterImageUrl,
                            contentDescription = "${template.title} - ${strings.aiAfterLabel}",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                            fallbackContent = {
                                Box(Modifier.fillMaxSize().background(template.accent.copy(alpha = 0.25f)), contentAlignment = Alignment.Center) {
                                    Icon(template.icon, null, tint = template.accent, modifier = Modifier.size(48.dp))
                                }
                            }
                        )
                        // 'After' badge pill on the top-right of the right image
                        Surface(
                            modifier = Modifier
                                .align(Alignment.TopEnd)
                                .padding(8.dp),
                            shape = RoundedCornerShape(8.dp),
                            color = BrandAmber
                        ) {
                            Text(
                                strings.aiAfterLabel,
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Surface(
                    modifier = Modifier.align(Alignment.BottomEnd).padding(8.dp),
                    shape = RoundedCornerShape(6.dp),
                    color = Color.Black.copy(alpha = 0.65f)
                ) {
                    Text(
                        "${template.roomDimensions.first}m x ${template.roomDimensions.second}m",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(template.icon, contentDescription = null, tint = template.accent, modifier = Modifier.size(18.dp))
                    Text(template.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                }
                Text(template.itemsSummary, fontSize = 11.5.sp, color = Color(0xFF475569), maxLines = 2, overflow = TextOverflow.Ellipsis)
                Text(
                    "${strings.marketPackEstimatedTotal}: ${CurrencyUtils.formatTzs(template.estimatedBudgetTzs)}",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = template.accent
                )
                Spacer(Modifier.height(2.dp))
                Button(
                    onClick = onUseTemplate,
                    modifier = Modifier.fillMaxWidth().height(38.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.aiUseTemplateBtn, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// ============================================================
// WORKSPACE VIEW 5: MY LISTINGS VIEW
// ============================================================

@Composable
private fun MarketMyListingsView(
    myListings: List<Furniture>,
    onPostNewProduct: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onEdit: (Furniture) -> Unit,
    onDelete: (Furniture) -> Unit,
    onBoost: (Furniture) -> Unit,
    onToggleStatus: (Furniture) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Text("${strings.myListingsHeading} (${myListings.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)

        if (myListings.isEmpty()) {
            Surface(color = Color.White, shape = RoundedCornerShape(12.dp), border = BorderStroke(1.dp, BorderColor), modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)) {
                Column(modifier = Modifier.padding(32.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text(strings.myListingsEmptyTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Button(onClick = onPostNewProduct, colors = ButtonDefaults.buttonColors(containerColor = BrandNavy), shape = RoundedCornerShape(10.dp)) {
                        Text(strings.postFirstListingBtn, fontWeight = FontWeight.Bold)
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
    val strings = LocalRoomifyStrings.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Box(modifier = Modifier.size(56.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFF1F5F9))) {
                    item.firstImageUrl?.let { url ->
                        RoomifyImage(url = url, contentDescription = item.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(item.formatLocalizedPrice(strings), fontWeight = FontWeight.Black, fontSize = 13.sp, color = MarketDarkNavy)
                }
                if (!item.isBoosted) {
                    Button(
                        onClick = onBoost,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandAmber),
                        shape = RoundedCornerShape(8.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(strings.marketSponsoredBadge, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ItemStatItem(strings.marketMetricViews, "${item.viewsCount}", Icons.Rounded.Visibility)
                ItemStatItem(strings.marketMetricWhatsApp, "${item.whatsappClicks}", Icons.Rounded.Chat)
                ItemStatItem(strings.marketMetricCalls, "${item.callClicks}", Icons.Rounded.Call)
                ItemStatItem(strings.marketMetricInquiries, "${item.inquiriesCount}", Icons.Rounded.MarkEmailUnread)
            }

            HorizontalDivider(color = BorderColor)

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onViewDetail, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(strings.viewDetailsShort, fontSize = 11.5.sp)
                }
                OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(strings.edit, fontSize = 11.5.sp, color = BrandNavy, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onToggleStatus, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(if (item.status == "AVAILABLE") strings.markSoldLabel else strings.markAvailableLabel, fontSize = 11.5.sp)
                }
                OutlinedButton(onClick = onDelete, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)) {
                    Text(strings.delete, fontSize = 11.5.sp, color = Color(0xFFDC2626))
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

// ============================================================
// ENHANCED FURNITURE CARD (East African Supply, Pricing, Transport, Trust, WhatsApp/Call)
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FurnitureCard(
    furniture: Furniture,
    userLat: Double? = null,
    userLng: Double? = null,
    selectedArea: String? = null,
    fillWidth: Boolean = false,
    compactGrid: Boolean = false,
    onBuyNow: ((Furniture) -> Unit)? = null,
    onClick: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    val (supplyLabel, supplyBg, supplyFg) = when (furniture.effectiveSupplyType) {
        "CUSTOM_FUNDI" -> Triple(strings.supplyTypeCustomFundi, Color(0xFFFEF3C7), Color(0xFF92400E))
        "USED_MOVING_OUT" -> Triple(strings.supplyTypeUsedMovingOut, Color(0xFFE0E7FF), Color(0xFF3730A3))
        else -> Triple(strings.supplyTypeReadyMade, Color(0xFFDCFCE7), BrandGreen)
    }

    val priceModeLabel = when (furniture.effectivePriceMode) {
        "NEGOTIABLE" -> strings.priceModeNegotiable
        "STARTING_FROM" -> strings.priceModeStartingFrom
        else -> strings.priceModeFixed
    }

    val distanceKm = remember(userLat, userLng, selectedArea, furniture.address, furniture.latitude, furniture.longitude) {
        PlaceSuggestionEngine.estimateDistanceKm(userLat, userLng, selectedArea, furniture.address, furniture.latitude, furniture.longitude)
    }

    Card(
        onClick = onClick,
        modifier = if (fillWidth) Modifier.fillMaxWidth() else Modifier.width(248.dp),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.5.dp)
    ) {
        Column {
            Box(modifier = Modifier.fillMaxWidth().height(if (compactGrid) 116.dp else if (fillWidth) 160.dp else 136.dp).background(Color(0xFFE2E8F0))) {
                val imageUrl = furniture.firstImageUrl
                if (!imageUrl.isNullOrBlank()) {
                    RoomifyImage(url = imageUrl, contentDescription = furniture.title, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Chair, null, tint = BrandNavy.copy(alpha = 0.25f), modifier = Modifier.size(40.dp))
                    }
                }

                // Supply Type badge (top-start)
                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(8.dp),
                    color = supplyBg,
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        supplyLabel,
                        color = supplyFg,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Black,
                        maxLines = 1,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }

                if (furniture.isBoosted) {
                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        color = BrandAmber,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            strings.marketSponsoredBadge,
                            color = Color.White,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.padding(if (compactGrid) 10.dp else 12.dp),
                verticalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Text(furniture.title, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)

                // Price + Price Mode Tag
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        furniture.formatLocalizedPrice(strings),
                        fontWeight = FontWeight.Black,
                        fontSize = 14.5.sp,
                        color = MarketDarkNavy,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(4.dp)) {
                        Text(
                            priceModeLabel,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF475569),
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
                        )
                    }
                }

                // Custom Fundi Wood / Lead Time line
                if (furniture.effectiveSupplyType == "CUSTOM_FUNDI" &&
                    (!furniture.materialType.isNullOrBlank() || !furniture.leadTime.isNullOrBlank())
                ) {
                    val customMeta = listOfNotNull(
                        furniture.materialType?.takeIf { it.isNotBlank() },
                        furniture.leadTime?.takeIf { it.isNotBlank() }
                    ).joinToString(" • ")
                    Text(customMeta, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF92400E), maxLines = 1, overflow = TextOverflow.Ellipsis)
                }

                // Neighborhood (mtaa) + approximate distance
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color(0xFF64748B), modifier = Modifier.size(13.dp))
                    Text(
                        text = buildString {
                            append(furniture.resolvedMtaa)
                            if (distanceKm != null) append(" • ~$distanceKm km")
                        },
                        fontSize = 11.5.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                // Compact Delivery & Trust Badges
                FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (furniture.isPhysicalVerified) {
                        SmallMarketPill(strings.workshopVerifiedShort, Color(0xFFDCFCE7), BrandGreen)
                    }
                    SmallMarketPill(
                        text = if (furniture.isFreeDelivery) strings.deliveryFreeBadge else strings.deliveryBuyerCoversBadge,
                        bg = if (furniture.isFreeDelivery) Color(0xFFDCFCE7) else Color(0xFFF1F5F9),
                        fg = if (furniture.isFreeDelivery) BrandGreen else Color(0xFF475569)
                    )
                    if (furniture.assemblyIncluded) {
                        SmallMarketPill(strings.assemblyIncludedBadge, Color(0xFFE0F2FE), Color(0xFF0369A1))
                    }
                    if (furniture.payOnDelivery) {
                        SmallMarketPill(strings.payOnDeliveryBadge, Color(0xFFFEF3C7), Color(0xFF92400E))
                    }
                    if (furniture.installmentsAccepted) {
                        SmallMarketPill(strings.installmentsAcceptedBadge, Color(0xFFF3E8FF), Color(0xFF6B21A8))
                    }
                }

                // Primary Buy Now Button (for Physical Products) + WhatsApp & Direct Call
                val isServiceListing = furniture.category.contains("SERVICE", ignoreCase = true) ||
                        furniture.category.contains("FUNDI", ignoreCase = true) ||
                        furniture.category.contains("CRAFTSMEN", ignoreCase = true) ||
                        furniture.effectiveSupplyType == "CUSTOM_FUNDI"

                val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI

                Column(
                    modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (!isServiceListing) {
                        Button(
                            onClick = { onBuyNow?.invoke(furniture) },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                            contentPadding = PaddingValues(horizontal = 8.dp)
                        ) {
                            Icon(Icons.Default.ShoppingCart, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isSwahili) "Nunua Sasa" else "Buy Now",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    val waUrl = furniture.buildWhatsAppUrl(strings)
                    val phone = furniture.contactPhone
                    if (waUrl != null || !phone.isNullOrBlank()) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (waUrl != null) {
                                Button(
                                    onClick = {
                                        furniture.id?.let { fid -> scope.launch { try { RoomifyApi.trackFurnitureEvent(fid, "whatsapp") } catch (e: CancellationException) { throw e } catch (_: Exception) {} } }
                                        uriHandler.openUri(waUrl)
                                    },
                                    modifier = Modifier.weight(1.15f).height(30.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = WhatsAppGreen),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.whatsappLabel, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            if (!phone.isNullOrBlank()) {
                                OutlinedButton(
                                    onClick = {
                                        furniture.id?.let { fid -> scope.launch { try { RoomifyApi.trackFurnitureEvent(fid, "call") } catch (e: CancellationException) { throw e } catch (_: Exception) {} } }
                                        uriHandler.openUri("tel:$phone")
                                    },
                                    modifier = Modifier.weight(1f).height(30.dp),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BrandNavy),
                                    contentPadding = PaddingValues(horizontal = 6.dp)
                                ) {
                                    Icon(Icons.Default.Call, null, tint = BrandNavy, modifier = Modifier.size(12.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(strings.callNowLabel, fontSize = 9.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
private fun SmallMarketPill(text: String, bg: Color, fg: Color) {
    Surface(color = bg, shape = RoundedCornerShape(5.dp)) {
        Text(
            text = text,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
        )
    }
}

// Boost Modal Dialog
@Composable
private fun BoostPromotionModal(
    item: Furniture,
    onDismiss: () -> Unit,
    onBoostConfirmed: (durationDays: Int, paymentRef: String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var selectedDays by remember { mutableStateOf(7) }
    var payRef by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.boostListingTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(strings.boostListingSubtitle, fontSize = 12.5.sp, color = Color(0xFF475569))
                val packages = listOf(
                    7 to "7d — ${org.com.util.CurrencyManager.formatPrice(10000.0)}",
                    14 to "14d — ${org.com.util.CurrencyManager.formatPrice(18000.0)}",
                    30 to "30d — ${org.com.util.CurrencyManager.formatPrice(35000.0)}"
                )
                packages.forEach { (days, label) ->
                    Surface(
                        onClick = { selectedDays = days },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(10.dp),
                        color = if (selectedDays == days) BrandNavy.copy(alpha = 0.08f) else Color.White,
                        border = BorderStroke(1.dp, if (selectedDays == days) BrandNavy else BorderColor)
                    ) {
                        Text(label, fontWeight = FontWeight.Bold, color = BrandNavy, fontSize = 13.sp, modifier = Modifier.padding(12.dp))
                    }
                }
                OutlinedTextField(
                    value = payRef,
                    onValueChange = { payRef = it },
                    label = { Text(strings.boostPaymentRefLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onBoostConfirmed(selectedDays, payRef.trim()) },
                enabled = payRef.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
            ) {
                Text(strings.boostConfirmBtn, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
private fun SellerProfileOnboardingModal(
    currentUser: User,
    onDismiss: () -> Unit,
    onProfileSaved: (Shop) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf(currentUser.businessName ?: currentUser.name) }
    var phone by remember { mutableStateOf(currentUser.phone ?: "") }
    var whatsapp by remember { mutableStateOf(currentUser.phone ?: "") }
    var address by remember { mutableStateOf(currentUser.locationArea ?: "") }
    var isSubmitting by remember { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(strings.sellerOnboardingTitle, fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text(strings.sellerOnboardingNameLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text(strings.sellerOnboardingPhoneLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = whatsapp, onValueChange = { whatsapp = it }, label = { Text(strings.sellerOnboardingWhatsappLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text(strings.sellerOnboardingAreaLabel) }, singleLine = true, modifier = Modifier.fillMaxWidth())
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
                                mtaa = address,
                                sellerCategory = "Furniture",
                                ownerId = currentUser.id,
                                latitude = -6.8163,
                                longitude = 39.2803
                            )
                            val res = RoomifyApi.createShop(newShop)
                            if (res.success && res.data != null) {
                                onProfileSaved(res.data)
                            }
                        } catch (e: CancellationException) {
                            throw e
                        } catch (_: Exception) {
                        } finally {
                            isSubmitting = false
                        }
                    }
                },
                enabled = !isSubmitting && name.isNotBlank() && phone.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
            ) {
                Text(strings.saveAndContinueLabel, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = { OutlinedButton(onClick = onDismiss) { Text(strings.cancel) } }
    )
}

private fun matchesCategoryKey(itemCategory: String, itemTitle: String, selectedKey: String): Boolean {
    if (selectedKey.equals("ALL", ignoreCase = true) || selectedKey.equals("Zote", ignoreCase = true)) return true
    val hay = "${itemCategory.lowercase()} ${itemTitle.lowercase()}"
    return when (selectedKey.uppercase()) {
        "BEDS" -> hay.contains("kitanda") || hay.contains("bed") || hay.contains("godoro") || hay.contains("mattress")
        "SOFAS" -> hay.contains("sofa") || hay.contains("couch") || hay.contains("samani") || hay.contains("kiti") || hay.contains("chair")
        "TABLES" -> hay.contains("meza") || hay.contains("table") || hay.contains("dawati") || hay.contains("desk")
        "WARDROBES" -> hay.contains("kabati") || hay.contains("wardrobe") || hay.contains("shelf") || hay.contains("storage")
        "CURTAINS" -> hay.contains("pazia") || hay.contains("curtain") || hay.contains("zulia") || hay.contains("carpet") || hay.contains("rug")
        "KITCHENWARE" -> hay.contains("jiko") || hay.contains("kitchen") || hay.contains("sahani") || hay.contains("cook")
        "DECOR" -> hay.contains("mapambo") || hay.contains("decor") || hay.contains("ua") || hay.contains("flower") || hay.contains("plant")
        "LIGHTING" -> hay.contains("taa") || hay.contains("light") || hay.contains("lamp")
        "APPLIANCES" -> hay.contains("tv") || hay.contains("fridge") || hay.contains("friji") || hay.contains("umeme") || hay.contains("electronic")
        "OFFICE" -> hay.contains("ofisi") || hay.contains("office") || hay.contains("fremu") || hay.contains("frame")
        else -> hay.contains(selectedKey.lowercase())
    }
}
