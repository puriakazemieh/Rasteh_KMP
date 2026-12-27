package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.PersianNormalizer
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Shop
import com.kazemieh.domain.search.CanonicalSearchPage
import com.kazemieh.domain.search.CanonicalSearchQuery
import com.kazemieh.domain.search.CanonicalSearchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchState(
    val query: String = "",
    val normalizedQuery: String = "",
    val freshOnly: Boolean = false,
    val results: AppResult<List<Shop>>? = null,
    val canonicalResults: AppResult<CanonicalSearchPage>? = null,
)

class SearchViewModel(
    private val repository: MarketplaceRepository,
    private val canonicalSearchRepository: CanonicalSearchRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()

    fun onQuery(value: String) = _state.update {
        it.copy(query = value, normalizedQuery = PersianNormalizer.normalize(value))
    }

    fun onFreshOnly(enabled: Boolean) = _state.update { it.copy(freshOnly = enabled) }

    fun search(page: Int = 0) {
        val current = _state.value
        val q = current.query.trim()
        val normalized = PersianNormalizer.normalize(q)
        _state.update {
            it.copy(
                normalizedQuery = normalized,
                results = AppResult.Loading,
                canonicalResults = if (canonicalSearchRepository != null) AppResult.Loading else it.canonicalResults,
            )
        }
        viewModelScope.launch {
            if (canonicalSearchRepository != null) {
                val canonical = canonicalSearchRepository.search(
                    CanonicalSearchQuery(
                        query = normalized.ifBlank { null },
                        freshOnly = current.freshOnly,
                        page = page,
                    ),
                )
                _state.update { it.copy(canonicalResults = canonical) }
            }
            _state.update { it.copy(results = repository.searchShops(q.ifBlank { null }, null, null, null, "rating")) }
        }
    }
}
