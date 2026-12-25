package org.com.model

import kotlinx.serialization.Serializable

enum class ServiceRequestStatus {
    REQUESTED,
    ACCEPTED,
    IN_PROGRESS,
    COMPLETED,
    DECLINED,
    CANCELLED;

    companion object {
        fun fromString(value: String?): ServiceRequestStatus {
            return entries.firstOrNull { it.name.equals(value?.trim(), ignoreCase = true) }
                ?: REQUESTED
        }
    }
}

@Serializable
data class FundiRateCardItem(
    val id: Long = 0L,
    val title: String = "",
    val description: String = "",
    val price: Double = 0.0,
    val category: String = ""
)

@Serializable
data class FundiListing(
    val shopId: Long = 0L,
    val fundiUserId: Long? = null,
    val name: String = "",
    val category: String = "",
    val description: String? = null,
    val address: String? = null,
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val contactPhone: String? = null,
    val whatsappPhone: String? = null,
    val logoUrl: String? = null,
    val images: List<String> = emptyList(),
    val verified: Boolean = false,
    val rating: Double = 0.0,
    val ratingCount: Int = 0,
    val distanceKm: Double? = null,
    val rateCards: List<FundiRateCardItem> = emptyList()
)

@Serializable
data class ServiceRequest(
    val id: Long = 0L,
    val clientUserId: Long = 0L,
    val fundiUserId: Long = 0L,
    val shopId: Long? = null,
    val serviceCategory: String = "",
    val description: String = "",
    val address: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val preferredDate: String? = null,
    val photoUrls: List<String> = emptyList(),
    val status: String = "REQUESTED",
    val quotedPrice: Double? = null,
    val agreedPrice: Double? = null,
    val counterOfferNote: String? = null,
    val declineReason: String? = null,
    val quickRequestGroupId: String? = null,
    val clientConfirmed: Boolean = false,
    val rating: Int? = null,
    val ratingComment: String? = null,
    val ratedAt: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null,
    val completedAt: String? = null,
    val clientName: String? = null,
    val clientPhone: String? = null,
    val fundiName: String? = null,
    val fundiPhone: String? = null,
    val fundiWhatsappPhone: String? = null,
    val shopName: String? = null,
    val fundiVerified: Boolean = false,
    val fundiRating: Double = 0.0,
    val fundiRatingCount: Int = 0
) {
    val parsedStatus: ServiceRequestStatus
        get() = ServiceRequestStatus.fromString(status)
}

@Serializable
data class ServiceRequestCreatePayload(
    val fundiUserId: Long? = null,
    val shopId: Long? = null,
    val serviceCategory: String,
    val description: String,
    val address: String,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val preferredDate: String? = null,
    val photoUrls: List<String> = emptyList(),
    val quotedPrice: Double? = null,
    val quickRequest: Boolean = false
)

@Serializable
data class ServiceRequestPriceBody(
    val agreedPrice: Double? = null
)

@Serializable
data class ServiceRequestCounterOfferBody(
    val price: Double,
    val note: String? = null
)

@Serializable
data class ServiceRequestReasonBody(
    val reason: String? = null
)

@Serializable
data class ServiceRequestRateBody(
    val rating: Int,
    val comment: String? = null
)
