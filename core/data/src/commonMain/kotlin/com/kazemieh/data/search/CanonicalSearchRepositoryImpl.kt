package com.kazemieh.data.search

import com.kazemieh.common.AppResult
import com.kazemieh.domain.search.CanonicalSearchPage
import com.kazemieh.domain.search.CanonicalSearchQuery
import com.kazemieh.domain.search.CanonicalSearchRepository
import com.kazemieh.domain.search.CanonicalSearchResult
import com.kazemieh.domain.search.SearchEntityType
import com.kazemieh.domain.search.SearchRankingReason
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.search.CanonicalSearchApi
import com.kazemieh.network.search.SearchClickEventDto

class CanonicalSearchRepositoryImpl(
    private val api: CanonicalSearchApi,
) : CanonicalSearchRepository {
    override suspend fun search(query: CanonicalSearchQuery): AppResult<CanonicalSearchPage> = safeApiCall {
        val response = api.search(
            query = query.query,
            entityType = query.entityType.name,
            cityId = query.cityId,
            clusterId = query.clusterId,
            mode = query.mode,
            freshOnly = query.freshOnly,
            minPriceMinorUnits = query.minPriceMinorUnits,
            maxPriceMinorUnits = query.maxPriceMinorUnits,
            lat = query.lat,
            lng = query.lng,
            radiusKm = query.radiusKm,
            page = query.page,
            size = query.size,
        )
        CanonicalSearchPage(
            items = response.items.map { item ->
                CanonicalSearchResult(
                    id = item.id,
                    entityType = runCatching { SearchEntityType.valueOf(item.entityType) }
                        .getOrDefault(SearchEntityType.PRODUCT),
                    title = item.title,
                    shopLocationId = item.shopLocationId,
                    shopName = item.shopName,
                    saleMode = item.saleMode,
                    priceMinorUnits = item.priceMinorUnits,
                    currency = item.currency,
                    availableQuantity = item.availableQuantity,
                    distanceKm = item.distanceKm,
                    verified = item.verified,
                    stale = item.stale,
                    lastConfirmedAt = item.lastConfirmedAt,
                    rankingScore = item.rankingScore,
                    rankingReasons = item.rankingReasons.mapNotNull { reason ->
                        runCatching { SearchRankingReason.valueOf(reason) }.getOrNull()
                    },
                    sponsored = item.sponsored,
                    canonicalPath = item.canonicalPath,
                    legacyShopId = item.legacyShopId,
                )
            },
            page = response.page,
            size = response.size,
            totalElements = response.totalElements,
            totalPages = response.totalPages,
            queryNormalized = response.queryNormalized,
            zeroResult = response.zeroResult,
            suggestions = response.suggestions,
            sponsoredCount = response.sponsoredCount,
        )
    }

    override suspend fun recordClick(query: String?, entityId: String, intent: String): AppResult<Unit> = safeApiCall {
        api.recordClick(SearchClickEventDto(query = query, entityId = entityId, intent = intent))
    }
}
