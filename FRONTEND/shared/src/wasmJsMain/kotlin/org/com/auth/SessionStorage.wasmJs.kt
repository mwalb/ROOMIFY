package org.com.auth

import kotlin.js.ExperimentalWasmJsInterop

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"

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

actual fun initSessionStorage(platformContext: Any?) {}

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
    val encoded = RoutePersistence.encode(state)
    jsSessionSet(ROUTE_KEY, encoded)
    jsReplaceHash(encoded)
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    val fromHash = RoutePersistence.decode(jsGetHash())
    if (fromHash != null) return fromHash
    return RoutePersistence.decode(jsSessionGet(ROUTE_KEY))
}

actual fun clearPersistedActiveRoute() {
    jsSessionRemove(ROUTE_KEY)
    jsReplaceHash("#map")
}
