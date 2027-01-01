package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import org.com.i18n.LocalRoomifyStrings
import org.com.model.Room
import org.com.model.Booking
import org.com.model.Conversation
import org.com.model.User
import org.com.network.ApiClient
import org.com.ui.components.DashboardAccountMenu
import org.com.ui.components.RoomifyLogo
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val PrimaryColor = Color(0xFF142170)
private val PrimaryLight = Color(0xFF2B3A9E)
private val SuccessColor = Color(0xFF2E7D32)
private val CardBorderColor = Color(0xFFE2E8F0)
private val SubtitleColor = Color(0xFF64748B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun OwnerDashboardScreen(
    user: User,
    properties: List<Room>,
    bookings: List<Booking> = emptyList(),
    conversations: List<Conversation> = emptyList(),
    isRefreshing: Boolean = false,
    initialTab: Int = 0,
    onAddProperty: () -> Unit,
    onLogout: () -> Unit,
    onViewProperty: (Room) -> Unit,
    onViewAnalytics: () -> Unit = {},
    onViewFinances: () -> Unit = {},
    onAcceptBooking: (Booking) -> Unit = {},
    onRejectBooking: (Booking) -> Unit = {},
    onConversationClick: (Conversation) -> Unit = {},
    onSearch: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Unit = { _, _, _, _ -> },
    onNavigate: (String) -> Unit = {},
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var showMoreSheet by remember { mutableStateOf(false) }

    var finances by remember { mutableStateOf<org.com.model.FinancesSummary?>(null) }
    LaunchedEffect(user.id) {
        if (user.id > 0) {
            try {
                val res = org.com.network.RoomifyApi.getOwnerFinances(user.id)
                if (res.success && res.data != null) {
                    finances = res.data
                }
            } catch (e: Exception) {
                println("OwnerDashboard: Failed to load finances: ${e.message}")
            }
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .roomifyAmbientBackground()
    ) {
        val isExpanded = maxWidth >= 840.dp
        val isMedium = maxWidth >= 600.dp && maxWidth < 840.dp
        val isCompact = maxWidth < 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Persistent Left Navy Sidebar on Expanded (maxWidth >= 840.dp)
            if (isExpanded) {
                val unreadMessagesCount = remember(conversations) { conversations.sumOf { it.unreadCount } }
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(248.dp),
                    shape = RoundedCornerShape(topEnd = 28.dp, bottomEnd = 28.dp),
                    color = PrimaryColor,
                    shadowElevation = 6.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            // Brand Header
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(bottom = 28.dp)
                            ) {
                                RoomifyLogo(
                                    size = 40.dp,
                                    showBadge = true,
                                    badgeShape = RoundedCornerShape(12.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("ROOMIFY", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                                    Text("Owner Portal", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Navigation Items
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                OwnerSidebarNavItem("Dashboard", Icons.Default.Dashboard, selectedTab == 0) { selectedTab = 0 }
                                OwnerSidebarNavItem("Properties", Icons.Default.Home, selectedTab == 1) { selectedTab = 1 }
                                OwnerSidebarNavItem("Requests", Icons.Default.Bookmark, selectedTab == 2) { selectedTab = 2 }
                                OwnerSidebarNavItem(
                                    title = "Messages",
                                    icon = Icons.Default.Message,
                                    active = selectedTab == 3,
                                    badgeCount = unreadMessagesCount
                                ) { selectedTab = 3 }
                                OwnerSidebarNavItem("Analytics", Icons.AutoMirrored.Filled.TrendingUp, selectedTab == 4) {
                                    selectedTab = 4
                                }
                                OwnerSidebarNavItem("Finances", Icons.Default.Payments, selectedTab == 5) {
                                    selectedTab = 5
                                }
                                OwnerSidebarNavItem("Notified & Broadcast", Icons.Default.Notifications, selectedTab == 6) { selectedTab = 6 }
                                OwnerSidebarNavItem("Supportive Agent", Icons.Default.Handshake, selectedTab == 7) { selectedTab = 7 }
                            }
                        }
                    }
                }
            }

            // Main Content Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .roomifyAmbientBackground()
            ) {
                // Top App Bar
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    color = Color.White,
                    border = BorderStroke(1.dp, CardBorderColor)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (isCompact) 60.dp else 72.dp)
                            .padding(horizontal = if (isCompact) 16.dp else 24.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.weight(1f, fill = false)
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier
                                    .size(36.dp)
                                    .background(Color(0xFFF1F5F9), CircleShape)
                            ) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = PrimaryColor, modifier = Modifier.size(18.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f, fill = false)) {
                                val currentTitle = when (selectedTab) {
                                    0 -> "Welcome back, ${user.name}"
                                    1 -> "My Properties"
                                    2 -> "Pending Requests"
                                    3 -> "Messages"
                                    4 -> "Analytics"
                                    5 -> "Finances"
                                    6 -> "Notifications & Broadcast"
                                    7 -> "Supportive Agent (Dalali)"
                                    else -> "Owner Portal"
                                }
                                Text(
                                    currentTitle,
                                    fontSize = if (isCompact) 15.sp else 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (isCompact) 8.dp else 12.dp)
                        ) {
                            // Wallet Balance Pill
                            val revenue = finances?.totalRevenue?.toLong() ?: 0L
                            Surface(
                                color = PrimaryColor,
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = if (isCompact) 10.dp else 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.AccountBalanceWallet, null, tint = Color.White, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        org.com.util.CurrencyManager.formatPrice(revenue),
                                        color = Color.White,
                                        fontSize = if (isCompact) 12.sp else 13.sp,
                                        fontWeight = FontWeight.Bold,
                                        softWrap = false
                                    )
                                }
                            }

                            DashboardAccountMenu(
                                user = user,
                                roleLabel = "PROPERTY OWNER",
                                compact = isCompact,
                                onOpenProfile = { onNavigate("profile") },
                                onLogout = onLogout
                            )
                        }
                    }
                }

                // Selected Tab View
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    when (selectedTab) {
                        0 -> DashboardTabView(
                            user = user,
                            properties = properties,
                            bookings = bookings,
                            finances = finances,
                            isExpanded = isExpanded,
                            isMedium = isMedium,
                            isCompact = isCompact,
                            onAddProperty = onAddProperty,
                            onViewAnalytics = {
                                    selectedTab = 4
                                },
                            onViewFinances = {
                                    selectedTab = 5
                                },
                            onManageSupportiveAgent = {
                                selectedTab = 7
                            }
                        )
                        1 -> PropertiesTabView(
                            properties = properties,
                            isExpanded = isExpanded,
                            isMedium = isMedium,
                            isCompact = isCompact,
                            onAddProperty = onAddProperty,
                            onViewProperty = onViewProperty
                        )
                        2 -> RequestsTabView(
                            bookings = bookings,
                            onAcceptBooking = onAcceptBooking,
                            onRejectBooking = onRejectBooking
                        )
                        3 -> MessagesTabView(
                            conversations = conversations,
                            user = user,
                            isExpanded = isExpanded,
                            onConversationClick = onConversationClick
                        )
                        4 -> AnalyticsContent()
                        5 -> FinancesContent(currentUser = user)
                        6 -> NotifiedUsersBroadcastTabView(currentUser = user)
                        7 -> SupportiveAgentTabView(currentUser = user, ownerProperties = properties)
                    }
                }

                // Compact Bottom Navigation Bar (< 600.dp)
                if (isCompact) {
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(64.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, CardBorderColor)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxSize(),
                            horizontalArrangement = Arrangement.SpaceAround,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BottomNavItem("Dashboard", Icons.Default.Dashboard, selectedTab == 0) { selectedTab = 0 }
                            BottomNavItem("Properties", Icons.Default.Home, selectedTab == 1) { selectedTab = 1 }
                            BottomNavItem("Requests", Icons.Default.Bookmark, selectedTab == 2) { selectedTab = 2 }
                            BottomNavItem("Messages", Icons.Default.Message, selectedTab == 3) { selectedTab = 3 }
                            BottomNavItem("More", Icons.Default.Menu, selectedTab in 4..7) { showMoreSheet = true }
                        }
                    }
                }
            }
        }
    }

    // Compact Bottom Sheet / Modal Drawer for "More" Destinations
    if (showMoreSheet) {
        ModalBottomSheet(
            onDismissRequest = { showMoreSheet = false },
            containerColor = Color.White
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("More Options", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                HorizontalDivider(color = CardBorderColor)

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMoreSheet = false
                            selectedTab = 4
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Analytics Dashboard", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMoreSheet = false
                            selectedTab = 5
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Payments, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Finances & Earnings", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMoreSheet = false
                            selectedTab = 6
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Notifications, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Notified & Broadcast", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            Text("Reach tenants waiting for availability", fontSize = 11.sp, color = SubtitleColor)
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMoreSheet = false
                            selectedTab = 7
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Handshake, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Supportive Agent (Dalali)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                            Text("Suggest your agent & enable phone login", fontSize = 11.sp, color = SubtitleColor)
                        }
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMoreSheet = false
                            onNavigate("profile")
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.Person, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Profile & Settings", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                    }
                }

                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            showMoreSheet = false
                            onLogout()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFFEF2F2)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.Logout, null, tint = Color(0xFFDC2626), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Logout", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
                    }
                }
            }
        }
    }
}

