package org.com

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.com.auth.AuthManager
import org.com.auth.AuthState
import org.com.data.TanzaniaLocations
import org.com.model.User
import org.com.network.RoomApi
import org.com.viewmodel.PostRoomViewModel
import kotlin.test.*

class PropertyPostingWizardTest {

    private fun createViewModel(): PostRoomViewModel {
        val scope = CoroutineScope(Dispatchers.Unconfined + SupervisorJob())
        val authManager = AuthManager()
        val mockUser = User(
            id = 101L,
            name = "Baraka Juma",
            email = "baraka@roomify.co.tz",
            phone = "+255712345678"
        )
        authManager.setAuthenticatedUser(mockUser)
        val roomApi = RoomApi()
        return PostRoomViewModel(roomApi, authManager, scope)
    }

    @Test
    fun testInitialFormState() {
        val vm = createViewModel()
        val state = vm.uiState.value

        assertEquals(1, state.currentStep)
        assertEquals("Single Room", state.category)
        assertEquals("Dar es Salaam", state.region)
        assertEquals("Kinondoni", state.district)
        assertEquals(6, state.advanceMonths)
        assertFalse(state.ownerAuthorized)
        assertEquals(false, state.hasViewingFee)
    }

    @Test
    fun testLocationDependencyBehavior() {
        val vm = createViewModel()

        vm.onRegionChange("Arusha")
        assertEquals("Arusha", vm.uiState.value.region)
        assertEquals("", vm.uiState.value.district, "District should be reset on region change")
        assertEquals("", vm.uiState.value.mtaa, "Mtaa should be reset on region change")

        vm.onDistrictChange("Arusha Urban")
        assertEquals("Arusha Urban", vm.uiState.value.district)
        assertEquals("", vm.uiState.value.mtaa)

        vm.onMtaaChange("Njiro")
        assertEquals("Njiro", vm.uiState.value.mtaa)

        // Change region again
        vm.onRegionChange("Dodoma")
        assertEquals("Dodoma", vm.uiState.value.region)
        assertEquals("", vm.uiState.value.district)
        assertEquals("", vm.uiState.value.mtaa)
    }

    @Test
    fun testTanzaniaLocationsDataset() {
        val regions = TanzaniaLocations.getRegions()
        assertTrue(regions.contains("Dar es Salaam"))
        assertTrue(regions.contains("Arusha"))
        assertTrue(regions.contains("Dodoma"))

        val kinondoniMtaa = TanzaniaLocations.getMtaaList("Kinondoni")
        assertTrue(kinondoniMtaa.contains("Sinza Mori") || kinondoniMtaa.contains("Mikocheni A") || kinondoniMtaa.contains("Masaki"))
    }

    @Test
    fun testCategorySwitchingAndDataPurging() {
        val vm = createViewModel()

        // Configure Single Room fields
        vm.onCategoryChange("Single Room")
        vm.onSingleRoomSharedToiletRatioChange("1:2")
        vm.onSingleRoomElectricityChange("Sub-meter")
        vm.onSingleRoomWaterSourceChange("DAWASA / Mamlaka")
        vm.onSingleRoomGateCurfewChange("Hakuna Curfew (24/7 Access)")
        vm.onSingleRoomLandlordOnPremisesChange(false)

        val singleRoomConstraints = vm.buildConstraintsMap()
        assertTrue(singleRoomConstraints.containsKey("sharedToiletRatio"))
        assertTrue(singleRoomConstraints.containsKey("electricityArrangement"))
        assertFalse(singleRoomConstraints.containsKey("bedroomsCount"))

        // Switch to Apartment
        vm.onCategoryChange("Apartment")
        assertEquals("Apartment", vm.uiState.value.category)
        assertNull(vm.uiState.value.singleRoomSharedToiletRatio, "Previous category fields must be purged")
        assertNull(vm.uiState.value.singleRoomElectricity, "Previous category fields must be purged")

        // Apartment constraints before filling
        val emptyApartmentConstraints = vm.buildConstraintsMap()
        assertFalse(emptyApartmentConstraints.containsKey("sharedToiletRatio"), "Obsolete Single Room data must not appear in Apartment")

        // Fill Apartment fields
        vm.onApartmentBedroomsChange("3")
        vm.onApartmentBathroomsChange("2")
        vm.onApartmentFurnishingChange("Furnished")
        vm.onApartmentServiceChargesChange(true)
        vm.onApartmentGeneratorChange(true)
        vm.onApartmentSecurityChange(true)
        vm.onApartmentAirConditioningChange(true)

        val apartmentConstraints = vm.buildConstraintsMap()
        assertEquals("3", apartmentConstraints["bedroomsCount"]?.toString()?.replace("\"", ""))
        assertEquals("2", apartmentConstraints["bathroomsCount"]?.toString()?.replace("\"", ""))
        assertEquals("Furnished", apartmentConstraints["furnishingStatus"]?.toString()?.replace("\"", ""))
        assertEquals("true", apartmentConstraints["generator"]?.toString())
        assertFalse(apartmentConstraints.containsKey("sharedToiletRatio"))
    }

