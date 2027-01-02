package org.com

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import com.google.android.gms.maps.MapsInitializer
import org.com.auth.initSessionStorage
import org.com.i18n.AndroidLocalizationPersistence
import org.com.network.RoomifyHotReloadBus
import org.com.notifications.RoomifyPushCoordinator
import org.com.ui.AndroidMapsInitializer
import org.com.util.PlatformNotifier

class MainActivity : ComponentActivity() {
    private val requestNotificationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { _ -> }

    private fun requestPostNotificationsIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                try {
                    requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                } catch (_: Throwable) {
                }
            }
        }
    }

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
            PlatformNotifier.init(applicationContext)
            PlatformNotifier.onPushTokenSyncRequested = { userId ->
                RoomifyPushCoordinator.syncForUser(applicationContext, userId)
            }
            PlatformNotifier.onRequestPermissionCallback = {
                runOnUiThread { requestPostNotificationsIfNeeded() }
            }
            PlatformNotifier.handleLaunchIntent(intent)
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

        requestPostNotificationsIfNeeded()

        enableEdgeToEdge()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }
        setContent {
            App()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        try {
            PlatformNotifier.handleLaunchIntent(intent)
            RoomifyHotReloadBus.notifyForeground()
        } catch (_: Throwable) {
        }
    }

    override fun onStart() {
        super.onStart()
        PlatformNotifier.setAppInForeground(true)
        RoomifyHotReloadBus.notifyForeground()
    }

    override fun onStop() {
        super.onStop()
        PlatformNotifier.setAppInForeground(false)
    }
}
