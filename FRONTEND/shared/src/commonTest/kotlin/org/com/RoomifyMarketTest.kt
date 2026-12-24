package org.com

import kotlinx.serialization.json.Json
import org.com.model.AuthResponse
import org.com.model.Furniture
import org.com.model.GoogleRegisterRequest
import org.com.model.MarketMapMarker
import org.com.model.ProductVariant
import org.com.model.PromoCampaign
import org.com.model.RegisterRequest
import org.com.model.SeasonalTheme
import org.com.model.Shop
import org.com.model.User
import org.com.model.UserRole
import org.com.model.canManageFundiWorkspace
import org.com.model.canManageMarketplace
import org.com.model.isFundi
import org.com.model.isFurnitureSeller
import org.com.model.userRole
import org.com.ui.AddressResult
import org.com.ui.PlaceSuggestionEngine
import org.com.ui.components.SeasonalCalendarFallback
import org.com.util.CurrencyUtils
import kotlin.test.*

class RoomifyMarketTest {

    @Test
    fun testCurrencyUtilsFormatting() {
        // Test standard rounding and formatting
        assertEquals("TZS 250,000", CurrencyUtils.formatTzs(250000.0))
        assertEquals("TZS 1,500,000", CurrencyUtils.formatTzs(1500000.0))

        // Test floating-point artifact elimination
        assertEquals("TZS 2,333", CurrencyUtils.formatTzs(2333.3333333333335))

        // Test zero and edge cases
        assertEquals("TZS 0", CurrencyUtils.formatTzs(0.0))
        assertEquals("TZS 0", CurrencyUtils.formatTzs(-500.0))

        // Test per-unit calculation formatting
        assertEquals("TZS 25,000 / unit", CurrencyUtils.formatPerUnitPrice(100000.0, 4))
    }

    @Test
    fun testMarketMapMarkerIsolation() {
        val shopMarker = MarketMapMarker(
            id = "shop_1",
            type = "SHOP",
            name = "Dar Furniture Center",
            category = "Samani",
            area = "Kariakoo",
            latitude = -6.816,
            longitude = 39.280,
            verified = true
        )

        val fundiMarker = MarketMapMarker(
            id = "shop_2",
            type = "FUNDI",
            name = "Fundi Juma Mbao",
            category = "Fundi / Service",
            area = "Kinondoni",
            latitude = -6.780,
            longitude = 39.250,
            verified = true
        )

        val itemMarker = MarketMapMarker(
            id = "item_101",
            type = "ITEM",
            name = "Sofa ya Kisasa",
            category = "Samani",
            price = 450000.0,
            area = "Mikocheni",
            latitude = -6.770,
            longitude = 39.240
        )

        val allMarkers = listOf(shopMarker, fundiMarker, itemMarker)

        // Verify Market Map contains only shops, mafundi, and items (no rooms)
        assertTrue(allMarkers.all { it.type in listOf("SHOP", "FUNDI", "ITEM") })
        assertFalse(allMarkers.any { it.type == "ROOM" })

        // Verify filtering by listing type
        val shopsOnly = allMarkers.filter { it.type == "SHOP" }
        assertEquals(1, shopsOnly.size)
        assertEquals("Dar Furniture Center", shopsOnly.first().name)

        val mafundiOnly = allMarkers.filter { it.type == "FUNDI" }
        assertEquals(1, mafundiOnly.size)
        assertEquals("Fundi Juma Mbao", mafundiOnly.first().name)

        val itemsOnly = allMarkers.filter { it.type == "ITEM" }
        assertEquals(1, itemsOnly.size)
        assertEquals("Sofa ya Kisasa", itemsOnly.first().name)
    }

