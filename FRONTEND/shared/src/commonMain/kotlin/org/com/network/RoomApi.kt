package org.com.network

import io.ktor.client.call.body
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.timeout
import io.ktor.client.plugins.onUpload
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.coroutines.CancellationException
import org.com.currentTimeMillis
import org.com.model.Room

data class UploadResult(
    val success: Boolean,
    val message: String = ""
)

class RoomApi {

    private val client =
        ApiClient.client

    /*
     * =========================================================
     * GET ALL ROOMS
     * =========================================================
     *
     * ApiClient already contains:
     *
     * http://localhost:8080/api
     *
     * Therefore:
     *
     * get("rooms")
     *
     * becomes:
     *
     * http://localhost:8080/api/rooms
     */

    suspend fun getAllRooms(): List<Room> {
        val endpoint = "rooms"
        println("RoomApi: GET ${ApiClient.fullEndpointUrl(endpoint)}")
        val token = ApiClient.getToken()
        return try {
            val response = client.get(endpoint) {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                // Add cache buster to prevent stale data
                parameter("t", currentTimeMillis())
            }
            if (response.status.value in 200..299) {
                response.body<List<Room>>().also { rooms ->
                    println("RoomApi: received ${rooms.size} rooms")
                }
            } else {
                ApiClient.handleUnauthorizedResponse(response.status.value, endpoint)
                val errorText = try { response.bodyAsText() } catch (_: Throwable) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                println("[RoomApi] GET ${ApiClient.fullEndpointUrl(endpoint)} failed (HTTP ${response.status.value}): $errorMsg")
                throw ApiException(response.status.value, errorMsg)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: ApiException) {
            throw e
        } catch (e: Throwable) {
            println("[RoomApi] GET ${ApiClient.fullEndpointUrl(endpoint)} failed (HTTP 0): ${e.message}")
            throw ApiException(0, e.message?.takeIf { it.isNotBlank() } ?: "Network error: Please check your connection.")
        }
    }

    suspend fun getMyProperties(): List<Room> {
        println("RoomApi: GET /api/rooms/my-properties")
        return try {
            val token = ApiClient.getToken()
            client
                .get("rooms/my-properties") {
                    if (!token.isNullOrBlank()) {
                        header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                    }
                    parameter("t", currentTimeMillis())
                }
                .body<List<Room>>()
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: failed to fetch my-properties: ${e.message}")
            emptyList()
        }
    }


    /*
     * =========================================================
     * SEARCH
     * =========================================================
     */

    suspend fun searchRooms(
        query: String
    ): List<Room> {
        val endpoint = "rooms/search"
        println("RoomApi: GET ${ApiClient.fullEndpointUrl(endpoint)}?q=$query")
        val token = ApiClient.getToken()
        return try {
            val response = client.get(endpoint) {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                parameter("q", query)
                parameter("t", currentTimeMillis())
            }
            if (response.status.value in 200..299) {
                response.body<List<Room>>()
            } else {
                ApiClient.handleUnauthorizedResponse(response.status.value, endpoint)
                val errorText = try { response.bodyAsText() } catch (_: Throwable) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                println("[RoomApi] GET ${ApiClient.fullEndpointUrl(endpoint)} failed (HTTP ${response.status.value}): $errorMsg")
                throw ApiException(response.status.value, errorMsg)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: ApiException) {
            throw e
        } catch (e: Throwable) {
            println("[RoomApi] GET ${ApiClient.fullEndpointUrl(endpoint)} failed (HTTP 0): ${e.message}")
            throw ApiException(0, e.message?.takeIf { it.isNotBlank() } ?: "Network error: Please check your connection.")
        }
    }


    /*
     * =========================================================
     * GET ROOM BY ID
     * =========================================================
     */

    sealed class RoomLookupResult {
        data class Found(val room: Room) : RoomLookupResult()
        data class DeniedOrMissing(val statusCode: Int, val message: String) : RoomLookupResult()
        data class NetworkError(val message: String) : RoomLookupResult()
    }

    suspend fun lookupRoomById(id: Long): RoomLookupResult {
        val token = ApiClient.getToken()
        return try {
            val response = client.get("rooms/$id") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                parameter("t", currentTimeMillis())
            }
            if (response.status.value in 200..299) {
                RoomLookupResult.Found(response.body<Room>())
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Throwable) { "" }
                val msg = ApiClient.parseErrorMessage(errorText, response.status.value)
                ApiClient.handleUnauthorizedResponse(response.status.value, "rooms/$id")
                RoomLookupResult.DeniedOrMissing(response.status.value, msg)
            }
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("RoomApi: lookupRoomById($id) network failure: ${e.message}")
            RoomLookupResult.NetworkError(e.message ?: "Network error")
        }
    }

