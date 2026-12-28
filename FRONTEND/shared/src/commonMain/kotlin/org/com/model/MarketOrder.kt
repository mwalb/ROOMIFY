package org.com.model

import kotlinx.serialization.Serializable
import org.com.util.CurrencyUtils

@Serializable
data class MarketOrder(
    val id: Long? = null,
    val userId: Long? = null,
    val itemType: String = "PRODUCT", // "PRODUCT" or "MOVE_IN_KIT"
    val itemId: String? = null,
    val itemTitle: String,
    val supplierName: String? = null,
    val supplierPhone: String? = null,
    val quantity: Int = 1,
    val unitPriceTzs: Double,
    val totalPriceTzs: Double,
    val buyerName: String,
    val buyerPhone: String,
    val deliveryArea: String,
    val deliveryNote: String? = null,
    val status: String = "PENDING_PAYMENT",
    val paymentProvider: String? = null,
    val paymentPhone: String? = null,
    val referenceNumber: String? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
) {
    val formattedTotalPrice: String
        get() = CurrencyUtils.formatTzs(totalPriceTzs)

    val formattedUnitPrice: String
        get() = CurrencyUtils.formatTzs(unitPriceTzs)
}

@Serializable
data class MarketCheckoutRequest(
    val orderId: Long? = null,
    val itemType: String = "PRODUCT",
    val itemId: String? = null,
    val itemTitle: String,
    val supplierName: String? = null,
    val supplierPhone: String? = null,
    val quantity: Int = 1,
    val unitPriceTzs: Double,
    val buyerName: String,
    val buyerPhone: String,
    val deliveryArea: String,
    val deliveryNote: String? = null,
    val provider: String,
    val phone: String
)

@Serializable
data class MarketCheckoutResponseData(
    val order: MarketOrder? = null,
    val payment: Payment? = null,
    val referenceNumber: String? = null
)

@Serializable
data class MarketCheckoutResult(
    val success: Boolean,
    val order: MarketOrder? = null,
    val payment: Payment? = null,
    val referenceNumber: String? = null,
    val errorMessage: String? = null
)
