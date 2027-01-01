package com.kazemieh.cart.payment_completed

sealed interface PaymentIntent {
    data object OnBackClick : PaymentIntent
}

sealed interface PaymentEffect {
    data object NavigateBack : PaymentEffect
}
