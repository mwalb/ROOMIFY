package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.ui.components.roomifyAmbientBackground
import org.com.util.CurrencyUtils

private val DarkNavy = Color(0xFF1A237E)
private val MarketAmber = Color(0xFFD97706)
private val VerifiedGreen = Color(0xFF15803D)
private val CardBorder = Color(0xFFCBD5E1)

data class MoveInKit(
    val id: String,
    val titleEn: String,
    val titleSw: String,
    val roomType: String, // SINGLE, SELF_CONTAINED, LIVING_ROOM
    val supplierName: String,
    val area: String,
    val verified: Boolean = true,
    val itemsEn: List<String>,
    val itemsSw: List<String>,
    val priceTzs: Double,
    val priceTagEn: String? = null,
    val priceTagSw: String? = null,
    val deliveryInfoEn: String,
    val deliveryInfoSw: String,
    val contactPhone: String = "255712345678",
    val whatsappPhone: String = "255712345678"
) {
    val formattedPrice: String
        get() = CurrencyUtils.formatTzs(priceTzs)
}

@Composable
fun MoveInKitsScreen(
    onBackToMarket: () -> Unit = {},
    onBuyKit: ((org.com.model.MoveInKit) -> Unit)? = null,
    onNavigate: (String) -> Unit = {}
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val currentLang = LocalLocalizationManager.current.currentLanguage
    val isSwahili = currentLang == Language.SWAHILI

    var selectedRoomType by remember { mutableStateOf("ALL") }

    // Custom Request Form State
    var customRoomType by remember { mutableStateOf("SINGLE") }
    var customBudgetInput by remember { mutableStateOf("") }

    val sampleKits = remember { org.com.model.MoveInKitsRepository.defaultKits }

    val filteredKits = remember(sampleKits, selectedRoomType) {
        if (selectedRoomType == "ALL") sampleKits
        else sampleKits.filter { it.roomType == selectedRoomType }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize().roomifyAmbientBackground()
    ) {
        val isDesktop = maxWidth >= 840.dp

        Column(modifier = Modifier.fillMaxSize()) {
            // 1. Edge-to-Edge Room-Type Filter Tabs Row
            Text(
                text = if (isSwahili) "Chagua Aina ya Chumba:" else "Select Room Type:",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = DarkNavy,
                modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 8.dp)
            )

            val tabs = listOf(
                Triple("ALL", "All", "Vyote"),
                Triple("SINGLE", "Single Room", "Chumba Kimoja"),
                Triple("SELF_CONTAINED", "Self-Contained", "Chumba & Choo"),
                Triple("LIVING_ROOM", "1-Bedroom / Living", "Chumba & Sebule")
            )
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(tabs.size) { index ->
                    val (key, labelEn, labelSw) = tabs[index]
                    val isSelected = selectedRoomType == key
                    Surface(
                        onClick = { selectedRoomType = key },
                        shape = RoundedCornerShape(12.dp),
                        color = if (isSelected) DarkNavy else Color.White,
                        border = BorderStroke(1.dp, if (isSelected) DarkNavy else CardBorder),
                        modifier = Modifier.heightIn(min = 44.dp)
                    ) {
                        Box(
                            modifier = Modifier.padding(vertical = 10.dp, horizontal = 14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = if (isSwahili) labelSw else labelEn,
                                fontSize = 12.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = if (isSelected) Color.White else Color(0xFF334155),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }

            LazyVerticalGrid(
                columns = GridCells.Fixed(if (isDesktop) 2 else 1),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // 2. Kits List (2-Column Grid on Desktop, 1-Column on Mobile)
                items(filteredKits) { kit ->
                    val formattedBundlePrice = org.com.util.CurrencyManager.formatPrice(kit.priceTzs)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    border = BorderStroke(1.dp, CardBorder),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Title & Type Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.Top
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                                Text(
                                    text = if (isSwahili) kit.titleSw else kit.titleEn,
                                    fontSize = 16.5.sp,
                                    fontWeight = FontWeight.Black,
                                    color = DarkNavy
                                )
                                Spacer(Modifier.height(2.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Storefront,
                                        contentDescription = null,
                                        tint = Color(0xFF64748B),
                                        modifier = Modifier.size(14.dp)
                                    )
                                    Text(
                                        text = "${kit.supplierName} • ${kit.area}",
                                        fontSize = 12.sp,
                                        color = Color(0xFF64748B),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            if (kit.verified) {
                                Surface(
                                    color = Color(0xFFDCFCE7),
                                    shape = RoundedCornerShape(999.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Rounded.Verified,
                                            contentDescription = null,
                                            tint = VerifiedGreen,
                                            modifier = Modifier.size(13.dp)
                                        )
                                        Text(
                                            text = if (isSwahili) "Imethibitishwa" else "Verified",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = VerifiedGreen
                                        )
                                    }
                                }
                            }
                        }

                        HorizontalDivider(color = Color(0xFFF1F5F9))

                        // Included Items Bullet List
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = if (isSwahili) "Vitu Vilivyojumuishwa:" else "Included Items:",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = DarkNavy
                            )
                            val list = if (isSwahili) kit.itemsSw else kit.itemsEn
                            list.forEach { item ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Icon(
                                        Icons.Default.CheckCircle,
                                        contentDescription = null,
                                        tint = VerifiedGreen,
                                        modifier = Modifier.size(15.dp)
                                    )
                                    Text(
                                        text = item,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = Color(0xFF1E293B)
                                    )
                                }
                            }
                        }

                        // Price & Delivery Box
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Text(
                                    text = if (isSwahili) "BEI YA KIFURUSHI" else "TOTAL BUNDLE PRICE",
                                    fontSize = 9.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF64748B)
                                )
                                // Row 1: Formatted bundle price + Negotiable / priceTag pill
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text(
                                        text = formattedBundlePrice,
                                        fontSize = 17.sp,
                                        fontWeight = FontWeight.Black,
                                        color = DarkNavy,
                                        maxLines = 1,
                                        softWrap = false
                                    )
                                    val tag = if (isSwahili) kit.priceTagSw else kit.priceTagEn
                                    if (!tag.isNullOrBlank()) {
                                        Surface(
                                            color = Color(0xFFFEF3C7),
                                            shape = RoundedCornerShape(999.dp)
                                        ) {
                                            Text(
                                                text = tag,
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = MarketAmber,
                                                maxLines = 1,
                                                softWrap = false,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.5.dp)
                                            )
                                        }
                                    }
                                }
                                org.com.util.ApproxCurrencyNote()
                                // Row 2: Free Transport & Assembly / delivery badge on its own row beneath Row 1
                                val deliveryLabel = if (isSwahili) kit.deliveryInfoSw else kit.deliveryInfoEn
                                if (deliveryLabel.isNotBlank()) {
                                    Surface(
                                        color = Color(0xFFEFF6FF),
                                        shape = RoundedCornerShape(8.dp)
                                    ) {
                                        Text(
                                            text = deliveryLabel,
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF1D4ED8),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // Primary Action: Nunua Kifurushi (Buy Kit) + Secondary Contact Buttons
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onBuyKit?.invoke(kit) },
                                modifier = Modifier.fillMaxWidth().height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = DarkNavy)
                            ) {
                                Icon(Icons.Rounded.ShoppingBag, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = if (isSwahili) "Nunua Kifurushi" else "Buy Kit",
                                    fontSize = 13.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                val kitTitle = if (isSwahili) kit.titleSw else kit.titleEn
                                val msg = if (isSwahili)
                                    "Habari ${kit.supplierName}, nimeona kifurushi cha '${kitTitle}' (${formattedBundlePrice}) kwenye Roomify Market. Naomba maelezo ya kununua."
                                else
                                    "Hello ${kit.supplierName}, I saw your '${kitTitle}' bundle (${formattedBundlePrice}) on Roomify Market. Please share purchase details."

                                Button(
                                    onClick = {
                                        val waUrl = "https://wa.me/${kit.whatsappPhone}?text=${encodeURIComponent(msg)}"
                                        uriHandler.openUri(waUrl)
                                    },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                                ) {
                                    Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isSwahili) "WhatsApp" else "WhatsApp",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }

                                OutlinedButton(
                                    onClick = {
                                        uriHandler.openUri("tel:${kit.contactPhone}")
                                    },
                                    modifier = Modifier.weight(1f).height(38.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    border = BorderStroke(1.5.dp, DarkNavy)
                                ) {
                                    Icon(Icons.Default.Call, contentDescription = null, tint = DarkNavy, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = if (isSwahili) "Piga Simu" else "Call",
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = DarkNavy
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Custom Request Fallback Card (Full width span)
            item(span = { GridItemSpan(maxLineSpan) }) {
                Card(
                    modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = DarkNavy),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
                ) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(38.dp)
                                    .background(Color.White.copy(alpha = 0.18f), CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Rounded.Handyman,
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Column {
                                Text(
                                    text = if (isSwahili) "Unahitaji Kifurushi cha Kipekee?" else "Need a Custom Move-In Bundle?",
                                    fontSize = 16.sp,
                                    fontWeight = FontWeight.Black,
                                    color = Color.White
                                )
                                Text(
                                    text = if (isSwahili) "Acha bajeti yako na mafundi/maduka yatakutengenezea kifurushi" else "Specify your room & budget to get custom offers from verified suppliers",
                                    fontSize = 12.sp,
                                    color = Color.White.copy(alpha = 0.85f)
                                )
                            }
                        }

                        HorizontalDivider(color = Color.White.copy(alpha = 0.15f))

                        // Custom Form
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            // Room Type Selection
                            Surface(
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White.copy(alpha = 0.15f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clickable {
                                            customRoomType = when (customRoomType) {
                                                "SINGLE" -> "SELF_CONTAINED"
                                                "SELF_CONTAINED" -> "LIVING_ROOM"
                                                else -> "SINGLE"
                                            }
                                        }
                                        .padding(horizontal = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(
                                        text = when (customRoomType) {
                                            "SINGLE" -> if (isSwahili) "Chumba Kimoja" else "Single Room"
                                            "SELF_CONTAINED" -> if (isSwahili) "Chumba & Choo" else "Self-Contained"
                                            else -> if (isSwahili) "Chumba & Sebule" else "1-Bed / Living"
                                        },
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                    Text("▼", fontSize = 10.sp, color = Color.White.copy(alpha = 0.7f))
                                }
                            }

                            // Budget Input
                            Surface(
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.3f))
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxSize().padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicTextField(
                                        value = customBudgetInput,
                                        onValueChange = { customBudgetInput = it.filter { c -> c.isDigit() } },
                                        singleLine = true,
                                        visualTransformation = org.com.util.CurrencyVisualTransformation(),
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = androidx.compose.ui.text.TextStyle(
                                            color = DarkNavy,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        decorationBox = { inner ->
                                            if (customBudgetInput.isEmpty()) {
                                                Text(
                                                    text = if (isSwahili) "Bajeti (mf. 500k ${org.com.util.CurrencyManager.selectedCurrency.name})" else "Budget (e.g. 500k ${org.com.util.CurrencyManager.selectedCurrency.name})",
                                                    color = Color(0xFF94A3B8),
                                                    fontSize = 11.5.sp
                                                )
                                            }
                                            inner()
                                        },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }

                        // Submit Custom Request via WhatsApp Button
                        Button(
                            onClick = {
                                val roomLabel = when (customRoomType) {
                                    "SINGLE" -> if (isSwahili) "Chumba Kimoja" else "Single Room"
                                    "SELF_CONTAINED" -> if (isSwahili) "Chumba & Choo" else "Self-Contained"
                                    else -> if (isSwahili) "Chumba & Sebule" else "1-Bedroom / Living Room"
                                }
                                val parsedBudgetVal = customBudgetInput.toDoubleOrNull()
                                val budgetStr = if (parsedBudgetVal != null && parsedBudgetVal > 0) org.com.util.CurrencyManager.formatPrice(parsedBudgetVal) else org.com.util.CurrencyManager.formatPrice(400000.0)
                                val reqMsg = if (isSwahili)
                                    "Habari Roomify Market, naomba kuagiza kifurushi cha kileo cha Kuhamia (Custom Move-In Pack) cha ${roomLabel} kwa bajeti ya ${budgetStr}."
                                else
                                    "Hello Roomify Market, I would like to request a Custom Move-In Kit for ${roomLabel} with budget ${budgetStr}."

                                val waUrl = "https://wa.me/255712345678?text=${encodeURIComponent(reqMsg)}"
                                uriHandler.openUri(waUrl)
                            },
                            modifier = Modifier.fillMaxWidth().height(44.dp),
                            shape = RoundedCornerShape(12.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = MarketAmber)
                        ) {
                            Icon(Icons.Default.Send, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSwahili) "Tuma Ombi la Kifurushi cha Kipekee" else "Submit Custom Bundle Request",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
            }
        }
    }
}

private fun encodeURIComponent(str: String): String {
    return str.replace(" ", "%20")
        .replace("\n", "%0A")
        .replace("'", "%27")
        .replace("\"", "%22")
}
