package com.kazemieh.data.discovery

import com.kazemieh.common.AppResult
import com.kazemieh.common.discovery.*
import com.kazemieh.domain.discovery.DiscoveryFeedRepository
import com.kazemieh.domain.discovery.LocalFeedItem
import com.kazemieh.domain.discovery.SavedSearch
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.discovery.DiscoveryFeedApi
import com.kazemieh.network.discovery.SaveSearchDto
import com.kazemieh.network.discovery.SavedSearchDto

class DiscoveryFeedRepositoryImpl(private val api: DiscoveryFeedApi) : DiscoveryFeedRepository {
    override suspend fun saveSearch(query: String, filters: SavedMarketFilters): AppResult<SavedSearch> = safeApiCall {
        api.saveSearch(SaveSearchDto(query, cityId = filters.cityId, maxPriceMinorUnits = filters.maximum?.let(::rial),
            minPriceMinorUnits = filters.minimum?.let(::rial), categoryId = filters.categoryId, sort = filters.sort,
            freshOnly = filters.freshOnly, filterVersion = 1, condition = filters.condition, neighborhoodIds = filters.neighborhoodIds)).domain()
    }

    override suspend fun listSavedSearches(): AppResult<List<SavedSearch>> =
        safeApiCall { api.listSavedSearches().map { it.domain() } }

    override suspend fun deleteSavedSearch(id: String): AppResult<Unit> = safeApiCall { api.deleteSavedSearch(id) }

    override suspend fun getLocalFeed(cityId: Long?, clusterId: String?, page: Int, size: Int,
        neighborhoodId: String?, point: MarketPoint?,
    ): AppResult<List<LocalFeedItem>> = safeApiCall {
        api.getLocalFeed(cityId, clusterId, page, size, neighborhoodId, point).map {
            LocalFeedItem(it.offerId, it.productId, it.title, it.shopLocationId, it.shopName, it.saleMode,
                it.priceMinorUnits, it.currency, it.availableQuantity, it.distanceMeters)
        }
    }

    override suspend fun neighborhoods(cityId: Long?, query: String, offset: Int): AppResult<NeighborhoodPage> =
        safeApiCall { api.neighborhoods(cityId, query, offset) }

    override suspend fun marketRoute(location: Long, shop: Long): AppResult<MarketRoute> =
        safeApiCall { api.marketRoute(location, shop) }

    private fun rial(toman: Long): Long {
        require(toman in 0..Long.MAX_VALUE / 10)
        return toman * 10
    }

    private fun SavedSearchDto.domain() = SavedSearch(id, queryRaw, queryNormalized, maxPriceMinorUnits, notifyEnabled,
        SavedMarketFilters(cityId, categoryId, minPriceMinorUnits?.div(10), maxPriceMinorUnits?.div(10), sort, freshOnly, condition, neighborhoodIds), filterVersion)
}
