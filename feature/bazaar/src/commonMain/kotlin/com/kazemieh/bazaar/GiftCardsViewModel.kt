package com.kazemieh.bazaar

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.services.GiftPurchase
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.services.GiftCard
import com.kazemieh.domain.services.ServicesRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

data class GiftCardsState(
    val cards: AppResult<List<GiftCard>> = AppResult.Loading,
    val pending: GiftPurchase? = null,
    val latest: GiftCard? = null,
    val busy: Boolean = false,
    val message: String? = null,
)

class GiftCardsViewModel(
    private val repository: ServicesRepository,
    private val saved: SavedStateHandle = SavedStateHandle(),
) : ViewModel() {
    private val _state = MutableStateFlow(GiftCardsState(pending = restorePurchase()))
    val state = _state.asStateFlow()
    private var listing: Job? = null

    init { load() }

    fun load() {
        listing?.cancel()
        listing = viewModelScope.launch {
            val result = repository.getGiftCards()
            _state.update { it.copy(cards = result) }
        }
    }

    fun issue(amount: Long, recipientName: String, recipientPhone: String, note: String, sms: Boolean) {
        if (_state.value.busy || _state.value.pending != null || amount !in 1..10_000_000) return
        purchase(GiftPurchase(amount, exchangeKey(), recipientName.trim().ifBlank { null },
            recipientPhone.trim().ifBlank { null }, note.trim().ifBlank { null }, sms))
    }

    fun retryPurchase() {
        if (!_state.value.busy) _state.value.pending?.let(::purchase)
    }

    private fun purchase(input: GiftPurchase) {
        persist(input)
        _state.update { it.copy(busy = true, pending = input, message = null) }
        viewModelScope.launch {
            when (val result = repository.issueGiftCard(input)) {
                is AppResult.Success -> {
                    val card = result.data
                    if (card.debitId == null || card.chargedAmount != input.amount || card.code.isBlank()) {
                        _state.update { it.copy(busy = false, message = getString(Resources.String.VmGiftCardCreateFailed)) }
                        return@launch
                    }
                    persist(null)
                    _state.update { it.copy(busy = false, pending = null, latest = card) }
                    load()
                }
                else -> {
                    val definite = (result as? AppResult.Error)?.code in setOf(400, 401, 403, 409)
                    if (definite) persist(null)
                    val message = getString(Resources.String.VmGiftCardCreateFailed)
                    _state.update { it.copy(busy = false, pending = input.takeUnless { definite }, message = message) }
                }
            }
        }
    }

    fun redeem(code: String) {
        if (_state.value.busy || code.isBlank()) return
        _state.update { it.copy(busy = true) }
        viewModelScope.launch {
            when (val result = repository.redeemGiftCard(code.trim())) {
                is AppResult.Success -> {
                    val message = getString(Resources.String.VmGiftCardRedeemed)
                    _state.update { it.copy(busy = false, latest = result.data, message = message) }
                    load()
                }
                else -> _state.update { it.copy(busy = false, message = getString(Resources.String.VmGiftCardInvalid)) }
            }
        }
    }

    private fun persist(purchase: GiftPurchase?) {
        saved["giftAmount"] = purchase?.amount
        saved["giftName"] = purchase?.recipientName
        saved["giftPhone"] = purchase?.recipientPhone
        saved["giftNote"] = purchase?.note
        saved["giftSms"] = purchase?.sendSms
        saved["giftKey"] = purchase?.key
    }

    private fun restorePurchase(): GiftPurchase? {
        val key = saved.get<String>("giftKey") ?: return null
        val amount = saved.get<Long>("giftAmount") ?: return null
        return GiftPurchase(amount, key, saved["giftName"], saved["giftPhone"], saved["giftNote"], saved["giftSms"] ?: false)
    }

    fun consumeMessage() = _state.update { it.copy(message = null) }
}
