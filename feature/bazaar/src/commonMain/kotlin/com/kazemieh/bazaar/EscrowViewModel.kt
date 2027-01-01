package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.advanced.AdvancedRepository
import com.kazemieh.domain.advanced.Escrow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class EscrowState(
    val items: AppResult<List<Escrow>> = AppResult.Loading,
    val busy: Boolean = false,
    val openedCount: Int = 0,
    val message: String? = null,
)

/** پرداختِ امانی (escrow): بازکردنِ امانت + آزادسازی. */
class EscrowViewModel(
    private val repository: AdvancedRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(EscrowState())
    val state = _state.asStateFlow()

    init { load() }

    fun load() {
        _state.update { it.copy(items = AppResult.Loading) }
        viewModelScope.launch {
            val result = repository.getEscrows()
            _state.update { it.copy(items = result) }
        }
    }

    fun open(amount: Double, orderId: Long?) {
        if (_state.value.busy || !amount.isFinite() || amount <= 0) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (repository.openEscrow(amount, orderId)) {
                is AppResult.Success -> { _state.update { it.copy(busy = false, openedCount = it.openedCount + 1, message = getString(Resources.String.VmEscrowOpened)) }; load() }
                else -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmEscrowOpenFailed)) }
            }
        }
    }

    fun release(id: Long) {
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (repository.releaseEscrow(id)) {
                is AppResult.Success -> { _state.update { it.copy(busy = false, message = getString(Resources.String.VmEscrowReleased)) }; load() }
                else -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmEscrowReleaseFailed)) }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
