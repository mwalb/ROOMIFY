package org.com.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamedrejeb.calf.core.LocalPlatformContext
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.readByteArray
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.i18n.RoomifyStrings
import org.com.model.*
import org.com.network.RoomifyApi
import org.com.ui.components.LocationPickerModal
import org.com.ui.theme.ResponsiveTwoColumn
import org.com.util.*

private val SellerNavy = Color(0xFF1E296B)
private val SellerIndigo = Color(0xFF283593)
private val SellerAmber = Color(0xFFD97706)
private val SellerAmberLight = Color(0xFFFEF3C7)
private val SellerGreen = Color(0xFF16A34A)
private val SellerGreenLight = Color(0xFFDCFCE7)
private val SellerRed = Color(0xFFDC2626)
private val SellerRedLight = Color(0xFFFEE2E2)
private val SellerSurface = Color(0xFFF8FAFC)
private val SellerBorder = Color(0xFFE2E8F0)
private val SellerSlate = Color(0xFF0F172A)

private enum class SellerSection(val icon: ImageVector) {
    OVERVIEW(Icons.Rounded.Dashboard),
    ORDERS(Icons.Rounded.ShoppingBag),
    MY_PRODUCTS(Icons.Rounded.Inventory2),
    MY_SHOP(Icons.Rounded.Storefront);

    fun getTitle(strings: RoomifyStrings): String = when (this) {
        OVERVIEW -> strings.sellerOverview
        ORDERS -> strings.sellerOrders
        MY_PRODUCTS -> strings.sellerMyProducts
        MY_SHOP -> strings.sellerMyShop
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FurnitureSellerDashboardScreen(
    user: User,
    allFurniture: List<Furniture>,
    allShops: List<Shop>,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onNavigate: (String) -> Unit,
    onViewFurniture: (Furniture) -> Unit,
    onViewShop: (Shop) -> Unit,
    onMarketplaceDataUpdated: (List<Furniture>, List<Shop>) -> Unit
) {
    val strings = LocalRoomifyStrings.current

    // Enforce official Seller/Admin authorization on the frontend workspace
    if (!user.canManageMarketplace()) {
        SellerAccountRequiredGate(
            user = user,
            onBrowseMarket = { onNavigate("furniture_dashboard") },
            onSwitchToSellerAccount = {
                onLogout()
                onNavigate("register:furniture_seller")
            },
            onBack = onBack
        )
        return
    }

    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)

    var activeSection by remember { mutableStateOf(SellerSection.OVERVIEW) }
    var myShops by remember(allShops, user.id) {
        mutableStateOf(allShops.filter { it.ownerId == user.id })
    }
    var myFurniture by remember(allFurniture, user.id, myShops) {
        val myShopIds = myShops.mapNotNull { it.id }.toSet()
        mutableStateOf(
            allFurniture.filter {
                it.postedBy == user.id || (it.shopId != null && it.shopId in myShopIds)
            }
        )
    }
    var sellerOrders by remember { mutableStateOf<List<MarketOrder>>(emptyList()) }

    var isRefreshing by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var editingItem by remember { mutableStateOf<Furniture?>(null) }
    var deletingItem by remember { mutableStateOf<Furniture?>(null) }
    var boostingItem by remember { mutableStateOf<Furniture?>(null) }
    var deletingShop by remember { mutableStateOf<Shop?>(null) }
    var showCreateShopModal by remember { mutableStateOf(false) }

    fun refreshMarketplaceData(feedback: Pair<Boolean, String>? = null) {
        scope.launch {
            isRefreshing = true
            try {
                val shopsRes = RoomifyApi.getMyShops()
                val allShopsRes = RoomifyApi.getAllShops()
                val myFurnRes = RoomifyApi.getMyFurniture()
                val allFurnRes = RoomifyApi.getAllFurniture()
                val ordersRes = RoomifyApi.getSellerOrders()

                val latestShops = if (allShopsRes.success && allShopsRes.data != null) {
                    allShopsRes.data!!.distinctBy { it.id }
                } else {
                    allShops
                }
                val latestFurn = if (allFurnRes.success && allFurnRes.data != null) {
                    allFurnRes.data!!
                } else {
                    allFurniture
                }

                myShops = if (shopsRes.success && shopsRes.data != null) {
                    shopsRes.data!!
                } else {
                    latestShops.filter { it.ownerId == user.id }
                }

                val myShopIds = myShops.mapNotNull { it.id }.toSet()
                myFurniture = if (myFurnRes.success && myFurnRes.data != null) {
                    myFurnRes.data!!
                } else {
                    latestFurn.filter {
                        it.postedBy == user.id || (it.shopId != null && it.shopId in myShopIds)
                    }
                }

                if (ordersRes.success && ordersRes.data != null) {
                    sellerOrders = ordersRes.data!!
                }

                onMarketplaceDataUpdated(latestFurn, latestShops)
                if (feedback != null) {
                    statusBanner = feedback
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                statusBanner = false to (e.message ?: "Failed to refresh seller data")
            } finally {
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(user.id) {
        refreshMarketplaceData()
    }

    val sidebarContent: @Composable () -> Unit = {
        SellerSidebarContent(
            user = user,
            myShops = myShops,
            myListingsCount = myFurniture.size,
            ordersCount = sellerOrders.size,
            activeSection = activeSection,
            onSelectSection = { section ->
                activeSection = section
                scope.launch { drawerState.close() }
            },
            onBrowsePublicMarket = {
                scope.launch { drawerState.close() }
                onNavigate("furniture_dashboard")
            },
            onBackToMap = {
                scope.launch { drawerState.close() }
                onBack()
            },
            onLogout = {
                scope.launch { drawerState.close() }
                onLogout()
            }
        )
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SellerSurface)
    ) {
        val isCompact = maxWidth < 840.dp
        val isPhone = maxWidth < 600.dp

        org.com.ui.components.PlatformBackHandler(enabled = isCompact && drawerState.isOpen) {
            scope.launch { drawerState.close() }
        }

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = SellerSurface,
                topBar = {
                    Surface(
                        color = Color.White,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, SellerBorder),
                        modifier = Modifier.statusBarsPadding()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(
                                    horizontal = if (isPhone) 12.dp else 16.dp,
                                    vertical = if (isPhone) 8.dp else 10.dp
                                ),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isPhone) 8.dp else 12.dp)
                        ) {
                            if (isCompact) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.size(48.dp)
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Menu", tint = SellerNavy)
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeSection.getTitle(strings),
                                    fontSize = if (isPhone) 16.sp else 19.sp,
                                    fontWeight = FontWeight.Black,
                                    color = SellerSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { refreshMarketplaceData() },
                                enabled = !isRefreshing,
                                modifier = Modifier.size(if (isPhone) 38.dp else 44.dp)
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = SellerNavy
                                    )
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = SellerNavy)
                                }
                            }

