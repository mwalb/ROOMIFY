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
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.launch
import org.com.i18n.LocalRoomifyStrings
import org.com.model.*
import org.com.network.RoomifyApi
import org.com.ui.components.EmptyState
import org.com.ui.components.LocationPickerModal
import org.com.ui.components.ServiceRequestStatusBadge
import org.com.ui.components.SkeletonBox
import org.com.ui.components.serviceCategoryLabel
import org.com.ui.theme.RoomifyColors
import org.com.util.CurrencyUtils
import org.com.viewmodel.ServiceRequestViewModel

private val FundiNavy = Color(0xFF142170)
private val FundiIndigo = Color(0xFF283593)
private val FundiAmber = Color(0xFFD97706)
private val FundiAmberLight = Color(0xFFFEF3C7)
private val FundiGreen = Color(0xFF16A34A)
private val FundiGreenLight = Color(0xFFDCFCE7)
private val FundiRed = Color(0xFFDC2626)
private val FundiRedLight = Color(0xFFFEE2E2)
private val FundiSurface = Color(0xFFF8FAFC)
private val FundiBorder = Color(0xFFE2E8F0)
private val FundiSlate = Color(0xFF0F172A)

enum class FundiSection(val title: String, val icon: ImageVector) {
    OVERVIEW("Fundi Overview", Icons.Rounded.Dashboard),
    REQUESTS("Service Requests", Icons.Rounded.Assignment),
    PROFILE("Service Profile & Map", Icons.Rounded.Build),
    SERVICES("Services & Rate Cards", Icons.Rounded.Handyman),
    MESSAGES("Client Inbox", Icons.Rounded.Chat)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FundiDashboardScreen(
    user: User,
    allFurniture: List<Furniture>,
    allShops: List<Shop>,
    conversations: List<Conversation>,
    initialSection: FundiSection = FundiSection.OVERVIEW,
    serviceRequestViewModel: ServiceRequestViewModel? = null,
    onBack: () -> Unit,
    onLogout: () -> Unit,
    onNavigate: (String) -> Unit,
    onViewService: (Furniture) -> Unit,
    onViewProfile: (Shop) -> Unit,
    onOpenChat: (Conversation) -> Unit,
    onRefreshConversations: () -> Unit,
    onMarketplaceDataUpdated: (List<Furniture>, List<Shop>) -> Unit
) {
    if (!user.canManageFundiWorkspace()) {
        FundiAccountRequiredGate(
            user = user,
            onBrowseMafundi = { onNavigate("furniture_dashboard") },
            onRegisterFundi = {
                onLogout()
                onNavigate("register:fundi")
            },
            onBack = onBack
        )
        return
    }

    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(initialValue = DrawerValue.Closed)
    val requestsVm = serviceRequestViewModel ?: remember(scope) { ServiceRequestViewModel(scope = scope) }
    val requestsState by requestsVm.uiState.collectAsState()

    var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
    var myProfiles by remember(allShops, user.id) {
        mutableStateOf(allShops.filter { it.ownerId == user.id })
    }
    var myServices by remember(allFurniture, user.id, myProfiles) {
        val myIds = myProfiles.mapNotNull { it.id }.toSet()
        mutableStateOf(
            allFurniture.filter {
                it.postedBy == user.id || (it.shopId != null && it.shopId in myIds)
            }
        )
    }

    var isRefreshing by remember { mutableStateOf(false) }
    var statusBanner by remember { mutableStateOf<Pair<Boolean, String>?>(null) }

    var showAddServiceModal by remember { mutableStateOf(false) }
    var editingService by remember { mutableStateOf<Furniture?>(null) }
    var deletingService by remember { mutableStateOf<Furniture?>(null) }
    var boostingService by remember { mutableStateOf<Furniture?>(null) }

    fun refreshFundiData(feedback: Pair<Boolean, String>? = null) {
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

                myProfiles = if (shopsRes.success && shopsRes.data != null) {
                    shopsRes.data!!
                } else {
                    latestShops.filter { it.ownerId == user.id }
                }

                val myIds = myProfiles.mapNotNull { it.id }.toSet()
                myServices = if (myFurnRes.success && myFurnRes.data != null) {
                    myFurnRes.data!!
                } else {
                    latestFurn.filter {
                        it.postedBy == user.id || (it.shopId != null && it.shopId in myIds)
                    }
                }

                onMarketplaceDataUpdated(latestFurn, latestShops)
                onRefreshConversations()
                requestsVm.loadIncomingRequests()
                if (feedback != null) {
                    statusBanner = feedback
                }
            } catch (e: Exception) {
                statusBanner = false to (e.message ?: "Failed to refresh Fundi workspace")
            } finally {
                isRefreshing = false
            }
        }
    }

    LaunchedEffect(user.id) {
        refreshFundiData()
    }

    val pendingRequestsCount = remember(requestsState.incomingRequests) {
        requestsState.incomingRequests.count { it.parsedStatus == ServiceRequestStatus.REQUESTED }
    }

    val sidebarContent: @Composable () -> Unit = {
        FundiSidebarContent(
            user = user,
            primaryProfile = myProfiles.firstOrNull(),
            servicesCount = myServices.size,
            conversationsCount = conversations.size,
            pendingRequestsCount = pendingRequestsCount,
            activeSection = activeSection,
            onSelectSection = { section ->
                activeSection = section
                if (section == FundiSection.MESSAGES) {
                    onRefreshConversations()
                } else if (section == FundiSection.REQUESTS) {
                    requestsVm.loadIncomingRequests()
                }
                scope.launch { drawerState.close() }
            },
            onAddService = {
                scope.launch { drawerState.close() }
                showAddServiceModal = true
            },
            onViewMarketMap = {
                scope.launch { drawerState.close() }
                onNavigate("market_map")
            },
            onBrowseMafundi = {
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
            .background(FundiSurface)
    ) {
        val isCompact = maxWidth < 840.dp
        val isPhone = maxWidth < 600.dp

        val mainContent: @Composable () -> Unit = {
            Scaffold(
                containerColor = FundiSurface,
                topBar = {
                    Surface(
                        color = Color.White,
                        shadowElevation = 2.dp,
                        border = BorderStroke(1.dp, FundiBorder),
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
                                    Icon(Icons.Rounded.Menu, contentDescription = "Menu", tint = FundiNavy)
                                }
                            }

                            Column(modifier = Modifier.weight(1f)) {
                                if (!isPhone) {
                                    Text(
                                        text = "OFFICIAL FUNDI & SERVICE WORKSPACE",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Black,
                                        color = FundiAmber,
                                        letterSpacing = 1.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Text(
                                    text = activeSection.title,
                                    fontSize = if (isPhone) 16.sp else 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = FundiSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            IconButton(
                                onClick = { refreshFundiData() },
                                enabled = !isRefreshing,
                                modifier = Modifier.size(if (isPhone) 38.dp else 44.dp)
                            ) {
                                if (isRefreshing) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = FundiNavy
                                    )
                                } else {
                                    Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = FundiNavy)
                                }
                            }

                            Button(
                                onClick = { showAddServiceModal = true },
                                colors = ButtonDefaults.buttonColors(containerColor = FundiNavy),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = if (isPhone) {
                                    PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                                } else {
                                    PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                                }
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isPhone) "Add" else "Add Service",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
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
                            FundiSection.entries.forEach { section ->
                                val selected = activeSection == section
                                val shortLabel = when (section) {
                                    FundiSection.OVERVIEW -> "Home"
                                    FundiSection.REQUESTS -> "Requests"
                                    FundiSection.PROFILE -> "Profile"
                                    FundiSection.SERVICES -> "Services"
                                    FundiSection.MESSAGES -> "Inbox"
                                }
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
                                            text = shortLabel,
                                            fontSize = 10.sp,
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = FundiNavy,
                                        selectedTextColor = FundiNavy,
                                        indicatorColor = FundiNavy.copy(alpha = 0.12f),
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
                            color = if (isSuccess) FundiGreenLight else FundiRedLight,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isSuccess) FundiGreen.copy(alpha = 0.4f) else FundiRed.copy(alpha = 0.4f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    if (isSuccess) Icons.Rounded.CheckCircle else Icons.Rounded.Error,
                                    contentDescription = null,
                                    tint = if (isSuccess) FundiGreen else FundiRed,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = msg,
                                    color = if (isSuccess) Color(0xFF166534) else FundiRed,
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
                            FundiSection.OVERVIEW -> {
                                FundiOverviewTab(
                                    user = user,
                                    myProfiles = myProfiles,
                                    myServices = myServices,
                                    conversations = conversations,
                                    onAddService = { showAddServiceModal = true },
                                    onManageProfile = { activeSection = FundiSection.PROFILE },
                                    onManageServices = { activeSection = FundiSection.SERVICES },
                                    onOpenInbox = {
                                        onRefreshConversations()
                                        activeSection = FundiSection.MESSAGES
                                    },
                                    onOpenMarketMap = { onNavigate("market_map") },
                                    onViewService = onViewService,
                                    onOpenChat = onOpenChat
                                )
                            }

                            FundiSection.REQUESTS -> {
                                FundiRequestsTab(
                                    viewModel = requestsVm,
                                    onOpenClientChat = { req ->
                                        onOpenChat(
                                            Conversation(
                                                conversationId = req.id,
                                                otherPartyId = req.clientUserId,
                                                otherPartyName = req.clientName ?: "Client",
                                                otherPartyRole = "TENANT",
                                                lastMessage = req.description,
                                                lastMessageTime = req.createdAt ?: "",
                                                roomId = 0L,
                                                roomTitle = "${req.serviceCategory}: ${req.description.take(40)}"
                                            )
                                        )
                                    }
                                )
                            }

                            FundiSection.PROFILE -> {
                                FundiProfileManagementTab(
                                    user = user,
                                    myProfiles = myProfiles,
                                    myServices = myServices,
                                    onViewProfile = onViewProfile,
                                    onProfileSaved = { msg -> refreshFundiData(true to msg) },
                                    onProfileError = { err -> statusBanner = false to err }
                                )
                            }

                            FundiSection.SERVICES -> {
                                FundiServicesTab(
                                    myProfiles = myProfiles,
                                    myServices = myServices,
                                    onAddService = { showAddServiceModal = true },
                                    onViewService = onViewService,
                                    onEditService = { editingService = it },
                                    onDeleteService = { deletingService = it },
                                    onBoostService = { boostingService = it },
                                    onToggleStatus = { item ->
                                        scope.launch {
                                            val id = item.id ?: return@launch
                                            val nextStatus = if (item.status.equals("SOLD", true)) "AVAILABLE" else "SOLD"
                                            val res = RoomifyApi.updateFurniture(
                                                id,
                                                item.copy(status = nextStatus, stockQuantity = if (nextStatus == "AVAILABLE") 5 else 0)
                                            )
                                            if (res.success) {
                                                refreshFundiData(
                                                    true to if (nextStatus == "AVAILABLE") "Service activated" else "Service paused"
                                                )
                                            } else {
                                                statusBanner = false to (res.message.ifBlank { "Failed to update service" })
                                            }
                                        }
                                    }
                                )
                            }

                            FundiSection.MESSAGES -> {
                                FundiMessagesTab(
                                    user = user,
                                    conversations = conversations,
                                    isExpanded = !isCompact,
                                    onRefresh = onRefreshConversations,
                                    onOpenChat = onOpenChat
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
                        drawerContainerColor = FundiNavy,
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
                    modifier = Modifier.width(265.dp).fillMaxHeight(),
                    color = FundiNavy,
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

    if (showAddServiceModal) {
        FundiServiceModal(
            user = user,
            primaryProfile = myProfiles.firstOrNull(),
            existing = null,
            onDismiss = { showAddServiceModal = false },
            onSaveWithImages = { draft, imageBytes ->
                scope.launch {
                    val res = RoomifyApi.createFurniture(draft)
                    if (res.success && res.data?.id != null) {
                        val id = res.data!!.id!!
                        if (imageBytes.isNotEmpty()) {
                            RoomifyApi.uploadFurnitureImages(id, imageBytes)
                        }
                        showAddServiceModal = false
                        refreshFundiData(true to "Service '${draft.title}' published!")
                    } else {
                        statusBanner = false to (res.message.ifBlank { "Failed to publish service" })
                    }
                }
            }
        )
    }

    editingService?.let { item ->
        FundiServiceModal(
            user = user,
            primaryProfile = myProfiles.firstOrNull(),
            existing = item,
            onDismiss = { editingService = null },
            onSaveWithImages = { updated, imageBytes ->
                scope.launch {
                    val id = updated.id ?: return@launch
                    val res = RoomifyApi.updateFurniture(id, updated)
                    if (res.success) {
                        if (imageBytes.isNotEmpty()) {
                            RoomifyApi.uploadFurnitureImages(id, imageBytes)
                        }
                        editingService = null
                        refreshFundiData(true to "Service '${updated.title}' updated!")
                    } else {
                        statusBanner = false to (res.message.ifBlank { "Failed to update service" })
                    }
                }
            }
        )
    }

    deletingService?.let { item ->
        AlertDialog(
            onDismissRequest = { deletingService = null },
            title = { Text("Remove Service Offering?", fontWeight = FontWeight.Bold) },
            text = { Text("Are you sure you want to remove '${item.title}' from your Fundi services?") },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            val id = item.id ?: return@launch
                            val res = RoomifyApi.deleteFurniture(id)
                            deletingService = null
                            if (res.success) {
                                refreshFundiData(true to "Service removed")
                            } else {
                                statusBanner = false to (res.message.ifBlank { "Failed to remove service" })
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = FundiRed)
                ) {
                    Text("Remove", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { deletingService = null }) { Text("Cancel") }
            }
        )
    }

    boostingService?.let { item ->
        FundiBoostModal(
            item = item,
            onDismiss = { boostingService = null },
            onConfirmBoost = { days, payRef ->
                scope.launch {
                    val id = item.id ?: return@launch
                    val res = RoomifyApi.boostFurnitureItem(id, days, payRef)
                    boostingService = null
                    if (res.success) {
                        refreshFundiData(true to "Boost activated for '${item.title}' ($days days)")
                    } else {
                        statusBanner = false to (res.message.ifBlank { "Boost failed" })
                    }
                }
            }
        )
    }
}

@Composable
private fun FundiAccountRequiredGate(
    user: User,
    onBrowseMafundi: () -> Unit,
    onRegisterFundi: () -> Unit,
    onBack: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(FundiSurface)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 520.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            border = BorderStroke(1.dp, FundiBorder),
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
                        .background(FundiAmberLight, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Rounded.Build, null, tint = FundiAmber, modifier = Modifier.size(34.dp))
                }

                Text(
                    text = "Official Fundi / Service Account Required",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = FundiNavy,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = "Your account (${user.name}, role: ${user.role.uppercase()}) is not registered as a Fundi or Service Assistant. Register a Fundi account to manage your official service profile, rate cards, and client inquiries.",
                    fontSize = 13.sp,
                    color = Color(0xFF475569),
                    textAlign = TextAlign.Center,
                    lineHeight = 19.sp
                )

                Button(
                    onClick = onRegisterFundi,
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FundiNavy)
                ) {
                    Icon(Icons.Rounded.PersonAdd, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Register as Fundi / Service Assistant", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onBrowseMafundi,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Handyman, null, modifier = Modifier.size(18.dp), tint = FundiNavy)
                    Spacer(Modifier.width(8.dp))
                    Text("Browse Mafundi Directory", fontWeight = FontWeight.Bold, color = FundiNavy)
                }

                TextButton(onClick = onBack) {
                    Text("Go Back", color = Color(0xFF64748B))
                }
            }
        }
    }
}

@Composable
private fun FundiSidebarContent(
    user: User,
    primaryProfile: Shop?,
    servicesCount: Int,
    conversationsCount: Int,
    pendingRequestsCount: Int = 0,
    activeSection: FundiSection,
    onSelectSection: (FundiSection) -> Unit,
    onAddService: () -> Unit,
    onViewMarketMap: () -> Unit,
    onBrowseMafundi: () -> Unit,
    onBackToMap: () -> Unit,
    onLogout: () -> Unit
) {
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
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(42.dp)
                    .background(Color.White.copy(alpha = 0.14f), RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Rounded.Handyman, null, tint = Color(0xFFFFB300), modifier = Modifier.size(24.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = primaryProfile?.name ?: user.businessName ?: user.name,
                    color = Color.White,
                    fontWeight = FontWeight.Black,
                    fontSize = 14.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (primaryProfile?.verified == true) "✔ Verified Fundi" else "Fundi / Service Hub",
                    color = if (primaryProfile?.verified == true) Color(0xFF86EFAC) else Color(0xFFFDE68A),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))
        Spacer(Modifier.height(4.dp))

        Button(
            onClick = onAddService,
            modifier = Modifier.fillMaxWidth().height(44.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300), contentColor = FundiNavy),
            shape = RoundedCornerShape(12.dp)
        ) {
            Icon(Icons.Rounded.AddCircle, null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Add Service / Rate", fontWeight = FontWeight.Black, fontSize = 13.sp)
        }

        Spacer(Modifier.height(6.dp))

        FundiSection.entries.forEach { section ->
            val selected = activeSection == section
            val badge = when (section) {
                FundiSection.REQUESTS -> if (pendingRequestsCount > 0) "$pendingRequestsCount" else null
                FundiSection.SERVICES -> "$servicesCount"
                FundiSection.MESSAGES -> "$conversationsCount"
                else -> null
            }
            Surface(
                onClick = { onSelectSection(section) },
                color = if (selected) Color.White.copy(alpha = 0.16f) else Color.Transparent,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 11.dp),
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
                        fontSize = 13.sp,
                        modifier = Modifier.weight(1f)
                    )
                    if (badge != null) {
                        Surface(
                            color = Color.White.copy(alpha = 0.18f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = badge,
                                color = Color.White,
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.weight(1f))
        HorizontalDivider(color = Color.White.copy(alpha = 0.14f))

        Surface(
            onClick = onViewMarketMap,
            color = Color.White.copy(alpha = 0.08f),
            shape = RoundedCornerShape(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.Map, null, tint = Color(0xFFFFB300), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text("Ramani ya Maduka", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
            }
        }

        Surface(
            onClick = onBrowseMafundi,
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
                Text("Mafundi Directory", color = Color.White, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold)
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
                Text("Back to Roomify Map", color = Color.White.copy(alpha = 0.9f), fontSize = 12.5.sp)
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
private fun FundiOverviewTab(
    user: User,
    myProfiles: List<Shop>,
    myServices: List<Furniture>,
    conversations: List<Conversation>,
    onAddService: () -> Unit,
    onManageProfile: () -> Unit,
    onManageServices: () -> Unit,
    onOpenInbox: () -> Unit,
    onOpenMarketMap: () -> Unit,
    onViewService: (Furniture) -> Unit,
    onOpenChat: (Conversation) -> Unit
) {
    val primaryProfile = myProfiles.firstOrNull()
    val activeServices = myServices.count { it.status.equals("AVAILABLE", true) }
    val totalViews = myServices.sumOf { it.viewsCount } + myProfiles.sumOf { it.viewsCount }
    val totalLeads = myServices.sumOf { it.whatsappClicks + it.callClicks + it.inquiriesCount } +
            myProfiles.sumOf { it.whatsappClicks + it.callClicks + it.inquiriesCount }

    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(16.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = FundiNavy,
                modifier = Modifier.fillMaxWidth()
            ) {
                Box(
                    modifier = Modifier
                        .background(Brush.horizontalGradient(listOf(FundiNavy, FundiIndigo)))
                        .padding(20.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Karibu, ${user.name}",
                                    color = Color.White,
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Black
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = primaryProfile?.let {
                                        "${it.sellerCategory ?: "Fundi / Service"} • ${it.address ?: "Dar es Salaam"}"
                                    } ?: "Complete your Fundi Service Profile so nearby clients can discover & message you.",
                                    color = Color.White.copy(alpha = 0.85f),
                                    fontSize = 12.5.sp
                                )
                            }

                            Surface(
                                color = if (primaryProfile?.verified == true) FundiGreen else FundiAmber,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = if (primaryProfile?.verified == true) "✔ VERIFIED FUNDI"
                                    else if (primaryProfile != null) "⏳ PENDING VERIFY"
                                    else "SETUP PROFILE",
                                    color = Color.White,
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = onAddService,
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFFFB300), contentColor = FundiNavy),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Add Service / Rate", fontWeight = FontWeight.Black, fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = onManageProfile,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Build, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (primaryProfile == null) "Setup Profile" else "Edit Fundi Profile", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onOpenInbox,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Chat, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Inbox (${conversations.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = onOpenMarketMap,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.5f)),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Rounded.Map, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Market Map", fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }

        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FundiKpiCard("Active Services", "$activeServices", Icons.Rounded.Handyman, FundiNavy, Modifier.weight(1f), onManageServices)
                    FundiKpiCard("Client Chats", "${conversations.size}", Icons.Rounded.Chat, Color(0xFF059669), Modifier.weight(1f), onOpenInbox)
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FundiKpiCard("Profile Views", "$totalViews", Icons.Rounded.Visibility, Color(0xFF2563EB), Modifier.weight(1f), onManageProfile)
                    FundiKpiCard("Direct Leads", "$totalLeads", Icons.Rounded.Call, FundiAmber, Modifier.weight(1f), onManageProfile)
                }
            }
        }

        item {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, FundiBorder)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Fundi Readiness Checklist", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FundiNavy)
                    FundiReadinessRow("Official Fundi Profile Published", primaryProfile != null)
                    FundiReadinessRow("Trade Specialty Selected", !primaryProfile?.sellerCategory.isNullOrBlank())
                    FundiReadinessRow("Phone & WhatsApp Configured", !primaryProfile?.contactPhone.isNullOrBlank())
                    FundiReadinessRow("Service Map Coordinates Pinned", primaryProfile != null && primaryProfile.latitude != 0.0 && primaryProfile.longitude != 0.0)
                    FundiReadinessRow("At Least 1 Service / Rate Published", activeServices > 0)
                    FundiReadinessRow("Verified by Roomify Admin", primaryProfile?.verified == true)
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Client Inquiries (${conversations.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FundiNavy)
                TextButton(onClick = onOpenInbox) {
                    Text("Open Inbox →", fontWeight = FontWeight.Bold, color = FundiNavy)
                }
            }
        }

        if (conversations.isEmpty()) {
            item {
                Surface(
                    color = Color.White,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, FundiBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Rounded.ChatBubbleOutline, null, tint = Color.LightGray, modifier = Modifier.size(40.dp))
                        Text("No client messages yet", fontWeight = FontWeight.Bold, color = FundiSlate)
                        Text(
                            "Tenants and property owners can message you directly from the Mafundi Directory and Market Map.",
                            fontSize = 12.5.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            items(conversations.take(4), key = { it.conversationId }) { conv ->
                Surface(
                    onClick = { onOpenChat(conv) },
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, FundiBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(42.dp).clip(CircleShape).background(FundiNavy.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(conv.otherPartyName.take(1).uppercase(), fontWeight = FontWeight.Black, color = FundiNavy)
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(conv.otherPartyName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = FundiSlate)
                            Text(conv.roomTitle.ifBlank { "Service Inquiry" }, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = FundiAmber)
                            Text(conv.lastMessage, fontSize = 12.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Button(
                            onClick = { onOpenChat(conv) },
                            colors = ButtonDefaults.buttonColors(containerColor = FundiNavy),
                            shape = RoundedCornerShape(8.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Reply", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        if (myServices.isNotEmpty()) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Your Published Services (${myServices.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FundiNavy)
                    TextButton(onClick = onManageServices) {
                        Text("Manage All →", fontWeight = FontWeight.Bold, color = FundiNavy)
                    }
                }
            }
            items(myServices.take(3), key = { it.id ?: it.hashCode() }) { srv ->
                Surface(
                    onClick = { onViewService(srv) },
                    color = Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, FundiBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)).background(FundiAmberLight),
                            contentAlignment = Alignment.Center
                        ) {
                            val img = srv.firstImageUrl
                            if (!img.isNullOrBlank()) {
                                org.com.ui.components.RoomifyImage(
                                    url = img,
                                    contentDescription = srv.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            } else {
                                Icon(Icons.Rounded.Handyman, null, tint = FundiAmber)
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(srv.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = FundiSlate)
                            Text(
                                "${CurrencyUtils.formatTzs(srv.price)} • ${srv.category}",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = FundiGreen
                            )
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF94A3B8))
                    }
                }
            }
        }
    }
}

@Composable
private fun FundiKpiCard(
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
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, FundiBorder)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                modifier = Modifier.size(34.dp).background(tint.copy(alpha = 0.12f), RoundedCornerShape(9.dp)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = tint, modifier = Modifier.size(18.dp))
            }
            Text(value, fontSize = 20.sp, fontWeight = FontWeight.Black, color = FundiSlate)
            Text(label, fontSize = 11.5.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
    }
}

@Composable
private fun FundiReadinessRow(label: String, done: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Icon(
            imageVector = if (done) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
            contentDescription = null,
            tint = if (done) FundiGreen else Color(0xFF94A3B8),
            modifier = Modifier.size(18.dp)
        )
        Text(
            text = label,
            fontSize = 13.sp,
            color = if (done) FundiSlate else Color(0xFF64748B),
            fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FundiProfileManagementTab(
    user: User,
    myProfiles: List<Shop>,
    myServices: List<Furniture>,
    onViewProfile: (Shop) -> Unit,
    onProfileSaved: (String) -> Unit,
    onProfileError: (String) -> Unit
) {
    val scope = rememberCoroutineScope()
    val ctx = LocalPlatformContext.current
    val existing = myProfiles.firstOrNull()
    val initial = existing ?: Shop(
        name = user.businessName ?: user.name,
        description = user.bio ?: "Experienced Fundi & Service Assistant available for home and property work.",
        address = user.locationArea ?: "Dar es Salaam",
        contactPhone = user.phone ?: "",
        whatsappPhone = user.phone ?: "",
        contactEmail = user.email,
        sellerCategory = "Fundi / Service",
        ownerId = user.id,
        latitude = -6.7924,
        longitude = 39.2083,
        deliveryAvailable = true,
        storePickup = false
    )

    var name by remember(existing?.id) { mutableStateOf(initial.name) }
    var specialty by remember(existing?.id) { mutableStateOf(initial.sellerCategory ?: "Fundi / Service") }
    var description by remember(existing?.id) { mutableStateOf(initial.description) }
    var phone by remember(existing?.id) { mutableStateOf(initial.contactPhone ?: "") }
    var whatsapp by remember(existing?.id) { mutableStateOf(initial.whatsappPhone ?: initial.contactPhone ?: "") }
    var email by remember(existing?.id) { mutableStateOf(initial.contactEmail ?: "") }
    var address by remember(existing?.id) { mutableStateOf(initial.address ?: "") }
    var latitude by remember(existing?.id) { mutableStateOf(if (initial.latitude != 0.0) initial.latitude.toString() else "-6.7924") }
    var longitude by remember(existing?.id) { mutableStateOf(if (initial.longitude != 0.0) initial.longitude.toString() else "39.2083") }
    var homeVisit by remember(existing?.id) { mutableStateOf(initial.deliveryAvailable) }
    var workshopVisit by remember(existing?.id) { mutableStateOf(initial.storePickup) }
    var selectedImages by remember { mutableStateOf<List<KmpFile>>(emptyList()) }
    var showMapPicker by remember { mutableStateOf(false) }
    var isSaving by remember { mutableStateOf(false) }

    val specialties = listOf(
        "Fundi Umeme (Electrical)",
        "Fundi Bomba (Plumbing)",
        "Fundi Mbao (Carpentry)",
        "Fundi Rangi (Painting)",
        "Fundi Mapambo (Interior Decor)",
        "Fundi AC & Fridge Service",
        "Moving & Transport Service",
        "Fundi / General Service"
    )

    val imagePicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { files -> selectedImages = selectedImages + files }
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (existing != null) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, FundiBorder)
            ) {
                Row(
                    modifier = Modifier.padding(16.dp).fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(existing.name, fontWeight = FontWeight.Black, fontSize = 17.sp, color = FundiNavy)
                        Text(
                            "${existing.sellerCategory ?: "Fundi / Service"} • ${myServices.size} rate cards • ${existing.viewsCount} views",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                    OutlinedButton(onClick = { onViewProfile(existing) }, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Preview Public Profile", fontSize = 12.sp)
                    }
                }
            }
        }

        Surface(
            color = Color.White,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, FundiBorder),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (existing == null) "Create Your Official Fundi Profile" else "Update Fundi Profile & Map Pin",
                    fontWeight = FontWeight.Black,
                    fontSize = 16.sp,
                    color = FundiNavy
                )
                Text(
                    text = "Your profile appears automatically in the Mafundi Directory and as an orange Fundi marker on Ramani ya Maduka.",
                    fontSize = 12.sp,
                    color = Color(0xFF64748B)
                )

                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Fundi / Service Workshop Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Primary Trade / Specialty", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = FundiSlate)
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    specialties.forEach { cat ->
                        FilterChip(
                            selected = specialty.equals(cat, ignoreCase = true),
                            onClick = { specialty = cat },
                            label = { Text(cat, fontSize = 11.5.sp) }
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("Experience, Skills & Working Hours") },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = phone,
                        onValueChange = { phone = it },
                        label = { Text("Phone *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = whatsapp,
                        onValueChange = { whatsapp = it },
                        label = { Text("WhatsApp Phone") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                OutlinedTextField(
                    value = email,
                    onValueChange = { email = it },
                    label = { Text("Contact Email") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedTextField(
                        value = address,
                        onValueChange = { address = it },
                        label = { Text("Base Area / Mtaa *") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedButton(
                        onClick = { showMapPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.height(54.dp)
                    ) {
                        Icon(Icons.Rounded.Map, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Pin Map", fontSize = 12.sp)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Switch(checked = homeVisit, onCheckedChange = { homeVisit = it })
                        Spacer(Modifier.width(8.dp))
                        Text("On-Site / Home Visit", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Switch(checked = workshopVisit, onCheckedChange = { workshopVisit = it })
                        Spacer(Modifier.width(8.dp))
                        Text("Workshop Drop-off", fontSize = 12.5.sp, fontWeight = FontWeight.Medium)
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Work Portfolio Photos (${initial.images.size} saved, ${selectedImages.size} new)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = FundiSlate
                    )
                    OutlinedButton(onClick = { imagePicker.launch() }) {
                        Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Add Work Photos", fontSize = 12.sp)
                    }
                }

                if (initial.fullImageUrls.isNotEmpty()) {
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(initial.fullImageUrls) { imgUrl ->
                            Box(
                                modifier = Modifier.size(76.dp).clip(RoundedCornerShape(10.dp)).background(Color(0xFFF1F5F9))
                            ) {
                                org.com.ui.components.RoomifyImage(
                                    url = imgUrl,
                                    contentDescription = initial.name,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier.fillMaxSize()
                                )
                            }
                        }
                    }
                }

                Button(
                    onClick = {
                        scope.launch {
                            isSaving = true
                            try {
                                val normalizedCategory = if (
                                    specialty.contains("fundi", true) || specialty.contains("service", true)
                                ) specialty.trim() else "Fundi - ${specialty.trim()}"

                                val payload = initial.copy(
                                    name = name.trim(),
                                    description = description.trim(),
                                    sellerCategory = normalizedCategory,
                                    contactPhone = phone.trim(),
                                    whatsappPhone = whatsapp.trim().ifBlank { phone.trim() },
                                    contactEmail = email.trim(),
                                    address = address.trim(),
                                    latitude = latitude.toDoubleOrNull() ?: initial.latitude,
                                    longitude = longitude.toDoubleOrNull() ?: initial.longitude,
                                    deliveryAvailable = homeVisit,
                                    storePickup = workshopVisit,
                                    ownerId = user.id
                                )
                                val res = if (existing?.id != null) {
                                    RoomifyApi.updateShop(existing.id, payload)
                                } else {
                                    RoomifyApi.createShop(payload)
                                }
                                if (res.success && res.data?.id != null) {
                                    val profileId = res.data!!.id!!
                                    if (selectedImages.isNotEmpty()) {
                                        val bytes = selectedImages.map { it.readByteArray(ctx) }
                                        RoomifyApi.uploadShopImages(profileId, bytes)
                                        selectedImages = emptyList()
                                    }
                                    onProfileSaved("Fundi profile '${res.data!!.name}' saved!")
                                } else {
                                    onProfileError(res.message.ifBlank { "Failed to save Fundi profile" })
                                }
                            } catch (e: Exception) {
                                onProfileError(e.message ?: "Error saving Fundi profile")
                            } finally {
                                isSaving = false
                            }
                        }
                    },
                    enabled = !isSaving && name.isNotBlank() && phone.isNotBlank() && address.isNotBlank(),
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = FundiNavy)
                ) {
                    Icon(Icons.Rounded.Save, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(if (existing == null) "Publish Official Fundi Profile" else "Save Fundi Profile", fontWeight = FontWeight.Bold)
                }
            }
        }
    }

    if (showMapPicker) {
        LocationPickerModal(
            currentLat = latitude,
            currentLng = longitude,
            initialSearch = address,
            title = "Select Shop / Workshop Location",
            onConfirmed = { res ->
                latitude = res.latitude.toString()
                longitude = res.longitude.toString()
                if (res.address.isNotBlank()) address = res.address
                showMapPicker = false
            },
            onDismiss = { showMapPicker = false }
        )
    }
}

@Composable
private fun FundiServicesTab(
    myProfiles: List<Shop>,
    myServices: List<Furniture>,
    onAddService: () -> Unit,
    onViewService: (Furniture) -> Unit,
    onEditService: (Furniture) -> Unit,
    onDeleteService: (Furniture) -> Unit,
    onBoostService: (Furniture) -> Unit,
    onToggleStatus: (Furniture) -> Unit
) {
    var search by remember { mutableStateOf("") }
    val filtered = remember(myServices, search) {
        myServices.filter {
            search.isBlank() ||
                it.title.contains(search, true) ||
                it.category.contains(search, true)
        }
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            OutlinedTextField(
                value = search,
                onValueChange = { search = it },
                placeholder = { Text("Search your services & rates...") },
                leadingIcon = { Icon(Icons.Rounded.Search, null) },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = onAddService,
                colors = ButtonDefaults.buttonColors(containerColor = FundiNavy),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.height(52.dp)
            ) {
                Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(4.dp))
                Text("Add Service", fontWeight = FontWeight.Bold)
            }
        }

        if (filtered.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, FundiBorder),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Rounded.Handyman, null, tint = Color.LightGray, modifier = Modifier.size(46.dp))
                    Text("No services or rate cards added yet", fontWeight = FontWeight.Bold, color = FundiNavy)
                    Text(
                        "Publish clear service packages (e.g., Electrical Inspection, Plumbing Repair, Custom Wardrobe) so clients know your starting rates.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                    Button(onClick = onAddService, colors = ButtonDefaults.buttonColors(containerColor = FundiNavy)) {
                        Text("+ Add First Service", fontWeight = FontWeight.Bold)
                    }
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                items(filtered, key = { it.id ?: it.hashCode() }) { item ->
                    val isAvailable = item.status.equals("AVAILABLE", true)
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, FundiBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(60.dp)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(FundiAmberLight)
                                        .clickable { onViewService(item) },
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
                                        Icon(Icons.Rounded.Handyman, null, tint = FundiAmber, modifier = Modifier.size(28.dp))
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(item.title, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FundiSlate, modifier = Modifier.weight(1f))
                                        Surface(
                                            color = if (isAvailable) FundiGreenLight else Color(0xFFF1F5F9),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                text = if (isAvailable) "Active" else "Paused",
                                                color = if (isAvailable) FundiGreen else Color(0xFF64748B),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                    Text(CurrencyUtils.formatTzs(item.price), fontWeight = FontWeight.Black, fontSize = 14.sp, color = FundiNavy)
                                    Text(
                                        "${item.category} • Views: ${item.viewsCount}",
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }
                            }

                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(onClick = { onEditService(item) }, shape = RoundedCornerShape(8.dp)) {
                                    Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Edit", fontSize = 12.sp)
                                }
                                OutlinedButton(onClick = { onToggleStatus(item) }, shape = RoundedCornerShape(8.dp)) {
                                    Text(if (isAvailable) "Pause" else "Activate", fontSize = 12.sp)
                                }
                                OutlinedButton(onClick = { onBoostService(item) }, shape = RoundedCornerShape(8.dp)) {
                                    Icon(Icons.Rounded.RocketLaunch, null, tint = FundiAmber, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Boost", fontSize = 12.sp, color = FundiAmber)
                                }
                                OutlinedButton(onClick = { onDeleteService(item) }, shape = RoundedCornerShape(8.dp)) {
                                    Icon(Icons.Rounded.DeleteOutline, null, tint = FundiRed, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Remove", fontSize = 12.sp, color = FundiRed)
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
private fun FundiMessagesTab(
    user: User,
    conversations: List<Conversation>,
    isExpanded: Boolean,
    onRefresh: () -> Unit,
    onOpenChat: (Conversation) -> Unit
) {
    var selectedConversation by remember(conversations) { mutableStateOf(conversations.firstOrNull()) }

    if (conversations.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Card(
                modifier = Modifier.widthIn(max = 460.dp).fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, FundiBorder)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier.size(52.dp).clip(CircleShape).background(FundiNavy.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Chat, null, tint = FundiNavy, modifier = Modifier.size(26.dp))
                    }
                    Text("No client messages yet", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = FundiSlate)
                    Text(
                        "When tenants, owners, or buyers contact you from the Mafundi Directory or Market Map, their messages appear here.",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                    OutlinedButton(onClick = onRefresh, shape = RoundedCornerShape(10.dp)) {
                        Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Check for New Messages", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    } else if (isExpanded) {
        Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(14.dp)) {
            Surface(
                modifier = Modifier.weight(0.38f).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, FundiBorder)
            ) {
                LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text(
                            "Client Conversations (${conversations.size})",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = FundiSlate,
                            modifier = Modifier.padding(8.dp)
                        )
                    }
                    items(conversations, key = { it.conversationId }) { conv ->
                        val isSelected = selectedConversation?.conversationId == conv.conversationId
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { selectedConversation = conv },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) FundiNavy.copy(alpha = 0.09f) else Color.Transparent
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(
                                    Modifier.size(40.dp).clip(CircleShape).background(FundiNavy.copy(alpha = 0.1f)),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(conv.otherPartyName.take(1).uppercase(), color = FundiNavy, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(conv.otherPartyName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = FundiSlate)
                                    Text(conv.roomTitle.ifBlank { "Service Inquiry" }, fontSize = 11.sp, color = FundiAmber, fontWeight = FontWeight.SemiBold)
                                    Text(conv.lastMessage, fontSize = 12.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                modifier = Modifier.weight(0.62f).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, FundiBorder)
            ) {
                val activeConv = selectedConversation
                if (activeConv != null) {
                    ChatScreen(
                        currentUser = user,
                        otherUserName = activeConv.otherPartyName,
                        otherUserId = activeConv.otherPartyId,
                        roomId = activeConv.roomId,
                        roomTitle = activeConv.roomTitle,
                        onBack = {}
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("Select a conversation to reply", color = Color(0xFF64748B))
                    }
                }
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(conversations, key = { it.conversationId }) { conv ->
                Surface(
                    onClick = { onOpenChat(conv) },
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, FundiBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            Modifier.size(44.dp).clip(CircleShape).background(FundiNavy.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Rounded.Chat, null, tint = FundiNavy, modifier = Modifier.size(20.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(conv.otherPartyName.ifBlank { "Client" }, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FundiSlate)
                            Text(conv.roomTitle.ifBlank { "Service Inquiry" }, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold, color = FundiAmber)
                            Text(conv.lastMessage.ifBlank { "Tap to chat" }, fontSize = 12.sp, color = Color(0xFF64748B), maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.Rounded.ChevronRight, null, tint = Color(0xFF94A3B8))
                    }
                }
            }
        }
    }
}

@Composable
private fun FundiServiceModal(
    user: User,
    primaryProfile: Shop?,
    existing: Furniture?,
    onDismiss: () -> Unit,
    onSaveWithImages: (Furniture, List<ByteArray>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val ctx = LocalPlatformContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var priceText by remember { mutableStateOf(if ((existing?.price ?: 0.0) > 0.0) existing!!.price.toLong().toString() else "") }
    var category by remember { mutableStateOf(existing?.category?.ifBlank { null } ?: primaryProfile?.sellerCategory ?: "Fundi & Huduma") }
    var selectedFiles by remember { mutableStateOf<List<KmpFile>>(emptyList()) }
    var isSaving by remember { mutableStateOf(false) }

    val picker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { files -> selectedFiles = files }
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (existing == null) "Publish Service / Rate Card" else "Edit Service Offering",
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Service Title (e.g. Full House Wiring) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = priceText,
                    onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                    label = { Text("Starting Rate / Price (TZS) *") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Service Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text("What is included in this service?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedButton(onClick = { picker.launch() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectedFiles.isEmpty()) "Attach Sample Work Photos (Optional)"
                        else "${selectedFiles.size} photo(s) selected",
                        fontSize = 12.sp
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        isSaving = true
                        try {
                            val price = priceText.toDoubleOrNull() ?: 0.0
                            val draft = (existing ?: Furniture()).copy(
                                title = title.trim(),
                                description = description.trim(),
                                price = price,
                                category = category.trim().ifBlank { "Fundi & Huduma" },
                                condition = "SERVICE",
                                status = existing?.status ?: "AVAILABLE",
                                stockQuantity = existing?.stockQuantity ?: 5,
                                shopId = existing?.shopId ?: primaryProfile?.id,
                                postedBy = user.id,
                                ownerName = primaryProfile?.name ?: user.businessName ?: user.name,
                                contactPhone = primaryProfile?.contactPhone ?: user.phone,
                                whatsappPhone = primaryProfile?.whatsappPhone ?: primaryProfile?.contactPhone ?: user.phone,
                                contactEmail = primaryProfile?.contactEmail ?: user.email,
                                address = primaryProfile?.address ?: user.locationArea
                            )
                            val bytes = selectedFiles.map { it.readByteArray(ctx) }
                            onSaveWithImages(draft, bytes)
                        } finally {
                            isSaving = false
                        }
                    }
                },
                enabled = !isSaving && title.isNotBlank() && (priceText.toDoubleOrNull() ?: 0.0) > 0.0,
                colors = ButtonDefaults.buttonColors(containerColor = FundiNavy)
            ) {
                Text(if (existing == null) "Publish Service" else "Save Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FundiBoostModal(
    item: Furniture,
    onDismiss: () -> Unit,
    onConfirmBoost: (Int, String) -> Unit
) {
    var selectedDays by remember { mutableStateOf(7) }
    var payRef by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Boost Fundi Service", fontWeight = FontWeight.Bold) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text("Feature '${item.title}' at the top of the Market & Mafundi Directory.", fontSize = 13.sp)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf(7, 14, 30).forEach { days ->
                        FilterChip(
                            selected = selectedDays == days,
                            onClick = { selectedDays = days },
                            label = { Text("$days Days") }
                        )
                    }
                }
                OutlinedTextField(
                    value = payRef,
                    onValueChange = { payRef = it },
                    label = { Text("Payment Reference (M-Pesa / TigoPesa) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirmBoost(selectedDays, payRef.trim()) },
                enabled = payRef.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = FundiAmber)
            ) {
                Text("Activate Boost", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun FundiRequestsTab(
    viewModel: ServiceRequestViewModel,
    onOpenClientChat: (ServiceRequest) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val state by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current

    var counterTarget by remember { mutableStateOf<ServiceRequest?>(null) }
    var counterPriceInput by remember { mutableStateOf("") }
    var counterNoteInput by remember { mutableStateOf("") }

    var declineTarget by remember { mutableStateOf<ServiceRequest?>(null) }
    var declineReasonInput by remember { mutableStateOf("") }

    LaunchedEffect(Unit) {
        viewModel.loadIncomingRequests()
    }

    counterTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { counterTarget = null },
            containerColor = RoomifyColors.Surface,
            title = {
                Text(
                    text = strings.counterOfferLabel,
                    fontWeight = FontWeight.Black,
                    color = RoomifyColors.TextStrong
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = counterPriceInput,
                        onValueChange = { counterPriceInput = it.filter { c -> c.isDigit() } },
                        label = { Text("${strings.quotedPriceLabel} (TZS)") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = counterNoteInput,
                        onValueChange = { counterNoteInput = it },
                        label = { Text(strings.jobDescriptionLabel) },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = (counterPriceInput.toDoubleOrNull() ?: 0.0) > 0.0 && !state.isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoomifyColors.Primary,
                        contentColor = RoomifyColors.Surface
                    ),
                    onClick = {
                        val price = counterPriceInput.toDoubleOrNull() ?: return@Button
                        viewModel.counterOffer(target.id, price, counterNoteInput.trim().ifBlank { null })
                        counterTarget = null
                    }
                ) {
                    Text(strings.send, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { counterTarget = null }) {
                    Text(strings.cancel, color = RoomifyColors.TextSecondary)
                }
            }
        )
    }

    declineTarget?.let { target ->
        AlertDialog(
            onDismissRequest = { declineTarget = null },
            containerColor = RoomifyColors.Surface,
            title = {
                Text(
                    text = strings.declineRequest,
                    fontWeight = FontWeight.Black,
                    color = RoomifyColors.Error
                )
            },
            text = {
                OutlinedTextField(
                    value = declineReasonInput,
                    onValueChange = { declineReasonInput = it },
                    label = { Text(strings.cancel) },
                    maxLines = 3,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    enabled = !state.isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoomifyColors.Error,
                        contentColor = RoomifyColors.Surface
                    ),
                    onClick = {
                        viewModel.declineRequest(target.id, declineReasonInput.trim().ifBlank { null })
                        declineTarget = null
                    }
                ) {
                    Text(strings.declineRequest, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { declineTarget = null }) {
                    Text(strings.cancel, color = RoomifyColors.TextSecondary)
                }
            }
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        if (!state.successMessage.isNullOrBlank()) {
            Surface(
                color = RoomifyColors.Success.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.successMessage!!,
                    color = RoomifyColors.Success,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        if (!state.errorMessage.isNullOrBlank()) {
            Surface(
                color = RoomifyColors.Error.copy(alpha = 0.12f),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = state.errorMessage!!,
                    color = RoomifyColors.Error,
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        when {
            state.isLoadingIncoming -> {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    repeat(3) {
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = RoomifyColors.Surface),
                            border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                SkeletonBox(Modifier.fillMaxWidth(0.45f).height(16.dp), 6)
                                SkeletonBox(Modifier.fillMaxWidth(0.85f).height(13.dp), 6)
                                SkeletonBox(Modifier.fillMaxWidth(0.5f).height(13.dp), 6)
                            }
                        }
                    }
                }
            }

            state.incomingRequests.isEmpty() -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    EmptyState(
                        icon = Icons.Rounded.Assignment,
                        title = strings.noRequestsFoundTitle,
                        subtitle = strings.noRequestsFoundSubtitle
                    )
                }
            }

            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(state.incomingRequests, key = { it.id }) { req ->
                        val status = req.parsedStatus
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(16.dp),
                            colors = CardDefaults.cardColors(containerColor = RoomifyColors.Surface),
                            border = BorderStroke(1.dp, RoomifyColors.CardBorder),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = serviceCategoryLabel(req.serviceCategory, strings),
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Black,
                                            color = RoomifyColors.TextStrong
                                        )
                                        Text(
                                            text = req.clientName ?: "Client",
                                            fontSize = 12.5.sp,
                                            color = RoomifyColors.TextSecondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    ServiceRequestStatusBadge(status)
                                }

                                Text(
                                    text = req.description,
                                    fontSize = 13.sp,
                                    color = RoomifyColors.TextPrimary
                                )

                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Rounded.LocationOn, null, tint = RoomifyColors.Primary, modifier = Modifier.size(15.dp))
                                    Text(
                                        text = req.address + (if (!req.preferredDate.isNullOrBlank()) " • ${req.preferredDate}" else ""),
                                        fontSize = 12.sp,
                                        color = RoomifyColors.TextMuted
                                    )
                                }

                                if (req.agreedPrice != null || req.quotedPrice != null) {
                                    val priceLabel = if (req.agreedPrice != null) {
                                        "${strings.agreedPriceLabel}: ${CurrencyUtils.formatTzs(req.agreedPrice)}"
                                    } else {
                                        "${strings.quotedPriceLabel}: ${CurrencyUtils.formatTzs(req.quotedPrice ?: 0.0)}"
                                    }
                                    Text(
                                        text = priceLabel,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = RoomifyColors.Primary
                                    )
                                }

                                if (status == ServiceRequestStatus.ACCEPTED || status == ServiceRequestStatus.IN_PROGRESS) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        OutlinedButton(
                                            onClick = { onOpenClientChat(req) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, RoomifyColors.Primary)
                                        ) {
                                            Icon(Icons.Rounded.Chat, null, modifier = Modifier.size(15.dp), tint = RoomifyColors.Primary)
                                            Spacer(Modifier.width(4.dp))
                                            Text(strings.chatWithFundi, color = RoomifyColors.Primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        if (!req.clientPhone.isNullOrBlank()) {
                                            OutlinedButton(
                                                onClick = { uriHandler.openUri("tel:${req.clientPhone}") },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, RoomifyColors.Primary)
                                            ) {
                                                Icon(Icons.Rounded.Call, null, modifier = Modifier.size(15.dp), tint = RoomifyColors.Primary)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Call", color = RoomifyColors.Primary, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    when (status) {
                                        ServiceRequestStatus.REQUESTED -> {
                                            Button(
                                                enabled = !state.isSubmitting,
                                                onClick = { viewModel.acceptRequest(req.id, req.agreedPrice ?: req.quotedPrice) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RoomifyColors.Success,
                                                    contentColor = RoomifyColors.Surface
                                                )
                                            ) {
                                                Text(strings.acceptRequest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                            OutlinedButton(
                                                enabled = !state.isSubmitting,
                                                onClick = {
                                                    counterPriceInput = ((req.agreedPrice ?: req.quotedPrice)?.toLong()?.toString()) ?: ""
                                                    counterNoteInput = ""
                                                    counterTarget = req
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, RoomifyColors.Primary)
                                            ) {
                                                Text(strings.counterOfferLabel, color = RoomifyColors.Primary, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                            }
                                            OutlinedButton(
                                                enabled = !state.isSubmitting,
                                                onClick = {
                                                    declineReasonInput = ""
                                                    declineTarget = req
                                                },
                                                modifier = Modifier.weight(0.9f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, RoomifyColors.Error)
                                            ) {
                                                Text(strings.declineRequest, color = RoomifyColors.Error, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }

                                        ServiceRequestStatus.ACCEPTED -> {
                                            Button(
                                                enabled = !state.isSubmitting,
                                                onClick = { viewModel.startRequest(req.id) },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RoomifyColors.Primary,
                                                    contentColor = RoomifyColors.Surface
                                                )
                                            ) {
                                                Icon(Icons.Rounded.PlayArrow, null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.startJobLabel, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        ServiceRequestStatus.IN_PROGRESS -> {
                                            Button(
                                                enabled = !state.isSubmitting,
                                                onClick = { viewModel.completeRequest(req.id, req.agreedPrice) },
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RoomifyColors.Success,
                                                    contentColor = RoomifyColors.Surface
                                                )
                                            ) {
                                                Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(strings.completeJobLabel, fontWeight = FontWeight.Bold)
                                            }
                                        }

                                        ServiceRequestStatus.COMPLETED -> {
                                            if (req.rating != null) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Rounded.Star, null, tint = RoomifyColors.Warning, modifier = Modifier.size(16.dp))
                                                    Text(
                                                        text = "${req.rating}/5" + (if (!req.ratingComment.isNullOrBlank()) " — ${req.ratingComment}" else ""),
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.SemiBold,
                                                        color = RoomifyColors.TextSecondary
                                                    )
                                                }
                                            } else if (req.clientConfirmed) {
                                                Text(
                                                    text = strings.verifiedConfirmed,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = RoomifyColors.Success
                                                )
                                            }
                                        }

                                        else -> {}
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
