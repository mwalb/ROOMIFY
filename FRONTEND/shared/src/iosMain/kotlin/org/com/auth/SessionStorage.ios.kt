package org.com.auth

import platform.Foundation.NSUserDefaults

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"

actual fun initSessionStorage(platformContext: Any?) {}

actual fun persistSessionToken(token: String?, expiresAtMillis: Long?) {
    val defaults = NSUserDefaults.standardUserDefaults
    if (token.isNullOrBlank()) {
        defaults.removeObjectForKey(TOKEN_KEY)
        defaults.removeObjectForKey(EXPIRES_AT_KEY)
    } else {
        defaults.setObject(token, TOKEN_KEY)
        if (expiresAtMillis != null && expiresAtMillis > 0L) {
            defaults.setObject(expiresAtMillis.toString(), EXPIRES_AT_KEY)
        } else {
            defaults.removeObjectForKey(EXPIRES_AT_KEY)
        }
    }
}

actual fun readPersistedSessionToken(): String? {
    return NSUserDefaults.standardUserDefaults.stringForKey(TOKEN_KEY)?.takeIf { it.isNotBlank() }
}

actual fun readPersistedSessionExpiresAt(): Long? {
    return NSUserDefaults.standardUserDefaults.stringForKey(EXPIRES_AT_KEY)?.toLongOrNull()
}

actual fun persistActiveRoute(state: PersistedRouteState) {
    if (!RoutePersistence.isPersistable(state.route)) return
    val encoded = RoutePersistence.encode(state)
    NSUserDefaults.standardUserDefaults.setObject(encoded, ROUTE_KEY)
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    return RoutePersistence.decode(NSUserDefaults.standardUserDefaults.stringForKey(ROUTE_KEY))
}

actual fun clearPersistedActiveRoute() {
    NSUserDefaults.standardUserDefaults.removeObjectForKey(ROUTE_KEY)
}