                            Button(
                                onClick = { onNavigate("post_furniture") },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = SellerNavy,
                                    contentColor = Color.White
                                ),
                                elevation = ButtonDefaults.buttonElevation(defaultElevation = 2.dp),
                                shape = RoundedCornerShape(12.dp),
                                contentPadding = if (isPhone) {
                                    PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                                } else {
                                    PaddingValues(horizontal = 16.dp, vertical = 10.dp)
                                }
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(
                                    text = if (isPhone) strings.postProductCta.replace("+ ", "") else strings.postProductCta,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = if (isPhone) 12.5.sp else 13.sp,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                },
                bottomBar = {
                    if (isPhone) {
                        NavigationBar(
                            containerColor = Color.White,
                            tonalElevation = 4.dp
                        ) {
                            SellerSection.entries.forEach { section ->
                                val selected = activeSection == section
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeSection = section },
                                    icon = {
                                        Icon(
                                            section.icon,
                                            contentDescription = section.getTitle(strings),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = section.getTitle(strings),
                                            fontSize = 10.5.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = SellerNavy,
                                        selectedTextColor = SellerNavy,
                                        indicatorColor = SellerNavy.copy(alpha = 0.12f),
                                        unselectedIconColor = Color(0xFF64748B),
                                        unselectedTextColor = Color(0xFF64748B)
                                    )
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                ) {
                    statusBanner?.let { (isSuccess, msg) ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            color = if (isSuccess) SellerGreenLight else SellerRedLight,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, if (isSuccess) SellerGreen.copy(alpha = 0.4f) else SellerRed.copy(alpha = 0.4f))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                    contentDescription = null,
                                    tint = if (isSuccess) SellerGreen else SellerRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    color = if (isSuccess) Color(0xFF166534) else SellerRed,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { statusBanner = null },
                                    modifier = Modifier.size(24.dp)
                                ) {
                                    Icon(Icons.Rounded.Close, null, modifier = Modifier.size(16.dp))
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        when (activeSection) {
                            SellerSection.OVERVIEW -> {
                                SellerOverviewTab(
                                    user = user,
                                    myShops = myShops,
                                    myFurniture = myFurniture,
                                    sellerOrders = sellerOrders,
                                    onManageShop = { activeSection = SellerSection.MY_SHOP },
                                    onManageInventory = { activeSection = SellerSection.MY_PRODUCTS },
                                    onManageOrders = { activeSection = SellerSection.ORDERS },
                                    onNavigatePostProduct = { onNavigate("post_furniture") },
                                    onViewDetail = onViewFurniture,
                                    onEditItem = { editingItem = it },
                                    onBoostItem = { boostingItem = it }
                                )
                            }
                            SellerSection.ORDERS -> {
                                SellerOrdersTab(
                                    sellerOrders = sellerOrders,
                                    myShops = myShops,
                                    onStatusUpdated = { orderId, newStatus ->
                                        scope.launch {
                                            val res = RoomifyApi.updateOrderStatus(orderId, newStatus)
                                            if (res.success) {
                                                refreshMarketplaceData(true to "Order #${orderId} status updated to ${newStatus}")
                                            } else {
                                                statusBanner = false to (res.message.ifBlank { "Failed to update order status" })
                                            }
                                        }
                                    }
                                )
                            }
                            SellerSection.MY_PRODUCTS -> {
                                SellerInventoryTab(
                                    myShops = myShops,
                                    myFurniture = myFurniture,
                                    onNavigatePostProduct = { onNavigate("post_furniture") },
                                    onViewDetail = onViewFurniture,
                                    onEditItem = { editingItem = it },
                                    onDeleteItem = { deletingItem = it },
                                    onBoostItem = { boostingItem = it },
                                    onToggleStatus = { item ->
                                        scope.launch {
                                            val id = item.id ?: return@launch
                                            val nextStatus = if (item.status.equals("SOLD", ignoreCase = true)) "AVAILABLE" else "SOLD"
                                            val nextStock = if (nextStatus == "AVAILABLE" && item.stockQuantity == 0) 1 else if (nextStatus == "SOLD") 0 else item.stockQuantity
                                            val res = RoomifyApi.updateFurniture(
                                                id,
                                                item.copy(status = nextStatus, stockQuantity = nextStock)
                                            )
                                            if (res.success) {
                                                refreshMarketplaceData(true to "Listing marked as $nextStatus")
                                            } else {
                                                statusBanner = false to (res.message.ifBlank { "Failed to update status" })
                                            }
                                        }
                                    }
                                )
                            }
                            SellerSection.MY_SHOP -> {
                                SellerShopManagementTab(
                                    user = user,
                                    myShops = myShops,
                                    myFurniture = myFurniture,
                                    onCreateNewShop = { showCreateShopModal = true },
                                    onViewShop = onViewShop,
                                    onShopSaved = { savedMsg ->
                                        refreshMarketplaceData(true to savedMsg)
                                    },
                                    onShopError = { err ->
                                        statusBanner = false to err
                                    },
                                    onDeleteShopRequest = { shop -> deletingShop = shop }
                                )
                            }
                        }
                    }
                }
            }
        }

        if (isCompact) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(
                        drawerContainerColor = SellerNavy,
                        drawerContentColor = Color.White,
                        modifier = Modifier.width(minOf(320.dp, maxWidth * 0.82f))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            sidebarContent()
                            IconButton(
                                onClick = { scope.launch { drawerState.close() } },
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .statusBarsPadding()
                                    .padding(top = 10.dp, end = 10.dp)
                                    .size(36.dp)
                                    .background(Color.White.copy(alpha = 0.18f), CircleShape)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Close drawer",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            ) {
                mainContent()
            }
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier.width(260.dp).fillMaxHeight(),
                    color = SellerNavy,
                    shadowElevation = 4.dp
                ) {
                    sidebarContent()
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    mainContent()
                }
            }
        }
    }

    // Edit Furniture Dialog
    editingItem?.let { item ->
        EditFurnitureModal(
            item = item,
            myShops = myShops,
            onDismiss = { editingItem = null },
            onSave = { updated ->
                scope.launch {
                    val id = updated.id ?: return@launch
                    val res = RoomifyApi.updateFurniture(id, updated)
                    if (res.success) {
                        editingItem = null
                        refreshMarketplaceData(true to "Product '${updated.title}' updated successfully")
                    } else {
                        statusBanner = false to (res.message.ifBlank { "Failed to update product" })
                    }
                }
            }
        )
    }

    // Delete Furniture Confirmation
    deletingItem?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingItem = null },
            title = { Text("Delete Product?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to permanently remove '${item.title}' from the marketplace?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val id = item.id ?: return@launch
                            val res = RoomifyApi.deleteFurniture(id)
                            if (res.success) {
                                deletingItem = null
                                refreshMarketplaceData(true to "Product deleted")
                            } else {
                                deletingItem = null
                                statusBanner = false to (res.message.ifBlank { "Failed to delete product" })
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SellerRed)
                ) {
                    Text("Delete", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingItem = null }) { Text("Cancel") }
            }
        )
    }

    // Boost Furniture Dialog
    boostingItem?.let { item ->
        SellerBoostModal(
            item = item,
            onDismiss = { boostingItem = null },
            onConfirmBoost = { days, payRef ->
                scope.launch {
                    val id = item.id ?: return@launch
                    val res = RoomifyApi.boostFurnitureItem(id, days, payRef)
                    if (res.success) {
                        boostingItem = null
                        refreshMarketplaceData(true to "Boost activated for '${item.title}' ($days days)")
                    } else {
                        statusBanner = false to (res.message.ifBlank { "Boost failed" })
                    }
                }
            }
        )
    }

    // Delete Shop Confirmation
    deletingShop?.let { shop ->
        AlertDialog(
            onDismissRequest = { deletingShop = null },
            title = { Text("Delete Shop '${shop.name}'?", fontWeight = FontWeight.Bold) },
            text = { Text("Your shop profile will be deleted and its products will remain under your personal inventory as standalone items.") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val id = shop.id ?: return@launch
                            val res = RoomifyApi.deleteShop(id)
                            if (res.success) {
                                deletingShop = null
                                refreshMarketplaceData(true to "Shop '${shop.name}' deleted")
                            } else {
                                deletingShop = null
                                statusBanner = false to (res.message.ifBlank { "Failed to delete shop" })
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = SellerRed)
                ) {
                    Text("Delete Shop", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingShop = null }) { Text("Cancel") }
            }
        )
    }

    // Create Additional Shop Modal
    if (showCreateShopModal) {
        CreateShopModalDialog(
            user = user,
            onDismiss = { showCreateShopModal = false },
            onCreated = { createdShop ->
                showCreateShopModal = false
                refreshMarketplaceData(true to "Official shop '${createdShop.name}' created")
            },
            onError = { err ->
                statusBanner = false to err
            }
        )
    }
}

@Composable
private fun SellerAccountRequiredGate(
    user: User,
    onBrowseMarket: () -> Unit,
    onSwitchToSellerAccount: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SellerSurface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, SellerBorder),
            elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier.padding(28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .background(SellerAmberLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Storefront, null, tint = SellerAmber, modifier = Modifier.size(34.dp))
                }

                Text(
                    text = "Official Furniture Seller Account Required",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = SellerNavy,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Your current account (${user.name}, role: ${user.role.uppercase()}) is registered as a marketplace buyer/housing user. Only registered Official Furniture Sellers can open shops, post products, and access the Seller Management Dashboard.",
                    fontSize = 13.sp,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Button(
                    onClick = onSwitchToSellerAccount,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SellerNavy)
                ) {
                    Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Register a Furniture Seller Account", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onBrowseMarket,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.ShoppingBag, null, modifier = Modifier.size(18.dp), tint = SellerNavy)
                    Spacer(Modifier.width(8.dp))
                    Text("Browse Furniture Marketplace", fontWeight = FontWeight.Bold, color = SellerNavy)
                }

                TextButton(onClick = onBack) {
                    Text("Go Back", color = Color(0xFF64748B))
                }
            }
        }
    }
}

