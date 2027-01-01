package org.com.network

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import org.com.currentTimeMillis
import org.com.model.*

/**
 * Shared Stale-While-Revalidate (SWR) in-memory cache across Android and Web (Kotlin/WasmJS).
 *
 * Ensures every screen opens instantaneously with the latest known data while fresh updates
 * stream in silently in the background without blocking spinners or layout flashes.
 */
object RoomifyDataCache {

    const val ROOMS_FRESH_TTL_MS: Long = 20_000L
    const val MARKET_FRESH_TTL_MS: Long = 25_000L
    const val ANALYTICS_FRESH_TTL_MS: Long = 45_000L
    const val FINANCES_FRESH_TTL_MS: Long = 25_000L
    const val ADMIN_FRESH_TTL_MS: Long = 20_000L
    const val MARKERS_FRESH_TTL_MS: Long = 20_000L

    data class CacheEntry<T>(
        val data: T,
        val updatedAtMs: Long
    ) {
        fun isFresh(ttlMs: Long): Boolean = (currentTimeMillis() - updatedAtMs) < ttlMs
    }

    data class AnalyticsSnapshot(
        val priceRanges: List<PriceRangeAnalytics> = emptyList(),
        val mostBookedAreas: List<AreaBookingAnalytics> = emptyList(),
        val monthlyTrends: List<MonthlyTrendAnalytics> = emptyList(),
        val topRooms: List<TopRoomAnalytics> = emptyList()
    ) {
        val hasData: Boolean
            get() = priceRanges.isNotEmpty() || mostBookedAreas.isNotEmpty() ||
                monthlyTrends.isNotEmpty() || topRooms.isNotEmpty()
    }

    data class AdminSnapshot(
        val stats: AdminStats = AdminStats(),
        val properties: List<Room> = emptyList(),
        val users: List<User> = emptyList(),
        val bookings: List<Booking> = emptyList(),
        val logs: List<SystemLog> = emptyList(),
        val admins: List<User> = emptyList()
    ) {
        val hasData: Boolean
            get() = properties.isNotEmpty() || users.isNotEmpty() ||
                bookings.isNotEmpty() || stats.totalUsers > 0 || stats.totalProperties > 0
    }

    private var roomsEntry: CacheEntry<List<Room>>? = null
    private var roomsAuthKey: String? = null

    private var furnitureEntry: CacheEntry<List<Furniture>>? = null
    private var shopsEntry: CacheEntry<List<Shop>>? = null

    private val marketMarkersCache = mutableMapOf<String, CacheEntry<List<MarketMapMarker>>>()
    private val chatHistoryCache = mutableMapOf<String, CacheEntry<List<ChatMessage>>>()
    private val ownerFinancesCache = mutableMapOf<Long, CacheEntry<FinancesSummary>>()

    private var analyticsEntry: CacheEntry<AnalyticsSnapshot>? = null
    private var adminEntry: CacheEntry<AdminSnapshot>? = null

    private fun currentAuthScopeKey(): String = ApiClient.getToken()?.takeLast(12) ?: "guest"

    // -------------------- Rooms --------------------

    fun getCachedRooms(): List<Room> {
        val scopeKey = currentAuthScopeKey()
        val entry = roomsEntry ?: return emptyList()
        return if (roomsAuthKey == scopeKey) entry.data else emptyList()
    }

    fun isRoomsFresh(): Boolean {
        val scopeKey = currentAuthScopeKey()
        val entry = roomsEntry ?: return false
        return roomsAuthKey == scopeKey && entry.isFresh(ROOMS_FRESH_TTL_MS)
    }

    fun putRooms(rooms: List<Room>) {
        roomsAuthKey = currentAuthScopeKey()
        roomsEntry = CacheEntry(rooms, currentTimeMillis())
    }

    fun invalidateRooms() {
        roomsEntry = roomsEntry?.copy(updatedAtMs = 0L)
    }

    // -------------------- Furniture & Shops --------------------

    fun getCachedFurniture(): List<Furniture> = furnitureEntry?.data.orEmpty()

    fun isFurnitureFresh(): Boolean = furnitureEntry?.isFresh(MARKET_FRESH_TTL_MS) == true

    fun putFurniture(items: List<Furniture>) {
        furnitureEntry = CacheEntry(items, currentTimeMillis())
    }

    fun getCachedShops(): List<Shop> = shopsEntry?.data.orEmpty()

    fun isShopsFresh(): Boolean = shopsEntry?.isFresh(MARKET_FRESH_TTL_MS) == true

    fun putShops(items: List<Shop>) {
        shopsEntry = CacheEntry(items, currentTimeMillis())
    }

    fun invalidateMarket() {
        furnitureEntry = furnitureEntry?.copy(updatedAtMs = 0L)
        shopsEntry = shopsEntry?.copy(updatedAtMs = 0L)
        marketMarkersCache.keys.toList().forEach { k ->
            marketMarkersCache[k] = marketMarkersCache[k]!!.copy(updatedAtMs = 0L)
        }
    }

    // -------------------- Market Map Markers --------------------

    fun getCachedMarketMarkers(filterKey: String): List<MarketMapMarker>? =
        marketMarkersCache[filterKey]?.data

