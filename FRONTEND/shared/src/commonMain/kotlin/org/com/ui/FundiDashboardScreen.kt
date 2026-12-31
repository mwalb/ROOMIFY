package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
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
import androidx.compose.ui.platform.LocalUriHandler
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.*
import org.com.network.RoomifyApi
import org.com.ui.components.EmptyState
import org.com.ui.components.LocationPickerModal
import org.com.ui.components.ServiceRequestStatusBadge
import org.com.ui.components.SkeletonBox
import org.com.ui.components.serviceCategoryLabel
import org.com.ui.theme.RoomifyColors
import org.com.util.*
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

enum class FundiSection(val icon: ImageVector) {
    OVERVIEW(Icons.Rounded.Dashboard),
    REQUESTS(Icons.Rounded.Assignment),
    PROFILE(Icons.Rounded.Build),
    SERVICES(Icons.Rounded.Handyman),
    MESSAGES(Icons.Rounded.Chat);

    fun localizedTitle(isSwahili: Boolean): String = when (this) {
        OVERVIEW -> if (isSwahili) "Dashibodi ya Fundi" else "Fundi Dashboard"
        REQUESTS -> if (isSwahili) "Maombi ya Huduma" else "Service Requests"
        PROFILE -> if (isSwahili) "Wasifu wa Fundi" else "Fundi Profile"
        SERVICES -> if (isSwahili) "Kazi Zangu na Picha" else "My Services & Past Work"
        MESSAGES -> if (isSwahili) "Wateja & Simu" else "Client Leads"
    }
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
    val localizationManager = LocalLocalizationManager.current
    val currentLang = localizationManager.currentLanguage
    val isSwahili = currentLang == Language.SWAHILI

