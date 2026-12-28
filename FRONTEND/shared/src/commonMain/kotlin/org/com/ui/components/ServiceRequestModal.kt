package org.com.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamedrejeb.calf.core.LocalPlatformContext
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.readByteArray
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import kotlinx.coroutines.launch
import org.com.i18n.LocalRoomifyStrings
import org.com.i18n.RoomifyStrings
import org.com.model.FundiListing
import org.com.model.ServiceRequestCreatePayload
import org.com.model.ServiceRequestStatus
import org.com.network.ServiceRequestApi
import org.com.ui.theme.RoomifyColors

@Composable
fun ServiceRequestStatusBadge(status: ServiceRequestStatus) {
    val strings = LocalRoomifyStrings.current
    val (bg, fg, label) = when (status) {
        ServiceRequestStatus.REQUESTED -> Triple(
            RoomifyColors.Warning.copy(alpha = 0.16f),
            RoomifyColors.Warning,
            strings.statusRequested
        )
        ServiceRequestStatus.ACCEPTED -> Triple(
            RoomifyColors.Primary.copy(alpha = 0.14f),
            RoomifyColors.Primary,
            strings.statusAccepted
        )
        ServiceRequestStatus.IN_PROGRESS -> Triple(
            RoomifyColors.Secondary.copy(alpha = 0.16f),
            RoomifyColors.Secondary,
            strings.statusInProgress
        )
        ServiceRequestStatus.COMPLETED -> Triple(
            RoomifyColors.Success.copy(alpha = 0.16f),
            RoomifyColors.Success,
            strings.statusCompleted
        )
        ServiceRequestStatus.DECLINED -> Triple(
            RoomifyColors.Error.copy(alpha = 0.14f),
            RoomifyColors.Error,
            strings.statusDeclined
        )
        ServiceRequestStatus.CANCELLED -> Triple(
            RoomifyColors.TextMuted.copy(alpha = 0.14f),
            RoomifyColors.TextMuted,
            strings.statusCancelled
        )
    }

    Surface(
        color = bg,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = 0.35f))
    ) {
        Text(
            text = label.uppercase(),
            fontSize = 10.sp,
            fontWeight = FontWeight.Black,
            color = fg,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
        )
    }
}

fun serviceCategoryLabel(categoryKey: String, strings: RoomifyStrings): String {
    return when (categoryKey.lowercase()) {
        "plumber" -> strings.serviceCategoryPlumber
        "electrician" -> strings.serviceCategoryElectrician
        "carpenter" -> strings.serviceCategoryCarpenter
        "painter" -> strings.serviceCategoryPainter
        "decor" -> strings.serviceCategoryDecor
        else -> categoryKey
    }
}

