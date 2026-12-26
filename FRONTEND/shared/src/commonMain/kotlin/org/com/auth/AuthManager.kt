package org.com.auth

import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.com.currentTimeMillis
import org.com.model.GoogleLoginRequest
import org.com.model.GoogleRegisterRequest
import org.com.model.LoginRequest
import org.com.model.RegisterRequest
import org.com.model.User
import org.com.model.isDalali
import org.com.model.isOwner
import org.com.model.isUserSuspended
import org.com.model.isVerified
import org.com.network.ApiClient
import org.com.network.RoomifyApi

class AuthManager {

    private val _authState = MutableStateFlow<AuthState>(AuthState.LoggedOut)
    val authState: StateFlow<AuthState> = _authState.asStateFlow()

    private val _sessionExpiredMessage = MutableStateFlow<String?>(null)
    val sessionExpiredMessage: StateFlow<String?> = _sessionExpiredMessage.asStateFlow()

    private var currentSession: UserSession? = null

    init {
        ApiClient.onSessionExpired = {
            expireSession()
        }
    }

    fun getSession(): UserSession? = currentSession

    fun clearSessionExpiredMessage() {
        _sessionExpiredMessage.value = null
    }

    fun expireSession(message: String = "Your session has expired. Please log in again.") {
        ApiClient.clearToken()
        currentSession = null
        _sessionExpiredMessage.value = message
        _authState.value = AuthState.LoggedOut
    }

    fun checkSessionExpiry(): Boolean {
        val current = _authState.value as? AuthState.Authenticated ?: return false
        val apiExpiresAt = ApiClient.getSessionExpiresAt()
        if (_authState.value !is AuthState.Authenticated) {
            return true
        }
        val expiresAt = apiExpiresAt ?: current.expiresAt
        if (expiresAt != null && expiresAt > 0L && currentTimeMillis() >= expiresAt) {
            expireSession()
            return true
        }
        return false
    }

    // ============================================================
    // LOGIN
    // ============================================================

    suspend fun login(email: String, password: String) {
        _authState.value = AuthState.Loading

        try {
            println("AuthManager: Logging in $email")
            val request = LoginRequest(
                email = email,
                password = password
            )
            val response = RoomifyApi.login(request)
            handleResponse(response)

        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Login error: ${e.message}")
            _authState.value = AuthState.Error(getUserFriendlyError(e.message ?: "Login failed"))
        }
    }

    suspend fun loginWithPhoneOtp(phone: String, code: String) {
        _authState.value = AuthState.Loading

        try {
            println("AuthManager: Verifying phone OTP for $phone")
            val response = RoomifyApi.verifyPhoneLoginOtp(phone = phone, code = code)
            handleResponse(response)
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Phone OTP login error: ${e.message}")
            _authState.value = AuthState.Error(getUserFriendlyError(e.message ?: "Phone verification failed"))
        }
    }

    // ============================================================
    // REGISTER
    // ============================================================

    suspend fun register(request: RegisterRequest) {
        _authState.value = AuthState.Loading

        try {
            println("AuthManager: Registering ${request.email} as ${request.role}")
            val response = RoomifyApi.register(request)
            handleResponse(response)

        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Register error: ${e.message}")
            _authState.value = AuthState.Error(getUserFriendlyError(e.message ?: "Registration failed"))
        }
    }

    // ============================================================
    // GUEST LOGIN
    // ============================================================

    suspend fun guestLogin() {
        _authState.value = AuthState.Loading

        try {
            println("AuthManager: Guest login")
            val response = RoomifyApi.guestLogin()
            handleResponse(response)

        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Guest login error: ${e.message}")
            _authState.value = AuthState.Error("Guest login failed. Please try again.")
        }
    }

    // ============================================================
    // GOOGLE LOGIN
    // ============================================================

