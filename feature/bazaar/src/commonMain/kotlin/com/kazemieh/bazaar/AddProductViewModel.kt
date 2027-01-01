package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.ProductDraft
import com.kazemieh.domain.marketplace.ProductDraftStore
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

/** حالتِ فرمِ «افزودن محصول جدید» — مطابقِ بستهٔ طراحی. */
data class AddProductState(
    val shops: List<com.kazemieh.domain.marketplace.Shop> = emptyList(),
    val photo: String? = null,
    val loadingShop: Boolean = true,
    val shopId: Long? = null,
    val shopName: String = "",
    val shopBuyable: Boolean = false,
    val title: String = "",
    val price: String = "",
    val category: String = "",
    val condition: String = "NEW",   // NEW | USED
    val stock: String = "",
    val discount: String = "",
    val description: String = "",
    val submitting: Boolean = false,
    val added: Boolean = false,
    val error: String? = null,
    val requestId: String? = null,
    val storageFailed: Boolean = false,
)

class AddProductViewModel(
    private val repository: MarketplaceRepository,
    private val store: ProductDraftStore? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(AddProductState())
    val state = _state.asStateFlow()

    private var preferredShop: Long? = null

    init {
        runCatching { store?.load() }.onSuccess { draft ->
            if (draft != null) _state.update {
                it.copy(shopId = draft.shopId, title = draft.title, price = draft.price, category = draft.category,
                    condition = draft.condition, stock = draft.stock, discount = draft.discount,
                    description = draft.description, photo = draft.photo, requestId = draft.requestId)
            }
        }.onFailure { _state.update { it.copy(storageFailed = true) } }
        loadShop()
    }

    fun preferShop(id: Long) {
        if ((_state.value.shopId != null && _state.value.title.isNotBlank()) || _state.value.requestId != null) return
        preferredShop = id
        if (!_state.value.loadingShop && _state.value.shops.any { it.id == id }) selectShop(id)
    }

    private fun loadShop() {
        viewModelScope.launch {
            when (val res = repository.getMyShops()) {
                is AppResult.Success -> {
                    val approved = res.data.filter { it.status == "APPROVED" }
                    val selection = _state.value.shopId ?: preferredShop
                    val shop = approved.firstOrNull { it.id == selection }
                        ?: approved.firstOrNull().takeIf { _state.value.requestId == null }
                    _state.update {
                        it.copy(
                            loadingShop = false, shops = approved, shopId = shop?.id,
                            shopName = shop?.name ?: getString(Resources.String.VmMyShopFallback),
                            shopBuyable = shop?.type in listOf("ONLINE", "BUYABLE"),
                            error = if (shop == null) getString(Resources.String.VmNeedShopFirst) else null,
                        )
                    }
                }
                is AppResult.Error -> _state.update { it.copy(loadingShop = false, error = res.message.toString()) }
                else -> {}
            }
        }
    }

    fun selectShop(id: Long) = updateDraft { current ->
        val shop = current.shops.firstOrNull { it.id == id }
        if (shop == null) current else current.copy(
            shopId = id, shopName = shop.name, shopBuyable = shop.type in listOf("BUYABLE", "ONLINE"), error = null,
        )
    }

    fun photo(value: String?) = updateDraft { it.copy(photo = value) }

    fun onTitle(v: String) = updateDraft { it.copy(title = v.take(180)) }
    fun onPrice(v: String) = updateDraft { it.copy(price = v.mapNotNull { it.digitToIntOrNull() }.joinToString("").take(15)) }
    fun onCategory(v: String) = updateDraft { it.copy(category = v.take(120)) }
    fun onCondition(v: String) = updateDraft { it.copy(condition = v) }
    fun onStock(v: String) = updateDraft { it.copy(stock = v.mapNotNull { it.digitToIntOrNull() }.joinToString("").take(10)) }
    fun onDiscount(v: String) = updateDraft { it.copy(discount = v.mapNotNull { it.digitToIntOrNull() }.joinToString("").take(3)) }
    fun onDescription(v: String) = updateDraft { it.copy(description = v.take(5000)) }

    private fun updateDraft(change: (AddProductState) -> AddProductState) {
        val current = _state.value
        if (current.submitting || current.requestId != null || current.added) return
        persist(change(current))
    }

    private fun persist(state: AddProductState): Boolean {
        val saved = runCatching {
            store?.save(ProductDraft(state.shopId, state.photo, state.title, state.price, state.category,
                state.condition, state.stock, state.discount, state.description, state.requestId))
        }.isSuccess
        _state.value = state.copy(storageFailed = !saved)
        return saved
    }

    val canSubmit: Boolean
        get() = state.value.let { it.shopId != null && it.title.isNotBlank() && it.title.length <= 180 &&
            it.category.length <= 120 && it.description.length <= 5000 &&
            (wholeAmount(it.price, allowZero = true) ?: -1.0) in 0.0..999999999999999.0 &&
            (it.stock.isBlank() || it.stock.toIntOrNull() != null) &&
            (it.discount.isBlank() || it.discount.toIntOrNull() in 0..100) && !it.submitting && !it.added && !it.loadingShop }

    fun submit() {
        if (!canSubmit) return
        val s = state.value
        val shopId = s.shopId ?: return
        val priceValue = wholeAmount(s.price, allowZero = true) ?: return
        if (s.title.isBlank()) return
        val requestId = s.requestId ?: exchangeKey()
        if (!persist(s.copy(requestId = requestId, error = null))) return
        _state.update { it.copy(submitting = true) }
        viewModelScope.launch {
            val res = repository.createProduct(
                shopId = shopId,
                name = s.title.trim(),
                description = s.description.takeIf { it.isNotBlank() },
                price = priceValue,
                oldPrice = null,
                discountPercent = s.discount.toIntOrNull()?.takeIf { it > 0 },
                condition = s.condition,
                stock = s.stock.toIntOrNull() ?: 0,
                categoryName = s.category.takeIf { it.isNotBlank() },
                emoji = null,
                imageUrl = null,
                photo = s.photo,
                publicationId = requestId,
            )
            when (res) {
                is AppResult.Success -> {
                    runCatching { store?.clear() }
                    _state.update { it.copy(submitting = false, added = true) }
                }
                is AppResult.Error -> {
                    val current = _state.value.copy(submitting = false, error = res.message.toString())
                    if (res.code in setOf(400, 403, 404, 422)) persist(current.copy(requestId = null))
                    else _state.value = current
                }
                else -> _state.update { it.copy(submitting = false) }
            }
        }
    }

    fun discard() {
        if (_state.value.submitting) return
        if (runCatching { store?.clear() }.isSuccess) reset()
        else _state.update { it.copy(storageFailed = true) }
    }

    fun reset() {
        _state.update {
            AddProductState(shops = it.shops, loadingShop = false, shopId = it.shopId, shopName = it.shopName, shopBuyable = it.shopBuyable)
        }
    }
}