    suspend fun getRoomById(
        id: Long
    ): Room? {
        return when (val res = lookupRoomById(id)) {
            is RoomLookupResult.Found -> res.room
            else -> null
        }
    }

    /*
     * =========================================================
     * GET ROOMS BY OWNER
     * =========================================================
     */

    suspend fun getRoomsByOwner(
        ownerId: Long
    ): List<Room> {

        println(
            "RoomApi: GET /api/rooms/owner/$ownerId"
        )

        val token = ApiClient.getToken()
        return try {

            client
                .get("rooms/owner/$ownerId") {
                    if (!token.isNullOrBlank()) {
                        header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                    }
                    parameter("t", currentTimeMillis())
                }
                .body<List<Room>>()

        } catch (c: CancellationException) { throw c } catch (e: Throwable) {

            println(
                "RoomApi: failed to fetch rooms for owner $ownerId: ${e.message}"
            )

            emptyList()
        }
    }

    /*
     * =========================================================
     * CREATE ROOM
     * =========================================================
     */

    suspend fun createRoom(
        room: Room
    ): Room? {
        println("RoomApi: POST /api/rooms")
        val token = ApiClient.getToken()
        val response = client.post("rooms") {
            if (!token.isNullOrBlank()) {
                header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
            }
            setBody(room)
            contentType(ContentType.Application.Json)
        }

        if (response.status.value in 200..299) {
            return try {
                response.body<Room>()
            } catch (c: CancellationException) { throw c } catch (e: Throwable) {
                val apiResp = response.body<org.com.model.ApiResponse<Room>>()
                apiResp.data
            }
        } else {
            val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
            val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
            throw ApiException(response.status.value, errorMsg)
        }
    }

    /*
     * =========================================================
     * UPDATE ROOM
     * =========================================================
     */

    suspend fun updateRoom(
        id: Long,
        room: Room
    ): Room? {
        println("RoomApi: PUT /api/rooms/$id")
        val token = ApiClient.getToken()
        val response = client.put("rooms/$id") {
            if (!token.isNullOrBlank()) {
                header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
            }
            setBody(room)
            contentType(ContentType.Application.Json)
        }

        if (response.status.value in 200..299) {
            return try {
                response.body<Room>()
            } catch (c: CancellationException) { throw c } catch (e: Throwable) {
                val apiResp = response.body<org.com.model.ApiResponse<Room>>()
                apiResp.data
            }
        } else {
            val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
            val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
            throw ApiException(response.status.value, errorMsg)
        }
    }

    /*
     * =========================================================
     * DELETE ROOM
     * =========================================================
     */

    suspend fun deleteRoom(
        id: Long
    ): Boolean {
        println("RoomApi: DELETE /api/rooms/$id")
        return try {
            val response = client.delete("rooms/$id")
            if (response.status.value in 200..299) {
                true
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                throw ApiException(response.status.value, errorMsg)
            }
        } catch (e: ApiException) {
            throw e
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: failed to delete room $id: ${e.message}")
            false
        }
    }

    /*
     * =========================================================
     * MEDIA UPLOADS
     * =========================================================
     */

