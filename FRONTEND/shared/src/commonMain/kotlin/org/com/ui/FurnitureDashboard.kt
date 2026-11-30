package org.com.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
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
import com.mohamedrejeb.calf.io.readByteArray
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.com.model.Furniture
import org.com.model.Shop
import org.com.model.User
import org.com.network.RoomifyApi
import org.com.ui.components.AIRoomArrangerDialog
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val BrandNavy = Color(0xFF142170)
private val BrandIndigo = Color(0xFF283593)
private val BrandAmber = Color(0xFFFFB300)
private val BorderColor = Color(0xFFE2E8F0)
private val SurfaceLight = Color(0xFFF8FAFC)

enum class MarketSection(val displayName: String, val searchPlaceholder: String) {
    OVERVIEW("Market Overview", "Tafuta kwenye Market..."),
    PRODUCTS("Bidhaa", "Tafuta samani, maua, mapambo..."),
    SHOPS("Maduka & Mafundi", "Tafuta maduka, mafundi, au watoa huduma..."),
    AI_ARRANGER("AI Panga Chumba", "Tafuta vyumba na mipango..."),
    MY_LISTINGS("Bidhaa Zangu", "Tafuta bidhaa zako..."),
    POST_PRODUCT("+ Posta Bidhaa", "Jaza taarifa za bidhaa yako...")
}