    suspend fun googleLogin(idToken: String, preferredRole: String? = null) {
        _authState.value = AuthState.Loading

        try {
            println("AuthManager: Google login started")
            val request = GoogleLoginRequest(idToken = idToken)
            val response = RoomifyApi.googleLogin(request)
            if (!response.success && response.requiresRoleSelection) {
                _authState.value = AuthState.RequiresGoogleRoleSelection(
                    idToken = idToken,
                    email = response.email.orEmpty(),
                    name = response.name.orEmpty(),
                    preferredRole = preferredRole
                )
            } else {
                handleResponse(response)
            }

        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Google login error: ${e.message}")
            val msg = getUserFriendlyError(e.message?.takeIf { it.isNotBlank() } ?: "Google login failed. Please try again.")
            _authState.value = AuthState.Error(msg)
        }
    }

    // ============================================================
    // GOOGLE REGISTER
    // ============================================================

    suspend fun googleRegister(request: GoogleRegisterRequest) {
        val pendingSelection = _authState.value as? AuthState.RequiresGoogleRoleSelection
        _authState.value = pendingSelection?.copy(isSubmitting = true, errorMessage = null)
            ?: AuthState.Loading

        try {
            println("AuthManager: Google register started for role=${request.role}")
            val response = RoomifyApi.googleRegister(request)
            if (!response.success) {
                val errorMsg = getUserFriendlyError(response.message.ifBlank { "Google registration failed. Please try again." })
                if (pendingSelection != null) {
                    _authState.value = pendingSelection.copy(isSubmitting = false, errorMessage = errorMsg)
                } else {
                    _authState.value = AuthState.Error(errorMsg)
                }
                return
            }
            handleResponse(response)

        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Google register error: ${e.message}")
            val errorMsg = getUserFriendlyError(e.message?.takeIf { it.isNotBlank() } ?: "Google registration failed. Please try again.")
            if (pendingSelection != null) {
                _authState.value = pendingSelection.copy(isSubmitting = false, errorMessage = errorMsg)
            } else {
                _authState.value = AuthState.Error(errorMsg)
            }
        }
    }

    // ============================================================
    // LOGOUT
    // ============================================================

    suspend fun logout() {
        try {
            RoomifyApi.logout()
        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Logout error: ${e.message}")
        } finally {
            ApiClient.clearToken()
            clearPersistedActiveRoute()
            currentSession = null
            _sessionExpiredMessage.value = null
            _authState.value = AuthState.LoggedOut
            println("AuthManager: Logged out")
        }
    }

    // ============================================================
    // RESTORE SESSION
    // ============================================================

    suspend fun restoreSession() {
        val token = ApiClient.getToken()

        if (token.isNullOrBlank()) {
            println("AuthManager: No token to restore")
            _authState.value = AuthState.LoggedOut
            return
        }

        _authState.value = AuthState.Loading

        try {
            val response = RoomifyApi.getCurrentUser()

            if (response.success && response.user != null && !response.token.isNullOrBlank()) {
                val user = response.user!!
                val restoredToken = response.token!!

                if (user.isUserSuspended()) {
                    ApiClient.clearToken()
                    clearPersistedActiveRoute()
                    currentSession = null
                    _authState.value = AuthState.LoggedOut
                } else {
                    val expiresAt = response.expiresAt ?: ApiClient.getSessionExpiresAt()
                    ApiClient.setToken(restoredToken, expiresAt)
                    currentSession = UserSession(user = user, token = restoredToken, expiresAt = expiresAt)
                    _sessionExpiredMessage.value = null
                    _authState.value = AuthState.Authenticated(
                        user = user,
                        token = restoredToken,
                        expiresAt = expiresAt,
                        isRestoredSession = true
                    )
                    println("AuthManager: Session restored for ${user.name}")
                }
            } else {
                ApiClient.clearToken()
                currentSession = null
                _authState.value = AuthState.LoggedOut
            }

        } catch (c: CancellationException) {
            throw c
        } catch (e: Throwable) {
            println("AuthManager: Session restore error: ${e.message}")
            ApiClient.clearToken()
            currentSession = null
            _authState.value = AuthState.LoggedOut
        }
    }

    // ============================================================
    // CLEAR ERROR - ADD THIS!
    // ============================================================

    /**
     * Clear any error state and return to LoggedOut.
     */
    fun clearError() {
        if (_authState.value is AuthState.Error || _authState.value is AuthState.RequiresGoogleRoleSelection) {
            _authState.value = AuthState.LoggedOut
        }
    }

