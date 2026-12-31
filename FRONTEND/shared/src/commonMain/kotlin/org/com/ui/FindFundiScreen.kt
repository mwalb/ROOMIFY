package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import org.com.i18n.LocalRoomifyStrings
import org.com.model.FundiListing
import org.com.ui.components.EmptyState
import org.com.ui.components.ServiceRequestModal
import org.com.ui.components.SkeletonBox
import org.com.ui.components.serviceCategoryLabel
import org.com.ui.theme.RoomifyColors
import org.com.util.CurrencyUtils
import org.com.viewmodel.ServiceRequestViewModel
import kotlin.math.roundToInt

private data class FundiCategoryOption(
    val key: String,
    val icon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FindFundiScreen(
    viewModel: ServiceRequestViewModel,
    defaultAddress: String = "",
    clientLat: Double? = null,
    clientLng: Double? = null,
    isAuthenticated: Boolean,
    onRequireAuth: () -> Unit,
    onBack: () -> Unit,
    onOpenMyRequests: () -> Unit,
    onViewFundiProfile: (FundiListing) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val state by viewModel.uiState.collectAsState()

    val categories = remember {
        listOf(
            FundiCategoryOption("Plumber", Icons.Rounded.Plumbing),
            FundiCategoryOption("Electrician", Icons.Rounded.ElectricalServices),
            FundiCategoryOption("Carpenter", Icons.Rounded.Carpenter),
            FundiCategoryOption("Painter", Icons.Rounded.FormatPaint),
            FundiCategoryOption("Decor", Icons.Rounded.DesignServices)
        )
    }

    var selectedFundiForModal by remember { mutableStateOf<FundiListing?>(null) }
    var showQuickRequestModal by remember { mutableStateOf(false) }

    LaunchedEffect(Unit) {
        viewModel.loadFundis(
            category = state.selectedCategory,
            lat = clientLat,
            lng = clientLng,
            verifiedOnly = state.verifiedOnly
        )
    }

    if (selectedFundiForModal != null || showQuickRequestModal) {
        ServiceRequestModal(
            targetFundi = selectedFundiForModal,
            initialCategory = state.selectedCategory,
            defaultAddress = defaultAddress,
            defaultLat = clientLat,
            defaultLng = clientLng,
            quickRequestMode = showQuickRequestModal,
            isSubmitting = state.isSubmitting,
            onDismiss = {
                selectedFundiForModal = null
                showQuickRequestModal = false
            },
            onSubmit = { payload ->
                viewModel.submitRequest(payload) {
                    selectedFundiForModal = null
                    showQuickRequestModal = false
                    onOpenMyRequests()
                }
            }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isPhone = maxWidth < 600.dp

        Scaffold(
            containerColor = RoomifyColors.Background,
            topBar = {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(RoomifyColors.HeroNavyBrush)
                        .statusBarsPadding()
                        .padding(horizontal = if (isPhone) 12.dp else 16.dp, vertical = if (isPhone) 12.dp else 14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(if (isPhone) 8.dp else 12.dp)
                    ) {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier
                                .size(if (isPhone) 36.dp else 40.dp)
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
                                text = strings.findFundiTitle,
                                fontSize = if (isPhone) 16.sp else 18.sp,
                                fontWeight = FontWeight.Black,
                                color = RoomifyColors.Surface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = strings.findFundiSubtitle,
                                fontSize = if (isPhone) 11.sp else 11.5.sp,
                                color = RoomifyColors.Surface.copy(alpha = 0.85f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        FilledTonalButton(
                            onClick = {
                                if (isAuthenticated) onOpenMyRequests() else onRequireAuth()
                            },
                            colors = ButtonDefaults.filledTonalButtonColors(
                                containerColor = RoomifyColors.Secondary,
                                contentColor = RoomifyColors.Surface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = if (isPhone) PaddingValues(horizontal = 10.dp, vertical = 6.dp) else PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) {
                            Icon(Icons.Rounded.Assignment, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = if (isPhone) "Requests" else strings.myServiceRequests,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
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
                // Category Picker + Verified toggle
                Surface(
                    color = RoomifyColors.Surface,
                    border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = if (isPhone) 12.dp else 16.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            categories.forEach { cat ->
                                val selected = state.selectedCategory.equals(cat.key, ignoreCase = true)
                                FilterChip(
                                    selected = selected,
                                    onClick = {
                                        viewModel.selectCategory(cat.key, lat = clientLat, lng = clientLng)
                                    },
                                    leadingIcon = {
                                        Icon(
                                            cat.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                            tint = if (selected) RoomifyColors.Surface else RoomifyColors.Primary
                                        )
                                    },
                                    label = {
                                        Text(
                                            text = serviceCategoryLabel(cat.key, strings),
                                            fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                                            fontSize = 12.5.sp
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = RoomifyColors.Primary,
                                        selectedLabelColor = RoomifyColors.Surface
                                    )
                                )
                            }
                        }

                        FlowRow(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FilterChip(
                                selected = state.verifiedOnly,
                                onClick = {
                                    viewModel.setVerifiedOnly(!state.verifiedOnly, lat = clientLat, lng = clientLng)
                                },
                                leadingIcon = {
                                    Icon(
                                        Icons.Rounded.Verified,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp),
                                        tint = if (state.verifiedOnly) RoomifyColors.Surface else RoomifyColors.Success
                                    )
                                },
                                label = {
                                    Text(strings.verifiedFundisOnly, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    selectedContainerColor = RoomifyColors.Success,
                                    selectedLabelColor = RoomifyColors.Surface
                                )
                            )

                            Button(
                                onClick = {
                                    if (!isAuthenticated) onRequireAuth() else showQuickRequestModal = true
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = RoomifyColors.Secondary,
                                    contentColor = RoomifyColors.Surface
                                ),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp)
                            ) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text(strings.sendQuickRequest, fontSize = 12.sp, fontWeight = FontWeight.Bold, maxLines = 1)
                            }
                        }
                    }
                }

            if (!state.errorMessage.isNullOrBlank()) {
                Surface(
                    color = RoomifyColors.Surface,
                    border = BorderStroke(1.dp, RoomifyColors.CardBorder),
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            Icons.Rounded.WifiOff,
                            contentDescription = null,
                            tint = RoomifyColors.Error,
                            modifier = Modifier.size(22.dp)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(
                                text = strings.marketConnectionIssue,
                                color = RoomifyColors.Primary,
                                fontSize = 13.5.sp,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = state.errorMessage!!,
                                color = RoomifyColors.TextMuted,
                                fontSize = 12.sp
                            )
                        }
                        Button(
                            onClick = {
                                viewModel.loadFundis(
                                    category = state.selectedCategory,
                                    lat = clientLat,
                                    lng = clientLng,
                                    verifiedOnly = state.verifiedOnly
                                )
                            },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = RoomifyColors.Primary,
                                contentColor = RoomifyColors.Surface
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = strings.marketMapRetryCta,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            when {
                state.isLoadingFundis -> {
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
                                    SkeletonBox(Modifier.fillMaxWidth(0.55f).height(18.dp), 6)
                                    SkeletonBox(Modifier.fillMaxWidth(0.4f).height(13.dp), 6)
                                    SkeletonBox(Modifier.fillMaxWidth().height(54.dp), 10)
                                }
                            }
                        }
                    }
                }

                state.fundis.isEmpty() -> {
                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        EmptyState(
                            icon = Icons.Rounded.Handyman,
                            title = strings.noFundisFoundTitle,
                            subtitle = strings.noFundisFoundSubtitle,
                            actionLabel = strings.sendQuickRequest,
                            onAction = {
                                if (!isAuthenticated) onRequireAuth() else showQuickRequestModal = true
                            }
                        )
                    }
                }

                else -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 320.dp),
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(if (isPhone) 12.dp else 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        items(state.fundis, key = { "${it.shopId}_${it.fundiUserId}" }) { fundi ->
                            FundiDirectoryCard(
                                fundi = fundi,
                                onViewProfile = { onViewFundiProfile(fundi) },
                                onRequestService = {
                                    if (!isAuthenticated) {
                                        onRequireAuth()
                                    } else {
                                        selectedFundiForModal = fundi
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun FundiDirectoryCard(
    fundi: FundiListing,
    onViewProfile: () -> Unit,
    onRequestService: () -> Unit
) {
    val strings = LocalRoomifyStrings.current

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
                verticalAlignment = Alignment.Top
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(RoomifyColors.Primary.copy(alpha = 0.1f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(Icons.Rounded.Handyman, contentDescription = null, tint = RoomifyColors.Primary)
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = fundi.name,
                                fontSize = 15.5.sp,
                                fontWeight = FontWeight.Black,
                                color = RoomifyColors.TextStrong,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (fundi.verified) {
                                Icon(
                                    Icons.Rounded.Verified,
                                    contentDescription = "Verified",
                                    tint = RoomifyColors.Success,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }

                        Text(
                            text = "${fundi.category} • ${fundi.address?.ifBlank { "Dar es Salaam" } ?: "Dar es Salaam"}",
                            fontSize = 12.sp,
                            color = RoomifyColors.TextSecondary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.End, verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (fundi.rating > 0.0) {
                        Surface(
                            color = RoomifyColors.Warning.copy(alpha = 0.14f),
                            shape = RoundedCornerShape(8.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Rounded.Star, contentDescription = null, tint = RoomifyColors.Warning, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                val rounded = (fundi.rating * 10.0).roundToInt() / 10.0
                                Text(
                                    text = "$rounded (${fundi.ratingCount})",
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoomifyColors.TextStrong
                                )
                            }
                        }
                    }

                    if (fundi.distanceKm != null) {
                        val d = (fundi.distanceKm * 10.0).roundToInt() / 10.0
                        Text(
                            text = "$d km",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = RoomifyColors.Primary
                        )
                    }
                }
            }

            if (!fundi.description.isNullOrBlank()) {
                Text(
                    text = fundi.description,
                    fontSize = 12.5.sp,
                    color = RoomifyColors.TextSecondary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }

            // Rate Cards preview
            if (fundi.rateCards.isNotEmpty()) {
                Surface(
                    color = RoomifyColors.SurfaceTint,
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, RoomifyColors.CardBorder)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = strings.rateCardsLabel,
                            fontSize = 11.5.sp,
                            fontWeight = FontWeight.Black,
                            color = RoomifyColors.Primary
                        )
                        fundi.rateCards.take(3).forEach { card ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = card.title,
                                    fontSize = 12.sp,
                                    color = RoomifyColors.TextStrong,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    text = CurrencyUtils.formatTzs(card.price),
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = RoomifyColors.Secondary
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onViewProfile,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, RoomifyColors.Primary)
                ) {
                    Text(strings.viewLabel, color = RoomifyColors.Primary, fontWeight = FontWeight.Bold)
                }

                Button(
                    onClick = onRequestService,
                    modifier = Modifier.weight(1.3f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = RoomifyColors.Primary,
                        contentColor = RoomifyColors.Surface
                    )
                ) {
                    Icon(Icons.Rounded.Build, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.requestService, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}
