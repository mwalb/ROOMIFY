package org.com.ui

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.com.model.Furniture
import org.com.model.Shop
import org.com.network.RoomifyApi
import org.com.util.*

private val BrandNavy = Color(0xFF142170)
private val BrandIndigo = Color(0xFF283593)
private val BrandBlueLight = Color(0xFFEEF2FF)
private val BrandAmber = Color(0xFFD97706)
private val BrandGreen = Color(0xFF10B981)
private val BrandSlate = Color(0xFF0F172A)
private val BackgroundSurface = Color(0xFFF8FAFC)
private val BorderColor = Color(0xFFE2E8F0)

@Composable
fun ShopDetailScreen(
    shop: Shop,
    shopFurniture: List<Furniture>,
    onBack: () -> Unit,
    onViewFurniture: (Furniture) -> Unit,
    onChatWithOwner: ((Shop) -> Unit)? = null,
    onRequestService: ((Shop) -> Unit)? = null,
    onShowRoute: ((Shop) -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val isFundiProfile = remember(shop.sellerCategory) {
        shop.sellerCategory?.contains("fundi", ignoreCase = true) == true ||
            shop.sellerCategory?.contains("service", ignoreCase = true) == true
    }

    fun trackAction(event: String) {
        if (shop.id != null) {
            scope.launch {
                try {
                    RoomifyApi.trackShopEvent(shop.id, event)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {}
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(BackgroundSurface)) {
        val width = maxWidth
        val isWideScreen = width >= 840.dp
        val horizontalPadding = if (isWideScreen) 32.dp else 16.dp

        Scaffold(
            containerColor = BackgroundSurface,
            topBar = {
                // Branded Hero Top App Bar
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Brush.horizontalGradient(listOf(BrandNavy, BrandIndigo)))
                        .statusBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(40.dp)
                                .background(Color.White.copy(alpha = 0.18f), CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Rudi Nyuma",
                                tint = Color.White
                            )
                        }

                        Spacer(modifier = Modifier.width(14.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = if (isFundiProfile) "ROOMIFY FUNDI & SERVICE" else "ROOMIFY MARKET SHOP",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 1.2.sp,
                                    color = BrandAmber
                                )
                                if (shop.verified) {
                                    Spacer(Modifier.width(6.dp))
                                    Surface(
                                        color = BrandGreen,
                                        shape = RoundedCornerShape(4.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Verified, null, tint = Color.White, modifier = Modifier.size(11.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text("VERIFIED", fontSize = 9.sp, fontWeight = FontWeight.Black, color = Color.White)
                                        }
                                    }
                                }
                            }

                            Text(
                                text = shop.name,
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Black,
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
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
                    .verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 1200.dp)
                        .padding(horizontal = horizontalPadding, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // Header Card with Shop Name, Verification, Location, Rating
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(20.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        shadowElevation = 2.dp
                    ) {
                        Column(modifier = Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = shop.name,
                                            fontSize = if (isWideScreen) 26.sp else 20.sp,
                                            fontWeight = FontWeight.Black,
                                            color = BrandNavy
                                        )
                                        if (shop.verified) {
                                            Surface(
                                                color = BrandGreen.copy(alpha = 0.12f),
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.CheckCircle, null, tint = BrandGreen, modifier = Modifier.size(14.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Duka Lililothibitishwa", color = BrandGreen, fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.LocationOn, null, tint = BrandNavy, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text(
                                            text = shop.address ?: "Dar es Salaam, Tanzania",
                                            color = Color(0xFF475569),
                                            fontSize = 13.5.sp,
                                            fontWeight = FontWeight.Medium
                                        )
                                    }
                                }

                                // Show Rating summary ONLY if real rating data exists
                                if (shop.ratingCount > 0 && shop.rating > 0.0) {
                                    Surface(
                                        color = BrandAmber.copy(alpha = 0.1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Star, null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "${shop.rating} (${shop.ratingCount})",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 13.sp,
                                                color = BrandAmber
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Main Content Layout: 2 Columns on Desktop, Stacked on Mobile
                    if (isWideScreen) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(24.dp)
                        ) {
                            // Left Column: Shop Catalog (65%)
                            Column(
                                modifier = Modifier.weight(0.65f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                ShopCatalogSection(
                                    shopFurniture = shopFurniture,
                                    onViewFurniture = { item ->
                                        trackAction("view")
                                        onViewFurniture(item)
                                    }
                                )
                            }

                            // Right Column: Shop Information (35%)
                            Column(
                                modifier = Modifier.weight(0.35f),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                ShopInfoCard(
                                    shop = shop,
                                    isFundiProfile = isFundiProfile,
                                    uriHandler = uriHandler,
                                    onTrackAction = { trackAction(it) },
                                    onChatWithOwner = onChatWithOwner,
                                    onRequestService = onRequestService,
                                    onShowRoute = onShowRoute
                                )
                            }
                        }
                    } else {
                        // Stacked layout for Mobile
                        Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
                            ShopInfoCard(
                                shop = shop,
                                isFundiProfile = isFundiProfile,
                                uriHandler = uriHandler,
                                onTrackAction = { trackAction(it) },
                                onChatWithOwner = onChatWithOwner,
                                onRequestService = onRequestService,
                                onShowRoute = onShowRoute
                            )

                            ShopCatalogSection(
                                shopFurniture = shopFurniture,
                                onViewFurniture = { item ->
                                    trackAction("view")
                                    onViewFurniture(item)
                                }
                            )
                        }
                    }

                    Spacer(Modifier.height(40.dp))
                }
            }
        }
    }
}

@Composable
private fun ShopCatalogSection(
    shopFurniture: List<Furniture>,
    onViewFurniture: (Furniture) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Inventory2, null, tint = BrandNavy, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = "Katalogi ya Bidhaa",
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Black,
                    color = BrandSlate
                )
            }

            Surface(
                color = BrandBlueLight,
                shape = RoundedCornerShape(12.dp)
            ) {
                Text(
                    text = "${shopFurniture.size} zilizopo",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandNavy,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        if (shopFurniture.isEmpty()) {
            Surface(
                color = Color.White,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, BorderColor),
                modifier = Modifier.fillMaxWidth().padding(vertical = 20.dp)
            ) {
                Column(
                    modifier = Modifier.padding(32.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(Icons.Default.ProductionQuantityLimits, null, tint = Color.LightGray, modifier = Modifier.size(48.dp))
                    Text("Hakuna Bidhaa Katika Katalogi", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                    Text("Duka hili halijaweka bidhaa zozote kwenye katalogi kwa sasa.", fontSize = 12.5.sp, color = Color(0xFF64748B))
                }
            }
        } else {
            LazyVerticalGrid(
                columns = GridCells.Adaptive(minSize = 220.dp),
                modifier = Modifier.heightIn(max = 1200.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                items(shopFurniture) { item ->
                    ShopCatalogCard(furniture = item, onClick = { onViewFurniture(item) })
                }
            }
        }
    }
}

@Composable
private fun ShopCatalogCard(
    furniture: Furniture,
    onClick: () -> Unit
) {
    Card(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, BorderColor),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
                    .background(Color(0xFFF1F5F9))
            ) {
                if (!furniture.firstImageUrl.isNullOrBlank()) {
                    org.com.ui.components.RoomifyImage(
                        url = furniture.firstImageUrl!!,
                        contentDescription = furniture.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Icon(Icons.Default.Chair, null, tint = Color.LightGray, modifier = Modifier.size(40.dp))
                    }
                }

                // Stock status badge
                val isAvailable = furniture.status.equals("AVAILABLE", ignoreCase = true)
                Surface(
                    modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                    color = if (isAvailable) BrandGreen else Color(0xFFDC2626),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        if (isAvailable) "Inapatikana (${furniture.stockQuantity})" else "Imekwisha",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    furniture.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 14.5.sp,
                    color = BrandSlate,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (furniture.description.isNotBlank()) {
                    Text(
                        furniture.description,
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            CurrencyUtils.formatTzs(furniture.price),
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 14.sp,
                            color = BrandAmber
                        )
                        ApproxCurrencyNote()
                    }

                    Surface(
                        color = BrandNavy.copy(alpha = 0.08f),
                        shape = RoundedCornerShape(8.dp)
                    ) {
                        Text(
                            "Tazama",
                            color = BrandNavy,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShopInfoCard(
    shop: Shop,
    isFundiProfile: Boolean,
    uriHandler: androidx.compose.ui.platform.UriHandler,
    onTrackAction: (String) -> Unit,
    onChatWithOwner: ((Shop) -> Unit)? = null,
    onRequestService: ((Shop) -> Unit)? = null,
    onShowRoute: ((Shop) -> Unit)? = null
) {
    Surface(
        color = Color.White,
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, BorderColor),
        shadowElevation = 2.dp
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                if (isFundiProfile) "Taarifa za Fundi & Huduma" else "Taarifa za Duka & Huduma",
                fontSize = 16.sp,
                fontWeight = FontWeight.Black,
                color = BrandNavy
            )

            // Shop Storefront Image / Cover
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(140.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(BrandBlueLight)
            ) {
                if (shop.fullImageUrls.isNotEmpty()) {
                    org.com.ui.components.RoomifyImage(
                        url = shop.fullImageUrls.first(),
                        contentDescription = shop.name,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Rounded.Storefront, null, tint = BrandNavy.copy(alpha = 0.4f), modifier = Modifier.size(44.dp))
                            Spacer(Modifier.height(4.dp))
                            Text(shop.name, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                        }
                    }
                }
            }

            // Description
            if (!shop.description.isNullOrBlank()) {
                Text(
                    shop.description,
                    fontSize = 12.5.sp,
                    color = Color(0xFF475569),
                    lineHeight = 18.sp
                )
            }

            // Fulfillment Badges: Delivery Available & Store Pickup
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (shop.deliveryAvailable) {
                    Surface(
                        color = Color(0xFFDCFCE7),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFF86EFAC))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.LocalShipping, null, tint = Color(0xFF15803D), modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Delivery Available", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF166534))
                        }
                    }
                }

                if (shop.storePickup) {
                    Surface(
                        color = Color(0xFFFEF3C7),
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, Color(0xFFFDE68A))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Store, null, tint = Color(0xFFB45309), modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Store Pickup", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF92400E))
                        }
                    }
                }
            }

            HorizontalDivider(color = BorderColor)

            // Direct Contact & Navigation Actions
            Text("Mawasiliano na Elekezo", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = BrandNavy)

            // 0a. Request Fundi Service Button (only for Fundi profiles)
            if (isFundiProfile && onRequestService != null) {
                val strings = org.com.i18n.LocalRoomifyStrings.current
                Button(
                    onClick = {
                        onTrackAction("inquiry")
                        onRequestService(shop)
                    },
                    modifier = Modifier.fillMaxWidth().height(48.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = org.com.ui.theme.RoomifyColors.Primary,
                        contentColor = org.com.ui.theme.RoomifyColors.Surface
                    ),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Build, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        strings.requestService,
                        fontWeight = FontWeight.Black,
                        fontSize = 13.sp
                    )
                }
            }

            // 0. Direct In-App Roomify Chat
            if (onChatWithOwner != null && shop.ownerId != null && shop.ownerId > 0) {
                Button(
                    onClick = {
                        onTrackAction("chat")
                        onChatWithOwner(shop)
                    },
                    modifier = Modifier.fillMaxWidth().height(46.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandIndigo),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Rounded.Forum, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isFundiProfile) "Chat na Fundi Ndani ya App" else "Chat na Mmiliki Ndani ya App",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.5.sp,
                        color = Color.White
                    )
                }
            }

            // 1. External Google Maps Navigation
            if (shop.latitude != 0.0 && shop.longitude != 0.0) {
                val currentLang = org.com.i18n.LocalLocalizationManager.current.currentLanguage
                val navLabel = if (currentLang == org.com.i18n.Language.SWAHILI) "Elekeza Duka" else "Navigate to Shop"
                Button(
                    onClick = {
                        onTrackAction("directions")
                        uriHandler.openUri("https://www.google.com/maps/dir/?api=1&destination=${shop.latitude},${shop.longitude}")
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Navigation, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(navLabel, fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            } else {
                OutlinedButton(
                    onClick = {},
                    enabled = false,
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.LocationOff, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Ramani Haipatikani (No Coordinates)", fontSize = 12.sp)
                }
            }

            // 2. WhatsApp Direct Action
            val whatsappNum = shop.whatsappPhone?.ifBlank { shop.contactPhone } ?: shop.contactPhone
            if (!whatsappNum.isNullOrBlank()) {
                val cleanNum = whatsappNum.replace("+", "").replace(" ", "").replace("-", "")
                Button(
                    onClick = {
                        onTrackAction("whatsapp")
                        uriHandler.openUri("https://wa.me/$cleanNum?text=Habari%20${shop.name}%2C%20nimeona%20duka%20lako%20Roomify.")
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366)),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Wasiliana na WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color.White)
                }
            }

            // 3. Phone Call
            if (!shop.contactPhone.isNullOrBlank()) {
                OutlinedButton(
                    onClick = {
                        onTrackAction("call")
                        uriHandler.openUri("tel:${shop.contactPhone}")
                    },
                    modifier = Modifier.fillMaxWidth().height(44.dp),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.5.dp, BrandNavy),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandNavy)
                ) {
                    Icon(Icons.Default.Call, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Piga Simu (${shop.contactPhone})", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
                }
            }
        }
    }
}