    @Test
    fun testStep1ValidationRequiredFields() {
        val vm = createViewModel()

        // Blank price and authorization should fail Step 1 validation
        vm.onPriceChange("")
        vm.onOwnerAuthorizedChange(false)

        assertFalse(vm.validateStep1())
        val errors = vm.uiState.value.step1Errors
        assertTrue(errors.containsKey("price"))
        assertTrue(errors.containsKey("ownerAuthorized"))

        // Add invalid negative price
        vm.onPriceChange("-50000")
        assertFalse(vm.validateStep1())

        // Add viewing fee without amount
        vm.onHasViewingFeeChange(true)
        vm.onViewingFeeChange("")
        assertFalse(vm.validateStep1())
        assertTrue(vm.uiState.value.step1Errors.containsKey("viewingFee"))

        // Fill valid values for Step 1
        vm.onPriceChange("250000")
        vm.onViewingFeeChange("10000")
        vm.onOwnerAuthorizedChange(true)
        vm.onContactPhoneChange("0712345678")

        assertTrue(vm.validateStep1(), "Step 1 should pass when all pricing and authorization fields are valid")
    }

    @Test
    fun testStep2LocationValidation() {
        val vm = createViewModel()

        vm.onRegionChange("")
        vm.onDistrictChange("")
        vm.onMtaaChange("")

        assertFalse(vm.validateStep2())
        val errors = vm.uiState.value.step1Errors
        assertTrue(errors.containsKey("region"))
        assertTrue(errors.containsKey("district"))
        assertTrue(errors.containsKey("mtaa"))

        vm.onRegionChange("Dar es Salaam")
        vm.onDistrictChange("Kinondoni")
        vm.onMtaaChange("Sinza Mori")
        vm.onDistanceFromRoadChange("50")

        assertTrue(vm.validateStep2(), "Step 2 location should pass with valid location details")
    }

    @Test
    fun testStep3ValidationDistinguishesUnansweredBooleans() {
        val vm = createViewModel()
        vm.onCategoryChange("Self-Contained")

        // Unanswered booleans (null) must fail validation
        assertFalse(vm.validateStep3())
        val errors = vm.uiState.value.step2Errors
        assertTrue(errors.containsKey("selfContainedIndependentLuku"))
        assertTrue(errors.containsKey("selfContainedTilesAndGypsum"))
        assertTrue(errors.containsKey("selfContainedWardrobe"))
        assertTrue(errors.containsKey("selfContainedWaterBackup"))
        assertTrue(errors.containsKey("selfContainedIsFenced"))
        assertTrue(errors.containsKey("selfContainedParking"))

        // Explicit false answers should be valid
        vm.onSelfContainedIndependentLukuChange(false)
        vm.onSelfContainedTilesAndGypsumChange(true)
        vm.onSelfContainedWardrobeChange(false)
        vm.onSelfContainedWaterBackupChange(true)
        vm.onSelfContainedIsFencedChange(true)
        vm.onSelfContainedParkingChange(false)

        assertTrue(vm.validateStep3(), "Self-Contained should be valid when all questions have explicit Yes/No answers")
        val constraints = vm.buildConstraintsMap()
        assertEquals("false", constraints["independentLuku"]?.toString())
        assertEquals("true", constraints["tilesAndGypsum"]?.toString())
        assertEquals("false", constraints["wardrobe"]?.toString())
        assertEquals("true", constraints["waterBackup"]?.toString())
    }

