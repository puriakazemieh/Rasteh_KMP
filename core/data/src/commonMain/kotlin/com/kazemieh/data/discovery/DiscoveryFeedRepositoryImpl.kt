package com.kazemieh.data.discovery

import com.kazemieh.common.AppResult
import com.kazemieh.domain.discovery.DiscoveryFeedRepository
import com.kazemieh.domain.discovery.LocalFeedItem
import com.kazemieh.domain.discovery.SavedSearch
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.discovery.DiscoveryFeedApi
import com.kazemieh.network.discovery.SaveSearchDto

class DiscoveryFeedRepositoryImpl(private val api: DiscoveryFeedApi) : DiscoveryFeedRepository {
    override suspend fun saveSearch(query: String, cityId: Long?, clusterId: String?, maxPriceMinorUnits: Long?): AppResult<SavedSearch> = safeApiCall {
        val dto = api.saveSearch(SaveSearchDto(query, cityId, clusterId, maxPriceMinorUnits))
        SavedSearch(dto.id, dto.queryRaw, dto.queryNormalized, dto.maxPriceMinorUnits, dto.notifyEnabled)
    }
    override suspend fun listSavedSearches(): AppResult<List<SavedSearch>> = safeApiCall {
        api.listSavedSearches().map { SavedSearch(it.id, it.queryRaw, it.queryNormalized, it.maxPriceMinorUnits, it.notifyEnabled) }
    }
    override suspend fun deleteSavedSearch(id: String): AppResult<Unit> = safeApiCall { api.deleteSavedSearch(id) }
    override suspend fun getLocalFeed(cityId: Long?, clusterId: String?, page: Int, size: Int): AppResult<List<LocalFeedItem>> = safeApiCall {
        api.getLocalFeed(cityId, clusterId, page, size).map {
            LocalFeedItem(it.offerId, it.productId, it.title, it.shopLocationId, it.shopName, it.saleMode, it.priceMinorUnits, it.currency, it.availableQuantity)
        }
    }
}
