package org.com.auth

import kotlin.concurrent.Volatile
import kotlin.random.Random

data class PersistedRouteState(
    val route: String,
    val roomId: Long? = null,
    val furnitureId: Long? = null,
    val shopId: Long? = null
)

data class RouteDecodeResult(
    val state: PersistedRouteState? = null,
    val tampered: Boolean = false
)

/**
 * Pure-Kotlin SHA-256 + HMAC-SHA256 + CTR-style authenticated encryption
 * so entity IDs in browser URLs (`#details?ref=...`) are encrypted and
 * integrity-protected across all KMP targets (Wasm, JS, Android, JVM, iOS).
 */
internal object RouteCrypto {
    private const val NONCE_LEN = 8
    private const val TAG_LEN = 16
    private const val BASE64_URL = "ABCDEFGHIJKLMNOPQRSTUVWXYZabcdefghijklmnopqrstuvwxyz0123456789-_"

    private val K = intArrayOf(
        0x428a2f98.toInt(), 0x71374491.toInt(), 0xb5c0fbcf.toInt(), 0xe9b5dba5.toInt(),
        0x3956c25b.toInt(), 0x59f111f1.toInt(), 0x923f82a4.toInt(), 0xab1c5ed5.toInt(),
        0xd807aa98.toInt(), 0x12835b01.toInt(), 0x243185be.toInt(), 0x550c7dc3.toInt(),
        0x72be5d74.toInt(), 0x80deb1fe.toInt(), 0x9bdc06a7.toInt(), 0xc19bf174.toInt(),
        0xe49b69c1.toInt(), 0xefbe4786.toInt(), 0x0fc19dc6.toInt(), 0x240ca1cc.toInt(),
        0x2de92c6f.toInt(), 0x4a7484aa.toInt(), 0x5cb0a9dc.toInt(), 0x76f988da.toInt(),
        0x983e5152.toInt(), 0xa831c66d.toInt(), 0xb00327c8.toInt(), 0xbf597fc7.toInt(),
        0xc6e00bf3.toInt(), 0xd5a79147.toInt(), 0x06ca6351.toInt(), 0x14292967.toInt(),
        0x27b70a85.toInt(), 0x2e1b2138.toInt(), 0x4d2c6dfc.toInt(), 0x53380d13.toInt(),
        0x650a7354.toInt(), 0x766a0abb.toInt(), 0x81c2c92e.toInt(), 0x92722c85.toInt(),
        0xa2bfe8a1.toInt(), 0xa81a664b.toInt(), 0xc24b8b70.toInt(), 0xc76c51a3.toInt(),
        0xd192e819.toInt(), 0xd6990624.toInt(), 0xf40e3585.toInt(), 0x106aa070.toInt(),
        0x19a4c116.toInt(), 0x1e376c08.toInt(), 0x2748774c.toInt(), 0x34b0bcb5.toInt(),
        0x391c0cb3.toInt(), 0x4ed8aa4a.toInt(), 0x5b9cca4f.toInt(), 0x682e6ff3.toInt(),
        0x748f82ee.toInt(), 0x78a5636f.toInt(), 0x84c87814.toInt(), 0x8cc70208.toInt(),
        0x90befffa.toInt(), 0xa4506ceb.toInt(), 0xbef9a3f7.toInt(), 0xc67178f2.toInt()
    )

    private fun rotr(x: Int, n: Int): Int = (x ushr n) or (x shl (32 - n))

