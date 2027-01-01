package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.marketplace.City
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Rasteh
import com.kazemieh.domain.marketplace.Report
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class AdminManageState(
    val tab: Int = 0,   // 0 راسته/محل · 1 گزارش‌ها
    val rastehs: AppResult<List<Rasteh>> = AppResult.Loading,
    val cities: List<City> = emptyList(),
    val reports: AppResult<List<Report>> = AppResult.Loading,
    val marketSaved: Int = 0,
    val locationSaved: Int = 0,
    val busy: Boolean = false,
    val message: String? = null,
    val reportDecisionFailed: Boolean = false,
)

class AdminManageViewModel(
    private val repository: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(AdminManageState())
    val state = _state.asStateFlow()

    init { loadRefs(); loadReports() }

    fun onTab(tab: Int) = _state.update { it.copy(tab = tab) }

    fun loadRefs() {
        viewModelScope.launch {
            val result = repository.getRastehs()
            _state.update { it.copy(rastehs = result) }
        }
        viewModelScope.launch {
            when (val c = repository.getCities(null)) {
                is AppResult.Success -> _state.update { it.copy(cities = c.data) }
                else -> {}
            }
        }
    }

    fun loadReports() {
        viewModelScope.launch {
            val result = repository.getAdminReports(null)
            _state.update { it.copy(reports = result) }
        }
    }

    fun saveMarket(id: Long?, label: String) {
        if (label.isBlank() || _state.value.busy) return
        val current = (state.value.rastehs as? AppResult.Success)?.data?.find { it.id == id }
        if (id != null && current == null) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val result = if (current == null) repository.adminCreateRasteh(label.trim(), null, null, 0)
                else repository.adminUpdateRasteh(current.id, label.trim(), current.colorOklch, current.iconKey, current.sortOrder)
            val success = result is AppResult.Success
            val message = getString(when {
                !success -> Resources.String.MarketSaveFailed
                current == null -> Resources.String.VmRastehAdded
                else -> Resources.String.MarketUpdated
            })
            _state.update { it.copy(busy = false, message = message, marketSaved = it.marketSaved + if (success) 1 else 0) }
            if (success) loadRefs()
        }
    }

    fun createLocation(cityId: Long, name: String, kind: String) {
        if (_state.value.cities.none { it.id == cityId } || name.isBlank() || _state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (repository.adminCreateLocation(cityId, name.trim(), kind, null, 1)) {
                is AppResult.Success -> _state.update { it.copy(busy = false, locationSaved = it.locationSaved + 1, message = getString(Resources.String.VmLocationAdded)) }
                else -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmLocationAddFailed)) }
            }
        }
    }

    suspend fun reportDetail(id: Long) = repository.getAdminReport(id)

    fun resolveReport(report: Report, status: String, reason: String) {
        if (_state.value.busy || report.decisionRevision == null) return
        _state.update { it.copy(busy = true, reportDecisionFailed = false) }
        viewModelScope.launch {
            val result = repository.resolveReport(report.id, status, reason.trim().ifBlank { null }, report.decisionRevision)
            _state.update { current ->
                val reports = current.reports
                if (result is AppResult.Success && reports is AppResult.Success) {
                    current.copy(busy = false, reports = AppResult.Success(reports.data.map {
                        if (it.id == result.data.id) result.data else it
                    }))
                } else current.copy(busy = false, reportDecisionFailed = true)
            }
        }
    }

    fun clearReportError() = _state.update { it.copy(reportDecisionFailed = false) }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
