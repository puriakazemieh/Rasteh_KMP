package com.kazemieh.network.pricing

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.put
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class ComparedOfferDto(
    val offerId: String,
    val shopLocationId: String,
    val shopName: String,
    val saleMode: String = "SHOWCASE",
    val priceMinorUnits: Long? = null,
    val currency: String = "IRR",
    val availableQuantity: Int = 0,
    val stale: Boolean = false,
    val outlierPrice: Boolean = false,
    val bestAvailable: Boolean = false,
    val lastConfirmedAt: String? = null,
    val distanceKm: Double? = null,
)

@Serializable
data class ProductComparisonDto(
    val productId: String,
    val bestFreshPriceMinorUnits: Long? = null,
    val currency: String = "IRR",
    val offers: List<ComparedOfferDto> = emptyList(),
)

@Serializable
data class DailyPricePointDto(
    val date: String,
    val minMinorUnits: Long,
    val avgMinorUnits: Long,
    val maxMinorUnits: Long,
    val sampleCount: Int,
)

@Serializable
data class UpsertPriceAlertDto(val targetPriceMinorUnits: Long)

interface PriceIntelligenceApi {
    suspend fun compareOffers(productId: String, lat: Double? = null, lng: Double? = null): ProductComparisonDto
    suspend fun getPriceHistory(productId: String, days: Int = 30): List<DailyPricePointDto>
    suspend fun setPriceAlert(productId: String, body: UpsertPriceAlertDto)
    suspend fun disablePriceAlert(productId: String)
}

class PriceIntelligenceApiImpl(private val client: HttpClient) : PriceIntelligenceApi {
    override suspend fun compareOffers(productId: String, lat: Double?, lng: Double?): ProductComparisonDto = safeApiCallRaw {
        client.get("api/v1/products/$productId/offers/compare") {
            lat?.let { parameter("lat", it) }
            lng?.let { parameter("lng", it) }
        }
    }

    override suspend fun getPriceHistory(productId: String, days: Int): List<DailyPricePointDto> = safeApiCallRaw {
        client.get("api/v1/products/$productId/price-history") {
            parameter("days", days)
        }
    }

    override suspend fun setPriceAlert(productId: String, body: UpsertPriceAlertDto) {
        safeApiCallRaw<Unit> {
            client.put("api/v1/price-alerts/$productId") {
                contentType(ContentType.Application.Json)
                setBody(body)
            }
        }
    }

    override suspend fun disablePriceAlert(productId: String) {
        safeApiCallRaw<Unit> { client.delete("api/v1/price-alerts/$productId") }
    }
}
