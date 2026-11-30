package org.com.util

private val MonthNames = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

/**
 * Formats ISO date or date-time strings into human-readable `dd MMM yyyy` format.
 * Examples:
 * - `2026-12-01T00:00:00` -> `01 Dec 2026`
 * - `2026-11-30T14:30:00` -> `30 Nov 2026`
 * - `2027-01-05T09:15:00` -> `05 Jan 2027`
 * - `2026-12-01` -> `01 Dec 2026`
 *
 * Handles null, empty, and malformed strings gracefully without crashing.
 * Preserves the exact backend date without timezone shift.
 */
fun formatBookingDate(rawDate: String?): String {
    if (rawDate.isNullOrBlank()) {
        return "Not specified"
    }

    try {
        // Extract date part before 'T' if ISO date-time string
        val datePart = if (rawDate.contains('T')) {
            rawDate.substringBefore('T').trim()
        } else if (rawDate.contains(' ')) {
            rawDate.substringBefore(' ').trim()
        } else {
            rawDate.trim()
        }

        val parts = datePart.split('-')
        if (parts.size >= 3) {
            val year = parts[0].toIntOrNull()
            val month = parts[1].toIntOrNull()
            val day = parts[2].toIntOrNull()

            if (year != null && month != null && day != null && month in 1..12 && day in 1..31) {
                val dayStr = day.toString().padStart(2, '0')
                val monthStr = MonthNames[month - 1]
                return "$dayStr $monthStr $year"
            }
        }
    } catch (e: Exception) {
        // Fallback for unexpected format errors
    }

    return "Not specified"
}
