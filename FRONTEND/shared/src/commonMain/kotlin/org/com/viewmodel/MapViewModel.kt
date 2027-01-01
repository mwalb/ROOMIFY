package org.com.viewmodel

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import org.com.model.Room
import org.com.network.RoomApi
import org.com.network.RoomifyDataCache
import org.com.ui.components.RoomifyImageReloadBus

class MapViewModel(
    private val roomApi: RoomApi,
    private val scope: CoroutineScope
) {

    var rooms by mutableStateOf<List<Room>>(
        RoomifyDataCache.getCachedRooms()
    )
        private set

    var selectedRoom by mutableStateOf<Room?>(
        null
    )
        private set

    var isLoading by mutableStateOf(
        false
    )
        private set

    var error by mutableStateOf<String?>(
        null
    )
        private set

    var filterType by mutableStateOf<String?>(null)
    var filterArea by mutableStateOf<String?>(null)
    var filterMaxPrice by mutableStateOf<Double?>(null)
    var filterStatus by mutableStateOf<String?>(null)

    var shouldFitBounds by mutableStateOf(false)

    var viewedRoomIds by mutableStateOf(setOf<Long>())
        private set

    var savedRoomIds by mutableStateOf(setOf<Long>())
        private set

    val filteredRooms: List<Room>
        get() {
            return rooms.filter { room ->
                val matchesType = filterType.isNullOrBlank() || run {
                    val ft = filterType!!.trim().lowercase()
                    val pt = room.effectiveCategory.trim().lowercase()
                    when {
                        ft.contains("single") -> pt.contains("single") || pt == "room" || pt.contains("single room")
                        ft.contains("self-contained") || ft.contains("self contained") -> pt.contains("self-contained") || pt.contains("self contained") || pt.contains("studio") || pt.contains("bedsitter") || pt.contains("master")
                        ft.contains("sitting") || ft.contains("sebule") -> pt.contains("sitting") || pt.contains("sebule")
                        ft.contains("apartment") -> pt.contains("apartment")
                        ft.contains("house") -> pt.contains("house")
                        ft.contains("office") || ft.contains("frame") -> pt.contains("office") || pt.contains("frame") || pt.contains("commercial") || pt.contains("fremu") || pt.contains("godown")
                        else -> pt.contains(ft) || ft.contains(pt)
                    }
                }

                val matchesArea = filterArea.isNullOrBlank() ||
                    room.address?.contains(filterArea!!, ignoreCase = true) == true ||
                    room.region?.contains(filterArea!!, ignoreCase = true) == true ||
                    room.district?.contains(filterArea!!, ignoreCase = true) == true ||
                    room.mtaa?.contains(filterArea!!, ignoreCase = true) == true ||
                    room.displayLocation.contains(filterArea!!, ignoreCase = true) ||
                    room.title?.contains(filterArea!!, ignoreCase = true) == true
                
                val matchesPrice = filterMaxPrice == null || room.price <= filterMaxPrice!!
                
                // Status filtering logic:
                // ALL / null / blank -> All properties for current role
                // AVAILABLE -> ONLY Available
                // PENDING -> ONLY Pending
                // RENTED -> ONLY Rented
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

    var filterFeedbackKey by mutableStateOf<FilterFeedback?>(null)
    var filterFeedbackArea by mutableStateOf<String?>(null)

    sealed class FilterFeedback {
        data object NoMatches : FilterFeedback()
        data object InvalidCoordinates : FilterFeedback()
    }

    fun setFilters(type: String?, area: String?, maxPrice: Double?, status: String? = null): Boolean {
        filterType = if (type.isNullOrBlank() || type.equals("ALL", ignoreCase = true)) null else type
        filterArea = if (area.isNullOrBlank()) null else area
        filterMaxPrice = maxPrice
        filterStatus = if (status.isNullOrBlank() || status.equals("ALL", ignoreCase = true)) null else status
        
        val matches = filteredRooms
        if (matches.isEmpty()) {
            filterFeedbackKey = FilterFeedback.NoMatches
            filterFeedbackArea = filterArea
            shouldFitBounds = false
            return false
        } else {
            val validMatches = matches.filter { it.latitude != 0.0 && it.longitude != 0.0 && !it.latitude.isNaN() && !it.latitude.isInfinite() && !it.longitude.isNaN() && !it.longitude.isInfinite() }
            if (validMatches.isEmpty()) {
                filterFeedbackKey = FilterFeedback.InvalidCoordinates
                filterFeedbackArea = null
                shouldFitBounds = false
            } else {
                filterFeedbackKey = null
                filterFeedbackArea = null
                shouldFitBounds = true
            }
            return true
        }
    }

    fun clearFeedback() {
        filterFeedbackKey = null
        filterFeedbackArea = null
    }

    fun clearFitBounds() {
        shouldFitBounds = false
    }

    fun clearFilters() {
        filterType = null
        filterArea = null
        filterMaxPrice = null
        filterStatus = null
        shouldFitBounds = false
        clearFeedback()
    }


    /*
     * =========================================================
     * LOAD ROOMS
     * =========================================================
     */

    private var fetchJob: Job? = null
    private var currentRequestId = 0L

    fun loadRooms(force: Boolean = false, silent: Boolean = false) {
        // Serve warm cache immediately if already hydrated in memory
        if (rooms.isEmpty()) {
            val cached = RoomifyDataCache.getCachedRooms()
            if (cached.isNotEmpty()) {
                rooms = cached
            }
        }

        // Skip redundant network call when cache is fresh and caller did not force refresh
        if (!force && rooms.isNotEmpty() && RoomifyDataCache.isRoomsFresh()) {
            return
        }

        if (force) {
            fetchJob?.cancel()
        } else if (fetchJob?.isActive == true) {
            return
        }

        val hadExistingData = rooms.isNotEmpty()
        val hadErrorBefore = error != null
        val showSpinner = !silent && !hadExistingData
        val requestId = ++currentRequestId

        fetchJob = scope.launch {
            if (showSpinner) {
                isLoading = true
            }
            if (!hadExistingData) {
                error = null
            }

            try {
                val result = try {
                    roomApi.getAllRooms()
                } catch (firstErr: Throwable) {
                    if (firstErr is CancellationException) throw firstErr
                    delay(1200)
                    roomApi.getAllRooms()
                }

                if (requestId == currentRequestId) {
                    RoomifyDataCache.putRooms(result)
                    if (result != rooms) {
                        rooms = result
                    }
                    error = if (result.isEmpty()) "No rooms are currently available." else null
                    // Only nudge failed images on first load or error recovery so loaded photos never flicker
                    if (!hadExistingData || hadErrorBefore) {
                        RoomifyImageReloadBus.triggerReloadAll()
                    }
                }
            } catch (e: Throwable) {
                if (e is CancellationException) {
                    val msg = e.message ?: ""
                    if (msg.contains("timeout", ignoreCase = true)) {
                        if (requestId == currentRequestId && !hadExistingData) {
                            error = "Connection timeout. Please check network connection and try again."
                        }
                    } else {
                        throw e
                    }
                } else {
                    if (requestId == currentRequestId && !hadExistingData) {
                        error = e.message ?: "Failed to load rooms"
                    }
                }
            } finally {
                if (requestId == currentRequestId) {
                    isLoading = false
                }
            }
        }
    }


    /*
     * =========================================================
     * SELECT ROOM
     * =========================================================
     */

    fun selectRoom(
        room: Room
    ) {
        selectedRoom = room
        markRoomAsViewed(room.id)
    }

    fun markRoomAsViewed(roomId: Long?) {
        roomId?.let { id ->
            viewedRoomIds = viewedRoomIds + id
        }
    }

    fun toggleSavedRoom(roomId: Long?) {
        roomId?.let { id ->
            savedRoomIds = if (savedRoomIds.contains(id)) {
                savedRoomIds - id
            } else {
                savedRoomIds + id
            }
        }
    }


    /*
     * =========================================================
     * CLEAR SELECTION
     * =========================================================
     */

    fun clearSelectedRoom() {

        selectedRoom =
            null
    }


    /*
     * =========================================================
     * REFRESH
     * =========================================================
     */

    fun refreshRooms() {

        loadRooms()
    }
}