    @Test
    fun testStep3ValidationAllCategories() {
        val vm = createViewModel()

        // 1. Single Room
        vm.onCategoryChange("Single Room")
        assertFalse(vm.validateStep3())
        vm.onSingleRoomSharedToiletRatioChange("1:2")
        vm.onSingleRoomElectricityChange("Shared LUKU")
        vm.onSingleRoomWaterSourceChange("DAWASA / Mamlaka")
        vm.onSingleRoomGateCurfewChange("Saa 5:00 Usiku (11:00 PM)")
        vm.onSingleRoomLandlordOnPremisesChange(true)
        assertTrue(vm.validateStep3())

        // 2. Room & Sitting Room
        vm.onCategoryChange("Room & Sitting Room")
        assertFalse(vm.validateStep3())
        vm.onRoomSittingIndependentLukuChange(true)
        vm.onRoomSittingSeparateKitchenChange(true)
        vm.onRoomSittingToiletsCountChange("1")
        vm.onRoomSittingIsFencedChange(true)
        vm.onRoomSittingParkingChange(true)
        assertTrue(vm.validateStep3())

        // 3. House
        vm.onCategoryChange("House")
        assertFalse(vm.validateStep3())
        vm.onHouseBedroomsChange("4")
        vm.onHouseMasterBedroomsChange("2")
        vm.onHouseIsStandaloneChange(true)
        vm.onHouseServantQuarterChange(true)
        vm.onHouseParkingCapacityChange("3")
        vm.onHouseIndependentLukuChange(true)
        assertTrue(vm.validateStep3())

        // 4. Office / Frame
        vm.onCategoryChange("Office / Frame")
        assertFalse(vm.validateStep3())
        vm.onOfficeSpaceTypeChange("Frame")
        vm.onOfficeElectricityPhaseChange("Three Phase")
        vm.onOfficeFacesMainRoadChange(true)
        vm.onOfficePrivateToiletChange(true)
        vm.onOfficePriceIncludesTaxChange(false)
        assertTrue(vm.validateStep3())
    }

    @Test
    fun testSingleUnitVsBuildingModeSelection() {
        val vm = createViewModel()
        assertEquals(org.com.ui.PostMode.SINGLE, vm.uiState.value.postMode)

        vm.onPostModeChange(org.com.ui.PostMode.BUILDING)
        assertEquals(org.com.ui.PostMode.BUILDING, vm.uiState.value.postMode)

        vm.onPropertyNameChange("Mlimani Heights Complex")
        assertEquals("Mlimani Heights Complex", vm.uiState.value.propertyName)
    }

    @Test
    fun testBuildingBulkUnitGenerationAndIndividualEditing() {
        val vm = createViewModel()
        vm.onPostModeChange(org.com.ui.PostMode.BUILDING)
        vm.onPropertyNameChange("Kilimani Towers")
        vm.onPriceChange("200000")

        // Bulk generate 10 units
        vm.generateUnits(floorNum = 1, startNum = 101, count = 10, templateId = "self_contained", customPrice = "200000")
        val units = vm.uiState.value.generatedUnits
        assertEquals(10, units.size)
        assertEquals("101", units[0].unitNumber)
        assertEquals("110", units[9].unitNumber)
        assertEquals(200000.0, units[0].price)

        // Customize unit #4 individually without changing others
        val originalUnit4 = units[3]
        val customizedUnit4 = originalUnit4.copy(
            price = 280000.0,
            unitNumber = "104 Executive",
            status = "RENTED",
            isAvailable = false
        )
        vm.onUpdateIndividualUnit(3, customizedUnit4)

        val updatedUnits = vm.uiState.value.generatedUnits
        assertEquals(10, updatedUnits.size)
        assertEquals("104 Executive", updatedUnits[3].unitNumber)
        assertEquals(280000.0, updatedUnits[3].price)
        assertEquals("RENTED", updatedUnits[3].status)
        assertFalse(updatedUnits[3].isAvailable)

        // Verify other units remained untouched
        assertEquals(200000.0, updatedUnits[0].price)
        assertEquals("101", updatedUnits[0].unitNumber)
        assertEquals("AVAILABLE", updatedUnits[0].status)
    }

