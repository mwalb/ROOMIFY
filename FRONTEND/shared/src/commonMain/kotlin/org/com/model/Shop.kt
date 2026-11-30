package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.com.network.ApiClient

@Serializable
data class Shop(
    @SerialName("id")
    val id: Long? = null,
    @SerialName("name")
    val name: String = "",
    @SerialName("description")
    val description: String = "",
    @SerialName("address")
    val address: String? = null,
    @SerialName("latitude")
    val latitude: Double = 0.0,
    @SerialName("longitude")
    val longitude: Double = 0.0,
    @SerialName("contactPhone")
    val contactPhone: String? = null,
    @SerialName("whatsappPhone")
    val whatsappPhone: String? = null,
    @SerialName("contactEmail")
    val contactEmail: String? = null,
    @SerialName("websiteUrl")
    val websiteUrl: String? = null,
    @SerialName("sellerCategory")
    val sellerCategory: String? = "Furniture",
    @SerialName("ownerId")
    val ownerId: Long? = null,
    @SerialName("verified")
    val verified: Boolean = false,
    @SerialName("sellerPlan")
    val sellerPlan: String? = "FREE_TIER",
    @SerialName("planExpiresAt")
    val planExpiresAt: String? = null,
    @SerialName("listingQuota")
    val listingQuota: Int = 5,

    @SerialName("deliveryAvailable")
    val deliveryAvailable: Boolean = true,
    @SerialName("storePickup")
    val storePickup: Boolean = true,
    @SerialName("rating")
    val rating: Double = 0.0,
    @SerialName("ratingCount")
    val ratingCount: Int = 0,

    @SerialName("viewsCount")
    val viewsCount: Long = 0,
    @SerialName("whatsappClicks")
    val whatsappClicks: Long = 0,
    @SerialName("callClicks")
    val callClicks: Long = 0,
    @SerialName("inquiriesCount")
    val inquiriesCount: Long = 0,

    @SerialName("images")
    val images: List<String> = emptyList(),
    @SerialName("logoUrl")
    val logoUrl: String? = null,
    @SerialName("videoUrl")
    val videoUrl: String? = null,
    @SerialName("hasVideo")
    val hasVideo: Boolean = false,
    @SerialName("createdAt")
    val createdAt: String? = null
) {
    val firstImageUrl: String?
        get() = images.firstOrNull()?.let { getFullUrl(it) }

    val fullImageUrls: List<String>
        get() = images.map { getFullUrl(it) }

    fun getFullUrl(path: String): String = ApiClient.resolveUrl(path)

    val displayLocation: String
        get() = org.com.ui.PlaceSuggestionEngine.resolvePlaceName(address, latitude, longitude)
}
