package com.kazemieh.domain.logistics

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class DeliveryQuote(
    val shopLocationId: Long = 0,
    val mode: String = "SHOP_PICKUP",
    val deliveryFeeMinorUnits: Long = 0,
    val currency: String = "IRR",
    val sameDayAvailable: Boolean = true,
)

@Serializable
data class ShipmentSummary(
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

interface LocalLogisticsRepository {
    suspend fun quoteDelivery(shopLocationId: Long, mode: String, distanceKm: Int = 0): AppResult<DeliveryQuote>
    suspend fun verifyPod(shipmentId: Long, podCode: String): AppResult<ShipmentSummary>
    suspend fun listShipmentsForOrder(orderId: Long): AppResult<List<ShipmentSummary>>
}