    @Test
    fun testExpandedBidhaaCategoriesFiltering() {
        val items = listOf(
            Furniture(id = 1L, title = "Kitanda cha Mbao", category = "Vitanda na Magodoro", price = 350000.0),
            Furniture(id = 2L, title = "Kabati la Nguo", category = "Makabati, Meza na Dawati", price = 250000.0),
            Furniture(id = 3L, title = "Pazia la Sebule", category = "Pazia na Mazulia", price = 45000.0),
            Furniture(id = 4L, title = "Jiko la Gesi", category = "Vifaa vya Jikoni", price = 120000.0),
            Furniture(id = 5L, title = "Sinki la Bafuni", category = "Vifaa vya Bafuni na Usafi", price = 80000.0),
            Furniture(id = 6L, title = "TV ya Inch 43", category = "Vifaa vya Umeme vya Ndani", price = 550000.0),
            Furniture(id = 7L, title = "Kiti cha Ofisi", category = "Vifaa vya Ofisi na Fremu", price = 180000.0)
        )

        // Verify "Zote" returns all items
        assertEquals(7, items.size)

        // Verify filtering specific expanded categories
        val beds = items.filter { it.category == "Vitanda na Magodoro" }
        assertEquals(1, beds.size)
        assertEquals("Kitanda cha Mbao", beds.first().title)

        val kitchen = items.filter { it.category == "Vifaa vya Jikoni" }
        assertEquals(1, kitchen.size)
        assertEquals("Jiko la Gesi", kitchen.first().title)

        val electronics = items.filter { it.category == "Vifaa vya Umeme vya Ndani" }
        assertEquals(1, electronics.size)
        assertEquals("TV ya Inch 43", electronics.first().title)
    }

    @Test
    fun testMadukaAndMafundiSeparation() {
        val shopsList = listOf(
            Shop(id = 1L, name = "Kariakoo Furniture Mart", sellerCategory = "Furniture", verified = true),
            Shop(id = 2L, name = "Kinondoni Decor Store", sellerCategory = "Home Decor", verified = false),
            Shop(id = 3L, name = "Fundi Baraka Mbao", sellerCategory = "Fundi / Service", verified = true),
            Shop(id = 4L, name = "Fundi Rashid Umeme", sellerCategory = "Fundi / Service", verified = false)
        )

        val (mafundi, maduka) = shopsList.partition {
            "Fundi / Service".equals(it.sellerCategory, ignoreCase = true) ||
            (it.sellerCategory?.contains("Fundi", ignoreCase = true) == true)
        }

        assertEquals(2, maduka.size)
        assertTrue(maduka.all { it.name.contains("Furniture") || it.name.contains("Decor") })

        assertEquals(2, mafundi.size)
        assertTrue(mafundi.all { it.sellerCategory == "Fundi / Service" })
    }

    @Test
    fun testProductVariantsAndQuantityCalculation() {
        val singleUnit = ProductVariant(id = "v1", name = "Kiti Kimoja", packSize = 1, unit = "pcs", price = 50000.0, stockQuantity = 10)
        val bundlePack = ProductVariant(id = "v2", name = "Seti ya Viti 4", packSize = 4, unit = "pcs", price = 180000.0, stockQuantity = 3)

        val item = Furniture(
            id = 10L,
            title = "Kiti cha Mbao cha Kula",
            price = 50000.0,
            stockQuantity = 10,
            variants = listOf(singleUnit, bundlePack)
        )

        assertEquals(2, item.variants.size)

        // Single unit calculations
        val singleQty = 2
        val singleTotal = singleUnit.price * singleQty
        assertEquals(100000.0, singleTotal)
        assertEquals("TZS 100,000", CurrencyUtils.formatTzs(singleTotal))

        // Bundle calculation
        val bundleQty = 1
        val bundleTotal = bundlePack.price * bundleQty
        assertEquals(180000.0, bundleTotal)
        assertEquals("TZS 180,000", CurrencyUtils.formatTzs(bundleTotal))
        assertEquals("TZS 45,000 / unit", CurrencyUtils.formatPerUnitPrice(bundlePack.price, bundlePack.packSize))
    }

