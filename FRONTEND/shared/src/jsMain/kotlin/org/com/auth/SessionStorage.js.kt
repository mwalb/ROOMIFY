package org.com.auth

import kotlinx.browser.window

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"

actual fun initSessionStorage(platformContext: Any?) {}

actual fun persistSessionToken(token: String?, expiresAtMillis: Long?) {
    runCatching {
        if (token.isNullOrBlank()) {
            window.localStorage.removeItem(TOKEN_KEY)
            window.localStorage.removeItem(EXPIRES_AT_KEY)
        } else {
            window.localStorage.setItem(TOKEN_KEY, token)
            if (expiresAtMillis != null && expiresAtMillis > 0L) {
                window.localStorage.setItem(EXPIRES_AT_KEY, expiresAtMillis.toString())
            } else {
                window.localStorage.removeItem(EXPIRES_AT_KEY)
            }
        }
    }
}

actual fun readPersistedSessionToken(): String? {
    return runCatching { window.localStorage.getItem(TOKEN_KEY)?.takeIf { it.isNotBlank() } }.getOrNull()
}

actual fun readPersistedSessionExpiresAt(): Long? {
    return runCatching { window.localStorage.getItem(EXPIRES_AT_KEY)?.toLongOrNull() }.getOrNull()
}

actual fun persistActiveRoute(state: PersistedRouteState) {
    if (!RoutePersistence.isPersistable(state.route)) return
    val encoded = RoutePersistence.encode(state)
    runCatching {
        window.sessionStorage.setItem(ROUTE_KEY, encoded)
        if (window.location.hash != encoded) {
            window.history.replaceState(null, "", encoded)
        }
    }
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    val fromHash = runCatching { RoutePersistence.decode(window.location.hash) }.getOrNull()
    if (fromHash != null) return fromHash
    return runCatching { RoutePersistence.decode(window.sessionStorage.getItem(ROUTE_KEY)) }.getOrNull()
}

actual fun clearPersistedActiveRoute() {
    runCatching {
        window.sessionStorage.removeItem(ROUTE_KEY)
        if (window.location.hash != "#map") {
            window.history.replaceState(null, "", "#map")
        }
    }
}
