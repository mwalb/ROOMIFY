package org.com.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import org.com.i18n.LocalRoomifyStrings
import org.com.model.Booking
import org.com.model.Payment
import org.com.model.Room

private val PrimaryColor = Color(0xFF1A237E)
private val PrimaryLight = Color(0xFF3F51B5)
private val SuccessColor = Color(0xFF2E7D32)
private val PendingYellow = Color(0xFFF59E0B)

enum class BookingStep {
    CHECKOUT,     // Step 1: Booking & Payment
    CONFIRMATION  // Step 2: Confirmation & Receipt
}

data class BookingConfirmationResult(
    val success: Boolean,
    val booking: Booking? = null,
    val payment: Payment? = null,
    val errorMessage: String? = null
)

data class PaymentOptionConfig(
    val id: String,
    val title: String,
    val helperText: String,
    val badgeText: String,
    val badgeBgColor: Color,
    val badgeTextColor: Color = Color.White
)

val TanzanianPaymentOptions = listOf(
    PaymentOptionConfig(
        id = "M-Pesa",
        title = "M-Pesa",
        helperText = "Pay using Vodacom M-Pesa",
        badgeText = "M-PESA",
        badgeBgColor = Color(0xFFE50914)
    ),
    PaymentOptionConfig(
        id = "Airtel Money",
        title = "Airtel Money",
        helperText = "Pay using Airtel Money",
        badgeText = "AIRTEL",
        badgeBgColor = Color(0xFFE2001A)
    ),
    PaymentOptionConfig(
        id = "Mixx by Yas",
        title = "Mixx by Yas",
        helperText = "Pay using Mixx mobile money",
        badgeText = "MIXX",
        badgeBgColor = Color(0xFF8B5CF6)
    ),
    PaymentOptionConfig(
        id = "HaloPesa",
        title = "HaloPesa",
        helperText = "Pay using HaloPesa",
        badgeText = "HALO",
        badgeBgColor = Color(0xFFF97316)
    ),
    PaymentOptionConfig(
        id = "AzamPesa",
        title = "AzamPesa",
        helperText = "Pay using AzamPesa",
        badgeText = "AZAM",
        badgeBgColor = Color(0xFF0284C7)
    ),
    PaymentOptionConfig(
        id = "Bank Transfer",
        title = "Bank Transfer",
        helperText = "Pay directly from local bank (NMB / CRDB)",
        badgeText = "BANK",
        badgeBgColor = Color(0xFF1E3A8A)
    ),
    PaymentOptionConfig(
        id = "Card",
        title = "Card Payment",
        helperText = "Pay securely using Visa or Mastercard",
        badgeText = "CARD",
        badgeBgColor = Color(0xFF334155)
    )
)

fun formatDeduplicatedLocation(location: String?, room: Room? = null): String {
    val rawStr = when {
        !location.isNullOrBlank() -> location
        room != null -> listOfNotNull(room.mtaa, room.district, room.region, room.address)
            .filter { it.isNotBlank() }
            .joinToString(", ")
        else -> ""
    }

    if (rawStr.isBlank()) return "Dar es Salaam"

    val rawParts = rawStr.split(",").map { it.trim() }.filter { it.isNotBlank() }
    val parts = mutableListOf<String>()
    val seen = mutableSetOf<String>()

    for (part in rawParts) {
        val key = part.lowercase()
        if (key !in seen) {
            seen.add(key)
            parts.add(part)
        }
    }

    if (parts.size == 1 && room != null && !room.region.isNullOrBlank()) {
        val regKey = room.region.trim().lowercase()
        if (parts[0].lowercase() != regKey) {
            parts.add(room.region.trim())
        }
    }

    return if (parts.isNotEmpty()) parts.joinToString(", ") else "Dar es Salaam"
}

fun getUnitIdentifier(room: Room): String? {
    val unitNum = room.unitNumber?.trim()
    if (!unitNum.isNullOrBlank()) {
        return if (unitNum.startsWith("Unit", ignoreCase = true) ||
            unitNum.startsWith("Room", ignoreCase = true) ||
            unitNum.startsWith("Apt", ignoreCase = true)
        ) {
            unitNum
        } else {
            "Unit $unitNum"
        }
    }
    if (room.floorNumber != null && room.floorNumber > 0) {
        return "Floor ${room.floorNumber}"
    }
    return null
}