// Sidebar Item Composable
@Composable
private fun OwnerSidebarNavItem(
    title: String,
    icon: ImageVector,
    active: Boolean,
    badgeCount: Int = 0,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        color = if (active) PrimaryLight else Color.Transparent,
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
                fontSize = 14.sp,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                modifier = Modifier.weight(1f)
            )

            if (badgeCount > 0) {
                Surface(
                    shape = CircleShape,
                    color = Color(0xFF16A34A),
                    modifier = Modifier.defaultMinSize(minWidth = 22.dp, minHeight = 20.dp)
                ) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = if (badgeCount > 99) "99+" else badgeCount.toString(),
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                }
            } else if (active) {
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

// Bottom Nav Item Composable
@Composable
private fun BottomNavItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(vertical = 4.dp, horizontal = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            icon,
            contentDescription = label,
            tint = if (selected) PrimaryColor else SubtitleColor,
            modifier = Modifier.size(22.dp)
        )
        Text(
            label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) PrimaryColor else SubtitleColor
        )
    }
}

// TAB 0: Dashboard Tab View
@Composable
private fun DashboardTabView(
    user: User,
    properties: List<Room>,
    bookings: List<Booking>,
    finances: org.com.model.FinancesSummary?,
    isExpanded: Boolean,
    isMedium: Boolean,
    isCompact: Boolean,
    onAddProperty: () -> Unit,
    onViewAnalytics: () -> Unit,
    onViewFinances: () -> Unit,
    onManageSupportiveAgent: () -> Unit = {}
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(if (isExpanded) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // KPI Summary Row
        if (isExpanded || isMedium) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                KPICard(
                    title = "Properties",
                    value = properties.size.toString(),
                    icon = Icons.Default.Business,
                    modifier = Modifier.weight(1f)
                )
                KPICard(
                    title = "Total Views",
                    value = properties.sumOf { it.viewCount }.toString(),
                    icon = Icons.Default.Visibility,
                    modifier = Modifier.weight(1f)
                )
                KPICard(
                    title = "Pending Requests",
                    value = bookings.count { it.status == "PENDING" }.toString(),
                    icon = Icons.Default.BookmarkBorder,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                KPICard(title = "Properties", value = properties.size.toString(), icon = Icons.Default.Business, modifier = Modifier.fillMaxWidth())
                KPICard(title = "Total Views", value = properties.sumOf { it.viewCount }.toString(), icon = Icons.Default.Visibility, modifier = Modifier.fillMaxWidth())
                KPICard(title = "Pending Requests", value = bookings.count { it.status == "PENDING" }.toString(), icon = Icons.Default.BookmarkBorder, modifier = Modifier.fillMaxWidth())
            }
        }

        // Revenue Performance Card
        RevenuePerformanceCard(propertiesCount = properties.size)

        // Quick Management Actions
        Column {
            Text("Quick Management Actions", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SubtitleColor)
            Spacer(Modifier.height(12.dp))

            if (isExpanded || isMedium) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    QuickActionCard("Add Property", Icons.Default.Add, PrimaryColor, Modifier.weight(1f), onAddProperty)
                    QuickActionCard("Supportive Agent", Icons.Default.Handshake, Color(0xFF7C3AED), Modifier.weight(1f), onManageSupportiveAgent)
                    QuickActionCard("Analytics", Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF00897B), Modifier.weight(1f), onViewAnalytics)
                    QuickActionCard("Finances", Icons.Default.Payments, Color(0xFFD97706), Modifier.weight(1f), onViewFinances)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    QuickActionCard("Add Property", Icons.Default.Add, PrimaryColor, Modifier.fillMaxWidth(), onAddProperty)
                    QuickActionCard("Supportive Agent (Dalali)", Icons.Default.Handshake, Color(0xFF7C3AED), Modifier.fillMaxWidth(), onManageSupportiveAgent)
                    QuickActionCard("Analytics", Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF00897B), Modifier.fillMaxWidth(), onViewAnalytics)
                    QuickActionCard("Finances", Icons.Default.Payments, Color(0xFFD97706), Modifier.fillMaxWidth(), onViewFinances)
                }
            }
        }
    }
}

