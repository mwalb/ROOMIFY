package org.com.ui

import org.com.model.Room

fun normalizeRoomStatusKey(status: String?): String {
    return when (status?.trim()?.uppercase()) {
        "PENDING", "IN_PROCESS", "IN PROCESS", "PROCESSING", "RESERVED" -> "PENDING"
        "RENTED", "OCCUPIED", "BOOKED", "UNAVAILABLE", "TAKEN" -> "RENTED"
        else -> "AVAILABLE"
    }
}

fun extractNaturalUnitNumber(unitNumber: String?, title: String? = null): Int {
    val candidate = unitNumber?.trim().takeIf { !it.isNullOrBlank() }
        ?: title?.substringAfterLast(" - ")?.trim()
        ?: return Int.MAX_VALUE
    val digits = Regex("\\d+").find(candidate)?.value?.toIntOrNull()
    return digits ?: Int.MAX_VALUE
}

fun sortBulkyBuildingRooms(rooms: List<Room>): List<Room> {
    return rooms.sortedWith(
        compareBy<Room>(
            {
                when (normalizeRoomStatusKey(it.status)) {
                    "AVAILABLE" -> 0
                    "PENDING" -> 1
                    else -> 2
                }
            },
            { it.floorNumber ?: Int.MAX_VALUE },
            { extractNaturalUnitNumber(it.unitNumber, it.title) },
            { it.unitNumber?.trim()?.lowercase() ?: "" },
            { it.id ?: Long.MAX_VALUE }
        )
    )
}

fun formatBulkyUnitTitle(room: Room, index: Int): String {
    val unitNum = room.unitNumber?.trim().orEmpty()
    val rawTitle = room.title?.trim().orEmpty()
    if (unitNum.isNotEmpty()) {
        val suffix = rawTitle.substringAfterLast(" - ", "").trim()
        return if (suffix.isNotEmpty() && !suffix.equals("Unit $unitNum", ignoreCase = true) && !suffix.equals(unitNum, ignoreCase = true)) {
            "Unit $unitNum • $suffix"
        } else {
            "Unit $unitNum"
        }
    }
    if (rawTitle.isNotEmpty()) {
        val suffix = rawTitle.substringAfterLast(" - ", "").trim()
        return if (rawTitle.contains(" - ") && suffix.isNotEmpty()) suffix else rawTitle
    }
    return "Room #${room.id ?: (index + 1)}"
}

fun formatBulkyUnitChip(room: Room, index: Int): String {
    val unitNum = room.unitNumber?.trim().orEmpty()
    return if (unitNum.isNotEmpty()) "U-$unitNum" else "#${index + 1}"
}