    @Test
    fun testFurnitureSellerRoleAndRegistrationFactory() {
        val seller = User(id = 42L, name = "Amani", email = "amani@shop.tz", role = "furniture_seller", businessName = "Amani Woodworks")
        val tenant = User(id = 43L, name = "Juma", email = "juma@mail.tz", role = "tenant")
        val admin = User(id = 44L, name = "Admin", email = "admin@roomify.tz", role = "ADMIN")

        assertTrue(seller.isFurnitureSeller())
        assertTrue(seller.canManageMarketplace())
        assertFalse(tenant.isFurnitureSeller())
        assertFalse(tenant.canManageMarketplace())
        assertTrue(admin.canManageMarketplace())

        val req = RegisterRequest.createFurnitureSeller(
            name = "Amani",
            email = "amani@shop.tz",
            password = "StrongPassword1!",
            phone = "0712345678",
            businessName = "Amani Woodworks",
            locationArea = "Sinza"
        )
        assertTrue(req.isFurnitureSeller())
        assertEquals("furniture_seller", req.role)
        assertEquals("Amani Woodworks", req.businessName)
        assertEquals("Sinza", req.locationArea)
    }

    @Test
    fun testMapLocationResolutionForRegistration() {
        val resolved = PlaceSuggestionEngine.resolveLocationDetails(
            AddressResult(
                address = "Sinza Mori",
                latitude = -6.7824,
                longitude = 39.2341,
                formattedAddress = "Sinza Mori, Ubungo, Dar es Salaam, Tanzania"
            )
        )

        assertEquals("Sinza Mori", resolved.area)
        assertEquals("Sinza Mori", resolved.villageOrStreet)
        assertEquals("Sinza Mori", resolved.ward)
        assertEquals("Ubungo", resolved.district)
        assertEquals("Dar es Salaam", resolved.region)
        assertEquals(-6.7824, resolved.latitude)
        assertEquals(39.2341, resolved.longitude)

        val ownerReq = RegisterRequest.createOwner(
            name = "Neema",
            email = "neema@owner.tz",
            password = "StrongPassword1!",
            businessName = "Neema Homes",
            phone = "0712000111",
            nidaNumber = "19900101-12345-00001-10",
            localAuthorityName = "Mwenyekiti Ali",
            localAuthorityPhone = "0713000222",
            localAuthorityArea = resolved.area,
            localAuthorityVillage = resolved.villageOrStreet,
            localAuthorityWard = resolved.ward,
            localAuthorityDistrict = resolved.district,
            localAuthorityRegion = resolved.region,
            latitude = resolved.latitude,
            longitude = resolved.longitude
        )

        assertEquals("owner", ownerReq.role)
        assertEquals("Sinza Mori", ownerReq.localAuthorityArea)
        assertEquals("Ubungo", ownerReq.localAuthorityDistrict)
        assertEquals("Dar es Salaam", ownerReq.localAuthorityRegion)
        assertEquals(-6.7824, ownerReq.latitude)
        assertEquals(39.2341, ownerReq.longitude)
    }

    @Test
    fun testSeasonalCalendarFallbackAndThemeResolution() {
        val christmas = SeasonalCalendarFallback.getBuiltInCampaignForDate(12, 24)
        assertNotNull(christmas)
        assertEquals("CHRISTMAS", christmas.themeKey)

        val newYearDec = SeasonalCalendarFallback.getBuiltInCampaignForDate(12, 31)
        assertNotNull(newYearDec)
        assertEquals("NEW_YEAR", newYearDec.themeKey)

        val newYearJan = SeasonalCalendarFallback.getBuiltInCampaignForDate(1, 2)
        assertNotNull(newYearJan)
        assertEquals("NEW_YEAR", newYearJan.themeKey)

        val valentine = SeasonalCalendarFallback.getBuiltInCampaignForDate(2, 14)
        assertNotNull(valentine)
        assertEquals("VALENTINE", valentine.themeKey)

        val studentIntake = SeasonalCalendarFallback.getBuiltInCampaignForDate(10, 1)
        assertNotNull(studentIntake)
        assertEquals("STUDENT_INTAKE", studentIntake.themeKey)

        val blackFriday = SeasonalCalendarFallback.getBuiltInCampaignForDate(11, 25)
        assertNotNull(blackFriday)
        assertEquals("BLACK_FRIDAY", blackFriday.themeKey)

        val offSeason = SeasonalCalendarFallback.getBuiltInCampaignForDate(6, 15)
        assertNull(offSeason)

        assertEquals(SeasonalTheme.CHRISTMAS, SeasonalTheme.fromKey("christmas"))
        assertEquals(SeasonalTheme.NEW_YEAR, SeasonalTheme.fromKey("NEW_YEAR"))
        assertEquals(SeasonalTheme.CUSTOM, SeasonalTheme.fromKey("UNKNOWN_HOLIDAY"))
    }

