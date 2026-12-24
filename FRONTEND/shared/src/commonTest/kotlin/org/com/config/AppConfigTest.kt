package org.com.config

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue

class AppConfigTest {

    @Test
    fun parseEnvironmentHandlesAliasesAndUnknownValues() {
        assertEquals(ApiEnvironment.LOCAL, ApiEnvironment.parse("local"))
        assertEquals(ApiEnvironment.LOCAL, ApiEnvironment.parse(" DEV "))
        assertEquals(ApiEnvironment.STAGING, ApiEnvironment.parse("staging"))
        assertEquals(ApiEnvironment.PRODUCTION, ApiEnvironment.parse("production"))
        assertEquals(ApiEnvironment.PRODUCTION, ApiEnvironment.parse("prod"))
        assertNull(ApiEnvironment.parse(""))
        assertNull(ApiEnvironment.parse("invalid"))
    }

    @Test
    fun runtimeAndBuildOverridesTakePrecedenceAndStripTrailingSlashes() {
        val runtimeWin = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://10.0.2.2:8080",
            runtimeOverrideUrl = "https://custom.runtime.example/",
            runtimeEnvironment = "local",
            buildEnvironmentRaw = "production",
            buildApiBaseUrlOverride = "https://build.override.example/",
            stagingBaseUrl = "https://staging.example",
            productionBaseUrl = "https://prod.example"
        )
        assertEquals("https://custom.runtime.example", runtimeWin)

        val buildWin = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://10.0.2.2:8080",
            runtimeOverrideUrl = null,
            runtimeEnvironment = "local",
            buildEnvironmentRaw = "production",
            buildApiBaseUrlOverride = "https://build.override.example///",
            stagingBaseUrl = "https://staging.example",
            productionBaseUrl = "https://prod.example"
        )
        assertEquals("https://build.override.example", buildWin)
    }

    @Test
    fun localEnvironmentUsesPlatformDefaultsOrLocalHostHint() {
        val androidEmulator = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://10.0.2.2:8080",
            buildEnvironmentRaw = "local",
            productionBaseUrl = "https://prod.example"
        )
        assertEquals("http://10.0.2.2:8080", androidEmulator)

        val lanHost = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://localhost:8080",
            buildEnvironmentRaw = "local",
            hostHint = "192.168.1.42",
            localPort = 9090,
            productionBaseUrl = "https://prod.example"
        )
        assertEquals("http://192.168.1.42:9090", lanHost)

        val buildLocalOverride = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://10.0.2.2:8080",
            buildEnvironmentRaw = "local",
            buildLocalApiBaseUrlOverride = "http://192.168.0.15:8080/",
            hostHint = "localhost",
            productionBaseUrl = "https://prod.example"
        )
        assertEquals("http://192.168.0.15:8080", buildLocalOverride)
    }

    @Test
    fun stagingAndProductionResolveExpectedUrls() {
        val staging = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://localhost:8080",
            runtimeEnvironment = "staging",
            buildEnvironmentRaw = "production",
            stagingBaseUrl = "https://staging.roomify.dev/",
            productionBaseUrl = "https://roomify-api3.fly.dev/"
        )
        assertEquals("https://staging.roomify.dev", staging)

        val production = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://localhost:8080",
            buildEnvironmentRaw = "production",
            stagingBaseUrl = "https://staging.roomify.dev",
            productionBaseUrl = "https://roomify-api3.fly.dev/"
        )
        assertEquals("https://roomify-api3.fly.dev", production)
    }

    @Test
    fun autoDetectLocalHostSwitchesForBrowserLocalUnlessForcedToProduction() {
        val autoLocal = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://localhost:8080",
            hostHint = "localhost",
            autoDetectLocalHost = true,
            buildEnvironmentRaw = "production",
            productionBaseUrl = "https://roomify-api3.fly.dev"
        )
        assertEquals("http://localhost:8080", autoLocal)

        val forcedProduction = AppConfig.resolveBaseUrlInternal(
            platformDefaultLocalUrl = "http://localhost:8080",
            runtimeEnvironment = "production",
            hostHint = "localhost",
            autoDetectLocalHost = true,
            buildEnvironmentRaw = "production",
            productionBaseUrl = "https://roomify-api3.fly.dev"
        )
        assertEquals("https://roomify-api3.fly.dev", forcedProduction)
    }

    @Test
    fun localHostnameDetectionValidatesRfc1918AndLoopback() {
        assertTrue(AppConfig.isLocalHostname("localhost"))
        assertTrue(AppConfig.isLocalHostname("127.0.0.1"))
        assertTrue(AppConfig.isLocalHostname("10.0.2.2"))
        assertTrue(AppConfig.isLocalHostname("192.168.10.5"))
        assertTrue(AppConfig.isLocalHostname("172.16.0.1"))
        assertTrue(AppConfig.isLocalHostname("172.31.255.254"))
        assertTrue(AppConfig.isLocalHostname("macbook.local"))

        assertFalse(AppConfig.isLocalHostname("172.32.0.1"))
        assertFalse(AppConfig.isLocalHostname("roomify-api3.fly.dev"))
        assertFalse(AppConfig.isLocalHostname(""))
        assertFalse(AppConfig.isLocalHostname(null))
    }
}
