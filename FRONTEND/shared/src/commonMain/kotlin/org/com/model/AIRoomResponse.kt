package org.com.model

import kotlinx.serialization.Serializable

@Serializable
data class LayoutVariation(
    val id: String = "layout_1",
    val name: String = "Layout 1",
    val imageUrl: String = "",
    val description: String? = null
)

@Serializable
data class AIRoomResponse(
    val generatedImageUrl: String? = null,
    val recommendation: String? = null,
    val style: String? = null,
    val layouts: List<LayoutVariation> = emptyList()
)
