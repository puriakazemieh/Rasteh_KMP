package com.kazemieh.domain.search

import com.kazemieh.common.AppResult

enum class SearchEntityType { ALL, SHOP, PRODUCT }

enum class SearchRankingReason(val labelFa: String) {
    EXACT_TITLE("تطابق دقیق"),
    TITLE_MATCH("مرتبط با جستجو"),
    NEARBY("نزدیک به شما"),
    VERIFIED_SHOP("فروشگاه تأییدشده"),
    FRESH_INVENTORY("موجودی تازه"),
    BUYABLE_AVAILABLE("آماده خرید"),
    RESERVABLE_AVAILABLE("قابل رزرو"),
    SPONSORED("تبلیغاتی"),
}

data class CanonicalSearchQuery(
    val query: String? = null,
    val entityType: SearchEntityType = SearchEntityType.ALL,
    val cityId: Long? = null,
    val clusterId: String? = null,
    val mode: String? = null,
    val freshOnly: Boolean = false,
    val minPriceMinorUnits: Long? = null,
    val maxPriceMinorUnits: Long? = null,
    val lat: Double? = null,
    val lng: Double? = null,
    val radiusKm: Double? = null,
    val page: Int = 0,
    val size: Int = 20,
)

data class CanonicalSearchResult(
    val id: String,
    val entityType: SearchEntityType,
    val title: String,
    val shopLocationId: String,
    val shopName: String,
    val saleMode: String? = null,
    val priceMinorUnits: Long? = null,
    val currency: String = "IRR",
    val availableQuantity: Int = 0,
    val distanceKm: Double? = null,
    val verified: Boolean = false,
    val stale: Boolean = false,
    val lastConfirmedAt: String? = null,
    val rankingScore: Double = 0.0,
    val rankingReasons: List<SearchRankingReason> = emptyList(),
    val sponsored: Boolean = false,
    val canonicalPath: String = "",
    val legacyShopId: Long? = null,
)

data class CanonicalSearchPage(
    val items: List<CanonicalSearchResult>,
    val page: Int,
    val size: Int,
    val totalElements: Long,
    val totalPages: Int,
    val queryNormalized: String,
    val zeroResult: Boolean,
    val suggestions: List<String>,
    val sponsoredCount: Int,
)

interface CanonicalSearchRepository {
    suspend fun search(query: CanonicalSearchQuery): AppResult<CanonicalSearchPage>
    suspend fun recordClick(query: String?, entityId: String, intent: String = "CLICK"): AppResult<Unit>
}
