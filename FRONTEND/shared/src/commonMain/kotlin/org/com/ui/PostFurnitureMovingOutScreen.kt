package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamedrejeb.calf.core.LocalPlatformContext
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.Furniture
import org.com.model.User
import org.com.ui.components.LocationPickerModal
import org.com.util.CurrencyVisualTransformation

private val DarkNavy = Color(0xFF1E296B)
private val BrandAmber = Color(0xFFD97706)
private val SoftCanvas = Color(0xFFF3F5FA)
private val BorderMuted = Color(0xFFE2E8F0)
private val TextDark = Color(0xFF0F172A)
private val TextMuted = Color(0xFF64748B)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun PostFurnitureMovingOutScreen(
    user: User,
    onBack: () -> Unit,
    onSubmit: (Furniture, List<KmpFile>) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val locManager = LocalLocalizationManager.current
    val isSwahili = locManager.currentLanguage.code == "sw"

    var title by remember { mutableStateOf("") }
    var rawPrice by remember { mutableStateOf("") }
    var selectedCategory by remember { mutableStateOf("Beds & Mattresses") }
    var selectedCondition by remember { mutableStateOf("Good") }
    var isNegotiable by remember { mutableStateOf(true) }
    var pickupArea by remember { mutableStateOf("") }
    var latitude by remember { mutableStateOf("") }
    var longitude by remember { mutableStateOf("") }
    var phone by remember { mutableStateOf(user.phone ?: "") }
    var isSameWhatsapp by remember { mutableStateOf(true) }
    var whatsappPhone by remember { mutableStateOf("") }
    var description by remember { mutableStateOf("") }

    var selectedImages by remember { mutableStateOf(emptyList<KmpFile>()) }
    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val imagesPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { newFiles ->
            if (newFiles.isNotEmpty()) {
                val combined = (selectedImages + newFiles).take(5)
                selectedImages = combined
            }
        }
    )

    val categories = remember(isSwahili) {
        if (isSwahili) {
            listOf(
                "Beds & Mattresses" to "Vitanda & Magodoro",
                "Sofas & Chairs" to "Sofa & Viti",
                "Tables & Desks" to "Meza & Madawati",
                "Storage" to "Makabati & Hifadhi",
                "Kitchen" to "Vifaa vya Jikoni",
                "Decor" to "Mapambo",
                "Electronics" to "Vifaa vya Umeme"
            )
        } else {
            listOf(
                "Beds & Mattresses" to "Beds & Mattresses",
                "Sofas & Chairs" to "Sofas & Chairs",
                "Tables & Desks" to "Tables & Desks",
                "Storage" to "Storage & Wardrobes",
                "Kitchen" to "Kitchen Appliances",
                "Decor" to "Decor & Lighting",
                "Electronics" to "Electronics & TV"
            )
        }
    }

    val conditions = remember(isSwahili) {
        if (isSwahili) {
            listOf(
                "Like New" to "Kipya Kabisa",
                "Good" to "Nzuri",
                "Fair" to "Wastani"
            )
        } else {
            listOf(
                "Like New" to "Like New",
                "Good" to "Good",
                "Fair" to "Fair"
            )
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(SoftCanvas)
            .safeDrawingPadding(),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(vertical = 24.dp, horizontal = 16.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Constrained desktop container
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 760.dp),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, BorderMuted),
                shadowElevation = 2.dp
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    verticalArrangement = Arrangement.spacedBy(20.dp)
                ) {
                    // 1. Header with Back Button
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFFF1F5F9))
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back",
                                tint = DarkNavy
                            )
                        }

                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (isSwahili) "Uza Kifaa Kilichotumika" else "Sell Used / Moving-Out Item",
                                    fontSize = 20.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = TextDark
                                )
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = Color(0xFFFEF3C7),
                                    border = BorderStroke(1.dp, BrandAmber)
                                ) {
                                    Text(
                                        text = if (isSwahili) "Akaunti Hajahitajika" else "No Shop Required",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = BrandAmber,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                    )
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = if (isSwahili) "Weka tangazo moja kwa moja bila akaunti ya duka" else "List furniture directly — no shop account needed",
                                fontSize = 13.sp,
                                color = TextMuted
                            )
                        }
                    }

                    HorizontalDivider(color = BorderMuted)

                    errorMessage?.let { err ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFFEE2E2),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = err,
                                color = Color(0xFF991B1B),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }

                    // 2. Photos Section (1–5)
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = (if (isSwahili) "Picha za Bidhaa (1–5) *" else "Item Photos (1–5) *"),
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            if (selectedImages.size < 5) {
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFF8FAFC))
                                        .border(
                                            width = 1.5.dp,
                                            color = DarkNavy,
                                            shape = RoundedCornerShape(14.dp)
                                        )
                                        .clickable { imagesPicker.launch() },
                                    contentAlignment = Alignment.Center
                                ) {
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.AddAPhoto,
                                            contentDescription = "Add Photo",
                                            tint = DarkNavy,
                                            modifier = Modifier.size(24.dp)
                                        )
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "${selectedImages.size}/5",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = DarkNavy
                                        )
                                    }
                                }
                            }

                            selectedImages.forEachIndexed { index, _ ->
                                Box(
                                    modifier = Modifier
                                        .size(90.dp)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(Color(0xFFE2E8F0)),
                                    contentAlignment = Alignment.TopEnd
                                ) {
                                    Box(
                                        modifier = Modifier.fillMaxSize(),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Image,
                                            contentDescription = "Photo ${index + 1}",
                                            tint = DarkNavy
                                        )
                                    }
                                    IconButton(
                                        onClick = {
                                            selectedImages = selectedImages.filterIndexed { i, _ -> i != index }
                                        },
                                        modifier = Modifier.size(24.dp).padding(2.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Cancel,
                                            contentDescription = "Remove",
                                            tint = Color(0xFFDC2626)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // 3. Item Title *
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isSwahili) "Jina la Kifaa *" else "Item Title *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            placeholder = { Text(if (isSwahili) "mf. Kitanda 5x6 na Godoro" else "e.g. 5x6 Bed + Mattress") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )
                    }

                    // 4. Category Chips *
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isSwahili) "Kipengele *" else "Category *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState())
                        ) {
                            categories.forEach { (catKey, catLabel) ->
                                val isSelected = selectedCategory == catKey
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCategory = catKey },
                                    label = {
                                        Text(
                                            text = catLabel,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = DarkNavy,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0xFFF1F5F9),
                                        labelColor = TextDark
                                    )
                                )
                            }
                        }
                    }

                    // 5. Condition Chips *
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = if (isSwahili) "Hali ya Kifaa *" else "Condition *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            conditions.forEach { (condKey, condLabel) ->
                                val isSelected = selectedCondition == condKey
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { selectedCondition = condKey },
                                    label = {
                                        Text(
                                            text = condLabel,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                        )
                                    },
                                    shape = RoundedCornerShape(999.dp),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = BrandAmber,
                                        selectedLabelColor = Color.White,
                                        containerColor = Color(0xFFF1F5F9),
                                        labelColor = TextDark
                                    )
                                )
                            }
                        }
                    }

                    // 6. Price (TZS) * with Comma Visual Transformation
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isSwahili) "Bei (TZS) *" else "Price (TZS) *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        OutlinedTextField(
                            value = rawPrice,
                            onValueChange = { input ->
                                rawPrice = input.filter { it.isDigit() }
                            },
                            placeholder = { Text("e.g. 250,000") },
                            leadingIcon = {
                                Text(
                                    text = "TZS",
                                    fontWeight = FontWeight.Bold,
                                    color = TextMuted,
                                    fontSize = 13.sp,
                                    modifier = Modifier.padding(start = 12.dp)
                                )
                            },
                            visualTransformation = CurrencyVisualTransformation(),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { isNegotiable = !isNegotiable }
                        ) {
                            Checkbox(
                                checked = isNegotiable,
                                onCheckedChange = { isNegotiable = it },
                                colors = CheckboxDefaults.colors(checkedColor = DarkNavy)
                            )
                            Text(
                                text = if (isSwahili) "Maongezi yapo (Negotiable)" else "Negotiable price",
                                fontSize = 13.sp,
                                color = TextDark
                            )
                        }
                    }

                    // 7. Pickup Area / Location *
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isSwahili) "Eneo la Kuchukulia (Pickup Area) *" else "Pickup Area / Location *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = pickupArea,
                                onValueChange = { pickupArea = it },
                                placeholder = { Text(if (isSwahili) "mf. Sinza, UDSM, Mwenge..." else "e.g. Sinza, UDSM, Mwenge...") },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                            OutlinedButton(
                                onClick = { showLocationPicker = true },
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, DarkNavy)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.PinDrop,
                                    contentDescription = "Pin Map",
                                    tint = DarkNavy,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = if (isSwahili) "Weka Map" else "Pin Map",
                                    color = DarkNavy,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 12.sp
                                )
                            }
                        }
                    }

                    // 8. Contact Phone & WhatsApp
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = if (isSwahili) "Namba ya Simu & WhatsApp *" else "Contact Phone / WhatsApp *",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        OutlinedTextField(
                            value = phone,
                            onValueChange = { phone = it },
                            label = { Text(if (isSwahili) "Namba ya Simu *" else "Phone Number *") },
                            placeholder = { Text("0712345678") },
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            singleLine = true
                        )

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.clickable { isSameWhatsapp = !isSameWhatsapp }
                        ) {
                            Checkbox(
                                checked = isSameWhatsapp,
                                onCheckedChange = { isSameWhatsapp = it },
                                colors = CheckboxDefaults.colors(checkedColor = DarkNavy)
                            )
                            Text(
                                text = if (isSwahili) "WhatsApp ni namba hii hii" else "Same number for WhatsApp",
                                fontSize = 13.sp,
                                color = TextDark
                            )
                        }

                        if (!isSameWhatsapp) {
                            OutlinedTextField(
                                value = whatsappPhone,
                                onValueChange = { whatsappPhone = it },
                                label = { Text("WhatsApp Number") },
                                placeholder = { Text("0712345678") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp),
                                singleLine = true
                            )
                        }
                    }

                    // 9. Short Description (Optional)
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isSwahili) "Maelezo ya Ziada (Optional)" else "Short Description (Optional)",
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            placeholder = { Text(if (isSwahili) "mf. Ninahama tarehe 30, kifaa kiko vizuri sana..." else "e.g. Moving out by 30th, item in excellent condition...") },
                            modifier = Modifier.fillMaxWidth().heightIn(min = 90.dp),
                            shape = RoundedCornerShape(12.dp),
                            maxLines = 4
                        )
                    }

                    Spacer(Modifier.height(8.dp))

                    // 10. Primary Submit CTA
                    Button(
                        onClick = {
                            if (title.isBlank()) {
                                errorMessage = if (isSwahili) "Weka jina la kifaa" else "Please enter item title"
                                return@Button
                            }
                            val priceVal = rawPrice.toDoubleOrNull() ?: 0.0
                            if (priceVal <= 0.0) {
                                errorMessage = if (isSwahili) "Weka bei halali" else "Please enter a valid price"
                                return@Button
                            }
                            if (pickupArea.isBlank()) {
                                errorMessage = if (isSwahili) "Weka eneo la kuchukulia" else "Please enter pickup area"
                                return@Button
                            }
                            if (phone.isBlank()) {
                                errorMessage = if (isSwahili) "Weka namba ya simu" else "Please enter contact phone"
                                return@Button
                            }

                            errorMessage = null
                            isSubmitting = true

                            val finalWhatsapp = if (isSameWhatsapp) phone else whatsappPhone

                            val createdFurniture = Furniture(
                                title = title.trim(),
                                description = description.trim(),
                                price = priceVal,
                                category = selectedCategory,
                                condition = selectedCondition,
                                postedBy = user.id,
                                ownerName = user.name,
                                contactPhone = phone.trim(),
                                whatsappPhone = finalWhatsapp.trim(),
                                contactEmail = user.email,
                                address = pickupArea.trim(),
                                latitude = latitude.toDoubleOrNull() ?: -6.7924,
                                longitude = longitude.toDoubleOrNull() ?: 39.2083,
                                shopId = null,
                                status = "AVAILABLE"
                            )

                            onSubmit(createdFurniture, selectedImages)
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        shape = RoundedCornerShape(14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = DarkNavy,
                            contentColor = Color.White
                        )
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                color = Color.White,
                                modifier = Modifier.size(22.dp),
                                strokeWidth = 2.5.dp
                            )
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = if (isSwahili) "INACHAPISHA..." else "PUBLISHING...",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Publish,
                                contentDescription = "Publish",
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isSwahili) "Weka Tangazo" else "Publish Item",
                                fontWeight = FontWeight.Bold,
                                fontSize = 15.sp
                            )
                        }
                    }
                }
            }
        }

        if (showLocationPicker) {
            LocationPickerModal(
                currentLat = latitude.ifBlank { null },
                currentLng = longitude.ifBlank { null },
                initialSearch = pickupArea.ifBlank { null },
                onConfirmed = { res ->
                    latitude = res.latitude.toString()
                    longitude = res.longitude.toString()
                    val addrStr = res.formattedAddress.ifBlank { res.address }
                    if (addrStr.isNotBlank()) {
                        pickupArea = addrStr
                    }
                    showLocationPicker = false
                },
                onDismiss = { showLocationPicker = false }
            )
        }
    }
}
