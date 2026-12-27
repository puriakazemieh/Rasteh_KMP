package com.kazemieh.domain.commerce

import com.kazemieh.common.AppResult

enum class CommerceOrderStatus {
    PLACED,
    PAYMENT_PENDING,
    PAID,
    CONFIRMED,
    READY_FOR_PICKUP,
    COMPLETED,
    FAILED,
    EXPIRED,
    CANCEL_REQUESTED,
    CANCELLED,
    REFUND_PENDING,
    REFUNDED,
    MANUAL_REVIEW,
}

data class CommerceCheckoutLine(val offerId: String, val quantity: Int)

data class CommerceOrderSummary(
    val id: String,
    val shopLocationId: String,
    val status: CommerceOrderStatus,
    val payableTotalMinorUnits: Long,
    val walletPaidMinorUnits: Long,
    val gatewayPaidMinorUnits: Long,
    val currency: String = "IRR",
    val pickupCode: String? = null,
)

interface CommerceRepository {
    suspend fun placeSingleShopOrder(
        items: List<CommerceCheckoutLine>,
        walletPaidMinorUnits: Long,
        idempotencyKey: String,
    ): AppResult<CommerceOrderSummary>

    suspend fun getOrder(orderId: String): AppResult<CommerceOrderSummary>
}
