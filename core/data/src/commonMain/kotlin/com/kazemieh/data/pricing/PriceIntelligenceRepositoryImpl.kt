package com.kazemieh.data.pricing

import com.kazemieh.common.AppResult
import com.kazemieh.domain.pricing.ComparedOffer
import com.kazemieh.domain.pricing.DailyPriceHistoryPoint
import com.kazemieh.domain.pricing.PriceIntelligenceRepository
import com.kazemieh.domain.pricing.ProductComparison
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.pricing.PriceIntelligenceApi
import com.kazemieh.network.pricing.UpsertPriceAlertDto

class PriceIntelligenceRepositoryImpl(
    private val api: PriceIntelligenceApi,
) : PriceIntelligenceRepository {
    override suspend fun compareOffers(productId: String, lat: Double?, lng: Double?): AppResult<ProductComparison> = safeApiCall {
        val dto = api.compareOffers(productId, lat, lng)
        ProductComparison(
            productId = dto.productId,
            bestFreshPriceMinorUnits = dto.bestFreshPriceMinorUnits,
            currency = dto.currency,
            offers = dto.offers.map {
                ComparedOffer(
                    offerId = it.offerId,
                    shopLocationId = it.shopLocationId,
                    shopName = it.shopName,
                    saleMode = it.saleMode,
                    priceMinorUnits = it.priceMinorUnits,
                    currency = it.currency,
                    availableQuantity = it.availableQuantity,
                    stale = it.stale,
                    outlierPrice = it.outlierPrice,
                    bestAvailable = it.bestAvailable,
                    lastConfirmedAt = it.lastConfirmedAt,
                    distanceKm = it.distanceKm,
                )
            },
        )
    }

    override suspend fun getPriceHistory(productId: String, days: Int): AppResult<List<DailyPriceHistoryPoint>> = safeApiCall {
        api.getPriceHistory(productId, days).map {
            DailyPriceHistoryPoint(it.date, it.minMinorUnits, it.avgMinorUnits, it.maxMinorUnits, it.sampleCount)
        }
    }

    override suspend fun setPriceAlert(productId: String, targetPriceMinorUnits: Long): AppResult<Unit> = safeApiCall {
        api.setPriceAlert(productId, UpsertPriceAlertDto(targetPriceMinorUnits))
    }

    override suspend fun disablePriceAlert(productId: String): AppResult<Unit> = safeApiCall {
        api.disablePriceAlert(productId)
    }
}
