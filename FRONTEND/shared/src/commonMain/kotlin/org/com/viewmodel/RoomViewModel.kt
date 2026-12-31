package org.com.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.com.model.Room
import org.com.network.RoomApi

class RoomViewModel(
    private val roomApi: RoomApi,
    private val scope: CoroutineScope
) {

    var rooms by mutableStateOf<List<Room>>(emptyList())
        private set

    var selectedRoom by mutableStateOf<Room?>(null)
        private set

    var isLoading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set

    var filterType by mutableStateOf<String?>(null)
    var filterArea by mutableStateOf<String?>(null)
    var filterMaxPrice by mutableStateOf<Double?>(null)
    var filterStatus by mutableStateOf<String?>(null)

    var viewedRoomIds by mutableStateOf(setOf<Long>())
        private set

    var savedRoomIds by mutableStateOf(setOf<Long>())
        private set

    val filteredRooms: List<Room>
        get() {
            return rooms.filter { room ->
                val matchesType = filterType.isNullOrBlank() || run {
                    val ft = filterType!!.trim().lowercase()
                    val pt = (room.propertyType ?: "").trim().lowercase()
                    when {
                        ft.contains("single") -> pt.contains("single") || pt == "room" || pt.contains("single room")
                        ft.contains("self-contained") || ft.contains("self contained") -> pt.contains("self-contained") || pt.contains("self contained") || pt.contains("studio") || pt.contains("bedsitter")
                        ft.contains("sitting") || ft.contains("sebule") -> pt.contains("sitting") || pt.contains("sebule")
                        ft.contains("apartment") -> pt.contains("apartment")
                        ft.contains("house") -> pt.contains("house")
                        ft.contains("office") || ft.contains("frame") -> pt.contains("office") || pt.contains("frame") || pt.contains("commercial") || pt.contains("fremu")
                        else -> pt.contains(ft) || ft.contains(pt)
                    }
                }
                
                val matchesArea = filterArea.isNullOrBlank() || 
                    room.address?.contains(filterArea!!, ignoreCase = true) == true || 
                    room.title?.contains(filterArea!!, ignoreCase = true) == true
                
                val matchesPrice = filterMaxPrice == null || room.price <= filterMaxPrice!!
                
                val roomStatusNorm = (room.status ?: "").uppercase().trim()
                val matchesStatus = when (filterStatus?.uppercase()?.trim()) {
                    "AVAILABLE" -> roomStatusNorm == "AVAILABLE"
                    "PENDING", "IN_PROCESS", "IN PROCESS", "PROCESSING", "PROCESSED", "RESERVED" ->
                        roomStatusNorm in setOf("PENDING", "IN_PROCESS", "IN PROCESS", "PROCESSING", "PROCESSED", "RESERVED")
                    "RENTED", "BOOKED", "OCCUPIED" ->
                        roomStatusNorm in setOf("RENTED", "BOOKED", "OCCUPIED")
                    else -> true // ALL
                }

                val isNotSuspended = !room.status.equals("SUSPENDED", ignoreCase = true)
                
                matchesType && matchesArea && matchesPrice && matchesStatus && isNotSuspended
            }
        }

    fun setFilters(type: String?, area: String?, maxPrice: Double?, status: String? = null) {
        filterType = if (type.isNullOrBlank() || type.equals("ALL", ignoreCase = true)) null else type
        filterArea = if (area.isNullOrBlank()) null else area
        filterMaxPrice = maxPrice
        filterStatus = if (status.isNullOrBlank() || status.equals("ALL", ignoreCase = true)) null else status
    }

    fun clearFilters() {
        filterType = null
        filterArea = null
        filterMaxPrice = null
        filterStatus = null
    }

    fun loadRooms() {
        scope.launch {
            isLoading = true
            error = null
            try {
                rooms = roomApi.getAllRooms()
                if (rooms.isEmpty()) {
                    error = "No rooms are currently available."
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                error = e.message ?: "Failed to load rooms"
            } finally {
                isLoading = false
            }
        }
    }

    fun selectRoom(room: Room) {
        selectedRoom = room
        markRoomAsViewed(room.id)
    }

    fun markRoomAsViewed(roomId: Long?) {
        roomId?.let { id -> viewedRoomIds = viewedRoomIds + id }
    }

    fun toggleSavedRoom(roomId: Long?) {
        roomId?.let { id ->
            savedRoomIds = if (savedRoomIds.contains(id)) savedRoomIds - id else savedRoomIds + id
        }
    }

    fun clearSelectedRoom() {
        selectedRoom = null
    }

    fun refreshRooms() {
        loadRooms()
    }
}
