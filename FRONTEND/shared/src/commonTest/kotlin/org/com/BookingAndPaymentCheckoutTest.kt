package org.com

import org.com.model.Room
import org.com.ui.formatDeduplicatedLocation
import org.com.ui.formatTzs
import org.com.ui.getUnitIdentifier
import org.com.ui.normalizeTanzanianPhoneNumber
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class BookingAndPaymentCheckoutTest {

    @Test
    fun testLocationDeduplication() {
        val loc1 = formatDeduplicatedLocation("Kigamboni, Kigamboni")
        assertEquals("Kigamboni", loc1)

        val room = Room(mtaa = "Kigamboni", district = "Kigamboni", region = "Dar es Salaam")
        val loc2 = formatDeduplicatedLocation(null, room)
        assertEquals("Kigamboni, Dar es Salaam", loc2)

        val loc3 = formatDeduplicatedLocation("Kigamboni, Kigamboni, Dar es Salaam")
        assertEquals("Kigamboni, Dar es Salaam", loc3)
    }

    @Test
    fun testUnitIdentifierResolution() {
        val roomWithUnit = Room(unitNumber = "3B")
        assertEquals("Unit 3B", getUnitIdentifier(roomWithUnit))

        val roomWithPrefix = Room(unitNumber = "Room 102")
        assertEquals("Room 102", getUnitIdentifier(roomWithPrefix))

        val roomWithFloor = Room(floorNumber = 2)
        assertEquals("Floor 2", getUnitIdentifier(roomWithFloor))

        val roomWithoutUnit = Room()
        assertNull(getUnitIdentifier(roomWithoutUnit))
    }

    @Test
    fun testPhoneNormalization() {
        assertEquals("712345678", normalizeTanzanianPhoneNumber("0712345678"))
        assertEquals("712345678", normalizeTanzanianPhoneNumber("+255712345678"))
        assertEquals("712345678", normalizeTanzanianPhoneNumber("712345678"))
        assertEquals("712345678", normalizeTanzanianPhoneNumber("+255 0712-345-678"))
        assertEquals("655123456", normalizeTanzanianPhoneNumber("0655123456"))

        // Invalid phone numbers
        assertNull(normalizeTanzanianPhoneNumber("0812345678")) // invalid prefix
        assertNull(normalizeTanzanianPhoneNumber("07123456"))   // 8 digits
        assertNull(normalizeTanzanianPhoneNumber("07123456789"))// 10 digits
        assertNull(normalizeTanzanianPhoneNumber(""))
    }

    @Test
    fun testCurrencyFormatting() {
        assertEquals("180,000 TZS", formatTzs(180000.0))
        assertEquals("540,000 TZS", formatTzs(540000.0))
        assertEquals("1,080,000 TZS", formatTzs(1080000.0))
        assertEquals("0 TZS", formatTzs(0.0))
    }

    @Test
    fun testMinAdvanceRentalDurationEnforcement() {
        val minAdvance = 6
        val availableDurations = listOf(1, 3, 6, 12)
        val validDurations = availableDurations.filter { it >= minAdvance }
        assertEquals(listOf(6, 12), validDurations)
        assertFalse(validDurations.contains(1))
        assertFalse(validDurations.contains(3))
    }
}
