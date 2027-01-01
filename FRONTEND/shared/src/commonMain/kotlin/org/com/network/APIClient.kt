package org.com.network

import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.plugins.logging.LogLevel
import io.ktor.client.plugins.logging.Logger
import io.ktor.client.plugins.logging.Logging
import io.ktor.client.request.accept
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.request.url
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.client.statement.bodyAsText
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import org.com.auth.persistSessionToken
import org.com.auth.readPersistedSessionExpiresAt
import org.com.auth.readPersistedSessionToken
import org.com.currentTimeMillis
import org.com.getPlatformBaseUrl

class ApiException(
    val statusCode: Int,
    override val message: String
) : Exception(message)

/**
 * Runs [block] while preserving coroutine [CancellationException] and converting
 * any other [Throwable] (including Kotlin/Wasm `Error("Fail to fetch")`) via [onError].
 */
inline fun <T> safeApiCatching(
    onError: (Throwable) -> T,
    block: () -> T
): T {
    return try {
        block()
    } catch (c: CancellationException) {
        throw c
    } catch (t: Throwable) {
        onError(t)
    }
}

object ApiClient {

    const val DEFAULT_SESSION_DURATION_MS: Long = 24L * 60L * 60L * 1000L

    val MEDIA_BASE_URL: String = getPlatformBaseUrl()
    val BASE_URL: String = "$MEDIA_BASE_URL/api/"
    private var token: String? = null
    private var tokenExpiresAt: Long? = null
    var onSessionExpired: (() -> Unit)? = null

    init {
        println("Roomify API base URL: $BASE_URL")
        println("Roomify Media base URL: $MEDIA_BASE_URL")
    }

    fun fullEndpointUrl(endpoint: String): String =
        "${BASE_URL.trimEnd('/')}/${endpoint.trimStart('/')}"

