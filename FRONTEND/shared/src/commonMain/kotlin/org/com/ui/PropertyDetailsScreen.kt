package org.com.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.Message
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import org.com.i18n.LocalRoomifyStrings
import org.com.i18n.RoomifyStrings
import org.com.model.Property
import org.com.model.Review
import org.com.model.Room
import org.com.model.User
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.network.safeApiCatching
import org.com.ui.components.AIRoomArrangerDialog
import org.com.util.*
import org.com.ui.components.AmenityPill
import org.com.ui.components.SpacePlannerDialog
import org.com.util.formatDate
import kotlin.math.roundToInt

private val PrimaryColor = Color(0xFF1A237E)
private val PrimaryLight = Color(0xFF3F51B5)
private val SuccessColor = Color(0xFF2E7D32)

private fun isRoomInProcess(room: Room): Boolean {
    val statusUpper = room.status.uppercase().trim()
    return statusUpper == "PENDING" ||
        statusUpper == "IN_PROCESS" ||
        statusUpper == "IN PROCESS" ||
        statusUpper == "PROCESSING" ||
        statusUpper == "PROCESSED" ||
        statusUpper == "RESERVED"
}

private fun isRoomBooked(room: Room): Boolean {
    val statusUpper = room.status.uppercase().trim()
    return !room.isAvailable ||
        isRoomInProcess(room) ||
        statusUpper == "RENTED" ||
        statusUpper == "BOOKED" ||
        statusUpper == "OCCUPIED"
}

private fun getRoomStatusDisplay(room: Room): Triple<String, Color, Color> {
    val statusUpper = room.status.uppercase().trim()
    return when {
        isRoomInProcess(room) -> Triple("In Process", Color(0xFFFACC15), Color(0xFF422006))
        !room.isAvailable || statusUpper == "RENTED" -> Triple("Rented", Color(0xFFDC2626), Color.White)
        statusUpper == "BOOKED" -> Triple("Booked", Color(0xFFDC2626), Color.White)
        statusUpper == "OCCUPIED" -> Triple("Occupied", Color(0xFFDC2626), Color.White)
        else -> Triple("Available", Color(0xFF16A34A), Color.White)
    }
}

