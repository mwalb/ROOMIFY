package org.com.model

import kotlinx.serialization.Serializable

@Serializable
data class ItemPhotoSpec(
    val url: String = "",
    val label: String = ""
)

@Serializable
data class AIRoomRequest(
    val sourceImageUrl: String,
    val furniture: List<String>,
    val style: String,
    val roomWidth: Double? = null,
    val roomLength: Double? = null,
    val ceilingHeight: Double? = null,
    val additionalInstructions: String? = null,
    val mode: String? = "auto",
    val variations: Int? = 3,
    val itemPhotos: List<ItemPhotoSpec> = emptyList()
)
