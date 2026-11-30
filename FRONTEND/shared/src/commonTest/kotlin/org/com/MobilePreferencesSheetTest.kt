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
}
