package com.kazemieh.cart.payment_completed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.CartEventBus
import com.kazemieh.common.checkout.CheckoutReceipt
import com.kazemieh.domain.order.CheckoutRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

class PaymentViewModel(private val checkout: CheckoutRepository) : ViewModel() {
    private val _receipt = MutableStateFlow<Pair<String, AppResult<CheckoutReceipt>>?>(null)
    val receipt = _receipt.asStateFlow()
    private var receiptJob: Job? = null

    private val _effect = Channel<PaymentEffect>()
    val effect = _effect.receiveAsFlow()

    fun loadReceipt(id: String) {
        receiptJob?.cancel()
        _receipt.value = id to AppResult.Loading
        receiptJob = viewModelScope.launch {
            val result = checkout.receipt(id)
            _receipt.value = id to result
            if (result is AppResult.Success && result.data.kind == "CART" &&
                result.data.status in setOf("PAID", "COD_PLACED", "FREE_ORDER")
            ) {
                CartEventBus.refresh()
            }
        }
    }

    fun handleIntent(intent: PaymentIntent) {
        when (intent) {
            PaymentIntent.OnBackClick -> viewModelScope.launch { _effect.send(PaymentEffect.NavigateBack) }
        }
    }
}
