package org.com

import kotlinx.browser.window
import org.com.config.AppConfig
import web.navigator.navigator
import kotlin.js.Date

class JsPlatform : Platform {
    private val userAgent = runCatching { navigator.userAgent }.getOrDefault("")
    private val browserList = listOf("Chrome", "Firefox", "Safari", "Edge")

    override val name: String = userAgent.findAnyOf(browserList, ignoreCase = true)
        ?.let { (startIndex) -> userAgent.substring(startIndex).substringBefore(" ") }
        ?: "Unknown"
}

actual fun getPlatform(): Platform = JsPlatform()

actual fun currentTimeMillis(): Long = Date.now().toLong()

actual fun getPlatformBaseUrl(): String {
    val runtimeOverride = runCatching {
        window.asDynamic().roomifyApiBaseUrlOverride as? String
    }.getOrNull()
    val runtimeEnv = runCatching {
        window.asDynamic().roomifyApiEnvironment as? String
    }.getOrNull()
    val hostname = runCatching { window.location.hostname }.getOrNull()

    val resolved = AppConfig.resolveBaseUrl(
        platformDefaultLocalUrl = "http://localhost:${AppConfig.LOCAL_PORT}",
        runtimeOverrideUrl = runtimeOverride,
        runtimeEnvironment = runtimeEnv,
        hostHint = hostname,
        autoDetectLocalHost = true
    )

    runCatching {
        val dyn = window.asDynamic()
        dyn.roomifyRemoteApiBaseUrl = AppConfig.resolveRemoteFallbackUrl(runtimeEnv)
        dyn.roomifyApiBaseUrl = resolved
    }

    return resolved
}

actual fun openVideoPlayerModal(videoUrl: String): Boolean = false

actual fun syncWebMapLayer(isMapRoute: Boolean) {}

actual fun showNativeWebMapToast(message: String): Boolean = false
