package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.*
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerIcon
import androidx.compose.ui.input.pointer.pointerHoverIcon
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import io.kamel.image.KamelImage
import io.kamel.image.asyncPainterResource
import kotlinx.coroutines.*
import org.com.i18n.LocalRoomifyStrings
import org.com.model.*
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.openVideoPlayerModal
import org.com.ui.components.AIRoomArrangerDialog
import org.com.ui.components.SpacePlannerDialog
import kotlin.math.roundToInt

private val PrimaryColor = Color(0xFF142170)
private val PrimaryLight = Color(0xFF1A237E)
private val SuccessColor = Color(0xFF10B981)

@Composable
fun PropertyDetailsScreen(
    room: Room,
    currentUser: User? = null,
    otherProperties: List<Room> = emptyList(),
    onBack: () -> Unit,
    onBookNow: (Room) -> Unit,
    onMessageOwner: (Room) -> Unit,
    onShowRoute: (Room) -> Unit = {},
    onCallOwner: (Room) -> Unit = {},
    onSpacePlanner: (Room) -> Unit = {},
    showSpacePlanner: Boolean = false,
    onDismissSpacePlanner: () -> Unit = {},
    onAIRoomArranger: (Room) -> Unit = {},
    showAIRoomArranger: Boolean = false,
    onDismissAIRoomArranger: () -> Unit = {},
    onEditProperty: (Room) -> Unit = {},
    onDeleteProperty: (Room) -> Unit = {},
    onViewProperty: (Room) -> Unit = {},
    onLoginRequired: () -> Unit = {}
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var isSaved by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    var selectedImageIndex by remember { mutableStateOf<Int?>(null) }
    var previewAsTenant by remember { mutableStateOf(false) }

    var parentProperty by remember { mutableStateOf<Property?>(null) }
    var otherUnitsInComplex by remember { mutableStateOf<List<Room>>(emptyList()) }
    var isLoadingComplex by remember { mutableStateOf(false) }

    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var showWriteReviewDialog by remember { mutableStateOf(false) }
    var showRouteChoiceDialog by remember { mutableStateOf(false) }
    var showContractDialog by remember { mutableStateOf(false) }

    LaunchedEffect(room.id) {
        try {
            val res = RoomifyApi.getRoomReviews(room.id ?: 0L)
            if (res.success && res.data != null) {
                reviews = res.data!!
            }
        } catch (e: Exception) {
            println("PropertyDetails: Error loading reviews: ${e.message}")
        }
    }

    LaunchedEffect(currentUser?.id, room.id) {
        if (currentUser != null) {
            try {
                val favRes = RoomifyApi.isFavorite(currentUser.id, room.id ?: 0L)
                if (favRes.success) {
                    isSaved = favRes.data == true
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    var isSubscribedToAlert by remember { mutableStateOf(false) }
    var isSubscribingToAlert by remember { mutableStateOf(false) }
    var subscriptionAlertMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(currentUser?.id, room.id) {
        if (currentUser != null && room.id != null) {
            try {
                val subRes = RoomifyApi.checkSubscription(room.id)
                if (subRes.success) {
                    isSubscribedToAlert = subRes.data == true
                }
            } catch (e: Exception) {
                // Ignore
            }
        }
    }

    val onSubscribeToAlert: () -> Unit = {
        if (currentUser == null) {
            onLoginRequired()
        } else if (room.id != null && !isSubscribingToAlert && !isSubscribedToAlert) {
            isSubscribingToAlert = true
            scope.launch {
                try {
                    val res = RoomifyApi.subscribeToNotification(room.id)
                    if (res.success) {
                        isSubscribedToAlert = true
                        subscriptionAlertMsg = "Ombi limetumwa kikamilifu! Mwenye nyumba amearifiwa na utapokea ujumbe punde chumba hiki kikiwa wazi."
                    } else {
                        subscriptionAlertMsg = res.message ?: "Haikufanikiwa kujiunga na taarifa"
                    }
                } catch (e: Exception) {
                    subscriptionAlertMsg = "Kosa: ${e.message}"
                } finally {
                    isSubscribingToAlert = false
                }
            }
        }
    }

    LaunchedEffect(room.propertyId, room.id) {
        if (room.propertyId != null) {
            isLoadingComplex = true
            try {
                val propResponse = RoomifyApi.getPropertyById(room.propertyId)
                if (propResponse.success) {
                    parentProperty = propResponse.data
                }

                val unitsResponse = RoomifyApi.getRoomsByProperty(room.propertyId)
                if (unitsResponse.success && !unitsResponse.data.isNullOrEmpty()) {
                    otherUnitsInComplex = unitsResponse.data!!.filter { it.id != room.id }
                } else if (propResponse.success && !propResponse.data?.units.isNullOrEmpty()) {
                    otherUnitsInComplex = propResponse.data!!.units.filter { it.id != room.id }
                }
            } catch (e: Exception) {
                println("PropertyDetails: Error loading complex info: ${e.message}")
            } finally {
                isLoadingComplex = false
            }
        } else {
            parentProperty = null
            otherUnitsInComplex = emptyList()
        }
    }

    // Combine fetched building units with any already-loaded sibling units from otherProperties
    val allBuildingUnits = remember(room, otherUnitsInComplex, otherProperties) {
        val localSiblings = when {
            room.propertyId != null -> otherProperties.filter { it.propertyId == room.propertyId }
            !room.unitNumber.isNullOrBlank() && room.title?.contains(" - ") == true -> {
                val buildingPrefix = room.title.substringBeforeLast(" - ").trim()
                otherProperties.filter {
                    it.postedBy == room.postedBy &&
                        !it.unitNumber.isNullOrBlank() &&
                        it.title?.substringBeforeLast(" - ")?.trim().equals(buildingPrefix, ignoreCase = true)
                }
            }
            else -> emptyList()
        }
        (otherUnitsInComplex + localSiblings + listOf(room))
            .distinctBy { it.id ?: "${it.floorNumber}_${it.unitNumber}_${it.title}" }
            .sortedWith(
                compareBy<Room>({ it.floorNumber ?: Int.MAX_VALUE }, { it.unitNumber?.toIntOrNull() ?: Int.MAX_VALUE }, { it.unitNumber ?: "" }, { it.id ?: 0L })
            )
    }
    val isBulkyBuilding = allBuildingUnits.size > 1 || room.propertyId != null

    val isMyProperty = currentUser?.id == room.postedBy
    val isOwnerView = isMyProperty && !previewAsTenant
    val statusUpper = (room.status ?: "AVAILABLE").uppercase().trim()
    val verificationStatus = (room.verificationStatus ?: "").uppercase().trim()
    val isBooked = !room.isAvailable ||
        statusUpper == "RENTED" ||
        statusUpper == "BOOKED" ||
        statusUpper == "OCCUPIED"

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryColor, PrimaryLight))),
        contentAlignment = Alignment.Center
    ) {
        val width = maxWidth
        val isExpanded = width >= 840.dp
        val isMedium = width in 600.dp..839.dp
        val isCompact = width < 600.dp

        val imageUrls = room.fullImageUrls

        if (isExpanded) {
            // Expanded 2-Column Desktop Layout
            Surface(
                modifier = Modifier
                    .widthIn(max = 1200.dp)
                    .fillMaxWidth()
                    .padding(24.dp),
                shape = RoundedCornerShape(24.dp),
                color = org.com.ui.theme.RoomifyColors.Background,
                shadowElevation = 12.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp)
                ) {
                    // Desktop Top Navigation Header
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(
                                modifier = Modifier
                                    .size(40.dp)
                                    .pointerHoverIcon(PointerIcon.Hand)
                                    .clickable { onBack() },
                                shape = CircleShape,
                                color = Color(0xFFF1F5F9)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color(0xFF0F172A), modifier = Modifier.size(20.dp))
                                }
                            }
                            Spacer(Modifier.width(14.dp))
                            Text(
                                text = room.title ?: "Property Details",
                                fontSize = 20.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF0F172A),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (isMyProperty) {
                                Surface(
                                    color = if (previewAsTenant) Color(0xFFEEF2FF) else Color(0xFFF1F5F9),
                                    shape = RoundedCornerShape(20.dp),
                                    border = BorderStroke(1.dp, if (previewAsTenant) Color(0xFFC7D2FE) else Color(0xFFE2E8F0)),
                                    modifier = Modifier
                                        .pointerHoverIcon(PointerIcon.Hand)
                                        .clickable { previewAsTenant = !previewAsTenant }
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            imageVector = if (previewAsTenant) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                                            contentDescription = null,
                                            tint = PrimaryColor,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = if (previewAsTenant) "Previewing as Tenant" else "Tenant Preview",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryColor
                                        )
                                    }
                                }
                            }

                            IconButton(
                                onClick = {
                                    if (currentUser == null) {
                                        onLoginRequired()
                                    } else {
                                        scope.launch {
                                            try {
                                                val res = RoomifyApi.toggleFavorite(currentUser.id, room.id ?: 0L)
                                                if (res.success && res.data != null) {
                                                    isSaved = res.data!!
                                                }
                                            } catch (e: Exception) {
                                                println("Favorite error: ${e.message}")
                                            }
                                        }
                                    }
                                },
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0xFFF1F5F9), CircleShape)
                            ) {
                                Icon(
                                    imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                                    contentDescription = "Save",
                                    tint = if (isSaved) Color(0xFFEC4899) else Color(0xFF64748B),
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    // 2-Column Grid
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f, fill = false),
                        horizontalArrangement = Arrangement.spacedBy(24.dp)
                    ) {
                        // Left Column (weight = 0.56f)
                        Column(
                            modifier = Modifier
                                .weight(0.56f)
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            // Photo & Video Hero Media Gallery
                            PropertyHeroMediaGallery(
                                imageUrls = imageUrls,
                                videoUrl = room.videoUrl,
                                hasVideo = room.hasVideo,
                                height = 360.dp,
                                cornerRadius = 18.dp,
                                onBack = onBack,
                                isSaved = isSaved,
                                onSaveToggle = {
                                    if (currentUser == null) {
                                        onLoginRequired()
                                    } else {
                                        scope.launch {
                                            try {
                                                val res = RoomifyApi.toggleFavorite(currentUser.id, room.id ?: 0L)
                                                if (res.success && res.data != null) {
                                                    isSaved = res.data!!
                                                }
                                            } catch (e: Exception) {
                                                println("Favorite error: ${e.message}")
                                            }
                                        }
                                    }
                                },
                                onImageClick = { index -> selectedImageIndex = index },
                                isExpanded = true
                            )

                            // Title & Verification Badges
                            PropertyHeaderDetails(
                                room = room,
                                statusUpper = statusUpper,
                                verificationStatus = verificationStatus
                            )

                            // Fee Transparency Banner
                            LandlordTransparencyBanner(room = room)

                            // Specs & Features
                            PropertySpecsRow(room = room)

                            // Bulky Building: All Rooms Directory with Independent Booking per Room
                            if (isBulkyBuilding) {
                                if (parentProperty != null) {
                                    ComplexOverviewCard(parentProperty!!)
                                }
                                BuildingInventoryList(
                                    currentRoomId = room.id ?: 0L,
                                    buildingTitle = parentProperty?.title
                                        ?: room.title?.substringBeforeLast(" - ")?.trim()
                                        ?: "Building Rooms",
                                    units = allBuildingUnits,
                                    isOwnerView = isOwnerView,
                                    onViewUnit = { onViewProperty(it) },
                                    onBookUnit = { targetUnit ->
                                        if (currentUser == null) onLoginRequired()
                                        else onBookNow(targetUnit)
                                    }
                                )
                            }

                            // Description
                            SectionTitleDetails(strings.description)
                            Text(
                                text = room.description?.takeIf { it.isNotBlank() } ?: "No detailed description provided.",
                                fontSize = 14.sp,
                                color = Color(0xFF475569),
                                lineHeight = 22.sp
                            )

                            // Amenities
                            if (room.amenities.isNotEmpty()) {
                                SectionTitleDetails(strings.amenities)
                                FlowRow(mainAxisSpacing = 8.dp, crossAxisSpacing = 8.dp) {
                                    room.amenities.forEach { amenity ->
                                        Surface(
                                            color = Color(0xFFF1F5F9),
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Default.Check, null, tint = SuccessColor, modifier = Modifier.size(16.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(amenity, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF0F172A))
                                            }
                                        }
                                    }
                                }
                            }

                            // Neighborhood Insights
                            NeighborhoodInsights()

                            // Reviews & Ratings Section
                            ReviewsSection(
                                room = room,
                                reviews = reviews,
                                currentUser = currentUser,
                                strings = strings,
                                onLoginRequired = onLoginRequired,
                                onWriteReviewClick = { showWriteReviewDialog = true }
                            )
                        }

                        // Right Column: Action Card (weight = 0.44f, scrollable to prevent button clipping)
                        val rightScrollState = rememberScrollState()
                        Column(
                            modifier = Modifier
                                .weight(0.44f)
                                .verticalScroll(rightScrollState)
                                .padding(bottom = 24.dp),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(20.dp),
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                shadowElevation = 4.dp
                            ) {
                                Column(modifier = Modifier.padding(20.dp)) {
                                    // Rent & Status Header
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column {
                                            Text("MONTHLY RENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), letterSpacing = 0.6.sp)
                                            Spacer(Modifier.height(4.dp))
                                            Text(
                                                text = room.formattedPrice,
                                                fontSize = 24.sp,
                                                fontWeight = FontWeight.Black,
                                                color = PrimaryColor
                                            )
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = "Upfront: ${room.formattedAdvanceRent}",
                                                fontSize = 11.5.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color(0xFF0284C7)
                                            )
                                        }

                                        StatusBadgeChip(statusUpper = statusUpper, verificationStatus = verificationStatus)
                                    }

                                    // Tanzanian Local Infrastructure & Weather attributes (3NF fields)
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = Color(0xFFF8FAFC),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                                            ) {
                                                Icon(Icons.Default.DirectionsCar, null, tint = Color(0xFF475569), modifier = Modifier.size(13.dp))
                                                Text(room.roadConditionLabel, fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                                            }
                                        }

                                        if (room.isFloodSafe) {
                                            Surface(
                                                color = Color(0xFFECFDF5),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Filled.Shield, null, tint = Color(0xFF059669), modifier = Modifier.size(13.dp))
                                                    Text("Salama Mafuriko", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF065F46))
                                                }
                                            }
                                        }

                                        if (!room.nearestCampus.isNullOrBlank()) {
                                            Surface(
                                                color = Color(0xFFEFF6FF),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(1.dp, Color(0xFFBFDBFE))
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.5.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                                ) {
                                                    Icon(Icons.Default.School, null, tint = Color(0xFF2563EB), modifier = Modifier.size(13.dp))
                                                    Text("${room.campusDistanceMinutes ?: 10}m ${room.nearestCampus}", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                                                }
                                            }
                                        }
                                    }

                                    HorizontalDivider(
                                        color = Color(0xFFF1F5F9),
                                        thickness = 1.dp,
                                        modifier = Modifier.padding(vertical = 14.dp)
                                    )

                                    // Action Area: Primary Tenant vs Owner Actions (Immediately visible at top)
                                    if (isOwnerView) {
                                        Text("LISTING MANAGEMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.8.sp)
                                        Spacer(Modifier.height(10.dp))
                                        OwnerManagementGrid(
                                            room = room,
                                            onEditProperty = onEditProperty,
                                            onDeleteProperty = onDeleteProperty
                                        )
                                    } else {
                                        Text("TENANT ACTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.8.sp)
                                        Spacer(Modifier.height(10.dp))
                                        TenantActionButtons(
                                            room = room,
                                            currentUser = currentUser,
                                            isBooked = isBooked,
                                            isSubscribedToAlert = isSubscribedToAlert,
                                            isSubscribingToAlert = isSubscribingToAlert,
                                            subscriptionAlertMsg = subscriptionAlertMsg,
                                            onSubscribeToAlert = onSubscribeToAlert,
                                            onBookNow = onBookNow,
                                            onMessageOwner = onMessageOwner,
                                            onCallOwner = onCallOwner,
                                            onLoginRequired = onLoginRequired
                                        )
                                    }

                                    Spacer(Modifier.height(18.dp))
                                    HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
                                    Spacer(Modifier.height(14.dp))

                                    // Interactive Tools (AI Room Arranger & Show Route & Lease Agreement)
                                    Text("PROPERTY TOOLS & CONTRACT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.8.sp)
                                    Spacer(Modifier.height(10.dp))
                                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                        Surface(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .pointerHoverIcon(PointerIcon.Hand)
                                                .clickable { onAIRoomArranger(room) },
                                            shape = RoundedCornerShape(14.dp),
                                            color = Color(0xFFF3E8FF),
                                            border = BorderStroke(1.dp, Color(0xFFE9D5FF))
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(14.dp),
                                                verticalAlignment = Alignment.CenterVertically
                                            ) {
                                                Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(20.dp))
                                                Spacer(Modifier.width(10.dp))
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text("AI Arrange My Room", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color(0xFF6B21A8))
                                                    Text("Visualize dream layout with AI", fontSize = 11.sp, color = Color(0xFF7E22CE))
                                                }
                                                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(16.dp))
                                            }
                                        }

                                        Button(
                                            onClick = { showRouteChoiceDialog = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                        ) {
                                            Icon(Icons.Rounded.Directions, null, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(8.dp))
                                            Text("Show Route to Property", fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                        }

                                        OutlinedButton(
                                            onClick = { showContractDialog = true },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(42.dp),
                                            shape = RoundedCornerShape(12.dp),
                                            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
                                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F172A))
                                        ) {
                                            Icon(Icons.Default.Description, null, modifier = Modifier.size(18.dp), tint = PrimaryColor)
                                            Spacer(Modifier.width(8.dp))
                                            Text("Tazama Mkataba wa Pango (Lease Agreement)", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }
                            }

                            // Owner / Landlord Verified Profile & Escrow Shield Card
                            if (!isOwnerView) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    shadowElevation = 3.dp
                                ) {
                                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Box(
                                                modifier = Modifier
                                                    .size(46.dp)
                                                    .background(Color(0xFFEEF2FF), CircleShape),
                                                contentAlignment = Alignment.Center
                                            ) {
                                                Icon(Icons.Default.Person, null, tint = PrimaryColor, modifier = Modifier.size(26.dp))
                                            }
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                                    Text(room.ownerName ?: "Landlord / Host", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                                                    Icon(Icons.Filled.Verified, null, tint = Color(0xFF0284C7), modifier = Modifier.size(16.dp))
                                                }
                                                Text(if (room.isDirectByOwner) "Direct Property Owner" else "Certified Dalali Agent", fontSize = 12.sp, color = Color(0xFF64748B))
                                            }
                                            IconButton(
                                                onClick = { onMessageOwner(room) },
                                                modifier = Modifier.background(Color(0xFFEEF2FF), CircleShape)
                                            ) {
                                                Icon(Icons.AutoMirrored.Filled.Message, null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
                                            }
                                            Spacer(Modifier.width(6.dp))
                                            IconButton(
                                                onClick = { onCallOwner(room) },
                                                modifier = Modifier.background(Color(0xFFECFDF5), CircleShape)
                                            ) {
                                                Icon(Icons.Default.Call, null, tint = SuccessColor, modifier = Modifier.size(18.dp))
                                            }
                                        }

                                        // Verification & Escrow Tenant Protection Badges
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Surface(
                                                color = Color(0xFFF0FDF4),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(0.8.dp, Color(0xFFBBF7D0)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Filled.Badge, null, tint = Color(0xFF16A34A), modifier = Modifier.size(15.dp))
                                                    Text("NIDA & ID Verified", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
                                                }
                                            }

                                            Surface(
                                                color = Color(0xFFEFF6FF),
                                                shape = RoundedCornerShape(8.dp),
                                                border = BorderStroke(0.8.dp, Color(0xFFBFDBFE)),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                                ) {
                                                    Icon(Icons.Filled.Shield, null, tint = Color(0xFF2563EB), modifier = Modifier.size(15.dp))
                                                    Text("Roomify Escrow Guard", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                                                }
                                            }
                                        }

                                        // Escrow Explanation Text
                                        Row(
                                            verticalAlignment = Alignment.Top,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            Icon(
                                                Icons.Default.VerifiedUser,
                                                contentDescription = null,
                                                tint = Color(0xFF0D9488),
                                                modifier = Modifier.size(16.dp).padding(top = 1.dp)
                                            )
                                            Text(
                                                "100% Tenant Money Back Guarantee: Pesa zako huhifadhiwa salama kwenye akaunti ya kati ya Roomify hadi utakapokagua nyumba na kuridhika siku ya kuingia.",
                                                fontSize = 11.sp,
                                                color = Color(0xFF475569),
                                                lineHeight = 15.sp
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else {
            // Compact (<600dp) & Medium Layout
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.White
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(bottom = 76.dp)
                    ) {
                        // Full-Bleed Media Header
                        PropertyHeroMediaGallery(
                            imageUrls = imageUrls,
                            videoUrl = room.videoUrl,
                            hasVideo = room.hasVideo,
                            height = if (isMedium) 300.dp else 240.dp,
                            cornerRadius = 0.dp,
                            onBack = onBack,
                            isSaved = isSaved,
                            onSaveToggle = {
                                if (currentUser == null) {
                                    onLoginRequired()
                                } else {
                                    scope.launch {
                                        try {
                                            val res = RoomifyApi.toggleFavorite(currentUser.id, room.id ?: 0L)
                                            if (res.success && res.data != null) {
                                                isSaved = res.data!!
                                            }
                                        } catch (e: Exception) {
                                            println("Favorite error: ${e.message}")
                                        }
                                    }
                                }
                            },
                            onImageClick = { index -> selectedImageIndex = index },
                            isExpanded = false
                        )

                        // Content Padding
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // Header & Badges
                            PropertyHeaderDetails(
                                room = room,
                                statusUpper = statusUpper,
                                verificationStatus = verificationStatus
                            )

                            // Fee Transparency Banner
                            LandlordTransparencyBanner(room = room)

                            // Specs Row
                            PropertySpecsRow(room = room)

                            // AI Room Arranger & Route
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clickable { onAIRoomArranger(room) },
                                    shape = RoundedCornerShape(12.dp),
                                    color = Color(0xFFF3E8FF),
                                    border = BorderStroke(1.dp, Color(0xFFE9D5FF))
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("AI Arrange Room", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF6B21A8))
                                    }
                                }

                                Surface(
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(44.dp)
                                        .clickable { showRouteChoiceDialog = true },
                                    shape = RoundedCornerShape(12.dp),
                                    color = PrimaryColor
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxSize(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(Icons.Rounded.Directions, null, tint = Color.White, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Show Route", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                    }
                                }
                            }

                            // Bulky Building: All Rooms Directory with Independent Booking per Room
                            if (isBulkyBuilding) {
                                if (parentProperty != null) {
                                    ComplexOverviewCard(parentProperty!!)
                                }
                                BuildingInventoryList(
                                    currentRoomId = room.id ?: 0L,
                                    buildingTitle = parentProperty?.title
                                        ?: room.title?.substringBeforeLast(" - ")?.trim()
                                        ?: "Building Rooms",
                                    units = allBuildingUnits,
                                    isOwnerView = isOwnerView,
                                    onViewUnit = { onViewProperty(it) },
                                    onBookUnit = { targetUnit ->
                                        if (currentUser == null) onLoginRequired()
                                        else onBookNow(targetUnit)
                                    }
                                )
                            }

                            // Description
                            SectionTitleDetails(strings.description)
                            Text(
                                text = room.description?.takeIf { it.isNotBlank() } ?: "No detailed description provided.",
                                fontSize = 14.sp,
                                color = Color(0xFF475569),
                                lineHeight = 20.sp
                            )

                            // Amenities
                            if (room.amenities.isNotEmpty()) {
                                SectionTitleDetails(strings.amenities)
                                FlowRow(mainAxisSpacing = 8.dp, crossAxisSpacing = 8.dp) {
                                    room.amenities.forEach { amenity ->
                                        Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(8.dp)) {
                                            Row(Modifier.padding(horizontal = 10.dp, vertical = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                                                Icon(Icons.Default.Check, null, tint = SuccessColor, modifier = Modifier.size(14.dp))
                                                Spacer(Modifier.width(6.dp))
                                                Text(amenity, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                                            }
                                        }
                                    }
                                }
                            }

                            // Neighborhood Insights
                            NeighborhoodInsights()

                            // Owner Management controls if owner
                            if (isOwnerView) {
                                SectionTitleDetails("Listing Management")
                                OwnerManagementGrid(
                                    room = room,
                                    onEditProperty = onEditProperty,
                                    onDeleteProperty = onDeleteProperty
                                )
                            }

                            // Reviews
                            ReviewsSection(
                                room = room,
                                reviews = reviews,
                                currentUser = currentUser,
                                strings = strings,
                                onLoginRequired = onLoginRequired,
                                onWriteReviewClick = { showWriteReviewDialog = true }
                            )
                        }
                    }

                    // Sticky Bottom Bar for Mobile / Compact
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth()
                            .height(68.dp),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 8.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("MONTHLY RENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                Text(room.formattedPrice, fontSize = 18.sp, fontWeight = FontWeight.Black, color = PrimaryColor)
                            }

                            if (isOwnerView) {
                                Button(
                                    onClick = { onEditProperty(room) },
                                    modifier = Modifier.height(44.dp),
                                    shape = RoundedCornerShape(10.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                ) {
                                    Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Edit Property", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                }
                            } else {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // WhatsApp direct icon button on mobile bar
                                    val rawPhone = room.contactPhone ?: "255712000000"
                                    val cleanPhone = rawPhone.replace(Regex("[^0-9]"), "").let {
                                        if (it.startsWith("0")) "255" + it.substring(1) else it
                                    }
                                    val waMessage = "Habari, nimeona nyumba yako ya '${room.title ?: "chumba"}' yenye kodi ${room.formattedPrice} kupitia Roomify App. Ningependa kufanya ukaguzi (viewing)."
                                    val waUrl = "https://wa.me/$cleanPhone?text=${jsEncodeUri(waMessage)}"

                                    Surface(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .clickable {
                                                try {
                                                    uriHandler.openUri(waUrl)
                                                } catch (e: Exception) {
                                                    println("WhatsApp open error: ${e.message}")
                                                }
                                            },
                                        color = Color(0xFF25D366),
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                Icons.Default.Chat,
                                                contentDescription = "WhatsApp",
                                                tint = Color.White,
                                                modifier = Modifier.size(20.dp)
                                            )
                                        }
                                    }

                                    if (isBooked) {
                                        Button(
                                            onClick = onSubscribeToAlert,
                                            enabled = !isSubscribedToAlert && !isSubscribingToAlert,
                                            modifier = Modifier.height(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(
                                                containerColor = Color(0xFFF59E0B),
                                                disabledContainerColor = if (isSubscribedToAlert) Color(0xFFECFDF5) else Color(0xFFE2E8F0),
                                                disabledContentColor = if (isSubscribedToAlert) Color(0xFF059669) else Color(0xFF64748B)
                                            )
                                        ) {
                                            if (isSubscribingToAlert) {
                                                CircularProgressIndicator(modifier = Modifier.size(16.dp), color = Color.White, strokeWidth = 2.dp)
                                                Spacer(Modifier.width(6.dp))
                                                Text("Inatuma...", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color.White)
                                            } else {
                                                Icon(
                                                    if (isSubscribedToAlert) Icons.Default.Check else Icons.Default.NotificationsActive,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                    tint = if (isSubscribedToAlert) Color(0xFF059669) else Color.White
                                                )
                                                Spacer(Modifier.width(6.dp))
                                                Text(
                                                    if (isSubscribedToAlert) "Utaarifiwa" else "Nijulishe Kikiwa Wazi",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = if (isSubscribedToAlert) Color(0xFF059669) else Color.White
                                                )
                                            }
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                if (currentUser == null) {
                                                    onLoginRequired()
                                                } else {
                                                    onBookNow(room)
                                                }
                                            },
                                            modifier = Modifier.height(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                        ) {
                                            Text("Book Viewing", fontWeight = FontWeight.Bold, fontSize = 13.sp)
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

    // Space Planner Dialog
    if (showSpacePlanner) {
        SpacePlannerDialog(
            roomArea = room.area,
            roomImageUrl = room.firstImageUrl,
            onDismiss = onDismissSpacePlanner
        )
    }

    // AI Room Arranger Dialog
    if (showAIRoomArranger) {
        AIRoomArrangerDialog(
            room = room,
            onDismiss = onDismissAIRoomArranger
        )
    }

    // Full Screen Multi-Photo Viewer Modal
    if (selectedImageIndex != null && room.fullImageUrls.isNotEmpty()) {
        FullscreenImageViewerModal(
            imageUrls = room.fullImageUrls,
            initialIndex = selectedImageIndex!!,
            onDismiss = { selectedImageIndex = null }
        )
    }

    // Navigation Choice Dialog: In-Map Route vs Google Maps App
    if (showRouteChoiceDialog) {
        Dialog(onDismissRequest = { showRouteChoiceDialog = false }) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                color = Color.White,
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 420.dp)
            ) {
                Column(modifier = Modifier.padding(22.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0xFFEEF2FF), RoundedCornerShape(12.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Directions, null, tint = PrimaryColor, modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Choose Navigation Mode",
                                    fontSize = 17.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = Color(0xFF0F172A)
                                )
                                Text(
                                    text = room.title ?: "Selected Property",
                                    fontSize = 12.sp,
                                    color = Color(0xFF64748B),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        IconButton(
                            onClick = { showRouteChoiceDialog = false },
                            modifier = Modifier.size(30.dp)
                        ) {
                            Icon(Icons.Default.Close, "Close", tint = Color(0xFF64748B), modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(18.dp))

                    // Option 1: Navigate Inside Roomify Map
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable {
                                showRouteChoiceDialog = false
                                onShowRoute(room)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFEEF2FF),
                        border = BorderStroke(1.5.dp, Color(0xFFC7D2FE))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(PrimaryColor, RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Map, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Navigate Inside Roomify Map",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = PrimaryColor
                                )
                                Text(
                                    text = "Interactive road route, Drive & Walk times, and turn-by-turn steps inside the map",
                                    fontSize = 11.sp,
                                    color = Color(0xFF475569),
                                    lineHeight = 15.sp
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    // Option 2: Navigate via Google Maps App
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable {
                                showRouteChoiceDialog = false
                                val url = "https://www.google.com/maps/dir/?api=1&destination=${room.latitude},${room.longitude}&travelmode=driving"
                                uriHandler.openUri(url)
                            },
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFECFDF5),
                        border = BorderStroke(1.5.dp, Color(0xFFA7F3D0))
                    ) {
                        Row(
                            modifier = Modifier.padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(42.dp)
                                    .background(Color(0xFF059669), RoundedCornerShape(11.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Rounded.Navigation, null, tint = Color.White, modifier = Modifier.size(20.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Open in Google Maps App",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color(0xFF065F46)
                                )
                                Text(
                                    text = "Launch full voice-guided GPS navigation in the external Google Maps app",
                                    fontSize = 11.sp,
                                    color = Color(0xFF475569),
                                    lineHeight = 15.sp
                                )
                            }
                            Icon(Icons.AutoMirrored.Filled.OpenInNew, null, tint = Color(0xFF059669), modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }

    // Tanzania Standard Tenancy Lease Agreement Dialog (Mkataba wa Upangaji)
    if (showContractDialog) {
        Dialog(
            onDismissRequest = { showContractDialog = false },
            properties = DialogProperties(usePlatformDefaultWidth = false)
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = Color.White,
                shadowElevation = 16.dp,
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .widthIn(max = 640.dp)
                    .fillMaxHeight(0.88f)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(24.dp)
                ) {
                    // Header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(40.dp)
                                    .background(Color(0xFFFEF3C7), RoundedCornerShape(10.dp)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(Icons.Default.Description, null, tint = Color(0xFFB45309), modifier = Modifier.size(22.dp))
                            }
                            Spacer(Modifier.width(12.dp))
                            Column {
                                Text("Mkataba wa Upangaji Nyumba", fontSize = 16.sp, fontWeight = FontWeight.Black, color = Color(0xFF0F172A))
                                Text("Jamhuri ya Muungano wa Tanzania • Standard Tenancy", fontSize = 11.sp, color = Color(0xFF64748B))
                            }
                        }
                        IconButton(
                            onClick = { showContractDialog = false },
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(Icons.Default.Close, null, tint = Color(0xFF64748B), modifier = Modifier.size(20.dp))
                        }
                    }

                    HorizontalDivider(Modifier.padding(vertical = 14.dp))

                    // Contract Content Scrollable
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .verticalScroll(rememberScrollState())
                            .background(Color(0xFFF8FAFC), RoundedCornerShape(14.dp))
                            .border(1.dp, Color(0xFFE2E8F0), RoundedCornerShape(14.dp))
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        Text(
                            text = "MKATABA WA UPANGAJI WA MAKAZI",
                            fontWeight = FontWeight.Black,
                            fontSize = 15.sp,
                            color = Color(0xFF0F172A),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth()
                        )

                        Text(
                            text = "Mkataba huu unafanyika leo tarehe baina ya MWENYE NYUMBA na MPANGAJI kwa ajili ya pango la chumba/nyumba kulingana na sheria za Jamhuri ya Muungano wa Tanzania.",
                            fontSize = 12.sp,
                            color = Color(0xFF334155),
                            lineHeight = 17.sp
                        )

                        // 1. Parties
                        Surface(color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFCBD5E1))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("1. WAHUSIKA (PARTIES)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                                Text("• Mwenye Nyumba: ${room.ownerName ?: "Landlord"} (Simu: ${room.contactPhone ?: "N/A"})", fontSize = 12.sp, color = Color(0xFF1E293B))
                                Text("• Mpangaji: ${currentUser?.name ?: "Mteja Rasmi (Mtumiaji wa Roomify)"} (NIDA: Imehifadhiwa)", fontSize = 12.sp, color = Color(0xFF1E293B))
                                Text("• Eneo la Nyumba: ${room.locationSummary}", fontSize = 12.sp, color = Color(0xFF1E293B))
                            }
                        }

                        // 2. Financials
                        Surface(color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFCBD5E1))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("2. KODI YA PANGO NA MALIPO YA AWALI", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                                Text("• Kodi kwa Mwezi: ${room.formattedPrice}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                                Text("• Utaratibu wa Malipo ya Awali: Miezi ${room.rentAdvanceMonths} mbele", fontSize = 12.sp, color = Color(0xFF1E293B))
                                Text("• Jumla ya Kodi ya Awali: ${room.formattedAdvanceRent}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                                Text("• Njia ya Malipo: Simu (M-Pesa / Tigo Pesa / Airtel Money) au Mkononi (Cash)", fontSize = 11.5.sp, color = Color(0xFF64748B))
                            }
                        }

                        // 3. Terms & Infrastructure
                        Surface(color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFCBD5E1))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("3. MASHARTI YA UMEME, MAJI NA NOTISI", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                                Text("• Umeme (LUKU): Mpangaji atagharamia matumizi ya umeme kulingana na sub-meter au mgawanyo sawa wa vyumba.", fontSize = 11.5.sp, color = Color(0xFF334155))
                                Text("• Maji (DAWASA): Mpangaji atalipia bili ya maji kulingana na ankara ya mwezi.", fontSize = 11.5.sp, color = Color(0xFF334155))
                                Text("• Ufikiaji na Mazingira: ${room.roadConditionLabel} • ${if (room.isFloodSafe) "Eneo salama dhidi ya mafuriko" else "Tahadhari kipindi cha masika"}.", fontSize = 11.5.sp, color = Color(0xFF334155))
                                Text("• Ilani ya Kuhama (Notice): Upande wowote unalazimika kutoa notisi ya mwezi mmoja (siku 30) kabla ya kusitisha mkataba.", fontSize = 11.5.sp, color = Color(0xFF334155))
                            }
                        }

                        // 4. Mjumbe / Ward Witness
                        Surface(color = Color(0xFFFEF3C7).copy(alpha = 0.5f), shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFFDE68A))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text("4. UTHIBITISHO WA SERIKALI YA MTAA / MJUMBE WA SHINA", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFF92400E))
                                Text("Mkataba huu unatambuliwa na Serikali ya Mtaa wa eneo husika.", fontSize = 11.sp, color = Color(0xFF78350F))
                                Spacer(Modifier.height(4.dp))
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                                    Text("Saini ya Mwenye Nyumba: _________", fontSize = 11.sp, color = Color(0xFF1E293B))
                                    Text("Saini ya Mpangaji: _________", fontSize = 11.sp, color = Color(0xFF1E293B))
                                }
                                Text("Jina na Muhuri wa Mjumbe / Serikali ya Mtaa: ________________________", fontSize = 11.sp, color = Color(0xFF1E293B))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    // Dialog Actions
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showContractDialog = false },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Funga (Close)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }

                        Button(
                            onClick = {
                                // Close dialog and open print prompt
                                showContractDialog = false
                            },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                        ) {
                            Icon(Icons.Default.Download, null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Pakua Mkataba (PDF)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyHeroMediaGallery(
    imageUrls: List<String>,
    videoUrl: String?,
    hasVideo: Boolean,
    height: Dp,
    cornerRadius: Dp,
    onBack: () -> Unit,
    isSaved: Boolean,
    onSaveToggle: () -> Unit,
    onImageClick: (Int) -> Unit,
    isExpanded: Boolean = false
) {
    var activeTab by remember { mutableStateOf("PHOTOS") }
    val uriHandler = LocalUriHandler.current

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF0F172A))
    ) {
        if (activeTab == "PHOTOS" || !hasVideo || videoUrl.isNullOrBlank()) {
            PropertyPhotoCarousel(
                imageUrls = imageUrls,
                height = height,
                cornerRadius = cornerRadius,
                onImageClick = onImageClick,
                isExpanded = isExpanded
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFF0F172A)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(16.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .size(64.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable {
                                val resolvedUrl = ApiClient.resolveUrl(videoUrl)
                                if (!openVideoPlayerModal(resolvedUrl)) {
                                    uriHandler.openUri(resolvedUrl)
                                }
                            },
                        shape = CircleShape,
                        color = Color.White.copy(alpha = 0.25f),
                        border = BorderStroke(2.dp, Color.White)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.PlayArrow, "Play Video Walkthrough", tint = Color.White, modifier = Modifier.size(36.dp))
                        }
                    }

                    Spacer(Modifier.height(12.dp))

                    Text(
                        text = "Video Walkthrough",
                        color = Color.White,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Tap to play property video tour",
                        color = Color.White.copy(alpha = 0.75f),
                        fontSize = 12.sp
                    )
                }
            }
        }

        // Segmented Switcher Pill ("Photos (N)" | "Video Tour")
        if (hasVideo && !videoUrl.isNullOrBlank()) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                color = Color.Black.copy(alpha = 0.75f),
                shape = RoundedCornerShape(20.dp),
                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.2f))
            ) {
                Row(
                    modifier = Modifier.padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Surface(
                        modifier = Modifier
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { activeTab = "PHOTOS" },
                        color = if (activeTab == "PHOTOS") PrimaryColor else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.PhotoLibrary, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Photos (${imageUrls.size})",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Surface(
                        modifier = Modifier
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { activeTab = "VIDEO" },
                        color = if (activeTab == "VIDEO") Color(0xFFE11D48) else Color.Transparent,
                        shape = RoundedCornerShape(16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Videocam, null, tint = Color.White, modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = "Video Tour",
                                color = Color.White,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }

        // Top Navigation Overlays (Back & Save) for Compact Mode
        if (!isExpanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(14.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onBack() },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.5f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White, modifier = Modifier.size(20.dp))
                    }
                }

                Surface(
                    modifier = Modifier
                        .size(40.dp)
                        .pointerHoverIcon(PointerIcon.Hand)
                        .clickable { onSaveToggle() },
                    shape = CircleShape,
                    color = Color.Black.copy(alpha = 0.5f)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                            contentDescription = "Save",
                            tint = if (isSaved) Color(0xFFEC4899) else Color.White,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyPhotoCarousel(
    imageUrls: List<String>,
    height: Dp,
    cornerRadius: Dp,
    onImageClick: (Int) -> Unit,
    isExpanded: Boolean = false
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFFF1F5F9))
    ) {
        if (imageUrls.isNotEmpty()) {
            val lazyListState = rememberLazyListState()
            val scope = rememberCoroutineScope()
            val currentIndex = remember { derivedStateOf { lazyListState.firstVisibleItemIndex } }

            LazyRow(
                state = lazyListState,
                modifier = Modifier.fillMaxSize(),
                flingBehavior = rememberSnapFlingBehavior(lazyListState)
            ) {
                itemsIndexed(imageUrls) { index, imageUrl ->
                    Box(
                        modifier = Modifier
                            .fillParentMaxSize()
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable { onImageClick(index) }
                    ) {
                        KamelImage(
                            resource = { asyncPainterResource(imageUrl) },
                            contentDescription = "Property Photo",
                            modifier = Modifier.fillMaxSize(),
                            contentScale = ContentScale.Crop,
                            onLoading = {
                                Box(Modifier.fillMaxSize().background(Color(0xFFF1F5F9)), contentAlignment = Alignment.Center) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp, color = PrimaryColor)
                                }
                            },
                            onFailure = { err ->
                                println("PropertyDetails photo load failure for '$imageUrl': ${err.message}")
                                Box(Modifier.fillMaxSize().background(Color(0xFFF1F5F9)), contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.BrokenImage, null, tint = Color.LightGray, modifier = Modifier.size(40.dp))
                                }
                            }
                        )
                    }
                }
            }

            // Wide Screen Arrows
            if (isExpanded && imageUrls.size > 1) {
                if (currentIndex.value > 0) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 12.dp)
                            .size(36.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable {
                                scope.launch { lazyListState.animateScrollToItem(currentIndex.value - 1) }
                            },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowBack, "Previous", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }

                if (currentIndex.value < imageUrls.lastIndex) {
                    Surface(
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 12.dp)
                            .size(36.dp)
                            .pointerHoverIcon(PointerIcon.Hand)
                            .clickable {
                                scope.launch { lazyListState.animateScrollToItem(currentIndex.value + 1) }
                            },
                        shape = CircleShape,
                        color = Color.Black.copy(alpha = 0.5f)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.AutoMirrored.Filled.ArrowForward, "Next", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }

            // Photo Count Chip (Bottom-Right) & Dots
            Row(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (imageUrls.size in 2..8) {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        repeat(imageUrls.size) { idx ->
                            Box(
                                modifier = Modifier
                                    .size(if (idx == currentIndex.value) 8.dp else 6.dp)
                                    .clip(CircleShape)
                                    .background(if (idx == currentIndex.value) Color.White else Color.White.copy(alpha = 0.5f))
                            )
                        }
                    }
                }

                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(20.dp)
                ) {
                    Text(
                        text = "${currentIndex.value + 1} / ${imageUrls.size}",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.PhotoLibrary, null, tint = Color.LightGray, modifier = Modifier.size(48.dp))
                    Spacer(Modifier.height(8.dp))
                    Text("No photos uploaded", color = Color(0xFF64748B), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

@Composable
private fun PropertyHeaderDetails(
    room: Room,
    statusUpper: String,
    verificationStatus: String
) {
    Column {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Surface(color = PrimaryColor.copy(alpha = 0.08f), shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = room.propertyType?.uppercase() ?: "PROPERTY",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryColor
                )
            }

            StatusBadgeChip(statusUpper = statusUpper, verificationStatus = verificationStatus)
        }

        Spacer(Modifier.height(8.dp))

        Text(
            text = room.title ?: "Property",
            fontSize = 22.sp,
            fontWeight = FontWeight.Bold,
            color = Color(0xFF0F172A),
            lineHeight = 28.sp
        )

        val cleanLocation = formatLocationDisplay(room.address, room.latitude, room.longitude, room.neighbourhoodPlaces)

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Icon(Icons.Default.LocationOn, null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = cleanLocation, fontSize = 13.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StatusBadgeChip(statusUpper: String, verificationStatus: String) {
    val (statusBg, statusFg, statusText) = when {
        verificationStatus == "PENDING" -> Triple(Color(0xFFFEF3C7), Color(0xFFD97706), "Pending Verification")
        statusUpper == "RENTED" -> Triple(Color(0xFFFEF2F2), Color(0xFFDC2626), "Rented")
        else -> Triple(Color(0xFFDCFCE7), Color(0xFF16A34A), "Available")
    }

    Surface(color = statusBg, shape = RoundedCornerShape(6.dp)) {
        Text(
            text = statusText,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            color = statusFg
        )
    }
}

@Composable
private fun LandlordTransparencyBanner(room: Room) {
    if (room.isDirectByOwner) {
        Surface(
            color = Color(0xFFECFDF5),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.VerifiedUser, null, tint = Color(0xFF059669), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Text(
                    "Direct from Landlord • 0% Broker Fee (No Dalali)",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color(0xFF047857)
                )
            }
        }
    } else {
        Surface(
            color = Color(0xFFEFF6FF),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Handshake, null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column {
                    Text(
                        "Dalali Listing (${room.dalaliName ?: "Verified Agent"}) • Facilitation Fee: ${room.formattedFacilitationFee}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryColor
                    )
                    Text(
                        "Rent is paid 100% to landlord. Facilitation fee covers viewing and service.",
                        fontSize = 11.sp,
                        color = Color(0xFF1D4ED8)
                    )
                }
            }
        }
    }
}

@Composable
private fun PropertySpecsRow(room: Room) {
    val strings = LocalRoomifyStrings.current
    val areaSqm = room.area

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SmallFeature(Icons.Default.Bed, "${room.roomsCount}", strings.beds)
            SmallFeature(Icons.Default.Bathtub, "${room.bathroomsCount}", strings.baths)
            if (areaSqm > 0.0) {
                SmallFeature(Icons.Default.SquareFoot, "${areaSqm.roundToInt()} m²", strings.area)
            }
        }
    }
}

