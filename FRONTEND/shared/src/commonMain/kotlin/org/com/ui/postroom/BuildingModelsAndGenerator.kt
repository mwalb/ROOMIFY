package org.com.ui.postroom

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonPrimitive
import org.com.model.Room

val BUILDING_ROOM_CATEGORIES = listOf(
    "Single Room",
    "Self-Contained",
    "Room & Sitting Room",
    "Apartment",
    "House",
    "Office / Frame"
)

enum class UploadItemStatus { PENDING, UPLOADING, DONE, FAILED }

data class UploadProgressItem(
    val key: String,
    val label: String,
    val status: UploadItemStatus = UploadItemStatus.PENDING,
    val error: String? = null
)

data class FloorRoomTypeEntry(
    val id: String,
    val category: String = "Single Room",
    val count: Int = 1,
    val monthlyRent: String = "" // Empty by default — never invent a fake rent
)

data class BuildingFloorSpec(
    val floorNumber: Int = 1,
    val unitPrefix: String = "",
    val roomTypes: List<FloorRoomTypeEntry> = listOf(
        FloorRoomTypeEntry(
            id = "f1_t1",
            category = "Single Room",
            count = 1,
            monthlyRent = ""
        )
    )
)

/**
 * Per-category details configured once per room type used in a building (or single room)
 * and applied strictly to units matching that category.
 */
