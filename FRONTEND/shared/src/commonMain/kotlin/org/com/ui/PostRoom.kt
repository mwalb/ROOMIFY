package org.com.ui

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.picker.FilePickerFileType
import com.mohamedrejeb.calf.picker.FilePickerSelectionMode
import com.mohamedrejeb.calf.picker.rememberFilePickerLauncher
import org.com.data.TanzaniaLocations
import org.com.model.*
import org.com.i18n.LocalRoomifyStrings
import org.com.ui.components.LocationPickerModal
import org.com.ui.components.RoomifyImage
import org.com.ui.postroom.BuildingFloorSpec
import org.com.ui.postroom.BuildingStep1Basics
import org.com.ui.postroom.BuildingStep2FloorsAndUnits
import org.com.ui.postroom.BuildingStep3RoomTypeDetails
import org.com.ui.postroom.BuildingStep4MediaReview
import org.com.ui.postroom.CategoryDetails
import org.com.ui.postroom.UploadItemStatus
import org.com.ui.postroom.UploadProgressItem
import org.com.ui.theme.RoomifyMotion
import org.com.ui.theme.pressScale
import org.com.util.CurrencyUtils
import kotlin.math.roundToInt

private val PrimaryNavy = Color(0xFF142170)
private val PrimaryBlue = Color(0xFF1E3A8A)
private val AccentGold = Color(0xFFF59E0B)
private val SuccessGreen = Color(0xFF10B981)
private val SurfaceBg = Color(0xFFF8FAFC)
private val BorderMuted = Color(0xFFE2E8F0)
private val TextDark = Color(0xFF0F172A)
private val TextMuted = Color(0xFF64748B)

enum class LocationInputMode { MAP, MANUAL }
enum class PostMode { SINGLE, BUILDING }

enum class LocationResolvingState {
    NONE,
    PENDING,
    RESOLVED,
    FAILED,
    GPS_ERROR
}

data class PropertyFormState(
    val currentStep: Int = 0,
    val postMode: PostMode = PostMode.SINGLE,
    val propertyName: String = "",
    val roomId: Long? = null,
    val isEditing: Boolean = false,
    val ownerName: String = "",
    val locationMode: LocationInputMode = if (isMapTabSupported()) LocationInputMode.MAP else LocationInputMode.MANUAL,
    val manualAddress: String = "",
    val latitude: String = "-6.7924",
    val longitude: String = "39.2083",
    val selectedAddress: String = "No location selected",
    val locationResolvingState: LocationResolvingState = LocationResolvingState.RESOLVED,
    val locationErrorMessage: String? = null,
    val title: String = "",
    val description: String = "",
    val price: String = "", // monthly rent in TZS
    val defaultRent: String = "",
    val propertyType: String = "Single Room",
    val category: String = "Single Room", // 6 categories
    val region: String = "Dar es Salaam",
    val district: String = "Kinondoni",
    val mtaa: String = "",
    val distanceFromRoad: String = "50", // in meters
    val advanceMonths: Int = 6, // 1, 3, 6, 12, or custom
    val customAdvanceMonths: String = "",
    val isCustomAdvance: Boolean = false,
    val unitLabel: String = "",
    val hasViewingFee: Boolean? = false,
    val viewingFee: String = "", // in TZS
    val ownerAuthorized: Boolean = false,

    // Step 3: Dynamic Category Constraints
    val singleRoomSharedToiletRatio: String? = null,
    val singleRoomElectricity: String? = null,
    val singleRoomGateCurfew: String? = null,

    val selfContainedIndependentLuku: Boolean? = null,
    val selfContainedTilesAndGypsum: Boolean? = null,
    val selfContainedWardrobe: Boolean? = null,
    val selfContainedWaterBackup: Boolean? = null,
    val selfContainedIsFenced: Boolean? = null,
    val selfContainedParking: Boolean? = null,

    val roomSittingIndependentLuku: Boolean? = null,
    val roomSittingSeparateKitchen: Boolean? = null,
    val roomSittingToiletsCount: String = "1",
    val roomSittingIsFenced: Boolean? = null,
    val roomSittingParking: Boolean? = null,

    val apartmentBedrooms: String = "2",
    val apartmentBathrooms: String = "1",
    val apartmentFurnishing: String? = null,

    val houseBedrooms: String = "3",
    val houseMasterBedrooms: String = "1",
    val houseIsStandalone: Boolean? = null,
    val houseServantQuarter: Boolean? = null,
    val houseParkingCapacity: String = "2",
    val houseIndependentLuku: Boolean? = null,

    val officeSpaceType: String? = null,
    val officeElectricityPhase: String? = null,
    val officeFacesMainRoad: Boolean? = null,
    val officePrivateToilet: Boolean? = null,
    val officePriceIncludesTax: Boolean? = null,

    // Validation
    val step1Errors: Map<String, String> = emptyMap(),
    val step2Errors: Map<String, String> = emptyMap(),
    val showValidationErrors: Boolean = false,

    // Common listing metadata
    val rooms: String = "1",
    val bathrooms: String = "1",
    val area: String = "",
    val maxGuests: String = "1",
    val selectedAmenities: Set<String> = emptySet(),
    val rules: String = "",
    val contactPhone: String = "",
    val contactEmail: String = "",
    val images: List<KmpFile> = emptyList(),
    val existingImages: List<String> = emptyList(),
    val video: KmpFile? = null,
    val existingVideo: String? = null,
    val contract: KmpFile? = null,
    val existingContract: String? = null,
    val videoSelected: Boolean = false,
    val contractSelected: Boolean = false,
    val uploadProgress: Float = 0f,
    val uploadStatusMessage: String? = null,
    val imagesUploaded: Boolean = false,
    val videoUploaded: Boolean = false,
    val contractUploaded: Boolean = false,
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,

    // Unified Building Mode & Individual Unit Management
    val numFloors: String = "1",
    val buildingFloors: List<BuildingFloorSpec> = listOf(BuildingFloorSpec(floorNumber = 1)),
    val categoryDetails: Map<String, CategoryDetails> = emptyMap(),
    val generatedUnits: List<Room> = emptyList(),
    val unitImages: Map<Int, List<KmpFile>> = emptyMap(),
    val selectedUnits: Set<Int> = emptySet(),
    val unitSearchQuery: String = "",
    val unitFilterFloor: Int? = null,
    val unitFilterStatus: String? = null,
    val editingUnitIndex: Int? = null,
    val editingUnit: Room? = null,
    val showEditUnitModal: Boolean = false,
    val isDraft: Boolean = false,
    val draftPropertyId: Long? = null,
    val savedBuildingUnitIds: List<Long> = emptyList(),
    val uploadedUnitImageIndices: Set<Int> = emptySet(),
    val hasPendingUploadRetry: Boolean = false,
    val uploadItems: List<UploadProgressItem> = emptyList()
) {
    val isSuccess: Boolean get() = successMessage != null
}

data class CategoryDisplayItem(
    val title: String,
    val swahiliTitle: String,
    val subtitle: String,
    val icon: ImageVector
)

