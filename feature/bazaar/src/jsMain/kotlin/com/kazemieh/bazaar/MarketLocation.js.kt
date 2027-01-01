package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import kotlinx.browser.window
import kotlin.js.Date

@Composable
internal actual fun rememberMarketLocation(onResult: (MarketLocationResult) -> Unit): () -> Unit {
    val callback = rememberUpdatedState(onResult)
    return {
        val api = window.navigator.asDynamic().geolocation
        if (api == null) callback.value(MarketLocationResult.Unavailable)
        else {
            runCatching {
                api.getCurrentPosition(
                    { result: dynamic ->
                        callback.value(marketLocation(result.coords.latitude as Double, result.coords.longitude as Double,
                            result.coords.accuracy as Double, (Date.now() - (result.timestamp as Double)) / 1000))
                    },
                    { error: dynamic ->
                        callback.value(if (error.code == 1) MarketLocationResult.Denied else MarketLocationResult.Unavailable)
                    },
                    js("({timeout: 15000, maximumAge: 60000, enableHighAccuracy: false})"),
                )
            }.onFailure { callback.value(MarketLocationResult.Unavailable) }
        }
    }
}
