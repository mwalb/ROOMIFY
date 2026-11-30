package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.com.network.ApiClient

@Serializable
data class ProductVariant(
    @SerialName("id")
    val id: String = "",
    @SerialName("name")
    val name: String = "",
    @SerialName("packSize")
    val packSize: Int = 1,
    @SerialName("unit")
    val unit: String = "pcs",
    @SerialName("price")
    val price: Double = 0.0,
    @SerialName("stockQuantity")
    val stockQuantity: Int = 1
) {
    val formattedPrice: String
        get() = org.com.util.CurrencyUtils.formatTzs(price)

    val perUnitPriceFormatted: String
        get() = org.com.util.CurrencyUtils.formatPerUnitPrice(price, packSize)
}

@Serializable
data class Furniture(
    @SerialName("id")
    val id: Long? = null,
    @SerialName("title")
    val title: String = "",
    @SerialName("description")
    val description: String = "",
    @SerialName("price")
    val price: Double = 0.0,
    @SerialName("category")
    val category: String = "",
    @SerialName("conditionStatus")
    val condition: String = "", // NEW, USED
    @SerialName("postedBy")
    val postedBy: Long? = null,
    @SerialName("ownerName")
    val ownerName: String? = null,
    @SerialName("contactPhone")
    val contactPhone: String? = null,
    @SerialName("whatsappPhone")
    val whatsappPhone: String? = null,
    @SerialName("contactEmail")
    val contactEmail: String? = null,
    @SerialName("latitude")
    val latitude: Double = 0.0,
    @SerialName("longitude")
    val longitude: Double = 0.0,
    @SerialName("address")
    val address: String? = null,
    @SerialName("images")
    val images: List<String> = emptyList(),
    @SerialName("shopId")
    val shopId: Long? = null,
    @SerialName("videoUrl")
    val videoUrl: String? = null,
    @SerialName("hasVideo")
    val hasVideo: Boolean = false,
    @SerialName("createdAt")
    val createdAt: String? = null,
    @SerialName("status")
    val status: String = "AVAILABLE", // AVAILABLE, SOLD

    @SerialName("stockQuantity")
    val stockQuantity: Int = 5,
    @SerialName("variants")
    val variants: List<ProductVariant> = emptyList(),

    // Monetization & Analytics
    @SerialName("promotionStatus")
    val promotionStatus: String? = "NONE", // NONE, PENDING_PAYMENT, FEATURED_BOOSTED, EXPIRED
    @SerialName("boostExpiresAt")
    val boostExpiresAt: String? = null,
    @SerialName("boosted")
    val isBoosted: Boolean = false,

    @SerialName("viewsCount")
    val viewsCount: Long = 0,
    @SerialName("whatsappClicks")
    val whatsappClicks: Long = 0,
    @SerialName("callClicks")
    val callClicks: Long = 0,
    @SerialName("inquiriesCount")
    val inquiriesCount: Long = 0,

    @SerialName("verifiedSeller")
    val verifiedSeller: Boolean = false,
    @SerialName("sellerPlan")
    val sellerPlan: String? = "FREE_TIER"
) {
    val formattedPrice: String
        get() = org.com.util.CurrencyUtils.formatTzs(price)

    val firstImageUrl: String?
        get() = images.firstOrNull()?.let { getFullUrl(it) }

    val fullImageUrls: List<String>
        get() = images.map { getFullUrl(it) }

    fun getFullUrl(path: String): String = ApiClient.resolveUrl(path)

    val displayLocation: String
        get() = org.com.ui.PlaceSuggestionEngine.resolvePlaceName(address, latitude, longitude)
}
