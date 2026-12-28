package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.TrendingUp
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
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
import org.com.i18n.LocalRoomifyStrings
import org.com.model.*
import kotlinx.coroutines.launch
import org.com.ui.components.roomifyAmbientBackground
import org.com.ui.theme.RoomifyColors

private val PrimaryColor = Color(0xFF142170)
private val PrimaryLight = Color(0xFF2B3A9E)
private val SuccessColor = Color(0xFF2E7D32)
private val CardBorderColor = Color(0xFFE2E8F0)
private val SubtitleColor = Color(0xFF64748B)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DalaliDashboardScreen(
    user: User,
    properties: List<Room>,
    bookings: List<Booking> = emptyList(),
    isRefreshing: Boolean = false,
    initialTab: Int = 0,
    onAddProperty: () -> Unit,
    onLogout: () -> Unit,
    onViewProperty: (Room) -> Unit,
    onViewAnalytics: () -> Unit = {},
    onAcceptBooking: (Booking) -> Unit = {},
    onRejectBooking: (Booking) -> Unit = {},
    onSearch: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Unit = { _, _, _, _ -> },
    onNavigate: (String) -> Unit = {},
    onBack: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(initialTab) }
    var showMoreSheet by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }
    val scrollState = rememberScrollState()

    var dalaliStats by remember { mutableStateOf<org.com.model.DalaliStats?>(null) }
    LaunchedEffect(user.id) {
        try {
            val res = org.com.network.RoomifyApi.getDalaliStats()
            if (res.success && res.data != null) {
                dalaliStats = res.data
            }
        } catch (e: Exception) {
            println("Error fetching dalali stats: ${e.message}")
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
                Surface(
                    modifier = Modifier
                        .fillMaxHeight()
                        .width(244.dp),
                    color = PrimaryColor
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
                                Box(
                                    modifier = Modifier
                                        .size(40.dp)
                                        .background(Color.White.copy(alpha = 0.15f), CircleShape),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(Icons.Default.SupportAgent, null, tint = Color.White, modifier = Modifier.size(22.dp))
                                }
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("ROOMIFY", color = Color.White, fontWeight = FontWeight.Black, fontSize = 16.sp)
                                    Text("Agent Console", color = Color.White.copy(alpha = 0.7f), fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                }
                            }

                            // Navigation Items
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                DalaliSidebarNavItem("Dashboard", Icons.Default.Dashboard, selectedTab == 0) { selectedTab = 0 }
                                DalaliSidebarNavItem("Listings", Icons.Default.Home, selectedTab == 1) { selectedTab = 1 }
                                DalaliSidebarNavItem("Requests", Icons.Default.Bookmark, selectedTab == 2) { selectedTab = 2 }
                                DalaliSidebarNavItem("Analytics", Icons.AutoMirrored.Filled.TrendingUp, selectedTab == 3) {
                                    selectedTab = 3
                                    onViewAnalytics()
                                }
                            }
                        }

                        // User Footer
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate("profile") },
                            color = Color.White.copy(alpha = 0.1f),
                            shape = RoundedCornerShape(14.dp)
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
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Box(Modifier.size(6.dp).clip(CircleShape).background(Color(0xFF4ADE80)))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Agent Online", color = Color(0xFF4ADE80), fontSize = 10.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                                IconButton(onClick = onLogout, modifier = Modifier.size(32.dp)) {
                                    Icon(Icons.AutoMirrored.Filled.Logout, "Logout", tint = Color.White.copy(alpha = 0.8f), modifier = Modifier.size(16.dp))
                                }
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
                                    1 -> "My Listings"
                                    2 -> "Pending Requests"
                                    3 -> "Analytics Dashboard"
                                    else -> "Agent Portal"
                                }
                                val currentSub = when (selectedTab) {
                                    0 -> "Property performance overview"
                                    1 -> "Manage your assigned rooms and units"
                                    2 -> "Review incoming tenant booking requests"
                                    3 -> "Commission & real-time activity metrics"
                                    else -> "Manage your broker operations"
                                }
                                Text(
                                    currentTitle,
                                    fontSize = if (isCompact) 15.sp else 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF0F172A),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    currentSub,
                                    fontSize = 11.sp,
                                    color = SubtitleColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        // Wallet / Commission Pill Badge
                        val totalComm = dalaliStats?.totalCommission?.toLong() ?: 0L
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
                                    org.com.util.CurrencyManager.formatPrice(totalComm),
                                    color = Color.White,
                                    fontSize = if (isCompact) 12.sp else 13.sp,
                                    fontWeight = FontWeight.Bold,
                                    softWrap = false
                                )
                            }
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
                        0 -> DalaliDashboardTabView(
                            user = user,
                            properties = properties,
                            bookings = bookings,
                            dalaliStats = dalaliStats,
                            isExpanded = isExpanded,
                            isMedium = isMedium,
                            isCompact = isCompact,
                            onAddProperty = onAddProperty,
                            onViewAnalytics = {
                                selectedTab = 3
                                onViewAnalytics()
                            },
                            onViewProperty = onViewProperty
                        )
                        1 -> DalaliListingsTabView(
                            properties = properties,
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            onAddProperty = onAddProperty,
                            onViewProperty = onViewProperty
                        )
                        2 -> DalaliRequestsTabView(
                            bookings = bookings,
                            onAcceptBooking = onAcceptBooking,
                            onRejectBooking = onRejectBooking
                        )
                        3 -> AnalyticsContent()
                    }
                }

                // Compact Phone Bottom Navigation Bar (< 600.dp) matching Owner Dashboard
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
                            DalaliBottomNavItem("Dashboard", Icons.Default.Dashboard, selectedTab == 0) { selectedTab = 0 }
                            DalaliBottomNavItem("Properties", Icons.Default.Home, selectedTab == 1) { selectedTab = 1 }
                            DalaliBottomNavItem("Requests", Icons.Default.Bookmark, selectedTab == 2) { selectedTab = 2 }
                            DalaliBottomNavItem("Messages", Icons.Default.Message, selectedTab == 3) {
                                selectedTab = 3
                                onViewAnalytics()
                            }
                            DalaliBottomNavItem("More", Icons.Default.Menu, showMoreSheet) { showMoreSheet = true }
                        }
                    }
                }
            }
        }
    }

    // Compact Bottom Sheet for "More" Destinations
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
                            selectedTab = 3
                            onViewAnalytics()
                        },
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFF8FAFC)
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.AutoMirrored.Filled.TrendingUp, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(12.dp))
                        Text("Analytics & Reports", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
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
                        Text("Agent Profile & Verification", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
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
private fun DalaliSidebarNavItem(title: String, icon: ImageVector, active: Boolean, onClick: () -> Unit) {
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

// Bottom Nav Item Composable
@Composable
private fun DalaliBottomNavItem(label: String, icon: ImageVector, selected: Boolean, onClick: () -> Unit) {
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
private fun DalaliDashboardTabView(
    user: User,
    properties: List<Room>,
    bookings: List<Booking>,
    dalaliStats: org.com.model.DalaliStats?,
    isExpanded: Boolean,
    isMedium: Boolean,
    isCompact: Boolean,
    onAddProperty: () -> Unit,
    onViewAnalytics: () -> Unit,
    onViewProperty: (Room) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(if (isExpanded) 24.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        // Performance Bar Chart Card (Jan-Jun)
        CommissionPerformanceCard(propertiesCount = properties.size)

        // Quick Management Actions
        Column {
            Text("Quick Management Actions", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = SubtitleColor)
            Spacer(Modifier.height(12.dp))

            if (isExpanded || isMedium) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                    DalaliQuickActionCard("Add Property", Icons.Default.Add, PrimaryColor, Modifier.weight(1f), onAddProperty)
                    DalaliQuickActionCard("Analytics", Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF00897B), Modifier.weight(1f), onViewAnalytics)
                    DalaliQuickActionCard("Finances", Icons.Default.Payments, Color(0xFFD97706), Modifier.weight(1f), onViewAnalytics)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    DalaliQuickActionCard("Add Property", Icons.Default.Add, PrimaryColor, Modifier.fillMaxWidth(), onAddProperty)
                    DalaliQuickActionCard("Analytics", Icons.AutoMirrored.Filled.TrendingUp, Color(0xFF00897B), Modifier.fillMaxWidth(), onViewAnalytics)
                    DalaliQuickActionCard("Finances", Icons.Default.Payments, Color(0xFFD97706), Modifier.fillMaxWidth(), onViewAnalytics)
                }
            }
        }

        // Broker Protection & Guarantee Banner
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color(0xFFEFF6FF),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.2.dp, Color(0xFFBFDBFE))
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .background(PrimaryColor, RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Filled.VerifiedUser, null, tint = Color.White, modifier = Modifier.size(24.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        "100% Guaranteed Broker Facilitation Fee (Malipo Salama)",
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF1E3A8A)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        "Kila mpangaji anayeweka booking hulipa ada yako ya udalali moja kwa moja kupitia mfumo. Hakuna kurukwa au kupoteza muda mtaani.",
                        fontSize = 11.5.sp,
                        color = Color(0xFF334155),
                        lineHeight = 16.sp
                    )
                }
            }
        }

        // KPI Summary Cards
        if (isExpanded || isMedium) {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                DalaliKPICard(
                    title = "Properties",
                    value = properties.size.toString(),
                    icon = Icons.Default.Business,
                    modifier = Modifier.weight(1f)
                )
                val totalCommVal = dalaliStats?.totalCommission ?: 0.0
                DalaliKPICard(
                    title = "Commission",
                    value = org.com.util.CurrencyManager.formatPrice(totalCommVal),
                    icon = Icons.Default.Payments,
                    modifier = Modifier.weight(1f)
                )
                DalaliKPICard(
                    title = "Pending Requests",
                    value = bookings.count { it.status == "PENDING" }.toString(),
                    icon = Icons.Default.BookmarkBorder,
                    modifier = Modifier.weight(1f)
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                DalaliKPICard(title = "Properties", value = properties.size.toString(), icon = Icons.Default.Business, modifier = Modifier.fillMaxWidth())
                val totalCommVal = dalaliStats?.totalCommission ?: 0.0
                DalaliKPICard(title = "Commission", value = org.com.util.CurrencyManager.formatPrice(totalCommVal), icon = Icons.Default.Payments, modifier = Modifier.fillMaxWidth())
                DalaliKPICard(title = "Pending Requests", value = bookings.count { it.status == "PENDING" }.toString(), icon = Icons.Default.BookmarkBorder, modifier = Modifier.fillMaxWidth())
            }
        }

        // Active Listings Preview
        Column {
            Text("Active Listings (${properties.size})", fontSize = 14.sp, fontWeight = FontWeight.ExtraBold, color = SubtitleColor)
            Spacer(Modifier.height(12.dp))
            if (properties.isEmpty()) {
                EmptyStatePlaceholder("No assigned properties yet")
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    properties.take(5).forEach { room ->
                        DalaliPropertyCard(room, onClick = { onViewProperty(room) })
                    }
                }
            }
        }
    }
}

