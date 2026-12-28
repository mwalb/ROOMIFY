package org.com.i18n

import androidx.compose.runtime.Composable

interface LocalizationPersistence {
    fun saveLanguage(code: String)
    fun getLanguage(): String?
    fun saveCurrency(code: String) {}
    fun getCurrency(): String? = null
}

@Composable
expect fun rememberLocalizationPersistence(): LocalizationPersistence
