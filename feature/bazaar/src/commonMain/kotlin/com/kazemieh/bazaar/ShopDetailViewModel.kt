package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Review
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class ShopDetailState(
    val shop: AppResult<Shop> = AppResult.Loading,
    val products: AppResult<List<Product>> = AppResult.Loading,
    val productBookmarks: Map<Long, Long> = emptyMap(),
    val productPending: Set<Long> = emptySet(),
    val bookmarkId: Long? = null,          // ≠ null یعنی نشان‌شده
    val bookmarkBusy: Boolean = false,
    val offerSubmitting: Boolean = false,
    val reviews: AppResult<List<Review>> = AppResult.Loading,
    val reviewSubmitting: Boolean = false,
    val orderBusyProductId: Long? = null,
    val message: String? = null,           // پیامِ گذرا (اسنک‌بار)
)

sealed interface ShopDetailEffect {
    data class OpenChat(val conversationId: Long, val title: String) : ShopDetailEffect
}

class ShopDetailViewModel(
    private val repository: MarketplaceRepository,
    private val interaction: InteractionRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(ShopDetailState())
    val state = _state.asStateFlow()

    private val _effect = Channel<ShopDetailEffect>()
    val effect = _effect.receiveAsFlow()

    private var loaded = false
    private var shopId: Long = 0

    init {
        viewModelScope.launch {
            interaction.bookmarkChanges.collect { if (shopId > 0) refreshBookmark() }
        }
    }

    private suspend fun refreshBookmark() {
        val result = interaction.getBookmarks()
        if (result is AppResult.Success) {
            val bookmark = result.data.firstOrNull { it.shopId == shopId && it.productId == null }
            val ids = result.data.mapNotNull { entry -> entry.productId?.let { it to entry.id } }.toMap()
            _state.update { it.copy(bookmarkId = bookmark?.id, productBookmarks = ids) }
        }
    }

    fun toggleProduct(id: Long) {
        if (id in state.value.productPending) return
        val saved = state.value.productBookmarks[id]
        _state.update { it.copy(productPending = it.productPending + id) }
        viewModelScope.launch {
            try {
                val result = if (saved == null) interaction.addBookmark(shopId = null, productId = id) else interaction.removeBookmark(saved)
                if (result is AppResult.Success) refreshBookmark()
                else {
                    val error = getString(Resources.String.VmBookmarkError)
                    _state.update { it.copy(message = error) }
                }
            } finally {
                _state.update { it.copy(productPending = it.productPending - id) }
            }
        }
    }

    fun retryTab(reviews: Boolean) {
        val id = shopId
        if (reviews) {
            _state.update { it.copy(reviews = AppResult.Loading) }
            viewModelScope.launch {
                val result = repository.getReviews(id)
                if (id == shopId) _state.update { it.copy(reviews = result) }
            }
        } else {
            _state.update { it.copy(products = AppResult.Loading) }
            viewModelScope.launch {
                val result = repository.getProductsByShop(id)
                if (id == shopId) _state.update { it.copy(products = result) }
            }
        }
    }

    fun load(shopId: Long) {
        if (loaded && _state.value.shop !is AppResult.Error) return
        _state.update { it.copy(shop = AppResult.Loading) }
        loaded = true
        this.shopId = shopId
        viewModelScope.launch { _state.update { it.copy(shop = repository.getShop(shopId)) } }
        viewModelScope.launch { _state.update { it.copy(products = repository.getProductsByShop(shopId)) } }
        viewModelScope.launch { _state.update { it.copy(reviews = repository.getReviews(shopId)) } }
        viewModelScope.launch { refreshBookmark() }
    }

    fun toggleBookmark() {
        if (_state.value.bookmarkBusy) return
        _state.update { it.copy(bookmarkBusy = true) }
        viewModelScope.launch {
            val current = _state.value.bookmarkId
            if (current != null) {
                val removed = interaction.removeBookmark(current) is AppResult.Success
                val message = getString(if (removed) Resources.String.VmBookmarkRemoved else Resources.String.VmBookmarkError)
                _state.update { it.copy(bookmarkId = if (removed) null else current, bookmarkBusy = false, message = message) }
            } else {
                when (val res = interaction.addBookmark(shopId = shopId, productId = null)) {
                    is AppResult.Success -> _state.update { it.copy(bookmarkId = res.data.id, bookmarkBusy = false, message = getString(Resources.String.VmBookmarkAdded)) }
                    else -> _state.update { it.copy(bookmarkBusy = false, message = getString(Resources.String.VmBookmarkError)) }
                }
            }
        }
    }

    fun submitOffer(amount: Double, message: String?) {
        if (_state.value.offerSubmitting || !amount.isFinite() || amount <= 0) return
        _state.update { it.copy(offerSubmitting = true) }
        viewModelScope.launch {
            when (interaction.createOffer(shopId, null, amount, message)) {
                is AppResult.Success -> _state.update { it.copy(offerSubmitting = false, message = getString(Resources.String.VmOfferSubmitted)) }
                is AppResult.Error -> _state.update { it.copy(offerSubmitting = false, message = getString(Resources.String.VmOfferFailed)) }
                is AppResult.Loading -> {}
            }
        }
    }

    fun startChat(title: String) {
        viewModelScope.launch {
            when (val res = interaction.startConversation(shopId)) {
                is AppResult.Success -> _effect.send(ShopDetailEffect.OpenChat(res.data.id, title))
                else -> _state.update { it.copy(message = getString(Resources.String.VmChatStartFailed)) }
            }
        }
    }

    fun submitReview(rating: Int, comment: String?) {
        _state.update { it.copy(reviewSubmitting = true) }
        viewModelScope.launch {
            when (repository.createReview(shopId, rating, comment)) {
                is AppResult.Success -> {
                    _state.update { it.copy(reviewSubmitting = false, message = getString(Resources.String.VmReviewSubmitted)) }
                    _state.update { it.copy(reviews = repository.getReviews(shopId)) }
                    _state.update { it.copy(shop = repository.getShop(shopId)) }
                }
                else -> _state.update { it.copy(reviewSubmitting = false, message = getString(Resources.String.VmReviewFailed)) }
            }
        }
    }

    /** خریدِ سریعِ یک کالا (تعداد ۱) · سفارشِ تک‌ونـدوری. */
    fun quickOrder(product: Product) {
        if (!product.availableForOrder || product.shopId != shopId || _state.value.orderBusyProductId != null) return
        _state.update { it.copy(orderBusyProductId = product.id) }
        viewModelScope.launch {
            when (repository.createOrder(shopId, listOf(product.id to 1), null)) {
                is AppResult.Success -> {
                    _state.update { it.copy(orderBusyProductId = null, message = getString(Resources.String.VmOrderSubmitted)) }
                    _state.update { it.copy(products = repository.getProductsByShop(shopId)) }
                }
                else -> _state.update { it.copy(orderBusyProductId = null, message = getString(Resources.String.VmOrderFailed)) }
            }
        }
    }

    fun reportShop(reason: String?) {
        viewModelScope.launch {
            when (repository.createReport("SHOP", shopId, reason)) {
                is AppResult.Success -> _state.update { it.copy(message = getString(Resources.String.VmReportSubmitted)) }
                else -> _state.update { it.copy(message = getString(Resources.String.VmReportFailed)) }
            }
        }
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
