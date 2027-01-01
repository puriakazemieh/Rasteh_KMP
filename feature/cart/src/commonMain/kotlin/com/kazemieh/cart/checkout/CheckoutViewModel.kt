package com.kazemieh.cart.checkout

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.CartEventBus
import com.kazemieh.common.getSuccessValue
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.address.Address
import com.kazemieh.domain.cart.Cart
import com.kazemieh.domain.profile.GetProfileUseCase
import com.kazemieh.domain.address.AddAddressUseCase
import com.kazemieh.domain.address.GetAddressesUseCase
import com.kazemieh.domain.cart.GetCartUseCase
import com.kazemieh.domain.order.CheckoutRepository
import com.kazemieh.common.checkout.*
import kotlinx.coroutines.Job
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import com.kazemieh.domain.payment.RequestPaymentUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

data class CheckoutState(
    val firstName: String = "",
    val lastName: String = "",
    val email: String = "",
    val city: String = "",
    val postalCode: String = "",
    val address: String = "",
    val phoneNumber: String = "",
    val country: String = "Iran",
    val addresses: List<Address> = emptyList(),
    val selectedAddressId: Long? = null,
    val useWallet: Boolean = false,
    val delivery: String = "STANDARD",
    val paymentMode: String = "GATEWAY",
    val quote: AppResult<CheckoutQuote>? = null,
    val placedOrderId: Long? = null,
    val walletBalance: Double = 0.0,
    val showAddNewAddressForm: Boolean = false,
    val isLoading: Boolean = false,
    val isFormValid: Boolean = false
)

sealed interface CheckoutIntent {
    data class UpdateFirstName(val value: String) : CheckoutIntent
    data class UpdateLastName(val value: String) : CheckoutIntent
    data class UpdateCity(val value: String) : CheckoutIntent
    data class UpdatePostalCode(val value: String) : CheckoutIntent
    data class UpdateAddress(val value: String) : CheckoutIntent
    data class UpdatePhoneNumber(val value: String) : CheckoutIntent
    data class UpdateCountry(val value: String) : CheckoutIntent
    data class SelectAddress(val addressId: Long) : CheckoutIntent
    data class SelectDelivery(val value: String) : CheckoutIntent
    data class SelectPayment(val value: String) : CheckoutIntent
    data object RefreshQuote : CheckoutIntent
    data object CheckPlacedOrder : CheckoutIntent
    data class ToggleUseWallet(val use: Boolean) : CheckoutIntent
    data class ToggleAddNewAddress(val show: Boolean) : CheckoutIntent
    data class AddNewAddress(
        val receiverName: String,
        val receiverPhone: String,
        val province: String,
        val city: String,
        val addressLine1: String,
        val addressLine2: String?,
        val postalCode: String?
    ) : CheckoutIntent
    data object PayWithZarinpal : CheckoutIntent
    data object PayOnDelivery : CheckoutIntent
}

sealed interface CheckoutEffect {
    data class NavigateToPaymentCompleted(val success: Boolean, val error: String?) : CheckoutEffect
    data class VerifyReceipt(val id: String) : CheckoutEffect
    data class OpenZarinpal(val url: String) : CheckoutEffect
    data class ShowError(val message: Any) : CheckoutEffect
    data object AddressAdded : CheckoutEffect
}

internal class CheckoutSubmissionGate {
    private var inFlight = false

    fun tryAcquire(): Boolean {
        if (inFlight) return false
        inFlight = true
        return true
    }

    fun release() {
        inFlight = false
    }
}

