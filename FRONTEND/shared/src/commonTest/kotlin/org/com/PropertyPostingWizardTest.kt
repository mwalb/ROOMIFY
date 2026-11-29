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
        authManager.updateAuthState(AuthState.Authenticated(mockUser))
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

        // Blank state should fail Step 1 validation
        vm.onMtaaChange("")
        vm.onPriceChange("")
        vm.onOwnerAuthorizedChange(false)

        assertFalse(vm.validateStep1())
        val errors = vm.uiState.value.step1Errors
        assertTrue(errors.containsKey("mtaa"))
        assertTrue(errors.containsKey("price"))
        assertTrue(errors.containsKey("ownerAuthorized"))

        // Add invalid negative price and distance
        vm.onPriceChange("-50000")
        assertFalse(vm.validateStep1())

        // Add viewing fee without amount
        vm.onHasViewingFeeChange(true)
        vm.onViewingFeeChange("")
        assertFalse(vm.validateStep1())
        assertTrue(vm.uiState.value.step1Errors.containsKey("viewingFee"))

        // Fill valid values
        vm.onMtaaChange("Sinza Mori")
        vm.onPriceChange("250000")
        vm.onDistanceFromRoadChange("100")
        vm.onViewingFeeChange("10000")
        vm.onOwnerAuthorizedChange(true)
        vm.onContactPhoneChange("0712345678")

        assertTrue(vm.validateStep1(), "Step 1 should pass when all fields are valid")
    }

    @Test
    fun testStep2ValidationDistinguishesUnansweredBooleans() {
        val vm = createViewModel()
        vm.onCategoryChange("Self-Contained")

        // Unanswered booleans (null) must fail validation
        assertFalse(vm.validateStep2())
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

        assertTrue(vm.validateStep2(), "Self-Contained should be valid when all questions have explicit Yes/No answers")
        val constraints = vm.buildConstraintsMap()
        assertEquals("false", constraints["independentLuku"]?.toString())
        assertEquals("true", constraints["tilesAndGypsum"]?.toString())
        assertEquals("false", constraints["wardrobe"]?.toString())
        assertEquals("true", constraints["waterBackup"]?.toString())
    }

    @Test
    fun testStep2ValidationAllCategories() {
        val vm = createViewModel()

        // 1. Single Room
        vm.onCategoryChange("Single Room")
        assertFalse(vm.validateStep2())
        vm.onSingleRoomSharedToiletRatioChange("1:2")
        vm.onSingleRoomElectricityChange("Shared LUKU")
        vm.onSingleRoomWaterSourceChange("DAWASA / Mamlaka")
        vm.onSingleRoomGateCurfewChange("Saa 5:00 Usiku (11:00 PM)")
        vm.onSingleRoomLandlordOnPremisesChange(true)
        assertTrue(vm.validateStep2())

        // 2. Room & Sitting Room
        vm.onCategoryChange("Room & Sitting Room")
        assertFalse(vm.validateStep2())
        vm.onRoomSittingIndependentLukuChange(true)
        vm.onRoomSittingSeparateKitchenChange(true)
        vm.onRoomSittingToiletsCountChange("1")
        vm.onRoomSittingIsFencedChange(true)
        vm.onRoomSittingParkingChange(true)
        assertTrue(vm.validateStep2())

        // 3. House
        vm.onCategoryChange("House")
        assertFalse(vm.validateStep2())
        vm.onHouseBedroomsChange("4")
        vm.onHouseMasterBedroomsChange("2")
        vm.onHouseIsStandaloneChange(true)
        vm.onHouseServantQuarterChange(true)
        vm.onHouseParkingCapacityChange("3")
        vm.onHouseIndependentLukuChange(true)
        assertTrue(vm.validateStep2())

        // 4. Office / Frame
        vm.onCategoryChange("Office / Frame")
        assertFalse(vm.validateStep2())
        vm.onOfficeSpaceTypeChange("Frame")
        vm.onOfficeElectricityPhaseChange("Three Phase")
        vm.onOfficeFacesMainRoadChange(true)
        vm.onOfficePrivateToiletChange(true)
        vm.onOfficePriceIncludesTaxChange(false)
        assertTrue(vm.validateStep2())
    }
}
