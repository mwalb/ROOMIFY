package org.com

import android.os.Build
import org.com.config.AppConfig

class AndroidPlatform : Platform {
    override val name: String = "Android ${Build.VERSION.SDK_INT}"
}

actual fun getPlatform(): Platform = AndroidPlatform()

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

private fun isAndroidEmulator(): Boolean =
    (Build.BRAND?.startsWith("generic") == true && Build.DEVICE?.startsWith("generic") == true) ||
        Build.FINGERPRINT?.contains("generic", ignoreCase = true) == true ||
        Build.FINGERPRINT?.contains("emulator", ignoreCase = true) == true ||
        Build.MODEL?.contains("google_sdk", ignoreCase = true) == true ||
        Build.MODEL?.contains("Emulator", ignoreCase = true) == true ||
        Build.MODEL?.contains("Android SDK built for", ignoreCase = true) == true ||
        Build.MANUFACTURER?.contains("Genymotion", ignoreCase = true) == true ||
        Build.PRODUCT?.contains("sdk", ignoreCase = true) == true ||
        Build.HARDWARE?.contains("ranchu", ignoreCase = true) == true ||
        Build.HARDWARE?.contains("goldfish", ignoreCase = true) == true

actual fun getPlatformBaseUrl(): String {
    val runtimeOverride = runCatching {
        System.getProperty("roomify.apiBaseUrl")?.takeIf { it.isNotBlank() }
            ?: System.getenv("ROOMIFY_API_BASE_URL")
    }.getOrNull()
    val runtimeEnv = runCatching {
        System.getProperty("roomify.env")?.takeIf { it.isNotBlank() }
            ?: System.getenv("ROOMIFY_ENV")
    }.getOrNull()

    val localDefault = if (isAndroidEmulator()) {
        "http://10.0.2.2:${AppConfig.LOCAL_PORT}"
    } else {
        "http://localhost:${AppConfig.LOCAL_PORT}"
    }

    return AppConfig.resolveBaseUrl(
        platformDefaultLocalUrl = localDefault,
        runtimeOverrideUrl = runtimeOverride,
        runtimeEnvironment = runtimeEnv
    )
}

actual fun openVideoPlayerModal(videoUrl: String): Boolean = false

actual fun syncWebMapLayer(isMapRoute: Boolean) {}

actual fun showNativeWebMapToast(message: String): Boolean = false