    /**
     * Resolves a potentially relative image path or full URL into a clean, safe absolute image URL.
     * Returns null if [rawUrl] is null or blank.
     */
    fun resolveImageUrl(rawUrl: String?): String? {
        if (rawUrl.isNullOrBlank()) return null
        val trimmed = rawUrl.trim()
        if (trimmed.isEmpty()) return null

        val cleanPath = trimmed
            .replace(Regex("^https?://(localhost|127\\.0\\.0\\.1|\\[::1\\]|10\\.\\d+\\.\\d+\\.\\d+|172\\.(1[6-9]|2\\d|3[01])\\.\\d+\\.\\d+|192\\.168\\.\\d+\\.\\d+)(:\\d+)?", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^(localhost|127\\.0\\.0\\.1|\\[::1\\]|10\\.\\d+\\.\\d+\\.\\d+|172\\.(1[6-9]|2\\d|3[01])\\.\\d+\\.\\d+|192\\.168\\.\\d+\\.\\d+):\\d+", RegexOption.IGNORE_CASE), "")
            .replace(Regex("^https?://(roomify-api3|roomifytz-api3|roomifytz-api|roomify-api)\\.fly\\.dev(?=/uploads/)", RegexOption.IGNORE_CASE), "")

        if (cleanPath.startsWith("http://", ignoreCase = true) ||
            cleanPath.startsWith("https://", ignoreCase = true) ||
            cleanPath.startsWith("data:", ignoreCase = true) ||
            cleanPath.startsWith("file://", ignoreCase = true) ||
            cleanPath.startsWith("blob:", ignoreCase = true)
        ) {
            return cleanPath
        }

        val base = MEDIA_BASE_URL.trimEnd('/')
        val relative = if (cleanPath.startsWith("/")) cleanPath else "/$cleanPath"
        return "$base$relative"
    }

    /**
     * Resolves a potentially relative path from the backend into a full URL.
     * Handles local/remote hosts, dynamic platform IPs, relative paths, base64 data URLs, and file/blob URIs.
     */
    fun resolveUrl(path: String?): String {
        return resolveImageUrl(path) ?: ""
    }

    fun setToken(newToken: String?, expiresAtMillis: Long? = null) {
        if (newToken.isNullOrBlank()) {
            clearToken()
            return
        }
        val effectiveExpiresAt = expiresAtMillis?.takeIf { it > 0L }
            ?: readPersistedSessionExpiresAt()?.takeIf { it > currentTimeMillis() }
            ?: (currentTimeMillis() + DEFAULT_SESSION_DURATION_MS)
        token = newToken
        tokenExpiresAt = effectiveExpiresAt
        persistSessionToken(newToken, effectiveExpiresAt)
        println("ApiClient: token SET (expiresAt=$effectiveExpiresAt)")
    }

    fun getToken(): String? {
        if (token == null) {
            token = readPersistedSessionToken()
            tokenExpiresAt = readPersistedSessionExpiresAt()
        }
        val exp = tokenExpiresAt
        if (token != null && exp != null && exp > 0L && currentTimeMillis() >= exp) {
            println("ApiClient: persisted token expired (exp=$exp) -> clearing")
            clearToken()
            onSessionExpired?.invoke()
            return null
        }
        return token
    }

    fun getSessionExpiresAt(): Long? {
        getToken()
        return tokenExpiresAt
    }

    fun clearToken() {
        token = null
        tokenExpiresAt = null
        persistSessionToken(null, null)
        RoomifyDataCache.clearSessionScoped()
        println("ApiClient: token CLEARED")
    }

    fun handleUnauthorizedResponse(statusCode: Int, endpoint: String) {
        if (statusCode != 401) return
        val normalized = endpoint.trimStart('/')
        val isCredentialAttempt = normalized.startsWith("auth/login") ||
            normalized.startsWith("auth/register") ||
            normalized.startsWith("auth/google") ||
            normalized.startsWith("auth/phone/") ||
            normalized.startsWith("auth/me")
        if (!isCredentialAttempt && !getToken().isNullOrBlank()) {
            println("ApiClient: received HTTP 401 on $endpoint -> expiring active session")
            clearToken()
            onSessionExpired?.invoke()
        }
    }

    val client = HttpClient {

        install(io.ktor.client.plugins.HttpTimeout) {
            requestTimeoutMillis = 60000
            connectTimeoutMillis = 30000
            socketTimeoutMillis = 60000
        }

        install(ContentNegotiation) {

            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    encodeDefaults = true
                    explicitNulls = false
                    coerceInputValues = true
                }
            )
        }

        install(Logging) {

            logger =
                object : Logger {

                    override fun log(
                        message: String
                    ) {
                        println("Ktor: $message")
                    }
                }

            // Keep production logging quiet to avoid console I/O overhead during silent hot-reloads
            level = LogLevel.NONE
        }

        defaultRequest {

            url(BASE_URL)

            accept(
                ContentType.Application.Json
            )

            getToken()?.let { jwt ->

                header(
                    HttpHeaders.Authorization,
                    "Bearer $jwt"
                )
            }
        }
    }


    fun parseErrorMessage(errorText: String, statusCode: Int): String {
        if (errorText.isNotBlank()) {
            val trimmed = errorText.trim()
            try {
                val json = Json { ignoreUnknownKeys = true; isLenient = true }.parseToJsonElement(trimmed)
                if (json is JsonObject) {
                    val msg = (json["message"] as? JsonPrimitive)?.content
                        ?: (json["error"] as? JsonPrimitive)?.content
                        ?: (json["details"] as? JsonPrimitive)?.content
                    if (!msg.isNullOrBlank()) {
                        return msg
                    }
                }
            } catch (_: Exception) {}

            if (!trimmed.startsWith("<") && !trimmed.startsWith("{")) {
                return trimmed
            }
        }

        return when (statusCode) {
            400 -> "Bad request: Please verify all required form fields."
            401 -> "Authentication required: Please log in to perform this action."
            403 -> "Access denied: You do not have permission to perform this action."
            404 -> "Resource not found on server."
            413 -> "Payload too large: Selected files exceed the maximum allowed upload size."
            500 -> "Internal server error: A server issue occurred. Please try again."
            else -> "Request failed with status code $statusCode"
        }
    }

    // ============================================================
    // GET
    // ============================================================

