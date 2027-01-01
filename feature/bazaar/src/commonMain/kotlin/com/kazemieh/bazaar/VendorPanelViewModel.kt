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
    val busy: Boolean = false,
    val published: Int = 0,
    val message: String? = null,
)

class VendorPanelViewModel(
    private val repository: MarketplaceRepository,
    private val interaction: InteractionRepository,
    private val advanced: AdvancedRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(VendorPanelState())
    val state = _state.asStateFlow()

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
        _state.update { it.copy(shopId = shopId, shopName = name, analytics = null, analyticsFailed = false,
            products = AppResult.Loading, orders = AppResult.Loading, offers = AppResult.Loading) }
        loadShopData(shopId)
    }

    fun onTab(tab: Int) = _state.update { it.copy(tab = tab) }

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

    private data class Draft(val shop: Long, val name: String, val price: Double, val stock: Int, val condition: String)
    private var pending: Pair<Draft, String>? = null

    fun createProduct(name: String, price: Double, stock: Int, condition: String) {
        val shop = _state.value.shopId ?: return
        if (name.isBlank() || !price.isFinite() || price < 0 || stock < 0 || _state.value.busy) return
        val draft = Draft(shop, name.trim(), price, stock, condition)
        val key = pending?.takeIf { it.first == draft }?.second ?: exchangeKey()
        pending = draft to key
        mutateProduct(publish = true) {
            repository.createProduct(shop, draft.name, null, price, null, null, condition, stock, null, null, null, publicationId = key)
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

    private fun mutateProduct(publish: Boolean = false, action: suspend () -> AppResult<*>) {
        val shopId = _state.value.shopId ?: return
        if (_state.value.busy) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            val ok = action() is AppResult.Success
            if (ok && publish) pending = null
            val updated = if (ok) repository.getMyShopProducts(shopId) else null
            val message = when {
                !ok -> getString(if (publish) Resources.String.VmProductAddFailed else Resources.String.VendorError)
                publish -> getString(Resources.String.VmProductAdded)
                else -> null
            }
            _state.update {
                if (it.shopId != shopId) it.copy(busy = false)
                else it.copy(products = updated ?: it.products, busy = false, message = message,
                    published = it.published + if (ok && publish) 1 else 0)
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
