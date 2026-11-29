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

data class PropertyFormState(
    val currentStep: Int = 1,
    val postMode: PostMode = PostMode.SINGLE,
    val roomId: Long? = null,
    val isEditing: Boolean = false,
    val ownerName: String = "",
    val locationMode: LocationInputMode = if (isMapTabSupported()) LocationInputMode.MAP else LocationInputMode.MANUAL,
    val manualAddress: String = "",
    val latitude: String = "-6.7924",
    val longitude: String = "39.2083",
    val selectedAddress: String = "No location selected",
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
    val advanceMonths: Int = 6, // 1, 3, 6, 12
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
    val isSubmitting: Boolean = false,
    val errorMessage: String? = null,
    val successMessage: String? = null,

    // Building Mode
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
    val unitFilterStatus: String? = null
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
    onImagesSelected: (List<KmpFile>) -> Unit = {},
    onVideoSelected: (KmpFile) -> Unit = {},
    onContractSelected: (KmpFile) -> Unit = {},
    onSubmit: () -> Unit = {},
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
                        onCategorySelected = onCategorySelected,
                        onPriceChange = onPriceChange,
                        onAdvanceMonthsSelected = onAdvanceMonthsSelected,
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
                        onLatitudeChange = onLatitudeChange,
                        onLongitudeChange = onLongitudeChange,
                        onManualAddressChange = onManualAddressChange
                    )

                    3 -> Step3DynamicDetails(
                        state = state,
                        isExpanded = isExpanded,
                        onChangeCategory = { onStepChanged(1) },
                        onSingleRoomSharedToiletRatio = onSingleRoomSharedToiletRatio,
                        onSingleRoomElectricity = onSingleRoomElectricity,
                        onSingleRoomWaterSource = onSingleRoomWaterSource,
                        onSingleRoomGateCurfew = onSingleRoomGateCurfew,
                        onSingleRoomLandlordOnPremises = onSingleRoomLandlordOnPremises,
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
                        onRulesChange = onRulesChange
                    )
                }

                Spacer(Modifier.height(32.dp))
            }

            // Footer Navigation Bar
            WizardFooter(
                currentStep = state.currentStep,
                totalSteps = 4,
                isSubmitting = state.isSubmitting,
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
                onSubmit = onSubmit
            )
        }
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
                    Text("Rudi Kwenye Ramani (Go to ROOMIFY MAP)", fontWeight = FontWeight.Bold)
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
                    text = state.successMessage ?: "Mali yako imehifadhiwa kikamilifu kwenye ROOMIFY na ipo hewani tayari kuonekana na wapangaji.",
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
    category: String,
    onBack: () -> Unit
) {
    val stepTitle = when (currentStep) {
        1 -> "Chapisha Mali (Post Property)"
        2 -> "Mahali Ilipo Nyumba (Location)"
        3 -> "Sifa za $category"
        else -> "Picha & Masharti (Media & Rules)"
    }

    val stepSubtitle = when (currentStep) {
        1 -> "Hatua ya 1 kati ya 4: Taarifa za Msingi & Kodi"
        2 -> "Hatua ya 2 kati ya 4: Mahali Ilipo & Ramani"
        3 -> "Hatua ya 3 kati ya 4: Sifa Maalum & Muhtasari"
        else -> "Hatua ya 4 kati ya 4: Picha za Mali & Masharti"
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
// STEP 1: BASIC INFORMATION & PRICING
// =============================================================================

@Composable
private fun Step1BasicInfo(
    state: PropertyFormState,
    isExpanded: Boolean,
    onCategorySelected: (String) -> Unit,
    onPriceChange: (String) -> Unit,
    onAdvanceMonthsSelected: (Int) -> Unit,
    onHasViewingFeeChanged: (Boolean) -> Unit,
    onViewingFeeChanged: (String) -> Unit,
    onTitleChange: (String) -> Unit,
    onOwnerAuthorizedChanged: (Boolean) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        // 1. PROPERTY CATEGORY SELECTION
        SectionTitle(
            title = "1. Chagua Aina ya Nyumba / Chumba (Property Category)",
            subtitle = "Kila aina ya mali ina sifa na maswali maalum kwenye hatua inayofuata",
            icon = Icons.Rounded.HomeWork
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

        Spacer(Modifier.height(28.dp))

        // 2. RENTAL INFORMATION (KODI YA MWEZI & ADVANCE)
        SectionTitle(
            title = "2. Kodi na Muda wa Malipo (Rental Information)",
            subtitle = "Weka kodi ya mwezi kwa Shilingi za Kitanzania (TZS) na miezi inayotakiwa mbele",
            icon = Icons.Rounded.Payments
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = state.price,
            onValueChange = onPriceChange,
            label = { Text("Kodi ya Mwezi (Monthly Rent in TZS)") },
            placeholder = { Text("Mfano: 150000, 250000, 500000...") },
            leadingIcon = { Text("TZS", modifier = Modifier.padding(start = 12.dp), fontWeight = FontWeight.Bold, color = PrimaryNavy) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = state.showValidationErrors && state.step1Errors.containsKey("price"),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryNavy,
                focusedLabelColor = PrimaryNavy
            )
        )

        val numericPrice = state.price.toDoubleOrNull() ?: 0.0
        if (numericPrice > 0) {
            Spacer(Modifier.height(6.dp))
            val formatted = numericPrice.toLong().toString().reversed().chunked(3).joinToString(",").reversed()
            Text(
                text = "Kodi: $formatted TZS / mwezi",
                color = SuccessGreen,
                fontWeight = FontWeight.Bold,
                fontSize = 13.sp
            )
        }

        if (state.showValidationErrors && state.step1Errors.containsKey("price")) {
            ValidationErrorText(state.step1Errors["price"]!!)
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = "Muda wa Advance Unaotakiwa (Advance Payment Duration):",
            fontSize = 13.sp,
            fontWeight = FontWeight.SemiBold,
            color = TextDark
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            listOf(1 to "Mwezi 1", 3 to "Miezi 3", 6 to "Miezi 6", 12 to "Miezi 12").forEach { (months, label) ->
                val isSelected = state.advanceMonths == months
                Surface(
                    onClick = { onAdvanceMonthsSelected(months) },
                    shape = RoundedCornerShape(10.dp),
                    color = if (isSelected) PrimaryNavy else Color(0xFFF1F5F9),
                    border = BorderStroke(1.5.dp, if (isSelected) PrimaryNavy else BorderMuted),
                    modifier = Modifier.weight(1f).height(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = label,
                            color = if (isSelected) Color.White else TextDark,
                            fontSize = 12.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(28.dp))

        // 3. DALALI VIEWING FEE
        SectionTitle(
            title = "3. Ada ya Kuona Nyumba (Dalali Viewing Fee)",
            subtitle = "Je, mpangaji anapaswa kulipa ada ya kumuwezesha kuona nyumba hii?",
            icon = Icons.Rounded.MonetizationOn
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                onClick = { onHasViewingFeeChanged(true) },
                shape = RoundedCornerShape(10.dp),
                color = if (state.hasViewingFee == true) PrimaryNavy else Color(0xFFF1F5F9),
                border = BorderStroke(1.5.dp, if (state.hasViewingFee == true) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Check,
                        null,
                        tint = if (state.hasViewingFee == true) Color.White else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Ndiyo (Inalipiwa)",
                        color = if (state.hasViewingFee == true) Color.White else TextDark,
                        fontWeight = FontWeight.Bold,
                        fontSize = 13.sp
                    )
                }
            }

            Surface(
                onClick = { onHasViewingFeeChanged(false) },
                shape = RoundedCornerShape(10.dp),
                color = if (state.hasViewingFee == false) PrimaryNavy else Color(0xFFF1F5F9),
                border = BorderStroke(1.5.dp, if (state.hasViewingFee == false) PrimaryNavy else BorderMuted),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        Icons.Rounded.Close,
                        null,
                        tint = if (state.hasViewingFee == false) Color.White else TextMuted,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = "Hapana (Bure / Direct)",
                        color = if (state.hasViewingFee == false) Color.White else TextDark,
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
                    label = { Text("Kiasi cha Ada ya Kuona (Viewing Fee in TZS)") },
                    placeholder = { Text("Mfano: 10000, 15000, 20000...") },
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

        // 4. TITLE & AUTHORIZATION
        SectionTitle(
            title = "4. Kichwa & Idhini (Title & Declaration)",
            subtitle = "Weka kichwa cha tangazo na thibitisha idhini ya kutangaza nyumba",
            icon = Icons.Rounded.VerifiedUser
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = state.title,
            onValueChange = onTitleChange,
            label = { Text("Kichwa cha Tangazo (Title - Hiari/Optional)") },
            placeholder = { Text("Mfano: ${state.category} Nzuri ya Kisasa...") },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(Modifier.height(16.dp))

        Surface(
            shape = RoundedCornerShape(14.dp),
            color = if (state.ownerAuthorized) Color(0xFFF0FDF4) else Color(0xFFFFFBEB),
            border = BorderStroke(
                1.5.dp,
                if (state.ownerAuthorized) SuccessGreen else if (state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized")) Color(0xFFDC2626) else AccentGold
            ),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onOwnerAuthorizedChanged(!state.ownerAuthorized) }
                    .padding(16.dp),
                verticalAlignment = Alignment.Top
            ) {
                Checkbox(
                    checked = state.ownerAuthorized,
                    onCheckedChange = { onOwnerAuthorizedChanged(it) },
                    colors = CheckboxDefaults.colors(checkedColor = PrimaryNavy)
                )
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Tamko la Idhini ya Mmiliki (Owner Authorization Declaration)",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = TextDark
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "Nathibitisha na kutamka kuwa nina idhini halali kutoka kwa mmiliki wa nyumba au mimi ni mmiliki halali wa mali hii kuitangaza na kuipangisha kupitia mfumo wa ROOMIFY.",
                        fontSize = 12.sp,
                        color = TextMuted,
                        lineHeight = 16.sp
                    )
                }
            }
        }

        if (state.showValidationErrors && state.step1Errors.containsKey("ownerAuthorized")) {
            ValidationErrorText(state.step1Errors["ownerAuthorized"]!!)
        }
    }
}

// =============================================================================
// STEP 2: LOCATION & MAP PICKER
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
    onLatitudeChange: (String) -> Unit,
    onLongitudeChange: (String) -> Unit,
    onManualAddressChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            title = "1. Mahali Ilipo (Location Hierarchy)",
            subtitle = "Muundo wa kijiografia: Mkoa → Wilaya → Mtaa / Eneo",
            icon = Icons.Rounded.LocationOn
        )

        Spacer(Modifier.height(12.dp))

        // Region (Mkoa) Dropdown
        val regions = remember { TanzaniaLocations.getRegions() }
        var regionExpanded by remember { mutableStateOf(false) }

        DropdownSelector(
            label = "Mkoa (Region)",
            selectedText = state.region.ifBlank { "Chagua Mkoa" },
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
            label = "Wilaya (District)",
            selectedText = state.district.ifBlank { if (state.region.isBlank()) "Kwanza chagua mkoa" else "Chagua Wilaya" },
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
            label = { Text("Mtaa / Eneo / Neighborhood") },
            placeholder = { Text("Mfano: Sinza Mori, Mikocheni B, Masaki...") },
            leadingIcon = { Icon(Icons.Rounded.Signpost, null, tint = PrimaryNavy) },
            isError = state.showValidationErrors && state.step1Errors.containsKey("mtaa"),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryNavy,
                focusedLabelColor = PrimaryNavy
            )
        )

        if (suggestedMtaa.isNotEmpty()) {
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Maeneo maarufu ya ${state.district} (Bofya kuchagua):",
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

        // 2. MAP LOCATION SELECTION
        SectionTitle(
            title = "2. Teua Eneo Kwenye Ramani (Select Location on Map)",
            subtitle = "Bofya kwenye ramani au tumia GPS kuteua mahali halisi nyumba ilipo",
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
                        Text("Chagua Kwenye Ramani (Map Pin)", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = { showMapModal = true },
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, PrimaryNavy),
                        modifier = Modifier.height(44.dp)
                    ) {
                        Icon(Icons.Rounded.MyLocation, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Eneo Langu", fontSize = 12.sp, fontWeight = FontWeight.Bold, color = PrimaryNavy)
                    }
                }

                if (state.latitude.isNotBlank() && state.longitude.isNotBlank()) {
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
                                    Text("Eneo Limehifadhiwa Kwenye Ramani", color = Color(0xFF166534), fontSize = 12.sp, fontWeight = FontWeight.Bold)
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
                                    text = "Vipimo: $shortLat, $shortLng",
                                    color = Color(0xFF166534),
                                    fontSize = 11.sp
                                )
                            }
                            TextButton(onClick = { showMapModal = true }) {
                                Text("Badilisha", color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            }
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
            title = "3. Ufikiaji wa Barabara (Road Accessibility)",
            subtitle = "Umbali kutoka nyumba ilipo hadi barabara kuu / ya lami inayopitika",
            icon = Icons.Rounded.DirectionsWalk
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = state.distanceFromRoad,
            onValueChange = onDistanceFromRoadChanged,
            label = { Text("Umbali kutoka barabara kuu (mita / meters)") },
            placeholder = { Text("Mfano: 50, 100, 250...") },
            trailingIcon = { Text("mita", modifier = Modifier.padding(end = 12.dp), color = TextMuted, fontWeight = FontWeight.Bold) },
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            isError = state.showValidationErrors && state.step1Errors.containsKey("distanceFromRoad"),
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth(),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = PrimaryNavy,
                focusedLabelColor = PrimaryNavy
            )
        )

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            listOf("0 (Barabarani)", "50m", "100m", "200m", "500m").forEach { chip ->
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
    }
}

