package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.canonical.CanonicalMarketplaceRepository
import com.kazemieh.domain.pricing.DailyPriceHistoryPoint
import com.kazemieh.domain.pricing.PriceIntelligenceRepository
import com.kazemieh.domain.pricing.ProductComparison
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class PriceHistoryState(
    val offerId: String = "",
    val productId: String = "",
    val days: Int = 30,
    val comparison: AppResult<ProductComparison> = AppResult.Loading,
    val history: AppResult<List<DailyPriceHistoryPoint>> = AppResult.Loading,
    val alert: AppResult<Unit>? = null,
)

private val productUuid = Regex("[0-9a-fA-F]{8}-(?:[0-9a-fA-F]{4}-){3}[0-9a-fA-F]{12}")

class PriceHistoryViewModel(
    private val catalog: CanonicalMarketplaceRepository,
    private val prices: PriceIntelligenceRepository,
) : ViewModel() {
    private val current = MutableStateFlow(PriceHistoryState())
    val state = current.asStateFlow()
    private var request: Job? = null
    private var rangeRequest: Job? = null

    fun load(offerId: String, productId: String? = null) {
        request?.cancel()
        rangeRequest?.cancel()
        current.value = PriceHistoryState(offerId = offerId)
        request = viewModelScope.launch {
            val product = productId ?: (catalog.getOffer(offerId) as? AppResult.Success)?.data?.productId
            val id = product?.removePrefix("product:")
            if (id == null || !productUuid.matches(id)) {
                current.update { it.copy(comparison = AppResult.Error("Missing product identifier")) }
                return@launch
            }
            current.update { it.copy(productId = id) }
            selectRange(30)
            val result = prices.compareOffers(id)
            current.update {
                if (result is AppResult.Success && result.data.productId.removePrefix("product:") != id)
                    it.copy(comparison = AppResult.Error("Product mismatch"))
                else it.copy(comparison = result)
            }
        }
    }

    fun selectRange(days: Int) {
        val id = current.value.productId
        if (id.isBlank() || days !in listOf(7, 30, 90)) return
        rangeRequest?.cancel()
        current.update { it.copy(days = days, history = AppResult.Loading) }
        rangeRequest = viewModelScope.launch {
            val result = prices.getPriceHistory(id, days)
            current.update { if (it.productId == id && it.days == days) it.copy(history = result) else it }
        }
    }

    fun enableAlert(target: Long) {
        val snapshot = current.value
        if (snapshot.productId.isBlank() || target <= 0 || snapshot.alert is AppResult.Loading) return
        current.update { it.copy(alert = AppResult.Loading) }
        viewModelScope.launch {
            val result = prices.setPriceAlert(snapshot.productId, target)
            current.update { if (it.productId == snapshot.productId) it.copy(alert = result) else it }
        }
    }
}