@Composable
private fun TenantActionButtons(
    room: Room,
    currentUser: User?,
    isBooked: Boolean,
    isSubscribedToAlert: Boolean,
    isSubscribingToAlert: Boolean,
    subscriptionAlertMsg: String?,
    onSubscribeToAlert: () -> Unit,
    onBookNow: (Room) -> Unit,
    onMessageOwner: (Room) -> Unit,
    onCallOwner: (Room) -> Unit,
    onLoginRequired: () -> Unit
) {
    val uriHandler = LocalUriHandler.current

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        if (isBooked) {
            // Disabled booking button indicating room is already booked/rented
            Button(
                onClick = {},
                enabled = false,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(
                    disabledContainerColor = Color(0xFFE2E8F0),
                    disabledContentColor = Color(0xFF64748B)
                )
            ) {
                Icon(Icons.Default.Lock, null, modifier = Modifier.size(18.dp), tint = Color(0xFF64748B))
                Spacer(Modifier.width(8.dp))
                Text("Already Booked / Rented (Imepangishwa)", fontWeight = FontWeight.Bold, fontSize = 13.sp)
            }

            // Notification / Alert button for waiting prospective tenants
            if (isSubscribedToAlert) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NotificationsActive, null, tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                "✓ Utaarifiwa Chumba Kikiwa Wazi",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF065F46)
                            )
                            Text(
                                "Mwenye nyumba amearifiwa kwamba unakisubiri chumba hiki.",
                                fontSize = 11.sp,
                                color = Color(0xFF047857),
                                lineHeight = 15.sp
                            )
                        }
                    }
                }
            } else {
                Button(
                    onClick = onSubscribeToAlert,
                    enabled = !isSubscribingToAlert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF59E0B))
                ) {
                    if (isSubscribingToAlert) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Inatuma taarifa kwa mwenye nyumba...", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    } else {
                        Icon(Icons.Default.NotificationsActive, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("🔔 Nijulishe Kikiwa Wazi (Notify When Open)", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color.White)
                    }
                }
            }

            if (subscriptionAlertMsg != null) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(8.dp),
                    color = Color(0xFFFEF3C7),
                    border = BorderStroke(1.dp, Color(0xFFF59E0B).copy(alpha = 0.4f))
                ) {
                    Text(
                        text = subscriptionAlertMsg,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                        fontSize = 12.sp,
                        color = Color(0xFF92400E)
                    )
                }
            }
        } else {
            Button(
                onClick = {
                    if (currentUser == null) onLoginRequired()
                    else onBookNow(room)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
            ) {
                Icon(Icons.Default.EventAvailable, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Book / Request Viewing", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        // WhatsApp Direct Chat Button (High-converting for Tanzania market)
        val rawPhone = room.contactPhone ?: "255712000000"
        val cleanPhone = rawPhone.replace(Regex("[^0-9]"), "").let {
            if (it.startsWith("0")) "255" + it.substring(1) else it
        }
        val waMessage = "Habari, nimeona nyumba yako ya '${room.title ?: "chumba"}' yenye kodi ${room.formattedPrice} kupitia Roomify App. Ningependa kufanya ukaguzi (viewing)."
        val waUrl = "https://wa.me/$cleanPhone?text=${jsEncodeUri(waMessage)}"

        Button(
            onClick = {
                try {
                    uriHandler.openUri(waUrl)
                } catch (e: Exception) {
                    println("WhatsApp launch error: ${e.message}")
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Chat,
                    contentDescription = "WhatsApp",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(Modifier.width(8.dp))
                Text("Chat on WhatsApp", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color.White)
                Spacer(Modifier.width(6.dp))
                Text("(Direct to Landlord/Dalali)", fontSize = 11.sp, color = Color.White.copy(alpha = 0.9f))
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    if (currentUser == null) onLoginRequired()
                    else onMessageOwner(room)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFCBD5E1))
            ) {
                Icon(Icons.AutoMirrored.Filled.Message, null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("In-App Chat", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
            }

            OutlinedButton(
                onClick = {
                    if (currentUser == null) onLoginRequired()
                    else onCallOwner(room)
                },
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = SuccessColor)
            ) {
                Icon(Icons.Default.Call, null, tint = SuccessColor, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Call Host", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = SuccessColor)
            }
        }
    }
}

@Composable
private fun OwnerManagementGrid(
    room: Room,
    onEditProperty: (Room) -> Unit,
    onDeleteProperty: (Room) -> Unit
) {
    var showDeleteDialog by remember { mutableStateOf(false) }

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OwnerActionItem(Icons.Default.Edit, "Edit Info", Modifier.weight(1f)) { onEditProperty(room) }
            OwnerActionItem(Icons.Default.PhotoLibrary, "Manage Photos", Modifier.weight(1f)) { onEditProperty(room) }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OwnerActionItem(Icons.Default.PlayCircle, "Update Video", Modifier.weight(1f)) { onEditProperty(room) }
            OwnerActionItem(Icons.Default.Description, "Update Contract", Modifier.weight(1f)) { onEditProperty(room) }
        }

        Spacer(Modifier.height(4.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable { showDeleteDialog = true },
            shape = RoundedCornerShape(10.dp),
            color = Color(0xFFFEF2F2),
            border = BorderStroke(1.dp, Color(0xFFFECACA))
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Icon(Icons.Default.Delete, null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Delete Property", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFFDC2626))
            }
        }
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Property?") },
            text = { Text("This action is permanent and cannot be undone. Are you sure?") },
            confirmButton = {
                TextButton(onClick = { onDeleteProperty(room); showDeleteDialog = false }) {
                    Text("DELETE", color = Color.Red, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) {
                    Text("CANCEL")
                }
            }
        )
    }
}

@Composable
private fun ReviewsSection(
    room: Room,
    reviews: List<Review>,
    currentUser: User?,
    strings: org.com.i18n.RoomifyStrings,
    onLoginRequired: () -> Unit,
    onWriteReviewClick: () -> Unit
) {
    val avgRating = if (reviews.isNotEmpty()) reviews.map { it.rating }.average() else 0.0
    val formattedAvg = if (reviews.isNotEmpty()) ((avgRating * 10).roundToInt() / 10.0).toString() else "New"

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            SectionTitleDetails("Reviews & Ratings (${reviews.size})")
            OutlinedButton(
                onClick = {
                    if (currentUser == null) onLoginRequired()
                    else onWriteReviewClick()
                },
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                border = BorderStroke(1.dp, PrimaryColor)
            ) {
                Icon(Icons.Default.RateReview, null, modifier = Modifier.size(16.dp), tint = PrimaryColor)
                Spacer(Modifier.width(6.dp))
                Text(strings.writeAReview, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
            }
        }

        Surface(
            shape = RoundedCornerShape(16.dp),
            color = PrimaryColor.copy(alpha = 0.04f),
            border = BorderStroke(1.dp, PrimaryColor.copy(alpha = 0.1f)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(16.dp).fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = formattedAvg,
                    fontSize = 28.sp,
                    fontWeight = FontWeight.Black,
                    color = PrimaryColor
                )
                Spacer(Modifier.width(14.dp))
                Column {
                    Row {
                        val ratingInt = avgRating.toInt().coerceIn(0, 5)
                        repeat(5) { index ->
                            Icon(
                                imageVector = if (index < ratingInt) Icons.Default.Star else Icons.Default.StarBorder,
                                contentDescription = null,
                                tint = Color(0xFFFFB300),
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (reviews.isNotEmpty()) "Based on ${reviews.size} tenant reviews" else "No ratings yet",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }
            }
        }

        if (reviews.isNotEmpty()) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                reviews.take(5).forEach { review ->
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(Modifier.padding(12.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = review.userName.ifEmpty { "Verified Tenant" },
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 13.sp,
                                    color = Color(0xFF0F172A)
                                )
                                Row {
                                    repeat(review.rating.coerceIn(1, 5)) {
                                        Icon(Icons.Default.Star, null, tint = Color(0xFFFFB300), modifier = Modifier.size(14.dp))
                                    }
                                }
                            }
                            if (review.comment.isNotBlank()) {
                                Spacer(Modifier.height(6.dp))
                                Text(review.comment, fontSize = 13.sp, color = Color(0xFF475569))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FullscreenImageViewerModal(
    imageUrls: List<String>,
    initialIndex: Int,
    onDismiss: () -> Unit
) {
    var currentIndex by remember { mutableStateOf(initialIndex.coerceIn(0, imageUrls.lastIndex)) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black),
            contentAlignment = Alignment.Center
        ) {
            // Main Photo
            KamelImage(
                resource = { asyncPainterResource(imageUrls[currentIndex]) },
                contentDescription = "Fullscreen Photo",
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )

            // Header Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(20.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "${currentIndex + 1} / ${imageUrls.size}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp
                )

                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier
                        .size(36.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(Icons.Rounded.Close, "Close", tint = Color.White, modifier = Modifier.size(20.dp))
                }
            }

            // Left / Right Navigation Arrows
            if (imageUrls.size > 1) {
                if (currentIndex > 0) {
                    IconButton(
                        onClick = { currentIndex -= 1 },
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 16.dp)
                            .size(44.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Previous", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }

                if (currentIndex < imageUrls.lastIndex) {
                    IconButton(
                        onClick = { currentIndex += 1 },
                        modifier = Modifier
                            .align(Alignment.CenterEnd)
                            .padding(end = 16.dp)
                            .size(44.dp)
                            .background(Color.Black.copy(alpha = 0.5f), CircleShape)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.ArrowForward, "Next", tint = Color.White, modifier = Modifier.size(24.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun DocumentCard(title: String, subtitle: String, onClick: () -> Unit, onDownload: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth().clickable { onClick() },
        shape = RoundedCornerShape(12.dp),
        color = Color(0xFFF8F9FA),
        border = BorderStroke(1.dp, Color(0xFFEEEEEE))
    ) {
        Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Description, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(title, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                Text(subtitle, fontSize = 11.sp, color = Color.Gray)
            }
            IconButton(onClick = onDownload) {
                Icon(Icons.Default.FileDownload, null, tint = PrimaryColor)
            }
        }
    }
}

@Composable
private fun RelatedPropertyCard(room: Room, onClick: () -> Unit) {
    Card(
        onClick = onClick,
        modifier = Modifier.width(200.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column {
            KamelImage(
                resource = { asyncPainterResource(room.firstImageUrl ?: "") },
                contentDescription = null,
                modifier = Modifier.fillMaxWidth().height(110.dp),
                contentScale = ContentScale.Crop
            )
            Column(Modifier.padding(10.dp)) {
                Text(room.title ?: "Property", fontSize = 13.sp, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(room.formattedPrice, fontSize = 14.sp, color = PrimaryColor, fontWeight = FontWeight.Black)
            }
        }
    }
}

@Composable
private fun OwnerActionItem(icon: ImageVector, title: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Surface(
        modifier = modifier.height(44.dp).clickable { onClick() },
        shape = RoundedCornerShape(10.dp),
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(Modifier.padding(horizontal = 10.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.Center) {
            Icon(icon, null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
        }
    }
}

@Composable
private fun SmallFeature(icon: ImageVector, valText: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(icon, null, tint = PrimaryColor, modifier = Modifier.size(18.dp))
        Spacer(Modifier.height(4.dp))
        Text(valText, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
        Text(label, fontSize = 10.sp, color = Color(0xFF64748B))
    }
}

@Composable
private fun SectionTitleDetails(text: String) {
    Text(
        text = text,
        fontSize = 16.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF0F172A),
        modifier = Modifier.padding(vertical = 4.dp)
    )
}

@Composable
private fun NeighborhoodInsights(room: Room? = null) {
    val infiniteTransition = rememberInfiniteTransition(label = "badgePulse")
    val badgeScale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.05f,
        animationSpec = infiniteRepeatable(
            animation = tween(900, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "scale"
    )

    val badgeGlow by infiniteTransition.animateFloat(
        initialValue = 0.2f,
        targetValue = 0.7f,
        animationSpec = infiniteRepeatable(
            animation = tween(1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "glow"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(6.dp, RoundedCornerShape(20.dp)),
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.5.dp, Color(0xFFC7D2FE).copy(alpha = 0.6f))
    ) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(Color(0xFF059669), CircleShape)
                    )
                    Text(
                        "NEIGHBORHOOD & LIVING INSIGHTS",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF1E293B),
                        letterSpacing = 0.8.sp
                    )
                }

                // Highly attractive animated verified badge with pulsing glow & scale
                Surface(
                    modifier = Modifier.graphicsLayer {
                        scaleX = badgeScale
                        scaleY = badgeScale
                    },
                    color = Color(0xFFECFDF5),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.2.dp, Color(0xFF10B981).copy(alpha = badgeGlow + 0.3f)),
                    shadowElevation = 4.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            Icons.Default.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF059669),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            "Verified by Roomify Agent",
                            color = Color(0xFF047857),
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.ExtraBold,
                            letterSpacing = 0.3.sp
                        )
                    }
                }
            }

            // Key Local Living Details with animated interactive insight cards
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        InsightCard(
                            icon = Icons.Default.WaterDrop,
                            title = "Maji (DAWASA)",
                            subtitle = "Water tank & 24/7 Flow",
                            color = Color(0xFF0284C7),
                            gradient = listOf(Color(0xFFE0F2FE), Color(0xFFBAE6FD))
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        InsightCard(
                            icon = Icons.Default.ElectricBolt,
                            title = "Umeme (LUKU)",
                            subtitle = "Independent Private Meter",
                            color = Color(0xFFD97706),
                            gradient = listOf(Color(0xFFFEF3C7), Color(0xFFFDE68A))
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        InsightCard(
                            icon = Icons.Default.DirectionsBus,
                            title = "Usafiri & Mwendokasi",
                            subtitle = "4 min walk to main road / DART",
                            color = Color(0xFF0D9488),
                            gradient = listOf(Color(0xFFCCFBF1), Color(0xFF99F6E4))
                        )
                    }
                    Box(modifier = Modifier.weight(1f)) {
                        InsightCard(
                            icon = Icons.Default.Shield,
                            title = "Mvua & Mafuriko",
                            subtitle = "Flood-Free Elevated Area",
                            color = Color(0xFF059669),
                            gradient = listOf(Color(0xFFD1FAE5), Color(0xFFA7F3D0))
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun InsightCard(icon: ImageVector, title: String, subtitle: String, color: Color, gradient: List<Color>) {
    var isPressed by remember { mutableStateOf(false) }
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.96f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessLow),
        label = "cardScale"
    )

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = scale
                scaleY = scale
            }
            .clickable(
                indication = null,
                interactionSource = remember { MutableInteractionSource() }
            ) { isPressed = !isPressed },
        shape = RoundedCornerShape(14.dp),
        color = Color.White,
        border = BorderStroke(1.dp, color.copy(alpha = 0.25f)),
        shadowElevation = 2.dp
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(
                        brush = Brush.linearGradient(gradient),
                        shape = CircleShape
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, null, tint = color, modifier = Modifier.size(18.dp))
            }
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))
                Spacer(Modifier.height(1.dp))
                Text(subtitle, fontSize = 10.sp, color = Color(0xFF64748B), lineHeight = 13.sp)
            }
        }
    }
}

@Composable
private fun BuildingInventoryList(
    currentRoomId: Long,
    buildingTitle: String = "Building Rooms",
    units: List<Room>,
    isOwnerView: Boolean = false,
    onViewUnit: (Room) -> Unit,
    onBookUnit: (Room) -> Unit = {}
) {
    var selectedFloor by remember { mutableStateOf<Int?>(null) }
    var showAvailableOnly by remember { mutableStateOf(false) }

    val floors = remember(units) {
        units.mapNotNull { it.floorNumber }.distinct().sorted()
    }
    val availableCount = remember(units) {
        units.count { unit ->
            val st = unit.status.uppercase().trim()
            unit.isAvailable && st != "RENTED" && st != "BOOKED" && st != "OCCUPIED"
        }
    }
    val filteredUnits = remember(units, selectedFloor, showAvailableOnly) {
        units.filter { unit ->
            val floorMatch = selectedFloor == null || unit.floorNumber == selectedFloor
            val st = unit.status.uppercase().trim()
            val isUnitAvailable = unit.isAvailable && st != "RENTED" && st != "BOOKED" && st != "OCCUPIED"
            val availMatch = !showAvailableOnly || isUnitAvailable
            floorMatch && availMatch
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color.White,
        border = BorderStroke(1.5.dp, PrimaryColor.copy(alpha = 0.22f)),
        shadowElevation = 3.dp
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Header + Summary Counts
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Apartment,
                            contentDescription = null,
                            tint = PrimaryColor,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            "All Rooms in $buildingTitle",
                            fontSize = 15.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = Color(0xFF0F172A)
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        "Choose any available room below to inspect or book independently",
                        fontSize = 11.sp,
                        color = Color(0xFF64748B)
                    )
                }
                Surface(
                    color = Color(0xFFECFDF5),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFA7F3D0))
                ) {
                    Text(
                        "$availableCount / ${units.size} Available",
                        color = Color(0xFF065F46),
                        fontSize = 11.sp,
                        fontWeight = FontWeight.ExtraBold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                    )
                }
            }

            // Floor & Availability Filters
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChip(
                        selected = selectedFloor == null,
                        onClick = { selectedFloor = null },
                        label = { Text("All Floors (${units.size})", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }
                items(floors) { floor ->
                    val floorCount = units.count { it.floorNumber == floor }
                    FilterChip(
                        selected = selectedFloor == floor,
                        onClick = { selectedFloor = if (selectedFloor == floor) null else floor },
                        label = { Text("Floor $floor ($floorCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }
                item {
                    FilterChip(
                        selected = showAvailableOnly,
                        onClick = { showAvailableOnly = !showAvailableOnly },
                        label = { Text("Available Only ($availableCount)", fontSize = 11.sp, fontWeight = FontWeight.Bold) }
                    )
                }
            }

            // Every Room in the Building with Independent Book Button
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                filteredUnits.forEach { unit ->
                    val isCurrent = unit.id != null && unit.id == currentRoomId
                    val unitStatusUpper = unit.status.uppercase().trim()
                    val isUnitAvailable = unit.isAvailable &&
                        unitStatusUpper != "RENTED" &&
                        unitStatusUpper != "BOOKED" &&
                        unitStatusUpper != "OCCUPIED"
                    val unitLabel = when {
                        !unit.unitNumber.isNullOrBlank() -> "Room ${unit.unitNumber}"
                        !unit.title.isNullOrBlank() -> unit.title
                        else -> "Room #${unit.id ?: ""}"
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onViewUnit(unit) },
                        shape = RoundedCornerShape(14.dp),
                        color = if (isCurrent) PrimaryColor.copy(alpha = 0.06f) else Color(0xFFF8FAFC),
                        border = BorderStroke(
                            width = if (isCurrent) 1.5.dp else 1.dp,
                            color = if (isCurrent) PrimaryColor else Color(0xFFE2E8F0)
                        )
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Text(
                                        unitLabel,
                                        fontWeight = FontWeight.ExtraBold,
                                        fontSize = 14.sp,
                                        color = Color(0xFF0F172A)
                                    )
                                    if (unit.floorNumber != null) {
                                        Surface(
                                            color = Color(0xFFE0E7FF),
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "Floor ${unit.floorNumber}",
                                                fontSize = 10.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = PrimaryColor,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                    Surface(
                                        color = if (isUnitAvailable) Color(0xFFDCFCE7) else Color(0xFFFEE2E2),
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            if (isUnitAvailable) "AVAILABLE" else "BOOKED",
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isUnitAvailable) Color(0xFF166534) else Color(0xFF991B1B),
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                    if (isCurrent) {
                                        Surface(
                                            color = PrimaryColor,
                                            shape = RoundedCornerShape(6.dp)
                                        ) {
                                            Text(
                                                "VIEWING",
                                                fontSize = 9.sp,
                                                fontWeight = FontWeight.Bold,
                                                color = Color.White,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                            )
                                        }
                                    }
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    buildString {
                                        append(unit.effectiveCategory)
                                        if (unit.roomsCount > 0) append(" • ${unit.roomsCount} Bed")
                                        if (unit.bathroomsCount > 0) append(" • ${unit.bathroomsCount} Bath")
                                    },
                                    fontSize = 11.sp,
                                    color = Color(0xFF64748B),
                                    fontWeight = FontWeight.Medium
                                )
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    "${unit.formattedPrice} / month",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    color = PrimaryColor
                                )
                            }

                            Spacer(Modifier.width(10.dp))

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                if (!isCurrent) {
                                    OutlinedButton(
                                        onClick = { onViewUnit(unit) },
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text("Inspect", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryColor)
                                    }
                                }
                                if (!isOwnerView) {
                                    Button(
                                        onClick = { onBookUnit(unit) },
                                        enabled = isUnitAvailable,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = SuccessColor,
                                            disabledContainerColor = Color(0xFFE2E8F0)
                                        ),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Text(
                                            if (isUnitAvailable) "Book Room" else "Booked",
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = if (isUnitAvailable) Color.White else Color(0xFF64748B)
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

@Composable
private fun ComplexOverviewCard(property: Property) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFF0F172A),
        border = BorderStroke(1.5.dp, Color(0xFF38BDF8)),
        shadowElevation = 4.dp
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
                modifier = Modifier.fillMaxWidth()
            ) {
                Surface(
                    color = Color(0xFF1E293B),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFF38BDF8).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(Icons.Default.CorporateFare, null, tint = Color(0xFF38BDF8), modifier = Modifier.size(14.dp))
                        Text("RESIDENTIAL COMPLEX", color = Color(0xFF38BDF8), fontSize = 10.sp, fontWeight = FontWeight.Black, letterSpacing = 0.5.sp)
                    }
                }
                Surface(
                    color = Color(0xFF065F46),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(0.8.dp, Color(0xFF34D399))
                ) {
                    Text("MULTI-UNIT HUB", color = Color(0xFFA7F3D0), fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp))
                }
            }
            Text(property.title ?: "Complex Overview", fontWeight = FontWeight.ExtraBold, fontSize = 16.sp, color = Color.White)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Default.LocationOn, null, tint = Color(0xFF94A3B8), modifier = Modifier.size(13.dp))
                Spacer(Modifier.width(4.dp))
                Text(property.address ?: "", fontSize = 12.sp, color = Color(0xFF94A3B8))
            }
        }
    }
}

private fun formatLocationDisplay(
    rawLocation: String?,
    lat: Double? = null,
    lng: Double? = null,
    neighbourhoodPlaces: List<String> = emptyList()
): String {
    return PlaceSuggestionEngine.resolvePlaceName(
        address = rawLocation,
        lat = lat ?: 0.0,
        lng = lng ?: 0.0,
        neighbourhoodPlaces = neighbourhoodPlaces
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(mainAxisSpacing: Dp, crossAxisSpacing: Dp, content: @Composable () -> Unit) {
    androidx.compose.foundation.layout.FlowRow(
        horizontalArrangement = Arrangement.spacedBy(mainAxisSpacing),
        verticalArrangement = Arrangement.spacedBy(crossAxisSpacing)
    ) { content() }
}

fun jsEncodeUri(str: String): String {
    return str.replace(" ", "%20")
        .replace("\n", "%0A")
        .replace("'", "%27")
        .replace("\"", "%22")
        .replace("&", "%26")
}
