package org.com.auth

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.pm.PackageManager
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.auth.api.signin.GoogleSignInStatusCodes
import com.google.android.gms.common.ConnectionResult
import com.google.android.gms.common.GoogleApiAvailability
import com.google.android.gms.common.api.ApiException
import com.google.android.gms.common.api.CommonStatusCodes
import java.security.MessageDigest

private const val TAG = "RoomifyGoogleSignIn"
private const val FALLBACK_WEB_CLIENT_ID = "662625007473-omvhko9nmerj4slfrsu7cibeeenl6lt7.apps.googleusercontent.com"

private fun readInstalledApkSha1(context: Context): String? {
    return try {
        val signatures = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val info = context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNING_CERTIFICATES
            )
            info.signingInfo?.let { si ->
                if (si.hasMultipleSigners()) si.apkContentsSigners else si.signingCertificateHistory
            }
        } else {
            @Suppress("DEPRECATION")
            context.packageManager.getPackageInfo(
                context.packageName,
                PackageManager.GET_SIGNATURES
            ).signatures
        }
        val certBytes = signatures?.firstOrNull()?.toByteArray() ?: return null
        val digest = MessageDigest.getInstance("SHA-1").digest(certBytes)
        digest.joinToString(":") { b -> "%02X".format(b.toInt() and 0xFF) }
    } catch (_: Throwable) {
        null
    }
}

