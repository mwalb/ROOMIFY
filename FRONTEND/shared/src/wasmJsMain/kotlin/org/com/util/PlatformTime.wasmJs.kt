package org.com.util

import kotlin.js.ExperimentalWasmJsInterop

@OptIn(ExperimentalWasmJsInterop::class)
@JsFun(
    """
    () => {
      const d = new Date();
      const pad = (n) => String(n).padStart(2, '0');
      return d.getFullYear() + '-' + pad(d.getMonth() + 1) + '-' + pad(d.getDate()) +
        'T' + pad(d.getHours()) + ':' + pad(d.getMinutes()) + ':' + pad(d.getSeconds());
    }
    """
)
private external fun jsCurrentLocalIso(): String

actual fun currentLocalIsoTimestamp(): String {
    return try {
        jsCurrentLocalIso()
    } catch (_: Throwable) {
        ""
    }
}
