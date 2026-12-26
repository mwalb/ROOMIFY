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
    fun routeEncodeAndDecodeUsesOpaqueEncryptedTokensAndRejectsTampering() {
        val secret = "test-route-secret-0123456789abcdef"

        assertEquals("#ownerdashboard", RoutePersistence.encode(PersistedRouteState("ownerdashboard"), secret))
        assertEquals(
            PersistedRouteState("ownerdashboard"),
            RoutePersistence.decode("#ownerdashboard", secret)
        )

        val detailState = PersistedRouteState(route = "details", roomId = 42L)
        val encoded = RoutePersistence.encode(detailState, secret)
        assertTrue(encoded.startsWith("#details?ref="), "Expected encrypted ref token, got $encoded")
        assertFalse(encoded.contains("roomId"), "Plaintext roomId must not appear in URL")
        assertFalse(encoded.contains("42"), "Plaintext entity ID must not appear in URL")

        val validResult = RoutePersistence.decodeResult(encoded, secret)
        assertEquals(detailState, validResult.state)
        assertFalse(validResult.tampered)

        val shopState = PersistedRouteState(route = "shop_detail", shopId = 19L)
        val encodedShop = RoutePersistence.encode(shopState, secret)
        assertTrue(encodedShop.startsWith("#shop_detail?ref="))
        assertEquals(shopState, RoutePersistence.decode(encodedShop, secret))

        // Plaintext ID tampering in URL bar must be rejected and flagged as tampered
        val rawRoomDecode = RoutePersistence.decodeResult("#details?roomId=42", secret)
        assertNull(rawRoomDecode.state)
        assertTrue(rawRoomDecode.tampered)

        val slashRawRoomDecode = RoutePersistence.decodeResult("/#details?roomId=10", secret)
        assertNull(slashRawRoomDecode.state)
        assertTrue(slashRawRoomDecode.tampered)

        val rawFurnitureDecode = RoutePersistence.decodeResult("#furniture_detail?furnitureId=88", secret)
        assertNull(rawFurnitureDecode.state)
        assertTrue(rawFurnitureDecode.tampered)

        val rawShopDecode = RoutePersistence.decodeResult("#shop_detail?shopId=19", secret)
        assertNull(rawShopDecode.state)
        assertTrue(rawShopDecode.tampered)

        // Modified token, swapped route, missing token, or wrong secret must be rejected as tampered
        val corruptedToken = encoded.dropLast(1) + if (encoded.endsWith("A")) "B" else "A"
        val corruptedResult = RoutePersistence.decodeResult(corruptedToken, secret)
        assertNull(corruptedResult.state)
        assertTrue(corruptedResult.tampered)

        val tokenOnly = encoded.substringAfter("?ref=")
        val swappedRouteResult = RoutePersistence.decodeResult("#shop_detail?ref=$tokenOnly", secret)
        assertNull(swappedRouteResult.state)
        assertTrue(swappedRouteResult.tampered)

        val missingRefResult = RoutePersistence.decodeResult("#details", secret)
        assertNull(missingRefResult.state)
        assertTrue(missingRefResult.tampered)

        val wrongSecretResult = RoutePersistence.decodeResult(encoded, "different-secret-xyz")
        assertNull(wrongSecretResult.state)
        assertTrue(wrongSecretResult.tampered)

        assertNull(RoutePersistence.decode("#loading", secret))
        assertNull(RoutePersistence.decode("#logout", secret))
        assertNull(RoutePersistence.decode("", secret))
        assertFalse(RoutePersistence.isPersistable("loading"))
        assertTrue(RoutePersistence.isPersistable("bookings"))
    }

    @Test
    fun apiClientResolveUrlNormalizesDeadAndLocalHostsToActiveMediaBaseUrl() {
        val base = ApiClient.MEDIA_BASE_URL.trimEnd('/')
        assertEquals(
            "$base/uploads/rooms/10/photo.jpg",
            ApiClient.resolveUrl("http://localhost:8080/uploads/rooms/10/photo.jpg")
        )
        assertEquals(
            "$base/uploads/properties/4/hero.png",
            ApiClient.resolveUrl("http://192.168.1.22:8080/uploads/properties/4/hero.png")
        )
        assertEquals(
            "$base/uploads/properties/4/unit.jpg",
            ApiClient.resolveUrl("https://172.20.10.3:8443/uploads/properties/4/unit.jpg")
        )
        assertEquals(
            "$base/uploads/rooms/10/migrated.jpg",
            ApiClient.resolveUrl("https://roomifytz-api.fly.dev/uploads/rooms/10/migrated.jpg")
        )
        assertEquals(
            "https://cdn.example.com/exterior.jpg",
            ApiClient.resolveUrl("https://cdn.example.com/exterior.jpg")
        )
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