class CheckoutViewModel(
    private val checkout: CheckoutRepository,
    private val getProfileUseCase: GetProfileUseCase,
    private val getCartUseCase: GetCartUseCase,
    private val addAddressUseCase: AddAddressUseCase,
    private val getAddressesUseCase: GetAddressesUseCase,
    private val requestPaymentUseCase: RequestPaymentUseCase,
    private val getWalletBalanceUseCase: com.kazemieh.domain.wallet.GetWalletBalanceUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(CheckoutState())
    val state = _state.asStateFlow()

    private val _effect = Channel<CheckoutEffect>()
    val effect = _effect.receiveAsFlow()

    private var cart: Cart? = null
    private val checkoutSubmissionGate = CheckoutSubmissionGate()
    private var quoteJob: Job? = null
    private var submission: CheckoutRequest? = null
    private var placed: CheckoutOrder? = null

    init {
        loadProfile()
        loadCart()
        loadAddresses()
        loadWalletBalance()
    }

    fun handleIntent(intent: CheckoutIntent) {
        if (_state.value.isLoading && intent != CheckoutIntent.CheckPlacedOrder) return
        if (placed != null && intent !in setOf(CheckoutIntent.PayWithZarinpal, CheckoutIntent.PayOnDelivery, CheckoutIntent.CheckPlacedOrder)) return
        when (intent) {
            is CheckoutIntent.UpdateFirstName -> {
                _state.update { it.copy(firstName = intent.value) }
                validateForm()
            }
            is CheckoutIntent.UpdateLastName -> {
                _state.update { it.copy(lastName = intent.value) }
                validateForm()
            }
            is CheckoutIntent.UpdateCity -> {
                _state.update { it.copy(city = intent.value) }
                validateForm()
            }
            is CheckoutIntent.UpdatePostalCode -> {
                _state.update { it.copy(postalCode = intent.value) }
                validateForm()
            }
            is CheckoutIntent.UpdateAddress -> {
                _state.update { it.copy(address = intent.value) }
                validateForm()
            }
            is CheckoutIntent.UpdatePhoneNumber -> {
                _state.update { it.copy(phoneNumber = intent.value) }
                validateForm()
            }
            is CheckoutIntent.UpdateCountry -> {
                _state.update { it.copy(country = intent.value) }
                validateForm()
            }
            is CheckoutIntent.SelectAddress -> {
                _state.update { it.copy(selectedAddressId = intent.addressId, showAddNewAddressForm = false) }
                validateForm()
                refreshQuote()
            }
            is CheckoutIntent.SelectDelivery -> {
                _state.update { it.copy(delivery = intent.value) }
                refreshQuote()
            }
            is CheckoutIntent.SelectPayment -> {
                _state.update { it.copy(paymentMode = intent.value, useWallet = it.useWallet && intent.value != "COD") }
                refreshQuote()
            }
            CheckoutIntent.RefreshQuote -> refreshQuote()
            CheckoutIntent.CheckPlacedOrder -> placed?.let { order ->
                viewModelScope.launch { _effect.send(CheckoutEffect.VerifyReceipt("order-${order.id}")) }
            }
            is CheckoutIntent.ToggleUseWallet -> {
                _state.update { it.copy(useWallet = intent.use && it.paymentMode != "COD") }
                refreshQuote()
            }
            is CheckoutIntent.ToggleAddNewAddress -> {
                _state.update { it.copy(showAddNewAddressForm = intent.show) }
                validateForm()
            }
            is CheckoutIntent.AddNewAddress -> addNewAddress(intent)
            CheckoutIntent.PayWithZarinpal, CheckoutIntent.PayOnDelivery -> submit()
        }
    }

    private fun loadWalletBalance() {
        viewModelScope.launch {
            val result = getWalletBalanceUseCase()
            result.getSuccessValue()?.let { balance ->
                _state.update { it.copy(walletBalance = balance.balance) }
            }
        }
    }

    private fun loadAddresses() {
        viewModelScope.launch {
            _state.update { it.copy(isLoading = true) }
            val result = getAddressesUseCase()
            result.getSuccessValue()?.let { addresses ->
                _state.update {
                    it.copy(
                        addresses = addresses,
                        selectedAddressId = addresses.find { a -> a.isDefault }?.id ?: addresses.firstOrNull()?.id,
                        showAddNewAddressForm = addresses.isEmpty(),
                        isLoading = false
                    )
                }
            } ?: run {
                _state.update { it.copy(isLoading = false, showAddNewAddressForm = true) }
            }
            validateForm()
            refreshQuote()
        }
    }

    private fun loadProfile() {
        viewModelScope.launch {
            val profileResult = getProfileUseCase()
            profileResult.getSuccessValue()?.let { profile ->
                _state.update {
                    it.copy(
                        firstName = profile.firstName ?: "",
                        lastName = profile.lastName ?: "",
                        email = profile.email ?: "",
                        city = profile.city ?: "",
                        postalCode = profile.postalCode?.toString() ?: "",
                        phoneNumber = profile.phone ?: ""
                    )
                }
                validateForm()
            }
        }
    }

    private fun loadCart() {
        viewModelScope.launch {
            getCartUseCase().collect { result ->
                if (result is AppResult.Success) {
                    cart = result.data
                    refreshQuote()
                }
            }
        }
    }

    private fun addNewAddress(intent: CheckoutIntent.AddNewAddress) {
        viewModelScope.launch {
            val result = addAddressUseCase(
                receiverName = intent.receiverName,
                receiverPhone = intent.receiverPhone,
                country = _state.value.country,
                province = intent.province,
                city = intent.city,
                addressLine1 = intent.addressLine1,
                addressLine2 = intent.addressLine2,
                postalCode = intent.postalCode,
                setAsDefault = true
            )
            when (result) {
                is AppResult.Success -> {
                    loadAddresses()
                    _effect.send(CheckoutEffect.AddressAdded)
                }
                is AppResult.Error -> _effect.send(CheckoutEffect.ShowError(result.message))
                else -> {}
            }
        }
    }

    private fun validateForm() {
        val s = _state.value
        val isValid = if (s.showAddNewAddressForm) {
            s.firstName.isNotBlank() &&
                    s.lastName.isNotBlank() &&
                    s.email.isNotBlank() &&
                    s.city.isNotBlank() &&
                    s.address.isNotBlank()
        } else {
            s.selectedAddressId != null
        }
        _state.update { it.copy(isFormValid = isValid) }
    }

    private fun request(): CheckoutRequest? {
        val state = _state.value
        val items = cart?.items?.map { CartLine(it.variantId, it.qty) }.orEmpty()
        val address = state.selectedAddressId ?: return null
        if (items.isEmpty()) return null
        return CheckoutRequest(items, address, state.useWallet, state.delivery, state.paymentMode)
    }

    private fun refreshQuote() {
        if (placed != null || _state.value.isLoading) return
        quoteJob?.cancel()
        val request = request()
        if (request == null) {
            _state.update { it.copy(quote = null) }
            return
        }
        quoteJob = viewModelScope.launch {
            _state.update { it.copy(quote = AppResult.Loading) }
            val result = checkout.quote(request)
            if (request == request()) _state.update { it.copy(quote = result) }
        }
    }

    @OptIn(ExperimentalUuidApi::class)
    private fun submit() {
        if (!checkoutSubmissionGate.tryAcquire()) return
        viewModelScope.launch {
            var requote = false
            try {
                val prior = placed
                val order = if (prior != null) prior else {
                    val state = _state.value
                    val request = request() ?: return@launch
                    val quote = (state.quote as? AppResult.Success)?.data ?: return@launch
                    if (!quote.available || quote.paymentMode != request.paymentMode || quote.delivery != request.delivery ||
                        quote.addressId != request.addressId) return@launch
                    if (quote.paymentMode == "GATEWAY" && quote.payable > 0 && !quote.gatewayEnabled) return@launch
                    val normalized = quote.copy(lines = quote.lines.map { it.copy(available = 0) })
                    val draft = request.copy(expected = normalized)
                    val pending = submission?.takeIf { it.copy(checkoutKey = null) == draft }
                        ?: draft.copy(checkoutKey = Uuid.random().toString()).also { submission = it }
                    _state.update { it.copy(isLoading = true) }
                    when (val result = checkout.place(pending)) {
                        is AppResult.Success -> result.data.also {
                            placed = it
                            _state.update { state -> state.copy(placedOrderId = it.id) }
                        }
                        is AppResult.Error -> {
                            requote = result.code in setOf(400, 409)
                            _effect.send(CheckoutEffect.ShowError(result.message))
                            return@launch
                        }
                        AppResult.Loading -> return@launch
                    }
                }
                _state.update { it.copy(isLoading = true) }
                val receipt = "order-${order.id}"
                if (_state.value.paymentMode == "COD" || order.gatewayPaidAmount == 0.0 || order.status != "PLACED") {
                    CartEventBus.refresh()
                    _effect.send(CheckoutEffect.VerifyReceipt(receipt))
                    return@launch
                }
                when (val payment = requestPaymentUseCase(order.id, "quoted-order-${order.id}")) {
                    is AppResult.Success -> _effect.send(CheckoutEffect.OpenZarinpal(payment.data))
                    is AppResult.Error -> _effect.send(CheckoutEffect.ShowError(payment.message))
                    AppResult.Loading -> Unit
                }
            } finally {
                _state.update { it.copy(isLoading = false) }
                checkoutSubmissionGate.release()
                if (requote) refreshQuote()
            }
        }
    }
}