    @Test
    fun testMultiCategorySelectionAndPerCategoryConfiguration() {
        val vm = createViewModel()
        vm.onPostModeChange(org.com.ui.PostMode.BUILDING)

        // Single Room is selected by default on mode change; add Self-Contained and Apartment
        vm.toggleBuildingCategory("Self-Contained")
        vm.toggleBuildingCategory("Apartment")

        val selected = vm.uiState.value.selectedBuildingCategories
        assertTrue(selected.contains("Single Room"))
        assertTrue(selected.contains("Self-Contained"))
        assertTrue(selected.contains("Apartment"))

        // Update counts and rents per category
        vm.updateBuildingCategoryConfig("Single Room", unitCount = 8, monthlyRent = 120000.0)
        vm.updateBuildingCategoryConfig("Self-Contained", unitCount = 4, monthlyRent = 250000.0)
        vm.updateBuildingCategoryConfig("Apartment", unitCount = 2, monthlyRent = 450000.0)

        val configs = vm.uiState.value.buildingCategoryConfigs
        assertEquals(8, configs["Single Room"]?.unitCount)
        assertEquals(120000.0, configs["Single Room"]?.monthlyRent)
        assertEquals(4, configs["Self-Contained"]?.unitCount)
        assertEquals(250000.0, configs["Self-Contained"]?.monthlyRent)
        assertEquals(2, configs["Apartment"]?.unitCount)
        assertEquals(450000.0, configs["Apartment"]?.monthlyRent)

        // Verify generated units in Step 3/4 (14 total units)
        val generated = vm.uiState.value.generatedUnits
        assertEquals(14, generated.size)
        assertEquals(8, generated.count { it.category == "Single Room" })
        assertEquals(4, generated.count { it.category == "Self-Contained" })
        assertEquals(2, generated.count { it.category == "Apartment" })

        // Remove Self-Contained category without corrupting others
        vm.removeBuildingCategory("Self-Contained")
        assertFalse(vm.uiState.value.selectedBuildingCategories.contains("Self-Contained"))
        val remainingUnits = vm.uiState.value.generatedUnits
        assertEquals(10, remainingUnits.size)
        assertEquals(8, remainingUnits.count { it.category == "Single Room" })
        assertEquals(2, remainingUnits.count { it.category == "Apartment" })
        assertEquals(0, remainingUnits.count { it.category == "Self-Contained" })
    }

    @Test
    fun testBuildingModeStep1Validation() {
        val vm = createViewModel()
        vm.onPostModeChange(org.com.ui.PostMode.BUILDING)
        vm.onOwnerAuthorizedChange(false)

        // No selected category should fail validation
        vm.removeBuildingCategory("Single Room")
        assertFalse(vm.validateStep1())

        // Add category but 0 rent should fail
        vm.toggleBuildingCategory("Apartment")
        vm.updateBuildingCategoryConfig("Apartment", unitCount = 2, monthlyRent = 0.0)
        assertFalse(vm.validateStep1())

        // Valid category, count, rent and authorization passes
        vm.updateBuildingCategoryConfig("Apartment", unitCount = 2, monthlyRent = 350000.0)
        vm.onOwnerAuthorizedChange(true)
        assertTrue(vm.validateStep1())
    }

    @Test
    fun testApiExceptionParsingAndStatePreservation() {
        val vm = createViewModel()
        vm.onPriceChange("300000")
        vm.onRegionChange("Dar es Salaam")
        vm.onDistrictChange("Kinondoni")
        vm.onMtaaChange("Mikocheni")

        // Parse structured JSON error
        val jsonError = """{"success":false,"message":"Viewing fee is required when viewing fee flag is true."}"""
        val parsedJson = org.com.network.ApiClient.parseErrorMessage(jsonError, 400)
        assertEquals("Viewing fee is required when viewing fee flag is true.", parsedJson)

        // Parse plain text error
        val plainError = "contactPhone is required"
        val parsedPlain = org.com.network.ApiClient.parseErrorMessage(plainError, 400)
        assertEquals("contactPhone is required", parsedPlain)

        // Verify state preservation when dismissError or submit error occurs
        vm.onPriceChange("350000")
        assertEquals("350000", vm.uiState.value.price)
        assertEquals("Mikocheni", vm.uiState.value.mtaa)
    }