    fun sha256(input: ByteArray): ByteArray {
        val bitLen = input.size.toLong() * 8L
        val padLen = ((56 - (input.size + 1) % 64) + 64) % 64
        val padded = ByteArray(input.size + 1 + padLen + 8)
        input.copyInto(padded)
        padded[input.size] = 0x80.toByte()
        for (i in 0 until 8) {
            padded[padded.size - 1 - i] = ((bitLen ushr (i * 8)) and 0xffL).toByte()
        }

        var h0 = 0x6a09e667
        var h1 = 0xbb67ae85.toInt()
        var h2 = 0x3c6ef372
        var h3 = 0xa54ff53a.toInt()
        var h4 = 0x510e527f
        var h5 = 0x9b05688c.toInt()
        var h6 = 0x1f83d9ab
        var h7 = 0x5be0cd19

        val w = IntArray(64)
        var offset = 0
        while (offset < padded.size) {
            for (i in 0 until 16) {
                val base = offset + i * 4
                w[i] = ((padded[base].toInt() and 0xff) shl 24) or
                    ((padded[base + 1].toInt() and 0xff) shl 16) or
                    ((padded[base + 2].toInt() and 0xff) shl 8) or
                    (padded[base + 3].toInt() and 0xff)
            }
            for (i in 16 until 64) {
                val s0 = rotr(w[i - 15], 7) xor rotr(w[i - 15], 18) xor (w[i - 15] ushr 3)
                val s1 = rotr(w[i - 2], 17) xor rotr(w[i - 2], 19) xor (w[i - 2] ushr 10)
                w[i] = w[i - 16] + s0 + w[i - 7] + s1
            }

            var a = h0; var b = h1; var c = h2; var d = h3
            var e = h4; var f = h5; var g = h6; var h = h7

            for (i in 0 until 64) {
                val s1 = rotr(e, 6) xor rotr(e, 11) xor rotr(e, 25)
                val ch = (e and f) xor (e.inv() and g)
                val temp1 = h + s1 + ch + K[i] + w[i]
                val s0 = rotr(a, 2) xor rotr(a, 13) xor rotr(a, 22)
                val maj = (a and b) xor (a and c) xor (b and c)
                val temp2 = s0 + maj

                h = g; g = f; f = e; e = d + temp1
                d = c; c = b; b = a; a = temp1 + temp2
            }

            h0 += a; h1 += b; h2 += c; h3 += d
            h4 += e; h5 += f; h6 += g; h7 += h
            offset += 64
        }

        val out = ByteArray(32)
        val hs = intArrayOf(h0, h1, h2, h3, h4, h5, h6, h7)
        for (i in hs.indices) {
            out[i * 4] = (hs[i] ushr 24).toByte()
            out[i * 4 + 1] = (hs[i] ushr 16).toByte()
            out[i * 4 + 2] = (hs[i] ushr 8).toByte()
            out[i * 4 + 3] = hs[i].toByte()
        }
        return out
    }

    fun hmacSha256(key: ByteArray, data: ByteArray): ByteArray {
        val blockSize = 64
        val normalizedKey = if (key.size > blockSize) sha256(key) else key
        val oKeyPad = ByteArray(blockSize) { 0x5c.toByte() }
        val iKeyPad = ByteArray(blockSize) { 0x36.toByte() }
        for (i in normalizedKey.indices) {
            oKeyPad[i] = (oKeyPad[i].toInt() xor normalizedKey[i].toInt()).toByte()
            iKeyPad[i] = (iKeyPad[i].toInt() xor normalizedKey[i].toInt()).toByte()
        }
        val inner = sha256(iKeyPad + data)
        return sha256(oKeyPad + inner)
    }

    private fun xorStream(encKey: ByteArray, input: ByteArray): ByteArray {
        val output = ByteArray(input.size)
        var offset = 0
        var counter = 0
        while (offset < input.size) {
            val block = hmacSha256(encKey, byteArrayOf((counter ushr 8).toByte(), counter.toByte()))
            val chunk = minOf(block.size, input.size - offset)
            for (i in 0 until chunk) {
                output[offset + i] = (input[offset + i].toInt() xor block[i].toInt()).toByte()
            }
            offset += chunk
            counter++
        }
        return output
    }

    private fun base64UrlEncode(bytes: ByteArray): String {
        val sb = StringBuilder((bytes.size * 4 + 2) / 3)
        var i = 0
        while (i < bytes.size) {
            val b0 = bytes[i].toInt() and 0xff
            val b1 = if (i + 1 < bytes.size) bytes[i + 1].toInt() and 0xff else 0
            val b2 = if (i + 2 < bytes.size) bytes[i + 2].toInt() and 0xff else 0
            sb.append(BASE64_URL[b0 ushr 2])
            sb.append(BASE64_URL[((b0 and 0x03) shl 4) or (b1 ushr 4)])
            if (i + 1 < bytes.size) {
                sb.append(BASE64_URL[((b1 and 0x0f) shl 2) or (b2 ushr 6)])
            }
            if (i + 2 < bytes.size) {
                sb.append(BASE64_URL[b2 and 0x3f])
            }
            i += 3
        }
        return sb.toString()
    }