private val categoryList = listOf(
    CategoryDisplayItem("Single Room", "Chumba Kimoja", "Huduma za pamoja (Shared)", Icons.Rounded.Bed),
    CategoryDisplayItem("Self-Contained", "Chumba Master", "Choo na bafu ndani (En-suite)", Icons.Rounded.Bathtub),
    CategoryDisplayItem("Room & Sitting Room", "Sebule na Chumba", "Sebule, chumba na jiko", Icons.Rounded.Weekend),
    CategoryDisplayItem("Apartment", "Fleti / Ghorofa", "Nyumba ya fleti ya kisasa", Icons.Rounded.Apartment),
    CategoryDisplayItem("House", "Nyumba Nzima", "Nyumba inayojitegemea (Compound)", Icons.Rounded.Home),
    CategoryDisplayItem("Office / Frame", "Fremu / Ofisi", "Fremu ya biashara au ofisi", Icons.Rounded.Storefront)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PostRoom(
    state: PropertyFormState,
    onPostModeChange: (PostMode) -> Unit = {},
    onPropertyNameChange: (String) -> Unit = {},
    onUnitLabelChange: (String) -> Unit = {},
    onCustomAdvanceMonthsChange: (String) -> Unit = {},
    onNumFloorsChange: (String) -> Unit = {},
    onUpdateFloorPrefix: (Int, String) -> Unit = { _, _ -> },
    onAddFloorRoomType: (Int) -> Unit = {},
    onUpdateFloorRoomType: (Int, String, String?, Int?, String?) -> Unit = { _, _, _, _, _ -> },
    onRemoveFloorRoomType: (Int, String) -> Unit = { _, _ -> },
    onCopyFloor1ToAllFloors: () -> Unit = {},
    onUpdateCategoryDetails: (String, (CategoryDetails) -> CategoryDetails) -> Unit = { _, _ -> },
    onUnitSearchQueryChange: (String) -> Unit = {},
    onUnitFilterFloorChange: (Int?) -> Unit = {},
    onToggleUnitSelection: (Int) -> Unit = {},
    onSelectAllUnits: () -> Unit = {},
    onClearUnitSelection: () -> Unit = {},
    onBulkUpdateUnits: (String?, String?, String?) -> Unit = { _, _, _ -> },
    onDeleteSelectedUnits: () -> Unit = {},
    onUnitImagesSelected: (Int, List<KmpFile>) -> Unit = { _, _ -> },
    onOpenEditUnitModal: (Int) -> Unit = {},
    onUpdateIndividualUnit: (Int, Room) -> Unit = { _, _ -> },
    onCloseEditUnitModal: () -> Unit = {},
    onAddSingleCustomUnit: (String, String, Double, Int) -> Unit = { _, _, _, _ -> },
    onDeleteUnitAt: (Int) -> Unit = {},
    onLocationModeChange: (LocationInputMode) -> Unit = {},
    onManualAddressChange: (String) -> Unit = {},
    onLatitudeChange: (String) -> Unit = {},
    onLongitudeChange: (String) -> Unit = {},
    onTitleChange: (String) -> Unit = {},
    onDescriptionChange: (String) -> Unit = {},
    onPriceChange: (String) -> Unit = {},
    onDefaultRentChange: (String) -> Unit = {},
    onPropertyTypeChange: (String) -> Unit = {},
    onRoomsChange: (String) -> Unit = {},
    onBathroomsChange: (String) -> Unit = {},
    onAreaChange: (String) -> Unit = {},
    onMaxGuestsChange: (String) -> Unit = {},
    onToggleAmenity: (String) -> Unit = {},
    onRulesChange: (String) -> Unit = {},
    onContactPhoneChange: (String) -> Unit = {},
    onContactEmailChange: (String) -> Unit = {},
    onLocationSelected: (AddressResult) -> Unit = {},
    onClearLocation: () -> Unit = {},
    onImagesSelected: (List<KmpFile>) -> Unit = {},
    onRemoveImageAt: (Int) -> Unit = {},
    onSetCoverImage: (Int) -> Unit = {},
    onChooseMode: ((PostMode) -> Unit)? = null,
    onVideoSelected: (KmpFile) -> Unit = {},
    onContractSelected: (KmpFile) -> Unit = {},
    onRemoveImages: () -> Unit = {},
    onRemoveVideo: () -> Unit = {},
    onRemoveContract: () -> Unit = {},
    onSubmit: () -> Unit = {},
    onRetryUpload: () -> Unit = onSubmit,
    onSaveDraft: () -> Unit = {},
    onSuccessDismissed: () -> Unit = {},
    onErrorDismissed: () -> Unit = {},
    onBack: () -> Unit = {},

    // Wizard-specific actions
    onCategorySelected: (String) -> Unit = onPropertyTypeChange,
    onRegionSelected: (String) -> Unit = {},
    onDistrictSelected: (String) -> Unit = {},
    onMtaaSelected: (String) -> Unit = {},
    onDistanceFromRoadChanged: (String) -> Unit = {},
    onAdvanceMonthsSelected: (Int) -> Unit = {},
    onHasViewingFeeChanged: (Boolean) -> Unit = {},
    onViewingFeeChanged: (String) -> Unit = {},
    onOwnerAuthorizedChanged: (Boolean) -> Unit = {},
    onStepChanged: (Int) -> Unit = {},

    // Dynamic Actions
    onSingleRoomSharedToiletRatio: (String) -> Unit = {},
    onSingleRoomElectricity: (String) -> Unit = {},
    onSingleRoomGateCurfew: (String) -> Unit = {},

    onSelfContainedIndependentLuku: (Boolean) -> Unit = {},
    onSelfContainedTilesAndGypsum: (Boolean) -> Unit = {},
    onSelfContainedWardrobe: (Boolean) -> Unit = {},
    onSelfContainedWaterBackup: (Boolean) -> Unit = {},
    onSelfContainedIsFenced: (Boolean) -> Unit = {},
    onSelfContainedParking: (Boolean) -> Unit = {},

    onRoomSittingIndependentLuku: (Boolean) -> Unit = {},
    onRoomSittingSeparateKitchen: (Boolean) -> Unit = {},
    onRoomSittingToiletsCount: (String) -> Unit = {},
    onRoomSittingIsFenced: (Boolean) -> Unit = {},
    onRoomSittingParking: (Boolean) -> Unit = {},

    onApartmentBedrooms: (String) -> Unit = {},
    onApartmentBathrooms: (String) -> Unit = {},
    onApartmentFurnishing: (String) -> Unit = {},

    onHouseBedrooms: (String) -> Unit = {},
    onHouseMasterBedrooms: (String) -> Unit = {},
    onHouseIsStandalone: (Boolean) -> Unit = {},
    onHouseServantQuarter: (Boolean) -> Unit = {},
    onHouseParkingCapacity: (String) -> Unit = {},
    onHouseIndependentLuku: (Boolean) -> Unit = {},

    onOfficeSpaceType: (String) -> Unit = {},
    onOfficeElectricityPhase: (String) -> Unit = {},
    onOfficeFacesMainRoad: (Boolean) -> Unit = {},
    onOfficePrivateToilet: (Boolean) -> Unit = {},
    onOfficePriceIncludesTax: (Boolean) -> Unit = {}
) {
    val strings = LocalRoomifyStrings.current
    val scrollState = rememberScrollState()

    val imagesPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { onImagesSelected(it) }
    )

    val videoPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Video,
        selectionMode = FilePickerSelectionMode.Single,
        onResult = { files -> files.firstOrNull()?.let { onVideoSelected(it) } }
    )

    val contractPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.All,
        selectionMode = FilePickerSelectionMode.Single,
        onResult = { files -> files.firstOrNull()?.let { onContractSelected(it) } }
    )

    var pendingUnitPhotoIndex by remember { mutableStateOf<Int?>(null) }
    val unitImagesPicker = rememberFilePickerLauncher(
        type = FilePickerFileType.Image,
        selectionMode = FilePickerSelectionMode.Multiple,
        onResult = { files ->
            val targetIdx = pendingUnitPhotoIndex
            if (targetIdx != null && files.isNotEmpty()) {
                onUnitImagesSelected(targetIdx, files)
            }
            pendingUnitPhotoIndex = null
        }
    )

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceBg),
        contentAlignment = Alignment.TopCenter
    ) {
        val screenWidth = maxWidth
        val isExpanded = screenWidth >= 900.dp
        val isMedium = screenWidth in 600.dp..899.dp

        val containerModifier = when {
            isExpanded -> Modifier.widthIn(max = 960.dp).padding(vertical = 24.dp)
            isMedium -> Modifier.widthIn(max = 740.dp).padding(vertical = 16.dp)
            else -> Modifier.fillMaxSize().padding(horizontal = 0.dp)
        }

        val totalSteps = if (state.postMode == PostMode.SINGLE) 3 else 4

        Column(
            modifier = containerModifier
                .fillMaxHeight()
                .clip(if (isExpanded || isMedium) RoundedCornerShape(20.dp) else RoundedCornerShape(0.dp))
                .background(Color.White)
        ) {
            // Header
            WizardHeader(
                currentStep = state.currentStep,
                totalSteps = totalSteps,
                postMode = state.postMode,
                category = state.category,
                onBack = {
                    val minStep = if (state.isEditing) 1 else 0
                    if (state.currentStep > minStep) {
                        onStepChanged(state.currentStep - 1)
                    } else {
                        onBack()
                    }
                }
            )

            // Step Progress Bar (shown once user picks a flow)
            if (state.currentStep > 0) {
                WizardProgressBar(currentStep = state.currentStep, totalSteps = totalSteps)
            }

            // Content Area
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(scrollState)
                    .padding(
                        horizontal = if (isExpanded) 36.dp else if (isMedium) 24.dp else 16.dp,
                        vertical = 20.dp
                    )
            ) {
                // Upload Progress & Resumable Draft Retry Card
                if ((state.isSubmitting && state.uploadItems.isNotEmpty()) || state.hasPendingUploadRetry) {
                    UploadProgressAndRetryCard(
                        state = state,
                        onRetryUpload = onRetryUpload
                    )
                    Spacer(Modifier.height(14.dp))
                }

                // Global Error Banner if any (shown when not superseded by the retry card)
                if (state.errorMessage != null && !state.hasPendingUploadRetry) {
                    Surface(
                        color = Color(0xFFFEE2E2),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, Color(0xFFEF4444)),
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ErrorOutline, null, tint = Color(0xFFDC2626), modifier = Modifier.size(24.dp))
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = state.errorMessage,
                                color = Color(0xFF991B1B),
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = onErrorDismissed, modifier = Modifier.size(24.dp)) {
                                Icon(Icons.Rounded.Close, strings.dismissLabel, tint = Color(0xFF991B1B), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                when {
                    state.currentStep == 0 -> PostModeEntryChoice(
                        isExpanded = isExpanded,
                        onChooseMode = { mode ->
                            if (onChooseMode != null) {
                                onChooseMode(mode)
                            } else {
                                onPostModeChange(mode)
                                onStepChanged(1)
                            }
                        }
                    )

                    state.postMode == PostMode.SINGLE -> when (state.currentStep) {
                        1 -> SingleRoomStep1Basics(
                            state = state,
                            isExpanded = isExpanded,
                            onCategorySelected = onCategorySelected,
                            onPriceChange = onPriceChange,
                            onAdvanceMonthsSelected = onAdvanceMonthsSelected,
                            onCustomAdvanceMonthsChange = onCustomAdvanceMonthsChange,
                            onRegionSelected = onRegionSelected,
                            onDistrictSelected = onDistrictSelected,
                            onMtaaSelected = onMtaaSelected,
                            onDistanceFromRoadChanged = onDistanceFromRoadChanged,
                            onLocationSelected = onLocationSelected,
                            onClearLocation = onClearLocation,
                            onContactPhoneChange = onContactPhoneChange,
                            onTitleChange = onTitleChange,
                            onDescriptionChange = onDescriptionChange,
                            onHasViewingFeeChanged = onHasViewingFeeChanged,
                            onViewingFeeChanged = onViewingFeeChanged,
                            onToggleAmenity = onToggleAmenity,
                            onSingleRoomSharedToiletRatio = onSingleRoomSharedToiletRatio,
                            onSingleRoomElectricity = onSingleRoomElectricity,
                            onSingleRoomGateCurfew = onSingleRoomGateCurfew,
                            onSelfContainedIndependentLuku = onSelfContainedIndependentLuku,
                            onSelfContainedTilesAndGypsum = onSelfContainedTilesAndGypsum,
                            onSelfContainedWardrobe = onSelfContainedWardrobe,
                            onSelfContainedWaterBackup = onSelfContainedWaterBackup,
                            onSelfContainedIsFenced = onSelfContainedIsFenced,
                            onSelfContainedParking = onSelfContainedParking,
                            onRoomSittingIndependentLuku = onRoomSittingIndependentLuku,
                            onRoomSittingSeparateKitchen = onRoomSittingSeparateKitchen,
                            onRoomSittingToiletsCount = onRoomSittingToiletsCount,
                            onRoomSittingIsFenced = onRoomSittingIsFenced,
                            onRoomSittingParking = onRoomSittingParking,
                            onApartmentBedrooms = onApartmentBedrooms,
                            onApartmentBathrooms = onApartmentBathrooms,
                            onApartmentFurnishing = onApartmentFurnishing,
                            onHouseBedrooms = onHouseBedrooms,
                            onHouseMasterBedrooms = onHouseMasterBedrooms,
                            onHouseIsStandalone = onHouseIsStandalone,
                            onHouseServantQuarter = onHouseServantQuarter,
                            onHouseParkingCapacity = onHouseParkingCapacity,
                            onHouseIndependentLuku = onHouseIndependentLuku,
                            onOfficeSpaceType = onOfficeSpaceType,
                            onOfficeElectricityPhase = onOfficeElectricityPhase,
                            onOfficeFacesMainRoad = onOfficeFacesMainRoad,
                            onOfficePrivateToilet = onOfficePrivateToilet,
                            onOfficePriceIncludesTax = onOfficePriceIncludesTax
                        )

                        2 -> SingleRoomStep2Photos(
                            state = state,
                            onAddImages = { imagesPicker.launch() },
                            onRemoveImageAt = onRemoveImageAt,
                            onSetCoverImage = onSetCoverImage,
                            onRemoveAllImages = onRemoveImages,
                            onAddVideo = { videoPicker.launch() },
                            onRemoveVideo = onRemoveVideo,
                            onAddContract = { contractPicker.launch() },
                            onRemoveContract = onRemoveContract
                        )

                        else -> SingleRoomStep3Review(
                            state = state,
                            onOwnerAuthorizedChanged = onOwnerAuthorizedChanged
                        )
                    }

                    else -> when (state.currentStep) {
                        1 -> BuildingStep1Basics(
                            state = state,
                            isExpanded = isExpanded,
                            onPropertyNameChange = onPropertyNameChange,
                            onNumFloorsChange = onNumFloorsChange,
                            onAdvanceMonthsSelected = onAdvanceMonthsSelected,
                            onCustomAdvanceMonthsChange = onCustomAdvanceMonthsChange,
                            onRegionSelected = onRegionSelected,
                            onDistrictSelected = onDistrictSelected,
                            onMtaaSelected = onMtaaSelected,
                            onDistanceFromRoadChanged = onDistanceFromRoadChanged,
                            onLocationSelected = onLocationSelected,
                            onClearLocation = onClearLocation,
                            onContactPhoneChange = onContactPhoneChange,
                            onDescriptionChange = onDescriptionChange,
                            onHasViewingFeeChanged = onHasViewingFeeChanged,
                            onViewingFeeChanged = onViewingFeeChanged
                        )

                        2 -> BuildingStep2FloorsAndUnits(
                            state = state,
                            isExpanded = isExpanded,
                            onUpdateFloorPrefix = onUpdateFloorPrefix,
                            onAddFloorRoomType = onAddFloorRoomType,
                            onUpdateFloorRoomType = onUpdateFloorRoomType,
                            onRemoveFloorRoomType = onRemoveFloorRoomType,
                            onCopyFloor1ToAllFloors = onCopyFloor1ToAllFloors,
                            onToggleUnitSelection = onToggleUnitSelection,
                            onSelectAllUnits = onSelectAllUnits,
                            onClearUnitSelection = onClearUnitSelection,
                            onBulkUpdateUnits = onBulkUpdateUnits,
                            onDeleteSelectedUnits = onDeleteSelectedUnits,
                            onOpenEditUnitModal = onOpenEditUnitModal,
                            onDeleteUnitAt = onDeleteUnitAt,
                            onAddUnitPhotos = { unitIdx ->
                                pendingUnitPhotoIndex = unitIdx
                                unitImagesPicker.launch()
                            },
                            onUnitSearchQueryChange = onUnitSearchQueryChange,
                            onUnitFilterFloorChange = onUnitFilterFloorChange
                        )

                        3 -> BuildingStep3RoomTypeDetails(
                            state = state,
                            onUpdateCategoryDetails = onUpdateCategoryDetails,
                            onToggleAmenity = onToggleAmenity
                        )

                        else -> BuildingStep4MediaReview(
                            state = state,
                            onAddImages = { imagesPicker.launch() },
                            onRemoveImageAt = onRemoveImageAt,
                            onSetCoverImage = onSetCoverImage,
                            onRemoveAllImages = onRemoveImages,
                            onAddVideo = { videoPicker.launch() },
                            onRemoveVideo = onRemoveVideo,
                            onAddContract = { contractPicker.launch() },
                            onRemoveContract = onRemoveContract,
                            onOwnerAuthorizedChanged = onOwnerAuthorizedChanged
                        )
                    }
                }

                Spacer(Modifier.height(32.dp))
            }

            // Footer Navigation Bar (hidden on Entry Choice step)
            if (state.currentStep > 0) {
                WizardFooter(
                    currentStep = state.currentStep,
                    totalSteps = totalSteps,
                    isSubmitting = state.isSubmitting,
                    hasPendingUploadRetry = state.hasPendingUploadRetry,
                    uploadProgress = state.uploadProgress,
                    uploadStatusMessage = state.uploadStatusMessage,
                    onPrevious = {
                        val minStep = if (state.isEditing) 1 else 0
                        if (state.currentStep > minStep) {
                            onStepChanged(state.currentStep - 1)
                        } else {
                            onBack()
                        }
                    },
                    onNext = {
                        if (state.currentStep < totalSteps) {
                            onStepChanged(state.currentStep + 1)
                        }
                    },
                    onSaveDraft = onSaveDraft,
                    onSubmit = if (state.hasPendingUploadRetry) onRetryUpload else onSubmit
                )
            }
        }
    }

    // Individual Unit Editing Modal Dialog
    if (state.showEditUnitModal && state.editingUnit != null && state.editingUnitIndex != null) {
        IndividualUnitEditDialog(
            unitIndex = state.editingUnitIndex,
            unit = state.editingUnit,
            onSave = { updated ->
                onUpdateIndividualUnit(state.editingUnitIndex, updated)
            },
            onDismiss = onCloseEditUnitModal
        )
    }

    // Success Dialog
    if (state.isSuccess) {
        AlertDialog(
            onDismissRequest = onSuccessDismissed,
            confirmButton = {
                Button(
                    onClick = onSuccessDismissed,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Angalia Kwenye Mfumo (Go to Dashboard)", fontWeight = FontWeight.Bold)
                }
            },
            icon = {
                Surface(color = Color(0xFFDCFCE7), shape = CircleShape, modifier = Modifier.size(56.dp)) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(36.dp))
                    }
                }
            },
            title = {
                Text(
                    text = "Hongera! Tangazo Limewekwa",
                    fontWeight = FontWeight.Bold,
                    fontSize = 18.sp,
                    textAlign = TextAlign.Center
                )
            },
            text = {
                Text(
                    text = state.successMessage ?: "Mali yako imehifadhiwa kikamilifu kwenye ROOMIFY.",
                    fontSize = 14.sp,
                    color = TextMuted,
                    textAlign = TextAlign.Center
                )
            },
            shape = RoundedCornerShape(18.dp)
        )
    }
}

