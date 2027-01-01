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
                _state.update { it.copy(status = intent.status, shops = AppResult.Loading) }
                load()
            }
            is AdminShopsIntent.Refresh -> load()
            is AdminShopsIntent.Approve -> act(intent.id) { repository.approveShop(it) }
            is AdminShopsIntent.Reject -> act(intent.id) { repository.rejectShop(it) }
            is AdminShopsIntent.Suspend -> act(intent.id) { repository.suspendShop(it) }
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
        _state.update { it.copy(actingId = id) }
        viewModelScope.launch {
            val result = action(id)
            _state.update { it.copy(actingId = null) }
            if (result is AppResult.Error) _state.update { it.copy(shops = result) }
            else load()
        }
    }
}
