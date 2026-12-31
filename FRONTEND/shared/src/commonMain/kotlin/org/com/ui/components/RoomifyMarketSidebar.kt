package org.com.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Login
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
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.i18n.RoomifyStrings
import org.com.model.User
import org.com.model.canManageMarketplace
import org.com.model.isAdmin
import org.com.model.isDalali
import org.com.model.isFundi
import org.com.model.isFurnitureSeller
import org.com.model.isOwner
import org.com.model.isSuperAdmin
import org.com.network.RoomifyApi
import org.com.ui.MarketSection
import org.com.ui.PlaceSuggestionEngine
import org.com.ui.theme.RoomifyColors
import org.com.util.*

private val MarketPrimaryNavy = Color(0xFF1A237E)
private val MarketTextDarkGray = Color(0xFF374151)
private val MarketAmberAccent = Color(0xFFD97706)

data class MarketFilterState(
    val locationQuery: String = "",
    val lookingFor: String = "ALL", // ALL, READY_MADE, CUSTOM_FUNDI, USED_MOVING_OUT, SHOPS, MAFUNDI
    val selectedCategory: String = "ALL", // ALL, BEDS, SOFAS, TABLES, WARDROBES, CURTAINS, KITCHENWARE
    val minBudgetInput: String = "",
    val maxBudgetInput: String = "",
    val verifiedOnly: Boolean = false,
    val freeDeliveryOnly: Boolean = false,
    val payOnDeliveryOnly: Boolean = false,
    val installmentsOnly: Boolean = false,
    val isNearbyActive: Boolean = false
) {
    val hasActiveFilters: Boolean
        get() = locationQuery.isNotBlank() ||
            lookingFor != "ALL" ||
            selectedCategory != "ALL" ||
            minBudgetInput.isNotBlank() ||
            maxBudgetInput.isNotBlank() ||
            verifiedOnly ||
            freeDeliveryOnly ||
            payOnDeliveryOnly ||
            installmentsOnly ||
            isNearbyActive

    fun parseMinBudget(): Double? = parseTzsBudget(minBudgetInput)
    fun parseMaxBudget(): Double? = parseTzsBudget(maxBudgetInput)
}

fun parseTzsBudget(raw: String): Double? {
    val clean = raw.replace("TZS", "", ignoreCase = true)
        .replace("USD", "", ignoreCase = true)
        .replace("$", "")
        .replace(",", "")
        .trim()
    if (clean.isBlank()) return null
    val parsed = when {
        clean.lowercase().endsWith("k") -> clean.dropLast(1).toDoubleOrNull()?.let { it * 1_000.0 }
        clean.lowercase().endsWith("m") -> clean.dropLast(1).toDoubleOrNull()?.let { it * 1_000_000.0 }
        else -> clean.toDoubleOrNull()
    }
    return parsed?.let { CurrencyManager.convertActiveToTzs(it) }
}

fun MarketSection.localizedLabel(strings: RoomifyStrings): String = when (this) {
    MarketSection.OVERVIEW -> strings.marketNavOverview
    MarketSection.PRODUCTS -> strings.marketNavProducts
    MarketSection.SHOPS -> strings.marketNavShopsMafundi
    MarketSection.MARKET_MAP -> strings.marketNavMap
    MarketSection.MOVE_IN_KITS -> strings.marketStarterPacksTitle
    MarketSection.AI_ARRANGER -> strings.marketNavAiVisualizer
    MarketSection.MY_LISTINGS -> strings.marketNavMyListings
}

fun marketCategoryLabel(key: String, strings: RoomifyStrings): String = when (key.uppercase()) {
    "ALL" -> strings.all
    "BEDS" -> strings.catBedsMattresses
    "SOFAS" -> strings.catSofasSeating
    "TABLES" -> strings.catTablesDesks
    "WARDROBES" -> strings.catWardrobesStorage
    "CURTAINS" -> strings.catCurtainsCarpets
    "KITCHENWARE" -> strings.catKitchenware
    "DECOR" -> strings.catDecor
    "LIGHTING" -> strings.catLighting
    "APPLIANCES" -> strings.catElectronicsAppliances
    "OFFICE" -> strings.catOfficeWorkspace
    "BATHROOM" -> strings.catBathroomSanitary
    else -> key
}

