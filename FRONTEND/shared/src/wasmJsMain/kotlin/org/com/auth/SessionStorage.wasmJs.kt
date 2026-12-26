package org.com.auth

import kotlin.js.ExperimentalWasmJsInterop

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"
private const val ROUTE_SECRET_KEY = "roomify_route_secret"

private object WasmRouteState {
    var fallbackSecret: String? = null
    var lastPersistedState: PersistedRouteState? = null
    var lastPersistedHash: String? = null
    var hashListenerRegistered: Boolean = false
    var externalListener: ((PersistedRouteState?, Boolean) -> Unit)? = null
}

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(k, v) => { try { window.localStorage.setItem(k, v); } catch (e) {} }")
private external fun jsLocalSet(key: String, value: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(k) => { try { return window.localStorage.getItem(k) || ''; } catch (e) { return ''; } }")
private external fun jsLocalGet(key: String): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(k) => { try { window.localStorage.removeItem(k); } catch (e) {} }")
private external fun jsLocalRemove(key: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(k, v) => { try { window.sessionStorage.setItem(k, v); } catch (e) {} }")
private external fun jsSessionSet(key: String, value: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(k) => { try { return window.sessionStorage.getItem(k) || ''; } catch (e) { return ''; } }")
private external fun jsSessionGet(key: String): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(k) => { try { window.sessionStorage.removeItem(k); } catch (e) {} }")
private external fun jsSessionRemove(key: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("() => { try { return window.location.hash || ''; } catch (e) { return ''; } }")
private external fun jsGetHash(): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("(h) => { try { if (window.location.hash !== h) { window.history.replaceState(null, '', h); } } catch (e) {} }")
private external fun jsReplaceHash(hash: String)

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("""
() => {
    try {
        if (window.crypto && window.crypto.getRandomValues) {
            const bytes = new Uint8Array(16);
            window.crypto.getRandomValues(bytes);
            return Array.from(bytes, b => b.toString(16).padStart(2, '0')).join('');
        }
    } catch (e) {}
    return '';
}
""")
private external fun jsCryptoRandomHex(): String

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun("""
(cb) => {
    try {
        window.addEventListener('hashchange', () => {
            cb(window.location.hash || '');
        });
    } catch (e) {}
}
""")
private external fun jsRegisterHashChange(onHash: (String) -> Unit)

actual fun initSessionStorage(platformContext: Any?) {}

actual fun readOrCreateRouteSecret(): String {
    val fromSession = jsSessionGet(ROUTE_SECRET_KEY).takeIf { it.length >= 16 }
    if (fromSession != null) return fromSession

    val generated = WasmRouteState.fallbackSecret?.takeIf { it.length >= 16 }
        ?: jsCryptoRandomHex().takeIf { it.length >= 16 }
        ?: generateHexSecret(16)
    WasmRouteState.fallbackSecret = generated
    jsSessionSet(ROUTE_SECRET_KEY, generated)
    return generated
}

actual fun persistSessionToken(token: String?, expiresAtMillis: Long?) {
    if (token.isNullOrBlank()) {
        jsLocalRemove(TOKEN_KEY)
        jsLocalRemove(EXPIRES_AT_KEY)
    } else {
        jsLocalSet(TOKEN_KEY, token)
        if (expiresAtMillis != null && expiresAtMillis > 0L) {
            jsLocalSet(EXPIRES_AT_KEY, expiresAtMillis.toString())
        } else {
            jsLocalRemove(EXPIRES_AT_KEY)
        }
    }
}

actual fun readPersistedSessionToken(): String? {
    return jsLocalGet(TOKEN_KEY).takeIf { it.isNotBlank() }
}

actual fun readPersistedSessionExpiresAt(): Long? {
    return jsLocalGet(EXPIRES_AT_KEY).toLongOrNull()
}

actual fun persistActiveRoute(state: PersistedRouteState) {
    if (!RoutePersistence.isPersistable(state.route)) return
    val secret = readOrCreateRouteSecret()
    val encoded = if (WasmRouteState.lastPersistedState == state && !WasmRouteState.lastPersistedHash.isNullOrBlank()) {
        WasmRouteState.lastPersistedHash!!
    } else {
        RoutePersistence.encode(state, secret).also {
            WasmRouteState.lastPersistedState = state
            WasmRouteState.lastPersistedHash = it
        }
    }
    jsSessionSet(ROUTE_KEY, encoded)
    jsReplaceHash(encoded)
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    val secret = readOrCreateRouteSecret()
    val rawHash = jsGetHash()
    if (rawHash.isNotBlank()) {
        val hashRes = RoutePersistence.decodeResult(rawHash, secret)
        if (hashRes.tampered) {
            RoutePersistence.markTampered()
            WasmRouteState.lastPersistedState = null
            WasmRouteState.lastPersistedHash = "#map"
            jsSessionRemove(ROUTE_KEY)
            jsReplaceHash("#map")
            return null
        }
        if (hashRes.state != null) {
            WasmRouteState.lastPersistedState = hashRes.state
            WasmRouteState.lastPersistedHash = rawHash
            return hashRes.state
        }
    }
    val sessionRes = RoutePersistence.decodeResult(jsSessionGet(ROUTE_KEY), secret)
    if (sessionRes.tampered) {
        RoutePersistence.markTampered()
        jsSessionRemove(ROUTE_KEY)
        return null
    }
    return sessionRes.state
}

actual fun clearPersistedActiveRoute() {
    WasmRouteState.lastPersistedState = null
    WasmRouteState.lastPersistedHash = "#map"
    jsSessionRemove(ROUTE_KEY)
    jsReplaceHash("#map")
}

actual fun registerExternalRouteChangeListener(onRouteChanged: (PersistedRouteState?, Boolean) -> Unit) {
    WasmRouteState.externalListener = onRouteChanged
    if (!WasmRouteState.hashListenerRegistered) {
        WasmRouteState.hashListenerRegistered = true
        jsRegisterHashChange { newHash ->
            if (newHash == WasmRouteState.lastPersistedHash) return@jsRegisterHashChange
            val secret = readOrCreateRouteSecret()
            val res = RoutePersistence.decodeResult(newHash, secret)
            if (res.tampered) {
                RoutePersistence.markTampered()
                WasmRouteState.lastPersistedState = null
                WasmRouteState.lastPersistedHash = "#map"
                jsSessionRemove(ROUTE_KEY)
                jsReplaceHash("#map")
                WasmRouteState.externalListener?.invoke(null, true)
            } else if (res.state != null) {
                WasmRouteState.lastPersistedState = res.state
                WasmRouteState.lastPersistedHash = newHash
                jsSessionSet(ROUTE_KEY, newHash)
                WasmRouteState.externalListener?.invoke(res.state, false)
            } else if (newHash.isBlank() || newHash == "#") {
                val mapState = PersistedRouteState("map")
                WasmRouteState.lastPersistedState = mapState
                WasmRouteState.lastPersistedHash = "#map"
                WasmRouteState.externalListener?.invoke(mapState, false)
            }
        }
    }
}
