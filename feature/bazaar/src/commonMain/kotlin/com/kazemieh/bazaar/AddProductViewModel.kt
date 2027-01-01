package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.marketplace.MarketplaceRepository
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
)

class AddProductViewModel(
    private val repository: MarketplaceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(AddProductState())
    val state = _state.asStateFlow()

    init { loadShop() }

    private fun loadShop() {
        viewModelScope.launch {
            when (val res = repository.getMyShops()) {
                is AppResult.Success -> {
                    val approved = res.data.filter { it.status == "APPROVED" }
                    val shop = approved.firstOrNull()
                    _state.update {
                        it.copy(
                            loadingShop = false,
                            shops = approved,
                            shopId = shop?.id,
                            shopName = shop?.name ?: getString(Resources.String.VmMyShopFallback),
                            shopBuyable = shop?.type == "ONLINE" || shop?.type == "BUYABLE",
                            error = if (shop == null) getString(Resources.String.VmNeedShopFirst) else null,
                        )
                    }
                }
                is AppResult.Error -> _state.update { it.copy(loadingShop = false, error = res.message.toString()) }
                else -> {}
            }
        }
    }

    fun selectShop(id: Long) = _state.update { current ->
        val shop = current.shops.firstOrNull { it.id == id }
        if (shop == null || current.submitting) current else current.copy(
            shopId = id, shopName = shop.name, shopBuyable = shop.type in listOf("BUYABLE", "ONLINE"), error = null,
        )
    }

    fun photo(value: String?) = _state.update { if (it.submitting) it else it.copy(photo = value) }

    fun onTitle(v: String) = _state.update { it.copy(title = v) }
    fun onPrice(v: String) = _state.update { it.copy(price = v.mapNotNull { it.digitToIntOrNull() }.joinToString("")) }
    fun onCategory(v: String) = _state.update { it.copy(category = v) }
    fun onCondition(v: String) = _state.update { it.copy(condition = v) }
    fun onStock(v: String) = _state.update { it.copy(stock = v.mapNotNull { it.digitToIntOrNull() }.joinToString("")) }
    fun onDiscount(v: String) = _state.update { it.copy(discount = v.mapNotNull { it.digitToIntOrNull() }.joinToString("")) }
    fun onDescription(v: String) = _state.update { it.copy(description = v) }

    val canSubmit: Boolean
        get() = state.value.let { it.shopId != null && it.title.isNotBlank() && it.title.length <= 180 &&
            it.category.length <= 120 && it.description.length <= 5000 &&
            (wholeAmount(it.price, allowZero = true) ?: -1.0) in 0.0..999999999999999.0 &&
            (it.stock.isBlank() || it.stock.toIntOrNull() != null) &&
            (it.discount.isBlank() || it.discount.toIntOrNull() in 0..100) && !it.submitting && !it.added }

    private var pending: Pair<AddProductState, String>? = null

    fun submit() {
        if (!canSubmit) return
        val s = state.value
        val shopId = s.shopId ?: return
        val priceValue = wholeAmount(s.price, allowZero = true) ?: return
        if (s.title.isBlank()) return
        val draft = s.copy(error = null, submitting = false)
        val requestId = pending?.takeIf { it.first == draft }?.second ?: exchangeKey()
        pending = draft to requestId
        _state.update { it.copy(submitting = true, error = null) }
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
                is AppResult.Success -> _state.update { it.copy(submitting = false, added = true) }
                is AppResult.Error -> _state.update { it.copy(submitting = false, error = res.message.toString()) }
                else -> _state.update { it.copy(submitting = false) }
            }
        }
    }

    fun reset() {
        pending = null
        _state.update {
            AddProductState(shops = it.shops, loadingShop = false, shopId = it.shopId, shopName = it.shopName, shopBuyable = it.shopBuyable)
        }
    }
}