    private fun base64UrlDecode(str: String): ByteArray? {
        if (str.isEmpty()) return null
        val rev = IntArray(128) { -1 }
        for (i in BASE64_URL.indices) rev[BASE64_URL[i].code] = i
        val out = ArrayList<Byte>((str.length * 3) / 4)
        var i = 0
        while (i < str.length) {
            val rem = str.length - i
            if (rem < 2) return null
            val c0 = str[i].code.let { if (it < 128) rev[it] else -1 }
            val c1 = str[i + 1].code.let { if (it < 128) rev[it] else -1 }
            if (c0 < 0 || c1 < 0) return null
            out.add(((c0 shl 2) or (c1 ushr 4)).toByte())
            if (rem >= 3) {
                val c2 = str[i + 2].code.let { if (it < 128) rev[it] else -1 }
                if (c2 < 0) return null
                out.add((((c1 and 0x0f) shl 4) or (c2 ushr 2)).toByte())
                if (rem >= 4) {
                    val c3 = str[i + 3].code.let { if (it < 128) rev[it] else -1 }
                    if (c3 < 0) return null
                    out.add((((c2 and 0x03) shl 6) or c3).toByte())
                }
            }
            i += 4
        }
        return out.toByteArray()
    }

    fun encryptAndSign(plaintext: String, secret: String): String {
        val secretBytes = secret.encodeToByteArray()
        val nonce = Random.nextBytes(NONCE_LEN)
        val encKey = hmacSha256(secretBytes, "enc|v1".encodeToByteArray() + nonce)
        val ciphertext = xorStream(encKey, plaintext.encodeToByteArray())
        val macFull = hmacSha256(secretBytes, "mac|v1".encodeToByteArray() + nonce + ciphertext)
        val packet = ByteArray(NONCE_LEN + ciphertext.size + TAG_LEN)
        nonce.copyInto(packet, 0)
        ciphertext.copyInto(packet, NONCE_LEN)
        macFull.copyInto(packet, NONCE_LEN + ciphertext.size, 0, TAG_LEN)
        return base64UrlEncode(packet)
    }

    fun verifyAndDecrypt(token: String, secret: String): String? {
        val packet = base64UrlDecode(token.trim()) ?: return null
        if (packet.size <= NONCE_LEN + TAG_LEN) return null

        val nonce = packet.copyOfRange(0, NONCE_LEN)
        val cipherEnd = packet.size - TAG_LEN
        val ciphertext = packet.copyOfRange(NONCE_LEN, cipherEnd)
        val providedTag = packet.copyOfRange(cipherEnd, packet.size)

        val secretBytes = secret.encodeToByteArray()
        val expectedMac = hmacSha256(secretBytes, "mac|v1".encodeToByteArray() + nonce + ciphertext)

        var diff = 0
        for (i in 0 until TAG_LEN) {
            diff = diff or (providedTag[i].toInt() xor expectedMac[i].toInt())
        }
        if (diff != 0) return null

        val encKey = hmacSha256(secretBytes, "enc|v1".encodeToByteArray() + nonce)
        val plainBytes = xorStream(encKey, ciphertext)
        return runCatching { plainBytes.decodeToString() }.getOrNull()
    }
}

object RoutePersistence {
    private val nonPersistableRoutes = setOf(
        "",
        "loading",
        "logout"
    )

    private val protectedEntityRoutes = setOf(
        "details",
        "furniture_detail",
        "shop_detail"
    )

    private val forbiddenRawIdParams = setOf(
        "roomid",
        "furnitureid",
        "shopid",
        "propertyid",
        "id"
    )

    @Volatile
    var lastTamperDetected: Boolean = false
        private set

    fun consumeTamperFlag(): Boolean {
        val wasTampered = lastTamperDetected
        lastTamperDetected = false
        return wasTampered
    }

    internal fun markTampered() {
        lastTamperDetected = true
    }

    fun isPersistable(route: String): Boolean = route.trim() !in nonPersistableRoutes

