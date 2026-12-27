package com.kazemieh.data.logistics

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.logistics.DeliveryQuote
import com.kazemieh.domain.logistics.LocalLogisticsRepository
import com.kazemieh.domain.logistics.ShipmentSummary
import com.kazemieh.network.logistics.LocalLogisticsApi
import com.kazemieh.network.logistics.ShipmentSummaryDto

class LocalLogisticsRepositoryImpl(
    private val api: LocalLogisticsApi,
) : LocalLogisticsRepository {
    override suspend fun quoteDelivery(shopLocationId: Long, mode: String, distanceKm: Int): AppResult<DeliveryQuote> =
        api.quoteDelivery(shopLocationId, mode, distanceKm).map {
            DeliveryQuote(
                shopLocationId = it.shopLocationId,
                mode = it.mode,
                deliveryFeeMinorUnits = it.deliveryFeeMinorUnits,
                currency = it.currency,
                sameDayAvailable = it.sameDayAvailable,
            )
        }

    override suspend fun verifyPod(shipmentId: Long, podCode: String): AppResult<ShipmentSummary> =
        api.verifyPod(shipmentId, podCode).map { it.toDomain() }

    override suspend fun listShipmentsForOrder(orderId: Long): AppResult<List<ShipmentSummary>> =
        api.listShipmentsForOrder(orderId).map { list -> list.map { it.toDomain() } }

    private fun ShipmentSummaryDto.toDomain() = ShipmentSummary(
        id = id,
        orderId = orderId,
        shopLocationId = shopLocationId,
        mode = mode,
        partnerName = partnerName,
        partnerTrackingId = partnerTrackingId,
        deliveryFeeMinorUnits = deliveryFeeMinorUnits,
        status = status,
        podVerifiedAt = podVerifiedAt,
    )
}
