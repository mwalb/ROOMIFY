package org.com.auth

import java.util.prefs.Preferences

private object JvmSessionStore {
    var token: String? = null
    var expiresAt: Long? = null
    var routeEncoded: String? = null
    val prefs: Preferences? = runCatching {
        Preferences.userNodeForPackage(JvmSessionStore::class.java)
    }.getOrNull()
}

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"

actual fun initSessionStorage(platformContext: Any?) {}

actual fun persistSessionToken(token: String?, expiresAtMillis: Long?) {
    if (token.isNullOrBlank()) {
        JvmSessionStore.token = null
        JvmSessionStore.expiresAt = null
        runCatching {
            JvmSessionStore.prefs?.remove(TOKEN_KEY)
            JvmSessionStore.prefs?.remove(EXPIRES_AT_KEY)
        }
    } else {
        JvmSessionStore.token = token
        JvmSessionStore.expiresAt = expiresAtMillis?.takeIf { it > 0L }
        runCatching {
            JvmSessionStore.prefs?.put(TOKEN_KEY, token)
            if (expiresAtMillis != null && expiresAtMillis > 0L) {
                JvmSessionStore.prefs?.put(EXPIRES_AT_KEY, expiresAtMillis.toString())
            } else {
                JvmSessionStore.prefs?.remove(EXPIRES_AT_KEY)
            }
        }
    }
}

actual fun readPersistedSessionToken(): String? {
    return JvmSessionStore.token
        ?: runCatching { JvmSessionStore.prefs?.get(TOKEN_KEY, null)?.takeIf { it.isNotBlank() } }.getOrNull()
}

actual fun readPersistedSessionExpiresAt(): Long? {
    return JvmSessionStore.expiresAt
        ?: runCatching { JvmSessionStore.prefs?.get(EXPIRES_AT_KEY, null)?.toLongOrNull() }.getOrNull()
}

actual fun persistActiveRoute(state: PersistedRouteState) {
    if (!RoutePersistence.isPersistable(state.route)) return
    val encoded = RoutePersistence.encode(state)
    JvmSessionStore.routeEncoded = encoded
    runCatching { JvmSessionStore.prefs?.put(ROUTE_KEY, encoded) }
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    val raw = JvmSessionStore.routeEncoded
        ?: runCatching { JvmSessionStore.prefs?.get(ROUTE_KEY, null) }.getOrNull()
    return RoutePersistence.decode(raw)
}

actual fun clearPersistedActiveRoute() {
    JvmSessionStore.routeEncoded = null
    runCatching { JvmSessionStore.prefs?.remove(ROUTE_KEY) }
}
