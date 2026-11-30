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

class PostRoomViewModel(
    private val roomApi: RoomApi,
    private val authManager: AuthManager,
    private val scope: CoroutineScope
) {
    private val _uiState = MutableStateFlow(PropertyFormState())
    val uiState: StateFlow<PropertyFormState> = _uiState.asStateFlow()

    init {
        // Pre-fill user details if logged in
        val state = authManager.authState.value
        if (state is AuthState.Authenticated) {
            _uiState.value = _uiState.value.copy(
                ownerName = state.user.name,
                contactPhone = state.user.phone ?: "",
                contactEmail = state.user.email ?: ""
            )
        }
    }

    // =========================================================================
    // WIZARD STEP NAVIGATION & VALIDATION (4 STEPS)
    // =========================================================================

    fun onStepChange(step: Int) {
        val current = _uiState.value.currentStep
        if (step > current) {
            if (current >= 1 && !validateStep1()) {
                _uiState.value = _uiState.value.copy(currentStep = 1, showValidationErrors = true)
                return
            }
            if (step > 2 && current >= 2 && !validateStep2()) {
                _uiState.value = _uiState.value.copy(currentStep = 2, showValidationErrors = true)
                return
            }
            if (step > 3 && current >= 3 && !validateStep3()) {
                _uiState.value = _uiState.value.copy(currentStep = 3, showValidationErrors = true)
                return
            }
        }
        _uiState.value = _uiState.value.copy(currentStep = step, showValidationErrors = false)
    }

    fun goToNextStep() {
        val current = _uiState.value.currentStep
        if (current < 4) onStepChange(current + 1)
    }

    fun goToPreviousStep() {
        val current = _uiState.value.currentStep
        if (current > 1) onStepChange(current - 1)
    }

    fun validateStep1(): Boolean {
        val state = _uiState.value
        val errors = mutableMapOf<String, String>()

        if (state.postMode == org.com.ui.PostMode.SINGLE) {
            if (state.category.isBlank()) {
                errors["category"] = "Tafadhali chagua aina ya nyumba (Please select a property category)."
            }

            val priceVal = state.price.trim().replace(",", "").toDoubleOrNull()
            if (priceVal == null || priceVal <= 0) {
                errors["price"] = "Weka kodi sahihi ya mwezi (Monthly rent must be greater than 0)."
            }
        } else {
            // Building Mode Validation
            if (state.selectedBuildingCategories.isEmpty()) {
                errors["buildingCategories"] = "Tafadhali chagua angalau aina moja ya vyumba kwenye jengo."
            } else {
                state.selectedBuildingCategories.forEach { cat ->
                    val config = state.buildingCategoryConfigs[cat]
                    if (config == null || config.unitCount <= 0) {
                        errors["buildingCategory_$cat"] = "Weka idadi sahihi ya vyumba vya $cat."
                    }
                    if (config == null || config.monthlyRent <= 0) {
                        errors["buildingCategory_${cat}_rent"] = "Weka kodi sahihi ya $cat."
                    }
                }
            }
        }

        if (state.advanceMonths !in listOf(1, 3, 6, 12) && (!state.isCustomAdvance || (state.customAdvanceMonths.toIntOrNull() ?: 0) <= 0)) {
            errors["advanceMonths"] = "Chagua muda sahihi wa advance (1, 3, 6, 12 au custom miezi)."
        }

        if (state.hasViewingFee == true) {
            val feeVal = state.viewingFee.trim().replace(",", "").toDoubleOrNull()
            if (feeVal == null || feeVal <= 0) {
                errors["viewingFee"] = "Weka kiasi cha ada ya kuona nyumba (Viewing fee must be > 0)."
            }
        }

        if (!state.ownerAuthorized) {
            errors["ownerAuthorized"] = "Lazima uthibitishe kuwa una idhini ya kutangaza mali hii."
        }

        _uiState.value = _uiState.value.copy(step1Errors = errors)
        if (errors.isEmpty() && state.postMode == org.com.ui.PostMode.BUILDING) {
            reconcileBuildingUnits()
        }
        return errors.isEmpty()
    }

    fun validateStep2(): Boolean {
        val state = _uiState.value
        val errors = mutableMapOf<String, String>()

        if (state.region.isBlank()) {
            errors["region"] = "Mkoa unahitajika (Region is required)."
        }

        if (state.district.isBlank()) {
            errors["district"] = "Wilaya inahitajika (District is required)."
        }

        if (state.mtaa.trim().isBlank()) {
            errors["mtaa"] = "Mtaa unahitajika (Mtaa / Neighborhood is required)."
        }

        val distance = state.distanceFromRoad.trim().toDoubleOrNull()
        if (distance == null || distance < 0) {
            errors["distanceFromRoad"] = "Weka umbali sahihi kutoka barabara kuu (mita 0 au zaidi)."
        }

        _uiState.value = _uiState.value.copy(step1Errors = state.step1Errors + errors)
        return errors.isEmpty()
    }

    fun validateStep3(): Boolean {
        val state = _uiState.value
        val errors = mutableMapOf<String, String>()

        if (state.postMode == org.com.ui.PostMode.BUILDING) {
            if (state.generatedUnits.isEmpty()) {
                errors["generatedUnits"] = "Tafadhali tengeneza vyumba angalau moja vya jengo (Please generate at least one building unit)."
            }
        } else {
            when (state.category) {
                "Single Room" -> {
                    if (state.singleRoomSharedToiletRatio.isNullOrBlank()) {
                        errors["singleRoomSharedToiletRatio"] = "Chagua uwiano wa choo cha pamoja."
                    }
                    if (state.singleRoomElectricity.isNullOrBlank()) {
                        errors["singleRoomElectricity"] = "Chagua mpangilio wa umeme (Shared LUKU au Sub-meter)."
                    }
                    if (state.singleRoomWaterSource.isNullOrBlank()) {
                        errors["singleRoomWaterSource"] = "Chagua chanzo cha maji."
                    }
                    if (state.singleRoomGateCurfew.isNullOrBlank()) {
                        errors["singleRoomGateCurfew"] = "Chagua muda wa kufunga geti."
                    }
                    if (state.singleRoomLandlordOnPremises == null) {
                        errors["singleRoomLandlordOnPremises"] = "Chagua kama mwenye nyumba anaishi hapa au la."
                    }
                }

                "Self-Contained" -> {
                    if (state.selfContainedIndependentLuku == null) {
                        errors["selfContainedIndependentLuku"] = "Chagua hali ya LUKU ya kujitegemea."
                    }
                    if (state.selfContainedTilesAndGypsum == null) {
                        errors["selfContainedTilesAndGypsum"] = "Chagua uwepo wa tiles na gypsum."
                    }
                    if (state.selfContainedWardrobe == null) {
                        errors["selfContainedWardrobe"] = "Chagua uwepo wa kabati la nguo (wardrobe)."
                    }
                    if (state.selfContainedWaterBackup == null) {
                        errors["selfContainedWaterBackup"] = "Chagua uwepo wa akiba ya maji (water backup)."
                    }
                    if (state.selfContainedIsFenced == null) {
                        errors["selfContainedIsFenced"] = "Chagua kama nyumba ina fensi/uzio."
                    }
                    if (state.selfContainedParking == null) {
                        errors["selfContainedParking"] = "Chagua uwepo wa eneo la maegesho (parking)."
                    }
                }

                "Room & Sitting Room" -> {
                    if (state.roomSittingIndependentLuku == null) {
                        errors["roomSittingIndependentLuku"] = "Chagua hali ya LUKU ya kujitegemea."
                    }
                    if (state.roomSittingSeparateKitchen == null) {
                        errors["roomSittingSeparateKitchen"] = "Chagua kama kuna jiko lililojitegemea."
                    }
                    val toilets = state.roomSittingToiletsCount.toIntOrNull()
                    if (toilets == null || toilets < 1) {
                        errors["roomSittingToiletsCount"] = "Idadi ya vyoo lazima iwe angalau 1."
                    }
                    if (state.roomSittingIsFenced == null) {
                        errors["roomSittingIsFenced"] = "Chagua kama nyumba ina fensi/uzio."
                    }
                    if (state.roomSittingParking == null) {
                        errors["roomSittingParking"] = "Chagua uwepo wa eneo la maegesho (parking)."
                    }
                }

                "Apartment" -> {
                    val beds = state.apartmentBedrooms.toIntOrNull()
                    if (beds == null || beds < 1) {
                        errors["apartmentBedrooms"] = "Idadi ya vyumba vya kulala lazima iwe angalau 1."
                    }
                    val baths = state.apartmentBathrooms.toIntOrNull()
                    if (baths == null || baths < 1) {
                        errors["apartmentBathrooms"] = "Idadi ya bafu lazima iwe angalau 1."
                    }
                    if (state.apartmentFurnishing.isNullOrBlank()) {
                        errors["apartmentFurnishing"] = "Chagua hali ya samani (Furnished status)."
                    }
                    if (state.apartmentServiceCharges == null) {
                        errors["apartmentServiceCharges"] = "Chagua kama gharama za uendeshaji zimejumuishwa."
                    }
                    if (state.apartmentGenerator == null) {
                        errors["apartmentGenerator"] = "Chagua uwepo wa jenereta ya dharura."
                    }
                    if (state.apartmentSecurity == null) {
                        errors["apartmentSecurity"] = "Chagua uwepo wa ulinzi (security)."
                    }
                    if (state.apartmentAirConditioning == null) {
                        errors["apartmentAirConditioning"] = "Chagua uwepo wa viyoyozi (air-conditioning)."
                    }
                }

                "House" -> {
                    val beds = state.houseBedrooms.toIntOrNull()
                    if (beds == null || beds < 1) {
                        errors["houseBedrooms"] = "Idadi ya vyumba vya kulala lazima iwe angalau 1."
                    }
                    val master = state.houseMasterBedrooms.toIntOrNull()
                    if (master == null || master < 0) {
                        errors["houseMasterBedrooms"] = "Vyumba vya master haviwezi kuwa hasi."
                    } else if (beds != null && master > beds) {
                        errors["houseMasterBedrooms"] = "Vyumba vya master haviwezi kuzidi jumla ya vyumba vya kulala."
                    }
                    if (state.houseIsStandalone == null) {
                        errors["houseIsStandalone"] = "Chagua kama nyumba inajitegemea uani (standalone)."
                    }
                    if (state.houseServantQuarter == null) {
                        errors["houseServantQuarter"] = "Chagua uwepo wa chumba cha mtumishi (servant quarter)."
                    }
                    val parking = state.houseParkingCapacity.toIntOrNull()
                    if (parking == null || parking < 0) {
                        errors["houseParkingCapacity"] = "Uwezo wa magari hauwezi kuwa hasi."
                    }
                    if (state.houseIndependentLuku == null) {
                        errors["houseIndependentLuku"] = "Chagua hali ya LUKU ya kujitegemea."
                    }
                }

                "Office / Frame" -> {
                    if (state.officeSpaceType.isNullOrBlank()) {
                        errors["officeSpaceType"] = "Chagua aina ya nafasi (Frame, Office, Godown)."
                    }
                    if (state.officeElectricityPhase.isNullOrBlank()) {
                        errors["officeElectricityPhase"] = "Chagua awamu ya umeme (Single Phase au Three Phase)."
                    }
                    if (state.officeFacesMainRoad == null) {
                        errors["officeFacesMainRoad"] = "Chagua kama inaangalia barabara kuu."
                    }
                    if (state.officePrivateToilet == null) {
                        errors["officePrivateToilet"] = "Chagua uwepo wa choo binafsi cha ndani."
                    }
                    if (state.officePriceIncludesTax == null) {
                        errors["officePriceIncludesTax"] = "Chagua kama kodi ya serikali imejumuishwa."
                    }
                }
            }
        }

        _uiState.value = _uiState.value.copy(step2Errors = errors)
        return errors.isEmpty()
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
            singleRoomWaterSource = null,
            singleRoomGateCurfew = null,
            singleRoomLandlordOnPremises = null,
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
            apartmentServiceCharges = null,
            apartmentGenerator = null,
            apartmentSecurity = null,
            apartmentAirConditioning = null,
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
        _uiState.value = _uiState.value.copy(
            propertyName = name,
            step1Errors = _uiState.value.step1Errors - "propertyName"
        )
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
        _uiState.value = _uiState.value.copy(
            advanceMonths = months,
            isCustomAdvance = false,
            step1Errors = _uiState.value.step1Errors - "advanceMonths"
        )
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

    fun onSingleRoomWaterSourceChange(source: String) {
        _uiState.value = _uiState.value.copy(
            singleRoomWaterSource = source,
            step2Errors = _uiState.value.step2Errors - "singleRoomWaterSource"
        )
    }

    fun onSingleRoomGateCurfewChange(curfew: String) {
        _uiState.value = _uiState.value.copy(
            singleRoomGateCurfew = curfew,
            step2Errors = _uiState.value.step2Errors - "singleRoomGateCurfew"
        )
    }

    fun onSingleRoomLandlordOnPremisesChange(onPremises: Boolean) {
        _uiState.value = _uiState.value.copy(
            singleRoomLandlordOnPremises = onPremises,
            step2Errors = _uiState.value.step2Errors - "singleRoomLandlordOnPremises"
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

    fun onApartmentServiceChargesChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            apartmentServiceCharges = value,
            step2Errors = _uiState.value.step2Errors - "apartmentServiceCharges"
        )
    }

    fun onApartmentGeneratorChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            apartmentGenerator = value,
            step2Errors = _uiState.value.step2Errors - "apartmentGenerator"
        )
    }

    fun onApartmentSecurityChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            apartmentSecurity = value,
            step2Errors = _uiState.value.step2Errors - "apartmentSecurity"
        )
    }

    fun onApartmentAirConditioningChange(value: Boolean) {
        _uiState.value = _uiState.value.copy(
            apartmentAirConditioning = value,
            step2Errors = _uiState.value.step2Errors - "apartmentAirConditioning"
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
                state.singleRoomSharedToiletRatio?.let { map["sharedToiletRatio"] = JsonPrimitive(it) }
                state.singleRoomElectricity?.let { map["electricityArrangement"] = JsonPrimitive(it) }
                state.singleRoomWaterSource?.let { map["waterSource"] = JsonPrimitive(it) }
                state.singleRoomGateCurfew?.let { map["gateCurfew"] = JsonPrimitive(it) }
                state.singleRoomLandlordOnPremises?.let { map["landlordOnPremises"] = JsonPrimitive(it) }
            }

            "Self-Contained" -> {
                state.selfContainedIndependentLuku?.let { map["independentLuku"] = JsonPrimitive(it) }
                state.selfContainedTilesAndGypsum?.let { map["tilesAndGypsum"] = JsonPrimitive(it) }
                state.selfContainedWardrobe?.let { map["wardrobe"] = JsonPrimitive(it) }
                state.selfContainedWaterBackup?.let { map["waterBackup"] = JsonPrimitive(it) }
                state.selfContainedIsFenced?.let { map["isFenced"] = JsonPrimitive(it) }
                state.selfContainedParking?.let { map["parkingAvailable"] = JsonPrimitive(it) }
            }

            "Room & Sitting Room" -> {
                state.roomSittingIndependentLuku?.let { map["independentLuku"] = JsonPrimitive(it) }
                state.roomSittingSeparateKitchen?.let { map["separateKitchen"] = JsonPrimitive(it) }
                val toilets = state.roomSittingToiletsCount.toIntOrNull() ?: 1
                map["toiletsCount"] = JsonPrimitive(toilets)
                state.roomSittingIsFenced?.let { map["isFenced"] = JsonPrimitive(it) }
                state.roomSittingParking?.let { map["parkingAvailable"] = JsonPrimitive(it) }
            }

            "Apartment" -> {
                val beds = state.apartmentBedrooms.toIntOrNull() ?: 1
                val baths = state.apartmentBathrooms.toIntOrNull() ?: 1
                map["bedroomsCount"] = JsonPrimitive(beds)
                map["bathroomsCount"] = JsonPrimitive(baths)
                state.apartmentFurnishing?.let { map["furnishingStatus"] = JsonPrimitive(it) }
                state.apartmentServiceCharges?.let { map["serviceChargesIncluded"] = JsonPrimitive(it) }
                state.apartmentGenerator?.let { map["generator"] = JsonPrimitive(it) }
                state.apartmentSecurity?.let { map["security"] = JsonPrimitive(it) }
                state.apartmentAirConditioning?.let { map["airConditioning"] = JsonPrimitive(it) }
            }

            "House" -> {
                val beds = state.houseBedrooms.toIntOrNull() ?: 1
                val master = state.houseMasterBedrooms.toIntOrNull() ?: 1
                val parking = state.houseParkingCapacity.toIntOrNull() ?: 0
                map["bedroomsCount"] = JsonPrimitive(beds)
                map["masterBedroomsCount"] = JsonPrimitive(master)
                state.houseIsStandalone?.let { map["isStandalone"] = JsonPrimitive(it) }
                state.houseServantQuarter?.let { map["servantQuarter"] = JsonPrimitive(it) }
                map["parkingCapacity"] = JsonPrimitive(parking)
                state.houseIndependentLuku?.let { map["independentLuku"] = JsonPrimitive(it) }
            }

            "Office / Frame" -> {
                state.officeSpaceType?.let { map["spaceType"] = JsonPrimitive(it) }
                state.officeElectricityPhase?.let { map["electricityPhase"] = JsonPrimitive(it) }
                state.officeFacesMainRoad?.let { map["facesMainRoad"] = JsonPrimitive(it) }
                state.officePrivateToilet?.let { map["privateToilet"] = JsonPrimitive(it) }
                state.officePriceIncludesTax?.let { map["priceIncludesTax"] = JsonPrimitive(it) }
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
            singleRoomWaterSource = constraints["waterSource"]?.toString()?.replace("\"", ""),
            singleRoomGateCurfew = constraints["gateCurfew"]?.toString()?.replace("\"", ""),
            singleRoomLandlordOnPremises = constraints["landlordOnPremises"]?.toString()?.toBooleanStrictOrNull(),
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
            apartmentServiceCharges = constraints["serviceChargesIncluded"]?.toString()?.toBooleanStrictOrNull(),
            apartmentGenerator = constraints["generator"]?.toString()?.toBooleanStrictOrNull(),
            apartmentSecurity = constraints["security"]?.toString()?.toBooleanStrictOrNull(),
            apartmentAirConditioning = constraints["airConditioning"]?.toString()?.toBooleanStrictOrNull(),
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
        _uiState.value = _uiState.value.copy(postMode = mode)
        if (mode == org.com.ui.PostMode.BUILDING) {
            if (_uiState.value.selectedBuildingCategories.isEmpty()) {
                val initialCat = _uiState.value.category.ifBlank { "Single Room" }
                val initialPrice = _uiState.value.price.toDoubleOrNull() ?: 180000.0
                _uiState.value = _uiState.value.copy(
                    selectedBuildingCategories = setOf(initialCat),
                    buildingCategoryConfigs = mapOf(initialCat to org.com.ui.BuildingCategoryConfig(category = initialCat, unitCount = 1, monthlyRent = initialPrice))
                )
            }
            reconcileBuildingUnits()
        }
    }

    fun toggleBuildingCategory(categoryName: String) {
        val currentSelected = _uiState.value.selectedBuildingCategories
        val currentConfigs = _uiState.value.buildingCategoryConfigs.toMutableMap()

        val updatedSelected = if (categoryName in currentSelected) {
            currentSelected - categoryName
        } else {
            if (!currentConfigs.containsKey(categoryName)) {
                val fallbackRent = _uiState.value.price.toDoubleOrNull() ?: 180000.0
                currentConfigs[categoryName] = org.com.ui.BuildingCategoryConfig(
                    category = categoryName,
                    unitCount = 1,
                    monthlyRent = fallbackRent
                )
            }
            currentSelected + categoryName
        }

        _uiState.value = _uiState.value.copy(
            selectedBuildingCategories = updatedSelected,
            buildingCategoryConfigs = currentConfigs,
            step1Errors = _uiState.value.step1Errors - "buildingCategories"
        )
        reconcileBuildingUnits()
    }

    fun updateBuildingCategoryConfig(categoryName: String, unitCount: Int? = null, monthlyRent: Double? = null) {
        val currentConfigs = _uiState.value.buildingCategoryConfigs.toMutableMap()
        val existing = currentConfigs[categoryName] ?: org.com.ui.BuildingCategoryConfig(category = categoryName)
        val updated = existing.copy(
            unitCount = (unitCount ?: existing.unitCount).coerceAtLeast(1),
            monthlyRent = (monthlyRent ?: existing.monthlyRent).coerceAtLeast(0.0)
        )
        currentConfigs[categoryName] = updated

        _uiState.value = _uiState.value.copy(
            buildingCategoryConfigs = currentConfigs,
            step1Errors = _uiState.value.step1Errors - listOf("buildingCategories", "buildingCategory_$categoryName", "buildingCategory_${categoryName}_rent")
        )
        reconcileBuildingUnits()
    }

    fun removeBuildingCategory(categoryName: String) {
        val currentSelected = _uiState.value.selectedBuildingCategories
        _uiState.value = _uiState.value.copy(
            selectedBuildingCategories = currentSelected - categoryName
        )
        reconcileBuildingUnits()
    }

    fun reconcileBuildingUnits() {
        if (_uiState.value.postMode != org.com.ui.PostMode.BUILDING) return
        val selectedCats = _uiState.value.selectedBuildingCategories
        val configs = _uiState.value.buildingCategoryConfigs
        val currentUnits = _uiState.value.generatedUnits.toMutableList()

        val newUnitsList = mutableListOf<Room>()
        val titlePrefix = _uiState.value.propertyName.ifBlank { _uiState.value.title.ifBlank { "Building Unit" } }

        var unitCounter = 101
        selectedCats.forEach { cat ->
            val config = configs[cat] ?: org.com.ui.BuildingCategoryConfig(category = cat)
            val catUnits = currentUnits.filter { it.category == cat || it.propertyType == cat }
            val countNeeded = config.unitCount

            for (i in 0 until countNeeded) {
                val existingUnit = catUnits.getOrNull(i)
                if (existingUnit != null) {
                    newUnitsList.add(existingUnit.copy(
                        price = config.monthlyRent,
                        category = cat,
                        propertyType = cat
                    ))
                } else {
                    newUnitsList.add(
                        Room(
                            title = "$titlePrefix - $unitCounter ($cat)",
                            unitNumber = "$unitCounter",
                            category = cat,
                            propertyType = cat,
                            price = config.monthlyRent,
                            rentAdvanceMonths = _uiState.value.advanceMonths,
                            status = "AVAILABLE",
                            isAvailable = true
                        )
                    )
                }
                unitCounter++
            }
        }

        _uiState.value = _uiState.value.copy(generatedUnits = newUnitsList)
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

    fun onLocationSelected(result: AddressResult) {
        val lat = result.latitude
        val lng = result.longitude
        val latStr = lat.toString()
        val lngStr = lng.toString()

        val nearest = PlaceSuggestionEngine.findNearestPlace(lat, lng)
        val resolvedName = PlaceSuggestionEngine.resolvePlaceName(result.formattedAddress.ifBlank { result.address }, lat, lng)

        val newRegion = nearest?.city?.ifBlank { _uiState.value.region } ?: _uiState.value.region
        val newDistrict = nearest?.district?.ifBlank { _uiState.value.district } ?: _uiState.value.district
        val newMtaa = nearest?.name?.ifBlank { _uiState.value.mtaa } ?: _uiState.value.mtaa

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
            step1Errors = _uiState.value.step1Errors - listOf("region", "district", "mtaa")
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
        _uiState.value = _uiState.value.copy(images = files)
    }

    fun onVideoSelected(file: KmpFile) {
        _uiState.value = _uiState.value.copy(video = file, videoSelected = true)
    }

    fun onContractSelected(file: KmpFile) {
        _uiState.value = _uiState.value.copy(contract = file, contractSelected = true)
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
        val n = num.toIntOrNull() ?: 1
        val currentConfigs = _uiState.value.floorConfigs
        val newConfigs = (1..n).map { floorNum ->
            currentConfigs.find { it.floorNumber == floorNum } ?: org.com.ui.FloorConfig(floorNumber = floorNum)
        }
        _uiState.value = _uiState.value.copy(numFloors = num, floorConfigs = newConfigs)
    }

    fun updateFloorConfig(floorNum: Int, update: (org.com.ui.FloorConfig) -> org.com.ui.FloorConfig) {
        val updated = _uiState.value.floorConfigs.map {
            if (it.floorNumber == floorNum) update(it) else it
        }
        _uiState.value = _uiState.value.copy(floorConfigs = updated)
    }

    fun updateRoomTemplate(id: String, update: (org.com.ui.RoomTemplate) -> org.com.ui.RoomTemplate) {
        val updated = _uiState.value.roomTemplates.map {
            if (it.id == id) update(it) else it
        }
        _uiState.value = _uiState.value.copy(roomTemplates = updated)
    }

    fun addRoomTemplate() {
        val id = "tmpl_" + org.com.currentTimeMillis()
        val newList = _uiState.value.roomTemplates + org.com.ui.RoomTemplate(id = id, name = "New Template")
        _uiState.value = _uiState.value.copy(roomTemplates = newList)
    }

    fun generateUnits(floorNum: Int, startNum: Int, count: Int, templateId: String, customPrice: String? = null) {
        val template = _uiState.value.roomTemplates.find { it.id == templateId }
        val fallbackRent = _uiState.value.defaultRent.toDoubleOrNull() ?: 180000.0
        val resolvedPrice = customPrice?.toDoubleOrNull()
            ?: template?.price?.toDoubleOrNull()?.takeIf { it > 0 }
            ?: fallbackRent

        val templateType = template?.type ?: _uiState.value.propertyType
        val newGeneratedUnits = mutableListOf<Room>()

        for (i in 0 until count) {
            val unitNum = startNum + i
            val title = "${_uiState.value.title.ifBlank { _uiState.value.propertyName.ifBlank { "Building Unit" } }} - $unitNum"
            val room = Room(
                title = title,
                price = resolvedPrice,
                category = templateType,
                propertyType = templateType,
                roomsCount = template?.rooms?.toIntOrNull() ?: 1,
                bathroomsCount = template?.baths?.toIntOrNull() ?: 1,
                area = template?.area?.toDoubleOrNull() ?: 0.0,
                amenities = template?.amenities?.toList() ?: emptyList(),
                floorNumber = floorNum,
                unitNumber = unitNum.toString(),
                status = "AVAILABLE",
                isAvailable = true
            )
            newGeneratedUnits.add(room)
        }

        val updatedSelected = _uiState.value.selectedBuildingCategories + templateType
        val updatedConfigs = _uiState.value.buildingCategoryConfigs.toMutableMap()
        updatedConfigs[templateType] = org.com.ui.BuildingCategoryConfig(
            category = templateType,
            unitCount = count,
            monthlyRent = resolvedPrice
        )

        _uiState.value = _uiState.value.copy(
            selectedBuildingCategories = updatedSelected,
            buildingCategoryConfigs = updatedConfigs,
            generatedUnits = newGeneratedUnits
        )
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
        val updated = _uiState.value.generatedUnits.mapIndexed { index, room ->
            if (index in selected) {
                room.copy(
                    price = price?.toDoubleOrNull() ?: room.price,
                    status = status ?: room.status,
                    propertyType = type ?: room.propertyType
                )
            } else room
        }
        _uiState.value = _uiState.value.copy(generatedUnits = updated)
    }

    fun deleteSelectedUnits() {
        val selected = _uiState.value.selectedUnits
        val remaining = _uiState.value.generatedUnits.filterIndexed { index, _ -> index !in selected }
        _uiState.value = _uiState.value.copy(generatedUnits = remaining, selectedUnits = emptySet())
    }

    fun onUnitImagesSelected(index: Int, files: List<KmpFile>) {
        val current = _uiState.value.unitImages.toMutableMap()
        current[index] = files
        _uiState.value = _uiState.value.copy(unitImages = current)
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
        val state = authManager.authState.value
        if (state is AuthState.Authenticated) {
            _uiState.value = _uiState.value.copy(
                ownerName = state.user.name,
                contactPhone = state.user.phone ?: "",
                contactEmail = state.user.email ?: ""
            )
        }
    }

    fun dismissError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    fun deleteRoom(roomId: Long, onSuccess: () -> Unit, onError: (String) -> Unit) {
        scope.launch {
            try {
                val deleted = roomApi.deleteRoom(roomId)
                if (deleted) {
                    onSuccess()
                } else {
                    onError("Failed to delete property")
                }
            } catch (e: Exception) {
                onError(e.message ?: "Failed to delete property")
            }
        }
    }

    fun saveDraft(context: PlatformContext, onSuccess: () -> Unit, onError: (String) -> Unit) {
        if (_uiState.value.isSubmitting) return
        _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)

        scope.launch {
            try {
                val state = _uiState.value
                val resolvedAddress = "${state.mtaa.trim()}, ${state.district.trim()}, ${state.region.trim()}"
                val resolvedTitle = state.title.trim().ifBlank {
                    if (state.postMode == org.com.ui.PostMode.BUILDING && state.propertyName.isNotBlank()) {
                        state.propertyName
                    } else {
                        "${state.category} in ${state.mtaa.trim()}, ${state.district.trim()}"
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
                        region = state.region,
                        district = state.district,
                        mtaa = state.mtaa,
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
                        val mediaErrors = handleMediaUploads(result.id!!, context)
                        if (mediaErrors.isNotEmpty()) {
                            val errorSummary = mediaErrors.joinToString("; ")
                            val fullError = "Draft saved (ID: ${result.id}), but media upload failed: $errorSummary"
                            _uiState.value = _uiState.value.copy(
                                isSubmitting = false,
                                errorMessage = fullError
                            )
                            onError(fullError)
                            return@launch
                        }

                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            successMessage = "Draft saved successfully!"
                        )
                        onSuccess()
                    } else {
                        throw Exception("Failed to save draft.")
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
                        region = state.region,
                        district = state.district,
                        mtaa = state.mtaa,
                        distanceFromRoad = state.distanceFromRoad.trim().toDoubleOrNull() ?: 0.0,
                        rentAdvanceMonths = state.advanceMonths,
                        hasViewingFee = state.hasViewingFee == true,
                        facilitationFee = if (state.hasViewingFee == true) (state.viewingFee.trim().replace(",", "").toDoubleOrNull() ?: 0.0) else 0.0,
                        ownerAuthorized = state.ownerAuthorized,
                        status = "DRAFT",
                        amenities = state.selectedAmenities.toList(),
                        rules = if (state.rules.isNotBlank()) listOf(state.rules) else emptyList(),
                        units = state.generatedUnits.map { u ->
                            u.copy(
                                postedBy = userId,
                                address = resolvedAddress,
                                status = "DRAFT",
                                isAvailable = false
                            )
                        }
                    )
                    val result = RoomifyApi.createProperty(property)
                    if (result.success) {
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            successMessage = "Building draft saved successfully!"
                        )
                        onSuccess()
                    } else {
                        throw Exception(result.message ?: "Failed to save building draft")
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
                    errorMessage = e.message ?: "Error saving draft"
                )
                onError(e.message ?: "Error saving draft")
            }
        }
    }

    // =========================================================================
    // SUBMISSION (INTEGRATED WITH REAL PERSISTENCE)
    // =========================================================================

    fun submit(context: PlatformContext, onSuccess: () -> Unit, onError: (String) -> Unit) {
        // Prevent duplicate submissions
        if (_uiState.value.isSubmitting) return

        // Validate Step 1
        if (!validateStep1()) {
            _uiState.value = _uiState.value.copy(currentStep = 1, showValidationErrors = true)
            onError("Tafadhali jaza sehemu zote za lazima kwenye Hatua ya 1.")
            return
        }

        // Validate Step 2
        if (!validateStep2()) {
            _uiState.value = _uiState.value.copy(currentStep = 2, showValidationErrors = true)
            onError("Tafadhali jaza mahali mali ilipo kwenye Hatua ya 2.")
            return
        }

        // Validate Step 3
        if (!validateStep3()) {
            _uiState.value = _uiState.value.copy(currentStep = 3, showValidationErrors = true)
            onError("Tafadhali jaza sifa zote za lazima za nyumba kwenye Hatua ya 3.")
            return
        }

        val auth = authManager.authState.value
        if (auth !is AuthState.Authenticated) {
            onError("Lazima uwe umeingia kwenye akaunti (logged in) ili kuchapisha tangazo.")
            return
        }

        _uiState.value = _uiState.value.copy(isSubmitting = true, errorMessage = null)

        scope.launch {
            try {
                val state = _uiState.value
                val resolvedAddress = "${state.mtaa.trim()}, ${state.district.trim()}, ${state.region.trim()}"
                val resolvedTitle = state.title.trim().ifBlank {
                    "${state.category} in ${state.mtaa.trim()}, ${state.district.trim()}"
                }
                val constraintsMap = buildConstraintsMap()

                // Derive rooms and bathrooms counts from constraints
                val derivedRoomsCount = when (state.category) {
                    "Single Room", "Self-Contained" -> 1
                    "Room & Sitting Room" -> 2
                    "Apartment" -> state.apartmentBedrooms.toIntOrNull() ?: 1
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
                    val room = Room(
                        id = state.roomId,
                        title = resolvedTitle,
                        description = state.description,
                        category = state.category,
                        propertyType = state.category,
                        price = state.price.trim().replace(",", "").toDoubleOrNull() ?: 0.0,
                        region = state.region,
                        district = state.district,
                        mtaa = state.mtaa,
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
                        contactPhone = state.contactPhone.ifBlank { auth.user.phone?.takeIf { it.isNotBlank() } ?: "0700000000" },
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
                        status = "AVAILABLE",
                        isAvailable = true
                    )

                    val result = if (state.isEditing && state.roomId != null) {
                        roomApi.updateRoom(state.roomId, room)
                    } else {
                        roomApi.createRoom(room)
                    }

                    if (result != null && result.id != null) {
                        _uiState.value = _uiState.value.copy(roomId = result.id, isEditing = true)
                        val mediaErrors = handleMediaUploads(result.id!!, context)
                        if (mediaErrors.isNotEmpty()) {
                            val errorSummary = mediaErrors.joinToString("; ")
                            val fullError = "Mali imehifadhiwa (ID: ${result.id}), lakini picha/video zimeshindwa kupakiwa: $errorSummary"
                            _uiState.value = _uiState.value.copy(
                                isSubmitting = false,
                                errorMessage = fullError
                            )
                            onError(fullError)
                            return@launch
                        }

                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            successMessage = "Tangazo limechapishwa kikamilifu! (Property published successfully!)"
                        )
                        onSuccess()
                    } else {
                        throw Exception("Kushindwa kuchapisha tangazo: Server haikurudisha mali iliyohifadhiwa.")
                    }
                } else {
                    // Building mode (bulky multi-room property)
                    val resolvedLat = state.latitude.toDoubleOrNull() ?: -6.7924
                    val resolvedLng = state.longitude.toDoubleOrNull() ?: 39.2083
                    val resolvedOwnerName = state.ownerName.ifBlank { auth.user.name }
                    val resolvedPhone = state.contactPhone.ifBlank { auth.user.phone?.takeIf { it.isNotBlank() } ?: "0700000000" }
                    val resolvedEmail = state.contactEmail.ifBlank { auth.user.email ?: "" }
                    val resolvedFee = if (state.hasViewingFee == true) {
                        state.viewingFee.trim().replace(",", "").toDoubleOrNull() ?: 0.0
                    } else 0.0
                    val resolvedDistance = state.distanceFromRoad.trim().toDoubleOrNull() ?: 0.0
                    val buildingAmenities = state.selectedAmenities.toList()
                    val buildingRules = if (state.rules.isNotBlank()) listOf(state.rules) else emptyList()

                    val property = Property(
                        title = resolvedTitle,
                        description = state.description,
                        address = resolvedAddress,
                        latitude = resolvedLat,
                        longitude = resolvedLng,
                        ownerId = auth.user.id,
                        ownerName = resolvedOwnerName,
                        contactPhone = resolvedPhone,
                        contactEmail = resolvedEmail,
                        propertyType = "BUILDING",
                        hasVideo = state.videoSelected,
                        hasContract = state.contractSelected,
                        units = state.generatedUnits.map { u ->
                            val unitCategory = u.category?.takeIf { it.isNotBlank() }
                                ?: u.propertyType?.takeIf { it.isNotBlank() }
                                ?: state.category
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
                                region = state.region,
                                district = state.district,
                                mtaa = state.mtaa,
                                rentAdvanceMonths = state.advanceMonths,
                                hasViewingFee = state.hasViewingFee == true,
                                facilitationFee = resolvedFee,
                                ownerAuthorized = state.ownerAuthorized,
                                amenities = if (u.amenities.isNotEmpty()) u.amenities else buildingAmenities,
                                rules = if (u.rules.isNotEmpty()) u.rules else buildingRules,
                                constraints = constraintsMap,
                                isAvailable = u.status.equals("AVAILABLE", ignoreCase = true)
                            )
                        }
                    )

                    val result = RoomifyApi.createProperty(property)
                    if (result.success && result.data != null && result.data.id != null) {
                        val savedProperty = result.data!!
                        val savedUnits = savedProperty.units
                        val mediaErrors = mutableListOf<String>()

                        val firstUnitId = savedUnits.firstOrNull { it.id != null }?.id
                        if (firstUnitId != null) {
                            if (state.images.isNotEmpty()) {
                                try {
                                    val sharedBytes = state.images.map { it.readByteArray(context) }
                                    val imgRes = roomApi.uploadImages(firstUnitId, sharedBytes)
                                    if (!imgRes.success) {
                                        mediaErrors.add("Picha za jengo (Building images): ${imgRes.message}")
                                    }
                                } catch (e: Exception) {
                                    mediaErrors.add("Picha za jengo: ${e.message}")
                                }
                            }
                            state.video?.let {
                                try {
                                    _uiState.value = _uiState.value.copy(
                                        uploadProgress = 0f,
                                        uploadStatusMessage = "Inapakia video ya jengo... 0%"
                                    )
                                    val vidRes = roomApi.uploadVideo(firstUnitId, it.readByteArray(context)) { progress ->
                                        _uiState.value = _uiState.value.copy(
                                            uploadProgress = progress,
                                            uploadStatusMessage = "Inapakia video ya jengo... ${(progress * 100).toInt()}%"
                                        )
                                    }
                                    if (!vidRes.success) {
                                        mediaErrors.add("Video ya jengo: ${vidRes.message}")
                                    } else {
                                        _uiState.value = _uiState.value.copy(videoUploaded = true)
                                    }
                                } catch (e: Exception) {
                                    mediaErrors.add("Video ya jengo: ${e.message}")
                                }
                            }
                            if (savedProperty.id != null && (state.images.isNotEmpty() || state.video != null)) {
                                try {
                                    val syncRes = RoomifyApi.syncSharedPropertyMedia(savedProperty.id, firstUnitId)
                                    if (!syncRes.success) {
                                        mediaErrors.add("Media sync: ${syncRes.message}")
                                    }
                                } catch (e: Exception) {
                                    mediaErrors.add("Media sync: ${e.message}")
                                }
                            }
                        }

                        // Upload any unit-specific images selected for individual rooms
                        state.unitImages.forEach { (unitIndex, files) ->
                            val targetUnitId = savedUnits.getOrNull(unitIndex)?.id
                            if (targetUnitId != null && files.isNotEmpty()) {
                                try {
                                    val unitBytes = files.map { it.readByteArray(context) }
                                    val uRes = roomApi.uploadImages(targetUnitId, unitBytes)
                                    if (!uRes.success) {
                                        mediaErrors.add("Picha za chumba ${unitIndex + 1}: ${uRes.message}")
                                    }
                                } catch (e: Exception) {
                                    mediaErrors.add("Picha za chumba ${unitIndex + 1}: ${e.message}")
                                }
                            }
                        }

                        if (mediaErrors.isNotEmpty()) {
                            val errorSummary = mediaErrors.joinToString("; ")
                            val fullError = "Jengo limehifadhiwa, lakini vyombo vya habari (media) vimeshindwa kupakiwa: $errorSummary"
                            _uiState.value = _uiState.value.copy(
                                isSubmitting = false,
                                uploadStatusMessage = null,
                                errorMessage = fullError
                            )
                            onError(fullError)
                            return@launch
                        }

                        val unitCount = savedUnits.size
                        _uiState.value = _uiState.value.copy(
                            isSubmitting = false,
                            uploadStatusMessage = null,
                            successMessage = "$unitCount rooms published in ${resolvedTitle}!"
                        )
                        onSuccess()
                    } else {
                        val errorMsg = result.message.ifBlank { "Kushindwa kuchapisha jengo." }
                        throw Exception(errorMsg)
                    }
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
                    errorMessage = e.message ?: "An unexpected error occurred"
                )
                onError(e.message ?: "An unexpected error occurred")
            }
        }
    }

    private suspend fun handleMediaUploads(roomId: Long, context: PlatformContext): List<String> {
        val errors = mutableListOf<String>()

        // Check on server if video / images / contract are already stored
        try {
            val serverRoom = roomApi.getRoomById(roomId)
            if (serverRoom != null) {
                if (serverRoom.hasVideo && !serverRoom.videoUrl.isNullOrBlank()) {
                    _uiState.value = _uiState.value.copy(
                        videoUploaded = true,
                        existingVideo = serverRoom.videoUrl
                    )
                }
                if (serverRoom.images.isNotEmpty()) {
                    _uiState.value = _uiState.value.copy(
                        imagesUploaded = true,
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

        // 1. Upload Images (if not already uploaded)
        if (currentState.images.isNotEmpty() && !currentState.imagesUploaded) {
            try {
                _uiState.value = _uiState.value.copy(
                    uploadProgress = 0.1f,
                    uploadStatusMessage = "Inapakia picha... (Uploading images...)"
                )
                val imageBytes = currentState.images.map { it.readByteArray(context) }
                val result = roomApi.uploadImages(roomId, imageBytes)
                if (result.success) {
                    _uiState.value = _uiState.value.copy(imagesUploaded = true)
                } else {
                    errors.add("Picha (Images): ${result.message.ifBlank { "Upload failed" }}")
                }
            } catch (e: Exception) {
                errors.add("Picha (Images): ${e.message ?: "Failed to read image files"}")
            }
        }

        // 2. Upload Video (if selected and not already uploaded/saved)
        val activeStateAfterImages = _uiState.value
        if (currentState.video != null && !activeStateAfterImages.videoUploaded && activeStateAfterImages.existingVideo.isNullOrBlank()) {
            try {
                _uiState.value = _uiState.value.copy(
                    uploadProgress = 0.05f,
                    uploadStatusMessage = "Inapakia video... 0%"
                )
                val videoBytes = currentState.video.readByteArray(context)
                val result = roomApi.uploadVideo(roomId, videoBytes) { progress ->
                    val percentage = (progress * 100).toInt()
                    _uiState.value = _uiState.value.copy(
                        uploadProgress = progress,
                        uploadStatusMessage = "Inapakia video... $percentage%"
                    )
                }
                if (result.success) {
                    _uiState.value = _uiState.value.copy(
                        videoUploaded = true,
                        uploadProgress = 1.0f,
                        uploadStatusMessage = "Video imepakiwa kikamilifu!"
                    )
                } else {
                    errors.add("Video: ${result.message.ifBlank { "Upload failed" }}")
                }
            } catch (e: Exception) {
                errors.add("Video: ${e.message ?: "Failed to read video file"}")
            }
        }

        // 3. Upload Contract (if selected and not already uploaded)
        val activeStateAfterVideo = _uiState.value
        if (currentState.contract != null && !activeStateAfterVideo.contractUploaded) {
            try {
                _uiState.value = _uiState.value.copy(
                    uploadProgress = 0.9f,
                    uploadStatusMessage = "Inapakia mkataba... (Uploading contract...)"
                )
                val contractBytes = currentState.contract.readByteArray(context)
                val result = roomApi.uploadContract(roomId, contractBytes)
                if (result.success) {
                    _uiState.value = _uiState.value.copy(contractUploaded = true)
                } else {
                    errors.add("Mkataba (Contract): ${result.message.ifBlank { "Upload failed" }}")
                }
            } catch (e: Exception) {
                errors.add("Mkataba (Contract): ${e.message ?: "Failed to read contract file"}")
            }
        }

        _uiState.value = _uiState.value.copy(uploadStatusMessage = null)
        return errors
    }
}