    @Test
    fun testSeasonalCampaignPriorityAndPlacementResolution() {
        val lowPrioritySplash = PromoCampaign(
            id = 1L,
            title = "General Splash",
            themeKey = "CUSTOM",
            placement = "SPLASH",
            priority = 20,
            active = true
        )
        val highPrioritySplash = PromoCampaign(
            id = 2L,
            title = "Eid Splash Celebration",
            themeKey = "EID",
            placement = "SPLASH",
            priority = 150,
            active = true
        )
        val pausedCampaign = PromoCampaign(
            id = 3L,
            title = "Paused Campaign",
            themeKey = "BLACK_FRIDAY",
            placement = "ALL",
            priority = 999,
            active = false
        )

        val splashWinner = SeasonalCalendarFallback.resolveEffectiveCampaign(
            remoteCampaigns = listOf(lowPrioritySplash, highPrioritySplash, pausedCampaign),
            placement = "SPLASH",
            month = 6,
            dayOfMonth = 15
        )
        assertNotNull(splashWinner)
        assertEquals(2L, splashWinner.id)
        assertEquals("EID", splashWinner.themeKey)

        // Placement mismatch falls back to calendar date
        val marketFallback = SeasonalCalendarFallback.resolveEffectiveCampaign(
            remoteCampaigns = listOf(highPrioritySplash, pausedCampaign),
            placement = "FURNITURE_MARKET",
            month = 12,
            dayOfMonth = 24
        )
        assertNotNull(marketFallback)
        assertEquals("CHRISTMAS", marketFallback.themeKey)
    }

    @Test
    fun testGoogleAuthRoleSelectionDeserializationAndRequest() {
        val json = Json { ignoreUnknownKeys = true; isLenient = true }
        val payload = """
            {
              "success": false,
              "requiresRoleSelection": true,
              "email": "user@gmail.com",
              "name": "Neema User",
              "message": "Please select your exact account role"
            }
        """.trimIndent()

        val response = json.decodeFromString<AuthResponse>(payload)
        assertFalse(response.success)
        assertTrue(response.requiresRoleSelection)
        assertEquals("user@gmail.com", response.email)
        assertEquals("Neema User", response.name)

        val ownerGoogleReq = GoogleRegisterRequest(
            idToken = "token-123",
            role = "owner",
            phone = "0712345678",
            businessName = "Neema Homes",
            nidaNumber = "19900101-12345-00001-10",
            localAuthorityName = "Mwenyekiti Ali",
            localAuthorityPhone = "0713000111",
            localAuthorityArea = "Sinza",
            localAuthorityVillage = "Sinza Mori"
        )
        assertEquals("owner", ownerGoogleReq.role)
        assertEquals("Neema Homes", ownerGoogleReq.businessName)

        val sellerGoogleReq = GoogleRegisterRequest(
            idToken = "token-456",
            role = "furniture_seller",
            phone = "0715000222",
            businessName = "Dar Woodworks",
            locationArea = "Kariakoo"
        )
        assertEquals("furniture_seller", sellerGoogleReq.role)
        assertEquals("Kariakoo", sellerGoogleReq.locationArea)
    }