    fun isProtectedEntityRoute(route: String): Boolean = route.trim() in protectedEntityRoutes

    fun encode(state: PersistedRouteState, secret: String = readOrCreateRouteSecret()): String {
        val cleanRoute = state.route.trim()
        if (!isPersistable(cleanRoute)) return "#map"

        val validRoomId = state.roomId?.takeIf { it > 0L }
        val validFurnitureId = state.furnitureId?.takeIf { it > 0L }
        val validShopId = state.shopId?.takeIf { it > 0L }

        if (validRoomId == null && validFurnitureId == null && validShopId == null) {
            return "#$cleanRoute"
        }

        val payload = "v1|$cleanRoute|${validRoomId ?: ""}|${validFurnitureId ?: ""}|${validShopId ?: ""}"
        val token = RouteCrypto.encryptAndSign(payload, secret)
        return "#$cleanRoute?ref=$token"
    }

    fun decodeResult(raw: String?, secret: String = readOrCreateRouteSecret()): RouteDecodeResult {
        if (raw.isNullOrBlank()) return RouteDecodeResult(null, tampered = false)
        val trimmed = raw.trim().removePrefix("/").removePrefix("#").trim()
        if (trimmed.isBlank()) return RouteDecodeResult(null, tampered = false)

        val parts = trimmed.split("?", limit = 2)
        val route = parts[0].trim()
        if (!isPersistable(route)) return RouteDecodeResult(null, tampered = false)

        var refToken: String? = null
        if (parts.size > 1 && parts[1].isNotBlank()) {
            for (pair in parts[1].split("&")) {
                val kv = pair.split("=", limit = 2)
                if (kv.size != 2) continue
                val key = kv[0].trim()
                val value = kv[1].trim()
                if (key.lowercase() in forbiddenRawIdParams) {
                    return RouteDecodeResult(null, tampered = true)
                }
                if (key == "ref") {
                    refToken = value
                }
            }
        }

        if (refToken != null) {
            val decrypted = RouteCrypto.verifyAndDecrypt(refToken, secret)
                ?: return RouteDecodeResult(null, tampered = true)
            val fields = decrypted.split("|")
            if (fields.size != 5 || fields[0] != "v1" || fields[1] != route) {
                return RouteDecodeResult(null, tampered = true)
            }
            val roomId = fields[2].toLongOrNull()?.takeIf { it > 0L }
            val furnitureId = fields[3].toLongOrNull()?.takeIf { it > 0L }
            val shopId = fields[4].toLongOrNull()?.takeIf { it > 0L }
            if (roomId == null && furnitureId == null && shopId == null) {
                return RouteDecodeResult(null, tampered = true)
            }
            return RouteDecodeResult(
                state = PersistedRouteState(
                    route = route,
                    roomId = roomId,
                    furnitureId = furnitureId,
                    shopId = shopId
                ),
                tampered = false
            )
        }

        if (isProtectedEntityRoute(route)) {
            return RouteDecodeResult(null, tampered = true)
        }

        return RouteDecodeResult(PersistedRouteState(route = route), tampered = false)
    }

    fun decode(raw: String?, secret: String = readOrCreateRouteSecret()): PersistedRouteState? {
        return decodeResult(raw, secret).state
    }
}

fun generateHexSecret(byteLength: Int = 16): String {
    val bytes = Random.nextBytes(byteLength)
    val hex = "0123456789abcdef"
    val sb = StringBuilder(bytes.size * 2)
    for (b in bytes) {
        val v = b.toInt() and 0xff
        sb.append(hex[v ushr 4])
        sb.append(hex[v and 0x0f])
    }
    return sb.toString()
}

expect fun initSessionStorage(platformContext: Any?)

expect fun readOrCreateRouteSecret(): String

expect fun persistSessionToken(token: String?, expiresAtMillis: Long?)

expect fun readPersistedSessionToken(): String?

expect fun readPersistedSessionExpiresAt(): Long?

expect fun persistActiveRoute(state: PersistedRouteState)

expect fun readPersistedActiveRoute(): PersistedRouteState?

expect fun clearPersistedActiveRoute()

expect fun registerExternalRouteChangeListener(onRouteChanged: (PersistedRouteState?, Boolean) -> Unit)
