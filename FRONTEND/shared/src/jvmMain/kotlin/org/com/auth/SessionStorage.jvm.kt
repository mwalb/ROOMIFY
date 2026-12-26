package org.com.auth

import java.util.prefs.Preferences

private object JvmSessionStore {
    var token: String? = null
    var expiresAt: Long? = null
    var routeEncoded: String? = null
    var routeSecret: String? = null
    val prefs: Preferences? = runCatching {
        Preferences.userNodeForPackage(JvmSessionStore::class.java)
    }.getOrNull()
}

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"
private const val ROUTE_SECRET_KEY = "roomify_route_secret"

actual fun initSessionStorage(platformContext: Any?) {}

actual fun readOrCreateRouteSecret(): String {
    JvmSessionStore.routeSecret?.takeIf { it.length >= 16 }?.let { return it }
    val stored = runCatching { JvmSessionStore.prefs?.get(ROUTE_SECRET_KEY, null)?.takeIf { it.length >= 16 } }.getOrNull()
    if (stored != null) {
        JvmSessionStore.routeSecret = stored
        return stored
    }
    val generated = generateHexSecret(16)
    JvmSessionStore.routeSecret = generated
    runCatching { JvmSessionStore.prefs?.put(ROUTE_SECRET_KEY, generated) }
    return generated
}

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
    val encoded = RoutePersistence.encode(state, readOrCreateRouteSecret())
    JvmSessionStore.routeEncoded = encoded
    runCatching { JvmSessionStore.prefs?.put(ROUTE_KEY, encoded) }
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    val raw = JvmSessionStore.routeEncoded
        ?: runCatching { JvmSessionStore.prefs?.get(ROUTE_KEY, null) }.getOrNull()
    return RoutePersistence.decode(raw, readOrCreateRouteSecret())
}

actual fun clearPersistedActiveRoute() {
    JvmSessionStore.routeEncoded = null
    runCatching { JvmSessionStore.prefs?.remove(ROUTE_KEY) }
}

actual fun registerExternalRouteChangeListener(onRouteChanged: (PersistedRouteState?, Boolean) -> Unit) {}
