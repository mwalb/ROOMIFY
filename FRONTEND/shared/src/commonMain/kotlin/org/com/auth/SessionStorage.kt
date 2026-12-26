package org.com.auth

data class PersistedRouteState(
    val route: String,
    val roomId: Long? = null,
    val furnitureId: Long? = null,
    val shopId: Long? = null
)

object RoutePersistence {
    private val nonPersistableRoutes = setOf(
        "",
        "loading",
        "logout"
    )

    fun isPersistable(route: String): Boolean = route.trim() !in nonPersistableRoutes

    fun encode(state: PersistedRouteState): String {
        val cleanRoute = state.route.trim()
        if (!isPersistable(cleanRoute)) return "#map"

        val params = buildList {
            state.roomId?.takeIf { it > 0L }?.let { add("roomId=$it") }
            state.furnitureId?.takeIf { it > 0L }?.let { add("furnitureId=$it") }
            state.shopId?.takeIf { it > 0L }?.let { add("shopId=$it") }
        }
        return if (params.isEmpty()) {
            "#$cleanRoute"
        } else {
            "#$cleanRoute?${params.joinToString("&")}"
        }
    }

    fun decode(raw: String?): PersistedRouteState? {
        if (raw.isNullOrBlank()) return null
        val trimmed = raw.trim().removePrefix("/").removePrefix("#").trim()
        if (trimmed.isBlank()) return null

        val parts = trimmed.split("?", limit = 2)
        val route = parts[0].trim()
        if (!isPersistable(route)) return null

        var roomId: Long? = null
        var furnitureId: Long? = null
        var shopId: Long? = null

        if (parts.size > 1 && parts[1].isNotBlank()) {
            for (pair in parts[1].split("&")) {
                val kv = pair.split("=", limit = 2)
                if (kv.size != 2) continue
                val key = kv[0].trim()
                val value = kv[1].trim().toLongOrNull() ?: continue
                when (key) {
                    "roomId" -> roomId = value
                    "furnitureId" -> furnitureId = value
                    "shopId" -> shopId = value
                }
            }
        }

        return PersistedRouteState(
            route = route,
            roomId = roomId,
            furnitureId = furnitureId,
            shopId = shopId
        )
    }
}

expect fun initSessionStorage(platformContext: Any?)

expect fun persistSessionToken(token: String?, expiresAtMillis: Long?)

expect fun readPersistedSessionToken(): String?

expect fun readPersistedSessionExpiresAt(): Long?

expect fun persistActiveRoute(state: PersistedRouteState)

expect fun readPersistedActiveRoute(): PersistedRouteState?

expect fun clearPersistedActiveRoute()