private data class CategoryChipItem(val name: String, val icon: ImageVector)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FurnitureDashboard(
    furnitures: List<Furniture>,
    shops: List<Shop> = emptyList(),
    currentUser: User? = null,
    onBack: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onViewShop: (Shop) -> Unit = {},
    onEditFurniture: ((Furniture) -> Unit)? = null,
    onDeleteFurniture: ((Furniture) -> Unit)? = null,
    onToggleStatus: ((Furniture) -> Unit)? = null,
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

    val categories = listOf(
        CategoryChipItem("Zote", Icons.Rounded.AutoAwesome),
        CategoryChipItem("Samani", Icons.Rounded.Chair),
        CategoryChipItem("Mapambo", Icons.Rounded.CropOriginal),
        CategoryChipItem("Maua na Mimea", Icons.Rounded.LocalFlorist),
        CategoryChipItem("Taa na Mwanga", Icons.Rounded.Lightbulb),
        CategoryChipItem("Vifaa vya Nyumbani", Icons.Rounded.Countertops)
    )

    val availableAreas = remember {
        listOf(
            "All Areas",
            "Mikocheni",
            "Sinza",
            "Kariakoo",
            "Masaki",
            "Kinondoni",
            "Mbezi Beach",
            "Kijitonyama",
            "Tabata",
            "Upanga",
            "Msasani",
            "Dodoma",
            "Arusha",
            "Mwanza"
        )
    }

    val uniqueShops = remember(shops) {
        shops.distinctBy {
            val cleanName = it.name.trim().lowercase()
            val cleanPhone = it.contactPhone?.trim()?.filter { c -> c.isDigit() } ?: ""
            if (cleanName.isNotBlank()) cleanName + "_" + cleanPhone else ("id_" + it.id)
        }
    }

    val filteredProducts = remember(furnitures, selectedCategory, searchQuery, selectedArea) {
        furnitures.filter { item ->
            val matchesCategory = when (selectedCategory) {
                "Zote" -> true
                else -> item.category.contains(selectedCategory, ignoreCase = true) ||
                        (selectedCategory == "Samani" && item.category.contains("Chair", ignoreCase = true)) ||
                        (selectedCategory == "Maua na Mimea" && item.category.contains("Maua", ignoreCase = true))
            }
            val matchesSearch = if (searchQuery.isBlank()) true else {
                item.title.contains(searchQuery, ignoreCase = true) ||
                        item.description.contains(searchQuery, ignoreCase = true) ||
                        (item.address?.contains(searchQuery, ignoreCase = true) == true) ||
                        (item.ownerName?.contains(searchQuery, ignoreCase = true) == true)
            }
            val matchesArea = if (selectedArea == "All Areas") true else {
                item.address?.contains(selectedArea, ignoreCase = true) == true ||
                        item.displayLocation.contains(selectedArea, ignoreCase = true)
            }
            matchesCategory && matchesSearch && matchesArea
        }
    }

    val myListings = remember(furnitures, currentUser) {
        if (currentUser == null) emptyList()
        else furnitures.filter { it.postedBy == currentUser.id }
    }

    val filteredShops = remember(uniqueShops, searchQuery, selectedArea) {
        uniqueShops.filter { shop ->
            val matchesSearch = if (searchQuery.isBlank()) true else {
                shop.name.contains(searchQuery, ignoreCase = true) ||
                        (shop.description.contains(searchQuery, ignoreCase = true)) ||
                        (shop.address?.contains(searchQuery, ignoreCase = true) == true)
            }
            val matchesArea = if (selectedArea == "All Areas") true else {
                shop.address?.contains(selectedArea, ignoreCase = true) == true
            }
            matchesSearch && matchesArea
        }
    }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    LaunchedEffect(isMobileDrawerOpen) {
        if (isMobileDrawerOpen) drawerState.open() else drawerState.close()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().roomifyAmbientBackground()) {
        val isExpanded = maxWidth >= 840.dp

        val mainWorkspaceContent = @Composable {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .background(RoomifyColors.Background)
            ) {
                // Unified Top Toolbar
                UnifiedMarketToolbar(
                    isExpanded = isExpanded,
                    activeSection = activeSection,
                    selectedCategory = selectedCategory,
                    searchQuery = searchQuery,
                    onSearchQueryChange = { searchQuery = it },
                    selectedArea = selectedArea,
                    onAreaSelect = { selectedArea = it },
                    availableAreas = availableAreas,
                    onOpenMobileDrawer = { isMobileDrawerOpen = true },
                    onBackToApp = onBack
                )

                // Workspace Content View
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = if (isExpanded) 24.dp else 16.dp, vertical = 16.dp)
                ) {
                    when (activeSection) {
                        MarketSection.OVERVIEW -> {
                            MarketOverviewView(
                                furnitures = furnitures,
                                shops = uniqueShops,
                                myListingsCount = myListings.size,
                                onNavigateSection = { section -> activeSection = section },
                                onViewDetail = onViewDetail
                            )
                        }

                        MarketSection.PRODUCTS -> {
                            MarketProductsView(
                                products = filteredProducts,
                                categories = categories,
                                selectedCategory = selectedCategory,
                                onSelectCategory = { selectedCategory = it },
                                searchQuery = searchQuery,
                                selectedArea = selectedArea,
                                onClearFilters = {
                                    searchQuery = ""
                                    selectedCategory = "Zote"
                                    selectedArea = "All Areas"
                                },
                                onViewDetail = onViewDetail
                            )
                        }

                        MarketSection.SHOPS -> {
                            MarketShopsView(
                                shops = filteredShops,
                                searchQuery = searchQuery,
                                selectedArea = selectedArea,
                                onClearFilters = {
                                    searchQuery = ""
                                    selectedArea = "All Areas"
                                },
                                onViewShop = onViewShop
                            )
                        }

                        MarketSection.AI_ARRANGER -> {
                            MarketAiArrangerView(
                                furnitures = furnitures,
                                onViewDetail = onViewDetail
                            )
                        }

                        MarketSection.MY_LISTINGS -> {
                            MarketMyListingsView(
                                myListings = myListings,
                                currentUser = currentUser,
                                onPostNewProduct = { activeSection = MarketSection.POST_PRODUCT },
                                onViewDetail = onViewDetail,
                                onEdit = { item -> itemToEdit = item },
                                onDelete = { item -> itemToDelete = item },
                                onToggleStatus = { item -> onToggleStatus?.invoke(item) }
                            )
                        }

                        MarketSection.POST_PRODUCT -> {
                            MarketPostProductView(
                                shops = uniqueShops,
                                onBackToMyListings = { activeSection = MarketSection.MY_LISTINGS },
                                onProductPublished = {
                                    activeSection = MarketSection.MY_LISTINGS
                                }
                            )
                        }
                    }
                }
            }
        }

        if (isExpanded) {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(260.dp),
                    color = BrandNavy
                ) {
                    MarketSidebarContent(
                        activeSection = activeSection,
                        selectedCategory = selectedCategory,
                        categories = categories,
                        onSelectSection = { section -> activeSection = section },
                        onSelectCategory = { category ->
                            selectedCategory = category
                            activeSection = MarketSection.PRODUCTS
                        },
                        onCustomerDashboardClick = { onNavigate("tenant") }
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainWorkspaceContent()
                }
            }
        } else {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = BrandNavy,
                        modifier = Modifier.width(280.dp).fillMaxHeight()
                    ) {
                        MarketSidebarContent(
                            activeSection = activeSection,
                            selectedCategory = selectedCategory,
                            categories = categories,
                            onSelectSection = { section ->
                                activeSection = section
                                isMobileDrawerOpen = false
                            },
                            onSelectCategory = { category ->
                                selectedCategory = category
                                activeSection = MarketSection.PRODUCTS
                                isMobileDrawerOpen = false
                            },
                            onCustomerDashboardClick = {
                                isMobileDrawerOpen = false
                                onNavigate("tenant")
                            }
                        )
                    }
                }
            ) {
                mainWorkspaceContent()
            }
        }

        // Edit Furniture Modal
        if (itemToEdit != null) {
            EditFurnitureDialog(
                furniture = itemToEdit!!,
                onDismiss = { itemToEdit = null },
                onSave = { updated ->
                    onEditFurniture?.invoke(updated)
                    itemToEdit = null
                }
            )
        }

        // Delete Confirmation Modal
        if (itemToDelete != null) {
            AlertDialog(
                onDismissRequest = { itemToDelete = null },
                title = { Text("Futa Bidhaa", fontWeight = FontWeight.Bold) },
                text = { Text("Je, una uhakika unataka kufuta '${itemToDelete?.title}'?") },
                confirmButton = {
                    Button(
                        onClick = {
                            val target = itemToDelete
                            itemToDelete = null
                            if (target != null) onDeleteFurniture?.invoke(target)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626))
                    ) {
                        Text("Futa", fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = { itemToDelete = null }) {
                        Text("Ghairi")
                    }
                }
            )
        }
    }
}

