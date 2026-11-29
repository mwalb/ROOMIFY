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
import kotlinx.serialization.json.Json
import org.com.getPlatformBaseUrl

object ApiClient {

    val MEDIA_BASE_URL: String = getPlatformBaseUrl()
    val BASE_URL: String = "$MEDIA_BASE_URL/api/"
    private var token: String? = null

    init {
        println("Roomify API base URL: $BASE_URL")
        println("Roomify Media base URL: $MEDIA_BASE_URL")
    }

    /**
     * Resolves a potentially relative path from the backend into a full URL.
     * Handles local/remote hosts, dynamic platform IPs, relative paths, base64 data URLs, and file/blob URIs.
     */
    fun resolveUrl(path: String?): String {
        if (path.isNullOrBlank()) return ""

        val trimmed = path.trim()
        val cleanPath = trimmed
            .replace("http://192.168.12.133:8080", "")
            .replace("https://192.168.12.133:8080", "")
            .replace("http://localhost:8080", "")
            .replace("https://localhost:8080", "")
            .replace("http://127.0.0.1:8080", "")
            .replace("http://10.0.2.2:8080", "")
            .replace("10.0.2.2:8080", "")
            .replace("localhost:8080", "")
            .replace("127.0.0.1:8080", "")

        if (cleanPath.startsWith("http://", ignoreCase = true) ||
            cleanPath.startsWith("https://", ignoreCase = true) ||
            cleanPath.startsWith("data:image", ignoreCase = true) ||
            cleanPath.startsWith("file://", ignoreCase = true) ||
            cleanPath.startsWith("blob:", ignoreCase = true)
        ) {
            return cleanPath
        }

        val base = MEDIA_BASE_URL.trimEnd('/')
        val relative = if (cleanPath.startsWith("/")) cleanPath else "/$cleanPath"
        return "$base$relative"
    }

    fun setToken(newToken: String?) {
        token = newToken

        println(
            "ApiClient: token ${if (newToken != null) "SET" else "CLEARED"}"
        )
    }

    fun getToken(): String? {
        return token
    }

    fun clearToken() {
        token = null
        println("ApiClient: token CLEARED")
    }

    val client = HttpClient {

        install(io.ktor.client.plugins.HttpTimeout) {
            requestTimeoutMillis = 15000
            connectTimeoutMillis = 10000
            socketTimeoutMillis = 15000
        }

        install(ContentNegotiation) {

            json(
                Json {
                    ignoreUnknownKeys = true
                    isLenient = true
                    encodeDefaults = true
                    explicitNulls = false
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

            level = LogLevel.BODY
        }

        defaultRequest {

            url(BASE_URL)

            accept(
                ContentType.Application.Json
            )

            token?.let { jwt ->

                header(
                    HttpHeaders.Authorization,
                    "Bearer $jwt"
                )
            }
        }
    }


    // ============================================================
    // GET
    // ============================================================

    suspend inline fun <reified T> get(
        endpoint: String
    ): T {

        println(
            "ApiClient: GET $endpoint"
        )

        return client
            .get {
                url(endpoint)
                val jwt = token
                if (!jwt.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $jwt")
                }
            }
            .body()
    }


    // ============================================================
    // POST
    // ============================================================

    suspend inline fun <reified T> post(
        endpoint: String,
        body: Any?
    ): T {

        println(
            "ApiClient: POST $endpoint"
        )

        return client
            .post {
                url(endpoint)
                val jwt = token
                if (!jwt.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $jwt")
                }

                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
            .body()
    }


    // ============================================================
    // PUT
    // ============================================================

    suspend inline fun <reified T> put(
        endpoint: String,
        body: Any?
    ): T {

        println(
            "ApiClient: PUT $endpoint"
        )

        return client
            .put {
                url(endpoint)
                val jwt = token
                if (!jwt.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $jwt")
                }

                if (body != null) {
                    contentType(ContentType.Application.Json)
                    setBody(body)
                }
            }
            .body()
    }


    // ============================================================
    // DELETE
    // ============================================================

    suspend inline fun <reified T> delete(
        endpoint: String
    ): T {

        println(
            "ApiClient: DELETE $endpoint"
        )

        return client
            .delete {
                url(endpoint)
                val jwt = token
                if (!jwt.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $jwt")
                }
            }
            .body()
    }


    // ============================================================
    // CLOSE
    // ============================================================

    fun close() {
        client.close()
    }
}
