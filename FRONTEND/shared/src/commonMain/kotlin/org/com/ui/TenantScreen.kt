package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Assignment
import androidx.compose.material.icons.automirrored.filled.ListAlt
import androidx.compose.material.icons.automirrored.filled.Logout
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.com.model.Booking
import org.com.model.Conversation
import org.com.model.Room
import org.com.model.User
import org.com.ui.components.SeasonalPromoBanner
import org.com.ui.components.rememberActiveSeasonalCampaign
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val PrimaryColor = Color(0xFF142170)
private val PrimaryLight = Color(0xFF1A237E)
private val SuccessColor = Color(0xFF10B981)
private val AccentAmber = Color(0xFFF59E0B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TenantScreen(
    user: User,
    initialSection: String = "dashboard",
    bookings: List<Booking> = emptyList(),
    allRooms: List<Room> = emptyList(),
    recentlyViewed: List<Room> = emptyList(),
    savedRooms: List<Room> = emptyList(),
    conversations: List<Conversation> = emptyList(),
    isRefreshing: Boolean = false,
    onExploreRooms: () -> Unit,
    onViewProperty: (Room) -> Unit = {},
    onConversationClick: (Conversation) -> Unit = {},
    onLogout: () -> Unit = {},
    onUpdateUser: (User) -> Unit = {},
    onProfileImageUpdated: (String) -> Unit = {},
    onUserRefreshed: (User) -> Unit = {},
    onNavigate: (String) -> Unit = {}
) {
    var activeSection by remember(initialSection) { mutableStateOf(initialSection.lowercase()) }
    val scrollState = rememberScrollState()
    var isSidebarVisible by remember { mutableStateOf(true) }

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
                        // Header Logo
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
                                    Icon(Icons.Default.Close, "Close Menu", tint = Color.White)
                                }
                            }
                        }

                        Spacer(Modifier.height(28.dp))

                        // ACCOUNT SECTION
                        Text(
                            "ACCOUNT",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White.copy(alpha = 0.5f),
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TenantSidebarNavItem("Dashboard", Icons.Default.Dashboard, activeSection == "dashboard") {
                                activeSection = "dashboard"
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("My Bookings (${bookings.size})", Icons.AutoMirrored.Filled.ListAlt, activeSection == "bookings") {
                                activeSection = "bookings"
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Saved Places (${savedRooms.size})", Icons.Default.Favorite, activeSection == "saved") {
                                activeSection = "saved"
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Messages (${conversations.size})", Icons.Default.Email, activeSection == "messages") {
                                activeSection = "messages"
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Profile", Icons.Default.Person, activeSection == "profile") {
                                activeSection = "profile"
                                if (isMobile) mobileDrawerOpen = false
                            }
                        }

                        Spacer(Modifier.height(20.dp))

                        // PROPERTY DISCOVERY SECTION
                        Text(
                            "PROPERTY DISCOVERY",
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Black,
                            color = Color.White.copy(alpha = 0.5f),
                            letterSpacing = 1.sp,
                            modifier = Modifier.padding(start = 6.dp, bottom = 8.dp)
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            TenantSidebarNavItem("Explore Properties", Icons.Rounded.Explore, false) {
                                onExploreRooms()
                                if (isMobile) mobileDrawerOpen = false
                            }
                            TenantSidebarNavItem("Roomify Market", Icons.Default.Storefront, false) {
                                onNavigate("furniture_dashboard")
                                if (isMobile) mobileDrawerOpen = false
                            }
                        }
                    }

                    // Profile & Logout Footer
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                activeSection = "profile"
                                if (isMobile) mobileDrawerOpen = false
                            },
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

        // Main Outer Card Container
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

                // Main Content Pane
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .roomifyAmbientBackground()
                ) {
                    // TOP HEADER BAR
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
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (isMobile || !isSidebarVisible) {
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
                                    Spacer(Modifier.width(12.dp))
                                }
                                Column {
                                    when (activeSection) {
                                        "dashboard" -> {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Text(
                                                    "Karibu, ${user.name}!",
                                                    fontSize = if (isMobile) 16.sp else 18.sp,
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
                                                "Customer Panel Overview",
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryColor
                                            )
                                        }
                                        "bookings" -> {
                                            Text("My Bookings", fontSize = if (isMobile) 16.sp else 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                                            Text("Your property inquiries and active bookings", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                        }
                                        "saved" -> {
                                            Text("Saved Places", fontSize = if (isMobile) 16.sp else 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                                            Text("Your favourite saved properties", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                        }
                                        "messages" -> {
                                            Text("Messages", fontSize = if (isMobile) 16.sp else 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                                            Text("Your conversations with property owners and agents", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                        }
                                        "profile" -> {
                                            Text("Profile Settings", fontSize = if (isMobile) 16.sp else 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                                            Text("Manage your personal account and preferences", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                        }
                                        else -> {
                                            Text("Customer Panel", fontSize = 18.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                                        }
                                    }
                                }
                            }

                            Button(
                                onClick = onExploreRooms,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.wrapContentWidth()
                            ) {
                                Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isMobile) "Explore" else "Explore Properties",
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    // DYNAMIC RIGHT-HAND CONTENT AREA
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (activeSection) {
                            "dashboard" -> {
                                CustomerDashboardPane(
                                    user = user,
                                    bookings = bookings,
                                    allRooms = allRooms,
                                    recentlyViewed = recentlyViewed,
                                    savedRooms = savedRooms,
                                    conversations = conversations,
                                    isMobile = isMobile,
                                    scrollState = scrollState,
                                    onNavigateToSection = { activeSection = it },
                                    onExploreRooms = onExploreRooms,
                                    onNavigate = onNavigate,
                                    onViewProperty = onViewProperty
                                )
                            }
                            "bookings" -> {
                                CustomerBookingsPane(
                                    bookings = bookings,
                                    allRooms = allRooms,
                                    isMobile = isMobile,
                                    onExploreRooms = onExploreRooms,
                                    onViewProperty = onViewProperty
                                )
                            }
                            "saved" -> {
                                CustomerSavedPane(
                                    savedRooms = savedRooms,
                                    isMobile = isMobile,
                                    onExploreRooms = onExploreRooms,
                                    onViewProperty = onViewProperty
                                )
                            }
                            "messages" -> {
                                CustomerMessagesPane(
                                    conversations = conversations,
                                    isMobile = isMobile,
                                    onConversationClick = onConversationClick
                                )
                            }
                            "profile" -> {
                                ProfileScreen(
                                    user = user,
                                    onBack = { activeSection = "dashboard" },
                                    onLogout = onLogout,
                                    onUpdateUser = onUpdateUser,
                                    onProfileImageUpdated = onProfileImageUpdated,
                                    onUserRefreshed = onUserRefreshed,
                                    onNavigate = onNavigate
                                )
                            }
                            else -> {
                                CustomerDashboardPane(
                                    user = user,
                                    bookings = bookings,
                                    allRooms = allRooms,
                                    recentlyViewed = recentlyViewed,
                                    savedRooms = savedRooms,
                                    conversations = conversations,
                                    isMobile = isMobile,
                                    scrollState = scrollState,
                                    onNavigateToSection = { activeSection = it },
                                    onExploreRooms = onExploreRooms,
                                    onNavigate = onNavigate,
                                    onViewProperty = onViewProperty
                                )
                            }
                        }
                    }
                }
            }
        }

        // Mobile Drawer Overlay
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
}

@Composable
private fun CustomerDashboardPane(
    user: User,
    bookings: List<Booking>,
    allRooms: List<Room>,
    recentlyViewed: List<Room>,
    savedRooms: List<Room>,
    conversations: List<Conversation>,
    isMobile: Boolean,
    scrollState: androidx.compose.foundation.ScrollState,
    onNavigateToSection: (String) -> Unit,
    onExploreRooms: () -> Unit,
    onNavigate: (String) -> Unit,
    onViewProperty: (Room) -> Unit
) {
    val activePromo = rememberActiveSeasonalCampaign("TENANT_DASHBOARD")
    var promoDismissed by remember(activePromo?.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .widthIn(max = 1200.dp)
            .fillMaxWidth()
            .verticalScroll(scrollState)
            .padding(
                horizontal = if (isMobile) 16.dp else 24.dp,
                vertical = if (isMobile) 16.dp else 24.dp
            ),
        verticalArrangement = Arrangement.spacedBy(if (isMobile) 20.dp else 24.dp)
    ) {
        if (activePromo != null && !promoDismissed) {
            SeasonalPromoBanner(
                campaign = activePromo,
                compact = isMobile,
                dismissible = true,
                onDismiss = { promoDismissed = true },
                onActionClick = { campaign ->
                    val route = campaign.targetRoute
                    if (route.isNullOrBlank() || route.equals("map", ignoreCase = true)) {
                        onExploreRooms()
                    } else {
                        onNavigate(route)
                    }
                }
            )
        }

        // A. COMPACT SUMMARY METRICS
        val unreadMessagesCount = remember(conversations) {
            conversations.sumOf { it.unreadCount }
        }

        if (isMobile) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    TenantMetricCard(
                        title = "My Bookings",
                        value = "${bookings.size}",
                        subtitle = if (bookings.isNotEmpty()) "${bookings.size} Active & Past" else "No active bookings",
                        icon = Icons.AutoMirrored.Filled.ListAlt,
                        iconColor = PrimaryColor,
                        isMobile = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToSection("bookings") }
                    )
                    TenantMetricCard(
                        title = "Saved Places",
                        value = "${savedRooms.size}",
                        subtitle = if (savedRooms.isNotEmpty()) "${savedRooms.size} Saved Properties" else "No saved places",
                        icon = Icons.Default.Favorite,
                        iconColor = Color(0xFFE11D48),
                        isMobile = true,
                        modifier = Modifier.weight(1f),
                        onClick = { onNavigateToSection("saved") }
                    )
                }
                TenantMetricCard(
                    title = "Messages",
                    value = if (unreadMessagesCount > 0) "$unreadMessagesCount New" else "${conversations.size}",
                    subtitle = if (unreadMessagesCount > 0) "$unreadMessagesCount unread messages" else "${conversations.size} conversations",
                    icon = Icons.Default.Email,
                    iconColor = Color(0xFF0284C7),
                    isMobile = true,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onNavigateToSection("messages") }
                )
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                TenantMetricCard(
                    title = "My Bookings",
                    value = "${bookings.size}",
                    subtitle = if (bookings.isNotEmpty()) "${bookings.size} Active & Past" else "No active bookings",
                    icon = Icons.AutoMirrored.Filled.ListAlt,
                    iconColor = PrimaryColor,
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToSection("bookings") }
                )
                TenantMetricCard(
                    title = "Saved Places",
                    value = "${savedRooms.size}",
                    subtitle = if (savedRooms.isNotEmpty()) "${savedRooms.size} Saved Properties" else "No saved places",
                    icon = Icons.Default.Favorite,
                    iconColor = Color(0xFFE11D48),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToSection("saved") }
                )
                TenantMetricCard(
                    title = "Messages",
                    value = if (unreadMessagesCount > 0) "$unreadMessagesCount New" else "${conversations.size}",
                    subtitle = if (unreadMessagesCount > 0) "$unreadMessagesCount unread messages" else "${conversations.size} conversations",
                    icon = Icons.Default.Email,
                    iconColor = Color(0xFF0284C7),
                    modifier = Modifier.weight(1f),
                    onClick = { onNavigateToSection("messages") }
                )
            }
        }

        // B. MY BOOKINGS SECTION
        DashboardSectionWithAction(
            title = "My Bookings (${bookings.size})",
            actionLabel = if (bookings.isNotEmpty()) "View All" else null,
            onActionClick = { onNavigateToSection("bookings") }
        ) {
            if (bookings.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    bookings.take(5).forEach { booking ->
                        val room = allRooms.find { it.id == booking.roomId }
                        TenantBookingCardItem(
                            booking = booking,
                            room = room,
                            onClick = {
                                if (room != null) onViewProperty(room)
                                else onNavigateToSection("bookings")
                            }
                        )
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(PrimaryColor.copy(alpha = 0.08f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ListAlt, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
                            }
                            Column {
                                Text("No active bookings found", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                Text("Explore available properties and request a booking or viewing.", fontSize = 12.sp, color = Color(0xFF64748B))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = onExploreRooms,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Explore", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }

        // C. RECENTLY VIEWED PROPERTIES
        DashboardSectionWithAction(
            title = "Recently Viewed",
            actionLabel = if (recentlyViewed.isNotEmpty()) "Explore All" else null,
            onActionClick = onExploreRooms
        ) {
            if (recentlyViewed.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = PaddingValues(bottom = 8.dp)
                ) {
                    items(recentlyViewed) { room ->
                        TenantPropertyCard(room) { onViewProperty(room) }
                    }
                }
            } else {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    shadowElevation = 1.dp
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(46.dp)
                                    .background(PrimaryColor.copy(alpha = 0.08f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.History, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
                            }
                            Column {
                                Text("No recently viewed properties", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                Text("Properties you view while browsing will appear here for quick access.", fontSize = 12.sp, color = Color(0xFF64748B))
                            }
                        }
                        Spacer(Modifier.width(12.dp))
                        Button(
                            onClick = onExploreRooms,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Explore", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CustomerBookingsPane(
    bookings: List<Booking>,
    allRooms: List<Room>,
    isMobile: Boolean,
    onExploreRooms: () -> Unit,
    onViewProperty: (Room) -> Unit
) {
    if (bookings.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    color = PrimaryColor.copy(alpha = 0.08f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.Assignment, null, tint = PrimaryColor, modifier = Modifier.size(40.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("No bookings yet", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your property inquiries and booking requests will appear here.",
                    fontSize = 14.sp,
                    color = Color(0xFF64748B),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
                Spacer(Modifier.height(24.dp))
                Button(
                    onClick = onExploreRooms,
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                ) {
                    Icon(Icons.Rounded.Explore, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Explore Properties", fontWeight = FontWeight.Bold)
                }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isMobile) 16.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            items(bookings) { booking ->
                val room = allRooms.find { it.id == booking.roomId }
                TenantBookingCardItem(
                    booking = booking,
                    room = room,
                    onClick = {
                        if (room != null) onViewProperty(room)
                    }
                )
            }
        }
    }
}

@Composable
private fun CustomerSavedPane(
    savedRooms: List<Room>,
    isMobile: Boolean,
    onExploreRooms: () -> Unit,
    onViewProperty: (Room) -> Unit
) {
    if (savedRooms.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    color = Color.Red.copy(alpha = 0.08f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Favorite, null, tint = Color.Red, modifier = Modifier.size(40.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("No favourite properties yet", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Tap the heart icon on any property to add it to your saved places for quick access.",
                    fontSize = 14.sp,
                    color = Color(0xFF64748B),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    } else {
        LazyVerticalGrid(
            columns = GridCells.Adaptive(minSize = 280.dp),
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isMobile) 16.dp else 24.dp),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            items(savedRooms) { room ->
                SavedPropertyCard(room) { onViewProperty(room) }
            }
        }
    }
}

@Composable
private fun SavedPropertyCard(
    room: Room,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column {
            Box {
                KamelImage(
                    resource = { asyncPainterResource(room.firstImageUrl ?: "") },
                    contentDescription = null,
                    modifier = Modifier.fillMaxWidth().height(160.dp),
                    contentScale = ContentScale.Crop,
                    onLoading = { _: Float ->
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp, color = PrimaryColor)
                        }
                    },
                    onFailure = {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Error, null, tint = Color.LightGray, modifier = Modifier.size(24.dp))
                        }
                    }
                )

                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(10.dp),
                    color = Color.White,
                    shape = CircleShape,
                    shadowElevation = 3.dp
                ) {
                    Icon(
                        Icons.Default.Favorite,
                        null,
                        tint = Color.Red,
                        modifier = Modifier.padding(6.dp).size(18.dp)
                    )
                }

                Surface(
                    modifier = Modifier.align(Alignment.BottomStart).padding(10.dp),
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        room.effectiveCategory,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Column(Modifier.padding(14.dp)) {
                Text(
                    room.title ?: room.effectiveCategory,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 4.dp)) {
                    Icon(Icons.Default.LocationOn, null, tint = Color.Gray, modifier = Modifier.size(13.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(
                        room.displayLocation,
                        fontSize = 12.sp,
                        color = Color.Gray,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        room.formattedPrice,
                        fontSize = 15.sp,
                        color = PrimaryColor,
                        fontWeight = FontWeight.Black
                    )

                    Text(
                        "View Details →",
                        fontSize = 12.sp,
                        color = PrimaryColor,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun CustomerMessagesPane(
    conversations: List<Conversation>,
    isMobile: Boolean,
    onConversationClick: (Conversation) -> Unit
) {
    if (conversations.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize().padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    modifier = Modifier.size(80.dp),
                    shape = CircleShape,
                    color = PrimaryColor.copy(alpha = 0.08f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Email, null, tint = PrimaryColor, modifier = Modifier.size(40.dp))
                    }
                }
                Spacer(Modifier.height(20.dp))
                Text("No messages yet", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Spacer(Modifier.height(8.dp))
                Text(
                    "Your conversations with property owners and agents will appear here.",
                    fontSize = 14.sp,
                    color = Color(0xFF64748B),
                    textAlign = androidx.compose.ui.text.style.TextAlign.Center
                )
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(if (isMobile) 16.dp else 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(conversations) { conversation ->
                Card(
                    onClick = { onConversationClick(conversation) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(PrimaryColor.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = conversation.otherPartyName.take(1).uppercase(),
                                color = PrimaryColor,
                                fontWeight = FontWeight.Black,
                                fontSize = 18.sp
                            )
                        }

                        Spacer(Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = conversation.otherPartyName,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 15.sp,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = conversation.lastMessageTime,
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B)
                                )
                            }

                            Spacer(Modifier.height(3.dp))

                            Text(
                                "Regarding: ${conversation.roomTitle}",
                                fontSize = 12.sp,
                                color = PrimaryColor,
                                fontWeight = FontWeight.ExtraBold
                            )

                            Spacer(Modifier.height(2.dp))

                            Text(
                                text = conversation.lastMessage,
                                fontSize = 13.sp,
                                color = if (conversation.unreadCount > 0) Color(0xFF0F172A) else Color(0xFF64748B),
                                fontWeight = if (conversation.unreadCount > 0) FontWeight.Bold else FontWeight.Normal,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (conversation.unreadCount > 0) {
                            Spacer(Modifier.width(8.dp))
                            Surface(
                                color = PrimaryColor,
                                shape = CircleShape,
                                modifier = Modifier.size(22.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = conversation.unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold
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
private fun TenantMetricCard(
    title: String,
    value: String,
    subtitle: String,
    icon: ImageVector,
    iconColor: Color,
    isMobile: Boolean = false,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Surface(
        modifier = modifier
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(if (isMobile) 12.dp else 16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .background(iconColor.copy(alpha = 0.12f), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = title, tint = iconColor, modifier = Modifier.size(18.dp))
                }
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = Color(0xFF94A3B8),
                    modifier = Modifier.size(18.dp)
                )
            }
            Text(value, fontSize = if (isMobile) 20.sp else 22.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
            Column {
                Text(title, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                Text(
                    subtitle,
                    fontSize = 11.sp,
                    color = Color(0xFF64748B),
                    maxLines = 2,
                    softWrap = true,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun TenantBookingCardItem(
    booking: Booking,
    room: Room?,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .pointerHoverIcon(PointerIcon.Hand)
            .clickable(onClick = onClick),
        color = Color.White,
        shape = RoundedCornerShape(18.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                KamelImage(
                    resource = { asyncPainterResource(room?.firstImageUrl ?: "") },
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop,
                    onLoading = { _: Float ->
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            CircularProgressIndicator(modifier = Modifier.size(14.dp), strokeWidth = 2.dp, color = PrimaryColor)
                        }
                    },
                    onFailure = {
                        Box(Modifier.fillMaxSize().background(Color(0xFFF5F5F5)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.HomeWork, null, tint = Color.LightGray, modifier = Modifier.size(20.dp))
                        }
                    }
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = booking.roomTitle ?: room?.title ?: "Property Booking",
                    fontSize = 14.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(top = 4.dp)
                ) {
                    val statusText = booking.status.ifBlank { "PENDING" }
                    val (statusBg, statusFg) = when (statusText.uppercase()) {
                        "ACCEPTED", "APPROVED", "CONFIRMED" -> Color(0xFFECFDF5) to Color(0xFF059669)
                        "PENDING" -> Color(0xFFFFFBEB) to Color(0xFFD97706)
                        else -> Color(0xFFFEF2F2) to Color(0xFFDC2626)
                    }
                    Surface(
                        color = statusBg,
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = statusText.uppercase(),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = statusFg,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (room != null) {
                        Text(
                            text = room.formattedPrice,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryColor
                        )
                    }
                }

                val rawDate = booking.startDate.ifBlank { booking.bookingDate ?: booking.createdAt ?: "" }
                val formattedDate = org.com.util.formatBookingDate(rawDate)
                Text(
                    text = "Date: $formattedDate",
                    fontSize = 11.sp,
                    color = Color(0xFF64748B),
                    modifier = Modifier.padding(top = 2.dp)
                )
            }

            Spacer(Modifier.width(8.dp))

            Icon(
                Icons.AutoMirrored.Filled.ArrowForward,
                contentDescription = "View",
                tint = Color(0xFF94A3B8),
                modifier = Modifier.size(18.dp)
            )
        }
    }
}

@Composable
private fun TenantPropertyCard(
    room: Room,
    onClick: () -> Unit
) {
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
                            Icon(Icons.Default.Error, null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                        }
                    }
                )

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
                Text(room.title ?: room.effectiveCategory, fontSize = 14.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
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
                        room.formattedPrice,
                        fontSize = 13.5.sp,
                        color = PrimaryColor,
                        fontWeight = FontWeight.Black
                    )
                    Surface(
                        color = Color(0xFFECFDF5),
                        shape = RoundedCornerShape(4.dp)
                    ) {
                        Text(
                            room.status.ifBlank { "AVAILABLE" },
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF059669)
                        )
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
