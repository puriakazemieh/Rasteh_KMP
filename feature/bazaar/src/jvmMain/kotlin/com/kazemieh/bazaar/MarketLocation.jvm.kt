package com.kazemieh.bazaar

import androidx.compose.runtime.Composable

@Composable
internal actual fun rememberMarketLocation(onResult: (MarketLocationResult) -> Unit): () -> Unit =
    { onResult(MarketLocationResult.Unavailable) }
