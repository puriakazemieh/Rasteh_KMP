package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.cinterop.ExperimentalForeignApi
import kotlinx.cinterop.useContents
import platform.CoreLocation.*
import platform.Foundation.NSError
import platform.Foundation.NSDate
import platform.Foundation.timeIntervalSince1970
import platform.darwin.NSObject

@OptIn(ExperimentalForeignApi::class)
@Composable
internal actual fun rememberMarketLocation(onResult: (MarketLocationResult) -> Unit): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    val request = remember { IosMarketLocation { callback.value(it) } }
    DisposableEffect(request) { onDispose { request.stop() } }
    return request::request
}

@OptIn(ExperimentalForeignApi::class)
private class IosMarketLocation(private val send: (MarketLocationResult) -> Unit) : NSObject(), CLLocationManagerDelegateProtocol {
    private val manager = CLLocationManager()
    private var awaitingPermission = false
    private var active = false

    fun request() {
        if (active || awaitingPermission) return
        manager.delegate = this
        advance(manager.authorizationStatus)
    }

    fun stop() {
        active = false
        awaitingPermission = false
        manager.stopUpdatingLocation()
        manager.delegate = null
    }

    private fun advance(status: CLAuthorizationStatus) {
        when (status) {
            kCLAuthorizationStatusNotDetermined -> {
                awaitingPermission = true
                manager.requestWhenInUseAuthorization()
            }
            kCLAuthorizationStatusAuthorizedWhenInUse, kCLAuthorizationStatusAuthorizedAlways -> {
                awaitingPermission = false
                active = true
                manager.requestLocation()
            }
            else -> finish(MarketLocationResult.Denied)
        }
    }

    override fun locationManagerDidChangeAuthorization(manager: CLLocationManager) {
        if (awaitingPermission && manager.authorizationStatus != kCLAuthorizationStatusNotDetermined) {
            advance(manager.authorizationStatus)
        }
    }

    override fun locationManager(manager: CLLocationManager, didUpdateLocations: List<*>) {
        if (!active) return
        val location = didUpdateLocations.lastOrNull() as? CLLocation
        val result = location?.coordinate?.useContents {
            marketLocation(latitude, longitude, location.horizontalAccuracy, NSDate().timeIntervalSince1970 - location.timestamp.timeIntervalSince1970)
        } ?: MarketLocationResult.Unavailable
        finish(result)
    }

    override fun locationManager(manager: CLLocationManager, didFailWithError: NSError) {
        if (active) finish(MarketLocationResult.Unavailable)
    }

    private fun finish(result: MarketLocationResult) {
        active = false
        awaitingPermission = false
        send(result)
    }
}
