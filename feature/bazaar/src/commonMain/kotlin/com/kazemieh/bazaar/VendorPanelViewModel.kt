package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.advanced.AdvancedRepository
import com.kazemieh.domain.advanced.VendorAnalytics
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.interaction.Offer
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Order
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class VendorPanelState(
    val shops: AppResult<List<Shop>> = AppResult.Loading,
    val shopId: Long? = null,
    val shopName: String = "",
    val tab: Int = 0,   // 0 داشبورد · 1 محصولات · 2 سفارش‌ها · 3 پیشنهادها
    val analyticsFailed: Boolean = false,
    val analytics: VendorAnalytics? = null,
    val products: AppResult<List<Product>> = AppResult.Loading,
    val orders: AppResult<List<Order>> = AppResult.Loading,
    val offers: AppResult<List<Offer>> = AppResult.Loading,
    val inbox: AppResult<com.kazemieh.domain.interaction.ShopInbox> = AppResult.Loading,
    val inboxPage: Int = -1,
    val loadingInbox: Boolean = false,
    val inboxPageFailed: Boolean = false,
    val busy: Boolean = false,
    val message: String? = null,
)

class VendorPanelViewModel(
    private val repository: MarketplaceRepository,
    private val interaction: InteractionRepository,
    private val advanced: AdvancedRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(VendorPanelState())
    val state = _state.asStateFlow()

    private var inboxJob: kotlinx.coroutines.Job? = null

    init { loadShops() }

    fun loadShops() {
        _state.update { it.copy(shops = AppResult.Loading) }
        viewModelScope.launch {
            val res = repository.getMyShops()
            _state.update { it.copy(shops = res) }
            if (res is AppResult.Success) {
                res.data.firstOrNull()?.let { selectShop(it.id, it.name) }
            }
        }
    }

    fun selectShop(shopId: Long, name: String) {
        val own = (_state.value.shops as? AppResult.Success)?.data ?: return
        if (own.none { it.id == shopId }) return
        inboxJob?.cancel()
        _state.update { it.copy(shopId = shopId, shopName = name, analytics = null, analyticsFailed = false,
            products = AppResult.Loading, orders = AppResult.Loading, offers = AppResult.Loading,
            inbox = AppResult.Loading, inboxPage = -1, loadingInbox = false, inboxPageFailed = false) }
        loadShopData(shopId)
        if (_state.value.tab == 5) loadInbox()
    }

    fun onTab(tab: Int) {
        _state.update { it.copy(tab = tab) }
        if (tab == 5 && _state.value.inbox == AppResult.Loading) loadInbox()
    }

    fun loadInbox(next: Boolean = false) {
        val old = _state.value
        val shop = old.shopId ?: return
        if (old.loadingInbox) return
        val existing = (old.inbox as? AppResult.Success)?.data
        if (next && existing?.hasMore != true) return
        val page = if (next) old.inboxPage + 1 else 0
        _state.update { it.copy(loadingInbox = true, inboxPageFailed = false,
            inbox = if (next) it.inbox else AppResult.Loading) }
        inboxJob = viewModelScope.launch {
            val result = interaction.getShopConversations(shop, page)
            _state.update {
                if (it.shopId != shop) it
                else when (result) {
                    is AppResult.Success -> {
                        val items = (if (next) existing?.items.orEmpty() else emptyList()) + result.data.items
                        it.copy(inbox = AppResult.Success(result.data.copy(items = items.distinctBy { row -> row.id })),
                            inboxPage = page, loadingInbox = false)
                    }
                    else -> it.copy(inbox = if (next) it.inbox else result, loadingInbox = false, inboxPageFailed = next)
                }
            }
        }
    }

    fun reloadShop() {
        val current = _state.value
        current.shopId?.let { selectShop(it, current.shopName) }
    }

    private fun loadShopData(shopId: Long) {
        viewModelScope.launch {
            val res = advanced.getVendorAnalytics(shopId)
            _state.update {
                if (it.shopId != shopId) it else it.copy(
                    analytics = (res as? AppResult.Success)?.data,
                    analyticsFailed = res is AppResult.Error,
                )
            }
        }
        viewModelScope.launch {
            val result = repository.getMyShopProducts(shopId)
            _state.update { if (it.shopId == shopId) it.copy(products = result) else it }
        }
        viewModelScope.launch {
            val result = repository.getVendorOrders(shopId)
            _state.update { if (it.shopId == shopId) it.copy(orders = result) else it }
        }
        viewModelScope.launch {
            val result = interaction.getShopOffers(shopId)
            _state.update { if (it.shopId == shopId) it.copy(offers = result) else it }
        }
    }

    fun deleteProduct(id: Long) = mutateProduct { repository.deleteProduct(id) }

    fun toggleProductActive(id: Long, active: Boolean) = mutateProduct {
        repository.updateProduct(
            id = id, name = null, description = null, price = null, oldPrice = null,
            discountPercent = null, condition = null, stock = null, categoryName = null,
            emoji = null, imageUrl = null, active = active,
        )
    }

    private fun mutateProduct(action: suspend () -> AppResult<*>) {
        val shopId = _state.value.shopId ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val ok = action() is AppResult.Success
            val updated = if (ok) repository.getMyShopProducts(shopId) else null
            val message = if (ok) null else getString(Resources.String.VendorError)
            _state.update {
                if (it.shopId != shopId) it.copy(busy = false)
                else it.copy(products = updated ?: it.products, busy = false, message = message)
            }
        }
    }

    fun acceptOffer(id: Long) = actOffer { interaction.acceptOffer(id) }
    fun rejectOffer(id: Long) = actOffer { interaction.rejectOffer(id) }

    private fun actOffer(action: suspend () -> AppResult<*>) {
        val shopId = _state.value.shopId ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val changed = action() is AppResult.Success
            val result = interaction.getShopOffers(shopId)
            val error = if (changed) null else getString(Resources.String.VendorError)
            _state.update {
                if (it.shopId != shopId) it.copy(busy = false)
                else it.copy(offers = result, busy = false, message = error)
            }
        }
    }

    fun updateOrderStatus(orderId: Long, status: String) {
        val current = (_state.value.orders as? AppResult.Success)?.data?.singleOrNull { it.id == orderId } ?: return
        if (current.shopId != _state.value.shopId || current.nextFulfillment() != status) return
        val shopId = _state.value.shopId ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val changed = repository.updateOrderStatus(orderId, status) is AppResult.Success
            val result = repository.getVendorOrders(shopId)
            val error = if (changed) null else getString(Resources.String.VendorError)
            _state.update {
                if (it.shopId != shopId) it.copy(busy = false)
                else it.copy(orders = result, busy = false, message = error)
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