@Composable
fun ServiceRequestModal(
    targetFundi: FundiListing? = null,
    initialCategory: String = "Plumber",
    defaultAddress: String = "",
    defaultLat: Double? = null,
    defaultLng: Double? = null,
    quickRequestMode: Boolean = false,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (ServiceRequestCreatePayload) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val ctx = LocalPlatformContext.current
    val scope = rememberCoroutineScope()
    val api = remember { ServiceRequestApi() }

    val categories = remember { listOf("Plumber", "Electrician", "Carpenter", "Painter", "Decor") }

    var selectedCategory by remember(initialCategory) {
        mutableStateOf(
            categories.firstOrNull { initialCategory.contains(it, ignoreCase = true) } ?: initialCategory.ifBlank { "Plumber" }
        )
    }
    var description by remember { mutableStateOf("") }
    var address by remember(defaultAddress) { mutableStateOf(defaultAddress) }
    var lat by remember(defaultLat) { mutableStateOf(defaultLat) }
    var lng by remember(defaultLng) { mutableStateOf(defaultLng) }
    var preferredDate by remember { mutableStateOf("") }
    var budgetText by remember { mutableStateOf("") }
    var isQuickRequest by remember(quickRequestMode) { mutableStateOf(quickRequestMode || targetFundi == null) }
    var selectedPhotos by remember { mutableStateOf<List<KmpFile>>(emptyList()) }
    var isUploadingPhotos by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showLocationPicker by remember { mutableStateOf(false) }

    val photoPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { files ->
            if (files.isNotEmpty()) {
                selectedPhotos = (selectedPhotos + files).take(4)
            }
        }
    )

    if (showLocationPicker) {
        LocationPickerModal(
            currentLat = lat?.toString(),
            currentLng = lng?.toString(),
            initialSearch = address.ifBlank { null },
            title = "Select Location",
            onDismiss = { showLocationPicker = false },
            onConfirmed = { res ->
                lat = res.latitude
                lng = res.longitude
                val resolved = res.address.ifBlank { res.formattedAddress }
                if (resolved.isNotBlank()) {
                    address = resolved
                }
                showLocationPicker = false
            }
        )
    }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting && !isUploadingPhotos) onDismiss() },
        containerColor = RoomifyColors.Surface,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(RoomifyColors.Primary.copy(alpha = 0.12f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        if (isQuickRequest) Icons.Rounded.Bolt else Icons.Rounded.Handyman,
                        contentDescription = null,
                        tint = RoomifyColors.Primary,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column {
                    Text(
                        text = if (isQuickRequest) strings.quickRequestTitle else strings.requestService,
                        fontWeight = FontWeight.Black,
                        fontSize = 16.sp,
                        color = RoomifyColors.TextStrong
                    )
                    if (targetFundi != null && !isQuickRequest) {
                        Text(
                            text = targetFundi.name,
                            fontSize = 12.sp,
                            color = RoomifyColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (targetFundi != null) {
                    Surface(
                        color = RoomifyColors.SurfaceTint,
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.quickRequestTitle,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoomifyColors.TextStrong
                                )
                                Text(
                                    text = strings.quickRequestDesc,
                                    fontSize = 11.sp,
                                    color = RoomifyColors.TextMuted
                                )
                            }
                            Switch(
                                checked = isQuickRequest,
                                onCheckedChange = { isQuickRequest = it }
                            )
                        }
                    }
                } else {
                    Text(
                        text = strings.quickRequestDesc,
                        fontSize = 12.sp,
                        color = RoomifyColors.TextSecondary
                    )
                }

                // Category chips
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    categories.forEach { cat ->
                        val selected = selectedCategory.equals(cat, ignoreCase = true)
                        FilterChip(
                            selected = selected,
                            onClick = { selectedCategory = cat },
                            label = {
                                Text(
                                    text = serviceCategoryLabel(cat, strings),
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = RoomifyColors.Primary,
                                selectedLabelColor = RoomifyColors.Surface
                            )
                        )
                    }
                }

                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it; localError = null },
                    label = { Text(strings.jobDescriptionLabel) },
                    minLines = 3,
                    maxLines = 5,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )

                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; localError = null },
                    label = { Text(strings.jobAddressLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    trailingIcon = {
                        IconButton(onClick = { showLocationPicker = true }) {
                            Icon(Icons.Rounded.MyLocation, contentDescription = null, tint = RoomifyColors.Primary)
                        }
                    }
                )

                OutlinedTextField(
                    value = preferredDate,
                    onValueChange = { preferredDate = it },
                    label = { Text(strings.preferredDateLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = {
                        Icon(Icons.Rounded.CalendarToday, contentDescription = null, tint = RoomifyColors.Primary)
                    }
                )

                OutlinedTextField(
                    value = budgetText,
                    onValueChange = { budgetText = it.filter { c -> c.isDigit() } },
                    label = { Text(strings.optionalBudgetLabel) },
                    singleLine = true,
                    visualTransformation = org.com.util.CurrencyVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    leadingIcon = {
                        Icon(Icons.Rounded.Payments, contentDescription = null, tint = RoomifyColors.Secondary)
                    }
                )

                OutlinedButton(
                    onClick = { photoPicker.launch() },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, tint = RoomifyColors.Primary)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (selectedPhotos.isEmpty()) strings.attachJobPhotos
                        else "${strings.attachJobPhotos} (${selectedPhotos.size})",
                        color = RoomifyColors.Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                }

                if (!localError.isNullOrBlank()) {
                    Text(
                        text = localError!!,
                        color = RoomifyColors.Error,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting && !isUploadingPhotos,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoomifyColors.Primary,
                    contentColor = RoomifyColors.Surface
                ),
                onClick = {
                    if (description.isBlank()) {
                        localError = "Please describe the job you need done."
                        return@Button
                    }
                    if (address.isBlank()) {
                        localError = "Please enter the job address."
                        return@Button
                    }
                    scope.launch {
                        val uploadedUrls = mutableListOf<String>()
                        if (selectedPhotos.isNotEmpty()) {
                            isUploadingPhotos = true
                            try {
                                selectedPhotos.forEachIndexed { idx, file ->
                                    val bytes = file.readByteArray(ctx)
                                    val res = api.uploadPhoto(bytes, "service_job_$idx.jpg")
                                    if (res.success && !res.data.isNullOrBlank()) {
                                        uploadedUrls.add(res.data)
                                    }
                                }
                            } catch (_: Exception) {
                            } finally {
                                isUploadingPhotos = false
                            }
                        }

                        onSubmit(
                            ServiceRequestCreatePayload(
                                fundiUserId = if (isQuickRequest) null else targetFundi?.fundiUserId,
                                shopId = if (isQuickRequest) null else targetFundi?.shopId,
                                serviceCategory = selectedCategory,
                                description = description.trim(),
                                address = address.trim(),
                                latitude = lat,
                                longitude = lng,
                                preferredDate = preferredDate.trim().ifBlank { null },
                                photoUrls = uploadedUrls,
                                quotedPrice = budgetText.toDoubleOrNull(),
                                quickRequest = isQuickRequest
                            )
                        )
                    }
                }
            ) {
                if (isSubmitting || isUploadingPhotos) {
                    CircularProgressIndicator(
                        color = RoomifyColors.Surface,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                }
                Text(
                    text = if (isQuickRequest) strings.sendQuickRequest else strings.submitServiceRequest,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isSubmitting && !isUploadingPhotos,
                onClick = onDismiss
            ) {
                Text(strings.cancel, color = RoomifyColors.TextSecondary)
            }
        }
    )
}

@Composable
fun RateFundiDialog(
    fundiName: String,
    isSubmitting: Boolean = false,
    onDismiss: () -> Unit,
    onSubmit: (Int, String?) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    var rating by remember { mutableStateOf(5) }
    var comment by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = { if (!isSubmitting) onDismiss() },
        containerColor = RoomifyColors.Surface,
        title = {
            Text(
                text = "${strings.rateFundiLabel}: $fundiName",
                fontWeight = FontWeight.Black,
                fontSize = 16.sp,
                color = RoomifyColors.TextStrong
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    (1..5).forEach { star ->
                        Icon(
                            imageVector = if (star <= rating) Icons.Rounded.Star else Icons.Rounded.StarBorder,
                            contentDescription = "$star stars",
                            tint = if (star <= rating) RoomifyColors.Warning else RoomifyColors.TextMuted,
                            modifier = Modifier
                                .size(36.dp)
                                .clickable { rating = star }
                                .padding(2.dp)
                        )
                    }
                }
                OutlinedTextField(
                    value = comment,
                    onValueChange = { comment = it },
                    label = { Text(strings.reviews) },
                    minLines = 2,
                    maxLines = 4,
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp)
                )
            }
        },
        confirmButton = {
            Button(
                enabled = !isSubmitting,
                colors = ButtonDefaults.buttonColors(
                    containerColor = RoomifyColors.Primary,
                    contentColor = RoomifyColors.Surface
                ),
                onClick = { onSubmit(rating, comment.trim().ifBlank { null }) }
            ) {
                Text(strings.send, fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            TextButton(enabled = !isSubmitting, onClick = onDismiss) {
                Text(strings.cancel, color = RoomifyColors.TextSecondary)
            }
        }
    )
}