// =============================================================================
// STEP 3: DYNAMIC CATEGORY-SPECIFIC DETAILS
// =============================================================================

@Composable
private fun Step3DynamicDetails(
    state: PropertyFormState,
    isExpanded: Boolean,
    onChangeCategory: () -> Unit,
    onSingleRoomSharedToiletRatio: (String) -> Unit,
    onSingleRoomElectricity: (String) -> Unit,
    onSingleRoomWaterSource: (String) -> Unit,
    onSingleRoomGateCurfew: (String) -> Unit,
    onSingleRoomLandlordOnPremises: (Boolean) -> Unit,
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
    Column(modifier = Modifier.fillMaxWidth()) {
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
                        text = "Aina Iliyochaguliwa: ${state.category}",
                        fontWeight = FontWeight.Bold,
                        color = PrimaryNavy,
                        fontSize = 15.sp
                    )
                    Text(
                        text = "Jaza sifa maalum zinazohusiana na aina hii hapa chini",
                        fontSize = 12.sp,
                        color = TextMuted
                    )
                }
                TextButton(onClick = onChangeCategory) {
                    Text("Badili", color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
            }
        }

        Spacer(Modifier.height(24.dp))

        when (state.category) {
            "Single Room" -> {
                SingleRoomFields(
                    state = state,
                    onSharedToiletRatio = onSingleRoomSharedToiletRatio,
                    onElectricity = onSingleRoomElectricity,
                    onWaterSource = onSingleRoomWaterSource,
                    onGateCurfew = onSingleRoomGateCurfew,
                    onLandlordOnPremises = onSingleRoomLandlordOnPremises
                )
            }

            "Self-Contained" -> {
                SelfContainedFields(
                    state = state,
                    onIndependentLuku = onSelfContainedIndependentLuku,
                    onTilesAndGypsum = onSelfContainedTilesAndGypsum,
                    onWardrobe = onSelfContainedWardrobe,
                    onWaterBackup = onSelfContainedWaterBackup,
                    onIsFenced = onSelfContainedIsFenced,
                    onParking = onSelfContainedParking
                )
            }

            "Room & Sitting Room" -> {
                RoomSittingFields(
                    state = state,
                    onIndependentLuku = onRoomSittingIndependentLuku,
                    onSeparateKitchen = onRoomSittingSeparateKitchen,
                    onToiletsCount = onRoomSittingToiletsCount,
                    onIsFenced = onRoomSittingIsFenced,
                    onParking = onRoomSittingParking
                )
            }

            "Apartment" -> {
                ApartmentFields(
                    state = state,
                    onBedrooms = onApartmentBedrooms,
                    onBathrooms = onApartmentBathrooms,
                    onFurnishing = onApartmentFurnishing,
                    onServiceCharges = onApartmentServiceCharges,
                    onGenerator = onApartmentGenerator,
                    onSecurity = onApartmentSecurity,
                    onAirConditioning = onApartmentAirConditioning
                )
            }

            "House" -> {
                HouseFields(
                    state = state,
                    onBedrooms = onHouseBedrooms,
                    onMasterBedrooms = onHouseMasterBedrooms,
                    onIsStandalone = onHouseIsStandalone,
                    onServantQuarter = onHouseServantQuarter,
                    onParkingCapacity = onHouseParkingCapacity,
                    onIndependentLuku = onHouseIndependentLuku
                )
            }

            "Office / Frame" -> {
                OfficeFrameFields(
                    state = state,
                    onSpaceType = onOfficeSpaceType,
                    onElectricityPhase = onOfficeElectricityPhase,
                    onFacesMainRoad = onOfficeFacesMainRoad,
                    onPrivateToilet = onOfficePrivateToilet,
                    onPriceIncludesTax = onOfficePriceIncludesTax
                )
            }
        }

        Spacer(Modifier.height(32.dp))

        PropertySummaryCard(state = state)
    }
}