fun normalizeTanzanianPhoneNumber(rawInput: String): String? {
    val trimmed = rawInput.trim()
    if (trimmed.isBlank()) return null

    var digitsOnly = trimmed.replace(Regex("[^0-9+]"), "")

    if (digitsOnly.startsWith("+255")) {
        digitsOnly = digitsOnly.substring(4)
    } else if (digitsOnly.startsWith("255")) {
        digitsOnly = digitsOnly.substring(3)
    }

    if (digitsOnly.startsWith("0")) {
        digitsOnly = digitsOnly.substring(1)
    }

    if (digitsOnly.length == 9 && (digitsOnly.startsWith("7") || digitsOnly.startsWith("6"))) {
        return digitsOnly
    }
    return null
}

fun formatTzs(amount: Double): String {
    val longVal = amount.toLong()
    val formatted = longVal.toString()
        .reversed()
        .chunked(3)
        .joinToString(",")
        .reversed()
    return "$formatted TZS"
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(
    room: Room,
    onBack: () -> Unit,
    onConfirmBooking: suspend (Booking, String, String) -> BookingConfirmationResult,
    onViewMyBookings: () -> Unit = {},
    onMessageOwner: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val today = try {
        Instant.fromEpochMilliseconds(org.com.currentTimeMillis())
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
    } catch (e: Exception) {
        LocalDate(2026, 12, 1)
    }

    var currentStep by remember { mutableStateOf(BookingStep.CHECKOUT) }

    val minAdvanceMonths = remember(room.rentAdvanceMonths) {
        if (room.rentAdvanceMonths > 0) room.rentAdvanceMonths else 1
    }

    var startDate by remember { mutableStateOf(today.plus(1, DateTimeUnit.DAY)) }
    var durationMonths by remember { mutableStateOf(minAdvanceMonths) }
    var selectedDuration by remember { mutableStateOf("$minAdvanceMonths Month${if (minAdvanceMonths > 1) "s" else ""}") }
    var endDate by remember { mutableStateOf(startDate.plus(durationMonths, DateTimeUnit.MONTH)) }

    var occupants by remember { mutableStateOf(1) }
    var specialRequests by remember { mutableStateOf("") }
    var showTermsExpanded by remember { mutableStateOf(false) }

    var selectedPaymentMethod by remember { mutableStateOf("M-Pesa") }
    var paymentPhoneNumber by remember { mutableStateOf("") }
    var phoneValidationError by remember { mutableStateOf<String?>(null) }

    var cardNumber by remember { mutableStateOf("") }
    var cardExpiry by remember { mutableStateOf("") }
    var cardCvv by remember { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var copyNoticeMessage by remember { mutableStateOf<String?>(null) }
    var showOccupantsDropdown by remember { mutableStateOf(false) }

    var confirmedBooking by remember { mutableStateOf<Booking?>(null) }
    var confirmedPayment by remember { mutableStateOf<Payment?>(null) }

    val maxGuests = if (room.maxGuests > 0) room.maxGuests else 1

    fun updateDuration(months: Int) {
        if (months < minAdvanceMonths) return
        durationMonths = months
        selectedDuration = "$months Month${if (months > 1) "s" else ""}"
        endDate = startDate.plus(durationMonths, DateTimeUnit.MONTH)
    }

    val monthlyRent = room.price
    val totalRentTzs = monthlyRent * durationMonths
    val dalaliFee = room.effectiveFacilitationFee
    val totalUpfrontTzs = totalRentTzs + dalaliFee

    val isMobileMoney = selectedPaymentMethod in listOf("M-Pesa", "Airtel Money", "Mixx by Yas", "HaloPesa", "AzamPesa")

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryColor, PrimaryLight))),
        contentAlignment = Alignment.Center
    ) {
        val width = maxWidth
        val isExpanded = width >= 840.dp
        val isCompact = width < 600.dp

        Card(
            modifier = Modifier
                .padding(horizontal = if (isCompact) 16.dp else 24.dp, vertical = 24.dp)
                .widthIn(max = if (isExpanded) 820.dp else 600.dp)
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
                                BookingStep.CHECKOUT -> onBack()
                                BookingStep.CONFIRMATION -> onBack()
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = PrimaryColor, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = when (currentStep) {
                            BookingStep.CHECKOUT -> "1. Booking & Payment"
                            BookingStep.CONFIRMATION -> "2. Confirmation & Receipt"
                        },
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = if (isCompact) 15.sp else 17.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PrimaryColor
                    )
                    Spacer(Modifier.size(36.dp))
                }

                Spacer(Modifier.height(14.dp))

                // Progress Stepper Bar (2 Steps, concise labels on compact phones)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepChip(
                        label = if (isCompact) "1. Payment" else "1. Booking & Payment",
                        active = currentStep == BookingStep.CHECKOUT,
                        completed = currentStep == BookingStep.CONFIRMATION
                    )
                    Spacer(Modifier.width(if (isCompact) 8.dp else 12.dp))
                    Text("•", color = Color(0xFF94A3B8), fontWeight = FontWeight.Bold)
                    Spacer(Modifier.width(if (isCompact) 8.dp else 12.dp))
                    StepChip(
                        label = if (isCompact) "2. Receipt" else "2. Confirmation & Receipt",
                        active = currentStep == BookingStep.CONFIRMATION,
                        completed = currentStep == BookingStep.CONFIRMATION
                    )
                }

                Spacer(Modifier.height(20.dp))

                when (currentStep) {
                    // ============================================================
                    // STEP 1 OF 2: CONSOLIDATED BOOKING & PAYMENT CHECKOUT
                    // ============================================================
                    BookingStep.CHECKOUT -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(18.dp)
                        ) {
                            // Property and Unit Summary Header
                            PropertySummaryCard(room = room)

                            // Stay Duration and Move-in Date Section
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(14.dp)
                                ) {
                                    Text(
                                        text = "STAY DURATION & MOVE-IN DATE",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.6.sp
                                    )

                                    // Duration Selector Pills
                                    Column(Modifier.fillMaxWidth()) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                text = "Stay Duration",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 13.sp,
                                                color = Color(0xFF334155)
                                            )
                                            if (minAdvanceMonths > 1) {
                                                Surface(
                                                    color = Color(0xFFFEF3C7),
                                                    shape = RoundedCornerShape(6.dp)
                                                ) {
                                                    Text(
                                                        text = "Min $minAdvanceMonths Mo Upfront",
                                                        fontSize = 10.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF92400E),
                                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Spacer(Modifier.height(8.dp))

                                        val allDurations = listOf(
                                            1 to "1 Month",
                                            3 to "3 Months",
                                            6 to "6 Months",
                                            12 to "12 Months"
                                        )

                                        LazyRow(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            items(allDurations) { (months, label) ->
                                                val isEnabled = months >= minAdvanceMonths
                                                val isSelected = durationMonths == months && isEnabled

                                                FilterChip(
                                                    selected = isSelected,
                                                    enabled = isEnabled,
                                                    onClick = { updateDuration(months) },
                                                    label = {
                                                        Text(
                                                            text = label,
                                                            fontSize = 13.sp,
                                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                                        )
                                                    },
                                                    shape = RoundedCornerShape(10.dp),
                                                    colors = FilterChipDefaults.filterChipColors(
                                                        selectedContainerColor = PrimaryColor,
                                                        selectedLabelColor = Color.White,
                                                        containerColor = Color(0xFFF1F5F9),
                                                        labelColor = Color(0xFF334155),
                                                        disabledContainerColor = Color(0xFFF1F5F9).copy(alpha = 0.5f),
                                                        disabledLabelColor = Color(0xFF94A3B8)
                                                    ),
                                                    modifier = Modifier.height(42.dp)
                                                )
                                            }
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFE2E8F0))

                                    // Move-in Date and Calculated End Date
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        // Intended Move-in Date
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Intended Move-in Date",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = Color(0xFF64748B)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Surface(
                                                color = Color.White,
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.CalendarToday, null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = startDate.toString(),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0F172A)
                                                    )
                                                }
                                            }
                                        }

                                        // Calculated End Date
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = "Calculated End Date",
                                                fontWeight = FontWeight.SemiBold,
                                                fontSize = 12.sp,
                                                color = Color(0xFF64748B)
                                            )
                                            Spacer(Modifier.height(6.dp))
                                            Surface(
                                                color = Color(0xFFF1F5F9),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                                modifier = Modifier.fillMaxWidth()
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(Icons.Default.Event, null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = endDate.toString(),
                                                        fontSize = 13.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = Color(0xFF0F172A)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Upfront Payment Breakdown Card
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
                                        text = "UPFRONT PAYMENT BREAKDOWN",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.6.sp
                                    )

                                    HorizontalDivider(color = Color(0xFFE2E8F0))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Monthly Rate", fontSize = 13.sp, color = Color(0xFF475569))
                                        Text(formatTzs(monthlyRent) + " / month", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Duration", fontSize = 13.sp, color = Color(0xFF475569))
                                        Text("$selectedDuration ($durationMonths months)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                    }

                                    if (!room.isDirectByOwner && dalaliFee > 0) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Broker Fee", fontSize = 13.sp, color = Color(0xFF475569))
                                            Text(formatTzs(dalaliFee), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = PrimaryLight)
                                        }
                                    } else if (room.isDirectByOwner) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Broker Fee", fontSize = 13.sp, color = Color(0xFF059669))
                                            Text("0 TZS (FREE)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF059669))
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFCBD5E1), thickness = 1.dp)

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("Total Upfront Amount", fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = Color(0xFF0F172A))
                                            Text("Calculated upfront total", fontSize = 11.sp, color = Color(0xFF64748B))
                                        }
                                        Text(formatTzs(totalUpfrontTzs), fontWeight = FontWeight.Black, fontSize = 18.sp, color = PrimaryColor)
                                    }
                                }
                            }

                            // Rental Terms and Move-in Note Compact Area
                            Surface(
                                color = Color(0xFFF8FAFC),
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp)
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { showTermsExpanded = !showTermsExpanded },
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(Icons.Default.Gavel, null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Rental Terms Notice", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                        }
                                        Icon(
                                            if (showTermsExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            null,
                                            tint = Color(0xFF64748B)
                                        )
                                    }

                                    AnimatedVisibility(visible = showTermsExpanded) {
                                        Column(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(top = 4.dp),
                                            verticalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Text("• Minimum advance rent required: $minAdvanceMonths month(s)", fontSize = 12.sp, color = Color(0xFF475569))
                                            Text("• Notice period for cancellation: 30 days", fontSize = 12.sp, color = Color(0xFF475569))
                                            Text("• Water & LUKU (Electricity): Metered or shared per tenant agreement", fontSize = 12.sp, color = Color(0xFF475569))
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFE2E8F0))

                                    // Number of Occupants Field
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Number of Occupants", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF334155))

                                        Box {
                                            OutlinedButton(
                                                onClick = { showOccupantsDropdown = true },
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                                            ) {
                                                Row(verticalAlignment = Alignment.CenterVertically) {
                                                    Icon(Icons.Default.Group, null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
                                                    Spacer(Modifier.width(6.dp))
                                                    Text("$occupants occupant${if (occupants > 1) "s" else ""}", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                                    Spacer(Modifier.width(4.dp))
                                                    Icon(Icons.Default.ArrowDropDown, null, tint = Color(0xFF64748B), modifier = Modifier.size(18.dp))
                                                }
                                            }

                                            DropdownMenu(
                                                expanded = showOccupantsDropdown,
                                                onDismissRequest = { showOccupantsDropdown = false },
                                                modifier = Modifier.background(Color.White)
                                            ) {
                                                (1..maxGuests).forEach { count ->
                                                    DropdownMenuItem(
                                                        text = { Text("$count occupant${if (count > 1) "s" else ""}", fontSize = 13.sp, fontWeight = FontWeight.Medium) },
                                                        onClick = {
                                                            occupants = count
                                                            showOccupantsDropdown = false
                                                        }
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    // Optional Move-in Note
                                    OutlinedTextField(
                                        value = specialRequests,
                                        onValueChange = { specialRequests = it },
                                        placeholder = { Text("Move-in notes or requests for host (Optional)...", fontSize = 12.5.sp) },
                                        modifier = Modifier.fillMaxWidth(),
                                        singleLine = true,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = OutlinedTextFieldDefaults.colors(
                                            focusedContainerColor = Color.White,
                                            unfocusedContainerColor = Color.White,
                                            focusedBorderColor = PrimaryColor,
                                            unfocusedBorderColor = Color(0xFFCBD5E1)
                                        )
                                    )
                                }
                            }

                            // Payment Method Selection Area
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Column {
                                    Text(
                                        text = "Payment Method Selection",
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 16.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                    Text(
                                        text = "Select your preferred payment rail below",
                                        fontSize = 12.sp,
                                        color = Color(0xFF64748B)
                                    )
                                }

                                TanzanianPaymentOptions.forEach { option ->
                                    val isSelected = selectedPaymentMethod == option.id

                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable {
                                                selectedPaymentMethod = option.id
                                                errorMessage = null
                                                phoneValidationError = null
                                            },
                                        shape = RoundedCornerShape(12.dp),
                                        color = if (isSelected) Color(0xFFF8FAFC) else Color.White,
                                        border = BorderStroke(
                                            width = if (isSelected) 2.dp else 1.dp,
                                            color = if (isSelected) PrimaryColor else Color(0xFFE2E8F0)
                                        )
                                    ) {
                                        Column {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                RadioButton(
                                                    selected = isSelected,
                                                    onClick = {
                                                        selectedPaymentMethod = option.id
                                                        errorMessage = null
                                                        phoneValidationError = null
                                                    },
                                                    colors = RadioButtonDefaults.colors(selectedColor = PrimaryColor)
                                                )

                                                Spacer(Modifier.width(8.dp))

                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = option.title,
                                                        fontWeight = FontWeight.Bold,
                                                        fontSize = 14.sp,
                                                        color = Color(0xFF0F172A)
                                                    )
                                                    Text(
                                                        text = option.helperText,
                                                        fontSize = 11.5.sp,
                                                        color = Color(0xFF64748B)
                                                    )
                                                }

                                                Spacer(Modifier.width(8.dp))

                                                Surface(
                                                    color = option.badgeBgColor,
                                                    shape = RoundedCornerShape(8.dp)
                                                ) {
                                                    Text(
                                                        text = option.badgeText,
                                                        color = option.badgeTextColor,
                                                        fontWeight = FontWeight.Black,
                                                        fontSize = 11.sp,
                                                        letterSpacing = 0.5.sp,
                                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                                    )
                                                }
                                            }

                                            // Expanded details for selected method
                                            if (isSelected) {
                                                HorizontalDivider(color = Color(0xFFE2E8F0))
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .background(Color(0xFFF1F5F9).copy(alpha = 0.5f))
                                                        .padding(14.dp)
                                                ) {
                                                    when {
                                                        isMobileMoney -> {
                                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                Text(
                                                                    text = "Enter $selectedPaymentMethod Phone Number (+255)",
                                                                    fontWeight = FontWeight.Bold,
                                                                    fontSize = 12.5.sp,
                                                                    color = Color(0xFF334155)
                                                                )
                                                                OutlinedTextField(
                                                                    value = paymentPhoneNumber,
                                                                    onValueChange = {
                                                                        paymentPhoneNumber = it
                                                                        phoneValidationError = null
                                                                        errorMessage = null
                                                                    },
                                                                    placeholder = { Text("712345678 or 0712345678", fontSize = 12.5.sp) },
                                                                    leadingIcon = {
                                                                        Text("+255", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryColor, modifier = Modifier.padding(start = 12.dp, end = 4.dp))
                                                                    },
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    shape = RoundedCornerShape(10.dp),
                                                                    singleLine = true,
                                                                    isError = phoneValidationError != null,
                                                                    colors = OutlinedTextFieldDefaults.colors(
                                                                        focusedContainerColor = Color.White,
                                                                        unfocusedContainerColor = Color.White
                                                                    )
                                                                )
                                                                if (phoneValidationError != null) {
                                                                    Text(
                                                                        text = phoneValidationError!!,
                                                                        fontSize = 11.5.sp,
                                                                        color = Color(0xFFB91C1C),
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                }
                                                                Text(
                                                                    text = "STK Push prompt will be sent to your mobile phone to authorize ${formatTzs(totalUpfrontTzs)}.",
                                                                    fontSize = 11.sp,
                                                                    color = Color(0xFF475569)
                                                                )
                                                            }
                                                        }

                                                        selectedPaymentMethod == "Bank Transfer" -> {
                                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                Text("Bank Transfer Account Details (NMB / CRDB)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color(0xFF1E3A8A))
                                                                Surface(
                                                                    color = Color.White,
                                                                    shape = RoundedCornerShape(8.dp),
                                                                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                                                    modifier = Modifier.fillMaxWidth()
                                                                ) {
                                                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                                                        Text("Bank: NMB Bank / CRDB Bank", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                                                        Text("Account Name: ROOMIFY TANZANIA LTD", fontWeight = FontWeight.SemiBold, fontSize = 12.sp)
                                                                        Text("Account Number: 20110048291", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = PrimaryColor)
                                                                    }
                                                                }
                                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    OutlinedButton(
                                                                        onClick = { copyNoticeMessage = "Account details copied to clipboard." },
                                                                        shape = RoundedCornerShape(8.dp),
                                                                        modifier = Modifier.height(36.dp)
                                                                    ) {
                                                                        Icon(Icons.Rounded.ContentCopy, contentDescription = null, modifier = Modifier.size(14.dp))
                                                                        Spacer(Modifier.width(4.dp))
                                                                        Text("Copy Details", fontSize = 11.5.sp)
                                                                    }
                                                                }
                                                            }
                                                        }

                                                        selectedPaymentMethod == "Card" -> {
                                                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                Text("Card Payment Details (Visa / Mastercard)", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color(0xFF334155))
                                                                OutlinedTextField(
                                                                    value = cardNumber,
                                                                    onValueChange = { cardNumber = it },
                                                                    placeholder = { Text("4000 1234 5678 9010", fontSize = 12.sp) },
                                                                    label = { Text("Card Number", fontSize = 11.sp) },
                                                                    modifier = Modifier.fillMaxWidth(),
                                                                    singleLine = true,
                                                                    colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White)
                                                                )
                                                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                                                    OutlinedTextField(
                                                                        value = cardExpiry,
                                                                        onValueChange = { cardExpiry = it },
                                                                        placeholder = { Text("MM/YY", fontSize = 12.sp) },
                                                                        label = { Text("Expiry", fontSize = 11.sp) },
                                                                        modifier = Modifier.weight(1f),
                                                                        singleLine = true,
                                                                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White)
                                                                    )
                                                                    OutlinedTextField(
                                                                        value = cardCvv,
                                                                        onValueChange = { cardCvv = it },
                                                                        placeholder = { Text("123", fontSize = 12.sp) },
                                                                        label = { Text("CVV", fontSize = 11.sp) },
                                                                        modifier = Modifier.weight(1f),
                                                                        singleLine = true,
                                                                        colors = OutlinedTextFieldDefaults.colors(focusedContainerColor = Color.White, unfocusedContainerColor = Color.White)
                                                                    )
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            if (copyNoticeMessage != null) {
                                Text(copyNoticeMessage!!, color = SuccessColor, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }

                            if (errorMessage != null) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color(0xFFFEF2F2),
                                    border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                                ) {
                                    Text(
                                        text = errorMessage!!,
                                        modifier = Modifier.padding(10.dp),
                                        fontSize = 12.sp,
                                        color = Color(0xFFB91C1C),
                                        fontWeight = FontWeight.Medium
                                    )
                                }
                            }

                            Spacer(Modifier.height(4.dp))

                            // Dynamic Primary Checkout Action Button
                            val ctaText = when {
                                isMobileMoney -> "Pay ${formatTzs(totalUpfrontTzs)} via $selectedPaymentMethod"
                                selectedPaymentMethod == "Bank Transfer" -> "Continue to Bank Transfer (${formatTzs(totalUpfrontTzs)})"
                                selectedPaymentMethod == "Card" -> "Pay ${formatTzs(totalUpfrontTzs)} via Card"
                                else -> "Pay ${formatTzs(totalUpfrontTzs)}"
                            }

                            Button(
                                onClick = {
                                    scope.launch {
                                        errorMessage = null
                                        phoneValidationError = null

                                        var normalizedPhone = ""
                                        if (isMobileMoney) {
                                            val norm = normalizeTanzanianPhoneNumber(paymentPhoneNumber)
                                            if (norm == null) {
                                                phoneValidationError = "Please enter a valid Tanzanian mobile subscriber number (e.g. 712345678 or 0712345678)"
                                                return@launch
                                            }
                                            normalizedPhone = "+255$norm"
                                        }

                                        isSubmitting = true

                                        val booking = Booking(
                                            roomId = room.id,
                                            roomTitle = room.title,
                                            roomImageUrl = room.firstImageUrl,
                                            startDate = startDate.toString(),
                                            endDate = endDate.toString(),
                                            numberOfGuests = occupants,
                                            specialRequests = specialRequests,
                                            bookingType = "RESERVATION",
                                            rentAmount = totalRentTzs,
                                            facilitationFee = dalaliFee,
                                            listingType = if (room.isDirectByOwner) "DIRECT_BY_OWNER" else "DALALI_VERIFIED",
                                            dalaliId = room.dalaliId,
                                            totalPrice = totalUpfrontTzs
                                        )

                                        val result = onConfirmBooking(booking, selectedPaymentMethod, normalizedPhone)
                                        if (result.success) {
                                            confirmedBooking = result.booking ?: booking
                                            confirmedPayment = result.payment
                                            currentStep = BookingStep.CONFIRMATION
                                        } else {
                                            errorMessage = result.errorMessage ?: "Failed to process booking or payment"
                                        }
                                        isSubmitting = false
                                    }
                                },
                                modifier = Modifier.fillMaxWidth().height(52.dp),
                                shape = RoundedCornerShape(14.dp),
                                enabled = !isSubmitting,
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                            ) {
                                if (isSubmitting) {
                                    CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Processing Payment...", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                } else {
                                    Text(
                                        text = ctaText,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 13.5.sp
                                    )
                                }
                            }
                        }
                    }

                    // ============================================================
                    // STEP 2 OF 2: CONFIRMATION & RECEIPT
                    // ============================================================
                    BookingStep.CONFIRMATION -> {
                        val bookingRef = confirmedBooking?.id?.let { "RM-$it" }
                            ?: confirmedPayment?.referenceNumber
                            ?: "RM-${(1000..9999).random()}"

                        val paymentStatus = confirmedPayment?.status ?: "PENDING"
                        val isSuccess = paymentStatus.equals("SUCCESS", ignoreCase = true)

                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = if (isSuccess) SuccessColor.copy(alpha = 0.12f) else PendingYellow.copy(alpha = 0.12f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        if (isSuccess) Icons.Rounded.CheckCircle else Icons.Default.HourglassTop,
                                        contentDescription = null,
                                        tint = if (isSuccess) SuccessColor else PendingYellow,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Text(
                                text = if (isSuccess) "Booking & Payment Confirmed!" else "Booking Request Submitted",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = Color(0xFF0F172A)
                            )

                            // Status Badge
                            Surface(
                                color = if (isSuccess) SuccessColor.copy(alpha = 0.12f) else PendingYellow.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, if (isSuccess) SuccessColor.copy(alpha = 0.4f) else PendingYellow.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(if (isSuccess) SuccessColor else PendingYellow))
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isSuccess) "Status: PAYMENT CONFIRMED" else "Status: PENDING HOST CONFIRMATION",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = if (isSuccess) SuccessColor else PendingYellow
                                    )
                                }
                            }

                            // Payment Progress or Status Explanation Banner
                            Surface(
                                color = Color(0xFFEFF6FF),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = confirmedPayment?.message
                                        ?: "Your booking request and $selectedPaymentMethod payment initiation have been processed. Funds are held safely in Roomify Escrow until host confirmation.",
                                    modifier = Modifier.padding(14.dp),
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF1E40AF),
                                    lineHeight = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Receipt Summary Card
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
                                        text = "BOOKING RECEIPT DETAILS",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF64748B),
                                        letterSpacing = 0.6.sp
                                    )

                                    HorizontalDivider(color = Color(0xFFE2E8F0))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Booking Reference", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(bookingRef, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Property", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(room.title ?: "Property", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    getUnitIdentifier(room)?.let { unitId ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Unit Identifier", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                            Text(unitId, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                        }
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Move-in Date", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(startDate.toString(), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Calculated End Date", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(endDate.toString(), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Stay Duration", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text("$selectedDuration ($durationMonths mo)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Payment Method", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(selectedPaymentMethod, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                    }

                                    confirmedPayment?.referenceNumber?.let { refNum ->
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text("Transaction Reference", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                            Text(refNum, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                                        }
                                    }

                                    HorizontalDivider(color = Color(0xFFE2E8F0))

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Amount Paid", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                        Text(formatTzs(totalUpfrontTzs), fontSize = 16.sp, fontWeight = FontWeight.Black, color = PrimaryColor)
                                    }
                                }
                            }

                            // Quick Action Buttons
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                OutlinedButton(
                                    onClick = onViewMyBookings,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.5.dp, PrimaryColor)
                                ) {
                                    Icon(Icons.Default.BookOnline, contentDescription = null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("View My Bookings", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = PrimaryColor)
                                }

                                Button(
                                    onClick = onMessageOwner,
                                    modifier = Modifier.weight(1f).height(48.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                ) {
                                    Icon(Icons.Default.Message, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Message Owner", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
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
private fun PropertySummaryCard(room: Room) {
    val deduplicatedLoc = formatDeduplicatedLocation(room.displayLocation, room)
    val unitIdentifier = getUnitIdentifier(room)

    Surface(
        color = Color(0xFFF1F5F9),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(54.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color(0xFFCBD5E1))
                ) {
                    Icon(
                        Icons.Default.Home,
                        contentDescription = null,
                        tint = PrimaryColor,
                        modifier = Modifier.size(28.dp).align(Alignment.Center)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = room.title ?: "Roomify Property",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 15.sp,
                        color = Color(0xFF0F172A),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocationOn, null, tint = Color(0xFF64748B), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = deduplicatedLoc,
                            fontSize = 12.5.sp,
                            color = Color(0xFF64748B),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (unitIdentifier != null) {
                    Surface(
                        color = PrimaryColor.copy(alpha = 0.1f),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Text(
                            text = unitIdentifier,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                } else {
                    Spacer(Modifier.width(1.dp))
                }

                // Escrow Protected Badge
                Surface(
                    color = SuccessColor.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(6.dp),
                    border = BorderStroke(1.dp, SuccessColor.copy(alpha = 0.3f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Rounded.Shield, contentDescription = null, tint = SuccessColor, modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "Escrow Protected",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = SuccessColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun StepChip(label: String, active: Boolean, completed: Boolean) {
    Surface(
        color = when {
            active -> PrimaryColor
            completed -> Color(0xFFDCFCE7)
            else -> Color(0xFFF1F5F9)
        },
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (completed) {
                Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = SuccessColor, modifier = Modifier.size(14.dp))
                Spacer(Modifier.width(6.dp))
            }
            Text(
                text = label,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                color = when {
                    active -> Color.White
                    completed -> SuccessColor
                    else -> Color(0xFF64748B)
                }
            )
        }
    }
}
