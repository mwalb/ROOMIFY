package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.hoverable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsHoveredAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.layout.ContentScale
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
import org.com.model.initials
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
        .replace(",", "")
        .trim()
    if (clean.isBlank()) return null
    return when {
        clean.lowercase().endsWith("k") -> clean.dropLast(1).toDoubleOrNull()?.let { it * 1_000.0 }
        clean.lowercase().endsWith("m") -> clean.dropLast(1).toDoubleOrNull()?.let { it * 1_000_000.0 }
        else -> clean.toDoubleOrNull()
    }
}

fun MarketSection.localizedLabel(strings: RoomifyStrings): String = when (this) {
    MarketSection.OVERVIEW -> strings.marketNavOverview
    MarketSection.PRODUCTS -> strings.marketNavProducts
    MarketSection.SHOPS -> strings.marketNavShopsMafundi
    MarketSection.MARKET_MAP -> strings.marketNavMap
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

@OptIn(ExperimentalLayoutApi::class)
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
    onSellOrRegisterFundi: () -> Unit,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    onClose: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var draft by remember(filterState) { mutableStateOf(filterState) }
    var locationSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSuggestions by remember { mutableStateOf(false) }

    val hasUnappliedEdits = draft != filterState
    val showFilterActionRow = activeSection == MarketSection.PRODUCTS ||
        activeSection == MarketSection.MARKET_MAP ||
        hasUnappliedEdits ||
        draft.hasActiveFilters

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
            // 1. Top Rounded-Bottom Navy Header (exact clone of RoomifySidebar header)
            MarketSidebarHeader(onClose = onClose)

            // 2. Scrollable White / Neutral Body
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Navigation Tabs (Compact Pill Strip at Top of Body)
                val navItems = buildList {
                    add(Triple(MarketSection.OVERVIEW, strings.marketNavOverview, Icons.Rounded.Dashboard))
                    add(Triple(MarketSection.PRODUCTS, strings.marketNavProducts, Icons.Rounded.Chair))
                    add(Triple(MarketSection.SHOPS, strings.marketNavShopsMafundi, Icons.Rounded.Handyman))
                    add(Triple(MarketSection.MARKET_MAP, strings.marketNavMap, Icons.Rounded.Map))
                    add(Triple(MarketSection.AI_ARRANGER, strings.marketNavAiVisualizer, Icons.Rounded.AutoAwesome))
                    if (user?.canManageMarketplace() == true) {
                        val isFundi = user.isFundi()
                        val label = if (isFundi) "${strings.marketNavFundiWorkspace} ($myListingsCount)"
                        else "${strings.marketNavSellerWorkspace} ($myListingsCount)"
                        add(Triple(MarketSection.MY_LISTINGS, label, if (isFundi) Icons.Rounded.Handyman else Icons.Rounded.Storefront))
                    }
                }

                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    navItems.forEach { (section, label, icon) ->
                        MarketSidebarNavPill(
                            label = label,
                            icon = icon,
                            isActive = activeSection == section,
                            onClick = { onSelectSection(section) }
                        )
                    }
                }

                // Nearby Me Full-Width Outlined Button (exact clone of RoomifySidebar)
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

                // Search / Preferences Card (exact clone of RoomifySidebar Preferences card)
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(
                            strings.preferences,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF111827)
                        )

                        // Location input
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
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
                                                strings.marketLocationPlaceholder,
                                                color = Color(0xFF9CA3AF),
                                                fontSize = 12.5.sp,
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
                                modifier = Modifier.fillMaxWidth().heightIn(max = 150.dp),
                                shape = RoundedCornerShape(12.dp),
                                color = Color.White,
                                shadowElevation = 4.dp,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                            ) {
                                LazyColumn(modifier = Modifier.fillMaxWidth()) {
                                    items(locationSuggestions) { suggestion ->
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
                                            Text(suggestion, fontSize = 12.5.sp, color = Color(0xFF334155))
                                        }
                                    }
                                }
                            }
                        }

                        // What are you looking for? chips
                        Text(
                            strings.whatAreYouLookingFor,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MarketTextDarkGray
                        )
                        val lookingForOptions = listOf(
                            "ALL" to strings.all,
                            "READY_MADE" to strings.marketChipReadyMade,
                            "CUSTOM_FUNDI" to strings.marketChipCustomFundi,
                            "USED_MOVING_OUT" to strings.marketChipUsedMovingOut,
                            "SHOPS" to strings.marketChipShops,
                            "MAFUNDI" to strings.marketChipMafundi
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            lookingForOptions.forEach { (key, label) ->
                                MarketCompactChip(
                                    label = label,
                                    selected = draft.lookingFor.equals(key, ignoreCase = true),
                                    onClick = { draft = draft.copy(lookingFor = key) }
                                )
                            }
                        }

                        // Category chips
                        Text(
                            strings.category,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MarketTextDarkGray
                        )
                        val categoryOptions = listOf(
                            "ALL" to strings.all,
                            "BEDS" to strings.catBedsMattresses,
                            "SOFAS" to strings.catSofasSeating,
                            "TABLES" to strings.catTablesDesks,
                            "WARDROBES" to strings.catWardrobesStorage,
                            "CURTAINS" to strings.catCurtainsCarpets,
                            "KITCHENWARE" to strings.catKitchenware
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            categoryOptions.forEach { (key, label) ->
                                MarketCompactChip(
                                    label = label,
                                    selected = draft.selectedCategory.equals(key, ignoreCase = true),
                                    onClick = { draft = draft.copy(selectedCategory = key) }
                                )
                            }
                        }

                        // Max budget input (TZS)
                        Text(
                            strings.maxBudget,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MarketTextDarkGray
                        )
                        Surface(
                            modifier = Modifier.fillMaxWidth().height(46.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text("TZS", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = MarketPrimaryNavy)
                                Spacer(Modifier.width(8.dp))
                                BasicTextField(
                                    value = draft.maxBudgetInput,
                                    onValueChange = { draft = draft.copy(maxBudgetInput = it) },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    textStyle = TextStyle(color = Color(0xFF111827), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    decorationBox = { inner ->
                                        if (draft.maxBudgetInput.isEmpty()) {
                                            Text(strings.marketBudgetShortPlaceholder, color = Color(0xFF9CA3AF), fontSize = 12.5.sp)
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

                        // Trust & Delivery multi-select chips
                        Text(
                            strings.marketTrustAndDelivery,
                            fontSize = 12.5.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = MarketTextDarkGray
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            MarketCompactChip(
                                label = strings.marketChipVerifiedShop,
                                selected = draft.verifiedOnly,
                                onClick = { draft = draft.copy(verifiedOnly = !draft.verifiedOnly) }
                            )
                            MarketCompactChip(
                                label = strings.marketChipFreeDelivery,
                                selected = draft.freeDeliveryOnly,
                                onClick = { draft = draft.copy(freeDeliveryOnly = !draft.freeDeliveryOnly) }
                            )
                            MarketCompactChip(
                                label = strings.marketChipPayOnDelivery,
                                selected = draft.payOnDeliveryOnly,
                                onClick = { draft = draft.copy(payOnDeliveryOnly = !draft.payOnDeliveryOnly) }
                            )
                            MarketCompactChip(
                                label = strings.marketChipInstallments,
                                selected = draft.installmentsOnly,
                                onClick = { draft = draft.copy(installmentsOnly = !draft.installmentsOnly) }
                            )
                        }
                    }
                }

                // Bottom-of-Scroll Symmetrical ROOMS HUB Switcher Card (mirrors FURNITURE HUB card in RoomifySidebar)
                Surface(
                    onClick = onBackToRooms,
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
                                Icons.Default.HomeWork,
                                contentDescription = strings.backToRoomsTitle,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.marketRoomsHubLabel,
                                fontWeight = FontWeight.Black,
                                fontSize = 10.sp,
                                color = Color(0xFF3949AB),
                                letterSpacing = 0.6.sp
                            )
                            Text(
                                strings.backToRoomsTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = MarketPrimaryNavy
                            )
                            Text(
                                strings.backToRoomsSubtitle,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 11.5.sp,
                                color = Color(0xFF283593)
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

            // 3. Sticky Bottom Footer (mirrors RoomifySidebar footer)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (showFilterActionRow) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Button(
                                onClick = {
                                    showSuggestions = false
                                    onApplyFilters(draft)
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MarketPrimaryNavy),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    strings.applyFilter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    draft = MarketFilterState()
                                    showSuggestions = false
                                    onClearFilters()
                                },
                                modifier = Modifier.weight(1f).height(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.5.dp, MarketPrimaryNavy),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = MarketPrimaryNavy),
                                contentPadding = PaddingValues(horizontal = 8.dp)
                            ) {
                                Text(
                                    strings.clearFilter,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Button(
                            onClick = onSellOrRegisterFundi,
                            modifier = Modifier.fillMaxWidth().height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MarketAmberAccent,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                strings.sellOrRegisterFundiCta,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    } else {
                        Button(
                            onClick = onSellOrRegisterFundi,
                            modifier = Modifier.fillMaxWidth().height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MarketPrimaryNavy,
                                contentColor = Color.White
                            ),
                            contentPadding = PaddingValues(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Rounded.AddBusiness, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                strings.sellOrRegisterFundiCta,
                                fontWeight = FontWeight.Bold,
                                fontSize = 12.5.sp,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }

            // Bottom-most utility link row (exact clone of RoomifySidebar)
            HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .padding(14.dp),
                contentAlignment = Alignment.Center
            ) {
                if (user == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onNavigate("login"); onClose() },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MarketPrimaryNavy)
                        ) {
                            Text(strings.login, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, maxLines = 1)
                        }

                        OutlinedButton(
                            onClick = { onNavigate("market_register"); onClose() },
                            modifier = Modifier.weight(1f).height(42.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, MarketPrimaryNavy),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MarketPrimaryNavy)
                        ) {
                            Text(strings.loginRegister, fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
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

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Surface(
                            onClick = { onNavigate(dashboardRoute); onClose() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = MarketPrimaryNavy
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Dashboard,
                                    contentDescription = dashboardTitle,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    dashboardTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.5.sp,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onNavigate("profile"); onClose() }
                                .padding(vertical = 2.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MarketPrimaryNavy.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!user.profileImage.isNullOrBlank()) {
                                    RoomifyImage(
                                        url = user.profileImage,
                                        contentDescription = user.name,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        fallbackContent = {
                                            Text(user.initials, color = MarketPrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    )
                                } else {
                                    Text(user.initials, color = MarketPrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name, fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color(0xFF111827), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(strings.accountSettings, fontSize = 11.5.sp, fontWeight = FontWeight.Medium, color = MarketTextDarkGray, maxLines = 1)
                            }
                            IconButton(onClick = { onLogout(); onClose() }) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = strings.logout, tint = Color.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketSidebarHeader(onClose: () -> Unit) {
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
            .padding(top = 28.dp, bottom = 20.dp, start = 18.dp, end = 18.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Rounded.Chair,
                        contentDescription = strings.marketTitle,
                        tint = Color.White,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = strings.marketTitle,
                    color = Color.White,
                    fontSize = 21.sp,
                    fontWeight = FontWeight.Black,
                    maxLines = 1
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.marketSidebarSubtitle,
                color = Color.White.copy(alpha = 0.95f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.Medium
            )

            Spacer(Modifier.height(12.dp))

            // Kiswahili / English pill toggle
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
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { localizationManager.changeLanguage(Language.SWAHILI) },
                        color = if (isSwahili) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("TZ", fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (isSwahili) MarketPrimaryNavy else Color.White)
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
                        color = if (!isSwahili) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("EN", fontSize = 10.sp, fontWeight = FontWeight.Black, color = if (!isSwahili) MarketPrimaryNavy else Color.White)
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

        IconButton(
            onClick = onClose,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(32.dp)
                .background(Color.White.copy(alpha = 0.2f), CircleShape)
        ) {
            Icon(
                Icons.Default.Close,
                contentDescription = strings.closeLabel,
                tint = Color.White,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@Composable
private fun MarketSidebarNavPill(
    label: String,
    icon: ImageVector,
    isActive: Boolean,
    onClick: () -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isHovered by interactionSource.collectIsHoveredAsState()
    val containerColor = when {
        isActive -> MarketPrimaryNavy
        isHovered -> Color(0xFFE8EAF6)
        else -> Color.White
    }
    val borderColor = when {
        isActive -> MarketPrimaryNavy
        isHovered -> MarketPrimaryNavy.copy(alpha = 0.45f)
        else -> Color(0xFFCBD5E1)
    }
    val contentColor = if (isActive) Color.White else MarketTextDarkGray

    Surface(
        modifier = Modifier
            .hoverable(interactionSource)
            .clip(RoundedCornerShape(999.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(999.dp),
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (isActive) 2.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 11.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(icon, contentDescription = null, tint = contentColor, modifier = Modifier.size(14.dp))
            Text(
                text = label,
                color = contentColor,
                fontSize = 11.5.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun MarketCompactChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(10.dp),
        color = if (selected) MarketPrimaryNavy else Color(0xFFF1F5F9),
        border = BorderStroke(
            1.dp,
            if (selected) MarketPrimaryNavy else Color(0xFFCBD5E1)
        )
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = if (selected) Color.White else MarketTextDarkGray,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}
