package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.com.i18n.RoomifyStrings
import org.com.network.ApiClient
import org.com.ui.PlaceSuggestionEngine
import org.com.util.CurrencyUtils

internal fun encodeQueryValue(value: String): String {
    val sb = StringBuilder()
    for (byte in value.encodeToByteArray()) {
        val c = byte.toInt() and 0xFF
        val isUnreserved =
            (c in 'a'.code..'z'.code) ||
                (c in 'A'.code..'Z'.code) ||
                (c in '0'.code..'9'.code) ||
                c == '-'.code || c == '_'.code || c == '.'.code || c == '~'.code
        if (isUnreserved) {
            sb.append(c.toChar())
        } else if (c == ' '.code) {
            sb.append("%20")
        } else {
            val hex = c.toString(16).uppercase().padStart(2, '0')
            sb.append('%').append(hex)
        }
    }
    return sb.toString()
}

internal fun cleanPhoneForWhatsApp(raw: String): String {
    val digits = raw.filter { it.isDigit() }
    return when {
        digits.startsWith("0") && digits.length >= 10 -> "255" + digits.drop(1)
        else -> digits
    }
}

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
        get() = CurrencyUtils.formatTzs(price)

    val perUnitPriceFormatted: String
        get() = CurrencyUtils.formatPerUnitPrice(price, packSize)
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
    val sellerPlan: String? = "FREE_TIER",

    // Localized Tanzanian & East African Marketplace Fields
    @SerialName("supplyType")
    val supplyType: String? = null, // READY_MADE, CUSTOM_FUNDI, USED_MOVING_OUT
    @SerialName("leadTime")
    val leadTime: String? = null,
    @SerialName("materialType")
    val materialType: String? = null,
    @SerialName("priceMode")
    val priceMode: String = "FIXED", // FIXED, NEGOTIABLE, STARTING_FROM
    @SerialName("mtaa")
    val mtaa: String? = null,
    @SerialName("deliveryMode")
    val deliveryMode: String = "BUYER_COVERS", // FREE_DELIVERY, BUYER_COVERS
    @SerialName("assemblyIncluded")
    val assemblyIncluded: Boolean = false,
    @SerialName("recommendedTransport")
    val recommendedTransport: String? = null, // BAJAJI, GUTA, KIRIKUU
    @SerialName("payOnDelivery")
    val payOnDelivery: Boolean = false,
    @SerialName("installmentsAccepted")
    val installmentsAccepted: Boolean = false,
    @SerialName("physicalLocationVerified")
    val physicalLocationVerified: Boolean = false
) {
    val formattedPrice: String
        get() = CurrencyUtils.formatTzs(price)

    val firstImageUrl: String?
        get() = images.firstOrNull()?.let { getFullUrl(it) }

    val fullImageUrls: List<String>
        get() = images.map { getFullUrl(it) }

    fun getFullUrl(path: String): String = ApiClient.resolveUrl(path)

    val displayLocation: String
        get() = PlaceSuggestionEngine.resolvePlaceName(address, latitude, longitude)

    val effectiveSupplyType: String
        get() {
            val raw = supplyType?.trim()?.uppercase().orEmpty()
            if (raw in listOf("READY_MADE", "CUSTOM_FUNDI", "USED_MOVING_OUT")) return raw
            val cond = condition.trim().uppercase()
            return when {
                cond.contains("USED") || cond.contains("ZILIZOTUMIKA") || cond.contains("KUHAMA") -> "USED_MOVING_OUT"
                cond.contains("CUSTOM") || cond.contains("SERVICE") || cond.contains("ODA") -> "CUSTOM_FUNDI"
                else -> "READY_MADE"
            }
        }

    val effectivePriceMode: String
        get() = when (priceMode.trim().uppercase()) {
            "NEGOTIABLE" -> "NEGOTIABLE"
            "STARTING_FROM" -> "STARTING_FROM"
            else -> "FIXED"
        }

    val isFreeDelivery: Boolean
        get() = deliveryMode.equals("FREE_DELIVERY", ignoreCase = true)

    val isPhysicalVerified: Boolean
        get() = physicalLocationVerified || (verifiedSeller && latitude != 0.0 && longitude != 0.0)

    val resolvedMtaa: String
        get() = mtaa?.trim()?.takeIf { it.isNotEmpty() }
            ?: PlaceSuggestionEngine.resolveLocationDetails(address, address, latitude, longitude).area
                .takeIf { it.isNotBlank() && !it.equals("Dar es Salaam, Tanzania", true) }
            ?: displayLocation

    val effectiveRecommendedTransport: String
        get() {
            val raw = recommendedTransport?.trim()?.uppercase().orEmpty()
            if (raw in listOf("BAJAJI", "GUTA", "KIRIKUU")) return raw
            val text = "${category.lowercase()} ${title.lowercase()}"
            return when {
                text.contains("kitanda") || text.contains("bed") ||
                    text.contains("kabati") || text.contains("wardrobe") ||
                    text.contains("sofa") || text.contains("fridge") ||
                    text.contains("friji") || text.contains("dinning") ||
                    text.contains("dining") || text.contains("tv stand") -> "KIRIKUU"
                text.contains("meza") || text.contains("table") ||
                    text.contains("dawati") || text.contains("desk") ||
                    text.contains("godoro") || text.contains("mattress") ||
                    text.contains("kiti") || text.contains("chair") ||
                    text.contains("jiko") || text.contains("cooker") -> "GUTA"
                else -> "BAJAJI"
            }
        }

    fun formatLocalizedPrice(strings: RoomifyStrings, amountOverride: Double? = null): String {
        val base = CurrencyUtils.formatTzs(amountOverride ?: price)
        return when (effectivePriceMode) {
            "STARTING_FROM" -> strings.formatStartingFrom(base)
            else -> base
        }
    }

    fun buildWhatsAppUrl(
        strings: RoomifyStrings,
        quantity: Int = 1,
        variantName: String? = null
    ): String? {
        val rawPhone = whatsappPhone?.ifBlank { contactPhone } ?: contactPhone
        if (rawPhone.isNullOrBlank()) return null
        val cleanPhone = cleanPhoneForWhatsApp(rawPhone)
        if (cleanPhone.isBlank()) return null
        val ref = "RMF-${id ?: "MKT"}"
        val priceLabel = formatLocalizedPrice(strings)
        val priceModeLabel = when (effectivePriceMode) {
            "NEGOTIABLE" -> strings.priceModeNegotiable
            "STARTING_FROM" -> strings.priceModeStartingFrom
            else -> strings.priceModeFixed
        }
        val variantPart = if (!variantName.isNullOrBlank()) " ($variantName)" else ""
        val qtyPart = if (quantity > 1) " x$quantity" else ""
        val message = strings.formatWhatsAppProductInquiry(
            ownerName = ownerName?.ifBlank { strings.appName } ?: strings.appName,
            title = "$title$variantPart$qtyPart",
            price = "$priceLabel ($priceModeLabel)",
            area = resolvedMtaa,
            reference = ref
        )
        return "https://wa.me/$cleanPhone?text=${encodeQueryValue(message)}"
    }
}
