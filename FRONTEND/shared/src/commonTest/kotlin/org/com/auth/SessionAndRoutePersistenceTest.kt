package org.com.auth

import org.com.currentTimeMillis
import org.com.model.User
import org.com.network.ApiClient
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class SessionAndRoutePersistenceTest {

    @AfterTest
    fun tearDown() {
        ApiClient.onSessionExpired = null
        ApiClient.clearToken()
        clearPersistedActiveRoute()
    }

    @Test
    fun routeEncodeAndDecodePreservesDashboardsAndEntityIds() {
        assertEquals("#ownerdashboard", RoutePersistence.encode(PersistedRouteState("ownerdashboard")))
        assertEquals(
            PersistedRouteState("ownerdashboard"),
            RoutePersistence.decode("#ownerdashboard")
        )

        val detailState = PersistedRouteState(route = "details", roomId = 42L)
        val encoded = RoutePersistence.encode(detailState)
        assertEquals("#details?roomId=42", encoded)
        assertEquals(detailState, RoutePersistence.decode(encoded))
        assertEquals(detailState, RoutePersistence.decode("/#details?roomId=42"))

        val shopState = PersistedRouteState(route = "shop_detail", shopId = 19L)
        assertEquals(shopState, RoutePersistence.decode(RoutePersistence.encode(shopState)))

        assertNull(RoutePersistence.decode("#loading"))
        assertNull(RoutePersistence.decode("#logout"))
        assertNull(RoutePersistence.decode(""))
        assertFalse(RoutePersistence.isPersistable("loading"))
        assertTrue(RoutePersistence.isPersistable("bookings"))
    }

    @Test
    fun persistAndRestoreActiveRouteRoundTrips() {
        val state = PersistedRouteState(route = "furniture_detail", furnitureId = 88L)
        persistActiveRoute(state)
        assertEquals(state, readPersistedActiveRoute())

        clearPersistedActiveRoute()
        assertNull(readPersistedActiveRoute())
    }

    @Test
    fun apiClientPersistsValidTokenAndExpiresStaleToken() {
        val futureExpiry = currentTimeMillis() + 3_600_000L
        ApiClient.setToken("valid-jwt-token", futureExpiry)

        assertEquals("valid-jwt-token", readPersistedSessionToken())
        assertEquals(futureExpiry, readPersistedSessionExpiresAt())
        assertEquals("valid-jwt-token", ApiClient.getToken())

        var expiredCallbackCount = 0
        ApiClient.onSessionExpired = { expiredCallbackCount++ }

        // Force an expired timestamp directly in storage and verify ApiClient rejects it
        persistSessionToken("expired-jwt-token", currentTimeMillis() - 5_000L)
        // Clear only in-memory cache by setting a fresh Manager check via reflection-free path:
        // setToken with past expiry also exercises expiration on next getToken()
        ApiClient.setToken("expired-jwt-token", currentTimeMillis() - 5_000L)

        assertNull(ApiClient.getToken())
        assertNull(readPersistedSessionToken())
        assertEquals(1, expiredCallbackCount)
    }

    @Test
    fun unauthorizedResponseTriggersSessionExpiryOnlyForAuthenticatedCalls() {
        var expiredCount = 0
        ApiClient.onSessionExpired = { expiredCount++ }
        ApiClient.setToken("active-token", currentTimeMillis() + 60_000L)

        // Login attempt returning 401 should NOT fire session expiry
        ApiClient.handleUnauthorizedResponse(401, "auth/login")
        assertEquals(0, expiredCount)
        assertNotNull(ApiClient.getToken())

        // Protected endpoint returning 401 SHOULD expire session and clear token
        ApiClient.handleUnauthorizedResponse(401, "bookings/user/1")
        assertEquals(1, expiredCount)
        assertNull(ApiClient.getToken())
    }

    @Test
    fun authManagerCheckSessionExpiryTransitionsToLoggedOutWithMessage() {
        val authManager = AuthManager()
        val sampleUser = User(id = 7L, name = "Asha", email = "asha@roomify.test", role = "owner")

        authManager.setAuthenticatedUser(sampleUser, "token-123")
        assertFalse(authManager.checkSessionExpiry())
        assertTrue(authManager.authState.value is AuthState.Authenticated)

        // Simulate expired persisted timestamp
        ApiClient.setToken("token-123", currentTimeMillis() - 10_000L)
        assertTrue(authManager.checkSessionExpiry())
        assertTrue(authManager.authState.value is AuthState.LoggedOut)
        assertNotNull(authManager.sessionExpiredMessage.value)
    }
}
