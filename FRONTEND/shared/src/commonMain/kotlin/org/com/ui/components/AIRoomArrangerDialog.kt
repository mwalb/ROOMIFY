package org.com.ui.components

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.*
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.mohamedrejeb.calf.core.LocalPlatformContext
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.getName
import com.mohamedrejeb.calf.io.readByteArray
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import io.ktor.util.encodeBase64
import kotlinx.coroutines.launch
import org.com.currentTimeMillis
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.AIRoomRequest
import org.com.model.AIRoomResponse
import org.com.model.ItemPhotoSpec
import org.com.model.LayoutVariation
import org.com.model.Room
import org.com.model.encodeQueryValue
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.network.ServiceRequestApi

// Roomify Brand Theme Colors
private val BrandNavy = Color(0xFF142170)
private val BrandNavyDark = Color(0xFF0F174A)
private val BrandAmber = Color(0xFFD97706)
private val BorderGray = Color(0xFFE2E8F0)
private val SurfaceBg = Color(0xFFF8FAFC)

data class SampleRoomTemplate(
    val id: String,
    val titleEn: String,
    val titleSw: String,
    val imageUrl: String
)

val defaultSampleTemplates = listOf(
    SampleRoomTemplate(
        id = "single_room",
        titleEn = "Single Room",
        titleSw = "Chumba Kimoja",
        imageUrl = "https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=800"
    ),
    SampleRoomTemplate(
        id = "self_contained",
        titleEn = "Self-Contained",
        titleSw = "Chumba & Choo",
        imageUrl = "https://images.unsplash.com/photo-1616594039964-ae9021a400a0?w=800"
    ),
    SampleRoomTemplate(
        id = "living_room",
        titleEn = "Living Room",
        titleSw = "Sebule na Jiko",
        imageUrl = "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=800"
    ),
    SampleRoomTemplate(
        id = "master_bedroom",
        titleEn = "Master Bedroom",
        titleSw = "Master Bedroom",
        imageUrl = "https://images.unsplash.com/photo-1586023492125-27b2c045efd7?w=800"
    )
)

val bedOptions = listOf("None", "Single Bed (4x6)", "Double Bed (5x6 / 6x6)", "Bunk Bed")

val otherFurnitureOptions = listOf(
    "Wardrobe", "Study Desk", "Office Desk", "Chair", "Sofa",
    "Coffee Table", "TV", "TV Stand", "Bookshelf", "Dining Table",
    "Curtains", "Shoe Rack", "Mirror", "Plants"
)

val styleOptions = listOf(
    "Modern", "Minimalist", "Student", "Luxury", "Traditional", "Scandinavian"
)

private data class StyleMeta(val icon: ImageVector, val description: String)

private val styleMetaMap: Map<String, StyleMeta> = mapOf(
    "Modern" to StyleMeta(Icons.Default.Weekend, "Clean lines, neutral tones, sleek pieces"),
    "Minimalist" to StyleMeta(Icons.Default.CropSquare, "Only the essentials, open space"),
    "Student" to StyleMeta(Icons.Default.School, "Compact, practical, study-friendly"),
    "Luxury" to StyleMeta(Icons.Default.Diamond, "Rich textures, statement furniture"),
    "Traditional" to StyleMeta(Icons.Default.HistoryEdu, "Classic wood & timeless warmth"),
    "Scandinavian" to StyleMeta(Icons.Default.AcUnit, "Bright, airy, light wood accents")
)

data class UploadedItemPhoto(
    val id: String,
    val previewUrl: String,
    val remoteUrl: String,
    val label: String
)

enum class GenerationMode {
    AUTOMATIC,
    CUSTOM
}

