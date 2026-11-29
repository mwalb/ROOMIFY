package org.com.network

import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import org.com.currentTimeMillis
import org.com.model.Room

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

        println(
            "RoomApi: GET /api/rooms"
        )

        val token = ApiClient.getToken()
        return client
            .get("rooms") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                // Add cache buster to prevent stale data
                parameter("t", currentTimeMillis())
            }
            .body<List<Room>>()
            .also { rooms ->

                println(
                    "RoomApi: received ${rooms.size} rooms"
                )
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
        } catch (e: Exception) {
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

        println(
            "RoomApi: GET /api/rooms/search?q=$query"
        )

        val token = ApiClient.getToken()
        return client
            .get("rooms/search") {
                if (!token.isNullOrBlank()) {
                    header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                }
                parameter(
                    "q",
                    query
                )
                parameter("t", currentTimeMillis())
            }
            .body<List<Room>>()
    }


    /*
     * =========================================================
     * GET ROOM BY ID
     * =========================================================
     */

    suspend fun getRoomById(
        id: Long
    ): Room? {

        val token = ApiClient.getToken()
        return try {

            client
                .get("rooms/$id") {
                    if (!token.isNullOrBlank()) {
                        header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                    }
                    parameter("t", currentTimeMillis())
                }
                .body<Room>()

        } catch (e: Exception) {

            println(
                "RoomApi: failed to fetch room $id: ${e.message}"
            )

            null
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

        } catch (e: Exception) {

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

        println(
            "RoomApi: POST /api/rooms"
        )

        return try {
            val token = ApiClient.getToken()
            val response =
                client.post("rooms") {
                    if (!token.isNullOrBlank()) {
                        header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                    }
                    setBody(room)
                    contentType(ContentType.Application.Json)
                }

            response.body<Room>()

        } catch (e: Exception) {

            println(
                "RoomApi: failed to create room: ${e.message}"
            )

            null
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

        println(
            "RoomApi: PUT /api/rooms/$id"
        )

        return try {
            val token = ApiClient.getToken()
            val response =
                client.put("rooms/$id") {
                    if (!token.isNullOrBlank()) {
                        header(io.ktor.http.HttpHeaders.Authorization, "Bearer $token")
                    }
                    setBody(room)
                    contentType(ContentType.Application.Json)
                }

            response.body<Room>()

        } catch (e: Exception) {

            println(
                "RoomApi: failed to update room $id: ${e.message}"
            )

            null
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

        println(
            "RoomApi: DELETE /api/rooms/$id"
        )

        return try {

            val response = client.delete("rooms/$id")
            response.status.value in 200..299

        } catch (e: Exception) {

            println(
                "RoomApi: failed to delete room $id: ${e.message}"
            )

            false
        }
    }

    /*
     * =========================================================
     * MEDIA UPLOADS
     * =========================================================
     */

    suspend fun uploadImages(roomId: Long, imageBytes: List<ByteArray>): Boolean {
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
            response.status.value in 200..299
        } catch (e: Exception) {
            println("RoomApi: Image upload failed: ${e.message}")
            false
        }
    }

    suspend fun uploadVideo(roomId: Long, videoBytes: ByteArray): Boolean {
        return try {
            val token = ApiClient.getToken()
            val response = client.post("rooms/$roomId/video") {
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
            response.status.value in 200..299
        } catch (e: Exception) {
            println("RoomApi: Video upload failed: ${e.message}")
            false
        }
    }

    suspend fun uploadContract(roomId: Long, contractBytes: ByteArray): Boolean {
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
            response.status.value in 200..299
        } catch (e: Exception) {
            println("RoomApi: Contract upload failed: ${e.message}")
            false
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
        } catch (e: Exception) {
            println("RoomApi: Failed to increment interested count: ${e.message}")
            false
        }
    }
}
