package org.com.util

import kotlin.math.roundToLong

object CurrencyUtils {
    /**
     * Formats monetary amounts cleanly using CurrencyManager (TZS or USD).
     * Example TZS: 250000.0 -> "TZS 250,000"
     * Example USD: 250000.0 -> "$94"
     */
    fun formatTzs(amount: Double): String {
        return CurrencyManager.formatPrice(amount)
    }

    /**
     * Formats per-unit price calculations cleanly.
     */
    fun formatPerUnitPrice(totalAmount: Double, quantity: Int): String {
        if (quantity <= 0) return formatTzs(0.0)
        val perUnit = totalAmount / quantity
        return "${formatTzs(perUnit)} / unit"
    }

    fun formatCompactMapPrice(amountTzs: Double): String {
        return CurrencyManager.formatCompactMapPrice(amountTzs)
    }

    fun formatCompactMapRange(minTzs: Double, maxTzs: Double): String {
        return CurrencyManager.formatCompactMapRange(minTzs, maxTzs)
    }
}
