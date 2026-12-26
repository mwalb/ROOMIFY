package org.com.model

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class AuthResponse(

    @SerialName("success")
    val success: Boolean = false,

    @SerialName("message")
    val message: String = "",

    @SerialName("user")
    val user: User? = null,

    @SerialName("token")
    val token: String? = null,

    @SerialName("requiresRoleSelection")
    val requiresRoleSelection: Boolean = false,

    @SerialName("email")
    val email: String? = null,

    @SerialName("name")
    val name: String? = null,

    @SerialName("expiresAt")
    val expiresAt: Long? = null,

    @SerialName("sessionDurationMs")
    val sessionDurationMs: Long? = null
) {

    fun isAuthenticated(): Boolean {
        return success && !token.isNullOrBlank()
    }

    fun hasUser(): Boolean {
        return user != null
    }

    fun isFailure(): Boolean {
        return !success
    }

    companion object {

        fun empty(): AuthResponse {
            return AuthResponse()
        }
    }
}