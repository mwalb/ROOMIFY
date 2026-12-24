package org.com.config

enum class ApiEnvironment {
    LOCAL,
    STAGING,
    PRODUCTION;

    companion object {
        fun parse(raw: String?): ApiEnvironment? = when (raw?.trim()?.lowercase()) {
            null, "" -> null
            "local", "dev", "development" -> LOCAL
            "staging", "stage" -> STAGING
            "prod", "production", "release" -> PRODUCTION
            else -> null
        }
    }
}

/**
 * Shared, build- and environment-aware API configuration used across every platform.
 *
 * Build-time defaults are injected via [BuildAppConfig] (Gradle `-Proomify.env` / `-Proomify.apiBaseUrl`
 * or `ROOMIFY_ENV` / `ROOMIFY_API_BASE_URL`). Platform implementations forward any runtime overrides
 * (JVM system properties/env, iOS Info.plist/process env, Android system properties/emulator host,
 * Web window globals/hostname) into [resolveBaseUrl].
 */
object AppConfig {
    val REMOTE_API_BASE_URL: String = normalizeBaseUrl(BuildAppConfig.PRODUCTION_API_BASE_URL)
        .ifBlank { "https://roomify-api3.fly.dev" }

    val STAGING_API_BASE_URL: String = normalizeBaseUrl(BuildAppConfig.STAGING_API_BASE_URL)
        .ifBlank { REMOTE_API_BASE_URL }

    val LOCAL_PORT: Int = BuildAppConfig.LOCAL_PORT

    val buildEnvironment: ApiEnvironment =
        ApiEnvironment.parse(BuildAppConfig.ENVIRONMENT) ?: ApiEnvironment.PRODUCTION

    fun resolveBaseUrl(
        platformDefaultLocalUrl: String,
        runtimeOverrideUrl: String? = null,
        runtimeEnvironment: String? = null,
        hostHint: String? = null,
        autoDetectLocalHost: Boolean = false
    ): String = resolveBaseUrlInternal(
        platformDefaultLocalUrl = platformDefaultLocalUrl,
        runtimeOverrideUrl = runtimeOverrideUrl,
        runtimeEnvironment = runtimeEnvironment,
        hostHint = hostHint,
        autoDetectLocalHost = autoDetectLocalHost,
        buildEnvironmentRaw = BuildAppConfig.ENVIRONMENT,
        buildApiBaseUrlOverride = BuildAppConfig.API_BASE_URL_OVERRIDE,
        buildLocalApiBaseUrlOverride = BuildAppConfig.LOCAL_API_BASE_URL_OVERRIDE,
        stagingBaseUrl = STAGING_API_BASE_URL,
        productionBaseUrl = REMOTE_API_BASE_URL,
        localPort = LOCAL_PORT
    )

    fun resolveRemoteFallbackUrl(runtimeEnvironment: String? = null): String {
        val explicitBuild = normalizeBaseUrl(BuildAppConfig.API_BASE_URL_OVERRIDE)
        if (explicitBuild.isNotEmpty()) {
            return explicitBuild
        }
        return when (ApiEnvironment.parse(runtimeEnvironment) ?: buildEnvironment) {
            ApiEnvironment.STAGING -> STAGING_API_BASE_URL
            else -> REMOTE_API_BASE_URL
        }
    }

