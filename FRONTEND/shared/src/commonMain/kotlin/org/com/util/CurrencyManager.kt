package org.com.util

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlin.math.roundToLong

enum class Currency {
    TZS, USD
}

object CurrencyManager {
    var selectedCurrency by mutableStateOf(Currency.TZS)
    val currentCurrency: Currency get() = selectedCurrency
    var tzsPerUsd: Double = 2650.0

    private fun safeRate(): Double = if (tzsPerUsd.isFinite() && tzsPerUsd > 0.0) tzsPerUsd else 2650.0

    fun setCurrency(currency: Currency, persistence: org.com.i18n.LocalizationPersistence? = null) {
        selectedCurrency = currency
        persistence?.saveCurrency(currency.name)
    }

    fun formatPrice(amountTzs: Double, currency: Currency = selectedCurrency): String =
        formatPrice(if (!amountTzs.isFinite() || amountTzs <= 0.0) 0L else amountTzs.roundToLong(), currency)

    fun formatPrice(amountTzs: Long, currency: Currency = selectedCurrency): String {
        if (amountTzs <= 0) {
            return if (currency == Currency.USD) "$0" else "TZS 0"
        }
        return when (currency) {
            Currency.TZS -> "TZS ${formatWithCommas(amountTzs)}"
            Currency.USD -> {
                val rawUsd = amountTzs / safeRate()
                val usdVal = if (!rawUsd.isFinite() || rawUsd <= 0.0) 0L else rawUsd.roundToLong()
                "$${formatWithCommas(usdVal)}"
            }
        }
    }

    fun formatCompactNumber(value: Double): String {
        if (!value.isFinite() || value <= 0.0) return "0"
        fun trimZero(num: Double): String {
            if (!num.isFinite()) return "0"
            val rounded = kotlin.math.round(num * 10.0) / 10.0
            return if (rounded % 1.0 == 0.0) rounded.toLong().toString() else rounded.toString()
        }
        return when {
            value >= 1_000_000.0 -> "${trimZero(value / 1_000_000.0)}M"
            value >= 1_000.0 -> "${trimZero(value / 1_000.0)}k"
            else -> kotlin.math.round(value).toLong().toString()
        }
    }

    fun formatCompactMapPrice(amountTzs: Double, currency: Currency = selectedCurrency): String =
        formatCompactMapPrice(if (!amountTzs.isFinite() || amountTzs <= 0.0) 0L else amountTzs.roundToLong(), currency)

    fun formatCompactMapPrice(amountTzs: Long, currency: Currency = selectedCurrency): String {
        if (amountTzs <= 0) {
            return if (currency == Currency.USD) "$0" else "0"
        }
        return when (currency) {
            Currency.TZS -> formatCompactNumber(amountTzs.toDouble())
            Currency.USD -> "$${formatCompactNumber(amountTzs / safeRate())}"
        }
    }

    fun formatCompactMapRange(minTzs: Double, maxTzs: Double, currency: Currency = selectedCurrency): String =
        formatCompactMapRange(
            if (!minTzs.isFinite() || minTzs <= 0.0) 0L else minTzs.roundToLong(),
            if (!maxTzs.isFinite() || maxTzs <= 0.0) 0L else maxTzs.roundToLong(),
            currency
        )

    fun formatCompactMapRange(minTzs: Long, maxTzs: Long, currency: Currency = selectedCurrency): String {
        val minStr = formatCompactMapPrice(minTzs, currency)
        val maxStr = formatCompactMapPrice(maxTzs, currency)
        return if (minStr == maxStr) minStr else "$minStr–$maxStr"
    }

    fun convertTzsToActive(amountTzs: Double, currency: Currency = selectedCurrency): Double {
        if (!amountTzs.isFinite()) return 0.0
        return when (currency) {
            Currency.TZS -> amountTzs
            Currency.USD -> amountTzs / safeRate()
        }
    }