    @Test
    fun testCustomAdvanceMonths() {
        val vm = createViewModel()

        vm.onAdvanceMonthsChange(6)
        assertEquals(6, vm.uiState.value.advanceMonths)
        assertFalse(vm.uiState.value.isCustomAdvance)

        vm.onCustomAdvanceMonthsChange("18")
        assertEquals(18, vm.uiState.value.advanceMonths)
        assertTrue(vm.uiState.value.isCustomAdvance)
        assertEquals("18", vm.uiState.value.customAdvanceMonths)
    }

    @Test
    fun testMapLocationSelectionAndReverseGeocodingSync() {
        val vm = createViewModel()
        val addressResult = org.com.ui.AddressResult("Sinza Mori", -6.7824, 39.2341, "Sinza Mori, Ubungo, Dar es Salaam")

        vm.onLocationSelected(addressResult)
        val state = vm.uiState.value

        assertEquals("-6.7824", state.latitude)
        assertEquals("39.2341", state.longitude)
        assertEquals("Dar es Salaam", state.region)
        assertEquals("Ubungo", state.district)
        assertEquals("Sinza Mori", state.mtaa)
        assertEquals(org.com.ui.LocationResolvingState.RESOLVED, state.locationResolvingState)

        // Clear location
        vm.onClearLocation()
        val clearedState = vm.uiState.value

        assertEquals("", clearedState.latitude)
        assertEquals("", clearedState.longitude)
        assertEquals("No location selected", clearedState.selectedAddress)
        assertEquals(org.com.ui.LocationResolvingState.NONE, clearedState.locationResolvingState)
    }

    @Test
    fun testTotalUpfrontRentCalculation() {
        val vm = createViewModel()
        vm.onPriceChange("200000")
        vm.onAdvanceMonthsChange(6)

        val price = vm.uiState.value.price.toDoubleOrNull() ?: 0.0
        val advance = vm.uiState.value.advanceMonths
        val totalUpfront = price * advance

        assertEquals(200000.0, price)
        assertEquals(6, advance)
        assertEquals(1200000.0, totalUpfront)
        assertEquals("TZS 1,200,000", org.com.util.CurrencyUtils.formatTzs(totalUpfront))

        // Change advance months
        vm.onAdvanceMonthsChange(12)
        val updatedTotal = vm.uiState.value.price.toDouble() * vm.uiState.value.advanceMonths
        assertEquals(2400000.0, updatedTotal)
        assertEquals("TZS 2,400,000", org.com.util.CurrencyUtils.formatTzs(updatedTotal))
    }

    @Test
    fun testSingleUnitOmitsUnitLabelRequirement() {
        val vm = createViewModel()
        vm.onPostModeChange(org.com.ui.PostMode.SINGLE)
        vm.onCategoryChange("Single Room")
        vm.onPriceChange("150000")
        vm.onOwnerAuthorizedChange(true)

        // Unit label is empty by default in single unit mode
        assertEquals("", vm.uiState.value.unitLabel)

        // Validation should pass without requiring unitLabel
        assertTrue(vm.validateStep1())
    }

    @Test
    fun testOptionalRoomConditionTags() {
        val vm = createViewModel()
        vm.onCategoryChange("Single Room")

        vm.onToggleAmenity("Sakafu ya Tiles")
        assertTrue(vm.uiState.value.selectedAmenities.contains("Sakafu ya Tiles"))

        vm.onToggleAmenity("Feni ya Dari")
        assertTrue(vm.uiState.value.selectedAmenities.contains("Feni ya Dari"))

        // Deselect
        vm.onToggleAmenity("Sakafu ya Tiles")
        assertFalse(vm.uiState.value.selectedAmenities.contains("Sakafu ya Tiles"))
        assertTrue(vm.uiState.value.selectedAmenities.contains("Feni ya Dari"))
    }

