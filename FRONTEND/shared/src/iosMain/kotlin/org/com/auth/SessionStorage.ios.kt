package org.com.auth

import platform.Foundation.NSUserDefaults

private const val TOKEN_KEY = "roomify_auth_token"
private const val EXPIRES_AT_KEY = "roomify_auth_expires_at"
private const val ROUTE_KEY = "roomify_active_route"
private const val ROUTE_SECRET_KEY = "roomify_route_secret"

private var iosFallbackSecret: String? = null

actual fun initSessionStorage(platformContext: Any?) {}

actual fun readOrCreateRouteSecret(): String {
    val defaults = NSUserDefaults.standardUserDefaults
    val stored = defaults.stringForKey(ROUTE_SECRET_KEY)?.takeIf { it.length >= 16 }
    if (stored != null) return stored
    val generated = iosFallbackSecret?.takeIf { it.length >= 16 } ?: generateHexSecret(16)
    iosFallbackSecret = generated
    defaults.setObject(generated, ROUTE_SECRET_KEY)
    return generated
}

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
    val encoded = RoutePersistence.encode(state, readOrCreateRouteSecret())
    NSUserDefaults.standardUserDefaults.setObject(encoded, ROUTE_KEY)
}

actual fun readPersistedActiveRoute(): PersistedRouteState? {
    return RoutePersistence.decode(
        NSUserDefaults.standardUserDefaults.stringForKey(ROUTE_KEY),
        readOrCreateRouteSecret()
    )
}

actual fun clearPersistedActiveRoute() {
    NSUserDefaults.standardUserDefaults.removeObjectForKey(ROUTE_KEY)
}

actual fun registerExternalRouteChangeListener(onRouteChanged: (PersistedRouteState?, Boolean) -> Unit) {}
