package org.com.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.MutableState
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.core.content.ContextCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.MapsInitializer
import com.google.android.gms.maps.model.BitmapDescriptor
import com.google.android.gms.maps.model.BitmapDescriptorFactory
import com.google.android.gms.maps.model.LatLng
import com.google.android.gms.maps.model.LatLngBounds
import com.google.maps.android.compose.CameraPositionState
import kotlinx.coroutines.CancellationException

object AndroidMapsInitializer {
    @Volatile
    var isInitialized: Boolean = false
        private set

    fun ensureInitialized(context: Context): Boolean {
        if (isInitialized) return true
        return try {
            val appCtx = context.applicationContext ?: context
            val result = MapsInitializer.initialize(appCtx)
            isInitialized = (result == 0)
            isInitialized
        } catch (_: Throwable) {
            false
        }
    }
}

fun hasAndroidLocationPermission(context: Context): Boolean {
    return try {
        ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
    } catch (_: Throwable) {
        false
    }
}

@Composable
fun rememberLocationPermissionState(context: Context): MutableState<Boolean> {
    val state = remember(context) { mutableStateOf(hasAndroidLocationPermission(context)) }
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner, context) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                state.value = hasAndroidLocationPermission(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }
    return state
}

fun isValidMapCoordinate(lat: Double, lng: Double): Boolean {
    return lat.isFinite() &&
        lng.isFinite() &&
        !(lat == 0.0 && lng == 0.0) &&
        lat in -90.0..90.0 &&
        lng in -180.0..180.0
}

fun createSafeArgbBitmap(width: Int, height: Int): Bitmap {
    return Bitmap.createBitmap(
        width.coerceAtLeast(1),
        height.coerceAtLeast(1),
        Bitmap.Config.ARGB_8888
    )
}

fun safeBitmapDescriptorFromBitmap(
    bitmap: Bitmap,
    fallbackHue: Float = BitmapDescriptorFactory.HUE_RED
): BitmapDescriptor? {
    return try {
        BitmapDescriptorFactory.fromBitmap(bitmap)
    } catch (_: Throwable) {
        try {
            BitmapDescriptorFactory.defaultMarker(fallbackHue)
        } catch (_: Throwable) {
            null
        }
    }
}

suspend fun CameraPositionState.safeAnimateZoom(
    target: LatLng,
    zoom: Float,
    durationMs: Int = 750
) {
    if (!isValidMapCoordinate(target.latitude, target.longitude)) return
    try {
        animate(
            update = CameraUpdateFactory.newLatLngZoom(target, zoom),
            durationMs = durationMs
        )
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
    }
}

suspend fun CameraPositionState.safeFramePoints(
    points: List<LatLng>,
    viewportWidthPx: Int,
    viewportHeightPx: Int,
    desiredPaddingPx: Int = 140,
    emptyFallbackCenter: LatLng = LatLng(-6.7924, 39.2083),
    emptyFallbackZoom: Float = 12f,
    singleOrMaxZoom: Float = 14f,
    animate: Boolean = true
) {
    val valid = points.filter { isValidMapCoordinate(it.latitude, it.longitude) }
    try {
        when {
            valid.isEmpty() -> {
                val update = CameraUpdateFactory.newLatLngZoom(emptyFallbackCenter, emptyFallbackZoom)
                if (animate) animate(update, 600) else move(update)
            }
            else -> {
                var minLat = valid.first().latitude
                var maxLat = minLat
                var minLng = valid.first().longitude
                var maxLng = minLng
                valid.forEach { pt ->
                    if (pt.latitude < minLat) minLat = pt.latitude
                    if (pt.latitude > maxLat) maxLat = pt.latitude
                    if (pt.longitude < minLng) minLng = pt.longitude
                    if (pt.longitude > maxLng) maxLng = pt.longitude
                }
                val hasDistinct = valid.size >= 2 &&
                    ((maxLat - minLat) > 0.00001 || (maxLng - minLng) > 0.00001)
                if (!hasDistinct) {
                    val pt = LatLng((minLat + maxLat) / 2.0, (minLng + maxLng) / 2.0)
                    val update = CameraUpdateFactory.newLatLngZoom(pt, singleOrMaxZoom)
                    if (animate) animate(update, 650) else move(update)
                } else {
                    val bounds = LatLngBounds.builder().apply {
                        valid.forEach { include(it) }
                    }.build()
                    if (viewportWidthPx > 64 && viewportHeightPx > 64) {
                        val minDim = minOf(viewportWidthPx, viewportHeightPx)
                        val safePadding = desiredPaddingPx
                            .coerceAtMost((minDim / 4).coerceAtLeast(12))
                            .coerceAtLeast(0)
                        try {
                            val update = CameraUpdateFactory.newLatLngBounds(bounds, safePadding)
                            if (animate) animate(update, 750) else move(update)
                        } catch (ce: CancellationException) {
                            throw ce
                        } catch (_: Throwable) {
                            move(
                                CameraUpdateFactory.newLatLngBounds(
                                    bounds,
                                    viewportWidthPx,
                                    viewportHeightPx,
                                    safePadding
                                )
                            )
                        }
                    } else {
                        val fallback = CameraUpdateFactory.newLatLngZoom(bounds.center, emptyFallbackZoom)
                        if (animate) animate(fallback, 600) else move(fallback)
                    }
                    if (position.zoom > singleOrMaxZoom) {
                        move(CameraUpdateFactory.newLatLngZoom(bounds.center, singleOrMaxZoom))
                    }
                }
            }
        }
    } catch (ce: CancellationException) {
        throw ce
    } catch (_: Throwable) {
    }
}