@Composable
actual fun rememberGoogleSignInLauncher(): GoogleSignInLauncher {
    val context = LocalContext.current
    var callbackState by remember { mutableStateOf<((String?) -> Unit)?>(null) }

    val webClientIdResource = remember(context) {
        context.resources.getIdentifier("default_web_client_id", "string", context.packageName)
    }
    val webClientId = remember(context, webClientIdResource) {
        val id = if (webClientIdResource == 0) "" else context.getString(webClientIdResource)
        if (id.isBlank()) FALLBACK_WEB_CLIENT_ID else id
    }
    val signInClient = remember(context, webClientId) {
        val options = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
            .requestEmail()
            .requestProfile()
            .requestIdToken(webClientId)
            .build()
        GoogleSignIn.getClient(context, options)
    }

    val activityResultLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        val callback = callbackState ?: return@rememberLauncherForActivityResult
        callbackState = null

        val data = result.data
        if (data == null) {
            if (result.resultCode == Activity.RESULT_CANCELED) {
                Log.i(TAG, "Google Sign-In cancelled by user (resultCode=RESULT_CANCELED, data=null)")
                GoogleSignInErrorStore.recordError("Google sign-in was cancelled.", cancelledByUser = true)
            } else {
                Log.e(TAG, "Google Sign-In returned empty intent (resultCode=${result.resultCode})")
                GoogleSignInErrorStore.recordError(
                    "Google Sign-In could not complete (empty response, code ${result.resultCode})."
                )
            }
            callback(null)
            return@rememberLauncherForActivityResult
        }

        // Always parse the GoogleSignIn intent even when resultCode != RESULT_OK:
        // Play Services returns RESULT_CANCELED alongside ApiException details (e.g. DEVELOPER_ERROR 10).
        try {
            val account = GoogleSignIn.getSignedInAccountFromIntent(data)
                .getResult(ApiException::class.java)
            val idToken = account?.idToken
            if (idToken.isNullOrBlank()) {
                Log.e(TAG, "Google Sign-In succeeded but idToken was null/blank (webClientId=$webClientId)")
                GoogleSignInErrorStore.recordError(
                    "Google Sign-In did not return an ID token. Verify default_web_client_id matches your Firebase Web OAuth client."
                )
                callback(null)
            } else {
                GoogleSignInErrorStore.clear()
                callback(idToken)
            }
        } catch (e: ApiException) {
            val statusName = CommonStatusCodes.getStatusCodeString(e.statusCode)
            Log.e(
                TAG,
                "Google Sign-In failed: statusCode=${e.statusCode} ($statusName), " +
                    "resultCode=${result.resultCode}, package=${context.packageName}, webClientId=$webClientId",
                e
            )
            when (e.statusCode) {
                GoogleSignInStatusCodes.SIGN_IN_CANCELLED,
                CommonStatusCodes.CANCELED -> {
                    GoogleSignInErrorStore.recordError("Google sign-in was cancelled.", cancelledByUser = true)
                }
                CommonStatusCodes.DEVELOPER_ERROR -> {
                    val apkSha1 = readInstalledApkSha1(context)
                    val shaHint = if (apkSha1 != null) " (SHA-1: $apkSha1)" else ""
                    Log.e(TAG, "DEVELOPER_ERROR (10): Missing Android OAuth client for package=${context.packageName}$shaHint")
                    GoogleSignInErrorStore.recordError(
                        "Google Sign-In config error (Error 10). Add an Android OAuth client in Google Cloud/Firebase for ${context.packageName}$shaHint."
                    )
                }
                CommonStatusCodes.NETWORK_ERROR -> {
                    GoogleSignInErrorStore.recordError(
                        "Network error during Google Sign-In. Check your internet connection and try again."
                    )
                }
                GoogleSignInStatusCodes.SIGN_IN_FAILED -> {
                    GoogleSignInErrorStore.recordError(
                        "Google Sign-In failed (Error 12500). Ensure a Google account is signed in on this device and Play Services is up to date."
                    )
                }
                GoogleSignInStatusCodes.SIGN_IN_CURRENTLY_IN_PROGRESS -> {
                    GoogleSignInErrorStore.recordError(
                        "Google Sign-In is already in progress. Please wait a moment and try again."
                    )
                }
                else -> {
                    GoogleSignInErrorStore.recordError(
                        "Google Sign-In failed (Error ${e.statusCode}: $statusName). Please try again."
                    )
                }
            }
            callback(null)
        } catch (e: Exception) {
            Log.e(TAG, "Unexpected error reading Google Sign-In result", e)
            GoogleSignInErrorStore.recordError("Google Sign-In failed: ${e.message ?: "unexpected error"}")
            callback(null)
        }
    }

    return remember(context, signInClient, activityResultLauncher) {
        GoogleSignInLauncher { onResult ->
            GoogleSignInErrorStore.clear()

            val playServicesStatus = GoogleApiAvailability.getInstance()
                .isGooglePlayServicesAvailable(context)
            if (playServicesStatus != ConnectionResult.SUCCESS) {
                val statusName = GoogleApiAvailability.getInstance().getErrorString(playServicesStatus)
                Log.e(TAG, "Google Play Services unavailable: status=$playServicesStatus ($statusName)")
                GoogleSignInErrorStore.recordError(
                    "Google Play Services is required for Google Sign-In ($statusName)."
                )
                onResult(null)
                return@GoogleSignInLauncher
            }

            callbackState = onResult
            val launchPicker = {
                try {
                    activityResultLauncher.launch(signInClient.signInIntent)
                } catch (e: ActivityNotFoundException) {
                    Log.e(TAG, "Google Sign-In activity not found on device", e)
                    callbackState = null
                    GoogleSignInErrorStore.recordError(
                        "Google Sign-In is not available on this device."
                    )
                    onResult(null)
                } catch (e: Exception) {
                    Log.e(TAG, "Failed to launch Google Sign-In intent", e)
                    callbackState = null
                    GoogleSignInErrorStore.recordError(
                        "Could not start Google Sign-In: ${e.message ?: "unknown error"}"
                    )
                    onResult(null)
                }
            }

            // Sign out cached client session so users can pick any Google account;
            // still launch the picker even if signOut fails (e.g. first-time login).
            signInClient.signOut().addOnCompleteListener {
                launchPicker()
            }
        }
    }
}
