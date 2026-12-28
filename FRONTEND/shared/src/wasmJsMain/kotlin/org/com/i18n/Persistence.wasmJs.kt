package org.com.i18n

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import kotlinx.browser.window

class WasmLocalizationPersistence : LocalizationPersistence {
    override fun saveLanguage(code: String) {
        window.localStorage.setItem("language", code)
    }

    override fun getLanguage(): String? {
        return window.localStorage.getItem("language")
    }

    override fun saveCurrency(code: String) {
        window.localStorage.setItem("currency", code)
    }

    override fun getCurrency(): String? {
        return window.localStorage.getItem("currency")
    }
}

@Composable
actual fun rememberLocalizationPersistence(): LocalizationPersistence {
    return remember {
        WasmLocalizationPersistence()
    }
}
