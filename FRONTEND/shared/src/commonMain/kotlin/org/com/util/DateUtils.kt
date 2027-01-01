package org.com.util

private val MonthNames = arrayOf(
    "Jan", "Feb", "Mar", "Apr", "May", "Jun",
    "Jul", "Aug", "Sep", "Oct", "Nov", "Dec"
)

/**
 * Standardized Date and Time Formatting Utilities for Roomify.
 * Ensures consistent date presentation across all portals and user flows.
 */

/**
 * Formats a date string into standard `dd MMM yyyy` format (e.g., `01 Dec 2026`).
 * Timezone-safe for date-only values and ISO timestamps.
 */
fun formatDate(value: String?, fallback: String = "—"): String {
    if (value.isNullOrBlank()) return fallback

    try {
        val trimmed = value.trim()
        val datePart = when {
            trimmed.contains('T') -> trimmed.substringBefore('T').trim()
            trimmed.contains(' ') -> trimmed.substringBefore(' ').trim()
            else -> trimmed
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
    } catch (_: Exception) {
        // Fallthrough to fallback
    }

    return fallback
}

/**
 * Formats a timestamp into `dd MMM yyyy, HH:mm` format (e.g., `01 Dec 2026, 14:30`).
 */
fun formatDateTime(value: String?, fallback: String = "—"): String {
    if (value.isNullOrBlank()) return fallback

    try {
        val formattedDate = formatDate(value, "")
        if (formattedDate.isEmpty()) return fallback

        val timePart = extractTimePart(value)
        return if (timePart.isNotEmpty()) {
            "$formattedDate, $timePart"
        } else {
            formattedDate
        }
    } catch (_: Exception) {
        // Fallthrough to fallback
    }

    return fallback
}

/**
 * Formats a timestamp into `HH:mm` time format (e.g., `14:30`).
 */
fun formatTime(value: String?, fallback: String = "—"): String {
    if (value.isNullOrBlank()) return fallback

    try {
        val timePart = extractTimePart(value)
        if (timePart.isNotEmpty()) {
            return timePart
        }
    } catch (_: Exception) {
        // Fallthrough to fallback
    }

    return fallback
}

/**
 * Formats relative time with an absolute-date fallback.
 */
fun formatRelativeTime(value: String?, fallback: String = "—"): String {
    if (value.isNullOrBlank()) return fallback
    // Use formatDateTime for consistent display
    return formatDateTime(value, fallback)
}

/**
 * Formats a start and end date into a readable range (e.g., `01 Dec 2026 – 01 Dec 2027`).
 */
fun formatDateRange(start: String?, end: String?, fallback: String = "—"): String {
    val startStr = formatDate(start, "")
    val endStr = formatDate(end, "")

    return when {
        startStr.isNotEmpty() && endStr.isNotEmpty() -> "$startStr – $endStr"
        startStr.isNotEmpty() -> "From $startStr"
        endStr.isNotEmpty() -> "Until $endStr"
        else -> fallback
    }
}

/**
 * Backward-compatible helper for booking dates.
 */
fun formatBookingDate(rawDate: String?): String {
    return formatDate(rawDate, fallback = "Not specified")
}

/**
 * Formats a chat bubble timestamp as `HH:mm` (e.g., `14:05`),
 * falling back cleanly if the raw value is already short or empty.
 */
fun formatChatBubbleTime(value: String?): String {
    if (value.isNullOrBlank() || value.equals("now", ignoreCase = true)) {
        val nowTime = extractTimePart(currentLocalIsoTimestamp())
        return nowTime.ifEmpty { "Just now" }
    }
    val timePart = extractTimePart(value)
    if (timePart.isNotEmpty()) return timePart
    val trimmed = value.trim()
    return if (trimmed.length <= 8 && trimmed.contains(':')) trimmed else trimmed.take(10)
}

/**
 * Formats a chat calendar day divider (e.g., `Today` or `01 Jan 2027`).
 */
fun formatChatDayLabel(value: String?): String {
    if (value.isNullOrBlank()) return ""
    val formatted = formatDate(value, "")
    if (formatted.isEmpty()) return ""
    val todayFormatted = formatDate(currentLocalIsoTimestamp(), "")
    return if (todayFormatted.isNotEmpty() && formatted == todayFormatted) "Today" else formatted
}

/**
 * Formats a conversation preview timestamp (shows `HH:mm` for today, else `dd MMM, HH:mm`).
 */
fun formatConversationTime(value: String?): String {
    if (value.isNullOrBlank()) return ""
    val timePart = extractTimePart(value)
    val datePart = formatDate(value, "")
    val todayPart = formatDate(currentLocalIsoTimestamp(), "")
    return when {
        datePart.isNotEmpty() && datePart == todayPart && timePart.isNotEmpty() -> timePart
        datePart.isNotEmpty() && timePart.isNotEmpty() -> "${datePart.substringBeforeLast(' ')}, $timePart"
        timePart.isNotEmpty() -> timePart
        datePart.isNotEmpty() -> datePart
        else -> value.trim()
    }
}

private fun extractTimePart(raw: String): String {
    val trimmed = raw.trim()
    val timeSegment = when {
        trimmed.contains('T') -> trimmed.substringAfter('T').substringBefore('Z').substringBefore('+')
        trimmed.contains(' ') -> trimmed.substringAfter(' ')
        else -> trimmed
    }

    if (timeSegment.contains(':')) {
        val parts = timeSegment.split(':')
        if (parts.size >= 2) {
            val hour = parts[0].toIntOrNull()
            val min = parts[1].toIntOrNull()
            if (hour != null && min != null && hour in 0..23 && min in 0..59) {
                return "${hour.toString().padStart(2, '0')}:${min.toString().padStart(2, '0')}"
            }
        }
    }

    return ""
}
