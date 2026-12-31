package org.com.ui.components

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Login
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.ui.layout.ContentScale
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.com.i18n.LocalRoomifyStrings
import org.com.model.User
import org.com.model.isTenant
import org.com.model.isOwner
import org.com.model.isDalali
import org.com.model.isFundi
import org.com.model.isFurnitureSeller
import org.com.model.isAdmin
import org.com.model.isSuperAdmin
import org.com.model.initials
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.util.*

private val PrimaryColor = Color(0xFF1A237E)
private val BackgroundGray = Color(0xFFF1F5F9)
private val TextDarkGray = Color(0xFF374151)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RoomifySidebar(
    user: User?,
    onNavigate: (String) -> Unit,
    onLogout: () -> Unit,
    onSearch: (type: String?, area: String?, maxPrice: Double?, status: String?) -> Boolean,
    onClose: () -> Unit,
    onMyLocationClick: (() -> Unit)? = null,
    showCloseButton: Boolean = true
) {
    var locationInput by remember { mutableStateOf("") }
    var locationSuggestions by remember { mutableStateOf<List<String>>(emptyList()) }
    var showSuggestions by remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()
    val strings = LocalRoomifyStrings.current

    LaunchedEffect(locationInput) {
        if (locationInput.isNotBlank()) {
            try {
                locationSuggestions = RoomifyApi.getLocationSuggestions(locationInput)
                showSuggestions = locationSuggestions.isNotEmpty()
            } catch (e: Exception) {
                locationSuggestions = emptyList()
                showSuggestions = false
            }
        } else {
            locationSuggestions = emptyList()
            showSuggestions = false
        }
    }
    var selectedType by remember { mutableStateOf("ALL") }
    var budgetInput by remember { mutableStateOf("") }
    var selectedStatus by remember { mutableStateOf("ALL") }
    var showNoResults by remember { mutableStateOf(false) }

    val applyFilter = {
        val area = locationInput.trim().ifBlank { null }
        val type = if (selectedType.uppercase() == "ALL") null else selectedType

        val cleanBudget = budgetInput.replace("TZS", "", ignoreCase = true)
            .replace("USD", "", ignoreCase = true)
            .replace("$", "")
            .replace(",", "")
            .trim()
        val parsedBudget = when {
            cleanBudget.lowercase().endsWith("k") -> {
                cleanBudget.dropLast(1).toDoubleOrNull()?.let { it * 1_000.0 }
            }
            cleanBudget.lowercase().endsWith("m") -> {
                cleanBudget.dropLast(1).toDoubleOrNull()?.let { it * 1_000_000.0 }
            }
            else -> cleanBudget.toDoubleOrNull()
        }
        val parsedBudgetTzs = parsedBudget?.let { CurrencyManager.convertActiveToTzs(it) }

        val status = if (selectedStatus.uppercase() == "ALL") null else selectedStatus

        val hasMatches = onSearch(type, area, parsedBudgetTzs, status)
        showNoResults = !hasMatches
        onClose()
    }

    val clearFilter = {
        locationInput = ""
        selectedType = "ALL"
        budgetInput = ""
        selectedStatus = "ALL"
        showNoResults = false
        onSearch(null, null, null, null)
    }

    Surface(
        modifier = Modifier.fillMaxWidth().fillMaxHeight(),
        color = org.com.ui.theme.RoomifyColors.Background
    ) {
        Column(
            modifier = Modifier.fillMaxSize().roomifyAmbientBackground(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // 1. Header Section with Language Switcher
            SidebarHeader(onClose = onClose, showCloseButton = showCloseButton)
            
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                val activePromo = rememberActiveSeasonalCampaign("HOME_SIDEBAR")
                var promoDismissed by remember(activePromo?.id) { mutableStateOf(false) }

                if (activePromo != null && !promoDismissed) {
                    SeasonalPromoBanner(
                        campaign = activePromo,
                        compact = true,
                        dismissible = true,
                        onDismiss = { promoDismissed = true },
                        onActionClick = { campaign ->
                            val target = campaign.targetRoute
                            if (!target.isNullOrBlank() && !target.equals("map", ignoreCase = true)) {
                                onClose()
                                onNavigate(target)
                            } else {
                                onClose()
                            }
                        }
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // 1. Nearby Me Button
                OutlinedButton(
                    onClick = {
                        onMyLocationClick?.invoke()
                        onClose()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.5.dp, PrimaryColor),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryColor)
                ) {
                    Text(
                        text = strings.nearbyMe,
                        fontWeight = FontWeight.Bold,
                        fontSize = 14.sp,
                        color = PrimaryColor
                    )
                }

                Spacer(Modifier.height(20.dp))

                // 4. Preferences Card
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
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

                        // Location Field
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                BasicTextField(
                                    value = locationInput,
                                    onValueChange = { locationInput = it },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    decorationBox = { inner ->
                                        if (locationInput.isEmpty()) {
                                            Text(strings.location, color = Color(0xFF9CA3AF), fontSize = 13.sp)
                                        }
                                        inner()
                                    }
                                )
                                if (locationInput.isNotEmpty()) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = Color.Gray,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { locationInput = "" }
                                    )
                                }
                            }
                        }

                        if (showSuggestions && locationSuggestions.isNotEmpty()) {
                            Spacer(Modifier.height(4.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth().heightIn(max = 160.dp),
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
                                                    locationInput = suggestion
                                                    showSuggestions = false
                                                }
                                                .padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.LocationOn, null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text(suggestion, fontSize = 13.sp, color = Color.DarkGray)
                                        }
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // What are you looking for?
                        Text(
                            strings.whatAreYouLookingFor,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDarkGray,
                            modifier = Modifier.padding(bottom = 8.dp).align(Alignment.Start)
                        )

                        val propertyTypes = listOf(
                            "ALL" to strings.all,
                            "Single Room" to strings.singleRoom,
                            "Self-Contained" to strings.selfContained,
                            "Apartment" to strings.apartment,
                            "House" to strings.house,
                            "Office / Frame" to strings.officeFrame
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            propertyTypes.forEach { (typeKey, typeLabel) ->
                                val isSelected = selectedType.equals(typeKey, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedType = typeKey },
                                    label = { Text(typeLabel, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrimaryColor,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0xFFF1F5F9),
                                        labelColor = TextDarkGray
                                    )
                                )
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Max Budget Field
                        Text(
                            strings.maxBudget,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDarkGray,
                            modifier = Modifier.padding(bottom = 8.dp).align(Alignment.Start)
                        )
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp),
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp)
                            ) {
                                Text(
                                    text = CurrencyManager.selectedCurrency.name,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryColor
                                )
                                Spacer(Modifier.width(8.dp))
                                BasicTextField(
                                    value = budgetInput,
                                    onValueChange = { budgetInput = it.filter { c -> c.isDigit() } },
                                    modifier = Modifier.weight(1f),
                                    singleLine = true,
                                    visualTransformation = CurrencyVisualTransformation(),
                                    textStyle = TextStyle(color = Color(0xFF111827), fontSize = 13.sp, fontWeight = FontWeight.Medium),
                                    decorationBox = { inner ->
                                        if (budgetInput.isEmpty()) {
                                            val ph = strings.marketMaxPricePlaceholder
                                            Text(ph, color = Color(0xFF9CA3AF), fontSize = 13.sp)
                                        }
                                        inner()
                                    }
                                )
                                if (budgetInput.isNotEmpty()) {
                                    Icon(
                                        Icons.Default.Close,
                                        contentDescription = "Clear",
                                        tint = Color.Gray,
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clickable { budgetInput = "" }
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Status Section
                        Text(
                            strings.status,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDarkGray,
                            modifier = Modifier.padding(bottom = 8.dp).align(Alignment.Start)
                        )

                        val statusOptions = listOf(
                            "ALL" to strings.all,
                            "AVAILABLE" to strings.available,
                            "PENDING" to strings.pending,
                            "RENTED" to strings.rented
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            statusOptions.forEach { (statusKey, statusLabel) ->
                                val isSelected = selectedStatus.equals(statusKey, ignoreCase = true)
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedStatus = statusKey },
                                    label = { Text(statusLabel, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = PrimaryColor,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0xFFF1F5F9),
                                        labelColor = TextDarkGray
                                    )
                                )
                            }
                        }

                        if (showNoResults) {
                            Spacer(Modifier.height(14.dp))
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFFEF2F2),
                                border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(
                                        strings.noPropertiesFound,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF991B1B),
                                        fontSize = 14.sp
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        strings.tryChangingFilters,
                                        color = Color(0xFF7F1D1D),
                                        fontSize = 12.sp,
                                        textAlign = androidx.compose.ui.text.style.TextAlign.Center
                                    )
                                    Spacer(Modifier.height(12.dp))
                                    Button(
                                        onClick = { clearFilter() },
                                        colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFDC2626)),
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                                    ) {
                                        Text(strings.clearFilters, color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    }
                }

                Spacer(Modifier.height(24.dp))

                // 4b. Find a Verified Fundi & My Service Requests
                Surface(
                    onClick = { onNavigate("find_fundi"); onClose() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = org.com.ui.theme.RoomifyColors.Surface,
                    border = BorderStroke(1.5.dp, org.com.ui.theme.RoomifyColors.Primary.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(org.com.ui.theme.RoomifyColors.Primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Build,
                                contentDescription = strings.findFundiTitle,
                                tint = org.com.ui.theme.RoomifyColors.Surface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.findFundiTitle,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = org.com.ui.theme.RoomifyColors.Primary
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                strings.findFundiSubtitle,
                                fontWeight = FontWeight.Medium,
                                fontSize = 11.5.sp,
                                color = org.com.ui.theme.RoomifyColors.TextSecondary,
                                maxLines = 2
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = org.com.ui.theme.RoomifyColors.Primary
                        )
                    }
                }

                if (user != null) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = { onNavigate("my_service_requests"); onClose() },
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = org.com.ui.theme.RoomifyColors.SurfaceTint,
                        border = BorderStroke(1.dp, org.com.ui.theme.RoomifyColors.CardBorder)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Assignment,
                                contentDescription = strings.myServiceRequests,
                                tint = org.com.ui.theme.RoomifyColors.Secondary,
                                modifier = Modifier.size(22.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                strings.myServiceRequests,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = org.com.ui.theme.RoomifyColors.TextStrong,
                                modifier = Modifier.weight(1f)
                            )
                            Icon(
                                Icons.Default.ChevronRight,
                                contentDescription = null,
                                tint = org.com.ui.theme.RoomifyColors.TextMuted
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 5. AI Panga Chumba Banner
                Surface(
                    onClick = { onNavigate("ai_arranger"); onClose() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFF3E8FF),
                    border = BorderStroke(1.5.dp, Color(0xFF7E22CE).copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color(0xFF7E22CE)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.AutoAwesome,
                                contentDescription = strings.aiRoomArranger,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.aiRoomArranger,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = Color(0xFF581C87)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                "Panga chumba na samani kwa AI",
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFF6B21A8)
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = Color(0xFF7E22CE)
                        )
                    }
                }

                Spacer(Modifier.height(12.dp))

                // 6. Furniture Hub Banner at the Bottom
                Surface(
                    onClick = { onNavigate("furniture_shops"); onClose() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    color = Color(0xFFE8EAF6),
                    border = BorderStroke(1.5.dp, PrimaryColor.copy(alpha = 0.25f))
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(PrimaryColor),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.Chair,
                                contentDescription = strings.furnitureHub,
                                tint = Color.White,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                strings.furnitureHub,
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp,
                                color = PrimaryColor
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                strings.furnishYourSpace,
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 12.sp,
                                color = Color(0xFF283593)
                            )
                        }
                        Icon(
                            Icons.Default.ChevronRight,
                            contentDescription = null,
                            tint = PrimaryColor
                        )
                    }
                }
            }

            // Static APPLY FILTER & CLEAR FILTER Bar (Always visible without scrolling down)
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 8.dp,
                border = BorderStroke(1.dp, Color(0xFFE2E8F0))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Button(
                        onClick = { applyFilter() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                    ) {
                        Text(
                            strings.applyFilter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 0.5.sp
                        )
                    }

                    OutlinedButton(
                        onClick = { clearFilter() },
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp),
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(1.5.dp, PrimaryColor),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryColor)
                    ) {
                        Text(
                            strings.clearFilter,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            letterSpacing = 0.5.sp
                        )
                    }
                }
            }

            // Footer (Login / Register / Profile)
            HorizontalDivider(color = Color(0xFFEEEEEE), thickness = 1.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.White)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(16.dp),
                contentAlignment = Alignment.Center
            ) {
                if (user == null) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Button(
                            onClick = { onNavigate("login"); onClose() },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                        ) {
                            Text(strings.login, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        OutlinedButton(
                            onClick = { onNavigate("register"); onClose() },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.5.dp, PrimaryColor),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryColor)
                        ) {
                            Text(strings.loginRegister, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                } else {
                    val (dashboardTitle, dashboardRoute) = when {
                        user.isOwner() -> "Owner Dashboard" to "ownerdashboard"
                        user.isDalali() -> "Dalali Dashboard" to "dalalidashboard"
                        user.isFundi() -> "Fundi Workspace" to "fundi_dashboard"
                        user.isFurnitureSeller() -> "Seller Dashboard" to "seller_dashboard"
                        user.isAdmin() || user.isSuperAdmin() -> "Admin Dashboard" to "admindashboard"
                        else -> "Dashboard" to "tenant"
                    }

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Surface(
                            onClick = { onNavigate(dashboardRoute); onClose() },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = PrimaryColor
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.Dashboard,
                                    contentDescription = dashboardTitle,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Text(
                                    dashboardTitle,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color.White,
                                    modifier = Modifier.weight(1f)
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
                                .padding(vertical = 4.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(PrimaryColor.copy(alpha = 0.12f)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!user.profileImage.isNullOrBlank()) {
                                    RoomifyImage(
                                        url = user.profileImage,
                                        contentDescription = "Profile Picture",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize(),
                                        fallbackContent = {
                                            Text(user.initials, color = PrimaryColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    )
                                } else {
                                    Text(user.initials, color = PrimaryColor, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(user.name, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF111827))
                                Spacer(Modifier.height(2.dp))
                                Text(strings.accountSettings, fontSize = 12.sp, fontWeight = FontWeight.Medium, color = TextDarkGray)
                            }
                            IconButton(onClick = { onLogout(); onClose() }) {
                                Icon(Icons.AutoMirrored.Filled.Logout, contentDescription = "Logout", tint = Color.Red, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SidebarHeader(
    onClose: () -> Unit,
    showCloseButton: Boolean = true
) {
    val strings = LocalRoomifyStrings.current
    val localizationManager = org.com.i18n.LocalLocalizationManager.current
    val currentLang = localizationManager.currentLanguage

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                brush = Brush.verticalGradient(listOf(PrimaryColor, PrimaryColor.copy(alpha = 0.85f))),
                shape = RoundedCornerShape(bottomStart = 24.dp, bottomEnd = 24.dp)
            )
            .statusBarsPadding()
            .padding(top = 18.dp, bottom = 20.dp, start = 20.dp, end = 20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                        .border(1.dp, Color.White.copy(alpha = 0.4f), RoundedCornerShape(12.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.HomeWork,
                        contentDescription = "Roomify Logo",
                        tint = Color.White,
                        modifier = Modifier.size(24.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Text(
                    text = "Roomify",
                    color = Color.White,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Black
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                text = strings.yourLivingSpacePartner,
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
                    val isSwahili = currentLang == org.com.i18n.Language.SWAHILI
                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { localizationManager.changeLanguage(org.com.i18n.Language.SWAHILI) },
                        color = if (isSwahili) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("🇹🇿", fontSize = 12.sp)
                            Text(
                                "Kiswahili",
                                fontSize = 11.sp,
                                fontWeight = if (isSwahili) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSwahili) PrimaryColor else Color.White
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .clip(RoundedCornerShape(16.dp))
                            .clickable { localizationManager.changeLanguage(org.com.i18n.Language.ENGLISH) },
                        color = if (!isSwahili) Color.White else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text("🇬🇧", fontSize = 12.sp)
                            Text(
                                "English",
                                fontSize = 11.sp,
                                fontWeight = if (!isSwahili) FontWeight.Bold else FontWeight.Medium,
                                color = if (!isSwahili) PrimaryColor else Color.White
                            )
                        }
                    }
                }
            }
        }
        if (showCloseButton) {
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(36.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Text("✕", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 15.sp)
            }
        }
    }
}