    if (!user.canManageFundiWorkspace()) {
        FundiAccountRequiredGate(
            user = user,
            isSwahili = isSwahili,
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
            } catch (e: CancellationException) {
                throw e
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

    val primaryProfile = myProfiles.firstOrNull()
    var isAvailableToday by remember(primaryProfile?.id, primaryProfile?.deliveryAvailable) {
        mutableStateOf(primaryProfile?.deliveryAvailable ?: true)
    }

    val sidebarContent: @Composable () -> Unit = {
        FundiSidebarContent(
            user = user,
            primaryProfile = primaryProfile,
            servicesCount = myServices.size,
            conversationsCount = conversations.size,
            pendingRequestsCount = pendingRequestsCount,
            activeSection = activeSection,
            isSwahili = isSwahili,
            onSelectSection = { section ->
                activeSection = section
                if (section == FundiSection.MESSAGES) {
                    onRefreshConversations()
                } else if (section == FundiSection.REQUESTS) {
                    requestsVm.loadIncomingRequests()
                }
                scope.launch { drawerState.close() }
            },
            onBackToMarket = {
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
                                Text(
                                    text = if (activeSection == FundiSection.OVERVIEW) (if (isSwahili) "Dashibodi ya Fundi" else "Fundi Dashboard") else activeSection.localizedTitle(isSwahili),
                                    fontSize = if (isPhone) 16.sp else 18.sp,
                                    fontWeight = FontWeight.Black,
                                    color = FundiSlate,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            // Availability Toggle in Top Header
                            Surface(
                                onClick = {
                                    isAvailableToday = !isAvailableToday
                                    primaryProfile?.let { shop ->
                                        scope.launch {
                                            try {
                                                val updated = shop.copy(deliveryAvailable = isAvailableToday)
                                                RoomifyApi.updateShop(shop.id ?: 0L, updated)
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (_: Exception) {}
                                        }
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isAvailableToday) FundiGreenLight else Color(0xFFF1F5F9),
                                border = BorderStroke(1.dp, if (isAvailableToday) FundiGreen else Color(0xFFCBD5E1))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isAvailableToday) FundiGreen else Color(0xFF64748B))
                                    )
                                    Text(
                                        text = if (isAvailableToday) (if (isSwahili) "Napatikana Leo" else "Available Today")
                                        else (if (isSwahili) "Nina Kazi" else "Busy"),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isAvailableToday) FundiGreen else Color(0xFF475569)
                                    )
                                }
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
                                    text = if (isPhone) (if (isSwahili) "Weka" else "Add") else (if (isSwahili) "Weka Kazi" else "+ Add Service"),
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
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = { activeSection = section },
                                    icon = {
                                        Icon(
                                            section.icon,
                                            contentDescription = section.localizedTitle(isSwahili),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            section.localizedTitle(isSwahili),
                                            fontSize = 10.sp,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }
            ) { padding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(padding)
                        .padding(if (isPhone) 12.dp else 20.dp)
                ) {
                    when (activeSection) {
                        FundiSection.OVERVIEW -> FundiOverviewTab(
                            user = user,
                            myProfiles = myProfiles,
                            myServices = myServices,
                            conversations = conversations,
                            isSwahili = isSwahili,
                            onAddService = { showAddServiceModal = true },
                            onManageProfile = { activeSection = FundiSection.PROFILE },
                            onManageServices = { activeSection = FundiSection.SERVICES },
                            onOpenInbox = { activeSection = FundiSection.MESSAGES },
                            onOpenMarketMap = { onNavigate("market_map") },
                            onViewService = onViewService,
                            onOpenChat = onOpenChat
                        )
                        FundiSection.REQUESTS -> FundiRequestsTab(
                            viewModel = requestsVm,
                            isSwahili = isSwahili,
                            onOpenClientChat = { req ->
                                activeSection = FundiSection.MESSAGES
                            }
                        )
                        FundiSection.PROFILE -> FundiProfileManagementTab(
                            user = user,
                            myProfiles = myProfiles,
                            myServices = myServices,
                            isSwahili = isSwahili,
                            onViewProfile = onViewProfile,
                            onProfileSaved = { msg -> refreshFundiData(true to msg) },
                            onProfileError = { err -> statusBanner = false to err }
                        )
                        FundiSection.SERVICES -> FundiServicesTab(
                            myProfiles = myProfiles,
                            myServices = myServices,
                            isSwahili = isSwahili,
                            onAddService = { showAddServiceModal = true },
                            onViewService = onViewService,
                            onEditService = { srv -> showAddServiceModal = true },
                            onDeleteService = { srv ->
                                scope.launch {
                                    try {
                                        srv.id?.let { RoomifyApi.deleteFurniture(it) }
                                        refreshFundiData(true to "Service removed successfully")
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        statusBanner = false to (e.message ?: "Failed to remove service")
                                    }
                                }
                            },
                            onBoostService = { srv -> },
                            onToggleStatus = { srv ->
                                scope.launch {
                                    try {
                                        val newStatus = if (srv.status.equals("AVAILABLE", true)) "SOLD" else "AVAILABLE"
                                        srv.id?.let { RoomifyApi.updateFurniture(it, srv.copy(status = newStatus)) }
                                        refreshFundiData(true to "Service status updated")
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        statusBanner = false to (e.message ?: "Failed to update status")
                                    }
                                }
                            }
                        )
                        FundiSection.MESSAGES -> FundiMessagesTab(
                            user = user,
                            conversations = conversations,
                            isExpanded = !isCompact,
                            isSwahili = isSwahili,
                            onRefresh = { onRefreshConversations() },
                            onOpenChat = onOpenChat
                        )
                    }

                    statusBanner?.let { (success, msg) ->
                        Snackbar(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(16.dp),
                            containerColor = if (success) FundiGreen else FundiRed,
                            contentColor = Color.White,
                            action = {
                                TextButton(onClick = { statusBanner = null }) {
                                    Text(if (isSwahili) "Funga" else "Dismiss", color = Color.White)
                                }
                            }
                        ) {
                            Text(msg)
                        }
                    }
                }
            }
        }

        if (isCompact) {
            ModalNavigationDrawer(
                drawerState = drawerState,
                drawerContent = {
                    ModalDrawerSheet(drawerContainerColor = FundiNavy) {
                        Box(modifier = Modifier.fillMaxHeight().width(280.dp).padding(16.dp)) {
                            sidebarContent()
                        }
                    }
                },
                content = mainContent
            )
        } else {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier.width(280.dp).fillMaxHeight(),
                    color = FundiNavy
                ) {
                    Box(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                        sidebarContent()
                    }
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
            primaryProfile = primaryProfile,
            existing = null,
            isSwahili = isSwahili,
            onDismiss = { showAddServiceModal = false },
            onSaveWithImages = { draft, bytes ->
                scope.launch {
                    try {
                        val res = RoomifyApi.createFurniture(draft)
                        if (res.success && res.data?.id != null) {
                            val newId = res.data!!.id!!
                            if (bytes.isNotEmpty()) {
                                RoomifyApi.uploadFurnitureImages(newId, bytes)
                            }
                            refreshFundiData(true to "Service published successfully!")
                        } else {
                            statusBanner = false to res.message.ifBlank { "Failed to publish service" }
                        }
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        statusBanner = false to (e.message ?: "Error publishing service")
                    } finally {
                        showAddServiceModal = false
                    }
                }
            }
        )
    }
}

@Composable
private fun FundiSidebarContent(
    user: User,
    primaryProfile: Shop?,
    servicesCount: Int,
    conversationsCount: Int,
    pendingRequestsCount: Int,
    activeSection: FundiSection,
    isSwahili: Boolean,
    onSelectSection: (FundiSection) -> Unit,
    onBackToMarket: () -> Unit,
    onLogout: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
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

        // Note: Duplicate Add Service button removed from sidebar. Only top-right header button remains.

        FundiSection.entries.forEach { section ->
            val selected = activeSection == section
            val badge = when (section) {
                FundiSection.REQUESTS -> if (pendingRequestsCount > 0) "$pendingRequestsCount" else null
                FundiSection.SERVICES -> if (servicesCount > 0) "$servicesCount" else null
                FundiSection.MESSAGES -> if (conversationsCount > 0) "$conversationsCount" else null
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
                        text = section.localizedTitle(isSwahili),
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

        // Single clean borderless Back to Market link directly above Sign Out
        Surface(
            onClick = onBackToMarket,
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
                Text(
                    text = if (isSwahili) "← Rudi Sokoni" else "← Back to Market",
                    color = Color.White.copy(alpha = 0.9f),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.SemiBold
                )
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
                Text(
                    text = if (isSwahili) "Ondoka" else "Sign Out",
                    color = Color(0xFFFECACA),
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.Bold
                )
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
    isSwahili: Boolean,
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 768.dp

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
                                        text = if (isSwahili) "Karibu, ${user.name}" else "Welcome, ${user.name}",
                                        color = Color.White,
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Black
                                    )
                                    Spacer(Modifier.height(2.dp))
                                    Text(
                                        text = primaryProfile?.let {
                                            "${it.sellerCategory ?: "Fundi / Service"} • ${it.address ?: "Dar es Salaam"}"
                                        } ?: (if (isSwahili) "Kamilisha wasifu wako wa fundi ili wateja wa karibu wakutafute." else "Complete your Fundi Service Profile so nearby clients can discover & message you."),
                                        color = Color.White.copy(alpha = 0.85f),
                                        fontSize = 12.5.sp
                                    )
                                }

                                Surface(
                                    color = if (primaryProfile?.verified == true) FundiGreen else FundiAmber,
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = if (primaryProfile?.verified == true) Icons.Rounded.Verified
                                            else if (primaryProfile != null) Icons.Rounded.Schedule
                                            else Icons.Rounded.PersonAdd,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(12.dp)
                                        )
                                        Text(
                                            text = if (primaryProfile?.verified == true) "VERIFIED FUNDI"
                                            else if (primaryProfile != null) "PENDING VERIFY"
                                            else "SETUP PROFILE",
                                            color = Color.White,
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Black
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item {
                if (isDesktop) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        FundiKpiCard(if (isSwahili) "Kazi Hai" else "Active Services", "$activeServices", Icons.Rounded.Handyman, FundiNavy, Modifier.weight(1f), onManageServices)
                        FundiKpiCard(if (isSwahili) "Mazungumzo" else "Client Chats", "${conversations.size}", Icons.Rounded.Chat, Color(0xFF059669), Modifier.weight(1f), onOpenInbox)
                        FundiKpiCard(if (isSwahili) "Mitazamo" else "Profile Views", "$totalViews", Icons.Rounded.Visibility, Color(0xFF2563EB), Modifier.weight(1f), onManageProfile)
                        FundiKpiCard(if (isSwahili) "Wateja Wanaovutiwa" else "Direct Leads", "$totalLeads", Icons.Rounded.Call, FundiAmber, Modifier.weight(1f), onManageProfile)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FundiKpiCard(if (isSwahili) "Kazi Hai" else "Active Services", "$activeServices", Icons.Rounded.Handyman, FundiNavy, Modifier.weight(1f), onManageServices)
                            FundiKpiCard(if (isSwahili) "Mazungumzo" else "Client Chats", "${conversations.size}", Icons.Rounded.Chat, Color(0xFF059669), Modifier.weight(1f), onOpenInbox)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            FundiKpiCard(if (isSwahili) "Mitazamo" else "Profile Views", "$totalViews", Icons.Rounded.Visibility, Color(0xFF2563EB), Modifier.weight(1f), onManageProfile)
                            FundiKpiCard(if (isSwahili) "Wateja Wanaovutiwa" else "Direct Leads", "$totalLeads", Icons.Rounded.Call, FundiAmber, Modifier.weight(1f), onManageProfile)
                        }
                    }
                }
            }

