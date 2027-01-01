package com.kazemieh.domain.marketplace

fun interface MarketPhotos {
    suspend fun load(url: String): ByteArray?
}