@Composable
fun RoomifyMarketSidebar(
    activeSection: MarketSection,
    filterState: MarketFilterState,
    user: User?,
    myListingsCount: Int = 0,
    onSelectSection: (MarketSection) -> Unit,
    onApplyFilters: (MarketFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onNearbyClick: () -> Unit,
    onBackToRooms: () -> Unit,
    onSellOrRegisterFundi: () -> Unit = {},
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    onClose: () -> Unit,
    showCloseButton: Boolean = true
) {
    if (activeSection == MarketSection.MARKET_MAP) {
        MarketMapSidebar(
            filterState = filterState,
            user = user,
            onSelectSection = onSelectSection,
            onApplyFilters = onApplyFilters,
            onClearFilters = onClearFilters,
            onNearbyClick = onNearbyClick,
            onNavigate = onNavigate,
            onClose = onClose,
            showCloseButton = showCloseButton
        )
    } else {
        DarkMarketDashboardSidebar(
            activeSection = activeSection,
            user = user,
            myListingsCount = myListingsCount,
            onSelectSection = onSelectSection,
            onBackToRooms = onBackToRooms,
            onNavigate = onNavigate,
            onClose = onClose,
            showCloseButton = showCloseButton
        )
    }
}

@Composable
private fun DarkMarketDashboardSidebar(
    activeSection: MarketSection,
    user: User?,
    myListingsCount: Int,
    onSelectSection: (MarketSection) -> Unit,
    onBackToRooms: () -> Unit,
    onNavigate: (String) -> Unit,
    onClose: () -> Unit,
    showCloseButton: Boolean = true
) {
    val strings = LocalRoomifyStrings.current
    val localizationManager = LocalLocalizationManager.current
    val currentLang = localizationManager.currentLanguage

    Surface(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        color = MarketPrimaryNavy
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .padding(vertical = 16.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Logo Area (Left-aligned, 28.sp Black title matching Rooms sidebar)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 12.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(end = 40.dp),
                    horizontalAlignment = Alignment.Start
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Start
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                                .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = "Roomify Market Logo",
                                tint = Color.White,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "ROOMIFY",
                                color = Color.White,
                                fontSize = 24.sp,
                                fontWeight = FontWeight.Black,
                                letterSpacing = 1.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = "Market Dashboard",
                                color = MarketAmberAccent,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    Spacer(Modifier.height(4.dp))

                    Text(
                        text = strings.furnishYourSpace,
                        color = Color.White.copy(alpha = 0.95f),
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )

                    Spacer(Modifier.height(14.dp))

                    // Language Selector Toggle
                    Surface(
                        color = Color.White.copy(alpha = 0.18f),
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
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
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { localizationManager.changeLanguage(Language.SWAHILI) },
                                color = swBg,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        color = if (isSwahili) MarketPrimaryNavy else Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("SW", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                    }
                                    Text(
                                        "Kiswahili",
                                        fontSize = 11.sp,
                                        fontWeight = if (isSwahili) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSwahili) MarketPrimaryNavy else Color.White
                                    )
                                }
                            }

                            Surface(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(16.dp))
                                    .clickable { localizationManager.changeLanguage(Language.ENGLISH) },
                                color = enBg,
                                shape = RoundedCornerShape(16.dp)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Surface(
                                        color = if (!isSwahili) MarketPrimaryNavy else Color.White.copy(alpha = 0.3f),
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Text("EN", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                                    }
                                    Text(
                                        "English",
                                        fontSize = 11.sp,
                                        fontWeight = if (!isSwahili) FontWeight.Bold else FontWeight.Medium,
                                        color = if (!isSwahili) MarketPrimaryNavy else Color.White
                                    )
                                }
                            }
                        }
                    }
                }

                // Circular vector close button (36.dp) - Hidden on desktop, shown on mobile drawer view
                if (showCloseButton) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .size(36.dp)
                            .background(Color.White.copy(alpha = 0.16f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = "Close",
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.15f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // 2. Vertical Navigation List
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                data class NavItemSpec(
                    val section: MarketSection,
                    val label: String,
                    val icon: ImageVector,
                    val badge: String? = null
                )

                val navList = buildList {
                    add(NavItemSpec(MarketSection.OVERVIEW, strings.marketNavOverview, Icons.Rounded.Dashboard))
                    add(NavItemSpec(MarketSection.PRODUCTS, strings.marketNavProducts, Icons.Rounded.Chair))
                    add(NavItemSpec(MarketSection.SHOPS, strings.marketNavShopsMafundi, Icons.Rounded.Handyman))
                    add(NavItemSpec(MarketSection.MARKET_MAP, strings.marketNavMap, Icons.Rounded.Map, badge = "MAP"))
                    add(NavItemSpec(MarketSection.AI_ARRANGER, strings.marketNavAiVisualizer, Icons.Rounded.AutoAwesome, badge = "AI"))
                    if (user?.canManageMarketplace() == true) {
                        val isFundi = user.isFundi()
                        val label = if (isFundi) "${strings.marketNavFundiWorkspace} ($myListingsCount)"
                        else "${strings.marketNavSellerWorkspace} ($myListingsCount)"
                        add(NavItemSpec(MarketSection.MY_LISTINGS, label, if (isFundi) Icons.Rounded.Handyman else Icons.Rounded.Storefront))
                    }
                }

                navList.forEach { item ->
                    val isActive = activeSection == item.section
                    Surface(
                        onClick = { onSelectSection(item.section) },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        color = if (isActive) Color.White.copy(alpha = 0.2f) else Color.Transparent
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                item.icon,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                item.label,
                                color = Color.White,
                                fontSize = 14.sp,
                                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            if (item.badge != null) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = MarketAmberAccent
                                ) {
                                    Text(
                                        item.badge,
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                // Move-In Supplier Kits Button
                val isKitsActive = activeSection == MarketSection.MOVE_IN_KITS
                val kitsLabel = if (currentLang == Language.SWAHILI) "Vifurushi vya Kuhamia" else "Move-In Supplier Kits"
                Surface(
                    onClick = { onSelectSection(MarketSection.MOVE_IN_KITS) },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = if (isKitsActive) Color.White.copy(alpha = 0.2f) else Color.Transparent,
                    border = null
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Inventory2,
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(12.dp))
                        Text(
                            kitsLabel,
                            color = Color.White,
                            fontSize = 14.sp,
                            fontWeight = if (isKitsActive) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        Surface(
                            color = MarketAmberAccent,
                            shape = RoundedCornerShape(6.dp)
                        ) {
                            Text(
                                "KITS",
                                color = Color.White,
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
            }

            HorizontalDivider(
                color = Color.White.copy(alpha = 0.15f),
                modifier = Modifier.padding(vertical = 8.dp)
            )

            // 3. Bottom Pinned Back to Dashboard / Customer Panel Link
            val (panelTitle, panelRoute) = when {
                user == null -> strings.backToRoomsTitle to null
                user.isOwner() -> strings.ownerDashboard to "ownerdashboard"
                user.isDalali() -> strings.dalaliDashboard to "dalalidashboard"
                user.isFundi() -> strings.marketNavFundiWorkspace to "fundi_dashboard"
                user.isFurnitureSeller() -> strings.marketNavSellerWorkspace to "seller_dashboard"
                user.isAdmin() || user.isSuperAdmin() -> strings.adminPanel to "admindashboard"
                else -> strings.customerPanel to "tenant"
            }

            Surface(
                onClick = {
                    if (panelRoute != null) {
                        onNavigate(panelRoute)
                    } else {
                        onBackToRooms()
                    }
                    onClose()
                },
                modifier = Modifier.fillMaxWidth().height(48.dp),
                shape = RoundedCornerShape(12.dp),
                color = Color.White.copy(alpha = 0.15f),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (user != null) panelTitle else strings.backToRoomsTitle,
                        color = Color.White,
                        fontSize = 13.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MarketMapSidebar(
    filterState: MarketFilterState,
    user: User?,
    onSelectSection: (MarketSection) -> Unit,
    onApplyFilters: (MarketFilterState) -> Unit,
    onClearFilters: () -> Unit,
    onNearbyClick: () -> Unit,
    onNavigate: (String) -> Unit,
    onClose: () -> Unit,
    showCloseButton: Boolean = true
) {
    val strings = LocalRoomifyStrings.current
    var draft by remember(filterState) { mutableStateOf(filterState) }
    var locationSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSuggestions by remember { mutableStateOf(false) }

    LaunchedEffect(draft.locationQuery) {
        val q = draft.locationQuery.trim()
        if (q.length >= 2) {
            val remote = try {
                RoomifyApi.getLocationSuggestions(q)
            } catch (_: Exception) {
                emptyList()
            }
            val fallbackLocal = if (remote.isEmpty()) {
                val bundle = PlaceSuggestionEngine.suggest(q)
                bundle.primary.map { it.name }.take(5)
            } else {
                remote
            }
            locationSuggestions = fallbackLocal
            showSuggestions = fallbackLocal.isNotEmpty()
        } else {
            locationSuggestions = emptyList()
            showSuggestions = false
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        color = RoomifyColors.Background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().roomifyAmbientBackground(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Top Header (Left-aligned layout matching Rooms sidebar 1:1)
            MarketSidebarHeader(onClose = onClose, showCloseButton = showCloseButton)

            // 2. Scrollable Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(start = 18.dp, end = 18.dp, top = 14.dp, bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Compact 1-line color-key legend inside mobile slide-in drawer (< 840.dp)
                if (showCloseButton) {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFD5E0F0))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFFF59E0B)))
                                Text(
                                    strings.marketMapLegendShopsItems,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarketPrimaryNavy,
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF7C3AED)))
                                Text(
                                    strings.marketMapLegendSponsored,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarketPrimaryNavy,
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(Color(0xFF16A34A)))
                                Text(
                                    strings.marketMapLegendVerified,
                                    fontSize = 10.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = MarketPrimaryNavy,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }

                // 1. Nearby Me Outlined Button (Matching Rooms sidebar: 48.dp height, 14.dp corners, 1.5.dp border)
                OutlinedButton(
                    onClick = {
                        draft = draft.copy(isNearbyActive = !draft.isNearbyActive)
                        onNearbyClick()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(
                        1.5.dp,
                        if (filterState.isNearbyActive) MarketAmberAccent else MarketPrimaryNavy
                    ),
                    colors = ButtonDefaults.outlinedButtonColors(
                        containerColor = if (filterState.isNearbyActive) Color(0xFFFFFBEB) else Color.White,
                        contentColor = if (filterState.isNearbyActive) MarketAmberAccent else MarketPrimaryNavy
                    )
                ) {
                    Icon(
                        Icons.Rounded.MyLocation,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                        tint = if (filterState.isNearbyActive) MarketAmberAccent else MarketPrimaryNavy
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = strings.nearbyMe,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = if (filterState.isNearbyActive) MarketAmberAccent else MarketPrimaryNavy
                    )
                }

                // 2. Preferences Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                strings.preferences,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF111827)
                            )
                            CurrencySwitcherPill()
                        }

                        // Location Field (48.dp height, 14.dp corners, 1.dp border stroke)
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.LocationOn,
                                    contentDescription = null,
                                    tint = MarketPrimaryNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                BasicTextField(
                                    value = draft.locationQuery,
                                    onValueChange = { draft = draft.copy(locationQuery = it) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color(0xFF111827), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    decorationBox = { inner ->
                                        if (draft.locationQuery.isEmpty()) {
                                            Text(
                                                "e.g. Mwenge, Sinza, Kariakoo, UDSM...",
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 13.sp,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        inner()
                                    }
                                )
                                if (draft.locationQuery.isNotEmpty()) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = strings.clearFilter,
                                        tint = Color.Gray,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable {
                                                draft = draft.copy(locationQuery = "")
                                                showSuggestions = false
                                            }
                                    )
                                }
                            }
                        }

                        if (showSuggestions && locationSuggestions.isNotEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                Column(modifier = Modifier.fillMaxWidth()) {
                                    locationSuggestions.take(8).forEach { suggestion ->
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    draft = draft.copy(locationQuery = suggestion)
                                                    showSuggestions = false
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.LocationOn, null, tint = MarketPrimaryNavy, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(suggestion, fontSize = 13.sp, color = Color(0xFF334155))
                                        }
                                    }
                                }
                            }
                        }

                        // What are you looking for?
                        Text(
                            strings.whatAreYouLookingFor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MarketTextDarkGray
                        )
                        val categoryChips = listOf(
                            "ALL" to strings.all,
                            "BEDS" to strings.catBedsMattresses,
                            "SOFAS" to strings.catSofasSeating,
                            "TABLES" to strings.catTablesDesks,
                            "CURTAINS" to strings.catCurtainsCarpets,
                            "SHOPS" to strings.marketChipShops,
                            "MAFUNDI" to strings.marketChipMafundi
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categoryChips.forEach { (key, label) ->
                                val isSelected = if (key == "SHOPS" || key == "MAFUNDI") {
                                    draft.lookingFor.equals(key, ignoreCase = true)
                                } else {
                                    draft.selectedCategory.equals(key, ignoreCase = true)
                                }
                                MarketFilterChip(
                                    label = label,
                                    selected = isSelected,
                                    onClick = {
                                        if (key == "SHOPS" || key == "MAFUNDI") {
                                            draft = draft.copy(lookingFor = key)
                                        } else {
                                            draft = draft.copy(selectedCategory = key)
                                        }
                                    }
                                )
                            }
                        }

                        // Max Budget Field (48.dp height, 14.dp corners, 1.dp border stroke)
                        Text(
                            strings.maxBudget,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MarketTextDarkGray
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(CurrencyManager.selectedCurrency.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = MarketPrimaryNavy)
                                Spacer(Modifier.width(8.dp))
                                BasicTextField(
                                    value = draft.maxBudgetInput,
                                    onValueChange = { draft = draft.copy(maxBudgetInput = it.filter { c -> c.isDigit() }) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    visualTransformation = CurrencyVisualTransformation(),
                                    textStyle = TextStyle(color = Color(0xFF111827), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    decorationBox = { inner ->
                                        if (draft.maxBudgetInput.isEmpty()) {
                                            val ph = if (CurrencyManager.selectedCurrency == Currency.USD) "Max USD (e.g. 100)" else strings.marketMaxPricePlaceholder
                                            Text(ph, color = Color(0xFF9CA3AF), fontSize = 13.sp)
                                        }
                                        inner()
                                    }
                                )
                                if (draft.maxBudgetInput.isNotEmpty()) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = strings.clearFilter,
                                        tint = Color.Gray,
                                        modifier = Modifier.size(16.dp).clickable { draft = draft.copy(maxBudgetInput = "") }
                                    )
                                }
                            }
                        }

                        // Listing Type Checkbox Chips
                        Text(
                            strings.listingType,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MarketTextDarkGray
                        )
                        val typeOptions = listOf(
                            "ALL" to strings.all,
                            "READY_MADE" to strings.marketChipReadyMade,
                            "CUSTOM_FUNDI" to strings.marketChipCustomFundi,
                            "USED_MOVING_OUT" to strings.marketChipUsedMovingOut
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            typeOptions.forEach { (key, label) ->
                                MarketFilterChip(
                                    label = label,
                                    selected = draft.lookingFor.equals(key, ignoreCase = true),
                                    onClick = { draft = draft.copy(lookingFor = key) }
                                )
                            }
                        }
                    }
                }

                // Switcher Card: Back to Dashboard
                Surface(
                    onClick = {
                        onSelectSection(MarketSection.OVERVIEW)
                        onClose()
                    },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFE8EAF6),
                    border = BorderStroke(1.5.dp, MarketPrimaryNavy.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MarketPrimaryNavy),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.Storefront,
                                contentDescription = strings.marketTitle,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "MARKET DASHBOARD",
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                color = Color(0xFF3949AB),
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                strings.backToDashboard,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MarketPrimaryNavy
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = MarketPrimaryNavy
                        )
                    }
                }
            }

            // Sticky Bottom Footer Bar (Matching Rooms Sidebar 1:1)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(0.dp)
                ) {
                    // Apply Filter & Clear Filter Action Row
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Button(
                            onClick = {
                                showSuggestions = false
                                onApplyFilters(draft)
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MarketPrimaryNavy)
                        ) {
                            Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                strings.applyFilter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.2.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        // Thin-bordered Clear Filter
                        OutlinedButton(
                            onClick = {
                                draft = MarketFilterState()
                                showSuggestions = false
                                onClearFilters()
                            },
                            modifier = Modifier.weight(1f).height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            border = BorderStroke(1.5.dp, MarketPrimaryNavy),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MarketPrimaryNavy)
                        ) {
                            Text(
                                strings.clearFilter,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                letterSpacing = 0.2.sp,
                                maxLines = 1,
                                softWrap = false,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)

                    // Clean Borderless Login/Register or Dashboard Bottom Row
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding()
                            .imePadding()
                            .padding(horizontal = 20.dp, vertical = 12.dp)
                    ) {
                        if (user == null) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate("market_register"); onClose() },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.AutoMirrored.Filled.Logout,
                                    contentDescription = null,
                                    tint = MarketPrimaryNavy,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    strings.loginRegister,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MarketPrimaryNavy,
                                    modifier = Modifier.weight(1f)
                                )
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MarketPrimaryNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        } else {
                            val (dashboardTitle, dashboardRoute) = when {
                                user.isOwner() -> strings.ownerDashboard to "ownerdashboard"
                                user.isDalali() -> strings.dalaliDashboard to "dalalidashboard"
                                user.isFundi() -> strings.marketNavFundiWorkspace to "fundi_dashboard"
                                user.isFurnitureSeller() -> strings.marketNavSellerWorkspace to "seller_dashboard"
                                user.isAdmin() || user.isSuperAdmin() -> strings.adminPanel to "admindashboard"
                                else -> strings.customerPanel to "tenant"
                            }

                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onNavigate(dashboardRoute); onClose() },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Dashboard,
                                    contentDescription = dashboardTitle,
                                    tint = MarketPrimaryNavy,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    dashboardTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.5.sp,
                                    color = MarketPrimaryNavy,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = MarketPrimaryNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketSidebarHeader(onClose: () -> Unit, showCloseButton: Boolean = true) {
    val strings = LocalRoomifyStrings.current
    val localizationManager = LocalLocalizationManager.current
    val currentLang = localizationManager.currentLanguage

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(listOf(MarketPrimaryNavy, MarketPrimaryNavy.copy(alpha = 0.85f))),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            )
            .statusBarsPadding()
            .padding(top = 18.dp, bottom = 20.dp, start = 20.dp, end = 20.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(end = 40.dp),
            horizontalAlignment = Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Start
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Storefront,
                        contentDescription = "Roomify Market Logo",
                        tint = Color.White,
                        modifier = Modifier.size(22.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        text = "ROOMIFY",
                        color = Color.White,
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Black,
                        letterSpacing = 1.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "Market Dashboard",
                        color = MarketAmberAccent,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.furnishYourSpace,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(14.dp))

            // Interactive Language Selector Toggle (Swahili / English)
            Surface(
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.35f))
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
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { localizationManager.changeLanguage(Language.SWAHILI) },
                        color = swBg,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = if (isSwahili) MarketPrimaryNavy else Color.White.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text("SW", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                            Text(
                                "Kiswahili",
                                fontSize = 11.sp,
                                fontWeight = if (isSwahili) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSwahili) MarketPrimaryNavy else Color.White
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { localizationManager.changeLanguage(Language.ENGLISH) },
                        color = enBg,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Surface(
                                color = if (!isSwahili) MarketPrimaryNavy else Color.White.copy(alpha = 0.3f),
                                shape = RoundedCornerShape(4.dp)
                            ) {
                                Text("EN", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                            }
                            Text(
                                "English",
                                fontSize = 11.sp,
                                fontWeight = if (!isSwahili) FontWeight.Bold else FontWeight.Medium,
                                color = if (!isSwahili) MarketPrimaryNavy else Color.White
                            )
                        }
                    }
                }
            }
        }

        // Circular vector close button (36.dp) - Hidden on desktop, shown on mobile drawer view
        if (showCloseButton) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.16f), CircleShape)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Close",
                    tint = Color.White,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun MarketFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val animatedBg by animateColorAsState(if (selected) MarketPrimaryNavy else Color(0xFFF1F5F9))
    val animatedText by animateColorAsState(if (selected) Color.White else MarketTextDarkGray)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(10.dp),
        color = animatedBg,
        border = BorderStroke(1.dp, if (selected) MarketPrimaryNavy else Color(0xFFCBD5E1))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (selected) {
                Box(
                    modifier = Modifier
                        .size(14.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(Color.White),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        tint = MarketPrimaryNavy,
                        modifier = Modifier.size(11.dp)
                    )
                }
            }
            Text(
                label,
                fontSize = 12.sp,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = animatedText
            )
        }
    }
}
