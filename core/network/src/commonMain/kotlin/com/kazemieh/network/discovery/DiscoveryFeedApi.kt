package com.kazemieh.network.discovery

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable data class SaveSearchDto(val query: String, val cityId: Long? = null, val clusterId: String? = null, val maxPriceMinorUnits: Long? = null, val notifyEnabled: Boolean = true)
@Serializable data class SavedSearchDto(val id: String, val queryRaw: String, val queryNormalized: String, val maxPriceMinorUnits: Long? = null, val notifyEnabled: Boolean = true)
@Serializable data class LocalFeedItemDto(val offerId: String, val productId: String, val title: String, val shopLocationId: String, val shopName: String, val saleMode: String, val priceMinorUnits: Long? = null, val currency: String = "IRR", val availableQuantity: Int = 0)

interface DiscoveryFeedApi {
    suspend fun saveSearch(body: SaveSearchDto): SavedSearchDto
    suspend fun listSavedSearches(): List<SavedSearchDto>
    suspend fun deleteSavedSearch(id: String)
    suspend fun getLocalFeed(cityId: Long? = null, clusterId: String? = null, page: Int = 0, size: Int = 20): List<LocalFeedItemDto>
}

class DiscoveryFeedApiImpl(private val client: HttpClient) : DiscoveryFeedApi {
    override suspend fun saveSearch(body: SaveSearchDto): SavedSearchDto = safeApiCallRaw {
        client.post("api/v1/saved-searches") { contentType(ContentType.Application.Json); setBody(body) }
    }
    override suspend fun listSavedSearches(): List<SavedSearchDto> = safeApiCallRaw { client.get("api/v1/saved-searches") }
    override suspend fun deleteSavedSearch(id: String) { safeApiCallRaw<Unit> { client.delete("api/v1/saved-searches/$id") } }
    override suspend fun getLocalFeed(cityId: Long?, clusterId: String?, page: Int, size: Int): List<LocalFeedItemDto> = safeApiCallRaw {
        client.get("api/v1/feed/local") {
            cityId?.let { parameter("cityId", it) }
            clusterId?.let { parameter("clusterId", it) }
            parameter("page", page)
            parameter("size", size)
        }
    }
}