    fun isMarketMarkersFresh(filterKey: String): Boolean =
        marketMarkersCache[filterKey]?.isFresh(MARKERS_FRESH_TTL_MS) == true

    fun putMarketMarkers(filterKey: String, markers: List<MarketMapMarker>) {
        if (marketMarkersCache.size > 24) {
            val oldestKey = marketMarkersCache.entries.minByOrNull { it.value.updatedAtMs }?.key
            if (oldestKey != null) marketMarkersCache.remove(oldestKey)
        }
        marketMarkersCache[filterKey] = CacheEntry(markers, currentTimeMillis())
    }

    // -------------------- Analytics --------------------

    fun getCachedAnalytics(): AnalyticsSnapshot? = analyticsEntry?.data

    fun isAnalyticsFresh(): Boolean = analyticsEntry?.isFresh(ANALYTICS_FRESH_TTL_MS) == true

    fun putAnalytics(snapshot: AnalyticsSnapshot) {
        analyticsEntry = CacheEntry(snapshot, currentTimeMillis())
    }

    // -------------------- Owner Finances --------------------

    fun getCachedFinances(userId: Long): FinancesSummary? = ownerFinancesCache[userId]?.data

    fun isFinancesFresh(userId: Long): Boolean =
        ownerFinancesCache[userId]?.isFresh(FINANCES_FRESH_TTL_MS) == true

    fun putFinances(userId: Long, summary: FinancesSummary) {
        ownerFinancesCache[userId] = CacheEntry(summary, currentTimeMillis())
    }

    // -------------------- Admin Snapshot --------------------

    fun getCachedAdmin(): AdminSnapshot? = adminEntry?.data

    fun isAdminFresh(): Boolean = adminEntry?.isFresh(ADMIN_FRESH_TTL_MS) == true

    fun putAdmin(snapshot: AdminSnapshot) {
        adminEntry = CacheEntry(snapshot, currentTimeMillis())
    }

    fun invalidateAdmin() {
        adminEntry = adminEntry?.copy(updatedAtMs = 0L)
    }

    // -------------------- Chat History --------------------

    fun getCachedChatHistory(key: String): List<ChatMessage> =
        chatHistoryCache[key]?.data.orEmpty()

    fun putChatHistory(key: String, messages: List<ChatMessage>) {
        if (chatHistoryCache.size > 30) {
            val oldestKey = chatHistoryCache.entries.minByOrNull { it.value.updatedAtMs }?.key
            if (oldestKey != null) chatHistoryCache.remove(oldestKey)
        }
        chatHistoryCache[key] = CacheEntry(messages, currentTimeMillis())
    }

    // -------------------- Global Invalidation --------------------

    /**
     * Marks cached entries stale (while keeping stale data visible for zero flicker)
     * whenever a mutating request succeeds on an endpoint.
     */
    fun markStaleForEndpoint(endpoint: String) {
        val norm = endpoint.trimStart('/').lowercase()
        when {
            norm.startsWith("rooms") || norm.startsWith("properties") -> {
                invalidateRooms()
                invalidateAdmin()
                RoomifyHotReloadBus.notifyMutation("rooms")
            }
            norm.startsWith("furniture") || norm.startsWith("shops") || norm.startsWith("market") -> {
                invalidateMarket()
                invalidateAdmin()
                RoomifyHotReloadBus.notifyMutation("market")
            }
            norm.startsWith("bookings") || norm.startsWith("payments") -> {
                invalidateRooms()
                invalidateAdmin()
                ownerFinancesCache.keys.toList().forEach { id ->
                    ownerFinancesCache[id] = ownerFinancesCache[id]!!.copy(updatedAtMs = 0L)
                }
                analyticsEntry = analyticsEntry?.copy(updatedAtMs = 0L)
                RoomifyHotReloadBus.notifyMutation("bookings")
            }
            norm.startsWith("admin") -> {
                invalidateRooms()
                invalidateMarket()
                invalidateAdmin()
                RoomifyHotReloadBus.notifyMutation("admin")
            }
        }
    }

    fun clearSessionScoped() {
        roomsEntry = null
        roomsAuthKey = null
        ownerFinancesCache.clear()
        adminEntry = null
        chatHistoryCache.clear()
    }
}

/**
 * Cross-platform silent hot-reload signal bus shared by Android and Web.
 * Emits non-blocking foreground/mutation ticks so active screens silently refresh
 * stale data in the background without ever flashing loading spinners.
 */
object RoomifyHotReloadBus {
    private val _foregroundEpoch = MutableStateFlow(0L)
    val foregroundEpoch: StateFlow<Long> = _foregroundEpoch

    private val _mutationEpoch = MutableStateFlow(0L)
    val mutationEpoch: StateFlow<Long> = _mutationEpoch

    private var lastForegroundNotifyMs: Long = 0L

    fun notifyForeground() {
        val now = currentTimeMillis()
        // Debounce rapid focus/resume events (e.g. clicking browser window twice)
        if (now - lastForegroundNotifyMs < 3_000L) return
        lastForegroundNotifyMs = now
        _foregroundEpoch.value = _foregroundEpoch.value + 1L
    }

    fun notifyMutation(domain: String) {
        _mutationEpoch.value = _mutationEpoch.value + 1L
    }
}
