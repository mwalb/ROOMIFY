package org.com.util

import platform.Foundation.NSDate
import platform.Foundation.NSDateFormatter

actual fun currentLocalIsoTimestamp(): String {
    return try {
        val formatter = NSDateFormatter()
        formatter.dateFormat = "yyyy-MM-dd'T'HH:mm:ss"
        formatter.stringFromDate(NSDate())
    } catch (_: Throwable) {
        ""
    }
}
