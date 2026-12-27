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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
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
import org.com.i18n.Language
import org.com.i18n.LocalLocalizationManager
import org.com.i18n.LocalRoomifyStrings
import org.com.model.AIRoomRequest
import org.com.model.AIRoomResponse
import org.com.model.ItemPhotoSpec
import org.com.model.LayoutVariation
import org.com.model.Room
import org.com.network.ApiClient
import org.com.network.RoomifyApi
import org.com.network.ServiceRequestApi

// Roomify Brand Navy color theme
private val BrandNavy = Color(0xFF142170)
private val BrandNavyDark = Color(0xFF0F174A)
private val BrandAmber = Color(0xFFD97706)
private val BorderGray = Color(0xFFE2E8F0)
private val SurfaceBg = Color(0xFFF8FAFC)

val sampleRoomPhotos = listOf(
    "https://images.unsplash.com/photo-1598928506311-c55ded91a20c?w=800",
    "https://images.unsplash.com/photo-1616594039964-ae9021a400a0?w=800",
    "https://images.unsplash.com/photo-1522771739844-6a9f6d5f14af?w=800",
    "https://images.unsplash.com/photo-1586023492125-27b2c045efd7?w=800"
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

@OptIn(ExperimentalMaterial3Api::class)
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

    val candidateImages = remember(room, availableRooms) {
        if (room != null && room.images.isNotEmpty()) {
            room.images
        } else {
            val fromRooms = availableRooms.flatMap { it.images }.filter { it.isNotBlank() }
            if (fromRooms.isNotEmpty()) fromRooms.take(8) else sampleRoomPhotos
        }
    }

    var currentStep by remember { mutableStateOf(1) }

    // Step 1 State
    var uploadedRoomPhotoUrl by remember { mutableStateOf<String?>(null) }
    var uploadedRoomPhotoBytes by remember { mutableStateOf<ByteArray?>(null) }
    var selectedImageUrl by remember {
        mutableStateOf(room?.images?.firstOrNull() ?: candidateImages.firstOrNull() ?: "")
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

    // Step 3 State
    var selectedStyle by remember { mutableStateOf(styleOptions.first()) }

    // Step 4 State (Light gray placeholders, initial empty)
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

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            color = Color.White
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.TopCenter
            ) {
                // Centered Container max-w-3xl (768.dp) on desktop
                Column(
                    modifier = Modifier
                        .widthIn(max = 768.dp)
                        .fillMaxWidth()
                        .fillMaxHeight()
                ) {
                    // Header Bar (Dark Navy Theme)
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(BrandNavy)
                            .padding(horizontal = 16.dp, vertical = 14.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close", tint = Color.White)
                            }
                            Spacer(Modifier.width(8.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "AI Room Visualizer",
                                    color = Color.White,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.Black,
                                    letterSpacing = 0.5.sp
                                )
                                Text(
                                    if (isSwahili) "Msaidizi wa Kuwaza Chumba Chako" else "Generative AI Interior Studio",
                                    color = BrandAmber,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (generationResult == null) {
                                Surface(
                                    color = Color.White.copy(alpha = 0.2f),
                                    shape = CircleShape
                                ) {
                                    Text(
                                        "$currentStep/5",
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }

                    // Main Content Body
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        if (generationResult != null) {
                            ResultScreen(
                                originalUrl = ApiClient.resolveUrl(uploadedRoomPhotoUrl ?: selectedImageUrl),
                                result = generationResult!!,
                                selectedStyle = selectedStyle,
                                selectedFurniture = buildList {
                                    if (selectedBedType != "None") add(selectedBedType)
                                    addAll(selectedFurniture)
                                },
                                onBack = { generationResult = null; currentStep = 5 },
                                onClose = onDismiss
                            )
                        } else {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .verticalScroll(rememberScrollState())
                                    .padding(horizontal = 20.dp, vertical = 18.dp),
                                verticalArrangement = Arrangement.spacedBy(20.dp)
                            ) {
                                when (currentStep) {
                                    1 -> Step1PhotoSelection(
                                        candidateImages = candidateImages,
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
                                            selectedImageUrl = candidateImages.firstOrNull() ?: ""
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
                                        selectedFurnitureCount = (if (selectedBedType != "None") 1 else 0) + selectedFurniture.size,
                                        uploadedItemsCount = uploadedItemPhotos.size,
                                        selectedStyle = selectedStyle,
                                        mode = generationMode,
                                        onModeChange = { generationMode = it },
                                        instructions = instructions,
                                        onInstructionsChange = { instructions = it }
                                    )
                                }

                                if (errorMessage != null) {
                                    Surface(
                                        color = Color(0xFFFEF2F2),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, Color(0xFFFECACA))
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(14.dp),
                                            verticalAlignment = Alignment.Top
                                        ) {
                                            Icon(
                                                Icons.Default.ErrorOutline,
                                                contentDescription = "Error",
                                                tint = Color(0xFFDC2626),
                                                modifier = Modifier.size(20.dp)
                                            )
                                            Spacer(Modifier.width(12.dp))
                                            Column(Modifier.weight(1f)) {
                                                Text(
                                                    "Couldn't generate room preview",
                                                    color = Color(0xFF991B1B),
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.sp
                                                )
                                                Spacer(Modifier.height(2.dp))
                                                Text(
                                                    cleanAiError(errorMessage!!),
                                                    color = Color(0xFFB91C1C),
                                                    fontSize = 12.sp,
                                                    lineHeight = 17.sp
                                                )
                                            }
                                            IconButton(
                                                onClick = { errorMessage = null },
                                                modifier = Modifier.size(24.dp)
                                            ) {
                                                Icon(
                                                    Icons.Default.Close,
                                                    contentDescription = "Dismiss",
                                                    tint = Color(0xFF991B1B),
                                                    modifier = Modifier.size(16.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Bottom Button Bar (Centered, max-w-3xl)
                    if (generationResult == null) {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            color = Color.White,
                            shadowElevation = 8.dp,
                            border = BorderStroke(1.dp, BorderGray)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp, vertical = 14.dp),
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                if (currentStep > 1) {
                                    OutlinedButton(
                                        onClick = { currentStep-- },
                                        modifier = Modifier.weight(1f).height(50.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, BrandNavy)
                                    ) {
                                        Text("BACK", fontWeight = FontWeight.Bold, color = BrandNavy)
                                    }
                                }

                                Button(
                                    onClick = {
                                        if (currentStep < 5) {
                                            currentStep++
                                        } else {
                                            isGenerating = true
                                            errorMessage = null
                                            scope.launch {
                                                try {
                                                    val activeFurnitureList = buildList {
                                                        if (selectedBedType != "None") add(selectedBedType)
                                                        addAll(selectedFurniture)
                                                    }
                                                    val request = AIRoomRequest(
                                                        sourceImageUrl = uploadedRoomPhotoUrl ?: selectedImageUrl,
                                                        furniture = activeFurnitureList,
                                                        style = selectedStyle,
                                                        roomWidth = roomWidth.toDoubleOrNull(),
                                                        roomLength = roomLength.toDoubleOrNull(),
                                                        ceilingHeight = ceilingHeight.toDoubleOrNull(),
                                                        additionalInstructions = if (generationMode == GenerationMode.CUSTOM) instructions else null,
                                                        mode = if (generationMode == GenerationMode.AUTOMATIC) "auto" else "custom",
                                                        variations = 3,
                                                        itemPhotos = uploadedItemPhotos.map { ItemPhotoSpec(url = it.remoteUrl, label = it.label) }
                                                    )
                                                    val response = RoomifyApi.visualizeRoom(request)
                                                    if (response.success && response.data != null) {
                                                        generationResult = response.data
                                                    } else {
                                                        errorMessage = response.message.ifBlank { "AI generation failed. Please try again." }
                                                    }
                                                } catch (e: Exception) {
                                                    errorMessage = e.message ?: "Connection error while contacting AI service."
                                                } finally {
                                                    isGenerating = false
                                                }
                                            }
                                        }
                                    },
                                    modifier = Modifier.weight(if (currentStep > 1) 2f else 1f).height(50.dp),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = BrandNavy),
                                    enabled = when (currentStep) {
                                        1 -> (uploadedRoomPhotoUrl != null || selectedImageUrl.isNotBlank())
                                        2 -> (selectedBedType != "None" || selectedFurniture.isNotEmpty())
                                        else -> true
                                    } && !isGenerating
                                ) {
                                    if (isGenerating) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            CircularProgressIndicator(color = Color.White, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                                            Spacer(Modifier.width(10.dp))
                                            Text("DESIGNING YOUR ROOM…", fontWeight = FontWeight.Bold, fontSize = 13.sp)
                                        }
                                    } else {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            if (currentStep == 5) {
                                                Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
                                                Spacer(Modifier.width(8.dp))
                                                Text(
                                                    if (generationMode == GenerationMode.AUTOMATIC) {
                                                        if (isSwahili) "PANGA OTOMATIKI" else "AUTO-GENERATE LAYOUTS"
                                                    } else "GENERATE AI ROOM",
                                                    fontWeight = FontWeight.Bold,
                                                    fontSize = 13.5.sp
                                                )
                                            } else {
                                                Text("NEXT STEP", fontWeight = FontWeight.Bold, fontSize = 13.5.sp)
                                                Spacer(Modifier.width(6.dp))
                                                Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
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

// ============================================================
// STEP 1: SELECT OR UPLOAD ROOM PHOTO
// ============================================================

@Composable
private fun Step1PhotoSelection(
    candidateImages: List<String>,
    selectedImageUrl: String,
    uploadedPhotoUrl: String?,
    uploadedPhotoBytes: ByteArray?,
    onSelectSample: (String) -> Unit,
    onPhotoUploaded: (String, ByteArray) -> Unit,
    onRemoveUploaded: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val platformContext = LocalPlatformContext.current
    var isUploading by remember { mutableStateOf(false) }

    val roomPhotoPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Single,
        onResult = { files ->
            files.firstOrNull()?.let { file ->
                isUploading = true
                scope.launch {
                    try {
                        val bytes = file.readByteArray(platformContext)
                        val fileName = file.getName(platformContext) ?: "room_photo.jpg"
                        val res = ServiceRequestApi().uploadPhoto(bytes, fileName)
                        val url = if (res.success && !res.data.isNullOrBlank()) res.data!! else "data:image/jpeg;base64,${bytes.encodeBase64()}"
                        onPhotoUploaded(url, bytes)
                    } catch (_: Exception) {
                    } finally {
                        isUploading = false
                    }
                }
            }
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("Step 1: Room Photo", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            Text("Upload your actual room photo or select a sample room template below", color = Color(0xFF64748B), fontSize = 13.sp)
        }

        // Dropzone / Upload Box
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .border(2.dp, if (uploadedPhotoUrl != null) BrandNavy else Color(0xFFCBD5E1), RoundedCornerShape(16.dp)),
            color = if (uploadedPhotoUrl != null) BrandNavy.copy(alpha = 0.04f) else SurfaceBg
        ) {
            if (uploadedPhotoUrl != null) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(200.dp)
                ) {
                    RoomifyImage(
                        url = ApiClient.resolveUrl(uploadedPhotoUrl),
                        contentDescription = "Uploaded Room Photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Surface(
                        color = Color.Black.copy(alpha = 0.65f),
                        shape = CircleShape,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .clickable { onRemoveUploaded() }
                    ) {
                        Icon(
                            Icons.Default.Close,
                            contentDescription = "Remove photo",
                            tint = Color.White,
                            modifier = Modifier.size(22.dp).padding(4.dp)
                        )
                    }
                    Surface(
                        color = BrandNavy,
                        shape = RoundedCornerShape(6.dp),
                        modifier = Modifier.align(Alignment.BottomStart).padding(10.dp)
                    ) {
                        Text(
                            "YOUR ROOM PHOTO",
                            color = Color.White,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { roomPhotoPicker.launch() }
                        .padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (isUploading) {
                        CircularProgressIndicator(color = BrandNavy, modifier = Modifier.size(32.dp))
                        Text("Uploading room photo…", fontSize = 13.sp, fontWeight = FontWeight.SemiBold, color = BrandNavy)
                    } else {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(BrandNavy.copy(alpha = 0.1f)),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Icons.Default.CloudUpload, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(26.dp))
                        }
                        Text("Upload Your Room Photo", fontSize = 15.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                        Text("Click to select JPG, PNG, or WebP photo of your room", fontSize = 12.sp, color = Color(0xFF64748B))
                    }
                }
            }
        }

        HorizontalDivider(color = BorderGray, modifier = Modifier.padding(vertical = 4.dp))

        Text("Or Choose a Sample Room Template", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BrandNavy)

        // Sample Room Grid (aspect-video / aspect-4/3, ContentScale.Crop)
        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.heightIn(max = 320.dp)
        ) {
            items(candidateImages) { imageUrl ->
                val fullUrl = ApiClient.resolveUrl(imageUrl)
                val isSelected = (uploadedPhotoUrl == null && selectedImageUrl == imageUrl)
                Box(
                    modifier = Modifier
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(14.dp))
                        .border(
                            width = if (isSelected) 3.dp else 1.dp,
                            color = if (isSelected) BrandNavy else BorderGray,
                            shape = RoundedCornerShape(14.dp)
                        )
                        .clickable { onSelectSample(imageUrl) }
                ) {
                    RoomifyImage(
                        url = fullUrl,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (isSelected) {
                        Surface(
                            modifier = Modifier.align(Alignment.TopEnd).padding(6.dp),
                            color = BrandNavy,
                            shape = CircleShape
                        ) {
                            Icon(Icons.Default.Check, null, tint = Color.White, modifier = Modifier.size(16.dp).padding(2.dp))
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
                        val targetFiles = files.take(5 - uploadedItemPhotos.size)
                        val newItems = mutableListOf<UploadedItemPhoto>()
                        for (file in targetFiles) {
                            val bytes = file.readByteArray(platformContext)
                            val fileName = file.getName(platformContext) ?: "item_photo.jpg"
                            val res = ServiceRequestApi().uploadPhoto(bytes, fileName)
                            val url = if (res.success && !res.data.isNullOrBlank()) res.data!! else "data:image/jpeg;base64,${bytes.encodeBase64()}"
                            newItems.add(
                                UploadedItemPhoto(
                                    id = fileName + "_" + bytes.size,
                                    previewUrl = url,
                                    remoteUrl = url,
                                    label = "Item"
                                )
                            )
                        }
                        onAddItemPhotos(newItems)
                    } catch (_: Exception) {
                    } finally {
                        isUploadingItems = false
                    }
                }
            }
        }
    )

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("Step 2: Select Furniture & Items", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            Text("Choose furniture pieces and upload photos of items you already own", color = Color(0xFF64748B), fontSize = 13.sp)
        }

        // Single-Select Bed Group
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Bed Type (Select One)", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                bedOptions.forEach { option ->
                    val isSelected = selectedBedType == option
                    FilterChip(
                        selected = isSelected,
                        onClick = { onSelectBedType(option) },
                        label = { Text(option, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandNavy,
                            selectedLabelColor = Color.White,
                            containerColor = SurfaceBg,
                            labelColor = Color(0xFF334155)
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = BorderGray)

        // Multi-Select Furniture Chips
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Additional Furniture & Decor", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                otherFurnitureOptions.forEach { item ->
                    val isSelected = item in selectedFurniture
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleFurniture(item) },
                        label = { Text(item, fontSize = 12.sp) },
                        shape = RoundedCornerShape(10.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = BrandNavy.copy(alpha = 0.12f),
                            selectedLabelColor = BrandNavy,
                            containerColor = SurfaceBg,
                            labelColor = Color(0xFF475569)
                        )
                    )
                }
            }
        }

        HorizontalDivider(color = BorderGray)

        // Optional Upload Specific Item Photos Section
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Upload Specific Item Photos (Optional)", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                    Text("Upload photos of items you already own or want to place (e.g., TV, Sofa, Bed, Wardrobe).", fontSize = 12.sp, color = Color(0xFF64748B))
                }
                if (uploadedItemPhotos.size < 5) {
                    OutlinedButton(
                        onClick = { itemPhotoPicker.launch() },
                        shape = RoundedCornerShape(10.dp),
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add Photos", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (isUploadingItems) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    CircularProgressIndicator(color = BrandNavy, strokeWidth = 2.dp, modifier = Modifier.size(18.dp))
                    Text("Uploading item photos…", fontSize = 12.sp, color = BrandNavy)
                }
            }

            if (uploadedItemPhotos.isNotEmpty()) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    items(uploadedItemPhotos.size) { idx ->
                        val item = uploadedItemPhotos[idx]
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderGray)
                        ) {
                            Column(
                                modifier = Modifier.width(100.dp).padding(6.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Box(modifier = Modifier.size(88.dp).clip(RoundedCornerShape(8.dp))) {
                                    RoomifyImage(
                                        url = ApiClient.resolveUrl(item.previewUrl),
                                        contentDescription = item.label,
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.fillMaxSize()
                                    )
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.65f),
                                        shape = CircleShape,
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(4.dp)
                                            .clickable { onRemoveItemPhoto(idx) }
                                    ) {
                                        Icon(
                                            Icons.Default.Close,
                                            contentDescription = "Remove item photo",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp).padding(3.dp)
                                        )
                                    }
                                }

                                BasicTextField(
                                    value = item.label,
                                    onValueChange = { onUpdateItemLabel(idx, it) },
                                    singleLine = true,
                                    textStyle = TextStyle(color = BrandNavy, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center),
                                    cursorBrush = SolidColor(BrandNavy),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(SurfaceBg, RoundedCornerShape(6.dp))
                                        .padding(vertical = 3.dp, horizontal = 4.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// STEP 3: SELECT INTERIOR STYLE (2-Column Grid on Desktop)
// ============================================================

@Composable
private fun Step3StyleSelection(
    selectedStyle: String,
    onSelectStyle: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Column {
            Text("Step 3: Select Interior Style", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            Text("Choose an aesthetic theme for your room arrangement", color = Color(0xFF64748B), fontSize = 13.sp)
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(2),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.heightIn(max = 340.dp)
        ) {
            items(styleOptions) { style ->
                val meta = styleMetaMap[style]
                val isSelected = selectedStyle == style
                Surface(
                    onClick = { onSelectStyle(style) },
                    modifier = Modifier.fillMaxWidth(),
                    color = if (isSelected) BrandNavy.copy(alpha = 0.08f) else Color.White,
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(if (isSelected) 2.dp else 1.dp, if (isSelected) BrandNavy else BorderGray)
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(if (isSelected) BrandNavy else SurfaceBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                meta?.icon ?: Icons.Default.AutoAwesome,
                                contentDescription = null,
                                tint = if (isSelected) Color.White else BrandNavy,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(Modifier.width(10.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(style, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = BrandNavy)
                            if (meta != null) {
                                Text(meta.description, color = Color(0xFF64748B), fontSize = 11.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}

// ============================================================
// STEP 4: ROOM DIMENSIONS (3-Column Row, Light Placeholders)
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
    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("Step 4: Room Dimensions (Optional)", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            Text("Providing dimensions helps AI accurately scale and position furniture", color = Color(0xFF64748B), fontSize = 13.sp)
        }

        // Clean 3-Column Row for Width, Length, Ceiling Height
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedTextField(
                value = width,
                onValueChange = { onWidthChange(it.filter { c -> c.isDigit() || c == '.' }) },
                label = { Text("Width (m)", fontSize = 12.sp) },
                placeholder = { Text("4.0", color = Color(0xFF94A3B8)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = length,
                onValueChange = { onLengthChange(it.filter { c -> c.isDigit() || c == '.' }) },
                label = { Text("Length (m)", fontSize = 12.sp) },
                placeholder = { Text("4.5", color = Color(0xFF94A3B8)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )

            OutlinedTextField(
                value = height,
                onValueChange = { onHeightChange(it.filter { c -> c.isDigit() || c == '.' }) },
                label = { Text("Ceiling (m)", fontSize = 12.sp) },
                placeholder = { Text("2.8", color = Color(0xFF94A3B8)) },
                singleLine = true,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp)
            )
        }

        Surface(
            color = SurfaceBg,
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, BorderGray)
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(Icons.Default.Info, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text("Dimensions are completely optional. AI will generate realistic proportions automatically if left blank.", fontSize = 12.sp, color = Color(0xFF475569))
            }
        }
    }
}

// ============================================================
// STEP 5: AUTOMATIC MODE VS CUSTOM INSTRUCTIONS & GENERATE
// ============================================================

@Composable
private fun Step5ModeAndGenerate(
    selectedRoomPreview: String,
    selectedFurnitureCount: Int,
    uploadedItemsCount: Int,
    selectedStyle: String,
    mode: GenerationMode,
    onModeChange: (GenerationMode) -> Unit,
    instructions: String,
    onInstructionsChange: (String) -> Unit
) {
    val isSwahili = LocalLocalizationManager.current.currentLanguage == Language.SWAHILI

    Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
        Column {
            Text("Step 5: Review & Generate", fontSize = 18.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
            Text("Select generation mode and review your choices before AI room creation", color = Color(0xFF64748B), fontSize = 13.sp)
        }

        // Selection Summary Strip
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(14.dp),
            color = BrandNavy.copy(alpha = 0.05f),
            border = BorderStroke(1.dp, BrandNavy.copy(alpha = 0.18f))
        ) {
            Row(
                modifier = Modifier.padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(modifier = Modifier.size(48.dp).clip(RoundedCornerShape(8.dp))) {
                    RoomifyImage(
                        url = ApiClient.resolveUrl(selectedRoomPreview),
                        contentDescription = "Room Preview",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text("Configuration Summary", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = BrandNavy)
                    Text(
                        "$selectedFurnitureCount furniture pieces • $uploadedItemsCount item photos • $selectedStyle style",
                        fontSize = 11.5.sp,
                        color = Color(0xFF334155),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 2-Option Generation Mode Toggle
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text("Select Generation Mode", fontSize = 13.5.sp, fontWeight = FontWeight.Bold, color = BrandNavy)

            Surface(
                onClick = { onModeChange(GenerationMode.AUTOMATIC) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (mode == GenerationMode.AUTOMATIC) BrandNavy.copy(alpha = 0.08f) else Color.White,
                border = BorderStroke(if (mode == GenerationMode.AUTOMATIC) 2.dp else 1.dp, if (mode == GenerationMode.AUTOMATIC) BrandNavy else BorderGray)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = mode == GenerationMode.AUTOMATIC,
                        onClick = { onModeChange(GenerationMode.AUTOMATIC) },
                        colors = RadioButtonDefaults.colors(selectedColor = BrandNavy)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isSwahili) "Automatic (Panga Haraka — Mipango Mingi)" else "Automatic (Fast — Multiple Layouts)",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = BrandNavy
                        )
                        Text(
                            "AI will automatically generate 3 different layout arrangements (e.g., Space-Saving, Balanced, Cozy) for quick comparison.",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }

            Surface(
                onClick = { onModeChange(GenerationMode.CUSTOM) },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = if (mode == GenerationMode.CUSTOM) BrandNavy.copy(alpha = 0.08f) else Color.White,
                border = BorderStroke(if (mode == GenerationMode.CUSTOM) 2.dp else 1.dp, if (mode == GenerationMode.CUSTOM) BrandNavy else BorderGray)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    RadioButton(
                        selected = mode == GenerationMode.CUSTOM,
                        onClick = { onModeChange(GenerationMode.CUSTOM) },
                        colors = RadioButtonDefaults.colors(selectedColor = BrandNavy)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (isSwahili) "Custom Instructions (Maelekezo Yako)" else "Custom Instructions",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = BrandNavy
                        )
                        Text(
                            "Specify exact positions, window clearance, or specific layout requests.",
                            fontSize = 12.sp,
                            color = Color(0xFF64748B)
                        )
                    }
                }
            }
        }

        // Custom Textarea (Revealed in Custom Mode)
        if (mode == GenerationMode.CUSTOM) {
            OutlinedTextField(
                value = instructions,
                onValueChange = onInstructionsChange,
                placeholder = { Text("e.g. Keep the window clear and put the study desk close to natural light.", color = Color(0xFF94A3B8), fontSize = 13.sp) },
                modifier = Modifier.fillMaxWidth().height(120.dp),
                shape = RoundedCornerShape(14.dp)
            )
        }
    }
}

// ============================================================
// RESULTS SCREEN & FAST ARRANGEMENT SWITCHER
// ============================================================

@Composable
private fun ResultScreen(
    originalUrl: String,
    result: AIRoomResponse,
    selectedStyle: String,
    selectedFurniture: List<String>,
    onBack: () -> Unit,
    onClose: () -> Unit
) {
    val uriHandler = LocalUriHandler.current
    var savedToast by remember { mutableStateOf(false) }

    val layouts = remember(result, selectedStyle, selectedFurniture) {
        if (result.layouts.isNotEmpty()) {
            result.layouts
        } else {
            val mainUrl = if (!result.generatedImageUrl.isNullOrBlank()) ApiClient.resolveUrl(result.generatedImageUrl)
            else buildClientFallbackRenderUrl(selectedStyle, selectedFurniture, 123)
            listOf(
                LayoutVariation("l1", "Layout 1 (Space-Saving)", mainUrl, "Optimized for maximum floor clearance"),
                LayoutVariation("l2", "Layout 2 (Balanced)", buildClientFallbackRenderUrl(selectedStyle, selectedFurniture, 456), "Centered arrangement for natural flow"),
                LayoutVariation("l3", "Layout 3 (Cozy)", buildClientFallbackRenderUrl(selectedStyle, selectedFurniture, 789), "Inviting arrangement near natural light")
            )
        }
    }

    var selectedLayoutIndex by remember { mutableStateOf(0) }
    val activeLayout = layouts.getOrNull(selectedLayoutIndex) ?: layouts.first()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text("AI Room Visualization", fontSize = 20.sp, fontWeight = FontWeight.Black, color = BrandNavy)
                Text("Generated layout preview for your room", fontSize = 12.sp, color = Color(0xFF64748B))
            }
            OutlinedButton(
                onClick = onBack,
                shape = RoundedCornerShape(10.dp),
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
            ) {
                Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text("Try Another Arrangement", fontSize = 11.5.sp, fontWeight = FontWeight.Bold)
            }
        }

        // Fast Arrangement Switcher Tabs (Layout 1, Layout 2, Layout 3)
        Surface(
            color = SurfaceBg,
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderGray)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                layouts.forEachIndexed { idx, layout ->
                    val isSelected = selectedLayoutIndex == idx
                    Surface(
                        onClick = { selectedLayoutIndex = idx },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(10.dp),
                        color = if (isSelected) BrandNavy else Color.Transparent
                    ) {
                        Text(
                            layout.name,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else Color(0xFF475569),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp)
                        )
                    }
                }
            }
        }

        // Before & After Interactive Slider View
        if (originalUrl.isNotBlank()) {
            BeforeAfterSlider(
                beforeUrl = originalUrl,
                afterUrl = activeLayout.imageUrl,
                modifier = Modifier.fillMaxWidth().height(320.dp)
            )
            Text(
                "Drag handle left or right to compare Before & After layout",
                fontSize = 11.5.sp,
                color = Color(0xFF64748B),
                modifier = Modifier.fillMaxWidth(),
                textAlign = TextAlign.Center
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(320.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFFF1F5F9))
            ) {
                RoomifyImage(
                    url = activeLayout.imageUrl,
                    contentDescription = activeLayout.name,
                    modifier = Modifier.fillMaxSize(),
                    contentScale = ContentScale.Crop
                )
            }
        }

        // AI Interior Design Plan Card
        Surface(
            color = BrandNavy.copy(alpha = 0.05f),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, BrandNavy.copy(alpha = 0.14f))
        ) {
            Column(Modifier.padding(16.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = BrandNavy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("AI Interior Design Plan", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = BrandNavy)
                }
                Spacer(Modifier.height(10.dp))
                FormattedAiRecommendation(
                    raw = result.recommendation ?: "This layout optimizes space while maintaining warmth and natural flow."
                )
            }
        }

        if (savedToast) {
            Surface(
                color = Color(0xFFDCFCE7),
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, Color(0xFF86EFAC))
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Color(0xFF15803D), modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "Visualization opened in browser tab for saving or sharing.",
                        color = Color(0xFF166534),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        // Action Buttons
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            Button(
                onClick = {
                    savedToast = true
                    try { uriHandler.openUri(activeLayout.imageUrl) } catch (_: Exception) {}
                },
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandAmber, contentColor = Color.White)
            ) {
                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text("SAVE IMAGE", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }

            Button(
                onClick = onClose,
                modifier = Modifier.weight(1f).height(48.dp),
                shape = RoundedCornerShape(12.dp),
                colors = ButtonDefaults.buttonColors(containerColor = BrandNavy)
            ) {
                Text("DONE", fontWeight = FontWeight.Bold, fontSize = 12.5.sp)
            }
        }
    }
}

@Composable
private fun FormattedAiRecommendation(raw: String) {
    val lines = remember(raw) { raw.lines().map { it.trim() }.filter { it.isNotEmpty() } }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        lines.forEach { line ->
            when {
                line.startsWith("#") -> {
                    val headingText = line.trimStart('#').trim().replace("**", "")
                    Text(
                        text = headingText,
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 14.sp,
                        color = BrandNavy,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }
                line.firstOrNull()?.isDigit() == true && line.contains(".") -> {
                    val numPart = line.substringBefore(".").trim()
                    val bodyPart = line.substringAfter(".").trim()
                    Surface(
                        color = Color.White,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, BorderGray)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(BrandNavy),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(numPart, color = Color.White, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            }
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = parseBoldInline(bodyPart),
                                fontSize = 12.5.sp,
                                lineHeight = 18.sp,
                                color = Color(0xFF1E293B),
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
                line.startsWith("- ") || line.startsWith("* ") -> {
                    val bodyPart = line.drop(2).trim()
                    Row(verticalAlignment = Alignment.Top) {
                        Text("•", color = BrandNavy, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = parseBoldInline(bodyPart),
                            fontSize = 12.5.sp,
                            lineHeight = 18.sp,
                            color = Color(0xFF1E293B)
                        )
                    }
                }
                else -> {
                    Text(
                        text = parseBoldInline(line),
                        fontSize = 13.sp,
                        lineHeight = 19.sp,
                        color = Color(0xFF334155)
                    )
                }
            }
        }
    }
}

private fun parseBoldInline(text: String) = buildAnnotatedString {
    val parts = text.split("**")
    parts.forEachIndexed { idx, segment ->
        if (idx % 2 == 1) {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold, color = Color(0xFF0F172A))) {
                append(segment)
            }
        } else {
            append(segment)
        }
    }
}

private fun buildClientFallbackRenderUrl(style: String, furniture: List<String>, seedValue: Int = 123): String {
    val items = if (furniture.isNotEmpty()) furniture.joinToString(", ") else "double bed, wardrobe, sofa, curtains"
    val cleanPrompt = "Photorealistic interior design photograph of a $style bedroom furnished with $items, warm lighting, wide angle lens"
        .replace(" ", "%20")
        .replace(",", "%2C")
    val seed = kotlin.math.abs((style + items).hashCode() + seedValue) % 99999
    return "https://image.pollinations.ai/prompt/$cleanPrompt?width=768&height=512&nologo=true&model=turbo&seed=$seed"
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FlowRow(
    modifier: Modifier = Modifier,
    horizontalArrangement: Arrangement.Horizontal = Arrangement.Start,
    verticalArrangement: Arrangement.Vertical = Arrangement.Top,
    content: @Composable () -> Unit
) {
    androidx.compose.foundation.layout.FlowRow(
        modifier = modifier,
        horizontalArrangement = horizontalArrangement,
        verticalArrangement = verticalArrangement
    ) {
        content()
    }
}

private fun cleanAiError(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.contains("\"status\": \"PERMISSION_DENIED\"") || trimmed.contains("ACCESS_DENIED")) {
        return "Gemini API access is denied for the server's API key (HTTP 403). Enable the Generative Language API in Google Cloud / AI Studio or replace GEMINI_API_KEY."
    }
    val brace = trimmed.indexOf('{')
    val head = if (brace > 0) trimmed.substring(0, brace).trim().trimEnd(':') else trimmed
    return head.removePrefix("AI Generation failed:").trim().ifBlank {
        "AI service is temporarily unavailable. Please try again."
    }
}
