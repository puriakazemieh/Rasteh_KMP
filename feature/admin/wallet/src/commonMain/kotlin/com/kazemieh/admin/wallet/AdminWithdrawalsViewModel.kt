package com.kazemieh.admin.wallet

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.wallet.*
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class AdminWithdrawalsState(
    val withdrawalsState: AppResult<List<AdminWithdrawal>> = AppResult.Loading,
    val isProcessing: Boolean = false
)

sealed interface AdminWithdrawalsIntent {
    data object LoadWithdrawals : AdminWithdrawalsIntent
    data class ProcessWithdrawal(val id: Long, val action: AdminWithdrawalAction) : AdminWithdrawalsIntent
}

sealed interface AdminWithdrawalsEffect {
    data class ShowError(val message: Any) : AdminWithdrawalsEffect
    data class ProcessSuccess(val closeReview: Boolean) : AdminWithdrawalsEffect
}

class AdminWithdrawalsViewModel(
    private val listWithdrawalsUseCase: AdminListWithdrawalsUseCase,
    private val processWithdrawalUseCase: AdminProcessWithdrawalUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(AdminWithdrawalsState())
    val state = _state.asStateFlow()

    private val _effect = MutableSharedFlow<AdminWithdrawalsEffect>()
    val effect = _effect.asSharedFlow()

    init {
        loadWithdrawals()
    }

    fun handleIntent(intent: AdminWithdrawalsIntent) {
        when (intent) {
            is AdminWithdrawalsIntent.LoadWithdrawals -> loadWithdrawals()
            is AdminWithdrawalsIntent.ProcessWithdrawal -> processWithdrawal(intent.id, intent.action)
        }
    }

    private fun loadWithdrawals() {
        viewModelScope.launch {
            _state.update { it.copy(withdrawalsState = AppResult.Loading) }
            val result = listWithdrawalsUseCase(null)
            _state.update { it.copy(withdrawalsState = result) }
        }
    }

    private fun processWithdrawal(id: Long, action: AdminWithdrawalAction) {
        val current = _state.value
        if (current.isProcessing) return
        val rows = (current.withdrawalsState as? AppResult.Success)?.data ?: return
        val row = rows.find { it.id == id } ?: return
        val allowed = when (action) {
            is AdminWithdrawalAction.CloseCase -> row.payoutChecks?.openCases?.any { it.id == action.caseId } == true
            else -> row.status in setOf("PENDING", "APPROVED")
        }
        if (!allowed) return
        _state.update { it.copy(isProcessing = true) }
        viewModelScope.launch {
            when (val result = processWithdrawalUseCase(id, action)) {
                is AppResult.Success -> {
                    val refreshed = listWithdrawalsUseCase(null)
                    _state.update { it.copy(isProcessing = false, withdrawalsState = refreshed) }
                    _effect.emit(AdminWithdrawalsEffect.ProcessSuccess(
                        closeReview = action is AdminWithdrawalAction.Decide && action.status != "APPROVED",
                    ))
                }
                is AppResult.Error -> {
                    _state.update { it.copy(isProcessing = false) }
                    _effect.emit(AdminWithdrawalsEffect.ShowError(result.message))
                }
                else -> _state.update { it.copy(isProcessing = false) }
            }
        }
    }
}
