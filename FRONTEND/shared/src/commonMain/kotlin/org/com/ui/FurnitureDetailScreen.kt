package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.Forum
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.launch
import org.com.i18n.LocalRoomifyStrings
import org.com.model.Furniture
import org.com.model.ProductVariant
import org.com.network.RoomifyApi
import org.com.ui.components.AIRoomArrangerDialog
import org.com.util.*

private val BrandNavy = Color(0xFF142170)
private val BrandIndigo = Color(0xFF283593)
private val BrandBlueLight = Color(0xFFEEF2FF)
private val BrandAmber = Color(0xFFD97706)
private val BrandAmberLight = Color(0xFFFFF7ED)
private val BrandSlate = Color(0xFF0F172A)
private val BackgroundSurface = Color(0xFFF8FAFC)
private val BorderColor = Color(0xFFE2E8F0)
private val BrandGreen = Color(0xFF10B981)

@Composable
fun FurnitureDetailScreen(
    furniture: Furniture,
    onBack: () -> Unit,
    onViewShop: ((Long) -> Unit)? = null,
    onChatWithSeller: ((Furniture) -> Unit)? = null,
    onBuyNow: ((Furniture) -> Unit)? = null
) {
    val uriHandler = LocalUriHandler.current
    val strings = LocalRoomifyStrings.current
    val scope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    var showAIArranger by remember { mutableStateOf(false) }

    LaunchedEffect(furniture.id) {
        val fid = furniture.id
        if (fid != null) {
            try {
                RoomifyApi.trackFurnitureEvent(fid, "view")
            } catch (_: Exception) {}
        }
    }

    // Selected Variant & Quantity State
    var selectedVariant by remember { mutableStateOf<ProductVariant?>(furniture.variants.firstOrNull()) }
    var quantity by remember { mutableStateOf(1) }

    val activePrice = selectedVariant?.price ?: furniture.price
    val maxStock = selectedVariant?.stockQuantity ?: furniture.stockQuantity
    val isAvailable = maxStock > 0 && furniture.status.equals("AVAILABLE", ignoreCase = true)
    val totalPrice = activePrice * quantity

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(BackgroundSurface)) {
        val isWideScreen = maxWidth >= 768.dp
        val horizontalPadding = if (isWideScreen) 48.dp else 20.dp

        Scaffold(
            containerColor = BackgroundSurface,
            bottomBar = {
                Surface(
                    tonalElevation = 10.dp,
                    shadowElevation = 20.dp,
                    color = Color.White,
                    modifier = Modifier.navigationBarsPadding()
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = horizontalPadding, vertical = 14.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 800.dp)
                                .align(Alignment.Center),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Jumla ya Bei (Total)", fontSize = 11.5.sp, color = Color(0xFF64748B))
                                Text(
                                    CurrencyUtils.formatTzs(totalPrice),
                                    fontWeight = FontWeight.Black,
                                    fontSize = 18.sp,
                                    color = BrandNavy
                                )
                                ApproxCurrencyNote()
                            }

                            if (onChatWithSeller != null && furniture.postedBy != null && furniture.postedBy > 0) {
                                OutlinedButton(
                                    onClick = { onChatWithSeller(furniture) },
                                    modifier = Modifier.height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    border = BorderStroke(1.5.dp, BrandNavy),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandNavy),
                                    contentPadding = PaddingValues(horizontal = 14.dp)
                                ) {
                                    Icon(Icons.Rounded.Forum, null, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Chat", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            }

                            val isServiceListing = furniture.category.contains("SERVICE", ignoreCase = true) ||
                                    furniture.category.contains("FUNDI", ignoreCase = true) ||
                                    furniture.category.contains("CRAFTSMEN", ignoreCase = true) ||
                                    furniture.effectiveSupplyType == "CUSTOM_FUNDI"

                            val isSwahili = org.com.i18n.LocalLocalizationManager.current.currentLanguage == org.com.i18n.Language.SWAHILI

                            Column(
                                modifier = Modifier.weight(1.5f),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                if (!isServiceListing) {
                                    Button(
                                        onClick = { onBuyNow?.invoke(furniture) },
                                        enabled = isAvailable,
                                        modifier = Modifier.fillMaxWidth().height(48.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                                    ) {
                                        Icon(Icons.Default.ShoppingCart, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(
                                            if (isSwahili) "Nunua Sasa" else "Buy Now",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = Color.White
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    val whatsappPhone = furniture.whatsappPhone?.ifBlank { furniture.contactPhone } ?: furniture.contactPhone
                                    if (!whatsappPhone.isNullOrBlank()) {
                                        val cleanNum = whatsappPhone.replace("+", "").replace(" ", "").replace("-", "")
                                        Button(
                                            onClick = {
                                                furniture.id?.let { fid ->
                                                    scope.launch { RoomifyApi.trackFurnitureEvent(fid, "whatsapp") }
                                                }
                                                val variantInfo = selectedVariant?.let { " (Variant: ${it.name})" } ?: ""
                                                val message = "Habari%20${furniture.ownerName}%2C%20nataka%20kuagiza%20${furniture.title}$variantInfo%20-%20Quantity%3A%20$quantity%20(Total%3A%20${CurrencyUtils.formatTzs(totalPrice)})."
                                                uriHandler.openUri("https://wa.me/$cleanNum?text=$message")
                                            },
                                            enabled = isAvailable,
                                            modifier = Modifier.weight(1f).height(40.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = if (isAvailable) Color(0xFF25D366) else Color.Gray)
                                        ) {
                                            Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text(
                                                "WhatsApp",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color.White
                                            )
                                        }
                                    }

                                    if (!furniture.contactPhone.isNullOrBlank()) {
                                        OutlinedButton(
                                            onClick = {
                                                furniture.id?.let { fid ->
                                                    scope.launch { RoomifyApi.trackFurnitureEvent(fid, "call") }
                                                }
                                                uriHandler.openUri("tel:${furniture.contactPhone}")
                                            },
                                            enabled = isAvailable,
                                            modifier = Modifier.weight(1f).height(40.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, BrandNavy)
                                        ) {
                                            Icon(Icons.Default.Call, null, tint = BrandNavy, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Piga Simu", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandNavy)
                                        }
                                    }
                                }
                            }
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
                // Real Image Gallery Banner
                val imageUrls = furniture.fullImageUrls
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(if (isWideScreen) 420.dp else 320.dp)
                ) {
                    if (imageUrls.isNotEmpty()) {
                        val lazyListState = rememberLazyListState()
                        val currentIndex = remember { derivedStateOf { lazyListState.firstVisibleItemIndex } }

                        LazyRow(
                            state = lazyListState,
                            modifier = Modifier.fillMaxSize(),
                            flingBehavior = rememberSnapFlingBehavior(lazyListState)
                        ) {
                            itemsIndexed(imageUrls) { index, url ->
                                org.com.ui.components.RoomifyImage(
                                    url = url,
                                    contentDescription = "${furniture.title} $index",
                                    modifier = Modifier.fillParentMaxSize(),
                                    contentScale = ContentScale.Crop
                                )
                            }
                        }

                        // Gradient Overlay for Header Contrast
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(80.dp)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Black.copy(alpha = 0.5f), Color.Transparent)
                                    )
                                )
                        )

                        // Image Counter Badge
                        Surface(
                            modifier = Modifier
                                .align(Alignment.BottomEnd)
                                .padding(16.dp),
                            color = BrandSlate.copy(alpha = 0.85f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.PhotoLibrary, null, tint = BrandAmber, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    "${currentIndex.value + 1} / ${imageUrls.size}",
                                    color = Color.White,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    } else {
                        // Empty Image Placeholder
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.linearGradient(listOf(BrandBlueLight, Color(0xFFF1F5F9)))
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Default.Chair, null, tint = BrandNavy.copy(alpha = 0.4f), modifier = Modifier.size(72.dp))
                                Spacer(Modifier.height(8.dp))
                                Text("Roomify Product", fontWeight = FontWeight.Bold, color = BrandNavy)
                            }
                        }
                    }

                    // Floating Back Button
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .statusBarsPadding()
                            .padding(16.dp)
                            .size(42.dp)
                            .background(Color.Black.copy(alpha = 0.35f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Rudi Nyuma",
                            tint = Color.White
                        )
                    }
                }

                // Main Details Content
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 840.dp)
                        .padding(horizontal = horizontalPadding, vertical = 20.dp),
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Category, Condition & Stock Status Badges
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Surface(
                                color = BrandNavy,
                                shape = RoundedCornerShape(8.dp)
                            ) {
                                Text(
                                    text = furniture.category.ifBlank { "BIDHAA" }.uppercase(),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                            }

                            if (furniture.condition.isNotBlank()) {
                                Surface(
                                    color = BrandAmberLight,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.4f))
                                ) {
                                    Text(
                                        text = furniture.condition,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFC2410C)
                                    )
                                }
                            }
                        }

                        // Availability / Stock Badge
                        Surface(
                            color = if (isAvailable) BrandGreen.copy(alpha = 0.12f) else Color(0xFFFEE2E2),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                text = if (isAvailable) "Stoki ipo ($maxStock items)" else "Imekwisha",
                                color = if (isAvailable) BrandGreen else Color(0xFFDC2626),
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    // Shop Attribution Link
                    if (furniture.shopId != null || !furniture.ownerName.isNullOrBlank()) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable {
                                    if (furniture.shopId != null && onViewShop != null) {
                                        onViewShop(furniture.shopId)
                                    }
                                },
                            color = BrandNavy.copy(alpha = 0.05f),
                            border = BorderStroke(1.dp, BrandNavy.copy(alpha = 0.12f))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Storefront, null, tint = BrandNavy, modifier = Modifier.size(20.dp))
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "Inauzwa na: ${furniture.ownerName ?: "Market Seller"}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp,
                                        color = BrandNavy
                                    )
                                    if (furniture.verifiedSeller) {
                                        Text("✔ Seller aliyethibitishwa na Roomify", fontSize = 11.sp, color = BrandGreen)
                                    }
                                }
                                if (furniture.shopId != null && onViewShop != null) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text("Fungua Duka", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                                        Icon(Icons.Default.ChevronRight, null, tint = BrandNavy, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }

                    // Title & Formatted Pricing
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = furniture.title,
                            fontSize = if (isWideScreen) 28.sp else 22.sp,
                            fontWeight = FontWeight.Black,
                            color = BrandSlate,
                            lineHeight = 30.sp
                        )

                        Text(
                            text = furniture.formatLocalizedPrice(strings, amountOverride = activePrice),
                            fontSize = if (isWideScreen) 24.sp else 20.sp,
                            fontWeight = FontWeight.Black,
                            color = BrandNavy
                        )
                    }

                    // Custom Fundi Material / Wood Type & Lead Time Details
                    if (furniture.effectiveSupplyType == "CUSTOM_FUNDI" &&
                        (!furniture.materialType.isNullOrBlank() || !furniture.leadTime.isNullOrBlank())
                    ) {
                        Surface(
                            color = Color(0xFFFFFBEB),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xFFFCD34D))
                        ) {
                            Column(
                                modifier = Modifier.padding(12.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(strings.supplyTypeCustomFundi, fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color(0xFF92400E))
                                if (!furniture.materialType.isNullOrBlank()) {
                                    Text("• Nyenzo / Mbao: ${furniture.materialType}", fontSize = 12.sp, color = Color(0xFF78350F))
                                }
                                if (!furniture.leadTime.isNullOrBlank()) {
                                    Text("• Muda wa Kutengeneza (Lead Time): ${furniture.leadTime}", fontSize = 12.sp, color = Color(0xFF78350F))
                                }
                            }
                        }
                    }

                    // Delivery, Assembly & Trust Badges
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (furniture.isPhysicalVerified) {
                            Surface(color = Color(0xFFDCFCE7), shape = RoundedCornerShape(8.dp)) {
                                Text(strings.physicalShopVerifiedBadge, color = BrandGreen, fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        Surface(
                            color = if (furniture.isFreeDelivery) Color(0xFFDCFCE7) else Color(0xFFF1F5F9),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Text(
                                if (furniture.isFreeDelivery) strings.deliveryFreeBadge else strings.deliveryBuyerCoversBadge,
                                color = if (furniture.isFreeDelivery) BrandGreen else Color(0xFF475569),
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                        if (furniture.assemblyIncluded) {
                            Surface(color = Color(0xFFE0F2FE), shape = RoundedCornerShape(8.dp)) {
                                Text(strings.assemblyIncludedBadge, color = Color(0xFF0369A1), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        if (furniture.payOnDelivery) {
                            Surface(color = Color(0xFFFEF3C7), shape = RoundedCornerShape(8.dp)) {
                                Text(strings.payOnDeliveryBadge, color = Color(0xFF92400E), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                        if (furniture.installmentsAccepted) {
                            Surface(color = Color(0xFFF3E8FF), shape = RoundedCornerShape(8.dp)) {
                                Text(strings.installmentsAcceptedBadge, color = Color(0xFF6B21A8), fontSize = 11.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                            }
                        }
                    }

                    // Recommended Local Transport Hint Box
                    val transportHintText = when (furniture.effectiveRecommendedTransport) {
                        "KIRIKUU" -> strings.transportHintKirikuu
                        "GUTA" -> strings.transportHintGuta
                        else -> strings.transportHintBajaji
                    }
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, BorderColor)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(Icons.Default.LocalShipping, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(20.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(strings.recommendedTransportTitle, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandNavy)
                                Text(transportHintText, fontSize = 11.5.sp, color = Color(0xFF475569))
                            }
                        }
                    }

                    // Selectable Product Variants / Bundles (if available)
                    if (furniture.variants.isNotEmpty()) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderColor),
                            shadowElevation = 1.dp
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text("Chagua Aina / Pack Size (Variants & Bundles)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandNavy)
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    furniture.variants.forEach { variant ->
                                        val isSelected = selectedVariant?.id == variant.id
                                        val isVariantInStock = variant.stockQuantity > 0

                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable(enabled = isVariantInStock) { selectedVariant = variant },
                                            color = if (isSelected) BrandNavy.copy(alpha = 0.08f) else Color.White,
                                            border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) BrandNavy else BorderColor)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        variant.name,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.5.sp,
                                                        color = if (isVariantInStock) BrandSlate else Color.Gray
                                                    )
                                                    Text(
                                                        "${variant.packSize} ${variant.unit} • ${variant.perUnitPriceFormatted}",
                                                        fontSize = 11.5.sp,
                                                        color = Color(0xFF64748B)
                                                    )
                                                }

                                                Text(
                                                    variant.formattedPrice,
                                                    fontWeight = FontWeight.ExtraBold,
                                                    fontSize = 14.sp,
                                                    color = if (isVariantInStock) BrandNavy else Color.Gray
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Quantity Controls (− / +)
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        shadowElevation = 1.dp
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Idadi (Quantity)", fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = BrandNavy)
                                Text("Stoki iliyobaki: $maxStock items", fontSize = 11.5.sp, color = Color(0xFF64748B))
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                IconButton(
                                    onClick = { if (quantity > 1) quantity-- },
                                    enabled = quantity > 1,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(if (quantity > 1) BrandNavy.copy(alpha = 0.1f) else Color(0xFFF1F5F9), CircleShape)
                                ) {
                                    Text("−", fontSize = 18.sp, fontWeight = FontWeight.Black, color = BrandNavy)
                                }

                                Text(
                                    "$quantity",
                                    fontWeight = FontWeight.Black,
                                    fontSize = 16.sp,
                                    color = BrandNavy,
                                    modifier = Modifier.widthIn(min = 24.dp)
                                )

                                IconButton(
                                    onClick = { if (quantity < maxStock) quantity++ },
                                    enabled = quantity < maxStock,
                                    modifier = Modifier
                                        .size(36.dp)
                                        .background(if (quantity < maxStock) BrandNavy.copy(alpha = 0.1f) else Color(0xFFF1F5F9), CircleShape)
                                ) {
                                    Text("+", fontSize = 18.sp, fontWeight = FontWeight.Black, color = BrandNavy)
                                }
                            }
                        }
                    }

                    // AI Room Visualizer Banner
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showAIArranger = true },
                        shape = RoundedCornerShape(16.dp),
                        color = Color(0xFF6200EE).copy(alpha = 0.06f),
                        border = BorderStroke(1.5.dp, Color(0xFF6200EE).copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.AutoAwesome, null, tint = Color(0xFF6200EE), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text("Jaribu Chumbani Kwako (AI Visualizer)", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF6200EE))
                                Text("Tazama '${furniture.title}' inavyoonekana chumbani kabla ya kununua", fontSize = 11.5.sp, color = Color(0xFF475569))
                            }
                            Icon(Icons.Default.ChevronRight, null, tint = Color(0xFF6200EE), modifier = Modifier.size(18.dp))
                        }
                    }

                    // Description Card
                    if (furniture.description.isNotBlank()) {
                        Surface(
                            color = Color.White,
                            shape = RoundedCornerShape(16.dp),
                            border = BorderStroke(1.dp, BorderColor),
                            shadowElevation = 1.dp
                        ) {
                            Column(Modifier.padding(18.dp)) {
                                Text("Maelezo ya Bidhaa", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = BrandSlate)
                                Spacer(Modifier.height(8.dp))
                                Text(furniture.description, color = Color(0xFF475569), lineHeight = 20.sp, fontSize = 13.5.sp)
                            }
                        }
                    }

                    Spacer(Modifier.height(50.dp))
                }
            }
        }
    }

    if (showAIArranger) {
        AIRoomArrangerDialog(
            initialFurnitureName = furniture.title,
            onDismiss = { showAIArranger = false }
        )
    }
}
