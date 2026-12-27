package com.kazemieh.data.commerce

import com.kazemieh.common.AppResult
import com.kazemieh.domain.commerce.CommerceCheckoutLine
import com.kazemieh.domain.commerce.CommerceOrderStatus
import com.kazemieh.domain.commerce.CommerceOrderSummary
import com.kazemieh.domain.commerce.CommerceRepository
import com.kazemieh.network.commerce.CommerceApi
import com.kazemieh.network.commerce.CommerceCheckoutLineDto
import com.kazemieh.network.commerce.PlaceOrderDto
import com.kazemieh.network.common.safeApiCall

class CommerceRepositoryImpl(private val api: CommerceApi) : CommerceRepository {
    override suspend fun placeSingleShopOrder(
        items: List<CommerceCheckoutLine>,
        walletPaidMinorUnits: Long,
        idempotencyKey: String,
    ): AppResult<CommerceOrderSummary> = safeApiCall {
        val dto = api.placeOrder(
            PlaceOrderDto(
                items = items.map { CommerceCheckoutLineDto(it.offerId, it.quantity) },
                walletPaidMinorUnits = walletPaidMinorUnits,
                idempotencyKey = idempotencyKey,
            ),
        )
        CommerceOrderSummary(
            id = dto.order.id,
            shopLocationId = dto.order.shopLocationId,
            status = runCatching { CommerceOrderStatus.valueOf(dto.order.status) }.getOrDefault(CommerceOrderStatus.PLACED),
            payableTotalMinorUnits = dto.order.payableTotalMinorUnits,
            walletPaidMinorUnits = dto.order.walletPaidMinorUnits,
            gatewayPaidMinorUnits = dto.order.gatewayPaidMinorUnits,
            currency = dto.order.currency,
            pickupCode = dto.pickupCode,
        )
    }

    override suspend fun getOrder(orderId: String): AppResult<CommerceOrderSummary> = safeApiCall {
        val dto = api.getOrder(orderId)
        CommerceOrderSummary(
            id = dto.id,
            shopLocationId = dto.shopLocationId,
            status = runCatching { CommerceOrderStatus.valueOf(dto.status) }.getOrDefault(CommerceOrderStatus.PLACED),
            payableTotalMinorUnits = dto.payableTotalMinorUnits,
            walletPaidMinorUnits = dto.walletPaidMinorUnits,
            gatewayPaidMinorUnits = dto.gatewayPaidMinorUnits,
            currency = dto.currency,
        )
    }
}
