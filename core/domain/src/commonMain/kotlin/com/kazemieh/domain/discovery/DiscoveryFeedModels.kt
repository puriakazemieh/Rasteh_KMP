package com.kazemieh.domain.discovery

import com.kazemieh.common.AppResult

data class SavedSearch(
    val id: String,
    val queryRaw: String,
    val queryNormalized: String,
    val maxPriceMinorUnits: Long? = null,
    val notifyEnabled: Boolean = true,
)

data class LocalFeedItem(
    val offerId: String,
    val productId: String,
    val title: String,
    val shopLocationId: String,
    val shopName: String,
    val saleMode: String,
    val priceMinorUnits: Long? = null,
    val currency: String = "IRR",
    val availableQuantity: Int = 0,
)

interface DiscoveryFeedRepository {
    suspend fun saveSearch(query: String, cityId: Long? = null, clusterId: String? = null, maxPriceMinorUnits: Long? = null): AppResult<SavedSearch>
    suspend fun listSavedSearches(): AppResult<List<SavedSearch>>
    suspend fun deleteSavedSearch(id: String): AppResult<Unit>
    suspend fun getLocalFeed(cityId: Long? = null, clusterId: String? = null, page: Int = 0, size: Int = 20): AppResult<List<LocalFeedItem>>
}
