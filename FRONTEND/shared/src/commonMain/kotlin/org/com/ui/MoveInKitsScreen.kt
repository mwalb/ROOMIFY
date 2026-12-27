package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Send
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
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
import org.com.ui.theme.RoomifyColors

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
        get() = "${priceTzs.toLong().toString().reversed().chunked(3).joinToString(",").reversed()} TZS"
}

@Composable
fun MoveInKitsScreen(
    onBackToMarket: () -> Unit,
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
    var customAreaInput by remember { mutableStateOf("") }
    var customNoteInput by remember { mutableStateOf("") }

    val sampleKits = remember {
        listOf(
            MoveInKit(
                id = "kit_1",
                titleEn = "Single Room Essential Kit",
                titleSw = "Kifurushi cha Chumba Kimoja (Essential)",
                roomType = "SINGLE",
                supplierName = "Mwenge Modern Woodworks",
                area = "Mwenge, Dar es Salaam",
                verified = true,
                itemsEn = listOf(
                    "5x6 Solid Wooden Bed",
                    "3-Inch High Density Mattress",
                    "Full Window Curtains (2 Pairs)",
                    "Study / Computer Table & Chair"
                ),
                itemsSw = listOf(
                    "Kitanda cha Mbao 5x6",
                    "Godoro la Bodi Inchi 3",
                    "Mapazia ya Dirisha (Jozi 2)",
                    "Meza na Kiti cha Kusomea"
                ),
                priceTzs = 420_000.0,
                priceTagEn = "Negotiable",
                priceTagSw = "Bei Maelewano",
                deliveryInfoEn = "Free Delivery in Dar",
                deliveryInfoSw = "Usafiri Bure Dar es Salaam",
                contactPhone = "0712345678",
                whatsappPhone = "255712345678"
            ),
            MoveInKit(
                id = "kit_2",
                titleEn = "Self-Contained Starter Pack",
                titleSw = "Kifurushi cha Chumba & Choo (Starter)",
                roomType = "SELF_CONTAINED",
                supplierName = "Sinza Craftsmen Workshop",
                area = "Sinza Afrika Sana",
                verified = true,
                itemsEn = listOf(
                    "5x6 Bed + Spring Mattress",
                    "2-Door Wooden Wardrobe (Kabati)",
                    "Study Desk & Reading Lamp",
                    "6kg Gas Cylinder + Single Burner Rack"
                ),
                itemsSw = listOf(
                    "Kitanda 5x6 + Godoro la Spring",
                    "Kabati la Nguo la Mbao (Milango 2)",
                    "Dawati la Kusomea & Taa",
                    "Mtungi wa Gesi 6kg + Raki ya Kupikia"
                ),
                priceTzs = 850_000.0,
                priceTagEn = "Installments Available",
                priceTagSw = "Lipia Kidogo Kidogo",
                deliveryInfoEn = "Free Delivery & Installation",
                deliveryInfoSw = "Usafiri & Fundi Anafunga Bure",
                contactPhone = "0754123456",
                whatsappPhone = "255754123456"
            ),
            MoveInKit(
                id = "kit_3",
                titleEn = "1-Bedroom / Living Room Full Pack",
                titleSw = "Kifurushi cha Chumba & Sebule (Full)",
                roomType = "LIVING_ROOM",
                supplierName = "Kariakoo Home Comforts",
                area = "Kariakoo, Dar es Salaam",
                verified = true,
                itemsEn = listOf(
                    "L-Shape 5-Seater Sofa Set",
                    "Modern Glass Coffee Table",
                    "5x6 Bed + High Density Mattress",
                    "3-Door Wardrobe + Dressing Mirror",
                    "Full Window Curtains & Living Room Carpet"
                ),
                itemsSw = listOf(
                    "Sofa Set L-Shape Viti 5",
                    "Meza ya Kahawa ya Kioo",
                    "Kitanda 5x6 + Godoro la Bodi",
                    "Kabati Milango 3 + Kioo cha Kujipamba",
                    "Mapazia ya Sebule & Zulia la Sakafuni"
                ),
                priceTzs = 1_350_000.0,
                priceTagEn = "Negotiable",
                priceTagSw = "Bei Maelewano",
                deliveryInfoEn = "Free Transport & Assembly",
                deliveryInfoSw = "Usafiri Bure na Ufungaji",
                contactPhone = "0789123456",
                whatsappPhone = "255789123456"
            ),
            MoveInKit(
                id = "kit_4",
                titleEn = "Single Room Student Budget Kit",
                titleSw = "Kifurushi cha Mwanafunzi (Budget)",
                roomType = "SINGLE",
                supplierName = "UDSM Survey Furniture Hub",
                area = "Mwenge / Survey",
                verified = true,
                itemsEn = listOf(
                    "4.5x6 Wooden Bed Frame",
                    "Density Mattress",
                    "Compact Study Desk",
                    "Window Curtains & Extension Cable"
                ),
                itemsSw = listOf(
                    "Kitanda 4.5x6 cha Mbao",
                    "Godoro Safi la Bodi",
                    "Dawati Dogo la Kusomea",
                    "Pazia la Dirisha & Waya wa Umeme"
                ),
                priceTzs = 320_000.0,
                priceTagEn = "Fixed Price",
                priceTagSw = "Bei Halisi",
                deliveryInfoEn = "Fundi Delivers & Sets Up",
                deliveryInfoSw = "Fundi Anafunga Mahali Pako",
                contactPhone = "0655123456",
                whatsappPhone = "255655123456"
            ),
            MoveInKit(
                id = "kit_5",
                titleEn = "Self-Contained Executive Bundle",
                titleSw = "Kifurushi cha Chumba & Choo (Executive)",
                roomType = "SELF_CONTAINED",
                supplierName = "Kijitonyama Interior Hub",
                area = "Kijitonyama, Dar es Salaam",
                verified = true,
                itemsEn = listOf(
                    "6x6 Hardwood Bed + Orthopedic Mattress",
                    "4-Door Wardrobe with Hangers",
                    "Executive Office Desk & Swivel Chair",
                    "Smart TV Stand / Console Table",
                    "2-Burner Gas Stove + 13kg Gas Cylinder"
                ),
                itemsSw = listOf(
                    "Kitanda Mbao Ngumu 6x6 + Godoro Bodi",
                    "Kabati Milango 4 ya Nguo",
                    "Dawati la Ofisi & Kiti cha Kuzunguka",
                    "Meza ya TV / Stand ya TV",
                    "Jiko la Gesi Bamba 2 + Mtungi 13kg"
                ),
                priceTzs = 1_280_000.0,
                priceTagEn = "Installments Accepted",
                priceTagSw = "Inalipwa kwa Awamu",
                deliveryInfoEn = "Free Delivery in Dar",
                deliveryInfoSw = "Usafiri Bure Dar es Salaam",
                contactPhone = "0713987654",
                whatsappPhone = "255713987654"
            )
        )
    }

    val filteredKits = remember(sampleKits, selectedRoomType) {
        if (selectedRoomType == "ALL") sampleKits
        else sampleKits.filter { it.roomType == selectedRoomType }
    }

    Column(
        modifier = Modifier.fillMaxSize().roomifyAmbientBackground()
    ) {
        // 1. Top White Header Bar
        Surface(
            modifier = Modifier.fillMaxWidth(),
            color = Color.White,
            border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
            shadowElevation = 2.dp
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBackToMarket,
                    modifier = Modifier
                        .size(38.dp)
                        .background(Color(0xFFF1F5F9), CircleShape)
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = "Back",
                        tint = DarkNavy,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isSwahili) "Vifurushi vya Kuhamia" else "Move-In Supplier Kits",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Black,
                        color = DarkNavy
                    )
                    Text(
                        text = if (isSwahili) "Vifurushi vya samani na vitu vya nyumba kutoka kwa mafundi na maduka" else "Complete room bundles from verified suppliers & craftsmen",
                        fontSize = 12.sp,
                        color = Color(0xFF64748B),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 2. Room-Type Filter Tabs Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = if (isSwahili) "Chagua Aina ya Chumba:" else "Select Room Type:",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = DarkNavy
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        data class FilterTab(val key: String, val labelEn: String, val labelSw: String)
                        val tabs = listOf(
                            FilterTab("ALL", "All", "Vyote"),
                            FilterTab("SINGLE", "Single Room", "Chumba Kimoja"),
                            FilterTab("SELF_CONTAINED", "Self-Contained", "Chumba & Choo"),
                            FilterTab("LIVING_ROOM", "1-Bedroom / Living", "Chumba & Sebule")
                        )

                        tabs.forEach { tab ->
                            val isSelected = selectedRoomType == tab.key
                            Surface(
                                onClick = { selectedRoomType = tab.key },
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSelected) DarkNavy else Color.White,
                                border = BorderStroke(1.dp, if (isSelected) DarkNavy else CardBorder),
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isSwahili) tab.labelSw else tab.labelEn,
                                        fontSize = 11.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) Color.White else Color(0xFF334155),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Kits List
            items(filteredKits) { kit ->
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

                        // Price & Delivery Row
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column {
                                    Text(
                                        text = if (isSwahili) "BEI YA KIFURUSHI" else "TOTAL BUNDLE PRICE",
                                        fontSize = 9.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B)
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            text = kit.formattedPrice,
                                            fontSize = 17.sp,
                                            fontWeight = FontWeight.Black,
                                            color = DarkNavy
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
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                )
                                            }
                                        }
                                    }
                                }

                                Surface(
                                    color = Color(0xFFEFF6FF),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = if (isSwahili) kit.deliveryInfoSw else kit.deliveryInfoEn,
                                        fontSize = 10.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF1D4ED8),
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }

                        // Two Primary Action Buttons: WhatsApp & Call Supplier
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            val kitTitle = if (isSwahili) kit.titleSw else kit.titleEn
                            val msg = if (isSwahili)
                                "Habari ${kit.supplierName}, nimeona kifurushi cha '${kitTitle}' (${kit.formattedPrice}) kwenye Roomify Market. Naomba maelezo ya kununua."
                            else
                                "Hello ${kit.supplierName}, I saw your '${kitTitle}' bundle (${kit.formattedPrice}) on Roomify Market. Please share purchase details."

                            Button(
                                onClick = {
                                    val waUrl = "https://wa.me/${kit.whatsappPhone}?text=${encodeURIComponent(msg)}"
                                    uriHandler.openUri(waUrl)
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
                            ) {
                                Icon(Icons.Rounded.Chat, contentDescription = null, tint = Color.White, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isSwahili) "WhatsApp Muuzaji" else "WhatsApp Supplier",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    uriHandler.openUri("tel:${kit.contactPhone}")
                                },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.5.dp, DarkNavy)
                            ) {
                                Icon(Icons.Default.Call, contentDescription = null, tint = DarkNavy, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = if (isSwahili) "Piga Simu" else "Call Supplier",
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = DarkNavy
                                )
                            }
                        }
                    }
                }
            }

            // 4. Custom Request Fallback Card
            item {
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
                                        onValueChange = { customBudgetInput = it },
                                        singleLine = true,
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        textStyle = androidx.compose.ui.text.TextStyle(
                                            color = DarkNavy,
                                            fontSize = 12.5.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        decorationBox = { inner ->
                                            if (customBudgetInput.isEmpty()) {
                                                Text(
                                                    text = if (isSwahili) "Bajeti (e.g. 500k TZS)" else "Budget (e.g. 500k TZS)",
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
                                val budgetStr = customBudgetInput.ifBlank { "400,000 TZS" }
                                val reqMsg = if (isSwahili)
                                    "Habari Roomify Market, naomba kuagiza kifurushi cha kileo cha Kuhamia (Custom Move-In Pack) cha ${roomLabel} kwa bajeti ya TZS ${budgetStr}."
                                else
                                    "Hello Roomify Market, I would like to request a Custom Move-In Kit for ${roomLabel} with budget TZS ${budgetStr}."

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

private fun encodeURIComponent(str: String): String {
    return str.replace(" ", "%20")
        .replace("\n", "%0A")
        .replace("'", "%27")
        .replace("\"", "%22")
}