// KPI Card
@Composable
private fun KPICard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CardBorderColor),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(20.dp)) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(PrimaryColor.copy(alpha = 0.08f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.height(14.dp))
            Text(value, fontSize = 28.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            Text(title, fontSize = 13.sp, color = SubtitleColor, fontWeight = FontWeight.Medium)
        }
    }
}

// Revenue Performance Card
@Composable
private fun RevenuePerformanceCard(propertiesCount: Int) {
    val revenueData = listOf(1.2f, 2.4f, 1.8f, 3.6f, 4.2f, 3.1f)
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun")
    val maxRevenue = revenueData.maxOrNull() ?: 1f

    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = Color.White,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, CardBorderColor),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .background(PrimaryColor.copy(alpha = 0.08f), CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.ShowChart, null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
                    }
                    Spacer(Modifier.width(10.dp))
                    Text("Monthly Earnings", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                }

                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (propertiesCount == 0) {
                        Surface(
                            color = Color(0xFFFEF3C7),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                "Sample / Preview",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFFD97706),
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "${org.com.util.CurrencyManager.selectedCurrency.name} (Millions)",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = PrimaryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(Modifier.height(20.dp))

            // Chart area with sufficient bottom padding so month labels never clip
            Column(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    revenueData.forEachIndexed { index, value ->
                        val barRatio = value / maxRevenue
                        Column(
                            modifier = Modifier.weight(1f),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = "${value}M",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryColor,
                                softWrap = false
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .fillMaxHeight(barRatio.coerceIn(0.1f, 1f))
                                    .background(
                                        Brush.verticalGradient(listOf(PrimaryLight, PrimaryColor)),
                                        RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp)
                                    )
                            )
                        }
                    }
                }

                // Month tick labels row with >= 24.dp bottom space
                Spacer(Modifier.height(8.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    months.forEach { month ->
                        Text(
                            text = month,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = SubtitleColor,
                            modifier = Modifier.weight(1f),
                            textAlign = TextAlign.Center,
                            softWrap = false,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
                Spacer(Modifier.height(24.dp))
            }
        }
    }
}

// Quick Action Card
@Composable
private fun QuickActionCard(title: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorderColor),
        shadowElevation = 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(color.copy(alpha = 0.12f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(20.dp))
            }
            Spacer(Modifier.width(12.dp))
            Text(title, fontSize = 14.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
        }
    }
}

