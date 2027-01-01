package com.kazemieh.domain.discovery

import com.kazemieh.common.AppResult
import com.kazemieh.common.discovery.*

data class SavedSearch(
    val id: String,
    val queryRaw: String,
    val queryNormalized: String,
    val maxPriceMinorUnits: Long? = null,
    val notifyEnabled: Boolean = true,
    val filters: SavedMarketFilters = SavedMarketFilters(),
    val filterVersion: Int = 0,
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
    val distanceMeters: Int? = null,
)

interface DiscoveryFeedRepository {
    suspend fun saveSearch(query: String, filters: SavedMarketFilters = SavedMarketFilters()): AppResult<SavedSearch>
    suspend fun listSavedSearches(): AppResult<List<SavedSearch>>
    suspend fun deleteSavedSearch(id: String): AppResult<Unit>
    suspend fun getLocalFeed(cityId: Long? = null, clusterId: String? = null, page: Int = 0, size: Int = 20,
        neighborhoodId: String? = null, point: MarketPoint? = null): AppResult<List<LocalFeedItem>>
    suspend fun neighborhoods(cityId: Long? = null, query: String = "", offset: Int = 0): AppResult<NeighborhoodPage>
    suspend fun marketRoute(location: Long, shop: Long): AppResult<MarketRoute>
}
