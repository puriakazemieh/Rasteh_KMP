package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import org.jetbrains.compose.resources.getString

/** خلاصهٔ داشبوردِ نقش‌ها برای تبِ پروفایل (فروشنده + ادمین). */
data class ProfileDashboardState(
    val vendorReady: Boolean = false,
    val adminReady: Boolean = false,
    val vendorFailed: Boolean = false,
    val adminFailed: Boolean = false,
    // فروشنده
    val vendorShop: Shop? = null,
    val myProducts: List<Product> = emptyList(),
    val vendorOrderCount: Int = 0,
    // ادمین
    val pendingShops: List<Shop> = emptyList(),
    val activeShopCount: Int = 0,
    val openReportCount: Int = 0,
    val busyShopId: Long? = null,
    val message: String? = null,
)

class ProfileDashboardViewModel(
    private val repository: MarketplaceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProfileDashboardState())
    val state = _state.asStateFlow()

    private var vendorJob: Job? = null
    private var adminJob: Job? = null
    private var actionJob: Job? = null

    fun load(isVendor: Boolean, isAdmin: Boolean) {
        vendorJob?.cancel()
        adminJob?.cancel()
        actionJob?.cancel()
        _state.value = ProfileDashboardState()
        if (isVendor) vendorJob = viewModelScope.launch {
            val shops = repository.getMyShops()
            val shop = (shops as? AppResult.Success)?.data?.firstOrNull()
            if (!isActive) return@launch
            if (shop == null) {
                _state.update { it.copy(vendorFailed = shops is AppResult.Error) }
                return@launch
            }
            val products = repository.getMyShopProducts(shop.id)
            val orders = repository.getVendorOrders(shop.id)
            if (!isActive) return@launch
            val ready = products is AppResult.Success && orders is AppResult.Success
            _state.update {
                it.copy(
                    vendorShop = shop, vendorReady = ready, vendorFailed = !ready,
                    myProducts = (products as? AppResult.Success)?.data.orEmpty(),
                    vendorOrderCount = (orders as? AppResult.Success)?.data.orEmpty().size,
                )
            }
        }
        if (isAdmin) adminJob = viewModelScope.launch {
            val pending = repository.getAdminShops("PENDING")
            val approved = repository.getAdminShops("APPROVED")
            val reports = repository.getAdminReports("OPEN")
            if (!isActive) return@launch
            val ready = pending is AppResult.Success && approved is AppResult.Success && reports is AppResult.Success
            _state.update {
                it.copy(
                    adminReady = ready, adminFailed = !ready,
                    pendingShops = (pending as? AppResult.Success)?.data.orEmpty(),
                    activeShopCount = (approved as? AppResult.Success)?.data.orEmpty().size,
                    openReportCount = (reports as? AppResult.Success)?.data.orEmpty().size,
                )
            }
        }
    }

    fun approve(id: Long) = act(id) { shop -> repository.approveShop(id, shop.reviewRevision) }
    fun reject(id: Long, reason: String) = act(id) { shop -> repository.rejectShop(id, reason, shop.reviewRevision) }

    private fun act(id: Long, block: suspend (Shop) -> AppResult<Shop>) {
        if (_state.value.busyShopId != null) return
        val shop = _state.value.pendingShops.firstOrNull { it.id == id } ?: return
        _state.update { it.copy(busyShopId = id, message = null) }
        actionJob = viewModelScope.launch {
            val result = block(shop)
            val message = getString(if (result is AppResult.Success) Resources.String.VmDone else Resources.String.VmActionFailed)
            if (!isActive) return@launch
            _state.update { state ->
                if (result is AppResult.Success) {
                    state.copy(
                        busyShopId = null, pendingShops = state.pendingShops.filterNot { it.id == id },
                        message = message,
                        activeShopCount = state.activeShopCount + if (result.data.status == "APPROVED") 1 else 0,
                    )
                } else state.copy(busyShopId = null, message = message)
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
