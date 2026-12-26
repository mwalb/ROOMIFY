package org.com

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.com.auth.AuthManager
import org.com.data.TanzaniaLocations
import org.com.model.User
import org.com.network.RoomApi
import org.com.ui.AddressResult
import org.com.ui.LocationResolvingState
import org.com.ui.PostMode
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

        assertEquals(0, state.currentStep)
        assertEquals(PostMode.SINGLE, state.postMode)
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

        vm.onCategoryChange("Single Room")
        vm.onSingleRoomSharedToiletRatioChange("1:2")
        vm.onSingleRoomElectricityChange("Sub-meter")
        vm.onSingleRoomGateCurfewChange("24/7 Access")

        val singleRoomConstraints = vm.buildConstraintsMap()
        assertTrue(singleRoomConstraints.containsKey("sharedToiletRatio"))
        assertTrue(singleRoomConstraints.containsKey("electricityArrangement"))
        assertFalse(singleRoomConstraints.containsKey("bedroomsCount"))

        vm.onCategoryChange("Apartment")
        assertEquals("Apartment", vm.uiState.value.category)
        assertNull(vm.uiState.value.singleRoomSharedToiletRatio, "Previous category fields must be purged")
        assertNull(vm.uiState.value.singleRoomElectricity, "Previous category fields must be purged")

        val emptyApartmentConstraints = vm.buildConstraintsMap()
        assertFalse(emptyApartmentConstraints.containsKey("sharedToiletRatio"), "Obsolete Single Room data must not appear in Apartment")

        vm.onApartmentBedroomsChange("3")
        vm.onApartmentBathroomsChange("2")
        vm.onApartmentFurnishingChange("Furnished")

        val apartmentConstraints = vm.buildConstraintsMap()
        assertEquals("3", apartmentConstraints["bedroomsCount"]?.toString()?.replace("\"", ""))
        assertEquals("2", apartmentConstraints["bathroomsCount"]?.toString()?.replace("\"", ""))
        assertEquals("Furnished", apartmentConstraints["furnishingStatus"]?.toString()?.replace("\"", ""))
        assertFalse(apartmentConstraints.containsKey("sharedToiletRatio"))
    }

    @Test
    fun testSingleStep1ValidationRequiredFields() {
        val vm = createViewModel()
        vm.choosePostMode(PostMode.SINGLE)
        assertEquals(1, vm.uiState.value.currentStep)

        // Blank price should fail Single Step 1 validation
        vm.onPriceChange("")
        assertFalse(vm.validateSingleStep1())
        assertTrue(vm.uiState.value.step1Errors.containsKey("price"))

        // Zero price must fail (non-digits like '-' are stripped by input sanitization)
        vm.onPriceChange("-50000")
        assertEquals("50000", vm.uiState.value.price)
        vm.onPriceChange("0")
        assertFalse(vm.validateSingleStep1())
        assertTrue(vm.uiState.value.step1Errors.containsKey("price"))

        // Viewing fee without amount must fail
        vm.onHasViewingFeeChange(true)
        vm.onViewingFeeChange("")
        assertFalse(vm.validateSingleStep1())
        assertTrue(vm.uiState.value.step1Errors.containsKey("viewingFee"))

        // Clearing location must fail
        vm.onClearLocation()
        assertFalse(vm.validateSingleStep1())
        assertTrue(vm.uiState.value.step1Errors.containsKey("location"))

        // Fill valid values
        vm.onPriceChange("250000")
        vm.onViewingFeeChange("10000")
        vm.onContactPhoneChange("0712345678")
        vm.onLocationSelected(AddressResult("Sinza Mori", -6.7824, 39.2341, "Sinza Mori, Ubungo, Dar es Salaam"))

        assertTrue(vm.validateSingleStep1(), "Single Step 1 should pass when category, price, location, phone, and viewing fee are valid")
    }

    @Test
    fun testSingleStep2PhotosAndStep3ReviewValidation() {
        val vm = createViewModel()
        vm.choosePostMode(PostMode.SINGLE)

        // Less than 3 photos must fail Step 2
        assertFalse(vm.validateSingleStep2Photos())
        assertTrue(vm.uiState.value.step2Errors.containsKey("images"))

        // Unchecked authorization must fail Step 3 review
        vm.onOwnerAuthorizedChange(false)
        assertFalse(vm.validateSingleStep3Review())
        assertTrue(vm.uiState.value.step1Errors.containsKey("ownerAuthorized"))

        vm.onOwnerAuthorizedChange(true)
        assertTrue(vm.validateSingleStep3Review())
    }

    @Test
    fun testConstraintsForAllCategories() {
        val vm = createViewModel()

        vm.onCategoryChange("Single Room")
        vm.onSingleRoomSharedToiletRatioChange("1:2")
        vm.onSingleRoomElectricityChange("Shared LUKU")
        vm.onSingleRoomGateCurfewChange("11:00 PM")
        val single = vm.buildConstraintsMap()
        assertEquals("1:2", single["sharedToiletRatio"]?.toString()?.replace("\"", ""))

        vm.onCategoryChange("Self-Contained")
        vm.onSelfContainedIndependentLukuChange(false)
        vm.onSelfContainedTilesAndGypsumChange(true)
        vm.onSelfContainedWardrobeChange(false)
        vm.onSelfContainedWaterBackupChange(true)
        val selfContained = vm.buildConstraintsMap()
        assertEquals("false", selfContained["independentLuku"]?.toString())
        assertEquals("true", selfContained["tilesAndGypsum"]?.toString())

        vm.onCategoryChange("Room & Sitting Room")
        vm.onRoomSittingIndependentLukuChange(true)
        vm.onRoomSittingSeparateKitchenChange(true)
        vm.onRoomSittingToiletsCountChange("2")
        val sitting = vm.buildConstraintsMap()
        assertEquals("true", sitting["separateKitchen"]?.toString())

        vm.onCategoryChange("House")
        vm.onHouseBedroomsChange("4")
        vm.onHouseMasterBedroomsChange("2")
        vm.onHouseIsStandaloneChange(true)
        vm.onHouseServantQuarterChange(true)
        vm.onHouseParkingCapacityChange("3")
        vm.onHouseIndependentLukuChange(true)
        val house = vm.buildConstraintsMap()
        assertEquals("4", house["bedroomsCount"]?.toString()?.replace("\"", ""))

        vm.onCategoryChange("Office / Frame")
        vm.onOfficeSpaceTypeChange("Frame")
        vm.onOfficeElectricityPhaseChange("Three Phase")
        vm.onOfficeFacesMainRoadChange(true)
        vm.onOfficePrivateToiletChange(true)
        vm.onOfficePriceIncludesTaxChange(false)
        val office = vm.buildConstraintsMap()
        assertEquals("Frame", office["spaceType"]?.toString()?.replace("\"", ""))
    }

    @Test
    fun testSingleUnitVsBuildingModeSelection() {
        val vm = createViewModel()
        assertEquals(PostMode.SINGLE, vm.uiState.value.postMode)

        vm.choosePostMode(PostMode.BUILDING)
        assertEquals(PostMode.BUILDING, vm.uiState.value.postMode)
        assertEquals(1, vm.uiState.value.currentStep)

        vm.onPropertyNameChange("Mlimani Heights Complex")
        assertEquals("Mlimani Heights Complex", vm.uiState.value.propertyName)
    }

    @Test
    fun testBuildingFloorUnitGenerationAndIndividualEditing() {
        val vm = createViewModel()
        vm.choosePostMode(PostMode.BUILDING)
        vm.onPropertyNameChange("Kilimani Towers")

        val floor1 = vm.uiState.value.buildingFloors.first()
        val firstEntry = floor1.roomTypes.first()
        vm.onUpdateFloorRoomType(
            floorNum = 1,
            entryId = firstEntry.id,
            category = "Self-Contained",
            count = 5,
            monthlyRent = "200000"
        )

        val units = vm.uiState.value.generatedUnits
        assertEquals(5, units.size)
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
        assertEquals(5, updatedUnits.size)
        assertEquals("104 Executive", updatedUnits[3].unitNumber)
        assertEquals(280000.0, updatedUnits[3].price)
        assertEquals("RENTED", updatedUnits[3].status)
        assertFalse(updatedUnits[3].isAvailable)
        assertEquals(200000.0, updatedUnits[0].price)
    }

    @Test
    fun testBuildingMultiFloorAndMultiCategoryGeneration() {
        val vm = createViewModel()
        vm.choosePostMode(PostMode.BUILDING)
        vm.onPropertyNameChange("Sinza Arcade")
        vm.onNumFloorsChange("2")

        val floor1 = vm.uiState.value.buildingFloors.first { it.floorNumber == 1 }
        val entry1 = floor1.roomTypes.first()
        vm.onUpdateFloorRoomType(1, entry1.id, category = "Single Room", count = 4, monthlyRent = "120000")

        vm.onAddFloorRoomType(1)
        val updatedFloor1 = vm.uiState.value.buildingFloors.first { it.floorNumber == 1 }
        val entry2 = updatedFloor1.roomTypes.last()
        vm.onUpdateFloorRoomType(1, entry2.id, category = "Apartment", count = 2, monthlyRent = "450000")

        vm.onCopyFloor1ToAllFloors()

        val generated = vm.uiState.value.generatedUnits
        assertEquals(12, generated.size)
        assertEquals(8, generated.count { it.category == "Single Room" })
        assertEquals(4, generated.count { it.category == "Apartment" })
        assertTrue(vm.validateBuildingStep2())

        // Remove second room type from floor 1
        vm.onRemoveFloorRoomType(1, entry2.id)
        val afterRemove = vm.uiState.value.generatedUnits
        assertEquals(10, afterRemove.size)
    }

    @Test
    fun testBuildingStep1AndStep4Validation() {
        val vm = createViewModel()
        vm.choosePostMode(PostMode.BUILDING)

        // Blank building name fails Step 1
        vm.onPropertyNameChange("")
        assertFalse(vm.validateBuildingStep1())
        assertTrue(vm.uiState.value.step1Errors.containsKey("buildingName"))

        vm.onPropertyNameChange("Mbezi Plaza")
        vm.onNumFloorsChange("2")
        vm.onContactPhoneChange("0712345678")
        vm.onLocationSelected(AddressResult("Mbezi Beach", -6.701, 39.211, "Mbezi Beach, Kinondoni, Dar es Salaam"))
        assertTrue(vm.validateBuildingStep1())

        // Step 4 fails without >=3 photos and owner authorization
        vm.onOwnerAuthorizedChange(false)
        assertFalse(vm.validateBuildingStep4())
        assertTrue(vm.uiState.value.step2Errors.containsKey("images"))
        assertTrue(vm.uiState.value.step1Errors.containsKey("ownerAuthorized"))
    }

    @Test
    fun testApiExceptionParsingAndStatePreservation() {
        val vm = createViewModel()
        vm.onPriceChange("300000")
        vm.onRegionChange("Dar es Salaam")
        vm.onDistrictChange("Kinondoni")
        vm.onMtaaChange("Mikocheni")

        val jsonError = """{"success":false,"message":"Viewing fee is required when viewing fee flag is true."}"""
        val parsedJson = org.com.network.ApiClient.parseErrorMessage(jsonError, 400)
        assertEquals("Viewing fee is required when viewing fee flag is true.", parsedJson)

        val plainError = "contactPhone is required"
        val parsedPlain = org.com.network.ApiClient.parseErrorMessage(plainError, 400)
        assertEquals("contactPhone is required", parsedPlain)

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
        val addressResult = AddressResult("Sinza Mori", -6.7824, 39.2341, "Sinza Mori, Ubungo, Dar es Salaam")

        vm.onLocationSelected(addressResult)
        val state = vm.uiState.value

        assertEquals("-6.7824", state.latitude)
        assertEquals("39.2341", state.longitude)
        assertEquals("Dar es Salaam", state.region)
        assertEquals("Ubungo", state.district)
        assertEquals("Sinza Mori", state.mtaa)
        assertEquals(LocationResolvingState.RESOLVED, state.locationResolvingState)

        vm.onClearLocation()
        val clearedState = vm.uiState.value

        assertEquals("", clearedState.latitude)
        assertEquals("", clearedState.longitude)
        assertEquals("No location selected", clearedState.selectedAddress)
        assertEquals(LocationResolvingState.NONE, clearedState.locationResolvingState)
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

        vm.onAdvanceMonthsChange(12)
        val updatedTotal = vm.uiState.value.price.toDouble() * vm.uiState.value.advanceMonths
        assertEquals(2400000.0, updatedTotal)
        assertEquals("TZS 2,400,000", org.com.util.CurrencyUtils.formatTzs(updatedTotal))
    }

    @Test
    fun testOptionalRoomConditionTags() {
        val vm = createViewModel()
        vm.onCategoryChange("Single Room")

        vm.onToggleAmenity("Sakafu ya Tiles")
        assertTrue(vm.uiState.value.selectedAmenities.contains("Sakafu ya Tiles"))

        vm.onToggleAmenity("Feni ya Dari")
        assertTrue(vm.uiState.value.selectedAmenities.contains("Feni ya Dari"))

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
    fun testStepNavigationBlocksInvalidStep1AndPreservesData() {
        val vm = createViewModel()
        vm.choosePostMode(PostMode.SINGLE)

        // Cannot advance past Step 1 while price is empty
        vm.onPriceChange("")
        vm.onStepChange(2)
        assertEquals(1, vm.uiState.value.currentStep)
        assertTrue(vm.uiState.value.showValidationErrors)

        // Fill valid Step 1 fields -> advances to Step 2 and preserves data
        vm.onPriceChange("250000")
        vm.onContactPhoneChange("0712345678")
        vm.onLocationSelected(AddressResult("Sinza Mori", -6.7824, 39.2341, "Sinza Mori, Ubungo, Dar es Salaam"))
        vm.onToggleAmenity("Sakafu ya Tiles")
        vm.onStepChange(2)
        assertEquals(2, vm.uiState.value.currentStep)

        // Navigate back to Step 1 and confirm values remain intact
        vm.onStepChange(1)
        assertEquals(1, vm.uiState.value.currentStep)
        assertEquals("250000", vm.uiState.value.price)
        assertTrue(vm.uiState.value.selectedAmenities.contains("Sakafu ya Tiles"))
    }
}
