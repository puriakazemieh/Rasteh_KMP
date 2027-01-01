package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Product
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class CompareViewModel(
    private val features: com.kazemieh.domain.features.FeaturesRepository,
    private val repository: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<AppResult<List<Product>>>(AppResult.Loading)
    val state = _state.asStateFlow()

    private val _alert = MutableStateFlow<AppResult<Boolean>?>(null)
    val alert = _alert.asStateFlow()
    private var loaded: Long? = null

    fun saveAlert(item: Product, amount: Long) {
        if (loaded != item.id || amount !in 1 until item.price.toLong() ||
            _alert.value is AppResult.Loading || _alert.value is AppResult.Success) return
        _alert.value = AppResult.Loading
        viewModelScope.launch {
            val existing = features.getPriceAlerts()
            val saved = when {
                existing is AppResult.Error -> existing
                existing is AppResult.Success && existing.data.any {
                    it.active && it.productId == item.id && it.targetPrice == amount.toDouble()
                } -> AppResult.Success(true)
                else -> when (val result = features.createPriceAlert(item.id, amount.toDouble())) {
                    is AppResult.Success -> if (result.data.active && result.data.productId == item.id &&
                        result.data.targetPrice == amount.toDouble()) AppResult.Success(true) else AppResult.Error("alert")
                    is AppResult.Error -> result
                    else -> AppResult.Error("alert")
                }
            }
            if (loaded == item.id) _alert.value = saved
        }
    }

    fun load(productId: Long) {
        if (loaded == productId && _state.value !is AppResult.Error) return
        _state.value = AppResult.Loading
        loaded = productId
        _alert.value = null
        viewModelScope.launch {
            val product = repository.getProduct(productId)
            val others = repository.getOtherSellers(productId)
            if (loaded != productId) return@launch
            if (product is AppResult.Error || others is AppResult.Error) {
                _state.value = if (product is AppResult.Error) product else others as AppResult.Error
                return@launch
            }
            val base = if (product is AppResult.Success) listOf(product.data) else emptyList()
            val rest = if (others is AppResult.Success) others.data else emptyList()
            _state.value = AppResult.Success((base + rest).distinctBy { it.id })
        }
    }
}
