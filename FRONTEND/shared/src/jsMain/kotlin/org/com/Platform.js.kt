package org.com

import web.navigator.navigator
import kotlin.js.Date
import org.com.config.AppConfig

class JsPlatform: Platform {
    private val userAgent = navigator.userAgent
    private val browserList = listOf("Chrome", "Firefox", "Safari", "Edge")

    override val name: String = userAgent.findAnyOf(browserList, ignoreCase = true)
            ?.let { (startIndex) -> userAgent.substring(startIndex).substringBefore(" ") }
            ?: "Unknown"
}

actual fun getPlatform(): Platform = JsPlatform()

actual fun currentTimeMillis(): Long = Date.now().toLong()

actual fun getPlatformBaseUrl(): String = AppConfig.REMOTE_API_BASE_URL

actual fun openVideoPlayerModal(videoUrl: String): Boolean = false

actual fun syncWebMapLayer(isMapRoute: Boolean) {}

actual fun showNativeWebMapToast(message: String): Boolean = false


