package org.com.auth

import android.content.Context

private object AndroidSessionStore {
    var appContext: Context? = null
    var token: String? = null
    var expiresAt: Long? = null
    var routeEncoded: String? = null
    var routeSecret: String? = null
}

private const val PREFS_NAME = "roomify_session_prefs"
private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"
private const val ROUTE_SECRET_KEY = "roomify_route_secret"

actual fun initSessionStorage(platformContext: Any?) {
    val ctx = platformContext as? Context ?: return
    AndroidSessionStore.appContext = ctx.applicationContext ?: ctx
}

actual fun readOrCreateRouteSecret(): String {
    AndroidSessionStore.routeSecret?.takeIf { it.length >= 16 }?.let { return it }
    val prefs = AndroidSessionStore.appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val stored = prefs?.getString(ROUTE_SECRET_KEY, null)?.takeIf { it.length >= 16 }
    if (stored != null) {
        AndroidSessionStore.routeSecret = stored
        return stored
    }
    val generated = generateHexSecret(16)
    AndroidSessionStore.routeSecret = generated
    prefs?.edit()?.putString(ROUTE_SECRET_KEY, generated)?.apply()
    return generated
}

actual fun persistSessionToken(token: String?, expiresAtMillis: Long?) {
    val prefs = AndroidSessionStore.appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    if (token.isNullOrBlank()) {
        AndroidSessionStore.token = null
        AndroidSessionStore.expiresAt = null
        prefs?.edit()?.remove(TOKEN_KEY)?.remove(EXPIRES_AT_KEY)?.apply()
    } else {
        AndroidSessionStore.token = token
        AndroidSessionStore.expiresAt = expiresAtMillis?.takeIf { it > 0L }
        prefs?.edit()?.apply {
            putString(TOKEN_KEY, token)
            if (expiresAtMillis != null && expiresAtMillis > 0L) {
                putLong(EXPIRES_AT_KEY, expiresAtMillis)
            } else {
                remove(EXPIRES_AT_KEY)
            }
            apply()
        }
    }
}

actual fun readPersistedSessionToken(): String? {
    AndroidSessionStore.token?.let { return it }
    val prefs = AndroidSessionStore.appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    return prefs?.getString(TOKEN_KEY, null)?.takeIf { it.isNotBlank() }
}

actual fun readPersistedSessionExpiresAt(): Long? {
    AndroidSessionStore.expiresAt?.let { return it }
    val prefs = AndroidSessionStore.appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        ?: return null
    val value = prefs.getLong(EXPIRES_AT_KEY, -1L)
    return value.takeIf { it > 0L }
}

actual fun persistActiveRoute(state: PersistedRouteState) {
    if (!RoutePersistence.isPersistable(state.route)) return
    val encoded = RoutePersistence.encode(state, readOrCreateRouteSecret())
    AndroidSessionStore.routeEncoded = encoded
    val prefs = AndroidSessionStore.appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs?.edit()?.putString(ROUTE_KEY, encoded)?.apply()
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    val prefs = AndroidSessionStore.appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    val raw = AndroidSessionStore.routeEncoded ?: prefs?.getString(ROUTE_KEY, null)
    return RoutePersistence.decode(raw, readOrCreateRouteSecret())
}

actual fun clearPersistedActiveRoute() {
    AndroidSessionStore.routeEncoded = null
    val prefs = AndroidSessionStore.appContext?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    prefs?.edit()?.remove(ROUTE_KEY)?.apply()
}

actual fun registerExternalRouteChangeListener(onRouteChanged: (PersistedRouteState?, Boolean) -> Unit) {}
