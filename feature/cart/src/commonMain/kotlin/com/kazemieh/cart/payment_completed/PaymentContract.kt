package com.kazemieh.cart.payment_completed

import com.kazemieh.common.AppResult
import com.kazemieh.domain.commerce.CommerceOrderStatus

data class PaymentState(
    val result: AppResult<Unit> = AppResult.Loading,
    val verifiedOrderStatus: CommerceOrderStatus? = null,
)

sealed interface PaymentIntent {
    data object ClearCart : PaymentIntent
    data class VerifyServerOrder(val orderId: String) : PaymentIntent
    data object OnBackClick : PaymentIntent
}

sealed interface PaymentEffect {
    data object NavigateBack : PaymentEffect
}