@Composable
fun PropertyDetailsScreen(
    room: Room,
    currentUser: User? = null,
    otherProperties: List<Room> = emptyList(),
    onBack: () -> Unit,
    onBookNow: (Room) -> Unit,
    onRequestViewing: (Room) -> Unit = {},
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
    onLoginRequired: () -> Unit = {},
    onNavigateToFurnitureHub: ((String) -> Unit)? = null
) {
    val strings = LocalRoomifyStrings.current
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()
    var isSaved by remember { mutableStateOf(false) }
    val scrollState = rememberScrollState()

    var selectedImageIndex by remember { mutableStateOf<Int?>(null) }
    var previewAsTenant by remember { mutableStateOf(false) }

    var hydratedRoom by remember(room) { mutableStateOf(room) }
    var parentProperty by remember { mutableStateOf<Property?>(null) }
    var otherUnitsInComplex by remember { mutableStateOf<List<Room>>(emptyList()) }

    var reviews by remember { mutableStateOf<List<Review>>(emptyList()) }
    var showWriteReviewDialog by remember { mutableStateOf(false) }
    var showContractDialog by remember { mutableStateOf(false) }
    var routeErrorMessage by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(room.id) {
        val rid = room.id ?: return@LaunchedEffect
        val fresh = safeApiCatching({ null }) { RoomifyApi.getRoomById(rid) }
        if (fresh != null) {
            val mergedImages = (fresh.images + hydratedRoom.images)
                .map { it.trim() }
                .filter { it.isNotBlank() }
                .distinct()
            hydratedRoom = fresh.copy(images = mergedImages)
        }
    }

    LaunchedEffect(room.id) {
        try {
            val res = RoomifyApi.getRoomReviews(room.id ?: 0L)
            if (res.success && res.data != null) {
                reviews = res.data!!
            }
        } catch (e: CancellationException) {
            throw e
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
            } catch (e: CancellationException) {
                throw e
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
            } catch (e: CancellationException) {
                throw e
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
                        subscriptionAlertMsg = "Ombi limetumwa kikamilifu! Utapokea taarifa punde chumba hiki kikiwa wazi."
                    } else {
                        subscriptionAlertMsg = res.message ?: "Haikufanikiwa kujiunga na taarifa"
                    }
                } catch (e: CancellationException) {
                    throw e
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
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                println("PropertyDetails: Error loading complex info: ${e.message}")
            }
        }
    }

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
        sortBulkyBuildingRooms(
            (otherUnitsInComplex + localSiblings + listOf(room))
                .distinctBy { it.id ?: "${it.floorNumber}_${it.unitNumber}_${it.title}" }
        )
    }
    val isBulkyBuilding = allBuildingUnits.size > 1 || room.propertyId != null

    val isMyProperty = currentUser?.id == room.postedBy
    val isOwnerView = isMyProperty && !previewAsTenant
    val statusUpper = (room.status ?: "AVAILABLE").uppercase().trim()
    val verificationStatus = (room.verificationStatus ?: "").uppercase().trim()
    val isBooked = isRoomBooked(room)

    val onViewSimilarUnits: () -> Unit = {
        val target = allBuildingUnits.firstOrNull { it.id != room.id && !isRoomBooked(it) }
            ?: otherProperties.firstOrNull { it.id != room.id && !isRoomBooked(it) }
        if (target != null) {
            onViewProperty(target)
        } else {
            scope.launch {
                scrollState.animateScrollTo(scrollState.maxValue)
            }
        }
    }

    val triggerInAppRoute: () -> Unit = {
        routeErrorMessage = null
        if (room.latitude != 0.0 && room.longitude != 0.0 && !room.latitude.isNaN() && !room.longitude.isNaN()) {
            uriHandler.openUri("https://www.google.com/maps/dir/?api=1&destination=${room.latitude},${room.longitude}")
        } else {
            routeErrorMessage = "Property location coordinates are unavailable for navigation."
        }
    }

    val effectiveImageUrls = remember(hydratedRoom, parentProperty, otherUnitsInComplex, otherProperties) {
        val directAndParent = buildList {
            addAll(hydratedRoom.fullImageUrls)
            parentProperty?.images?.forEach { add(ApiClient.resolveUrl(it)) }
        }.map { it.trim() }.filter { it.isNotBlank() }.distinct()

        if (directAndParent.isNotEmpty()) {
            directAndParent
        } else {
            buildList {
                otherUnitsInComplex.forEach { addAll(it.fullImageUrls) }
                if (hydratedRoom.propertyId != null) {
                    otherProperties.filter { it.propertyId == hydratedRoom.propertyId }
                        .forEach { addAll(it.fullImageUrls) }
                }
            }.map { it.trim() }.filter { it.isNotBlank() }.distinct()
        }
    }
    val imageUrls = effectiveImageUrls

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(listOf(PrimaryColor, PrimaryLight))),
        contentAlignment = Alignment.Center
    ) {
        val width = maxWidth
        val isExpanded = width >= 840.dp
        val isMedium = width in 600.dp..839.dp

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
                    // Top Navigation Header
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
                                            } catch (e: CancellationException) {
                                                throw e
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
                        // Left Column: Property Overview, Specs & Info Flow
                        Column(
                            modifier = Modifier
                                .weight(0.56f)
                                .verticalScroll(scrollState),
                            verticalArrangement = Arrangement.spacedBy(20.dp)
                        ) {
                            // 1. Property Media / Gallery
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
                                            } catch (e: CancellationException) {
                                                throw e
                                            } catch (e: Exception) {
                                                println("Favorite error: ${e.message}")
                                            }
                                        }
                                    }
                                },
                                onImageClick = { index -> selectedImageIndex = index },
                                isExpanded = true
                            )

                            // 2. Property Title & Location
                            PropertyHeaderDetails(
                                room = room,
                                statusUpper = statusUpper,
                                verificationStatus = verificationStatus
                            )

                            // 3. Rent Amount & Rental Terms
                            RentAndAvailabilityCard(room = room)

                            // 4. Key Features & Amenities
                            PropertySpecsCard(room = room, strings = strings)

                            // Contextual Furniture Hub Callout Card for Unfurnished Rooms
                            if (room.isUnfurnished() && onNavigateToFurnitureHub != null) {
                                UnfurnishedFurnitureCalloutCard(
                                    mtaa = room.resolvedMtaa(),
                                    strings = strings,
                                    onOpenFurnitureHub = { onNavigateToFurnitureHub.invoke(room.resolvedMtaa()) }
                                )
                            }

                            // 5. Description
                            PropertyDescriptionCard(description = room.description, strings = strings)

                            // Bulky Building Directory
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
                                    currentUser = currentUser,
                                    onLoginRequired = onLoginRequired,
                                    onViewUnit = { onViewProperty(it) },
                                    onRequestViewingUnit = { targetUnit ->
                                        if (currentUser == null) onLoginRequired()
                                        else onRequestViewing(targetUnit)
                                    },
                                    onBookUnit = { targetUnit ->
                                        if (currentUser == null) onLoginRequired()
                                        else onBookNow(targetUnit)
                                    }
                                )
                            }

                            // Location & Accessibility
                            LocationAndAccessibilitySection(
                                room = room,
                                routeErrorMessage = routeErrorMessage,
                                onShowRoute = triggerInAppRoute
                            )

                            // Reviews & Ratings
                            ReviewsSection(
                                room = room,
                                reviews = reviews,
                                currentUser = currentUser,
                                strings = strings,
                                onLoginRequired = onLoginRequired,
                                onWriteReviewClick = { showWriteReviewDialog = true }
                            )
                        }

                        // Right Column: Actions Panel & Host Verification Card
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
                                    if (isOwnerView) {
                                        Text("LISTING MANAGEMENT", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.8.sp)
                                        Spacer(Modifier.height(10.dp))
                                        OwnerManagementGrid(
                                            room = room,
                                            onEditProperty = onEditProperty,
                                            onDeleteProperty = onDeleteProperty
                                        )
                                    } else {
                                        Text("PROPERTY ACTIONS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.8.sp)
                                        Spacer(Modifier.height(10.dp))
                                        TenantActionButtons(
                                            room = room,
                                            currentUser = currentUser,
                                            isBooked = isBooked,
                                            isSubscribedToAlert = isSubscribedToAlert,
                                            isSubscribingToAlert = isSubscribingToAlert,
                                            subscriptionAlertMsg = subscriptionAlertMsg,
                                            onSubscribeToAlert = onSubscribeToAlert,
                                            onViewSimilarUnits = onViewSimilarUnits,
                                            onRequestViewing = onRequestViewing,
                                            onBookNow = onBookNow,
                                            onMessageOwner = onMessageOwner,
                                            onCallOwner = onCallOwner,
                                            onAIRoomArranger = onAIRoomArranger,
                                            onOpenContract = { showContractDialog = true },
                                            onLoginRequired = onLoginRequired
                                        )
                                    }
                                }
                            }

                            // 7. Clean Host Identity & Verification Card
                            if (!isOwnerView) {
                                LandlordInfoCard(room = room)
                            }
                        }
                    }
                }
            }
        } else {
            // Compact (<840dp) Mobile Layout
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = Color.White
            ) {
                Box(modifier = Modifier.fillMaxSize()) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(scrollState)
                            .padding(bottom = 80.dp)
                    ) {
                        // 1. Property Media / Gallery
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
                                        } catch (e: CancellationException) {
                                            throw e
                                        } catch (e: Exception) {
                                            println("Favorite error: ${e.message}")
                                        }
                                    }
                                }
                            },
                            onImageClick = { index -> selectedImageIndex = index },
                            isExpanded = false
                        )

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            // 2. Title & Location
                            PropertyHeaderDetails(
                                room = room,
                                statusUpper = statusUpper,
                                verificationStatus = verificationStatus
                            )

                            // 3. Rent & Terms
                            RentAndAvailabilityCard(room = room)

                            // 4. Specs & Amenities
                            PropertySpecsCard(room = room, strings = strings)

                            // Contextual Furniture Hub Callout Card for Unfurnished Rooms
                            if (room.isUnfurnished() && onNavigateToFurnitureHub != null) {
                                UnfurnishedFurnitureCalloutCard(
                                    mtaa = room.resolvedMtaa(),
                                    strings = strings,
                                    onOpenFurnitureHub = { onNavigateToFurnitureHub.invoke(room.resolvedMtaa()) }
                                )
                            }

                            // 5. Description
                            PropertyDescriptionCard(description = room.description, strings = strings)

                            // 6. Clean Host Card
                            if (!isOwnerView) {
                                LandlordInfoCard(room = room)
                            }

                            // 7. Compact Actions & Tools
                            if (isOwnerView) {
                                SectionTitleDetails("Listing Management")
                                OwnerManagementGrid(
                                    room = room,
                                    onEditProperty = onEditProperty,
                                    onDeleteProperty = onDeleteProperty
                                )
                            } else {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    shadowElevation = 2.dp
                                ) {
                                    Column(modifier = Modifier.padding(16.dp)) {
                                        TenantActionButtons(
                                            room = room,
                                            currentUser = currentUser,
                                            isBooked = isBooked,
                                            isSubscribedToAlert = isSubscribedToAlert,
                                            isSubscribingToAlert = isSubscribingToAlert,
                                            subscriptionAlertMsg = subscriptionAlertMsg,
                                            onSubscribeToAlert = onSubscribeToAlert,
                                            onViewSimilarUnits = onViewSimilarUnits,
                                            onRequestViewing = onRequestViewing,
                                            onBookNow = onBookNow,
                                            onMessageOwner = onMessageOwner,
                                            onCallOwner = onCallOwner,
                                            onAIRoomArranger = onAIRoomArranger,
                                            onOpenContract = { showContractDialog = true },
                                            onLoginRequired = onLoginRequired
                                        )
                                    }
                                }
                            }

                            LocationAndAccessibilitySection(
                                room = room,
                                routeErrorMessage = routeErrorMessage,
                                onShowRoute = triggerInAppRoute
                            )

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
                                    currentUser = currentUser,
                                    onLoginRequired = onLoginRequired,
                                    onViewUnit = { onViewProperty(it) },
                                    onRequestViewingUnit = { targetUnit ->
                                        if (currentUser == null) onLoginRequired()
                                        else onRequestViewing(targetUnit)
                                    },
                                    onBookUnit = { targetUnit ->
                                        if (currentUser == null) onLoginRequired()
                                        else onBookNow(targetUnit)
                                    }
                                )
                            }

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

                    // Sticky Bottom Bar for Mobile Actions (responsive for 360dp phones)
                    val isNarrowPhone = width < 420.dp
                    Surface(
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .fillMaxWidth(),
                        color = Color.White,
                        border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                        shadowElevation = 10.dp
                    ) {
                        if (isNarrowPhone && !isOwnerView) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("MONTHLY RENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                    Column(horizontalAlignment = Alignment.End) {
                                        Text(room.formattedPrice, fontSize = 16.sp, fontWeight = FontWeight.Black, color = PrimaryColor)
                                        ApproxCurrencyNote()
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (currentUser == null) onLoginRequired()
                                            else onRequestViewing(room)
                                        },
                                        modifier = Modifier.weight(1f).height(44.dp),
                                        shape = RoundedCornerShape(10.dp),
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                        border = BorderStroke(1.5.dp, PrimaryColor)
                                    ) {
                                        Text("Viewing", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    }

                                    if (isBooked) {
                                        Button(
                                            onClick = {
                                                onSubscribeToAlert()
                                                if (room.id != null) {
                                                    scope.launch {
                                                        try { RoomifyApi.trackRoomEvent(room.id, "notify_when_open") } catch (e: CancellationException) { throw e } catch (_: Exception) {}
                                                    }
                                                }
                                            },
                                            enabled = !isSubscribedToAlert && !isSubscribingToAlert,
                                            modifier = Modifier.weight(1f).height(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                        ) {
                                            Text(
                                                if (isSubscribedToAlert) "Subscribed" else "Notify Open",
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp,
                                                color = Color.White,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    } else {
                                        Button(
                                            onClick = {
                                                if (currentUser == null) onLoginRequired()
                                                else onBookNow(room)
                                            },
                                            modifier = Modifier.weight(1f).height(44.dp),
                                            shape = RoundedCornerShape(10.dp),
                                            contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                        ) {
                                            Text("Book / Reserve", fontWeight = FontWeight.Bold, fontSize = 12.sp, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        }
                                    }
                                }
                            }
                        } else {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("MONTHLY RENT", fontSize = 10.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B))
                                    Text(room.formattedPrice, fontSize = 17.sp, fontWeight = FontWeight.Black, color = PrimaryColor)
                                    ApproxCurrencyNote()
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
                                        if (isBooked) {
                                            OutlinedButton(
                                                onClick = {
                                                    if (currentUser == null) onLoginRequired()
                                                    else onRequestViewing(room)
                                                },
                                                modifier = Modifier.height(42.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                border = BorderStroke(1.5.dp, PrimaryColor)
                                            ) {
                                                Text("Request Viewing", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                                            }

                                            Button(
                                                onClick = {
                                                    onSubscribeToAlert()
                                                    if (room.id != null) {
                                                        scope.launch {
                                                            try { RoomifyApi.trackRoomEvent(room.id, "notify_when_open") } catch (e: CancellationException) { throw e } catch (_: Exception) {}
                                                        }
                                                    }
                                                },
                                                enabled = !isSubscribedToAlert && !isSubscribingToAlert,
                                                modifier = Modifier.height(42.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                            ) {
                                                Text(
                                                    if (isSubscribedToAlert) "Subscribed" else "Notify When Open",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 12.sp,
                                                    color = Color.White
                                                )
                                            }
                                        } else {
                                            OutlinedButton(
                                                onClick = {
                                                    if (currentUser == null) onLoginRequired()
                                                    else onRequestViewing(room)
                                                },
                                                modifier = Modifier.height(42.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                border = BorderStroke(1.5.dp, PrimaryColor)
                                            ) {
                                                Text("Request Viewing", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                                            }

                                            Button(
                                                onClick = {
                                                    if (currentUser == null) onLoginRequired()
                                                    else onBookNow(room)
                                                },
                                                modifier = Modifier.height(42.dp),
                                                shape = RoundedCornerShape(10.dp),
                                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                            ) {
                                                Text("Book / Reserve", fontWeight = FontWeight.Bold, fontSize = 12.sp)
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

    if (showSpacePlanner) {
        SpacePlannerDialog(
            roomArea = hydratedRoom.area,
            roomImageUrl = imageUrls.firstOrNull(),
            onDismiss = onDismissSpacePlanner
        )
    }

    if (showAIRoomArranger) {
        AIRoomArrangerDialog(
            room = hydratedRoom,
            onDismiss = onDismissAIRoomArranger
        )
    }

    if (selectedImageIndex != null && imageUrls.isNotEmpty()) {
        FullscreenImageViewerModal(
            imageUrls = imageUrls,
            initialIndex = selectedImageIndex!!,
            onDismiss = { selectedImageIndex = null }
        )
    }

    // Tenancy Lease Agreement Dialog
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
                                Text("Standard Tenancy Agreement", fontSize = 11.sp, color = Color(0xFF64748B))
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
                            text = "Mkataba huu unafanyika baina ya MWENYE NYUMBA na MPANGAJI kwa ajili ya pango la chumba/nyumba kulingana na sheria za Jamhuri ya Muungano wa Tanzania.",
                            fontSize = 12.sp,
                            color = Color(0xFF334155),
                            lineHeight = 17.sp
                        )

                        Surface(color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFCBD5E1))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("1. WAHUSIKA (PARTIES)", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                                Text("• Mwenye Nyumba: ${room.ownerName ?: "Landlord"}", fontSize = 12.sp, color = Color(0xFF1E293B))
                                Text("• Mpangaji: ${currentUser?.name ?: "Mtumiaji wa Roomify"}", fontSize = 12.sp, color = Color(0xFF1E293B))
                                Text("• Eneo: ${room.locationSummary}", fontSize = 12.sp, color = Color(0xFF1E293B))
                            }
                        }

                        Surface(color = Color.White, shape = RoundedCornerShape(10.dp), border = BorderStroke(1.dp, Color(0xFFCBD5E1))) {
                            Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("2. KODI YA PANGO", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                                Text("• Kodi kwa Mwezi: ${room.formattedPrice}", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = Color(0xFF1E293B))
                                Text("• Malipo ya Awali: Miezi ${room.rentAdvanceMonths}", fontSize = 12.sp, color = Color(0xFF1E293B))
                                Text("• Jumla ya Awali: ${room.formattedAdvanceRent}", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = Color(0xFF059669))
                            }
                        }
                    }

                    Spacer(Modifier.height(14.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showContractDialog = false },
                            modifier = Modifier.weight(1f).height(44.dp),
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text("Funga", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        }
                    }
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
        FlowRow(mainAxisSpacing = 8.dp, crossAxisSpacing = 6.dp) {
            Surface(color = PrimaryColor.copy(alpha = 0.08f), shape = RoundedCornerShape(6.dp)) {
                Text(
                    text = room.propertyType?.uppercase() ?: "PROPERTY",
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryColor
                )
            }

            if (!room.unitNumber.isNullOrBlank()) {
                Surface(color = Color(0xFFEEF2FF), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = "UNIT ${room.unitNumber.trim().uppercase()}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = PrimaryColor
                    )
                }
            }

            if (room.floorNumber != null) {
                Surface(color = Color(0xFFF1F5F9), shape = RoundedCornerShape(6.dp)) {
                    Text(
                        text = if (room.floorNumber == 0) "GROUND FLOOR" else "FLOOR ${room.floorNumber}",
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF475569)
                    )
                }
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

        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(top = 6.dp)
        ) {
            Icon(Icons.Default.LocationOn, null, tint = Color(0xFF64748B), modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(text = room.locationSummary, fontSize = 13.sp, color = Color(0xFF64748B), fontWeight = FontWeight.Medium)
        }
    }
}

@Composable
private fun StatusBadgeChip(statusUpper: String, verificationStatus: String) {
    val norm = statusUpper.uppercase().trim()
    val (statusBg, statusFg, statusText) = when {
        norm in setOf("PENDING", "IN_PROCESS", "IN PROCESS", "PROCESSING", "PROCESSED", "RESERVED") ->
            Triple(Color(0xFFFACC15), Color(0xFF422006), "In Process")
        verificationStatus == "PENDING" ->
            Triple(Color(0xFFFACC15), Color(0xFF422006), "Pending Verification")
        norm == "RENTED" || norm == "BOOKED" || norm == "OCCUPIED" ->
            Triple(Color(0xFFDC2626), Color.White, "Rented")
        else -> Triple(Color(0xFF16A34A), Color.White, "Available")
    }

    Surface(color = statusBg, shape = RoundedCornerShape(8.dp)) {
        Text(
            text = statusText,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
            fontSize = 10.5.sp,
            fontWeight = FontWeight.ExtraBold,
            color = statusFg
        )
    }
}

@Composable
private fun RentAndAvailabilityCard(room: Room) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text("RENT & FINANCIAL TERMS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), letterSpacing = 0.6.sp)
            Spacer(Modifier.height(8.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = room.formattedPrice,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Black,
                        color = PrimaryColor
                    )
                    org.com.util.ApproxCurrencyNote()
                    val isSwahili = org.com.i18n.LocalLocalizationManager.current.currentLanguage == org.com.i18n.Language.SWAHILI
                    Text(
                        text = if (isSwahili) "Kodi ya Mbele: ${room.getFormattedAdvanceRent(true)}" else "Upfront Rent: ${room.getFormattedAdvanceRent(false)}",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF0284C7)
                    )
                }

                if (room.isDirectByOwner) {
                    Surface(color = Color(0xFFECFDF5), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFFA7F3D0))) {
                        Text(
                            text = "Direct Owner • 0% Broker Fee",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF047857)
                        )
                    }
                } else {
                    Surface(color = Color(0xFFEFF6FF), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFFBFDBFE))) {
                        Text(
                            text = "Facilitation Fee: ${room.formattedFacilitationFee}",
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertySpecsCard(room: Room, strings: RoomifyStrings) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text("PROPERTY FEATURES & INFRASTRUCTURE", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), letterSpacing = 0.6.sp)

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SmallFeature(Icons.Default.Bed, "${room.roomsCount}", strings.beds)
                SmallFeature(Icons.Default.Bathtub, "${room.bathroomsCount}", strings.baths)
                if (room.area > 0.0) {
                    SmallFeature(Icons.Default.SquareFoot, "${room.area.roundToInt()} m²", strings.area)
                }
            }

            HorizontalDivider(color = Color(0xFFE2E8F0))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Surface(color = Color.White, shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFFE2E8F0)), modifier = Modifier.weight(1f)) {
                    Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.DirectionsCar, null, tint = Color(0xFF475569), modifier = Modifier.size(14.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(room.roadConditionLabel, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF334155))
                    }
                }

                if (room.isFloodSafe) {
                    Surface(color = Color(0xFFECFDF5), shape = RoundedCornerShape(8.dp), border = BorderStroke(1.dp, Color(0xFFA7F3D0)), modifier = Modifier.weight(1f)) {
                        Row(Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Filled.Shield, null, tint = Color(0xFF059669), modifier = Modifier.size(14.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Flood Safe", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF065F46))
                        }
                    }
                }
            }

            if (room.amenities.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                FlowRow(mainAxisSpacing = 8.dp, crossAxisSpacing = 8.dp) {
                    room.amenities.forEach { amenity ->
                        AmenityPill(label = amenity)
                    }
                }
            }
        }
    }
}

