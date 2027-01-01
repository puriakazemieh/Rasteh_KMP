package com.kazemieh.bazaar

import com.kazemieh.domain.marketplace.MarketplaceLocation
import com.kazemieh.domain.marketplace.Rasteh

data class BecomeVendorState(
    val rastehs: List<Rasteh> = emptyList(),
    val locations: List<MarketplaceLocation> = emptyList(),
    val isLocationsLoading: Boolean = false,

    val name: String = "",
    val selectedRasteh: Rasteh? = null,
    val selectedLocation: MarketplaceLocation? = null,
    val category: String = "",
    val floor: String = "",
    val type: String = "BUYABLE", // BUYABLE | VISIT_ONLY
    val phone: String = "",
    val about: String = "",
    val hasChat: Boolean = true,
    val acceptsOffers: Boolean = false,

    val address: String = "",
    val consent: Boolean = false,
    val correctionId: String? = null,
    val explanation: String = "",
    val isSubmitting: Boolean = false,
    val submitted: Boolean = false,
    val error: String? = null,
    val progress: com.kazemieh.domain.authorization.SellerApplicationProgress? = null,
    val applications: List<com.kazemieh.domain.authorization.StoreApplication> = emptyList(),
    val documentPhoto: String? = null,
    val documentPreview: String? = null,
    val claimOtp: String = "",
    val claimWait: Int = 0,
    val loadingProgress: Boolean = false,
) {
    val canSubmit: Boolean
        get() = name.isNotBlank() && address.isNotBlank() && consent && !isSubmitting && !submitted &&
            (correctionId == null || explanation.isNotBlank())
}

sealed interface BecomeVendorIntent {
    data class OnName(val value: String) : BecomeVendorIntent
    data class OnRasteh(val value: Rasteh) : BecomeVendorIntent
    data class OnLocation(val value: MarketplaceLocation) : BecomeVendorIntent
    data class OnCategory(val value: String) : BecomeVendorIntent
    data class OnFloor(val value: String) : BecomeVendorIntent
    data class OnType(val value: String) : BecomeVendorIntent
    data class OnPhone(val value: String) : BecomeVendorIntent
    data class OnAbout(val value: String) : BecomeVendorIntent
    data class OnHasChat(val value: Boolean) : BecomeVendorIntent
    data class OnAcceptsOffers(val value: Boolean) : BecomeVendorIntent
    data class OnAddress(val value: String) : BecomeVendorIntent
    data class OnConsent(val value: Boolean) : BecomeVendorIntent
    data class OnExplanation(val value: String) : BecomeVendorIntent
    data object Submit : BecomeVendorIntent
}
