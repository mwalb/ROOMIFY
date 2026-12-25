package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.i18n.LocalRoomifyStrings
import org.com.model.ServiceRequest
import org.com.model.ServiceRequestStatus
import org.com.ui.components.EmptyState
import org.com.ui.components.RateFundiDialog
import org.com.ui.components.ServiceRequestStatusBadge
import org.com.ui.components.SkeletonBox
import org.com.ui.components.serviceCategoryLabel
import org.com.ui.theme.RoomifyColors
import org.com.util.CurrencyUtils
import org.com.viewmodel.ServiceRequestViewModel

@Composable
fun MyServiceRequestsScreen(
    viewModel: ServiceRequestViewModel,
    onBack: () -> Unit,
    onFindFundis: () -> Unit,
    onChatWithFundi: (fundiUserId: Long, fundiName: String, title: String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val state by viewModel.uiState.collectAsState()
    val uriHandler = LocalUriHandler.current

    var ratingTarget by remember { mutableStateOf<ServiceRequest?>(null) }

    LaunchedEffect(Unit) {
        viewModel.loadMyRequests()
    }

    ratingTarget?.let { target ->
        RateFundiDialog(
            fundiName = target.fundiName ?: target.shopName ?: "Fundi",
            isSubmitting = state.isSubmitting,
            onDismiss = { ratingTarget = null },
            onSubmit = { stars, comment ->
                viewModel.rateRequest(target.id, stars, comment)
                ratingTarget = null
            }
        )
    }

    Scaffold(
        containerColor = RoomifyColors.Background,
        topBar = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(RoomifyColors.HeroNavyBrush)
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier
                            .size(40.dp)
                            .background(RoomifyColors.Surface.copy(alpha = 0.18f), CircleShape)
                    ) {
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = RoomifyColors.Surface
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.myServiceRequests,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Black,
                            color = RoomifyColors.Surface
                        )
                        Text(
                            text = strings.myServiceRequestsSubtitle,
                            fontSize = 11.5.sp,
                            color = RoomifyColors.Surface.copy(alpha = 0.85f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    IconButton(
                        onClick = { viewModel.loadMyRequests() },
                        modifier = Modifier
                            .size(40.dp)
                            .background(RoomifyColors.Surface.copy(alpha = 0.18f), CircleShape)
                    ) {
                        Icon(Icons.Rounded.Refresh, contentDescription = "Refresh", tint = RoomifyColors.Surface)
                    }
                }
            }
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            if (!state.successMessage.isNullOrBlank()) {
                Surface(
                    color = RoomifyColors.Success.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.successMessage!!,
                        color = RoomifyColors.Success,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = RoomifyColors.Error.copy(alpha = 0.12f),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp)
                ) {
                    Text(
                        text = state.errorMessage!!,
                        color = RoomifyColors.Error,
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            when {
                state.isLoadingMyRequests -> {
                    Column(
                        modifier = Modifier.fillMaxSize().padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        repeat(3) {
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = RoomifyColors.Surface),
                                border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    SkeletonBox(Modifier.fillMaxWidth(0.5f).height(18.dp), 6)
                                    SkeletonBox(Modifier.fillMaxWidth(0.8f).height(14.dp), 6)
                                    SkeletonBox(Modifier.fillMaxWidth(0.4f).height(14.dp), 6)
                                }
                            }
                        }
                    }
                }

                state.myRequests.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Rounded.Assignment,
                            title = strings.noRequestsFoundTitle,
                            subtitle = strings.noRequestsFoundSubtitle,
                            actionLabel = strings.findFundiTitle,
                            onAction = onFindFundis
                        )
                    }
                }

                else -> {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(state.myRequests, key = { it.id }) { req ->
                            val status = req.parsedStatus
                            Card(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = RoomifyColors.Surface),
                                border = BorderStroke(1.dp, RoomifyColors.CardBorder),
                                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(16.dp),
                                    verticalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = serviceCategoryLabel(req.serviceCategory, strings),
                                                fontSize = 15.5.sp,
                                                fontWeight = FontWeight.Black,
                                                color = RoomifyColors.TextStrong
                                            )
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Text(
                                                    text = req.fundiName ?: req.shopName ?: "Fundi",
                                                    fontSize = 12.5.sp,
                                                    color = RoomifyColors.TextSecondary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                if (req.fundiVerified) {
                                                    Icon(
                                                        Icons.Rounded.Verified,
                                                        contentDescription = null,
                                                        tint = RoomifyColors.Success,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        ServiceRequestStatusBadge(status)
                                    }

                                    Text(
                                        text = req.description,
                                        fontSize = 13.sp,
                                        color = RoomifyColors.TextPrimary
                                    )

                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = RoomifyColors.Primary, modifier = Modifier.size(15.dp))
                                        Text(
                                            text = req.address + (if (!req.preferredDate.isNullOrBlank()) " • ${req.preferredDate}" else ""),
                                            fontSize = 12.sp,
                                            color = RoomifyColors.TextMuted
                                        )
                                    }

                                    if (req.agreedPrice != null || req.quotedPrice != null) {
                                        Surface(
                                            color = RoomifyColors.SurfaceTint,
                                            shape = RoundedCornerShape(10.dp),
                                            border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                                        ) {
                                            Column(modifier = Modifier.fillMaxWidth().padding(10.dp)) {
                                                if (req.agreedPrice != null) {
                                                    Text(
                                                        text = "${strings.agreedPriceLabel}: ${CurrencyUtils.formatTzs(req.agreedPrice)}",
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = RoomifyColors.Success
                                                    )
                                                } else if (req.quotedPrice != null) {
                                                    Text(
                                                        text = "${strings.quotedPriceLabel}: ${CurrencyUtils.formatTzs(req.quotedPrice)}",
                                                        fontSize = 12.5.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = RoomifyColors.Primary
                                                    )
                                                }
                                                if (!req.counterOfferNote.isNullOrBlank()) {
                                                    Text(
                                                        text = req.counterOfferNote,
                                                        fontSize = 11.5.sp,
                                                        color = RoomifyColors.TextSecondary
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    if (!req.declineReason.isNullOrBlank() &&
                                        (status == ServiceRequestStatus.DECLINED || status == ServiceRequestStatus.CANCELLED)
                                    ) {
                                        Text(
                                            text = req.declineReason,
                                            fontSize = 12.sp,
                                            color = RoomifyColors.TextMuted
                                        )
                                    }

                                    // Contact row when accepted or in progress (Chat + Phone + WhatsApp)
                                    if (status == ServiceRequestStatus.ACCEPTED || status == ServiceRequestStatus.IN_PROGRESS) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = {
                                                    onChatWithFundi(
                                                        req.fundiUserId,
                                                        req.fundiName ?: req.shopName ?: "Fundi",
                                                        "${req.serviceCategory}: ${req.description.take(40)}"
                                                    )
                                                },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, RoomifyColors.Primary)
                                            ) {
                                                Icon(Icons.Rounded.Chat, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoomifyColors.Primary)
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.chatWithFundi, fontSize = 11.5.sp, color = RoomifyColors.Primary, fontWeight = FontWeight.Bold)
                                            }

                                            if (!req.fundiPhone.isNullOrBlank()) {
                                                OutlinedButton(
                                                    onClick = { uriHandler.openUri("tel:${req.fundiPhone}") },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, RoomifyColors.Primary)
                                                ) {
                                                    Icon(Icons.Rounded.Call, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoomifyColors.Primary)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("Call", fontSize = 11.5.sp, color = RoomifyColors.Primary, fontWeight = FontWeight.Bold)
                                                }
                                            }

                                            val wa = req.fundiWhatsappPhone?.ifBlank { req.fundiPhone }
                                            if (!wa.isNullOrBlank()) {
                                                val clean = wa.replace("+", "").replace(" ", "").replace("-", "")
                                                OutlinedButton(
                                                    onClick = { uriHandler.openUri("https://wa.me/$clean") },
                                                    modifier = Modifier.weight(1f),
                                                    shape = RoundedCornerShape(10.dp),
                                                    border = BorderStroke(1.dp, RoomifyColors.Success)
                                                ) {
                                                    Icon(Icons.Rounded.Forum, contentDescription = null, modifier = Modifier.size(15.dp), tint = RoomifyColors.Success)
                                                    Spacer(Modifier.width(4.dp))
                                                    Text("WhatsApp", fontSize = 11.5.sp, color = RoomifyColors.Success, fontWeight = FontWeight.Bold)
                                                }
                                            }
                                        }
                                    }

                                    // Client lifecycle actions
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        if (status == ServiceRequestStatus.REQUESTED || status == ServiceRequestStatus.ACCEPTED) {
                                            OutlinedButton(
                                                enabled = !state.isSubmitting,
                                                onClick = { viewModel.cancelRequest(req.id) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                border = BorderStroke(1.dp, RoomifyColors.Error)
                                            ) {
                                                Text(strings.cancelRequestLabel, color = RoomifyColors.Error, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }

                                        if (status == ServiceRequestStatus.COMPLETED && !req.clientConfirmed) {
                                            Button(
                                                enabled = !state.isSubmitting,
                                                onClick = { viewModel.confirmCompletion(req.id) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RoomifyColors.Success,
                                                    contentColor = RoomifyColors.Surface
                                                )
                                            ) {
                                                Text(strings.confirmCompletionLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }

                                        if (status == ServiceRequestStatus.COMPLETED && req.rating == null) {
                                            Button(
                                                enabled = !state.isSubmitting,
                                                onClick = { ratingTarget = req },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = ButtonDefaults.buttonColors(
                                                    containerColor = RoomifyColors.Secondary,
                                                    contentColor = RoomifyColors.Surface
                                                )
                                            ) {
                                                Icon(Icons.Rounded.Star, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text(strings.rateFundiLabel, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                            }
                                        }
                                    }

                                    if (req.rating != null) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                                        ) {
                                            Icon(Icons.Rounded.Star, contentDescription = null, tint = RoomifyColors.Warning, modifier = Modifier.size(16.dp))
                                            Text(
                                                text = "${req.rating}/5" + (if (!req.ratingComment.isNullOrBlank()) " — ${req.ratingComment}" else ""),
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.SemiBold,
                                                color = RoomifyColors.TextSecondary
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
}
