package org.com.ui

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
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import org.com.model.Booking
import org.com.model.Room

private val PrimaryColor = Color(0xFF1A237E)
private val PrimaryLight = Color(0xFF3F51B5)
private val SuccessColor = Color(0xFF2E7D32)
private val PendingYellow = Color(0xFFF59E0B)

enum class BookingStep {
    DETAILS,
    PAYMENT,
    CONFIRMATION
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookingScreen(
    room: Room,
    onBack: () -> Unit,
    onConfirmBooking: suspend (Booking, String, String) -> String?
) {
    val scope = rememberCoroutineScope()
    val today = try {
        Instant.fromEpochMilliseconds(org.com.currentTimeMillis())
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
    } catch (e: Exception) {
        LocalDate(2026, 11, 30)
    }

    var currentStep by remember { mutableStateOf(BookingStep.DETAILS) }

    var startDate by remember { mutableStateOf(today.plus(1, DateTimeUnit.DAY)) }
    var selectedDuration by remember { mutableStateOf(if (room.rentAdvanceMonths > 1) "${room.rentAdvanceMonths} Months" else "1 Month") }
    var durationMonths by remember { mutableStateOf(if (room.rentAdvanceMonths > 1) room.rentAdvanceMonths else 1) }
    var endDate by remember { mutableStateOf(startDate.plus(durationMonths, DateTimeUnit.MONTH)) }

    var guests by remember { mutableStateOf(1) }
    var specialRequests by remember { mutableStateOf("") }

    var selectedPaymentMethod by remember { mutableStateOf("Pay in Hand (Cash)") }
    var paymentPhoneNumber by remember { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var submittedBookingRef by remember { mutableStateOf<String?>(null) }

    var showStartDatePicker by remember { mutableStateOf(false) }
    var showGuestDropdown by remember { mutableStateOf(false) }

    val maxGuests = if (room.maxGuests > 0) room.maxGuests else 1

    fun updateDuration(durationLabel: String) {
        selectedDuration = durationLabel
        durationMonths = when (durationLabel) {
            "1 Month" -> 1
            "3 Months" -> 3
            "6 Months" -> 6
            "12 Months" -> 12
            else -> 1
        }
        endDate = startDate.plus(durationMonths, DateTimeUnit.MONTH)
    }

    val monthlyRent = room.price
    val totalRentTzs = monthlyRent * durationMonths
    val depositAmount = 0.0
    val dalaliFee = room.effectiveFacilitationFee
    val totalUpfrontTzs = totalRentTzs + depositAmount + dalaliFee

    fun formatTzs(amount: Double): String {
        return amount.toLong().toString()
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed() + " TZS"
    }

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
                .widthIn(max = if (isExpanded) 800.dp else 560.dp)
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
                            if (currentStep == BookingStep.PAYMENT) {
                                currentStep = BookingStep.DETAILS
                            } else {
                                onBack()
                            }
                        },
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = PrimaryColor, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = when (currentStep) {
                            BookingStep.DETAILS -> "1. Rent & Upfront Breakdown"
                            BookingStep.PAYMENT -> "2. Move-in & Payment Terms"
                            BookingStep.CONFIRMATION -> "3. Booking Confirmation"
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

                // Progress Stepper Bar
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    StepChip("1. Rent Breakdown", active = currentStep == BookingStep.DETAILS, completed = currentStep != BookingStep.DETAILS)
                    Spacer(Modifier.width(8.dp))
                    Text("•", color = Color(0xFF94A3B8))
                    Spacer(Modifier.width(8.dp))
                    StepChip("2. Move-in & Terms", active = currentStep == BookingStep.PAYMENT, completed = currentStep == BookingStep.CONFIRMATION)
                    Spacer(Modifier.width(8.dp))
                    Text("•", color = Color(0xFF94A3B8))
                    Spacer(Modifier.width(8.dp))
                    StepChip("3. Confirmation", active = currentStep == BookingStep.CONFIRMATION, completed = currentStep == BookingStep.CONFIRMATION)
                }

                Spacer(Modifier.height(18.dp))

                when (currentStep) {
                    BookingStep.DETAILS -> {
                        // STAGE 1: Rent and Upfront Payment Breakdown
                        PropertySummaryHeader(room)

                        Spacer(Modifier.height(16.dp))

                        // Duration Selector
                        Column(Modifier.fillMaxWidth()) {
                            Text("Select Stay Duration (Muda wa Pango)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF64748B))
                            Spacer(Modifier.height(8.dp))

                            val durationOptions = listOf("1 Month", "3 Months", "6 Months", "12 Months")

                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                items(durationOptions) { duration ->
                                    val isSelected = selectedDuration == duration
                                    FilterChip(
                                        selected = isSelected,
                                        onClick = { updateDuration(duration) },
                                        label = {
                                            Text(
                                                text = duration,
                                                fontSize = 13.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            )
                                        },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = PrimaryColor,
                                            selectedLabelColor = Color.White,
                                            containerColor = Color(0xFFF1F5F9),
                                            labelColor = Color(0xFF334155)
                                        ),
                                        modifier = Modifier.height(44.dp)
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(16.dp))

                        // Upfront Payment Detailed Financial Breakdown Card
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
                                    Text("Monthly Rent Rate", fontSize = 13.sp, color = Color(0xFF475569))
                                    Text(formatTzs(monthlyRent) + " / mo", fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Rent for $selectedDuration ($durationMonths mo)", fontSize = 13.sp, color = Color(0xFF475569))
                                    Text(formatTzs(totalRentTzs), fontWeight = FontWeight.Bold, fontSize = 13.5.sp, color = Color(0xFF0F172A))
                                }

                                if (depositAmount > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Refundable Security Deposit", fontSize = 13.sp, color = Color(0xFF475569))
                                        Text(formatTzs(depositAmount), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = Color(0xFF0F172A))
                                    }
                                }

                                if (!room.isDirectByOwner && dalaliFee > 0) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Dalali Facilitation Fee", fontSize = 13.sp, color = Color(0xFF475569))
                                        Text(formatTzs(dalaliFee), fontWeight = FontWeight.SemiBold, fontSize = 13.sp, color = PrimaryLight)
                                    }
                                } else if (room.isDirectByOwner) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Broker Fee (Direct Landlord)", fontSize = 13.sp, color = Color(0xFF059669))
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
                                        Text("Includes rent + applicable fees", fontSize = 11.sp, color = Color(0xFF64748B))
                                    }
                                    Text(formatTzs(totalUpfrontTzs), fontWeight = FontWeight.Black, fontSize = 18.sp, color = PrimaryColor)
                                }
                            }
                        }

                        Spacer(Modifier.height(24.dp))

                        Button(
                            onClick = { currentStep = BookingStep.PAYMENT },
                            modifier = Modifier.fillMaxWidth().height(52.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                        ) {
                            Text("PROCEED TO MOVE-IN & PAYMENT TERMS", fontWeight = FontWeight.Black, fontSize = 13.sp)
                        }
                    }

                    BookingStep.PAYMENT -> {
                        // STAGE 2: Move-in Details and Terms Review
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Check-in / Intended Move-in Date
                            Column(Modifier.fillMaxWidth()) {
                                Text("Intended Move-in Date (Tarehe ya Kuhamia) *", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF64748B))
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { showStartDatePicker = true },
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                    colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F172A))
                                ) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.CalendarToday, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Text(startDate.toString(), fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            // Calculated Move-out Date
                            Column(Modifier.fillMaxWidth()) {
                                Text("Calculated End Date ($selectedDuration)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF64748B))
                                Spacer(Modifier.height(8.dp))
                                OutlinedButton(
                                    onClick = { },
                                    enabled = false,
                                    modifier = Modifier.fillMaxWidth().height(52.dp),
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.outlinedButtonColors(disabledContentColor = Color(0xFF0F172A))
                                ) {
                                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Default.Event, null, tint = Color(0xFF64748B), modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(12.dp))
                                        Text("$endDate ($selectedDuration)", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                    }
                                }
                            }

                            // Number of Guests
                            Column(Modifier.fillMaxWidth()) {
                                Text("Number of Guests", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF64748B))
                                Spacer(Modifier.height(8.dp))
                                Box {
                                    OutlinedButton(
                                        onClick = { showGuestDropdown = true },
                                        modifier = Modifier.fillMaxWidth().height(52.dp),
                                        shape = RoundedCornerShape(12.dp),
                                        border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                        colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F172A))
                                    ) {
                                        Row(
                                            Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Group, null, tint = PrimaryColor, modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(12.dp))
                                                Text("$guests ${if (guests == 1) "guest" else "guests"}", fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                                            }
                                            Icon(Icons.Default.ArrowDropDown, null, tint = Color(0xFF64748B))
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = showGuestDropdown,
                                        onDismissRequest = { showGuestDropdown = false },
                                        modifier = Modifier.fillMaxWidth(0.85f).background(Color.White)
                                    ) {
                                        (1..maxGuests).forEach { count ->
                                            DropdownMenuItem(
                                                text = { Text("$count ${if (count == 1) "guest" else "guests"}", fontWeight = FontWeight.Medium) },
                                                onClick = {
                                                    guests = count
                                                    showGuestDropdown = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            // Rental Terms Summary
                            Surface(
                                color = Color(0xFFFEF3C7).copy(alpha = 0.5f),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFFDE68A)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Text("PROPERTY RENTAL TERMS", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF92400E))
                                    Text("• Advance rent required: ${room.rentAdvanceMonths} month(s)", fontSize = 11.5.sp, color = Color(0xFF78350F))
                                    Text("• Notice period for cancellation: 30 days", fontSize = 11.5.sp, color = Color(0xFF78350F))
                                    Text("• Water & LUKU (Electricity): Metered / shared per tenant agreement", fontSize = 11.5.sp, color = Color(0xFF78350F))
                                }
                            }

                            // Payment Method Selection
                            Text("Select Payment Condition / Method", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF64748B))

                            val paymentMethods = listOf(
                                "Pay in Hand (Cash)",
                                "M-Pesa",
                                "Tigo Pesa",
                                "Airtel Money",
                                "Bank Transfer"
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                paymentMethods.forEach { method ->
                                    val isSelected = selectedPaymentMethod == method
                                    Surface(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clickable { selectedPaymentMethod = method },
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (isSelected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
                                        border = BorderStroke(1.dp, if (isSelected) PrimaryColor else Color(0xFFE2E8F0))
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            RadioButton(
                                                selected = isSelected,
                                                onClick = { selectedPaymentMethod = method },
                                                colors = RadioButtonDefaults.colors(selectedColor = PrimaryColor)
                                            )
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = method,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                                fontSize = 13.sp,
                                                color = if (isSelected) PrimaryColor else Color(0xFF0F172A)
                                            )
                                        }
                                    }
                                }
                            }

                            if (selectedPaymentMethod in listOf("M-Pesa", "Tigo Pesa", "Airtel Money")) {
                                BookingTextField(
                                    value = paymentPhoneNumber,
                                    onValueChange = { paymentPhoneNumber = it },
                                    label = "$selectedPaymentMethod Phone Number",
                                    placeholder = "e.g. 0712345678",
                                    singleLine = true
                                )
                            }

                            // Special Requests Note Box
                            BookingTextField(
                                value = specialRequests,
                                onValueChange = { specialRequests = it },
                                label = "Special Move-in Notes / Requests (Optional)",
                                placeholder = "Message or specific instructions for landlord...",
                                singleLine = false,
                                modifier = Modifier.height(80.dp)
                            )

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

                            Spacer(Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    scope.launch {
                                        isSubmitting = true
                                        errorMessage = null

                                        val booking = Booking(
                                            roomId = room.id,
                                            roomTitle = room.title,
                                            roomImageUrl = room.firstImageUrl,
                                            startDate = startDate.toString(),
                                            endDate = endDate.toString(),
                                            numberOfGuests = guests,
                                            specialRequests = specialRequests,
                                            bookingType = "RESERVATION",
                                            rentAmount = totalRentTzs,
                                            facilitationFee = dalaliFee,
                                            listingType = if (room.isDirectByOwner) "DIRECT_BY_OWNER" else "DALALI_VERIFIED",
                                            dalaliId = room.dalaliId,
                                            totalPrice = totalUpfrontTzs
                                        )

                                        val error = onConfirmBooking(booking, selectedPaymentMethod, paymentPhoneNumber)
                                        if (error == null) {
                                            submittedBookingRef = booking.id?.toString() ?: "RM-${(1000..9999).random()}"
                                            currentStep = BookingStep.CONFIRMATION
                                        } else {
                                            errorMessage = error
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
                                    Text("Submitting Reservation...", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                } else {
                                    Text(
                                        "CONFIRM & SUBMIT BOOKING (${formatTzs(totalUpfrontTzs)})",
                                        fontWeight = FontWeight.Black,
                                        fontSize = 13.sp
                                    )
                                }
                            }
                        }
                    }

                    BookingStep.CONFIRMATION -> {
                        // STAGE 3: Dedicated Booking Confirmation Screen
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Surface(
                                modifier = Modifier.size(64.dp),
                                shape = CircleShape,
                                color = Color(0xFFFEF3C7)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        Icons.Default.HourglassTop,
                                        contentDescription = null,
                                        tint = PendingYellow,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }

                            Text(
                                text = "Booking Request Submitted!",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Black,
                                color = Color(0xFF0F172A)
                            )

                            // Pending Status Badge
                            Surface(
                                color = PendingYellow.copy(alpha = 0.12f),
                                shape = RoundedCornerShape(20.dp),
                                border = BorderStroke(1.dp, PendingYellow.copy(alpha = 0.4f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(modifier = Modifier.size(8.dp).clip(CircleShape).background(PendingYellow))
                                    Spacer(Modifier.width(8.dp))
                                    Text("Status: PENDING HOST CONFIRMATION", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PendingYellow)
                                }
                            }

                            Surface(
                                color = Color(0xFFEFF6FF),
                                shape = RoundedCornerShape(12.dp),
                                border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(
                                    text = "Ombi lako la pango limetumwa kwa mwenye nyumba. Chumba kitathibitishwa rasmi punde tu mwenye nyumba atakapoidhinisha ombi hili.",
                                    modifier = Modifier.padding(14.dp),
                                    fontSize = 12.5.sp,
                                    color = Color(0xFF1E40AF),
                                    lineHeight = 18.sp,
                                    textAlign = TextAlign.Center
                                )
                            }

                            // Financial & Move-in Details Summary Card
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
                                        text = "BOOKING REFERENCE DETAILS",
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
                                        Text("Property", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(room.title ?: "Property", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Intended Move-in Date", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(startDate.toString(), fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Duration", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text("$selectedDuration (until $endDate)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text("Payment Condition", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(selectedPaymentMethod, fontSize = 12.5.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                    }

                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text("Total Upfront Amount", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                        Text(formatTzs(totalUpfrontTzs), fontSize = 14.sp, fontWeight = FontWeight.Black, color = PrimaryColor)
                                    }
                                }
                            }

                            Spacer(Modifier.height(8.dp))

                            Button(
                                onClick = onBack,
                                modifier = Modifier.fillMaxWidth().height(48.dp),
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                            ) {
                                Text("DONE & RETURN TO PROPERTY", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showStartDatePicker) {
        BookingDatePickerDialog(
            initialDate = startDate,
            minDate = today,
            onDismiss = { showStartDatePicker = false },
            onDateSelected = {
                startDate = it
                endDate = startDate.plus(durationMonths, DateTimeUnit.MONTH)
                showStartDatePicker = false
            }
        )
    }
}

@Composable
private fun StepChip(label: String, active: Boolean, completed: Boolean) {
    Surface(
        color = when {
            active -> PrimaryColor
            completed -> SuccessColor
            else -> Color(0xFFF1F5F9)
        },
        shape = RoundedCornerShape(20.dp)
    ) {
        Text(
            text = label,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            color = if (active || completed) Color.White else Color(0xFF64748B),
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
        )
    }
}

@Composable
private fun PropertySummaryHeader(room: Room) {
    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                modifier = Modifier.size(54.dp),
                shape = RoundedCornerShape(10.dp),
                color = PrimaryColor.copy(alpha = 0.08f)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(Icons.Default.HomeWork, null, tint = PrimaryColor, modifier = Modifier.size(28.dp))
                }
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = room.title ?: "Property Details",
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF0F172A),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = room.locationSummary,
                    fontSize = 12.sp,
                    color = Color(0xFF64748B),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "${room.formattedPrice} / month",
                    fontSize = 12.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = PrimaryColor
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun BookingDatePickerDialog(
    initialDate: LocalDate,
    minDate: LocalDate,
    onDismiss: () -> Unit,
    onDateSelected: (LocalDate) -> Unit
) {
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialDate.toEpochDays() * 86400000L,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                val day = Instant.fromEpochMilliseconds(utcTimeMillis)
                    .toLocalDateTime(TimeZone.UTC).date
                return day >= minDate
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = {
                val selectedMillis = datePickerState.selectedDateMillis
                if (selectedMillis != null) {
                    val date = Instant.fromEpochMilliseconds(selectedMillis)
                        .toLocalDateTime(TimeZone.UTC).date
                    onDateSelected(date)
                }
            }) {
                Text("Select Date", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

@Composable
private fun BookingTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    singleLine: Boolean = true,
    modifier: Modifier = Modifier
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(text = label, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF64748B))
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = { Text(placeholder, fontSize = 13.sp, color = Color(0xFF94A3B8)) },
            modifier = modifier.fillMaxWidth(),
            singleLine = singleLine,
            shape = RoundedCornerShape(12.dp)
        )
    }
}