    suspend inline fun <reified T> get(
        endpoint: String
    ): T {
        val fullUrl = fullEndpointUrl(endpoint)
        println("ApiClient: GET $endpoint")
        return safeApiCatching(
            onError = { t ->
                if (t is ApiException) throw t
                println("[ApiClient] Network failure on GET $fullUrl: ${t.message}")
                throw ApiException(0, t.message?.takeIf { it.isNotBlank() } ?: "Network error: Please check your connection.")
            }
        ) {
            val response = client.get {
                url(endpoint)
            }
            if (response.status.value in 200..299) {
                response.body()
            } else {
                handleUnauthorizedResponse(response.status.value, endpoint)
                val errorText = try { response.bodyAsText() } catch (_: Throwable) { "" }
                val errorMsg = parseErrorMessage(errorText, response.status.value)
                println("[ApiClient] HTTP ${response.status.value} on GET $fullUrl: $errorMsg")
                throw ApiException(response.status.value, errorMsg)
            }
        }
    }


    // ============================================================
    // POST
    // ============================================================

    suspend inline fun <reified T> post(
        endpoint: String,
        body: Any?
    ): T {
        val fullUrl = fullEndpointUrl(endpoint)
        println("ApiClient: POST $endpoint")
        return safeApiCatching(
            onError = { t ->
                if (t is ApiException) throw t
                println("[ApiClient] Network failure on POST $fullUrl: ${t.message}")
                throw ApiException(0, t.message?.takeIf { it.isNotBlank() } ?: "Network error: Please check your connection.")
            }
        ) {
            val response = client.post {
                url(endpoint)
                if (body != null && body !== Unit) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
            if (response.status.value in 200..299) {
                RoomifyDataCache.markStaleForEndpoint(endpoint)
                response.body()
            } else {
                handleUnauthorizedResponse(response.status.value, endpoint)
                val errorText = try { response.bodyAsText() } catch (_: Throwable) { "" }
                val errorMsg = parseErrorMessage(errorText, response.status.value)
                println("[ApiClient] HTTP ${response.status.value} on POST $fullUrl: $errorMsg")
                throw ApiException(response.status.value, errorMsg)
            }
        }
    }


    // ============================================================
    // PUT
    // ============================================================

    suspend inline fun <reified T> put(
        endpoint: String,
        body: Any?
    ): T {
        val fullUrl = fullEndpointUrl(endpoint)
        println("ApiClient: PUT $endpoint")
        return safeApiCatching(
            onError = { t ->
                if (t is ApiException) throw t
                println("[ApiClient] Network failure on PUT $fullUrl: ${t.message}")
                throw ApiException(0, t.message?.takeIf { it.isNotBlank() } ?: "Network error: Please check your connection.")
            }
        ) {
            val response = client.put {
                url(endpoint)
                if (body != null && body !== Unit) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
            if (response.status.value in 200..299) {
                RoomifyDataCache.markStaleForEndpoint(endpoint)
                response.body()
            } else {
                handleUnauthorizedResponse(response.status.value, endpoint)
                val errorText = try { response.bodyAsText() } catch (_: Throwable) { "" }
                val errorMsg = parseErrorMessage(errorText, response.status.value)
                println("[ApiClient] HTTP ${response.status.value} on PUT $fullUrl: $errorMsg")
                throw ApiException(response.status.value, errorMsg)
            }
        }
    }


    // ============================================================
    // DELETE
    // ============================================================

    suspend inline fun <reified T> delete(
        endpoint: String
    ): T {
        val fullUrl = fullEndpointUrl(endpoint)
        println("ApiClient: DELETE $endpoint")
        return safeApiCatching(
            onError = { t ->
                if (t is ApiException) throw t
                println("[ApiClient] Network failure on DELETE $fullUrl: ${t.message}")
                throw ApiException(0, t.message?.takeIf { it.isNotBlank() } ?: "Network error: Please check your connection.")
            }
        ) {
            val response = client.delete {
                url(endpoint)
            }
            if (response.status.value in 200..299) {
                RoomifyDataCache.markStaleForEndpoint(endpoint)
                response.body()
            } else {
                handleUnauthorizedResponse(response.status.value, endpoint)
                val errorText = try { response.bodyAsText() } catch (_: Throwable) { "" }
                val errorMsg = parseErrorMessage(errorText, response.status.value)
                println("[ApiClient] HTTP ${response.status.value} on DELETE $fullUrl: $errorMsg")
                throw ApiException(response.status.value, errorMsg)
            }
        }
    }


    // ============================================================
    // CLOSE
    // ============================================================

    fun close() {
        client.close()
    }
}
