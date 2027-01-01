package com.kazemieh.network.search

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class SearchResultItemDto(
    val id: String,
    val entityType: String = "PRODUCT",
    val title: String = "",
    val shopLocationId: String = "",
    val shopName: String = "",
    val saleMode: String? = null,
    val priceMinorUnits: Long? = null,
    val currency: String = "IRR",
    val availableQuantity: Int = 0,
    val distanceKm: Double? = null,
    val verified: Boolean = false,
    val stale: Boolean = false,
    val lastConfirmedAt: String? = null,
    val rankingScore: Double = 0.0,
    val rankingReasons: List<String> = emptyList(),
    val sponsored: Boolean = false,
    val canonicalPath: String = "",
    val legacyShopId: Long? = null,
)

@Serializable
data class SearchResponseDto(
    val items: List<SearchResultItemDto> = emptyList(),
    val page: Int = 0,
    val size: Int = 20,
    val totalElements: Long = 0,
    val totalPages: Int = 0,
    val queryNormalized: String = "",
    val zeroResult: Boolean = false,
    val suggestions: List<String> = emptyList(),
    val sponsoredCount: Int = 0,
)

@Serializable
data class SearchClickEventDto(
    val query: String? = null,
    val entityId: String,
    val intent: String = "CLICK",
)

interface CanonicalSearchApi {
    suspend fun search(
        query: String? = null,
        entityType: String = "ALL",
        cityId: Long? = null,
        clusterId: String? = null,
        mode: String? = null,
        freshOnly: Boolean = false,
        minPriceMinorUnits: Long? = null,
        maxPriceMinorUnits: Long? = null,
        lat: Double? = null,
        lng: Double? = null,
        radiusKm: Double? = null,
        page: Int = 0,
        size: Int = 20,
    ): SearchResponseDto

    suspend fun recordClick(body: SearchClickEventDto)
}

class CanonicalSearchApiImpl(
    private val client: HttpClient,
) : CanonicalSearchApi {
    override suspend fun search(
        query: String?,
        entityType: String,
        cityId: Long?,
        clusterId: String?,
        mode: String?,
        freshOnly: Boolean,
        minPriceMinorUnits: Long?,
        maxPriceMinorUnits: Long?,
        lat: Double?,
        lng: Double?,
        radiusKm: Double?,
        page: Int,
        size: Int,
    ): SearchResponseDto = safeApiCallRaw {
        client.get("api/v1/search") {
            query?.takeIf { it.isNotBlank() }?.let { parameter("q", it) }
            parameter("entityType", entityType)
            cityId?.let { parameter("cityId", it) }
            clusterId?.let { parameter("clusterId", it) }
            mode?.let { parameter("mode", it) }
            parameter("freshOnly", freshOnly)
            minPriceMinorUnits?.let { parameter("minPriceMinorUnits", it) }
            maxPriceMinorUnits?.let { parameter("maxPriceMinorUnits", it) }
            lat?.let { parameter("lat", it) }
            lng?.let { parameter("lng", it) }
            radiusKm?.let { parameter("radiusKm", it) }
            parameter("page", page)
            parameter("size", size)
        }
    }

    override suspend fun recordClick(body: SearchClickEventDto) {
        safeApiCallRaw<Unit> {
            client.post("api/v1/search/events/click") {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }
}
