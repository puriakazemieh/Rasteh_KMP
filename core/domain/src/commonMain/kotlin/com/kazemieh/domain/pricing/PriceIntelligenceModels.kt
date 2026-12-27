package com.kazemieh.domain.pricing

import com.kazemieh.common.AppResult

data class ComparedOffer(
    val offerId: String,
    val shopLocationId: String,
    val shopName: String,
    val saleMode: String,
    val priceMinorUnits: Long?,
    val currency: String = "IRR",
    val availableQuantity: Int = 0,
    val stale: Boolean = false,
    val outlierPrice: Boolean = false,
    val bestAvailable: Boolean = false,
    val lastConfirmedAt: String? = null,
    val distanceKm: Double? = null,
)

data class ProductComparison(
    val productId: String,
    val bestFreshPriceMinorUnits: Long?,
    val currency: String = "IRR",
    val offers: List<ComparedOffer>,
)

data class DailyPriceHistoryPoint(
    val date: String,
    val minMinorUnits: Long,
    val avgMinorUnits: Long,
    val maxMinorUnits: Long,
    val sampleCount: Int,
)

interface PriceIntelligenceRepository {
    suspend fun compareOffers(productId: String, lat: Double? = null, lng: Double? = null): AppResult<ProductComparison>
    suspend fun getPriceHistory(productId: String, days: Int = 30): AppResult<List<DailyPriceHistoryPoint>>
    suspend fun setPriceAlert(productId: String, targetPriceMinorUnits: Long): AppResult<Unit>
    suspend fun disablePriceAlert(productId: String): AppResult<Unit>
}