    suspend fun uploadImages(roomId: Long, imageBytes: List<ByteArray>): UploadResult {
        return try {
            val token = ApiClient.getToken()
            val response = client.post("rooms/$roomId/images") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    io.ktor.client.request.forms.MultiPartFormDataContent(
                        io.ktor.client.request.forms.formData {
                            imageBytes.forEachIndexed { index, bytes ->
                                append("images", bytes, io.ktor.http.Headers.build {
                                    append(io.ktor.http.HttpHeaders.ContentType, "image/jpeg")
                                    append(io.ktor.http.HttpHeaders.ContentDisposition, "filename=\"image_$index.jpg\"")
                                })
                            }
                        }
                    )
                )
            }
            if (response.status.value in 200..299) {
                UploadResult(true, "Images uploaded successfully")
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                UploadResult(false, errorMsg)
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Image upload failed: ${e.message}")
            UploadResult(false, e.message ?: "Image upload failed")
        }
    }

    suspend fun uploadVideo(
        roomId: Long,
        videoBytes: ByteArray,
        onProgress: ((Float) -> Unit)? = null
    ): UploadResult {
        return try {
            val token = ApiClient.getToken()
            val response = client.post("rooms/$roomId/video") {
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
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    io.ktor.client.request.forms.MultiPartFormDataContent(
                        io.ktor.client.request.forms.formData {
                            append("video", videoBytes, io.ktor.http.Headers.build {
                                append(io.ktor.http.HttpHeaders.ContentType, "video/mp4")
                                append(io.ktor.http.HttpHeaders.ContentDisposition, "filename=\"video.mp4\"")
                            })
                        }
                    )
                )
            }
            if (response.status.value in 200..299) {
                UploadResult(true, "Video uploaded successfully")
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                UploadResult(false, errorMsg)
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Video upload failed: ${e.message}")
            UploadResult(false, e.message ?: "Video upload failed")
        }
    }

    suspend fun uploadContract(roomId: Long, contractBytes: ByteArray): UploadResult {
        return try {
            val token = ApiClient.getToken()
            val response = client.post("rooms/$roomId/contract") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    io.ktor.client.request.forms.MultiPartFormDataContent(
                        io.ktor.client.request.forms.formData {
                            append("contract", contractBytes, io.ktor.http.Headers.build {
                                append(io.ktor.http.HttpHeaders.ContentType, "application/pdf")
                                append(io.ktor.http.HttpHeaders.ContentDisposition, "filename=\"contract.pdf\"")
                            })
                        }
                    )
                )
            }
            if (response.status.value in 200..299) {
                UploadResult(true, "Contract uploaded successfully")
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                UploadResult(false, errorMsg)
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Contract upload failed: ${e.message}")
            UploadResult(false, e.message ?: "Contract upload failed")
        }
    }

    suspend fun publishRoom(roomId: Long): UploadResult {
        return try {
            val token = ApiClient.getToken()
            val response = client.put("rooms/$roomId/publish") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
            }
            if (response.status.value in 200..299) {
                UploadResult(true, "Room published successfully")
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                UploadResult(false, errorMsg)
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Room publish failed: ${e.message}")
            UploadResult(false, e.message ?: "Room publish failed")
        }
    }

    suspend fun uploadPropertyImages(propertyId: Long, imageBytes: List<ByteArray>): UploadResult {
        return try {
            val token = ApiClient.getToken()
            val response = client.post("properties/$propertyId/images") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    io.ktor.client.request.forms.MultiPartFormDataContent(
                        io.ktor.client.request.forms.formData {
                            imageBytes.forEachIndexed { index, bytes ->
                                append("images", bytes, io.ktor.http.Headers.build {
                                    append(io.ktor.http.HttpHeaders.ContentType, "image/jpeg")
                                    append(io.ktor.http.HttpHeaders.ContentDisposition, "filename=\"building_image_$index.jpg\"")
                                })
                            }
                        }
                    )
                )
            }
            if (response.status.value in 200..299) {
                UploadResult(true, "Building images uploaded successfully")
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                UploadResult(false, errorMsg)
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Building image upload failed: ${e.message}")
            UploadResult(false, e.message ?: "Building image upload failed")
        }
    }

    suspend fun uploadPropertyVideo(
        propertyId: Long,
        videoBytes: ByteArray,
        onProgress: ((Float) -> Unit)? = null
    ): UploadResult {
        return try {
            val token = ApiClient.getToken()
            val response = client.post("properties/$propertyId/video") {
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
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    io.ktor.client.request.forms.MultiPartFormDataContent(
                        io.ktor.client.request.forms.formData {
                            append("video", videoBytes, io.ktor.http.Headers.build {
                                append(io.ktor.http.HttpHeaders.ContentType, "video/mp4")
                                append(io.ktor.http.HttpHeaders.ContentDisposition, "filename=\"building_video.mp4\"")
                            })
                        }
                    )
                )
            }
            if (response.status.value in 200..299) {
                UploadResult(true, "Building video uploaded successfully")
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                UploadResult(false, errorMsg)
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Building video upload failed: ${e.message}")
            UploadResult(false, e.message ?: "Building video upload failed")
        }
    }

    suspend fun uploadPropertyContract(propertyId: Long, contractBytes: ByteArray): UploadResult {
        return try {
            val token = ApiClient.getToken()
            val response = client.post("properties/$propertyId/contract") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    io.ktor.client.request.forms.MultiPartFormDataContent(
                        io.ktor.client.request.forms.formData {
                            append("contract", contractBytes, io.ktor.http.Headers.build {
                                append(io.ktor.http.HttpHeaders.ContentType, "application/pdf")
                                append(io.ktor.http.HttpHeaders.ContentDisposition, "filename=\"building_contract.pdf\"")
                            })
                        }
                    )
                )
            }
            if (response.status.value in 200..299) {
                UploadResult(true, "Building contract uploaded successfully")
            } else {
                val errorText = try { response.bodyAsText() } catch (_: Exception) { "" }
                val errorMsg = ApiClient.parseErrorMessage(errorText, response.status.value)
                UploadResult(false, errorMsg)
            }
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Building contract upload failed: ${e.message}")
            UploadResult(false, e.message ?: "Building contract upload failed")
        }
    }

    /*
     * =========================================================
     * INTERESTED
     * =========================================================
     */

    suspend fun incrementInterested(roomId: Long): Boolean {
        return try {
            val response = client.post("rooms/$roomId/interested")
            response.status.value in 200..299
        } catch (c: CancellationException) { throw c } catch (e: Throwable) {
            println("RoomApi: Failed to increment interested count: ${e.message}")
            false
        }
    }
}