    internal fun resolveBaseUrlInternal(
        platformDefaultLocalUrl: String,
        runtimeOverrideUrl: String? = null,
        runtimeEnvironment: String? = null,
        hostHint: String? = null,
        autoDetectLocalHost: Boolean = false,
        buildEnvironmentRaw: String = BuildAppConfig.ENVIRONMENT,
        buildApiBaseUrlOverride: String = BuildAppConfig.API_BASE_URL_OVERRIDE,
        buildLocalApiBaseUrlOverride: String = BuildAppConfig.LOCAL_API_BASE_URL_OVERRIDE,
        stagingBaseUrl: String = STAGING_API_BASE_URL,
        productionBaseUrl: String = REMOTE_API_BASE_URL,
        localPort: Int = LOCAL_PORT
    ): String {
        val explicitRuntime = normalizeBaseUrl(runtimeOverrideUrl)
        if (explicitRuntime.isNotEmpty()) {
            return explicitRuntime
        }

        val explicitBuild = normalizeBaseUrl(buildApiBaseUrlOverride)
        if (explicitBuild.isNotEmpty()) {
            return explicitBuild
        }

        val parsedRuntimeEnv = ApiEnvironment.parse(runtimeEnvironment)
        val parsedBuildEnv = ApiEnvironment.parse(buildEnvironmentRaw) ?: ApiEnvironment.PRODUCTION
        val effectiveEnvironment = parsedRuntimeEnv ?: parsedBuildEnv

        if (effectiveEnvironment == ApiEnvironment.LOCAL) {
            return resolveLocalUrl(
                platformDefaultLocalUrl = platformDefaultLocalUrl,
                hostHint = hostHint,
                buildLocalApiBaseUrlOverride = buildLocalApiBaseUrlOverride,
                localPort = localPort
            )
        }

        // Browser targets running on localhost/LAN automatically target local backend unless explicitly forced.
        if (autoDetectLocalHost && parsedRuntimeEnv != ApiEnvironment.PRODUCTION && isLocalHostname(hostHint)) {
            return resolveLocalUrl(
                platformDefaultLocalUrl = platformDefaultLocalUrl,
                hostHint = hostHint,
                buildLocalApiBaseUrlOverride = buildLocalApiBaseUrlOverride,
                localPort = localPort
            )
        }

        return when (effectiveEnvironment) {
            ApiEnvironment.LOCAL -> resolveLocalUrl(
                platformDefaultLocalUrl = platformDefaultLocalUrl,
                hostHint = hostHint,
                buildLocalApiBaseUrlOverride = buildLocalApiBaseUrlOverride,
                localPort = localPort
            )
            ApiEnvironment.STAGING -> normalizeBaseUrl(stagingBaseUrl).ifBlank { normalizeBaseUrl(productionBaseUrl) }
            ApiEnvironment.PRODUCTION -> normalizeBaseUrl(productionBaseUrl)
        }
    }

    internal fun resolveLocalUrl(
        platformDefaultLocalUrl: String,
        hostHint: String? = null,
        buildLocalApiBaseUrlOverride: String = BuildAppConfig.LOCAL_API_BASE_URL_OVERRIDE,
        localPort: Int = LOCAL_PORT
    ): String {
        val buildLocal = normalizeBaseUrl(buildLocalApiBaseUrlOverride)
        if (buildLocal.isNotEmpty()) {
            return buildLocal
        }
        val cleanHost = hostHint?.trim().orEmpty()
        if (cleanHost.isNotEmpty() && isLocalHostname(cleanHost)) {
            return "http://$cleanHost:$localPort"
        }
        return normalizeBaseUrl(platformDefaultLocalUrl)
            .ifBlank { "http://localhost:$localPort" }
    }

    fun isLocalHostname(hostname: String?): Boolean {
        val clean = hostname?.trim()?.lowercase() ?: return false
        if (clean.isEmpty()) return false
        return clean == "localhost" ||
            clean == "127.0.0.1" ||
            clean == "10.0.2.2" ||
            clean == "::1" ||
            clean.startsWith("192.168.") ||
            clean.startsWith("10.") ||
            isPrivate172Address(clean) ||
            clean.endsWith(".local")
    }

    private fun isPrivate172Address(host: String): Boolean {
        if (!host.startsWith("172.")) return false
        val secondOctet = host.removePrefix("172.").substringBefore('.').toIntOrNull() ?: return false
        return secondOctet in 16..31
    }

    fun normalizeBaseUrl(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.trim().trimEnd('/')
    }
}
