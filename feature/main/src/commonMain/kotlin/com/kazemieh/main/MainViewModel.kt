package com.kazemieh.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.CartEventBus
import com.kazemieh.domain.profile.GetProfileUseCase
import com.kazemieh.domain.authorization.Capability
import com.kazemieh.domain.authorization.CapabilitySnapshot
import com.kazemieh.domain.authorization.StoreManagementRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.auth.ObserveAuthStateUseCase
import com.kazemieh.domain.profile.ObserveProfileUseCase
import com.kazemieh.domain.auth.SignOutUseCase
import com.kazemieh.domain.cart.GetCartUseCase
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(
    private val observeAuthStateUseCase: ObserveAuthStateUseCase,
    private val signOutUseCase: SignOutUseCase,
    private val observeProfileUseCase: ObserveProfileUseCase,
    private val getProfileUseCase: GetProfileUseCase,
    private val storeManagement: StoreManagementRepository,
    private val marketplace: MarketplaceRepository,
    private val getCartUseCase: GetCartUseCase
) : ViewModel() {

    private val _state = MutableStateFlow(MainState())
    val state: StateFlow<MainState> = _state.asStateFlow()

    private val _effect = Channel<MainEffect>()
    val effect = _effect.receiveAsFlow()

    init {
        observeAuthState()
        observeCart()
    }

    private fun observeAuthState() {
        viewModelScope.launch {
            observeAuthStateUseCase().collectLatest { authState ->
                val isLoggedIn = authState is com.kazemieh.common.AuthState.Authenticated
                if (isLoggedIn) {
                    _state.update { MainState(isLoggedIn = true, cartItemCount = it.cartItemCount) }
                    val result = getProfileUseCase()
                    if (result is AppResult.Success) updateProfile(result.data)
                    observeProfileUseCase().collect { profile ->
                        if (profile is AppResult.Success) updateProfile(profile.data)
                    }
                } else {
                    _state.update { MainState(cartItemCount = it.cartItemCount) }
                }
            }
        }
    }

    fun handleIntent(intent: MainIntent) {
        when (intent) {
            is MainIntent.SignOut -> signOut()
        }
    }

    private suspend fun updateProfile(profile: com.kazemieh.domain.profile.Profile) {
        val changed = _state.value.accountId != profile.id
        _state.update {
            if (!it.isLoggedIn) it else it.copy(
                accountId = profile.id,
                isSuperAdmin = !changed && it.isSuperAdmin,
                isAdmin = !changed && it.isAdmin,
                isVendor = !changed && it.isVendor,
                userName = listOfNotNull(profile.firstName, profile.lastName).joinToString(" ").trim(),
                userPhone = profile.phone ?: profile.mobile.orEmpty()
            )
        }
        val grants = (storeManagement.access() as? AppResult.Success)?.data
        val owner = (marketplace.getMyShops() as? AppResult.Success)?.data.orEmpty()
            .any { it.ownerUserId == profile.id && it.status == "APPROVED" }
        _state.update { current ->
            if (current.isLoggedIn && current.accountId == profile.id) {
                current.withAccess(grants, owner || profile.role == "VENDOR")
            } else current
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    private fun observeCart() {
        viewModelScope.launch {
            merge(flowOf(Unit), CartEventBus.events)
                .flatMapLatest { getCartUseCase() }
                .collect { result ->
                    if (result is AppResult.Success) {
                        _state.update { it.copy(cartItemCount = result.data.totalQty) }
                    }
                }
        }
    }

    private fun signOut() {
        viewModelScope.launch {
            when (val result = signOutUseCase()) {
                is AppResult.Success -> {
                    _state.update { MainState() }
                    _effect.send(MainEffect.NavigateToAuth)
                }

                is AppResult.Error -> {
                    _effect.send(MainEffect.ShowError(result.message))
                }

                else -> {}
            }
        }
    }
}


// Only the platform-level capability snapshot can expose administrative actions.
internal fun MainState.withAccess(grants: CapabilitySnapshot?, vendor: Boolean): MainState {
    val platform = grants?.takeIf { it.shopId == null }
    val manager = platform?.allows(Capability.PLATFORM_ROLE_MANAGE) == true
    val admin = manager || platform?.allows(Capability.SHOP_APPLICATION_REVIEW) == true
    return copy(isSuperAdmin = manager, isAdmin = admin, isVendor = vendor || admin)
}

sealed interface MainIntent {
    data object SignOut : MainIntent
}

data class MainState(
    val isLoading: Boolean = false,
    val isLoggedIn: Boolean = false,
    val isSuperAdmin: Boolean = false,
    val isAdmin: Boolean = false,
    val isVendor: Boolean = false,
    val accountId: Long? = null,
    val userName: String = "",
    val userPhone: String = "",
    val cartItemCount: Int = 0,
    val error: Any? = null
)

sealed interface MainEffect {
    data object NavigateToAuth : MainEffect
    data class ShowError(val message: Any) : MainEffect
}