// =============================================================================
// HEADER & PROGRESS BAR
// =============================================================================

@Composable
private fun WizardHeader(
    currentStep: Int,
    totalSteps: Int = 4,
    postMode: PostMode,
    category: String,
    onBack: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val modeText = if (postMode == PostMode.BUILDING) strings.postBuildingTitle else category

    val stepTitle = when {
        currentStep == 0 -> strings.postChooseTypeTitle
        postMode == PostMode.SINGLE -> when (currentStep) {
            1 -> strings.postStepBasics
            2 -> strings.postStepPhotos
            else -> strings.postStepReviewPublish
        }
        else -> when (currentStep) {
            1 -> strings.postBuildingStep1Title
            2 -> strings.postBuildingStep2Title
            3 -> strings.postBuildingStep3Title
            else -> strings.postBuildingStep4Title
        }
    }

    val stepSubtitle = when {
        currentStep == 0 -> strings.postChooseTypeSubtitle
        postMode == PostMode.SINGLE -> when (currentStep) {
            1 -> strings.postStepBasicsSubtitle
            2 -> strings.postStepPhotosSubtitle
            else -> strings.postStepReviewSubtitle
        }
        else -> when (currentStep) {
            1 -> strings.postBuildingStep1Subtitle
            2 -> strings.postBuildingStep2Subtitle
            3 -> strings.postBuildingStep3Subtitle
            else -> strings.postBuildingStep4Subtitle
        }
    }

    Surface(
        color = PrimaryNavy,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(40.dp)
                    .pressScale()
                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, strings.back, tint = Color.White)
            }

            Spacer(Modifier.width(16.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stepTitle,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                Text(
                    text = stepSubtitle,
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.8f)
                )
            }

            if (currentStep > 0) {
                Surface(
                    color = Color.White.copy(alpha = 0.2f),
                    shape = CircleShape
                ) {
                    Text(
                        text = "$currentStep/$totalSteps",
                        color = Color.White,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun WizardProgressBar(currentStep: Int, totalSteps: Int = 4) {
    val targetProgress = (currentStep.coerceIn(1, totalSteps)) / totalSteps.toFloat()
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = RoomifyMotion.fadeSpec(RoomifyMotion.Slow)
    )

    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(4.dp),
        color = AccentGold,
        trackColor = Color(0xFFE2E8F0)
    )
}

// =============================================================================
// ENTRY CHOICE SCREEN: ONE ROOM VS BUILDING
// =============================================================================

@Composable
private fun PostModeEntryChoice(
    isExpanded: Boolean,
    onChooseMode: (PostMode) -> Unit
) {
    val strings = LocalRoomifyStrings.current

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = strings.postChooseTypeTitle,
            fontSize = 22.sp,
            fontWeight = FontWeight.ExtraBold,
            color = TextDark
        )
        Text(
            text = strings.postChooseTypeSubtitle,
            fontSize = 14.sp,
            color = TextMuted
        )

        Spacer(Modifier.height(4.dp))

        val cardContent: @Composable (PostMode, String, String, ImageVector, Modifier) -> Unit =
            { mode, title, example, icon, cardMod ->
                Surface(
                    onClick = { onChooseMode(mode) },
                    shape = RoundedCornerShape(18.dp),
                    color = Color.White,
                    border = BorderStroke(1.5.dp, BorderMuted),
                    shadowElevation = 2.dp,
                    modifier = cardMod.pressScale()
                ) {
                    Row(
                        modifier = Modifier.padding(20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        Surface(
                            color = Color(0xFFEEF2FF),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(icon, null, tint = PrimaryNavy, modifier = Modifier.size(30.dp))
                            }
                        }
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = title,
                                fontSize = 17.sp,
                                fontWeight = FontWeight.Bold,
                                color = TextDark
                            )
                            Text(
                                text = example,
                                fontSize = 13.sp,
                                color = TextMuted,
                                lineHeight = 18.sp
                            )
                        }
                        Icon(
                            Icons.AutoMirrored.Filled.ArrowForward,
                            contentDescription = null,
                            tint = PrimaryNavy,
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }

        if (isExpanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                cardContent(
                    PostMode.SINGLE,
                    strings.postOneRoomTitle,
                    strings.postOneRoomExample,
                    Icons.Rounded.Bed,
                    Modifier.weight(1f)
                )
                cardContent(
                    PostMode.BUILDING,
                    strings.postBuildingTitle,
                    strings.postBuildingExample,
                    Icons.Rounded.Apartment,
                    Modifier.weight(1f)
                )
            }
        } else {
            cardContent(
                PostMode.SINGLE,
                strings.postOneRoomTitle,
                strings.postOneRoomExample,
                Icons.Rounded.Bed,
                Modifier.fillMaxWidth()
            )
            cardContent(
                PostMode.BUILDING,
                strings.postBuildingTitle,
                strings.postBuildingExample,
                Icons.Rounded.Apartment,
                Modifier.fillMaxWidth()
            )
        }
    }
}

// =============================================================================
// SINGLE ROOM 3-STEP FLOW: STEP 1 (BASICS + OPTIONAL MORE DETAILS)
// =============================================================================

