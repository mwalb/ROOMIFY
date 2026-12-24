package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class PromoCampaign(
    val id: Long? = null,
    val title: String = "",
    val subtitle: String? = null,
    val badgeText: String? = null,
    val ctaLabel: String? = null,
    val targetRoute: String? = null,
    val targetCategory: String? = null,
    val imageUrl: String? = null,
    val themeKey: String = "CUSTOM",
    val primaryHex: String? = null,
    val accentHex: String? = null,
    val placement: String = "ALL",
    val recurrenceType: String = "NONE",
    val startMonthDay: String? = null,
    val endMonthDay: String? = null,
    val startAt: String? = null,
    val endAt: String? = null,
    val priority: Int = 10,
    val active: Boolean = true,
    @SerialName("impressionsCount")
    val impressionsCount: Long = 0,
    @SerialName("clicksCount")
    val clicksCount: Long = 0,
    val createdBy: Long? = null,
    val createdAt: String? = null,
    val updatedAt: String? = null
)

enum class SeasonalTheme(val key: String, val label: String) {
    CHRISTMAS("CHRISTMAS", "Christmas"),
    NEW_YEAR("NEW_YEAR", "New Year"),
    EID("EID", "Eid Celebration"),
    VALENTINE("VALENTINE", "Seasonal Florals"),
    STUDENT_INTAKE("STUDENT_INTAKE", "Back to Campus"),
    BLACK_FRIDAY("BLACK_FRIDAY", "Black Friday"),
    CUSTOM("CUSTOM", "Custom Campaign");

    companion object {
        fun fromKey(key: String?): SeasonalTheme {
            val normalized = key?.trim()?.uppercase() ?: return CUSTOM
            return entries.firstOrNull { it.key == normalized } ?: CUSTOM
        }
    }
}
