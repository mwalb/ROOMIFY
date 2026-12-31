package org.com.network

import io.ktor.client.call.body
import io.ktor.client.request.forms.MultiPartFormDataContent
import io.ktor.client.request.forms.formData
import io.ktor.client.request.header
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.Headers
import io.ktor.http.HttpHeaders
import io.ktor.http.encodeURLParameter
import kotlinx.coroutines.CancellationException
import org.com.model.*

class ServiceRequestApi {

    suspend fun findFundis(
        category: String? = null,
        lat: Double? = null,
        lng: Double? = null,
        verifiedOnly: Boolean = false
    ): ApiResponse<List<FundiListing>> {
        val params = mutableListOf<String>()
        val ignoredTokens = setOf("all", "zote", "null", "nan")
        val cleanCategory = category?.trim()?.takeIf { it.isNotEmpty() && it.lowercase() !in ignoredTokens }
        if (cleanCategory != null) params.add("category=${cleanCategory.encodeURLParameter()}")
        if (lat != null && lat.isFinite() && lng != null && lng.isFinite()) {
            params.add("lat=$lat")
            params.add("lng=$lng")
        }
        if (verifiedOnly) params.add("verifiedOnly=true")
        val query = if (params.isEmpty()) "" else "?${params.joinToString("&")}"
        val endpoint = "service-requests/fundis$query"
        return try {
            ApiClient.get(endpoint)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            val status = (e as? ApiException)?.statusCode ?: 0
            println("[ServiceRequestApi] GET ${ApiClient.fullEndpointUrl(endpoint)} failed (HTTP $status): ${e.message}")
            ApiResponse.failure(e.message ?: "Failed to load Fundis")
        }
    }

    suspend fun create(payload: ServiceRequestCreatePayload): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests", payload)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to create service request")
        }
    }

    suspend fun createQuick(payload: ServiceRequestCreatePayload): ApiResponse<List<ServiceRequest>> {
        return try {
            ApiClient.post("service-requests/quick", payload.copy(quickRequest = true))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to send quick request")
        }
    }

    suspend fun getMine(): ApiResponse<List<ServiceRequest>> {
        return try {
            ApiClient.get("service-requests/mine")
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to load your service requests")
        }
    }

    suspend fun getIncoming(): ApiResponse<List<ServiceRequest>> {
        return try {
            ApiClient.get("service-requests/incoming")
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to load incoming requests")
        }
    }

    suspend fun accept(id: Long, agreedPrice: Double? = null): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/accept", ServiceRequestPriceBody(agreedPrice))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to accept request")
        }
    }

    suspend fun decline(id: Long, reason: String? = null): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/decline", ServiceRequestReasonBody(reason))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to decline request")
        }
    }

    suspend fun counterOffer(id: Long, price: Double, note: String? = null): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/counter-offer", ServiceRequestCounterOfferBody(price, note))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to send counter-offer")
        }
    }

    suspend fun start(id: Long): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/start", Unit)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to start job")
        }
    }

    suspend fun complete(id: Long, agreedPrice: Double? = null): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/complete", ServiceRequestPriceBody(agreedPrice))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to complete job")
        }
    }

    suspend fun cancel(id: Long, reason: String? = null): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/cancel", ServiceRequestReasonBody(reason))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to cancel request")
        }
    }

    suspend fun confirm(id: Long): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/confirm", Unit)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to confirm completion")
        }
    }

    suspend fun rate(id: Long, rating: Int, comment: String? = null): ApiResponse<ServiceRequest> {
        return try {
            ApiClient.post("service-requests/$id/rate", ServiceRequestRateBody(rating, comment))
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Failed to submit rating")
        }
    }

    suspend fun uploadPhoto(bytes: ByteArray, fileName: String = "job_photo.jpg"): ApiResponse<String> {
        return try {
            val token = ApiClient.getToken()
            val response = ApiClient.client.post("service-requests/upload-photo") {
                if (!token.isNullOrBlank()) {
                    header(HttpHeaders.Authorization, "Bearer $token")
                }
                setBody(
                    MultiPartFormDataContent(
                        formData {
                            append("image", bytes, Headers.build {
                                append(HttpHeaders.ContentType, "image/jpeg")
                                append(HttpHeaders.ContentDisposition, "filename=\"$fileName\"")
                            })
                        }
                    )
                )
            }
            response.body()
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            ApiResponse.failure(e.message ?: "Photo upload failed")
        }
    }
}