            item {
                if (isDesktop) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, FundiBorder),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (isSwahili) "Hali ya Wasifu Wako" else "Fundi Readiness Checklist", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FundiNavy)
                                FundiReadinessRow(if (isSwahili) "Wasifu Rasmi Umechapishwa" else "Official Fundi Profile Published", primaryProfile != null)
                                FundiReadinessRow(if (isSwahili) "Utaalamu Umechaguliwa" else "Trade Specialty Selected", !primaryProfile?.sellerCategory.isNullOrBlank())
                                FundiReadinessRow(if (isSwahili) "Simu na WhatsApp Imewekwa" else "Phone & WhatsApp Configured", !primaryProfile?.contactPhone.isNullOrBlank())
                                FundiReadinessRow(if (isSwahili) "Ramani Imeunganishwa" else "Service Map Coordinates Pinned", primaryProfile != null && primaryProfile.latitude != 0.0 && primaryProfile.longitude != 0.0)
                                FundiReadinessRow(if (isSwahili) "Angalau Kazi 1 Imechapishwa" else "At Least 1 Service / Rate Published", activeServices > 0)
                            }
                        }

                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            FundiRecentInquiriesSection(
                                conversations = conversations,
                                isSwahili = isSwahili,
                                onOpenInbox = onOpenInbox,
                                onOpenChat = onOpenChat
                            )
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, FundiBorder),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(if (isSwahili) "Hali ya Wasifu Wako" else "Fundi Readiness Checklist", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = FundiNavy)
                                FundiReadinessRow(if (isSwahili) "Wasifu Rasmi Umechapishwa" else "Official Fundi Profile Published", primaryProfile != null)
                                FundiReadinessRow(if (isSwahili) "Utaalamu Umechaguliwa" else "Trade Specialty Selected", !primaryProfile?.sellerCategory.isNullOrBlank())
                                FundiReadinessRow(if (isSwahili) "Simu na WhatsApp Imewekwa" else "Phone & WhatsApp Configured", !primaryProfile?.contactPhone.isNullOrBlank())
                                FundiReadinessRow(if (isSwahili) "Ramani Imeunganishwa" else "Service Map Coordinates Pinned", primaryProfile != null && primaryProfile.latitude != 0.0 && primaryProfile.longitude != 0.0)
                                FundiReadinessRow(if (isSwahili) "Angalau Kazi 1 Imechapishwa" else "At Least 1 Service / Rate Published", activeServices > 0)
                            }
                        }

                        FundiRecentInquiriesSection(
                            conversations = conversations,
                            isSwahili = isSwahili,
                            onOpenInbox = onOpenInbox,
                            onOpenChat = onOpenChat
                        )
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
                        Text(if (isSwahili) "Kazi Zangu Zilizochapishwa (${myServices.size})" else "Your Published Services (${myServices.size})", fontWeight = FontWeight.Bold, fontSize = 16.sp, color = FundiNavy)
                        TextButton(onClick = onManageServices) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(if (isSwahili) "Simamia Zote" else "Manage All", fontWeight = FontWeight.Bold, color = FundiNavy)
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                    contentDescription = null,
                                    tint = FundiNavy,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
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
}

