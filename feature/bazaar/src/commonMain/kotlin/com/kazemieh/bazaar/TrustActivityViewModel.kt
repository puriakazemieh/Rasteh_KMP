package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.trust.ActivityItem
import com.kazemieh.domain.trust.TrustRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class TrustActivityState(
    val items: AppResult<List<ActivityItem>>? = null,
    val page: Int = 0,
)

/** Unified consumer activity timeline (reservations, verified reviews, moderation reports). */
class TrustActivityViewModel(
    private val trustRepository: TrustRepository,
) : ViewModel() {
    private val _state = MutableStateFlow(TrustActivityState())
    val state = _state.asStateFlow()

    fun load(page: Int = 0) {
        _state.update { it.copy(items = AppResult.Loading, page = page) }
        viewModelScope.launch {
            _state.update { it.copy(items = trustRepository.getActivity(page = page)) }
        }
    }
}
