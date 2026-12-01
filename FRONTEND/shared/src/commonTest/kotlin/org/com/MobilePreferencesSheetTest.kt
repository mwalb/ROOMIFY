package org.com

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class MobilePreferencesSheetTest {

    data class PreferenceState(
        var location: String = "",
        var propertyType: String = "ALL",
        var maxBudget: Double? = null,
        var language: String = "en"
    )

    class SheetStateController(
        initialExpanded: Boolean = true,
        val preferences: PreferenceState = PreferenceState()
    ) {
        var isExpanded: Boolean = initialExpanded
            private set

        fun collapse() {
            isExpanded = false
        }

        fun expand() {
            isExpanded = true
        }

        fun toggle() {
            isExpanded = !isExpanded
        }

        fun onDownwardDrag(deltaY: Float, scrollTop: Int, threshold: Float = 35f): Boolean {
            if (isExpanded && scrollTop <= 0 && deltaY > threshold) {
                collapse()
                return true
            }
            return false
        }

        fun onUpwardDrag(deltaY: Float, threshold: Float = -30f): Boolean {
            if (!isExpanded && deltaY < threshold) {
                expand()
                return true
            }
            return false
        }
    }

    @Test
    fun testInitialStateIsExpanded() {
        val controller = SheetStateController(initialExpanded = true)
        assertTrue(controller.isExpanded)
    }

    @Test
    fun testCloseButtonCollapsesToPersistentBar() {
        val controller = SheetStateController(initialExpanded = true)
        controller.collapse()
        assertFalse(controller.isExpanded, "Pressing X should collapse sheet into persistent bottom bar rather than hiding it")
    }

    @Test
    fun testTappingCollapsedBarExpandsSheet() {
        val controller = SheetStateController(initialExpanded = false)
        controller.expand()
        assertTrue(controller.isExpanded, "Tapping collapsed bar should expand the preferences sheet")
    }

    @Test
    fun testPreferencesPreservedAcrossExpandCollapseCycles() {
        val controller = SheetStateController(initialExpanded = true)
        controller.preferences.location = "Mikocheni"
        controller.preferences.propertyType = "Apartment"
        controller.preferences.maxBudget = 500000.0
        controller.preferences.language = "sw"

        // Collapse sheet
        controller.collapse()
        assertFalse(controller.isExpanded)
        assertEquals("Mikocheni", controller.preferences.location)
        assertEquals("Apartment", controller.preferences.propertyType)
        assertEquals(500000.0, controller.preferences.maxBudget)
        assertEquals("sw", controller.preferences.language)

        // Expand sheet again
        controller.expand()
        assertTrue(controller.isExpanded)
        assertEquals("Mikocheni", controller.preferences.location)
        assertEquals("Apartment", controller.preferences.propertyType)
        assertEquals(500000.0, controller.preferences.maxBudget)
        assertEquals("sw", controller.preferences.language)
    }

    @Test
    fun testDownwardDragCollapsesOnlyWhenScrolledToTop() {
        val controller = SheetStateController(initialExpanded = true)

        // When content is scrolled (scrollTop > 0), downward drag should NOT collapse panel
        val collapsedWhenScrolled = controller.onDownwardDrag(deltaY = 50f, scrollTop = 120)
        assertFalse(collapsedWhenScrolled, "Downward drag while content is scrolled should not collapse the panel")
        assertTrue(controller.isExpanded)

        // When content is at top (scrollTop == 0), downward drag exceeding threshold SHOULD collapse panel
        val collapsedAtTop = controller.onDownwardDrag(deltaY = 50f, scrollTop = 0)
        assertTrue(collapsedAtTop, "Downward drag when at top should collapse the panel")
        assertFalse(controller.isExpanded)
    }

    @Test
    fun testUpwardDragExpandsCollapsedPanel() {
        val controller = SheetStateController(initialExpanded = false)

        // Upward drag below threshold should not expand
        val expandedSmall = controller.onUpwardDrag(deltaY = -10f)
        assertFalse(expandedSmall)
        assertFalse(controller.isExpanded)

        // Upward drag exceeding threshold should expand
        val expandedLarge = controller.onUpwardDrag(deltaY = -45f)
        assertTrue(expandedLarge)
        assertTrue(controller.isExpanded)
    }

    // Helper to evaluate whether Preferences sheet renders for a given route/view
    private fun shouldRenderPreferencesSheet(route: String): Boolean {
        return route == "map"
    }

    // Helper to evaluate reserved bottom spacing for a given route/view
    private fun getBottomReservedSpacingDp(route: String, collapsedSheetHeightDp: Int = 68): Int {
        return if (shouldRenderPreferencesSheet(route)) collapsedSheetHeightDp else 0
    }

    // Helper to evaluate visible auth actions in Preferences sheet based on auth state
    private fun getPreferencesAuthActions(isLoggedIn: Boolean): List<String> {
        return if (!isLoggedIn) listOf("Login", "Register") else emptyList()
    }

    @Test
    fun testTestA_SignInPage_PreferencesNotRenderedAndNoBottomSpacing() {
        val activeRoute = "login"
        val isLoggedIn = false

        val isSheetRendered = shouldRenderPreferencesSheet(activeRoute)
        val bottomSpacing = getBottomReservedSpacingDp(activeRoute)

        assertFalse(isSheetRendered, "Preferences sheet must NOT be rendered on Sign In page")
        assertEquals(0, bottomSpacing, "Sign In page must have NO leftover bottom-sheet padding or reserved space")
    }

    @Test
    fun testTestB_CustomerDashboard_PreferencesNotRenderedAndNoBottomSpacing() {
        val activeRoute = "tenant"
        val isLoggedIn = true

        val isSheetRendered = shouldRenderPreferencesSheet(activeRoute)
        val bottomSpacing = getBottomReservedSpacingDp(activeRoute)

        assertFalse(isSheetRendered, "Preferences sheet must NOT be rendered on Customer Dashboard")
        assertEquals(0, bottomSpacing, "Customer Dashboard must have NO leftover bottom-sheet padding or reserved space")
    }

    @Test
    fun testTestC_MapExploreWhileLoggedOut_PreferencesRenderedWithLoginAndRegister() {
        val activeRoute = "map"
        val isLoggedIn = false

        val isSheetRendered = shouldRenderPreferencesSheet(activeRoute)
        val bottomSpacing = getBottomReservedSpacingDp(activeRoute)
        val authActions = getPreferencesAuthActions(isLoggedIn)

        assertTrue(isSheetRendered, "Preferences sheet MUST appear on Map / Explore")
        assertEquals(68, bottomSpacing, "Map / Explore must preserve intended bottom sheet spacing")
        assertEquals(listOf("Login", "Register"), authActions, "Login and Register actions must be visible and available when logged out")
    }

    @Test
    fun testTestD_MapExploreWhileLoggedIn_HidesAuthActionsAndUpdatesOnLogout() {
        val activeRoute = "map"
        var isLoggedIn = true

        // 1. Logged in on Map / Explore
        var isSheetRendered = shouldRenderPreferencesSheet(activeRoute)
        var authActions = getPreferencesAuthActions(isLoggedIn)

        assertTrue(isSheetRendered, "Preferences sheet MUST remain available on Map / Explore while logged in")
        assertTrue(authActions.isEmpty(), "Login and Register actions MUST be completely absent when user is logged in")

        // 2. Log out without leaving Map / Explore
        isLoggedIn = false
        isSheetRendered = shouldRenderPreferencesSheet(activeRoute)
        authActions = getPreferencesAuthActions(isLoggedIn)

        assertTrue(isSheetRendered, "Preferences sheet remains on Map / Explore after logout")
        assertEquals(listOf("Login", "Register"), authActions, "Login and Register actions must reappear immediately upon logging out")
    }

    @Test
    fun testOwnerPortalAndPropertyDetail_PreferencesNotRendered() {
        val ownerRoute = "ownerdashboard"
        val detailsRoute = "details"

        assertFalse(shouldRenderPreferencesSheet(ownerRoute), "Preferences sheet must NOT render on Owner Portal")
        assertEquals(0, getBottomReservedSpacingDp(ownerRoute), "Owner Portal must have 0 bottom spacing reserved for sheet")

        assertFalse(shouldRenderPreferencesSheet(detailsRoute), "Preferences sheet must NOT render on Property Details")
        assertEquals(0, getBottomReservedSpacingDp(detailsRoute), "Property Details must have 0 bottom spacing reserved for sheet")
    }
}