@Composable
private fun FundiRecentInquiriesSection(
    conversations: List<Conversation>,
    isSwahili: Boolean,
    onOpenInbox: () -> Unit,
    onOpenChat: (Conversation) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                if (isSwahili) "Maombi ya Hivi Punde (${conversations.size})" else "Recent Client Inquiries (${conversations.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = FundiNavy
            )
            if (conversations.isNotEmpty()) {
                TextButton(onClick = onOpenInbox) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = if (isSwahili) "Fungua Inbox" else "Open Inbox",
                            fontWeight = FontWeight.Bold,
                            color = FundiNavy
                        )
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                            contentDescription = null,
                            tint = FundiNavy,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }
        }

        if (conversations.isEmpty()) {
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
                    Text(if (isSwahili) "Hakuna maombi ya wateja bado" else "No client inquiries yet", fontWeight = FontWeight.Bold, color = FundiSlate)
                    Text(
                        if (isSwahili) "Hakuna maombi ya wateja bado. Wanapopiga simu au kutuma WhatsApp kupitia Roomify Market, maombi yao yataonekana hapa."
                        else "No client inquiries yet. When tenants or buyers call or WhatsApp you from Roomify Market, their inquiries will appear here.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                conversations.take(4).forEach { conv ->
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
                                Text(if (isSwahili) "Jibu" else "Reply", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
    isSwahili: Boolean,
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
    var sameAsPhone by remember(existing?.id) { mutableStateOf(whatsapp.isNotBlank() && whatsapp == phone) }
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

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 840.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (existing != null) {
                val totalViews = myServices.sumOf { it.viewsCount } + myProfiles.sumOf { it.viewsCount }
                val servicesText = if (isSwahili) {
                    if (myServices.size == 1) "Huduma 1" else "Huduma ${myServices.size}"
                } else {
                    if (myServices.size == 1) "1 service" else "${myServices.size} services"
                }
                val viewsText = if (isSwahili) "Mitazamo $totalViews" else (if (totalViews == 1L) "1 view" else "$totalViews views")
                val categoryText = existing.sellerCategory?.takeIf { !it.equals(existing.name, ignoreCase = true) } ?: "Fundi / Service"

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
                                "$categoryText • $servicesText • $viewsText",
                                fontSize = 12.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                        OutlinedButton(onClick = { onViewProfile(existing) }, shape = RoundedCornerShape(10.dp)) {
                            Icon(Icons.Rounded.Visibility, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSwahili) "Onyesha Wasifu" else "Preview Public Profile", fontSize = 12.sp)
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
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = if (existing == null) (if (isSwahili) "Unda Wasifu Wako wa Fundi" else "Create Your Official Fundi Profile") else (if (isSwahili) "Sasisha Wasifu na Ramani" else "Update Fundi Profile & Map Pin"),
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = FundiNavy
                    )
                    Text(
                        text = if (isSwahili) "Wasifu wako utaonekana kwenye Orodha ya Mafundi na kwenye ramani." else "Your profile appears automatically in the Mafundi Directory and as an orange Fundi marker on Ramani ya Maduka.",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B)
                    )

                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text(if (isSwahili) "Jina la Fundi au Biashara *" else "Fundi / Service Workshop Name *") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Text(if (isSwahili) "Utaalamu Wako" else "Primary Trade / Specialty", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = FundiSlate)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        specialties.forEach { cat ->
                            val isSelected = specialty.equals(cat, ignoreCase = true) ||
                                    specialty.contains(cat, ignoreCase = true) ||
                                    cat.contains(specialty, ignoreCase = true)
                            FilterChip(
                                selected = isSelected,
                                onClick = { specialty = cat },
                                label = {
                                    Text(
                                        cat,
                                        fontSize = 11.5.sp,
                                        color = if (isSelected) Color.White else FundiSlate,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = FundiNavy,
                                    selectedLabelColor = Color.White,
                                    containerColor = Color(0xFFF1F5F9),
                                    labelColor = FundiSlate
                                ),
                                border = FilterChipDefaults.filterChipBorder(
                                    enabled = true,
                                    selected = isSelected,
                                    selectedBorderColor = FundiNavy,
                                    borderColor = Color(0xFFE2E8F0)
                                )
                            )
                        }
                    }

                    OutlinedTextField(
                        value = description,
                        onValueChange = { description = it },
                        label = { Text(if (isSwahili) "Uzoefu, Ujuzi na Saa za Kazi" else "Experience, Skills & Working Hours") },
                        minLines = 3,
                        maxLines = 5,
                        modifier = Modifier.fillMaxWidth()
                    )

                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { input ->
                                phone = input
                                if (sameAsPhone) {
                                    whatsapp = input
                                }
                            },
                            label = { Text(if (isSwahili) "Nambari ya Simu *" else "Phone *") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            OutlinedTextField(
                                value = whatsapp,
                                onValueChange = { input ->
                                    whatsapp = input
                                    if (sameAsPhone && input != phone) {
                                        sameAsPhone = false
                                    }
                                },
                                label = { Text(if (isSwahili) "Namba ya WhatsApp" else "WhatsApp Phone") },
                                singleLine = true,
                                enabled = !sameAsPhone,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .clickable {
                                        sameAsPhone = !sameAsPhone
                                        if (sameAsPhone) {
                                            whatsapp = phone
                                        }
                                    }
                                    .padding(top = 4.dp)
                            ) {
                                Checkbox(
                                    checked = sameAsPhone,
                                    onCheckedChange = { checked ->
                                        sameAsPhone = checked
                                        if (checked) {
                                            whatsapp = phone
                                        }
                                    },
                                    colors = CheckboxDefaults.colors(
                                        checkedColor = FundiNavy,
                                        uncheckedColor = Color(0xFF94A3B8)
                                    ),
                                    modifier = Modifier.size(24.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isSwahili) "Sawa na Namba ya Simu" else "Same as Phone",
                                    fontSize = 11.5.sp,
                                    color = FundiSlate,
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    OutlinedTextField(
                        value = email,
                        onValueChange = { email = it },
                        label = { Text(if (isSwahili) "Barua pepe (Hiari)" else "Contact Email (Optional)") },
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
                            label = { Text(if (isSwahili) "Eneo / Mtaa *" else "Base Area / Mtaa *") },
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
                            Text(if (isSwahili) "Weka Ramani" else "Pin Map", fontSize = 12.sp)
                        }
                    }

                    // Service Modes Offered Toggles (Dark Navy)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isSwahili) "Aina za Huduma Unazotoa" else "Service Modes Offered",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = FundiSlate
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.clickable { homeVisit = !homeVisit }
                            ) {
                                Switch(
                                    checked = homeVisit,
                                    onCheckedChange = { homeVisit = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = FundiNavy,
                                        uncheckedThumbColor = Color(0xFF94A3B8),
                                        uncheckedTrackColor = Color(0xFFE2E8F0)
                                    )
                                )
                                Text(
                                    text = if (isSwahili) "Huduma Nyumbani / Saiti" else "On-Site / Home Visit",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FundiSlate
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.clickable { workshopVisit = !workshopVisit }
                            ) {
                                Switch(
                                    checked = workshopVisit,
                                    onCheckedChange = { workshopVisit = it },
                                    colors = SwitchDefaults.colors(
                                        checkedThumbColor = Color.White,
                                        checkedTrackColor = FundiNavy,
                                        uncheckedThumbColor = Color(0xFF94A3B8),
                                        uncheckedTrackColor = Color(0xFFE2E8F0)
                                    )
                                )
                                Text(
                                    text = if (isSwahili) "Mteja Anakuja Workshopu" else "Workshop Drop-off",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = FundiSlate
                                )
                            }
                        }
                    }

                    // Past Work Photos Section
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isSwahili) "Picha za Kazi Ulizofanya" else "Past Work Photos",
                            fontWeight = FontWeight.Bold,
                            fontSize = 12.5.sp,
                            color = FundiSlate
                        )

                        Surface(
                            onClick = { imagePicker.launch() },
                            color = Color(0xFFF8FAFC),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, Brush.linearGradient(listOf(Color(0xFFCBD5E1), Color(0xFFCBD5E1)))),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = null,
                                    tint = FundiNavy,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isSwahili) "Ongeza Picha za Kazi" else "Add Work Photos",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = FundiNavy
                                )
                            }
                        }

                        if (initial.fullImageUrls.isNotEmpty() || selectedImages.isNotEmpty()) {
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                items(initial.fullImageUrls) { imgUrl ->
                                    Box(
                                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F5F9))
                                    ) {
                                        org.com.ui.components.RoomifyImage(
                                            url = imgUrl,
                                            contentDescription = initial.name,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize()
                                        )
                                    }
                                }

                                itemsIndexed(selectedImages) { index, file ->
                                    Box(
                                        modifier = Modifier.size(80.dp).clip(RoundedCornerShape(12.dp)).background(Color(0xFFF1F5F9))
                                    ) {
                                        Icon(
                                            Icons.Rounded.Image,
                                            null,
                                            tint = Color.Gray,
                                            modifier = Modifier.align(Alignment.Center).size(28.dp)
                                        )
                                        Surface(
                                            onClick = {
                                                selectedImages = selectedImages.toMutableList().apply { removeAt(index) }
                                            },
                                            shape = CircleShape,
                                            color = Color.Black.copy(alpha = 0.6f),
                                            modifier = Modifier.align(Alignment.TopEnd).padding(4.dp).size(20.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text("×", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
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
                                        onProfileSaved(if (isSwahili) "Wasifu umehifadhiwa!" else "Fundi profile saved!")
                                    } else {
                                        onProfileError(res.message.ifBlank { "Failed to save Fundi profile" })
                                    }
                                } catch (e: CancellationException) {
                                    throw e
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
                        Text(if (existing == null) (if (isSwahili) "Chapisha Wasifu" else "Publish Official Fundi Profile") else (if (isSwahili) "Hifadhi Wasifu" else "Save Fundi Profile"), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }

    if (showMapPicker) {
        LocationPickerModal(
            currentLat = latitude,
            currentLng = longitude,
            initialSearch = address,
            title = if (isSwahili) "Chagua Eneo la Kazi" else "Select Shop / Workshop Location",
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
    isSwahili: Boolean,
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

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isDesktop = maxWidth >= 768.dp

        Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Render compact search bar ONLY if total services > 5
            if (myServices.size > 5) {
                OutlinedTextField(
                    value = search,
                    onValueChange = { search = it },
                    placeholder = { Text(if (isSwahili) "Tafuta huduma..." else "Search services...") },
                    leadingIcon = { Icon(Icons.Rounded.Search, null) },
                    singleLine = true,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )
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
                        Text(if (isSwahili) "Bado huna kazi zilizochapishwa" else "No services added yet", fontWeight = FontWeight.Bold, color = FundiNavy)
                        Text(
                            if (isSwahili) "Chapisha huduma zako wazi (mf. Uunganishaji Umeme, Ukarabati wa Mabomba) ili wateja waweze kukuomba kazi."
                            else "Publish clear service packages (e.g., Electrical Inspection, Plumbing Repair, Custom Carpentry) so clients know your starting rates.",
                            fontSize = 12.5.sp,
                            color = Color(0xFF64748B),
                            textAlign = TextAlign.Center
                        )
                    }
                }
            } else if (isDesktop) {
                val rows = filtered.chunked(2)
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                    items(rows, key = { row -> row.first().id ?: row.hashCode() }) { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            rowItems.forEach { item ->
                                Box(modifier = Modifier.weight(1f)) {
                                    FundiServiceCardItem(
                                        item = item,
                                        isSwahili = isSwahili,
                                        onViewService = onViewService,
                                        onEditService = onEditService,
                                        onToggleStatus = onToggleStatus,
                                        onDeleteService = onDeleteService
                                    )
                                }
                            }
                            if (rowItems.size == 1) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                    items(filtered, key = { it.id ?: it.hashCode() }) { item ->
                        FundiServiceCardItem(
                            item = item,
                            isSwahili = isSwahili,
                            onViewService = onViewService,
                            onEditService = onEditService,
                            onToggleStatus = onToggleStatus,
                            onDeleteService = onDeleteService
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FundiServiceCardItem(
    item: Furniture,
    isSwahili: Boolean,
    onViewService: (Furniture) -> Unit,
    onEditService: (Furniture) -> Unit,
    onToggleStatus: (Furniture) -> Unit,
    onDeleteService: (Furniture) -> Unit
) {
    val isAvailable = item.status.equals("AVAILABLE", true)
    val category = item.category.ifBlank { "Fundi / Service" }
    val pricingType = when {
        item.condition.equals("FIXED", ignoreCase = true) -> if (isSwahili) "Bei Halisi" else "Fixed Price"
        item.condition.equals("NEGOTIABLE", ignoreCase = true) -> if (isSwahili) "Inazungumzika" else "Negotiable"
        item.condition.equals("HOURLY", ignoreCase = true) -> if (isSwahili) "Kwa Saa" else "Hourly Rate"
        item.condition.equals("DAILY", ignoreCase = true) -> if (isSwahili) "Kwa Siku" else "Daily Rate"
        else -> if (isSwahili) "Kuanzia" else "Starting from"
    }
    val viewsLabel = if (isSwahili) "${item.viewsCount} mitazamo" else (if (item.viewsCount == 1L) "1 view" else "${item.viewsCount} views")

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
                                text = if (isAvailable) (if (isSwahili) "Hai" else "Active") else (if (isSwahili) "Imesitishwa" else "Paused"),
                                color = if (isAvailable) FundiGreen else Color(0xFF64748B),
                                fontSize = 10.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                    Text(CurrencyUtils.formatTzs(item.price), fontWeight = FontWeight.Black, fontSize = 14.sp, color = FundiNavy)
                    Text(
                        "$category • $pricingType • $viewsLabel",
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
                    Text(if (isSwahili) "Hariri" else "Edit", fontSize = 12.sp)
                }
                OutlinedButton(onClick = { onToggleStatus(item) }, shape = RoundedCornerShape(8.dp)) {
                    Text(if (isAvailable) (if (isSwahili) "Sitisha" else "Pause") else (if (isSwahili) "Washa" else "Activate"), fontSize = 12.sp)
                }
                OutlinedButton(onClick = { onDeleteService(item) }, shape = RoundedCornerShape(8.dp)) {
                    Icon(Icons.Rounded.DeleteOutline, null, tint = FundiRed, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(if (isSwahili) "Ondoa" else "Remove", fontSize = 12.sp, color = FundiRed)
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
    isSwahili: Boolean,
    onRefresh: () -> Unit,
    onOpenChat: (Conversation) -> Unit
) {
    val uriHandler = LocalUriHandler.current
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
                    Text(
                        if (isSwahili) "Hakuna maombi ya wateja bado" else "No client inquiries yet",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = FundiSlate
                    )
                    Text(
                        if (isSwahili) "Hakuna maombi ya wateja bado. Wanapopiga simu au kutuma WhatsApp kupitia Roomify Market, maombi yao yataonekana hapa."
                        else "No client inquiries yet. When tenants or buyers call or WhatsApp you from Roomify Market, their inquiries will appear here.",
                        fontSize = 13.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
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
                            if (isSwahili) "Mazungumzo ya Wateja (${conversations.size})" else "Client Leads (${conversations.size})",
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
                    Column(modifier = Modifier.fillMaxSize()) {
                        Row(
                            modifier = Modifier.fillMaxWidth().background(FundiNavy).padding(12.dp),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(activeConv.otherPartyName, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp, modifier = Modifier.weight(1f))
                            Button(
                                onClick = {
                                    val phone = user.phone ?: "+255700000000"
                                    uriHandler.openUri("https://wa.me/${cleanPhoneForWhatsApp(phone)}?text=Hello%20${activeConv.otherPartyName}")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FundiGreen),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Message, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("WhatsApp", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    uriHandler.openUri("tel:${user.phone ?: ""}")
                                },
                                colors = ButtonDefaults.buttonColors(containerColor = FundiAmber),
                                shape = RoundedCornerShape(8.dp),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                            ) {
                                Icon(Icons.Rounded.Call, null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(if (isSwahili) "Simu" else "Call", fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        Box(modifier = Modifier.weight(1f)) {
                            ChatScreen(
                                currentUser = user,
                                otherUserName = activeConv.otherPartyName,
                                otherUserId = activeConv.otherPartyId,
                                roomId = activeConv.roomId,
                                roomTitle = activeConv.roomTitle,
                                onBack = {}
                            )
                        }
                    }
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(if (isSwahili) "Chagua mazungumzo" else "Select a conversation to reply", color = Color(0xFF64748B))
                    }
                }
            }
        }
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(conversations, key = { it.conversationId }) { conv ->
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, FundiBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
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
                        }
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { onOpenChat(conv) },
                                modifier = Modifier.weight(1f),
                                colors = ButtonDefaults.buttonColors(containerColor = FundiNavy),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(if (isSwahili) "Fungua Chat" else "Open Chat", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    val phone = user.phone ?: "+255700000000"
                                    uriHandler.openUri("https://wa.me/${cleanPhoneForWhatsApp(phone)}?text=Hello%20${conv.otherPartyName}")
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(if (isSwahili) "WhatsApp" else "WhatsApp", fontSize = 11.5.sp, color = FundiGreen, fontWeight = FontWeight.Bold)
                            }
                            OutlinedButton(
                                onClick = {
                                    uriHandler.openUri("tel:${user.phone ?: ""}")
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(if (isSwahili) "Piga Simu" else "Call", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                            }
                        }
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
    isSwahili: Boolean,
    onDismiss: () -> Unit,
    onSaveWithImages: (Furniture, List<ByteArray>) -> Unit
) {
    val scope = rememberCoroutineScope()
    val ctx = LocalPlatformContext.current
    var title by remember { mutableStateOf(existing?.title ?: "") }
    var description by remember { mutableStateOf(existing?.description ?: "") }
    var pricingMode by remember { mutableStateOf("FIXED") } // FIXED, STARTING_FROM, INSPECTION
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
                if (existing == null) (if (isSwahili) "Weka Kazi au Bei" else "Publish Service / Rate Card")
                else (if (isSwahili) "Hariri Kazi" else "Edit Service Offering"),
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
                    label = { Text(if (isSwahili) "Jina la Huduma (mf. Wiring ya Nyumba) *" else "Service Title (e.g. Full House Wiring) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(if (isSwahili) "Aina ya Bei" else "Pricing Option", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    val modes = listOf(
                        "FIXED" to (if (isSwahili) "Bei Maalum" else "Fixed Price"),
                        "STARTING_FROM" to (if (isSwahili) "Kuanzia ${org.com.util.CurrencyManager.selectedCurrency.name}" else "Starting From"),
                        "INSPECTION" to (if (isSwahili) "Baada ya Kukagua" else "After Inspection")
                    )
                    modes.forEach { (mode, label) ->
                        FilterChip(
                            selected = pricingMode == mode,
                            onClick = { pricingMode = mode },
                            label = { Text(label, fontSize = 11.sp) }
                        )
                    }
                }

                if (pricingMode != "INSPECTION") {
                    OutlinedTextField(
                        value = priceText,
                        onValueChange = { priceText = it.filter { ch -> ch.isDigit() } },
                        label = { Text(if (isSwahili) "Bei (${CurrencyManager.selectedCurrency.name}) *" else "Price / Rate (${CurrencyManager.selectedCurrency.name}) *") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = CurrencyVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text(if (isSwahili) "Aina ya Huduma" else "Service Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = { Text(if (isSwahili) "Maelezo ya kazi na kinachojumuishwa" else "What is included in this service?") },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth()
                )

                Text(if (isSwahili) "Picha za Kazi Ulizofanya (Past Work Photos)" else "Past Work Photos (Picha za Kazi)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                OutlinedButton(onClick = { picker.launch() }, modifier = Modifier.fillMaxWidth()) {
                    Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        if (selectedFiles.isEmpty()) (if (isSwahili) "Pakia Picha za Kazi Ulizofanya *" else "Upload Past Work Photos *")
                        else "${selectedFiles.size} photo(s) selected",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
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
                            val basePrice = priceText.toDoubleOrNull() ?: 0.0
                            val finalPrice = if (pricingMode == "INSPECTION") 0.0 else basePrice
                            val priceLabelPrefix = when (pricingMode) {
                                "STARTING_FROM" -> "Starting from: "
                                "INSPECTION" -> "Price after inspection"
                                else -> ""
                            }
                            val draft = (existing ?: Furniture()).copy(
                                title = title.trim(),
                                description = "$priceLabelPrefix${description.trim()}".trim(),
                                price = finalPrice,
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
                enabled = !isSaving && title.isNotBlank() && (pricingMode == "INSPECTION" || (priceText.toDoubleOrNull() ?: 0.0) > 0.0),
                colors = ButtonDefaults.buttonColors(containerColor = FundiNavy)
            ) {
                Text(if (existing == null) (if (isSwahili) "Chapisha" else "Publish Service") else (if (isSwahili) "Hifadhi" else "Save Changes"), fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss) { Text(if (isSwahili) "Ghairi" else "Cancel") }
        }
    )
}

@Composable
private fun FundiAccountRequiredGate(
    user: User,
    isSwahili: Boolean,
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
                    text = if (isSwahili) "Akaunti ya Fundi Inahitajika" else "Official Fundi / Service Account Required",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = FundiNavy,
                    textAlign = TextAlign.Center
                )

                Text(
                    text = if (isSwahili) "Akaunti yako (${user.name}, jukumu: ${user.role.uppercase()}) haijasajiliwa kama Fundi. Jisajili kama fundi ili kudhibiti wasifu wako na maombi ya wateja."
                    else "Your account (${user.name}, role: ${user.role.uppercase()}) is not registered as a Fundi or Service Assistant. Register a Fundi account to manage your official service profile, rate cards, and client inquiries.",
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
                    Text(if (isSwahili) "Jisajili kama Fundi" else "Register as Fundi / Service Assistant", fontWeight = FontWeight.Bold)
                }

                OutlinedButton(
                    onClick = onBrowseMafundi,
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Handyman, null, modifier = Modifier.size(18.dp), tint = FundiNavy)
                    Spacer(Modifier.width(8.dp))
                    Text(if (isSwahili) "Rudi Kwenye Soko" else "Browse Market", fontWeight = FontWeight.Bold, color = FundiNavy)
                }
            }
        }
    }
}

@Composable
private fun FundiRequestsTab(
    viewModel: ServiceRequestViewModel,
    isSwahili: Boolean,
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
                        label = { Text("${strings.quotedPriceLabel} (${CurrencyManager.selectedCurrency.name})") },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        visualTransformation = CurrencyVisualTransformation(),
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
                    Text(strings.saveLabel, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { counterTarget = null }) { Text(strings.cancel) }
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
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = declineReasonInput,
                        onValueChange = { declineReasonInput = it },
                        label = { Text(if (isSwahili) "Sababu" else "Reason") },
                        maxLines = 3,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = declineReasonInput.isNotBlank() && !state.isSubmitting,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoomifyColors.Error,
                        contentColor = RoomifyColors.Surface
                    ),
                    onClick = {
                        viewModel.declineRequest(target.id, declineReasonInput.trim())
                        declineTarget = null
                    }
                ) {
                    Text(strings.declineRequest, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(onClick = { declineTarget = null }) { Text(strings.cancel) }
            }
        )
    }

    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isSwahili) "Maombi ya Huduma (${state.incomingRequests.size})" else "Service Requests (${state.incomingRequests.size})",
                fontWeight = FontWeight.Bold,
                fontSize = 16.sp,
                color = FundiNavy
            )
            TextButton(onClick = { viewModel.loadIncomingRequests() }) {
                Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (isSwahili) "Onyesha upya" else "Refresh", fontWeight = FontWeight.Bold, color = FundiNavy)
            }
        }

        if (state.isLoadingIncoming) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = FundiNavy)
            }
        } else if (state.incomingRequests.isEmpty()) {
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
                    Icon(Icons.Rounded.Assignment, null, tint = Color.LightGray, modifier = Modifier.size(46.dp))
                    Text(
                        text = if (isSwahili) "Bado hakuna maombi ya kazi" else "No service requests yet",
                        fontWeight = FontWeight.Bold,
                        color = FundiNavy
                    )
                    Text(
                        text = if (isSwahili) "Wateja watakapokuomba huduma, maombi yao yataonekana hapa."
                        else "When clients request your services, their job inquiries will appear here.",
                        fontSize = 12.5.sp,
                        color = Color(0xFF64748B),
                        textAlign = TextAlign.Center
                    )
                }
            }
        } else {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxSize()) {
                items(state.incomingRequests, key = { it.id }) { req ->
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, FundiBorder),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = req.serviceCategory.ifBlank { "General Service" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = FundiNavy
                                )
                                ServiceRequestStatusBadge(req.parsedStatus)
                            }

                            Text(req.description, fontSize = 13.sp, color = FundiSlate)

                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.LocationOn, null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                                Text(req.address, fontSize = 12.sp, color = Color(0xFF64748B))
                            }

                            if (!req.clientName.isNullOrBlank()) {
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Icon(Icons.Rounded.Person, null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                                    Text("Client: ${req.clientName}" + (if (!req.clientPhone.isNullOrBlank()) " (${req.clientPhone})" else ""), fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = FundiSlate)
                                }
                            }

                            val qp = req.quotedPrice
                            if (qp != null && qp > 0.0) {
                                Text(
                                    text = "Quoted Budget: ${CurrencyUtils.formatTzs(qp)}",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = FundiAmber
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                when (req.parsedStatus) {
                                    ServiceRequestStatus.REQUESTED -> {
                                        Button(
                                            enabled = !state.isSubmitting,
                                            onClick = { viewModel.acceptRequest(req.id, req.quotedPrice) },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = FundiGreen,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Text(strings.acceptRequest, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                        OutlinedButton(
                                            enabled = !state.isSubmitting,
                                            onClick = {
                                                counterPriceInput = req.quotedPrice?.toLong()?.toString() ?: ""
                                                counterNoteInput = ""
                                                counterTarget = req
                                            },
                                            modifier = Modifier.weight(1f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, FundiNavy)
                                        ) {
                                            Text(strings.counterOfferLabel, color = FundiNavy, fontWeight = FontWeight.Bold, fontSize = 11.5.sp)
                                        }
                                        OutlinedButton(
                                            enabled = !state.isSubmitting,
                                            onClick = {
                                                declineReasonInput = ""
                                                declineTarget = req
                                            },
                                            modifier = Modifier.weight(0.9f),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, FundiRed)
                                        ) {
                                            Text(strings.declineRequest, color = FundiRed, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                        }
                                    }

                                    ServiceRequestStatus.ACCEPTED -> {
                                        Button(
                                            enabled = !state.isSubmitting,
                                            onClick = { viewModel.startRequest(req.id) },
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = FundiNavy,
                                                contentColor = Color.White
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
                                                containerColor = FundiGreen,
                                                contentColor = Color.White
                                            )
                                        ) {
                                            Icon(Icons.Rounded.CheckCircle, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(6.dp))
                                            Text(strings.completeJobLabel, fontWeight = FontWeight.Bold)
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
