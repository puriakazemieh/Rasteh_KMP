package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.discovery.MarketRoute
import com.kazemieh.domain.discovery.DiscoveryFeedRepository
import kotlinx.coroutines.Job
import com.kazemieh.domain.marketplace.MarketplaceLocation
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class WayfindState(
    val location: MarketplaceLocation? = null,
    val shops: AppResult<List<Shop>> = AppResult.Loading,
)

/** مسیریابِ داخلِ محل (wayfind/floorMap): محل + فروشگاه‌هایش، گروه‌بندی‌شده بر اساسِ طبقه. */
class WayfindViewModel(
    private val repository: MarketplaceRepository,
    private val discovery: DiscoveryFeedRepository? = null,
) : ViewModel() {
    private val _state = MutableStateFlow(WayfindState())
    val state = _state.asStateFlow()

    private var loadedFor: Long? = null
    private val _route = MutableStateFlow<Pair<Long, AppResult<MarketRoute>>?>(null)
    val route = _route.asStateFlow()
    private var routeJob: Job? = null

    fun routeTo(locationId: Long, shopId: Long) {
        val service = discovery ?: return
        routeJob?.cancel()
        _route.value = shopId to AppResult.Loading
        routeJob = viewModelScope.launch { _route.value = shopId to service.marketRoute(locationId, shopId) }
    }

    fun load(locationId: Long) {
        if (loadedFor == locationId && _state.value.shops !is AppResult.Error) return
        _state.update { it.copy(location = null, shops = AppResult.Loading) }
        loadedFor = locationId
        viewModelScope.launch {
            val loc = repository.getLocation(locationId)
            if (loc is AppResult.Success && loadedFor == locationId) _state.update { it.copy(location = loc.data) }
        }
        viewModelScope.launch {
            val shops = repository.getShopsByLocation(locationId, null)
            if (loadedFor == locationId) _state.update { it.copy(shops = shops) }
        }
    }
}
