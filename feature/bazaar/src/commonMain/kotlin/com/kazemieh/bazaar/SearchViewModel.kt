package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.PersianNormalizer
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Shop
import com.kazemieh.domain.discovery.DiscoveryFeedRepository
import com.kazemieh.domain.discovery.SavedSearch
import kotlinx.coroutines.Job
import com.kazemieh.domain.search.CanonicalSearchPage
import com.kazemieh.domain.search.CanonicalSearchQuery
import com.kazemieh.domain.search.CanonicalSearchRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SearchState(
    val query: String = "",
    val localFeed: AppResult<List<com.kazemieh.domain.discovery.LocalFeedItem>> = AppResult.Loading,
    val filters: ProductFilters? = null,
    val products: AppResult<List<com.kazemieh.domain.marketplace.Product>> = AppResult.Loading,
    val saved: AppResult<List<SavedSearch>>? = null,
    val saving: Boolean = false,
    val saveFailed: Boolean = false,
    val normalizedQuery: String = "",
    val freshOnly: Boolean = false,
    val results: AppResult<List<Shop>>? = null,
    val canonicalResults: AppResult<CanonicalSearchPage>? = null,
)

class SearchViewModel(
    private val repository: MarketplaceRepository,
    private val discovery: DiscoveryFeedRepository? = null,
    private val canonicalSearchRepository: CanonicalSearchRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(SearchState())
    val state = _state.asStateFlow()

    private var searchJob: Job? = null

    private var feedRequest: Job? = null
    fun loadLocalFeed() {
        val repo = discovery ?: return
        if (feedRequest?.isActive == true) return
        _state.update { it.copy(localFeed = AppResult.Loading) }
        feedRequest = viewModelScope.launch {
            val result = repo.getLocalFeed()
            _state.update { it.copy(localFeed = result) }
        }
    }

    fun loadSaved() {
        val repo = discovery ?: return
        if (_state.value.saved is AppResult.Loading || _state.value.saving) return
        _state.update { it.copy(saved = AppResult.Loading, saveFailed = false) }
        viewModelScope.launch {
            val result = repo.listSavedSearches()
            _state.update { it.copy(saved = result) }
        }
    }

    fun saveQuery() {
        val repo = discovery ?: return
        val query = _state.value.query.trim()
        if (query.isBlank()) return
        changeSaved { repo.saveSearch(query) }
    }

    fun removeSaved(id: String) {
        val repo = discovery ?: return
        changeSaved { repo.deleteSavedSearch(id) }
    }

    private fun changeSaved(action: suspend () -> AppResult<*>) {
        if (_state.value.saving || _state.value.saved is AppResult.Loading) return
        _state.update { it.copy(saving = true, saveFailed = false) }
        viewModelScope.launch {
            val result = action()
            _state.update { it.copy(saving = false, saveFailed = result !is AppResult.Success) }
            if (result is AppResult.Success) loadSaved()
        }
    }

    fun onQuery(value: String) = _state.update {
        it.copy(query = value, normalizedQuery = PersianNormalizer.normalize(value))
    }

    fun onFreshOnly(enabled: Boolean) = _state.update { it.copy(freshOnly = enabled) }

    fun applyFilters(filters: ProductFilters?) {
        _state.update { it.copy(filters = filters) }
        search()
    }

    fun search(page: Int = 0) {
        val current = _state.value
        val q = current.query.trim()
        val normalized = PersianNormalizer.normalize(q)
        _state.update {
            it.copy(
                normalizedQuery = normalized,
                products = AppResult.Loading,
                results = AppResult.Loading,
                canonicalResults = if (canonicalSearchRepository != null) AppResult.Loading else it.canonicalResults,
            )
        }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            val filters = current.filters
            if (filters != null) {
                val result = repository.searchProducts(
                    q.ifBlank { null }, null, null, filters.minimum, filters.maximum, filters.sort.api,
                )
                _state.update { it.copy(products = result) }
                return@launch
            }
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
            val shops = repository.searchShops(q.ifBlank { null }, null, null, null, "rating")
            _state.update { it.copy(results = shops) }
        }
    }
}
