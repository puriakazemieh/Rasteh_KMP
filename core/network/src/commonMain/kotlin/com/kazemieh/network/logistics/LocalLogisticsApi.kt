package com.kazemieh.network.logistics

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class DeliveryQuoteDto(
    val shopLocationId: Long = 0,
    val mode: String = "SHOP_PICKUP",
    val deliveryFeeMinorUnits: Long = 0,
    val currency: String = "IRR",
    val sameDayAvailable: Boolean = true,
)

@Serializable
data class ShipmentSummaryDto(
    val id: Long = 0,
    val orderId: Long = 0,
    val shopLocationId: Long = 0,
    val mode: String = "SHOP_PICKUP",
    val partnerName: String? = null,
    val partnerTrackingId: String? = null,
    val deliveryFeeMinorUnits: Long = 0,
    val status: String = "CREATED",
    val podVerifiedAt: String? = null,
)

@Serializable
data class VerifyPodRequestDto(
    val podCode: String,
)

interface LocalLogisticsApi {
    suspend fun quoteDelivery(shopLocationId: Long, mode: String, distanceKm: Int): AppResult<DeliveryQuoteDto>
    suspend fun verifyPod(shipmentId: Long, podCode: String): AppResult<ShipmentSummaryDto>
    suspend fun listShipmentsForOrder(orderId: Long): AppResult<List<ShipmentSummaryDto>>
}

class LocalLogisticsApiImpl(
    private val client: HttpClient,
) : LocalLogisticsApi {
    override suspend fun quoteDelivery(
        shopLocationId: Long,
        mode: String,
        distanceKm: Int,
    ): AppResult<DeliveryQuoteDto> =
        safeApiCall {
            client.get("/api/v1/shops/$shopLocationId/delivery-quote") {
                parameter("mode", mode)
                parameter("distanceKm", distanceKm)
            }.body()
        }

    override suspend fun verifyPod(shipmentId: Long, podCode: String): AppResult<ShipmentSummaryDto> =
        safeApiCall {
            client.post("/api/v1/shipments/$shipmentId/verify-pod") {
                contentType(ContentType.Application.Json)
                setBody(VerifyPodRequestDto(podCode))
            }.body()
        }

    override suspend fun listShipmentsForOrder(orderId: Long): AppResult<List<ShipmentSummaryDto>> =
        safeApiCall {
            client.get("/api/v1/shipments/order/$orderId").body()
        }
}