// ============================================================
// PUBLIC REUSABLE FURNITURE CARD (USED BY SHOPS & MARKET)
// ============================================================

@Composable
fun FurnitureCard(
    furniture: Furniture,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .background(Color(0xFFE2E8F0))
            ) {
                val imageUrl = furniture.firstImageUrl
                if (!imageUrl.isNullOrBlank()) {
                    KamelImage(
                        resource = asyncPainterResource(imageUrl),
                        contentDescription = furniture.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Chair, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(40.dp))
                    }
                }

                Surface(
                    color = BrandNavy.copy(alpha = 0.85f),
                    shape = RoundedCornerShape(bottomStart = 8.dp),
                    modifier = Modifier.align(Alignment.TopEnd)
                ) {
                    Text(
                        furniture.condition.ifBlank { "AVAILABLE" },
                        color = Color.White,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    furniture.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.5.sp,
                    color = BrandNavy,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    furniture.formattedPrice,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.sp,
                    color = Color(0xFF059669)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        furniture.ownerName ?: "Muuzaji",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (furniture.displayLocation.isNotBlank()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                            Text(
                                furniture.displayLocation,
                                fontSize = 10.5.sp,
                                color = Color.Gray,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// SIDEBAR COMPONENT
// ============================================================

@Composable
private fun MarketSidebarContent(
    activeSection: MarketSection,
    selectedCategory: String,
    categories: List<CategoryChipItem>,
    onSelectSection: (MarketSection) -> Unit,
    onSelectCategory: (String) -> Unit,
    onCustomerDashboardClick: () -> Unit
) {
    var isProductsExpanded by remember { mutableStateOf(true) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(20.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.verticalScroll(rememberScrollState())) {
            // Brand Header
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(bottom = 24.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .background(BrandAmber, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Storefront,
                        contentDescription = null,
                        tint = BrandNavy,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column {
                    Text(
                        "ROOMIFY MARKET",
                        color = Color.White,
                        fontWeight = FontWeight.Black,
                        fontSize = 15.sp,
                        letterSpacing = 0.5.sp
                    )
                    Text(
                        "Samani, Maua & Mapambo",
                        color = BrandAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            HorizontalDivider(color = Color.White.copy(alpha = 0.15f), modifier = Modifier.padding(bottom = 16.dp))

            // Sidebar Menu Items
            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                // Overview
                SidebarNavItem(
                    title = "Overview",
                    icon = Icons.Rounded.GridView,
                    isActive = activeSection == MarketSection.OVERVIEW,
                    onClick = { onSelectSection(MarketSection.OVERVIEW) }
                )

                // Bidhaa (Products) & Categories
                Column {
                    SidebarNavItem(
                        title = "Bidhaa (Products)",
                        icon = Icons.Rounded.Chair,
                        isActive = activeSection == MarketSection.PRODUCTS,
                        trailingIcon = if (isProductsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        onClick = {
                            onSelectSection(MarketSection.PRODUCTS)
                            isProductsExpanded = !isProductsExpanded
                        }
                    )

                    if (isProductsExpanded) {
                        Column(
                            modifier = Modifier.padding(start = 28.dp, top = 2.dp, bottom = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            categories.forEach { category ->
                                val isCatSelected = activeSection == MarketSection.PRODUCTS && selectedCategory == category.name
                                Surface(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable { onSelectCategory(category.name) },
                                    shape = RoundedCornerShape(8.dp),
                                    color = if (isCatSelected) BrandAmber.copy(alpha = 0.2f) else Color.Transparent
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            category.icon,
                                            contentDescription = null,
                                            tint = if (isCatSelected) BrandAmber else Color.White.copy(alpha = 0.7f),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            category.name,
                                            color = if (isCatSelected) BrandAmber else Color.White.copy(alpha = 0.85f),
                                            fontSize = 12.sp,
                                            fontWeight = if (isCatSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // Maduka & Mafundi
                SidebarNavItem(
                    title = "Maduka & Mafundi",
                    icon = Icons.Rounded.Handyman,
                    isActive = activeSection == MarketSection.SHOPS,
                    onClick = { onSelectSection(MarketSection.SHOPS) }
                )

                // AI Panga Chumba
                SidebarNavItem(
                    title = "AI Panga Chumba",
                    icon = Icons.Rounded.AutoAwesome,
                    isActive = activeSection == MarketSection.AI_ARRANGER,
                    badgeText = "AI",
                    onClick = { onSelectSection(MarketSection.AI_ARRANGER) }
                )

                // Bidhaa Zangu
                SidebarNavItem(
                    title = "Bidhaa Zangu",
                    icon = Icons.Rounded.Inventory2,
                    isActive = activeSection == MarketSection.MY_LISTINGS,
                    onClick = { onSelectSection(MarketSection.MY_LISTINGS) }
                )

                // + Posta Bidhaa
                SidebarNavItem(
                    title = "+ Posta Bidhaa",
                    icon = Icons.Rounded.AddCircle,
                    isActive = activeSection == MarketSection.POST_PRODUCT,
                    isHighlight = true,
                    onClick = { onSelectSection(MarketSection.POST_PRODUCT) }
                )
            }
        }

        // Bottom Shortcut: Customer Dashboard
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onCustomerDashboardClick() },
            color = Color.White.copy(alpha = 0.12f),
            shape = RoundedCornerShape(12.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        "Customer Dashboard",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
                Icon(
                    Icons.Rounded.ChevronRight,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.6f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun SidebarNavItem(
    title: String,
    icon: ImageVector,
    isActive: Boolean,
    trailingIcon: ImageVector? = null,
    badgeText: String? = null,
    isHighlight: Boolean = false,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = when {
            isActive -> Color.White.copy(alpha = 0.22f)
            isHighlight -> BrandAmber.copy(alpha = 0.18f)
            else -> Color.Transparent
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    icon,
                    contentDescription = title,
                    tint = if (isActive || isHighlight) BrandAmber else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    title,
                    color = if (isActive || isHighlight) Color.White else Color.White.copy(alpha = 0.9f),
                    fontWeight = if (isActive || isHighlight) FontWeight.Bold else FontWeight.Medium,
                    fontSize = 13.sp
                )
            }

            if (badgeText != null) {
                Surface(
                    color = BrandAmber,
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        badgeText,
                        color = BrandNavy,
                        fontWeight = FontWeight.Black,
                        fontSize = 9.sp,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }
            } else if (trailingIcon != null) {
                Icon(
                    trailingIcon,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

// ============================================================
// TOP TOOLBAR COMPONENT
// ============================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun UnifiedMarketToolbar(
    isExpanded: Boolean,
    activeSection: MarketSection,
    selectedCategory: String,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    selectedArea: String,
    onAreaSelect: (String) -> Unit,
    availableAreas: List<String>,
    onOpenMobileDrawer: () -> Unit,
    onBackToApp: () -> Unit
) {
    var areaDropdownExpanded by remember { mutableStateOf(false) }

    Surface(
        color = Color.White,
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = if (isExpanded) 20.dp else 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (!isExpanded) {
                IconButton(onClick = onOpenMobileDrawer, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Rounded.Menu, contentDescription = "Menu", tint = BrandNavy)
                }
            } else {
                IconButton(onClick = onBackToApp, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Rudi", tint = BrandNavy)
                }
            }

            Text(
                text = when (activeSection) {
                    MarketSection.PRODUCTS -> if (selectedCategory != "Zote") "Bidhaa — $selectedCategory" else "Bidhaa"
                    else -> activeSection.displayName
                },
                fontWeight = FontWeight.Bold,
                fontSize = if (isExpanded) 17.sp else 15.sp,
                color = BrandNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(0.35f, fill = false)
            )

            OutlinedTextField(
                value = searchQuery,
                onValueChange = onSearchQueryChange,
                placeholder = {
                    Text(
                        activeSection.searchPlaceholder,
                        fontSize = 12.5.sp,
                        color = Color(0xFF94A3B8),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                leadingIcon = {
                    Icon(Icons.Rounded.Search, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(18.dp))
                },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear", tint = Color.Gray, modifier = Modifier.size(16.dp))
                        }
                    }
                },
                modifier = Modifier.weight(1f).height(46.dp),
                shape = RoundedCornerShape(10.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = SurfaceLight,
                    unfocusedContainerColor = SurfaceLight,
                    focusedBorderColor = BrandNavy,
                    unfocusedBorderColor = BorderColor
                ),
                singleLine = true
            )

            Box {
                OutlinedButton(
                    onClick = { areaDropdownExpanded = true },
                    modifier = Modifier.height(46.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderColor),
                    contentPadding = PaddingValues(horizontal = 10.dp)
                ) {
                    Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        selectedArea,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = BrandNavy,
                        maxLines = 1
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(Icons.Rounded.ArrowDropDown, contentDescription = null, tint = Color.Gray)
                }

                DropdownMenu(
                    expanded = areaDropdownExpanded,
                    onDismissRequest = { areaDropdownExpanded = false },
                    modifier = Modifier.background(Color.White)
                ) {
                    availableAreas.forEach { area ->
                        DropdownMenuItem(
                            text = {
                                Text(
                                    area,
                                    fontWeight = if (area == selectedArea) FontWeight.Bold else FontWeight.Normal,
                                    color = if (area == selectedArea) BrandNavy else Color(0xFF334155)
                                )
                            },
                            onClick = {
                                onAreaSelect(area)
                                areaDropdownExpanded = false
                            }
                        )
                    }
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
    myListingsCount: Int,
    onNavigateSection: (MarketSection) -> Unit,
    onViewDetail: (Furniture) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BrandNavy
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(BrandNavy, BrandIndigo)))
                    .padding(20.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = BrandAmber, shape = RoundedCornerShape(4.dp)) {
                        Text(
                            "ROOMIFY MARKETPLACE",
                            color = BrandNavy,
                            fontWeight = FontWeight.Black,
                            fontSize = 10.sp,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Text(
                        "Karibu Roomify Market",
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp,
                        color = Color.White
                    )
                    Text(
                        "Soko kuu la kisasa la samani, maua, mapambo, na mafundi wa nyumbani Tanzania.",
                        fontSize = 13.sp,
                        color = Color.White.copy(alpha = 0.85f)
                    )
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            MetricCard(
                title = "Bidhaa Zilizopo",
                value = "${furnitures.count { it.status == "AVAILABLE" }}",
                icon = Icons.Rounded.Chair,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "Maduka & Mafundi",
                value = "${shops.size}",
                icon = Icons.Rounded.Storefront,
                modifier = Modifier.weight(1f)
            )
            MetricCard(
                title = "Bidhaa Zangu",
                value = "$myListingsCount",
                icon = Icons.Rounded.Inventory2,
                modifier = Modifier.weight(1f)
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Njia za Mkato (Quick Actions)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ShortcutCard(
                    title = "Vinjari Bidhaa",
                    subtitle = "Samani, maua & mapambo",
                    icon = Icons.Rounded.Chair,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(MarketSection.PRODUCTS) }
                )
                ShortcutCard(
                    title = "Maduka & Mafundi",
                    subtitle = "Mawasiliano na huduma",
                    icon = Icons.Rounded.Handyman,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(MarketSection.SHOPS) }
                )
                ShortcutCard(
                    title = "AI Panga Chumba",
                    subtitle = "Mpangilio wa chumba",
                    icon = Icons.Rounded.AutoAwesome,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(MarketSection.AI_ARRANGER) }
                )
                ShortcutCard(
                    title = "+ Posta Bidhaa",
                    subtitle = "Uza bidhaa yako",
                    icon = Icons.Rounded.AddCircle,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateSection(MarketSection.POST_PRODUCT) }
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Bidhaa Zilizoangaziwa (Featured Products)", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                TextButton(onClick = { onNavigateSection(MarketSection.PRODUCTS) }) {
                    Text("Tazama Zote", color = BrandIndigo, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            val featured = furnitures.take(6)
            if (featured.isEmpty()) {
                Surface(
                    color = SurfaceLight,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth().padding(24.dp)
                ) {
                    Text("Hakuna bidhaa za kuonyesha kwa sasa.", textAlign = TextAlign.Center, modifier = Modifier.padding(16.dp), color = Color.Gray)
                }
            } else {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = 220.dp),
                    modifier = Modifier.fillMaxWidth().heightIn(max = 600.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    userScrollEnabled = false
                ) {
                    items(featured) { item ->
                        FurnitureCard(furniture = item, onClick = { onViewDetail(item) })
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricCard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = Color.White,
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier.size(38.dp).background(BrandNavy.copy(alpha = 0.08f), RoundedCornerShape(10.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(20.dp))
            }
            Column {
                Text(value, fontWeight = FontWeight.Black, fontSize = 17.sp, color = BrandNavy)
                Text(title, fontSize = 11.sp, color = Color(0xFF64748B), maxLines = 1)
            }
        }
    }
}

@Composable
private fun ShortcutCard(title: String, subtitle: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = SurfaceLight,
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(icon, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(22.dp))
            Text(title, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = BrandNavy)
            Text(subtitle, fontSize = 10.5.sp, color = Color(0xFF64748B), maxLines = 1)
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
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            items(categories) { category ->
                val isSelected = selectedCategory == category.name
                FilterChip(
                    selected = isSelected,
                    onClick = { onSelectCategory(category.name) },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(category.icon, contentDescription = null, modifier = Modifier.size(15.dp))
                            Text(category.name, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium, fontSize = 12.5.sp)
                        }
                    },
                    shape = RoundedCornerShape(20.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        selectedContainerColor = BrandNavy,
                        selectedLabelColor = Color.White,
                        selectedLeadingIconColor = Color.White,
                        containerColor = Color.White,
                        labelColor = Color(0xFF334155)
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = BorderColor,
                        selectedBorderColor = BrandNavy
                    )
                )
            }
        }

        if (products.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.SearchOff, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("Hakuna bidhaa zilizopatikana.", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Text("Jaribu kubadilisha jina la kutafuta au eneo.", fontSize = 12.5.sp, color = Color.Gray)
                    Button(
                        onClick = onClearFilters,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Ondoa Filters")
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
                items(products) { item ->
                    FurnitureCard(furniture = item, onClick = { onViewDetail(item) })
                }
            }
        }
    }
}

// ============================================================
// WORKSPACE VIEW 3: SHOPS VIEW
// ============================================================

@Composable
private fun MarketShopsView(
    shops: List<Shop>,
    searchQuery: String,
    selectedArea: String,
    onClearFilters: () -> Unit,
    onViewShop: (Shop) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (shops.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("Hakuna maduka au mafundi waliopatikana.", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Button(onClick = onClearFilters, colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)) {
                        Text("Ondoa Filters")
                    }
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 260.dp),
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(shops) { shop ->
                    ShopGridCard(shop = shop, onClick = { onViewShop(shop) })
                }
            }
        }
    }
}

@Composable
private fun ShopGridCard(shop: Shop, onClick: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(BrandNavy.copy(alpha = 0.08f)),
                contentAlignment = Alignment.Center
            ) {
                val logoUrl = shop.logoUrl?.let { shop.getFullUrl(it) }
                if (!logoUrl.isNullOrBlank()) {
                    KamelImage(
                        resource = asyncPainterResource(logoUrl),
                        contentDescription = shop.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Storefront, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(28.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(shop.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandNavy, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(shop.description.ifBlank { "Duka / Fundi Wa Nyumbani" }, fontSize = 11.5.sp, color = Color(0xFF64748B), maxLines = 1)
                if (!shop.address.isNullOrBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(shop.address ?: "", fontSize = 11.sp, color = Color.Gray, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            Icon(Icons.Rounded.ChevronRight, contentDescription = null, tint = Color.Gray)
        }
    }
}

// ============================================================
// WORKSPACE VIEW 4: AI PANGA CHUMBA
// ============================================================

@Composable
private fun MarketAiArrangerView(
    furnitures: List<Furniture>,
    onViewDetail: (Furniture) -> Unit
) {
    var showDialog by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = BrandNavy
        ) {
            Column(
                modifier = Modifier.padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(28.dp))
                    Spacer(Modifier.width(10.dp))
                    Text("AI Panga Chumba (Room Visualizer)", fontWeight = FontWeight.Bold, fontSize = 18.sp, color = Color.White)
                }
                Text(
                    "Tumia akili mnemba kupanga chumba chako, kuchagua vipimo vya samani, na kuona mwonekano kabla ya kununua.",
                    fontSize = 13.sp,
                    color = Color.White.copy(alpha = 0.85f)
                )
                Button(
                    onClick = { showDialog = true },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandAmber, contentColor = BrandNavy),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                    Spacer(Modifier.width(6.dp))
                    Text("Anza Kupanga Chumba Sasa", fontWeight = FontWeight.Bold)
                }
            }
        }

        Text("Samani Zinazoshauriwa kwa Chumba Chako", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)

        val recommended = furnitures.take(4)
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 200.dp),
            modifier = Modifier.fillMaxWidth().heightIn(max = 400.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            userScrollEnabled = false
        ) {
            items(recommended) { item ->
                FurnitureCard(furniture = item, onClick = { onViewDetail(item) })
            }
        }
    }

    if (showDialog) {
        AIRoomArrangerDialog(onDismiss = { showDialog = false })
    }
}

// ============================================================
// WORKSPACE VIEW 5: MY LISTINGS VIEW
// ============================================================

@Composable
private fun MarketMyListingsView(
    myListings: List<Furniture>,
    currentUser: User?,
    onPostNewProduct: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onEdit: (Furniture) -> Unit,
    onDelete: (Furniture) -> Unit,
    onToggleStatus: (Furniture) -> Unit
) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Bidhaa Zangu Zilizochapishwa (${myListings.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = BrandNavy)
            Button(
                onClick = onPostNewProduct,
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Posta Bidhaa Mpya", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        }

        if (myListings.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier.fillMaxWidth().padding(vertical = 32.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Icon(Icons.Rounded.Inventory2, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(48.dp))
                    Text("Hujaweka bidhaa yoyote bado.", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Text("Anza kuuza samani au huduma zako kwenye Roomify Market leo.", fontSize = 12.5.sp, color = Color.Gray)
                    Button(
                        onClick = onPostNewProduct,
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("+ Posta Bidhaa Yako ya Kwanza", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(myListings) { item ->
                    MyListingCard(
                        item = item,
                        onViewDetail = { onViewDetail(item) },
                        onEdit = { onEdit(item) },
                        onDelete = { onDelete(item) },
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
    onToggleStatus: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color(0xFFE2E8F0))
            ) {
                val imageUrl = item.firstImageUrl
                if (!imageUrl.isNullOrBlank()) {
                    KamelImage(
                        resource = asyncPainterResource(imageUrl),
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Chair, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(30.dp))
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandNavy, maxLines = 1)
                Text(item.formattedPrice, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF059669))
                Surface(
                    color = if (item.status == "AVAILABLE") Color(0xFFDCFCE7) else Color(0xFFF1F5F9),
                    shape = RoundedCornerShape(4.dp)
                ) {
                    Text(
                        if (item.status == "AVAILABLE") "AVAILABLE" else "SOLD",
                        color = if (item.status == "AVAILABLE") Color(0xFF166534) else Color(0xFF64748B),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(onClick = onViewDetail) {
                    Icon(Icons.Rounded.Visibility, contentDescription = "Tazama", tint = BrandNavy)
                }
                IconButton(onClick = onEdit) {
                    Icon(Icons.Rounded.Edit, contentDescription = "Hariri", tint = BrandNavy)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Rounded.Delete, contentDescription = "Futa", tint = Color(0xFFDC2626))
                }
            }
        }
    }
}

// ============================================================
// WORKSPACE VIEW 6: POST PRODUCT VIEW
// ============================================================

@Composable
private fun MarketPostProductView(
    shops: List<Shop>,
    onBackToMyListings: () -> Unit,
    onProductPublished: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val context = com.mohamedrejeb.calf.core.LocalPlatformContext.current

    Box(modifier = Modifier.fillMaxSize()) {
        PostFurniture(
            shops = shops,
            onBack = onBackToMyListings,
            onSubmit = { newFurniture, images, video ->
                scope.launch {
                    try {
                        val response = RoomifyApi.createFurniture(newFurniture)
                        if (response.success && response.data?.id != null) {
                            val createdId = response.data!!.id!!
                            if (images.isNotEmpty()) {
                                val bytesList = images.mapNotNull { it.readByteArray(context) }
                                if (bytesList.isNotEmpty()) {
                                    RoomifyApi.uploadFurnitureImages(createdId, bytesList)
                                }
                            }
                            if (video != null) {
                                val videoBytes = video.readByteArray(context)
                                if (videoBytes != null) {
                                    RoomifyApi.uploadFurnitureVideo(createdId, videoBytes)
                                }
                            }
                            onProductPublished()
                        }
                    } catch (e: Exception) {
                        println("MarketPostProductView: Error publishing product: ${e.message}")
                    }
                }
            }
        )
    }
}

// ============================================================
// EDIT DIALOG MODAL
// ============================================================

@Composable
private fun EditFurnitureDialog(
    furniture: Furniture,
    onDismiss: () -> Unit,
    onSave: (Furniture) -> Unit
) {
    var title by remember { mutableStateOf(furniture.title) }
    var price by remember { mutableStateOf(furniture.price.toLong().toString()) }
    var description by remember { mutableStateOf(furniture.description) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Hariri Bidhaa", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Jina la Bidhaa") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = price,
                    onValueChange = { price = it },
                    label = { Text("Bei (TZS)") },
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Maelezo") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val updated = furniture.copy(
                        title = title,
                        price = price.toDoubleOrNull() ?: furniture.price,
                        description = description
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
            ) {
                Text("Hifadhi Changes")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Ghairi")
            }
        }
    )
}
