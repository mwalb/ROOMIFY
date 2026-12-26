package org.com.auth

import kotlinx.browser.window
import org.w3c.dom.events.Event

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"
private const val ROUTE_SECRET_KEY = "roomify_route_secret"

private object JsRouteState {
    var fallbackSecret: String? = null
    var lastPersistedState: PersistedRouteState? = null
    var lastPersistedHash: String? = null
    var hashListenerRegistered: Boolean = false
    var externalListener: ((PersistedRouteState?, Boolean) -> Unit)? = null
}

actual fun initSessionStorage(platformContext: Any?) {}

actual fun readOrCreateRouteSecret(): String {
    val stored = runCatching { window.sessionStorage.getItem(ROUTE_SECRET_KEY)?.takeIf { it.length >= 16 } }.getOrNull()
    if (stored != null) return stored
    val generated = JsRouteState.fallbackSecret?.takeIf { it.length >= 16 } ?: generateHexSecret(16)
    JsRouteState.fallbackSecret = generated
    runCatching { window.sessionStorage.setItem(ROUTE_SECRET_KEY, generated) }
    return generated
}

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
    val secret = readOrCreateRouteSecret()
    val encoded = if (JsRouteState.lastPersistedState == state && !JsRouteState.lastPersistedHash.isNullOrBlank()) {
        JsRouteState.lastPersistedHash!!
    } else {
        RoutePersistence.encode(state, secret).also {
            JsRouteState.lastPersistedState = state
            JsRouteState.lastPersistedHash = it
        }
    }
    runCatching {
        window.sessionStorage.setItem(ROUTE_KEY, encoded)
        if (window.location.hash != encoded) {
            window.history.replaceState(null, "", encoded)
        }
    }
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    val secret = readOrCreateRouteSecret()
    val rawHash = runCatching { window.location.hash }.getOrNull().orEmpty()
    if (rawHash.isNotBlank()) {
        val hashRes = RoutePersistence.decodeResult(rawHash, secret)
        if (hashRes.tampered) {
            RoutePersistence.markTampered()
            JsRouteState.lastPersistedState = null
            JsRouteState.lastPersistedHash = "#map"
            runCatching {
                window.sessionStorage.removeItem(ROUTE_KEY)
                window.history.replaceState(null, "", "#map")
            }
            return null
        }
        if (hashRes.state != null) {
            JsRouteState.lastPersistedState = hashRes.state
            JsRouteState.lastPersistedHash = rawHash
            return hashRes.state
        }
    }
    val sessionRaw = runCatching { window.sessionStorage.getItem(ROUTE_KEY) }.getOrNull()
    val sessionRes = RoutePersistence.decodeResult(sessionRaw, secret)
    if (sessionRes.tampered) {
        RoutePersistence.markTampered()
        runCatching { window.sessionStorage.removeItem(ROUTE_KEY) }
        return null
    }
    return sessionRes.state
}

actual fun clearPersistedActiveRoute() {
    JsRouteState.lastPersistedState = null
    JsRouteState.lastPersistedHash = "#map"
    runCatching {
        window.sessionStorage.removeItem(ROUTE_KEY)
        if (window.location.hash != "#map") {
            window.history.replaceState(null, "", "#map")
        }
    }
}

actual fun registerExternalRouteChangeListener(onRouteChanged: (PersistedRouteState?, Boolean) -> Unit) {
    JsRouteState.externalListener = onRouteChanged
    if (!JsRouteState.hashListenerRegistered) {
        JsRouteState.hashListenerRegistered = true
        runCatching {
            window.addEventListener("hashchange", { _: Event ->
                val newHash = window.location.hash
                if (newHash == JsRouteState.lastPersistedHash) return@addEventListener
                val secret = readOrCreateRouteSecret()
                val res = RoutePersistence.decodeResult(newHash, secret)
                if (res.tampered) {
                    RoutePersistence.markTampered()
                    JsRouteState.lastPersistedState = null
                    JsRouteState.lastPersistedHash = "#map"
                    window.sessionStorage.removeItem(ROUTE_KEY)
                    window.history.replaceState(null, "", "#map")
                    JsRouteState.externalListener?.invoke(null, true)
                } else if (res.state != null) {
                    JsRouteState.lastPersistedState = res.state
                    JsRouteState.lastPersistedHash = newHash
                    window.sessionStorage.setItem(ROUTE_KEY, newHash)
                    JsRouteState.externalListener?.invoke(res.state, false)
                } else if (newHash.isBlank() || newHash == "#") {
                    val mapState = PersistedRouteState("map")
                    JsRouteState.lastPersistedState = mapState
                    JsRouteState.lastPersistedHash = "#map"
                    JsRouteState.externalListener?.invoke(mapState, false)
                }
            })
        }
    }
}
