package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.workspace.VendorShopSummary
import com.kazemieh.domain.workspace.VendorTodayProjection
import com.kazemieh.domain.workspace.WorkspaceContext
import com.kazemieh.domain.workspace.WorkspaceRepository
import com.kazemieh.domain.workspace.WorkspaceType
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VendorWorkspaceState(
    val context: WorkspaceContext = WorkspaceContext(workspace = WorkspaceType.VENDOR),
    val shops: AppResult<List<VendorShopSummary>>? = null,
    val today: AppResult<VendorTodayProjection>? = null,
)

/**
 * Multi-shop vendor workspace ViewModel.
 * Never hardcodes the first shop and cancels in-flight dashboard requests on shop switch.
 */
class VendorWorkspaceViewModel(
    private val workspaceRepository: WorkspaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(VendorWorkspaceState())
    val state = _state.asStateFlow()
    private var todayJob: Job? = null

    fun loadShops() {
        _state.update { it.copy(shops = AppResult.Loading) }
        viewModelScope.launch {
            _state.update { it.copy(shops = workspaceRepository.listVendorShops()) }
        }
    }

    fun selectShop(shopLocationId: String) {
        todayJob?.cancel()
        _state.update {
            it.copy(
                context = it.context.copy(selectedShopId = shopLocationId),
                today = AppResult.Loading,
            )
        }
        todayJob = viewModelScope.launch {
            val result = workspaceRepository.getVendorToday(shopLocationId)
            _state.update { current ->
                if (current.context.selectedShopId != shopLocationId) return@update current
                current.copy(
                    today = result,
                    context = if (result is AppResult.Success) {
                        current.context.copy(capabilities = result.data.capabilities)
                    } else {
                        current.context
                    },
                )
            }
        }
    }
}
