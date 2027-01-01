package com.kazemieh.bazaar

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Looper
import android.os.SystemClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.coroutines.resume

@Composable
internal actual fun rememberMarketLocation(onResult: (MarketLocationResult) -> Unit): () -> Unit {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val callback = rememberUpdatedState(onResult)
    fun read() {
        scope.launch {
            callback.value(withTimeoutOrNull(15_000) { readMarketLocation(context) } ?: MarketLocationResult.Unavailable)
        }
    }
    val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
        if (grants.values.any { it }) read() else callback.value(MarketLocationResult.Denied)
    }
    return {
        if (context.granted(Manifest.permission.ACCESS_COARSE_LOCATION) || context.granted(Manifest.permission.ACCESS_FINE_LOCATION)) read()
        else permission.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }
}

private fun Context.granted(permission: String) = checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED

@Suppress("DEPRECATION")
private suspend fun readMarketLocation(context: Context): MarketLocationResult {
    val manager = context.getSystemService(LocationManager::class.java) ?: return MarketLocationResult.Unavailable
    val providers = mutableListOf(LocationManager.NETWORK_PROVIDER)
    if (context.granted(Manifest.permission.ACCESS_FINE_LOCATION)) providers.add(0, LocationManager.GPS_PROVIDER)
    val available = providers.filter { runCatching { manager.isProviderEnabled(it) }.getOrDefault(false) }
    fun result(location: Location?) = location?.let {
        marketLocation(it.latitude, it.longitude, it.accuracy.toDouble(),
            (SystemClock.elapsedRealtimeNanos() - it.elapsedRealtimeNanos) / 1e9)
    } ?: MarketLocationResult.Unavailable
    available.mapNotNull { runCatching { manager.getLastKnownLocation(it) }.getOrNull() }
        .sortedBy { it.accuracy }.map { result(it) }.firstOrNull { it is MarketLocationResult.Located }?.let { return it }
    val provider = available.firstOrNull() ?: return MarketLocationResult.Unavailable
    return suspendCancellableCoroutine { continuation ->
        fun finish(location: Location?) { if (continuation.isActive) continuation.resume(result(location)) }
        if (Build.VERSION.SDK_INT >= 30) {
            val signal = CancellationSignal()
            continuation.invokeOnCancellation { signal.cancel() }
            runCatching { manager.getCurrentLocation(provider, signal, context.mainExecutor) { finish(it) } }
                .onFailure { finish(null) }
        } else {
            val listener = object : LocationListener {
                override fun onProviderEnabled(provider: String) = Unit
                override fun onProviderDisabled(provider: String) {
                    runCatching { manager.removeUpdates(this) }
                    finish(null)
                }
                override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
                override fun onLocationChanged(location: Location) {
                    manager.removeUpdates(this)
                    finish(location)
                }
            }
            continuation.invokeOnCancellation { runCatching { manager.removeUpdates(listener) } }
            runCatching { manager.requestSingleUpdate(provider, listener, Looper.getMainLooper()) }
                .onFailure { finish(null) }
        }
    }
}
