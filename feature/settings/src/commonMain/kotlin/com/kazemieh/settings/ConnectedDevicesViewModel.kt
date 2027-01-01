package com.kazemieh.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.auth.AccountSession
import com.kazemieh.domain.auth.AccountSessionsRepository
import com.kazemieh.domain.auth.SignOutUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ConnectedDevicesState(
    val devices: AppResult<List<AccountSession>> = AppResult.Loading,
    val revoking: Boolean = false,
    val revokeFailed: Boolean = false,
)

class ConnectedDevicesViewModel(
    private val sessions: AccountSessionsRepository,
    private val signOut: SignOutUseCase,
) : ViewModel() {
    private val _state = MutableStateFlow(ConnectedDevicesState())
    val state = _state.asStateFlow()

    init {
        load()
    }

    fun refresh() {
        if (_state.value.revoking || _state.value.devices == AppResult.Loading) return
        _state.update { it.copy(devices = AppResult.Loading, revokeFailed = false) }
        load()
    }

    private fun load() {
        viewModelScope.launch {
            val devices = sessions.list()
            if (devices is AppResult.Error && devices.code == 401) signOut()
            _state.update { it.copy(devices = devices) }
        }
    }

    fun revoke(session: AccountSession) {
        val state = _state.value
        val devices = (state.devices as? AppResult.Success)?.data ?: return
        if (state.revoking || session !in devices) return
        _state.update { it.copy(revoking = true, revokeFailed = false) }
        viewModelScope.launch {
            when (sessions.revoke(session.id)) {
                is AppResult.Success -> {
                    if (session.current) {
                        signOut()
                        _state.update { it.copy(revoking = false) }
                    } else {
                        _state.update {
                            it.copy(revoking = false, devices = AppResult.Success(devices.filterNot { it.id == session.id }))
                        }
                    }
                }
                else -> _state.update { it.copy(revoking = false, revokeFailed = true) }
            }
        }
    }
}
