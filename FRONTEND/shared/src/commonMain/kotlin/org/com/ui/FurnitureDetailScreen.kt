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
import kotlinx.coroutines.CancellationException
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
private val BackgroundSurface = Color(0xFFF3F5FA)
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
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {}
        }
    }

    var selectedVariant by remember { mutableStateOf<ProductVariant?>(furniture.variants.firstOrNull()) }
    var quantity by remember { mutableStateOf(1) }

    val activePrice = selectedVariant?.price ?: furniture.price
    val maxStock = selectedVariant?.stockQuantity ?: furniture.stockQuantity
    val isAvailable = maxStock > 0 && furniture.status.equals("AVAILABLE", ignoreCase = true)
    val totalPrice = activePrice * quantity

    val isSwahili = org.com.i18n.LocalLocalizationManager.current.currentLanguage == org.com.i18n.Language.SWAHILI

    val isServiceListing = furniture.category.equals("SERVICE", ignoreCase = true) ||
            furniture.category.equals("HUDUMA", ignoreCase = true) ||
            furniture.category.contains("SERVICE", ignoreCase = true) ||
            furniture.category.contains("FUNDI", ignoreCase = true) ||
            furniture.category.contains("CRAFTSMEN", ignoreCase = true) ||
            furniture.effectiveSupplyType == "CUSTOM_FUNDI"

    val imageUrls = furniture.fullImageUrls
    var selectedImageIndex by remember { mutableStateOf(0) }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().background(BackgroundSurface)) {
        val isWideScreen = maxWidth >= 840.dp
        val horizontalPadding = if (isWideScreen) 24.dp else 16.dp
        val verticalPadding = if (isWideScreen) 20.dp else 12.dp
        val maxContainerWidth = 1040.dp

        @Composable
        fun ActionButtonsContent(modifier: Modifier = Modifier) {
            Column(
                modifier = modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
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
                } else {
                    Button(
                        onClick = {
                            if (onChatWithSeller != null) onChatWithSeller(furniture)
                            else onBuyNow?.invoke(furniture)
                        },
                        modifier = Modifier.fillMaxWidth().height(48.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                    ) {
                        Icon(Icons.Rounded.Forum, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            if (isSwahili) "Omba Huduma" else "Request Service",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = Color.White
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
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
                            enabled = isAvailable || isServiceListing,
                            modifier = Modifier.weight(1f).height(40.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                        ) {
                            Icon(Icons.Default.Chat, null, tint = Color.White, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color.White)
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
                            enabled = isAvailable || isServiceListing,
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BrandNavy),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandNavy)
                        ) {
                            Icon(Icons.Default.Call, null, tint = BrandNavy, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSwahili) "Piga Simu" else "Call", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandNavy)
                        }
                    }

                    if (onChatWithSeller != null && furniture.postedBy != null && furniture.postedBy > 0) {
                        OutlinedButton(
                            onClick = { onChatWithSeller(furniture) },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, BrandNavy),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandNavy)
                        ) {
                            Icon(Icons.Rounded.Forum, null, tint = BrandNavy, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(if (isSwahili) "Ujumbe" else "Chat", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = BrandNavy)
                        }
                    }
                }
            }
        }

        Scaffold(
            containerColor = BackgroundSurface,
            bottomBar = {
                if (!isWideScreen) {
                    Surface(
                        tonalElevation = 8.dp,
                        shadowElevation = 16.dp,
                        color = Color.White,
                        modifier = Modifier.navigationBarsPadding()
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = horizontalPadding, vertical = 12.dp)
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(if (isSwahili) "Jumla ya Bei" else "Total Price", fontSize = 11.sp, color = Color(0xFF64748B))
                                        Text(
                                            CurrencyUtils.formatTzs(totalPrice),
                                            fontWeight = FontWeight.Black,
                                            fontSize = 17.sp,
                                            color = BrandNavy
                                        )
                                    }
                                    ApproxCurrencyNote()
                                }
                                ActionButtonsContent()
                            }
                        }
                    }
                }
            }
        ) { padding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .verticalScroll(scrollState),
                contentAlignment = Alignment.TopCenter
            ) {
                Column(
                    modifier = Modifier
                        .widthIn(max = maxContainerWidth)
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding, vertical = verticalPadding),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    // Top Navigation Bar with Back Button
                    Row(
                        modifier = Modifier.fillMaxWidth().statusBarsPadding(),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(44.dp)
                                .background(Color.White, CircleShape)
                                .border(1.dp, BorderColor, CircleShape)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Rudi Nyuma",
                                tint = BrandNavy
                            )
                        }
                        Spacer(Modifier.width(12.dp))
                        Text(
                            text = if (isSwahili) "Taarifa ya Bidhaa" else "Listing Details",
                            fontWeight = FontWeight.Bold,
                            fontSize = 16.sp,
                            color = BrandSlate
                        )
                    }

                    // Main Content Canvas Card (2-Column on Desktop >= 840.dp, Single Column on Mobile)
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        color = Color.White,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, BorderColor),
                        shadowElevation = 2.dp
                    ) {
                        if (isWideScreen) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalArrangement = Arrangement.spacedBy(28.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                // Left Column (45% - Photo Gallery)
                                Column(
                                    modifier = Modifier.weight(0.45f),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(4f / 3f)
                                            .clip(RoundedCornerShape(14.dp))
                                            .background(Color(0xFFF1F5F9))
                                    ) {
                                        if (imageUrls.isNotEmpty()) {
                                            val currentUrl = imageUrls.getOrElse(selectedImageIndex) { imageUrls.first() }
                                            org.com.ui.components.RoomifyImage(
                                                url = currentUrl,
                                                contentDescription = furniture.title,
                                                modifier = Modifier.fillMaxSize(),
                                                contentScale = ContentScale.Crop
                                            )

                                            Surface(
                                                modifier = Modifier
                                                    .align(Alignment.BottomEnd)
                                                    .padding(12.dp),
                                                color = BrandSlate.copy(alpha = 0.85f),
                                                shape = RoundedCornerShape(10.dp)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.PhotoLibrary, null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(
                                                        "${selectedImageIndex + 1} / ${imageUrls.size}",
                                                        color = Color.White,
                                                        fontSize = 11.sp,
                                                        fontWeight = FontWeight.Bold
                                                    )
                                                }
                                            }
                                        } else {
                                            Box(
                                                modifier = Modifier.fillMaxSize(),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Chair, null, tint = BrandNavy.copy(alpha = 0.4f), modifier = Modifier.size(64.dp))
                                            }
                                        }
                                    }

                                    // Compact Thumbnail Strip
                                    if (imageUrls.size > 1) {
                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            itemsIndexed(imageUrls) { index, url ->
                                                val isSelected = index == selectedImageIndex
                                                Box(
                                                    modifier = Modifier
                                                        .size(64.dp)
                                                        .clip(RoundedCornerShape(8.dp))
                                                        .border(BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandNavy else BorderColor), RoundedCornerShape(8.dp))
                                                        .clickable { selectedImageIndex = index }
                                                ) {
                                                    org.com.ui.components.RoomifyImage(
                                                        url = url,
                                                        contentDescription = "Thumbnail $index",
                                                        modifier = Modifier.fillMaxSize(),
                                                        contentScale = ContentScale.Crop
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Right Column (55% - Organized Information Hierarchy)
                                Column(
                                    modifier = Modifier.weight(0.55f),
                                    verticalArrangement = Arrangement.spacedBy(16.dp)
                                ) {
                                    // 1. Type Badge & Title (No duplicate seller pill here)
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                            Surface(
                                                color = BrandNavy,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    text = if (isServiceListing) (if (isSwahili) "HUDUMA" else "SERVICE") else furniture.category.ifBlank { if (isSwahili) "BIDHAA" else "PRODUCT" }.uppercase(),
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White
                                                )
                                            }

                                            if (furniture.condition.isNotBlank()) {
                                                Surface(
                                                    color = BrandAmberLight,
                                                    shape = RoundedCornerShape(6.dp),
                                                    border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.4f))
                                                ) {
                                                    Text(
                                                        text = furniture.condition,
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFFC2410C)
                                                    )
                                                }
                                            }
                                        }

                                        Text(
                                            text = furniture.title,
                                            fontSize = 24.sp,
                                            fontWeight = FontWeight.Black,
                                            color = BrandSlate,
                                            lineHeight = 28.sp
                                        )
                                    }

                                    // 2. Price & Stock Row (Conditional Stock for physical products ONLY)
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text(
                                                text = furniture.formatLocalizedPrice(strings, amountOverride = activePrice),
                                                fontSize = 22.sp,
                                                fontWeight = FontWeight.Black,
                                                color = BrandNavy
                                            )
                                            ApproxCurrencyNote()
                                        }

                                        if (!isServiceListing) {
                                            Surface(
                                                color = if (isAvailable) BrandGreen.copy(alpha = 0.12f) else Color(0xFFFEE2E2),
                                                shape = RoundedCornerShape(8.dp)
                                            ) {
                                                Text(
                                                    text = if (isAvailable) (if (isSwahili) "Zimebaki $maxStock" else "$maxStock in stock") else (if (isSwahili) "Imeisha" else "Sold Out"),
                                                    color = if (isAvailable) BrandGreen else Color(0xFFDC2626),
                                                    fontSize = 11.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }
                                    }

                                    // 3. Seller / Workshop Card (Shown Once)
                                    if (furniture.shopId != null || !furniture.ownerName.isNullOrBlank()) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    if (furniture.shopId != null && onViewShop != null) {
                                                        onViewShop(furniture.shopId)
                                                    }
                                                },
                                            color = BrandNavy.copy(alpha = 0.04f),
                                            border = BorderStroke(1.dp, BrandNavy.copy(alpha = 0.12f))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Storefront, null, tint = BrandNavy, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        furniture.ownerName ?: (if (isSwahili) "Muuzaji wa Roomify" else "Roomify Seller"),
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 13.sp,
                                                        color = BrandNavy
                                                    )
                                                    Text(
                                                        if (isSwahili) "Duka / Fundi Imethibitishwa" else "Verified Shop / Fundi",
                                                        fontSize = 11.sp,
                                                        color = BrandGreen
                                                    )
                                                }
                                                if (furniture.shopId != null && onViewShop != null) {
                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        Text(if (isSwahili) "Fungua Duka >" else "Visit Shop >", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // 4. Location & Delivery Details (Conditional Transport Row for physical products ONLY)
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, BorderColor)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.SpaceBetween
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                    Icon(Icons.Default.LocationOn, null, tint = BrandNavy, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text(
                                                        text = furniture.displayLocation.ifBlank { "Dar es Salaam" },
                                                        fontSize = 12.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = BrandSlate
                                                    )
                                                }

                                                val lat = furniture.latitude
                                                val lng = furniture.longitude
                                                if (lat != 0.0 && lng != 0.0) {
                                                    OutlinedButton(
                                                        onClick = {
                                                            uriHandler.openUri("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
                                                        },
                                                        modifier = Modifier.height(30.dp),
                                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                        shape = RoundedCornerShape(8.dp),
                                                        border = BorderStroke(1.dp, BrandNavy)
                                                    ) {
                                                        Icon(Icons.Default.Directions, null, tint = BrandNavy, modifier = Modifier.size(13.dp))
                                                        Spacer(Modifier.width(4.dp))
                                                        Text(if (isSwahili) "Elekeza" else "Directions", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                                                    }
                                                }
                                            }
                                        }

                                        if (!isServiceListing) {
                                            val transportHintText = when (furniture.effectiveRecommendedTransport) {
                                                "KIRIKUU" -> strings.transportHintKirikuu
                                                "GUTA" -> strings.transportHintGuta
                                                else -> strings.transportHintBajaji
                                            }
                                            Surface(
                                                modifier = Modifier.fillMaxWidth(),
                                                shape = RoundedCornerShape(10.dp),
                                                color = Color(0xFFF8FAFC),
                                                border = BorderStroke(1.dp, BorderColor)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(10.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    Icon(Icons.Default.LocalShipping, null, tint = BrandNavy, modifier = Modifier.size(16.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(strings.recommendedTransportTitle, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = BrandNavy)
                                                        Text(transportHintText, fontSize = 11.sp, color = Color(0xFF475569))
                                                    }
                                                }
                                            }
                                        }
                                    }

                                    // Description Block
                                    if (furniture.description.isNotBlank()) {
                                        Column {
                                            Text(if (isSwahili) "Maelezo" else "Description", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = BrandSlate)
                                            Spacer(Modifier.height(4.dp))
                                            Text(furniture.description, color = Color(0xFF475569), fontSize = 12.5.sp, lineHeight = 18.sp)
                                        }
                                    }

                                    Spacer(Modifier.height(4.dp))

                                    // 5. Inline Action Buttons (Right Column Desktop)
                                    ActionButtonsContent()
                                }
                            }
                        } else {
                            // Mobile Single Column Layout
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(16.dp)
                            ) {
                                // Photo Gallery
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(4f / 3f)
                                        .clip(RoundedCornerShape(12.dp))
                                        .background(Color(0xFFF1F5F9))
                                ) {
                                    if (imageUrls.isNotEmpty()) {
                                        val currentUrl = imageUrls.getOrElse(selectedImageIndex) { imageUrls.first() }
                                        org.com.ui.components.RoomifyImage(
                                            url = currentUrl,
                                            contentDescription = furniture.title,
                                            modifier = Modifier.fillMaxSize(),
                                            contentScale = ContentScale.Crop
                                        )

                                        Surface(
                                            modifier = Modifier
                                                .align(Alignment.BottomEnd)
                                                .padding(10.dp),
                                            color = BrandSlate.copy(alpha = 0.85f),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.PhotoLibrary, null, tint = BrandAmber, modifier = Modifier.size(13.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(
                                                    "${selectedImageIndex + 1} / ${imageUrls.size}",
                                                    color = Color.White,
                                                    fontSize = 11.sp,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }

                                if (imageUrls.size > 1) {
                                    LazyRow(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        itemsIndexed(imageUrls) { index, url ->
                                            val isSelected = index == selectedImageIndex
                                            Box(
                                                modifier = Modifier
                                                    .size(54.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .border(BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandNavy else BorderColor), RoundedCornerShape(8.dp))
                                                    .clickable { selectedImageIndex = index }
                                            ) {
                                                org.com.ui.components.RoomifyImage(
                                                    url = url,
                                                    contentDescription = "Thumbnail $index",
                                                    modifier = Modifier.fillMaxSize(),
                                                    contentScale = ContentScale.Crop
                                                )
                                            }
                                        }
                                    }
                                }

                                // Type Badge & Title
                                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                        Surface(color = BrandNavy, shape = RoundedCornerShape(6.dp)) {
                                            Text(
                                                text = if (isServiceListing) (if (isSwahili) "HUDUMA" else "SERVICE") else furniture.category.ifBlank { if (isSwahili) "BIDHAA" else "PRODUCT" }.uppercase(),
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                                fontSize = 10.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = Color.White
                                            )
                                        }
                                        if (furniture.condition.isNotBlank()) {
                                            Surface(
                                                color = BrandAmberLight,
                                                shape = RoundedCornerShape(6.dp),
                                                border = BorderStroke(1.dp, BrandAmber.copy(alpha = 0.4f))
                                            ) {
                                                Text(
                                                    text = furniture.condition,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 10.5.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color(0xFFC2410C)
                                                )
                                            }
                                        }
                                    }

                                    Text(
                                        text = furniture.title,
                                        fontSize = 22.sp,
                                        fontWeight = FontWeight.Black,
                                        color = BrandSlate,
                                        lineHeight = 26.sp
                                    )
                                }

                                // Price & Stock Row
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = furniture.formatLocalizedPrice(strings, amountOverride = activePrice),
                                            fontSize = 20.sp,
                                            fontWeight = FontWeight.Black,
                                            color = BrandNavy
                                        )
                                        ApproxCurrencyNote()
                                    }

                                    if (!isServiceListing) {
                                        Surface(
                                            color = if (isAvailable) BrandGreen.copy(alpha = 0.12f) else Color(0xFFFEE2E2),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text(
                                                text = if (isAvailable) (if (isSwahili) "Zimebaki $maxStock" else "$maxStock in stock") else (if (isSwahili) "Imeisha" else "Sold Out"),
                                                color = if (isAvailable) BrandGreen else Color(0xFFDC2626),
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                            )
                                        }
                                    }
                                }

                                // Seller Card
                                if (furniture.shopId != null || !furniture.ownerName.isNullOrBlank()) {
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(12.dp))
                                            .clickable {
                                                if (furniture.shopId != null && onViewShop != null) {
                                                    onViewShop(furniture.shopId)
                                                }
                                            },
                                        color = BrandNavy.copy(alpha = 0.04f),
                                        border = BorderStroke(1.dp, BrandNavy.copy(alpha = 0.12f))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Default.Storefront, null, tint = BrandNavy, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(
                                                    furniture.ownerName ?: (if (isSwahili) "Muuzaji wa Roomify" else "Roomify Seller"),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp,
                                                    color = BrandNavy
                                                )
                                                Text(
                                                    if (isSwahili) "Duka / Fundi Imethibitishwa" else "Verified Shop / Fundi",
                                                    fontSize = 11.sp,
                                                    color = BrandGreen
                                                )
                                            }
                                            if (furniture.shopId != null && onViewShop != null) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Text(if (isSwahili) "Fungua Duka >" else "Visit Shop >", fontSize = 11.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                                                }
                                            }
                                        }
                                    }
                                }

                                // Location & Delivery
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Surface(
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(10.dp),
                                        color = Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, BorderColor)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(10.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                                                Icon(Icons.Default.LocationOn, null, tint = BrandNavy, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    text = furniture.displayLocation.ifBlank { "Dar es Salaam" },
                                                    fontSize = 12.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = BrandSlate
                                                )
                                            }

                                            val lat = furniture.latitude
                                            val lng = furniture.longitude
                                            if (lat != 0.0 && lng != 0.0) {
                                                OutlinedButton(
                                                    onClick = {
                                                        uriHandler.openUri("https://www.google.com/maps/dir/?api=1&destination=$lat,$lng")
                                                    },
                                                    modifier = Modifier.height(30.dp),
                                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                                    shape = RoundedCornerShape(8.dp),
                                                    border = BorderStroke(1.dp, BrandNavy)
                                                ) {
                                                    Icon(Icons.Default.Directions, null, tint = BrandNavy, modifier = Modifier.size(13.dp))
                                                    Spacer(Modifier.width(4.dp))
                                                    Text(if (isSwahili) "Elekeza" else "Directions", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                                                }
                                            }
                                        }
                                    }

                                    if (!isServiceListing) {
                                        val transportHintText = when (furniture.effectiveRecommendedTransport) {
                                            "KIRIKUU" -> strings.transportHintKirikuu
                                            "GUTA" -> strings.transportHintGuta
                                            else -> strings.transportHintBajaji
                                        }
                                        Surface(
                                            modifier = Modifier.fillMaxWidth(),
                                            shape = RoundedCornerShape(10.dp),
                                            color = Color(0xFFF8FAFC),
                                            border = BorderStroke(1.dp, BorderColor)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(10.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                            ) {
                                                Icon(Icons.Default.LocalShipping, null, tint = BrandNavy, modifier = Modifier.size(16.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(strings.recommendedTransportTitle, fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = BrandNavy)
                                                    Text(transportHintText, fontSize = 11.sp, color = Color(0xFF475569))
                                                }
                                            }
                                        }
                                    }
                                }

                                if (furniture.description.isNotBlank()) {
                                    Column {
                                        Text(if (isSwahili) "Maelezo" else "Description", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = BrandSlate)
                                        Spacer(Modifier.height(4.dp))
                                        Text(furniture.description, color = Color(0xFF475569), fontSize = 12.5.sp, lineHeight = 18.sp)
                                    }
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(40.dp))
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
