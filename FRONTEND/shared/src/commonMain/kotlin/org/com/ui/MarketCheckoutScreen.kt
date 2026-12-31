package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ShoppingBag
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.Furniture
import org.com.model.MarketCheckoutRequest
import org.com.model.MarketCheckoutResult
import org.com.model.MarketOrder
import org.com.model.MoveInKit
import org.com.model.Payment
import org.com.model.User
import org.com.ui.components.RoomifyImage
import org.com.util.ApproxCurrencyNote
import org.com.util.CurrencyManager

private val PrimaryColor = Color(0xFF1A237E)
private val PrimaryLight = Color(0xFF3F51B5)
private val SuccessColor = Color(0xFF2E7D32)
private val PendingYellow = Color(0xFFF59E0B)

enum class PurchaseCheckoutStep {
    ORDER_SUMMARY, // Step 1: Delivery & Order Details
    PAYMENT,       // Step 2: Payment Provider & Phone Input
    RECEIPT        // Step 3: Payment Success / Receipt
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MarketCheckoutScreen(
    product: Furniture? = null,
    kit: MoveInKit? = null,
    currentUser: User? = null,
    onBack: () -> Unit,
    onCheckoutConfirmed: suspend (MarketCheckoutRequest) -> MarketCheckoutResult,
    onDone: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val strings = LocalRoomifyStrings.current
    val currentLang = LocalLocalizationManager.current.currentLanguage
    val isSwahili = currentLang == Language.SWAHILI

    val itemTitle = product?.title ?: kit?.title(isSwahili) ?: "Item"
    val itemType = if (kit != null) "MOVE_IN_KIT" else "PRODUCT"
    val itemId = product?.id?.toString() ?: kit?.id ?: ""
    val supplierName = product?.ownerName ?: kit?.supplierName ?: "Roomify Market Supplier"
    val supplierPhone = product?.contactPhone ?: kit?.contactPhone ?: "255712345678"
    val unitPriceTzs = product?.price ?: kit?.priceTzs ?: 0.0
    val maxStock = if (product != null && product.stockQuantity > 0) product.stockQuantity else 99

    var currentStep by remember { mutableStateOf(PurchaseCheckoutStep.ORDER_SUMMARY) }

    // Step 1 State: Buyer & Delivery details
    var quantity by remember { mutableStateOf(1) }
    var buyerName by remember { mutableStateOf(currentUser?.name ?: "") }
    var buyerPhone by remember { mutableStateOf(currentUser?.phone ?: "") }
    var deliveryArea by remember { mutableStateOf(currentUser?.locationArea ?: "") }
    var deliveryNote by remember { mutableStateOf("") }
    var step1Error by remember { mutableStateOf<String?>(null) }

    // Step 2 State: Payment details
    var selectedPaymentMethod by remember { mutableStateOf("M-Pesa") }
    var paymentPhoneNumber by remember { mutableStateOf(currentUser?.phone ?: "") }
    var phoneValidationError by remember { mutableStateOf<String?>(null) }
    var isSubmitting by remember { mutableStateOf(false) }
    var checkoutError by remember { mutableStateOf<String?>(null) }

    // Step 3 State: Confirmed Result
    var confirmedOrder by remember { mutableStateOf<MarketOrder?>(null) }
    var confirmedPayment by remember { mutableStateOf<Payment?>(null) }
    var referenceNumber by remember { mutableStateOf("") }

    val totalTzs = unitPriceTzs * quantity

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryColor, PrimaryLight)))
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding(),
        contentAlignment = Alignment.Center
    ) {
        val width = maxWidth
        val isExpanded = width >= 840.dp
        val isCompact = width < 600.dp

        Card(
            modifier = Modifier
                .padding(horizontal = if (isCompact) 16.dp else 24.dp, vertical = 24.dp)
                .widthIn(max = if (isExpanded) 780.dp else 560.dp)
                .fillMaxWidth(),
            shape = RoundedCornerShape(if (isExpanded) 20.dp else 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color.White),
            elevation = CardDefaults.cardElevation(defaultElevation = 12.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(if (isExpanded) 28.dp else 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Header Navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = {
                            when (currentStep) {
                                PurchaseCheckoutStep.ORDER_SUMMARY -> onBack()
                                PurchaseCheckoutStep.PAYMENT -> currentStep = PurchaseCheckoutStep.ORDER_SUMMARY
                                PurchaseCheckoutStep.RECEIPT -> onDone()
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = PrimaryColor, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = when (currentStep) {
                            PurchaseCheckoutStep.ORDER_SUMMARY -> if (isSwahili) "Muhtasari wa Oda" else "Order & Delivery Summary"
                            PurchaseCheckoutStep.PAYMENT -> if (isSwahili) "Chagua Njia ya Malipo" else "Select Payment Method"
                            PurchaseCheckoutStep.RECEIPT -> if (isSwahili) "Risiti ya Malipo" else "Payment Receipt"
                        },
                        fontSize = 17.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryColor,
                        modifier = Modifier.padding(start = 8.dp)
                    )
                }

                Spacer(Modifier.height(16.dp))

                // Progress Step Indicators
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val step1Active = currentStep == PurchaseCheckoutStep.ORDER_SUMMARY
                    val step2Active = currentStep == PurchaseCheckoutStep.PAYMENT
                    val step3Active = currentStep == PurchaseCheckoutStep.RECEIPT

                    val step1Done = currentStep == PurchaseCheckoutStep.PAYMENT || currentStep == PurchaseCheckoutStep.RECEIPT
                    val step2Done = currentStep == PurchaseCheckoutStep.RECEIPT

                    StepBadge(1, if (isSwahili) "Oda & Maelezo" else "Order Details", active = step1Active, completed = step1Done)
                    HorizontalDivider(modifier = Modifier.weight(0.2f), color = Color(0xFFCBD5E1))
                    StepBadge(2, if (isSwahili) "Malipo" else "Payment", active = step2Active, completed = step2Done)
                    HorizontalDivider(modifier = Modifier.weight(0.2f), color = Color(0xFFCBD5E1))
                    StepBadge(3, if (isSwahili) "Risiti" else "Receipt", active = step3Active, completed = step3Active)
                }

                Spacer(Modifier.height(20.dp))

                // Step Content
                when (currentStep) {
                    // ============================================================
                    // STEP 1: ORDER & DELIVERY SUMMARY
                    // ============================================================
                    PurchaseCheckoutStep.ORDER_SUMMARY -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Item / Starter Kit Card Summary
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    if (product != null && !product.firstImageUrl.isNullOrBlank()) {
                                        RoomifyImage(
                                            url = product.firstImageUrl!!,
                                            contentDescription = itemTitle,
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.size(64.dp).clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Box(
                                            modifier = Modifier
                                                .size(64.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(PrimaryColor.copy(alpha = 0.1f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                if (kit != null) Icons.Rounded.ShoppingBag else Icons.Default.Chair,
                                                contentDescription = null,
                                                tint = PrimaryColor,
                                                modifier = Modifier.size(30.dp)
                                            )
                                        }
                                    }

                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text(itemTitle, fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF0F172A), maxLines = 2, overflow = TextOverflow.Ellipsis)
                                        Text("${if (isSwahili) "Muuzaji:" else "Supplier:"} $supplierName", fontSize = 12.sp, color = Color(0xFF64748B))
                                        Text(
                                            text = CurrencyManager.formatPrice(unitPriceTzs),
                                            fontWeight = FontWeight.ExtraBold,
                                            fontSize = 14.sp,
                                            color = PrimaryColor
                                        )
                                    }
                                }
                            }

                            // Included Items checklist for Move-In Kit
                            if (kit != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFEFF6FF),
                                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        Text(
                                            text = if (isSwahili) "Vitu Vilivyojumuishwa Kwenye Kifurushi:" else "Included Items in Bundle:",
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryColor
                                        )
                                        kit.items(isSwahili).forEach { item ->
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessColor, modifier = Modifier.size(14.dp))
                                                Text(item, fontSize = 12.sp, color = Color(0xFF1E293B))
                                            }
                                        }
                                    }
                                }
                            }

                            // Product Quantity Stepper (if product)
                            if (product != null) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = if (isSwahili) "Idadi ya Bidhaa (Quantity):" else "Quantity:",
                                        fontSize = 13.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFF334155)
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        OutlinedIconButton(
                                            onClick = { if (quantity > 1) quantity-- },
                                            enabled = quantity > 1,
                                            modifier = Modifier.size(36.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("-", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        }

                                        Text(
                                            text = "$quantity",
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryColor,
                                            modifier = Modifier.padding(horizontal = 8.dp)
                                        )

                                        OutlinedIconButton(
                                            onClick = { if (quantity < maxStock) quantity++ },
                                            enabled = quantity < maxStock,
                                            modifier = Modifier.size(36.dp),
                                            shape = RoundedCornerShape(8.dp)
                                        ) {
                                            Text("+", fontWeight = FontWeight.Bold, fontSize = 18.sp)
                                        }
                                    }
                                }
                            }

                            HorizontalDivider(color = Color(0xFFE2E8F0))

                            // Buyer & Delivery Input Fields
                            Text(
                                text = if (isSwahili) "Maelezo ya Mteja & Eneo la Kufikishiwa" else "Buyer & Delivery Details",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )

                            OutlinedTextField(
                                value = buyerName,
                                onValueChange = { buyerName = it },
                                label = { Text(if (isSwahili) "Jina Kamili *" else "Full Name *") },
                                leadingIcon = { Icon(Icons.Default.Person, null, tint = PrimaryColor) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = buyerPhone,
                                onValueChange = { buyerPhone = it },
                                label = { Text(if (isSwahili) "Namba ya Simu *" else "Phone Number *") },
                                leadingIcon = { Icon(Icons.Default.Call, null, tint = PrimaryColor) },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = deliveryArea,
                                onValueChange = { deliveryArea = it },
                                label = { Text(if (isSwahili) "Eneo la Kufikishiwa / Mtaa *" else "Delivery Area / Mtaa *") },
                                leadingIcon = { Icon(Icons.Default.LocationOn, null, tint = PrimaryColor) },
                                placeholder = { Text("Mfano: Sinza Mori, Dar es Salaam") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            OutlinedTextField(
                                value = deliveryNote,
                                onValueChange = { deliveryNote = it },
                                label = { Text(if (isSwahili) "Maelezo ya Ziada (Optional)" else "Delivery Note (Optional)") },
                                leadingIcon = { Icon(Icons.Default.Notes, null, tint = PrimaryColor) },
                                placeholder = { Text("Mfano: Kituo cha Basi cha Afrika Sana karibu na Msikiti") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            )

                            if (step1Error != null) {
                                Text(
                                    text = step1Error!!,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Total Price Calculation Banner
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = Color(0xFFF1F5F9),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column {
                                        Text(
                                            text = if (isSwahili) "JUMLA KUU YA KULIPA" else "TOTAL AMOUNT TO PAY",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF64748B)
                                        )
                                        ApproxCurrencyNote()
                                    }
                                    Text(
                                        text = CurrencyManager.formatPrice(totalTzs),
                                        fontSize = 18.sp,
                                        fontWeight = FontWeight.Black,
                                        color = PrimaryColor
                                    )
                                }
                            }

                            // Continue CTA Button
                            Button(
                                onClick = {
                                    if (buyerName.isBlank() || buyerPhone.isBlank() || deliveryArea.isBlank()) {
                                        step1Error = if (isSwahili) "Tafadhali jaza Jina, Simu, na Eneo la Kufikishiwa." else "Please enter Name, Phone, and Delivery Area."
                                    } else {
                                        step1Error = null
                                        currentStep = PurchaseCheckoutStep.PAYMENT
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(50.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                            ) {
                                Text(
                                    text = if (isSwahili) "Endelea Kulipa" else "Proceed to Payment",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                                Spacer(Modifier.width(8.dp))
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }

                    // ============================================================
                    // STEP 2: PAYMENT METHOD & INITIATION
                    // ============================================================
                    PurchaseCheckoutStep.PAYMENT -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Text(
                                text = if (isSwahili) "Chagua Njia ya Malipo" else "Select Payment Method",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A)
                            )

                            // Tanzanian Payment Options
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                TanzanianPaymentOptions.forEach { option ->
                                    val isSelected = selectedPaymentMethod == option.id
                                    Surface(
                                        onClick = { selectedPaymentMethod = option.id },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) Color(0xFFEFF6FF) else Color.White,
                                        border = BorderStroke(1.5.dp, if (isSelected) PrimaryColor else Color(0xFFE2E8F0)),
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(12.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                                RadioButton(selected = isSelected, onClick = { selectedPaymentMethod = option.id })
                                                Column {
                                                    Text(option.title, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF0F172A))
                                                    Text(option.helperText, fontSize = 11.5.sp, color = Color(0xFF64748B))
                                                }
                                            }
                                            Surface(
                                                color = option.badgeBgColor,
                                                shape = RoundedCornerShape(6.dp)
                                            ) {
                                                Text(
                                                    option.badgeText,
                                                    color = option.badgeTextColor,
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }

                            // Payment Phone Input for Mobile Money
                            val isMobileMoney = selectedPaymentMethod in listOf("M-Pesa", "Airtel Money", "Mixx by Yas", "HaloPesa", "AzamPesa")
                            if (isMobileMoney) {
                                OutlinedTextField(
                                    value = paymentPhoneNumber,
                                    onValueChange = {
                                        paymentPhoneNumber = it
                                        phoneValidationError = null
                                    },
                                    label = { Text(if (isSwahili) "Namba ya Simu ya Malipo (M-Pesa/Airtel/Mixx) *" else "Payer Mobile Phone Number *") },
                                    leadingIcon = { Icon(Icons.Default.PhoneAndroid, null, tint = PrimaryColor) },
                                    placeholder = { Text("0712 345 678") },
                                    isError = phoneValidationError != null,
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(12.dp)
                                )

                                if (phoneValidationError != null) {
                                    Text(
                                        text = phoneValidationError!!,
                                        fontSize = 12.sp,
                                        color = MaterialTheme.colorScheme.error,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }

                            if (checkoutError != null) {
                                Text(
                                    text = checkoutError!!,
                                    fontSize = 12.5.sp,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            // Pay CTA Button
                            Button(
                                onClick = {
                                    val normalizedPhone = if (isMobileMoney) normalizeTanzanianPhoneNumber(paymentPhoneNumber) else paymentPhoneNumber
                                    if (isMobileMoney && normalizedPhone == null) {
                                        phoneValidationError = if (isSwahili) "Tafadhali ingiza namba sahihi ya simu ya Tanzania (mfano: 0712345678)." else "Please enter a valid 9-digit Tanzanian phone number (e.g. 0712345678)."
                                    } else {
                                        phoneValidationError = null
                                        isSubmitting = true
                                        checkoutError = null

                                        scope.launch {
                                            val req = MarketCheckoutRequest(
                                                itemType = itemType,
                                                itemId = itemId,
                                                itemTitle = itemTitle,
                                                supplierName = supplierName,
                                                supplierPhone = supplierPhone,
                                                quantity = quantity,
                                                unitPriceTzs = unitPriceTzs,
                                                buyerName = buyerName,
                                                buyerPhone = buyerPhone,
                                                deliveryArea = deliveryArea,
                                                deliveryNote = deliveryNote,
                                                provider = selectedPaymentMethod,
                                                phone = normalizedPhone ?: paymentPhoneNumber
                                            )

                                            val result = onCheckoutConfirmed(req)
                                            isSubmitting = false
                                            if (result.success) {
                                                confirmedOrder = result.order
                                                confirmedPayment = result.payment
                                                referenceNumber = result.referenceNumber ?: result.order?.referenceNumber ?: "RMF-1042"
                                                currentStep = PurchaseCheckoutStep.RECEIPT
                                            } else {
                                                checkoutError = result.errorMessage ?: "Failed to process payment"
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(12.dp),
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text(if (isSwahili) "Inashughulikia Malipo..." else "Processing Payment...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                } else {
                                    Text(
                                        text = "${if (isSwahili) "Lipa Sasa" else "Pay Now"} — ${CurrencyManager.formatPrice(totalTzs)}",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 14.5.sp,
                                        color = Color.White
                                    )
                                }
                            }
                        }
                    }

                    // ============================================================
                    // STEP 3: PAYMENT SUCCESSFUL / RECEIPT
                    // ============================================================
                    PurchaseCheckoutStep.RECEIPT -> {
                        val orderRef = referenceNumber.ifBlank { confirmedOrder?.referenceNumber ?: "#RMF-1042" }
                        val isPaid = confirmedPayment?.status?.equals("SUCCESS", ignoreCase = true) == true ||
                                confirmedOrder?.status?.equals("PAID", ignoreCase = true) == true ||
                                confirmedOrder?.status?.equals("PENDING_DELIVERY", ignoreCase = true) == true

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = SuccessColor.copy(alpha = 0.12f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Rounded.CheckCircle,
                                        contentDescription = null,
                                        tint = SuccessColor,
                                        modifier = Modifier.size(38.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (isSwahili) "Malipo Yamefanikiwa!" else "Payment Successful!",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )

                            // Status Badge
                            Surface(
                                color = SuccessColor.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, SuccessColor.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(SuccessColor))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "${if (isSwahili) "Kumbukumbu ya Oda:" else "Order Reference:"} $orderRef",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = SuccessColor
                                    )
                                }
                            }

                            // Receipt Details Card
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text(
                                        text = if (isSwahili) "MAELEZO YA RISITI YA ODA" else "PURCHASE RECEIPT DETAILS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.6.sp
                                    )

                                    HorizontalDivider(color = Color(0xFFE2E8F0))

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isSwahili) "Kipengele / Kifurushi" else "Item / Bundle", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(itemTitle, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isSwahili) "Idadi" else "Quantity", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text("$quantity", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isSwahili) "Mteja" else "Buyer Name", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(buyerName, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isSwahili) "Eneo la Kufikishiwa" else "Delivery Area", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(deliveryArea, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                        Text(if (isSwahili) "Njia ya Malipo" else "Payment Method", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(selectedPaymentMethod, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                    }

                                    HorizontalDivider(color = Color(0xFFE2E8F0))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(if (isSwahili) "Kiasi Kilicholipwa" else "Amount Paid", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                        Text(CurrencyManager.formatPrice(totalTzs), fontSize = 16.sp, fontWeight = FontWeight.Black, color = PrimaryColor)
                                    }
                                }
                            }

                            // Actions: Share Receipt on WhatsApp & Done
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                OutlinedButton(
                                    onClick = {
                                        val msg = if (isSwahili)
                                            "Habari $supplierName, nimelipa oda '$itemTitle' (Kumbukumbu: $orderRef, Kiasi: ${CurrencyManager.formatPrice(totalTzs)}). Eneo la kufikishiwa: $deliveryArea. Tafadhali andaa mzigo."
                                        else
                                            "Hello $supplierName, I have completed payment for order '$itemTitle' (Ref: $orderRef, Amount: ${CurrencyManager.formatPrice(totalTzs)}). Delivery area: $deliveryArea."
                                        val waUrl = "https://wa.me/$supplierPhone?text=${encodeURIComponent(msg)}"
                                        uriHandler.openUri(waUrl)
                                    },
                                    modifier = Modifier.weight(1.1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, Color(0xFF25D366))
                                ) {
                                    Icon(Icons.Default.Chat, contentDescription = null, tint = Color(0xFF25D366), modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isSwahili) "Tuma Risiti WhatsApp" else "Share Receipt WhatsApp",
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        color = Color(0xFF25D366),
                                        maxLines = 1
                                    )
                                }

                                Button(
                                    onClick = onDone,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                ) {
                                    Text(if (isSwahili) "Maliza" else "Done", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StepBadge(stepNumber: Int, title: String, active: Boolean, completed: Boolean) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        Surface(
            modifier = Modifier.size(24.dp),
            shape = CircleShape,
            color = when {
                completed -> SuccessColor
                active -> PrimaryColor
                else -> Color(0xFFCBD5E1)
            }
        ) {
            Box(contentAlignment = Alignment.Center) {
                if (completed) {
                    Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(14.dp))
                } else {
                    Text("$stepNumber", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
        Text(
            text = title,
            fontSize = 11.5.sp,
            fontWeight = if (active || completed) FontWeight.Bold else FontWeight.Normal,
            color = if (active || completed) Color(0xFF0F172A) else Color(0xFF64748B)
        )
    }
}

private fun encodeURIComponent(str: String): String {
    return str.replace(" ", "%20")
        .replace("\n", "%0A")
        .replace("'", "%27")
        .replace("\"", "%22")
}

