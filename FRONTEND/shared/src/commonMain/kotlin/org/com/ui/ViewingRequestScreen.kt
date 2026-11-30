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
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import kotlinx.datetime.*
import org.com.model.BookingRequest
import org.com.model.Room

private val PrimaryColor = Color(0xFF1A237E)
private val PrimaryLight = Color(0xFF3F51B5)
private val SuccessColor = Color(0xFF2E7D32)

@Composable
fun ViewingRequestScreen(
    room: Room,
    onBack: () -> Unit,
    onSubmitViewingRequest: suspend (BookingRequest) -> String?,
    onViewMyRequests: () -> Unit = {}
) {
    val scope = rememberCoroutineScope()
    val today = try {
        Instant.fromEpochMilliseconds(org.com.currentTimeMillis())
            .toLocalDateTime(TimeZone.currentSystemDefault()).date
    } catch (e: Exception) {
        LocalDate(2026, 11, 30)
    }

    var selectedDate by remember { mutableStateOf(today.plus(1, DateTimeUnit.DAY)) }
    var selectedTimeSlot by remember { mutableStateOf("Asubuhi (09:00 - 12:00)") }
    var meetingPoint by remember { mutableStateOf("Property Entrance / Gate") }
    var customMeetingPoint by remember { mutableStateOf("") }
    var optionalMessage by remember { mutableStateOf("") }

    var isSubmitting by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var isSubmitted by remember { mutableStateOf(false) }
    var submittedRequest by remember { mutableStateOf<BookingRequest?>(null) }

    val timeSlots = listOf(
        "Asubuhi (09:00 - 12:00)",
        "Mchana (12:00 - 15:00)",
        "Jioni (15:00 - 18:00)"
    )

    val meetingPointOptions = listOf(
        "Property Entrance / Gate",
        "Nearest Bus Stop / Main Road",
        "Landmark Near Property",
        "Custom Location"
    )

    val finalMeetingPoint = if (meetingPoint == "Custom Location") {
        customMeetingPoint.trim()
    } else {
        meetingPoint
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
                .widthIn(max = if (isExpanded) 720.dp else 560.dp)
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
                        onClick = onBack,
                        modifier = Modifier.size(36.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = PrimaryColor, modifier = Modifier.size(20.dp))
                    }
                    Text(
                        text = if (isSubmitted) "Viewing Request Submitted" else "Request Property Viewing",
                        modifier = Modifier.weight(1f),
                        textAlign = TextAlign.Center,
                        fontSize = if (isCompact) 16.sp else 18.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = PrimaryColor
                    )
                    Spacer(Modifier.size(36.dp))
                }

                Spacer(Modifier.height(16.dp))

                if (!isSubmitted) {
                    // Property Mini Banner
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(8.dp),
                                color = PrimaryColor.copy(alpha = 0.1f)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.Visibility, null, tint = PrimaryColor, modifier = Modifier.size(22.dp))
                                }
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = room.title ?: "Property Details",
                                    fontSize = 14.sp,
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
                            }
                        }
                    }

                    Spacer(Modifier.height(16.dp))

                    // Notice Banner clarifying viewing vs reservation
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFEFF6FF),
                        border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(Icons.Default.Info, null, tint = PrimaryColor, modifier = Modifier.size(18.dp).padding(top = 1.dp))
                            Spacer(Modifier.width(10.dp))
                            Text(
                                text = "Hii ni ratiba ya kufanya ukaguzi wa kimwili wa chumba (Physical Property Viewing Appointment). Haihusu kuweka au kulipia chumba.",
                                fontSize = 12.sp,
                                color = Color(0xFF1E40AF),
                                lineHeight = 17.sp
                            )
                        }
                    }

                    Spacer(Modifier.height(20.dp))

                    if (errorMessage != null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0xFFFEF2F2),
                            border = BorderStroke(1.dp, Color(0xFFFCA5A5))
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Error, null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    text = errorMessage!!,
                                    fontSize = 12.sp,
                                    color = Color(0xFFB91C1C),
                                    fontWeight = FontWeight.Medium
                                )
                            }
                        }
                    }

                    // Field 1: Preferred Viewing Date
                    Text(
                        text = "1. Preferred Viewing Date (Tarehe ya Ukaguzi) *",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF334155),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val dateOptions = listOf(
                            "Tomorrow" to today.plus(1, DateTimeUnit.DAY),
                            "In 2 Days" to today.plus(2, DateTimeUnit.DAY),
                            "In 3 Days" to today.plus(3, DateTimeUnit.DAY)
                        )

                        dateOptions.forEach { (label, date) ->
                            val isSelected = selectedDate == date
                            FilterChip(
                                selected = isSelected,
                                onClick = { selectedDate = date },
                                label = {
                                    Text(
                                        text = "$label (${date.dayOfMonth}/${date.monthNumber})",
                                        fontSize = 12.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = PrimaryColor,
                                    selectedLabelColor = Color.White
                                ),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Field 2: Available Time Slot
                    Text(
                        text = "2. Available Time Slot (Muda wa Ukaguzi) *",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF334155),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        timeSlots.forEach { slot ->
                            val isSelected = selectedTimeSlot == slot
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { selectedTimeSlot = slot },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (isSelected) PrimaryColor else Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { selectedTimeSlot = slot },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryColor)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = slot,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) PrimaryColor else Color(0xFF334155)
                                    )
                                }
                            }
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Field 3: Meeting Point
                    Text(
                        text = "3. Meeting Point (Eneo la Kukutana) *",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF334155),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        meetingPointOptions.forEach { option ->
                            val isSelected = meetingPoint == option
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { meetingPoint = option },
                                shape = RoundedCornerShape(10.dp),
                                color = if (isSelected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
                                border = BorderStroke(1.dp, if (isSelected) PrimaryColor else Color(0xFFE2E8F0))
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = { meetingPoint = option },
                                        colors = RadioButtonDefaults.colors(selectedColor = PrimaryColor)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = option,
                                        fontSize = 13.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) PrimaryColor else Color(0xFF334155)
                                    )
                                }
                            }
                        }

                        if (meetingPoint == "Custom Location") {
                            OutlinedTextField(
                                value = customMeetingPoint,
                                onValueChange = { customMeetingPoint = it },
                                label = { Text("Specify Custom Meeting Point") },
                                placeholder = { Text("e.g. Near Total Energies Station") },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true
                            )
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Field 4: Optional Message
                    Text(
                        text = "4. Optional Message or Notes (Ujumbe wa Ziada)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp,
                        color = Color(0xFF334155),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(8.dp))

                    OutlinedTextField(
                        value = optionalMessage,
                        onValueChange = { optionalMessage = it },
                        placeholder = { Text("Write any specific questions or arrival details...") },
                        modifier = Modifier.fillMaxWidth().height(90.dp),
                        shape = RoundedCornerShape(10.dp)
                    )

                    Spacer(Modifier.height(24.dp))

                    Button(
                        onClick = {
                            if (finalMeetingPoint.isBlank()) {
                                errorMessage = "Please enter or select a valid meeting point."
                                return@Button
                            }

                            if (isSubmitting) return@Button

                            isSubmitting = true
                            errorMessage = null

                            scope.launch {
                                try {
                                    val req = BookingRequest(
                                        roomId = room.id ?: 0L,
                                        roomTitle = room.title ?: "Property",
                                        bookingType = "VIEWING",
                                        startDate = selectedDate.toString(),
                                        endDate = selectedDate.toString(),
                                        viewingTimeSlot = selectedTimeSlot,
                                        meetingPoint = finalMeetingPoint,
                                        specialRequests = optionalMessage.takeIf { it.isNotBlank() },
                                        status = "PENDING"
                                    )

                                    val error = onSubmitViewingRequest(req)
                                    if (error == null) {
                                        submittedRequest = req
                                        isSubmitted = true
                                    } else {
                                        errorMessage = error
                                    }
                                } catch (e: Exception) {
                                    errorMessage = "Error submitting viewing request: ${e.message}"
                                } finally {
                                    isSubmitting = false
                                }
                            }
                        },
                        enabled = !isSubmitting,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(50.dp),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                color = Color.White,
                                strokeWidth = 2.dp
                            )
                            Spacer(Modifier.width(8.dp))
                            Text("Submitting Request...", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        } else {
                            Icon(Icons.Default.Send, null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Submit Viewing Request", fontWeight = FontWeight.Bold, fontSize = 14.sp)
                        }
                    }

                } else {
                    // Confirmation View
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            modifier = Modifier.size(64.dp),
                            shape = CircleShape,
                            color = Color(0xFFDCFCE7)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = SuccessColor,
                                    modifier = Modifier.size(40.dp)
                                )
                            }
                        }

                        Text(
                            text = "Viewing Request Sent!",
                            fontSize = 20.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF0F172A)
                        )

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFEFF6FF),
                            border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                        ) {
                            Text(
                                text = "Ombi lako la kufanya ukaguzi wa chumba limetumwa kwa mwenye nyumba. Mwenye nyumba ataipitia na kukuthibitishia muda rasmi wa kukutana.",
                                modifier = Modifier.padding(14.dp),
                                fontSize = 12.5.sp,
                                color = Color(0xFF1E40AF),
                                lineHeight = 18.sp,
                                textAlign = TextAlign.Center
                            )
                        }

                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(14.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = "REQUEST SUMMARY",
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
                                    Text(
                                        text = room.title ?: "Property",
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Requested Date", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                    Text(
                                        text = selectedDate.toString(),
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A)
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Time Slot", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                    Text(
                                        text = selectedTimeSlot,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryColor
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("Meeting Point", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                    Text(
                                        text = finalMeetingPoint,
                                        fontSize = 12.5.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFF0F172A),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Status", fontSize = 12.5.sp, color = Color(0xFF64748B))
                                    Surface(
                                        color = Color(0xFFFEF3C7),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = "⏳ Pending Host Confirmation",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFFD97706)
                                        )
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = onBack,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Text("Return to Property", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }

                            Button(
                                onClick = onViewMyRequests,
                                modifier = Modifier.weight(1f).height(46.dp),
                                shape = RoundedCornerShape(10.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                            ) {
                                Text("View My Requests", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                            }
                        }
                    }
                }
            }
        }
    }
}