    @Test
    fun testMediaUploadActionsAndClearState() {
        val vm = createViewModel()

        vm.onAddVideo()
        assertTrue(vm.uiState.value.videoSelected)

        vm.onAddContract()
        assertTrue(vm.uiState.value.contractSelected)

        vm.onRemoveVideo()
        assertFalse(vm.uiState.value.videoSelected)
        assertNull(vm.uiState.value.video)

        vm.onRemoveContract()
        assertFalse(vm.uiState.value.contractSelected)
        assertNull(vm.uiState.value.contract)
    }

    @Test
    fun testStep3ContinueAdvancesToStep4AndPreservesData() {
        val vm = createViewModel()

        // Complete Step 1
        vm.onPriceChange("250000")
        vm.onOwnerAuthorizedChange(true)
        assertTrue(vm.validateStep1())
        vm.onStepChange(2)
        assertEquals(2, vm.uiState.value.currentStep)

        // Complete Step 2
        vm.onRegionChange("Dar es Salaam")
        vm.onDistrictChange("Kinondoni")
        vm.onMtaaChange("Sinza Mori")
        vm.onDistanceFromRoadChange("50")
        assertTrue(vm.validateStep2())
        vm.onStepChange(3)
        assertEquals(3, vm.uiState.value.currentStep)

        // Complete Step 3 (Single Room)
        vm.onCategoryChange("Single Room")
        vm.onSingleRoomSharedToiletRatioChange("1:2")
        vm.onSingleRoomElectricityChange("Shared LUKU")
        vm.onSingleRoomWaterSourceChange("DAWASA / Mamlaka")
        vm.onSingleRoomGateCurfewChange("24/7 Access")
        vm.onSingleRoomLandlordOnPremisesChange(false)
        vm.onToggleAmenity("Sakafu ya Tiles")
        vm.onToggleAmenity("Feni ya Dari")
        assertTrue(vm.validateStep3())

        // Click Continue (advance to Step 4)
        vm.onStepChange(4)
        assertEquals(4, vm.uiState.value.currentStep)

        // Verify all data from steps 1, 2, and 3 is fully preserved
        val state = vm.uiState.value
        assertEquals("250000", state.price)
        assertTrue(state.ownerAuthorized)
        assertEquals("Dar es Salaam", state.region)
        assertEquals("Kinondoni", state.district)
        assertEquals("Sinza Mori", state.mtaa)
        assertEquals("1:2", state.singleRoomSharedToiletRatio)
        assertEquals("Shared LUKU", state.singleRoomElectricity)
        assertEquals("DAWASA / Mamlaka", state.singleRoomWaterSource)
        assertEquals("24/7 Access", state.singleRoomGateCurfew)
        assertFalse(state.singleRoomLandlordOnPremises == true)
        assertTrue(state.selectedAmenities.contains("Sakafu ya Tiles"))
        assertTrue(state.selectedAmenities.contains("Feni ya Dari"))

        // Navigate back to Step 3 and confirm values remain intact
        vm.onStepChange(3)
        assertEquals(3, vm.uiState.value.currentStep)
        assertEquals("1:2", vm.uiState.value.singleRoomSharedToiletRatio)
        assertEquals("Shared LUKU", vm.uiState.value.singleRoomElectricity)
        assertEquals("DAWASA / Mamlaka", vm.uiState.value.singleRoomWaterSource)
        assertEquals("24/7 Access", vm.uiState.value.singleRoomGateCurfew)
        assertFalse(vm.uiState.value.singleRoomLandlordOnPremises == true)

        // Navigate back to Steps 1 and 2 and confirm their data remains intact
        vm.onStepChange(2)
        assertEquals(2, vm.uiState.value.currentStep)
        assertEquals("Dar es Salaam", vm.uiState.value.region)

        vm.onStepChange(1)
        assertEquals(1, vm.uiState.value.currentStep)
        assertEquals("250000", vm.uiState.value.price)
    }
}
