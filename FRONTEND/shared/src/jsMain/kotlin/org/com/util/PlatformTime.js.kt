package org.com.util

actual fun currentLocalIsoTimestamp(): String {
    return try {
        val raw = js(
            """
            (function() {
              var d = new Date();
              var pad = function(n) { return String(n).padStart(2, '0'); };
              return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) +
                'T' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
            })()
            """
        ) as? String
        raw.orEmpty()
    } catch (_: Throwable) {
        ""
    }
}
