package org.com

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.filled.Menu
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.snapshots.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.platform.LocalDensity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.com.auth.AuthManager
import org.com.auth.AuthState
import org.com.auth.PersistedRouteState
import org.com.auth.RoutePersistence
import org.com.auth.clearPersistedActiveRoute
import org.com.auth.initSessionStorage
import org.com.auth.persistActiveRoute
import org.com.auth.readPersistedActiveRoute
import org.com.auth.readPersistedSessionToken
import org.com.auth.registerExternalRouteChangeListener
import org.com.i18n.LocalRoomifyStrings
import androidx.compose.ui.zIndex
import org.com.model.*
import org.com.network.RoomApi
import org.com.network.RoomifyDataCache
import org.com.network.RoomifyHotReloadBus
import org.com.ui.OwnerDashboardScreen
import org.com.ui.PostRoom
import org.com.ui.ProfileScreen
import com.mohamedrejeb.calf.io.readByteArray
import org.com.ui.PropertyDetailsScreen
import org.com.ui.BookingScreen
import org.com.ui.ViewingRequestScreen
import org.com.ui.ChatScreen
import org.com.ui.DalaliDashboardScreen
import com.mohamedrejeb.calf.core.LocalPlatformContext
import org.com.i18n.RoomifyLocalization
import org.com.network.RoomifyApi
import org.com.ui.AnalyticsScreen
import org.com.ui.SplashScreen
import org.com.ui.TenantScreen
import org.com.ui.MessagesScreen
import org.com.ui.MyBookingsScreen
import org.com.ui.FavouriteScreen
import org.com.ui.MapContent
import org.com.ui.AdminDashboardScreen
import org.com.ui.FindFundiScreen
import org.com.ui.FundiDashboardScreen
import org.com.ui.FundiSection
import org.com.ui.FurnitureSellerDashboardScreen
import org.com.ui.MyServiceRequestsScreen
import org.com.ui.auth.AuthContext
import org.com.ui.auth.LoginScreen
import org.com.ui.auth.RegisterScreen
import org.com.ui.components.RoomifyHeadsUpAlert
import org.com.ui.components.RoomifyNotificationBanner
import org.com.ui.components.ServiceRequestModal
import org.com.ui.theme.RoomifyTheme
import org.com.util.NotificationDeepLinkBus
import org.com.util.PlatformNotifier
import org.com.util.formatChatBubbleTime
import org.com.viewmodel.MapViewModel
import org.com.viewmodel.PostRoomViewModel
import org.com.viewmodel.ServiceRequestViewModel

import androidx.compose.material3.Typography
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.sp
import androidx.compose.runtime.CompositionLocalProvider
// KamelConfig imports removed to fix build issues after Kamel upgrade. 
// The default configuration will be used automatically.

