package org.com

import org.com.config.AppConfig
import platform.Foundation.NSBundle
import platform.Foundation.NSDate
import platform.Foundation.NSProcessInfo
import platform.Foundation.timeIntervalSince1970
import platform.UIKit.UIDevice

class IOSPlatform : Platform {
    override val name: String = UIDevice.currentDevice.systemName() + " " + UIDevice.currentDevice.systemVersion
}

actual fun getPlatform(): Platform = IOSPlatform()

actual fun currentTimeMillis(): Long = (NSDate().timeIntervalSince1970() * 1000).toLong()

actual fun getPlatformBaseUrl(): String {
    val envMap = NSProcessInfo.processInfo.environment
    val infoBundle = NSBundle.mainBundle

    val runtimeOverride = (envMap["ROOMIFY_API_BASE_URL"] as? String)?.takeIf { it.isNotBlank() }
        ?: (infoBundle.objectForInfoDictionaryKey("RoomifyApiBaseUrl") as? String)
    val runtimeEnv = (envMap["ROOMIFY_ENV"] as? String)?.takeIf { it.isNotBlank() }
        ?: (infoBundle.objectForInfoDictionaryKey("RoomifyEnvironment") as? String)

    return AppConfig.resolveBaseUrl(
        platformDefaultLocalUrl = "http://localhost:${AppConfig.LOCAL_PORT}",
        runtimeOverrideUrl = runtimeOverride,
        runtimeEnvironment = runtimeEnv
    )
}

actual fun openVideoPlayerModal(videoUrl: String): Boolean = false

actual fun syncWebMapLayer(isMapRoute: Boolean) {}

actual fun showNativeWebMapToast(message: String): Boolean = false
