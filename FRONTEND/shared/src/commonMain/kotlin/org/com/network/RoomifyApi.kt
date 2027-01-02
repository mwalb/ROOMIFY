package org.com.network

import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.onUpload
import io.ktor.client.request.delete
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.forms.submitFormWithBinaryData
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.JsonElement
import org.com.model.*

@kotlinx.serialization.Serializable
data class BroadcastResult(
    val emailsSentCount: Int = 0,
    val failedCount: Int = 0,
    val failedDetails: String? = null,
    val lastNotifiedTimestamp: String? = null,
    val status: String? = null
)

@kotlinx.serialization.Serializable
data class PhoneOtpRequestResponse(
    val maskedPhone: String = "",
    val channels: String = ""
)

object RoomifyApi {

    private fun logApiFailure(method: String, endpoint: String, error: Throwable) {
        val fullUrl = ApiClient.fullEndpointUrl(endpoint)
        val status = (error as? ApiException)?.statusCode ?: 0
        println("[RoomifyApi] $method $fullUrl failed (HTTP $status): ${error.message}")
    }

    // ============================================================
    // AUTH - FIXED: Removed "/api/" prefix (already in ApiClient)
    // ============================================================

    suspend fun register(request: RegisterRequest): AuthResponse {
        val response: AuthResponse = ApiClient.post("auth/register", request)
        response.token?.let { token ->
            ApiClient.setToken(token, response.expiresAt)
        }
        return response
    }

    suspend fun login(request: LoginRequest): AuthResponse {
        val response: AuthResponse = ApiClient.post("auth/login", request)  // ✅ Fixed

        response.token?.let { token ->
            ApiClient.setToken(token, response.expiresAt)
        }

        return response
    }

    suspend fun googleLogin(request: GoogleLoginRequest): AuthResponse {
        val response: AuthResponse = ApiClient.post("auth/google", request)
        response.token?.let { token ->
            ApiClient.setToken(token, response.expiresAt)
        }
        return response
    }

    suspend fun googleRegister(request: GoogleRegisterRequest): AuthResponse {
        val response: AuthResponse = ApiClient.post("auth/google/register", request)  // ✅ Fixed

        response.token?.let { token ->
            ApiClient.setToken(token, response.expiresAt)
        }

        return response
    }

    suspend fun guestLogin(): AuthResponse {
        return ApiClient.post("auth/guest", Unit)  // ✅ Fixed
    }

    suspend fun logout(): AuthResponse {
        return ApiClient.post("auth/logout", Unit)  // ✅ Fixed
    }

    suspend fun getCurrentUser(): AuthResponse {
        return ApiClient.get("auth/me")  // ✅ Fixed
    }

    suspend fun forgotPassword(request: ForgotPasswordRequest): AuthResponse {
        return ApiClient.post("auth/forgot-password", request)  // ✅ Fixed
    }

    suspend fun testToken(): AuthResponse {
        return ApiClient.get("auth/test-token")  // ✅ Fixed
    }

    suspend fun requestPhoneLoginOtp(phone: String): ApiResponse<PhoneOtpRequestResponse> {
        return try {
            ApiClient.post("auth/phone/request-otp", mapOf("phone" to phone.trim()))
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to send login code")
        }
    }

    suspend fun verifyPhoneLoginOtp(phone: String, code: String): AuthResponse {
        val response: AuthResponse = ApiClient.post(
            "auth/phone/verify-otp",
            mapOf("phone" to phone.trim(), "code" to code.trim())
        )
        response.token?.let { token ->
            ApiClient.setToken(token, response.expiresAt)
        }
        return response
    }

    // ============================================================
    // ROOMS - FIXED: Removed "/api/" prefix
    // ============================================================

    suspend fun getAllRooms(): List<Room> {
        return ApiClient.get("rooms")  // ✅ Fixed (was /api/rooms)
    }

    suspend fun getRoomById(id: Long): Room {
        return ApiClient.get("rooms/$id")  // ✅ Fixed
    }

    suspend fun createRoom(request: CreateRoomRequest): Room {
        return ApiClient.post("rooms", request)  // ✅ Fixed
    }

    suspend fun updateRoom(id: Long, room: Room): Room {
        return ApiClient.put("rooms/$id", room)  // ✅ Fixed
    }

    suspend fun deleteRoom(id: Long): ApiResponse<Unit> {
        return ApiClient.delete("rooms/$id")  // ✅ Fixed
    }

    suspend fun getRoomsByOwner(ownerId: Long): List<Room> {
        return ApiClient.get("rooms/owner/$ownerId")  // ✅ Fixed
    }

    suspend fun getPropertyTypes(): List<String> {
        return try {
            ApiClient.get("rooms/types")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            listOf("Single Room", "Self-Contained", "Apartment", "House", "Office / Frame")
        }
    }

    suspend fun getAreaSuggestions(): List<String> {
        return try {
            ApiClient.get("rooms/areas")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            emptyList()
        }
    }