/** Custom Dashed Border Modifier for dropzones */
fun Modifier.dashedBorder(
    strokeWidth: Dp = 1.5.dp,
    color: Color = Color(0xFF94A3B8),
    cornerRadius: Dp = 16.dp,
    intervals: FloatArray = floatArrayOf(12f, 8f)
) = drawWithContent {
    drawContent()
    val strokePx = strokeWidth.toPx()
    val cornerRadiusPx = cornerRadius.toPx()
    drawRoundRect(
        color = color,
        size = size,
        cornerRadius = CornerRadius(cornerRadiusPx, cornerRadiusPx),
        style = Stroke(
            width = strokePx,
            pathEffect = PathEffect.dashPathEffect(intervals, 0f)
        )
    )
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun AIRoomArrangerDialog(
    room: Room? = null,
    availableRooms: List<Room> = emptyList(),
    initialFurnitureName: String? = null,
    onDismiss: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val currentLang = LocalLocalizationManager.current.currentLanguage
    val isSwahili = currentLang == Language.SWAHILI

    val sampleTemplates = remember { defaultSampleTemplates }

    var currentStep by remember { mutableStateOf(1) }
    var maxStepReached by remember { mutableStateOf(1) }

    LaunchedEffect(currentStep) {
        if (currentStep > maxStepReached) {
            maxStepReached = currentStep
        }
    }

    // Step 1 State
    var uploadedRoomPhotoUrl by remember { mutableStateOf<String?>(null) }
    var uploadedRoomPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var selectedImageUrl by remember {
        mutableStateOf(room?.images?.firstOrNull() ?: sampleTemplates.first().imageUrl)
    }

    // Step 2 State
    var selectedBedType by remember { mutableStateOf("Double Bed (5x6 / 6x6)") }
    var selectedFurniture by remember {
        mutableStateOf(
            if (initialFurnitureName != null) setOf(initialFurnitureName)
            else setOf("Wardrobe", "Study Desk", "Curtains")
        )
    }
    var uploadedItemPhotos by remember { mutableStateOf<List<UploadedItemPhoto>>(emptyList()) }

    // Single source of truth for all selected furniture & bed items
    val bedItemClean = remember(selectedBedType) {
        if (selectedBedType != "None") selectedBedType.substringBefore(" (") else null
    }

    val allSelectedItems = remember(bedItemClean, selectedFurniture) {
        buildList {
            if (bedItemClean != null) add(bedItemClean)
            addAll(selectedFurniture)
        }
    }

    // Step 3 State
    var selectedStyle by remember { mutableStateOf(styleOptions.first()) }

    // Step 4 State
    var roomWidth by remember { mutableStateOf("") }
    var roomLength by remember { mutableStateOf("") }
    var ceilingHeight by remember { mutableStateOf("") }

    // Step 5 State
    var generationMode by remember { mutableStateOf(GenerationMode.AUTOMATIC) }
    var instructions by remember { mutableStateOf("") }

    // Execution & Results State
    var isGenerating by remember { mutableStateOf(false) }
    var generationResult by remember { mutableStateOf<AIRoomResponse?>(null) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    val scope = rememberCoroutineScope()

    fun triggerGeneration() {
        val photoUrl = uploadedRoomPhotoUrl ?: selectedImageUrl
        if (photoUrl.isBlank()) {
            errorMessage = if (isSwahili) "Tafadhali chagua au weka picha ya chumba." else "Please select or upload a room photo first."
            return
        }

        isGenerating = true
        errorMessage = null

        scope.launch {
            try {
                val bedItem = if (selectedBedType != "None") listOf(selectedBedType) else emptyList()
                val allFurniture = (bedItem + selectedFurniture).toList()

                val itemPhotoSpecs = uploadedItemPhotos.map {
                    ItemPhotoSpec(
                        url = it.remoteUrl,
                        label = it.label.ifBlank { "Furniture Item" }
                    )
                }

                val req = AIRoomRequest(
                    sourceImageUrl = ApiClient.resolveUrl(photoUrl),
                    furniture = allFurniture,
                    style = selectedStyle,
                    roomWidth = roomWidth.toDoubleOrNull(),
                    roomLength = roomLength.toDoubleOrNull(),
                    ceilingHeight = ceilingHeight.toDoubleOrNull(),
                    additionalInstructions = instructions,
                    mode = if (generationMode == GenerationMode.AUTOMATIC) "AUTOMATIC" else "CUSTOM",
                    variations = 3,
                    itemPhotos = itemPhotoSpecs
                )

                val response = RoomifyApi.visualizeRoom(req)
                if (response.success && response.data != null) {
                    generationResult = response.data
                } else {
                    errorMessage = response.message ?: "AI Generation failed"
                }
            } catch (e: Exception) {
                errorMessage = e.message ?: "Unexpected error during AI generation"
            } finally {
                isGenerating = false
            }
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        BoxWithConstraints(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center
        ) {
            val isDesktop = maxWidth >= 900.dp
            val outerPadding = if (isDesktop) 24.dp else 12.dp

            // STEP 1: Architectural Studio Backdrop Canvas (Centered Root Outer Container)
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xFFF3F5FA))
                    .drawBehind {
                        val width = size.width
                        val height = size.height

                        // Top-left ambient corner glow
                        val topLeftGlow = Brush.radialGradient(
                            colors = listOf(Color(0xFF3949AB).copy(alpha = 0.10f), Color.Transparent),
                            center = Offset(0f, 0f),
                            radius = width.coerceAtLeast(height) * 0.55f
                        )
                        drawRect(brush = topLeftGlow)

                        // Bottom-right ambient corner glow
                        val bottomRightGlow = Brush.radialGradient(
                            colors = listOf(Color(0xFFF59E0B).copy(alpha = 0.07f), Color.Transparent),
                            center = Offset(width, height),
                            radius = width.coerceAtLeast(height) * 0.55f
                        )
                        drawRect(brush = bottomRightGlow)

                        // Subtle Blueprint Dot Grid
                        val dotRadiusPx = 1.2.dp.toPx()
                        val stepPx = 24.dp.toPx()
                        val dotColor = Color(0xFF1A237E).copy(alpha = 0.05f)

                        var x = stepPx / 2f
                        while (x < width) {
                            var y = stepPx / 2f
                            while (y < height) {
                                drawCircle(
                                    color = dotColor,
                                    radius = dotRadiusPx,
                                    center = Offset(x, y)
                                )
                                y += stepPx
                            }
                            x += stepPx
                        }
                    }
                    .padding(outerPadding),
                contentAlignment = Alignment.Center
            ) {
                // Crisp Card Framing Container sitting dead-center on Desktop
                Surface(
                    modifier = Modifier
                        .widthIn(max = if (isDesktop) 1040.dp else 760.dp)
                        .fillMaxWidth()
                        .heightIn(min = if (isDesktop) 580.dp else 520.dp, max = 800.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = Color.White,
                    shadowElevation = 12.dp,
                    border = BorderStroke(1.dp, Color(0xFFE2E8F0))
                ) {
                    if (isDesktop) {
                        // ============================================================
                        // DESKTOP SPLIT-STUDIO LAYOUT (35% Left Brief / 65% Right Form)
                        // ============================================================
                        Row(modifier = Modifier.fillMaxSize()) {
                            // LEFT PANEL — Live Room Brief (35% width)
                            Column(
                                modifier = Modifier
                                    .weight(0.35f)
                                    .fillMaxHeight()
                                    .background(
                                        Brush.verticalGradient(
                                            listOf(BrandNavy, Color(0xFF3949AB))
                                        )
                                    )
                                    .padding(20.dp),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                // Header & Vertical Step Tracker
                                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        modifier = Modifier.fillMaxWidth()
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Icon(Icons.Rounded.AutoAwesome, contentDescription = null, tint = BrandAmber, modifier = Modifier.size(22.dp))
                                            Text(
                                                "AI Room Visualizer",
                                                color = Color.White,
                                                fontSize = 17.5.sp,
                                                fontWeight = FontWeight.Black,
                                                letterSpacing = 0.5.sp
                                            )
                                        }
                                        IconButton(onClick = onDismiss, modifier = Modifier.size(32.dp)) {
                                            Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White.copy(alpha = 0.85f), modifier = Modifier.size(18.dp))
                                        }
                                    }

                                    Text(
                                        if (isSwahili) "Studio ya AI ya Kupanga Chumba" else "Generative AI Interior Studio",
                                        color = BrandAmber,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold
                                    )

                                    HorizontalDivider(color = Color.White.copy(alpha = 0.15f), modifier = Modifier.padding(vertical = 2.dp))

                                    // Vertical 1–5 Step Tracker
                                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                        val stepsList = if (isSwahili) listOf(
                                            1 to "Picha ya Chumba",
                                            2 to "Samani & Vitu",
                                            3 to "Mtindo wa Chumba",
                                            4 to "Vipimo vya Chumba",
                                            5 to "Tengeneza na AI"
                                        ) else listOf(
                                            1 to "Room Photo",
                                            2 to "Furniture & Items",
                                            3 to "Interior Style",
                                            4 to "Dimensions",
                                            5 to "AI Generation"
                                        )

                                        stepsList.forEach { (stepNum, stepTitle) ->
                                            val isActive = currentStep == stepNum
                                            val isDone = currentStep > stepNum
                                            val isClickable = stepNum <= maxStepReached

                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .clickable(enabled = isClickable) { currentStep = stepNum },
                                                shape = RoundedCornerShape(10.dp),
                                                color = if (isActive) Color.White.copy(alpha = 0.18f) else Color.Transparent
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                                ) {
                                                    Surface(
                                                        modifier = Modifier.size(22.dp),
                                                        shape = CircleShape,
                                                        color = when {
                                                            isDone -> Color(0xFF10B981)
                                                            isActive -> BrandAmber
                                                            else -> Color.White.copy(alpha = 0.2f)
                                                        }
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            if (isDone) {
                                                                Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(13.dp))
                                                            } else {
                                                                Text("$stepNum", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                                                            }
                                                        }
                                                    }

                                                    Text(
                                                        text = stepTitle,
                                                        fontSize = 12.5.sp,
                                                        fontWeight = if (isActive || isDone) FontWeight.Bold else FontWeight.Medium,
                                                        color = if (isActive || isDone) Color.White else Color.White.copy(alpha = 0.65f)
                                                    )
                                                }
                                            }
                                        }
                                    }
                                }

                                // Live Selection Preview Card (Glassmorphic Container)
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(16.dp),
                                    color = Color.White.copy(alpha = 0.10f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.18f))
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Text(
                                            text = if (isSwahili) "MUHTASARI WA CHUMBA" else "LIVE BRIEF PREVIEW",
                                            fontSize = 10.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandAmber,
                                            letterSpacing = 0.6.sp
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            val activePhotoUrl = uploadedRoomPhotoUrl ?: selectedImageUrl
                                            if (activePhotoUrl.isNotBlank()) {
                                                RoomifyImage(
                                                    url = ApiClient.resolveUrl(activePhotoUrl),
                                                    contentDescription = "Room Preview",
                                                    contentScale = ContentScale.Crop,
                                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))
                                                )
                                            } else {
                                                Box(
                                                    modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp)).background(Color.White.copy(alpha = 0.15f)),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(Icons.Default.MeetingRoom, null, tint = Color.White, modifier = Modifier.size(24.dp))
                                                }
                                            }

                                            val dimensionsText = if (roomWidth.isNotBlank() && roomLength.isNotBlank()) {
                                                "${roomWidth}m × ${roomLength}m"
                                            } else {
                                                room?.title ?: sampleTemplates.find { it.imageUrl == selectedImageUrl }?.let { if (isSwahili) it.titleSw else it.titleEn } ?: (if (isSwahili) "Chumba cha Kawaida" else "Standard Room")
                                            }

                                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                                Text(
                                                    text = "$selectedStyle Style",
                                                    fontSize = 13.sp,
                                                    fontWeight = FontWeight.Bold,
                                                    color = Color.White
                                                )
                                                Text(
                                                    text = dimensionsText,
                                                    fontSize = 11.5.sp,
                                                    color = Color.White.copy(alpha = 0.85f)
                                                )
                                            }
                                        }

                                        // Live Summary Chips (Actual item names, clean bed name, no duplicate labels)
                                        FlowRow(horizontalArrangement = Arrangement.spacedBy(4.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                            val maxVisibleChips = 3
                                            val visibleItems = allSelectedItems.take(maxVisibleChips)
                                            val remainingCount = allSelectedItems.size - visibleItems.size

                                            visibleItems.forEach { item ->
                                                BriefChip(item)
                                            }
                                            if (remainingCount > 0) {
                                                BriefChip("+${remainingCount} ${if (isSwahili) "zaidi" else "more"}")
                                            }
                                            if (uploadedItemPhotos.isNotEmpty()) {
                                                BriefChip("${uploadedItemPhotos.size} ${if (isSwahili) "picha" else "photo items"}")
                                            }
                                        }
                                    }
                                }
                            }

                            // RIGHT PANEL — Step Form (65% width)
                            Column(modifier = Modifier.weight(0.65f).fillMaxHeight()) {
                                // Right Panel Top Bar
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(Color(0xFFF8FAFC))
                                        .padding(horizontal = 20.dp, vertical = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Column {
                                        Text(
                                            text = "${if (isSwahili) "HATUA YA" else "STEP"} $currentStep ${if (isSwahili) "KATI YA 5" else "OF 5"}",
                                            fontSize = 10.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = BrandAmber,
                                            letterSpacing = 0.5.sp
                                        )
                                        Text(
                                            text = when (currentStep) {
                                                1 -> if (isSwahili) "Chagua Picha ya Chumba" else "Select Room Photo"
                                                2 -> if (isSwahili) "Chagua Samani & Vitu" else "Select Furniture & Upload Items"
                                                3 -> if (isSwahili) "Chagua Mtindo wa Chumba" else "Choose Interior Design Style"
                                                4 -> if (isSwahili) "Vipimo vya Chumba (Sio Lazima)" else "Room Dimensions (Optional)"
                                                else -> if (isSwahili) "Kagua na Tengeneza na AI" else "Review & Generate AI Visuals"
                                            },
                                            fontSize = 15.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = Color(0xFF0F172A)
                                        )
                                    }
                                }

                                // Clamped Progress Bar inside clipped container
                                val clampedProgress = (currentStep / 5f).coerceIn(0f, 1f)
                                val animatedProgress by animateFloatAsState(
                                    targetValue = clampedProgress,
                                    animationSpec = tween(durationMillis = 300)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedProgress)
                                            .background(BrandAmber)
                                    )
                                }

                                // Form Body
                                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                    if (generationResult != null) {
                                        ResultScreen(
                                            originalUrl = ApiClient.resolveUrl(uploadedRoomPhotoUrl ?: selectedImageUrl),
                                            result = generationResult!!,
                                            selectedStyle = selectedStyle,
                                            selectedFurniture = allSelectedItems,
                                            onBack = { generationResult = null; currentStep = 5 },
                                            onClose = onDismiss
                                        )
                                    } else {
                                        val desktopStepScrollState = rememberScrollState()
                                        LaunchedEffect(currentStep) {
                                            desktopStepScrollState.scrollTo(0)
                                        }
                                        Column(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .verticalScroll(desktopStepScrollState)
                                                .padding(start = 20.dp, end = 20.dp, top = 16.dp, bottom = 16.dp),
                                            verticalArrangement = Arrangement.spacedBy(16.dp)
                                        ) {
                                            when (currentStep) {
                                                1 -> Step1PhotoSelection(
                                                    sampleTemplates = sampleTemplates,
                                                    selectedImageUrl = selectedImageUrl,
                                                    uploadedPhotoUrl = uploadedRoomPhotoUrl,
                                                    uploadedPhotoBytes = uploadedRoomPhotoBytes,
                                                    onSelectSample = {
                                                        selectedImageUrl = it
                                                        uploadedRoomPhotoUrl = null
                                                        uploadedRoomPhotoBytes = null
                                                    },
                                                    onPhotoUploaded = { url, bytes ->
                                                        uploadedRoomPhotoUrl = url
                                                        uploadedRoomPhotoBytes = bytes
                                                        selectedImageUrl = url
                                                    },
                                                    onRemoveUploaded = {
                                                        uploadedRoomPhotoUrl = null
                                                        uploadedRoomPhotoBytes = null
                                                        selectedImageUrl = sampleTemplates.first().imageUrl
                                                    }
                                                )

                                                2 -> Step2FurnitureSelection(
                                                    selectedBedType = selectedBedType,
                                                    onSelectBedType = { selectedBedType = it },
                                                    selectedFurniture = selectedFurniture,
                                                    onToggleFurniture = { item ->
                                                        selectedFurniture = if (item in selectedFurniture) selectedFurniture - item else selectedFurniture + item
                                                    },
                                                    uploadedItemPhotos = uploadedItemPhotos,
                                                    onAddItemPhotos = { newItems ->
                                                        uploadedItemPhotos = (uploadedItemPhotos + newItems).take(5)
                                                    },
                                                    onUpdateItemLabel = { idx, newLabel ->
                                                        uploadedItemPhotos = uploadedItemPhotos.toMutableList().apply {
                                                            this[idx] = this[idx].copy(label = newLabel)
                                                        }
                                                    },
                                                    onRemoveItemPhoto = { idx ->
                                                        uploadedItemPhotos = uploadedItemPhotos.toMutableList().apply { removeAt(idx) }
                                                    }
                                                )

                                                3 -> Step3StyleSelection(
                                                    selectedStyle = selectedStyle,
                                                    onSelectStyle = { selectedStyle = it }
                                                )

                                                4 -> Step4Dimensions(
                                                    width = roomWidth,
                                                    length = roomLength,
                                                    height = ceilingHeight,
                                                    onWidthChange = { roomWidth = it },
                                                    onLengthChange = { roomLength = it },
                                                    onHeightChange = { ceilingHeight = it }
                                                )

                                                5 -> Step5ModeAndGenerate(
                                                    selectedRoomPreview = uploadedRoomPhotoUrl ?: selectedImageUrl,
                                                    selectedStyle = selectedStyle,
                                                    roomWidth = roomWidth,
                                                    roomLength = roomLength,
                                                    ceilingHeight = ceilingHeight,
                                                    allSelectedItems = allSelectedItems,
                                                    uploadedItemPhotos = uploadedItemPhotos,
                                                    mode = generationMode,
                                                    onModeChange = { generationMode = it },
                                                    instructions = instructions,
                                                    onInstructionsChange = { instructions = it }
                                                )
                                            }

                                            if (errorMessage != null) {
                                                Surface(
                                                    color = Color(0xFFFEF2F2),
                                                    shape = RoundedCornerShape(12.dp),
                                                    border = BorderStroke(1.dp, Color(0xFFFECACA))
                                                ) {
                                                    Row(
                                                        modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                        verticalAlignment = Alignment.Top
                                                    ) {
                                                        Icon(Icons.Default.ErrorOutline, null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                                        Spacer(Modifier.width(10.dp))
                                                        Text(cleanAiError(errorMessage!!), color = Color(0xFF991B1B), fontSize = 12.sp)
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }

                                // Sticky Bottom Action Bar
                                Surface(
                                    color = Color.White,
                                    border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        OutlinedButton(
                                            onClick = {
                                                if (currentStep > 1) currentStep-- else onDismiss()
                                            },
                                            shape = RoundedCornerShape(10.dp)
                                        ) {
                                            Text(
                                                text = if (currentStep == 1) (if (isSwahili) "Acha" else "Cancel") else (if (isSwahili) "Rudi" else "Back"),
                                                fontWeight = FontWeight.Bold
                                            )
                                        }

                                        Button(
                                            onClick = {
                                                if (currentStep < 5) {
                                                    currentStep++
                                                } else {
                                                    triggerGeneration()
                                                }
                                            },
                                            enabled = !isGenerating,
                                            shape = RoundedCornerShape(10.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                                        ) {
                                            if (isGenerating) {
                                                CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                                Spacer(Modifier.width(8.dp))
                                                Text(if (isSwahili) "Inatengeneza..." else "Generating...", fontWeight = FontWeight.Bold)
                                            } else {
                                                Text(
                                                    text = if (currentStep == 5) (if (isSwahili) "Tengeneza na AI" else "Generate Room Visuals") else (if (isSwahili) "Endelea" else "Next Step"),
                                                    fontWeight = FontWeight.Bold
                                                )
                                                if (currentStep == 5) {
                                                    Spacer(Modifier.width(6.dp))
                                                    Icon(Icons.Rounded.AutoAwesome, null, tint = BrandAmber, modifier = Modifier.size(16.dp))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        // ============================================================
                        // MOBILE / NARROW SINGLE-COLUMN LAYOUT (< 900.dp)
                        // ============================================================
                        Column(modifier = Modifier.fillMaxSize()) {
                            // Header Bar
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .background(BrandNavy)
                                    .statusBarsPadding()
                                    .padding(horizontal = 16.dp, vertical = 12.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    IconButton(onClick = onDismiss) {
                                        Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                                    }
                                    Spacer(Modifier.width(6.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = when (currentStep) {
                                                1 -> if (isSwahili) "Chagua Picha ya Chumba" else "Select Room Photo"
                                                2 -> if (isSwahili) "Chagua Samani & Vitu" else "Select Furniture & Upload Items"
                                                3 -> if (isSwahili) "Chagua Mtindo wa Chumba" else "Choose Interior Design Style"
                                                4 -> if (isSwahili) "Vipimo vya Chumba (Sio Lazima)" else "Room Dimensions (Optional)"
                                                else -> if (isSwahili) "Kagua na Tengeneza na AI" else "Review & Generate AI Visuals"
                                            },
                                            color = Color.White,
                                            fontSize = 15.5.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            text = "${if (isSwahili) "HATUA YA" else "STEP"} $currentStep ${if (isSwahili) "KATI YA 5" else "OF 5"}",
                                            color = BrandAmber,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }

                            // Clamped Progress Bar
                            if (generationResult == null) {
                                val clampedProgress = (currentStep / 5f).coerceIn(0f, 1f)
                                val animatedProgress by animateFloatAsState(
                                    targetValue = clampedProgress,
                                    animationSpec = tween(durationMillis = 300)
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(4.dp)
                                        .background(Color(0xFFE2E8F0))
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxHeight()
                                            .fillMaxWidth(animatedProgress)
                                            .background(BrandAmber)
                                    )
                                }
                            }

                            // Step Form Content
                            Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                if (generationResult != null) {
                                    ResultScreen(
                                        originalUrl = ApiClient.resolveUrl(uploadedRoomPhotoUrl ?: selectedImageUrl),
                                        result = generationResult!!,
                                        selectedStyle = selectedStyle,
                                        selectedFurniture = allSelectedItems,
                                        onBack = { generationResult = null; currentStep = 5 },
                                        onClose = onDismiss
                                    )
                                } else {
                                    val mobileStepScrollState = rememberScrollState()
                                    LaunchedEffect(currentStep) {
                                        mobileStepScrollState.scrollTo(0)
                                    }
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .verticalScroll(mobileStepScrollState)
                                            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 16.dp),
                                        verticalArrangement = Arrangement.spacedBy(16.dp)
                                    ) {
                                        when (currentStep) {
                                            1 -> Step1PhotoSelection(
                                                sampleTemplates = sampleTemplates,
                                                selectedImageUrl = selectedImageUrl,
                                                uploadedPhotoUrl = uploadedRoomPhotoUrl,
                                                uploadedPhotoBytes = uploadedRoomPhotoBytes,
                                                onSelectSample = {
                                                    selectedImageUrl = it
                                                    uploadedRoomPhotoUrl = null
                                                    uploadedRoomPhotoBytes = null
                                                },
                                                onPhotoUploaded = { url, bytes ->
                                                    uploadedRoomPhotoUrl = url
                                                    uploadedRoomPhotoBytes = bytes
                                                    selectedImageUrl = url
                                                },
                                                onRemoveUploaded = {
                                                    uploadedRoomPhotoUrl = null
                                                    uploadedRoomPhotoBytes = null
                                                    selectedImageUrl = sampleTemplates.first().imageUrl
                                                }
                                            )

                                            2 -> Step2FurnitureSelection(
                                                selectedBedType = selectedBedType,
                                                onSelectBedType = { selectedBedType = it },
                                                selectedFurniture = selectedFurniture,
                                                onToggleFurniture = { item ->
                                                    selectedFurniture = if (item in selectedFurniture) selectedFurniture - item else selectedFurniture + item
                                                },
                                                uploadedItemPhotos = uploadedItemPhotos,
                                                onAddItemPhotos = { newItems ->
                                                    uploadedItemPhotos = (uploadedItemPhotos + newItems).take(5)
                                                },
                                                onUpdateItemLabel = { idx, newLabel ->
                                                    uploadedItemPhotos = uploadedItemPhotos.toMutableList().apply {
                                                        this[idx] = this[idx].copy(label = newLabel)
                                                    }
                                                },
                                                onRemoveItemPhoto = { idx ->
                                                    uploadedItemPhotos = uploadedItemPhotos.toMutableList().apply { removeAt(idx) }
                                                }
                                            )

                                            3 -> Step3StyleSelection(
                                                selectedStyle = selectedStyle,
                                                onSelectStyle = { selectedStyle = it }
                                            )

                                            4 -> Step4Dimensions(
                                                width = roomWidth,
                                                length = roomLength,
                                                height = ceilingHeight,
                                                onWidthChange = { roomWidth = it },
                                                onLengthChange = { roomLength = it },
                                                onHeightChange = { ceilingHeight = it }
                                            )

                                            5 -> Step5ModeAndGenerate(
                                                selectedRoomPreview = uploadedRoomPhotoUrl ?: selectedImageUrl,
                                                selectedStyle = selectedStyle,
                                                roomWidth = roomWidth,
                                                roomLength = roomLength,
                                                ceilingHeight = ceilingHeight,
                                                allSelectedItems = allSelectedItems,
                                                uploadedItemPhotos = uploadedItemPhotos,
                                                mode = generationMode,
                                                onModeChange = { generationMode = it },
                                                instructions = instructions,
                                                onInstructionsChange = { instructions = it }
                                            )
                                        }

                                        if (errorMessage != null) {
                                            Surface(
                                                color = Color(0xFFFEF2F2),
                                                shape = RoundedCornerShape(12.dp),
                                                border = BorderStroke(1.dp, Color(0xFFFECACA))
                                            ) {
                                                Row(
                                                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                                                    verticalAlignment = Alignment.Top
                                                ) {
                                                    Icon(Icons.Default.ErrorOutline, null, tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
                                                    Spacer(Modifier.width(10.dp))
                                                    Text(cleanAiError(errorMessage!!), color = Color(0xFF991B1B), fontSize = 12.sp)
                                                }
                                            }
                                        }
                                    }
                                }
                            }

                            // Sticky Mobile Action Bar
                            Surface(
                                color = Color.White,
                                border = BorderStroke(1.dp, Color(0xFFE2E8F0)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding()
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    OutlinedButton(
                                        onClick = {
                                            if (currentStep > 1) currentStep-- else onDismiss()
                                        },
                                        shape = RoundedCornerShape(10.dp)
                                    ) {
                                        Text(if (currentStep == 1) (if (isSwahili) "Acha" else "Cancel") else (if (isSwahili) "Rudi" else "Back"), fontWeight = FontWeight.Bold)
                                    }

                                    Button(
                                        onClick = {
                                            if (currentStep < 5) currentStep++ else triggerGeneration()
                                        },
                                        enabled = !isGenerating,
                                        shape = RoundedCornerShape(10.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
                                    ) {
                                        if (isGenerating) {
                                            CircularProgressIndicator(color = Color.White, modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                                            Spacer(Modifier.width(8.dp))
                                            Text(if (isSwahili) "Inatengeneza..." else "Generating...", fontWeight = FontWeight.Bold)
                                        } else {
                                            Text(if (currentStep == 5) (if (isSwahili) "Tengeneza" else "Generate") else (if (isSwahili) "Endelea" else "Next Step"), fontWeight = FontWeight.Bold)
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
private fun BriefChip(label: String) {
    Surface(
        color = Color.White.copy(alpha = 0.18f),
        shape = RoundedCornerShape(6.dp)
    ) {
        Text(
            text = label,
            color = Color.White,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.5.dp)
        )
    }
}

// ============================================================
// STEP 1: PHOTO SELECTION WITH SAMPLE ROOM TEMPLATES
// ============================================================

@Composable
private fun Step1PhotoSelection(
    sampleTemplates: List<SampleRoomTemplate>,
    selectedImageUrl: String,
    uploadedPhotoUrl: String?,
    uploadedPhotoBytes: ByteArray?,
    onSelectSample: (String) -> Unit,
    onPhotoUploaded: (String, ByteArray) -> Unit,
    onRemoveUploaded: () -> Unit
) {
    val currentLang = LocalLocalizationManager.current.currentLanguage
    val isSwahili = currentLang == Language.SWAHILI
    val platformContext = LocalPlatformContext.current
    val scope = rememberCoroutineScope()
    var isUploading by remember { mutableStateOf(false) }

    val photoPickerLauncher = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Single,
        onResult = { files ->
            val file = files.firstOrNull()
            if (file != null) {
                isUploading = true
                scope.launch {
                    try {
                        val bytes = file.readByteArray(platformContext)
                        val fileName = file.getName(platformContext) ?: "room_photo.jpg"
                        val res = ServiceRequestApi().uploadPhoto(bytes, fileName)
                        if (res.success && res.data != null) {
                            onPhotoUploaded(res.data!!, bytes)
                        } else {
                            val base64 = bytes.encodeBase64()
                            onPhotoUploaded("data:image/jpeg;base64,$base64", bytes)
                        }
                    } catch (_: Exception) {
                        onPhotoUploaded("sample_upload_fallback", ByteArray(0))
                    } finally {
                        isUploading = false
                    }
                }
            }
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Upload Dropzone
        if (uploadedPhotoUrl != null) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFFF1F5F9),
                border = BorderStroke(1.5.dp, BrandNavy),
                modifier = Modifier.fillMaxWidth().height(160.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    RoomifyImage(
                        url = ApiClient.resolveUrl(uploadedPhotoUrl),
                        contentDescription = "Uploaded Room",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )

                    Surface(
                        modifier = Modifier.align(Alignment.TopEnd).padding(8.dp),
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = CircleShape
                    ) {
                        IconButton(onClick = onRemoveUploaded, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.Close, contentDescription = "Remove Photo", tint = Color.White, modifier = Modifier.size(18.dp))
                        }
                    }

                    Surface(
                        modifier = Modifier.align(Alignment.BottomStart).padding(8.dp),
                        color = Color(0xFF10B981),
                        shape = RoundedCornerShape(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(12.dp))
                            Text(if (isSwahili) "Picha Imewekwa" else "Custom Room Uploaded", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }
        } else {
            Surface(
                onClick = { photoPickerLauncher.launch() },
                shape = RoundedCornerShape(16.dp),
                color = SurfaceBg,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(130.dp)
                    .dashedBorder(color = if (isUploading) BrandAmber else Color(0xFF94A3B8))
            ) {
                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(16.dp)) {
                    if (isUploading) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            CircularProgressIndicator(color = BrandNavy, modifier = Modifier.size(24.dp))
                            Text(if (isSwahili) "Inapakia picha..." else "Uploading photo...", fontSize = 12.sp, color = BrandNavy)
                        }
                    } else {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Icon(Icons.Rounded.CloudUpload, contentDescription = "Upload", tint = BrandNavy, modifier = Modifier.size(32.dp))
                            Text(if (isSwahili) "Weka Picha Yako ya Chumba" else "Upload Your Room Photo", fontSize = 14.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                            Text(if (isSwahili) "Bofya kuchagua picha ya JPG, PNG au WebP" else "Click to select JPG, PNG, or WebP photo of your room", fontSize = 11.5.sp, color = Color(0xFF64748B))
                        }
                    }
                }
            }
        }

        HorizontalDivider(color = BorderGray)

        Text(
            text = if (isSwahili) "Au Chagua Kigezo cha Chumba Mfano" else "Or Choose a Sample Room Template",
            fontSize = 13.5.sp,
            fontWeight = FontWeight.Bold,
            color = BrandNavy
        )

        // Sample Room Templates Grid
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            contentPadding = PaddingValues(bottom = 12.dp),
            modifier = Modifier.heightIn(max = 280.dp)
        ) {
            items(sampleTemplates.size) { idx ->
                val tpl = sampleTemplates[idx]
                val isSelected = (uploadedPhotoUrl == null && selectedImageUrl == tpl.imageUrl)

                Surface(
                    onClick = { onSelectSample(tpl.imageUrl) },
                    shape = RoundedCornerShape(12.dp),
                    color = Color.White,
                    border = BorderStroke(
                        width = if (isSelected) 2.5.dp else 1.dp,
                        color = if (isSelected) BrandNavy else BorderGray
                    ),
                    modifier = Modifier.aspectRatio(16f / 9f)
                ) {
                    Box(modifier = Modifier.fillMaxSize()) {
                        RoomifyImage(
                            url = tpl.imageUrl,
                            contentDescription = tpl.titleEn,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )

                        // Bottom Gradient Title Overlay
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .align(Alignment.BottomCenter)
                                .background(
                                    Brush.verticalGradient(
                                        listOf(Color.Transparent, Color.Black.copy(alpha = 0.75f))
                                    )
                                )
                                .padding(horizontal = 8.dp, vertical = 6.dp)
                        ) {
                            Text(
                                text = if (isSwahili) tpl.titleSw else tpl.titleEn,
                                color = Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }

                        if (isSelected) {
                            Surface(
                                modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                                color = BrandNavy,
                                shape = CircleShape
                            ) {
                                Icon(Icons.Default.Check, contentDescription = "Selected", tint = Color.White, modifier = Modifier.size(16.dp).padding(2.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// STEP 2: SELECT FURNITURE + UPLOAD ASSOCIATED ITEM PHOTOS
// ============================================================

@Composable
private fun Step2FurnitureSelection(
    selectedBedType: String,
    onSelectBedType: (String) -> Unit,
    selectedFurniture: Set<String>,
    onToggleFurniture: (String) -> Unit,
    uploadedItemPhotos: List<UploadedItemPhoto>,
    onAddItemPhotos: (List<UploadedItemPhoto>) -> Unit,
    onUpdateItemLabel: (Int, String) -> Unit,
    onRemoveItemPhoto: (Int) -> Unit
) {
    val scope = rememberCoroutineScope()
    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
    val platformContext = LocalPlatformContext.current
    var isUploadingItems by remember { mutableStateOf(false) }

    val itemPhotoPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { files ->
            if (files.isNotEmpty()) {
                isUploadingItems = true
                scope.launch {
                    try {
                        val newUploaded = mutableListOf<UploadedItemPhoto>()
                        for ((idx, file) in files.take(5 - uploadedItemPhotos.size).withIndex()) {
                            val bytes = file.readByteArray(platformContext)
                            val name = file.getName(platformContext) ?: "furniture_item.jpg"
                            val res = ServiceRequestApi().uploadPhoto(bytes, name)
                            val url = if (res.success && res.data != null) res.data!! else "item_photo_${idx + 1}"
                            newUploaded.add(
                                UploadedItemPhoto(
                                    id = "item_${uploadedItemPhotos.size + idx}_${currentTimeMillis()}",
                                    previewUrl = url,
                                    remoteUrl = url,
                                    label = name.substringBeforeLast(".")
                                )
                            )
                        }
                        onAddItemPhotos(newUploaded)
                    } catch (_: Exception) {
                    } finally {
                        isUploadingItems = false
                    }
                }
            }
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Bed Type Selection
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (isSwahili) "Aina ya Kitanda:" else "Bed Type:", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bedOptions.forEach { bed ->
                    val isSelected = selectedBedType == bed
                    ArrangerOptionChip(
                        label = bed,
                        selected = isSelected,
                        showCheckWhenSelected = false,
                        fontSizeSp = 12.5f,
                        onClick = { onSelectBedType(bed) }
                    )
                }
            }
        }

        // Additional Furniture Options
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(if (isSwahili) "Samani Nyingine:" else "Additional Furniture & Decor:", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                otherFurnitureOptions.forEach { item ->
                    val isSelected = item in selectedFurniture
                    ArrangerOptionChip(
                        label = item,
                        selected = isSelected,
                        showCheckWhenSelected = true,
                        fontSizeSp = 12f,
                        onClick = { onToggleFurniture(item) }
                    )
                }
            }
        }

        HorizontalDivider(color = BorderGray)

        // Upload Item Photos (Optional)
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isSwahili) "Weka Picha za Samani Zako (Sio Lazima)" else "Upload Photos of Your Own Furniture (Optional)",
                    fontSize = 13.5.sp,
                    fontWeight = FontWeight.Bold,
                    color = BrandNavy
                )
                Text(
                    text = if (isSwahili) "Picha hadi 5 za vitu vyako AI ivipange" else "Upload up to 5 photos so AI places your exact pieces",
                    fontSize = 11.5.sp,
                    color = Color(0xFF64748B)
                )
            }

            if (uploadedItemPhotos.size < 5) {
                OutlinedButton(
                    onClick = { itemPhotoPicker.launch() },
                    enabled = !isUploadingItems,
                    modifier = Modifier.height(38.dp).widthIn(min = 120.dp),
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.2.dp, BrandNavy),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = BrandNavy),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)
                ) {
                    Icon(Icons.Default.AddAPhoto, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSwahili) "+ Ongeza" else "+ Add Item",
                        fontSize = 12.5.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }

            if (uploadedItemPhotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(uploadedItemPhotos.size) { idx ->
                        val item = uploadedItemPhotos[idx]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = SurfaceBg,
                            border = BorderStroke(1.dp, BorderGray),
                            modifier = Modifier.width(130.dp)
                        ) {
                            Column(modifier = Modifier.padding(8.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Box(modifier = Modifier.fillMaxWidth().height(80.dp).clip(RoundedCornerShape(8.dp))) {
                                    RoomifyImage(
                                        url = ApiClient.resolveUrl(item.previewUrl),
                                        contentDescription = item.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )

                                    Surface(
                                        modifier = Modifier.align(Alignment.TopEnd).padding(4.dp),
                                        color = Color.Black.copy(alpha = 0.65f),
                                        shape = CircleShape
                                    ) {
                                        IconButton(onClick = { onRemoveItemPhoto(idx) }, modifier = Modifier.size(24.dp)) {
                                            Icon(Icons.Default.Close, null, tint = Color.White, modifier = Modifier.size(14.dp))
                                        }
                                    }
                                }

                                BasicTextField(
                                    value = item.label,
                                    onValueChange = { onUpdateItemLabel(idx, it) },
                                    singleLine = true,
                                    textStyle = TextStyle(fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = BrandNavy),
                                    decorationBox = { inner ->
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .background(Color.White, RoundedCornerShape(6.dp))
                                                .border(1.dp, BorderGray, RoundedCornerShape(6.dp))
                                                .padding(horizontal = 6.dp, vertical = 3.dp)
                                        ) {
                                            if (item.label.isBlank()) {
                                                Text("Label item", fontSize = 10.5.sp, color = Color(0xFF94A3B8))
                                            }
                                            inner()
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
private fun ArrangerOptionChip(
    label: String,
    selected: Boolean,
    showCheckWhenSelected: Boolean = false,
    fontSizeSp: Float = 12.5f,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(8.dp),
        color = if (selected) BrandNavy else SurfaceBg,
        border = BorderStroke(1.dp, if (selected) BrandNavy else BorderGray)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (selected && showCheckWhenSelected) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                fontSize = fontSizeSp.sp,
                color = if (selected) Color.White else Color(0xFF334155),
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

// ============================================================
// STEP 3: INTERIOR DESIGN STYLE
// ============================================================

@Composable
private fun Step3StyleSelection(
    selectedStyle: String,
    onSelectStyle: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.heightIn(max = 300.dp)
        ) {
            items(styleOptions) { style ->
                val meta = styleMetaMap[style] ?: StyleMeta(Icons.Default.Chair, "Custom interior styling")
                val isSelected = selectedStyle == style

                Surface(
                    onClick = { onSelectStyle(style) },
                    shape = RoundedCornerShape(14.dp),
                    color = if (isSelected) BrandNavy.copy(alpha = 0.06f) else SurfaceBg,
                    border = BorderStroke(
                        width = if (isSelected) 2.dp else 1.dp,
                        color = if (isSelected) BrandNavy else BorderGray
                    )
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(if (isSelected) BrandNavy else Color(0xFFE2E8F0)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(meta.icon, null, tint = if (isSelected) Color.White else BrandNavy, modifier = Modifier.size(20.dp))
                            }

                            if (isSelected) {
                                Icon(Icons.Default.CheckCircle, null, tint = BrandNavy, modifier = Modifier.size(18.dp))
                            }
                        }

                        Text(style, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandNavy)
                        Text(meta.description, fontSize = 11.sp, color = Color(0xFF64748B), maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

// ============================================================
// STEP 4: ROOM DIMENSIONS (OPTIONAL)
// ============================================================

@Composable
private fun Step4Dimensions(
    width: String,
    length: String,
    height: String,
    onWidthChange: (String) -> Unit,
    onLengthChange: (String) -> Unit,
    onHeightChange: (String) -> Unit
) {
    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Text(
            text = if (isSwahili) "Vipimo husaidia AI kupanga samani kwa saizi halisi ya chumba." else "Accurate dimensions help AI scale furniture precisely to your room layout.",
            fontSize = 12.5.sp,
            color = Color(0xFF64748B)
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = width,
                onValueChange = onWidthChange,
                label = { Text(if (isSwahili) "Upana (m)" else "Width (m)") },
                placeholder = { Text("3.5") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = length,
                onValueChange = onLengthChange,
                label = { Text(if (isSwahili) "Urefu (m)" else "Length (m)") },
                placeholder = { Text("4.0") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = height,
                onValueChange = onHeightChange,
                label = { Text(if (isSwahili) "Kimo (m)" else "Height (m)") },
                placeholder = { Text("2.8") },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }
    }
}

// ============================================================
// STEP 5: REVIEW & GENERATE
// ============================================================

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun Step5ModeAndGenerate(
    selectedRoomPreview: String,
    selectedStyle: String,
    roomWidth: String,
    roomLength: String,
    ceilingHeight: String,
    allSelectedItems: List<String>,
    uploadedItemPhotos: List<UploadedItemPhoto>,
    mode: GenerationMode,
    onModeChange: (GenerationMode) -> Unit,
    instructions: String,
    onInstructionsChange: (String) -> Unit
) {
    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // Structured Design Brief Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = SurfaceBg,
            border = BorderStroke(1.dp, BorderGray),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Top section: Room Photo Thumbnail + Style & Room Dimensions
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    RoomifyImage(
                        url = ApiClient.resolveUrl(selectedRoomPreview),
                        contentDescription = "Room Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.size(68.dp).clip(RoundedCornerShape(10.dp))
                    )

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "$selectedStyle Style",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.5.sp,
                            color = BrandNavy
                        )

                        val dims = if (roomWidth.isNotBlank() && roomLength.isNotBlank()) {
                            if (ceilingHeight.isNotBlank()) "${roomWidth}m × ${roomLength}m (h: ${ceilingHeight}m)"
                            else "${roomWidth}m × ${roomLength}m"
                        } else {
                            if (isSwahili) "Vipimo: Sio lazima" else "Dimensions: Not specified"
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.SquareFoot,
                                contentDescription = null,
                                tint = Color(0xFF64748B),
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = dims,
                                fontSize = 12.sp,
                                color = Color(0xFF64748B)
                            )
                        }
                    }
                }

                HorizontalDivider(color = BorderGray.copy(alpha = 0.6f))

                // Selected Items Row
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = if (isSwahili) "Samani na Vitu Vilivyochaguliwa:" else "Selected Furniture & Decor Items:",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = BrandNavy
                    )

                    if (allSelectedItems.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            allSelectedItems.forEach { item ->
                                Surface(
                                    color = BrandNavy.copy(alpha = 0.07f),
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, BrandNavy.copy(alpha = 0.15f))
                                ) {
                                    Text(
                                        text = item,
                                        color = BrandNavy,
                                        fontSize = 11.5.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Text(
                            text = if (isSwahili) "Hakuna samani iliyochaguliwa" else "No furniture items selected",
                            fontSize = 11.5.sp,
                            color = Color(0xFF94A3B8)
                        )
                    }
                }

                // Custom Photo Items (only show if uploadedItemPhotos is not empty)
                if (uploadedItemPhotos.isNotEmpty()) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = if (isSwahili) "Picha za Vitu Vyako (${uploadedItemPhotos.size}):" else "Your Custom Photo Items (${uploadedItemPhotos.size}):",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = BrandNavy
                        )

                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(uploadedItemPhotos.size) { idx ->
                                val item = uploadedItemPhotos[idx]
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(Color.White)
                                        .border(1.dp, BorderGray, RoundedCornerShape(8.dp))
                                        .padding(4.dp)
                                ) {
                                    RoomifyImage(
                                        url = ApiClient.resolveUrl(item.previewUrl),
                                        contentDescription = item.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.size(26.dp).clip(RoundedCornerShape(6.dp))
                                    )
                                    if (item.label.isNotBlank()) {
                                        Text(
                                            text = item.label,
                                            fontSize = 11.sp,
                                            fontWeight = FontWeight.Medium,
                                            color = BrandNavy,
                                            modifier = Modifier.padding(end = 4.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Custom Instructions Input
        OutlinedTextField(
            value = instructions,
            onValueChange = onInstructionsChange,
            label = { Text(if (isSwahili) "Maelezo ya Ziada kwa AI (Optional)" else "Additional Instructions for AI (Optional)") },
            placeholder = { Text(if (isSwahili) "Mfano: Weka kabati karibu na mlango..." else "e.g. Place wardrobe next to door, bed near window with soft warm lighting") },
            modifier = Modifier.fillMaxWidth().height(90.dp),
            shape = RoundedCornerShape(12.dp)
        )

        // One-Tap Quick Suggestion Chips directly under Additional Instructions
        val quickSuggestions = if (isSwahili) listOf(
            "Mwanga wa joto na utulivu",
            "Acha nafasi kubwa ya kutembea",
            "Bakiza sakafu na kuta za awali",
            "Samani za bei nafuu za hapa"
        ) else listOf(
            "Warm cozy lighting",
            "Maximize walking space",
            "Keep existing floor & walls",
            "Budget-friendly local furniture"
        )

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = if (isSwahili) "Mapendekezo ya Haraka:" else "Quick Suggestions:",
                fontSize = 11.5.sp,
                fontWeight = FontWeight.SemiBold,
                color = Color(0xFF64748B)
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                quickSuggestions.forEach { suggestion ->
                    Surface(
                        onClick = {
                            if (instructions.isBlank()) {
                                onInstructionsChange(suggestion)
                            } else if (!instructions.contains(suggestion)) {
                                onInstructionsChange("$instructions, $suggestion")
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        color = SurfaceBg,
                        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = null,
                                tint = BrandNavy,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = suggestion,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Medium,
                                color = BrandNavy
                            )
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// RESULT SCREEN WITH VARIATIONS & DOWNLOAD/SHARE ACTIONS
// ============================================================

@Composable
private fun ResultScreen(
    originalUrl: String?,
    result: AIRoomResponse,
    selectedStyle: String,
    selectedFurniture: List<String>,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI
    val uriHandler = LocalUriHandler.current

    val mainImage = result.generatedImageUrl?.takeIf { it.isNotBlank() } ?: originalUrl.orEmpty()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Main Visualizer Image Display
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color.Black,
            modifier = Modifier.fillMaxWidth().height(280.dp)
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                RoomifyImage(
                    url = ApiClient.resolveUrl(mainImage),
                    contentDescription = "AI Generated Room Layout",
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )

                Surface(
                    modifier = Modifier.align(Alignment.TopStart).padding(10.dp),
                    color = BrandNavy,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, tint = BrandAmber, modifier = Modifier.size(14.dp))
                        Text("AI Generated • $selectedStyle", color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // Action Buttons: Share on WhatsApp / Redesign
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onBack,
                modifier = Modifier.weight(1f).height(44.dp),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(Icons.Default.Refresh, null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isSwahili) "Badili Muundo" else "Redesign", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }

            Button(
                onClick = {
                    val msg = "Nimepanga chumba changu kwa AI Visualizer ya Roomify! Tazama muundo wa $selectedStyle: ${ApiClient.resolveUrl(mainImage)}"
                    uriHandler.openUri("https://wa.me/?text=${encodeQueryValue(msg)}")
                },
                modifier = Modifier.weight(1.2f).height(44.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF25D366))
            ) {
                Icon(Icons.Rounded.Chat, null, tint = Color.White, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(if (isSwahili) "Tuma WhatsApp" else "Share WhatsApp", fontWeight = FontWeight.Bold, fontSize = 12.5.sp, color = Color.White)
            }
        }
    }
}

private fun cleanAiError(rawMsg: String): String {
    return rawMsg
        .replace(Regex("HTTP \\d+"), "")
        .replace("RuntimeException:", "")
        .replace("Exception:", "")
        .trim()
}