data class CategoryDetails(
    // Single Room
    val singleRoomSharedToiletRatio: String = "1:2",
    val singleRoomElectricity: String = "Shared LUKU",
    val singleRoomGateCurfew: String = "No Curfew",
    val singleRoomWaterSource: String = "DAWASA",
    val singleRoomLandlordOnPremises: Boolean = false,

    // Self-Contained
    val selfContainedIndependentLuku: Boolean = true,
    val selfContainedTilesAndGypsum: Boolean = true,
    val selfContainedWardrobe: Boolean = false,
    val selfContainedWaterBackup: Boolean = true,
    val selfContainedIsFenced: Boolean = true,
    val selfContainedParking: Boolean = false,

    // Room & Sitting Room
    val roomSittingIndependentLuku: Boolean = true,
    val roomSittingSeparateKitchen: Boolean = true,
    val roomSittingToiletsCount: String = "1",
    val roomSittingIsFenced: Boolean = true,
    val roomSittingParking: Boolean = false,

    // Apartment
    val apartmentBedrooms: String = "2",
    val apartmentBathrooms: String = "1",
    val apartmentFurnishing: String = "Unfurnished",
    val apartmentServiceChargesIncluded: Boolean = false,
    val apartmentGenerator: Boolean = false,
    val apartmentSecurity: Boolean = true,
    val apartmentAirConditioning: Boolean = false,

    // House
    val houseBedrooms: String = "3",
    val houseMasterBedrooms: String = "1",
    val houseIsStandalone: Boolean = true,
    val houseServantQuarter: Boolean = false,
    val houseParkingCapacity: String = "2",
    val houseIndependentLuku: Boolean = true,

    // Office / Frame
    val officeSpaceType: String = "Frame",
    val officeElectricityPhase: String = "Single Phase",
    val officeFacesMainRoad: Boolean = true,
    val officePrivateToilet: Boolean = false,
    val officePriceIncludesTax: Boolean = false
) {
    fun roomsCountFor(category: String): Int = when (category) {
        "Single Room", "Self-Contained", "Office / Frame" -> 1
        "Room & Sitting Room" -> 2
        "Apartment" -> (apartmentBedrooms.toIntOrNull() ?: 2).coerceAtLeast(1)
        "House" -> (houseBedrooms.toIntOrNull() ?: 3).coerceAtLeast(1)
        else -> 1
    }

    fun bathroomsCountFor(category: String): Int = when (category) {
        "Single Room" -> 0
        "Self-Contained" -> 1
        "Room & Sitting Room" -> (roomSittingToiletsCount.toIntOrNull() ?: 1).coerceAtLeast(1)
        "Apartment" -> (apartmentBathrooms.toIntOrNull() ?: 1).coerceAtLeast(1)
        "House" -> (houseMasterBedrooms.toIntOrNull() ?: 1).coerceAtLeast(1)
        "Office / Frame" -> if (officePrivateToilet) 1 else 0
        else -> 1
    }

    fun toConstraintsMap(category: String, amenities: Set<String> = emptySet()): Map<String, JsonElement> {
        val map = mutableMapOf<String, JsonElement>()
        when (category) {
            "Single Room" -> {
                map["sharedToiletRatio"] = JsonPrimitive(singleRoomSharedToiletRatio.ifBlank { "1:2" })
                map["electricityArrangement"] = JsonPrimitive(singleRoomElectricity.ifBlank { "Shared LUKU" })
                map["waterSource"] = JsonPrimitive(singleRoomWaterSource.ifBlank { "DAWASA" })
                map["gateCurfew"] = JsonPrimitive(singleRoomGateCurfew.ifBlank { "No Curfew" })
                map["landlordOnPremises"] = JsonPrimitive(singleRoomLandlordOnPremises)
            }
            "Self-Contained" -> {
                map["independentLuku"] = JsonPrimitive(selfContainedIndependentLuku)
                map["tilesAndGypsum"] = JsonPrimitive(selfContainedTilesAndGypsum)
                map["wardrobe"] = JsonPrimitive(selfContainedWardrobe)
                map["waterBackup"] = JsonPrimitive(selfContainedWaterBackup)
                map["isFenced"] = JsonPrimitive(selfContainedIsFenced)
                map["parkingAvailable"] = JsonPrimitive(selfContainedParking)
            }
            "Room & Sitting Room" -> {
                map["independentLuku"] = JsonPrimitive(roomSittingIndependentLuku)
                map["separateKitchen"] = JsonPrimitive(roomSittingSeparateKitchen)
                map["toiletsCount"] = JsonPrimitive((roomSittingToiletsCount.toIntOrNull() ?: 1).coerceAtLeast(1))
                map["isFenced"] = JsonPrimitive(roomSittingIsFenced)
                map["parkingAvailable"] = JsonPrimitive(roomSittingParking)
            }
            "Apartment" -> {
                val beds = (apartmentBedrooms.toIntOrNull() ?: 2).coerceAtLeast(1)
                val baths = (apartmentBathrooms.toIntOrNull() ?: 1).coerceAtLeast(1)
                map["bedroomsCount"] = JsonPrimitive(beds)
                map["bathroomsCount"] = JsonPrimitive(baths)
                map["furnishingStatus"] = JsonPrimitive(apartmentFurnishing.ifBlank { "Unfurnished" })
                map["serviceChargesIncluded"] = JsonPrimitive(apartmentServiceChargesIncluded || "Service Charges" in amenities)
                map["generator"] = JsonPrimitive(apartmentGenerator || "Standby Generator" in amenities)
                map["security"] = JsonPrimitive(apartmentSecurity || "24/7 Security Guard" in amenities)
                map["airConditioning"] = JsonPrimitive(apartmentAirConditioning || "AC" in amenities)
            }
            "House" -> {
                val beds = (houseBedrooms.toIntOrNull() ?: 3).coerceAtLeast(1)
                val master = (houseMasterBedrooms.toIntOrNull() ?: 1).coerceIn(0, beds)
                val parking = (houseParkingCapacity.toIntOrNull() ?: 2).coerceAtLeast(0)
                map["bedroomsCount"] = JsonPrimitive(beds)
                map["masterBedroomsCount"] = JsonPrimitive(master)
                map["isStandalone"] = JsonPrimitive(houseIsStandalone)
                map["servantQuarter"] = JsonPrimitive(houseServantQuarter)
                map["parkingCapacity"] = JsonPrimitive(parking)
                map["independentLuku"] = JsonPrimitive(houseIndependentLuku)
            }
            "Office / Frame" -> {
                map["spaceType"] = JsonPrimitive(officeSpaceType.ifBlank { "Frame" })
                map["electricityPhase"] = JsonPrimitive(officeElectricityPhase.ifBlank { "Single Phase" })
                map["facesMainRoad"] = JsonPrimitive(officeFacesMainRoad)
                map["privateToilet"] = JsonPrimitive(officePrivateToilet)
                map["priceIncludesTax"] = JsonPrimitive(officePriceIncludesTax)
            }
        }
        return map
    }
}

