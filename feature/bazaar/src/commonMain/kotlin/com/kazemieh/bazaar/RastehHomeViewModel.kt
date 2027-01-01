package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Rasteh
import com.kazemieh.domain.marketplace.RecentlyViewedMarketRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class RastehHomeViewModel(
    private val repository: MarketplaceRepository,
    private val interaction: InteractionRepository,
    private val recentlyViewed: RecentlyViewedMarketRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(RastehHomeState())
    val state = _state.asStateFlow()

    private val _effect = Channel<RastehHomeEffect>()
    val effect = _effect.receiveAsFlow()

    private var productJob: Job? = null
    private var bookmarkJob: Job? = null

    init {
        loadRastehs()
        loadNewest()
        viewModelScope.launch { interaction.bookmarkChanges.collect { loadBookmarks() } }
        loadBookmarks()
        observeRecentlyViewed()
    }

    private fun observeRecentlyViewed() {
        viewModelScope.launch {
            recentlyViewed.observe().collectLatest { list ->
                _state.update { it.copy(recentProducts = list) }
            }
        }
    }

    fun handleIntent(intent: RastehHomeIntent) {
        when (intent) {
            is RastehHomeIntent.ToggleProductBookmark -> toggleProductBookmark(intent.id)
            is RastehHomeIntent.FilterProducts -> {
                _state.update { it.copy(productFilters = intent.filters, homeTab = HomeTab.PRODUCTS) }
                loadProducts()
            }
            RastehHomeIntent.LoadCities -> loadCities()
            is RastehHomeIntent.PickCity -> _state.update { it.copy(city = intent.city) }
            is RastehHomeIntent.LoadRastehs -> loadRastehs()
            is RastehHomeIntent.OnQueryChange -> _state.update { it.copy(query = intent.value) }
            is RastehHomeIntent.OnHomeTab -> _state.update { it.copy(homeTab = intent.tab) }
            is RastehHomeIntent.OnRastehClick -> openSheet(intent.rasteh)
            is RastehHomeIntent.DismissSheet ->
                _state.update { it.copy(sheetRasteh = null, locations = AppResult.Loading) }
            is RastehHomeIntent.OnLocationClick -> {
                val rasteh = _state.value.sheetRasteh
                if (rasteh != null) {
                    viewModelScope.launch {
                        _effect.send(
                            RastehHomeEffect.NavigateToRastehSearch(
                                rastehId = rasteh.id,
                                rastehLabel = rasteh.label,
                                locationId = intent.location.id,
                                locationName = intent.location.name,
                            )
                        )
                    }
                    _state.update { it.copy(sheetRasteh = null, locations = AppResult.Loading) }
                }
            }
        }
    }

    private fun loadCities() {
        if (_state.value.cities is AppResult.Loading || _state.value.cities is AppResult.Success) return
        _state.update { it.copy(cities = AppResult.Loading) }
        viewModelScope.launch {
            val result = repository.getCities(null)
            _state.update { it.copy(cities = result) }
        }
    }

    private fun loadRastehs() {
        viewModelScope.launch {
            _state.update { it.copy(rastehs = AppResult.Loading) }
            val result = repository.getRastehs()
            _state.update { it.copy(rastehs = result) }
        }
    }

    fun loadNewest() {
        _state.update { it.copy(newestShops = AppResult.Loading, newestProducts = AppResult.Loading) }
        viewModelScope.launch {
            val shops = repository.searchShops(null, null, null, null, "newest")
            _state.update { it.copy(newestShops = shops) }
        }
        loadProducts()
    }

    private fun loadProducts() {
        productJob?.cancel()
        val filters = _state.value.productFilters ?: ProductFilters()
        _state.update { it.copy(newestProducts = AppResult.Loading) }
        productJob = viewModelScope.launch {
            val result = repository.searchProducts(null, null, null, filters.minimum, filters.maximum, filters.sort.api)
            if (isActive) {
                _state.update { it.copy(newestProducts = result) }
            }
        }
    }

    private fun toggleProductBookmark(id: Long) {
        val current = _state.value
        if (id in current.bookmarkPending) return
        val existing = current.bookmarks.firstOrNull { it.productId == id }
        _state.update { it.copy(bookmarkPending = it.bookmarkPending + id, bookmarkFailed = false) }
        viewModelScope.launch {
            val added = if (existing == null) interaction.addBookmark(null, id) else null
            val removed = existing?.let { interaction.removeBookmark(it.id) }
            _state.update { state ->
                val rest = state.bookmarks.filterNot { it.productId == id }
                state.copy(
                    bookmarkPending = state.bookmarkPending - id,
                    bookmarkFailed = added !is AppResult.Success && removed !is AppResult.Success,
                    bookmarks = when {
                        added is AppResult.Success -> rest + added.data
                        removed is AppResult.Success -> rest
                        else -> state.bookmarks
                    }
                )
            }
        }
    }

    private fun loadBookmarks() {
        bookmarkJob?.cancel()
        bookmarkJob = viewModelScope.launch {
            when (val res = interaction.getBookmarks()) {
                is AppResult.Success -> if (isActive) _state.update { it.copy(bookmarks = res.data) }
                else -> {}
            }
        }
    }

    private fun openSheet(rasteh: Rasteh) {
        _state.update { it.copy(sheetRasteh = rasteh, locations = AppResult.Loading) }
        viewModelScope.launch {
            val locations = repository.getLocationsByRasteh(rasteh.id)
            _state.update { if (it.sheetRasteh?.id == rasteh.id) it.copy(
                locations = if (locations is AppResult.Success && it.city != null) {
                    AppResult.Success(locations.data.filter { place -> place.cityId == it.city.id })
                } else locations
            ) else it }
        }
    }
}