@Composable
private fun SingleRoomStep1Basics(
    state: PropertyFormState,
    isExpanded: Boolean,
    onCategorySelected: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onAdvanceMonthsSelected: (Int) -> Unit,
    onCustomAdvanceMonthsChange: (String) -> Unit,
    onRegionSelected: (String) -> Unit,
    onDistrictSelected: (String) -> Unit,
    onMtaaSelected: (String) -> Unit,
    onDistanceFromRoadChanged: (String) -> Unit,
    onLocationSelected: (AddressResult) -> Unit,
    onClearLocation: () -> Unit,
    onContactPhoneChange: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onDescriptionChange: (String) -> Unit,
    onHasViewingFeeChanged: (Boolean) -> Unit,
    onViewingFeeChanged: (String) -> Unit,
    onToggleAmenity: (String) -> Unit,
    onSingleRoomSharedToiletRatio: (String) -> Unit,
    onSingleRoomElectricity: (String) -> Unit,
    onSingleRoomGateCurfew: (String) -> Unit,
    onSelfContainedIndependentLuku: (Boolean) -> Unit,
    onSelfContainedTilesAndGypsum: (Boolean) -> Unit,
    onSelfContainedWardrobe: (Boolean) -> Unit,
    onSelfContainedWaterBackup: (Boolean) -> Unit,
    onSelfContainedIsFenced: (Boolean) -> Unit,
    onSelfContainedParking: (Boolean) -> Unit,
    onRoomSittingIndependentLuku: (Boolean) -> Unit,
    onRoomSittingSeparateKitchen: (Boolean) -> Unit,
    onRoomSittingToiletsCount: (String) -> Unit,
    onRoomSittingIsFenced: (Boolean) -> Unit,
    onRoomSittingParking: (Boolean) -> Unit,
    onApartmentBedrooms: (String) -> Unit,
    onApartmentBathrooms: (String) -> Unit,
    onApartmentFurnishing: (String) -> Unit,
    onHouseBedrooms: (String) -> Unit,
    onHouseMasterBedrooms: (String) -> Unit,
    onHouseIsStandalone: (Boolean) -> Unit,
    onHouseServantQuarter: (Boolean) -> Unit,
    onHouseParkingCapacity: (String) -> Unit,
    onHouseIndependentLuku: (Boolean) -> Unit,
    onOfficeSpaceType: (String) -> Unit,
    onOfficeElectricityPhase: (String) -> Unit,
    onOfficeFacesMainRoad: (Boolean) -> Unit,
    onOfficePrivateToilet: (Boolean) -> Unit,
    onOfficePriceIncludesTax: (Boolean) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"
    var moreDetailsExpanded by remember { mutableStateOf(false) }
    var showMapModal by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. Category
        SectionTitle(
            title = if (isSwahili) "1. Aina ya Chumba / Nyumba" else "1. Property Category",
            subtitle = if (isSwahili) "Chagua aina inayoelezea chumba chako" else "Choose the type that best describes your space",
            icon = Icons.Rounded.Category
        )
        Spacer(Modifier.height(12.dp))
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            val cols = if (isExpanded) 3 else 2
            categoryList.chunked(cols).forEach { rowCategories ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    rowCategories.forEach { item ->
                        CategoryCard(
                            item = item,
                            isSelected = state.category == item.title,
                            modifier = Modifier.weight(1f).pressScale(),
                            onClick = { onCategorySelected(item.title) }
                        )
                    }
                    repeat(cols - rowCategories.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("category")) {
            ValidationErrorText(strings.errCategoryRequired)
        }

        Spacer(Modifier.height(22.dp))

        // 2. Rent & Advance
        SectionTitle(
            title = if (isSwahili) "2. Kodi na Advance" else "2. Rent & Advance",
            subtitle = if (isSwahili) "Weka kodi ya mwezi na miezi ya advance" else "Enter monthly rent and advance months",
            icon = Icons.Rounded.Payments
        )
        Spacer(Modifier.height(12.dp))
        OutlinedTextField(
            value = state.price,
            onValueChange = onPriceChange,
            label = { Text(if (isSwahili) "Kodi ya Mwezi (TZS) *" else "Monthly Rent (TZS) *") },
            placeholder = { Text("150000, 250000...") },
            leadingIcon = { Text("TZS", modifier = Modifier.padding(start = 12.dp), fontWeight = FontWeight.Bold, color = PrimaryNavy) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = state.showValidationErrors && state.step1Errors.containsKey("price"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.showValidationErrors && state.step1Errors.containsKey("price")) {
            ValidationErrorText(strings.errRentRequired)
        }

        Spacer(Modifier.height(14.dp))
        Text(
            text = if (isSwahili) "Muda wa Advance (Miezi):" else "Advance Duration (Months):",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextDark
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            val advanceOptions = listOf(
                1 to (if (isSwahili) "Mwezi 1" else "1 Mo"),
                3 to (if (isSwahili) "Miezi 3" else "3 Mos"),
                6 to (if (isSwahili) "Miezi 6" else "6 Mos"),
                12 to (if (isSwahili) "Miezi 12" else "12 Mos")
            )
            advanceOptions.forEach { (months, labelStr) ->
                val isSelected = !state.isCustomAdvance && state.advanceMonths == months
                Surface(
                    onClick = { onAdvanceMonthsSelected(months) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) Color(0xFFEEF2FF) else Color.White,
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) PrimaryNavy else BorderMuted),
                    modifier = Modifier.weight(1f).height(42.dp).pressScale()
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = labelStr,
                            color = if (isSelected) PrimaryNavy else TextDark,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
            val isCustomSelected = state.isCustomAdvance
            Surface(
                onClick = { onCustomAdvanceMonthsChange(state.customAdvanceMonths.ifBlank { "2" }) },
                shape = RoundedCornerShape(10.dp),
                color = if (isCustomSelected) Color(0xFFEEF2FF) else Color.White,
                border = BorderStroke(if (isCustomSelected) 1.5.dp else 1.dp, if (isCustomSelected) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(42.dp).pressScale()
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = if (isSwahili) "Nyingine" else "Custom",
                        color = if (isCustomSelected) PrimaryNavy else TextDark,
                        fontSize = 12.sp,
                        fontWeight = if (isCustomSelected) FontWeight.Bold else FontWeight.Medium
                    )
                }
            }
        }

        AnimatedVisibility(visible = state.isCustomAdvance) {
            OutlinedTextField(
                value = state.customAdvanceMonths,
                onValueChange = onCustomAdvanceMonthsChange,
                label = { Text(if (isSwahili) "Idadi ya Miezi ya Advance" else "Custom Advance Months") },
                placeholder = { Text("2, 4, 18...") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                shape = RoundedCornerShape(10.dp),
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(top = 10.dp)
            )
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("advanceMonths")) {
            ValidationErrorText(strings.errAdvanceRequired)
        }

        val singleRent = state.price.trim().replace(",", "").toDoubleOrNull() ?: 0.0
        val advMonths = state.advanceMonths.coerceAtLeast(1)
        if (singleRent > 0) {
            Spacer(Modifier.height(12.dp))
            val totalUpfront = singleRent * advMonths
            Surface(
                color = Color(0xFFECFDF5),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFFA7F3D0)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = strings.totalUpfrontRent,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF065F46)
                        )
                        Text(
                            text = "${CurrencyUtils.formatTzs(singleRent)} × $advMonths",
                            fontSize = 12.sp,
                            color = Color(0xFF047857)
                        )
                    }
                    Text(
                        text = CurrencyUtils.formatTzs(totalUpfront),
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Black,
                        color = Color(0xFF047857)
                    )
                }
            }
        }

        Spacer(Modifier.height(22.dp))

        // 3. Area & Contact Phone
        SectionTitle(
            title = if (isSwahili) "3. Eneo na Simu ya Mawasiliano" else "3. Area & Contact Phone",
            subtitle = if (isSwahili) "Mkoa, wilaya, mtaa na namba yako ya simu" else "Region, district, neighborhood & phone",
            icon = Icons.Rounded.LocationOn
        )
        Spacer(Modifier.height(12.dp))

        val regions = remember { TanzaniaLocations.getRegions() }
        var regionExpanded by remember { mutableStateOf(false) }
        DropdownSelector(
            label = if (isSwahili) "Mkoa (Region) *" else "Region *",
            selectedText = state.region.ifBlank { if (isSwahili) "Chagua Mkoa" else "Select Region" },
            isExpanded = regionExpanded,
            onExpandChange = { regionExpanded = it },
            items = regions,
            onItemSelected = {
                onRegionSelected(it)
                regionExpanded = false
            },
            isError = state.showValidationErrors && state.step1Errors.containsKey("region")
        )
        if (state.showValidationErrors && state.step1Errors.containsKey("region")) {
            ValidationErrorText(strings.errRegionRequired)
        }

        Spacer(Modifier.height(12.dp))

        val districts = remember(state.region) {
            if (state.region.isNotBlank()) TanzaniaLocations.getDistricts(state.region) else emptyList()
        }
        var districtExpanded by remember { mutableStateOf(false) }
        DropdownSelector(
            label = if (isSwahili) "Wilaya (District) *" else "District *",
            selectedText = state.district.ifBlank {
                if (state.region.isBlank()) (if (isSwahili) "Kwanza chagua mkoa" else "Select region first")
                else (if (isSwahili) "Chagua Wilaya" else "Select District")
            },
            isExpanded = districtExpanded,
            onExpandChange = { if (state.region.isNotBlank()) districtExpanded = it },
            items = districts,
            enabled = state.region.isNotBlank(),
            onItemSelected = {
                onDistrictSelected(it)
                districtExpanded = false
            },
            isError = state.showValidationErrors && state.step1Errors.containsKey("district")
        )
        if (state.showValidationErrors && state.step1Errors.containsKey("district")) {
            ValidationErrorText(strings.errDistrictRequired)
        }

        Spacer(Modifier.height(12.dp))

        val suggestedMtaa = remember(state.district) {
            if (state.district.isNotBlank()) TanzaniaLocations.getMtaaList(state.district) else emptyList()
        }
        OutlinedTextField(
            value = state.mtaa,
            onValueChange = onMtaaSelected,
            label = { Text(if (isSwahili) "Mtaa / Eneo *" else "Street / Neighborhood *") },
            placeholder = { Text(if (isSwahili) "Mf. Sinza Mori, Mikocheni B..." else "e.g. Sinza Mori, Mikocheni B...") },
            leadingIcon = { Icon(Icons.Rounded.Signpost, null, tint = PrimaryNavy) },
            isError = state.showValidationErrors && state.step1Errors.containsKey("mtaa"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (suggestedMtaa.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(suggestedMtaa) { m ->
                    SuggestionChip(
                        onClick = { onMtaaSelected(m) },
                        label = { Text(m, fontSize = 11.sp) },
                        colors = SuggestionChipDefaults.suggestionChipColors(
                            containerColor = if (state.mtaa == m) PrimaryNavy else Color(0xFFF1F5F9),
                            labelColor = if (state.mtaa == m) Color.White else TextDark
                        ),
                        border = null,
                        shape = RoundedCornerShape(8.dp)
                    )
                }
            }
        }
        if (state.showValidationErrors && state.step1Errors.containsKey("mtaa")) {
            ValidationErrorText(strings.errMtaaRequired)
        }

        Spacer(Modifier.height(12.dp))

        // Quick Map Pin Row (Optional)
        OutlinedButton(
            onClick = { showMapModal = true },
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, BorderMuted),
            modifier = Modifier.fillMaxWidth().height(44.dp).pressScale()
        ) {
            Icon(Icons.Rounded.Place, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            val pinLabel = if (state.manualAddress.isNotBlank()) {
                state.manualAddress
            } else if (isSwahili) {
                "Weka Pin Kwenye Ramani (Hiari)"
            } else {
                "Pin Exact Location on Map (Optional)"
            }
            Text(
                text = pinLabel,
                fontSize = 12.sp,
                fontWeight = FontWeight.SemiBold,
                color = PrimaryNavy,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Spacer(Modifier.height(14.dp))

        // Required Contact Phone (pre-filled from profile, never fake)
        OutlinedTextField(
            value = state.contactPhone,
            onValueChange = onContactPhoneChange,
            label = { Text(strings.contactPhoneRequiredLabel) },
            placeholder = { Text(strings.contactPhonePlaceholder) },
            leadingIcon = { Icon(Icons.Rounded.Phone, null, tint = PrimaryNavy) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            isError = state.showValidationErrors && state.step1Errors.containsKey("contactPhone"),
            shape = RoundedCornerShape(12.dp),
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (state.showValidationErrors && state.step1Errors.containsKey("contactPhone")) {
            ValidationErrorText(strings.errPhoneRequired)
        }

        Spacer(Modifier.height(22.dp))

        // 4. Collapsible Optional "More Details" (LUKU, curfew, parking, title, viewing fee, amenities)
        Surface(
            shape = RoundedCornerShape(14.dp),
            color = Color(0xFFF8FAFC),
            border = BorderStroke(1.dp, BorderMuted),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { moreDetailsExpanded = !moreDetailsExpanded }
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Tune, null, tint = PrimaryNavy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = strings.moreDetailsOptional,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Text(
                            text = strings.moreDetailsHint,
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    Icon(
                        imageVector = if (moreDetailsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = strings.moreDetailsOptional,
                        tint = PrimaryNavy
                    )
                }

                AnimatedVisibility(
                    visible = moreDetailsExpanded,
                    enter = expandVertically() + fadeIn(),
                    exit = shrinkVertically() + fadeOut()
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp)
                    ) {
                        HorizontalDivider(color = BorderMuted)

                        // Optional Custom Title & Description
                        OutlinedTextField(
                            value = state.title,
                            onValueChange = onTitleChange,
                            label = { Text(if (isSwahili) "Kichwa cha Tangazo (Hiari)" else "Listing Title (Optional)") },
                            placeholder = { Text("${state.category} in ${state.mtaa.ifBlank { state.district }}") },
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = state.description,
                            onValueChange = onDescriptionChange,
                            label = { Text(if (isSwahili) "Maelezo Mafupi (Hiari)" else "Short Description (Optional)") },
                            shape = RoundedCornerShape(10.dp),
                            minLines = 2,
                            maxLines = 4,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Distance from Road
                        OutlinedTextField(
                            value = state.distanceFromRoad,
                            onValueChange = onDistanceFromRoadChanged,
                            label = { Text(if (isSwahili) "Umbali Kutoka Barabarani (mita)" else "Distance from Main Road (meters)") },
                            trailingIcon = { Text("m", modifier = Modifier.padding(end = 12.dp), color = TextMuted, fontWeight = FontWeight.Bold) },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )

                        // Viewing Fee (Default Free)
                        Text(
                            text = if (isSwahili) "Ada ya Kuona Nyumba:" else "Viewing Fee:",
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            FilterChip(
                                selected = state.hasViewingFee != true,
                                onClick = { onHasViewingFeeChanged(false) },
                                label = { Text(if (isSwahili) "Bure" else "Free") }
                            )
                            FilterChip(
                                selected = state.hasViewingFee == true,
                                onClick = { onHasViewingFeeChanged(true) },
                                label = { Text(if (isSwahili) "Inalipiwa" else "Paid") }
                            )
                        }
                        if (state.hasViewingFee == true) {
                            OutlinedTextField(
                                value = state.viewingFee,
                                onValueChange = onViewingFeeChanged,
                                label = { Text(if (isSwahili) "Kiasi cha Ada (TZS)" else "Viewing Fee (TZS)") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                isError = state.showValidationErrors && state.step1Errors.containsKey("viewingFee"),
                                shape = RoundedCornerShape(10.dp),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            if (state.showValidationErrors && state.step1Errors.containsKey("viewingFee")) {
                                ValidationErrorText(strings.errViewingFeeRequired)
                            }
                        }

                        // Category-specific optional chips (LUKU, curfew, parking, etc.)
                        when (state.category) {
                            "Single Room" -> SingleRoomFields(state, onSingleRoomSharedToiletRatio, onSingleRoomElectricity, onSingleRoomGateCurfew, onToggleAmenity)
                            "Self-Contained" -> SelfContainedFields(state, onSelfContainedIndependentLuku, onSelfContainedTilesAndGypsum, onSelfContainedWardrobe, onSelfContainedWaterBackup, onSelfContainedIsFenced, onSelfContainedParking)
                            "Room & Sitting Room" -> RoomSittingFields(state, onRoomSittingIndependentLuku, onRoomSittingSeparateKitchen, onRoomSittingToiletsCount, onRoomSittingIsFenced, onRoomSittingParking)
                            "Apartment" -> ApartmentFields(state, onApartmentBedrooms, onApartmentBathrooms, onApartmentFurnishing)
                            "House" -> HouseFields(state, onHouseBedrooms, onHouseMasterBedrooms, onHouseIsStandalone, onHouseServantQuarter, onHouseParkingCapacity, onHouseIndependentLuku)
                            "Office / Frame" -> OfficeFrameFields(state, onOfficeSpaceType, onOfficeElectricityPhase, onOfficeFacesMainRoad, onOfficePrivateToilet, onOfficePriceIncludesTax)
                        }

                        // Quick Amenity Chips
                        Text(
                            text = strings.sharedFacilities,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = TextDark
                        )
                        val quickAmenities = if (isSwahili) {
                            listOf("Maji ya DAWASA (24/7)", "Akiba ya Maji (Simtank)", "Uzio wa Nyumba (Fence)", "Ulinzi wa Pamoja (24/7)", "Maegesho ya Magari (Parking)", "WiFi")
                        } else {
                            listOf("DAWASA Water (24/7)", "Water Tank", "Fenced Compound", "24/7 Security", "Parking", "WiFi")
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            items(quickAmenities) { amenity ->
                                FilterChip(
                                    selected = amenity in state.selectedAmenities,
                                    onClick = { onToggleAmenity(amenity) },
                                    label = { Text(amenity, fontSize = 12.sp) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showMapModal) {
        LocationPickerModal(
            currentLat = state.latitude.takeIf { it.isNotBlank() },
            currentLng = state.longitude.takeIf { it.isNotBlank() },
            initialSearch = listOf(state.mtaa, state.district, state.region).filter { it.isNotBlank() }.joinToString(", ").takeIf { it.isNotBlank() },
            onConfirmed = { result ->
                onLocationSelected(result)
                showMapModal = false
            },
            onDismiss = { showMapModal = false }
        )
    }
}

// =============================================================================
// SINGLE ROOM 3-STEP FLOW: STEP 2 (PHOTOS - MIN 3, FIRST IS COVER)
// =============================================================================

@Composable
internal fun SingleRoomStep2Photos(
    state: PropertyFormState,
    onAddImages: () -> Unit,
    onRemoveImageAt: (Int) -> Unit,
    onSetCoverImage: (Int) -> Unit,
    onRemoveAllImages: () -> Unit,
    onAddVideo: () -> Unit,
    onRemoveVideo: () -> Unit,
    onAddContract: () -> Unit,
    onRemoveContract: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"
    val totalPhotos = state.existingImages.size + state.images.size
    val meetsMinPhotos = totalPhotos >= 3

    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            SectionTitle(
                title = strings.postStepPhotos,
                subtitle = strings.minPhotosRequirement,
                icon = Icons.Rounded.AddPhotoAlternate
            )
            Surface(
                color = if (meetsMinPhotos) Color(0xFFDCFCE7) else Color(0xFFFEF3C7),
                shape = RoundedCornerShape(50)
            ) {
                Text(
                    text = "$totalPhotos / 3+",
                    color = if (meetsMinPhotos) Color(0xFF166534) else Color(0xFF92400E),
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(Modifier.height(14.dp))

        // Photo Picker Button
        Button(
            onClick = onAddImages,
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
            modifier = Modifier.fillMaxWidth().height(48.dp).pressScale()
        ) {
            Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(20.dp))
            Spacer(Modifier.width(8.dp))
            Text(strings.addMorePhotosLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
        }

        if (state.showValidationErrors && state.step2Errors.containsKey("images")) {
            Spacer(Modifier.height(6.dp))
            ValidationErrorText(strings.errMinPhotosRequired)
        }

        if (totalPhotos > 0) {
            Spacer(Modifier.height(16.dp))

            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(totalPhotos) { idx ->
                    val isCover = idx == 0
                    val existingUrl = state.existingImages.getOrNull(idx)

                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = Color(0xFFF8FAFC),
                        border = BorderStroke(if (isCover) 2.dp else 1.dp, if (isCover) PrimaryNavy else BorderMuted),
                        modifier = Modifier.width(142.dp)
                    ) {
                        Column {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(104.dp)
                                    .background(Color(0xFFE2E8F0)),
                                contentAlignment = Alignment.Center
                            ) {
                                if (existingUrl != null) {
                                    RoomifyImage(
                                        url = existingUrl,
                                        contentDescription = "${strings.photosCountLabel} ${idx + 1}",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Crop
                                    )
                                } else {
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Icon(Icons.Rounded.Image, null, tint = PrimaryNavy, modifier = Modifier.size(30.dp))
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            text = "#${idx + 1}",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = PrimaryNavy
                                        )
                                    }
                                }

                                if (isCover) {
                                    Surface(
                                        color = PrimaryNavy,
                                        shape = RoundedCornerShape(6.dp),
                                        modifier = Modifier.align(Alignment.TopStart).padding(6.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Icon(Icons.Rounded.Star, null, tint = AccentGold, modifier = Modifier.size(12.dp))
                                            Spacer(Modifier.width(3.dp))
                                            Text(strings.coverPhotoBadge, color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold)
                                        }
                                    }
                                }

                                IconButton(
                                    onClick = { onRemoveImageAt(idx) },
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(4.dp)
                                        .size(24.dp)
                                        .background(Color(0xFFDC2626), CircleShape)
                                ) {
                                    Icon(Icons.Rounded.Close, strings.removeLabel, tint = Color.White, modifier = Modifier.size(13.dp))
                                }
                            }

                            Box(
                                modifier = Modifier.fillMaxWidth().padding(6.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                if (isCover) {
                                    Text(
                                        text = strings.coverPhotoBadge,
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = PrimaryNavy
                                    )
                                } else {
                                    TextButton(
                                        onClick = { onSetCoverImage(idx) },
                                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                        modifier = Modifier.height(26.dp)
                                    ) {
                                        Text(strings.setAsCoverLabel, fontSize = 11.sp, fontWeight = FontWeight.SemiBold, color = PrimaryNavy)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            if (totalPhotos > 1) {
                Spacer(Modifier.height(8.dp))
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                    TextButton(onClick = onRemoveAllImages) {
                        Text(strings.removeLabel, color = Color(0xFFDC2626), fontSize = 12.sp, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // Optional Video & Contract
        SectionTitle(
            title = strings.optionalExtrasLabel,
            subtitle = if (isSwahili) "Video fupi au mkataba wa mfano (si lazima)" else "Short walkthrough video or sample contract (optional)",
            icon = Icons.Rounded.Videocam
        )
        Spacer(Modifier.height(12.dp))

        val hasVideo = state.video != null || state.videoSelected || !state.existingVideo.isNullOrBlank() || state.videoUploaded
        val hasContract = state.contract != null || state.contractSelected || !state.existingContract.isNullOrBlank() || state.contractUploaded

        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            if (hasVideo) {
                Surface(
                    color = Color(0xFFDCFCE7),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.videoUploadedLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF166534))
                        }
                        Row {
                            TextButton(onClick = onAddVideo) { Text(strings.replaceLabel, color = PrimaryNavy, fontSize = 12.sp) }
                            TextButton(onClick = onRemoveVideo) { Text(strings.removeLabel, color = Color(0xFFDC2626), fontSize = 12.sp) }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAddVideo,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderMuted),
                    modifier = Modifier.fillMaxWidth().height(44.dp).pressScale()
                ) {
                    Icon(Icons.Rounded.Videocam, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSwahili) "+ Ongeza Video" else "+ Add Video", fontSize = 12.sp, color = PrimaryNavy, fontWeight = FontWeight.Bold)
                }
            }

            if (hasContract) {
                Surface(
                    color = Color(0xFFDCFCE7),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.contractUploadedLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp, color = Color(0xFF166534))
                        }
                        Row {
                            TextButton(onClick = onAddContract) { Text(strings.replaceLabel, color = PrimaryNavy, fontSize = 12.sp) }
                            TextButton(onClick = onRemoveContract) { Text(strings.removeLabel, color = Color(0xFFDC2626), fontSize = 12.sp) }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAddContract,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderMuted),
                    modifier = Modifier.fillMaxWidth().height(44.dp).pressScale()
                ) {
                    Icon(Icons.Rounded.Description, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (isSwahili) "+ Ongeza Mkataba" else "+ Add Lease Contract", fontSize = 12.sp, color = PrimaryNavy, fontWeight = FontWeight.Bold)
                }
            }
        }
    }
}

// =============================================================================
// SINGLE ROOM 3-STEP FLOW: STEP 3 (LIVE PREVIEW + PUBLISH SUMMARY)
// =============================================================================

@Composable
private fun SingleRoomStep3Review(
    state: PropertyFormState,
    onOwnerAuthorizedChanged: (Boolean) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"
    val totalPhotos = state.existingImages.size + state.images.size
    val resolvedTitle = state.title.trim().ifBlank {
        "${state.category} in ${state.mtaa.trim().ifBlank { state.district }}"
    }
    val numericPrice = state.price.trim().replace(",", "").toDoubleOrNull() ?: 0.0

    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(20.dp)) {
        // 1. Live Listing Preview Card
        Column {
            SectionTitle(
                title = strings.livePreviewTitle,
                subtitle = if (isSwahili) "Hivi ndivyo wapangaji watakavyoona tangazo lako" else "How tenants will see your listing",
                icon = Icons.Rounded.Visibility
            )
            Spacer(Modifier.height(12.dp))
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Color.White),
                border = BorderStroke(1.dp, BorderMuted),
                elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp)
                            .background(Color(0xFFEEF2FF)),
                        contentAlignment = Alignment.Center
                    ) {
                        val coverUrl = state.existingImages.firstOrNull()
                        if (coverUrl != null) {
                            RoomifyImage(
                                url = coverUrl,
                                contentDescription = resolvedTitle,
                                modifier = Modifier.fillMaxSize(),
                                contentScale = ContentScale.Crop
                            )
                        } else {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Icon(Icons.Rounded.PhotoLibrary, null, tint = PrimaryNavy, modifier = Modifier.size(36.dp))
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "$totalPhotos ${strings.photosCountLabel} (${strings.coverPhotoBadge} #1)",
                                    color = PrimaryNavy,
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Surface(
                            color = PrimaryNavy,
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.align(Alignment.TopStart).padding(12.dp)
                        ) {
                            Text(
                                text = state.category,
                                color = Color.White,
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Column(
                        modifier = Modifier.padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = resolvedTitle,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = TextDark
                        )
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, null, tint = TextMuted, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = listOf(state.mtaa, state.district, state.region).filter { it.isNotBlank() }.joinToString(", "),
                                fontSize = 12.5.sp,
                                color = TextMuted
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (numericPrice > 0) "${CurrencyUtils.formatTzs(numericPrice)} / mo" else "—",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = PrimaryNavy
                            )
                            Surface(color = Color(0xFFECFDF5), shape = RoundedCornerShape(6.dp)) {
                                Text(
                                    text = if (isSwahili) "Advance miezi ${state.advanceMonths}" else "${state.advanceMonths} mo advance",
                                    color = Color(0xFF065F46),
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // 2. Publish Summary Card
        PropertySummaryCard(state = state)

        // 3. Owner Authorization Checkbox
        Column {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = Color(0xFFF8FAFC),
                border = BorderStroke(
                    if (state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized")) 1.5.dp else 1.dp,
                    if (state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized")) Color(0xFFDC2626) else BorderMuted
                ),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onOwnerAuthorizedChanged(!state.ownerAuthorized) }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Checkbox(
                        checked = state.ownerAuthorized,
                        onCheckedChange = { onOwnerAuthorizedChanged(it) },
                        colors = CheckboxDefaults.colors(checkedColor = PrimaryNavy)
                    )
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isSwahili) "Ninatangaza kama mmiliki au mwakilishi aliyeidhinishwa." else "I confirm that I am the owner or authorized representative.",
                        fontSize = 12.5.sp,
                        color = TextDark,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 17.sp,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
            if (state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized")) {
                ValidationErrorText(strings.errOwnerAuthRequired)
            }
        }
    }
}

// =============================================================================
// PROPERTY SUMMARY CARD
// =============================================================================

@Composable
private fun PropertySummaryCard(state: PropertyFormState) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    Surface(
        color = Color(0xFFF8FAFC),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.5.dp, BorderMuted),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(20.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    color = PrimaryNavy,
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text(
                        text = strings.summaryOfListing,
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = if (state.postMode == PostMode.BUILDING) (if (isSwahili) "Jengo / Complex" else "Building / Complex") else state.category,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryNavy,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = BorderMuted)
            Spacer(Modifier.height(14.dp))

            val numericPrice = state.price.toDoubleOrNull() ?: 0.0
            val upfrontRent = numericPrice * state.advanceMonths

            SummaryRow(
                label = if (isSwahili) "Aina ya Mali:" else "Property Type:",
                value = if (state.postMode == PostMode.BUILDING) "Building / Complex (${state.generatedUnits.size} Units)" else state.category
            )
            SummaryRow(
                label = if (isSwahili) "Eneo / Mahali:" else "Location:",
                value = "${state.mtaa.ifBlank { "..." }}, ${state.district}, ${state.region}"
            )
            SummaryRow(
                label = if (isSwahili) "Umbali Barabarani:" else "Road Distance:",
                value = "${state.distanceFromRoad} m"
            )

            val formattedMonthlyPrice = if (numericPrice > 0) CurrencyUtils.formatTzs(numericPrice) + " / mwezi" else "Haijawekwa"
            SummaryRow(
                label = strings.monthlyRentLabel + ":",
                value = formattedMonthlyPrice,
                valueColor = PrimaryNavy,
                isBold = true
            )

            SummaryRow(
                label = if (isSwahili) "Muda wa Advance:" else "Advance Duration:",
                value = if (isSwahili) "Miezi ${state.advanceMonths}" else "${state.advanceMonths} Months"
            )

            val formattedUpfrontPrice = if (upfrontRent > 0) CurrencyUtils.formatTzs(upfrontRent) else "Haijawekwa"
            SummaryRow(
                label = strings.totalUpfrontRent + ":",
                value = formattedUpfrontPrice,
                valueColor = SuccessGreen,
                isBold = true
            )

            val feeText = if (state.hasViewingFee == true) {
                val f = state.viewingFee.toDoubleOrNull() ?: 0.0
                if (f > 0) CurrencyUtils.formatTzs(f) else (if (isSwahili) "Inalipiwa" else "Applicable")
            } else (if (isSwahili) "Bure (Direct by Owner)" else "Free (Direct by Owner)")

            SummaryRow(
                label = if (isSwahili) "Ada ya Kuona Nyumba:" else "Viewing Fee:",
                value = feeText
            )

            val photoCount = state.existingImages.size + state.images.size
            SummaryRow(
                label = "${strings.photosCountLabel}:",
                value = "$photoCount"
            )

            SummaryRow(
                label = "${strings.phoneNumber}:",
                value = state.contactPhone.ifBlank { "—" }
            )

            val authStatus = if (state.ownerAuthorized) "✓ ${strings.verifiedConfirmed}" else "✗ ${strings.notConfirmed}"
            SummaryRow(
                label = if (isSwahili) "Idhini ya Mmiliki:" else "Owner Authorization:",
                value = authStatus,
                valueColor = if (state.ownerAuthorized) SuccessGreen else Color(0xFFDC2626)
            )
        }
    }
}

@Composable
internal fun SummaryRow(
    label: String,
    value: String,
    valueColor: Color = TextDark,
    isBold: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(text = label, fontSize = 12.sp, color = TextMuted)
        Text(text = value, fontSize = 12.sp, color = valueColor, fontWeight = if (isBold) FontWeight.Bold else FontWeight.Medium)
    }
}

// =============================================================================
// FOOTER ACTIONS
// =============================================================================

@Composable
private fun UploadProgressAndRetryCard(
    state: PropertyFormState,
    onRetryUpload: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isRetry = state.hasPendingUploadRetry && !state.isSubmitting
    val bgColor = if (isRetry) Color(0xFFFFFBEB) else Color(0xFFEFF6FF)
    val borderColor = if (isRetry) Color(0xFFF59E0B) else PrimaryNavy.copy(alpha = 0.35f)

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = bgColor,
        border = BorderStroke(1.5.dp, borderColor),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = if (isRetry) Icons.Rounded.CloudOff else Icons.Rounded.CloudUpload,
                    contentDescription = null,
                    tint = if (isRetry) Color(0xFFB45309) else PrimaryNavy,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isRetry) strings.draftSavedRetryTitle else strings.uploadProgressTitle,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.5.sp,
                        color = if (isRetry) Color(0xFF92400E) else PrimaryNavy
                    )
                    if (isRetry) {
                        Text(
                            text = strings.draftSavedRetrySubtitle,
                            fontSize = 11.5.sp,
                            color = Color(0xFF78350F),
                            lineHeight = 16.sp
                        )
                    }
                }
                if (state.isSubmitting) {
                    Text(
                        text = "${(state.uploadProgress * 100).toInt()}%",
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 13.sp,
                        color = PrimaryNavy
                    )
                }
            }

            if (state.isSubmitting) {
                LinearProgressIndicator(
                    progress = { state.uploadProgress.coerceIn(0f, 1f) },
                    modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(4.dp)),
                    color = PrimaryNavy,
                    trackColor = Color(0xFFDBEAFE)
                )
            }

            if (state.uploadItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    state.uploadItems.forEach { item ->
                        val (chipBg, chipFg, statusLabel, statusIcon) = when (item.status) {
                            UploadItemStatus.DONE -> Quad(Color(0xFFDCFCE7), Color(0xFF15803D), strings.uploadStateDone, Icons.Rounded.CheckCircle)
                            UploadItemStatus.UPLOADING -> Quad(Color(0xFFDBEAFE), PrimaryNavy, strings.uploadStateUploading, Icons.Rounded.Sync)
                            UploadItemStatus.FAILED -> Quad(Color(0xFFFEE2E2), Color(0xFFDC2626), strings.uploadStateFailed, Icons.Rounded.ErrorOutline)
                            UploadItemStatus.PENDING -> Quad(Color(0xFFF1F5F9), TextMuted, strings.uploadStatePending, Icons.Rounded.Schedule)
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(item.label, fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = TextDark)
                                if (item.status == UploadItemStatus.FAILED && !item.error.isNullOrBlank()) {
                                    Text(item.error, fontSize = 11.sp, color = Color(0xFFDC2626))
                                }
                            }
                            Surface(color = chipBg, shape = RoundedCornerShape(50)) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(statusIcon, null, tint = chipFg, modifier = Modifier.size(13.dp))
                                    Text(statusLabel, color = chipFg, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                }
                            }
                        }
                    }
                }
            }

            if (isRetry) {
                if (!state.errorMessage.isNullOrBlank()) {
                    Text(
                        text = state.errorMessage,
                        fontSize = 11.5.sp,
                        color = Color(0xFFB91C1C),
                        fontWeight = FontWeight.Medium
                    )
                }
                Button(
                    onClick = onRetryUpload,
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth().height(44.dp).pressScale()
                ) {
                    Icon(Icons.Rounded.Refresh, null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(strings.retryUploadPublishLabel, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                }
            }
        }
    }
}

private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

@Composable
private fun WizardFooter(
    currentStep: Int,
    totalSteps: Int = 4,
    isSubmitting: Boolean,
    hasPendingUploadRetry: Boolean = false,
    uploadProgress: Float = 0f,
    uploadStatusMessage: String? = null,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSaveDraft: () -> Unit,
    onSubmit: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    Surface(
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            if (!uploadStatusMessage.isNullOrBlank() || (isSubmitting && uploadProgress > 0f)) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFFEFF6FF))
                        .padding(horizontal = 20.dp, vertical = 8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = uploadStatusMessage ?: "Uploading media...",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                        Text(
                            text = "${(uploadProgress * 100).toInt()}%",
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = { uploadProgress.coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(6.dp),
                        color = PrimaryNavy,
                        trackColor = Color(0xFFDBEAFE)
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
            if (currentStep > 1) {
                OutlinedButton(
                    onClick = onPrevious,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, PrimaryNavy),
                    modifier = Modifier.height(48.dp).weight(0.8f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(16.dp), tint = PrimaryNavy)
                    Spacer(Modifier.width(4.dp))
                    Text(strings.back, color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }

            OutlinedButton(
                onClick = onSaveDraft,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderMuted),
                modifier = Modifier.height(48.dp).weight(0.9f)
            ) {
                Icon(Icons.Rounded.Save, null, modifier = Modifier.size(16.dp), tint = TextMuted)
                Spacer(Modifier.width(4.dp))
                Text("Save Draft", color = TextDark, fontWeight = FontWeight.Bold, fontSize = 12.sp)
            }

            if (currentStep < totalSteps) {
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                    modifier = Modifier.height(48.dp).weight(1.2f)
                ) {
                    Text("Continue", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.width(6.dp))
                    Icon(Icons.AutoMirrored.Filled.ArrowForward, null, modifier = Modifier.size(16.dp), tint = Color.White)
                }
            } else {
                Button(
                    onClick = onSubmit,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (hasPendingUploadRetry) PrimaryNavy else SuccessGreen
                    ),
                    modifier = Modifier.height(48.dp).weight(1.3f)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Submitting...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        Icon(
                            if (hasPendingUploadRetry) Icons.Rounded.Refresh else Icons.Rounded.Publish,
                            null,
                            modifier = Modifier.size(18.dp),
                            tint = Color.White
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(
                            if (hasPendingUploadRetry) strings.retryUploadPublishLabel else "Publish Listing",
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}
}

// =============================================================================
// INDIVIDUAL UNIT EDIT DIALOG
// =============================================================================

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun IndividualUnitEditDialog(
    unitIndex: Int,
    unit: Room,
    onSave: (Room) -> Unit,
    onDismiss: () -> Unit
) {
    var labelInput by remember { mutableStateOf(unit.unitNumber ?: "Unit ${unitIndex + 1}") }
    var rentInput by remember { mutableStateOf(if (unit.price > 0) unit.price.toInt().toString() else "") }
    var advanceInput by remember { mutableStateOf(unit.rentAdvanceMonths.toString()) }
    var selectedStatus by remember { mutableStateOf(unit.status) }
    var selectedCategory by remember { mutableStateOf(unit.effectiveCategory) }

    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            Button(
                onClick = {
                    val p = rentInput.filter { it.isDigit() }.toDoubleOrNull() ?: unit.price
                    val adv = advanceInput.filter { it.isDigit() }.toIntOrNull() ?: unit.rentAdvanceMonths
                    val updated = unit.copy(
                        unitNumber = labelInput,
                        title = "${unit.title?.substringBefore(" - ") ?: "Building"} - $labelInput",
                        price = p,
                        rentAdvanceMonths = adv,
                        status = selectedStatus,
                        isAvailable = "AVAILABLE".equals(selectedStatus, ignoreCase = true),
                        category = selectedCategory,
                        propertyType = selectedCategory
                    )
                    onSave(updated)
                },
                colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Save Unit Changes", fontWeight = FontWeight.Bold)
            }
        },
        dismissButton = {
            OutlinedButton(onClick = onDismiss, shape = RoundedCornerShape(10.dp)) {
                Text("Cancel")
            }
        },
        title = {
            Text("Edit Unit: $labelInput", fontWeight = FontWeight.Bold, fontSize = 16.sp)
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                OutlinedTextField(
                    value = labelInput,
                    onValueChange = { labelInput = it },
                    label = { Text("Unit Label / Room No.") },
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = rentInput,
                    onValueChange = { rentInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Monthly Rent (TZS)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                OutlinedTextField(
                    value = advanceInput,
                    onValueChange = { advanceInput = it.filter { c -> c.isDigit() } },
                    label = { Text("Advance Months") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                Text("Availability Status:", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = TextDark)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("AVAILABLE", "RESERVED", "RENTED", "PENDING").forEach { st ->
                        FilterChip(
                            selected = selectedStatus.equals(st, ignoreCase = true),
                            onClick = { selectedStatus = st },
                            label = { Text(st, fontSize = 10.sp) },
                            shape = RoundedCornerShape(8.dp)
                        )
                    }
                }
            }
        },
        shape = RoundedCornerShape(18.dp)
    )
}

// =============================================================================
// REUSABLE FORM COMPONENTS
// =============================================================================

@Composable
private fun StatusBadge(status: String) {
    val (bg, fg, label) = when (status.uppercase()) {
        "AVAILABLE" -> Triple(Color(0xFFDCFCE7), Color(0xFF15803D), "✓ Available")
        "RESERVED" -> Triple(Color(0xFFFEF3C7), Color(0xFFB45309), "🔒 Reserved")
        "RENTED" -> Triple(Color(0xFFE0E7FF), Color(0xFF4338CA), "🏠 Rented")
        "PENDING" -> Triple(Color(0xFFF3F4F6), Color(0xFF4B5563), "⏳ Pending")
        else -> Triple(Color(0xFFF3F4F6), Color(0xFF4B5563), status)
    }

    Surface(color = bg, shape = CircleShape) {
        Text(
            text = label,
            color = fg,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
        )
    }
}

@Composable
internal fun SectionTitle(
    title: String,
    subtitle: String,
    icon: ImageVector
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Surface(
            color = PrimaryNavy.copy(alpha = 0.1f),
            shape = RoundedCornerShape(8.dp),
            modifier = Modifier.size(36.dp)
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(icon, null, tint = PrimaryNavy, modifier = Modifier.size(20.dp))
            }
        }
        Spacer(Modifier.width(12.dp))
        Column {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = subtitle,
                fontSize = 12.sp,
                color = TextMuted
            )
        }
    }
}

@Composable
private fun CategoryCard(
    item: CategoryDisplayItem,
    isSelected: Boolean,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val localizedTitle = when (item.title) {
        "Single Room" -> strings.singleRoom
        "Self-Contained" -> strings.selfContained
        "Room & Sitting Room" -> if (strings.language == "Swahili") "Sebule na Chumba" else "Room & Sitting Room"
        "Apartment" -> strings.apartment
        "House" -> strings.house
        "Office / Frame" -> strings.officeFrame
        else -> item.title
    }

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) Color(0xFFEEF2FF) else Color(0xFFFFFFFF),
        border = BorderStroke(1.5.dp, if (isSelected) PrimaryNavy else BorderMuted),
        modifier = modifier.height(84.dp)
    ) {
        Row(
            modifier = Modifier.padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .background(if (isSelected) PrimaryNavy.copy(alpha = 0.12f) else Color(0xFFF1F5F9), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    item.icon,
                    null,
                    tint = PrimaryNavy,
                    modifier = Modifier.size(20.dp)
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = localizedTitle,
                    fontWeight = FontWeight.Bold,
                    fontSize = 13.sp,
                    color = TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (isSelected) {
                Icon(
                    Icons.Rounded.CheckCircle,
                    null,
                    tint = PrimaryNavy,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
internal fun DropdownSelector(
    label: String,
    selectedText: String,
    isExpanded: Boolean,
    onExpandChange: (Boolean) -> Unit,
    items: List<String>,
    enabled: Boolean = true,
    onItemSelected: (String) -> Unit,
    isError: Boolean = false
) {
    Column {
        Text(text = label, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Spacer(Modifier.height(6.dp))
        Box {
            Surface(
                onClick = { if (enabled) onExpandChange(!isExpanded) },
                shape = RoundedCornerShape(12.dp),
                color = if (enabled) Color.White else Color(0xFFF1F5F9),
                border = BorderStroke(1.dp, if (isError) Color(0xFFEF4444) else BorderMuted),
                modifier = Modifier.fillMaxWidth().height(52.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = selectedText,
                        color = if (enabled) TextDark else TextMuted,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Icon(
                        if (isExpanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
                        null,
                        tint = TextMuted
                    )
                }
            }

            DropdownMenu(
                expanded = isExpanded,
                onDismissRequest = { onExpandChange(false) },
                modifier = Modifier.fillMaxWidth(0.9f).background(Color.White)
            ) {
                items.forEach { item ->
                    DropdownMenuItem(
                        text = { Text(item, fontSize = 13.sp, color = TextDark) },
                        onClick = { onItemSelected(item) }
                    )
                }
            }
        }
    }
}

@Composable
internal fun ChipSelectionGroup(
    title: String,
    subtitle: String,
    options: List<String>,
    selected: String?,
    onSelect: (String) -> Unit,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    Column {
        Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Text(text = subtitle, fontSize = 11.sp, color = TextMuted)
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(options) { opt ->
                val isSelected = selected == opt
                Surface(
                    onClick = { onSelect(opt) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) PrimaryNavy else Color(0xFFF1F5F9),
                    border = BorderStroke(1.dp, if (isSelected) PrimaryNavy else BorderMuted),
                    modifier = Modifier.height(40.dp)
                ) {
                    Box(modifier = Modifier.padding(horizontal = 14.dp), contentAlignment = Alignment.Center) {
                        Text(
                            text = opt,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                            color = if (isSelected) Color.White else TextDark
                        )
                    }
                }
            }
        }
        if (isError && errorMessage != null) {
            ValidationErrorText(errorMessage)
        }
    }
}

@Composable
internal fun BooleanChoiceField(
    title: String,
    subtitle: String,
    value: Boolean?,
    onChange: (Boolean) -> Unit,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    Column {
        Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Text(text = subtitle, fontSize = 11.sp, color = TextMuted)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val isYes = value == true
            Surface(
                onClick = { onChange(true) },
                shape = RoundedCornerShape(10.dp),
                color = if (isYes) PrimaryNavy else Color(0xFFF1F5F9),
                border = BorderStroke(1.dp, if (isYes) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(42.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        null,
                        tint = if (isYes) Color.White else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Ndiyo (Yes)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (isYes) Color.White else TextDark
                    )
                }
            }

            val isNo = value == false
            Surface(
                onClick = { onChange(false) },
                shape = RoundedCornerShape(10.dp),
                color = if (isNo) PrimaryNavy else Color(0xFFF1F5F9),
                border = BorderStroke(1.dp, if (isNo) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(42.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        null,
                        tint = if (isNo) Color.White else TextMuted,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "Hapana (No)",
                        fontWeight = FontWeight.Bold,
                        fontSize = 12.sp,
                        color = if (isNo) Color.White else TextDark
                    )
                }
            }
        }
        if (isError && errorMessage != null) {
            ValidationErrorText(errorMessage)
        }
    }
}

@Composable
internal fun NumericCounterField(
    title: String,
    subtitle: String,
    value: String,
    minValue: Int,
    onChange: (String) -> Unit,
    isError: Boolean = false,
    errorMessage: String? = null
) {
    val currentInt = value.toIntOrNull() ?: minValue
    Column {
        Text(text = title, fontSize = 13.sp, fontWeight = FontWeight.Bold, color = TextDark)
        Text(text = subtitle, fontSize = 11.sp, color = TextMuted)
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(
                onClick = {
                    val newVal = (currentInt - 1).coerceAtLeast(minValue)
                    onChange(newVal.toString())
                },
                modifier = Modifier
                    .size(42.dp)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Rounded.Remove, null, tint = PrimaryNavy)
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = Color.White,
                border = BorderStroke(1.dp, if (isError) Color(0xFFEF4444) else BorderMuted),
                modifier = Modifier.weight(1f).height(42.dp).padding(horizontal = 8.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "$currentInt",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp,
                        color = PrimaryNavy
                    )
                }
            }

            IconButton(
                onClick = {
                    val newVal = currentInt + 1
                    onChange(newVal.toString())
                },
                modifier = Modifier
                    .size(42.dp)
                    .background(Color(0xFFF1F5F9), RoundedCornerShape(10.dp))
            ) {
                Icon(Icons.Rounded.Add, null, tint = PrimaryNavy)
            }
        }
        if (isError && errorMessage != null) {
            ValidationErrorText(errorMessage)
        }
    }
}

@Composable
internal fun ValidationErrorText(message: String) {
    Row(
        modifier = Modifier.padding(top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(Icons.Rounded.ErrorOutline, null, tint = Color(0xFFDC2626), modifier = Modifier.size(14.dp))
        Spacer(Modifier.width(4.dp))
        Text(
            text = message,
            color = Color(0xFFDC2626),
            fontSize = 11.5.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

// =============================================================================
// CATEGORY-SPECIFIC FORM IMPLEMENTATIONS
// =============================================================================

@Composable
private fun SingleRoomFields(
    state: PropertyFormState,
    onSharedToiletRatio: (String) -> Unit,
    onElectricity: (String) -> Unit,
    onGateCurfew: (String) -> Unit,
    onToggleAmenity: (String) -> Unit = {}
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ChipSelectionGroup(
            title = if (isSwahili) "Uwiano wa Choo cha Pamoja" else "Shared Toilet Ratio",
            subtitle = if (isSwahili) "Idadi ya vyumba vinavyotumia choo kimoja" else "Ratio of rooms sharing a toilet",
            options = listOf("1:2", "1:3", "1:4", "1:5+"),
            selected = state.singleRoomSharedToiletRatio,
            onSelect = onSharedToiletRatio,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomSharedToiletRatio"),
            errorMessage = state.step2Errors["singleRoomSharedToiletRatio"]
        )

        ChipSelectionGroup(
            title = if (isSwahili) "Mpangilio wa Umeme" else "Electricity Arrangement",
            subtitle = if (isSwahili) "Mita ya pamoja au sub-meter" else "Shared meter or sub-meter",
            options = listOf("Shared LUKU", "Sub-meter"),
            selected = state.singleRoomElectricity,
            onSelect = onElectricity,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomElectricity"),
            errorMessage = state.step2Errors["singleRoomElectricity"]
        )

        ChipSelectionGroup(
            title = if (isSwahili) "Muda wa Kufunga Geti" else "Gate Curfew",
            subtitle = if (isSwahili) "Muda wa mwisho wa kuingia" else "Access curfew time",
            options = listOf("24/7 Access", "10:00 PM", "11:00 PM", "12:00 AM"),
            selected = state.singleRoomGateCurfew,
            onSelect = onGateCurfew,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomGateCurfew"),
            errorMessage = state.step2Errors["singleRoomGateCurfew"]
        )

        // Optional Room Condition & Setup Tags
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = strings.roomConditionTags,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Text(
                text = if (isSwahili) "Chagua sifa za ziada za chumba (Hiari)" else "Select optional room condition tags",
                fontSize = 11.sp,
                color = TextMuted
            )
            Spacer(Modifier.height(4.dp))
            val optionalTags = listOf(
                strings.tiledFloor,
                strings.ceilingFan,
                strings.goodVentilation,
                strings.basicUnfurnished
            )
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                optionalTags.forEach { tag ->
                    val isSelected = tag in state.selectedAmenities
                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleAmenity(tag) },
                        label = { Text(tag, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                        leadingIcon = null,
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFEEF2FF),
                            selectedLabelColor = PrimaryNavy,
                            containerColor = Color(0xFFF8FAFC),
                            labelColor = TextDark
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = BorderMuted,
                            selectedBorderColor = PrimaryNavy,
                            borderWidth = 1.dp,
                            selectedBorderWidth = 1.5.dp
                        ),
                        shape = RoundedCornerShape(10.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SelfContainedFields(
    state: PropertyFormState,
    onIndependentLuku: (Boolean) -> Unit,
    onTilesAndGypsum: (Boolean) -> Unit,
    onWardrobe: (Boolean) -> Unit,
    onWaterBackup: (Boolean) -> Unit,
    onIsFenced: (Boolean) -> Unit,
    onParking: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        BooleanChoiceField(
            title = "LUKU ya Kujitegemea (Independent Meter)",
            subtitle = "Mpangaji ana mita yake pekee ya umeme",
            value = state.selfContainedIndependentLuku,
            onChange = onIndependentLuku,
            isError = state.showValidationErrors && state.step2Errors.containsKey("selfContainedIndependentLuku"),
            errorMessage = state.step2Errors["selfContainedIndependentLuku"]
        )

        BooleanChoiceField(
            title = "Sakata la Tiles na Gypsum Ceiling",
            subtitle = "Chumba kina tiles chini na ceiling ya gypsum",
            value = state.selfContainedTilesAndGypsum,
            onChange = onTilesAndGypsum,
            isError = state.showValidationErrors && state.step2Errors.containsKey("selfContainedTilesAndGypsum"),
            errorMessage = state.step2Errors["selfContainedTilesAndGypsum"]
        )

        BooleanChoiceField(
            title = "Kabati la Nguo la Ndani (Built-in Wardrobe)",
            subtitle = "Kuna kabati lililowekwa ukutani la kuhifadhia nguo",
            value = state.selfContainedWardrobe,
            onChange = onWardrobe,
            isError = state.showValidationErrors && state.step2Errors.containsKey("selfContainedWardrobe"),
            errorMessage = state.step2Errors["selfContainedWardrobe"]
        )

        BooleanChoiceField(
            title = "Akiba ya Maji / Simtank (Water Backup)",
            subtitle = "Kuna tanki la akiba ya maji linapokata",
            value = state.selfContainedWaterBackup,
            onChange = onWaterBackup,
            isError = state.showValidationErrors && state.step2Errors.containsKey("selfContainedWaterBackup"),
            errorMessage = state.step2Errors["selfContainedWaterBackup"]
        )

        BooleanChoiceField(
            title = "Nyumba Ina Uzio / Fensi (Fenced Compound)",
            subtitle = "Eneo lote limezungukwa na ukuta au fensi yenye geti",
            value = state.selfContainedIsFenced,
            onChange = onIsFenced,
            isError = state.showValidationErrors && state.step2Errors.containsKey("selfContainedIsFenced"),
            errorMessage = state.step2Errors["selfContainedIsFenced"]
        )

        BooleanChoiceField(
            title = "Eneo la Maegesho ya Gari (Car Parking)",
            subtitle = "Kuna nafasi salama ya kuegesha gari ndani ya uwanja",
            value = state.selfContainedParking,
            onChange = onParking,
            isError = state.showValidationErrors && state.step2Errors.containsKey("selfContainedParking"),
            errorMessage = state.step2Errors["selfContainedParking"]
        )
    }
}

@Composable
private fun RoomSittingFields(
    state: PropertyFormState,
    onIndependentLuku: (Boolean) -> Unit,
    onSeparateKitchen: (Boolean) -> Unit,
    onToiletsCount: (String) -> Unit,
    onIsFenced: (Boolean) -> Unit,
    onParking: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        BooleanChoiceField(
            title = "LUKU ya Kujitegemea (Independent Meter)",
            subtitle = "Mpangaji ana mita yake binafsi ya umeme",
            value = state.roomSittingIndependentLuku,
            onChange = onIndependentLuku,
            isError = state.showValidationErrors && state.step2Errors.containsKey("roomSittingIndependentLuku"),
            errorMessage = state.step2Errors["roomSittingIndependentLuku"]
        )

        BooleanChoiceField(
            title = "Jiko Lililojitegemea (Separate Kitchen)",
            subtitle = "Sebule na chumba vina jiko la pekee la ndani",
            value = state.roomSittingSeparateKitchen,
            onChange = onSeparateKitchen,
            isError = state.showValidationErrors && state.step2Errors.containsKey("roomSittingSeparateKitchen"),
            errorMessage = state.step2Errors["roomSittingSeparateKitchen"]
        )

        NumericCounterField(
            title = "Idadi ya Vyoo / Bafu (Toilets / Bathrooms Count)",
            subtitle = "Vyoo vilivyopo ndani ya sehemu hii ya mpangaji",
            value = state.roomSittingToiletsCount,
            minValue = 1,
            onChange = onToiletsCount,
            isError = state.showValidationErrors && state.step2Errors.containsKey("roomSittingToiletsCount"),
            errorMessage = state.step2Errors["roomSittingToiletsCount"]
        )

        BooleanChoiceField(
            title = "Nyumba Ina Uzio / Fensi (Fenced Compound)",
            subtitle = "Ukuta na geti la usalama kuzunguka uwanja",
            value = state.roomSittingIsFenced,
            onChange = onIsFenced,
            isError = state.showValidationErrors && state.step2Errors.containsKey("roomSittingIsFenced"),
            errorMessage = state.step2Errors["roomSittingIsFenced"]
        )

        BooleanChoiceField(
            title = "Maegesho ya Gari (Car Parking Space)",
            subtitle = "Eneo salama la kuegesha gari",
            value = state.roomSittingParking,
            onChange = onParking,
            isError = state.showValidationErrors && state.step2Errors.containsKey("roomSittingParking"),
            errorMessage = state.step2Errors["roomSittingParking"]
        )
    }
}

@Composable
private fun ApartmentFields(
    state: PropertyFormState,
    onBedrooms: (String) -> Unit,
    onBathrooms: (String) -> Unit,
    onFurnishing: (String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                NumericCounterField(
                    title = if (isSwahili) "Vyumba vya Kulala" else "Bedrooms",
                    subtitle = if (isSwahili) "Jumla ya vyumba vya kulala" else "Total bedrooms",
                    value = state.apartmentBedrooms,
                    minValue = 1,
                    onChange = onBedrooms,
                    isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentBedrooms"),
                    errorMessage = state.step2Errors["apartmentBedrooms"]
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                NumericCounterField(
                    title = if (isSwahili) "Vyoo na Bafu" else "Bathrooms",
                    subtitle = if (isSwahili) "Jumla ya vyoo na bafu" else "Total bathrooms",
                    value = state.apartmentBathrooms,
                    minValue = 1,
                    onChange = onBathrooms,
                    isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentBathrooms"),
                    errorMessage = state.step2Errors["apartmentBathrooms"]
                )
            }
        }

        val furnishingOptions = if (isSwahili) {
            listOf("Bila Samani", "Kiasi", "Kamilifu")
        } else {
            listOf("Unfurnished", "Semi-Furnished", "Fully Furnished")
        }

        ChipSelectionGroup(
            title = if (isSwahili) "Hali ya Samani" else "Furnishing Status",
            subtitle = if (isSwahili) "Chagua hali ya samani kwenye fleti" else "Select furnishing condition of apartment",
            options = furnishingOptions,
            selected = state.apartmentFurnishing,
            onSelect = onFurnishing,
            isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentFurnishing"),
            errorMessage = state.step2Errors["apartmentFurnishing"]
        )
    }
}

@Composable
private fun HouseFields(
    state: PropertyFormState,
    onBedrooms: (String) -> Unit,
    onMasterBedrooms: (String) -> Unit,
    onIsStandalone: (Boolean) -> Unit,
    onServantQuarter: (Boolean) -> Unit,
    onParkingCapacity: (String) -> Unit,
    onIndependentLuku: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                NumericCounterField(
                    title = "Jumla ya Vyumba (Total Bedrooms)",
                    subtitle = "Vyumba vyote vya kulala",
                    value = state.houseBedrooms,
                    minValue = 1,
                    onChange = onBedrooms,
                    isError = state.showValidationErrors && state.step2Errors.containsKey("houseBedrooms"),
                    errorMessage = state.step2Errors["houseBedrooms"]
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                NumericCounterField(
                    title = "Vyumba vya Master (Master Bedrooms)",
                    subtitle = "Vyumba vyenye choo ndani",
                    value = state.houseMasterBedrooms,
                    minValue = 0,
                    onChange = onMasterBedrooms,
                    isError = state.showValidationErrors && state.step2Errors.containsKey("houseMasterBedrooms"),
                    errorMessage = state.step2Errors["houseMasterBedrooms"]
                )
            }
        }

        BooleanChoiceField(
            title = "Nyumba Inajitegemea Uani (Standalone Compound)",
            subtitle = "Nyumba ya pekee kwenye uwanja bila wapangaji wengine",
            value = state.houseIsStandalone,
            onChange = onIsStandalone,
            isError = state.showValidationErrors && state.step2Errors.containsKey("houseIsStandalone"),
            errorMessage = state.step2Errors["houseIsStandalone"]
        )

        BooleanChoiceField(
            title = "Nyumba ya Mtumishi /SQ (Servant Quarter)",
            subtitle = "Kuna kibanda/nyumba ndogo ya pembeni ya mtumishi",
            value = state.houseServantQuarter,
            onChange = onServantQuarter,
            isError = state.showValidationErrors && state.step2Errors.containsKey("houseServantQuarter"),
            errorMessage = state.step2Errors["houseServantQuarter"]
        )

        NumericCounterField(
            title = "Uwezo wa Maegesho ya Magari (Parking Capacity)",
            subtitle = "Idadi ya mageti/magari yanayotosha uwanjani",
            value = state.houseParkingCapacity,
            minValue = 1,
            onChange = onParkingCapacity,
            isError = state.showValidationErrors && state.step2Errors.containsKey("houseParkingCapacity"),
            errorMessage = state.step2Errors["houseParkingCapacity"]
        )

        BooleanChoiceField(
            title = "LUKU ya Kujitegemea (Independent Meter)",
            subtitle = "Mita ya umeme ya pekee kwa nyumba hii",
            value = state.houseIndependentLuku,
            onChange = onIndependentLuku,
            isError = state.showValidationErrors && state.step2Errors.containsKey("houseIndependentLuku"),
            errorMessage = state.step2Errors["houseIndependentLuku"]
        )
    }
}

@Composable
private fun OfficeFrameFields(
    state: PropertyFormState,
    onSpaceType: (String) -> Unit,
    onElectricityPhase: (String) -> Unit,
    onFacesMainRoad: (Boolean) -> Unit,
    onPrivateToilet: (Boolean) -> Unit,
    onPriceIncludesTax: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ChipSelectionGroup(
            title = "Aina ya Nafasi (Space Type)",
            subtitle = "Fremu ya biashara, ofisi au godown",
            options = listOf("Frame", "Office", "Godown"),
            selected = state.officeSpaceType,
            onSelect = onSpaceType,
            isError = state.showValidationErrors && state.step2Errors.containsKey("officeSpaceType"),
            errorMessage = state.step2Errors["officeSpaceType"]
        )

        ChipSelectionGroup(
            title = "Awamu ya Umeme (Electricity Phase)",
            subtitle = "Single Phase kwa matumizi ya kawaida, Three Phase kwa mitambo",
            options = listOf("Single Phase", "Three Phase"),
            selected = state.officeElectricityPhase,
            onSelect = onElectricityPhase,
            isError = state.showValidationErrors && state.step2Errors.containsKey("officeElectricityPhase"),
            errorMessage = state.step2Errors["officeElectricityPhase"]
        )

        BooleanChoiceField(
            title = "Inaangalia Barabara Kuu (Faces Main Road)",
            subtitle = "Ina uonekano wa moja kwa moja barabarani",
            value = state.officeFacesMainRoad,
            onChange = onFacesMainRoad,
            isError = state.showValidationErrors && state.step2Errors.containsKey("officeFacesMainRoad"),
            errorMessage = state.step2Errors["officeFacesMainRoad"]
        )

        BooleanChoiceField(
            title = "Choo Binafsi cha Ndani (Private Toilet)",
            subtitle = "Choo cha pekee ndani ya ofisi/fremu",
            value = state.officePrivateToilet,
            onChange = onPrivateToilet,
            isError = state.showValidationErrors && state.step2Errors.containsKey("officePrivateToilet"),
            errorMessage = state.step2Errors["officePrivateToilet"]
        )

        BooleanChoiceField(
            title = "Kodi Inajumuisha Kodi za Serikali (Price Includes Taxes)",
            subtitle = "VAT au withholding tax imejumuishwa kwenye bei",
            value = state.officePriceIncludesTax,
            onChange = onPriceIncludesTax,
            isError = state.showValidationErrors && state.step2Errors.containsKey("officePriceIncludesTax"),
            errorMessage = state.step2Errors["officePriceIncludesTax"]
        )
    }
}
