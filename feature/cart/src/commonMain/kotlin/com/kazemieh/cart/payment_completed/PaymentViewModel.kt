package com.kazemieh.cart.payment_completed

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.cart.ClearCartUseCase
import com.kazemieh.domain.commerce.CommerceOrderStatus
import com.kazemieh.domain.commerce.CommerceRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class PaymentViewModel(
    private val clearCartUseCase: ClearCartUseCase,
    private val commerceRepository: CommerceRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(PaymentState())
    val state = _state.asStateFlow()

    private val _effect = Channel<PaymentEffect>()
    val effect = _effect.receiveAsFlow()

    fun handleIntent(intent: PaymentIntent) {
        when (intent) {
            is PaymentIntent.ClearCart -> clearCart()
            is PaymentIntent.VerifyServerOrder -> verifyAndClearIfPaid(intent.orderId)
            is PaymentIntent.OnBackClick -> {
                viewModelScope.launch {
                    _effect.send(PaymentEffect.NavigateBack)
                }
            }
        }
    }

    private fun verifyAndClearIfPaid(orderId: String) {
        val repo = commerceRepository ?: return
        viewModelScope.launch {
            _state.update { it.copy(result = AppResult.Loading) }
            when (val orderResult = repo.getOrder(orderId)) {
                is AppResult.Success -> {
                    val status = orderResult.data.status
                    val paidStates = setOf(
                        CommerceOrderStatus.PAID,
                        CommerceOrderStatus.CONFIRMED,
                        CommerceOrderStatus.READY_FOR_PICKUP,
                        CommerceOrderStatus.COMPLETED,
                    )
                    if (status in paidStates) {
                        val clearResult = clearCartUseCase()
                        _state.update { it.copy(result = clearResult, verifiedOrderStatus = status) }
                    } else {
                        _state.update {
                            it.copy(
                                result = AppResult.Error(getString(Resources.String.CoUnconfirmedFormat, status.name)),
                                verifiedOrderStatus = status,
                            )
                        }
                    }
                }
                is AppResult.Error -> _state.update { it.copy(result = orderResult) }
                AppResult.Loading -> Unit
            }
        }
    }

    private fun clearCart() {
        viewModelScope.launch {
            _state.update { it.copy(result = AppResult.Loading) }
            val result = clearCartUseCase()
            _state.update { it.copy(result = result) }
        }
    }
}
