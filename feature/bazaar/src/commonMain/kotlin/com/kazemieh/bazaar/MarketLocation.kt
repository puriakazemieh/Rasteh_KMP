package com.kazemieh.bazaar

import androidx.compose.runtime.Composable
import com.kazemieh.common.discovery.MarketPoint

internal sealed interface MarketLocationResult {
    data class Located(val point: MarketPoint) : MarketLocationResult
    data object Denied : MarketLocationResult
    data object Unavailable : MarketLocationResult
}

@Composable
internal expect fun rememberMarketLocation(onResult: (MarketLocationResult) -> Unit): () -> Unit

internal fun marketLocation(lat: Double, lng: Double, accuracy: Double, ageSeconds: Double): MarketLocationResult {
    val point = MarketPoint(lat, lng)
    return if (point.valid && accuracy in 0.0..5000.0 && ageSeconds in -5.0..120.0) {
        MarketLocationResult.Located(point)
    } else MarketLocationResult.Unavailable
}