    fun convertActiveToTzs(amountActive: Double, currency: Currency = selectedCurrency): Double {
        if (!amountActive.isFinite()) return 0.0
        return when (currency) {
            Currency.TZS -> amountActive
            Currency.USD -> amountActive * safeRate()
        }
    }

    fun formatWithCommas(value: Long): String {
        return value.toString()
            .reversed()
            .chunked(3)
            .joinToString(",")
            .reversed()
    }
}

class CurrencyVisualTransformation : VisualTransformation {
    override fun filter(text: AnnotatedString): TransformedText {
        val originalText = text.text
        if (originalText.isEmpty()) {
            return TransformedText(text, OffsetMapping.Identity)
        }

        val digits = originalText.filter { it.isDigit() }
        if (digits.isEmpty()) {
            return TransformedText(AnnotatedString(""), OffsetMapping.Identity)
        }

        val formatted = digits.reversed().chunked(3).joinToString(",").reversed()

        val offsetMapping = object : OffsetMapping {
            override fun originalToTransformed(offset: Int): Int {
                val clampedOffset = offset.coerceIn(0, digits.length)
                if (clampedOffset == 0) return 0
                val digitsBefore = clampedOffset
                val totalDigits = digits.length
                val digitsFromRight = totalDigits - digitsBefore
                val totalCommas = if (totalDigits > 0) (totalDigits - 1) / 3 else 0
                val commasFromRight = if (digitsFromRight > 0) digitsFromRight / 3 else 0
                val commasBefore = totalCommas - commasFromRight
                return (clampedOffset + commasBefore).coerceIn(0, formatted.length)
            }

            override fun transformedToOriginal(offset: Int): Int {
                val clampedOffset = offset.coerceIn(0, formatted.length)
                var digitsCount = 0
                for (i in 0 until clampedOffset) {
                    if (formatted[i].isDigit()) {
                        digitsCount++
                    }
                }
                return digitsCount.coerceIn(0, digits.length)
            }
        }

        return TransformedText(AnnotatedString(formatted), offsetMapping)
    }
}

@Composable
fun CurrencySwitcherPill(
    modifier: Modifier = Modifier
) {
    val persistence = org.com.i18n.rememberLocalizationPersistence()
    androidx.compose.runtime.LaunchedEffect(persistence) {
        val saved = persistence.getCurrency()
        if (!saved.isNullOrBlank()) {
            CurrencyManager.selectedCurrency = if (saved.equals("USD", ignoreCase = true)) Currency.USD else Currency.TZS
        }
    }

    val currentCurrency = CurrencyManager.selectedCurrency
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = Color(0xFFF1F5F9),
        border = BorderStroke(1.dp, Color(0xFFCBD5E1))
    ) {
        Row(
            modifier = Modifier.padding(2.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            CurrencyOptionButton(
                text = "TZS",
                isSelected = currentCurrency == Currency.TZS,
                onClick = { CurrencyManager.setCurrency(Currency.TZS, persistence) }
            )
            CurrencyOptionButton(
                text = "USD",
                isSelected = currentCurrency == Currency.USD,
                onClick = { CurrencyManager.setCurrency(Currency.USD, persistence) }
            )
        }
    }
}

@Composable
private fun CurrencyOptionButton(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier.clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = if (isSelected) Color(0xFF1A237E) else Color.Transparent
    ) {
        Text(
            text = text,
            fontSize = 12.sp,
            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
            color = if (isSelected) Color.White else Color(0xFF64748B),
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
        )
    }
}

@Composable
fun ApproxCurrencyNote(
    modifier: Modifier = Modifier
) {
    if (CurrencyManager.selectedCurrency == Currency.USD) {
        Text(
            text = "Approx. converted from TZS",
            fontSize = 11.sp,
            fontWeight = FontWeight.Normal,
            color = Color(0xFF64748B),
            modifier = modifier
        )
    }
}