@Composable
private fun SellerSidebarContent(
    user: User,
    myShops: List<Shop>,
    myListingsCount: Int,
    ordersCount: Int,
    activeSection: SellerSection,
    onSelectSection: (SellerSection) -> Unit,
    onBrowsePublicMarket: () -> Unit,
    onBackToMap: () -> Unit,
    onLogout: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val localizationManager = LocalLocalizationManager.current
    val currentLang = localizationManager.currentLanguage
    val primaryShop = myShops.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(Modifier.height(4.dp))

        // 1. Language Selector Toggle Pill (leaves right clearance for mobile X close button)
        Surface(
            color = Color.White.copy(alpha = 0.18f),
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f)),
            modifier = Modifier.fillMaxWidth().padding(end = 42.dp)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                val isSwahili = currentLang == Language.SWAHILI
                val swBg by animateColorAsState(if (isSwahili) Color.White else Color.Transparent)
                val enBg by animateColorAsState(if (!isSwahili) Color.White else Color.Transparent)

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { localizationManager.changeLanguage(Language.SWAHILI) },
                    color = swBg,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            color = if (isSwahili) SellerNavy else Color.White.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "SW",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "Kiswahili",
                            fontSize = 11.sp,
                            fontWeight = if (isSwahili) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSwahili) SellerNavy else Color.White
                        )
                    }
                }

                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(16.dp))
                        .clickable { localizationManager.changeLanguage(Language.ENGLISH) },
                    color = enBg,
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Surface(
                            color = if (!isSwahili) SellerNavy else Color.White.copy(alpha = 0.3f),
                            shape = RoundedCornerShape(4.dp)
                        ) {
                            Text(
                                "EN",
                                fontSize = 9.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "English",
                            fontSize = 11.sp,
                            fontWeight = if (!isSwahili) FontWeight.Bold else FontWeight.Medium,
                            color = if (!isSwahili) SellerNavy else Color.White
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // 2. Shop Header Info
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .background(
                        Brush.linearGradient(listOf(Color(0xFFFFB300), Color(0xFFF59E0B))),
                        RoundedCornerShape(13.dp)
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Storefront, null, tint = SellerNavy, modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = primaryShop?.name ?: user.businessName ?: user.name,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 15.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (primaryShop?.verified == true) strings.verifiedShopBadge else strings.sellerPortalTitle,
                    color = if (primaryShop?.verified == true) Color(0xFF86EFAC) else Color(0xFFFDE68A),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(4.dp))

        // 3. Independently Scrollable Navigation Sections
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            SellerSection.entries.forEach { section ->
                val selected = activeSection == section
                // Count badges: permanently remove from MY_SHOP, hide when count is 0
                val badgeCount = when (section) {
                    SellerSection.ORDERS -> ordersCount.takeIf { it > 0 }
                    SellerSection.MY_PRODUCTS -> myListingsCount.takeIf { it > 0 }
                    else -> null
                }

                Surface(
                    onClick = { onSelectSection(section) },
                    color = if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            section.icon,
                            contentDescription = null,
                            tint = if (selected) Color(0xFFFFB300) else Color.White.copy(alpha = 0.78f),
                            modifier = Modifier.size(19.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = section.getTitle(strings),
                            color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            fontSize = 13.5.sp,
                            modifier = Modifier.weight(1f)
                        )
                        if (badgeCount != null) {
                            Surface(
                                color = if (selected) Color(0xFFFFB300).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = "$badgeCount",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

        Surface(
            onClick = onBrowsePublicMarket,
            color = Color.White.copy(alpha = 0.08f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Public, null, tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Marketplace", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Surface(
            onClick = onBackToMap,
            color = Color.Transparent,
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, null, tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Back to Map", color = Color.White.copy(alpha = 0.9f), fontSize = 12.5.sp)
            }
        }

        Surface(
            onClick = onLogout,
            color = Color(0xFFEF4444).copy(alpha = 0.18f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.AutoMirrored.Rounded.Logout, null, tint = Color(0xFFFCA5A5), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Sign Out", color = Color(0xFFFECACA), fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun SellerOverviewTab(
    user: User,
    myShops: List<Shop>,
    myFurniture: List<Furniture>,
    sellerOrders: List<MarketOrder>,
    onManageShop: () -> Unit,
    onManageInventory: () -> Unit,
    onManageOrders: () -> Unit,
    onNavigatePostProduct: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onEditItem: (Furniture) -> Unit,
    onBoostItem: (Furniture) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val primaryShop = myShops.firstOrNull()

    val availableCount = myFurniture.count { it.status.equals("AVAILABLE", ignoreCase = true) }
    val soldCount = myFurniture.count { it.status.equals("SOLD", ignoreCase = true) }
    val totalViews = myFurniture.sumOf { it.viewsCount } + myShops.sumOf { it.viewsCount }
    val totalLeads = myFurniture.sumOf { it.whatsappClicks + it.callClicks + it.inquiriesCount } +
            myShops.sumOf { it.whatsappClicks + it.callClicks + it.inquiriesCount }
    val totalCustomerReach = totalViews + totalLeads

    val activeOrdersCount = sellerOrders.count {
        it.status.equals("PAID", true) ||
                it.status.equals("PREPARING", true) ||
                it.status.equals("OUT_FOR_DELIVERY", true) ||
                it.status.equals("PENDING_PAYMENT", true) ||
                it.status.equals("PENDING", true)
    }

    val totalSalesTzs = sellerOrders.filter {
        it.status.equals("COMPLETED", true) || it.status.equals("PAID", true)
    }.sumOf { it.totalPriceTzs }

    // Onboarding checklist completion status
    val step1Done = primaryShop != null && primaryShop.latitude != 0.0
    val step2Done = primaryShop?.payoutPhone?.isNotBlank() == true
    val step3Done = myFurniture.isNotEmpty()
    val showOnboarding = !(step1Done && step2Done && step3Done)

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // 1. Sleek Hero Card
        item {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = SellerNavy,
                shadowElevation = 6.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(
                            Brush.linearGradient(
                                listOf(Color(0xFF0F1B5C), SellerNavy, Color(0xFF283593))
                            )
                        )
                        .padding(22.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text(
                                    text = primaryShop?.name ?: user.businessName ?: user.name,
                                    color = Color.White,
                                    fontSize = 22.sp,
                                    fontWeight = FontWeight.Black,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (primaryShop?.address?.isNotBlank() == true) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.LocationOn,
                                            contentDescription = null,
                                            tint = Color(0xFFFDE68A),
                                            modifier = Modifier.size(14.dp)
                                        )
                                        Text(
                                            text = primaryShop.address ?: "",
                                            color = Color.White.copy(alpha = 0.82f),
                                            fontSize = 12.5.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            if (primaryShop != null) {
                                Surface(
                                    color = if (primaryShop.verified) SellerGreen else SellerAmber,
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (primaryShop.verified) Icons.Rounded.Verified else Icons.Rounded.Storefront,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (primaryShop.verified) strings.verifiedShopBadge else strings.pendingVerification,
                                            color = Color.White,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }

                        // Hero Action Button (ONE clear CTA)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            if (primaryShop == null) {
                                Button(
                                    onClick = onManageShop,
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300), contentColor = SellerNavy),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Storefront, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.setUpShop, fontWeight = FontWeight.Black, fontSize = 13.sp)
                                }
                            } else {
                                Button(
                                    onClick = {
                                        val shopLink = "https://wa.me/?text=Check%20out%20my%20Roomify%20Shop%20'${primaryShop.name}'%20on%20Roomify%20Market!"
                                        uriHandler.openUri(shopLink)
                                    },
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.shareShopWhatsApp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 2. Guided 3-Step Onboarding Card (Hides when all 3 are done)
        if (showOnboarding) {
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.5.dp, SellerNavy.copy(alpha = 0.25f)),
                    shadowElevation = 2.dp,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(SellerNavy.copy(alpha = 0.1f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Checklist, null, tint = SellerNavy, modifier = Modifier.size(20.dp))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.onboardingTitle,
                                    fontWeight = FontWeight.Black,
                                    fontSize = 15.5.sp,
                                    color = SellerNavy
                                )
                                Text(
                                    text = "Complete these 3 steps to start accepting orders on Roomify Market.",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }

                        HorizontalDivider(color = SellerBorder)

                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerOnboardingStepRow(
                                stepNum = 1,
                                title = strings.onboardingStep1,
                                isCompleted = step1Done,
                                onClick = onManageShop
                            )
                            SellerOnboardingStepRow(
                                stepNum = 2,
                                title = strings.onboardingStep2,
                                isCompleted = step2Done,
                                onClick = onManageShop
                            )
                            SellerOnboardingStepRow(
                                stepNum = 3,
                                title = strings.onboardingStep3,
                                isCompleted = step3Done,
                                onClick = onNavigatePostProduct
                            )
                        }
                    }
                }
            }
        }

        // 3. Upgrade Stat Cards (4 Actionable Cards)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isPhone = maxWidth < 540.dp
                if (isPhone) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerKpiCard(
                                label = strings.totalSales,
                                value = CurrencyManager.formatPrice(totalSalesTzs),
                                icon = Icons.Rounded.Payments,
                                tint = SellerGreen,
                                modifier = Modifier.weight(1f),
                                onClick = onManageOrders
                            )
                            SellerKpiCard(
                                label = strings.activeOrders,
                                value = "$activeOrdersCount",
                                icon = Icons.Rounded.ShoppingBag,
                                tint = SellerNavy,
                                modifier = Modifier.weight(1f),
                                onClick = onManageOrders
                            )
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerKpiCard(
                                label = strings.customerReach,
                                value = "$totalCustomerReach",
                                icon = Icons.Rounded.TrendingUp,
                                tint = SellerAmber,
                                subLabel = strings.customerReachSub,
                                modifier = Modifier.weight(1f),
                                onClick = onManageInventory
                            )
                            SellerKpiCard(
                                label = strings.sellerMyProducts,
                                value = "$availableCount active",
                                icon = Icons.Rounded.Inventory2,
                                tint = Color(0xFF2563EB),
                                subLabel = "$soldCount sold",
                                modifier = Modifier.weight(1f),
                                onClick = onManageInventory
                            )
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        SellerKpiCard(
                            label = strings.totalSales,
                            value = CurrencyManager.formatPrice(totalSalesTzs),
                            icon = Icons.Rounded.Payments,
                            tint = SellerGreen,
                            modifier = Modifier.weight(1f),
                            onClick = onManageOrders
                        )
                        SellerKpiCard(
                            label = strings.activeOrders,
                            value = "$activeOrdersCount",
                            icon = Icons.Rounded.ShoppingBag,
                            tint = SellerNavy,
                            modifier = Modifier.weight(1f),
                            onClick = onManageOrders
                        )
                        SellerKpiCard(
                            label = strings.customerReach,
                            value = "$totalCustomerReach",
                            icon = Icons.Rounded.TrendingUp,
                            tint = SellerAmber,
                            subLabel = strings.customerReachSub,
                            modifier = Modifier.weight(1f),
                            onClick = onManageInventory
                        )
                        SellerKpiCard(
                            label = strings.sellerMyProducts,
                            value = "$availableCount active",
                            icon = Icons.Rounded.Inventory2,
                            tint = Color(0xFF2563EB),
                            subLabel = "$soldCount sold",
                            modifier = Modifier.weight(1f),
                            onClick = onManageInventory
                        )
                    }
                }
            }
        }

        // 4. Recent Products Header
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(strings.marketRecentProductsTitle, fontWeight = FontWeight.Black, fontSize = 16.sp, color = SellerSlate)
                if (myFurniture.isNotEmpty()) {
                    TextButton(onClick = onManageInventory) {
                        Text(strings.viewAll, fontWeight = FontWeight.Bold, color = SellerNavy)
                    }
                }
            }
        }

        if (myFurniture.isEmpty()) {
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, SellerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(SellerNavy.copy(alpha = 0.08f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Chair, null, tint = SellerNavy, modifier = Modifier.size(28.dp))
                        }
                        Text(strings.noProductsListedYet, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SellerSlate)
                        Text(
                            strings.noProductsListedSubtitle,
                            fontSize = 12.5.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                        Button(
                            onClick = onNavigatePostProduct,
                            colors = ButtonDefaults.buttonColors(containerColor = SellerNavy),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(strings.postFirstProductCta, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        } else {
            items(myFurniture.take(5), key = { it.id ?: it.hashCode() }) { item ->
                SellerQuickListingRow(
                    item = item,
                    onView = { onViewDetail(item) },
                    onEdit = { onEditItem(item) },
                    onBoost = { onBoostItem(item) }
                )
            }
        }
    }
}

@Composable
private fun SellerOnboardingStepRow(
    stepNum: Int,
    title: String,
    isCompleted: Boolean,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isCompleted) SellerGreenLight.copy(alpha = 0.5f) else SellerSurface,
        border = BorderStroke(1.dp, if (isCompleted) SellerGreen.copy(alpha = 0.3f) else SellerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 11.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .background(
                        if (isCompleted) SellerGreen else SellerNavy.copy(alpha = 0.12f),
                        CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                if (isCompleted) {
                    Icon(Icons.Rounded.Check, null, tint = Color.White, modifier = Modifier.size(16.dp))
                } else {
                    Text("$stepNum", fontSize = 12.sp, fontWeight = FontWeight.Black, color = SellerNavy)
                }
            }

            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = if (isCompleted) FontWeight.SemiBold else FontWeight.Bold,
                color = if (isCompleted) Color(0xFF166534) else SellerSlate,
                modifier = Modifier.weight(1f)
            )

            Icon(
                Icons.Rounded.ChevronRight,
                contentDescription = null,
                tint = if (isCompleted) SellerGreen else SellerNavy,
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun SellerKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
    subLabel: String? = null,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        color = Color.White,
        shadowElevation = 1.dp,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SellerBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(tint.copy(alpha = 0.12f), RoundedCornerShape(10.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, null, tint = tint, modifier = Modifier.size(19.dp))
                }
                Text(value, fontSize = 17.sp, fontWeight = FontWeight.Black, color = SellerSlate)
            }
            Column {
                Text(
                    text = label,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = SellerSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (subLabel != null) {
                    Text(
                        text = subLabel,
                        fontSize = 10.5.sp,
                        fontWeight = FontWeight.Medium,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun SellerQuickListingRow(
    item: Furniture,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onBoost: () -> Unit
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, SellerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color(0xFFE2E8F0))
                    .clickable(onClick = onView),
                contentAlignment = Alignment.Center
            ) {
                val url = item.firstImageUrl
                if (!url.isNullOrBlank()) {
                    org.com.ui.components.RoomifyImage(
                        url = url,
                        contentDescription = item.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Rounded.Chair, null, tint = Color.Gray)
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = SellerSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    CurrencyManager.formatPrice(item.price.toLong()),
                    fontSize = 12.5.sp,
                    color = SellerGreen,
                    fontWeight = FontWeight.Bold
                )
                Text("Stock: ${item.stockQuantity} • Views: ${item.viewsCount}", fontSize = 11.sp, color = Color(0xFF64748B))
            }

            IconButton(onClick = onEdit) {
                Icon(Icons.Rounded.Edit, contentDescription = "Edit", tint = SellerNavy)
            }
            IconButton(onClick = onBoost) {
                Icon(Icons.Rounded.RocketLaunch, contentDescription = "Boost", tint = SellerAmber)
            }
        }
    }
}

@Composable
private fun SellerOrdersTab(
    sellerOrders: List<MarketOrder>,
    myShops: List<Shop>,
    onStatusUpdated: (Long, String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    var selectedFilter by remember { mutableStateOf("ALL") }

    val totalEarnedTzs = sellerOrders.filter {
        it.status.equals("COMPLETED", true) || it.status.equals("PAID", true)
    }.sumOf { it.totalPriceTzs }

    val pendingPayoutTzs = sellerOrders.filter {
        it.status.equals("PAID", true) ||
                it.status.equals("PREPARING", true) ||
                it.status.equals("OUT_FOR_DELIVERY", true)
    }.sumOf { it.totalPriceTzs }

    val filteredOrders = remember(sellerOrders, selectedFilter) {
        when (selectedFilter) {
            "PENDING" -> sellerOrders.filter {
                it.status.equals("PENDING", true) || it.status.equals("PENDING_PAYMENT", true) || it.status.equals("PAID", true)
            }
            "PREPARING" -> sellerOrders.filter {
                it.status.equals("PREPARING", true) || it.status.equals("OUT_FOR_DELIVERY", true)
            }
            "COMPLETED" -> sellerOrders.filter {
                it.status.equals("COMPLETED", true) || it.status.equals("DELIVERED", true)
            }
            else -> sellerOrders
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. Top Payout Strip
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, SellerBorder),
                shadowElevation = 1.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    horizontalArrangement = Arrangement.SpaceAround,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.totalEarned, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            CurrencyManager.formatPrice(totalEarnedTzs),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = SellerGreen
                        )
                    }
                    Box(modifier = Modifier.height(36.dp).width(1.dp).background(SellerBorder))
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(strings.pendingPayout, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF64748B))
                        Spacer(Modifier.height(4.dp))
                        Text(
                            CurrencyManager.formatPrice(pendingPayoutTzs),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = SellerAmber
                        )
                    }
                }
            }

            // 2. Filter Tabs
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "${strings.ordersAll} (${sellerOrders.size})",
                    "PENDING" to strings.ordersPending,
                    "PREPARING" to strings.ordersPreparing,
                    "COMPLETED" to strings.ordersCompleted
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = selectedFilter == key,
                        onClick = { selectedFilter = key },
                        label = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.5.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SellerNavy,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = Color(0xFF475569)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = selectedFilter == key,
                            borderColor = SellerBorder,
                            selectedBorderColor = SellerNavy
                        )
                    )
                }
            }

            // 3. Orders List or Empty State
            if (filteredOrders.isEmpty()) {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(18.dp),
                    border = BorderStroke(1.dp, SellerBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(SellerNavy.copy(alpha = 0.08f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.ShoppingBag, null, tint = SellerNavy, modifier = Modifier.size(28.dp))
                        }
                        Text(strings.noOrdersYetTitle, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SellerSlate)
                        Text(
                            strings.noOrdersYetSubtitle,
                            fontSize = 12.5.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                        val primaryShop = myShops.firstOrNull()
                        if (primaryShop != null) {
                            Button(
                                onClick = {
                                    val shopLink = "https://wa.me/?text=Check%20out%20my%20Roomify%20Shop%20'${primaryShop.name}'%20on%20Roomify%20Market!"
                                    uriHandler.openUri(shopLink)
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(Icons.Rounded.Share, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(strings.shareShopWhatsApp, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
                    items(filteredOrders, key = { it.id ?: it.hashCode() }) { order ->
                        SellerOrderCard(
                            order = order,
                            onStatusUpdated = { newStatus ->
                                order.id?.let { onStatusUpdated(it, newStatus) }
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SellerOrderCard(
    order: MarketOrder,
    onStatusUpdated: (String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val isPaid = order.status.equals("PAID", true) || order.status.equals("COMPLETED", true) || order.status.equals("PREPARING", true) || order.status.equals("OUT_FOR_DELIVERY", true)

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SellerBorder),
        shadowElevation = 1.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Header: Ref ID & Payment Status
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("#RMF-${order.id ?: 1000}", fontWeight = FontWeight.Black, fontSize = 15.sp, color = SellerNavy)
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(order.itemType, fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF475569), modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp))
                    }
                }

                Surface(
                    color = if (isPaid) SellerGreenLight else SellerAmberLight,
                    shape = RoundedCornerShape(999.dp)
                ) {
                    Text(
                        text = if (isPaid) strings.paidBadge else strings.pendingPaymentBadge,
                        color = if (isPaid) SellerGreen else SellerAmber,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            HorizontalDivider(color = SellerBorder)

            // Order Item details
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(SellerNavy.copy(alpha = 0.08f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Chair, null, tint = SellerNavy, modifier = Modifier.size(26.dp))
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(order.itemTitle, fontWeight = FontWeight.Bold, fontSize = 14.5.sp, color = SellerSlate)
                    Text("Qty: ${order.quantity} • Total: ${CurrencyManager.formatPrice(order.totalPriceTzs)}", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SellerGreen)
                }
            }

            // Buyer & Delivery info
            Surface(
                color = SellerSurface,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.Person, null, tint = SellerNavy, modifier = Modifier.size(15.dp))
                        Text(order.buyerName, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SellerSlate)
                        Text("(${order.buyerPhone})", fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Icon(Icons.Rounded.LocationOn, null, tint = SellerAmber, modifier = Modifier.size(15.dp))
                        Text(order.deliveryArea, fontSize = 12.sp, color = Color(0xFF475569))
                    }
                    if (!order.deliveryNote.isNullOrBlank()) {
                        Text("Note: ${order.deliveryNote}", fontSize = 11.5.sp, color = Color(0xFF64748B))
                    }
                }
            }

            // Quick Contact Row + Fulfillment Action
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = {
                        val cleanPhone = cleanPhoneForWhatsApp(order.buyerPhone)
                        val waUrl = "https://wa.me/$cleanPhone?text=Hello%20${order.buyerName},%20regarding%20your%20Roomify%20order%20%23RMF-${order.id}..."
                        uriHandler.openUri(waUrl)
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366), contentColor = Color.White),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Chat, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(strings.whatsAppBuyer, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = {
                        val cleanPhone = order.buyerPhone.filter { it.isDigit() || it == '+' }
                        uriHandler.openUri("tel:$cleanPhone")
                    },
                    border = BorderStroke(1.dp, SellerNavy),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.Call, null, modifier = Modifier.size(15.dp), tint = SellerNavy)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.callBuyer, fontSize = 11.5.sp, color = SellerNavy, fontWeight = FontWeight.Bold)
                }

                Spacer(Modifier.weight(1f))

                // Fulfillment Cycling Button
                when {
                    order.status.equals("PENDING", true) || order.status.equals("PENDING_PAYMENT", true) || order.status.equals("PAID", true) -> {
                        Button(
                            onClick = { onStatusUpdated("PREPARING") },
                            colors = ButtonDefaults.buttonColors(containerColor = SellerNavy),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(strings.startPreparing, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    order.status.equals("PREPARING", true) -> {
                        Button(
                            onClick = { onStatusUpdated("OUT_FOR_DELIVERY") },
                            colors = ButtonDefaults.buttonColors(containerColor = SellerAmber),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(strings.outForDelivery, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    order.status.equals("OUT_FOR_DELIVERY", true) -> {
                        Button(
                            onClick = { onStatusUpdated("COMPLETED") },
                            colors = ButtonDefaults.buttonColors(containerColor = SellerGreen),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(strings.markDelivered, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                    else -> {
                        Surface(
                            color = SellerGreenLight,
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.CheckCircle, null, tint = SellerGreen, modifier = Modifier.size(14.dp))
                                Text(strings.deliveredBadge, fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = SellerGreen)
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SellerShopManagementTab(
    user: User,
    myShops: List<Shop>,
    myFurniture: List<Furniture>,
    onCreateNewShop: () -> Unit,
    onViewShop: (Shop) -> Unit,
    onShopSaved: (String) -> Unit,
    onShopError: (String) -> Unit,
    onDeleteShopRequest: (Shop) -> Unit
) {
    val scope = rememberCoroutineScope()
    val ctx = LocalPlatformContext.current
    val strings = LocalRoomifyStrings.current

    val mainShopForm: @Composable (Shop, Boolean) -> Unit = { shopToEdit, isNew ->
        ShopEditorForm(
            initialShop = shopToEdit,
            isNew = isNew,
            onSave = { draft, newImages ->
                scope.launch {
                    if (isNew) {
                        val res = RoomifyApi.createShop(draft.copy(ownerId = user.id))
                        if (res.success && res.data?.id != null) {
                            val shopId = res.data!!.id!!
                            if (newImages.isNotEmpty()) {
                                val bytes = newImages.map { it.readByteArray(ctx) }
                                RoomifyApi.uploadShopImages(shopId, bytes)
                            }
                            onShopSaved("Shop '${res.data!!.name}' created!")
                        } else {
                            onShopError(res.message.ifBlank { "Failed to create shop" })
                        }
                    } else {
                        val id = shopToEdit.id ?: return@launch
                        val res = RoomifyApi.updateShop(id, draft)
                        if (res.success) {
                            if (newImages.isNotEmpty()) {
                                val bytes = newImages.map { it.readByteArray(ctx) }
                                RoomifyApi.uploadShopImages(id, bytes)
                            }
                            onShopSaved("Shop '${draft.name}' updated successfully")
                        } else {
                            onShopError(res.message.ifBlank { "Failed to update shop" })
                        }
                    }
                }
            }
        )
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .widthIn(max = 840.dp)
                .fillMaxSize()
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (myShops.isEmpty()) {
                mainShopForm(
                    Shop(
                        name = user.businessName ?: "${user.name}'s Shop",
                        contactPhone = user.phone ?: "",
                        whatsappPhone = user.phone ?: "",
                        contactEmail = user.email,
                        address = "",
                        sellerCategory = "Furniture",
                        ownerId = user.id,
                        latitude = 0.0,
                        longitude = 0.0
                    ),
                    true
                )
            } else {
                var selectedShopId by remember(myShops) { mutableStateOf(myShops.firstOrNull()?.id) }
                val activeShop = myShops.find { it.id == selectedShopId } ?: myShops.first()
                val shopItemsCount = myFurniture.count { it.shopId == activeShop.id }

                // Shop Switcher
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f).horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        myShops.forEach { shop ->
                            FilterChip(
                                selected = shop.id == activeShop.id,
                                onClick = { selectedShopId = shop.id },
                                label = { Text(shop.name, fontWeight = FontWeight.Bold) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SellerNavy,
                                    selectedLabelColor = Color.White
                                ),
                                leadingIcon = {
                                    Icon(
                                        if (shop.verified) Icons.Rounded.Verified else Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                        }
                    }
                    Spacer(Modifier.width(8.dp))
                    OutlinedButton(onClick = onCreateNewShop, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.AddBusiness, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("New Shop", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }

                // Verification & Shop Header Card
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, SellerBorder)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        activeShop.name,
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = SellerNavy,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Surface(
                                        color = if (activeShop.verified) SellerGreenLight else SellerAmberLight,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = if (activeShop.verified) strings.verifiedShopBadge else strings.pendingVerification,
                                            color = if (activeShop.verified) SellerGreen else SellerAmber,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                        )
                                    }
                                }
                                Text(
                                    text = "${activeShop.sellerCategory ?: "Furniture"} • $shopItemsCount items",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B)
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                OutlinedButton(
                                    onClick = { onViewShop(activeShop) },
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                                ) {
                                    Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Preview", fontSize = 12.sp)
                                }
                                IconButton(onClick = { onDeleteShopRequest(activeShop) }) {
                                    Icon(Icons.Rounded.DeleteOutline, contentDescription = "Delete Shop", tint = SellerRed)
                                }
                            }
                        }
                    }
                }

                // Editable Shop Form
                key(activeShop.id) {
                    mainShopForm(activeShop, false)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopEditorForm(
    initialShop: Shop,
    isNew: Boolean,
    onSave: (Shop, List<KmpFile>) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var name by remember { mutableStateOf(initialShop.name) }
    var description by remember { mutableStateOf(initialShop.description) }
    var category by remember { mutableStateOf(initialShop.sellerCategory ?: "Furniture") }
    var phone by remember { mutableStateOf(initialShop.contactPhone ?: "") }
    var whatsapp by remember { mutableStateOf(initialShop.whatsappPhone ?: initialShop.contactPhone ?: "") }
    var sameAsPhone by remember { mutableStateOf(false) }
    var email by remember { mutableStateOf(initialShop.contactEmail ?: "") }
    var website by remember { mutableStateOf(initialShop.websiteUrl ?: "") }
    var address by remember { mutableStateOf(initialShop.address ?: "") }
    var latitude by remember { mutableStateOf(if (initialShop.latitude != 0.0) initialShop.latitude.toString() else "") }
    var longitude by remember { mutableStateOf(if (initialShop.longitude != 0.0) initialShop.longitude.toString() else "") }
    var deliveryAvailable by remember { mutableStateOf(initialShop.deliveryAvailable) }
    var storePickup by remember { mutableStateOf(initialShop.storePickup) }
    var deliveryTerms by remember { mutableStateOf(initialShop.deliveryTerms ?: strings.deliveryOptionBuyerPays) }
    var openingHours by remember { mutableStateOf(initialShop.openingHours ?: "") }
    var payoutProvider by remember { mutableStateOf(initialShop.payoutProvider ?: "M-Pesa") }
    var payoutPhone by remember { mutableStateOf(initialShop.payoutPhone ?: "") }
    var payoutName by remember { mutableStateOf(initialShop.payoutName ?: "") }
    var tinNumber by remember { mutableStateOf(initialShop.tinNumber ?: "") }

    var selectedImages by remember { mutableStateOf<List<KmpFile>>(emptyList()) }
    var showMapPicker by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    // Clean retail shop categories (NO Fundi!)
    val shopCategories = listOf(
        "Furniture",
        "Home Decor",
        "Lighting",
        "Flowers & Plants",
        "Home Appliances"
    )

    val deliveryTermsOptions = listOf(
        strings.deliveryOptionFreeDar,
        strings.deliveryOptionBuyerPays,
        strings.deliveryOptionUpcountry
    )

    val payoutProviders = listOf(
        "M-Pesa",
        "Mixx by Yas",
        "Airtel Money",
        "HaloPesa",
        "Lipa Namba"
    )

    val imagePicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { files -> selectedImages = selectedImages + files }
    )

    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SellerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            Text(
                text = if (isNew) strings.setUpShop else "Edit Shop Profile",
                fontWeight = FontWeight.Black,
                fontSize = 17.sp,
                color = SellerNavy
            )

            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Shop Name *") },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Category Selection (Navy theme chips)
            Text("Category", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = SellerSlate)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shopCategories.forEach { cat ->
                    FilterChip(
                        selected = category.equals(cat, ignoreCase = true),
                        onClick = { category = cat },
                        label = { Text(cat, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SellerNavy,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = Color(0xFF475569)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = category.equals(cat, ignoreCase = true),
                            borderColor = SellerBorder,
                            selectedBorderColor = SellerNavy
                        )
                    )
                }
            }

            OutlinedTextField(
                value = description,
                onValueChange = { description = it },
                label = { Text("Description") },
                minLines = 2,
                maxLines = 4,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Contact Info + "Same as Phone" Checkbox
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isPhone = maxWidth < 520.dp
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ResponsiveTwoColumn(
                        isCompact = isPhone,
                        first = { mod ->
                            OutlinedTextField(
                                value = phone,
                                onValueChange = {
                                    phone = it
                                    if (sameAsPhone) whatsapp = it
                                },
                                label = { Text("Phone *") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = mod
                            )
                        },
                        second = { mod ->
                            Column(modifier = mod) {
                                OutlinedTextField(
                                    value = whatsapp,
                                    onValueChange = { whatsapp = it },
                                    label = { Text("WhatsApp") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.clickable {
                                        sameAsPhone = !sameAsPhone
                                        if (sameAsPhone) whatsapp = phone
                                    }
                                ) {
                                    Checkbox(
                                        checked = sameAsPhone,
                                        onCheckedChange = {
                                            sameAsPhone = it
                                            if (it) whatsapp = phone
                                        },
                                        colors = CheckboxDefaults.colors(checkedColor = SellerNavy)
                                    )
                                    Text(strings.sameAsPhone, fontSize = 12.sp, color = Color(0xFF475569))
                                }
                            }
                        }
                    )

                    ResponsiveTwoColumn(
                        isCompact = isPhone,
                        first = { mod ->
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text(strings.emailOptional) },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = mod
                            )
                        },
                        second = { mod ->
                            OutlinedTextField(
                                value = website,
                                onValueChange = { website = it },
                                label = { Text("Website / Instagram") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = mod
                            )
                        }
                    )
                }
            }

            // Delivery & Pickup Side-by-Side (Left-aligned, spaced 24.dp)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = deliveryAvailable,
                        onCheckedChange = { deliveryAvailable = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SellerNavy
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Delivery", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SellerSlate)
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Switch(
                        checked = storePickup,
                        onCheckedChange = { storePickup = it },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = SellerNavy
                        )
                    )
                    Spacer(Modifier.width(8.dp))
                    Text("Pickup", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SellerSlate)
                }
            }

            // Delivery Terms Selector
            Text(strings.deliveryTermsLabel, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = SellerSlate)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                deliveryTermsOptions.forEach { option ->
                    FilterChip(
                        selected = deliveryTerms.equals(option, ignoreCase = true),
                        onClick = { deliveryTerms = option },
                        label = { Text(option, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SellerNavy,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = Color(0xFF475569)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = deliveryTerms.equals(option, ignoreCase = true),
                            borderColor = SellerBorder,
                            selectedBorderColor = SellerNavy
                        )
                    )
                }
            }

            // Opening Hours Text Field
            OutlinedTextField(
                value = openingHours,
                onValueChange = { openingHours = it },
                label = { Text(strings.openingHoursLabel) },
                placeholder = { Text(strings.openingHoursPlaceholder) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            // Mobile Money Payout Section
            Surface(
                color = SellerSurface,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, SellerBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(strings.payoutSectionTitle, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = SellerNavy)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        payoutProviders.forEach { prov ->
                            FilterChip(
                                selected = payoutProvider.equals(prov, ignoreCase = true),
                                onClick = { payoutProvider = prov },
                                label = { Text(prov, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = SellerNavy,
                                    selectedLabelColor = Color.White
                                )
                            )
                        }
                    }
                    ResponsiveTwoColumn(
                        isCompact = true,
                        first = { mod ->
                            OutlinedTextField(
                                value = payoutPhone,
                                onValueChange = { payoutPhone = it },
                                label = { Text(strings.payoutPhoneLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = mod
                            )
                        },
                        second = { mod ->
                            OutlinedTextField(
                                value = payoutName,
                                onValueChange = { payoutName = it },
                                label = { Text(strings.payoutNameLabel) },
                                singleLine = true,
                                shape = RoundedCornerShape(10.dp),
                                modifier = mod
                            )
                        }
                    )
                }
            }

            // Map Location Pin Slot
            val hasMapPin = (latitude.toDoubleOrNull() ?: 0.0) != 0.0 || (longitude.toDoubleOrNull() ?: 0.0) != 0.0
            Surface(
                onClick = { showMapPicker = true },
                shape = RoundedCornerShape(14.dp),
                color = if (hasMapPin) Color(0xFFF0FDF4) else Color(0xFFF8FAFC),
                border = BorderStroke(
                    width = if (hasMapPin) 1.5.dp else 1.dp,
                    color = if (hasMapPin) SellerGreen.copy(alpha = 0.5f) else SellerNavy.copy(alpha = 0.3f)
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .background(
                                if (hasMapPin) SellerGreenLight else SellerNavy.copy(alpha = 0.1f),
                                RoundedCornerShape(10.dp)
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            if (hasMapPin) Icons.Rounded.LocationOn else Icons.Rounded.Map,
                            contentDescription = null,
                            tint = if (hasMapPin) SellerGreen else SellerNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = address.ifBlank { "Pin Shop Location on Map *" },
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = if (hasMapPin) SellerSlate else SellerNavy,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = if (hasMapPin) "${latitude.take(9)}, ${longitude.take(9)}" else "Tap to select exact location on map",
                            fontSize = 11.5.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    OutlinedButton(
                        onClick = { showMapPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                    ) {
                        Text(if (hasMapPin) "Change" else "Pin Map", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            // Shop Verification & TIN Number
            Surface(
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Shop Verification Status", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = SellerSlate)
                        Surface(
                            color = if (initialShop.verified) SellerGreenLight else SellerAmberLight,
                            shape = RoundedCornerShape(999.dp)
                        ) {
                            Text(
                                text = if (initialShop.verified) strings.verifiedShopBadge else strings.pendingVerification,
                                color = if (initialShop.verified) SellerGreen else SellerAmber,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                    OutlinedTextField(
                        value = tinNumber,
                        onValueChange = { tinNumber = it },
                        label = { Text(strings.tinNumberLabel) },
                        singleLine = true,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }

            // Photos Upload Section (Dashed Upload Slot beneath label)
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = strings.shopPhotosLabel,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = SellerSlate
                )

                // Dashed Compact Upload Slot
                val stroke = Stroke(width = 3f, pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 10f), 0f))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(90.dp)
                        .drawWithContent {
                            drawContent()
                            drawRoundRect(color = SellerNavy.copy(alpha = 0.4f), style = stroke)
                        }
                        .background(SellerNavy.copy(alpha = 0.03f), RoundedCornerShape(12.dp))
                        .clickable { imagePicker.launch() },
                    contentAlignment = Alignment.Center
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, tint = SellerNavy, modifier = Modifier.size(24.dp))
                        Text("Add Photos / Picha za Duka", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = SellerNavy)
                    }
                }

                // Photo Previews
                if (initialShop.fullImageUrls.isNotEmpty() || selectedImages.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(initialShop.fullImageUrls) { imgUrl ->
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFFF1F5F9))
                            ) {
                                org.com.ui.components.RoomifyImage(
                                    url = imgUrl,
                                    contentDescription = initialShop.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                        items(selectedImages) { newFile ->
                            Box(
                                modifier = Modifier
                                    .size(76.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(SellerNavy.copy(alpha = 0.1f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Image, null, tint = SellerNavy)
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(20.dp)
                                        .background(SellerRed, CircleShape)
                                        .clickable { selectedImages = selectedImages - newFile },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Rounded.Close, null, tint = Color.White, modifier = Modifier.size(12.dp))
                                }
                            }
                        }
                    }
                }
            }

            // Save CTA Button
            Button(
                onClick = {
                    isSaving = true
                    val updated = initialShop.copy(
                        name = name.trim(),
                        description = description.trim(),
                        sellerCategory = category,
                        contactPhone = phone.trim(),
                        whatsappPhone = whatsapp.trim().ifBlank { phone.trim() },
                        contactEmail = email.trim(),
                        websiteUrl = website.trim().ifBlank { null },
                        address = address.trim().ifBlank { "${latitude.take(8)}, ${longitude.take(8)}" },
                        latitude = latitude.toDoubleOrNull() ?: initialShop.latitude,
                        longitude = longitude.toDoubleOrNull() ?: initialShop.longitude,
                        deliveryAvailable = deliveryAvailable,
                        storePickup = storePickup,
                        deliveryTerms = deliveryTerms,
                        openingHours = openingHours.trim(),
                        payoutProvider = payoutProvider,
                        payoutPhone = payoutPhone.trim(),
                        payoutName = payoutName.trim(),
                        tinNumber = tinNumber.trim()
                    )
                    onSave(updated, selectedImages)
                    isSaving = false
                },
                enabled = !isSaving && name.isNotBlank() && phone.isNotBlank() && hasMapPin,
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = SellerNavy)
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (isNew) strings.setUpShop else "Save Changes", fontWeight = FontWeight.Bold)
            }
        }
    }

    if (showMapPicker) {
        LocationPickerModal(
            currentLat = latitude.takeIf { it.isNotBlank() },
            currentLng = longitude.takeIf { it.isNotBlank() },
            initialSearch = address.takeIf { it.isNotBlank() },
            title = "Select Shop / Workshop Location",
            onConfirmed = { res ->
                latitude = res.latitude.toString()
                longitude = res.longitude.toString()
                address = res.formattedAddress.ifBlank { res.address }.ifBlank { "${res.latitude}, ${res.longitude}" }
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false }
        )
    }
}

@Composable
private fun CreateShopModalDialog(
    user: User,
    onDismiss: () -> Unit,
    onCreated: (Shop) -> Unit,
    onError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    var name by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(user.phone ?: "") }
    var address by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Furniture") }
    var showMapPicker by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val hasMapPin = (latitude.toDoubleOrNull() ?: 0.0) != 0.0 || (longitude.toDoubleOrNull() ?: 0.0) != 0.0

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Shop", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Shop Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = phone, onValueChange = { phone = it }, label = { Text("Phone *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Surface(
                    onClick = { showMapPicker = true },
                    shape = RoundedCornerShape(12.dp),
                    color = if (hasMapPin) Color(0xFFF0FDF4) else Color(0xFFF8FAFC),
                    border = BorderStroke(1.dp, if (hasMapPin) SellerGreen else SellerNavy.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            if (hasMapPin) Icons.Rounded.LocationOn else Icons.Rounded.Map,
                            contentDescription = null,
                            tint = if (hasMapPin) SellerGreen else SellerNavy,
                            modifier = Modifier.size(20.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = address.ifBlank { "Pin Shop on Map *" },
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (hasMapPin) SellerSlate else SellerNavy,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (hasMapPin) {
                                Text(
                                    text = "${latitude.take(8)}, ${longitude.take(8)}",
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        isSaving = true
                        try {
                            val latVal = latitude.toDoubleOrNull() ?: -6.7924
                            val lngVal = longitude.toDoubleOrNull() ?: 39.2083
                            val res = RoomifyApi.createShop(
                                Shop(
                                    name = name.trim(),
                                    contactPhone = phone.trim(),
                                    whatsappPhone = phone.trim(),
                                    contactEmail = user.email,
                                    address = address.trim().ifBlank { "$latVal, $lngVal" },
                                    sellerCategory = category.trim().ifBlank { "Furniture" },
                                    ownerId = user.id,
                                    latitude = latVal,
                                    longitude = lngVal
                                )
                            )
                            if (res.success && res.data != null) {
                                onCreated(res.data!!)
                            } else {
                                onError(res.message.ifBlank { "Failed to create shop" })
                            }
                        } finally {
                            isSaving = false
                        }
                    }
                },
                enabled = !isSaving && name.isNotBlank() && phone.isNotBlank() && hasMapPin,
                colors = ButtonDefaults.buttonColors(containerColor = SellerNavy)
            ) {
                Text("Create Shop", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )

    if (showMapPicker) {
        LocationPickerModal(
            currentLat = latitude.takeIf { it.isNotBlank() },
            currentLng = longitude.takeIf { it.isNotBlank() },
            initialSearch = address.takeIf { it.isNotBlank() },
            title = "Select Shop / Workshop Location",
            onConfirmed = { res ->
                latitude = res.latitude.toString()
                longitude = res.longitude.toString()
                address = res.formattedAddress.ifBlank { res.address }.ifBlank { "${res.latitude}, ${res.longitude}" }
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false }
        )
    }
}

@Composable
private fun SellerInventoryTab(
    myShops: List<Shop>,
    myFurniture: List<Furniture>,
    onNavigatePostProduct: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onEditItem: (Furniture) -> Unit,
    onDeleteItem: (Furniture) -> Unit,
    onBoostItem: (Furniture) -> Unit,
    onToggleStatus: (Furniture) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var search by remember { mutableStateOf("") }
    var filterStatus by remember { mutableStateOf("ALL") }

    val filtered = remember(myFurniture, search, filterStatus) {
        myFurniture.filter { item ->
            val matchesQuery = search.isBlank() ||
                    item.title.contains(search, ignoreCase = true) ||
                    item.category.contains(search, ignoreCase = true)
            val matchesStatus = when (filterStatus) {
                "AVAILABLE" -> item.status.equals("AVAILABLE", ignoreCase = true)
                "SOLD" -> item.status.equals("SOLD", ignoreCase = true)
                "BOOSTED" -> item.isBoosted
                else -> true
            }
            matchesQuery && matchesStatus
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        // Hide search bar when <= 5 products
        if (myFurniture.size > 5) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text(strings.marketSearchProductsPlaceholder) },
                leadingIcon = { Icon(Icons.Rounded.Search, null, tint = SellerNavy) },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth()
            )
        }

        // Hide filter chips when products.size == 0; active chip in Roomify Navy
        if (myFurniture.isNotEmpty()) {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "ALL" to "${strings.filterAll} (${myFurniture.size})",
                    "AVAILABLE" to "${strings.filterAvailable} (${myFurniture.count { it.status.equals("AVAILABLE", true) }})",
                    "SOLD" to "${strings.filterSold} (${myFurniture.count { it.status.equals("SOLD", true) }})",
                    "BOOSTED" to "${strings.filterBoosted} (${myFurniture.count { it.isBoosted }})"
                ).forEach { (key, label) ->
                    FilterChip(
                        selected = filterStatus == key,
                        onClick = { filterStatus = key },
                        label = { Text(label, fontWeight = FontWeight.Bold, fontSize = 12.sp) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = SellerNavy,
                            selectedLabelColor = Color.White,
                            containerColor = Color.White,
                            labelColor = Color(0xFF475569)
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = filterStatus == key,
                            borderColor = SellerBorder,
                            selectedBorderColor = SellerNavy
                        )
                    )
                }
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, SellerBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .background(SellerNavy.copy(alpha = 0.08f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Inventory2, null, tint = SellerNavy, modifier = Modifier.size(28.dp))
                    }
                    Text(strings.noProductsListedYet, fontWeight = FontWeight.Bold, fontSize = 16.sp, color = SellerSlate)
                    Text(
                        strings.noProductsListedSubtitle,
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                    Button(
                        onClick = onNavigatePostProduct,
                        colors = ButtonDefaults.buttonColors(containerColor = SellerNavy),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(strings.postProductCta, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id ?: it.hashCode() }) { item ->
                    val shopName = myShops.find { it.id == item.shopId }?.name
                    SellerInventoryCard(
                        item = item,
                        shopName = shopName,
                        onView = { onViewDetail(item) },
                        onEdit = { onEditItem(item) },
                        onDelete = { onDeleteItem(item) },
                        onBoost = { onBoostItem(item) },
                        onToggleStatus = { onToggleStatus(item) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SellerInventoryCard(
    item: Furniture,
    shopName: String?,
    onView: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBoost: () -> Unit,
    onToggleStatus: () -> Unit
) {
    val isAvailable = item.status.equals("AVAILABLE", ignoreCase = true)
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, SellerBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(72.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFE2E8F0))
                        .clickable(onClick = onView),
                    contentAlignment = Alignment.Center
                ) {
                    val img = item.firstImageUrl
                    if (!img.isNullOrBlank()) {
                        org.com.ui.components.RoomifyImage(
                            url = img,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Icon(Icons.Rounded.Chair, null, tint = Color.Gray, modifier = Modifier.size(30.dp))
                    }
                }

                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    Text(item.title, fontWeight = FontWeight.Black, fontSize = 15.sp, color = SellerSlate, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    Text(
                        text = "${CurrencyManager.formatPrice(item.price.toLong())} • Stock: ${item.stockQuantity}",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = SellerGreen
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Surface(
                            color = if (isAvailable) SellerGreenLight else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                text = if (isAvailable) "AVAILABLE" else "SOLD",
                                color = if (isAvailable) Color(0xFF166534) else Color(0xFF64748B),
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                        if (item.isBoosted) {
                            Surface(color = SellerAmberLight, shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = "⭐ BOOSTED",
                                    color = SellerAmber,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                        if (!shopName.isNullOrBlank()) {
                            Surface(color = Color(0xFFEEF2FF), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = shopName,
                                    color = SellerNavy,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                ShopStatBadge("Views", "${item.viewsCount}", Icons.Rounded.Visibility)
                ShopStatBadge("WhatsApp", "${item.whatsappClicks}", Icons.Rounded.Chat)
                ShopStatBadge("Calls", "${item.callClicks}", Icons.Rounded.Call)
                ShopStatBadge("Inquiries", "${item.inquiriesCount}", Icons.Rounded.MarkEmailUnread)
            }

            HorizontalDivider(color = SellerBorder)

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(onClick = onView, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("View", fontSize = 12.sp)
                }
                OutlinedButton(onClick = onEdit, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(15.dp), tint = SellerNavy)
                    Spacer(Modifier.width(4.dp))
                    Text("Edit", fontSize = 12.sp, color = SellerNavy, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onToggleStatus, shape = RoundedCornerShape(8.dp), contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)) {
                    Icon(
                        if (isAvailable) Icons.Rounded.Sell else Icons.Rounded.Refresh,
                        null,
                        modifier = Modifier.size(15.dp),
                        tint = if (isAvailable) Color(0xFF475569) else SellerGreen
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(if (isAvailable) "Mark Sold" else "Mark Available", fontSize = 12.sp)
                }
                Button(
                    onClick = onBoost,
                    colors = ButtonDefaults.buttonColors(containerColor = SellerAmber),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.RocketLaunch, null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Boost", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(
                    onClick = onDelete,
                    border = BorderStroke(1.dp, SellerRed.copy(alpha = 0.4f)),
                    shape = RoundedCornerShape(8.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, null, modifier = Modifier.size(15.dp), tint = SellerRed)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", fontSize = 12.sp, color = SellerRed)
                }
            }
        }
    }
}

@Composable
private fun ShopStatBadge(label: String, value: String, icon: ImageVector) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = SellerNavy, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(2.dp))
        Text(value, fontWeight = FontWeight.Black, fontSize = 15.sp, color = SellerSlate)
        Text(label, fontSize = 10.5.sp, color = Color(0xFF64748B))
    }
}

@Composable
private fun EditFurnitureModal(
    item: Furniture,
    myShops: List<Shop>,
    onDismiss: () -> Unit,
    onSave: (Furniture) -> Unit
) {
    var title by remember { mutableStateOf(item.title) }
    var priceText by remember { mutableStateOf(item.price.toLong().toString()) }
    var stockText by remember { mutableStateOf(item.stockQuantity.toString()) }
    var category by remember { mutableStateOf(item.category) }
    var condition by remember { mutableStateOf(item.condition.ifBlank { "MPYA" }) }
    var status by remember { mutableStateOf(item.status.ifBlank { "AVAILABLE" }) }
    var description by remember { mutableStateOf(item.description) }
    var address by remember { mutableStateOf(item.address ?: "") }
    var contactPhone by remember { mutableStateOf(item.contactPhone ?: "") }
    var whatsappPhone by remember { mutableStateOf(item.whatsappPhone ?: item.contactPhone ?: "") }
    var selectedShopId by remember { mutableStateOf(item.shopId) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Product", fontWeight = FontWeight.Black, color = SellerNavy) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Product Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { c -> c.isDigit() } },
                        label = { Text("Price (${CurrencyManager.selectedCurrency.name}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = CurrencyVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = stockText,
                        onValueChange = { stockText = it.filter { c -> c.isDigit() } },
                        label = { Text("Stock") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(0.7f)
                    )
                }
                OutlinedTextField(value = category, onValueChange = { category = it }, label = { Text("Category") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = condition, onValueChange = { condition = it }, label = { Text("Condition (MPYA / ZILIZOTUMIKA)") }, singleLine = true, modifier = Modifier.fillMaxWidth())

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = status.equals("AVAILABLE", true),
                        onClick = { status = "AVAILABLE" },
                        label = { Text("AVAILABLE") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SellerNavy, selectedLabelColor = Color.White)
                    )
                    FilterChip(
                        selected = status.equals("SOLD", true),
                        onClick = { status = "SOLD" },
                        label = { Text("SOLD") },
                        colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SellerNavy, selectedLabelColor = Color.White)
                    )
                }

                if (myShops.isNotEmpty()) {
                    Text("Linked Shop", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        myShops.forEach { s ->
                            FilterChip(
                                selected = selectedShopId == s.id,
                                onClick = { selectedShopId = s.id },
                                label = { Text(s.name, fontSize = 11.5.sp) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = SellerNavy, selectedLabelColor = Color.White)
                            )
                        }
                    }
                }

                OutlinedTextField(value = address, onValueChange = { address = it }, label = { Text("Location / Area") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = contactPhone, onValueChange = { contactPhone = it }, label = { Text("Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = whatsappPhone, onValueChange = { whatsappPhone = it }, label = { Text("WhatsApp Phone") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                OutlinedTextField(value = description, onValueChange = { description = it }, label = { Text("Description") }, minLines = 3, maxLines = 5, modifier = Modifier.fillMaxWidth())
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    val parsedPrice = priceText.toDoubleOrNull() ?: item.price
                    val parsedStock = stockText.toIntOrNull() ?: item.stockQuantity
                    onSave(
                        item.copy(
                            title = title.trim(),
                            price = parsedPrice,
                            stockQuantity = parsedStock,
                            category = category.trim(),
                            condition = condition.trim(),
                            status = status,
                            description = description.trim(),
                            address = address.trim().ifBlank { item.address },
                            contactPhone = contactPhone.trim().ifBlank { item.contactPhone },
                            whatsappPhone = whatsappPhone.trim().ifBlank { contactPhone.trim() },
                            shopId = selectedShopId
                        )
                    )
                },
                enabled = title.isNotBlank() && priceText.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SellerNavy)
            ) {
                Text("Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun SellerBoostModal(
    item: Furniture,
    onDismiss: () -> Unit,
    onConfirmBoost: (Int, String) -> Unit
) {
    var selectedDays by remember { mutableStateOf(7) }
    var payRef by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Boost Listing: ${item.title}", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Promote this product to the top of Market Overview & Market Map.", fontSize = 12.5.sp, color = Color(0xFF475569))
                listOf(
                    7 to "7 Days — ${CurrencyManager.formatPrice(10000.0)}",
                    14 to "14 Days — ${CurrencyManager.formatPrice(18000.0)}",
                    30 to "30 Days — ${CurrencyManager.formatPrice(35000.0)}"
                ).forEach { (days, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { selectedDays = days },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(
                            selected = selectedDays == days,
                            onClick = { selectedDays = days },
                            colors = RadioButtonDefaults.colors(selectedColor = SellerNavy)
                        )
                        Text(label, fontSize = 13.sp, fontWeight = if (selectedDays == days) FontWeight.Bold else FontWeight.Normal)
                    }
                }
                OutlinedTextField(
                    value = payRef,
                    onValueChange = { payRef = it },
                    label = { Text("Payment Reference *") },
                    placeholder = { Text("e.g. MPESA12345") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmBoost(selectedDays, payRef.trim()) },
                enabled = payRef.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = SellerAmber)
            ) {
                Text("Activate Boost", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