// KPI Card
@Composable
private fun DalaliKPICard(title: String, value: String, icon: ImageVector, modifier: Modifier = Modifier) {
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

// Commission Performance Card (Matching RevenuePerformanceCard in OwnerDashboard)
@Composable
private fun CommissionPerformanceCard(propertiesCount: Int) {
    val commissionData = listOf(1.2f, 2.4f, 1.8f, 3.6f, 4.2f, 3.1f)
    val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun")
    val maxCommission = commissionData.maxOrNull() ?: 1f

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
                    Text("Monthly Commission", fontSize = 15.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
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

            // Chart area
            Column(
                modifier = Modifier.fillMaxWidth().height(160.dp),
                verticalArrangement = Arrangement.Bottom
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    commissionData.forEachIndexed { index, value ->
                        val barRatio = value / maxCommission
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
private fun DalaliQuickActionCard(title: String, icon: ImageVector, color: Color, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.clickable(onClick = onClick),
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

// TAB 1: Listings Tab View
@Composable
private fun DalaliListingsTabView(
    properties: List<Room>,
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    onAddProperty: () -> Unit,
    onViewProperty: (Room) -> Unit
) {
    val scrollState = rememberScrollState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Active Listings (${properties.size})", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
            Button(
                onClick = onAddProperty,
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor),
                shape = RoundedCornerShape(10.dp)
            ) {
                Icon(Icons.Default.Add, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Add Listing", fontSize = 12.sp, fontWeight = FontWeight.Bold)
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            placeholder = { Text("Search by title, type, or place (Sinza, Mikocheni...)", fontSize = 13.sp) },
            leadingIcon = { Icon(Icons.Default.Search, null, tint = Color.Gray, modifier = Modifier.size(18.dp)) },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(onClick = { onSearchQueryChange("") }) {
                        Icon(Icons.Default.Close, null, tint = Color.Gray, modifier = Modifier.size(18.dp))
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

        if (searchQuery.isNotBlank()) {
            val placeSuggestions = remember(searchQuery) {
                PlaceSuggestionEngine.suggest(searchQuery).primary.take(5)
            }
            if (placeSuggestions.isNotEmpty()) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    items(placeSuggestions) { suggestion ->
                        Surface(
                            modifier = Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable { onSearchQueryChange(suggestion.name) },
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

        val q = searchQuery.trim().lowercase()
        val filteredProperties = properties.filter { room ->
            val loc = room.displayLocation.lowercase()
            q.isBlank() ||
                (room.title?.lowercase()?.contains(q) == true) ||
                (room.propertyType?.lowercase()?.contains(q) == true) ||
                loc.contains(q) ||
                (room.address?.lowercase()?.contains(q) == true)
        }

        if (properties.isEmpty()) {
            EmptyStatePlaceholder("No assigned properties yet")
        } else if (filteredProperties.isEmpty()) {
            EmptyStatePlaceholder("No properties match \"$searchQuery\"")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredProperties.forEach { room ->
                    DalaliPropertyCard(room, onClick = { onViewProperty(room) })
                }
            }
        }
    }
}

// TAB 2: Requests Tab View
@Composable
private fun DalaliRequestsTabView(
    bookings: List<Booking>,
    onAcceptBooking: (Booking) -> Unit,
    onRejectBooking: (Booking) -> Unit
) {
    val scrollState = rememberScrollState()
    val pendingBookings = bookings.filter { it.status == "PENDING" }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text("Pending Booking Requests (${pendingBookings.size})", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))

        if (pendingBookings.isEmpty()) {
            EmptyStatePlaceholder("No pending requests")
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                pendingBookings.forEach { booking ->
                    DalaliBookingRequestCard(
                        booking = booking,
                        onAccept = { onAcceptBooking(booking) },
                        onReject = { onRejectBooking(booking) }
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyStatePlaceholder(text: String) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(160.dp)
            .background(Color.White, RoundedCornerShape(16.dp))
            .border(1.dp, CardBorderColor, RoundedCornerShape(16.dp)),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(Icons.Default.Inventory, null, tint = Color.LightGray, modifier = Modifier.size(40.dp))
            Spacer(Modifier.height(8.dp))
            Text(text, color = SubtitleColor, fontSize = 13.sp, fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun DalaliPropertyCard(room: Room, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        shape = RoundedCornerShape(16.dp),
        color = Color.White,
        border = BorderStroke(1.dp, CardBorderColor),
        shadowElevation = 1.dp
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(68.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                if (room.firstImageUrl != null) {
                    org.com.ui.components.RoomifyImage(
                        url = room.firstImageUrl!!,
                        contentDescription = room.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Icon(Icons.Default.Home, null, tint = Color.Gray, modifier = Modifier.size(24.dp))
                }
            }

            Spacer(Modifier.width(14.dp))

            Column(Modifier.weight(1f)) {
                Text(room.title ?: "Property", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.LocationOn, null, tint = SubtitleColor, modifier = Modifier.size(12.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(room.displayLocation, fontSize = 12.sp, color = SubtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                Spacer(Modifier.height(4.dp))
                Text(room.formattedPrice, fontWeight = FontWeight.Black, fontSize = 14.sp, color = PrimaryColor)
            }

            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color.LightGray, modifier = Modifier.size(18.dp))
        }
    }
}

@Composable
private fun DalaliBookingRequestCard(booking: Booking, onAccept: () -> Unit, onReject: () -> Unit) {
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
                        Text(booking.userName ?: "Guest", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A))
                        if ("VIEWING".equals(booking.bookingType, ignoreCase = true)) {
                            Surface(color = Color(0xFFEFF6FF), shape = RoundedCornerShape(6.dp)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Icon(
                                        Icons.Default.Visibility,
                                        contentDescription = null,
                                        tint = Color(0xFF2563EB),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Text("UKAGUZI", fontSize = 9.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2563EB))
                                }
                            }
                        }
                    }
                    Text(booking.roomTitle ?: "Property", fontSize = 12.sp, color = SubtitleColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if ("VIEWING".equals(booking.bookingType, ignoreCase = true)) {
                        Text("Muda: ${booking.viewingTimeSlot ?: "Asubuhi"} • Eneo: ${booking.meetingPoint ?: "Kituoni"}", fontSize = 11.sp, color = Color(0xFF1D4ED8), fontWeight = FontWeight.SemiBold)
                    }
                }
                Text(if ("VIEWING".equals(booking.bookingType, ignoreCase = true)) "FREE" else org.com.util.CurrencyManager.formatPrice(booking.totalPrice), fontWeight = FontWeight.Black, fontSize = 14.sp, color = PrimaryColor)
            }
            Spacer(Modifier.height(14.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Button(onClick = onAccept, modifier = Modifier.weight(1f).height(40.dp), shape = RoundedCornerShape(10.dp), colors = ButtonDefaults.buttonColors(containerColor = SuccessColor)) {
                    Text("Accept", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
                OutlinedButton(onClick = onReject, modifier = Modifier.weight(1f).height(40.dp), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color.Red)) {
                    Text("Reject", fontSize = 13.sp, color = Color.Red, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
