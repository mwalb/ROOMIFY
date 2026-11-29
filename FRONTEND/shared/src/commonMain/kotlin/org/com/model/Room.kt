package org.com.model

import kotlinx.serialization.Serializable
import org.com.network.ApiClient

@Serializable
data class Room(
    val id: Long? = null,
    val title: String? = null,
    val description: String? = null,
    val propertyType: String? = null,
    val price: Double = 0.0,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val address: String? = null,
    val postedBy: Long? = null,
    val ownerName: String? = null,
    val contactPhone: String? = null,
    val contactEmail: String? = null,
    val roomsCount: Int? = 0,
    val bathroomsCount: Int? = 0,
    val area: Double? = 0.0,
    val status: String? = "AVAILABLE",
    val isAvailable: Boolean? = true,
    val maxGuests: Int? = 1,
    val bookingsCount: Int? = 0,
    val viewCount: Int? = 0,
    val images: List<String> = emptyList(),
    val amenities: List<String> = emptyList(),
    val rules: List<String> = emptyList(),
    val dalaliId: Long? = null,
    val dalaliName: String? = null,
    val commission: Double? = null,
    val listingType: String = "DIRECT_BY_OWNER",
    val facilitationFee: Double? = 0.0,
    val featured: Boolean = false,
    val promoted: Boolean = false,
    val hasVideo: Boolean = false,
    val hasContract: Boolean = false,
    val videoUrl: String? = null,
    val contractUrl: String? = null,
    val propertyId: Long? = null,
    val floorNumber: Int? = null,
    val unitNumber: String? = null,
    val verificationStatus: String = "PENDING",
    val rejectionReason: String? = null,
    val neighbourhoodPlaces: List<String> = emptyList(),
    val rentAdvanceMonths: Int? = 6,
    val roadCondition: String = "LAMI",
    val isFloodSafe: Boolean = true,
    val nearestCampus: String? = null,
    val campusDistanceMinutes: Int? = null,
    val category: String? = null,
    val region: String? = null,
    val district: String? = null,
    val mtaa: String? = null,
    val distanceFromRoad: Double? = null,
    val hasViewingFee: Boolean? = false,
    val ownerAuthorized: Boolean? = false,
    val constraints: Map<String, kotlinx.serialization.json.JsonElement> = emptyMap()
) {
    val effectiveCategory: String
        get() = category ?: propertyType ?: "Single Room"

    val formattedAdvanceRent: String
        get() {
            val months = rentAdvanceMonths ?: 6
            val total = price * (if (months > 0) months else 1)
            val formatted = total.toLong().toString()
                .reversed()
                .chunked(3)
                .joinToString(",")
                .reversed()
            return "$formatted TZS (Miezi $months Mbele)"
        }

    val roadConditionLabel: String
        get() = when (roadCondition.uppercase()) {
            "LAMI" -> "Barabara ya Lami"
            "CHANGARAWE" -> "Changarawe Safi"
            "VUMBI" -> "Barabara ya Vumbi"
            else -> roadCondition
        }
    val isDirectByOwner: Boolean
        get() = dalaliId == null || dalaliId <= 0L || listingType.equals("DIRECT_BY_OWNER", ignoreCase = true)

    val effectiveFacilitationFee: Double
        get() = if (isDirectByOwner) 0.0 else (if ((facilitationFee ?: 0.0) > 0.0) (facilitationFee ?: 0.0) else 10000.0)

    val formattedFacilitationFee: String
        get() = if (effectiveFacilitationFee > 0) {
            val formatted = effectiveFacilitationFee.toLong().toString()
                .reversed()
                .chunked(3)
                .joinToString(",")
                .reversed()
            "$formatted TZS"
        } else "FREE (Direct from Landlord)"

    val formattedPrice: String
        get() = if (price > 0) {
            val formatted = price.toLong().toString()
                .reversed()
                .chunked(3)
                .joinToString(",")
                .reversed()
            "$formatted TZS"
        } else "Price on request"

    val propertySummary: String
        get() = buildString {
            val beds = roomsCount ?: 0
            val baths = bathroomsCount ?: 0
            val a = area ?: 0.0
            if (beds > 0) append("$beds bed")
            if (baths > 0) {
                if (isNotEmpty()) append(" • ")
                append("$baths bath")
            }
            if (a > 0) {
                if (isNotEmpty()) append(" • ")
                append("${a.toInt()} m²")
            }
        }

    val firstImageUrl: String?
        get() = images.firstOrNull()?.let { getFullUrl(it) }

    val fullImageUrls: List<String>
        get() = images.map { getFullUrl(it) }

    fun getFullUrl(path: String): String = ApiClient.resolveUrl(path)

    val displayLocation: String
        get() = org.com.ui.PlaceSuggestionEngine.resolvePlaceName(address, latitude, longitude, neighbourhoodPlaces)

    val locationSummary: String
        get() = displayLocation
}