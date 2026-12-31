package org.com

import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.google.android.gms.maps.MapsInitializer
import org.com.auth.initSessionStorage
import org.com.i18n.AndroidLocalizationPersistence
import org.com.ui.AndroidMapsInitializer

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            initSessionStorage(applicationContext)
        } catch (_: Throwable) {
        }
        try {
            AndroidLocalizationPersistence.init(applicationContext)
        } catch (_: Throwable) {
        }
        try {
            MapsInitializer.initialize(applicationContext)
        } catch (_: Throwable) {
        }
        try {
            AndroidMapsInitializer.ensureInitialized(applicationContext)
        } catch (_: Throwable) {
        }
        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            App()
        }
    }
}