@Composable
private fun PropertyDescriptionCard(description: String?, strings: RoomifyStrings) {
    val descriptionText = when {
        description.isNullOrBlank() || description.trim().length < 10 -> "No description provided."
        else -> description.trim()
    }

    Column {
        SectionTitleDetails(strings.description)
        Spacer(Modifier.height(6.dp))
        Text(
            text = descriptionText,
            fontSize = 14.sp,
            color = if (descriptionText == "No description provided.") Color(0xFF94A3B8) else Color(0xFF475569),
            fontWeight = if (descriptionText == "No description provided.") FontWeight.Medium else FontWeight.Normal,
            lineHeight = 22.sp
        )
    }
}

@Composable
private fun LocationAndAccessibilitySection(
    room: Room,
    routeErrorMessage: String?,
    onShowRoute: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("LOCATION & NAVIGATION", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), letterSpacing = 0.6.sp)

            if (!room.nearestCampus.isNullOrBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.School, null, tint = Color(0xFF2563EB), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("${room.campusDistanceMinutes ?: 10} min walk to ${room.nearestCampus}", fontSize = 12.sp, color = Color(0xFF1D4ED8))
                }
            }

            if (routeErrorMessage != null) {
                Text(routeErrorMessage, fontSize = 12.sp, color = Color.Red, fontWeight = FontWeight.Medium)
            }

            val currentLang = org.com.i18n.LocalLocalizationManager.current.currentLanguage
            val navLabel = if (currentLang == org.com.i18n.Language.SWAHILI) "Elekeza Nyumba" else "Navigate to Property"
            Button(
                onClick = onShowRoute,
                modifier = Modifier.fillMaxWidth().height(44.dp),
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
            ) {
                Icon(Icons.Default.Navigation, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(navLabel, fontSize = 13.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

@Composable
private fun LandlordInfoCard(
    room: Room
) {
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
                    Text(if (room.isDirectByOwner) "Property Owner" else "Certified Dalali Agent", fontSize = 12.sp, color = Color(0xFF64748B))
                }
            }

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
                        Text("NIDA Verified", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF15803D))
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
                        Text("Escrow Protected", fontSize = 10.5.sp, fontWeight = FontWeight.Bold, color = Color(0xFF1D4ED8))
                    }
                }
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
    onViewSimilarUnits: () -> Unit,
    onRequestViewing: (Room) -> Unit,
    onBookNow: (Room) -> Unit,
    onMessageOwner: (Room) -> Unit,
    onCallOwner: (Room) -> Unit,
    onAIRoomArranger: (Room) -> Unit,
    onOpenContract: () -> Unit,
    onLoginRequired: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    val scope = rememberCoroutineScope()

    val trackEngagement = { event: String ->
        val roomId = room.id
        if (roomId != null) {
            scope.launch {
                try {
                    RoomifyApi.trackRoomEvent(roomId, event)
                } catch (e: CancellationException) {
                    throw e
                } catch (_: Exception) {}
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (isBooked) {
            // RENTED Primary Action: Notify When Open
            if (isSubscribedToAlert) {
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFFECFDF5),
                    border = BorderStroke(1.dp, Color(0xFF10B981).copy(alpha = 0.5f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(Icons.Default.NotificationsActive, null, tint = Color(0xFF059669), modifier = Modifier.size(20.dp))
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Notification active when unit becomes open",
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.5.sp,
                            color = Color(0xFF065F46)
                        )
                    }
                }
            } else {
                Button(
                    onClick = {
                        onSubscribeToAlert()
                        trackEngagement("notify_when_open")
                    },
                    enabled = !isSubscribingToAlert,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                ) {
                    if (isSubscribingToAlert) {
                        CircularProgressIndicator(modifier = Modifier.size(18.dp), color = Color.White, strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Subscribing...", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                    } else {
                        Icon(Icons.Default.NotificationsActive, null, tint = Color.White, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Notify When Open", fontWeight = FontWeight.Bold, fontSize = 14.sp, color = Color.White)
                    }
                }
            }

            if (!subscriptionAlertMsg.isNullOrBlank()) {
                Surface(
                    color = Color(0xFFEFF6FF),
                    shape = RoundedCornerShape(8.dp),
                    border = BorderStroke(1.dp, Color(0xFFBFDBFE)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = subscriptionAlertMsg,
                        fontSize = 12.sp,
                        color = Color(0xFF1E40AF),
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.padding(10.dp)
                    )
                }
            }

            // RENTED Secondary Action: View Requests / Request Viewing
            OutlinedButton(
                onClick = {
                    if (currentUser == null) onLoginRequired()
                    else onRequestViewing(room)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, PrimaryColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryColor)
            ) {
                Icon(Icons.Default.Visibility, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Request Viewing", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        } else {
            // AVAILABLE State Primary Action Flow
            OutlinedButton(
                onClick = {
                    if (currentUser == null) onLoginRequired()
                    else onRequestViewing(room)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.5.dp, PrimaryColor),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = PrimaryColor)
            ) {
                Icon(Icons.Default.Visibility, null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Request Viewing", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }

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
                Text("Book / Reserve", fontWeight = FontWeight.Bold, fontSize = 14.sp)
            }
        }

        Spacer(Modifier.height(4.dp))
        HorizontalDivider(color = Color(0xFFF1F5F9), thickness = 1.dp)
        Spacer(Modifier.height(4.dp))

        // Compact Secondary Area: CONTACT & TOOLS
        Text("CONTACT & TOOLS", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF94A3B8), letterSpacing = 0.8.sp)

        val rawPhone = room.contactPhone ?: "255712000000"
        val cleanPhone = rawPhone.replace(Regex("[^0-9]"), "").let {
            if (it.startsWith("0")) "255" + it.substring(1) else it
        }
        val waMessage = "Habari, nimeona nyumba yako ya '${room.title ?: "chumba"}' kupitia Roomify App."
        val waUrl = "https://wa.me/$cleanPhone?text=${jsEncodeUri(waMessage)}"

        Button(
            onClick = {
                trackEngagement("chat_whatsapp")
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
                Icon(Icons.Default.Chat, contentDescription = "WhatsApp", tint = Color.White, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Chat on WhatsApp", fontWeight = FontWeight.ExtraBold, fontSize = 13.sp, color = Color.White)
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            OutlinedButton(
                onClick = {
                    trackEngagement("in_app_chat")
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
                    trackEngagement("call_host")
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

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .pointerHoverIcon(PointerIcon.Hand)
                .clickable {
                    trackEngagement("ai_arrange_room")
                    onAIRoomArranger(room)
                },
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFFF3E8FF),
            border = BorderStroke(1.dp, Color(0xFFE9D5FF))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Rounded.AutoAwesome, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("AI Arrange My Room", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF6B21A8))
                    Text("Visualize dream layout with AI", fontSize = 11.sp, color = Color(0xFF7E22CE))
                }
                Icon(Icons.AutoMirrored.Filled.ArrowForward, null, tint = Color(0xFF7C3AED), modifier = Modifier.size(16.dp))
            }
        }

        OutlinedButton(
            onClick = onOpenContract,
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, Color(0xFFCBD5E1)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFF0F172A))
        ) {
            Icon(Icons.Default.Description, null, modifier = Modifier.size(18.dp), tint = PrimaryColor)
            Spacer(Modifier.width(8.dp))
            Text("Lease Agreement Sample", fontSize = 12.5.sp, fontWeight = FontWeight.Bold)
        }
    }
}

