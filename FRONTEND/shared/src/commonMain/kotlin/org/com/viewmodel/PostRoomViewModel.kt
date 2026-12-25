package org.com.viewmodel

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.com.auth.AuthManager
import org.com.auth.AuthState
import org.com.i18n.EnStrings
import org.com.i18n.RoomifyStrings
import org.com.model.Room
import org.com.network.RoomApi
import org.com.ui.AddressResult
import org.com.ui.LocationInputMode
import org.com.ui.LocationResolvingState
import org.com.ui.PlaceSuggestionEngine
import org.com.ui.PropertyFormState
import org.com.data.TanzaniaLocations
import com.mohamedrejeb.calf.io.KmpFile
import com.mohamedrejeb.calf.io.readByteArray
import com.mohamedrejeb.calf.core.PlatformContext

import org.com.network.RoomifyApi
import org.com.model.Property
import org.com.ui.postroom.BuildingFloorSpec
import org.com.ui.postroom.BuildingUnitGenerator
import org.com.ui.postroom.CategoryDetails
import org.com.ui.postroom.FloorRoomTypeEntry
import org.com.ui.postroom.UploadItemStatus
import org.com.ui.postroom.UploadProgressItem

class PostRoomViewModel(
    private val roomApi: RoomApi,
    private val authManager: AuthManager,
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow(PropertyFormState())
    val uiState: StateFlow<PropertyFormState> = _uiState.asStateFlow()

    init {
        syncContactFromAuth()
    }

    fun syncContactFromAuth() {
        val auth = authManager.authState.value
        if (auth is AuthState.Authenticated) {
            val current = _uiState.value
            _uiState.value = current.copy(
                ownerName = current.ownerName.ifBlank { auth.user.name },
                contactPhone = current.contactPhone.ifBlank { auth.user.phone.orEmpty() },
                contactEmail = current.contactEmail.ifBlank { auth.user.email.orEmpty() }
            )
        }
    }

    fun choosePostMode(mode: org.com.ui.PostMode) {
        syncContactFromAuth()
        onPostModeChange(mode)
        _uiState.value = _uiState.value.copy(
            currentStep = 1,
            step1Errors = emptyMap(),
            step2Errors = emptyMap(),
            showValidationErrors = false,
            errorMessage = null
        )
    }

    private fun isValidPhone(phone: String): Boolean {
        val digits = phone.filter { it.isDigit() }
        return digits.length >= 9 && digits != "0700000000"
    }

    // =========================================================================
    // WIZARD STEP NAVIGATION & VALIDATION
    // Single Room: 0 (Entry) -> 1 (Basics) -> 2 (Photos) -> 3 (Review & Publish)
    // Building:    0 (Entry) -> 1 (Basics & Floors) -> 2 (Floors & Units) -> 3 (Details per Type) -> 4 (Photos & Publish)
    // =========================================================================

    fun onStepChange(step: Int) {
        syncContactFromAuth()
        val state = _uiState.value
        val maxStep = if (state.postMode == org.com.ui.PostMode.SINGLE) 3 else 4
        val targetStep = step.coerceIn(0, maxStep)
        val current = state.currentStep

        if (targetStep > current && current >= 1) {
            if (state.postMode == org.com.ui.PostMode.SINGLE) {
                if (current >= 1 && !validateSingleStep1()) {
                    _uiState.value = _uiState.value.copy(currentStep = 1, showValidationErrors = true)
                    return
                }
                if (targetStep > 2 && current >= 2 && !validateSingleStep2Photos()) {
                    _uiState.value = _uiState.value.copy(currentStep = 2, showValidationErrors = true)
                    return
                }
            } else {
                if (current >= 1 && !validateBuildingStep1()) {
                    _uiState.value = _uiState.value.copy(currentStep = 1, showValidationErrors = true)
                    return
                }
                if (targetStep > 2 && current >= 2 && !validateBuildingStep2()) {
                    _uiState.value = _uiState.value.copy(currentStep = 2, showValidationErrors = true)
                    return
                }
                if (targetStep > 3 && current >= 3 && !validateBuildingStep3()) {
                    _uiState.value = _uiState.value.copy(currentStep = 3, showValidationErrors = true)
                    return
                }
            }
        }
        _uiState.value = _uiState.value.copy(currentStep = targetStep, showValidationErrors = false)
    }

    fun goToNextStep() {
        val state = _uiState.value
        val maxStep = if (state.postMode == org.com.ui.PostMode.SINGLE) 3 else 4
        if (state.currentStep < maxStep) onStepChange(state.currentStep + 1)
    }

    fun goToPreviousStep() {
        val state = _uiState.value
        val minStep = if (state.isEditing) 1 else 0
        if (state.currentStep > minStep) onStepChange(state.currentStep - 1)
    }

    fun validateSingleStep1(): Boolean {
        val state = _uiState.value
        val errors = mutableMapOf<String, String>()

        if (state.category.isBlank()) {
            errors["category"] = "category"
        }

        val priceVal = state.price.trim().replace(",", "").toDoubleOrNull()
        if (priceVal == null || priceVal <= 0) {
            errors["price"] = "price"
        }

        if (state.advanceMonths !in listOf(1, 3, 6, 12) &&
            (!state.isCustomAdvance || (state.customAdvanceMonths.toIntOrNull() ?: 0) <= 0)
        ) {
            errors["advanceMonths"] = "advanceMonths"
        }

        if (!hasPinnedMapLocation(state)) {
            errors["location"] = "location"
        }

        if (!isValidPhone(state.contactPhone)) {
            errors["contactPhone"] = "contactPhone"
        }

        if (state.hasViewingFee == true) {
            val feeVal = state.viewingFee.trim().replace(",", "").toDoubleOrNull()
            if (feeVal == null || feeVal <= 0) {
                errors["viewingFee"] = "viewingFee"
            }
        }

        _uiState.value = _uiState.value.copy(step1Errors = errors)
        return errors.isEmpty()
    }

    fun validateSingleStep2Photos(): Boolean {
        val state = _uiState.value
        val totalPhotos = state.images.size + state.existingImages.size
        val errors = mutableMapOf<String, String>()
        if (totalPhotos < 3) {
            errors["images"] = "images"
        }
        _uiState.value = _uiState.value.copy(step2Errors = errors)
        return errors.isEmpty()
    }

    fun validateSingleStep3Review(): Boolean {
        val state = _uiState.value
        val errors = mutableMapOf<String, String>()
        if (!state.ownerAuthorized) {
            errors["ownerAuthorized"] = "ownerAuthorized"
        }
        _uiState.value = _uiState.value.copy(step1Errors = state.step1Errors + errors)
        return errors.isEmpty()
    }

    fun validateBuildingStep1(): Boolean {
        val state = _uiState.value
        val errors = mutableMapOf<String, String>()

        if (state.propertyName.trim().isBlank()) {
            errors["buildingName"] = "buildingName"
        }

        val floorsInt = state.numFloors.trim().toIntOrNull()
        if (floorsInt == null || floorsInt < 1 || floorsInt > 30) {
            errors["numFloors"] = "numFloors"
        }

        if (state.advanceMonths !in listOf(1, 3, 6, 12) &&
            (!state.isCustomAdvance || (state.customAdvanceMonths.toIntOrNull() ?: 0) <= 0)
        ) {
            errors["advanceMonths"] = "advanceMonths"
        }

        if (!hasPinnedMapLocation(state)) {
            errors["location"] = "location"
        }

        if (!isValidPhone(state.contactPhone)) {
            errors["contactPhone"] = "contactPhone"
        }

        if (state.hasViewingFee == true) {
            val feeVal = state.viewingFee.trim().replace(",", "").toDoubleOrNull()
            if (feeVal == null || feeVal <= 0) {
                errors["viewingFee"] = "viewingFee"
            }
        }

        _uiState.value = _uiState.value.copy(step1Errors = errors)
        return errors.isEmpty()
    }

    fun validateBuildingStep2(): Boolean {
        val state = _uiState.value
        val errors = mutableMapOf<String, String>()

        state.buildingFloors.forEach { floor ->
            floor.roomTypes.forEach { entry ->
                if (entry.count < 1) {
                    errors["floorCount_${floor.floorNumber}_${entry.id}"] = "floorCount"
                }
                val rentVal = entry.monthlyRent.trim().replace(",", "").toDoubleOrNull()
                if (rentVal == null || rentVal <= 0.0) {
                    errors["floorRent_${floor.floorNumber}_${entry.id}"] = "floorRent"
                }
            }
        }

        if (state.generatedUnits.isEmpty() || state.generatedUnits.any { it.price <= 0.0 }) {
            errors["generatedUnits"] = "generatedUnits"
        }

        _uiState.value = _uiState.value.copy(step2Errors = errors)
        return errors.isEmpty()
    }

    fun validateBuildingStep3(): Boolean {
        val state = _uiState.value
        val usedCategories = BuildingUnitGenerator.distinctCategories(state.buildingFloors, state.generatedUnits)
        val ensuredDetails = state.categoryDetails.toMutableMap()
        usedCategories.forEach { cat ->
            if (!ensuredDetails.containsKey(cat)) {
                ensuredDetails[cat] = CategoryDetails()
            }
        }
        _uiState.value = state.copy(categoryDetails = ensuredDetails)
        return true
    }

    fun validateBuildingStep4(): Boolean {
        val state = _uiState.value
        val totalPhotos = state.images.size + state.existingImages.size
        val step2Errs = mutableMapOf<String, String>()
        val step1Errs = state.step1Errors.toMutableMap()

        if (totalPhotos < 3) {
            step2Errs["images"] = "images"
        }
        if (!state.ownerAuthorized) {
            step1Errs["ownerAuthorized"] = "ownerAuthorized"
        } else {
            step1Errs.remove("ownerAuthorized")
        }

        _uiState.value = state.copy(
            step1Errors = step1Errs,
            step2Errors = state.step2Errors - "images" + step2Errs
        )
        return step2Errs.isEmpty() && state.ownerAuthorized
    }

    // =========================================================================
    // CATEGORY SELECTION & DATA PURGING
    // =========================================================================

    fun onCategoryChange(newCategory: String) {
        val state = _uiState.value
        if (state.category == newCategory) return

        // Switch category and purge obsolete category-specific answers
        _uiState.value = state.copy(
            category = newCategory,
            propertyType = newCategory,
            step2Errors = emptyMap(),
            // Clear Single Room fields
            singleRoomSharedToiletRatio = null,
            singleRoomElectricity = null,
            singleRoomGateCurfew = null,
            // Clear Self-Contained fields
            selfContainedIndependentLuku = null,
            selfContainedTilesAndGypsum = null,
            selfContainedWardrobe = null,
            selfContainedWaterBackup = null,
            selfContainedIsFenced = null,
            selfContainedParking = null,
            // Clear Room & Sitting Room fields
            roomSittingIndependentLuku = null,
            roomSittingSeparateKitchen = null,
            roomSittingToiletsCount = "1",
            roomSittingIsFenced = null,
            roomSittingParking = null,
            // Clear Apartment fields
            apartmentBedrooms = "2",
            apartmentBathrooms = "1",
            apartmentFurnishing = null,
            // Clear House fields
            houseBedrooms = "3",
            houseMasterBedrooms = "1",
            houseIsStandalone = null,
            houseServantQuarter = null,
            houseParkingCapacity = "2",
            houseIndependentLuku = null,
            // Clear Office / Frame fields
            officeSpaceType = null,
            officeElectricityPhase = null,
            officeFacesMainRoad = null,
            officePrivateToilet = null,
            officePriceIncludesTax = null
        )
    }

    // =========================================================================
    // STEP 1 FIELDS SETTERS
    // =========================================================================

    fun onPropertyNameChange(name: String) {
        val updated = _uiState.value.copy(
            propertyName = name,
            step1Errors = _uiState.value.step1Errors - listOf("propertyName", "buildingName")
        )
        _uiState.value = updated
        if (updated.postMode == org.com.ui.PostMode.BUILDING) {
            rebuildBuildingUnits()
        }
    }

    fun onUnitLabelChange(label: String) {
        _uiState.value = _uiState.value.copy(unitLabel = label)
    }

    fun onCustomAdvanceMonthsChange(monthsStr: String) {
        val clean = monthsStr.filter { it.isDigit() }
        val months = clean.toIntOrNull() ?: 6
        _uiState.value = _uiState.value.copy(
            customAdvanceMonths = clean,
            isCustomAdvance = true,
            advanceMonths = months,
            step1Errors = _uiState.value.step1Errors - "advanceMonths"
        )
    }

    fun onRegionChange(region: String) {
        // Invalidate dependent selections: district and mtaa
        _uiState.value = _uiState.value.copy(
            region = region,
            district = "",
            mtaa = "",
            step1Errors = _uiState.value.step1Errors - listOf("region", "district", "mtaa")
        )
    }

    fun onDistrictChange(district: String) {
        // Invalidate dependent selection: mtaa
        _uiState.value = _uiState.value.copy(
            district = district,
            mtaa = "",
            step1Errors = _uiState.value.step1Errors - listOf("district", "mtaa")
        )
    }

    fun onMtaaChange(mtaa: String) {
        _uiState.value = _uiState.value.copy(
            mtaa = mtaa,
            step1Errors = _uiState.value.step1Errors - "mtaa"
        )
    }

    fun onDistanceFromRoadChange(distance: String) {
        val clean = distance.filter { it.isDigit() || it == '.' }
        _uiState.value = _uiState.value.copy(
            distanceFromRoad = clean,
            step1Errors = _uiState.value.step1Errors - "distanceFromRoad"
        )
    }

    fun onPriceChange(price: String) {
        val clean = price.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            price = clean,
            step1Errors = _uiState.value.step1Errors - "price"
        )
    }

    fun onAdvanceMonthsChange(months: Int) {
        if (months == -1) {
            _uiState.value = _uiState.value.copy(
                isCustomAdvance = true,
                step1Errors = _uiState.value.step1Errors - "advanceMonths"
            )
        } else {
            _uiState.value = _uiState.value.copy(
                advanceMonths = months,
                isCustomAdvance = false,
                step1Errors = _uiState.value.step1Errors - "advanceMonths"
            )
            if (_uiState.value.postMode == org.com.ui.PostMode.BUILDING) {
                rebuildBuildingUnits()
            }
        }
    }

    fun onHasViewingFeeChange(hasFee: Boolean) {
        _uiState.value = _uiState.value.copy(
            hasViewingFee = hasFee,
            viewingFee = if (hasFee) _uiState.value.viewingFee else "",
            step1Errors = _uiState.value.step1Errors - "viewingFee"
        )
    }

    fun onViewingFeeChange(fee: String) {
        val clean = fee.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            viewingFee = clean,
            step1Errors = _uiState.value.step1Errors - "viewingFee"
        )
    }

    fun onOwnerAuthorizedChange(authorized: Boolean) {
        _uiState.value = _uiState.value.copy(
            ownerAuthorized = authorized,
            step1Errors = _uiState.value.step1Errors - "ownerAuthorized"
        )
    }

    // =========================================================================
    // STEP 2 FIELDS SETTERS (CATEGORY CONSTRAINTS)
    // =========================================================================

    // A. Single Room
    fun onSingleRoomSharedToiletRatioChange(ratio: String) {
        _uiState.value = _uiState.value.copy(
            singleRoomSharedToiletRatio = ratio,
            step2Errors = _uiState.value.step2Errors - "singleRoomSharedToiletRatio"
        )
    }

    fun onSingleRoomElectricityChange(electricity: String) {
        _uiState.value = _uiState.value.copy(
            singleRoomElectricity = electricity,
            step2Errors = _uiState.value.step2Errors - "singleRoomElectricity"
        )
    }

    fun onSingleRoomGateCurfewChange(curfew: String) {
        _uiState.value = _uiState.value.copy(
            singleRoomGateCurfew = curfew,
            step2Errors = _uiState.value.step2Errors - "singleRoomGateCurfew"
        )
    }

    // B. Self-Contained
    fun onSelfContainedIndependentLukuChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            selfContainedIndependentLuku = value,
            step2Errors = _uiState.value.step2Errors - "selfContainedIndependentLuku"
        )
    }

    fun onSelfContainedTilesAndGypsumChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            selfContainedTilesAndGypsum = value,
            step2Errors = _uiState.value.step2Errors - "selfContainedTilesAndGypsum"
        )
    }

    fun onSelfContainedWardrobeChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            selfContainedWardrobe = value,
            step2Errors = _uiState.value.step2Errors - "selfContainedWardrobe"
        )
    }

    fun onSelfContainedWaterBackupChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            selfContainedWaterBackup = value,
            step2Errors = _uiState.value.step2Errors - "selfContainedWaterBackup"
        )
    }

    fun onSelfContainedIsFencedChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            selfContainedIsFenced = value,
            step2Errors = _uiState.value.step2Errors - "selfContainedIsFenced"
        )
    }

    fun onSelfContainedParkingChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            selfContainedParking = value,
            step2Errors = _uiState.value.step2Errors - "selfContainedParking"
        )
    }

    // C. Room & Sitting Room
    fun onRoomSittingIndependentLukuChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            roomSittingIndependentLuku = value,
            step2Errors = _uiState.value.step2Errors - "roomSittingIndependentLuku"
        )
    }

    fun onRoomSittingSeparateKitchenChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            roomSittingSeparateKitchen = value,
            step2Errors = _uiState.value.step2Errors - "roomSittingSeparateKitchen"
        )
    }

    fun onRoomSittingToiletsCountChange(count: String) {
        val clean = count.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            roomSittingToiletsCount = clean,
            step2Errors = _uiState.value.step2Errors - "roomSittingToiletsCount"
        )
    }

    fun onRoomSittingIsFencedChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            roomSittingIsFenced = value,
            step2Errors = _uiState.value.step2Errors - "roomSittingIsFenced"
        )
    }

    fun onRoomSittingParkingChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            roomSittingParking = value,
            step2Errors = _uiState.value.step2Errors - "roomSittingParking"
        )
    }

    // D. Apartment
    fun onApartmentBedroomsChange(count: String) {
        val clean = count.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            apartmentBedrooms = clean,
            step2Errors = _uiState.value.step2Errors - "apartmentBedrooms"
        )
    }

    fun onApartmentBathroomsChange(count: String) {
        val clean = count.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            apartmentBathrooms = clean,
            step2Errors = _uiState.value.step2Errors - "apartmentBathrooms"
        )
    }

    fun onApartmentFurnishingChange(status: String) {
        _uiState.value = _uiState.value.copy(
            apartmentFurnishing = status,
            step2Errors = _uiState.value.step2Errors - "apartmentFurnishing"
        )
    }

    // E. House
    fun onHouseBedroomsChange(count: String) {
        val clean = count.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            houseBedrooms = clean,
            step2Errors = _uiState.value.step2Errors - "houseBedrooms"
        )
    }

    fun onHouseMasterBedroomsChange(count: String) {
        val clean = count.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            houseMasterBedrooms = clean,
            step2Errors = _uiState.value.step2Errors - "houseMasterBedrooms"
        )
    }

    fun onHouseIsStandaloneChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            houseIsStandalone = value,
            step2Errors = _uiState.value.step2Errors - "houseIsStandalone"
        )
    }

    fun onHouseServantQuarterChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            houseServantQuarter = value,
            step2Errors = _uiState.value.step2Errors - "houseServantQuarter"
        )
    }

    fun onHouseParkingCapacityChange(count: String) {
        val clean = count.filter { it.isDigit() }
        _uiState.value = _uiState.value.copy(
            houseParkingCapacity = clean,
            step2Errors = _uiState.value.step2Errors - "houseParkingCapacity"
        )
    }

    fun onHouseIndependentLukuChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            houseIndependentLuku = value,
            step2Errors = _uiState.value.step2Errors - "houseIndependentLuku"
        )
    }

    // F. Office / Frame
    fun onOfficeSpaceTypeChange(type: String) {
        _uiState.value = _uiState.value.copy(
            officeSpaceType = type,
            step2Errors = _uiState.value.step2Errors - "officeSpaceType"
        )
    }

    fun onOfficeElectricityPhaseChange(phase: String) {
        _uiState.value = _uiState.value.copy(
            officeElectricityPhase = phase,
            step2Errors = _uiState.value.step2Errors - "officeElectricityPhase"
        )
    }

    fun onOfficeFacesMainRoadChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            officeFacesMainRoad = value,
            step2Errors = _uiState.value.step2Errors - "officeFacesMainRoad"
        )
    }

    fun onOfficePrivateToiletChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            officePrivateToilet = value,
            step2Errors = _uiState.value.step2Errors - "officePrivateToilet"
        )
    }

    fun onOfficePriceIncludesTaxChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            officePriceIncludesTax = value,
            step2Errors = _uiState.value.step2Errors - "officePriceIncludesTax"
        )
    }

    // =========================================================================
    // BUILDING STRICTLY CATEGORY-SPECIFIC CONSTRAINTS MAP
    // =========================================================================

    fun buildConstraintsMap(): Map<String, JsonElement> {
        val state = _uiState.value
        val map = mutableMapOf<String, JsonElement>()

        when (state.category) {
            "Single Room" -> {
                map["sharedToiletRatio"] = JsonPrimitive(state.singleRoomSharedToiletRatio ?: "1:2")
                map["electricityArrangement"] = JsonPrimitive(state.singleRoomElectricity ?: "Shared LUKU")
                map["waterSource"] = JsonPrimitive(
                    if ("DAWASA" in state.selectedAmenities) "DAWASA"
                    else if ("Borehole" in state.selectedAmenities) "Borehole"
                    else "DAWASA"
                )
                map["gateCurfew"] = JsonPrimitive(state.singleRoomGateCurfew ?: "No Curfew")
                map["landlordOnPremises"] = JsonPrimitive("Landlord on-site" in state.selectedAmenities)
            }

            "Self-Contained" -> {
                map["independentLuku"] = JsonPrimitive(state.selfContainedIndependentLuku ?: true)
                map["tilesAndGypsum"] = JsonPrimitive(state.selfContainedTilesAndGypsum ?: true)
                map["wardrobe"] = JsonPrimitive(state.selfContainedWardrobe ?: false)
                map["waterBackup"] = JsonPrimitive(state.selfContainedWaterBackup ?: true)
                map["isFenced"] = JsonPrimitive(state.selfContainedIsFenced ?: true)
                map["parkingAvailable"] = JsonPrimitive(state.selfContainedParking ?: false)
            }

            "Room & Sitting Room" -> {
                map["independentLuku"] = JsonPrimitive(state.roomSittingIndependentLuku ?: true)
                map["separateKitchen"] = JsonPrimitive(state.roomSittingSeparateKitchen ?: true)
                val toilets = (state.roomSittingToiletsCount.toIntOrNull() ?: 1).coerceAtLeast(1)
                map["toiletsCount"] = JsonPrimitive(toilets)
                map["isFenced"] = JsonPrimitive(state.roomSittingIsFenced ?: true)
                map["parkingAvailable"] = JsonPrimitive(state.roomSittingParking ?: false)
            }

            "Apartment" -> {
                val beds = (state.apartmentBedrooms.toIntOrNull() ?: 2).coerceAtLeast(1)
                val baths = (state.apartmentBathrooms.toIntOrNull() ?: 1).coerceAtLeast(1)
                map["bedroomsCount"] = JsonPrimitive(beds)
                map["bathroomsCount"] = JsonPrimitive(baths)
                map["furnishingStatus"] = JsonPrimitive(state.apartmentFurnishing ?: "Unfurnished")
                map["serviceChargesIncluded"] = JsonPrimitive("Service Charges" in state.selectedAmenities)
                map["generator"] = JsonPrimitive("Generator" in state.selectedAmenities)
                map["security"] = JsonPrimitive("24/7 Security" in state.selectedAmenities || true)
                map["airConditioning"] = JsonPrimitive("AC" in state.selectedAmenities)
            }

            "House" -> {
                val beds = (state.houseBedrooms.toIntOrNull() ?: 3).coerceAtLeast(1)
                val master = (state.houseMasterBedrooms.toIntOrNull() ?: 1).coerceIn(0, beds)
                val parking = (state.houseParkingCapacity.toIntOrNull() ?: 2).coerceAtLeast(0)
                map["bedroomsCount"] = JsonPrimitive(beds)
                map["masterBedroomsCount"] = JsonPrimitive(master)
                map["isStandalone"] = JsonPrimitive(state.houseIsStandalone ?: true)
                map["servantQuarter"] = JsonPrimitive(state.houseServantQuarter ?: false)
                map["parkingCapacity"] = JsonPrimitive(parking)
                map["independentLuku"] = JsonPrimitive(state.houseIndependentLuku ?: true)
            }

            "Office / Frame" -> {
                map["spaceType"] = JsonPrimitive(state.officeSpaceType ?: "Frame")
                map["electricityPhase"] = JsonPrimitive(state.officeElectricityPhase ?: "Single Phase")
                map["facesMainRoad"] = JsonPrimitive(state.officeFacesMainRoad ?: true)
                map["privateToilet"] = JsonPrimitive(state.officePrivateToilet ?: false)
                map["priceIncludesTax"] = JsonPrimitive(state.officePriceIncludesTax ?: false)
            }
        }

        return map
    }

    // =========================================================================
    // EDITING & COMMON CONTROLS
    // =========================================================================

    fun startEditing(room: Room) {
        val cat = room.effectiveCategory
        val constraints = room.constraints

        _uiState.value = PropertyFormState(
            currentStep = 1,
            roomId = room.id,
            isEditing = true,
            ownerName = room.ownerName ?: "",
            category = cat,
            propertyType = cat,
            region = room.region ?: "Dar es Salaam",
            district = room.district ?: "Kinondoni",
            mtaa = room.mtaa ?: "",
            distanceFromRoad = room.distanceFromRoad?.toString() ?: "0",
            price = if (room.price > 0) room.price.toInt().toString() else "",
            advanceMonths = if (room.rentAdvanceMonths in listOf(1, 3, 6, 12)) room.rentAdvanceMonths else 6,
            hasViewingFee = room.hasViewingFee,
            viewingFee = if (room.hasViewingFee && room.facilitationFee > 0) room.facilitationFee.toInt().toString() else "",
            ownerAuthorized = room.ownerAuthorized,
            title = room.title ?: "",
            description = room.description ?: "",
            contactPhone = room.contactPhone ?: "",
            contactEmail = room.contactEmail ?: "",
            latitude = room.latitude.toString(),
            longitude = room.longitude.toString(),
            selectedAddress = room.address ?: "",
            manualAddress = room.address ?: "",
            existingImages = room.images,
            existingVideo = room.videoUrl,
            existingContract = room.contractUrl,
            videoSelected = room.hasVideo,
            contractSelected = room.hasContract,
            // Re-populate constraints if present
            singleRoomSharedToiletRatio = constraints["sharedToiletRatio"]?.toString()?.replace("\"", ""),
            singleRoomElectricity = constraints["electricityArrangement"]?.toString()?.replace("\"", ""),
            singleRoomGateCurfew = constraints["gateCurfew"]?.toString()?.replace("\"", ""),
            selfContainedIndependentLuku = constraints["independentLuku"]?.toString()?.toBooleanStrictOrNull(),
            selfContainedTilesAndGypsum = constraints["tilesAndGypsum"]?.toString()?.toBooleanStrictOrNull(),
            selfContainedWardrobe = constraints["wardrobe"]?.toString()?.toBooleanStrictOrNull(),
            selfContainedWaterBackup = constraints["waterBackup"]?.toString()?.toBooleanStrictOrNull(),
            selfContainedIsFenced = constraints["isFenced"]?.toString()?.toBooleanStrictOrNull(),
            selfContainedParking = constraints["parkingAvailable"]?.toString()?.toBooleanStrictOrNull(),
            roomSittingIndependentLuku = constraints["independentLuku"]?.toString()?.toBooleanStrictOrNull(),
            roomSittingSeparateKitchen = constraints["separateKitchen"]?.toString()?.toBooleanStrictOrNull(),
            roomSittingToiletsCount = constraints["toiletsCount"]?.toString()?.replace("\"", "") ?: "1",
            roomSittingIsFenced = constraints["isFenced"]?.toString()?.toBooleanStrictOrNull(),
            roomSittingParking = constraints["parkingAvailable"]?.toString()?.toBooleanStrictOrNull(),
            apartmentBedrooms = constraints["bedroomsCount"]?.toString()?.replace("\"", "") ?: "2",
            apartmentBathrooms = constraints["bathroomsCount"]?.toString()?.replace("\"", "") ?: "1",
            apartmentFurnishing = constraints["furnishingStatus"]?.toString()?.replace("\"", ""),
            houseBedrooms = constraints["bedroomsCount"]?.toString()?.replace("\"", "") ?: "3",
            houseMasterBedrooms = constraints["masterBedroomsCount"]?.toString()?.replace("\"", "") ?: "1",
            houseIsStandalone = constraints["isStandalone"]?.toString()?.toBooleanStrictOrNull(),
            houseServantQuarter = constraints["servantQuarter"]?.toString()?.toBooleanStrictOrNull(),
            houseParkingCapacity = constraints["parkingCapacity"]?.toString()?.replace("\"", "") ?: "2",
            houseIndependentLuku = constraints["independentLuku"]?.toString()?.toBooleanStrictOrNull(),
            officeSpaceType = constraints["spaceType"]?.toString()?.replace("\"", ""),
            officeElectricityPhase = constraints["electricityPhase"]?.toString()?.replace("\"", ""),
            officeFacesMainRoad = constraints["facesMainRoad"]?.toString()?.toBooleanStrictOrNull(),
            officePrivateToilet = constraints["privateToilet"]?.toString()?.toBooleanStrictOrNull(),
            officePriceIncludesTax = constraints["priceIncludesTax"]?.toString()?.toBooleanStrictOrNull()
        )
    }

    fun onOwnerNameChange(name: String) {
        _uiState.value = _uiState.value.copy(ownerName = name)
    }

    fun onPostModeChange(mode: org.com.ui.PostMode) {
        val current = _uiState.value
        val initializedFloors = if (mode == org.com.ui.PostMode.BUILDING && current.buildingFloors.isEmpty()) {
            listOf(BuildingFloorSpec(floorNumber = 1))
        } else {
            current.buildingFloors
        }
        _uiState.value = current.copy(
            postMode = mode,
            buildingFloors = initializedFloors,
            numFloors = if (mode == org.com.ui.PostMode.BUILDING) initializedFloors.size.toString() else current.numFloors
        )
        if (mode == org.com.ui.PostMode.BUILDING) {
            rebuildBuildingUnits()
        }
    }

    private fun rebuildBuildingUnits() {
        val state = _uiState.value
        if (state.postMode != org.com.ui.PostMode.BUILDING) return
        val units = BuildingUnitGenerator.generateUnits(
            buildingName = state.propertyName.ifBlank { state.title },
            floors = state.buildingFloors,
            advanceMonths = state.advanceMonths,
            existingUnits = state.generatedUnits
        )
        val validSelection = state.selectedUnits.filter { it in units.indices }.toSet()
        _uiState.value = state.copy(
            generatedUnits = units,
            selectedUnits = validSelection
        )
    }

    fun onUpdateFloorPrefix(floorNum: Int, prefix: String) {
        val updatedFloors = _uiState.value.buildingFloors.map { floor ->
            if (floor.floorNumber == floorNum) floor.copy(unitPrefix = prefix) else floor
        }
        _uiState.value = _uiState.value.copy(buildingFloors = updatedFloors)
        rebuildBuildingUnits()
    }

    fun onAddFloorRoomType(floorNum: Int) {
        val updatedFloors = _uiState.value.buildingFloors.map { floor ->
            if (floor.floorNumber == floorNum) {
                val nextId = "f${floorNum}_t${org.com.currentTimeMillis()}"
                val usedOnFloor = floor.roomTypes.map { it.category }.toSet()
                val nextCategory = org.com.ui.postroom.BUILDING_ROOM_CATEGORIES.firstOrNull { it !in usedOnFloor } ?: "Self-Contained"
                floor.copy(
                    roomTypes = floor.roomTypes + FloorRoomTypeEntry(
                        id = nextId,
                        category = nextCategory,
                        count = 1,
                        monthlyRent = ""
                    )
                )
            } else {
                floor
            }
        }
        _uiState.value = _uiState.value.copy(buildingFloors = updatedFloors)
        rebuildBuildingUnits()
    }

    fun onUpdateFloorRoomType(
        floorNum: Int,
        entryId: String,
        category: String? = null,
        count: Int? = null,
        monthlyRent: String? = null
    ) {
        val updatedFloors = _uiState.value.buildingFloors.map { floor ->
            if (floor.floorNumber == floorNum) {
                floor.copy(
                    roomTypes = floor.roomTypes.map { entry ->
                        if (entry.id == entryId) {
                            entry.copy(
                                category = category ?: entry.category,
                                count = (count ?: entry.count).coerceIn(1, 200),
                                monthlyRent = monthlyRent ?: entry.monthlyRent
                            )
                        } else entry
                    }
                )
            } else floor
        }
        val clearedErrors = _uiState.value.step2Errors - listOf(
            "floorRent_${floorNum}_${entryId}",
            "floorCount_${floorNum}_${entryId}",
            "generatedUnits"
        )
        _uiState.value = _uiState.value.copy(
            buildingFloors = updatedFloors,
            step2Errors = clearedErrors
        )
        rebuildBuildingUnits()
    }

    fun onRemoveFloorRoomType(floorNum: Int, entryId: String) {
        val updatedFloors = _uiState.value.buildingFloors.map { floor ->
            if (floor.floorNumber == floorNum && floor.roomTypes.size > 1) {
                floor.copy(roomTypes = floor.roomTypes.filterNot { it.id == entryId })
            } else floor
        }
        _uiState.value = _uiState.value.copy(buildingFloors = updatedFloors)
        rebuildBuildingUnits()
    }

    fun onCopyFloor1ToAllFloors() {
        val updatedFloors = BuildingUnitGenerator.copyFloor1ToAllFloors(_uiState.value.buildingFloors)
        _uiState.value = _uiState.value.copy(
            buildingFloors = updatedFloors,
            step2Errors = emptyMap()
        )
        rebuildBuildingUnits()
    }

    fun onUpdateCategoryDetails(category: String, update: (CategoryDetails) -> CategoryDetails) {
        val currentMap = _uiState.value.categoryDetails.toMutableMap()
        val existing = currentMap[category] ?: CategoryDetails()
        currentMap[category] = update(existing)
        _uiState.value = _uiState.value.copy(categoryDetails = currentMap)
    }

    fun onUnitSearchQueryChange(query: String) {
        _uiState.value = _uiState.value.copy(unitSearchQuery = query)
    }

    fun onUnitFilterFloorChange(floor: Int?) {
        _uiState.value = _uiState.value.copy(unitFilterFloor = floor)
    }

    fun onPropertyTypeChange(type: String) {
        onCategoryChange(type)
    }

    fun onDefaultRentChange(defaultRent: String) {
        _uiState.value = _uiState.value.copy(defaultRent = defaultRent)
    }

    fun onRoomsChange(rooms: String) {
        _uiState.value = _uiState.value.copy(rooms = rooms)
    }

    fun onBathroomsChange(bathrooms: String) {
        _uiState.value = _uiState.value.copy(bathrooms = bathrooms)
    }

    fun onAreaChange(area: String) {
        _uiState.value = _uiState.value.copy(area = area)
    }

    fun onMaxGuestsChange(maxGuests: String) {
        _uiState.value = _uiState.value.copy(maxGuests = maxGuests)
    }

    fun onToggleAmenity(amenity: String) {
        val current = _uiState.value.selectedAmenities
        val updated = if (amenity in current) current - amenity else current + amenity
        _uiState.value = _uiState.value.copy(selectedAmenities = updated)
    }

    fun onRulesChange(rules: String) {
        _uiState.value = _uiState.value.copy(rules = rules)
    }

    fun onContactPhoneChange(phone: String) {
        _uiState.value = _uiState.value.copy(
            contactPhone = phone,
            step1Errors = _uiState.value.step1Errors - "contactPhone"
        )
    }

    fun onContactEmailChange(email: String) {
        _uiState.value = _uiState.value.copy(contactEmail = email)
    }

    private fun hasPinnedMapLocation(state: PropertyFormState): Boolean {
        val lat = state.latitude.trim().toDoubleOrNull() ?: return false
        val lng = state.longitude.trim().toDoubleOrNull() ?: return false
        return lat != 0.0 || lng != 0.0
    }

    private fun resolveMapAddressParts(rawAddress: String, lat: Double, lng: Double): Triple<String, String, String> {
        val nearest = PlaceSuggestionEngine.findNearestPlace(lat, lng)
        val cleanParts = rawAddress
            .split(",")
            .map { it.trim() }
            .filter { it.isNotBlank() && !it.equals("Tanzania", ignoreCase = true) && !it.equals("No location selected", ignoreCase = true) }

        val mtaa = nearest?.name?.takeIf { it.isNotBlank() }
            ?: cleanParts.firstOrNull()
            ?: rawAddress.trim().takeIf { it.isNotBlank() && !it.equals("No location selected", ignoreCase = true) }
            ?: "${lat.toString().take(7)}, ${lng.toString().take(7)}"
        val district = nearest?.district?.takeIf { it.isNotBlank() }
            ?: cleanParts.getOrNull(1)
            ?: mtaa
        val region = nearest?.city?.takeIf { it.isNotBlank() }
            ?: cleanParts.lastOrNull()?.takeIf { cleanParts.size >= 2 }
            ?: "Dar es Salaam"
        return Triple(region, district, mtaa)
    }

    private fun resolveSubmissionAddress(state: PropertyFormState): String {
        val pinned = state.selectedAddress.trim().takeIf {
            it.isNotBlank() && !it.equals("No location selected", ignoreCase = true)
        } ?: state.manualAddress.trim().takeIf {
            it.isNotBlank() && !it.equals("No location selected", ignoreCase = true)
        }
        if (!pinned.isNullOrBlank()) return pinned
        val joined = listOf(state.mtaa.trim(), state.district.trim(), state.region.trim())
            .filter { it.isNotBlank() }
            .joinToString(", ")
        return joined.ifBlank {
            val lat = state.latitude.trim()
            val lng = state.longitude.trim()
            if (lat.isNotBlank() && lng.isNotBlank()) "$lat, $lng" else "Dar es Salaam"
        }
    }

    fun onLocationSelected(result: AddressResult) {
        val lat = result.latitude
        val lng = result.longitude
        val latStr = lat.toString()
        val lngStr = lng.toString()

        val resolvedName = PlaceSuggestionEngine.resolvePlaceName(
            result.formattedAddress.ifBlank { result.address },
            lat,
            lng
        )
        val (newRegion, newDistrict, newMtaa) = resolveMapAddressParts(resolvedName, lat, lng)

        _uiState.value = _uiState.value.copy(
            selectedAddress = resolvedName,
            latitude = latStr,
            longitude = lngStr,
            manualAddress = resolvedName,
            region = newRegion,
            district = newDistrict,
            mtaa = newMtaa,
            locationResolvingState = LocationResolvingState.RESOLVED,
            locationErrorMessage = null,
            step1Errors = _uiState.value.step1Errors - listOf("location", "region", "district", "mtaa")
        )
    }

    fun onClearLocation() {
        _uiState.value = _uiState.value.copy(
            selectedAddress = "No location selected",
            latitude = "",
            longitude = "",
            manualAddress = "",
            region = "",
            district = "",
            mtaa = "",
            locationResolvingState = LocationResolvingState.NONE,
            locationErrorMessage = null
        )
    }

    fun onSetLocationResolvingState(state: LocationResolvingState, errorMessage: String? = null) {
        _uiState.value = _uiState.value.copy(
            locationResolvingState = state,
            locationErrorMessage = errorMessage
        )
    }

    fun onImagesSelected(files: List<KmpFile>) {
        if (files.isEmpty()) return
        val updated = _uiState.value.images + files
        _uiState.value = _uiState.value.copy(
            images = updated,
            imagesUploaded = false,
            step2Errors = _uiState.value.step2Errors - "images"
        )
    }

    fun onRemoveImageAt(combinedIndex: Int) {
        val state = _uiState.value
        val existingCount = state.existingImages.size
        if (combinedIndex < existingCount) {
            val updatedExisting = state.existingImages.filterIndexed { i, _ -> i != combinedIndex }
            _uiState.value = state.copy(existingImages = updatedExisting)
        } else {
            val newIndex = combinedIndex - existingCount
            if (newIndex in state.images.indices) {
                val updatedNew = state.images.filterIndexed { i, _ -> i != newIndex }
                _uiState.value = state.copy(images = updatedNew, imagesUploaded = false)
            }
        }
    }

    fun onSetCoverImage(combinedIndex: Int) {
        val state = _uiState.value
        val existingCount = state.existingImages.size
        if (combinedIndex <= 0) return
        if (combinedIndex < existingCount) {
            val list = state.existingImages.toMutableList()
            val chosen = list.removeAt(combinedIndex)
            list.add(0, chosen)
            _uiState.value = state.copy(existingImages = list)
        } else {
            val newIndex = combinedIndex - existingCount
            if (newIndex in state.images.indices) {
                val list = state.images.toMutableList()
                val chosen = list.removeAt(newIndex)
                list.add(0, chosen)
                _uiState.value = state.copy(images = list, imagesUploaded = false)
            }
        }
    }

    fun onVideoSelected(file: KmpFile) {
        _uiState.value = _uiState.value.copy(video = file, videoSelected = true, videoUploaded = false)
    }

    fun onContractSelected(file: KmpFile) {
        _uiState.value = _uiState.value.copy(contract = file, contractSelected = true, contractUploaded = false)
    }

    fun onRemoveImages() {
        _uiState.value = _uiState.value.copy(
            images = emptyList(),
            existingImages = emptyList(),
            imagesUploaded = false
        )
    }

    fun onRemoveVideo() {
        _uiState.value = _uiState.value.copy(
            video = null,
            existingVideo = null,
            videoSelected = false,
            videoUploaded = false
        )
    }

    fun onRemoveContract() {
        _uiState.value = _uiState.value.copy(
            contract = null,
            existingContract = null,
            contractSelected = false,
            contractUploaded = false
        )
    }

    fun onAddVideo() {
        _uiState.value = _uiState.value.copy(videoSelected = true)
    }

    fun onAddContract() {
        _uiState.value = _uiState.value.copy(contractSelected = true)
    }

    fun onTitleChange(title: String) {
        _uiState.value = _uiState.value.copy(title = title)
    }

    fun onDescriptionChange(description: String) {
        _uiState.value = _uiState.value.copy(description = description)
    }

    fun onLocationModeChange(mode: LocationInputMode) {
        _uiState.value = _uiState.value.copy(locationMode = mode)
    }

    fun onManualAddressChange(address: String) {
        _uiState.value = _uiState.value.copy(manualAddress = address)
    }

    fun onLatitudeChange(lat: String) {
        _uiState.value = _uiState.value.copy(latitude = lat)
    }

    fun onLongitudeChange(lng: String) {
        _uiState.value = _uiState.value.copy(longitude = lng)
    }

    fun onNumFloorsChange(num: String) {
        val clean = num.filter { it.isDigit() }
        val parsed = clean.toIntOrNull()
        val resized = if (parsed != null && parsed >= 1) {
            BuildingUnitGenerator.resizeFloors(_uiState.value.buildingFloors, parsed)
        } else {
            _uiState.value.buildingFloors
        }
        val activeFilter = _uiState.value.unitFilterFloor?.takeIf { f -> resized.any { it.floorNumber == f } }
        _uiState.value = _uiState.value.copy(
            numFloors = clean,
            buildingFloors = resized,
            unitFilterFloor = activeFilter,
            step1Errors = _uiState.value.step1Errors - "numFloors"
        )
        if (_uiState.value.postMode == org.com.ui.PostMode.BUILDING && parsed != null && parsed >= 1) {
            rebuildBuildingUnits()
        }
    }

    fun toggleUnitSelection(index: Int) {
        val current = _uiState.value.selectedUnits
        val updated = if (index in current) current - index else current + index
        _uiState.value = _uiState.value.copy(selectedUnits = updated)
    }

    fun selectAllUnits() {
        _uiState.value = _uiState.value.copy(selectedUnits = _uiState.value.generatedUnits.indices.toSet())
    }

    fun clearUnitSelection() {
        _uiState.value = _uiState.value.copy(selectedUnits = emptySet())
    }

    fun bulkUpdateUnits(price: String?, status: String?, type: String?) {
        val selected = _uiState.value.selectedUnits
        val parsedPrice = price?.trim()?.replace(",", "")?.toDoubleOrNull()?.takeIf { it > 0.0 }
        val titlePrefix = _uiState.value.propertyName.trim().ifBlank { "Building" }
        val updated = _uiState.value.generatedUnits.mapIndexed { index, room ->
            if (index in selected) {
                val resolvedCategory = type ?: room.category ?: room.propertyType ?: "Single Room"
                val resolvedStatus = status ?: room.status
                val unitNum = room.unitNumber ?: "${index + 1}"
                room.copy(
                    title = "$titlePrefix - $unitNum ($resolvedCategory)",
                    price = parsedPrice ?: room.price,
                    status = resolvedStatus,
                    isAvailable = resolvedStatus.equals("AVAILABLE", ignoreCase = true),
                    category = resolvedCategory,
                    propertyType = resolvedCategory
                )
            } else room
        }
        _uiState.value = _uiState.value.copy(generatedUnits = updated, selectedUnits = emptySet())
    }

    fun deleteSelectedUnits() {
        val selected = _uiState.value.selectedUnits
        val remaining = _uiState.value.generatedUnits.filterIndexed { index, _ -> index !in selected }
        _uiState.value = _uiState.value.copy(generatedUnits = remaining, selectedUnits = emptySet())
    }

    fun onUnitImagesSelected(index: Int, files: List<KmpFile>) {
        if (files.isEmpty()) return
        val current = _uiState.value.unitImages.toMutableMap()
        val existing = current[index].orEmpty()
        current[index] = existing + files
        _uiState.value = _uiState.value.copy(
            unitImages = current,
            uploadedUnitImageIndices = _uiState.value.uploadedUnitImageIndices - index
        )
    }

    fun onOpenEditUnitModal(index: Int) {
        val unit = _uiState.value.generatedUnits.getOrNull(index)
        if (unit != null) {
            _uiState.value = _uiState.value.copy(
                editingUnitIndex = index,
                editingUnit = unit,
                showEditUnitModal = true
            )
        }
    }

    fun onUpdateIndividualUnit(index: Int, updatedUnit: Room) {
        val currentUnits = _uiState.value.generatedUnits.toMutableList()
        if (index in currentUnits.indices) {
            currentUnits[index] = updatedUnit
            _uiState.value = _uiState.value.copy(
                generatedUnits = currentUnits,
                showEditUnitModal = false,
                editingUnitIndex = null,
                editingUnit = null
            )
        }
    }

    fun onCloseEditUnitModal() {
        _uiState.value = _uiState.value.copy(
            showEditUnitModal = false,
            editingUnitIndex = null,
            editingUnit = null
        )
    }

    fun onDeleteUnitAt(index: Int) {
        val currentUnits = _uiState.value.generatedUnits.toMutableList()
        if (index in currentUnits.indices) {
            currentUnits.removeAt(index)
            _uiState.value = _uiState.value.copy(generatedUnits = currentUnits)
        }
    }

    fun onAddSingleCustomUnit(label: String, category: String, price: Double, advance: Int) {
        val currentUnits = _uiState.value.generatedUnits.toMutableList()
        val titlePrefix = _uiState.value.propertyName.ifBlank { _uiState.value.title.ifBlank { "Property Unit" } }
        val newUnit = Room(
            title = "$titlePrefix - $label",
            unitNumber = label,
            category = category,
            propertyType = category,
            price = price,
            rentAdvanceMonths = advance,
            status = "AVAILABLE",
            isAvailable = true
        )
        currentUnits.add(newUnit)
        _uiState.value = _uiState.value.copy(
            generatedUnits = currentUnits,
            step2Errors = _uiState.value.step2Errors - "generatedUnits"
        )
    }

    fun reset() {
        _uiState.value = PropertyFormState()
        syncContactFromAuth()
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun deleteRoom(
        roomId: Long,
        strings: RoomifyStrings = EnStrings,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        scope.launch {
            try {
                val deleted = roomApi.deleteRoom(roomId)
                if (deleted) {
                    onSuccess()
                } else {
                    onError(strings.errDeletePropertyFailed)
                }
            } catch (e: Exception) {
                onError(e.message ?: strings.errDeletePropertyFailed)
            }
        }
    }

    fun saveDraft(
        context: PlatformContext,
        strings: RoomifyStrings = EnStrings,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        if (_uiState.value.isSubmitting) return
        _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)

        scope.launch {
            try {
                val state = _uiState.value
                val resolvedLat = state.latitude.toDoubleOrNull() ?: -6.7924
                val resolvedLng = state.longitude.toDoubleOrNull() ?: 39.2083
                val resolvedAddress = resolveSubmissionAddress(state)
                val (derivedRegion, derivedDistrict, derivedMtaa) = resolveMapAddressParts(resolvedAddress, resolvedLat, resolvedLng)
                val finalRegion = state.region.trim().ifBlank { derivedRegion }
                val finalDistrict = state.district.trim().ifBlank { derivedDistrict }
                val finalMtaa = state.mtaa.trim().ifBlank { derivedMtaa }
                val resolvedTitle = state.title.trim().ifBlank {
                    if (state.postMode == org.com.ui.PostMode.BUILDING && state.propertyName.isNotBlank()) {
                        state.propertyName.trim()
                    } else {
                        "${state.category} in $finalMtaa"
                    }
                }
                val constraintsMap = buildConstraintsMap()
                val auth = authManager.authState.value
                val userId = (auth as? AuthState.Authenticated)?.user?.id

                if (state.postMode == org.com.ui.PostMode.SINGLE) {
                    val room = Room(
                        id = state.roomId,
                        title = resolvedTitle,
                        description = state.description,
                        category = state.category,
                        propertyType = state.category,
                        price = state.price.trim().replace(",", "").toDoubleOrNull() ?: 0.0,
                        region = finalRegion,
                        district = finalDistrict,
                        mtaa = finalMtaa,
                        address = resolvedAddress,
                        distanceFromRoad = state.distanceFromRoad.trim().toDoubleOrNull() ?: 0.0,
                        rentAdvanceMonths = state.advanceMonths,
                        hasViewingFee = state.hasViewingFee == true,
                        facilitationFee = if (state.hasViewingFee == true) (state.viewingFee.trim().replace(",", "").toDoubleOrNull() ?: 0.0) else 0.0,
                        ownerAuthorized = state.ownerAuthorized,
                        constraints = constraintsMap,
                        latitude = state.latitude.toDoubleOrNull() ?: -6.7924,
                        longitude = state.longitude.toDoubleOrNull() ?: 39.2083,
                        postedBy = userId,
                        ownerName = state.ownerName.ifBlank { (auth as? AuthState.Authenticated)?.user?.name ?: "" },
                        contactPhone = state.contactPhone,
                        contactEmail = state.contactEmail,
                        unitNumber = state.unitLabel,
                        amenities = state.selectedAmenities.toList(),
                        rules = if (state.rules.isNotBlank()) listOf(state.rules) else emptyList(),
                        status = "DRAFT",
                        isAvailable = false
                    )

                    val result = if (state.isEditing && state.roomId != null) {
                        roomApi.updateRoom(state.roomId, room)
                    } else {
                        roomApi.createRoom(room)
                    }

                    if (result != null && result.id != null) {
                        _uiState.value = _uiState.value.copy(roomId = result.id, isEditing = true)
                        val mediaErrors = handleMediaUploads(result.id!!, context, strings)
                        if (mediaErrors.isNotEmpty()) {
                            val errorSummary = mediaErrors.joinToString("; ")
                            val fullError = "${strings.draftSavedRetryTitle}: $errorSummary"
                            _uiState.value = _uiState.value.copy(
                                isSubmitting = false,
                                errorMessage = fullError
                            )
                            onError(fullError)
                            return@launch
                        }

                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            successMessage = strings.wizardSuccessDefaultMessage
                        )
                        onSuccess()
                    } else {
                        throw Exception(strings.errSaveDraftFailed)
                    }
                } else {
                    // Building mode draft
                    val property = Property(
                        title = resolvedTitle,
                        description = state.description,
                        address = resolvedAddress,
                        latitude = state.latitude.toDoubleOrNull() ?: -6.7924,
                        longitude = state.longitude.toDoubleOrNull() ?: 39.2083,
                        ownerId = userId,
                        ownerName = state.ownerName,
                        contactPhone = state.contactPhone,
                        contactEmail = state.contactEmail,
                        propertyType = "BUILDING",
                        region = finalRegion,
                        district = finalDistrict,
                        mtaa = finalMtaa,
                        distanceFromRoad = state.distanceFromRoad.trim().toDoubleOrNull() ?: 0.0,
                        rentAdvanceMonths = state.advanceMonths,
                        hasViewingFee = state.hasViewingFee == true,
                        facilitationFee = if (state.hasViewingFee == true) (state.viewingFee.trim().replace(",", "").toDoubleOrNull() ?: 0.0) else 0.0,
                        ownerAuthorized = state.ownerAuthorized,
                        status = "DRAFT",
                        amenities = state.selectedAmenities.toList(),
                        rules = if (state.rules.isNotBlank()) listOf(state.rules) else emptyList(),
                        units = state.generatedUnits.map { u ->
                            val unitCategory = u.category?.takeIf { it.isNotBlank() }
                                ?: u.propertyType?.takeIf { it.isNotBlank() }
                                ?: "Single Room"
                            val details = state.categoryDetails[unitCategory] ?: CategoryDetails()
                            u.copy(
                                postedBy = userId,
                                address = resolvedAddress,
                                category = unitCategory,
                                propertyType = unitCategory,
                                roomsCount = details.roomsCountFor(unitCategory),
                                bathroomsCount = details.bathroomsCountFor(unitCategory),
                                constraints = details.toConstraintsMap(unitCategory, state.selectedAmenities),
                                status = "DRAFT",
                                isAvailable = false
                            )
                        }
                    )
                    val result = RoomifyApi.createProperty(property)
                    if (result.success) {
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            successMessage = strings.wizardSuccessDefaultMessage
                        )
                        onSuccess()
                    } else {
                        throw Exception(result.message ?: strings.errSaveDraftFailed)
                    }
                }
            } catch (e: org.com.network.ApiException) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    errorMessage = e.message
                )
                onError(e.message)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    errorMessage = e.message ?: strings.errSaveDraftFailed
                )
                onError(e.message ?: strings.errSaveDraftFailed)
            }
        }
    }

    // =========================================================================
    // SUBMISSION: SAFE DRAFT -> ATTACH MEDIA -> PUBLISH (WITH RESUMABLE RETRY)
    // =========================================================================

    fun retryPendingUploads(
        context: PlatformContext,
        strings: RoomifyStrings = EnStrings,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        submit(context = context, strings = strings, onSuccess = onSuccess, onError = onError)
    }

    private fun updateUploadItem(key: String, status: UploadItemStatus, error: String? = null) {
        val updated = _uiState.value.uploadItems.map { item ->
            if (item.key == key) item.copy(status = status, error = error) else item
        }
        val total = updated.size.coerceAtLeast(1)
        val completed = updated.count { it.status == UploadItemStatus.DONE }
        val baseProgress = 0.12f + (completed.toFloat() / total.toFloat()) * 0.78f
        _uiState.value = _uiState.value.copy(
            uploadItems = updated,
            uploadProgress = baseProgress.coerceIn(0.12f, 0.92f)
        )
    }

    fun submit(
        context: PlatformContext,
        strings: RoomifyStrings = EnStrings,
        onSuccess: () -> Unit,
        onError: (String) -> Unit
    ) {
        // Prevent duplicate submissions
        if (_uiState.value.isSubmitting) return
        syncContactFromAuth()

        val currentMode = _uiState.value.postMode
        if (currentMode == org.com.ui.PostMode.SINGLE) {
            if (!validateSingleStep1()) {
                _uiState.value = _uiState.value.copy(currentStep = 1, showValidationErrors = true)
                onError(strings.errCompleteStep1)
                return
            }
            if (!validateSingleStep2Photos()) {
                _uiState.value = _uiState.value.copy(currentStep = 2, showValidationErrors = true)
                onError(strings.errMinPhotosRequired)
                return
            }
            if (!validateSingleStep3Review()) {
                _uiState.value = _uiState.value.copy(currentStep = 3, showValidationErrors = true)
                onError(strings.errOwnerAuthRequired)
                return
            }
        } else {
            if (!validateBuildingStep1()) {
                _uiState.value = _uiState.value.copy(currentStep = 1, showValidationErrors = true)
                onError(strings.errCompleteBuildingStep1)
                return
            }
            if (!validateBuildingStep2()) {
                _uiState.value = _uiState.value.copy(currentStep = 2, showValidationErrors = true)
                onError(strings.errCompleteBuildingStep2)
                return
            }
            validateBuildingStep3()
            if (!validateBuildingStep4()) {
                _uiState.value = _uiState.value.copy(currentStep = 4, showValidationErrors = true)
                onError(strings.errCompleteBuildingStep4)
                return
            }
        }

        val auth = authManager.authState.value
        if (auth !is AuthState.Authenticated) {
            onError(strings.errSignInToPublish)
            return
        }

        val resolvedPhoneCheck = _uiState.value.contactPhone.ifBlank { auth.user.phone.orEmpty() }
        if (!isValidPhone(resolvedPhoneCheck)) {
            _uiState.value = _uiState.value.copy(
                currentStep = 1,
                showValidationErrors = true,
                step1Errors = _uiState.value.step1Errors + ("contactPhone" to "contactPhone")
            )
            onError(strings.errPhoneRequired)
            return
        }

        _uiState.value = _uiState.value.copy(
            isSubmitting = true,
            errorMessage = null,
            uploadProgress = 0.05f,
            uploadStatusMessage = strings.statusSavingDraft
        )

        scope.launch {
            try {
                val state = _uiState.value
                val resolvedLat = state.latitude.toDoubleOrNull() ?: -6.7924
                val resolvedLng = state.longitude.toDoubleOrNull() ?: 39.2083
                val resolvedAddress = resolveSubmissionAddress(state)
                val (derivedRegion, derivedDistrict, derivedMtaa) = resolveMapAddressParts(resolvedAddress, resolvedLat, resolvedLng)
                val finalRegion = state.region.trim().ifBlank { derivedRegion }
                val finalDistrict = state.district.trim().ifBlank { derivedDistrict }
                val finalMtaa = state.mtaa.trim().ifBlank { derivedMtaa }
                val resolvedTitle = state.title.trim().ifBlank {
                    "${state.category} in $finalMtaa"
                }
                val constraintsMap = buildConstraintsMap()
                val resolvedPhone = state.contactPhone.ifBlank { auth.user.phone.orEmpty() }.trim()

                val derivedRoomsCount = when (state.category) {
                    "Single Room", "Self-Contained" -> 1
                    "Room & Sitting Room" -> 2
                    "Apartment" -> state.apartmentBedrooms.toIntOrNull() ?: 2
                    "House" -> state.houseBedrooms.toIntOrNull() ?: 3
                    "Office / Frame" -> 1
                    else -> 1
                }

                val derivedBathroomsCount = when (state.category) {
                    "Single Room" -> 0
                    "Self-Contained" -> 1
                    "Room & Sitting Room" -> state.roomSittingToiletsCount.toIntOrNull() ?: 1
                    "Apartment" -> state.apartmentBathrooms.toIntOrNull() ?: 1
                    "House" -> state.houseMasterBedrooms.toIntOrNull() ?: 1
                    "Office / Frame" -> if (state.officePrivateToilet == true) 1 else 0
                    else -> 1
                }

                if (state.postMode == org.com.ui.PostMode.SINGLE) {
                    // PHASE A: Save or reuse DRAFT room (never create duplicate on retry)
                    val targetRoomId: Long = if (state.hasPendingUploadRetry && state.roomId != null) {
                        state.roomId
                    } else {
                        val draftRoom = Room(
                            id = state.roomId,
                            title = resolvedTitle,
                            description = state.description,
                            category = state.category,
                            propertyType = state.category,
                            price = state.price.trim().replace(",", "").toDoubleOrNull() ?: 0.0,
                            region = finalRegion,
                            district = finalDistrict,
                            mtaa = finalMtaa,
                            address = resolvedAddress,
                            distanceFromRoad = state.distanceFromRoad.trim().toDoubleOrNull() ?: 0.0,
                            rentAdvanceMonths = state.advanceMonths,
                            hasViewingFee = state.hasViewingFee == true,
                            facilitationFee = if (state.hasViewingFee == true) (state.viewingFee.trim().replace(",", "").toDoubleOrNull() ?: 0.0) else 0.0,
                            ownerAuthorized = state.ownerAuthorized,
                            constraints = constraintsMap,
                            latitude = state.latitude.toDoubleOrNull() ?: -6.7924,
                            longitude = state.longitude.toDoubleOrNull() ?: 39.2083,
                            postedBy = auth.user.id,
                            ownerName = state.ownerName.ifBlank { auth.user.name },
                            contactPhone = resolvedPhone,
                            contactEmail = state.contactEmail.ifBlank { auth.user.email ?: "" },
                            roomsCount = derivedRoomsCount,
                            bathroomsCount = derivedBathroomsCount,
                            area = state.area.toDoubleOrNull() ?: 0.0,
                            maxGuests = state.maxGuests.toIntOrNull() ?: 1,
                            amenities = state.selectedAmenities.toList(),
                            rules = if (state.rules.isNotBlank()) listOf(state.rules) else emptyList(),
                            images = state.existingImages,
                            videoUrl = state.existingVideo,
                            contractUrl = state.existingContract,
                            hasVideo = state.videoSelected,
                            hasContract = state.contractSelected,
                            status = "DRAFT",
                            isAvailable = false
                        )

                        val saved = if (state.isEditing && state.roomId != null) {
                            roomApi.updateRoom(state.roomId, draftRoom)
                        } else {
                            roomApi.createRoom(draftRoom)
                        }

                        val id = saved?.id ?: throw Exception("Failed to save draft listing on server.")
                        _uiState.value = _uiState.value.copy(
                            roomId = id,
                            isEditing = true,
                            isDraft = true,
                            uploadProgress = 0.12f
                        )
                        id
                    }

                    // PHASE B: Attach media with per-item tracking (skip already-uploaded items)
                    val mediaErrors = handleMediaUploads(targetRoomId, context, strings)
                    if (mediaErrors.isNotEmpty()) {
                        val errorSummary = mediaErrors.joinToString("; ")
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            isDraft = true,
                            hasPendingUploadRetry = true,
                            uploadStatusMessage = null,
                            errorMessage = errorSummary
                        )
                        onError(errorSummary)
                        return@launch
                    }

                    // PHASE C: Publish DRAFT -> AVAILABLE
                    _uiState.value = _uiState.value.copy(
                        uploadProgress = 0.95f,
                        uploadStatusMessage = strings.statusPublishingListing
                    )
                    val publishRes = roomApi.publishRoom(targetRoomId)
                    if (!publishRes.success) {
                        val err = publishRes.message.ifBlank { strings.errUnexpectedPublish }
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            isDraft = true,
                            hasPendingUploadRetry = true,
                            uploadStatusMessage = null,
                            errorMessage = err
                        )
                        onError(err)
                        return@launch
                    }

                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        isDraft = false,
                        hasPendingUploadRetry = false,
                        uploadProgress = 1f,
                        uploadStatusMessage = null,
                        successMessage = strings.wizardSuccessDefaultMessage
                    )
                    onSuccess()
                } else {
                    // BUILDING MODE: Save DRAFT -> Upload Building Media + Unit Extras -> Publish
                    val resolvedOwnerName = state.ownerName.ifBlank { auth.user.name }
                    val resolvedEmail = state.contactEmail.ifBlank { auth.user.email ?: "" }
                    val resolvedFee = if (state.hasViewingFee == true) {
                        state.viewingFee.trim().replace(",", "").toDoubleOrNull() ?: 0.0
                    } else 0.0
                    val resolvedDistance = state.distanceFromRoad.trim().toDoubleOrNull() ?: 0.0
                    val buildingAmenities = state.selectedAmenities.toList()
                    val buildingRules = if (state.rules.isNotBlank()) listOf(state.rules) else emptyList()
                    val buildingTitle = state.propertyName.trim().ifBlank { resolvedTitle }

                    // PHASE A: Save or reuse DRAFT Building (never create duplicate on retry)
                    val targetPropertyId: Long
                    val targetUnitIds: List<Long>

                    if (state.draftPropertyId != null) {
                        targetPropertyId = state.draftPropertyId
                        targetUnitIds = state.savedBuildingUnitIds
                    } else {
                        val draftProperty = Property(
                            title = buildingTitle,
                            description = state.description,
                            address = resolvedAddress,
                            latitude = resolvedLat,
                            longitude = resolvedLng,
                            ownerId = auth.user.id,
                            ownerName = resolvedOwnerName,
                            contactPhone = resolvedPhone,
                            contactEmail = resolvedEmail,
                            propertyType = "BUILDING",
                            region = finalRegion,
                            district = finalDistrict,
                            mtaa = finalMtaa,
                            distanceFromRoad = resolvedDistance,
                            rentAdvanceMonths = state.advanceMonths,
                            hasViewingFee = state.hasViewingFee == true,
                            facilitationFee = resolvedFee,
                            ownerAuthorized = state.ownerAuthorized,
                            status = "DRAFT",
                            amenities = buildingAmenities,
                            rules = buildingRules,
                            hasVideo = state.videoSelected,
                            hasContract = state.contractSelected,
                            units = state.generatedUnits.map { u ->
                                val unitCategory = u.category?.takeIf { it.isNotBlank() }
                                    ?: u.propertyType?.takeIf { it.isNotBlank() }
                                    ?: "Single Room"
                                val details = state.categoryDetails[unitCategory] ?: CategoryDetails()
                                val draftUnitStatus = if (u.status.equals("AVAILABLE", ignoreCase = true)) "DRAFT" else u.status
                                u.copy(
                                    description = u.description?.takeIf { it.isNotBlank() } ?: state.description,
                                    postedBy = auth.user.id,
                                    ownerName = resolvedOwnerName,
                                    contactPhone = resolvedPhone,
                                    contactEmail = resolvedEmail,
                                    address = resolvedAddress,
                                    latitude = resolvedLat,
                                    longitude = resolvedLng,
                                    distanceFromRoad = resolvedDistance,
                                    category = unitCategory,
                                    propertyType = unitCategory,
                                    region = finalRegion,
                                    district = finalDistrict,
                                    mtaa = finalMtaa,
                                    rentAdvanceMonths = state.advanceMonths,
                                    hasViewingFee = state.hasViewingFee == true,
                                    facilitationFee = resolvedFee,
                                    ownerAuthorized = state.ownerAuthorized,
                                    roomsCount = details.roomsCountFor(unitCategory),
                                    bathroomsCount = details.bathroomsCountFor(unitCategory),
                                    amenities = if (u.amenities.isNotEmpty()) u.amenities else buildingAmenities,
                                    rules = if (u.rules.isNotEmpty()) u.rules else buildingRules,
                                    constraints = details.toConstraintsMap(unitCategory, state.selectedAmenities),
                                    status = draftUnitStatus,
                                    isAvailable = false
                                )
                            }
                        )

                        val createRes = RoomifyApi.createProperty(draftProperty)
                        val savedProp = createRes.data
                        if (!createRes.success || savedProp == null || savedProp.id == null) {
                            val err = createRes.message.ifBlank { "Failed to save building draft." }
                            throw Exception(err)
                        }
                        targetPropertyId = savedProp.id
                        targetUnitIds = savedProp.units.mapNotNull { it.id }
                        _uiState.value = _uiState.value.copy(
                            draftPropertyId = targetPropertyId,
                            savedBuildingUnitIds = targetUnitIds,
                            isDraft = true,
                            uploadProgress = 0.12f
                        )
                    }

                    // PHASE B: Upload building-level media (automatically attaches to building & all units) + optional per-unit extras
                    val mediaErrors = handleBuildingMediaUploads(
                        propertyId = targetPropertyId,
                        savedUnitIds = targetUnitIds,
                        context = context,
                        strings = strings
                    )

                    if (mediaErrors.isNotEmpty()) {
                        val errorSummary = mediaErrors.joinToString("; ")
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            isDraft = true,
                            hasPendingUploadRetry = true,
                            uploadStatusMessage = null,
                            errorMessage = errorSummary
                        )
                        onError(errorSummary)
                        return@launch
                    }

                    // PHASE C: Publish DRAFT Building + Units -> AVAILABLE
                    _uiState.value = _uiState.value.copy(
                        uploadProgress = 0.95f,
                        uploadStatusMessage = strings.statusPublishingBuilding
                    )
                    val publishRes = RoomifyApi.publishProperty(targetPropertyId)
                    if (!publishRes.success) {
                        val err = publishRes.message.ifBlank { strings.errUnexpectedPublish }
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            isDraft = true,
                            hasPendingUploadRetry = true,
                            uploadStatusMessage = null,
                            errorMessage = err
                        )
                        onError(err)
                        return@launch
                    }

                    val publishedCount = publishRes.data?.units?.size ?: targetUnitIds.size
                    _uiState.value = _uiState.value.copy(
                        isSubmitting = false,
                        isDraft = false,
                        hasPendingUploadRetry = false,
                        uploadProgress = 1f,
                        uploadStatusMessage = null,
                        successMessage = "$buildingTitle ($publishedCount ${strings.unitsCountLabel})"
                    )
                    onSuccess()
                }
            } catch (e: org.com.network.ApiException) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    uploadStatusMessage = null,
                    errorMessage = e.message
                )
                onError(e.message)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isSubmitting = false,
                    uploadStatusMessage = null,
                    errorMessage = e.message ?: strings.errUnexpectedPublish
                )
                onError(e.message ?: strings.errUnexpectedPublish)
            }
        }
    }

    private suspend fun handleBuildingMediaUploads(
        propertyId: Long,
        savedUnitIds: List<Long>,
        context: PlatformContext,
        strings: RoomifyStrings = EnStrings
    ): List<String> {
        val errors = mutableListOf<String>()
        val state = _uiState.value

        val plan = mutableListOf<UploadProgressItem>()
        if (state.images.isNotEmpty()) {
            plan.add(
                UploadProgressItem(
                    key = "building_images",
                    label = "${strings.photosCountLabel} (${state.images.size})",
                    status = if (state.imagesUploaded) UploadItemStatus.DONE else UploadItemStatus.PENDING
                )
            )
        }
        if (state.video != null) {
            plan.add(
                UploadProgressItem(
                    key = "building_video",
                    label = strings.video,
                    status = if (state.videoUploaded) UploadItemStatus.DONE else UploadItemStatus.PENDING
                )
            )
        }
        if (state.contract != null) {
            plan.add(
                UploadProgressItem(
                    key = "building_contract",
                    label = strings.contract,
                    status = if (state.contractUploaded) UploadItemStatus.DONE else UploadItemStatus.PENDING
                )
            )
        }
        state.unitImages.forEach { (unitIndex, files) ->
            if (files.isNotEmpty() && savedUnitIds.getOrNull(unitIndex) != null) {
                val unitLabel = state.generatedUnits.getOrNull(unitIndex)?.unitNumber ?: "#${unitIndex + 1}"
                plan.add(
                    UploadProgressItem(
                        key = "unit_images_$unitIndex",
                        label = "$unitLabel · ${strings.photosCountLabel} (${files.size})",
                        status = if (unitIndex in state.uploadedUnitImageIndices) UploadItemStatus.DONE else UploadItemStatus.PENDING
                    )
                )
            }
        }
        _uiState.value = _uiState.value.copy(uploadItems = plan)

        // 1. Building Photos -> POST /api/properties/{id}/images (syncs to building & all units)
        if (state.images.isNotEmpty() && !_uiState.value.imagesUploaded) {
            updateUploadItem("building_images", UploadItemStatus.UPLOADING)
            _uiState.value = _uiState.value.copy(uploadStatusMessage = strings.statusUploadingPhotos(state.images.size, isBuilding = true))
            try {
                val sharedBytes = state.images.map { it.readByteArray(context) }
                val imgRes = roomApi.uploadPropertyImages(propertyId, sharedBytes)
                if (imgRes.success) {
                    _uiState.value = _uiState.value.copy(imagesUploaded = true)
                    updateUploadItem("building_images", UploadItemStatus.DONE)
                } else {
                    val err = imgRes.message.ifBlank { strings.uploadStateFailed }
                    updateUploadItem("building_images", UploadItemStatus.FAILED, err)
                    errors.add("${strings.photosCountLabel}: $err")
                }
            } catch (e: Exception) {
                val err = e.message ?: strings.uploadStateFailed
                updateUploadItem("building_images", UploadItemStatus.FAILED, err)
                errors.add("${strings.photosCountLabel}: $err")
            }
        }

        // 2. Building Video -> POST /api/properties/{id}/video
        val activeVideo = state.video
        if (activeVideo != null && !_uiState.value.videoUploaded) {
            updateUploadItem("building_video", UploadItemStatus.UPLOADING)
            _uiState.value = _uiState.value.copy(uploadStatusMessage = strings.statusUploadingVideo(0, isBuilding = true))
            try {
                val vidBytes = activeVideo.readByteArray(context)
                val vidRes = roomApi.uploadPropertyVideo(propertyId, vidBytes) { progress ->
                    _uiState.value = _uiState.value.copy(
                        uploadProgress = (0.35f + progress * 0.45f).coerceIn(0.35f, 0.85f),
                        uploadStatusMessage = strings.statusUploadingVideo((progress * 100).toInt(), isBuilding = true)
                    )
                }
                if (vidRes.success) {
                    _uiState.value = _uiState.value.copy(videoUploaded = true)
                    updateUploadItem("building_video", UploadItemStatus.DONE)
                } else {
                    val err = vidRes.message.ifBlank { strings.uploadStateFailed }
                    updateUploadItem("building_video", UploadItemStatus.FAILED, err)
                    errors.add("${strings.video}: $err")
                }
            } catch (e: Exception) {
                val err = e.message ?: strings.uploadStateFailed
                updateUploadItem("building_video", UploadItemStatus.FAILED, err)
                errors.add("${strings.video}: $err")
            }
        }

        // 3. Building Lease Contract -> POST /api/properties/{id}/contract
        val activeContract = state.contract
        if (activeContract != null && !_uiState.value.contractUploaded) {
            updateUploadItem("building_contract", UploadItemStatus.UPLOADING)
            _uiState.value = _uiState.value.copy(uploadStatusMessage = strings.statusUploadingContract())
            try {
                val contractBytes = activeContract.readByteArray(context)
                val cRes = roomApi.uploadPropertyContract(propertyId, contractBytes)
                if (cRes.success) {
                    _uiState.value = _uiState.value.copy(contractUploaded = true)
                    updateUploadItem("building_contract", UploadItemStatus.DONE)
                } else {
                    val err = cRes.message.ifBlank { strings.uploadStateFailed }
                    updateUploadItem("building_contract", UploadItemStatus.FAILED, err)
                    errors.add("${strings.contract}: $err")
                }
            } catch (e: Exception) {
                val err = e.message ?: strings.uploadStateFailed
                updateUploadItem("building_contract", UploadItemStatus.FAILED, err)
                errors.add("${strings.contract}: $err")
            }
        }

        // 4. Optional per-unit extra photos
        state.unitImages.forEach { (unitIndex, files) ->
            val targetUnitId = savedUnitIds.getOrNull(unitIndex)
            if (targetUnitId != null && files.isNotEmpty() && unitIndex !in _uiState.value.uploadedUnitImageIndices) {
                val key = "unit_images_$unitIndex"
                val unitLabel = state.generatedUnits.getOrNull(unitIndex)?.unitNumber ?: "#${unitIndex + 1}"
                updateUploadItem(key, UploadItemStatus.UPLOADING)
                _uiState.value = _uiState.value.copy(uploadStatusMessage = strings.statusUploadingUnitPhotos(unitLabel))
                try {
                    val unitBytes = files.map { it.readByteArray(context) }
                    val uRes = roomApi.uploadImages(targetUnitId, unitBytes)
                    if (uRes.success) {
                        _uiState.value = _uiState.value.copy(
                            uploadedUnitImageIndices = _uiState.value.uploadedUnitImageIndices + unitIndex
                        )
                        updateUploadItem(key, UploadItemStatus.DONE)
                    } else {
                        val err = uRes.message.ifBlank { strings.uploadStateFailed }
                        updateUploadItem(key, UploadItemStatus.FAILED, err)
                        errors.add("$unitLabel: $err")
                    }
                } catch (e: Exception) {
                    val err = e.message ?: strings.uploadStateFailed
                    updateUploadItem(key, UploadItemStatus.FAILED, err)
                    errors.add("$unitLabel: $err")
                }
            }
        }

        _uiState.value = _uiState.value.copy(uploadStatusMessage = null)
        return errors
    }

    private suspend fun handleMediaUploads(
        roomId: Long,
        context: PlatformContext,
        strings: RoomifyStrings = EnStrings
    ): List<String> {
        val errors = mutableListOf<String>()

        // Check on server if video / images / contract are already stored (resume support)
        try {
            val serverRoom = roomApi.getRoomById(roomId)
            if (serverRoom != null) {
                if (serverRoom.hasVideo && !serverRoom.videoUrl.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(
                        videoUploaded = true,
                        existingVideo = serverRoom.videoUrl
                    )
                }
                if (serverRoom.images.isNotEmpty() && _uiState.value.imagesUploaded) {
                    _uiState.value = _uiState.value.copy(
                        existingImages = serverRoom.images
                    )
                }
                if (!serverRoom.contractUrl.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(
                        contractUploaded = true,
                        existingContract = serverRoom.contractUrl
                    )
                }
            }
        } catch (e: Exception) {
            println("PostRoomViewModel: Could not check existing room media status: ${e.message}")
        }

        val currentState = _uiState.value
        val plan = mutableListOf<UploadProgressItem>()
        if (currentState.images.isNotEmpty()) {
            plan.add(
                UploadProgressItem(
                    key = "room_images",
                    label = "${strings.photosCountLabel} (${currentState.images.size})",
                    status = if (currentState.imagesUploaded) UploadItemStatus.DONE else UploadItemStatus.PENDING
                )
            )
        }
        if (currentState.video != null) {
            plan.add(
                UploadProgressItem(
                    key = "room_video",
                    label = strings.video,
                    status = if (currentState.videoUploaded) UploadItemStatus.DONE else UploadItemStatus.PENDING
                )
            )
        }
        if (currentState.contract != null) {
            plan.add(
                UploadProgressItem(
                    key = "room_contract",
                    label = strings.contract,
                    status = if (currentState.contractUploaded) UploadItemStatus.DONE else UploadItemStatus.PENDING
                )
            )
        }
        _uiState.value = _uiState.value.copy(uploadItems = plan)

        // 1. Upload Images (if not already uploaded)
        if (currentState.images.isNotEmpty() && !currentState.imagesUploaded) {
            updateUploadItem("room_images", UploadItemStatus.UPLOADING)
            _uiState.value = _uiState.value.copy(uploadStatusMessage = strings.statusUploadingPhotos(currentState.images.size, isBuilding = false))
            try {
                val imageBytes = currentState.images.map { it.readByteArray(context) }
                val result = roomApi.uploadImages(roomId, imageBytes)
                if (result.success) {
                    _uiState.value = _uiState.value.copy(imagesUploaded = true)
                    updateUploadItem("room_images", UploadItemStatus.DONE)
                } else {
                    val err = result.message.ifBlank { strings.uploadStateFailed }
                    updateUploadItem("room_images", UploadItemStatus.FAILED, err)
                    errors.add("${strings.photosCountLabel}: $err")
                }
            } catch (e: Exception) {
                val err = e.message ?: strings.uploadStateFailed
                updateUploadItem("room_images", UploadItemStatus.FAILED, err)
                errors.add("${strings.photosCountLabel}: $err")
            }
        }

        // 2. Upload Video (if selected and not already uploaded/saved)
        val activeStateAfterImages = _uiState.value
        if (currentState.video != null && !activeStateAfterImages.videoUploaded && activeStateAfterImages.existingVideo.isNullOrBlank()) {
            updateUploadItem("room_video", UploadItemStatus.UPLOADING)
            _uiState.value = _uiState.value.copy(uploadStatusMessage = strings.statusUploadingVideo(0, isBuilding = false))
            try {
                val videoBytes = currentState.video.readByteArray(context)
                val result = roomApi.uploadVideo(roomId, videoBytes) { progress ->
                    val percentage = (progress * 100).toInt()
                    _uiState.value = _uiState.value.copy(
                        uploadProgress = (0.4f + progress * 0.45f).coerceIn(0.4f, 0.85f),
                        uploadStatusMessage = strings.statusUploadingVideo(percentage, isBuilding = false)
                    )
                }
                if (result.success) {
                    _uiState.value = _uiState.value.copy(videoUploaded = true)
                    updateUploadItem("room_video", UploadItemStatus.DONE)
                } else {
                    val err = result.message.ifBlank { strings.uploadStateFailed }
                    updateUploadItem("room_video", UploadItemStatus.FAILED, err)
                    errors.add("${strings.video}: $err")
                }
            } catch (e: Exception) {
                val err = e.message ?: strings.uploadStateFailed
                updateUploadItem("room_video", UploadItemStatus.FAILED, err)
                errors.add("${strings.video}: $err")
            }
        }

        // 3. Upload Contract (if selected and not already uploaded)
        val activeStateAfterVideo = _uiState.value
        if (currentState.contract != null && !activeStateAfterVideo.contractUploaded) {
            updateUploadItem("room_contract", UploadItemStatus.UPLOADING)
            _uiState.value = _uiState.value.copy(uploadStatusMessage = strings.statusUploadingContract())
            try {
                val contractBytes = currentState.contract.readByteArray(context)
                val result = roomApi.uploadContract(roomId, contractBytes)
                if (result.success) {
                    _uiState.value = _uiState.value.copy(contractUploaded = true)
                    updateUploadItem("room_contract", UploadItemStatus.DONE)
                } else {
                    val err = result.message.ifBlank { strings.uploadStateFailed }
                    updateUploadItem("room_contract", UploadItemStatus.FAILED, err)
                    errors.add("${strings.contract}: $err")
                }
            } catch (e: Exception) {
                val err = e.message ?: strings.uploadStateFailed
                updateUploadItem("room_contract", UploadItemStatus.FAILED, err)
                errors.add("${strings.contract}: $err")
            }
        }

        _uiState.value = _uiState.value.copy(uploadStatusMessage = null)
        return errors
    }
}
