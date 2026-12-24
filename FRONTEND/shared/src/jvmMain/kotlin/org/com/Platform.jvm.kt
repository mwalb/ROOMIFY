package org.com

import org.com.config.AppConfig

class JVMPlatform : Platform {
    override val name: String = "Java ${System.getProperty("java.version")}"
}

actual fun getPlatform(): Platform = JVMPlatform()

actual fun currentTimeMillis(): Long = System.currentTimeMillis()

actual fun getPlatformBaseUrl(): String {
    val runtimeOverride = runCatching {
        System.getProperty("roomify.apiBaseUrl")?.takeIf { it.isNotBlank() }
            ?: System.getenv("ROOMIFY_API_BASE_URL")
    }.getOrNull()
    val runtimeEnv = runCatching {
        System.getProperty("roomify.env")?.takeIf { it.isNotBlank() }
            ?: System.getenv("ROOMIFY_ENV")
    }.getOrNull()

    return AppConfig.resolveBaseUrl(
        platformDefaultLocalUrl = "http://localhost:${AppConfig.LOCAL_PORT}",
        runtimeOverrideUrl = runtimeOverride,
        runtimeEnvironment = runtimeEnv
    )
}

actual fun openVideoPlayerModal(videoUrl: String): Boolean = false

actual fun syncWebMapLayer(isMapRoute: Boolean) {}

actual fun showNativeWebMapToast(message: String): Boolean = false
