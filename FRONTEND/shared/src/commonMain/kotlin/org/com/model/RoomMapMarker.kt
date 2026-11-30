package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class RoomMapMarker(
    @SerialName("id")
    val id: String = "",
    @SerialName("latitude")
    val latitude: Double = 0.0,
    @SerialName("longitude")
    val longitude: Double = 0.0,
    @SerialName("startingRent")
    val startingRent: Double = 0.0,
    @SerialName("category")
    val category: String = "",
    @SerialName("availableUnitCount")
    val availableUnitCount: Int = 1,
    @SerialName("markerType")
    val markerType: String = "SINGLE", // SINGLE, BUILDING, CLUSTER
    @SerialName("title")
    val title: String? = null,
    @SerialName("address")
    val address: String? = null,
    @SerialName("roomId")
    val roomId: Long? = null,
    @SerialName("buildingId")
    val buildingId: Long? = null,
    @SerialName("roomIds")
    val roomIds: List<Long> = emptyList()
)
