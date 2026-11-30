package org.com

import org.com.ui.components.sanitizeAmenityLabel
import org.com.util.formatDate
import kotlin.test.Test
import kotlin.test.assertEquals

class PropertyDetailsRefactorTest {

    @Test
    fun testSanitizeAmenityLabel_RemovesLeadingCheckmarks() {
        assertEquals("Maji ya DAWASA (24/7 Flow)", sanitizeAmenityLabel("✓ Maji ya DAWASA (24/7 Flow)"))
        assertEquals("LUKU ya Kujitegemea", sanitizeAmenityLabel("✔ LUKU ya Kujitegemea"))
        assertEquals("Reserve Water Tank (Simtank)", sanitizeAmenityLabel("Reserve Water Tank (Simtank)"))
        assertEquals("WiFi", sanitizeAmenityLabel("✓ WiFi"))
        assertEquals("", sanitizeAmenityLabel(null))
        assertEquals("", sanitizeAmenityLabel("   "))
    }

    @Test
    fun testDateFormattingAndFallbacks() {
        assertEquals("01 Dec 2026", formatDate("2026-12-01T10:00:00Z", fallback = "Availability date not provided."))
        assertEquals("01 Dec 2026", formatDate("2026-12-01", fallback = "Availability date not provided."))
        assertEquals("Availability date not provided.", formatDate(null, fallback = "Availability date not provided."))
        assertEquals("Availability date not provided.", formatDate("", fallback = "Availability date not provided."))
        assertEquals("Availability date not provided.", formatDate("Invalid Date", fallback = "Availability date not provided."))
    }

    @Test
    fun testDescriptionFallbackLogic() {
        val nullDesc: String? = null
        val emptyDesc = "   "
        val shortDesc = "Short"
        val validDesc = "Spacious modern apartment with master bedroom and parking space."

        fun resolveDescription(desc: String?): String {
            return when {
                desc.isNullOrBlank() || desc.trim().length < 10 -> "No description provided."
                else -> desc.trim()
            }
        }

        assertEquals("No description provided.", resolveDescription(nullDesc))
        assertEquals("No description provided.", resolveDescription(emptyDesc))
        assertEquals("No description provided.", resolveDescription(shortDesc))
        assertEquals(validDesc, resolveDescription(validDesc))
    }
}