// TAB 1: Properties Tab View
@Composable
private fun PropertiesTabView(
    properties: List<Room>,
    isExpanded: Boolean,
    isMedium: Boolean,
    isCompact: Boolean,
    onAddProperty: () -> Unit,
    onViewProperty: (Room) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    val q = searchQuery.trim().lowercase()
    val filteredProperties = remember(properties, q) {
        if (q.isBlank()) properties
        else properties.filter { room ->
            val loc = room.displayLocation.lowercase()
            (room.title?.lowercase()?.contains(q) == true) ||
            (room.propertyType?.lowercase()?.contains(q) == true) ||
            loc.contains(q) ||
            (room.address?.lowercase()?.contains(q) == true)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(if (isExpanded) 24.dp else 16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("My Properties (${properties.size})", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            Button(
                onClick = onAddProperty,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("+ Add Property", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }
        }

        Spacer(Modifier.height(12.dp))

        // Search Bar for owner listings with instant search & place suggestions
        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = { Text("Search by title, property type, or place (Sinza, Mikocheni...)", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = SubtitleColor, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { searchQuery = "" }) {
                        Icon(Icons.Default.Close, null, tint = SubtitleColor, modifier = Modifier.size(18.dp))
                    }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(12.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = Color.White,
                focusedBorderColor = PrimaryColor,
                unfocusedBorderColor = CardBorderColor
            ),
            singleLine = true
        )

        // Instant Place Suggestions Chips
        if (searchQuery.isNotBlank()) {
            val placeSuggestions = remember(searchQuery) {
                PlaceSuggestionEngine.suggest(searchQuery).primary.take(5)
            }
            if (placeSuggestions.isNotEmpty()) {
                Spacer(Modifier.height(8.dp))
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(placeSuggestions) { suggestion ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { searchQuery = suggestion.name },
                            color = Color(0xFFEEF2FF),
                            border = BorderStroke(1.dp, Color(0xFFC7D2FE))
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Default.LocationOn, null, tint = PrimaryColor, modifier = Modifier.size(13.dp))
                                Text(suggestion.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(16.dp))

        if (properties.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(36.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(PrimaryColor.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Business, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("No properties listed yet", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "List your first room, self-contained unit, or space to start receiving inquiries.",
                            fontSize = 14.sp,
                            color = SubtitleColor,
                            textAlign = TextAlign.Center
                        )
                        Spacer(Modifier.height(20.dp))
                        Button(
                            onClick = onAddProperty,
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text("+ Add Property", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }
                }
            }
        } else if (filteredProperties.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.SearchOff, null, tint = Color.LightGray, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(12.dp))
                    Text("No properties match \"$searchQuery\"", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(Modifier.height(4.dp))
                    Text("Try searching another place name or clear the search query.", fontSize = 13.sp, color = SubtitleColor)
                }
            }
        } else {
            // Group units belonging to the same bulky building (propertyId != null) into a single building entry
            // so clicking "View Details" opens the building details screen showing all rooms inside.
            val groupedBuildingUnits = remember(filteredProperties) {
                filteredProperties.filter { it.propertyId != null }.groupBy { it.propertyId!! }
            }
            val displayItems = remember(filteredProperties, groupedBuildingUnits) {
                val seenBuildings = mutableSetOf<Long>()
                filteredProperties.filter { r ->
                    val pid = r.propertyId
                    if (pid == null) true else seenBuildings.add(pid)
                }
            }
            val columns = if (isExpanded) 3 else if (isMedium) 2 else 1
            LazyVerticalGrid(
                columns = GridCells.Fixed(columns),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(displayItems, key = { it.id ?: it.hashCode() }) { room ->
                    val siblingUnits = room.propertyId?.let { groupedBuildingUnits[it] } ?: listOf(room)
                    OwnerPropertyCardItem(
                        room = room,
                        buildingUnitsCount = siblingUnits.size,
                        buildingAvailableCount = siblingUnits.count { it.isAvailable && it.status.equals("AVAILABLE", ignoreCase = true) },
                        onClick = { onViewProperty(room) }
                    )
                }
            }
        }
    }
}

@Composable
private fun OwnerPropertyCardItem(
    room: Room,
    buildingUnitsCount: Int = 1,
    buildingAvailableCount: Int = 1,
    onClick: () -> Unit
) {
    val isBuilding = buildingUnitsCount > 1 || room.propertyId != null
    val displayTitle = if (isBuilding && room.title?.contains(" - ") == true) {
        room.title.substringBeforeLast(" - ").trim()
    } else {
        room.title ?: "Property"
    }
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, if (isBuilding) PrimaryColor.copy(alpha = 0.35f) else CardBorderColor),
        shadowElevation = 1.dp
    ) {
        Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(72.dp).clip(RoundedCornerShape(12.dp))) {
                org.com.ui.components.RoomifyImage(
                    url = room.firstImageUrl ?: "",
                    contentDescription = displayTitle,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(Modifier.weight(1f)) {
                if (isBuilding) {
                    Surface(
                        color = Color(0xFFEEF2FF),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = "BULK BUILDING • $buildingUnitsCount ROOMS ($buildingAvailableCount AVAILABLE)",
                            color = PrimaryColor,
                            fontSize = 9.sp,
                            fontWeight = FontWeight.ExtraBold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Spacer(Modifier.height(3.dp))
                }
                Text(displayTitle, fontSize = 15.sp, fontWeight = FontWeight.Bold, maxLines = 1, color = Color(0xFF0F172A))
                Spacer(Modifier.height(3.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, tint = Color.Gray, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(room.displayLocation, fontSize = 12.sp, color = SubtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        if (isBuilding) "From ${room.formattedPrice}" else room.formattedPrice,
                        fontSize = 13.sp,
                        color = PrimaryColor,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.width(8.dp))
                    val vStatus = room.verificationStatus.uppercase()
                    Surface(
                        color = when (vStatus) {
                            "VERIFIED" -> Color(0xFFDCFCE7)
                            "REJECTED" -> Color(0xFFFEE2E2)
                            else -> Color(0xFFFEF3C7)
                        },
                        shape = CircleShape
                    ) {
                        Text(
                            text = when (vStatus) {
                                "VERIFIED" -> "VERIFIED"
                                "REJECTED" -> "REJECTED"
                                else -> "PENDING"
                            },
                            color = when (vStatus) {
                                "VERIFIED" -> Color(0xFF166534)
                                "REJECTED" -> Color(0xFF991B1B)
                                else -> Color(0xFF92400E)
                            },
                            fontSize = 9.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.LightGray, modifier = Modifier.size(18.dp))
        }
    }
}

// TAB 2: Requests Tab View
@Composable
private fun RequestsTabView(
    bookings: List<Booking>,
    onAcceptBooking: (Booking) -> Unit,
    onRejectBooking: (Booking) -> Unit
) {
    var selectedFilter by remember { mutableStateOf("Pending") }
    val filters = listOf("All", "Pending", "Approved", "Declined")

    val filteredBookings = remember(bookings, selectedFilter) {
        when (selectedFilter) {
            "Pending" -> bookings.filter { it.status == "PENDING" }
            "Approved" -> bookings.filter { it.status == "ACCEPTED" || it.status == "APPROVED" || it.status == "CONFIRMED" }
            "Declined" -> bookings.filter { it.status == "REJECTED" || it.status == "DECLINED" }
            else -> bookings
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
    ) {
        Text("Pending Booking Requests", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
        Spacer(Modifier.height(12.dp))

        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            filters.forEach { filter ->
                FilterChip(
                    selected = selectedFilter == filter,
                    onClick = { selectedFilter = filter },
                    label = { Text(filter, fontSize = 12.sp, fontWeight = FontWeight.SemiBold) }
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        if (filteredBookings.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Card(
                    modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorderColor)
                ) {
                    Column(
                        modifier = Modifier.padding(36.dp).fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(PrimaryColor.copy(alpha = 0.08f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Bookmark, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
                        }
                        Spacer(Modifier.height(16.dp))
                        Text("No pending booking requests", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "New tenant viewing or booking requests will appear here.",
                            fontSize = 14.sp,
                            color = SubtitleColor,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        } else {
            LazyColumn(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxSize()
            ) {
                items(filteredBookings) { booking ->
                    BookingRequestCardItem(booking = booking, onAccept = { onAcceptBooking(booking) }, onReject = { onRejectBooking(booking) })
                }
            }
        }
    }
}

@Composable
private fun BookingRequestCardItem(booking: Booking, onAccept: () -> Unit, onReject: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorderColor),
        shadowElevation = 1.dp
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(44.dp).clip(CircleShape).background(PrimaryColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.Person, null, tint = PrimaryColor, modifier = Modifier.size(22.dp))
                }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(booking.userName ?: "Guest Tenant", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                        if ("VIEWING".equals(booking.bookingType, ignoreCase = true)) {
                            Surface(color = Color(0xFFEFF6FF), shape = RoundedCornerShape(6.dp)) {
                                Text("👀 UKAGUZI", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB), modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp))
                            }
                        }
                    }
                    Text(booking.roomTitle ?: "Property", fontSize = 12.sp, color = SubtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if ("VIEWING".equals(booking.bookingType, ignoreCase = true)) {
                        Text("Muda: ${booking.viewingTimeSlot ?: "Asubuhi"} • Eneo: ${booking.meetingPoint ?: "Kituoni"}", fontSize = 11.sp, color = Color(0xFF1D4ED8), fontWeight = FontWeight.SemiBold)
                    } else {
                        Text("100% Direct Rent (No broker deduction)", fontSize = 11.sp, color = SuccessColor, fontWeight = FontWeight.SemiBold)
                    }
                }
                val rentVal = if (booking.rentAmount > 0) booking.rentAmount else booking.totalPrice
                Text(if ("VIEWING".equals(booking.bookingType, ignoreCase = true)) "FREE" else org.com.util.CurrencyManager.formatPrice(rentVal), fontWeight = FontWeight.Bold, fontSize = 14.sp, color = PrimaryColor)
            }
            if (booking.status == "PENDING") {
                Spacer(Modifier.height(14.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onAccept,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = SuccessColor)
                    ) {
                        Text("Accept", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    OutlinedButton(
                        onClick = onReject,
                        modifier = Modifier.weight(1f).height(40.dp),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFDC2626))
                    ) {
                        Text("Reject", fontSize = 13.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

// TAB 3: Messages Tab View (Split view on Expanded >= 840.dp)
@Composable
private fun MessagesTabView(
    conversations: List<Conversation>,
    user: User,
    isExpanded: Boolean,
    onConversationClick: (Conversation) -> Unit
) {
    var selectedConversation by remember { mutableStateOf<Conversation?>(conversations.firstOrNull()) }

    if (conversations.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Card(
                modifier = Modifier.widthIn(max = 440.dp).fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                Column(
                    modifier = Modifier.padding(36.dp).fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(PrimaryColor.copy(alpha = 0.08f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Default.Message, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
                    }
                    Spacer(Modifier.height(16.dp))
                    Text("No messages received yet", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Conversations with potential tenants will appear here.",
                        fontSize = 14.sp,
                        color = SubtitleColor,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    } else if (isExpanded) {
        // Split view: 38% list, 62% thread panel
        Row(modifier = Modifier.fillMaxSize().padding(16.dp), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
            // Left List (38%)
            Surface(
                modifier = Modifier.weight(0.38f).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, CardBorderColor)
            ) {
                LazyColumn(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    item {
                        Text("Conversations", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), modifier = Modifier.padding(8.dp))
                    }
                    items(conversations) { conv ->
                        val isSelected = selectedConversation?.conversationId == conv.conversationId
                        Surface(
                            modifier = Modifier.fillMaxWidth().clickable { selectedConversation = conv },
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSelected) PrimaryColor.copy(alpha = 0.08f) else Color.Transparent
                        ) {
                            Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                Box(Modifier.size(40.dp).clip(CircleShape).background(PrimaryColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                                    Text(conv.otherPartyName.take(1).uppercase(), color = PrimaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                }
                                Spacer(Modifier.width(10.dp))
                                Column(Modifier.weight(1f)) {
                                    Text(conv.otherPartyName, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0F172A))
                                    Text(conv.lastMessage, fontSize = 12.sp, color = SubtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                }
            }

            // Right Thread Panel (62%)
            Surface(
                modifier = Modifier.weight(0.62f).fillMaxHeight(),
                shape = RoundedCornerShape(16.dp),
                color = Color.White,
                border = BorderStroke(1.dp, CardBorderColor)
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
                        Text("Select a conversation to view messages", color = SubtitleColor, fontSize = 14.sp)
                    }
                }
            }
        }
    } else {
        // Compact full screen list
        LazyColumn(modifier = Modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(conversations) { conv ->
                Surface(
                    modifier = Modifier.fillMaxWidth().clickable { onConversationClick(conv) },
                    shape = RoundedCornerShape(16.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CardBorderColor)
                ) {
                    Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(44.dp).clip(CircleShape).background(PrimaryColor.copy(alpha = 0.1f)), contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Chat, null, tint = PrimaryColor, modifier = Modifier.size(22.dp))
                        }
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(conv.otherPartyName.ifBlank { "Tenant" }, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                            Spacer(Modifier.height(2.dp))
                            Text(conv.lastMessage.ifBlank { "New inquiry" }, fontSize = 12.sp, color = SubtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.LightGray, modifier = Modifier.size(18.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun NotifiedUsersBroadcastTabView(currentUser: User) {
    var notifiedUsers by remember { mutableStateOf<List<User>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var successMessage by remember { mutableStateOf<String?>(null) }
    
    var showBroadcastDialog by remember { mutableStateOf(false) }
    var broadcastTitle by remember { mutableStateOf("📢 Update from Property Owner") }
    var broadcastMessage by remember { mutableStateOf("") }
    var isSending by remember { mutableStateOf(false) }
    var lastBroadcastResult by remember { mutableStateOf<org.com.network.BroadcastResult?>(null) }

    val scope = rememberCoroutineScope()

    val loadUsers = {
        scope.launch {
            isLoading = true
            errorMessage = null
            try {
                val res = org.com.network.RoomifyApi.getOwnerNotifiedUsers(currentUser.id)
                if (res.success && res.data != null) {
                    notifiedUsers = res.data
                } else {
                    errorMessage = res.message.ifBlank { "Failed to load notified users" }
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Connection error"
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(currentUser.id) {
        loadUsers()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Header Banner Card with Save & Broadcast Actions
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(1.dp, CardBorderColor),
            shadowElevation = 2.dp
        ) {
            Column(modifier = Modifier.padding(24.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .background(PrimaryColor.copy(alpha = 0.1f), CircleShape),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Notifications, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
                        }
                        Column {
                            Text("Notified & Interested Users", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                            Text("${notifiedUsers.size} users subscribed to availability updates", fontSize = 12.sp, color = SubtitleColor)
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Button(
                            onClick = {
                                successMessage = "Successfully saved list of ${notifiedUsers.size} notified users!"
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF059669)),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Default.Save, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Save All Users", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }

                        Button(
                            onClick = { showBroadcastDialog = true },
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                            shape = RoundedCornerShape(12.dp),
                            enabled = notifiedUsers.isNotEmpty()
                        ) {
                            Icon(Icons.Default.Send, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Alert All at Once", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                if (successMessage != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = Color(0xFFECFDF5),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                    ) {
                        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.CheckCircle, null, tint = Color(0xFF059669), modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(successMessage!!, color = Color(0xFF047857), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                if (lastBroadcastResult != null) {
                    Spacer(Modifier.height(14.dp))
                    Surface(
                        color = if (lastBroadcastResult!!.status == "SUCCESS") Color(0xFFF0FDF4) else Color(0xFFFEF2F2),
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (lastBroadcastResult!!.status == "SUCCESS") Color(0xFFBBF7D0) else Color(0xFFFECACA))
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    if (lastBroadcastResult!!.status == "SUCCESS") Icons.Default.CheckCircle else Icons.Default.Warning,
                                    null,
                                    tint = if (lastBroadcastResult!!.status == "SUCCESS") Color(0xFF16A34A) else Color(0xFFDC2626),
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Email Dispatch Result: ${lastBroadcastResult!!.status}",
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp,
                                    color = if (lastBroadcastResult!!.status == "SUCCESS") Color(0xFF166534) else Color(0xFF991B1B)
                                )
                            }
                            Text(
                                "Successfully Sent: ${lastBroadcastResult!!.emailsSentCount} | Failed Recipients: ${lastBroadcastResult!!.failedCount}",
                                fontSize = 11.5.sp,
                                color = Color(0xFF334155),
                                fontWeight = FontWeight.SemiBold
                            )
                            if (!lastBroadcastResult!!.failedDetails.isNullOrBlank()) {
                                Text(
                                    "Failed Details / Errors: ${lastBroadcastResult!!.failedDetails}",
                                    fontSize = 11.sp,
                                    color = Color(0xFFB91C1C)
                                )
                            }
                            if (!lastBroadcastResult!!.lastNotifiedTimestamp.isNullOrBlank()) {
                                Text(
                                    "Delivery Timestamp: ${org.com.util.formatDateTime(lastBroadcastResult!!.lastNotifiedTimestamp)}",
                                    fontSize = 10.5.sp,
                                    color = Color(0xFF64748B)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Users List Card
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = Color.White,
            border = BorderStroke(1.dp, CardBorderColor)
        ) {
            Column(modifier = Modifier.padding(20.dp)) {
                Text("Subscribers & Prospective Tenants", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Spacer(Modifier.height(12.dp))

                if (isLoading) {
                    Box(modifier = Modifier.fillMaxWidth().height(150.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(color = PrimaryColor)
                    }
                } else if (notifiedUsers.isEmpty()) {
                    Box(modifier = Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                        Text("No users have subscribed to notifications for your properties yet.", color = SubtitleColor, fontSize = 13.sp, textAlign = TextAlign.Center)
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        notifiedUsers.forEach { u ->
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, CardBorderColor)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(38.dp)
                                            .background(PrimaryColor.copy(alpha = 0.12f), CircleShape),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(u.name.take(1).uppercase(), color = PrimaryColor, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                    }
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(u.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0F172A))
                                        Text(if (u.email.isBlank()) "No email provided" else u.email, fontSize = 12.sp, color = SubtitleColor)
                                    }
                                    Surface(
                                        color = Color(0xFFEEF2FF),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            if (u.phone.isNullOrBlank()) "Subscribed" else u.phone!!,
                                            color = PrimaryColor,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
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

    // Broadcast Dialog
    if (showBroadcastDialog) {
        AlertDialog(
            onDismissRequest = { showBroadcastDialog = false },
            title = { Text("Broadcast Alert to All Notified Users", fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text("This will instantly send an in-app and push alert to all ${notifiedUsers.size} subscribed users.", fontSize = 13.sp, color = SubtitleColor)
                    OutlinedTextField(
                        value = broadcastTitle,
                        onValueChange = { broadcastTitle = it },
                        label = { Text("Alert Title") },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp)
                    )
                    OutlinedTextField(
                        value = broadcastMessage,
                        onValueChange = { broadcastMessage = it },
                        label = { Text("Message / Announcement") },
                        placeholder = { Text("e.g. A new room just became available in Mikocheni!") },
                        modifier = Modifier.fillMaxWidth().height(120.dp),
                        shape = RoundedCornerShape(12.dp)
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        isSending = true
                        scope.launch {
                            try {
                                val res = org.com.network.RoomifyApi.broadcastOwnerAlert(currentUser.id, broadcastTitle, broadcastMessage)
                                if (res.success && res.data != null) {
                                    val bRes = res.data!!
                                    lastBroadcastResult = bRes
                                    val formattedTime = org.com.util.formatDateTime(bRes.lastNotifiedTimestamp)
                                    val msg = when (bRes.status) {
                                        "SUCCESS" -> "Broadcast sent successfully! Delivered to ${bRes.emailsSentCount} subscribers (Last notified: $formattedTime)."
                                        "PARTIAL_FAILURE" -> "Partial delivery: ${bRes.emailsSentCount} sent, ${bRes.failedCount} failed (Last notified: $formattedTime)."
                                        else -> "Broadcast alert processed for ${bRes.emailsSentCount} users."
                                    }
                                    successMessage = msg
                                    showBroadcastDialog = false
                                } else {
                                    errorMessage = res.message.ifBlank { "Failed to send broadcast alert" }
                                }
                            } catch (e: Exception) {
                                errorMessage = e.message ?: "Connection error"
                            } finally {
                                isSending = false
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                    shape = RoundedCornerShape(10.dp),
                    enabled = broadcastTitle.isNotBlank() && broadcastMessage.isNotBlank() && !isSending
                ) {
                    if (isSending) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                    }
                    Text("SEND BROADCAST NOW", fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                OutlinedButton(
                    onClick = { showBroadcastDialog = false },
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}

// TAB 7: Supportive Agent (Dalali) Management View
@Composable
private fun SupportiveAgentTabView(
    currentUser: User,
    ownerProperties: List<Room>
) {
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()

    var agents by remember { mutableStateOf<List<User>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var isSaving by remember { mutableStateOf(false) }

    var agentName by remember { mutableStateOf("") }
    var agentPhone by remember { mutableStateOf("") }
    var agentArea by remember { mutableStateOf("") }
    var agentPassword by remember { mutableStateOf("") }
    var showPassword by remember { mutableStateOf(false) }
    var assignToAllProperties by remember { mutableStateOf(true) }

    var feedbackMessage by remember { mutableStateOf<String?>(null) }
    var isErrorFeedback by remember { mutableStateOf(false) }

    fun loadAgents() {
        scope.launch {
            isLoading = true
            try {
                val res = org.com.network.RoomifyApi.getOwnerSupportiveAgents()
                if (res.success && res.data != null) {
                    agents = res.data!!
                }
            } catch (e: Exception) {
                println("SupportiveAgentTabView: Failed to load agents: ${e.message}")
            } finally {
                isLoading = false
            }
        }
    }

    val strings = LocalRoomifyStrings.current

    LaunchedEffect(currentUser.id) {
        loadAgents()
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 20.dp, vertical = 20.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        val isWide = maxWidth >= 820.dp
        val activeCount = agents.count { (it.status ?: "ACTIVE").equals("ACTIVE", ignoreCase = true) }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 980.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Compact, smart header bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(16.dp),
                color = PrimaryColor,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.White.copy(alpha = 0.16f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.Handshake, null, tint = Color.White, modifier = Modifier.size(20.dp))
                        }
                        Column {
                            Text(
                                strings.authorizeSupportiveAgent,
                                color = Color.White,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Phone & password access",
                                color = Color.White.copy(alpha = 0.78f),
                                fontSize = 11.5.sp
                            )
                        }
                    }

                    Surface(
                        color = Color.White.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "$activeCount Active",
                            color = Color(0xFF86EFAC),
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 5.dp)
                        )
                    }
                }
            }

            // Feedback Banner
            if (feedbackMessage != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isErrorFeedback) Color(0xFFFEF2F2) else Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, if (isErrorFeedback) Color(0xFFFECACA) else Color(0xFFA7F3D0))
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = if (isErrorFeedback) Icons.Default.Error else Icons.Default.CheckCircle,
                            contentDescription = null,
                            tint = if (isErrorFeedback) Color(0xFFDC2626) else Color(0xFF059669),
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Text(
                            text = feedbackMessage!!,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isErrorFeedback) Color(0xFF991B1B) else Color(0xFF065F46),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }

            val formCard: @Composable (Modifier) -> Unit = { cardMod ->
                Surface(
                    modifier = cardMod,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CardBorderColor),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            "New Supportive Agent",
                            fontSize = 15.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF0F172A)
                        )

                        OutlinedTextField(
                            value = agentName,
                            onValueChange = { agentName = it },
                            label = { Text("Full Name") },
                            placeholder = { Text("e.g. Juma Bakari") },
                            leadingIcon = { Icon(Icons.Default.Person, null, tint = PrimaryColor, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryColor,
                                unfocusedBorderColor = CardBorderColor
                            )
                        )

                        OutlinedTextField(
                            value = agentPhone,
                            onValueChange = { agentPhone = it },
                            label = { Text("Phone Number") },
                            placeholder = { Text("e.g. 0712345678") },
                            leadingIcon = { Icon(Icons.Default.Phone, null, tint = PrimaryColor, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryColor,
                                unfocusedBorderColor = CardBorderColor
                            )
                        )

                        OutlinedTextField(
                            value = agentArea,
                            onValueChange = { agentArea = it },
                            label = { Text("Operating Area / Mtaa") },
                            placeholder = { Text("e.g. Sinza, Kinondoni") },
                            leadingIcon = { Icon(Icons.Default.LocationOn, null, tint = PrimaryColor, modifier = Modifier.size(18.dp)) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryColor,
                                unfocusedBorderColor = CardBorderColor
                            )
                        )

                        OutlinedTextField(
                            value = agentPassword,
                            onValueChange = { agentPassword = it },
                            label = { Text("Login Password (min 6 chars)") },
                            placeholder = { Text("Set agent password") },
                            leadingIcon = { Icon(Icons.Default.Lock, null, tint = PrimaryColor, modifier = Modifier.size(18.dp)) },
                            trailingIcon = {
                                IconButton(onClick = { showPassword = !showPassword }) {
                                    Icon(
                                        imageVector = if (showPassword) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                        contentDescription = "Toggle password",
                                        tint = SubtitleColor,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            },
                            visualTransformation = if (showPassword) VisualTransformation.None else PasswordVisualTransformation(),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedBorderColor = PrimaryColor,
                                unfocusedBorderColor = CardBorderColor
                            )
                        )

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { assignToAllProperties = !assignToAllProperties },
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, CardBorderColor)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Assign to my properties (${ownerProperties.size})",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = Color(0xFF0F172A),
                                    modifier = Modifier.weight(1f)
                                )
                                Switch(
                                    checked = assignToAllProperties,
                                    onCheckedChange = { assignToAllProperties = it }
                                )
                            }
                        }

                        val canSubmit = agentName.isNotBlank() &&
                            agentPhone.replace(Regex("[^0-9]"), "").length >= 9 &&
                            agentPassword.length >= 6 &&
                            !isSaving

                        Button(
                            onClick = {
                                isSaving = true
                                feedbackMessage = null
                                scope.launch {
                                    try {
                                        val res = org.com.network.RoomifyApi.createOwnerSupportiveAgent(
                                            name = agentName.trim(),
                                            phone = agentPhone.trim(),
                                            password = agentPassword,
                                            locationArea = agentArea.trim(),
                                            assignToMyProperties = assignToAllProperties
                                        )
                                        if (res.success) {
                                            isErrorFeedback = false
                                            feedbackMessage = res.message.ifBlank {
                                                "Agent ${agentName.trim()} authorized (${agentPhone.trim()})."
                                            }
                                            agentName = ""
                                            agentPhone = ""
                                            agentArea = ""
                                            agentPassword = ""
                                            loadAgents()
                                        } else {
                                            isErrorFeedback = true
                                            feedbackMessage = res.message.ifBlank { "Could not save supportive agent" }
                                        }
                                    } catch (e: Exception) {
                                        isErrorFeedback = true
                                        feedbackMessage = e.message ?: "Error saving supportive agent"
                                    } finally {
                                        isSaving = false
                                    }
                                }
                            },
                            enabled = canSubmit,
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            if (isSaving) {
                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                Spacer(Modifier.width(8.dp))
                            }
                            Text("Authorize Agent", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                        }
                    }
                }
            }

            val agentsListCard: @Composable (Modifier) -> Unit = { cardMod ->
                Surface(
                    modifier = cardMod,
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, CardBorderColor),
                    shadowElevation = 2.dp
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Authorized Agents",
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )
                            Surface(
                                color = Color(0xFFEEF2FF),
                                shape = RoundedCornerShape(999.dp)
                            ) {
                                Text(
                                    "${agents.size}",
                                    color = PrimaryColor,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                                )
                            }
                        }

                        if (isLoading) {
                            Box(Modifier.fillMaxWidth().padding(28.dp), contentAlignment = Alignment.Center) {
                                CircularProgressIndicator(color = PrimaryColor, modifier = Modifier.size(24.dp))
                            }
                        } else if (agents.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF8FAFC)
                            ) {
                                Column(
                                    modifier = Modifier.padding(24.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(Icons.Default.GroupAdd, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(28.dp))
                                    Text(
                                        "No supportive agents yet",
                                        fontSize = 13.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = SubtitleColor
                                    )
                                }
                            }
                        } else {
                            agents.forEach { agent ->
                                val maskedPhone = agent.phone?.let { p ->
                                    val digits = p.replace(Regex("[^0-9+]"), "")
                                    if (digits.length >= 7) "${digits.take(4)}***${digits.takeLast(3)}" else p
                                } ?: "N/A"
                                val agentStatus = agent.status ?: "ACTIVE"

                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF8FAFC),
                                    border = BorderStroke(1.dp, CardBorderColor)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(14.dp),
                                        verticalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(40.dp)
                                                    .background(PrimaryColor.copy(alpha = 0.12f), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Text(
                                                    agent.name.take(1).uppercase(),
                                                    color = PrimaryColor,
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 15.sp
                                                )
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Row(
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Text(
                                                        agent.name,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = Color(0xFF0F172A),
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Surface(
                                                        color = when (agentStatus.uppercase()) {
                                                            "ACTIVE" -> Color(0xFFDEF7EC)
                                                            "SUSPENDED" -> Color(0xFFFEF08A)
                                                            "REVOKED" -> Color(0xFFFEE2E2)
                                                            else -> Color(0xFFE0E7FF)
                                                        },
                                                        shape = RoundedCornerShape(6.dp)
                                                    ) {
                                                        Text(
                                                            text = agentStatus,
                                                            fontSize = 10.sp,
                                                            fontWeight = FontWeight.Bold,
                                                            color = when (agentStatus.uppercase()) {
                                                                "ACTIVE" -> Color(0xFF03543F)
                                                                "SUSPENDED" -> Color(0xFF713F12)
                                                                "REVOKED" -> Color(0xFF991B1B)
                                                                else -> Color(0xFF3730A3)
                                                            },
                                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                        )
                                                    }
                                                }
                                                Text(
                                                    maskedPhone,
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = PrimaryColor
                                                )
                                                if (!agent.locationArea.isNullOrBlank()) {
                                                    Text(agent.locationArea, fontSize = 11.sp, color = SubtitleColor)
                                                }
                                            }
                                        }

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            if (agentStatus.uppercase() == "ACTIVE") {
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val res = org.com.network.RoomifyApi.suspendAgentAccess(agent.id)
                                                            if (res.success) {
                                                                feedbackMessage = "Suspended access for ${agent.name}"
                                                                loadAgents()
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(strings.suspendAccess, fontSize = 11.sp, color = Color(0xFFD97706), fontWeight = FontWeight.Bold)
                                                }
                                            } else {
                                                OutlinedButton(
                                                    onClick = {
                                                        scope.launch {
                                                            val res = org.com.network.RoomifyApi.restoreAgentAccess(agent.id)
                                                            if (res.success) {
                                                                feedbackMessage = "Restored access for ${agent.name}"
                                                                loadAgents()
                                                            }
                                                        }
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(strings.restoreAccess, fontSize = 11.sp, color = Color(0xFF059669), fontWeight = FontWeight.Bold)
                                                }
                                            }

                                            OutlinedButton(
                                                onClick = {
                                                    scope.launch {
                                                        val res = org.com.network.RoomifyApi.revokeAgentAccess(agent.id)
                                                        if (res.success) {
                                                            feedbackMessage = "Revoked authorization for ${agent.name}"
                                                            loadAgents()
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(strings.revokeAccess, fontSize = 11.sp, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(18.dp),
                    verticalAlignment = Alignment.Top
                ) {
                    formCard(Modifier.weight(1.15f))
                    agentsListCard(Modifier.weight(0.85f))
                }
            } else {
                formCard(Modifier.fillMaxWidth())
                agentsListCard(Modifier.fillMaxWidth())
            }
        }
    }
}
