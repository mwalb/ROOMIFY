package org.com.util

import kotlin.math.roundToLong

object CurrencyUtils {
    /**
     * Formats monetary amounts cleanly as TZS without floating-point artifacts.
     * Example: 250000.0 -> "TZS 250,000"
     * Example: 2333.3333333333335 -> "TZS 2,333"
     */
    fun formatTzs(amount: Double): String {
        if (amount <= 0) return "TZS 0"
        val rounded = amount.roundToLong()
        val formattedNumber = rounded.toString()
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed()
        return "TZS $formattedNumber"
    }

    /**
     * Formats per-unit price calculations cleanly.
     */
    fun formatPerUnitPrice(totalAmount: Double, quantity: Int): String {
        if (quantity <= 0) return formatTzs(0.0)
        val perUnit = totalAmount / quantity
        return "${formatTzs(perUnit)} / unit"
    }
}
