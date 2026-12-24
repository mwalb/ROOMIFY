package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import org.com.network.ApiClient

@Serializable
data class MarketMapMarker(
    @SerialName("id")
    val id: String = "",
    @SerialName("type")
    val type: String = "SHOP", // SHOP, FUNDI, ITEM
    @SerialName("name")
    val name: String = "",
    @SerialName("category")
    val category: String = "",
    @SerialName("area")
    val area: String = "",
    @SerialName("latitude")
    val latitude: Double = 0.0,
    @SerialName("longitude")
    val longitude: Double = 0.0,
    @SerialName("price")
    val price: Double = 0.0,
    @SerialName("verified")
    val verified: Boolean = false,
    @SerialName("boosted")
    val boosted: Boolean = false,
    @SerialName("imageUrl")
    val imageUrl: String? = null,
    @SerialName("shopId")
    val shopId: Long? = null,
    @SerialName("sellerUserId")
    val sellerUserId: Long? = null,
    @SerialName("sellerName")
    val sellerName: String? = null,
    @SerialName("contactPhone")
    val contactPhone: String? = null,
    @SerialName("whatsappPhone")
    val whatsappPhone: String? = null
) {
    val formattedPrice: String
        get() = if (price > 0) "TZS ${price.toLong().toString().reversed().chunked(3).joinToString(",").reversed()}" else ""

    val fullImageUrl: String?
        get() = imageUrl?.let { ApiClient.resolveUrl(it) }
}
