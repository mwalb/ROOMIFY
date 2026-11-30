package org.com.ui

import androidx.compose.animation.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.com.model.MarketMapMarker
import org.com.model.Shop
import org.com.model.Furniture
import org.com.network.RoomifyApi

private val MarketAmber = Color(0xFFD97706)
private val MarketAmberDark = Color(0xFFB45309)
private val MarketNavy = Color(0xFF142170)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketMapScreen(
    onBackToMarketDashboard: () -> Unit,
    onViewShop: (Long) -> Unit,
    onViewFurniture: (Long) -> Unit
) {
    val scope = rememberCoroutineScope()

    var searchQuery by remember { mutableStateOf("") }
    var selectedListingType by remember { mutableStateOf("ALL") }
    var selectedCategory by remember { mutableStateOf("Zote") }
    var selectedArea by remember { mutableStateOf("All Areas") }
    var maxBudgetInput by remember { mutableStateOf("") }
    var verifiedOnly by remember { mutableStateOf(false) }
    var boostedOnly by remember { mutableStateOf(false) }

    var markers by remember { mutableStateOf<List<MarketMapMarker>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var selectedMarker by remember { mutableStateOf<MarketMapMarker?>(null) }
    var isFilterSidebarOpen by remember { mutableStateOf(true) }

    fun loadMarkers() {
        scope.launch {
            isLoading = true
            try {
                val budget = maxBudgetInput.toDoubleOrNull()
                val areaFilter = if (selectedArea == "All Areas") searchQuery.ifBlank { null } else selectedArea
                val res = RoomifyApi.getMarketMapMarkers(
                    listingType = selectedListingType,
                    category = if (selectedCategory == "Zote") null else selectedCategory,
                    maxBudget = budget,
                    verifiedOnly = verifiedOnly,
                    boostedOnly = boostedOnly,
                    area = areaFilter
                )
                if (res.success && res.data != null) {
                    markers = res.data
                }
            } catch (e: Exception) {
                println("MarketMap: Error loading markers: ${e.message}")
            } finally {
                isLoading = false
            }
        }
    }

    LaunchedEffect(selectedListingType, selectedCategory, selectedArea, verifiedOnly, boostedOnly) {
        loadMarkers()
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(Color(0xFFF8FAFC))) {
        val width = maxWidth
        val isMobile = width < 600.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // Top Header Bar
            Surface(
                modifier = Modifier.fillMaxWidth(),
                color = Color.White,
                shadowElevation = 2.dp
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onBackToMarketDashboard,
                            modifier = Modifier
                                .size(36.dp)
                                .background(MarketAmber.copy(alpha = 0.12f), CircleShape)
                        ) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back to Market Dashboard", tint = MarketAmber)
                        }
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                "Ramani ya Maduka & Bidhaa",
                                fontSize = if (isMobile) 16.sp else 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )
                            Text(
                                "Market Map • Maduka, Mafundi & Bidhaa Tanzania",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = MarketAmber
                            )
                        }
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = onBackToMarketDashboard,
                            colors = ButtonDefaults.buttonColors(containerColor = MarketAmber),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Default.Dashboard, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(if (isMobile) "Dashboard" else "Back to Market Dashboard", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            Row(modifier = Modifier.weight(1f).fillMaxWidth()) {
                // Persistent Left Filter Drawer (Desktop / Tablet)
                if (!isMobile && isFilterSidebarOpen) {
                    Surface(
                        modifier = Modifier
                            .width(300.dp)
                            .fillMaxHeight(),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 1.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(16.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text("Market Map Filters", fontWeight = FontWeight.Black, fontSize = 16.sp, color = MarketNavy)

                            // 1. Listing Type Filter
                            Text("Aina ya Tangazo (Listing Type)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            val listingTypes = listOf(
                                "ALL" to "Zote",
                                "SHOPS" to "Maduka",
                                "FUNDI" to "Mafundi & Huduma",
                                "ITEMS" to "Bidhaa"
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                listingTypes.forEach { (typeKey, typeLabel) ->
                                    val isSelected = selectedListingType.equals(typeKey, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedListingType = typeKey },
                                        color = if (isSelected) MarketAmber.copy(alpha = 0.15f) else Color.Transparent,
                                        border = if (isSelected) BorderStroke(1.dp, MarketAmber) else null
                                    ) {
                                        Text(
                                            typeLabel,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MarketAmberDark else Color(0xFF475569),
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 2. Category Filter
                            Text("Aina ya Bidhaa/Huduma", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            val categories = listOf("Zote", "Samani", "Mapambo", "Maua na Mimea", "Taa na Mwanga", "Vifaa vya Nyumbani", "Huduma")
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                categories.forEach { cat ->
                                    val isSelected = selectedCategory.equals(cat, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedCategory = cat },
                                        color = if (isSelected) MarketAmber.copy(alpha = 0.15f) else Color.Transparent,
                                        border = if (isSelected) BorderStroke(1.dp, MarketAmber) else null
                                    ) {
                                        Text(
                                            cat,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MarketAmberDark else Color(0xFF475569),
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 3. Eneo / Area Filter
                            Text("Eneo (Tanzanian Area)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF334155))
                            val areas = listOf("All Areas", "Kariakoo", "Mwenge", "Sinza", "Mikocheni", "Kinondoni", "UDSM", "Masaki", "Mbezi Beach", "Arusha", "Mwanza")
                            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                areas.forEach { areaItem ->
                                    val isSelected = selectedArea.equals(areaItem, ignoreCase = true)
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(8.dp))
                                            .clickable { selectedArea = areaItem },
                                        color = if (isSelected) MarketAmber.copy(alpha = 0.15f) else Color.Transparent,
                                        border = if (isSelected) BorderStroke(1.dp, MarketAmber) else null
                                    ) {
                                        Text(
                                            areaItem,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            color = if (isSelected) MarketAmberDark else Color(0xFF475569),
                                            fontSize = 13.sp,
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                        )
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFF1F5F9))

                            // 4. Checkbox Filters: Verified & Boosted Only
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { verifiedOnly = !verifiedOnly },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = verifiedOnly,
                                    onCheckedChange = { verifiedOnly = it },
                                    colors = CheckboxDefaults.colors(checkedColor = MarketAmber)
                                )
                                Text("Verified Sellers Only", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth().clickable { boostedOnly = !boostedOnly },
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = boostedOnly,
                                    onCheckedChange = { boostedOnly = it },
                                    colors = CheckboxDefaults.colors(checkedColor = MarketAmber)
                                )
                                Text("Sponsored / Boosted Only", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                            }

                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = { loadMarkers() },
                                modifier = Modifier.fillMaxWidth().height(44.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = MarketAmber),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Apply Market Filters", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }

                // Main Map & List Area
                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    if (isLoading) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth(), color = MarketAmber)
                    }

                    // Content List / Marker Results Header
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                "Matokeo kwenye Ramani (${markers.size})",
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                color = MarketNavy
                            )

                            if (isMobile) {
                                TextButton(onClick = { loadMarkers() }) {
                                    Text("Refresh Map", color = MarketAmberDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }

                    // Markers List / Grid View
                    LazyColumn(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(markers) { m ->
                            MarketMarkerCard(
                                marker = m,
                                onClick = {
                                    selectedMarker = m
                                    if (m.type == "ITEM") {
                                        m.id.removePrefix("item_").toLongOrNull()?.let { onViewFurniture(it) }
                                    } else if (m.shopId != null) {
                                        onViewShop(m.shopId)
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MarketMarkerCard(
    marker: MarketMapMarker,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(54.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(MarketAmber.copy(alpha = 0.12f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = when (marker.type) {
                        "FUNDI" -> Icons.Rounded.Handyman
                        "ITEM" -> Icons.Rounded.Chair
                        else -> Icons.Rounded.Storefront
                    },
                    contentDescription = null,
                    tint = MarketAmber,
                    modifier = Modifier.size(26.dp)
                )
            }

            Spacer(Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(marker.name, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                    if (marker.verified) {
                        Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(4.dp)) {
                            Text("✔ Verified", color = Color(0xFF15803D), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                        }
                    }
                    if (marker.boosted) {
                        Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(4.dp)) {
                            Text("⭐ Sponsored", color = Color(0xFFD97706), fontSize = 9.5.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp))
                        }
                    }
                }

                Text(marker.category, fontSize = 12.sp, color = MarketAmberDark, fontWeight = FontWeight.SemiBold)
                Text("📍 ${marker.area}", fontSize = 11.5.sp, color = Color(0xFF64748B))

                if (marker.price > 0) {
                    Text(marker.formattedPrice, fontSize = 13.sp, fontWeight = FontWeight.Black, color = MarketAmber)
                }
            }

            Icon(Icons.Default.ChevronRight, contentDescription = "Details", tint = Color(0xFF94A3B8))
        }
    }
}