/**
 * Single deterministic generator for all building units.
 * Replaces the two competing legacy flows (reconcileBuildingUnits vs FloorConfig/RoomTemplate).
 */
object BuildingUnitGenerator {

    fun formatUnitNumber(floorNumber: Int, roomIndexOneBased: Int, prefix: String): String {
        val cleanPrefix = prefix.trim()
        val floor = floorNumber.coerceAtLeast(1)
        val idx = roomIndexOneBased.coerceAtLeast(1)
        val numericPart = if (idx < 100) {
            (floor * 100 + idx).toString()
        } else {
            "$floor$idx"
        }
        return "$cleanPrefix$numericPart"
    }

    fun resizeFloors(
        currentFloors: List<BuildingFloorSpec>,
        targetFloorCount: Int
    ): List<BuildingFloorSpec> {
        val safeCount = targetFloorCount.coerceIn(1, 30)
        val byFloor = currentFloors.associateBy { it.floorNumber }
        return (1..safeCount).map { floorNum ->
            byFloor[floorNum] ?: BuildingFloorSpec(
                floorNumber = floorNum,
                unitPrefix = "",
                roomTypes = listOf(
                    FloorRoomTypeEntry(
                        id = "f${floorNum}_t1",
                        category = "Single Room",
                        count = 1,
                        monthlyRent = ""
                    )
                )
            )
        }
    }

    fun copyFloor1ToAllFloors(floors: List<BuildingFloorSpec>): List<BuildingFloorSpec> {
        val floor1 = floors.firstOrNull { it.floorNumber == 1 } ?: floors.firstOrNull() ?: return floors
        return floors.map { floor ->
            if (floor.floorNumber == floor1.floorNumber) {
                floor
            } else {
                floor.copy(
                    unitPrefix = floor1.unitPrefix,
                    roomTypes = floor1.roomTypes.mapIndexed { idx, entry ->
                        entry.copy(id = "f${floor.floorNumber}_t${idx + 1}")
                    }
                )
            }
        }
    }

    fun generateUnits(
        buildingName: String,
        floors: List<BuildingFloorSpec>,
        advanceMonths: Int,
        existingUnits: List<Room>
    ): List<Room> {
        val titlePrefix = buildingName.trim().ifBlank { "Building" }
        val existingByKey = existingUnits.associateBy { (it.floorNumber ?: 1) to (it.unitNumber ?: "") }
        val result = mutableListOf<Room>()

        floors.sortedBy { it.floorNumber }.forEach { floor ->
            var roomIndex = 1
            floor.roomTypes.forEach { entry ->
                val rentVal = entry.monthlyRent.trim().replace(",", "").toDoubleOrNull() ?: 0.0
                val count = entry.count.coerceAtLeast(0)
                repeat(count) {
                    val unitNum = formatUnitNumber(floor.floorNumber, roomIndex, floor.unitPrefix)
                    val existing = existingByKey[floor.floorNumber to unitNum]
                    if (existing != null) {
                        result.add(
                            existing.copy(
                                title = "$titlePrefix - $unitNum (${entry.category})",
                                unitNumber = unitNum,
                                floorNumber = floor.floorNumber,
                                category = entry.category,
                                propertyType = entry.category,
                                price = if (rentVal > 0.0) rentVal else existing.price,
                                rentAdvanceMonths = advanceMonths
                            )
                        )
                    } else {
                        result.add(
                            Room(
                                title = "$titlePrefix - $unitNum (${entry.category})",
                                unitNumber = unitNum,
                                floorNumber = floor.floorNumber,
                                category = entry.category,
                                propertyType = entry.category,
                                price = rentVal,
                                rentAdvanceMonths = advanceMonths,
                                status = "AVAILABLE",
                                isAvailable = true
                            )
                        )
                    }
                    roomIndex++
                }
            }
        }
        return result
    }

    fun distinctCategories(
        floors: List<BuildingFloorSpec>,
        units: List<Room>
    ): List<String> {
        val fromUnits = units.mapNotNull { it.category?.takeIf { c -> c.isNotBlank() } ?: it.propertyType?.takeIf { c -> c.isNotBlank() } }
        val fromFloors = floors.flatMap { f -> f.roomTypes.filter { it.count > 0 }.map { it.category } }
        return (fromUnits + fromFloors).distinct()
    }
}
