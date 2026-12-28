package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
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
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.com.model.*
import org.com.network.RoomifyApi
import org.com.ui.components.LocationPickerModal
import org.com.ui.theme.ResponsiveTwoColumn
import org.com.util.*

private val SellerNavy = Color(0xFF142170)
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

private enum class SellerSection(val title: String, val icon: ImageVector) {
    OVERVIEW("Overview", Icons.Rounded.Dashboard),
    MY_SHOP("My Shop", Icons.Rounded.Storefront),
    INVENTORY("Inventory", Icons.Rounded.Inventory2),
    ANALYTICS("Analytics", Icons.Rounded.BarChart)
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

                onMarketplaceDataUpdated(latestFurn, latestShops)
                if (feedback != null) {
                    statusBanner = feedback
                }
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
                                .padding(horizontal = if (isPhone) 12.dp else 16.dp, vertical = if (isPhone) 10.dp else 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isPhone) 8.dp else 12.dp)
                        ) {
                            if (isCompact) {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.size(if (isPhone) 38.dp else 44.dp)
                                ) {
                                    Icon(Icons.Rounded.Menu, contentDescription = "Menu", tint = SellerNavy)
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = activeSection.title,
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

                            // Single unified Post CTA across the entire Seller Dashboard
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
                                    text = if (isPhone) "Post" else "Post Product",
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
                                            contentDescription = section.title,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = section.title,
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
                                    onManageShop = { activeSection = SellerSection.MY_SHOP },
                                    onManageInventory = { activeSection = SellerSection.INVENTORY },
                                    onOpenAnalytics = { activeSection = SellerSection.ANALYTICS },
                                    onViewPublicMarket = { onNavigate("furniture_dashboard") },
                                    onViewDetail = onViewFurniture,
                                    onEditItem = { editingItem = it },
                                    onBoostItem = { boostingItem = it }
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
                            SellerSection.INVENTORY -> {
                                SellerInventoryTab(
                                    myShops = myShops,
                                    myFurniture = myFurniture,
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
                            SellerSection.ANALYTICS -> {
                                SellerAnalyticsTab(
                                    myShops = myShops,
                                    myFurniture = myFurniture,
                                    onViewDetail = onViewFurniture,
                                    onBoostItem = { boostingItem = it }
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
                        modifier = Modifier.width(280.dp)
                    ) {
                        sidebarContent()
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
    activeSection: SellerSection,
    onSelectSection: (SellerSection) -> Unit,
    onBrowsePublicMarket: () -> Unit,
    onBackToMap: () -> Unit,
    onLogout: () -> Unit
) {
    val primaryShop = myShops.firstOrNull()
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 8.dp)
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
                    text = if (primaryShop?.verified == true) "Verified Seller" else "Seller Portal",
                    color = if (primaryShop?.verified == true) Color(0xFF86EFAC) else Color(0xFFFDE68A),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(6.dp))

        SellerSection.entries.forEach { section ->
            val selected = activeSection == section
            val badge = when (section) {
                SellerSection.INVENTORY -> "$myListingsCount"
                SellerSection.MY_SHOP -> "${myShops.size}"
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
                        text = section.title,
                        color = if (selected) Color.White else Color.White.copy(alpha = 0.85f),
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                        fontSize = 13.5.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (badge != null) {
                        Surface(
                            color = if (selected) Color(0xFFFFB300).copy(alpha = 0.25f) else Color.White.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = badge,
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

        Spacer(Modifier.weight(1f))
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
    onManageShop: () -> Unit,
    onManageInventory: () -> Unit,
    onOpenAnalytics: () -> Unit,
    onViewPublicMarket: () -> Unit,
    onViewDetail: (Furniture) -> Unit,
    onEditItem: (Furniture) -> Unit,
    onBoostItem: (Furniture) -> Unit
) {
    val primaryShop = myShops.firstOrNull()
    val availableCount = myFurniture.count { it.status.equals("AVAILABLE", ignoreCase = true) }
    val soldCount = myFurniture.count { it.status.equals("SOLD", ignoreCase = true) }
    val boostedCount = myFurniture.count { it.isBoosted }
    val totalViews = myFurniture.sumOf { it.viewsCount } + myShops.sumOf { it.viewsCount }
    val totalLeads = myFurniture.sumOf { it.whatsappClicks + it.callClicks + it.inquiriesCount } +
            myShops.sumOf { it.whatsappClicks + it.callClicks + it.inquiriesCount }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(18.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        // Sleek Hero Card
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

                            Surface(
                                color = when {
                                    primaryShop?.verified == true -> SellerGreen
                                    primaryShop != null -> SellerAmber
                                    else -> Color.White.copy(alpha = 0.16f)
                                },
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = if (primaryShop?.verified == true) Icons.Rounded.Verified else Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(13.dp)
                                    )
                                    Text(
                                        text = when {
                                            primaryShop?.verified == true -> "Verified"
                                            primaryShop != null -> "Pending"
                                            else -> "Setup Shop"
                                        },
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Surface(
                                onClick = onManageShop,
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.25f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Storefront, null, tint = Color(0xFFFFB300), modifier = Modifier.size(16.dp))
                                    Text(
                                        text = if (primaryShop == null) "Create Shop" else "Edit Shop",
                                        color = Color.White,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                onClick = onViewPublicMarket,
                                color = Color.White.copy(alpha = 0.10f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f)),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.Public, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Text("Marketplace", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }
                    }
                }
            }
        }

        // KPI Grid (2 columns on phones, 3 columns on tablets & desktop)
        item {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isPhone = maxWidth < 540.dp
                if (isPhone) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerKpiCard("Products", "${myFurniture.size}", Icons.Rounded.Inventory2, SellerNavy, Modifier.weight(1f), onClick = onManageInventory)
                            SellerKpiCard("Available", "$availableCount", Icons.Rounded.CheckCircle, SellerGreen, Modifier.weight(1f), onClick = onManageInventory)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerKpiCard("Sold", "$soldCount", Icons.Rounded.Sell, Color(0xFF64748B), Modifier.weight(1f), onClick = onManageInventory)
                            SellerKpiCard("Boosted", "$boostedCount", Icons.Rounded.RocketLaunch, SellerAmber, Modifier.weight(1f), onClick = onManageInventory)
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            SellerKpiCard("Views", "$totalViews", Icons.Rounded.Visibility, Color(0xFF2563EB), Modifier.weight(1f), onClick = onOpenAnalytics)
                            SellerKpiCard("Leads", "$totalLeads", Icons.Rounded.Chat, Color(0xFF059669), Modifier.weight(1f), onClick = onOpenAnalytics)
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SellerKpiCard("Products", "${myFurniture.size}", Icons.Rounded.Inventory2, SellerNavy, Modifier.weight(1f), onClick = onManageInventory)
                            SellerKpiCard("Available", "$availableCount", Icons.Rounded.CheckCircle, SellerGreen, Modifier.weight(1f), onClick = onManageInventory)
                            SellerKpiCard("Sold", "$soldCount", Icons.Rounded.Sell, Color(0xFF64748B), Modifier.weight(1f), onClick = onManageInventory)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            SellerKpiCard("Boosted", "$boostedCount", Icons.Rounded.RocketLaunch, SellerAmber, Modifier.weight(1f), onClick = onManageInventory)
                            SellerKpiCard("Views", "$totalViews", Icons.Rounded.Visibility, Color(0xFF2563EB), Modifier.weight(1f), onClick = onOpenAnalytics)
                            SellerKpiCard("Leads", "$totalLeads", Icons.Rounded.Chat, Color(0xFF059669), Modifier.weight(1f), onClick = onOpenAnalytics)
                        }
                    }
                }
            }
        }

        // Recent Listings
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Products", fontWeight = FontWeight.Black, fontSize = 16.sp, color = SellerSlate)
                TextButton(onClick = onManageInventory) {
                    Text("See All", fontWeight = FontWeight.Bold, color = SellerNavy)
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
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .background(SellerNavy.copy(alpha = 0.08f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Chair, null, tint = SellerNavy, modifier = Modifier.size(28.dp))
                        }
                        Text("No products yet", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SellerSlate)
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
private fun SellerKpiCard(
    label: String,
    value: String,
    icon: ImageVector,
    tint: Color,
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
                Text(value, fontSize = 21.sp, fontWeight = FontWeight.Black, color = SellerSlate)
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF64748B),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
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
                Text("${CurrencyUtils.formatTzs(item.price)} • Stock: ${item.stockQuantity}", fontSize = 12.sp, color = SellerGreen, fontWeight = FontWeight.Bold)
                Text("Views: ${item.viewsCount} • Leads: ${item.whatsappClicks + item.callClicks + item.inquiriesCount}", fontSize = 11.sp, color = Color(0xFF64748B))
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

    if (myShops.isEmpty()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            ShopEditorForm(
                initialShop = Shop(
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
                isNew = true,
                onSave = { draft, newImages ->
                    scope.launch {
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
                    }
                }
            )
        }
        return
    }

    var selectedShopId by remember(myShops) { mutableStateOf(myShops.firstOrNull()?.id) }
    val activeShop = myShops.find { it.id == selectedShopId } ?: myShops.first()
    val shopItemsCount = myFurniture.count { it.shopId == activeShop.id }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Shop Switcher + Add Shop Button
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

        // Verification & Shop Metrics Header Card
        Surface(
            color = Color.White,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, SellerBorder)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isPhone = maxWidth < 520.dp
                    val shopIdentity: @Composable (Modifier) -> Unit = { mod ->
                        Column(modifier = mod, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    activeShop.name,
                                    fontSize = if (isPhone) 16.sp else 18.sp,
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
                                        text = if (activeShop.verified) "Verified" else "Pending",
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
                    }
                    val shopActions: @Composable () -> Unit = {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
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
                    if (isPhone) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            shopIdentity(Modifier.fillMaxWidth())
                            shopActions()
                        }
                    } else {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            shopIdentity(Modifier.weight(1f))
                            shopActions()
                        }
                    }
                }

                HorizontalDivider(color = SellerBorder)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                    ShopStatBadge("Shop Views", "${activeShop.viewsCount}", Icons.Rounded.Visibility)
                    ShopStatBadge("WhatsApp", "${activeShop.whatsappClicks}", Icons.Rounded.Chat)
                    ShopStatBadge("Calls", "${activeShop.callClicks}", Icons.Rounded.Call)
                    ShopStatBadge("Inquiries", "${activeShop.inquiriesCount}", Icons.Rounded.MarkEmailUnread)
                }
            }
        }

        // Editable Shop Form
        key(activeShop.id) {
            ShopEditorForm(
                initialShop = activeShop,
                isNew = false,
                onSave = { updatedShop, newImages ->
                    scope.launch {
                        val id = activeShop.id ?: return@launch
                        val res = RoomifyApi.updateShop(id, updatedShop)
                        if (res.success) {
                            if (newImages.isNotEmpty()) {
                                val bytes = newImages.map { it.readByteArray(ctx) }
                                RoomifyApi.uploadShopImages(id, bytes)
                            }
                            onShopSaved("Shop '${updatedShop.name}' updated successfully")
                        } else {
                            onShopError(res.message.ifBlank { "Failed to update shop" })
                        }
                    }
                }
            )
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShopEditorForm(
    initialShop: Shop,
    isNew: Boolean,
    onSave: (Shop, List<KmpFile>) -> Unit
) {
    var name by remember { mutableStateOf(initialShop.name) }
    var description by remember { mutableStateOf(initialShop.description) }
    var category by remember { mutableStateOf(initialShop.sellerCategory ?: "Furniture") }
    var phone by remember { mutableStateOf(initialShop.contactPhone ?: "") }
    var whatsapp by remember { mutableStateOf(initialShop.whatsappPhone ?: initialShop.contactPhone ?: "") }
    var email by remember { mutableStateOf(initialShop.contactEmail ?: "") }
    var website by remember { mutableStateOf(initialShop.websiteUrl ?: "") }
    var address by remember { mutableStateOf(initialShop.address ?: "") }
    var latitude by remember { mutableStateOf(if (initialShop.latitude != 0.0) initialShop.latitude.toString() else "") }
    var longitude by remember { mutableStateOf(if (initialShop.longitude != 0.0) initialShop.longitude.toString() else "") }
    var deliveryAvailable by remember { mutableStateOf(initialShop.deliveryAvailable) }
    var storePickup by remember { mutableStateOf(initialShop.storePickup) }
    var selectedImages by remember { mutableStateOf<List<KmpFile>>(emptyList()) }
    var showMapPicker by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val shopCategories = listOf(
        "Furniture",
        "Home Decor",
        "Lighting",
        "Flowers & Plants",
        "Home Appliances",
        "Fundi / Interior Service"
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
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(
                text = if (isNew) "Create Shop" else "Edit Shop",
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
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

            Text("Category", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = SellerSlate)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                shopCategories.forEach { cat ->
                    FilterChip(
                        selected = category.equals(cat, ignoreCase = true),
                        onClick = { category = cat },
                        label = { Text(cat, fontSize = 12.sp) }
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

            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val isPhone = maxWidth < 520.dp
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    ResponsiveTwoColumn(
                        isCompact = isPhone,
                        first = { mod ->
                            OutlinedTextField(
                                value = phone,
                                onValueChange = { phone = it },
                                label = { Text("Phone *") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = mod
                            )
                        },
                        second = { mod ->
                            OutlinedTextField(
                                value = whatsapp,
                                onValueChange = { whatsapp = it },
                                label = { Text("WhatsApp") },
                                singleLine = true,
                                shape = RoundedCornerShape(12.dp),
                                modifier = mod
                            )
                        }
                    )

                    ResponsiveTwoColumn(
                        isCompact = isPhone,
                        first = { mod ->
                            OutlinedTextField(
                                value = email,
                                onValueChange = { email = it },
                                label = { Text("Email") },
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

            // Map-first shop location picker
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

            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Switch(checked = deliveryAvailable, onCheckedChange = { deliveryAvailable = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Delivery", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                    Switch(checked = storePickup, onCheckedChange = { storePickup = it })
                    Spacer(Modifier.width(8.dp))
                    Text("Pickup", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                }
            }

            // Existing + New Storefront Photos
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Photos (${initialShop.images.size} saved, ${selectedImages.size} new)",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.5.sp,
                    color = SellerSlate
                )
                OutlinedButton(onClick = { imagePicker.launch() }) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Add Photos", fontSize = 12.sp)
                }
            }

            if (initialShop.fullImageUrls.isNotEmpty()) {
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
                }
            }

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
                        storePickup = storePickup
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
                Text(if (isNew) "Create Shop" else "Save Changes", fontWeight = FontWeight.Bold)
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
    onViewDetail: (Furniture) -> Unit,
    onEditItem: (Furniture) -> Unit,
    onDeleteItem: (Furniture) -> Unit,
    onBoostItem: (Furniture) -> Unit,
    onToggleStatus: (Furniture) -> Unit
) {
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
        OutlinedTextField(
            value = search,
            onValueChange = { search = it },
            placeholder = { Text("Search products...") },
            leadingIcon = { Icon(Icons.Rounded.Search, null, tint = SellerNavy) },
            singleLine = true,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                "ALL" to "All (${myFurniture.size})",
                "AVAILABLE" to "Available (${myFurniture.count { it.status.equals("AVAILABLE", true) }})",
                "SOLD" to "Sold (${myFurniture.count { it.status.equals("SOLD", true) }})",
                "BOOSTED" to "Boosted (${myFurniture.count { it.isBoosted }})"
            ).forEach { (key, label) ->
                FilterChip(
                    selected = filterStatus == key,
                    onClick = { filterStatus = key },
                    label = { Text(label, fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
                )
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
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(52.dp)
                            .background(SellerNavy.copy(alpha = 0.08f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Inventory2, null, tint = SellerNavy, modifier = Modifier.size(26.dp))
                    }
                    Text("No products found", fontWeight = FontWeight.Bold, color = SellerSlate)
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
                        text = "${CurrencyUtils.formatTzs(item.price)} • Stock: ${item.stockQuantity}",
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
private fun SellerAnalyticsTab(
    myShops: List<Shop>,
    myFurniture: List<Furniture>,
    onViewDetail: (Furniture) -> Unit,
    onBoostItem: (Furniture) -> Unit
) {
    val itemViews = myFurniture.sumOf { it.viewsCount }
    val itemWa = myFurniture.sumOf { it.whatsappClicks }
    val itemCalls = myFurniture.sumOf { it.callClicks }
    val itemInq = myFurniture.sumOf { it.inquiriesCount }

    val shopViews = myShops.sumOf { it.viewsCount }
    val shopWa = myShops.sumOf { it.whatsappClicks }
    val shopCalls = myShops.sumOf { it.callClicks }
    val shopInq = myShops.sumOf { it.inquiriesCount }

    val sortedByEngagement = remember(myFurniture) {
        myFurniture.sortedByDescending { it.viewsCount + (it.whatsappClicks + it.callClicks + it.inquiriesCount) * 5 }
    }

    LazyColumn(verticalArrangement = Arrangement.spacedBy(14.dp), modifier = Modifier.fillMaxSize()) {
        item {
            Surface(color = Color.White, shape = RoundedCornerShape(18.dp), border = BorderStroke(1.dp, SellerBorder)) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("Engagement", fontWeight = FontWeight.Black, fontSize = 16.sp, color = SellerNavy)
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceAround) {
                        ShopStatBadge("Views", "${itemViews + shopViews}", Icons.Rounded.Visibility)
                        ShopStatBadge("WhatsApp", "${itemWa + shopWa}", Icons.Rounded.Chat)
                        ShopStatBadge("Calls", "${itemCalls + shopCalls}", Icons.Rounded.Call)
                        ShopStatBadge("Inquiries", "${itemInq + shopInq}", Icons.Rounded.MarkEmailUnread)
                    }
                    Text(
                        text = "Products: $itemViews • Shop: $shopViews",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        item {
            Text("Top Products", fontWeight = FontWeight.Black, fontSize = 15.5.sp, color = SellerSlate)
        }

        if (sortedByEngagement.isEmpty()) {
            item {
                Text("No analytics yet.", fontSize = 13.sp, color = Color(0xFF64748B))
            }
        } else {
            items(sortedByEngagement, key = { it.id ?: it.hashCode() }) { item ->
                SellerQuickListingRow(
                    item = item,
                    onView = { onViewDetail(item) },
                    onEdit = { onViewDetail(item) },
                    onBoost = { onBoostItem(item) }
                )
            }
        }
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
                        label = { Text("AVAILABLE") }
                    )
                    FilterChip(
                        selected = status.equals("SOLD", true),
                        onClick = { status = "SOLD" },
                        label = { Text("SOLD") }
                    )
                }

                if (myShops.isNotEmpty()) {
                    Text("Linked Shop", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        myShops.forEach { s ->
                            FilterChip(
                                selected = selectedShopId == s.id,
                                onClick = { selectedShopId = s.id },
                                label = { Text(s.name, fontSize = 11.5.sp) }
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
                    7 to "7 Days — ${org.com.util.CurrencyManager.formatPrice(10000.0)}",
                    14 to "14 Days — ${org.com.util.CurrencyManager.formatPrice(18000.0)}",
                    30 to "30 Days — ${org.com.util.CurrencyManager.formatPrice(35000.0)}"
                ).forEach { (days, label) ->
                    Row(
                        modifier = Modifier.fillMaxWidth().clickable { selectedDays = days },
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        RadioButton(selected = selectedDays == days, onClick = { selectedDays = days })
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
