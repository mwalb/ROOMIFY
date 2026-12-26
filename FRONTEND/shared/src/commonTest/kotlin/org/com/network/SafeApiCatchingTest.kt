package org.com.network

import kotlinx.coroutines.CancellationException
import org.com.model.ApiResponse
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SafeApiCatchingTest {

    @Test
    fun returnsBlockResultOnSuccess() {
        val result = safeApiCatching(
            onError = { ApiResponse.failure("should-not-happen") }
        ) {
            ApiResponse.success("ok", "loaded")
        }

        assertTrue(result.success)
        assertEquals("ok", result.data)
    }

    @Test
    fun catchesNonExceptionErrorSuchAsWasmFailToFetch() {
        val result = safeApiCatching<ApiResponse<String>>(
            onError = { t -> ApiResponse.failure(t.message ?: "fallback") }
        ) {
            throw Error("Fail to fetch")
        }

        assertFalse(result.success)
        assertEquals("Fail to fetch", result.message)
    }

    @Test
    fun catchesStandardExceptions() {
        val result = safeApiCatching<ApiResponse<String>>(
            onError = { t -> ApiResponse.failure(t.message ?: "fallback") }
        ) {
            throw IllegalStateException("Connection reset")
        }

        assertFalse(result.success)
        assertEquals("Connection reset", result.message)
    }

    @Test
    fun rethrowsCancellationExceptionForStructuredConcurrency() {
        assertFailsWith<CancellationException> {
            safeApiCatching<ApiResponse<String>>(
                onError = { ApiResponse.failure("swallowed") }
            ) {
                throw CancellationException("Scope cancelled")
            }
        }
    }
}
