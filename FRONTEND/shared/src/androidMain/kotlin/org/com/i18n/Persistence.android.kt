package org.com.i18n

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import org.com.util.Currency
import org.com.util.CurrencyManager

class AndroidLocalizationPersistence(private val context: Context? = null) : LocalizationPersistence {
    private val prefs = runCatching {
        (context?.applicationContext ?: context ?: appContext)
            ?.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    }.getOrNull()

    override fun saveLanguage(code: String) {
        runCatching {
            prefs?.edit()?.putString(KEY_LANGUAGE, code)?.apply()
        }
    }

    override fun getLanguage(): String? {
        return runCatching {
            prefs?.getString(KEY_LANGUAGE, "en")
        }.getOrNull() ?: "en"
    }

    override fun saveCurrency(code: String) {
        runCatching {
            prefs?.edit()?.putString(KEY_CURRENCY, code)?.apply()
        }
    }

    override fun getCurrency(): String? {
        return runCatching {
            prefs?.getString(KEY_CURRENCY, "TZS")
        }.getOrNull() ?: "TZS"
    }

    companion object {
        private const val PREFS_NAME = "roomify_prefs"
        private const val KEY_LANGUAGE = "language"
        private const val KEY_CURRENCY = "currency"

        @Volatile
        private var appContext: Context? = null

        fun init(context: Context) {
            runCatching {
                val safeCtx = context.applicationContext ?: context
                appContext = safeCtx
                val saved = safeCtx
                    .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
                    .getString(KEY_CURRENCY, "TZS")
                CurrencyManager.selectedCurrency =
                    if (saved.equals("USD", ignoreCase = true)) Currency.USD else Currency.TZS
            }.onFailure {
                CurrencyManager.selectedCurrency = Currency.TZS
            }
        }
    }
}

@Composable
actual fun rememberLocalizationPersistence(): LocalizationPersistence {
    val context = LocalContext.current
    return remember(context) {
        AndroidLocalizationPersistence(context)
    }
}