@Composable
private fun OwnerManagementGrid(
    room: Room,
    onEditProperty: (Room) -> Unit,
    onDeleteProperty: (Room) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Button(
            onClick = { onEditProperty(room) },
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
        ) {
            Icon(Icons.Default.Edit, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Edit", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        OutlinedButton(
            onClick = { onDeleteProperty(room) },
            modifier = Modifier.weight(1f).height(44.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, Color(0xFFEF4444)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color(0xFFDC2626))
        ) {
            Icon(Icons.Default.Delete, null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Delete", fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }
    }
}

@Composable
private fun ReviewsSection(
    room: Room,
    reviews: List<Review>,
    currentUser: User?,
    strings: RoomifyStrings,
    onLoginRequired: () -> Unit,
    onWriteReviewClick: () -> Unit
) {
    if (reviews.isNotEmpty()) {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SectionTitleDetails(strings.reviews)
                TextButton(onClick = {
                    if (currentUser == null) onLoginRequired()
                    else onWriteReviewClick()
                }) {
                    Text("Write Review", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = PrimaryColor)
                }
            }

            reviews.forEach { review ->
                Surface(
                    color = Color(0xFFF8FAFC),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(12.dp)) {
                        Row(horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Text(review.userName.ifBlank { "Tenant" }, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                            Text("★ ${review.rating}", fontWeight = FontWeight.Bold, fontSize = 12.sp, color = Color(0xFFF59E0B))
                        }
                        if (!review.comment.isNullOrBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(review.comment, fontSize = 12.sp, color = Color(0xFF475569))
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
    isExpanded: Boolean
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(height)
            .clip(RoundedCornerShape(cornerRadius))
            .background(Color(0xFF1E293B))
    ) {
        if (imageUrls.isNotEmpty()) {
            PropertyPhotoCarousel(
                imageUrls = imageUrls,
                height = height,
                cornerRadius = cornerRadius,
                onImageClick = onImageClick,
                isExpanded = isExpanded
            )
        } else {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Icon(Icons.Default.HomeWork, null, tint = Color(0xFF64748B), modifier = Modifier.size(48.dp))
            }
        }

        if (!isExpanded) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .padding(12.dp)
                    .align(Alignment.TopStart)
                    .background(Color.White.copy(alpha = 0.9f), CircleShape)
                    .size(36.dp)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color(0xFF0F172A), modifier = Modifier.size(18.dp))
            }

            IconButton(
                onClick = onSaveToggle,
                modifier = Modifier
                    .padding(12.dp)
                    .align(Alignment.TopEnd)
                    .background(Color.White.copy(alpha = 0.9f), CircleShape)
                    .size(36.dp)
            ) {
                Icon(
                    imageVector = if (isSaved) Icons.Default.Favorite else Icons.Default.FavoriteBorder,
                    contentDescription = "Save",
                    tint = if (isSaved) Color(0xFFEC4899) else Color(0xFF64748B),
                    modifier = Modifier.size(18.dp)
                )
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
    isExpanded: Boolean
) {
    if (imageUrls.isEmpty()) return
    var currentIndex by remember(imageUrls) { mutableStateOf(0) }
    val safeIndex = currentIndex.coerceIn(0, imageUrls.lastIndex)

    Box(modifier = Modifier.fillMaxSize()) {
        org.com.ui.components.RoomifyImage(
            url = imageUrls[safeIndex],
            contentDescription = "Property Photo",
            modifier = Modifier
                .fillMaxSize()
                .clickable { onImageClick(safeIndex) },
            contentScale = ContentScale.Crop
        )

        if (imageUrls.size > 1) {
            IconButton(
                onClick = {
                    currentIndex = if (safeIndex == 0) imageUrls.lastIndex else safeIndex - 1
                },
                modifier = Modifier
                    .align(Alignment.CenterStart)
                    .padding(start = 10.dp)
                    .size(34.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Previous Photo",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            IconButton(
                onClick = {
                    currentIndex = (safeIndex + 1) % imageUrls.size
                },
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(end = 10.dp)
                    .size(34.dp)
                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
            ) {
                Icon(
                    Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = "Next Photo",
                    tint = Color.White,
                    modifier = Modifier.size(18.dp)
                )
            }

            Surface(
                color = Color.Black.copy(alpha = 0.55f),
                shape = RoundedCornerShape(999.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 12.dp, bottom = 12.dp)
            ) {
                Text(
                    text = "${safeIndex + 1} / ${imageUrls.size}",
                    color = Color.White,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                imageUrls.indices.forEach { index ->
                    Box(
                        modifier = Modifier
                            .size(if (index == safeIndex) 8.dp else 6.dp)
                            .clip(CircleShape)
                            .background(if (index == safeIndex) Color.White else Color.White.copy(alpha = 0.5f))
                            .clickable { currentIndex = index }
                    )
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
    if (imageUrls.isEmpty()) return
    var currentIndex by remember(imageUrls, initialIndex) {
        mutableStateOf(initialIndex.coerceIn(0, imageUrls.lastIndex))
    }
    val safeIndex = currentIndex.coerceIn(0, imageUrls.lastIndex)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black)
        ) {
            org.com.ui.components.RoomifyImage(
                url = imageUrls[safeIndex],
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Fit
            )

            IconButton(
                onClick = onDismiss,
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(16.dp)
                    .background(Color.White.copy(alpha = 0.2f), CircleShape)
            ) {
                Icon(Icons.Default.Close, "Close", tint = Color.White)
            }

            if (imageUrls.size > 1) {
                IconButton(
                    onClick = {
                        currentIndex = if (safeIndex == 0) imageUrls.lastIndex else safeIndex - 1
                    },
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .padding(start = 16.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Previous", tint = Color.White)
                }

                IconButton(
                    onClick = {
                        currentIndex = (safeIndex + 1) % imageUrls.size
                    },
                    modifier = Modifier
                        .align(Alignment.CenterEnd)
                        .padding(end = 16.dp)
                        .background(Color.White.copy(alpha = 0.2f), CircleShape)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, "Next", tint = Color.White)
                }

                Text(
                    text = "${safeIndex + 1} / ${imageUrls.size}",
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = 24.dp)
                )
            }
        }
    }
}

@Composable
private fun BuildingInventoryList(
    currentRoomId: Long,
    buildingTitle: String,
    units: List<Room>,
    isOwnerView: Boolean,
    currentUser: User?,
    onLoginRequired: () -> Unit,
    onViewUnit: (Room) -> Unit,
    onRequestViewingUnit: (Room) -> Unit,
    onBookUnit: (Room) -> Unit
) {
    var selectedStatusFilter by remember { mutableStateOf("ALL") }
    val scope = rememberCoroutineScope()

    val filteredUnits = remember(units, selectedStatusFilter) {
        units.filter { unit ->
            val inProcess = isRoomInProcess(unit)
            val booked = isRoomBooked(unit)
            when (selectedStatusFilter) {
                "AVAILABLE" -> !booked
                "PENDING" -> inProcess
                "RENTED" -> booked && !inProcess
                else -> true
            }
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = Color(0xFFF8FAFC),
        border = BorderStroke(1.dp, Color(0xFFE2E8F0))
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                val dirText = if (units.size == 1) "BUILDING DIRECTORY (1 UNIT)" else "BUILDING DIRECTORY (${units.size} UNITS)"
                Text(dirText, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFF64748B), letterSpacing = 0.6.sp)
                Text("${units.count { !isRoomBooked(it) }} Available", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = SuccessColor)
            }

            if (units.size > 2) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf("ALL" to "All", "AVAILABLE" to "Available", "PENDING" to "In Process", "RENTED" to "Rented").forEach { (key, label) ->
                        val isSelected = selectedStatusFilter == key
                        FilterChip(
                            selected = isSelected,
                            onClick = { selectedStatusFilter = key },
                            label = { Text(label, fontSize = 11.sp, maxLines = 1) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = PrimaryColor,
                                selectedLabelColor = Color.White
                            ),
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }

            if (units.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No individual room records listed for this property yet.", fontSize = 13.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                }
            } else if (filteredUnits.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(20.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text("No rooms match the selected filter.", fontSize = 13.sp, color = Color(0xFF64748B), textAlign = TextAlign.Center)
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    filteredUnits.forEachIndexed { unitIdx, unit ->
                        val isSelected = unit.id == currentRoomId
                        val unitBooked = isRoomBooked(unit)
                        val unitInProcess = isRoomInProcess(unit)
                        val (statusText, statusBg, statusFg) = getRoomStatusDisplay(unit)
                        val cardBg = when {
                            isSelected -> Color(0xFFEEF2FF)
                            unitInProcess -> Color(0xFFFEF9C3)
                            unitBooked -> Color(0xFFFEE2E2)
                            else -> Color(0xFFDCFCE7)
                        }
                        val cardBorder = when {
                            isSelected -> PrimaryColor
                            unitInProcess -> Color(0xFFEAB308)
                            unitBooked -> Color(0xFFEF4444)
                            else -> Color(0xFF22C55E)
                        }
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onViewUnit(unit) },
                            shape = RoundedCornerShape(12.dp),
                            color = cardBg,
                            border = BorderStroke(1.6.dp, cardBorder)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                            Surface(
                                                color = Color(0xFF1E3A8A),
                                                shape = RoundedCornerShape(5.dp)
                                            ) {
                                                Text(
                                                    text = formatBulkyUnitChip(unit, unitIdx),
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 9.5.sp,
                                                    fontWeight = FontWeight.Black,
                                                    color = Color.White
                                                )
                                            }
                                            Text(
                                                text = formatBulkyUnitTitle(unit, unitIdx),
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 14.sp,
                                                color = Color(0xFF0F172A),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.weight(1f, fill = false)
                                            )
                                            Surface(
                                                color = PrimaryColor.copy(alpha = 0.08f),
                                                shape = RoundedCornerShape(4.dp)
                                            ) {
                                                Text(
                                                    text = unit.effectiveCategory,
                                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                                    fontSize = 10.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = PrimaryColor,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        val unitSpecs = listOfNotNull(
                                            unit.unitNumber?.takeIf { it.isNotBlank() }?.let { "Unit ${it.trim()}" },
                                            unit.floorNumber?.let { if (it == 0) "Ground Floor" else "Floor $it" },
                                            unit.roomsCount.takeIf { it > 0 }?.let { if (it == 1) "1 Bed" else "$it Beds" },
                                            unit.bathroomsCount.takeIf { it > 0 }?.let { if (it == 1) "1 Bath" else "$it Baths" },
                                            unit.rentAdvanceMonths.takeIf { it > 0 }?.let { "$it mo adv" }
                                        ).joinToString(" • ")
                                        if (unitSpecs.isNotBlank()) {
                                            Text(
                                                text = unitSpecs,
                                                fontSize = 11.sp,
                                                color = Color(0xFF64748B),
                                                fontWeight = FontWeight.Medium
                                            )
                                            Spacer(Modifier.height(3.dp))
                                        }
                                        Text(
                                            text = "${unit.formattedPrice} / month",
                                            fontSize = 13.sp,
                                            fontWeight = FontWeight.Black,
                                            color = PrimaryColor
                                        )
                                    }

                                    Surface(
                                        color = statusBg,
                                        shape = RoundedCornerShape(6.dp)
                                    ) {
                                        Text(
                                            text = statusText,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = statusFg
                                        )
                                    }
                                }

                                if (!isOwnerView) {
                                    Spacer(Modifier.height(10.dp))
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = { onRequestViewingUnit(unit) },
                                            modifier = Modifier.weight(1f).height(36.dp),
                                            shape = RoundedCornerShape(8.dp),
                                            border = BorderStroke(1.dp, PrimaryColor)
                                        ) {
                                            Icon(Icons.Default.Visibility, null, modifier = Modifier.size(14.dp), tint = PrimaryColor)
                                            Spacer(Modifier.width(4.dp))
                                            Text("View Requests", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = PrimaryColor)
                                        }

                                        if (!unitBooked) {
                                            Button(
                                                onClick = { onBookUnit(unit) },
                                                modifier = Modifier.weight(1f).height(36.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                            ) {
                                                Icon(Icons.Default.EventAvailable, null, modifier = Modifier.size(14.dp), tint = Color.White)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Book", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
                                            }
                                        } else {
                                            Button(
                                                onClick = {
                                                    if (currentUser == null) onLoginRequired()
                                                    else if (unit.id != null) {
                                                        scope.launch {
                                                            try {
                                                                RoomifyApi.subscribeToNotification(unit.id!!)
                                                            } catch (e: CancellationException) {
                                                                throw e
                                                            } catch (_: Exception) {}
                                                        }
                                                    }
                                                },
                                                modifier = Modifier.weight(1f).height(36.dp),
                                                shape = RoundedCornerShape(8.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryColor)
                                            ) {
                                                Icon(Icons.Default.NotificationsActive, null, modifier = Modifier.size(14.dp), tint = Color.White)
                                                Spacer(Modifier.width(4.dp))
                                                Text("Notify Me", fontWeight = FontWeight.Bold, fontSize = 11.5.sp, color = Color.White)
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
}

@Composable
private fun ComplexOverviewCard(property: Property) {
    val unitText = if (property.totalUnits == 1) "1 Unit Complex" else "${property.totalUnits} Units Complex"
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
    ) {
        Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Default.Apartment, null, tint = PrimaryColor, modifier = Modifier.size(24.dp))
            Spacer(Modifier.width(10.dp))
            Column {
                Text(property.title ?: "Building Complex", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
                Text("$unitText • ${property.address ?: property.region ?: "Dar es Salaam"}", fontSize = 11.5.sp, color = Color(0xFF64748B))
            }
        }
    }
}

@Composable
private fun SmallFeature(icon: ImageVector, value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(icon, null, tint = PrimaryColor, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text(value, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF0F172A))
        }
        Text(label, fontSize = 10.5.sp, color = Color(0xFF64748B))
    }
}

@Composable
private fun SectionTitleDetails(title: String) {
    Text(
        text = title,
        fontSize = 15.sp,
        fontWeight = FontWeight.Bold,
        color = Color(0xFF0F172A)
    )
}

@Composable
private fun FlowRow(
    mainAxisSpacing: Dp = 0.dp,
    crossAxisSpacing: Dp = 0.dp,
    content: @Composable () -> Unit
) {
    androidx.compose.ui.layout.Layout(content = content) { measurables, constraints ->
        val placeables = measurables.map { it.measure(constraints) }
        var currentX = 0
        var currentY = 0
        var rowHeight = 0
        val positions = mutableListOf<Pair<Int, Int>>()

        placeables.forEach { placeable ->
            if (currentX + placeable.width > constraints.maxWidth) {
                currentX = 0
                currentY += rowHeight + crossAxisSpacing.roundToPx()
                rowHeight = 0
            }
            positions.add(Pair(currentX, currentY))
            currentX += placeable.width + mainAxisSpacing.roundToPx()
            rowHeight = maxOf(rowHeight, placeable.height)
        }

        layout(constraints.maxWidth, currentY + rowHeight) {
            placeables.forEachIndexed { index, placeable ->
                val (x, y) = positions[index]
                placeable.place(x, y)
            }
        }
    }
}

@Composable
private fun UnfurnishedFurnitureCalloutCard(
    mtaa: String,
    strings: org.com.i18n.RoomifyStrings,
    onOpenFurnitureHub: () -> Unit
) {
    Surface(
        onClick = onOpenFurnitureHub,
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = Color(0xFFEEF2FF),
        border = BorderStroke(1.5.dp, Color(0xFF142170).copy(alpha = 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(Color(0xFF142170)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    Icons.Default.Chair,
                    contentDescription = strings.furnitureHub,
                    tint = Color.White,
                    modifier = Modifier.size(24.dp)
                )
            }
            Spacer(Modifier.width(14.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.unfurnishedCalloutTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 15.sp,
                    color = Color(0xFF142170)
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    text = strings.unfurnishedCalloutSubtitle(mtaa),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 12.sp,
                    color = Color(0xFF283593)
                )
            }
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color(0xFF142170)
            )
        }
    }
}

private fun jsEncodeUri(str: String): String {
    return str.replace(" ", "%20")
        .replace("\n", "%0A")
        .replace("&", "%26")
        .replace("?", "%3F")
}