    @Test
    fun testNormalUsersCannotAccessFurniturePostingControls() {
        val guest: User? = null
        val tenant = User(id = 1L, name = "Asha", email = "asha@mail.tz", role = "TENANT")
        val owner = User(id = 2L, name = "Musa", email = "musa@mail.tz", role = "OWNER")
        val dalali = User(id = 3L, name = "Bakari", email = "bakari@mail.tz", role = "DALALI")
        val seller = User(id = 4L, name = "Neema", email = "neema@shop.tz", role = "FURNITURE_SELLER")
        val admin = User(id = 5L, name = "Admin", email = "admin@roomify.tz", role = "ADMIN")
        val superAdmin = User(id = 6L, name = "Root", email = "root@roomify.tz", role = "SUPER_ADMIN")

        assertFalse(guest?.canManageMarketplace() == true)
        assertFalse(tenant.canManageMarketplace())
        assertFalse(owner.canManageMarketplace())
        assertFalse(dalali.canManageMarketplace())

        assertTrue(seller.canManageMarketplace())
        assertTrue(admin.canManageMarketplace())
        assertTrue(superAdmin.canManageMarketplace())
    }

    @Test
    fun testRequiresGoogleRoleSelectionPreservesPreferredRoleAndErrorState() {
        val pending = org.com.auth.AuthState.RequiresGoogleRoleSelection(
            idToken = "tok-seller",
            email = "seller@gmail.com",
            name = "Neema Seller",
            preferredRole = "furniture_seller"
        )
        assertEquals("furniture_seller", pending.preferredRole)
        assertFalse(pending.isSubmitting)
        assertNull(pending.errorMessage)

        val failed = pending.copy(isSubmitting = false, errorMessage = "Email already registered. Please login instead.")
        assertEquals("furniture_seller", failed.preferredRole)
        assertEquals("Email already registered. Please login instead.", failed.errorMessage)
    }

    @Test
    fun testFundiRoleRegistrationAndMarketMarkerOwnership() {
        val fundi = User(
            id = 99L,
            name = "Fundi Hamza",
            email = "hamza@fundi.tz",
            role = "FUNDI",
            businessName = "Hamza Electricals",
            locationArea = "Kinondoni"
        )
        val aliasFundi = User(id = 100L, name = "Asha", email = "asha@service.tz", role = "service_assistant")
        val seller = User(id = 101L, name = "Juma", email = "juma@shop.tz", role = "FURNITURE_SELLER")

        assertEquals(UserRole.FUNDI, fundi.userRole)
        assertEquals(UserRole.FUNDI, aliasFundi.userRole)
        assertTrue(fundi.isFundi())
        assertTrue(aliasFundi.isFundi())
        assertTrue(fundi.canManageFundiWorkspace())
        assertTrue(fundi.canManageMarketplace())
        assertFalse(fundi.isFurnitureSeller())
        assertFalse(seller.isFundi())
        assertFalse(seller.canManageFundiWorkspace())

        val req = RegisterRequest.createFundi(
            name = "Fundi Hamza",
            email = "hamza@fundi.tz",
            password = "StrongPassword1!",
            phone = "0712999888",
            businessName = "Hamza Electricals",
            locationArea = "Kinondoni",
            latitude = -6.78,
            longitude = 39.26
        )
        assertTrue(req.isFundi())
        assertEquals("fundi", req.role)
        assertEquals("Hamza Electricals", req.businessName)
        assertEquals("Kinondoni", req.locationArea)

        val fundiMarker = MarketMapMarker(
            id = "shop_77",
            type = "FUNDI",
            name = "Hamza Electricals",
            category = "Fundi Umeme (Electrical)",
            area = "Kinondoni",
            latitude = -6.78,
            longitude = 39.26,
            shopId = 77L,
            sellerUserId = 99L,
            verified = true
        )
        assertEquals(99L, fundiMarker.sellerUserId)
        assertEquals(77L, fundiMarker.shopId)
    }
}