    suspend fun getStandardAmenities(): List<String> {
        return try {
            ApiClient.get("rooms/amenities")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            listOf(
                "Maji ya DAWASA (24/7 Flow)",
                "LUKU ya Kujitegemea (Private Meter)",
                "Reserve Water Tank (Simtank)",
                "WiFi",
                "Parking ya Gari",
                "Air Conditioning (AC)",
                "Furnished",
                "Security (Mlinzi / Fensi)",
                "Balcony"
            )
        }
    }

    // ============================================================
    // BOOKINGS
    // ============================================================

    suspend fun getUserBookings(userId: Long): ApiResponse<List<BookingResponse>> {
        val endpoint = "bookings/user/$userId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load bookings")
        }
    }

    suspend fun getOwnerBookings(ownerId: Long): ApiResponse<List<BookingResponse>> {
        val endpoint = "bookings/owner/$ownerId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load owner bookings")
        }
    }

    suspend fun createBooking(booking: BookingRequest): ApiResponse<BookingResponse> {
        val endpoint = "bookings"
        return try {
            ApiClient.post(endpoint, booking)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("POST", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to create booking")
        }
    }

    // ============================================================
    // FAVORITES
    // ============================================================

    suspend fun isFavorite(userId: Long, roomId: Long): ApiResponse<Boolean> {
        val endpoint = "favorites/$userId/$roomId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to check favorite")
        }
    }

    suspend fun toggleFavorite(userId: Long, roomId: Long): ApiResponse<Boolean> {
        val endpoint = "favorites/$userId/$roomId/toggle"
        return try {
            ApiClient.post(endpoint, Unit)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("POST", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to update favorite")
        }
    }

    suspend fun getUserFavorites(userId: Long): ApiResponse<List<Room>> {
        val endpoint = "favorites/$userId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load favorites")
        }
    }

    // ============================================================
    // USERS
    // ============================================================

    suspend fun getUserProfile(): ApiResponse<User> {
        val endpoint = "users/profile"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load profile")
        }
    }

    suspend fun updateUserProfile(user: User): ApiResponse<User> {
        val endpoint = "users/profile"
        return try {
            ApiClient.put(endpoint, user)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("PUT", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to update profile")
        }
    }

    suspend fun getUserById(id: Long): ApiResponse<User> {
        val endpoint = "users/$id"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load user")
        }
    }

    // ============================================================
    // PROPERTIES & BUILDINGS
    // ============================================================

    suspend fun createProperty(property: Property): ApiResponse<Property> {
        return try {
            ApiClient.post("properties", property)
        } catch (e: ApiException) {
            ApiResponse(success = false, message = e.message)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to create property")
        }
    }

    suspend fun syncSharedPropertyMedia(propertyId: Long, sourceUnitId: Long): ApiResponse<Unit> {
        return try {
            ApiClient.post("properties/$propertyId/sync-shared-media?sourceUnitId=$sourceUnitId", Unit)
        } catch (e: ApiException) {
            ApiResponse(success = false, message = e.message)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to sync shared media")
        }
    }

    suspend fun publishProperty(propertyId: Long): ApiResponse<Property> {
        return try {
            ApiClient.put("properties/$propertyId/publish", Unit)
        } catch (e: ApiException) {
            ApiResponse(success = false, message = e.message)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to publish property")
        }
    }

    suspend fun getOwnerProperties(ownerId: Long): ApiResponse<List<Property>> {
        val endpoint = "properties/owner/$ownerId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load properties")
        }
    }

    suspend fun getPropertyById(id: Long): ApiResponse<Property> {
        val endpoint = "properties/$id"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load property")
        }
    }

    suspend fun getRoomsByProperty(propertyId: Long): ApiResponse<List<Room>> {
        val endpoint = "rooms/property/$propertyId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load rooms")
        }
    }

    // ============================================================
    // SHOPS
    // ============================================================

    suspend fun getAllShops(): ApiResponse<List<Shop>> {
        val endpoint = "shops"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load shops")
        }
    }

    suspend fun getMyShops(): ApiResponse<List<Shop>> {
        val endpoint = "shops/my"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load your shops")
        }
    }

    suspend fun getShopById(id: Long): ApiResponse<Shop> {
        val endpoint = "shops/$id"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load shop")
        }
    }

    suspend fun getShopByOwner(ownerId: Long): ApiResponse<Shop> {
        val endpoint = "shops/owner/$ownerId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load seller shop")
        }
    }

    suspend fun getMarketMapMarkers(
        minLat: Double? = null,
        maxLat: Double? = null,
        minLng: Double? = null,
        maxLng: Double? = null,
        listingType: String? = null,
        category: String? = null,
        minBudget: Double? = null,
        maxBudget: Double? = null,
        verifiedOnly: Boolean = false,
        boostedOnly: Boolean = false,
        supplyType: String? = null,
        freeDelivery: Boolean = false,
        payOnDelivery: Boolean = false,
        installments: Boolean = false,
        area: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        radiusKm: Double? = null
    ): ApiResponse<List<org.com.model.MarketMapMarker>> {
        return try {
            val params = mutableListOf<String>()
            val ignoredTokens = setOf("all", "zote", "null", "all areas", "maeneo yote", "nan")
            fun cleanParam(raw: String?): String? {
                val trimmed = raw?.trim().orEmpty()
                if (trimmed.isEmpty() || trimmed.lowercase() in ignoredTokens) return null
                return trimmed
            }

            if (minLat != null && minLat.isFinite()) params.add("minLat=$minLat")
            if (maxLat != null && maxLat.isFinite()) params.add("maxLat=$maxLat")
            if (minLng != null && minLng.isFinite()) params.add("minLng=$minLng")
            if (maxLng != null && maxLng.isFinite()) params.add("maxLng=$maxLng")
            cleanParam(listingType)?.let { params.add("listingType=${it.encodeURLParameter()}") }
            cleanParam(supplyType)?.let { params.add("supplyType=${it.encodeURLParameter()}") }
            cleanParam(category)?.let { params.add("category=${it.encodeURLParameter()}") }
            if (minBudget != null && minBudget.isFinite() && minBudget > 0.0) params.add("minBudget=$minBudget")
            if (maxBudget != null && maxBudget.isFinite() && maxBudget > 0.0) params.add("maxBudget=$maxBudget")
            if (verifiedOnly) params.add("verifiedOnly=true")
            if (boostedOnly) params.add("boostedOnly=true")
            if (freeDelivery) params.add("freeDelivery=true")
            if (payOnDelivery) params.add("payOnDelivery=true")
            if (installments) params.add("installments=true")
            cleanParam(area)?.let { params.add("area=${it.encodeURLParameter()}") }
            if (latitude != null && latitude.isFinite() &&
                longitude != null && longitude.isFinite() &&
                radiusKm != null && radiusKm.isFinite() && radiusKm > 0.0
            ) {
                params.add("latitude=$latitude")
                params.add("longitude=$longitude")
                params.add("radiusKm=$radiusKm")
            }

            val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
            val endpoint = "shops/map-markers$query"
            try {
                ApiClient.get(endpoint)
            } catch (c: CancellationException) {
                throw c
            } catch (e: Throwable) {
                logApiFailure("GET", endpoint, e)
                ApiResponse(success = false, data = null, message = e.message ?: "Failed to fetch market map markers")
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", "shops/map-markers", e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to fetch market map markers")
        }
    }

    suspend fun getRoomMapMarkers(
        minLat: Double? = null,
        maxLat: Double? = null,
        minLng: Double? = null,
        maxLng: Double? = null,
        zoom: Int? = null,
        category: String? = null,
        maxBudget: Double? = null,
        status: String? = null,
        latitude: Double? = null,
        longitude: Double? = null,
        radiusKm: Double? = null
    ): ApiResponse<List<org.com.model.RoomMapMarker>> {
        var endpoint = "rooms/map"
        return try {
            val params = mutableListOf<String>()
            val ignoredTokens = setOf("all", "zote", "null", "all areas", "maeneo yote", "nan")
            fun cleanParam(raw: String?): String? {
                val trimmed = raw?.trim().orEmpty()
                if (trimmed.isEmpty() || trimmed.lowercase() in ignoredTokens) return null
                return trimmed
            }

            if (minLat != null && minLat.isFinite()) params.add("minLat=$minLat")
            if (maxLat != null && maxLat.isFinite()) params.add("maxLat=$maxLat")
            if (minLng != null && minLng.isFinite()) params.add("minLng=$minLng")
            if (maxLng != null && maxLng.isFinite()) params.add("maxLng=$maxLng")
            if (zoom != null) params.add("zoom=$zoom")
            cleanParam(category)?.let { params.add("category=${it.encodeURLParameter()}") }
            if (maxBudget != null && maxBudget.isFinite() && maxBudget > 0.0) params.add("maxBudget=$maxBudget")
            cleanParam(status)?.let { params.add("status=${it.encodeURLParameter()}") }
            if (latitude != null && latitude.isFinite() &&
                longitude != null && longitude.isFinite() &&
                radiusKm != null && radiusKm.isFinite() && radiusKm > 0.0
            ) {
                params.add("latitude=$latitude")
                params.add("longitude=$longitude")
                params.add("radiusKm=$radiusKm")
            }

            val query = if (params.isNotEmpty()) "?" + params.joinToString("&") else ""
            endpoint = "rooms/map$query"
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to fetch room map markers")
        }
    }

    suspend fun createShop(shop: Shop): ApiResponse<Shop> {
        val endpoint = "shops"
        return try {
            ApiClient.post(endpoint, shop)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            logApiFailure("POST", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to create shop")
        }
    }

    suspend fun updateShop(id: Long, shop: Shop): ApiResponse<Shop> {
        val endpoint = "shops/$id"
        return try {
            ApiClient.put(endpoint, shop)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            logApiFailure("PUT", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to update shop")
        }
    }

    suspend fun deleteShop(id: Long): ApiResponse<Unit> {
        val endpoint = "shops/$id"
        return try {
            ApiClient.delete(endpoint)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            logApiFailure("DELETE", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to delete shop")
        }
    }

    suspend fun verifyShop(id: Long, verified: Boolean = true): ApiResponse<Shop> {
        val endpoint = "shops/$id/verify?verified=$verified"
        return try {
            ApiClient.put(endpoint, null)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            logApiFailure("PUT", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to verify shop")
        }
    }

    suspend fun uploadShopImages(shopId: Long, imageBytes: List<ByteArray>): ApiResponse<List<String>> {
        return try {
            val token = ApiClient.getToken()
            val response = ApiClient.client.post("shops/$shopId/images") {
                if (!token.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            imageBytes.forEachIndexed { index, bytes ->
                                append("images", bytes, Headers.build {
                                    append(HttpHeaders.ContentType, "image/jpeg")
                                    append(HttpHeaders.ContentDisposition, "filename=\"shop_$index.jpg\"")
                                })
                            }
                        }
                    )
                )
            }
            response.body()
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Upload failed")
        }
    }

    suspend fun uploadShopPortfolioImages(shopId: Long, imageBytes: List<ByteArray>): ApiResponse<List<String>> {
        return try {
            val token = ApiClient.getToken()
            val response = ApiClient.client.post("shops/$shopId/portfolio") {
                if (!token.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            imageBytes.forEachIndexed { index, bytes ->
                                append("images", bytes, Headers.build {
                                    append(HttpHeaders.ContentType, "image/jpeg")
                                    append(HttpHeaders.ContentDisposition, "filename=\"portfolio_$index.jpg\"")
                                })
                            }
                        }
                    )
                )
            }
            response.body()
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Portfolio upload failed")
        }
    }

    suspend fun uploadShopVideo(
        shopId: Long,
        videoBytes: ByteArray,
        onProgress: ((Float) -> Unit)? = null
    ): ApiResponse<String> {
        return try {
            val token = ApiClient.getToken()
            val response = ApiClient.client.post("shops/$shopId/video") {
                timeout {
                    requestTimeoutMillis = Long.MAX_VALUE
                    socketTimeoutMillis = Long.MAX_VALUE
                }
                if (onProgress != null) {
                    onUpload { bytesSentTotal, contentLength ->
                        if (contentLength != null && contentLength > 0) {
                            val progress = (bytesSentTotal.toDouble() / contentLength.toDouble()).toFloat()
                            onProgress(progress.coerceIn(0f, 1f))
                        }
                    }
                }
                if (!token.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("video", videoBytes, Headers.build {
                                append(HttpHeaders.ContentType, "video/mp4")
                                append(HttpHeaders.ContentDisposition, "filename=\"shop_video.mp4\"")
                            })
                        }
                    )
                )
            }
            response.body()
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Upload failed")
        }
    }

    // ============================================================
    // FURNITURE
    // ============================================================

    suspend fun getAllFurniture(): ApiResponse<List<Furniture>> {
        val endpoint = "furniture"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load market listings")
        }
    }

    suspend fun getMyFurniture(): ApiResponse<List<Furniture>> {
        val endpoint = "furniture/my"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load your listings")
        }
    }

    suspend fun getFurnitureById(id: Long): ApiResponse<Furniture> {
        val endpoint = "furniture/$id"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load listing")
        }
    }

    suspend fun createFurniture(furniture: Furniture): ApiResponse<Furniture> {
        val endpoint = "furniture"
        return try {
            ApiClient.post(endpoint, furniture)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("POST", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to create listing")
        }
    }

    suspend fun uploadFurnitureImages(furnitureId: Long, imageBytes: List<ByteArray>): ApiResponse<List<String>> {
        return try {
            val token = ApiClient.getToken()
            val response = ApiClient.client.post("furniture/$furnitureId/images") {
                if (!token.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            imageBytes.forEachIndexed { index, bytes ->
                                append("images", bytes, Headers.build {
                                    append(HttpHeaders.ContentType, "image/jpeg")
                                    append(HttpHeaders.ContentDisposition, "filename=\"furniture_$index.jpg\"")
                                })
                            }
                        }
                    )
                )
            }
            response.body()
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Upload failed")
        }
    }

    suspend fun uploadFurnitureVideo(
        furnitureId: Long,
        videoBytes: ByteArray,
        onProgress: ((Float) -> Unit)? = null
    ): ApiResponse<String> {
        return try {
            val token = ApiClient.getToken()
            val response = ApiClient.client.post("furniture/$furnitureId/video") {
                timeout {
                    requestTimeoutMillis = Long.MAX_VALUE
                    socketTimeoutMillis = Long.MAX_VALUE
                }
                if (onProgress != null) {
                    onUpload { bytesSentTotal, contentLength ->
                        if (contentLength != null && contentLength > 0) {
                            val progress = (bytesSentTotal.toDouble() / contentLength.toDouble()).toFloat()
                            onProgress(progress.coerceIn(0f, 1f))
                        }
                    }
                }
                if (!token.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("video", videoBytes, Headers.build {
                                append(HttpHeaders.ContentType, "video/mp4")
                                append(HttpHeaders.ContentDisposition, "filename=\"furniture_video.mp4\"")
                            })
                        }
                    )
                )
            }
            response.body()
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Upload failed")
        }
    }

    suspend fun updateFurniture(id: Long, furniture: Furniture): ApiResponse<Furniture> {
        val endpoint = "furniture/$id"
        return try {
            ApiClient.put(endpoint, furniture)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("PUT", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to update listing")
        }
    }

    suspend fun deleteFurniture(id: Long): ApiResponse<Unit> {
        val endpoint = "furniture/$id"
        return try {
            ApiClient.delete(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("DELETE", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to delete listing")
        }
    }

    suspend fun trackFurnitureEvent(id: Long, event: String): ApiResponse<Unit> {
        val endpoint = "furniture/$id/track?event=${event.encodeURLParameter()}"
        return try {
            ApiClient.post(endpoint, null)
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            ApiResponse(success = true)
        }
    }

    suspend fun trackShopEvent(id: Long, event: String): ApiResponse<Unit> {
        val endpoint = "shops/$id/track?event=${event.encodeURLParameter()}"
        return try {
            ApiClient.post(endpoint, null)
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            ApiResponse(success = true)
        }
    }

    suspend fun trackRoomEvent(id: Long, event: String): ApiResponse<Unit> {
        val endpoint = "rooms/$id/track?event=${event.encodeURLParameter()}"
        return try {
            ApiClient.post(endpoint, null)
        } catch (c: CancellationException) {
            throw c
        } catch (_: Throwable) {
            ApiResponse(success = true)
        }
    }

    suspend fun boostFurnitureItem(id: Long, durationDays: Int = 7, paymentRef: String? = null): ApiResponse<Furniture> {
        return try {
            val url = "furniture/$id/boost?durationDays=$durationDays" + if (paymentRef != null) "&paymentRef=$paymentRef" else ""
            ApiClient.post(url, null)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to boost item")
        }
    }

    suspend fun uploadProfileImage(imageBytes: ByteArray): ApiResponse<String> {
        if (imageBytes.isEmpty()) {
            return ApiResponse(success = false, message = "Selected image file is empty")
        }
        return try {
            val (mimeType, fileName) = detectImageMimeAndName(imageBytes)
            val token = ApiClient.getToken()
            val response = ApiClient.client.post("users/profile/image") {
                if (!token.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
                // Let Ktor's MultiPartFormDataContent set the Content-Type with boundary
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("image", imageBytes, Headers.build {
                                append(HttpHeaders.ContentType, mimeType)
                                append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                            })
                        }
                    )
                )
            }
            if (response.status.value in 200..299) {
                response.body()
            } else {
                ApiResponse(
                    success = false,
                    message = "Profile image upload failed (HTTP ${response.status.value})"
                )
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomifyApi: Profile image upload error: ${e.message}")
            ApiResponse(success = false, message = e.message ?: "Upload failed")
        }
    }

    private fun detectImageMimeAndName(bytes: ByteArray): Pair<String, String> {
        if (bytes.size >= 12) {
            val b0 = bytes[0].toInt() and 0xFF
            val b1 = bytes[1].toInt() and 0xFF
            val b2 = bytes[2].toInt() and 0xFF
            val b3 = bytes[3].toInt() and 0xFF
            if (b0 == 0x89 && b1 == 0x50 && b2 == 0x4E && b3 == 0x47) {
                return "image/png" to "profile.png"
            }
            if (b0 == 0x47 && b1 == 0x49 && b2 == 0x46 && b3 == 0x38) {
                return "image/gif" to "profile.gif"
            }
            if (b0 == 'R'.code && b1 == 'I'.code && b2 == 'F'.code && b3 == 'F'.code &&
                (bytes[8].toInt() and 0xFF) == 'W'.code && (bytes[9].toInt() and 0xFF) == 'E'.code &&
                (bytes[10].toInt() and 0xFF) == 'B'.code && (bytes[11].toInt() and 0xFF) == 'P'.code
            ) {
                return "image/webp" to "profile.webp"
            }
        }
        return "image/jpeg" to "profile.jpg"
    }

    // ============================================================
    // AI ROOM ARRANGER
    // ============================================================

    suspend fun visualizeRoom(request: AIRoomRequest): ApiResponse<AIRoomResponse> {
        return try {
            ApiClient.post("ai/visualize", request)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "AI Generation failed")
        }
    }

    suspend fun visualizeCustomRoom(request: AIRoomRequest, imageBytes: ByteArray): ApiResponse<AIRoomResponse> {
        return try {
            val response = ApiClient.client.post("ai/visualize-custom") {
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("request", kotlinx.serialization.json.Json.encodeToString(AIRoomRequest.serializer(), request), Headers.build {
                                append(HttpHeaders.ContentType, "application/json")
                            })
                            append("image", imageBytes, Headers.build {
                                append(HttpHeaders.ContentType, "image/jpeg")
                                append(HttpHeaders.ContentDisposition, "filename=\"room.jpg\"")
                            })
                        }
                    )
                )
            }
            response.body()
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "AI Generation failed")
        }
    }

    // ============================================================
    // CHAT
    // ============================================================

    suspend fun getConversations(userId: Long): ApiResponse<List<Conversation>> {
        val endpoint = "chat/conversations/$userId"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load conversations")
        }
    }

    suspend fun getChatHistory(user1: Long, user2: Long, roomId: Long? = null): ApiResponse<List<ChatMessage>> {
        val query = if (roomId != null) "?user1=$user1&user2=$user2&roomId=$roomId" else "?user1=$user1&user2=$user2"
        val endpoint = "chat/history$query"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("GET", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to load chat history")
        }
    }

    suspend fun sendMessage(message: ChatMessage): ApiResponse<ChatMessage> {
        val endpoint = "chat/send"
        return try {
            ApiClient.post(endpoint, message)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            logApiFailure("POST", endpoint, e)
            ApiResponse(success = false, data = null, message = e.message ?: "Failed to send message")
        }
    }

    // ============================================================
    // VERIFICATION, LOCATIONS & NOTIFICATIONS
    // ============================================================

    suspend fun getLocationSuggestions(query: String): List<String> {
        return try {
            ApiClient.get("rooms/locations/suggestions?query=$query")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            emptyList()
        }
    }

    suspend fun subscribeToNotification(propertyId: Long): ApiResponse<Unit> {
        return try {
            ApiClient.post("notifications/subscribe?propertyId=$propertyId", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to subscribe")
        }
    }

    suspend fun getOwnerNotifiedUsers(ownerId: Long): ApiResponse<List<User>> {
        return try {
            ApiClient.get("notifications/owner/$ownerId/notified-users")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch notified users")
        }
    }

    suspend fun broadcastOwnerAlert(ownerId: Long, title: String, message: String): ApiResponse<BroadcastResult> {
        return try {
            ApiClient.post("notifications/owner/$ownerId/broadcast?title=$title&message=$message", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to broadcast alert")
        }
    }

    suspend fun checkSubscription(propertyId: Long): ApiResponse<Boolean> {
        return try {
            ApiClient.get("notifications/subscribed?propertyId=$propertyId")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, data = false, message = e.message ?: "Failed to check subscription")
        }
    }

    suspend fun getAllAdminProperties(): ApiResponse<List<Room>> {
        return try {
            val rooms = ApiClient.get<List<Room>>("rooms")
            ApiResponse(success = true, data = rooms, message = "Properties retrieved")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch all properties")
        }
    }

    suspend fun getPendingProperties(): ApiResponse<List<Room>> {
        return try {
            ApiClient.get("rooms/admin/pending")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch pending properties")
        }
    }

    suspend fun verifyProperty(id: Long): ApiResponse<Unit> {
        return try {
            val res: ApiResponse<JsonElement> = ApiClient.put("rooms/admin/$id/verify", null)
            ApiResponse(success = res.success, message = res.message, data = Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to verify property")
        }
    }

    suspend fun rejectProperty(id: Long, reason: String): ApiResponse<Unit> {
        return try {
            val res: ApiResponse<JsonElement> = ApiClient.put("rooms/admin/$id/reject", mapOf("reason" to reason))
            ApiResponse(success = res.success, message = res.message, data = Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to reject property")
        }
    }

    suspend fun getPendingUsers(): ApiResponse<List<User>> {
        return try {
            ApiClient.get("admin-management/users/pending")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch pending users")
        }
    }

    suspend fun verifyUser(id: Long): ApiResponse<User> {
        return try {
            ApiClient.put("admin-management/users/$id/verify", null)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to verify user")
        }
    }

    suspend fun rejectUser(id: Long, reason: String): ApiResponse<User> {
        return try {
            ApiClient.put("admin-management/users/$id/reject", mapOf("reason" to reason))
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to reject user")
        }
    }

    suspend fun getAllUsers(): ApiResponse<List<User>> {
        return try {
            ApiClient.get("admin-management/users")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch users")
        }
    }

    suspend fun suspendUser(id: Long): ApiResponse<User> {
        return try {
            ApiClient.put("admin-management/users/$id/suspend", null)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to suspend user")
        }
    }

    suspend fun unsuspendUser(id: Long): ApiResponse<User> {
        return try {
            ApiClient.put("admin-management/users/$id/unsuspend", null)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to unsuspend user")
        }
    }

    suspend fun suspendProperty(id: Long): ApiResponse<Unit> {
        return try {
            val res: ApiResponse<JsonElement> = ApiClient.put("rooms/admin/$id/suspend", null)
            ApiResponse(success = res.success, message = res.message, data = Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to suspend property")
        }
    }

    suspend fun unsuspendProperty(id: Long): ApiResponse<Unit> {
        return try {
            val res: ApiResponse<JsonElement> = ApiClient.put("rooms/admin/$id/unsuspend", null)
            ApiResponse(success = res.success, message = res.message, data = Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to unsuspend property")
        }
    }

    suspend fun getAllBookingsAdmin(): ApiResponse<List<org.com.model.Booking>> {
        return try {
            ApiClient.get("admin-management/bookings")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch bookings")
        }
    }

    suspend fun getSystemLogs(): ApiResponse<List<org.com.model.SystemLog>> {
        return try {
            ApiClient.get("admin-management/system-logs")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch system logs")
        }
    }

    suspend fun getAdministrators(): ApiResponse<List<User>> {
        return try {
            ApiClient.get("admin-management/administrators")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch administrators")
        }
    }

    suspend fun createAdmin(user: User): ApiResponse<User> {
        return try {
            ApiClient.post("admin-management/administrators", user)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to create administrator")
        }
    }

    suspend fun getAdminStats(): ApiResponse<AdminStats> {
        return try {
            ApiClient.get("admin-management/stats")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to fetch admin stats")
        }
    }

    suspend fun deleteAdmin(id: Long): ApiResponse<Unit> {
        return try {
            ApiClient.delete("admin-management/administrators/$id")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse(success = false, message = e.message ?: "Failed to delete administrator")
        }
    }

    // ============================================================
    // ANALYTICS
    // ============================================================

    suspend fun getAnalyticsPriceRanges(): ApiResponse<List<PriceRangeAnalytics>> {
        return try {
            ApiClient.get("analytics/price-ranges")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch price ranges")
        }
    }

    suspend fun getAnalyticsMostBookedAreas(): ApiResponse<List<AreaBookingAnalytics>> {
        return try {
            ApiClient.get("analytics/most-booked-areas")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch booked areas")
        }
    }

    suspend fun getAnalyticsMonthlyTrends(): ApiResponse<List<MonthlyTrendAnalytics>> {
        return try {
            ApiClient.get("analytics/monthly-trends")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch monthly trends")
        }
    }

    suspend fun getAnalyticsTopRooms(): ApiResponse<List<TopRoomAnalytics>> {
        return try {
            ApiClient.get("analytics/top-rooms")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch top rooms")
        }
    }

    // ============================================================
    // REVIEWS
    // ============================================================

    suspend fun getRoomReviews(roomId: Long): ApiResponse<List<Review>> {
        return try {
            ApiClient.get("reviews/room/$roomId")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch reviews")
        }
    }

    suspend fun createReview(review: Review): ApiResponse<Review> {
        return try {
            ApiClient.post("reviews", review)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to submit review")
        }
    }

    // ============================================================
    // PAYMENTS & FINANCES
    // ============================================================

    suspend fun processPayment(bookingId: Long, phone: String, amount: Double, provider: String = "M-PESA", userId: Long? = null): ApiResponse<Payment> {
        return try {
            val payload = mutableMapOf<String, Any>(
                "bookingId" to bookingId,
                "phone" to phone,
                "amount" to amount,
                "provider" to provider
            )
            if (userId != null) {
                payload["userId"] = userId
            }
            ApiClient.post("payments/checkout", payload)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Payment failed")
        }
    }

    suspend fun processMarketCheckout(request: org.com.model.MarketCheckoutRequest): org.com.model.MarketCheckoutResult {
        return try {
            val response = ApiClient.post<ApiResponse<org.com.model.MarketCheckoutResponseData>>("market-orders/checkout", request)
            if (response.success && response.data != null) {
                org.com.model.MarketCheckoutResult(
                    success = true,
                    order = response.data.order,
                    payment = response.data.payment,
                    referenceNumber = response.data.referenceNumber ?: response.data.order?.referenceNumber ?: response.data.payment?.referenceNumber
                )
            } else {
                org.com.model.MarketCheckoutResult(
                    success = false,
                    errorMessage = response.message ?: "Failed to process market order payment"
                )
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            org.com.model.MarketCheckoutResult(
                success = false,
                errorMessage = e.message ?: "Network error during market payment"
            )
        }
    }

    suspend fun getSellerOrders(): ApiResponse<List<org.com.model.MarketOrder>> {
        return try {
            ApiClient.get("market-orders/seller")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch seller orders")
        }
    }

    suspend fun updateOrderStatus(orderId: Long, newStatus: String): ApiResponse<org.com.model.MarketOrder> {
        return try {
            ApiClient.put("market-orders/$orderId/status?status=$newStatus", null)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to update order status")
        }
    }

    suspend fun getOwnerFinances(ownerId: Long): ApiResponse<FinancesSummary> {
        return try {
            ApiClient.get("payments/finances/$ownerId")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch finances")
        }
    }

    suspend fun getUserPayments(userId: Long): ApiResponse<List<Payment>> {
        return try {
            ApiClient.get("payments/user/$userId")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch payments")
        }
    }

    suspend fun getDalaliStats(): ApiResponse<org.com.model.DalaliStats> {
        return try {
            ApiClient.get("dalali/stats")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch dalali stats")
        }
    }

    suspend fun getOwnerSupportiveAgents(): ApiResponse<List<User>> {
        return try {
            ApiClient.get("dalali/owner-agents")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to load supportive agents")
        }
    }

    suspend fun createOwnerSupportiveAgent(
        name: String,
        phone: String,
        password: String,
        locationArea: String,
        assignToMyProperties: Boolean = true
    ): ApiResponse<User> {
        return try {
            val payload = mapOf(
                "name" to name,
                "phone" to phone,
                "password" to password,
                "locationArea" to locationArea,
                "assignToMyProperties" to assignToMyProperties
            )
            ApiClient.post("dalali/owner-agents", payload)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to save supportive agent")
        }
    }

    suspend fun removeOwnerSupportiveAgent(agentId: Long): ApiResponse<Unit> {
        return try {
            ApiClient.delete("dalali/owner-agents/$agentId")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to unlink supportive agent")
        }
    }

    suspend fun suspendAgentAccess(agentId: Long): ApiResponse<Unit> {
        return try {
            ApiClient.put("dalali/owner-agents/$agentId/suspend", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to suspend agent access")
        }
    }

    suspend fun restoreAgentAccess(agentId: Long): ApiResponse<Unit> {
        return try {
            ApiClient.put("dalali/owner-agents/$agentId/restore", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to restore agent access")
        }
    }

    suspend fun revokeAgentAccess(agentId: Long): ApiResponse<Unit> {
        return try {
            ApiClient.delete("dalali/owner-agents/$agentId/revoke")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to revoke agent authorization")
        }
    }

    suspend fun confirmCashPayment(paymentId: Long): ApiResponse<Payment> {
        return try {
            ApiClient.put("payments/$paymentId/confirm-cash", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to confirm cash payment")
        }
    }

    suspend fun releaseEscrow(paymentId: Long): ApiResponse<Payment> {
        return try {
            ApiClient.put("payments/$paymentId/release-escrow", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to release escrow payment")
        }
    }

    // ============================================================
    // USER SECURITY & PROFILE
    // ============================================================

    suspend fun changePassword(oldPassword: String, newPassword: String): ApiResponse<Unit> {
        return try {
            val payload = mapOf("oldPassword" to oldPassword, "newPassword" to newPassword)
            ApiClient.post("users/change-password", payload)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to change password")
        }
    }

    suspend fun deleteAccount(): ApiResponse<Unit> {
        return try {
            ApiClient.post("users/delete-account", emptyMap<String, String>())
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to delete account")
        }
    }

    // ============================================================
    // IN-APP NOTIFICATIONS
    // ============================================================

    suspend fun getInAppNotifications(userId: Long): ApiResponse<List<InAppNotification>> {
        return try {
            ApiClient.get("notifications/user/$userId")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to fetch notifications")
        }
    }

    suspend fun markNotificationAsRead(notificationId: Long): ApiResponse<Unit> {
        return try {
            ApiClient.put("notifications/$notificationId/read", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to update notification")
        }
    }

    suspend fun getNotificationUnreadCount(userId: Long): ApiResponse<Long> {
        return try {
            ApiClient.get("notifications/user/$userId/unread-count")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to get unread count")
        }
    }

    suspend fun registerFcmToken(userId: Long, fcmToken: String): ApiResponse<Unit> {
        return try {
            val encodedToken = fcmToken.trim().encodeURLParameter()
            ApiClient.post("notifications/register-token?userId=$userId&fcmToken=$encodedToken", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to register push token")
        }
    }

    // ============================================================
    // FORGOT / RESET PASSWORD
    // ============================================================

    suspend fun requestForgotPassword(email: String): ApiResponse<String> {
        return try {
            ApiClient.post("auth/forgot-password", mapOf("email" to email))
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Password reset failed")
        }
    }

    suspend fun resetPassword(email: String, code: String, newPassword: String): ApiResponse<String> {
        return try {
            ApiClient.post(
                "auth/reset-password",
                mapOf("email" to email, "code" to code, "newPassword" to newPassword)
            )
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Password reset failed")
        }
    }

    // ============================================================
    // SEASONAL & PROMOTIONAL ADVERTISEMENT CAMPAIGNS
    // ============================================================

    suspend fun getActiveCampaigns(placement: String = "ALL"): ApiResponse<List<PromoCampaign>> {
        return try {
            ApiClient.get("campaigns/active?placement=${placement.encodeURLParameter()}")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to load active campaigns")
        }
    }

    suspend fun trackCampaignEvent(id: Long, eventType: String = "impression"): ApiResponse<Unit> {
        return try {
            ApiClient.post("campaigns/$id/track?eventType=${eventType.encodeURLParameter()}", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to track campaign event")
        }
    }

    suspend fun getAdminCampaigns(): ApiResponse<List<PromoCampaign>> {
        return try {
            ApiClient.get("admin/campaigns")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to load campaigns")
        }
    }

    suspend fun createAdminCampaign(campaign: PromoCampaign): ApiResponse<PromoCampaign> {
        return try {
            ApiClient.post("admin/campaigns", campaign)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to create campaign")
        }
    }

    suspend fun updateAdminCampaign(id: Long, campaign: PromoCampaign): ApiResponse<PromoCampaign> {
        return try {
            ApiClient.put("admin/campaigns/$id", campaign)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to update campaign")
        }
    }

    suspend fun toggleAdminCampaign(id: Long): ApiResponse<PromoCampaign> {
        return try {
            ApiClient.put("admin/campaigns/$id/toggle", Unit)
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to toggle campaign")
        }
    }

    suspend fun deleteAdminCampaign(id: Long): ApiResponse<Unit> {
        return try {
            ApiClient.delete("admin/campaigns/$id")
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to delete campaign")
        }
    }
}