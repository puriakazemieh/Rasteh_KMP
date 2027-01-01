package com.kazemieh.network.discovery

import com.kazemieh.common.discovery.*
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

@Serializable
data class SaveSearchDto(
    val query: String, val cityId: Long? = null, val clusterId: String? = null,
    val maxPriceMinorUnits: Long? = null, val notifyEnabled: Boolean = true,
    val minPriceMinorUnits: Long? = null, val categoryId: Long? = null, val sort: String? = null,
    val freshOnly: Boolean = false, val filterVersion: Int = 0,
    val condition: String? = null, val neighborhoodIds: List<String> = emptyList(),
)

@Serializable
data class SavedSearchDto(
    val id: String, val queryRaw: String, val queryNormalized: String,
    val maxPriceMinorUnits: Long? = null, val notifyEnabled: Boolean = true,
    val minPriceMinorUnits: Long? = null, val categoryId: Long? = null, val sort: String? = null,
    val cityId: Long? = null, val freshOnly: Boolean = false, val filterVersion: Int = 0,
    val condition: String? = null, val neighborhoodIds: List<String> = emptyList(),
)

@Serializable
data class LocalFeedItemDto(
    val offerId: String, val productId: String, val title: String, val shopLocationId: String,
    val shopName: String, val saleMode: String, val priceMinorUnits: Long? = null,
    val currency: String = "IRR", val availableQuantity: Int = 0, val distanceMeters: Int? = null,
)

interface DiscoveryFeedApi {
    suspend fun saveSearch(body: SaveSearchDto): SavedSearchDto
    suspend fun listSavedSearches(): List<SavedSearchDto>
    suspend fun deleteSavedSearch(id: String)
    suspend fun getLocalFeed(cityId: Long? = null, clusterId: String? = null, page: Int = 0, size: Int = 20,
        neighborhoodId: String? = null, point: MarketPoint? = null): List<LocalFeedItemDto>
    suspend fun neighborhoods(cityId: Long?, query: String, offset: Int): NeighborhoodPage
    suspend fun marketRoute(location: Long, shop: Long): MarketRoute
}

class DiscoveryFeedApiImpl(private val client: HttpClient) : DiscoveryFeedApi {
    override suspend fun saveSearch(body: SaveSearchDto): SavedSearchDto = safeApiCallRaw {
        client.post("api/v1/saved-searches") { contentType(ContentType.Application.Json); setBody(body) }
    }

    override suspend fun listSavedSearches(): List<SavedSearchDto> = safeApiCallRaw { client.get("api/v1/saved-searches") }

    override suspend fun deleteSavedSearch(id: String) { safeApiCallRaw<Unit> { client.delete("api/v1/saved-searches/$id") } }

    override suspend fun getLocalFeed(cityId: Long?, clusterId: String?, page: Int, size: Int,
        neighborhoodId: String?, point: MarketPoint?,
    ): List<LocalFeedItemDto> = safeApiCallRaw {
        client.get("api/v1/feed/local") {
            cityId?.let { parameter("cityId", it) }
            clusterId?.let { parameter("clusterId", it) }
            neighborhoodId?.let { parameter("neighborhoodId", it) }
            point?.let { parameter("lat", it.lat); parameter("lng", it.lng) }
            parameter("page", page)
            parameter("size", size)
        }
    }

    override suspend fun neighborhoods(cityId: Long?, query: String, offset: Int): NeighborhoodPage = safeApiCallRaw {
        client.get("/api/v1/market-reference/neighborhoods") {
            cityId?.let { parameter("cityId", it) }
            parameter("query", query)
            parameter("offset", offset)
        }
    }

    override suspend fun marketRoute(location: Long, shop: Long): MarketRoute = safeApiCallRaw {
        client.get("/api/v1/market-reference/locations/$location/shops/$shop/route")
    }
}
