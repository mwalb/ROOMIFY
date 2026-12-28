package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.com.i18n.RoomifyStrings
import org.com.network.ApiClient
import org.com.ui.PlaceSuggestionEngine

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
    @SerialName("deliveryTerms")
    val deliveryTerms: String? = null,
    @SerialName("openingHours")
    val openingHours: String? = null,
    @SerialName("payoutProvider")
    val payoutProvider: String? = null,
    @SerialName("payoutPhone")
    val payoutPhone: String? = null,
    @SerialName("payoutName")
    val payoutName: String? = null,
    @SerialName("tinNumber")
    val tinNumber: String? = null,
    @SerialName("mtaa")
    val mtaa: String? = null,
    @SerialName("freeDelivery")
    val freeDelivery: Boolean = false,
    @SerialName("assemblyIncluded")
    val assemblyIncluded: Boolean = false,
    @SerialName("payOnDelivery")
    val payOnDelivery: Boolean = false,
    @SerialName("installmentsAccepted")
    val installmentsAccepted: Boolean = false,
    @SerialName("portfolioImages")
    val portfolioImages: List<String> = emptyList(),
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

    val fullPortfolioUrls: List<String>
        get() = (portfolioImages + images).filter { it.isNotBlank() }.distinct().map { getFullUrl(it) }

    val isPhysicalVerified: Boolean
        get() = verified && latitude != 0.0 && longitude != 0.0

    val resolvedMtaa: String
        get() = mtaa?.trim()?.takeIf { it.isNotEmpty() }
            ?: PlaceSuggestionEngine.resolveLocationDetails(address, address, latitude, longitude).area
                .takeIf { it.isNotBlank() && !it.equals("Dar es Salaam, Tanzania", true) }
            ?: displayLocation

    fun getFullUrl(path: String): String = ApiClient.resolveUrl(path)

    val displayLocation: String
        get() = PlaceSuggestionEngine.resolvePlaceName(address, latitude, longitude)

    fun buildWhatsAppUrl(strings: RoomifyStrings, isFundi: Boolean): String? {
        val rawPhone = whatsappPhone?.ifBlank { contactPhone } ?: contactPhone
        if (rawPhone.isNullOrBlank()) return null
        val cleanPhone = cleanPhoneForWhatsApp(rawPhone)
        if (cleanPhone.isBlank()) return null
        val ref = "RMF-S${id ?: "0"}"
        val msg = strings.formatWhatsAppShopInquiry(
            name = name.ifBlank { if (isFundi) strings.craftsmenAndServices else strings.shops },
            area = resolvedMtaa,
            isFundi = isFundi,
            reference = ref
        )
        return "https://wa.me/$cleanPhone?text=${encodeQueryValue(msg)}"
    }
}
