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

data class FloorConfig(
    val floorNumber: Int = 1,
    val numRooms: Int = 0,
    val startRoomNumber: Int = 1,
    val prefix: String = ""
)

data class RoomTemplate(
    val id: String = "",
    val name: String = "",
    val price: String = "",
    val type: String = "Apartment",
    val amenities: Set<String> = emptySet(),
    val rooms: String = "1",
    val baths: String = "1",
    val area: String = ""
)

enum class LocationResolvingState {
    NONE,
    PENDING,
    RESOLVED,
    FAILED,
    GPS_ERROR
}

data class BuildingCategoryConfig(
    val category: String = "Single Room",
    val unitCount: Int = 1,
    val monthlyRent: Double = 180000.0
)

data class PropertyFormState(
    val currentStep: Int = 1,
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
    val defaultRent: String = "180000",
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
    val singleRoomWaterSource: String? = null,
    val singleRoomGateCurfew: String? = null,
    val singleRoomLandlordOnPremises: Boolean? = null,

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
    val apartmentServiceCharges: Boolean? = null,
    val apartmentGenerator: Boolean? = null,
    val apartmentSecurity: Boolean? = null,
    val apartmentAirConditioning: Boolean? = null,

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

    // Building Mode & Individual Unit Management
    val selectedBuildingCategories: Set<String> = emptySet(),
    val buildingCategoryConfigs: Map<String, BuildingCategoryConfig> = emptyMap(),
    val numFloors: String = "1",
    val floorConfigs: List<FloorConfig> = listOf(FloorConfig(floorNumber = 1, numRooms = 10, startRoomNumber = 101)),
    val roomTemplates: List<RoomTemplate> = listOf(
        RoomTemplate(id = "single", name = "Single Room", price = "150000", type = "Single Room"),
        RoomTemplate(id = "self_contained", name = "Self-Contained", price = "250000", type = "Self-Contained"),
        RoomTemplate(id = "apartment", name = "Apartment", price = "400000", type = "Apartment")
    ),
    val generatedUnits: List<Room> = emptyList(),
    val unitImages: Map<Int, List<KmpFile>> = emptyMap(),
    val selectedUnits: Set<Int> = emptySet(),
    val unitSearchQuery: String = "",
    val unitFilterFloor: Int? = null,
    val unitFilterStatus: String? = null,
    val editingUnitIndex: Int? = null,
    val editingUnit: Room? = null,
    val showEditUnitModal: Boolean = false,
    val isDraft: Boolean = false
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
    onUpdateFloorConfig: (Int, (FloorConfig) -> FloorConfig) -> Unit = { _, _ -> },
    onAddRoomTemplate: () -> Unit = {},
    onUpdateRoomTemplate: (String, (RoomTemplate) -> RoomTemplate) -> Unit = { _, _ -> },
    onGenerateUnits: (Int, Int, Int, String) -> Unit = { _, _, _, _ -> },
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
    onVideoSelected: (KmpFile) -> Unit = {},
    onContractSelected: (KmpFile) -> Unit = {},
    onRemoveImages: () -> Unit = {},
    onRemoveVideo: () -> Unit = {},
    onRemoveContract: () -> Unit = {},
    onSubmit: () -> Unit = {},
    onSaveDraft: () -> Unit = {},
    onSuccessDismissed: () -> Unit = {},
    onErrorDismissed: () -> Unit = {},
    onBack: () -> Unit = {},

    // Wizard-specific actions
    onCategorySelected: (String) -> Unit = onPropertyTypeChange,
    onToggleBuildingCategory: (String) -> Unit = {},
    onUpdateBuildingCategoryConfig: (String, Int?, Double?) -> Unit = { _, _, _ -> },
    onRemoveBuildingCategory: (String) -> Unit = {},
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
    onSingleRoomWaterSource: (String) -> Unit = {},
    onSingleRoomGateCurfew: (String) -> Unit = {},
    onSingleRoomLandlordOnPremises: (Boolean) -> Unit = {},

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
    onApartmentServiceCharges: (Boolean) -> Unit = {},
    onApartmentGenerator: (Boolean) -> Unit = {},
    onApartmentSecurity: (Boolean) -> Unit = {},
    onApartmentAirConditioning: (Boolean) -> Unit = {},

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

        Column(
            modifier = containerModifier
                .fillMaxHeight()
                .clip(if (isExpanded || isMedium) RoundedCornerShape(20.dp) else RoundedCornerShape(0.dp))
                .background(Color.White)
        ) {
            // Header
            WizardHeader(
                currentStep = state.currentStep,
                totalSteps = 4,
                postMode = state.postMode,
                category = state.category,
                onBack = {
                    if (state.currentStep > 1) {
                        onStepChanged(state.currentStep - 1)
                    } else {
                        onBack()
                    }
                }
            )

            // Step Progress Bar
            WizardProgressBar(currentStep = state.currentStep, totalSteps = 4)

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
                // Global Error Banner if any
                if (state.errorMessage != null) {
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
                                Icon(Icons.Rounded.Close, "Dismiss", tint = Color(0xFF991B1B), modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }

                when (state.currentStep) {
                    1 -> Step1BasicInfo(
                        state = state,
                        isExpanded = isExpanded,
                        onPostModeChange = onPostModeChange,
                        onPropertyNameChange = onPropertyNameChange,
                        onCategorySelected = onCategorySelected,
                        onToggleBuildingCategory = onToggleBuildingCategory,
                        onUpdateBuildingCategoryConfig = onUpdateBuildingCategoryConfig,
                        onRemoveBuildingCategory = onRemoveBuildingCategory,
                        onPriceChange = onPriceChange,
                        onAdvanceMonthsSelected = onAdvanceMonthsSelected,
                        onCustomAdvanceMonthsChange = onCustomAdvanceMonthsChange,
                        onHasViewingFeeChanged = onHasViewingFeeChanged,
                        onViewingFeeChanged = onViewingFeeChanged,
                        onTitleChange = onTitleChange,
                        onOwnerAuthorizedChanged = onOwnerAuthorizedChanged
                    )

                    2 -> Step2LocationInfo(
                        state = state,
                        isExpanded = isExpanded,
                        onRegionSelected = onRegionSelected,
                        onDistrictSelected = onDistrictSelected,
                        onMtaaSelected = onMtaaSelected,
                        onDistanceFromRoadChanged = onDistanceFromRoadChanged,
                        onLocationSelected = onLocationSelected,
                        onClearLocation = onClearLocation,
                        onLatitudeChange = onLatitudeChange,
                        onLongitudeChange = onLongitudeChange,
                        onManualAddressChange = onManualAddressChange,
                        onToggleAmenity = onToggleAmenity
                    )

                    3 -> Step3DynamicDetails(
                        state = state,
                        isExpanded = isExpanded,
                        onChangeCategory = { onStepChanged(1) },
                        onUnitLabelChange = onUnitLabelChange,
                        onNumFloorsChange = onNumFloorsChange,
                        onGenerateUnits = onGenerateUnits,
                        onOpenEditUnitModal = onOpenEditUnitModal,
                        onDeleteUnitAt = onDeleteUnitAt,
                        onSingleRoomSharedToiletRatio = onSingleRoomSharedToiletRatio,
                        onSingleRoomElectricity = onSingleRoomElectricity,
                        onSingleRoomWaterSource = onSingleRoomWaterSource,
                        onSingleRoomGateCurfew = onSingleRoomGateCurfew,
                        onSingleRoomLandlordOnPremises = onSingleRoomLandlordOnPremises,
                        onToggleAmenity = onToggleAmenity,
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
                        onApartmentServiceCharges = onApartmentServiceCharges,
                        onApartmentGenerator = onApartmentGenerator,
                        onApartmentSecurity = onApartmentSecurity,
                        onApartmentAirConditioning = onApartmentAirConditioning,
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

                    else -> Step4MediaAndRules(
                        state = state,
                        isExpanded = isExpanded,
                        onAddImages = { imagesPicker.launch() },
                        onAddVideo = { videoPicker.launch() },
                        onAddContract = { contractPicker.launch() },
                        onRemoveImages = onRemoveImages,
                        onRemoveVideo = onRemoveVideo,
                        onRemoveContract = onRemoveContract
                    )
                }

                Spacer(Modifier.height(32.dp))
            }

            // Footer Navigation Bar
            WizardFooter(
                currentStep = state.currentStep,
                totalSteps = 4,
                isSubmitting = state.isSubmitting,
                uploadProgress = state.uploadProgress,
                uploadStatusMessage = state.uploadStatusMessage,
                onPrevious = {
                    if (state.currentStep > 1) {
                        onStepChanged(state.currentStep - 1)
                    } else {
                        onBack()
                    }
                },
                onNext = {
                    if (state.currentStep < 4) {
                        onStepChanged(state.currentStep + 1)
                    }
                },
                onSaveDraft = onSaveDraft,
                onSubmit = onSubmit
            )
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
    val modeText = if (postMode == PostMode.BUILDING) "Ghorofa / Complex" else category
    val stepTitle = when (currentStep) {
        1 -> "Aina ya Tangazo & Kodi (Listing & Rent)"
        2 -> "Mahali & Huduma (Location & Facilities)"
        3 -> "Sifa za $modeText (Property Details)"
        else -> "Picha & Publish (Media & Review)"
    }

    val stepSubtitle = when (currentStep) {
        1 -> "Hatua 1/4: Weka aina ya mali, kodi ya mwezi na advance"
        2 -> "Hatua 2/4: Mahali ilipo kwenye ramani na huduma za pamoja"
        3 -> "Hatua 3/4: Sifa maalum za vyumba au jengo"
        else -> "Hatua 4/4: Weka picha na thibitisha kuchapisha"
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
                    .background(Color.White.copy(alpha = 0.15f), CircleShape)
            ) {
                Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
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

@Composable
private fun WizardProgressBar(currentStep: Int, totalSteps: Int = 4) {
    val targetProgress = (currentStep.coerceIn(1, totalSteps)) / totalSteps.toFloat()
    val progress by animateFloatAsState(
        targetValue = targetProgress,
        animationSpec = tween(400)
    )

    LinearProgressIndicator(
        progress = { progress },
        modifier = Modifier.fillMaxWidth().height(4.dp),
        color = AccentGold,
        trackColor = Color(0xFFE2E8F0)
    )
}

// =============================================================================
// STEP 1: LISTING TYPE, CATEGORY & PRICING
// =============================================================================

@Composable
private fun Step1BasicInfo(
    state: PropertyFormState,
    isExpanded: Boolean,
    onPostModeChange: (PostMode) -> Unit,
    onPropertyNameChange: (String) -> Unit,
    onCategorySelected: (String) -> Unit,
    onToggleBuildingCategory: (String) -> Unit,
    onUpdateBuildingCategoryConfig: (String, Int?, Double?) -> Unit,
    onRemoveBuildingCategory: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onAdvanceMonthsSelected: (Int) -> Unit,
    onCustomAdvanceMonthsChange: (String) -> Unit,
    onHasViewingFeeChanged: (Boolean) -> Unit,
    onViewingFeeChanged: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onOwnerAuthorizedChanged: (Boolean) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. LISTING MODE SELECTION: SINGLE UNIT VS BUILDING / COMPLEX
        SectionTitle(
            title = if (isSwahili) "Aina ya Tangazo" else "Listing Type",
            subtitle = if (isSwahili) "Chagua kama unatangaza chumba/nyumba moja au jengo/complex lenye vyumba vingi" else "Select whether you are listing a single unit or an entire building/complex",
            icon = Icons.Rounded.HomeWork
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // Single Unit Card
            val isSingle = state.postMode == PostMode.SINGLE
            Surface(
                onClick = { onPostModeChange(PostMode.SINGLE) },
                shape = RoundedCornerShape(14.dp),
                color = if (isSingle) Color(0xFFEEF2FF) else Color(0xFFFFFFFF),
                border = BorderStroke(if (isSingle) 1.5.dp else 1.dp, if (isSingle) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(100.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Bed,
                            null,
                            tint = PrimaryNavy,
                            modifier = Modifier.size(24.dp)
                        )
                        if (isSingle) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                        }
                    }

                    Column {
                        Text(
                            text = if (isSwahili) "Chumba / Nyumba Moja" else "Single Unit",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextDark
                        )
                        Text(
                            text = if (isSwahili) "Chumba kimoja, fleti au nyumba moja" else "One room, apartment or single house",
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }

            // Building / Complex Card
            val isBuilding = state.postMode == PostMode.BUILDING
            Surface(
                onClick = { onPostModeChange(PostMode.BUILDING) },
                shape = RoundedCornerShape(14.dp),
                color = if (isBuilding) Color(0xFFEEF2FF) else Color(0xFFFFFFFF),
                border = BorderStroke(if (isBuilding) 1.5.dp else 1.dp, if (isBuilding) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(100.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Apartment,
                            null,
                            tint = PrimaryNavy,
                            modifier = Modifier.size(24.dp)
                        )
                        if (isBuilding) {
                            Icon(Icons.Rounded.CheckCircle, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                        }
                    }

                    Column {
                        Text(
                            text = if (isSwahili) "Jengo / Complex" else "Building / Complex",
                            fontWeight = FontWeight.Bold,
                            fontSize = 14.sp,
                            color = TextDark
                        )
                        Text(
                            text = if (isSwahili) "Jengo lenye vyumba au aina mbalimbali za kupangisha" else "Building with multiple rental units or categories",
                            fontSize = 11.sp,
                            color = TextMuted,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // 2. CATEGORY SELECTION & CONFIGURATION
        if (state.postMode == PostMode.SINGLE) {
            SectionTitle(
                title = if (isSwahili) "Aina ya Nyumba" else "Property Category",
                subtitle = if (isSwahili) "Chagua aina inayofaa kwa chumba au nyumba hii" else "Select the category that best describes your property",
                icon = Icons.Rounded.Category
            )

            Spacer(Modifier.height(12.dp))

            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                val rows = categoryList.chunked(if (isExpanded) 3 else 2)
                rows.forEach { rowCategories ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        rowCategories.forEach { item ->
                            val isSelected = state.category == item.title
                            CategoryCard(
                                item = item,
                                isSelected = isSelected,
                                modifier = Modifier.weight(1f),
                                onClick = { onCategorySelected(item.title) }
                            )
                        }
                        if (rowCategories.size < (if (isExpanded) 3 else 2)) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (state.showValidationErrors && state.step1Errors.containsKey("category")) {
                ValidationErrorText(state.step1Errors["category"]!!)
            }
        } else {
            // Building Mode Category Configuration
            SectionTitle(
                title = if (isSwahili) "Jina & Aina za Vyumba Jengoni" else "Building Name & Unit Categories",
                subtitle = if (isSwahili) "Ingiza jina la jengo na uchague aina zote za vyumba zilizopo" else "Enter the building name and select all unit categories present",
                icon = Icons.Rounded.Domain
            )

            Spacer(Modifier.height(12.dp))

            OutlinedTextField(
                value = state.propertyName,
                onValueChange = onPropertyNameChange,
                label = { Text(if (isSwahili) "Jina la Jengo au Complex" else "Building / Complex Name") },
                placeholder = { Text(if (isSwahili) "Mfano: Kinondoni Park Apartments" else "e.g. Kinondoni Park Apartments") },
                isError = state.showValidationErrors && state.step1Errors.containsKey("propertyName"),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (state.showValidationErrors && state.step1Errors.containsKey("propertyName")) {
                ValidationErrorText(state.step1Errors["propertyName"]!!)
            }

            Spacer(Modifier.height(16.dp))

            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, BorderMuted),
                modifier = Modifier.fillMaxWidth().padding(bottom = 14.dp)
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Info, null, tint = PrimaryNavy, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(10.dp))
                    Text(
                        text = if (isSwahili) "Jengo moja linaweza kuwa na aina kadhaa za vyumba kwa wakati mmoja (mfano: Single Room na Self-Contained)." else "One building or complex can contain multiple rental categories simultaneously.",
                        fontSize = 12.sp,
                        color = TextDark,
                        lineHeight = 16.sp
                    )
                }
            }

            Text(
                text = if (isSwahili) "Chagua Aina za Vyumba (Multi-Select Categories):" else "Select Unit Categories (Multi-Select):",
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = TextDark
            )
            Spacer(Modifier.height(8.dp))

            // Multi-select Category Pills
            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                categoryList.forEach { item ->
                    val isSelected = item.title in state.selectedBuildingCategories
                    val localizedTitle = when (item.title) {
                        "Single Room" -> strings.singleRoom
                        "Self-Contained" -> strings.selfContained
                        "Room & Sitting Room" -> if (isSwahili) "Sebule na Chumba" else "Room & Sitting Room"
                        "Apartment" -> strings.apartment
                        "House" -> strings.house
                        "Office / Frame" -> strings.officeFrame
                        else -> item.title
                    }

                    FilterChip(
                        selected = isSelected,
                        onClick = { onToggleBuildingCategory(item.title) },
                        label = { Text(localizedTitle, fontSize = 12.sp, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium) },
                        leadingIcon = {
                            Icon(
                                if (isSelected) Icons.Rounded.CheckCircle else item.icon,
                                null,
                                tint = if (isSelected) PrimaryNavy else TextMuted,
                                modifier = Modifier.size(16.dp)
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color(0xFFEEF2FF),
                            selectedLabelColor = PrimaryNavy,
                            containerColor = Color(0xFFFFFFFF),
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

            if (state.showValidationErrors && state.step1Errors.containsKey("buildingCategories")) {
                ValidationErrorText(state.step1Errors["buildingCategories"]!!)
            }

            // Per-Category Configuration Cards
            if (state.selectedBuildingCategories.isNotEmpty()) {
                Spacer(Modifier.height(16.dp))
                Text(
                    text = if (isSwahili) "Mpangilio wa Vyumba Kulingana na Aina:" else "Unit Counts & Rents by Category:",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = TextDark
                )
                Spacer(Modifier.height(8.dp))

                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    state.selectedBuildingCategories.forEach { catName ->
                        val config = state.buildingCategoryConfigs[catName] ?: BuildingCategoryConfig(category = catName)
                        val catDisplay = categoryList.find { it.title == catName }
                        val localizedCatTitle = when (catName) {
                            "Single Room" -> strings.singleRoom
                            "Self-Contained" -> strings.selfContained
                            "Room & Sitting Room" -> if (isSwahili) "Sebule na Chumba" else "Room & Sitting Room"
                            "Apartment" -> strings.apartment
                            "House" -> strings.house
                            "Office / Frame" -> strings.officeFrame
                            else -> catName
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, BorderMuted),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(catDisplay?.icon ?: Icons.Rounded.Category, null, tint = PrimaryNavy, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(8.dp))
                                        Text(localizedCatTitle, fontWeight = FontWeight.Bold, fontSize = 14.sp, color = TextDark)
                                    }
                                    IconButton(
                                        onClick = { onRemoveBuildingCategory(catName) },
                                        modifier = Modifier.size(28.dp)
                                    ) {
                                        Icon(Icons.Rounded.Delete, "Remove", tint = Color(0xFFEF4444), modifier = Modifier.size(18.dp))
                                    }
                                }

                                Spacer(Modifier.height(10.dp))

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    OutlinedTextField(
                                        value = if (config.unitCount > 0) config.unitCount.toString() else "",
                                        onValueChange = { input ->
                                            val count = input.filter { it.isDigit() }.toIntOrNull() ?: 0
                                            onUpdateBuildingCategoryConfig(catName, count, null)
                                        },
                                        label = { Text(if (isSwahili) "Idadi ya Vyumba" else "Unit Count") },
                                        placeholder = { Text("1") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(0.4f)
                                    )

                                    OutlinedTextField(
                                        value = if (config.monthlyRent > 0) config.monthlyRent.toLong().toString() else "",
                                        onValueChange = { input ->
                                            val rent = input.filter { it.isDigit() }.toDoubleOrNull() ?: 0.0
                                            onUpdateBuildingCategoryConfig(catName, null, rent)
                                        },
                                        label = { Text(if (isSwahili) "Kodi / Mwezi (TZS)" else "Monthly Rent (TZS)") },
                                        placeholder = { Text("180000") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        shape = RoundedCornerShape(10.dp),
                                        modifier = Modifier.weight(0.6f)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // 3. RENTAL INFORMATION & CALCULATIONS
        SectionTitle(
            title = if (isSwahili) "Kodi & Muda wa Advance" else "Rent & Advance Duration",
            subtitle = if (isSwahili) "Weka maelezo ya kodi na miezi ya advance inayotakiwa" else "Specify rental payment terms and required advance months",
            icon = Icons.Rounded.Payments
        )

        Spacer(Modifier.height(12.dp))

        if (state.postMode == PostMode.SINGLE) {
            OutlinedTextField(
                value = state.price,
                onValueChange = onPriceChange,
                label = { Text(if (isSwahili) "Kodi ya Mwezi (TZS)" else "Monthly Rent (TZS)") },
                placeholder = { Text("150000, 250000...") },
                leadingIcon = { Text("TZS", modifier = Modifier.padding(start = 12.dp), fontWeight = FontWeight.Bold, color = PrimaryNavy) },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                isError = state.showValidationErrors && state.step1Errors.containsKey("price"),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            )

            if (state.showValidationErrors && state.step1Errors.containsKey("price")) {
                ValidationErrorText(state.step1Errors["price"]!!)
            }
        }

        Spacer(Modifier.height(16.dp))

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
                1 to (if (isSwahili) "Mwezi 1" else "1 Month"),
                3 to (if (isSwahili) "Miezi 3" else "3 Months"),
                6 to (if (isSwahili) "Miezi 6" else "6 Months"),
                12 to (if (isSwahili) "Miezi 12" else "12 Months")
            )

            advanceOptions.forEach { (months, labelStr) ->
                val isSelected = !state.isCustomAdvance && state.advanceMonths == months
                Surface(
                    onClick = { onAdvanceMonthsSelected(months) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) Color(0xFFEEF2FF) else Color(0xFFFFFFFF),
                    border = BorderStroke(if (isSelected) 1.5.dp else 1.dp, if (isSelected) PrimaryNavy else BorderMuted),
                    modifier = Modifier.weight(1f).height(44.dp)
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

            // Custom Advance Option
            val isCustomSelected = state.isCustomAdvance
            Surface(
                onClick = { onCustomAdvanceMonthsChange(state.customAdvanceMonths.ifBlank { "2" }) },
                shape = RoundedCornerShape(10.dp),
                color = if (isCustomSelected) Color(0xFFEEF2FF) else Color(0xFFFFFFFF),
                border = BorderStroke(if (isCustomSelected) 1.5.dp else 1.dp, if (isCustomSelected) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(44.dp)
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
            Column(modifier = Modifier.padding(top = 10.dp)) {
                OutlinedTextField(
                    value = state.customAdvanceMonths,
                    onValueChange = onCustomAdvanceMonthsChange,
                    label = { Text(if (isSwahili) "Idadi ya Miezi ya Advance" else "Custom Advance Months") },
                    placeholder = { Text("2, 4, 18...") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // Live Total Upfront Rent Card
        Spacer(Modifier.height(14.dp))
        val advanceMonthsCount = state.advanceMonths.coerceAtLeast(1)
        if (state.postMode == PostMode.SINGLE) {
            val singleRent = state.price.toDoubleOrNull() ?: 0.0
            if (singleRent > 0) {
                val totalUpfront = singleRent * advanceMonthsCount
                val formattedUpfront = totalUpfront.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
                val formattedMonthly = singleRent.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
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
                                text = if (isSwahili) "Jumla ya Kodi ya Awali (Total Upfront Rent)" else "Total Upfront Rent",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color(0xFF065F46)
                            )
                            Text(
                                text = "$formattedMonthly TZS × $advanceMonthsCount ${if (advanceMonthsCount == 1) (if (isSwahili) "mwezi" else "month") else (if (isSwahili) "miezi" else "months")}",
                                fontSize = 12.sp,
                                color = Color(0xFF047857)
                            )
                        }
                        Text(
                            text = "$formattedUpfront TZS",
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Black,
                            color = Color(0xFF047857)
                        )
                    }
                }
            }
        } else {
            val totalUnitsCount = state.selectedBuildingCategories.sumOf { state.buildingCategoryConfigs[it]?.unitCount ?: 0 }
            val totalMonthlyBuildingRent = state.selectedBuildingCategories.sumOf { cat ->
                val cfg = state.buildingCategoryConfigs[cat] ?: BuildingCategoryConfig()
                cfg.unitCount * cfg.monthlyRent
            }
            if (totalUnitsCount > 0 && totalMonthlyBuildingRent > 0) {
                val totalUpfrontBuilding = totalMonthlyBuildingRent * advanceMonthsCount
                val formattedMonthlyBuilding = totalMonthlyBuildingRent.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
                val formattedUpfrontBuilding = totalUpfrontBuilding.toLong().toString().reversed().chunked(3).joinToString(",").reversed()

                Surface(
                    color = Color(0xFFEEF2FF),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, PrimaryNavy.copy(alpha = 0.3f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = if (isSwahili) "Kodi ya Jengo zima ($totalUnitsCount Vyumba)" else "Combined Building Monthly Rent ($totalUnitsCount Units)",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = PrimaryNavy
                            )
                            Text(
                                text = "$formattedMonthlyBuilding TZS / mwezi (Upfront: $formattedUpfrontBuilding TZS)",
                                fontSize = 12.sp,
                                color = TextDark
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // 4. VIEWING FEE CONTROLS
        SectionTitle(
            title = if (isSwahili) "Ada ya Kuona Nyumba" else "Viewing Fee",
            subtitle = if (isSwahili) "Chagua kama kuna ada ya mteja kuonyeshwa nyumba au ni bure" else "Choose whether a viewing fee applies or if viewing is free",
            icon = Icons.Rounded.MonetizationOn
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            val isFree = state.hasViewingFee == false
            Surface(
                onClick = { onHasViewingFeeChanged(false) },
                shape = RoundedCornerShape(10.dp),
                color = if (isFree) Color(0xFFEEF2FF) else Color(0xFFFFFFFF),
                border = BorderStroke(if (isFree) 1.5.dp else 1.dp, if (isFree) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        null,
                        tint = PrimaryNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSwahili) "Hapana — Bure" else "Free",
                        color = TextDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            val isPaid = state.hasViewingFee == true
            Surface(
                onClick = { onHasViewingFeeChanged(true) },
                shape = RoundedCornerShape(10.dp),
                color = if (isPaid) Color(0xFFEEF2FF) else Color(0xFFFFFFFF),
                border = BorderStroke(if (isPaid) 1.5.dp else 1.dp, if (isPaid) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.MonetizationOn,
                        null,
                        tint = PrimaryNavy,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = if (isSwahili) "Ndiyo — Inalipiwa" else "Paid",
                        color = TextDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = state.hasViewingFee == true,
            enter = expandVertically() + fadeIn(),
            exit = shrinkVertically() + fadeOut()
        ) {
            Column(modifier = Modifier.fillMaxWidth().padding(top = 14.dp)) {
                OutlinedTextField(
                    value = state.viewingFee,
                    onValueChange = onViewingFeeChanged,
                    label = { Text(if (isSwahili) "Ada ya Kuona Nyumba (TZS)" else "Viewing Fee (TZS)") },
                    placeholder = { Text("10000, 15000...") },
                    leadingIcon = { Text("TZS", modifier = Modifier.padding(start = 12.dp), fontWeight = FontWeight.Bold, color = PrimaryNavy) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    isError = state.showValidationErrors && state.step1Errors.containsKey("viewingFee"),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                if (state.showValidationErrors && state.step1Errors.containsKey("viewingFee")) {
                    ValidationErrorText(state.step1Errors["viewingFee"]!!)
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // 5. TITLE & OWNER AUTHORIZATION CONFIRMATION
        SectionTitle(
            title = if (isSwahili) "Kichwa & Idhini ya Mmiliki" else "Title & Owner Authorization",
            subtitle = if (isSwahili) "Weka kichwa cha tangazo na uthibitishe idhini ya kutangaza" else "Provide listing title and confirm authorization to list",
            icon = Icons.Rounded.VerifiedUser
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = state.title,
            onValueChange = onTitleChange,
            label = { Text(if (isSwahili) "Kichwa cha Tangazo (Hiari)" else "Listing Title (Optional)") },
            placeholder = { Text(if (isSwahili) "Mfano: ${state.category} Nzuri ya Kisasa..." else "e.g. Modern ${state.category} in Sinza...") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        // Neutral, restrained owner authorization confirmation container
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
                    text = if (isSwahili) "Ninthibitisha kuwa mimi ni mmiliki au nina idhini halali ya kutangaza mali hii." else "I confirm that I am the owner or authorized representative for this property.",
                    fontSize = 12.5.sp,
                    color = TextDark,
                    fontWeight = FontWeight.Medium,
                    lineHeight = 17.sp,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized")) {
            ValidationErrorText(state.step1Errors["ownerAuthorized"]!!)
        }
    }
}

// =============================================================================
// STEP 2: LOCATION & SHARED FACILITIES
// =============================================================================

@Composable
private fun Step2LocationInfo(
    state: PropertyFormState,
    isExpanded: Boolean,
    onRegionSelected: (String) -> Unit,
    onDistrictSelected: (String) -> Unit,
    onMtaaSelected: (String) -> Unit,
    onDistanceFromRoadChanged: (String) -> Unit,
    onLocationSelected: (AddressResult) -> Unit,
    onClearLocation: () -> Unit,
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onManualAddressChange: (String) -> Unit,
    onToggleAmenity: (String) -> Unit
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            title = if (isSwahili) "1. Mahali Ilipo" else "1. Property Location",
            subtitle = if (isSwahili) "Mkoa → Wilaya → Mtaa / Eneo" else "Region → District → Street / Area",
            icon = Icons.Rounded.LocationOn
        )

        Spacer(Modifier.height(12.dp))

        // Region (Mkoa) Dropdown
        val regions = remember { TanzaniaLocations.getRegions() }
        var regionExpanded by remember { mutableStateOf(false) }

        DropdownSelector(
            label = if (isSwahili) "Mkoa (Region)" else "Region",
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

        Spacer(Modifier.height(14.dp))

        // District (Wilaya) Dropdown
        val districts = remember(state.region) {
            if (state.region.isNotBlank()) TanzaniaLocations.getDistricts(state.region) else emptyList()
        }
        var districtExpanded by remember { mutableStateOf(false) }

        DropdownSelector(
            label = if (isSwahili) "Wilaya (District)" else "District",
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

        Spacer(Modifier.height(14.dp))

        // Mtaa / Neighborhood
        val suggestedMtaa = remember(state.district) {
            if (state.district.isNotBlank()) TanzaniaLocations.getMtaaList(state.district) else emptyList()
        }

        OutlinedTextField(
            value = state.mtaa,
            onValueChange = onMtaaSelected,
            label = { Text(if (isSwahili) "Mtaa / Eneo" else "Street / Ward / Area") },
            placeholder = { Text(if (isSwahili) "Mfano: Sinza Mori, Mikocheni B, Masaki..." else "e.g. Sinza Mori, Mikocheni B, Masaki...") },
            leadingIcon = { Icon(Icons.Rounded.Signpost, null, tint = PrimaryNavy) },
            isError = state.showValidationErrors && state.step1Errors.containsKey("mtaa"),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        if (suggestedMtaa.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = if (isSwahili) "Maeneo maarufu ya ${state.district}:" else "Popular areas in ${state.district}:",
                fontSize = 11.sp,
                color = TextMuted
            )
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
            ValidationErrorText(state.step1Errors["mtaa"]!!)
        }

        Spacer(Modifier.height(28.dp))

        // 2. GOOGLE MAPS LOCATION PICKER
        SectionTitle(
            title = if (isSwahili) "2. Ramani & GPS" else "2. Map & GPS Pin",
            subtitle = if (isSwahili) "Teua mahali halisi au kiingilio cha nyumba/jengo kwenye ramani" else "Select property location on the map",
            icon = Icons.Rounded.Map
        )

        Spacer(Modifier.height(12.dp))

        var showMapModal by remember { mutableStateOf(false) }

        Surface(
            color = Color(0xFFF8FAFC),
            shape = RoundedCornerShape(14.dp),
            border = BorderStroke(1.dp, BorderMuted),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Button(
                        onClick = { showMapModal = true },
                        shape = RoundedCornerShape(10.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.Place, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(6.dp))
                        Text(if (isSwahili) "Ramani ya Google" else "Google Maps Pin", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showMapModal = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PrimaryNavy),
                        modifier = Modifier.weight(1f).height(44.dp)
                    ) {
                        Icon(Icons.Rounded.MyLocation, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.myCurrentLocation, fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    }
                }

                val hasCoords = state.latitude.isNotBlank() && state.longitude.isNotBlank() && (state.latitude.toDoubleOrNull() ?: 0.0) != 0.0

                if (hasCoords) {
                    val latNum = state.latitude.toDoubleOrNull()
                    val lngNum = state.longitude.toDoubleOrNull()
                    val shortLat = if (latNum != null) ((latNum * 10000.0).roundToInt() / 10000.0).toString() else state.latitude
                    val shortLng = if (lngNum != null) ((lngNum * 10000.0).roundToInt() / 10000.0).toString() else state.longitude

                    Surface(
                        color = Color(0xFFDCFCE7),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, Color(0xFF86EFAC))
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(strings.locationResolved, color = Color(0xFF166534), fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                }
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    text = state.manualAddress.ifBlank { state.selectedAddress },
                                    color = Color(0xFF14532D),
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "$shortLat, $shortLng",
                                    color = Color(0xFF166534),
                                    fontSize = 11.sp
                                )
                            }
                            Row {
                                TextButton(onClick = { showMapModal = true }) {
                                    Text(strings.replaceLabel, color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                                TextButton(onClick = onClearLocation) {
                                    Text(strings.removeLabel, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                                }
                            }
                        }
                    }
                } else {
                    Surface(
                        color = Color(0xFFF1F5F9),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth(),
                        border = BorderStroke(1.dp, BorderMuted)
                    ) {
                        Row(
                            modifier = Modifier.padding(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.Info, null, tint = TextMuted, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = strings.noLocationSelected,
                                color = TextMuted,
                                fontSize = 12.sp
                            )
                        }
                    }
                }
            }
        }

        if (showMapModal) {
            LocationPickerModal(
                currentLat = state.latitude,
                currentLng = state.longitude,
                initialSearch = listOf(state.mtaa, state.district, state.region).filter { it.isNotBlank() }.joinToString(", "),
                onConfirmed = { result ->
                    onLocationSelected(result)
                    onLatitudeChange(result.latitude.toString())
                    onLongitudeChange(result.longitude.toString())
                    onManualAddressChange(result.address)
                    showMapModal = false
                },
                onDismiss = { showMapModal = false }
            )
        }

        Spacer(Modifier.height(28.dp))

        // 3. ACCESSIBILITY (DISTANCE FROM ROAD)
        SectionTitle(
            title = strings.distanceToMainRoad,
            subtitle = if (isSwahili) "Umbali kutoka nyumbani hadi barabara kuu inayopitika" else "Distance from property to main accessible road",
            icon = Icons.Rounded.Directions
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = state.distanceFromRoad,
            onValueChange = onDistanceFromRoadChanged,
            label = { Text(if (isSwahili) "Umbali (mita)" else "Distance (meters)") },
            placeholder = { Text("50, 100, 250...") },
            trailingIcon = { Text("m", modifier = Modifier.padding(end = 12.dp), color = TextMuted, fontWeight = FontWeight.Bold) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = state.showValidationErrors && state.step1Errors.containsKey("distanceFromRoad"),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            val roadsideChipLabel = "0 (${strings.roadside})"
            listOf(roadsideChipLabel, "50m", "100m", "200m", "500m").forEach { chip ->
                val num = chip.filter { it.isDigit() }
                FilterChip(
                    selected = state.distanceFromRoad == num,
                    onClick = { onDistanceFromRoadChanged(num) },
                    label = { Text(chip, fontSize = 11.sp) },
                    shape = RoundedCornerShape(8.dp)
                )
            }
        }

        if (state.showValidationErrors && state.step1Errors.containsKey("distanceFromRoad")) {
            ValidationErrorText(state.step1Errors["distanceFromRoad"]!!)
        }

        Spacer(Modifier.height(28.dp))

        // 4. SHARED FACILITIES & PROPERTY AMENITIES
        SectionTitle(
            title = strings.sharedFacilities,
            subtitle = if (isSwahili) "Huduma za pamoja za nyumba au jengo" else "Building or compound-level shared amenities",
            icon = Icons.Rounded.DesignServices
        )

        Spacer(Modifier.height(12.dp))

        val buildingFacilitiesList = if (isSwahili) listOf(
            "Maji ya DAWASA (24/7)",
            "Akiba ya Maji (Simtank)",
            "Uzio wa Nyumba (Fence)",
            "Ulinzi wa Pamoja (24/7)",
            "Maegesho ya Magari (Parking)",
            "Jenereta la Dharura",
            "Eneo la Fua la Pamoja",
            "Mtandao wa Intaneti (WiFi)"
        ) else listOf(
            "DAWASA Water Supply (24/7)",
            "Reserve Water Tank (Simtank)",
            "Fenced Compound",
            "24/7 Security Guard",
            "Compound Car Parking",
            "Standby Generator",
            "Shared Laundry Area",
            "WiFi Internet"
        )

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            buildingFacilitiesList.chunked(if (isExpanded) 2 else 1).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    row.forEach { amen ->
                        val isSelected = amen in state.selectedAmenities
                        Surface(
                            onClick = { onToggleAmenity(amen) },
                            shape = RoundedCornerShape(10.dp),
                            color = if (isSelected) Color(0xFFEEF2FF) else Color(0xFFF8FAFC),
                            border = BorderStroke(1.dp, if (isSelected) PrimaryNavy else BorderMuted),
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = isSelected,
                                    onCheckedChange = { onToggleAmenity(amen) },
                                    colors = CheckboxDefaults.colors(checkedColor = PrimaryNavy)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(amen, fontSize = 12.sp, color = TextDark, fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal)
                            }
                        }
                    }
                    if (row.size < (if (isExpanded) 2 else 1)) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

// =============================================================================
// STEP 3: PROPERTY & UNIT DETAILS (ADAPTIVE)
// =============================================================================

@Composable
private fun Step3DynamicDetails(
    state: PropertyFormState,
    isExpanded: Boolean,
    onChangeCategory: () -> Unit,
    onUnitLabelChange: (String) -> Unit,
    onNumFloorsChange: (String) -> Unit,
    onGenerateUnits: (Int, Int, Int, String) -> Unit,
    onOpenEditUnitModal: (Int) -> Unit,
    onDeleteUnitAt: (Int) -> Unit,
    onSingleRoomSharedToiletRatio: (String) -> Unit,
    onSingleRoomElectricity: (String) -> Unit,
    onSingleRoomWaterSource: (String) -> Unit,
    onSingleRoomGateCurfew: (String) -> Unit,
    onSingleRoomLandlordOnPremises: (Boolean) -> Unit,
    onToggleAmenity: (String) -> Unit = {},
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
    onApartmentServiceCharges: (Boolean) -> Unit,
    onApartmentGenerator: (Boolean) -> Unit,
    onApartmentSecurity: (Boolean) -> Unit,
    onApartmentAirConditioning: (Boolean) -> Unit,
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

    Column(modifier = Modifier.fillMaxWidth()) {
        if (state.postMode == PostMode.SINGLE) {
            // SINGLE UNIT MODE
            Surface(
                color = Color(0xFFEEF2FF),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, Color(0xFFC7D2FE)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        color = PrimaryNavy,
                        shape = CircleShape,
                        modifier = Modifier.size(42.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            val icon = when (state.category) {
                                "Single Room" -> Icons.Rounded.Bed
                                "Self-Contained" -> Icons.Rounded.Bathtub
                                "Room & Sitting Room" -> Icons.Rounded.Weekend
                                "Apartment" -> Icons.Rounded.Apartment
                                "House" -> Icons.Rounded.Home
                                else -> Icons.Rounded.Storefront
                            }
                            Icon(icon, null, tint = Color.White, modifier = Modifier.size(22.dp))
                        }
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = if (isSwahili) "Aina Iliyochaguliwa: ${state.category}" else "Selected Category: ${state.category}",
                            fontWeight = FontWeight.Bold,
                            color = PrimaryNavy,
                            fontSize = 15.sp
                        )
                        Text(
                            text = if (isSwahili) "Jaza sifa maalum za chumba au nyumba hii" else "Fill specific details for this property",
                            fontSize = 12.sp,
                            color = TextMuted
                        )
                    }
                    TextButton(onClick = onChangeCategory) {
                        Text(if (isSwahili) "Badili" else "Change", color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    }
                }
            }

            Spacer(Modifier.height(24.dp))

            when (state.category) {
                "Single Room" -> SingleRoomFields(state, onSingleRoomSharedToiletRatio, onSingleRoomElectricity, onSingleRoomWaterSource, onSingleRoomGateCurfew, onSingleRoomLandlordOnPremises, onToggleAmenity)
                "Self-Contained" -> SelfContainedFields(state, onSelfContainedIndependentLuku, onSelfContainedTilesAndGypsum, onSelfContainedWardrobe, onSelfContainedWaterBackup, onSelfContainedIsFenced, onSelfContainedParking)
                "Room & Sitting Room" -> RoomSittingFields(state, onRoomSittingIndependentLuku, onRoomSittingSeparateKitchen, onRoomSittingToiletsCount, onRoomSittingIsFenced, onRoomSittingParking)
                "Apartment" -> ApartmentFields(state, onApartmentBedrooms, onApartmentBathrooms, onApartmentFurnishing, onApartmentServiceCharges, onApartmentGenerator, onApartmentSecurity, onApartmentAirConditioning)
                "House" -> HouseFields(state, onHouseBedrooms, onHouseMasterBedrooms, onHouseIsStandalone, onHouseServantQuarter, onHouseParkingCapacity, onHouseIndependentLuku)
                "Office / Frame" -> OfficeFrameFields(state, onOfficeSpaceType, onOfficeElectricityPhase, onOfficeFacesMainRoad, onOfficePrivateToilet, onOfficePriceIncludesTax)
            }

        } else {
            // BUILDING / COMPLEX MODE - BULK UNIT GENERATION & INDIVIDUAL UNIT MANAGEMENT
            SectionTitle(
                title = "1. Structure & Unit Generation",
                subtitle = "Tengeneza vyumba vyote vya jengo au ghorofa kwa pamoja",
                icon = Icons.Rounded.Apartment
            )

            Spacer(Modifier.height(14.dp))

            var selectedFloor by remember { mutableStateOf(1) }
            var startUnitNum by remember { mutableStateOf("101") }
            var unitsCountInput by remember { mutableStateOf("10") }
            var selectedTemplateId by remember { mutableStateOf("self_contained") }

            Surface(
                color = Color(0xFFF8FAFC),
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, BorderMuted),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = unitsCountInput,
                            onValueChange = { unitsCountInput = it.filter { c -> c.isDigit() } },
                            label = { Text("Number of Units") },
                            placeholder = { Text("10") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )

                        OutlinedTextField(
                            value = startUnitNum,
                            onValueChange = { startUnitNum = it.filter { c -> c.isDigit() } },
                            label = { Text("Start Unit No.") },
                            placeholder = { Text("101") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Button(
                        onClick = {
                            val cnt = unitsCountInput.toIntOrNull() ?: 10
                            val stNum = startUnitNum.toIntOrNull() ?: 101
                            onGenerateUnits(selectedFloor, stNum, cnt, selectedTemplateId)
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier.fillMaxWidth().height(46.dp)
                    ) {
                        Icon(Icons.Rounded.AutoAwesome, null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Individual Units ($unitsCountInput Units)", fontWeight = FontWeight.Bold)
                    }
                }
            }

            if (state.showValidationErrors && state.step2Errors.containsKey("generatedUnits")) {
                ValidationErrorText(state.step2Errors["generatedUnits"]!!)
            }

            Spacer(Modifier.height(28.dp))

            // BUILDING UNITS MANAGEMENT LIST
            val generatedUnits = state.generatedUnits
            val totalUnits = generatedUnits.size
            val availCount = generatedUnits.count { it.isAvailable && it.status.equals("AVAILABLE", true) }
            val reservedCount = generatedUnits.count { it.status.equals("RESERVED", true) }
            val rentedCount = generatedUnits.count { it.status.equals("RENTED", true) }

            SectionTitle(
                title = "2. Individual Unit Records ($totalUnits Total)",
                subtitle = "Bofya kitufe cha 'Edit' kubadili kodi, namba, au status ya chumba chochote binafsi",
                icon = Icons.Rounded.FormatListNumbered
            )

            Spacer(Modifier.height(12.dp))

            // Metrics Summary Bar
            Surface(
                color = Color(0xFFF1F5F9),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceAround
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Total", fontSize = 11.sp, color = TextMuted)
                        Text("$totalUnits", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = PrimaryNavy)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Available", fontSize = 11.sp, color = TextMuted)
                        Text("$availCount", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = SuccessGreen)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Reserved", fontSize = 11.sp, color = TextMuted)
                        Text("$reservedCount", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = AccentGold)
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text("Rented", fontSize = 11.sp, color = TextMuted)
                        Text("$rentedCount", fontWeight = FontWeight.Bold, fontSize = 15.sp, color = Color(0xFF6366F1))
                    }
                }
            }

            Spacer(Modifier.height(14.dp))

            if (generatedUnits.isEmpty()) {
                Surface(
                    color = Color(0xFFFFFBEB),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, AccentGold),
                    modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp)
                ) {
                    Text(
                        text = "Bado hujatengeneza vyumba. Bofya kitufe cha 'Generate Individual Units' hapo juu.",
                        fontSize = 13.sp,
                        color = Color(0xFF92400E),
                        modifier = Modifier.padding(16.dp),
                        textAlign = TextAlign.Center
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    generatedUnits.forEachIndexed { index, unit ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = Color.White,
                            border = BorderStroke(1.dp, BorderMuted),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Text(
                                            text = unit.unitNumber?.let { "Unit $it" } ?: unit.title ?: "Unit ${index + 1}",
                                            fontWeight = FontWeight.Bold,
                                            fontSize = 14.sp,
                                            color = TextDark
                                        )
                                        Spacer(Modifier.width(8.dp))
                                        StatusBadge(status = unit.status)
                                    }
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = "${unit.effectiveCategory} • ${unit.formattedPrice} / mwezi",
                                        fontSize = 12.sp,
                                        color = TextMuted
                                    )
                                }

                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    OutlinedButton(
                                        onClick = { onOpenEditUnitModal(index) },
                                        shape = RoundedCornerShape(8.dp),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                        modifier = Modifier.height(36.dp)
                                    ) {
                                        Icon(Icons.Rounded.Edit, null, modifier = Modifier.size(14.dp), tint = PrimaryNavy)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Edit Unit", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                                    }

                                    IconButton(onClick = { onDeleteUnitAt(index) }, modifier = Modifier.size(36.dp)) {
                                        Icon(Icons.Rounded.DeleteOutline, "Delete", tint = Color(0xFFDC2626), modifier = Modifier.size(18.dp))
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

// =============================================================================
// STEP 4: MEDIA & FINAL PUBLISH REVIEW
// =============================================================================

@Composable
private fun Step4MediaAndRules(
    state: PropertyFormState,
    isExpanded: Boolean,
    onAddImages: () -> Unit,
    onAddVideo: () -> Unit,
    onAddContract: () -> Unit,
    onRemoveImages: () -> Unit = {},
    onRemoveVideo: () -> Unit = {},
    onRemoveContract: () -> Unit = {}
) {
    val strings = LocalRoomifyStrings.current
    val isSwahili = strings.language == "Swahili"

    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            title = if (isSwahili) "1. Picha za Nyumba" else "1. Property Photos",
            subtitle = if (isSwahili) "Picha za mali zinazosaidia wapangaji kufanya maamuzi haraka" else "Property photos helping tenants make informed decisions",
            icon = Icons.Rounded.AddPhotoAlternate
        )

        Spacer(Modifier.height(12.dp))

        val photoCount = state.images.size + state.existingImages.size
        val hasPhotos = photoCount > 0 || state.imagesUploaded

        if (hasPhotos) {
            Surface(
                color = Color(0xFFDCFCE7),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, Color(0xFF86EFAC)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.weight(1f)) {
                        Icon(Icons.Rounded.CheckCircle, null, tint = SuccessGreen, modifier = Modifier.size(22.dp))
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text(
                                text = "✓ ${strings.photosUploadedLabel} ($photoCount)",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF166534)
                            )
                            Text(
                                text = if (isSwahili) "Picha zipo tayari kupakiwa/kuchapishwa" else "Photos ready for publishing",
                                fontSize = 11.sp,
                                color = Color(0xFF15803D)
                            )
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        TextButton(onClick = onAddImages) {
                            Text(strings.replaceLabel, color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                        TextButton(onClick = onRemoveImages) {
                            Text(strings.removeLabel, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }
            }
        } else {
            Button(
                onClick = onAddImages,
                shape = RoundedCornerShape(10.dp),
                colors = ButtonDefaults.buttonColors(containerColor = Color(0xFFF1F5F9), contentColor = PrimaryNavy),
                border = BorderStroke(1.dp, BorderMuted),
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.Rounded.AddPhotoAlternate, null, modifier = Modifier.size(20.dp))
                Spacer(Modifier.width(8.dp))
                Text(
                    text = if (isSwahili) "Chagua Picha za Mali" else "Select Property Photos",
                    fontWeight = FontWeight.SemiBold,
                    fontSize = 13.sp
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        SectionTitle(
            title = if (isSwahili) "2. Video & Mkataba wa Kupangisha" else "2. Video & Lease Contract",
            subtitle = if (isSwahili) "Video fupi ya mazingira au mkataba wa mfano" else "Short walkthrough video or sample lease contract",
            icon = Icons.Rounded.Videocam
        )

        Spacer(Modifier.height(12.dp))

        val hasVideo = state.video != null || state.videoSelected || !state.existingVideo.isNullOrBlank() || state.videoUploaded
        val hasContract = state.contract != null || state.contractSelected || !state.existingContract.isNullOrBlank() || state.contractUploaded

        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            // Video Status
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
                            Text(
                                text = "✓ ${strings.videoUploadedLabel}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF166534)
                            )
                        }
                        Row {
                            TextButton(onClick = onAddVideo) {
                                Text(strings.replaceLabel, color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            TextButton(onClick = onRemoveVideo) {
                                Text(strings.removeLabel, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAddVideo,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderMuted),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Rounded.Videocam, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSwahili) "+ Ongeza Video" else "+ Add Video",
                        fontSize = 12.sp,
                        color = PrimaryNavy,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            // Lease Contract Status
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
                            Text(
                                text = "✓ ${strings.contractUploadedLabel}",
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp,
                                color = Color(0xFF166534)
                            )
                        }
                        Row {
                            TextButton(onClick = onAddContract) {
                                Text(strings.replaceLabel, color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                            TextButton(onClick = onRemoveContract) {
                                Text(strings.removeLabel, color = Color(0xFFDC2626), fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
                        }
                    }
                }
            } else {
                OutlinedButton(
                    onClick = onAddContract,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.dp, BorderMuted),
                    modifier = Modifier.fillMaxWidth().height(46.dp)
                ) {
                    Icon(Icons.Rounded.Description, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = if (isSwahili) "+ Ongeza Mkataba wa Kupangisha" else "+ Add Lease Contract",
                        fontSize = 12.sp,
                        color = PrimaryNavy,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(32.dp))

        // FINAL REVIEW COMPACT CARD
        PropertySummaryCard(state = state)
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
private fun SummaryRow(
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
private fun WizardFooter(
    currentStep: Int,
    totalSteps: Int = 4,
    isSubmitting: Boolean,
    uploadProgress: Float = 0f,
    uploadStatusMessage: String? = null,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSaveDraft: () -> Unit,
    onSubmit: () -> Unit
) {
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
                        progress = uploadProgress,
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
                    Text("Rudi", color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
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
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    modifier = Modifier.height(48.dp).weight(1.3f)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(8.dp))
                        Text("Submitting...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    } else {
                        Icon(Icons.Rounded.Publish, null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(6.dp))
                        Text("Publish Listing", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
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
    var rentInput by remember { mutableStateOf(if (unit.price > 0) unit.price.toInt().toString() else "180000") }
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
private fun SectionTitle(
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
private fun DropdownSelector(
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
private fun ChipSelectionGroup(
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
private fun BooleanChoiceField(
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
private fun NumericCounterField(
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
private fun ValidationErrorText(message: String) {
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
    onWaterSource: (String) -> Unit,
    onGateCurfew: (String) -> Unit,
    onLandlordOnPremises: (Boolean) -> Unit,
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
            subtitle = if (isSwahili) "Shared LUKU au Sub-meter" else "Shared meter or Sub-meter",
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

        BooleanChoiceField(
            title = if (isSwahili) "Mwenye Nyumba Anaishi Hapo" else "Landlord Resides on Premises",
            subtitle = if (isSwahili) "Kama mwenye nyumba anaishi kwenye uwanja huo huo" else "Whether landlord lives on property premises",
            value = state.singleRoomLandlordOnPremises,
            onChange = onLandlordOnPremises,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomLandlordOnPremises"),
            errorMessage = state.step2Errors["singleRoomLandlordOnPremises"]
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
                        leadingIcon = if (isSelected) {
                            { Icon(Icons.Rounded.CheckCircle, null, tint = PrimaryNavy, modifier = Modifier.size(16.dp)) }
                        } else null,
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
    onFurnishing: (String) -> Unit,
    onServiceCharges: (Boolean) -> Unit,
    onGenerator: (Boolean) -> Unit,
    onSecurity: (Boolean) -> Unit,
    onAirConditioning: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(modifier = Modifier.weight(1f)) {
                NumericCounterField(
                    title = "Vyumba vya Kulala (Bedrooms)",
                    subtitle = "Jumla ya vyumba",
                    value = state.apartmentBedrooms,
                    minValue = 1,
                    onChange = onBedrooms,
                    isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentBedrooms"),
                    errorMessage = state.step2Errors["apartmentBedrooms"]
                )
            }
            Box(modifier = Modifier.weight(1f)) {
                NumericCounterField(
                    title = "Vyoo na Bafu (Bathrooms)",
                    subtitle = "Jumla ya vyoo/bafu",
                    value = state.apartmentBathrooms,
                    minValue = 1,
                    onChange = onBathrooms,
                    isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentBathrooms"),
                    errorMessage = state.step2Errors["apartmentBathrooms"]
                )
            }
        }

        ChipSelectionGroup(
            title = "Hali ya Samani (Furnishing Status)",
            subtitle = "Chagua kama fleti ina samani ndani au la",
            options = listOf("Unfurnished (Bila Samani)", "Semi-Furnished (Kiasi)", "Fully Furnished (Kamilifu)"),
            selected = state.apartmentFurnishing,
            onSelect = onFurnishing,
            isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentFurnishing"),
            errorMessage = state.step2Errors["apartmentFurnishing"]
        )

        BooleanChoiceField(
            title = "Kodi Inajumuisha Service Charges (Service Charge Included)",
            subtitle = "Gharama za usafi, ulinzi na taka zimejumuishwa",
            value = state.apartmentServiceCharges,
            onChange = onServiceCharges,
            isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentServiceCharges"),
            errorMessage = state.step2Errors["apartmentServiceCharges"]
        )

        BooleanChoiceField(
            title = "Jenereta ya Dharura (Standby Generator)",
            subtitle = "Umeme unapokata kuna jenereta inayowaka kiotomatiki",
            value = state.apartmentGenerator,
            onChange = onGenerator,
            isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentGenerator"),
            errorMessage = state.step2Errors["apartmentGenerator"]
        )

        BooleanChoiceField(
            title = "Ulinzi wa Masaa 24 (24/7 Security Guard)",
            subtitle = "Kuna mlinzi maalum na mfumo wa usalama wa mageti",
            value = state.apartmentSecurity,
            onChange = onSecurity,
            isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentSecurity"),
            errorMessage = state.step2Errors["apartmentSecurity"]
        )

        BooleanChoiceField(
            title = "Viyoyozi (Air Conditioning - AC)",
            subtitle = "Fleti ina viyoyozi vilivyofungwa vyumbani/sebuleni",
            value = state.apartmentAirConditioning,
            onChange = onAirConditioning,
            isError = state.showValidationErrors && state.step2Errors.containsKey("apartmentAirConditioning"),
            errorMessage = state.step2Errors["apartmentAirConditioning"]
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
