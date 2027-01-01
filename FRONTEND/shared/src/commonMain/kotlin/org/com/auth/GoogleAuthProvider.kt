package org.com.auth

import androidx.compose.runtime.Composable

fun interface GoogleSignInLauncher {
    fun launchGoogleSignIn(onResult: (idToken: String?) -> Unit)
}

/**
 * Holds diagnostic details from the most recent platform Google Sign-In attempt
 * so UI screens can surface actionable messages instead of a generic failure.
 */
object GoogleSignInErrorStore {
    var lastErrorMessage: String? = null
        private set
    var lastCancelledByUser: Boolean = false
        private set

    fun clear() {
        lastErrorMessage = null
        lastCancelledByUser = false
    }

    fun recordError(message: String, cancelledByUser: Boolean = false) {
        lastErrorMessage = message
        lastCancelledByUser = cancelledByUser
    }
}

@Composable
expect fun rememberGoogleSignInLauncher(): GoogleSignInLauncher