@Composable
fun App() {
    
    val roomifyTypography = Typography(
        displayLarge = TextStyle(fontWeight = FontWeight.Black, fontSize = 34.sp),
        displayMedium = TextStyle(fontWeight = FontWeight.Black, fontSize = 28.sp),
        displaySmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 24.sp),
        headlineLarge = TextStyle(fontWeight = FontWeight.ExtraBold, fontSize = 22.sp),
        headlineMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 20.sp),
        headlineSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
        titleLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 18.sp),
        titleMedium = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 16.sp),
        titleSmall = TextStyle(fontWeight = FontWeight.SemiBold, fontSize = 14.sp),
        bodyLarge = TextStyle(fontWeight = FontWeight.Medium, fontSize = 16.sp),
        bodyMedium = TextStyle(fontWeight = FontWeight.Medium, fontSize = 14.sp),
        bodySmall = TextStyle(fontWeight = FontWeight.Medium, fontSize = 12.sp),
        labelLarge = TextStyle(fontWeight = FontWeight.Bold, fontSize = 14.sp),
        labelMedium = TextStyle(fontWeight = FontWeight.Bold, fontSize = 12.sp),
        labelSmall = TextStyle(fontWeight = FontWeight.Bold, fontSize = 11.sp)
    )

    val platformContext = LocalPlatformContext.current
    remember(platformContext) {
        initSessionStorage(platformContext)
        true
    }

    val startupPersistence = org.com.i18n.rememberLocalizationPersistence()
    LaunchedEffect(startupPersistence) {
        val savedCurrency = startupPersistence.getCurrency()
        if (!savedCurrency.isNullOrBlank()) {
            org.com.util.CurrencyManager.selectedCurrency =
                if (savedCurrency.equals("USD", ignoreCase = true)) org.com.util.Currency.USD
                else org.com.util.Currency.TZS
        }
    }

    val initialRestoredRoute = remember {
        readPersistedActiveRoute()
    }
    val initialTamperDetected = remember {
        RoutePersistence.consumeTamperFlag()
    }
    val hasRestorableSession = remember {
        !readPersistedSessionToken().isNullOrBlank()
    }

    // ============================================================
    // STARTUP PREFETCH (warms SWR cache during Splash for 0ms first paint)
    // ============================================================

    LaunchedEffect(Unit) {
        try {
            coroutineScope {
                launch {
                    if (!RoomifyDataCache.isRoomsFresh()) {
                        try {
                            RoomApi().getAllRooms()
                        } catch (_: Exception) {
                        }
                    }
                }
                launch {
                    if (!RoomifyDataCache.isFurnitureFresh()) {
                        try {
                            val furnRes = RoomifyApi.getAllFurniture()
                            if (furnRes.success && furnRes.data != null) {
                                RoomifyDataCache.putFurniture(furnRes.data)
                            }
                        } catch (_: Exception) {
                        }
                    }
                }
                launch {
                    if (!RoomifyDataCache.isShopsFresh()) {
                        try {
                            val shopRes = RoomifyApi.getAllShops()
                            if (shopRes.success && shopRes.data != null) {
                                RoomifyDataCache.putShops(shopRes.data.distinctBy { it.id })
                            }
                        } catch (_: Exception) {
                        }
                    }
                }
            }
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
        }
    }

    // ============================================================
    // SPLASH
    // ============================================================

    var splashFinished by remember {
        mutableStateOf(
            hasRestorableSession || initialTamperDetected || (initialRestoredRoute != null && initialRestoredRoute.route != "map")
        )
    }

    if (!splashFinished) {
        SplashScreen(
            onLoadingComplete = {
                println("Roomify: Splash finished.")
                splashFinished = true
            }
        )
        return
    }

    // ============================================================
    // AUTH MANAGER
    // ============================================================

    val authManager = remember {
        AuthManager()
    }

    val authState by authManager.authState.collectAsState()
    val sessionExpiredMessage by authManager.sessionExpiredMessage.collectAsState()

    // ============================================================
    // RESTORE SESSION
    // ============================================================

    LaunchedEffect(Unit) {
        println("Roomify: Restoring authentication session...")
        authManager.restoreSession()
    }

    // Enforce finite session lifetime while app stays open
    LaunchedEffect(authState) {
        val authed = authState as? AuthState.Authenticated ?: return@LaunchedEffect
        val expiresAt = authed.expiresAt ?: return@LaunchedEffect
        while (true) {
            val remaining = expiresAt - currentTimeMillis()
            if (remaining <= 0L) {
                println("App: Session time elapsed -> logging out")
                authManager.expireSession()
                break
            }
            delay(remaining.coerceAtMost(60_000L))
        }
    }

    // ============================================================
    // COROUTINE SCOPE
    // ============================================================

    val scope = remember {
        CoroutineScope(
            SupervisorJob() +
                    Dispatchers.Main
        )
    }

    // ============================================================
    // ROOM API
    // ============================================================

    val roomApi = remember {
        RoomApi()
    }

    val bookingApi = remember {
        org.com.network.BookingApi()
    }

    // ============================================================
    // MAP VIEW MODEL
    // ============================================================

    val viewModel = remember(roomApi, scope) {
        MapViewModel(
            roomApi = roomApi,
            scope = scope
        )
    }

    var ownerBookings by remember { mutableStateOf<List<Booking>>(emptyList()) }
    var tenantBookings by remember { mutableStateOf<List<Booking>>(emptyList()) }
    var ownerConversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var tenantConversations by remember { mutableStateOf<List<Conversation>>(emptyList()) }
    var tenantFavorites by remember { mutableStateOf<List<Room>>(emptyList()) }
    
    var furnitureList by remember { mutableStateOf(RoomifyDataCache.getCachedFurniture()) }
    var isFurnitureLoading by remember { mutableStateOf(false) }
    var furnitureLoadError by remember { mutableStateOf<String?>(null) }
    var pendingFurniture by remember { mutableStateOf<Furniture?>(null) }
    var checkoutProduct by remember { mutableStateOf<Furniture?>(null) }
    var checkoutKit by remember { mutableStateOf<org.com.model.MoveInKit?>(null) }
    var shopList by remember { mutableStateOf(RoomifyDataCache.getCachedShops()) }
    var isShopsLoading by remember { mutableStateOf(false) }
    var shopsLoadError by remember { mutableStateOf<String?>(null) }
    var pendingShop by remember { mutableStateOf<Shop?>(null) }
    var showFurnitureDialog by remember { mutableStateOf(false) }
    var marketAreaFilter by remember { mutableStateOf<String?>(null) }
    var marketDashboardSection by remember { mutableStateOf(org.com.ui.MarketSection.SHOPS) }
    var activeConversation by remember { mutableStateOf<Conversation?>(null) }
    var fundiInitialSection by remember { mutableStateOf(FundiSection.OVERVIEW) }
    var pendingRequestFundi by remember { mutableStateOf<FundiListing?>(null) }

    val serviceRequestViewModel = remember(scope) {
        ServiceRequestViewModel(scope = scope)
    }
    val serviceRequestState by serviceRequestViewModel.uiState.collectAsState()

    val clientBookedRoom = remember(tenantBookings, viewModel.rooms) {
        val preferred = tenantBookings.firstOrNull {
            it.status.equals("CONFIRMED", true) ||
                it.status.equals("ACCEPTED", true) ||
                it.status.equals("PAID", true)
        } ?: tenantBookings.firstOrNull()
        preferred?.roomId?.let { rid -> viewModel.rooms.find { it.id == rid } }
    }
    val defaultClientAddress = clientBookedRoom?.address
        ?: (authState as? AuthState.Authenticated)?.user?.locationArea
        ?: ""
    val defaultClientLat = clientBookedRoom?.latitude?.takeIf { it != 0.0 }
    val defaultClientLng = clientBookedRoom?.longitude?.takeIf { it != 0.0 }

    fun loadOwnerBookings() {
        val user = (authState as? AuthState.Authenticated)?.user
        if (user != null && (user.role.equals("OWNER", ignoreCase = true) || user.role.equals("DALALI", ignoreCase = true))) {
            scope.launch {
                try {
                    ownerBookings = bookingApi.getOwnerBookings(user.id)
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    println("[BOOKINGS] Exception loading owner bookings: ${e.message}")
                }
            }
        }
    }

    fun loadTenantBookings() {
        val user = (authState as? AuthState.Authenticated)?.user
        if (user != null && user.role.equals("TENANT", ignoreCase = true)) {
            scope.launch {
                try {
                    coroutineScope {
                        val bookingsDeferred = async {
                            try { bookingApi.getUserBookings(user.id) } catch (_: Exception) { null }
                        }
                        val favsDeferred = async {
                            try { RoomifyApi.getUserFavorites(user.id) } catch (_: Exception) { null }
                        }
                        val fetchedBookings = bookingsDeferred.await()
                        if (fetchedBookings != null && fetchedBookings != tenantBookings) {
                            tenantBookings = fetchedBookings
                        }
                        val favResponse = favsDeferred.await()
                        if (favResponse != null && favResponse.success) {
                            val fetchedFavs = favResponse.data ?: emptyList()
                            if (fetchedFavs != tenantFavorites) {
                                tenantFavorites = fetchedFavs
                            }
                        }
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    println("[BOOKINGS] Exception loading tenant bookings/favorites: ${e.message}")
                }
            }
        }
    }

    fun loadOwnerConversations() {
        val user = (authState as? AuthState.Authenticated)?.user
        if (user != null) {
            scope.launch {
                try {
                    val response = RoomifyApi.getConversations(user.id)
                    if (response.success) {
                        ownerConversations = response.data ?: emptyList()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    println("[CHAT] Exception loading owner conversations: ${e.message}")
                }
            }
        }
    }

    fun loadTenantConversations() {
        val user = (authState as? AuthState.Authenticated)?.user
        if (user != null) {
            scope.launch {
                try {
                    val response = RoomifyApi.getConversations(user.id)
                    if (response.success) {
                        tenantConversations = response.data ?: emptyList()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    println("[CHAT] Exception loading tenant conversations: ${e.message}")
                }
            }
        }
    }


    val postRoomViewModel = remember(roomApi, authManager, scope) {
        PostRoomViewModel(
            roomApi = roomApi,
            authManager = authManager,
            scope = scope
        )
    }

    // ============================================================
    // LOAD ROOMS
    // ============================================================

    LaunchedEffect(authState) {
        when (val state = authState) {
            is AuthState.Authenticated -> {
                println("Roomify: Auth state changed to Authenticated -> refreshing rooms silently")
                viewModel.loadRooms(force = true, silent = viewModel.rooms.isNotEmpty())
            }
            is AuthState.LoggedOut -> {
                println("Roomify: Auth state changed to LoggedOut -> refreshing rooms for guest")
                viewModel.loadRooms(force = !RoomifyDataCache.isRoomsFresh(), silent = viewModel.rooms.isNotEmpty())
            }
            is AuthState.Loading -> {
                println("Roomify: Auth state is Loading -> skipping room load during authentication in progress")
            }
            is AuthState.Error -> {
                println("Roomify: Auth state is Error -> keeping current room state")
            }
            is AuthState.RequiresGoogleRoleSelection -> {
                println("Roomify: Auth state requires exact role selection for ${state.email}")
            }
        }
    }

    fun refreshMarketListings(force: Boolean = false, silent: Boolean = false) {
        // Hydrate immediately from SWR cache if local state is empty
        if (furnitureList.isEmpty()) {
            val cachedFurn = RoomifyDataCache.getCachedFurniture()
            if (cachedFurn.isNotEmpty()) furnitureList = cachedFurn
        }
        if (shopList.isEmpty()) {
            val cachedShops = RoomifyDataCache.getCachedShops()
            if (cachedShops.isNotEmpty()) shopList = cachedShops
        }

        val shouldFetchFurniture = !isFurnitureLoading && (force || furnitureList.isEmpty() || !RoomifyDataCache.isFurnitureFresh())
        val shouldFetchShops = !isShopsLoading && (force || shopList.isEmpty() || !RoomifyDataCache.isShopsFresh())

        if (shouldFetchFurniture) {
            scope.launch {
                val showSpinner = !silent && furnitureList.isEmpty()
                if (showSpinner) isFurnitureLoading = true
                try {
                    val furnRes = RoomifyApi.getAllFurniture()
                    if (furnRes.success && furnRes.data != null) {
                        RoomifyDataCache.putFurniture(furnRes.data)
                        if (furnRes.data != furnitureList) {
                            furnitureList = furnRes.data
                        }
                        furnitureLoadError = null
                    } else if (furnitureList.isEmpty()) {
                        furnitureLoadError = furnRes.message.ifBlank { "Failed to load market listings" }
                        println("[MARKET] Failed loading furniture: ${furnRes.message}")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (furnitureList.isEmpty()) {
                        furnitureLoadError = e.message ?: "Failed to load market listings"
                    }
                    println("[MARKET] Exception loading furniture: ${e.message}")
                } finally {
                    isFurnitureLoading = false
                }
            }
        }
        if (shouldFetchShops) {
            scope.launch {
                val showSpinner = !silent && shopList.isEmpty()
                if (showSpinner) isShopsLoading = true
                try {
                    val shopRes = RoomifyApi.getAllShops()
                    if (shopRes.success && shopRes.data != null) {
                        val deduped = shopRes.data.distinctBy { it.id }
                        RoomifyDataCache.putShops(deduped)
                        if (deduped != shopList) {
                            shopList = deduped
                        }
                        shopsLoadError = null
                    } else if (shopList.isEmpty()) {
                        shopsLoadError = shopRes.message.ifBlank { "Failed to load shops" }
                        println("[MARKET] Failed loading shops: ${shopRes.message}")
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    if (shopList.isEmpty()) {
                        shopsLoadError = e.message ?: "Failed to load shops"
                    }
                    println("[MARKET] Exception loading shops: ${e.message}")
                } finally {
                    isShopsLoading = false
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        refreshMarketListings(silent = furnitureList.isNotEmpty() || shopList.isNotEmpty())
    }

    // ============================================================
    // POST ROOM STATE
    // ============================================================

    val postRoomState by postRoomViewModel.uiState.collectAsState()

    // ============================================================
    // NAVIGATION
    // ============================================================

    var currentRoute by remember {
        mutableStateOf(if (initialTamperDetected) "map" else (initialRestoredRoute?.route ?: "map"))
    }
    // Track the route the user came from so Back buttons return to the previous dashboard or map
    var previousRoute by remember {
        mutableStateOf("map")
    }

    var pendingRoom by remember {
        mutableStateOf<Room?>(null)
    }

    var activeHeadsUpAlert by remember { mutableStateOf<RoomifyHeadsUpAlert?>(null) }

    val authenticatedUser = (authState as? AuthState.Authenticated)?.user

    // Deep-link handler: tapping any Android push notification opens the exact chat, room, or profile alert directly
    val pendingPushTarget by NotificationDeepLinkBus.pendingTarget.collectAsState()
    LaunchedEffect(pendingPushTarget, authenticatedUser?.id, ownerConversations, tenantConversations) {
        val target = pendingPushTarget ?: return@LaunchedEffect
        val user = authenticatedUser ?: return@LaunchedEffect
        NotificationDeepLinkBus.clear()

        target.notificationId?.let { notifId ->
            scope.launch {
                try { RoomifyApi.markNotificationAsRead(notifId) } catch (_: Exception) {}
            }
        }

        val normalizedType = target.type.trim().uppercase()
        when {
            normalizedType == "CHAT" && target.senderId != null -> {
                val existing = (ownerConversations + tenantConversations).firstOrNull {
                    it.otherPartyId == target.senderId
                }
                activeConversation = existing ?: Conversation(
                    otherPartyId = target.senderId,
                    otherPartyName = target.senderName?.takeIf { it.isNotBlank() } ?: "Roomify User",
                    otherPartyRole = "",
                    roomId = target.roomId ?: 0L,
                    roomTitle = target.roomTitle ?: "",
                    lastMessage = "",
                    lastMessageTime = "",
                    unreadCount = 0
                )
                previousRoute = currentRoute
                currentRoute = "chat"
            }
            (normalizedType == "NEARBY_ROOM" || normalizedType == "PROPERTY" || normalizedType == "PROPERTY_WAITLIST") &&
                target.roomId != null && target.roomId > 0L -> {
                val matchedRoom = try { RoomifyApi.getRoomById(target.roomId) } catch (_: Exception) { null }
                if (matchedRoom != null) {
                    previousRoute = currentRoute
                    pendingRoom = matchedRoom
                    currentRoute = "property_details"
                } else {
                    currentRoute = "map"
                }
            }
            normalizedType == "SECURITY" || normalizedType == "SYSTEM" -> {
                previousRoute = currentRoute
                currentRoute = "profile"
            }
            else -> {
                currentRoute = when {
                    user.isOwner() -> "ownerdashboard"
                    user.isDalali() -> "dalalidashboard"
                    user.isFundi() -> "fundi_dashboard"
                    user.isFurnitureSeller() -> "seller_dashboard"
                    user.isAdmin() || user.isSuperAdmin() -> "admindashboard"
                    else -> "tenant"
                }
            }
        }
    }

    LaunchedEffect(authenticatedUser?.id) {
        val currentUser = authenticatedUser
        if (currentUser == null) {
            activeHeadsUpAlert = null
            PlatformNotifier.onAuthenticatedUserChanged(null, null)
            PlatformNotifier.updateUnreadBadgeCount(0)
            return@LaunchedEffect
        }

        // Immediately sync Android FCM push token & background WorkManager fallback for this user
        PlatformNotifier.onAuthenticatedUserChanged(currentUser.id, currentUser.name)
        PlatformNotifier.requestPermissionIfNeeded()

        var initialized = false
        val seenConvSignatures = mutableMapOf<Long, Pair<Int, String>>()
        val seenNotificationIds = mutableSetOf<Long>()

        while (true) {
            try {
                var totalUnread = 0

                val (convRes, notifRes) = coroutineScope {
                    val convDeferred = async {
                        try { RoomifyApi.getConversations(currentUser.id) } catch (_: Exception) { null }
                    }
                    val notifDeferred = async {
                        try { RoomifyApi.getInAppNotifications(currentUser.id) } catch (_: Exception) { null }
                    }
                    convDeferred.await() to notifDeferred.await()
                }

                if (convRes != null && convRes.success && convRes.data != null) {
                    val fetched = convRes.data!!
                    if (fetched != ownerConversations) ownerConversations = fetched
                    if (fetched != tenantConversations) tenantConversations = fetched

                    val unreadMessages = fetched.sumOf { it.unreadCount }
                    totalUnread += unreadMessages

                    if (!initialized) {
                        fetched.forEach { conv ->
                            seenConvSignatures[conv.otherPartyId] = conv.unreadCount to "${conv.lastMessageTime}|${conv.lastMessage}"
                        }
                    } else {
                        val newestIncoming = fetched.firstOrNull { conv ->
                            val prev = seenConvSignatures[conv.otherPartyId]
                            val currentSig = "${conv.lastMessageTime}|${conv.lastMessage}"
                            val hasNewUnread = conv.unreadCount > 0 && (
                                prev == null ||
                                    conv.unreadCount > prev.first ||
                                    currentSig != prev.second
                                )
                            val viewingThisChat = currentRoute == "chat" &&
                                activeConversation?.otherPartyId == conv.otherPartyId
                            hasNewUnread && !viewingThisChat
                        }

                        fetched.forEach { conv ->
                            seenConvSignatures[conv.otherPartyId] = conv.unreadCount to "${conv.lastMessageTime}|${conv.lastMessage}"
                        }

                        if (newestIncoming != null) {
                            val senderName = newestIncoming.otherPartyName.ifBlank { "New Message" }
                            val preview = newestIncoming.lastMessage.ifBlank { "Sent you a message" }
                            val timeStr = formatChatBubbleTime(newestIncoming.lastMessageTime)
                            activeHeadsUpAlert = RoomifyHeadsUpAlert(
                                id = "msg_${newestIncoming.otherPartyId}_${newestIncoming.lastMessageTime}",
                                title = senderName,
                                body = preview,
                                timeLabel = timeStr,
                                isMessage = true,
                                conversation = newestIncoming
                            )
                            PlatformNotifier.notifyIncomingChat(
                                senderId = newestIncoming.otherPartyId,
                                senderName = senderName,
                                message = preview,
                                roomId = newestIncoming.roomId ?: 0L,
                                roomTitle = newestIncoming.roomTitle
                            )
                        }
                    }
                }

                if (notifRes != null && notifRes.success && notifRes.data != null) {
                    val notifs = notifRes.data!!
                    val unreadNonChatNotifs = notifs.filter { !it.isRead && !it.type.equals("CHAT", ignoreCase = true) }
                    totalUnread += unreadNonChatNotifs.size

                    if (!initialized) {
                        notifs.mapNotNull { it.id }.forEach { seenNotificationIds.add(it) }
                    } else {
                        // Deduplicate: CHAT notifications are already alerted above with richer conversation metadata
                        val freshNotif = unreadNonChatNotifs.firstOrNull { n ->
                            val id = n.id
                            id != null && id !in seenNotificationIds
                        }
                        notifs.mapNotNull { it.id }.forEach { seenNotificationIds.add(it) }

                        if (freshNotif != null) {
                            val title = freshNotif.title.ifBlank { "Roomify Alert" }
                            val body = freshNotif.message.ifBlank { "You have a new notification" }
                            val timeStr = formatChatBubbleTime(freshNotif.createdAt)
                            activeHeadsUpAlert = RoomifyHeadsUpAlert(
                                id = "notif_${freshNotif.id}",
                                title = title,
                                body = body,
                                timeLabel = timeStr,
                                isMessage = false,
                                notificationId = freshNotif.id
                            )
                            PlatformNotifier.notifyIncoming(
                                title = title,
                                body = body,
                                tag = "roomify_alert_${freshNotif.id}",
                                isMessage = false
                            )
                        }
                    }
                }

                PlatformNotifier.updateUnreadBadgeCount(totalUnread)
                initialized = true
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
            }
            delay(3500L)
        }
    }

    // pendingRoom declared above so notification deep-links can open property_details directly.

    var restoredRoomIdTarget by remember {
        mutableStateOf(if (initialTamperDetected) null else initialRestoredRoute?.roomId)
    }
    var restoredFurnitureIdTarget by remember {
        mutableStateOf(if (initialTamperDetected) null else initialRestoredRoute?.furnitureId)
    }
    var restoredShopIdTarget by remember {
        mutableStateOf(if (initialTamperDetected) null else initialRestoredRoute?.shopId)
    }

    var isRestoringRoomDetail by remember {
        mutableStateOf(restoredRoomIdTarget != null)
    }
    var isRestoringFurnitureDetail by remember {
        mutableStateOf(restoredFurnitureIdTarget != null)
    }
    var isRestoringShopDetail by remember {
        mutableStateOf(restoredShopIdTarget != null)
    }

    var routeSecurityWarning by remember {
        mutableStateOf(
            if (initialTamperDetected) "Invalid or modified link was blocked for security." else null
        )
    }

    // Track where to go after login
    var postLoginDestination by remember {
        mutableStateOf<String?>(null)
    }

    var routingDestination by remember {
        mutableStateOf<Room?>(null)
    }

    val recentlyViewedRooms = remember { mutableStateListOf<Room>() }

    var discoveryQuery by remember { mutableStateOf<String?>(null) }

    var showSpacePlanner by remember {
        mutableStateOf(false)
    }

    var showAIRoomArranger by remember {
        mutableStateOf(false)
    }

    val isLoggedIn = authState is AuthState.Authenticated

    val uriHandler = LocalUriHandler.current

    fun canUserAccessRestoredRoom(room: Room, state: AuthState): Boolean {
        val statusUpper = room.status.uppercase().trim()
        val isPublic = room.verificationStatus.equals("VERIFIED", ignoreCase = true) &&
            statusUpper != "DRAFT" &&
            statusUpper != "REJECTED" &&
            statusUpper != "SUSPENDED"
        return when (state) {
            is AuthState.Authenticated -> {
                val u = state.user
                when {
                    u.role.equals("ADMIN", ignoreCase = true) ||
                        u.role.equals("SUPER_ADMIN", ignoreCase = true) -> true
                    u.role.equals("OWNER", ignoreCase = true) ->
                        room.postedBy != null && room.postedBy == u.id
                    u.role.equals("DALALI", ignoreCase = true) ->
                        (room.dalaliId != null && room.dalaliId == u.id) ||
                            (room.postedBy != null && room.postedBy == u.id)
                    else -> isPublic
                }
            }
            else -> isPublic
        }
    }

    // Listen for manual address-bar / hash edits while app is open and reject tampered IDs
    LaunchedEffect(Unit) {
        registerExternalRouteChangeListener { newState, tampered ->
            if (tampered || newState == null) {
                pendingRoom = null
                pendingFurniture = null
                pendingShop = null
                restoredRoomIdTarget = null
                restoredFurnitureIdTarget = null
                restoredShopIdTarget = null
                isRestoringRoomDetail = false
                isRestoringFurnitureDetail = false
                isRestoringShopDetail = false
                clearPersistedActiveRoute()
                currentRoute = "map"
                if (tampered) {
                    routeSecurityWarning = "Direct URL ID modification is blocked for security."
                }
            } else {
                routeSecurityWarning = null
                currentRoute = newState.route
                if (newState.roomId != null) {
                    if (pendingRoom?.id != newState.roomId) {
                        pendingRoom = null
                        isRestoringRoomDetail = true
                        restoredRoomIdTarget = newState.roomId
                    }
                } else {
                    restoredRoomIdTarget = null
                    isRestoringRoomDetail = false
                }
                if (newState.furnitureId != null) {
                    if (pendingFurniture?.id != newState.furnitureId) {
                        pendingFurniture = null
                        isRestoringFurnitureDetail = true
                        restoredFurnitureIdTarget = newState.furnitureId
                    }
                } else {
                    restoredFurnitureIdTarget = null
                    isRestoringFurnitureDetail = false
                }
                if (newState.shopId != null) {
                    if (pendingShop?.id != newState.shopId) {
                        pendingShop = null
                        isRestoringShopDetail = true
                        restoredShopIdTarget = newState.shopId
                    }
                } else {
                    restoredShopIdTarget = null
                    isRestoringShopDetail = false
                }
            }
        }
    }

    // Persist active route & encrypted entity IDs so browser refresh stays on the same page securely
    LaunchedEffect(currentRoute, pendingRoom?.id, pendingFurniture?.id, pendingShop?.id, authState) {
        if (authState !is AuthState.Loading && currentRoute != "loading" && currentRoute != "logout") {
            persistActiveRoute(
                PersistedRouteState(
                    route = currentRoute,
                    roomId = pendingRoom?.id ?: restoredRoomIdTarget?.takeIf { isRestoringRoomDetail },
                    furnitureId = pendingFurniture?.id ?: restoredFurnitureIdTarget?.takeIf { isRestoringFurnitureDetail },
                    shopId = pendingShop?.id ?: restoredShopIdTarget?.takeIf { isRestoringShopDetail }
                )
            )
        }
    }

    // Rehydrate detail selections after page refresh with backend + role access verification
    LaunchedEffect(restoredRoomIdTarget, authState, viewModel.rooms) {
        val targetId = restoredRoomIdTarget ?: return@LaunchedEffect
        if (authState is AuthState.Loading) return@LaunchedEffect
        if (pendingRoom?.id == targetId) {
            isRestoringRoomDetail = false
            restoredRoomIdTarget = null
            return@LaunchedEffect
        }

        when (val lookup = roomApi.lookupRoomById(targetId)) {
            is RoomApi.RoomLookupResult.Found -> {
                if (canUserAccessRestoredRoom(lookup.room, authState)) {
                    pendingRoom = lookup.room
                } else {
                    pendingRoom = null
                    clearPersistedActiveRoute()
                    currentRoute = "map"
                    routeSecurityWarning = "Access denied: You do not have permission to view that property."
                }
                restoredRoomIdTarget = null
                isRestoringRoomDetail = false
            }
            is RoomApi.RoomLookupResult.DeniedOrMissing -> {
                pendingRoom = null
                clearPersistedActiveRoute()
                currentRoute = "map"
                routeSecurityWarning = "Property unavailable or access restricted."
                restoredRoomIdTarget = null
                isRestoringRoomDetail = false
            }
            is RoomApi.RoomLookupResult.NetworkError -> {
                val fromList = viewModel.rooms.find { it.id == targetId }
                if (fromList != null) {
                    if (canUserAccessRestoredRoom(fromList, authState)) {
                        pendingRoom = fromList
                    } else {
                        pendingRoom = null
                        clearPersistedActiveRoute()
                        currentRoute = "map"
                        routeSecurityWarning = "Access denied: You do not have permission to view that property."
                    }
                    restoredRoomIdTarget = null
                    isRestoringRoomDetail = false
                }
            }
        }
    }

    LaunchedEffect(restoredFurnitureIdTarget, furnitureList) {
        val targetId = restoredFurnitureIdTarget ?: return@LaunchedEffect
        if (pendingFurniture?.id == targetId) {
            isRestoringFurnitureDetail = false
            restoredFurnitureIdTarget = null
            return@LaunchedEffect
        }
        val fromList = furnitureList.find { it.id == targetId }
        if (fromList != null) {
            pendingFurniture = fromList
            restoredFurnitureIdTarget = null
            isRestoringFurnitureDetail = false
        } else {
            try {
                val res = RoomifyApi.getFurnitureById(targetId)
                if (res.success && res.data != null) {
                    pendingFurniture = res.data
                } else {
                    clearPersistedActiveRoute()
                    currentRoute = "map"
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
                clearPersistedActiveRoute()
                currentRoute = "map"
            } finally {
                restoredFurnitureIdTarget = null
                isRestoringFurnitureDetail = false
            }
        }
    }

    LaunchedEffect(restoredShopIdTarget, shopList) {
        val targetId = restoredShopIdTarget ?: return@LaunchedEffect
        if (pendingShop?.id == targetId) {
            isRestoringShopDetail = false
            restoredShopIdTarget = null
            return@LaunchedEffect
        }
        val fromList = shopList.find { it.id == targetId }
        if (fromList != null) {
            pendingShop = fromList
            restoredShopIdTarget = null
            isRestoringShopDetail = false
        } else {
            try {
                val res = RoomifyApi.getShopById(targetId)
                if (res.success && res.data != null) {
                    pendingShop = res.data
                } else {
                    clearPersistedActiveRoute()
                    currentRoute = "map"
                }
            } catch (c: CancellationException) {
                throw c
            } catch (_: Throwable) {
                clearPersistedActiveRoute()
                currentRoute = "map"
            } finally {
                restoredShopIdTarget = null
                isRestoringShopDetail = false
            }
        }
    }

    LaunchedEffect(currentRoute) {
        when (currentRoute) {
            "map", "discovery" -> {
                viewModel.loadRooms(silent = true)
            }
            "ownerdashboard", "dalalidashboard" -> {
                viewModel.loadRooms(silent = true)
                loadOwnerBookings()
                loadOwnerConversations()
            }
            "fundi_dashboard", "seller_dashboard", "furniture_dashboard" -> {
                loadOwnerConversations()
                refreshMarketListings(silent = true)
            }
            "tenant", "bookings", "messages" -> {
                viewModel.loadRooms(silent = true)
                loadTenantBookings()
                loadTenantConversations()
            }
        }
    }

    // ============================================================
    // SILENT BACKGROUND HOT-RELOAD ENGINE (Android + Web)
    // Automatically refreshes stale data on app resume, post-mutation,
    // and every 30s in the foreground without flashing spinners.
    // ============================================================

    val hotReloadForegroundEpoch by RoomifyHotReloadBus.foregroundEpoch.collectAsState()
    val hotReloadMutationEpoch by RoomifyHotReloadBus.mutationEpoch.collectAsState()

    fun performSilentHotReload(forceBookings: Boolean = false) {
        if (authState is AuthState.Loading) return
        viewModel.loadRooms(silent = true)
        refreshMarketListings(silent = true)
        if (forceBookings || authenticatedUser != null) {
            loadOwnerBookings()
            loadTenantBookings()
        }
    }

    LaunchedEffect(hotReloadForegroundEpoch, hotReloadMutationEpoch) {
        if (hotReloadForegroundEpoch > 0L || hotReloadMutationEpoch > 0L) {
            performSilentHotReload(forceBookings = true)
        }
    }

    LaunchedEffect(Unit) {
        while (true) {
            delay(30_000L)
            if (!PlatformNotifier.isAppInBackground()) {
                performSilentHotReload(forceBookings = false)
            }
        }
    }


    fun withAuth(destination: String, action: () -> Unit) {
        // Always read live auth state from authManager to avoid stale closures
        if (authManager.authState.value is AuthState.Authenticated) {
            action()
        } else {
            postLoginDestination = destination
            currentRoute = "login"
        }
    }

    // ============================================================
    // DEBUG: Log auth state changes
    // ============================================================

    LaunchedEffect(authState) {
        println("App: 🔍 authState changed to: $authState")

        when (val state = authState) {
            is AuthState.Authenticated -> {
                println("App: ✅ User is authenticated - ${state.user.name}")
            }
            is AuthState.Error -> {
                println("App: ❌ Auth error: ${state.message}")
            }
            is AuthState.Loading -> {
                println("App: ⏳ Loading...")
            }
            is AuthState.LoggedOut -> {
                println("App: 👤 User is logged out")
            }
            is AuthState.RequiresGoogleRoleSelection -> {
                println("App: 🎭 Google role selection required for ${state.email}")
            }
        }
    }

    // ============================================================
    // HANDLE LOGIN SUCCESS - DETERMINE DESTINATION
    // ============================================================

    LaunchedEffect(authState) {
        if (authState is AuthState.Authenticated) {
            val authenticatedState = authState as AuthState.Authenticated
            println("App: ✅✅✅ User authenticated successfully - ${authenticatedState.user.name}")
            println("App: ✅✅✅ currentRoute before navigation: $currentRoute")
            println("App: ✅✅✅ pendingRoom: ${pendingRoom?.id}")
            println("App: ✅✅✅ postLoginDestination: $postLoginDestination")

            // Determine where to go after login vs session restore
            if (authenticatedState.isRestoredSession) {
                println("App: ♻️ Session restored — keeping user on currentRoute=$currentRoute")
                when {
                    authenticatedState.user.role.equals("OWNER", ignoreCase = true) ||
                        authenticatedState.user.role.equals("DALALI", ignoreCase = true) -> {
                        loadOwnerBookings()
                        loadOwnerConversations()
                    }
                    authenticatedState.user.role.equals("TENANT", ignoreCase = true) -> {
                        loadTenantBookings()
                        loadTenantConversations()
                    }
                    authenticatedState.user.isFundi() -> {
                        loadOwnerConversations()
                    }
                }
                if (currentRoute == "login" || currentRoute == "register" || currentRoute == "market_register" || currentRoute.startsWith("register:") || currentRoute == "loading") {
                    currentRoute = when {
                        authenticatedState.user.role.equals("OWNER", ignoreCase = true) -> "ownerdashboard"
                        authenticatedState.user.role.equals("DALALI", ignoreCase = true) -> "dalalidashboard"
                        authenticatedState.user.role.equals("TENANT", ignoreCase = true) -> "tenant"
                        authenticatedState.user.role.equals("FURNITURE_SELLER", ignoreCase = true) -> "seller_dashboard"
                        authenticatedState.user.isFundi() -> "fundi_dashboard"
                        authenticatedState.user.role.equals("ADMIN", ignoreCase = true) ||
                            authenticatedState.user.role.equals("SUPER_ADMIN", ignoreCase = true) -> "admindashboard"
                        else -> "map"
                    }
                }
            } else when {
                // Case 1: User came from View Details - show PropertyDetailsScreen
                postLoginDestination == "details" && pendingRoom != null -> {
                    println("App: 📋 Navigating to specific property details after login")
                    currentRoute = "details"
                    postLoginDestination = null
                }
                postLoginDestination == "booking" && pendingRoom != null -> {
                    println("App: 📅 Navigating to booking after login")
                    currentRoute = "booking"
                    postLoginDestination = null
                }
                postLoginDestination == "chat" && (pendingRoom != null || activeConversation != null) -> {
                    println("App: 💬 Navigating to chat after login")
                    currentRoute = "chat"
                    postLoginDestination = null
                }
                postLoginDestination == "planner" && pendingRoom != null -> {
                    println("App: 📐 Opening space planner after login")
                    currentRoute = "details"
                    showSpacePlanner = true
                    postLoginDestination = null
                }
                postLoginDestination == "ai_arranger" && pendingRoom != null -> {
                    println("App: ✨ Opening AI arranger after login")
                    currentRoute = "details"
                    showAIRoomArranger = true
                    postLoginDestination = null
                }
                postLoginDestination == "route" && pendingRoom != null -> {
                    println("App: 🧭 Showing route after login")
                    currentRoute = "details"
                    uriHandler.openUri("https://www.google.com/maps/search/?api=1&query=${pendingRoom?.latitude},${pendingRoom?.longitude}")
                    postLoginDestination = null
                }
                postLoginDestination == "call" && pendingRoom != null -> {
                    println("App: 📞 Calling owner after login")
                    currentRoute = "details"
                    uriHandler.openUri("tel:${pendingRoom?.contactPhone}")
                    postLoginDestination = null
                }
                // Case 2: Role-based routing
                authenticatedState.user.role.equals("OWNER", ignoreCase = true) -> {
                    println("App: 🏠 Owner logged in - Navigating to Owner Dashboard")
                    loadOwnerBookings()
                    currentRoute = "ownerdashboard"
                    postLoginDestination = null
                }
                authenticatedState.user.role.equals("DALALI", ignoreCase = true) -> {
                    println("App: 🤝 Dalali logged in - Navigating to Dalali Dashboard")
                    loadOwnerBookings()
                    currentRoute = "dalalidashboard"
                    postLoginDestination = null
                }
                authenticatedState.user.role.equals("TENANT", ignoreCase = true) -> {
                    println("App: 👤 Tenant logged in - Navigating to Tenant Dashboard")
                    loadTenantBookings()
                    currentRoute = "tenant"
                    postLoginDestination = null
                }
                authenticatedState.user.role.equals("FURNITURE_SELLER", ignoreCase = true) -> {
                    println("App: 🛋️ Furniture Seller logged in - Navigating to Official Seller Dashboard")
                    currentRoute = "seller_dashboard"
                    postLoginDestination = null
                }
                authenticatedState.user.isFundi() -> {
                    println("App: 🔧 Fundi logged in - Navigating to Official Fundi Workspace")
                    loadOwnerConversations()
                    currentRoute = "fundi_dashboard"
                    postLoginDestination = null
                }
                authenticatedState.user.role.equals("ADMIN", ignoreCase = true) || authenticatedState.user.role.equals("SUPER_ADMIN", ignoreCase = true) -> {
                    println("App: ⚡ Admin logged in - Navigating to Admin Dashboard")
                    currentRoute = "admindashboard"
                    postLoginDestination = null
                }
                // Case 3: Default - show discovery
                else -> {
                    println("App: 🗺️ Navigating to Map")
                    currentRoute = "map"
                }
            }

            println("App: ✅✅✅ final currentRoute: $currentRoute")
        }
    }

    // ============================================================
    // NAVIGATION FUNCTIONS
    // ============================================================

    // previousRoute is declared near currentRoute above so notification deep-links can also update it.

    fun getRoleHomeRoute(): String {
        val user = (authManager.authState.value as? AuthState.Authenticated)?.user ?: return "map"
        return when {
            user.role.equals("OWNER", ignoreCase = true) -> "ownerdashboard"
            user.role.equals("DALALI", ignoreCase = true) -> "dalalidashboard"
            user.role.equals("TENANT", ignoreCase = true) -> "tenant"
            user.role.equals("FURNITURE_SELLER", ignoreCase = true) -> "seller_dashboard"
            user.isFundi() -> "fundi_dashboard"
            user.role.equals("ADMIN", ignoreCase = true) || user.role.equals("SUPER_ADMIN", ignoreCase = true) -> "admindashboard"
            else -> "map"
        }
    }

    fun navigateBack(fallback: String = getRoleHomeRoute()) {
        val target = if (previousRoute.isNotBlank() && previousRoute != currentRoute && previousRoute != "details") {
            previousRoute
        } else {
            fallback
        }
        println("App: navigateBack from $currentRoute -> $target")
        currentRoute = target
    }

    fun navigateTo(route: String) {
        println("App: navigateTo -> $route (from $currentRoute)")
        if (currentRoute != route && currentRoute != "details" && currentRoute != "login") {
            previousRoute = currentRoute
        }
        when (route) {
            "login" -> {
                currentRoute = "login"
            }
            "map", "explore" -> {
                viewModel.clearFilters()
                currentRoute = "map"
            }
            "discovery", "filters" -> {
                viewModel.clearFilters()
                discoveryQuery = null
                currentRoute = "discovery"
            }
            "logout" -> {
                scope.launch {
                    authManager.logout()
                    currentRoute = "map"
                }
            }
            "analytics" -> {
                val user = (authManager.authState.value as? AuthState.Authenticated)?.user
                postLoginDestination = when {
                    user?.role?.equals("TENANT", ignoreCase = true) == true -> "tenant"
                    user?.role?.equals("OWNER", ignoreCase = true) == true || user?.role?.equals("DALALI", ignoreCase = true) == true -> "ownerdashboard"
                    user?.isFundi() == true -> "fundi_dashboard"
                    user?.role?.equals("FURNITURE_SELLER", ignoreCase = true) == true -> "seller_dashboard"
                    user?.role?.equals("ADMIN", ignoreCase = true) == true || user?.role?.equals("SUPER_ADMIN", ignoreCase = true) == true -> "admindashboard"
                    else -> "map"
                }
                currentRoute = "analytics"
            }
            "furniture", "furniture_choice", "furniture_shops", "maduka_mafundi" -> {
                marketDashboardSection = org.com.ui.MarketSection.SHOPS
                currentRoute = "furniture_dashboard"
            }
            "furniture_dashboard" -> {
                currentRoute = "furniture_dashboard"
            }
            "market_map", "ramani_maduka" -> {
                currentRoute = "market_map"
            }
            "move_in_kits", "market_move_in_kits", "starter_kits", "vifurushi" -> {
                currentRoute = "move_in_kits"
            }
            "ai_arranger", "ai_room_arranger", "space_planner" -> {
                currentRoute = "ai_arranger"
            }
            "tenant" -> {
                loadTenantBookings()
                loadTenantConversations()
                currentRoute = "tenant"
            }
            "saved" -> {
                loadTenantBookings()
                currentRoute = "saved"
            }
            "bookings" -> {
                loadTenantBookings()
                currentRoute = "bookings"
            }
            "messages" -> {
                val user = (authManager.authState.value as? AuthState.Authenticated)?.user
                if (user?.isFundi() == true) {
                    fundiInitialSection = FundiSection.MESSAGES
                    loadOwnerConversations()
                    currentRoute = "fundi_dashboard"
                } else {
                    loadTenantConversations()
                    currentRoute = "messages"
                }
            }
            "ownerdashboard" -> {
                loadOwnerBookings()
                loadOwnerConversations()
                currentRoute = "ownerdashboard"
            }
            "dalalidashboard" -> {
                loadOwnerBookings()
                currentRoute = "dalalidashboard"
            }
            "admindashboard" -> {
                currentRoute = "admindashboard"
            }
            "fundi_dashboard" -> {
                withAuth("fundi_dashboard") {
                    fundiInitialSection = FundiSection.OVERVIEW
                    loadOwnerConversations()
                    currentRoute = "fundi_dashboard"
                }
            }
            "seller_dashboard" -> {
                withAuth("seller_dashboard") {
                    val user = (authManager.authState.value as? AuthState.Authenticated)?.user
                    if (user?.isFundi() == true) {
                        fundiInitialSection = FundiSection.OVERVIEW
                        loadOwnerConversations()
                        currentRoute = "fundi_dashboard"
                    } else {
                        currentRoute = "seller_dashboard"
                    }
                }
            }
            "postroom" -> {
                withAuth("postroom") {
                    if (postRoomViewModel.uiState.value.successMessage != null) {
                        postRoomViewModel.reset()
                    } else {
                        postRoomViewModel.syncContactFromAuth()
                    }
                    currentRoute = "postroom"
                }
            }
            "post_furniture", "post_shop" -> {
                withAuth(route) {
                    val user = (authManager.authState.value as? AuthState.Authenticated)?.user
                    currentRoute = if (user != null && user.canManageMarketplace()) {
                        route
                    } else if (user?.isFundi() == true) {
                        "fundi_dashboard"
                    } else {
                        "seller_dashboard"
                    }
                }
            }
            "profile" -> {
                currentRoute = "profile"
            }
            "find_fundi" -> {
                loadTenantBookings()
                previousRoute = currentRoute
                currentRoute = "find_fundi"
            }
            "my_service_requests" -> {
                withAuth("my_service_requests") {
                    previousRoute = currentRoute
                    currentRoute = "my_service_requests"
                }
            }
            else -> {
                if (route.startsWith("request_fundi:")) {
                    val shopId = route.removePrefix("request_fundi:").toLongOrNull() ?: 0L
                    val shop = shopList.find { it.id == shopId }
                    if (shop != null) {
                        withAuth(currentRoute) {
                            loadTenantBookings()
                            pendingRequestFundi = FundiListing(
                                shopId = shop.id ?: 0L,
                                fundiUserId = shop.ownerId,
                                name = shop.name,
                                category = shop.sellerCategory ?: "Fundi",
                                description = shop.description,
                                address = shop.address,
                                latitude = shop.latitude,
                                longitude = shop.longitude,
                                contactPhone = shop.contactPhone,
                                whatsappPhone = shop.whatsappPhone,
                                verified = shop.verified,
                                rating = shop.rating,
                                ratingCount = shop.ratingCount
                            )
                        }
                    } else {
                        navigateTo("find_fundi")
                    }
                } else {
                    currentRoute = route
                }
            }
        }
    }

    fun openDirectChat(otherUserId: Long, otherUserName: String, title: String, returnRoute: String) {
        if (otherUserId <= 0L) return
        previousRoute = returnRoute
        activeConversation = Conversation(
            otherPartyId = otherUserId,
            otherPartyName = otherUserName.ifBlank { "Service Provider" },
            roomId = 0L,
            roomTitle = title
        )
        withAuth("chat") {
            currentRoute = "chat"
        }
    }

    fun viewProperty(room: Room) {
        println("App: viewProperty -> ${room.id} (from $currentRoute)")
        if (currentRoute != "details") {
            previousRoute = currentRoute
        }
        
        val roomId: Long? = room.id
        if (roomId != null) {
            var foundIndex = -1
            for (i in 0 until recentlyViewedRooms.size) {
                if (recentlyViewedRooms[i].id == roomId) {
                    foundIndex = i
                    break
                }
            }
            
            if (foundIndex != -1) {
                val existing = recentlyViewedRooms.removeAt(foundIndex)
                recentlyViewedRooms.add(0, existing)
            } else {
                recentlyViewedRooms.add(0, room)
                if (recentlyViewedRooms.size > 10) {
                    recentlyViewedRooms.removeAt(recentlyViewedRooms.size - 1)
                }
            }
        }
        
        pendingRoom = room
        currentRoute = "details"
    }

    // ============================================================
    // MAIN UI
    // ============================================================



    RoomifyLocalization {
        RoomifyTheme(typography = roomifyTypography) {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.Transparent,
                tonalElevation = 0.dp
            ) {
                val activeRoute = if (authState is AuthState.Loading) "loading" else currentRoute

                // Strict allowlist: native web map & sidebar are ONLY active on the main map routes
                val isWebMapActive = (activeRoute == "map" || activeRoute == "explore" || activeRoute == "discovery") &&
                    authState !is AuthState.Loading &&
                    authState !is AuthState.Error

                SideEffect {
                    syncWebMapLayer(isWebMapActive)
                }

                LaunchedEffect(activeRoute, isWebMapActive) {
                    println("App: 🧭 activeRoute=$activeRoute (previousRoute=$previousRoute, isWebMapActive=$isWebMapActive)")
                    syncWebMapLayer(isWebMapActive)
                    delay(120)
                    syncWebMapLayer(isWebMapActive)
                }

                val rootInsetModifier = if (activeRoute == "map" || activeRoute == "explore" || activeRoute == "market_map") {
                    Modifier.fillMaxSize()
                } else {
                    Modifier
                        .fillMaxSize()
                        .background(Color(0xFF1A237E))
                        .safeDrawingPadding()
                }

                Box(modifier = rootInsetModifier) {
                when {
                    activeRoute == "loading" -> {
                        // Show loading spinner
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            CircularProgressIndicator(
                                color = Color(0xFF1A237E),
                                modifier = Modifier.size(60.dp)
                            )
                        }
                    }

                    activeRoute == "details" -> {
                        val activeRoom = pendingRoom
                        if (activeRoom != null) {
                            key(activeRoom.id ?: activeRoom.hashCode()) {
                                PropertyDetailsScreen(
                                    room = activeRoom,
                                    currentUser = (authState as? AuthState.Authenticated)?.user,
                                    otherProperties = viewModel.rooms.filter { it.postedBy == activeRoom.postedBy && it.id != activeRoom.id },
                                    onBack = {
                                        postLoginDestination = null
                                        navigateBack("map")
                                    },
                                    onBookNow = { room ->
                                        withAuth("booking") {
                                            pendingRoom = room
                                            currentRoute = "booking"
                                        }
                                    },
                                    onRequestViewing = { room ->
                                        withAuth("viewing_request") {
                                            pendingRoom = room
                                            currentRoute = "viewing_request"
                                        }
                                    },
                                    onMessageOwner = { room ->
                                        withAuth("chat") {
                                            pendingRoom = room
                                            currentRoute = "chat"
                                        }
                                    },
                                    onShowRoute = { room ->
                                        routingDestination = room
                                        currentRoute = "map"
                                    },
                                    onCallOwner = { room ->
                                        withAuth("call") {
                                            uriHandler.openUri("tel:${room.contactPhone}")
                                        }
                                    },
                                    onSpacePlanner = { room ->
                                        showSpacePlanner = true
                                    },
                                    showSpacePlanner = showSpacePlanner,
                                    onDismissSpacePlanner = { showSpacePlanner = false },
                                    onAIRoomArranger = { room ->
                                        showAIRoomArranger = true
                                    },
                                    showAIRoomArranger = showAIRoomArranger,
                                    onDismissAIRoomArranger = { showAIRoomArranger = false },
                                    onEditProperty = { room ->
                                        postRoomViewModel.startEditing(room)
                                        currentRoute = "postroom"
                                    },
                                    onDeleteProperty = { room ->
                                        if (room.id != null) {
                                            postRoomViewModel.deleteRoom(
                                                roomId = room.id,
                                                onSuccess = {
                                                    viewModel.loadRooms() // Refresh map
                                                    pendingRoom = null
                                                    currentRoute = "map"
                                                },
                                                onError = { println("Error deleting room: $it") }
                                            )
                                        }
                                    },
                                    onLoginRequired = {
                                        postLoginDestination = "details"
                                        currentRoute = "login"
                                    },
                                    onViewProperty = { room ->
                                        pendingRoom = room
                                        // Stays on details with a fresh keyed state for the selected room
                                    },
                                    onNavigateToFurnitureHub = { area ->
                                        marketAreaFilter = area
                                        currentRoute = "furniture_dashboard"
                                    }
                                )
                            }
                        } else if (isRestoringRoomDetail) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color(0xFF1A237E), modifier = Modifier.size(48.dp))
                            }
                        } else {
                            LaunchedEffect(Unit) {
                                navigateBack("map")
                            }
                            Box(Modifier.fillMaxSize())
                        }
                    }

                    activeRoute == "furniture_choice" -> {
                        val authUser = (authState as? AuthState.Authenticated)?.user
                        val canPost = authUser?.canManageMarketplace() == true
                        org.com.ui.FurnitureChoiceScreen(
                            canPostFurniture = canPost,
                            onOption1 = {
                                currentRoute = "furniture_dashboard"
                            },
                            onOption2 = {
                                navigateTo(if (authUser?.isFundi() == true) "fundi_dashboard" else "seller_dashboard")
                            },
                            onBack = {
                                navigateBack()
                            }
                        )
                    }

                    activeRoute == "furniture_dashboard" -> {
                        val authUser = (authState as? AuthState.Authenticated)?.user
                        LaunchedEffect(activeRoute) {
                            if ((furnitureList.isEmpty() && !isFurnitureLoading) || (shopList.isEmpty() && !isShopsLoading)) {
                                refreshMarketListings()
                            }
                        }
                        org.com.ui.FurnitureDashboard(
                            furnitures = furnitureList,
                            shops = shopList,
                            rooms = viewModel.rooms,
                            currentUser = authUser,
                            initialSection = marketDashboardSection,
                            initialAreaFilter = marketAreaFilter,
                            isLoadingProducts = isFurnitureLoading,
                            productsError = furnitureLoadError,
                            isLoadingShops = isShopsLoading,
                            shopsError = shopsLoadError,
                            onRefreshProducts = { refreshMarketListings() },
                            onRefreshShops = { refreshMarketListings() },
                            onBack = {
                                marketAreaFilter = null
                                navigateBack()
                            },
                            onViewDetail = {
                                previousRoute = "furniture_dashboard"
                                pendingFurniture = it
                                currentRoute = "furniture_detail"
                            },
                            onViewShop = {
                                previousRoute = "furniture_dashboard"
                                pendingShop = it
                                currentRoute = "shop_detail"
                            },
                            onEditFurniture = { updatedItem ->
                                scope.launch {
                                    try {
                                        if (updatedItem.id != null) {
                                            RoomifyApi.updateFurniture(updatedItem.id, updatedItem)
                                            val refresh = RoomifyApi.getAllFurniture()
                                            if (refresh.success && refresh.data != null) {
                                                furnitureList = refresh.data
                                            }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        println("App: Edit furniture failed: ${e.message}")
                                    }
                                }
                            },
                            onDeleteFurniture = { item ->
                                scope.launch {
                                    try {
                                        if (item.id != null) {
                                            RoomifyApi.deleteFurniture(item.id)
                                            furnitureList = furnitureList.filter { it.id != item.id }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        println("App: Delete furniture failed: ${e.message}")
                                    }
                                }
                            },
                            onToggleStatus = { item ->
                                scope.launch {
                                    try {
                                        if (item.id != null) {
                                            val newStatus = if (item.status == "SOLD") "AVAILABLE" else "SOLD"
                                            val updated = item.copy(status = newStatus)
                                            RoomifyApi.updateFurniture(item.id, updated)
                                            furnitureList = furnitureList.map { if (it.id == item.id) updated else it }
                                        }
                                    } catch (e: CancellationException) {
                                        throw e
                                    } catch (e: Exception) {
                                        println("App: Toggle status failed: ${e.message}")
                                    }
                                }
                            },
                            onChatWithFundi = { fundi ->
                                val uid = fundi.ownerId ?: 0L
                                if (uid > 0L) {
                                    openDirectChat(uid, fundi.name, "Fundi: ${fundi.name}", "furniture_dashboard")
                                }
                            },
                            onBuyProduct = { item ->
                                if (authState is AuthState.Authenticated) {
                                    checkoutProduct = item
                                    checkoutKit = null
                                    previousRoute = activeRoute
                                    currentRoute = "market_checkout"
                                } else {
                                    currentRoute = "login"
                                }
                            },
                            onBuyKit = { kit ->
                                if (authState is AuthState.Authenticated) {
                                    checkoutKit = kit
                                    checkoutProduct = null
                                    previousRoute = activeRoute
                                    currentRoute = "market_checkout"
                                } else {
                                    currentRoute = "login"
                                }
                            },
                            onNavigate = ::navigateTo
                        )
                    }

                    activeRoute == "move_in_kits" || activeRoute == "market_move_in_kits" || activeRoute == "starter_kits" || activeRoute == "vifurushi" -> {
                        val authUser = (authState as? AuthState.Authenticated)?.user
                        org.com.ui.FurnitureDashboard(
                            furnitures = furnitureList,
                            shops = shopList,
                            rooms = viewModel.rooms,
                            currentUser = authUser,
                            initialSection = org.com.ui.MarketSection.MOVE_IN_KITS,
                            initialAreaFilter = marketAreaFilter,
                            isLoadingProducts = isFurnitureLoading,
                            onRefreshProducts = { refreshMarketListings() },
                            onBack = {
                                marketAreaFilter = null
                                navigateBack()
                            },
                            onViewDetail = {
                                previousRoute = "furniture_dashboard"
                                pendingFurniture = it
                                currentRoute = "furniture_detail"
                            },
                            onViewShop = {
                                previousRoute = "furniture_dashboard"
                                pendingShop = it
                                currentRoute = "shop_detail"
                            },
                            onBuyProduct = { item ->
                                if (authState is AuthState.Authenticated) {
                                    checkoutProduct = item
                                    checkoutKit = null
                                    previousRoute = activeRoute
                                    currentRoute = "market_checkout"
                                } else {
                                    currentRoute = "login"
                                }
                            },
                            onBuyKit = { kit ->
                                if (authState is AuthState.Authenticated) {
                                    checkoutKit = kit
                                    checkoutProduct = null
                                    previousRoute = activeRoute
                                    currentRoute = "market_checkout"
                                } else {
                                    currentRoute = "login"
                                }
                            },
                            onNavigate = ::navigateTo
                        )
                    }

                    activeRoute == "market_map" -> {
                        org.com.ui.MarketMapScreen(
                            authState = authState,
                            onBackToMarketDashboard = { currentRoute = "furniture_dashboard" },
                            onViewShop = { shopId ->
                                previousRoute = "market_map"
                                val shop = shopList.find { it.id == shopId }
                                if (shop != null) {
                                    pendingShop = shop
                                    currentRoute = "shop_detail"
                                } else {
                                    scope.launch {
                                        try {
                                            val res = RoomifyApi.getShopById(shopId)
                                            if (res.success && res.data != null) {
                                                pendingShop = res.data
                                                currentRoute = "shop_detail"
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            println("[MARKET MAP] Exception loading shop $shopId: ${e.message}")
                                        }
                                    }
                                }
                            },
                            onViewFurniture = { furnitureId ->
                                previousRoute = "market_map"
                                val item = furnitureList.find { it.id == furnitureId }
                                if (item != null) {
                                    pendingFurniture = item
                                    currentRoute = "furniture_detail"
                                } else {
                                    scope.launch {
                                        try {
                                            val res = RoomifyApi.getFurnitureById(furnitureId)
                                            if (res.success && res.data != null) {
                                                pendingFurniture = res.data
                                                currentRoute = "furniture_detail"
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            println("[MARKET MAP] Exception loading furniture $furnitureId: ${e.message}")
                                        }
                                    }
                                }
                            },
                            onNavigate = ::navigateTo
                        )
                    }

                    activeRoute == "shop_detail" -> {
                        val activeShop = pendingShop
                        if (activeShop != null) {
                        org.com.ui.ShopDetailScreen(
                            shop = activeShop,
                            shopFurniture = furnitureList.filter { it.shopId == activeShop.id },
                            onBack = { navigateBack("furniture_dashboard") },
                            onViewFurniture = {
                                previousRoute = "shop_detail"
                                pendingFurniture = it
                                currentRoute = "furniture_detail"
                            },
                            onChatWithOwner = { shop ->
                                val uid = shop.ownerId ?: 0L
                                if (uid > 0L) {
                                    openDirectChat(uid, shop.name, "Huduma / Duka: ${shop.name}", "shop_detail")
                                }
                            },
                            onRequestService = { shop ->
                                withAuth("shop_detail") {
                                    loadTenantBookings()
                                    pendingRequestFundi = FundiListing(
                                        shopId = shop.id ?: 0L,
                                        fundiUserId = shop.ownerId,
                                        name = shop.name,
                                        category = shop.sellerCategory ?: "Fundi",
                                        description = shop.description,
                                        address = shop.address,
                                        latitude = shop.latitude,
                                        longitude = shop.longitude,
                                        contactPhone = shop.contactPhone,
                                        whatsappPhone = shop.whatsappPhone,
                                        verified = shop.verified,
                                        rating = shop.rating,
                                        ratingCount = shop.ratingCount
                                    )
                                }
                            },
                            onShowRoute = { shop ->
                                routingDestination = Room(
                                    id = -(shop.id ?: 1L),
                                    title = shop.name,
                                    address = shop.address ?: "Dar es Salaam, Tanzania",
                                    latitude = shop.latitude,
                                    longitude = shop.longitude,
                                    propertyType = shop.sellerCategory ?: "SHOP"
                                )
                                previousRoute = "shop_detail"
                                currentRoute = "map"
                            }
                        )
                        } else if (isRestoringShopDetail) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color(0xFF1A237E), modifier = Modifier.size(48.dp))
                            }
                        } else {
                            LaunchedEffect(Unit) { navigateBack("furniture_dashboard") }
                            Box(Modifier.fillMaxSize())
                        }
                    }

                    activeRoute == "find_fundi" -> {
                        FindFundiScreen(
                            viewModel = serviceRequestViewModel,
                            defaultAddress = defaultClientAddress,
                            clientLat = defaultClientLat,
                            clientLng = defaultClientLng,
                            isAuthenticated = authState is AuthState.Authenticated,
                            onRequireAuth = { withAuth("find_fundi") {} },
                            onBack = { navigateBack("map") },
                            onOpenMyRequests = { navigateTo("my_service_requests") },
                            onViewFundiProfile = { fundi ->
                                val matchedShop = shopList.find { it.id == fundi.shopId }
                                if (matchedShop != null) {
                                    previousRoute = "find_fundi"
                                    pendingShop = matchedShop
                                    currentRoute = "shop_detail"
                                } else if (fundi.shopId > 0L) {
                                    scope.launch {
                                        try {
                                            val res = RoomifyApi.getShopById(fundi.shopId)
                                            if (res.success && res.data != null) {
                                                previousRoute = "find_fundi"
                                                pendingShop = res.data
                                                currentRoute = "shop_detail"
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            println("[FUNDI] Exception loading shop ${fundi.shopId}: ${e.message}")
                                        }
                                    }
                                }
                            }
                        )
                    }

                    activeRoute == "my_service_requests" && authState is AuthState.Authenticated -> {
                        MyServiceRequestsScreen(
                            viewModel = serviceRequestViewModel,
                            onBack = { navigateBack("find_fundi") },
                            onFindFundis = { navigateTo("find_fundi") },
                            onChatWithFundi = { uid, name, title ->
                                openDirectChat(uid, name, title, "my_service_requests")
                            }
                        )
                    }

                    activeRoute == "furniture_detail" -> {
                        val activeFurniture = pendingFurniture
                        if (activeFurniture != null) {
                        org.com.ui.FurnitureDetailScreen(
                            furniture = activeFurniture,
                            onBack = { navigateBack("furniture_dashboard") },
                            onViewShop = { shopId ->
                                previousRoute = "furniture_detail"
                                val shop = shopList.find { it.id == shopId }
                                if (shop != null) {
                                    pendingShop = shop
                                    currentRoute = "shop_detail"
                                }
                            },
                            onChatWithSeller = { item ->
                                val uid = item.postedBy ?: 0L
                                if (uid > 0L) {
                                    openDirectChat(uid, item.ownerName ?: "Seller", "Bidhaa / Huduma: ${item.title}", "furniture_detail")
                                }
                            },
                            onBuyNow = { item ->
                                if (authState is AuthState.Authenticated) {
                                    checkoutProduct = item
                                    checkoutKit = null
                                    previousRoute = "furniture_detail"
                                    currentRoute = "market_checkout"
                                } else {
                                    currentRoute = "login"
                                }
                            }
                        )
                        } else if (isRestoringFurnitureDetail) {
                            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = Color(0xFF1A237E), modifier = Modifier.size(48.dp))
                            }
                        } else {
                            LaunchedEffect(Unit) { navigateBack("furniture_dashboard") }
                            Box(Modifier.fillMaxSize())
                        }
                    }

                    activeRoute == "market_checkout" -> {
                        val authUser = (authState as? AuthState.Authenticated)?.user
                        org.com.ui.MarketCheckoutScreen(
                            product = checkoutProduct,
                            kit = checkoutKit,
                            currentUser = authUser,
                            onBack = {
                                navigateBack("furniture_dashboard")
                                checkoutProduct = null
                                checkoutKit = null
                            },
                            onCheckoutConfirmed = { req ->
                                RoomifyApi.processMarketCheckout(req)
                            },
                            onDone = {
                                currentRoute = "furniture_dashboard"
                                checkoutProduct = null
                                checkoutKit = null
                            }
                        )
                    }

                    activeRoute == "ai_arranger" || activeRoute == "ai_room_arranger" -> {
                        org.com.ui.components.AIRoomArrangerDialog(
                            room = pendingRoom,
                            availableRooms = viewModel.rooms,
                            onDismiss = { navigateBack("furniture_dashboard") }
                        )
                    }

                    activeRoute == "post_furniture_moving_out" -> {
                        val ctx = platformContext
                        val authUser = (authState as? AuthState.Authenticated)?.user
                        if (authUser == null) {
                            LaunchedEffect(Unit) {
                                postLoginDestination = "post_furniture_moving_out"
                                currentRoute = "login"
                            }
                            Box(Modifier.fillMaxSize())
                        } else {
                            var postError by remember { mutableStateOf<String?>(null) }
                            Column(modifier = Modifier.fillMaxSize()) {
                                postError?.let { err ->
                                    Surface(
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = err,
                                            color = Color(0xFFDC2626),
                                            modifier = Modifier.padding(12.dp),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                org.com.ui.PostFurnitureMovingOutScreen(
                                    user = authUser,
                                    onBack = { currentRoute = "furniture_dashboard" },
                                    onSubmit = { furniture, files ->
                                        scope.launch {
                                            postError = null
                                            try {
                                                val createResponse = RoomifyApi.createFurniture(furniture)
                                                if (createResponse.success && createResponse.data?.id != null) {
                                                    val furnitureId = createResponse.data!!.id!!

                                                    if (files.isNotEmpty()) {
                                                        val imageBytes = files.map { it.readByteArray(ctx) }
                                                        RoomifyApi.uploadFurnitureImages(furnitureId, imageBytes)
                                                    }

                                                    val refreshResponse = RoomifyApi.getAllFurniture()
                                                    if (refreshResponse.success && refreshResponse.data != null) {
                                                        furnitureList = refreshResponse.data!!
                                                    }
                                                    currentRoute = "furniture_dashboard"
                                                } else {
                                                    postError = createResponse.message.ifBlank { "Failed to publish listing" }
                                                }
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                postError = e.message ?: "Furniture posting failed"
                                                println("App: Resale posting failed: ${e.message}")
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    activeRoute == "post_furniture" -> {
                        val ctx = platformContext
                        val authUser = (authState as? AuthState.Authenticated)?.user
                        val returnRoute = if (authUser?.isFundi() == true) "fundi_dashboard" else "seller_dashboard"
                        if (authUser == null || !authUser.canManageMarketplace()) {
                            LaunchedEffect(Unit) {
                                navigateTo("seller_dashboard")
                            }
                            Box(Modifier.fillMaxSize())
                        } else {
                            val myOwnedShops = remember(shopList, authUser.id) {
                                shopList.filter { it.ownerId == authUser.id }
                            }
                            var postError by remember { mutableStateOf<String?>(null) }
                            Column(modifier = Modifier.fillMaxSize()) {
                                postError?.let { err ->
                                    Surface(
                                        color = Color(0xFFFEE2E2),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Text(
                                            text = err,
                                            color = Color(0xFFDC2626),
                                            modifier = Modifier.padding(12.dp),
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                                org.com.ui.PostFurniture(
                                    shops = myOwnedShops,
                                    onBack = { currentRoute = returnRoute },
                                    onSubmit = { furniture, files, videoFile ->
                                        scope.launch {
                                            postError = null
                                            try {
                                                val furnitureToCreate = furniture.copy(
                                                    postedBy = authUser.id,
                                                    ownerName = authUser.businessName?.takeIf { it.isNotBlank() } ?: authUser.name,
                                                    contactEmail = authUser.email,
                                                    contactPhone = if (furniture.contactPhone.isNullOrBlank()) authUser.phone else furniture.contactPhone
                                                )

                                                // 1. Create Furniture Entry
                                                val createResponse = RoomifyApi.createFurniture(furnitureToCreate)
                                                if (createResponse.success && createResponse.data?.id != null) {
                                                    val furnitureId = createResponse.data!!.id!!

                                                    // 2. Upload Images if any
                                                    if (files.isNotEmpty()) {
                                                        val imageBytes = files.map { it.readByteArray(ctx) }
                                                        RoomifyApi.uploadFurnitureImages(furnitureId, imageBytes)
                                                    }

                                                    // 3. Upload Video if any
                                                    videoFile?.let {
                                                        val videoBytes = it.readByteArray(ctx)
                                                        RoomifyApi.uploadFurnitureVideo(furnitureId, videoBytes)
                                                    }

                                                    // 4. Refresh List and Redirect to Official Workspace
                                                    val refreshResponse = RoomifyApi.getAllFurniture()
                                                    if (refreshResponse.success && refreshResponse.data != null) {
                                                        furnitureList = refreshResponse.data!!
                                                    }
                                                    currentRoute = returnRoute
                                                } else {
                                                    postError = createResponse.message.ifBlank { "Failed to publish product" }
                                                }
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                postError = e.message ?: "Furniture posting failed"
                                                println("App: Furniture posting failed: ${e.message}")
                                            }
                                        }
                                    }
                                )
                            }
                        }
                    }

                    activeRoute == "post_shop" -> {
                        val ctx = platformContext
                        val authUser = (authState as? AuthState.Authenticated)?.user
                        val returnRoute = if (authUser?.isFundi() == true) "fundi_dashboard" else "seller_dashboard"
                        if (authUser == null || !authUser.canManageMarketplace()) {
                            LaunchedEffect(Unit) {
                                navigateTo("seller_dashboard")
                            }
                            Box(Modifier.fillMaxSize())
                        } else {
                            var isShopSubmitting by remember { mutableStateOf(false) }
                            org.com.ui.PostShop(
                                onBack = { currentRoute = returnRoute },
                                onSubmit = { shop, images, video ->
                                    if (isShopSubmitting) return@PostShop
                                    isShopSubmitting = true
                                    scope.launch {
                                        try {
                                            val createResponse = RoomifyApi.createShop(shop.copy(ownerId = authUser.id))
                                            if (createResponse.success && createResponse.data?.id != null) {
                                                val shopId = createResponse.data!!.id!!

                                                if (images.isNotEmpty()) {
                                                    val bytes = images.map { it.readByteArray(ctx) }
                                                    RoomifyApi.uploadShopImages(shopId, bytes)
                                                }

                                                video?.let {
                                                    RoomifyApi.uploadShopVideo(shopId, it.readByteArray(ctx))
                                                }

                                                val refreshResponse = RoomifyApi.getAllShops()
                                                if (refreshResponse.success && refreshResponse.data != null) {
                                                    shopList = refreshResponse.data!!.distinctBy { it.id }
                                                }
                                                currentRoute = returnRoute
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            println("App: Shop posting failed: ${e.message}")
                                        } finally {
                                            isShopSubmitting = false
                                        }
                                    }
                                }
                            )
                        }
                    }

                    activeRoute == "booking" && pendingRoom != null && authState is AuthState.Authenticated -> {
                        val auth = authState as AuthState.Authenticated
                        BookingScreen(
                            room = pendingRoom!!,
                            onBack = { currentRoute = "details" },
                            onConfirmBooking = { booking, paymentMethod, paymentPhone ->
                                val response = bookingApi.createBooking(booking.copy(userId = auth.user.id))
                                if (response?.success == true && response.data != null) {
                                    val createdBooking = response.data
                                    val bookingId = createdBooking.id ?: 0L
                                    var paymentResult: org.com.model.Payment? = null
                                    if (bookingId > 0) {
                                        try {
                                            val payResponse = RoomifyApi.processPayment(
                                                bookingId = bookingId,
                                                phone = if (paymentPhone.isNotBlank()) paymentPhone else "0712345678",
                                                amount = createdBooking.totalPrice,
                                                provider = paymentMethod,
                                                userId = auth.user.id
                                            )
                                            if (payResponse.success) {
                                                paymentResult = payResponse.data
                                            }
                                        } catch (e: Exception) {
                                            println("Payment processing note: ${e.message}")
                                        }
                                    }
                                    loadTenantBookings()
                                    viewModel.loadRooms(force = true)
                                    org.com.ui.BookingConfirmationResult(
                                        success = true,
                                        booking = createdBooking,
                                        payment = paymentResult
                                    )
                                } else {
                                    org.com.ui.BookingConfirmationResult(
                                        success = false,
                                        errorMessage = response?.message ?: "Failed to send booking request"
                                    )
                                }
                            },
                            onViewMyBookings = { currentRoute = "my_bookings" },
                            onMessageOwner = { currentRoute = "chat" }
                        )
                    }

                    activeRoute == "viewing_request" && pendingRoom != null && authState is AuthState.Authenticated -> {
                        val auth = authState as AuthState.Authenticated
                        ViewingRequestScreen(
                            room = pendingRoom!!,
                            onBack = { currentRoute = "details" },
                            onSubmitViewingRequest = { request ->
                                val response = RoomifyApi.createBooking(request.copy(userId = auth.user.id))
                                if (response.success && response.data != null) {
                                    loadTenantBookings()
                                    null
                                } else {
                                    response.message ?: "Failed to submit viewing request"
                                }
                            },
                            onViewMyRequests = { currentRoute = "my_bookings" }
                        )
                    }

                    activeRoute == "chat" && (pendingRoom != null || activeConversation != null) && authState is AuthState.Authenticated -> {
                        val auth = authState as AuthState.Authenticated
                        ChatScreen(
                            currentUser = auth.user,
                            otherUserName = activeConversation?.otherPartyName ?: pendingRoom?.ownerName ?: "Owner",
                            otherUserId = activeConversation?.otherPartyId ?: pendingRoom?.postedBy ?: 0L,
                            roomId = activeConversation?.roomId ?: pendingRoom?.id,
                            roomTitle = activeConversation?.roomTitle ?: pendingRoom?.title,
                            onBack = { 
                                if (activeConversation != null) {
                                    activeConversation = null
                                    navigateBack(getRoleHomeRoute())
                                } else {
                                    currentRoute = "details"
                                }
                            }
                        )

                    }

                    authState is AuthState.Authenticated -> {
                        // ================================================
                        // USER IS LOGGED IN - Main App logic
                        // ================================================
                        val user = (authState as? AuthState.Authenticated)?.user ?: return@Surface
                        when (activeRoute) {
                                "login", "register", "market_register" -> {
                                    LaunchedEffect(activeRoute, postLoginDestination) {
                                        val dest = postLoginDestination ?: getRoleHomeRoute()
                                        postLoginDestination = null
                                        currentRoute = dest
                                    }
                                }
                                "register:furniture_seller" -> {
                                    currentRoute = "seller_dashboard"
                                }
                                "register:fundi" -> {
                                    currentRoute = "fundi_dashboard"
                                }
                                "discovery" -> {
                                    currentRoute = "map"
                                }
                                "map" -> {
                                    AppMapContainer(
                                        viewModel = viewModel,
                                        authState = authState,
                                        routingDestination = routingDestination,
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onClearRoute = { routingDestination = null },
                                        onViewProperty = ::viewProperty,
                                        onNavigate = ::navigateTo
                                    )
                                }
                                "ownerdashboard" -> {
                                    var ownerProperties by remember(user.id) { mutableStateOf<List<Room>>(emptyList()) }
                                    LaunchedEffect(user.id, currentRoute) {
                                        try {
                                            val props = roomApi.getMyProperties()
                                            if (props.isNotEmpty()) {
                                                ownerProperties = props
                                            } else {
                                                ownerProperties = roomApi.getRoomsByOwner(user.id)
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            ownerProperties = viewModel.rooms.filter { it.postedBy == user.id }
                                        }
                                    }
                                    OwnerDashboardScreen(
                                        user = user,
                                        properties = ownerProperties.ifEmpty { viewModel.rooms.filter { it.postedBy == user.id } },
                                        bookings = ownerBookings,
                                        conversations = ownerConversations,
                                        isRefreshing = viewModel.isLoading,
                                        onAddProperty = {
                                            previousRoute = "ownerdashboard"
                                            currentRoute = "postroom"
                                        },
                                        onViewAnalytics = {
                                            previousRoute = "ownerdashboard"
                                            postLoginDestination = "ownerdashboard"
                                            currentRoute = "analytics"
                                        },
                                        onViewFinances = {
                                            previousRoute = "ownerdashboard"
                                            currentRoute = "finances"
                                        },
                                        onAcceptBooking = { booking ->
                                            scope.launch {
                                                if (booking.id != null && bookingApi.acceptBooking(booking.id)) {
                                                    loadOwnerBookings()
                                                    viewModel.loadRooms(force = true)
                                                }
                                            }
                                        },
                                        onRejectBooking = { booking ->
                                            scope.launch {
                                                if (booking.id != null && bookingApi.rejectBooking(booking.id)) {
                                                    loadOwnerBookings()
                                                    viewModel.loadRooms(force = true)
                                                }
                                            }
                                        },
                                        onConversationClick = { conv ->
                                            previousRoute = "ownerdashboard"
                                            activeConversation = conv
                                            currentRoute = "chat"
                                        },
                                        onLogout = {

                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onViewProperty = { room ->
                                            viewProperty(room)
                                        },
                                        onSearch = { type, area, price, status ->
                                            viewModel.setFilters(type, area, price, status)
                                            currentRoute = "map"
                                        },
                                        onNavigate = { route -> navigateTo(route) },
                                        onBack = {
                                            currentRoute = "map"
                                        }
                                    )
                                }
                                "dalalidashboard" -> {
                                    var dalaliProperties by remember(user.id) { mutableStateOf<List<Room>>(emptyList()) }
                                    LaunchedEffect(user.id, currentRoute) {
                                        try {
                                            val props = roomApi.getMyProperties()
                                            if (props.isNotEmpty()) {
                                                dalaliProperties = props
                                            } else {
                                                dalaliProperties = viewModel.rooms.filter { it.dalaliId == user.id || it.postedBy == user.id }
                                            }
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            dalaliProperties = viewModel.rooms.filter { it.dalaliId == user.id || it.postedBy == user.id }
                                        }
                                    }
                                    DalaliDashboardScreen(
                                        user = user,
                                        properties = dalaliProperties.ifEmpty { viewModel.rooms.filter { it.dalaliId == user.id || it.postedBy == user.id } },
                                        bookings = ownerBookings,
                                        isRefreshing = viewModel.isLoading,
                                        onAddProperty = {
                                            previousRoute = "dalalidashboard"
                                            currentRoute = "postroom"
                                        },
                                        onViewAnalytics = {
                                            previousRoute = "dalalidashboard"
                                            postLoginDestination = "dalalidashboard"
                                            currentRoute = "analytics"
                                        },
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onViewProperty = { room -> viewProperty(room) },
                                        onAcceptBooking = { booking ->
                                            scope.launch {
                                                if (booking.id != null && bookingApi.acceptBooking(booking.id)) {
                                                    loadOwnerBookings()
                                                    viewModel.loadRooms(force = true)
                                                }
                                            }
                                        },
                                        onRejectBooking = { booking ->
                                            scope.launch {
                                                if (booking.id != null && bookingApi.rejectBooking(booking.id)) {
                                                    loadOwnerBookings()
                                                    viewModel.loadRooms(force = true)
                                                }
                                            }
                                        },
                                        onSearch = { type, area, price, status ->
                                            viewModel.setFilters(type, area, price, status)
                                            currentRoute = "map"
                                        },
                                        onNavigate = { route -> navigateTo(route) },
                                        onBack = { currentRoute = "map" }
                                    )
                                }
                                "analytics" -> {
                                    AnalyticsScreen(
                                        onBack = {
                                            currentRoute = if (postLoginDestination != null) postLoginDestination!! else getRoleHomeRoute()
                                        }
                                    )
                                }
                            "finances" -> {
                                val currentAuthUser = (authState as? AuthState.Authenticated)?.user
                                org.com.ui.FinancesScreen(currentUser = currentAuthUser, onBack = { navigateBack("ownerdashboard") })
                            }
                            "postroom" -> {
                                    val strings = LocalRoomifyStrings.current
                                    PostRoom(
                                        state = postRoomState,
                                        onPostModeChange = postRoomViewModel::onPostModeChange,
                                        onPropertyNameChange = postRoomViewModel::onPropertyNameChange,
                                        onUnitLabelChange = postRoomViewModel::onUnitLabelChange,
                                        onCustomAdvanceMonthsChange = postRoomViewModel::onCustomAdvanceMonthsChange,
                                        onNumFloorsChange = postRoomViewModel::onNumFloorsChange,
                                        onUpdateFloorPrefix = postRoomViewModel::onUpdateFloorPrefix,
                                        onAddFloorRoomType = postRoomViewModel::onAddFloorRoomType,
                                        onUpdateFloorRoomType = postRoomViewModel::onUpdateFloorRoomType,
                                        onRemoveFloorRoomType = postRoomViewModel::onRemoveFloorRoomType,
                                        onCopyFloor1ToAllFloors = postRoomViewModel::onCopyFloor1ToAllFloors,
                                        onUpdateCategoryDetails = postRoomViewModel::onUpdateCategoryDetails,
                                        onUnitSearchQueryChange = postRoomViewModel::onUnitSearchQueryChange,
                                        onUnitFilterFloorChange = postRoomViewModel::onUnitFilterFloorChange,
                                        onToggleUnitSelection = postRoomViewModel::toggleUnitSelection,
                                        onSelectAllUnits = postRoomViewModel::selectAllUnits,
                                        onClearUnitSelection = postRoomViewModel::clearUnitSelection,
                                        onBulkUpdateUnits = postRoomViewModel::bulkUpdateUnits,
                                        onDeleteSelectedUnits = postRoomViewModel::deleteSelectedUnits,
                                        onUnitImagesSelected = postRoomViewModel::onUnitImagesSelected,
                                        onOpenEditUnitModal = postRoomViewModel::onOpenEditUnitModal,
                                        onUpdateIndividualUnit = postRoomViewModel::onUpdateIndividualUnit,
                                        onCloseEditUnitModal = postRoomViewModel::onCloseEditUnitModal,
                                        onAddSingleCustomUnit = postRoomViewModel::onAddSingleCustomUnit,
                                        onDeleteUnitAt = postRoomViewModel::onDeleteUnitAt,
                                        onLocationModeChange = postRoomViewModel::onLocationModeChange,
                                        onManualAddressChange = postRoomViewModel::onManualAddressChange,
                                        onLatitudeChange = postRoomViewModel::onLatitudeChange,
                                        onLongitudeChange = postRoomViewModel::onLongitudeChange,
                                        onTitleChange = postRoomViewModel::onTitleChange,
                                        onDescriptionChange = postRoomViewModel::onDescriptionChange,
                                        onPriceChange = postRoomViewModel::onPriceChange,
                                        onPropertyTypeChange = postRoomViewModel::onPropertyTypeChange,
                                        onRoomsChange = postRoomViewModel::onRoomsChange,
                                        onBathroomsChange = postRoomViewModel::onBathroomsChange,
                                        onAreaChange = postRoomViewModel::onAreaChange,
                                        onMaxGuestsChange = postRoomViewModel::onMaxGuestsChange,
                                        onToggleAmenity = postRoomViewModel::onToggleAmenity,
                                        onRulesChange = postRoomViewModel::onRulesChange,
                                        onContactPhoneChange = postRoomViewModel::onContactPhoneChange,
                                        onContactEmailChange = postRoomViewModel::onContactEmailChange,
                                        onLocationSelected = postRoomViewModel::onLocationSelected,
                                        onClearLocation = postRoomViewModel::onClearLocation,
                                        onImagesSelected = postRoomViewModel::onImagesSelected,
                                        onRemoveImageAt = postRoomViewModel::onRemoveImageAt,
                                        onSetCoverImage = postRoomViewModel::onSetCoverImage,
                                        onChooseMode = postRoomViewModel::choosePostMode,
                                        onVideoSelected = postRoomViewModel::onVideoSelected,
                                        onContractSelected = postRoomViewModel::onContractSelected,
                                        onRemoveImages = postRoomViewModel::onRemoveImages,
                                        onRemoveVideo = postRoomViewModel::onRemoveVideo,
                                        onRemoveContract = postRoomViewModel::onRemoveContract,
                                        onCategorySelected = postRoomViewModel::onCategoryChange,
                                        onRegionSelected = postRoomViewModel::onRegionChange,
                                        onDistrictSelected = postRoomViewModel::onDistrictChange,
                                        onMtaaSelected = postRoomViewModel::onMtaaChange,
                                        onDistanceFromRoadChanged = postRoomViewModel::onDistanceFromRoadChange,
                                        onAdvanceMonthsSelected = postRoomViewModel::onAdvanceMonthsChange,
                                        onHasViewingFeeChanged = postRoomViewModel::onHasViewingFeeChange,
                                        onViewingFeeChanged = postRoomViewModel::onViewingFeeChange,
                                        onOwnerAuthorizedChanged = postRoomViewModel::onOwnerAuthorizedChange,
                                        onStepChanged = postRoomViewModel::onStepChange,
                                        onSingleRoomSharedToiletRatio = postRoomViewModel::onSingleRoomSharedToiletRatioChange,
                                        onSingleRoomElectricity = postRoomViewModel::onSingleRoomElectricityChange,
                                        onSingleRoomGateCurfew = postRoomViewModel::onSingleRoomGateCurfewChange,
                                        onSelfContainedIndependentLuku = postRoomViewModel::onSelfContainedIndependentLukuChange,
                                        onSelfContainedTilesAndGypsum = postRoomViewModel::onSelfContainedTilesAndGypsumChange,
                                        onSelfContainedWardrobe = postRoomViewModel::onSelfContainedWardrobeChange,
                                        onSelfContainedWaterBackup = postRoomViewModel::onSelfContainedWaterBackupChange,
                                        onSelfContainedIsFenced = postRoomViewModel::onSelfContainedIsFencedChange,
                                        onSelfContainedParking = postRoomViewModel::onSelfContainedParkingChange,
                                        onRoomSittingIndependentLuku = postRoomViewModel::onRoomSittingIndependentLukuChange,
                                        onRoomSittingSeparateKitchen = postRoomViewModel::onRoomSittingSeparateKitchenChange,
                                        onRoomSittingToiletsCount = postRoomViewModel::onRoomSittingToiletsCountChange,
                                        onRoomSittingIsFenced = postRoomViewModel::onRoomSittingIsFencedChange,
                                        onRoomSittingParking = postRoomViewModel::onRoomSittingParkingChange,
                                        onApartmentBedrooms = postRoomViewModel::onApartmentBedroomsChange,
                                        onApartmentBathrooms = postRoomViewModel::onApartmentBathroomsChange,
                                        onApartmentFurnishing = postRoomViewModel::onApartmentFurnishingChange,
                                        onHouseBedrooms = postRoomViewModel::onHouseBedroomsChange,
                                        onHouseMasterBedrooms = postRoomViewModel::onHouseMasterBedroomsChange,
                                        onHouseIsStandalone = postRoomViewModel::onHouseIsStandaloneChange,
                                        onHouseServantQuarter = postRoomViewModel::onHouseServantQuarterChange,
                                        onHouseParkingCapacity = postRoomViewModel::onHouseParkingCapacityChange,
                                        onHouseIndependentLuku = postRoomViewModel::onHouseIndependentLukuChange,
                                        onOfficeSpaceType = postRoomViewModel::onOfficeSpaceTypeChange,
                                        onOfficeElectricityPhase = postRoomViewModel::onOfficeElectricityPhaseChange,
                                        onOfficeFacesMainRoad = postRoomViewModel::onOfficeFacesMainRoadChange,
                                        onOfficePrivateToilet = postRoomViewModel::onOfficePrivateToiletChange,
                                        onOfficePriceIncludesTax = postRoomViewModel::onOfficePriceIncludesTaxChange,
                                        onSaveDraft = {
                                            postRoomViewModel.saveDraft(
                                                context = platformContext,
                                                strings = strings,
                                                onSuccess = {
                                                    scope.launch { viewModel.loadRooms(force = true) }
                                                },
                                                onError = { error ->
                                                    println("PostRoom SaveDraft Error: $error")
                                                }
                                            )
                                        },
                                        onSubmit = {
                                            postRoomViewModel.submit(
                                                context = platformContext,
                                                strings = strings,
                                                onSuccess = {
                                                    // Nothing needed here now, UI shows success
                                                },
                                                onError = { error ->
                                                    println("PostRoom Error: $error")
                                                }
                                            )
                                        },
                                        onRetryUpload = {
                                            postRoomViewModel.retryPendingUploads(
                                                context = platformContext,
                                                strings = strings,
                                                onSuccess = {
                                                    // UI shows success dialog
                                                },
                                                onError = { error ->
                                                    println("PostRoom Retry Error: $error")
                                                }
                                            )
                                        },
                                        onSuccessDismissed = {
                                            // Refresh map rooms in background and navigate directly to ROOMIFY MAP
                                            scope.launch {
                                                viewModel.loadRooms(force = true)
                                            }
                                            postRoomViewModel.reset()
                                            currentRoute = "map"
                                        },
                                        onErrorDismissed = postRoomViewModel::dismissError,
                                        onBack = {
                                            navigateBack()
                                        }
                                    )
                                }
                                "profile" -> {
                                    val authedUser = user
                                    ProfileScreen(
                                        user = authedUser,
                                        onBack = { navigateBack() },
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onProfileImageUpdated = { newImageUrl ->
                                            val current = (authState as? AuthState.Authenticated)?.user ?: authedUser
                                            authManager.updateCurrentUser(current.copy(profileImage = newImageUrl))
                                        },
                                        onUserRefreshed = { freshUser ->
                                            authManager.updateCurrentUser(freshUser)
                                        },
                                        onUpdateUser = { updatedUser ->
                                            scope.launch {
                                                try {
                                                    val response = RoomifyApi.updateUserProfile(updatedUser)
                                                    if (response.success && response.data != null) {
                                                        authManager.updateCurrentUser(response.data)
                                                    } else {
                                                        authManager.updateCurrentUser(updatedUser)
                                                    }
                                                } catch (e: Exception) {
                                                    println("App: Profile update failed: ${e.message}")
                                                }
                                            }
                                        }
                                    )
                                }
                                "tenant", "messages", "bookings", "saved" -> {
                                    val initialSec = when (activeRoute) {
                                        "bookings" -> "bookings"
                                        "saved" -> "saved"
                                        "messages" -> "messages"
                                        else -> "dashboard"
                                    }
                                    TenantScreen(
                                        user = user,
                                        initialSection = initialSec,
                                        bookings = tenantBookings,
                                        allRooms = viewModel.rooms,
                                        recentlyViewed = recentlyViewedRooms,
                                        savedRooms = tenantFavorites,
                                        conversations = tenantConversations,
                                        isRefreshing = viewModel.isLoading,
                                        onExploreRooms = {
                                            navigateTo("map")
                                        },
                                        onViewProperty = { room ->
                                            viewProperty(room)
                                        },
                                        onConversationClick = { conv ->
                                            previousRoute = activeRoute
                                            activeConversation = conv
                                            currentRoute = "chat"
                                        },
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onProfileImageUpdated = { newImageUrl ->
                                            val current = (authState as? AuthState.Authenticated)?.user ?: user
                                            authManager.updateCurrentUser(current.copy(profileImage = newImageUrl))
                                        },
                                        onUserRefreshed = { freshUser ->
                                            authManager.updateCurrentUser(freshUser)
                                        },
                                        onUpdateUser = { updatedUser ->
                                            scope.launch {
                                                try {
                                                    val response = RoomifyApi.updateUserProfile(updatedUser)
                                                    if (response.success && response.data != null) {
                                                        authManager.updateCurrentUser(response.data)
                                                    } else {
                                                        authManager.updateCurrentUser(updatedUser)
                                                    }
                                                } catch (e: Exception) {
                                                    println("App: Profile update failed: ${e.message}")
                                                }
                                            }
                                        },
                                        onNavigate = { route -> navigateTo(route) }
                                    )
                                }
                                "seller_dashboard" -> {
                                    FurnitureSellerDashboardScreen(
                                        user = user,
                                        allFurniture = furnitureList,
                                        allShops = shopList,
                                        onBack = { currentRoute = "map" },
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onNavigate = { route -> navigateTo(route) },
                                        onViewFurniture = { item ->
                                            pendingFurniture = item
                                            currentRoute = "furniture_detail"
                                        },
                                        onViewShop = { shop ->
                                            pendingShop = shop
                                            currentRoute = "shop_detail"
                                        },
                                        onMarketplaceDataUpdated = { updatedFurn, updatedShops ->
                                            furnitureList = updatedFurn
                                            shopList = updatedShops
                                        }
                                    )
                                }
                                "fundi_dashboard" -> {
                                    FundiDashboardScreen(
                                        user = user,
                                        allFurniture = furnitureList,
                                        allShops = shopList,
                                        conversations = ownerConversations,
                                        initialSection = fundiInitialSection,
                                        serviceRequestViewModel = serviceRequestViewModel,
                                        onBack = { currentRoute = "map" },
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onNavigate = { route -> navigateTo(route) },
                                        onViewService = { item ->
                                            previousRoute = "fundi_dashboard"
                                            pendingFurniture = item
                                            currentRoute = "furniture_detail"
                                        },
                                        onViewProfile = { shop ->
                                            previousRoute = "fundi_dashboard"
                                            pendingShop = shop
                                            currentRoute = "shop_detail"
                                        },
                                        onOpenChat = { conv ->
                                            previousRoute = "fundi_dashboard"
                                            activeConversation = conv
                                            currentRoute = "chat"
                                        },
                                        onRefreshConversations = { loadOwnerConversations() },
                                        onMarketplaceDataUpdated = { updatedFurn, updatedShops ->
                                            furnitureList = updatedFurn
                                            shopList = updatedShops
                                        }
                                    )
                                }
                                "admindashboard" -> {
                                    AdminDashboardScreen(
                                        user = user,
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onNavigate = { route -> navigateTo(route) },
                                        onBack = { currentRoute = "map" }
                                    )
                                }
                                else -> {
                                    AppMapContainer(
                                        viewModel = viewModel,
                                        authState = authState,
                                        routingDestination = routingDestination,
                                        onLogout = {
                                            scope.launch {
                                                authManager.logout()
                                                currentRoute = "map"
                                            }
                                        },
                                        onClearRoute = { routingDestination = null },
                                        onViewProperty = ::viewProperty,
                                        onNavigate = ::navigateTo
                                    )
                                }
                            }
                        }

                    authState is AuthState.Error -> {
                        // Show error state with login/register
                        if (activeRoute == "register" || activeRoute == "market_register" || activeRoute.startsWith("register:")) {
                            val context = if (activeRoute == "register") AuthContext.ROOMS else AuthContext.MARKET
                            val initialRole = when (activeRoute) {
                                "register:furniture_seller" -> "furniture_seller"
                                "register:fundi" -> "fundi"
                                else -> null
                            }
                            RegisterScreen(
                                authState = authState,
                                context = context,
                                initialRole = initialRole,
                                onRegister = { request ->
                                    scope.launch { authManager.register(request) }
                                },
                                onGoogleRegister = { request ->
                                    scope.launch { authManager.googleRegister(request) }
                                },
                                onGoogleLogin = { idToken, preferredRole ->
                                    scope.launch { authManager.googleLogin(idToken, preferredRole) }
                                },
                                onDismissGoogleRoleSelection = {
                                    authManager.dismissGoogleRoleSelection()
                                },
                                onLoginClick = { currentRoute = "login" },
                                onBack = {
                                    currentRoute = if (context == AuthContext.MARKET) "furniture_dashboard" else "login"
                                }
                            )
                        } else {
                            LoginScreen(
                                authState = authState,
                                onLogin = { email, password ->
                                    println("App: 🔐 Login called for $email")
                                    scope.launch { authManager.login(email, password) }
                                },
                                onPhoneOtpLogin = { phone, code ->
                                    println("App: 📱 Phone OTP login called for $phone")
                                    scope.launch { authManager.loginWithPhoneOtp(phone, code) }
                                },
                                onGoogleLogin = { idToken ->
                                    println("App: 🔐 Google login called")
                                    scope.launch { authManager.googleLogin(idToken) }
                                },
                                onGoogleRegister = { request ->
                                    scope.launch { authManager.googleRegister(request) }
                                },
                                onDismissGoogleRoleSelection = {
                                    authManager.dismissGoogleRoleSelection()
                                },
                                onRegisterClick = {
                                    println("App: 📝 Navigate to Register")
                                    currentRoute = if (previousRoute == "furniture_dashboard" || previousRoute == "market_map" || previousRoute == "market_register") "market_register" else "register"
                                },
                                onBack = {
                                    println("App: ⬅️ Back from Login")
                                    pendingRoom = null
                                    postLoginDestination = null
                                    currentRoute = "map"
                                },
                                onGuestLogin = {
                                    println("App: 🎭 Guest login -> Navigate to main map as guest")
                                    currentRoute = "map"
                                },
                                onForgotPassword = {
                                    println("App: 🔑 Forgot password")
                                }
                            )
                        }
                    }

                    else -> {
                        // Logged-out state
                        when {
                            activeRoute == "register" || activeRoute == "market_register" || activeRoute.startsWith("register:") -> {
                                val context = if (activeRoute == "register") AuthContext.ROOMS else AuthContext.MARKET
                                val initialRole = when (activeRoute) {
                                    "register:furniture_seller" -> "furniture_seller"
                                    "register:fundi" -> "fundi"
                                    else -> null
                                }
                                RegisterScreen(
                                    authState = authState,
                                    context = context,
                                    initialRole = initialRole,
                                    onRegister = { request ->
                                        scope.launch { authManager.register(request) }
                                    },
                                    onGoogleRegister = { request ->
                                        scope.launch { authManager.googleRegister(request) }
                                    },
                                    onGoogleLogin = { idToken, preferredRole ->
                                        scope.launch { authManager.googleLogin(idToken, preferredRole) }
                                    },
                                    onDismissGoogleRoleSelection = {
                                        authManager.dismissGoogleRoleSelection()
                                    },
                                    onLoginClick = { currentRoute = "login" },
                                    onBack = {
                                        currentRoute = if (context == AuthContext.MARKET) "furniture_dashboard" else "map"
                                    }
                                )
                            }
                            activeRoute == "login" -> {
                            LoginScreen(
                                authState = authState,
                                onLogin = { email, password ->
                                    println("App: 🔐 Login called for $email")
                                    scope.launch { authManager.login(email, password) }
                                },
                                onPhoneOtpLogin = { phone, code ->
                                    println("App: 📱 Phone OTP login called for $phone")
                                    scope.launch { authManager.loginWithPhoneOtp(phone, code) }
                                },
                                onGoogleLogin = { idToken ->
                                    println("App: 🔐 Google login called")
                                    scope.launch { authManager.googleLogin(idToken) }
                                },
                                onGoogleRegister = { request ->
                                    scope.launch { authManager.googleRegister(request) }
                                },
                                onDismissGoogleRoleSelection = {
                                    authManager.dismissGoogleRoleSelection()
                                },
                                    onRegisterClick = {
                                        println("App: 📝 Navigate to Register")
                                        currentRoute = if (previousRoute == "furniture_dashboard" || previousRoute == "market_map" || previousRoute == "market_register") "market_register" else "register"
                                    },
                                    onBack = {
                                        println("App: ⬅️ Back from Login")
                                        pendingRoom = null
                                        postLoginDestination = null
                                        currentRoute = "map"
                                    },
                                    onGuestLogin = {
                                        println("App: 🎭 Guest login -> Navigate to main map as guest")
                                        currentRoute = "map"
                                    },
                                    onForgotPassword = {
                                        println("App: 🔑 Forgot password")
                                    }
                                )
                            }
                            activeRoute == "discovery" -> {
                                currentRoute = "map"
                            }
                            else -> {
                                // Public map
                                AppMapContainer(
                                    viewModel = viewModel,
                                    authState = authState,
                                    routingDestination = routingDestination,
                                    onLogout = {
                                        scope.launch {
                                            authManager.logout()
                                            currentRoute = "map"
                                        }
                                    },
                                    onClearRoute = { routingDestination = null },
                                    onViewProperty = ::viewProperty,
                                    onNavigate = ::navigateTo
                                )
                            }
                        }
                    }
                }
                
                if (showFurnitureDialog) {
                    val canPost = (authState as? AuthState.Authenticated)?.user?.canManageMarketplace() == true
                    org.com.ui.components.FantasticBubble(
                        isVisible = showFurnitureDialog,
                        canPostFurniture = canPost,
                        onSearchFurniture = {
                            showFurnitureDialog = false
                            currentRoute = "furniture_dashboard"
                        },
                        onPostFurniture = {
                            showFurnitureDialog = false
                            val authUser = (authState as? AuthState.Authenticated)?.user
                            navigateTo(if (authUser?.isFundi() == true) "fundi_dashboard" else "seller_dashboard")
                        }
                    )
                }

                pendingRequestFundi?.let { targetFundi ->
                    ServiceRequestModal(
                        targetFundi = targetFundi,
                        initialCategory = targetFundi.category.ifBlank { "Plumber" },
                        defaultAddress = defaultClientAddress,
                        defaultLat = defaultClientLat,
                        defaultLng = defaultClientLng,
                        quickRequestMode = false,
                        isSubmitting = serviceRequestState.isSubmitting,
                        onDismiss = { pendingRequestFundi = null },
                        onSubmit = { payload ->
                            serviceRequestViewModel.submitRequest(payload) {
                                pendingRequestFundi = null
                                navigateTo("my_service_requests")
                            }
                        }
                    )
                }

                routeSecurityWarning?.let { warningMsg ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .zIndex(55f),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF7F1D1D),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Icon(
                                Icons.Default.Lock,
                                contentDescription = null,
                                tint = Color(0xFFFCA5A5),
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = warningMsg,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            TextButton(onClick = { routeSecurityWarning = null }) {
                                Text("Dismiss", color = Color(0xFFFEE2E2), fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                sessionExpiredMessage?.let { expiredMsg ->
                    Surface(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(horizontal = 16.dp, vertical = 12.dp)
                            .zIndex(50f),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFF1E293B),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = expiredMsg,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            TextButton(
                                onClick = {
                                    authManager.clearSessionExpiredMessage()
                                    currentRoute = "login"
                                }
                            ) {
                                Text("Sign In", color = Color(0xFF93C5FD), fontWeight = FontWeight.Bold)
                            }
                            TextButton(onClick = { authManager.clearSessionExpiredMessage() }) {
                                Text("Dismiss", color = Color(0xFFCBD5E1))
                            }
                        }
                    }
                }
                // WhatsApp-style floating heads-up banner for incoming messages & alerts
                RoomifyNotificationBanner(
                    alert = activeHeadsUpAlert,
                    onOpen = { alert ->
                        activeHeadsUpAlert = null
                        val conv = alert.conversation
                        if (conv != null) {
                            previousRoute = currentRoute
                            activeConversation = conv
                            currentRoute = "chat"
                        } else {
                            alert.notificationId?.let { notifId ->
                                scope.launch {
                                    try { RoomifyApi.markNotificationAsRead(notifId) } catch (_: Exception) {}
                                }
                            }
                            val user = (authState as? AuthState.Authenticated)?.user
                            currentRoute = when {
                                user?.isOwner() == true -> "ownerdashboard"
                                user?.isDalali() == true -> "dalalidashboard"
                                user?.isFundi() == true -> "fundi_dashboard"
                                user?.isFurnitureSeller() == true -> "seller_dashboard"
                                user?.isAdmin() == true || user?.isSuperAdmin() == true -> "admindashboard"
                                else -> "tenant"
                            }
                        }
                    },
                    onDismiss = { activeHeadsUpAlert = null },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .zIndex(120f)
                )
                }
            }
        }
    }
}


@Composable
fun RoomifyMapDrawerShell(
    user: User?,
    currentRoute: String,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    onSearch: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Boolean,
    onMyLocationClick: (() -> Unit)? = null,
    content: @Composable (onOpenDrawer: () -> Unit) -> Unit
) {
    val isMapRoute = currentRoute == "map"

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val maxWidthDp = this.maxWidth
        val isCompactScreen = maxWidthDp < 840.dp
        var isDrawerOpen by remember { mutableStateOf(false) }

        LaunchedEffect(currentRoute, isCompactScreen) {
            if (!isMapRoute || !isCompactScreen) {
                isDrawerOpen = false
            }
        }

        org.com.ui.components.PlatformBackHandler(enabled = isCompactScreen && isDrawerOpen) {
            isDrawerOpen = false
        }

        if (!isCompactScreen && isMapRoute) {
            Row(modifier = Modifier.fillMaxSize()) {
                Surface(
                    modifier = Modifier
                        .width(360.dp)
                        .fillMaxHeight(),
                    shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    color = Color.White,
                    shadowElevation = 6.dp
                ) {
                    org.com.ui.components.RoomifySidebar(
                        user = user,
                        onNavigate = onNavigate,
                        onLogout = onLogout,
                        onSearch = onSearch,
                        onClose = {},
                        onMyLocationClick = onMyLocationClick,
                        showCloseButton = false
                    )
                }
                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    content {}
                }
            }
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                content { isDrawerOpen = true }

                AnimatedVisibility(
                    visible = isMapRoute && isDrawerOpen,
                    enter = fadeIn() + slideInHorizontally(initialOffsetX = { -it }),
                    exit = fadeOut() + slideOutHorizontally(targetOffsetX = { -it }),
                    modifier = Modifier.fillMaxSize().zIndex(40f)
                ) {
                    val safeDrawerWidth = if (maxWidthDp.value.isFinite() && maxWidthDp > 0.dp) {
                        (maxWidthDp * 0.82f).coerceIn(240.dp, 320.dp)
                    } else {
                        300.dp
                    }
                    val drawerInteractionSource = remember { androidx.compose.foundation.interaction.MutableInteractionSource() }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.5f))
                            .clickable { isDrawerOpen = false }
                    ) {
                        Surface(
                            modifier = Modifier
                                .widthIn(max = 320.dp)
                                .width(safeDrawerWidth)
                                .fillMaxHeight()
                                .align(Alignment.CenterStart)
                                .clickable(
                                    interactionSource = drawerInteractionSource,
                                    indication = null
                                ) {},
                            color = Color.White,
                            shadowElevation = 16.dp
                        ) {
                            org.com.ui.components.RoomifySidebar(
                                user = user,
                                onNavigate = { route ->
                                    isDrawerOpen = false
                                    onNavigate(route)
                                },
                                onLogout = {
                                    isDrawerOpen = false
                                    onLogout()
                                },
                                onSearch = onSearch,
                                onClose = { isDrawerOpen = false },
                                onMyLocationClick = {
                                    isDrawerOpen = false
                                    onMyLocationClick?.invoke()
                                },
                                showCloseButton = true
                            )
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun AppMapContainer(
    viewModel: MapViewModel,
    authState: AuthState,
    routingDestination: Room?,
    onLogout: () -> Unit,
    onClearRoute: () -> Unit,
    onViewProperty: (Room) -> Unit,
    onNavigate: (String) -> Unit
) {
    val user = (authState as? AuthState.Authenticated)?.user
    val platformName = getPlatform().name
    val isWasmWeb = platformName.contains("Wasm", ignoreCase = true)
    val strings = LocalRoomifyStrings.current
    val feedbackKey = viewModel.filterFeedbackKey
    val feedbackArea = viewModel.filterFeedbackArea

    LaunchedEffect(feedbackKey) {
        if (feedbackKey != null) {
            if (isWasmWeb) {
                val message = when (feedbackKey) {
                    is MapViewModel.FilterFeedback.NoMatches -> {
                        if (!feedbackArea.isNullOrBlank()) strings.noMatchingPropertiesIn(feedbackArea!!)
                        else strings.noMatchingProperties
                    }
                    is MapViewModel.FilterFeedback.InvalidCoordinates -> strings.invalidCoordinatesWarning
                }
                showNativeWebMapToast(message)
            }
            delay(4000)
            viewModel.clearFeedback()
        }
    }

    @Composable
    fun RenderMapContent(onMenuClick: () -> Unit) {
        if (isWasmWeb) {
            // Pure headless bridge to native Google Maps JS — zero Compose UI nodes / overlays rendered on Web
            MapContent(
                rooms = viewModel.filteredRooms,
                allRooms = viewModel.rooms,
                selectedRoom = viewModel.selectedRoom,
                authState = authState,
                routingDestination = routingDestination,
                currentStatusFilter = viewModel.filterStatus ?: "ALL",
                shouldFitBounds = viewModel.shouldFitBounds,
                viewedRoomIds = viewModel.viewedRoomIds,
                savedRoomIds = viewModel.savedRoomIds,
                onStatusFilterChange = { viewModel.filterStatus = if (it == "ALL") null else it },
                onFiltersChange = { type, area, price, status ->
                    viewModel.setFilters(type, area, price, status)
                },
                onFitBoundsHandled = { viewModel.clearFitBounds() },
                onClearRoute = onClearRoute,
                onMenuClick = onMenuClick,
                onRoomSelected = { room ->
                    viewModel.selectRoom(room)
                },
                onRoomCleared = {
                    viewModel.clearSelectedRoom()
                },
                onViewProperty = onViewProperty,
                onNavigate = onNavigate
            )
        } else {
            Box(modifier = Modifier.fillMaxSize()) {
                MapContent(
                    rooms = viewModel.filteredRooms,
                    allRooms = viewModel.rooms,
                    selectedRoom = viewModel.selectedRoom,
                    authState = authState,
                    routingDestination = routingDestination,
                    currentStatusFilter = viewModel.filterStatus ?: "ALL",
                    shouldFitBounds = viewModel.shouldFitBounds,
                    viewedRoomIds = viewModel.viewedRoomIds,
                    savedRoomIds = viewModel.savedRoomIds,
                    onStatusFilterChange = { viewModel.filterStatus = if (it == "ALL") null else it },
                    onFiltersChange = { type, area, price, status ->
                        viewModel.setFilters(type, area, price, status)
                    },
                    onFitBoundsHandled = { viewModel.clearFitBounds() },
                    onClearRoute = onClearRoute,
                    onMenuClick = onMenuClick,
                    onRoomSelected = { room ->
                        viewModel.selectRoom(room)
                    },
                    onRoomCleared = {
                        viewModel.clearSelectedRoom()
                    },
                    onViewProperty = onViewProperty,
                    onNavigate = onNavigate
                )

                if (feedbackKey != null) {
                    val message = when (feedbackKey) {
                        is MapViewModel.FilterFeedback.NoMatches -> {
                            if (!feedbackArea.isNullOrBlank()) strings.noMatchingPropertiesIn(feedbackArea!!)
                            else strings.noMatchingProperties
                        }
                        is MapViewModel.FilterFeedback.InvalidCoordinates -> strings.invalidCoordinatesWarning
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .statusBarsPadding()
                            .padding(top = 80.dp, start = 16.dp, end = 16.dp)
                            .zIndex(100f)
                            .background(Color(0xFF1A237E), RoundedCornerShape(12.dp))
                            .padding(horizontal = 16.dp, vertical = 10.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = message,
                                color = Color.White,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f, fill = false)
                            )
                            Spacer(Modifier.width(8.dp))
                            IconButton(
                                onClick = { viewModel.clearFeedback() },
                                modifier = Modifier.size(36.dp)
                            ) {
                                Icon(
                                    Icons.Default.Close,
                                    contentDescription = "Dismiss",
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (!isWasmWeb) {
        RoomifyMapDrawerShell(
            user = user,
            currentRoute = "map",
            onNavigate = onNavigate,
            onLogout = onLogout,
            onSearch = { type, area, price, status ->
                viewModel.setFilters(type, area, price, status)
            },
            onMyLocationClick = {
                org.com.ui.MapLocationTrigger.requestNearMe()
            }
        ) { onOpenDrawer ->
            RenderMapContent(onMenuClick = onOpenDrawer)
        }
    } else {
        RenderMapContent(onMenuClick = {})
    }
}