// =============================================================================
// STEP 4: MEDIA & HOUSE RULES
// =============================================================================

@Composable
private fun Step4MediaAndRules(
    state: PropertyFormState,
    isExpanded: Boolean,
    onAddImages: () -> Unit,
    onAddVideo: () -> Unit,
    onAddContract: () -> Unit,
    onRulesChange: (String) -> Unit
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        SectionTitle(
            title = "1. Picha za Mali (Property Photos)",
            subtitle = "Weka picha za chumba/nyumba ili wateja waone muonekano halisi",
            icon = Icons.Rounded.AddPhotoAlternate
        )

        Spacer(Modifier.height(12.dp))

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
                text = if (state.images.isNotEmpty() || state.existingImages.isNotEmpty())
                    "Picha Zilizochaguliwa (${state.images.size + state.existingImages.size}) - Bofya kuongeza"
                else "Chagua Picha za Mali (Select Photos)",
                fontWeight = FontWeight.SemiBold,
                fontSize = 13.sp
            )
        }

        Spacer(Modifier.height(28.dp))

        SectionTitle(
            title = "2. Video & Mkataba wa Ziada (Optional Video & Lease Contract)",
            subtitle = "Weka video fupi ya mazingira au mkataba wa mfano kama upo",
            icon = Icons.Rounded.Videocam
        )

        Spacer(Modifier.height(12.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            OutlinedButton(
                onClick = onAddVideo,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderMuted),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Rounded.Videocam, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (state.videoSelected || !state.existingVideo.isNullOrBlank()) "Video Imechaguliwa ✓" else "+ Ongeza Video",
                    fontSize = 12.sp,
                    color = PrimaryNavy,
                    fontWeight = FontWeight.Bold
                )
            }

            OutlinedButton(
                onClick = onAddContract,
                shape = RoundedCornerShape(10.dp),
                border = BorderStroke(1.dp, BorderMuted),
                modifier = Modifier.weight(1f).height(46.dp)
            ) {
                Icon(Icons.Rounded.Description, null, tint = PrimaryNavy, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    text = if (state.contractSelected || !state.existingContract.isNullOrBlank()) "Mkataba Umechaguliwa ✓" else "+ Ongeza Mkataba",
                    fontSize = 12.sp,
                    color = PrimaryNavy,
                    fontWeight = FontWeight.Bold
                )
            }
        }

        Spacer(Modifier.height(28.dp))

        SectionTitle(
            title = "3. Masharti & Mwongozo (House Rules & Guidelines)",
            subtitle = "Weka masharti ya nyumba kama muda wa usiku, wanyama, au kelele",
            icon = Icons.Rounded.Rule
        )

        Spacer(Modifier.height(12.dp))

        OutlinedTextField(
            value = state.rules,
            onValueChange = onRulesChange,
            label = { Text("Masharti ya Nyumba (House Rules - Hiari/Optional)") },
            placeholder = { Text("Mfano: Hakuna wanyama wa kufugwa, geti linafungwa saa 5 usiku...") },
            minLines = 3,
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth()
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
    onLandlordOnPremises: (Boolean) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(20.dp)) {
        ChipSelectionGroup(
            title = "Uwiano wa Choo cha Pamoja (Shared Toilet Ratio)",
            subtitle = "Idadi ya vyumba vinavyotumia choo kimoja",
            options = listOf("1:1 (Pekee)", "1:2 (Vyumba 2)", "1:3 (Vyumba 3)", "1:4 (Vyumba 4)", "1:5+ (Vyumba 5+)"),
            selected = state.singleRoomSharedToiletRatio,
            onSelect = onSharedToiletRatio,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomSharedToiletRatio"),
            errorMessage = state.step2Errors["singleRoomSharedToiletRatio"]
        )

        ChipSelectionGroup(
            title = "Mpangilio wa Umeme (Electricity Arrangement)",
            subtitle = "Shared LUKU (kuchangia) au Sabumita ya ndani",
            options = listOf("Shared LUKU", "Sub-meter"),
            selected = state.singleRoomElectricity,
            onSelect = onElectricity,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomElectricity"),
            errorMessage = state.step2Errors["singleRoomElectricity"]
        )

        ChipSelectionGroup(
            title = "Chanzo cha Maji (Water Source)",
            subtitle = "Maji yanayopatikana eneo hili",
            options = listOf("DAWASA / Mamlaka", "Borehole / Kisima", "Simtank / Reserve Tank", "Mengineyo"),
            selected = state.singleRoomWaterSource,
            onSelect = onWaterSource,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomWaterSource"),
            errorMessage = state.step2Errors["singleRoomWaterSource"]
        )

        ChipSelectionGroup(
            title = "Muda wa Kufunga Geti (Gate Curfew)",
            subtitle = "Muda wa mwisho wa kuingia au kama hakuna curfew",
            options = listOf("Hakuna Curfew (24/7 Access)", "Saa 4:00 Usiku (10:00 PM)", "Saa 5:00 Usiku (11:00 PM)", "Saa 6:00 Usiku (12:00 AM)"),
            selected = state.singleRoomGateCurfew,
            onSelect = onGateCurfew,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomGateCurfew"),
            errorMessage = state.step2Errors["singleRoomGateCurfew"]
        )

        BooleanChoiceField(
            title = "Mwenye Nyumba Anaishi Hapo (Landlord Resides on Premises)",
            subtitle = "Kama mwenye nyumba anaishi kwenye uwanja huo huo",
            value = state.singleRoomLandlordOnPremises,
            onChange = onLandlordOnPremises,
            isError = state.showValidationErrors && state.step2Errors.containsKey("singleRoomLandlordOnPremises"),
            errorMessage = state.step2Errors["singleRoomLandlordOnPremises"]
        )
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

// =============================================================================
// PROPERTY SUMMARY CARD
// =============================================================================

@Composable
private fun PropertySummaryCard(state: PropertyFormState) {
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
                        text = "MUHTASARI WA TANGAZO",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
                Spacer(Modifier.weight(1f))
                Text(
                    text = state.category,
                    fontWeight = FontWeight.Bold,
                    color = PrimaryNavy,
                    fontSize = 14.sp
                )
            }

            Spacer(Modifier.height(14.dp))
            HorizontalDivider(color = BorderMuted)
            Spacer(Modifier.height(14.dp))

            SummaryRow(label = "Eneo / Mahali:", value = "${state.mtaa.ifBlank { "..." }}, ${state.district}, ${state.region}")
            SummaryRow(label = "Umbali Barabarani:", value = "${state.distanceFromRoad} mita kutoka barabara kuu")

            val numericPrice = state.price.toDoubleOrNull() ?: 0.0
            val formattedPrice = if (numericPrice > 0)
                numericPrice.toLong().toString().reversed().chunked(3).joinToString(",").reversed() + " TZS / mwezi"
            else "Haijawekwa"
            SummaryRow(label = "Kodi ya Mwezi:", value = formattedPrice, valueColor = SuccessGreen, isBold = true)

            SummaryRow(label = "Muda wa Advance:", value = "Miezi ${state.advanceMonths} mbele")

            val feeText = if (state.hasViewingFee == true) {
                val f = state.viewingFee.toDoubleOrNull() ?: 0.0
                if (f > 0) "${f.toLong().toString().reversed().chunked(3).joinToString(",").reversed()} TZS" else "Inalipiwa"
            } else "Bure (Direct by Owner)"
            SummaryRow(label = "Ada ya Kuona (Viewing):", value = feeText)
            SummaryRow(label = "Idhini ya Mmiliki:", value = if (state.ownerAuthorized) "✓ Imethibitishwa Halali" else "✗ Haijathibitishwa", valueColor = if (state.ownerAuthorized) SuccessGreen else Color(0xFFDC2626))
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
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onSubmit: () -> Unit
) {
    Surface(
        color = Color.White,
        shadowElevation = 8.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentStep > 1) {
                OutlinedButton(
                    onClick = onPrevious,
                    shape = RoundedCornerShape(10.dp),
                    border = BorderStroke(1.5.dp, PrimaryNavy),
                    modifier = Modifier.height(48.dp).weight(1f)
                ) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, null, modifier = Modifier.size(16.dp), tint = PrimaryNavy)
                    Spacer(Modifier.width(6.dp))
                    Text("RUDI NYUMA (PREVIOUS)", color = PrimaryNavy, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                }
                Spacer(Modifier.width(16.dp))
            }

            if (currentStep < totalSteps) {
                Button(
                    onClick = onNext,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryNavy),
                    modifier = Modifier.height(48.dp).weight(1f)
                ) {
                    Text("ENDELEA (HATUA $currentStep/$totalSteps)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    Spacer(Modifier.width(8.dp))
                    Icon(Icons.Rounded.ArrowForward, null, modifier = Modifier.size(16.dp), tint = Color.White)
                }
            } else {
                Button(
                    onClick = onSubmit,
                    enabled = !isSubmitting,
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = SuccessGreen),
                    modifier = Modifier.height(48.dp).weight(1f)
                ) {
                    if (isSubmitting) {
                        CircularProgressIndicator(color = Color.White, modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(10.dp))
                        Text("INACHAPISHA...", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    } else {
                        Icon(Icons.Rounded.Publish, null, modifier = Modifier.size(18.dp), tint = Color.White)
                        Spacer(Modifier.width(8.dp))
                        Text("CHAPISHA TANGAZO (PUBLISH)", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 13.sp)
                    }
                }
            }
        }
    }
}

// =============================================================================
// REUSABLE FORM COMPONENTS
// =============================================================================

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
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(12.dp),
        color = if (isSelected) PrimaryNavy else Color(0xFFF8FAFC),
        border = BorderStroke(1.5.dp, if (isSelected) PrimaryNavy else BorderMuted),
        modifier = modifier.height(90.dp)
    ) {
        Column(
            modifier = Modifier.padding(10.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    item.icon,
                    null,
                    tint = if (isSelected) AccentGold else PrimaryNavy,
                    modifier = Modifier.size(22.dp)
                )
                if (isSelected) {
                    Icon(
                        Icons.Rounded.CheckCircle,
                        null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp)
                    )
                }
            }

            Column {
                Text(
                    text = item.title,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    color = if (isSelected) Color.White else TextDark,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = item.swahiliTitle,
                    fontSize = 10.sp,
                    color = if (isSelected) Color.White.copy(alpha = 0.8f) else TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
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
