package org.com.util

import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

actual fun currentLocalIsoTimestamp(): String {
    return try {
        SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss", Locale.US).format(Date())
    } catch (_: Throwable) {
        ""
    }
}