    fun dismissGoogleRoleSelection() {
        if (_authState.value is AuthState.RequiresGoogleRoleSelection) {
            _authState.value = AuthState.LoggedOut
        }
    }

    /**
     * Update the current user state locally after a profile change.
     */
    fun updateCurrentUser(updatedUser: User) {
        val current = _authState.value
        if (current is AuthState.Authenticated) {
            _authState.value = current.copy(user = updatedUser)
            currentSession = currentSession?.copy(user = updatedUser)
            println("AuthManager: Current user updated to ${updatedUser.name}")
        }
    }

    /**
     * Directly set authenticated state (useful for tests or token restore).
     */
    fun setAuthenticatedUser(user: User, token: String = "mock_test_token", expiresAtMillis: Long? = null) {
        ApiClient.setToken(token, expiresAtMillis)
        val effectiveExpiresAt = ApiClient.getSessionExpiresAt()
        currentSession = UserSession(user = user, token = token, expiresAt = effectiveExpiresAt)
        _authState.value = AuthState.Authenticated(
            user = user,
            token = token,
            expiresAt = effectiveExpiresAt,
            isRestoredSession = false
        )
    }

    // ============================================================
    // HELPERS
    // ============================================================

    private fun handleResponse(response: org.com.model.AuthResponse) {
        if (!response.success) {
            val errorMsg = getUserFriendlyError(response.message.ifBlank { "Authentication failed" })
            _authState.value = AuthState.Error(errorMsg)
            return
        }

        val token = response.token
        if (token.isNullOrBlank()) {
            _authState.value = AuthState.Error("Authentication succeeded but no token was returned")
            return
        }

        val user = response.user
        if (user == null) {
            _authState.value = AuthState.Error("Authentication succeeded but no user was returned")
            return
        }

        if (user.isUserSuspended()) {
            ApiClient.clearToken()
            currentSession = null
            _authState.value = AuthState.Error("Your account has been suspended by an Administrator.")
            return
        }

        val expiresAt = response.expiresAt
        ApiClient.setToken(token, expiresAt)
        currentSession = UserSession(user = user, token = token, expiresAt = expiresAt)
        _sessionExpiredMessage.value = null
        _authState.value = AuthState.Authenticated(
            user = user,
            token = token,
            expiresAt = expiresAt,
            isRestoredSession = false
        )
        println("AuthManager: ✅ Authenticated as ${user.name} (${user.role})")
    }

    private fun getUserFriendlyError(message: String): String {
        if (message.isBlank()) return "Something went wrong. Please try again."

        return when {
            message.contains("Invalid credentials", ignoreCase = true) ||
                    message.contains("Invalid email or password", ignoreCase = true) ||
                    (message.contains("Unauthorized", ignoreCase = true) &&
                            !message.contains("Google", ignoreCase = true) &&
                            !message.contains("token", ignoreCase = true)) ->
                "Invalid email or password. Please try again."

            message.contains("User not found", ignoreCase = true) ->
                "No account found with this email address."

            message.contains("Email already", ignoreCase = true) ->
                "This email is already registered. Please login instead."

            message.contains("Password", ignoreCase = true) && message.contains("short", ignoreCase = true) ->
                "Password must be at least 6 characters long."

            message.contains("Network", ignoreCase = true) ||
                    message.contains("timeout", ignoreCase = true) ||
                    message.contains("timed out", ignoreCase = true) ->
                "Connection error. Please check your internet and try again."

            message.contains("Server", ignoreCase = true) ||
                    message.contains("500", ignoreCase = true) ->
                "Server error. Please try again later."

            message.contains("Fail to fetch", ignoreCase = true) ||
                    message.contains("Connection refused", ignoreCase = true) ->
                "Cannot connect to the server. Please check your internet connection."

            else -> message
        }
    }
}

// ============================================================
// USER SESSION - ONLY ONE DEFINITION
// ============================================================

data class UserSession(
    val user: User,
    val token: String,
    val expiresAt: Long? = null
) {
    fun isLoggedIn(): Boolean = token.isNotBlank()
    fun getRole(): String = user.role
    fun getUserId(): Long = user.id
    fun getUserName(): String = user.name
    fun getUserEmail(): String = user.email
}
