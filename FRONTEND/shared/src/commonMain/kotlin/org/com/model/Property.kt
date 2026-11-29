package org.com.model

import kotlinx.serialization.Serializable

@Serializable
data class Property(
    val id: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val address: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val ownerId: Long? = null,
    val ownerName: String? = null,
    val contactPhone: String? = null,
    val contactEmail: String? = null,
    val propertyType: String = "SINGLE_ROOM",
    val region: String? = null,
    val district: String? = null,
    val mtaa: String? = null,
    val distanceFromRoad: Double? = null,
    val rentAdvanceMonths: Int? = 6,
    val hasViewingFee: Boolean? = false,
    val facilitationFee: Double? = 0.0,
    val ownerAuthorized: Boolean? = false,
    val status: String? = "AVAILABLE",
    val hasVideo: Boolean = false,
    val hasContract: Boolean = false,
    val videoUrl: String? = null,
    val contractUrl: String? = null,
    val images: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val rules: List<String> = emptyList(),
    val units: List<Room> = emptyList(),
    val totalUnits: Int = units.size,
    val availableUnitsCount: Int = units.count { it.isAvailable && it.status.equals("AVAILABLE", ignoreCase = true) },
    val reservedUnitsCount: Int = units.count { it.status.equals("RESERVED", ignoreCase = true) },
    val rentedUnitsCount: Int = units.count { it.status.equals("RENTED", ignoreCase = true) },
    val pendingUnitsCount: Int = units.count { it.status.equals("PENDING", ignoreCase = true) }
)
