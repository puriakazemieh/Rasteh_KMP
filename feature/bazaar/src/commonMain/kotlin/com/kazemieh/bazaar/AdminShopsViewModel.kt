package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.marketplace.MarketplaceRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class AdminShopsViewModel(
    private val repository: MarketplaceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AdminShopsState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun handleIntent(intent: AdminShopsIntent) {
        when (intent) {
            is AdminShopsIntent.OnStatusChange -> {
                _state.update { it.copy(status = intent.status, shops = AppResult.Loading, actionFailed = false) }
                load()
            }
            is AdminShopsIntent.Refresh -> {
                _state.update { it.copy(actionFailed = false) }
                load()
            }
            is AdminShopsIntent.Approve -> act(intent.id) { repository.approveShop(it, intent.revision) }
            is AdminShopsIntent.Reject -> act(intent.id) { repository.rejectShop(it, intent.reason, intent.revision) }
            is AdminShopsIntent.Suspend -> act(intent.id) { repository.suspendShop(it, intent.revision) }
        }
    }

    private fun load() {
        val status = _state.value.status
        _state.update { it.copy(shops = AppResult.Loading) }
        viewModelScope.launch {
            val shops = repository.getAdminShops(status)
            _state.update { if (it.status == status) it.copy(shops = shops) else it }
        }
    }

    private fun act(id: Long, action: suspend (Long) -> AppResult<*>) {
        if (_state.value.actingId != null) return
        _state.update { it.copy(actingId = id, actionFailed = false) }
        viewModelScope.launch {
            val result = action(id)
            _state.update { it.copy(actingId = null, actionFailed = result is AppResult.Error) }
            if (result is AppResult.Success || (result is AppResult.Error && result.code == 409)) load()
        }
    }
}
