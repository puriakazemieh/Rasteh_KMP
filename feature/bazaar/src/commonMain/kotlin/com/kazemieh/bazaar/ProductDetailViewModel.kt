package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.RecentlyViewedMarketRepository
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class ProductDetailState(
    val product: AppResult<Product> = AppResult.Loading,
    val otherSellers: List<Product> = emptyList(),
    val busy: Boolean = false,
    val bookmarkId: Long? = null,
    val bookmarkBusy: Boolean = false,
    val message: String? = null,
)

sealed interface ProductDetailEffect {
    data class OpenChat(val conversationId: Long, val title: String) : ProductDetailEffect
}

class ProductDetailViewModel(
    private val repository: MarketplaceRepository,
    private val interaction: InteractionRepository,
    private val cart: com.kazemieh.domain.cart.CartRepository,
    private val recentlyViewed: RecentlyViewedMarketRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ProductDetailState())
    val state = _state.asStateFlow()

    private val _effect = Channel<ProductDetailEffect>()
    val effect = _effect.receiveAsFlow()

    private var loaded = false
    private var shopId: Long = 0

    fun load(productId: Long) {
        if (loaded && _state.value.product !is AppResult.Error) return
        _state.update { it.copy(product = AppResult.Loading) }
        if (!loaded) {
            viewModelScope.launch {
                interaction.bookmarkChanges.collect { refreshBookmark(productId) }
            }
        }
        loaded = true
        viewModelScope.launch { refreshBookmark(productId) }
        viewModelScope.launch {
            val res = repository.getProduct(productId)
            if (res is AppResult.Success) {
                shopId = res.data.shopId ?: 0
                recentlyViewed.add(res.data)
            }
            _state.update { it.copy(product = res) }
        }
        viewModelScope.launch {
            when (val res = repository.getOtherSellers(productId)) {
                is AppResult.Success -> _state.update { it.copy(otherSellers = res.data) }
                else -> {}
            }
        }
    }

    private suspend fun refreshBookmark(productId: Long) {
        val result = interaction.getBookmarks()
        if (result is AppResult.Success) {
            val id = result.data.firstOrNull { it.productId == productId }?.id
            _state.update { it.copy(bookmarkId = id) }
        }
    }

    fun toggleBookmark() {
        val product = (_state.value.product as? AppResult.Success)?.data ?: return
        if (_state.value.bookmarkBusy) return
        val current = _state.value.bookmarkId
        _state.update { it.copy(bookmarkBusy = true) }
        viewModelScope.launch {
            val result = if (current == null) interaction.addBookmark(null, product.id)
                else interaction.removeBookmark(current)
            val message = getString(when {
                result !is AppResult.Success -> Resources.String.VmBookmarkError
                current == null -> Resources.String.VmBookmarkAdded
                else -> Resources.String.VmBookmarkRemoved
            })
            _state.update { it.copy(bookmarkBusy = false, message = message) }
        }
    }

    fun addToCart(product: Product) {
        val variant = product.catalogVariantId ?: return
        if (_state.value.busy || !product.availableForOrder) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            try {
                val refreshed = repository.getProduct(product.id)
                val fresh = (refreshed as? AppResult.Success)?.data
                val message = if (!product.sameCartOffer(fresh)) {
                    _state.update { it.copy(product = refreshed) }
                    Resources.String.MarketCartChanged
                } else {
                    val added = cart.addItem(variantId = variant, qty = 1)
                    if (added is AppResult.Success && added.data.items.any { it.variantId == variant && it.qty > 0 }) {
                        com.kazemieh.common.CartEventBus.refresh()
                        Resources.String.ProductAddedToCart
                    } else Resources.String.MarketCartFailure
                }
                val text = getString(message)
                _state.update { it.copy(message = text) }
            } finally {
                _state.update { it.copy(busy = false) }
            }
        }
    }

    fun buy(product: Product) {
        if (_state.value.busy || !product.availableForOrder || product.shopId == null) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (repository.createOrder(product.shopId!!, listOf(product.id to 1), null)) {
                is AppResult.Success -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmOrderSubmitted)) }
                else -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmOrderFailed)) }
            }
        }
    }

    fun submitOffer(amount: Double, message: String?, productId: Long) {
        if (shopId <= 0 || _state.value.busy || !amount.isFinite() || amount <= 0) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (interaction.createOffer(shopId, productId, amount, message)) {
                is AppResult.Success -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmOfferSubmitted)) }
                else -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmOfferFailed)) }
            }
        }
    }

    fun startChat(title: String) {
        if (shopId <= 0) return
        val productId = (_state.value.product as? AppResult.Success)?.data?.id ?: return
        viewModelScope.launch {
            when (val res = interaction.startProductConversation(shopId, productId)) {
                is AppResult.Success -> _effect.send(ProductDetailEffect.OpenChat(res.data.id, title))
                else -> _state.update { it.copy(message = getString(Resources.String.VmChatStartFailed)) }
            }
        }
    }

    fun report(reason: String?, productId: Long) {
        viewModelScope.launch {
            when (repository.createReport("PRODUCT", productId, reason)) {
                is AppResult.Success -> _state.update { it.copy(message = getString(Resources.String.VmReportSubmitted)) }
                else -> _state.update { it.copy(message = getString(Resources.String.VmReportFailed)) }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}

internal fun Product.sameCartOffer(fresh: Product?): Boolean =
    (catalogVariantId ?: 0) > 0 && fresh != null && fresh.availableForOrder &&
        fresh.id == id && fresh.shopId == shopId && fresh.catalogVariantId == catalogVariantId &&
        price > 0 && fresh.price == price
