package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.authorization.StoreManagementRepository
import com.kazemieh.domain.authorization.StoreDraft
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Rasteh
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.getString

class BecomeVendorViewModel(
    private val management: StoreManagementRepository,
    private val repository: MarketplaceRepository,
) : ViewModel() {

    private val _state = MutableStateFlow(BecomeVendorState())
    val state = _state.asStateFlow()

    init {
        loadRastehs()
    }

    fun handleIntent(intent: BecomeVendorIntent) {
        if (_state.value.isSubmitting || _state.value.submitted) return
        if (_state.value.correctionId != null && intent !is BecomeVendorIntent.OnExplanation && intent != BecomeVendorIntent.Submit) return
        if (intent is BecomeVendorIntent.OnName || intent is BecomeVendorIntent.OnPhone ||
            intent is BecomeVendorIntent.OnAddress || intent is BecomeVendorIntent.OnLocation ||
            intent is BecomeVendorIntent.OnRasteh || intent is BecomeVendorIntent.OnFloor
        ) _state.update { it.copy(consent = false) }
        when (intent) {
            is BecomeVendorIntent.OnName -> _state.update { it.copy(name = intent.value) }
            is BecomeVendorIntent.OnRasteh -> onRasteh(intent.value)
            is BecomeVendorIntent.OnLocation -> _state.update { it.copy(selectedLocation = intent.value) }
            is BecomeVendorIntent.OnCategory -> _state.update { it.copy(category = intent.value) }
            is BecomeVendorIntent.OnFloor -> _state.update { it.copy(floor = intent.value) }
            is BecomeVendorIntent.OnType -> _state.update { it.copy(type = intent.value) }
            is BecomeVendorIntent.OnPhone -> _state.update { it.copy(phone = intent.value) }
            is BecomeVendorIntent.OnAbout -> _state.update { it.copy(about = intent.value) }
            is BecomeVendorIntent.OnHasChat -> _state.update { it.copy(hasChat = intent.value) }
            is BecomeVendorIntent.OnAcceptsOffers -> _state.update { it.copy(acceptsOffers = intent.value) }
            is BecomeVendorIntent.OnConsent -> _state.update { it.copy(consent = intent.value) }
            is BecomeVendorIntent.OnAddress -> _state.update { it.copy(address = intent.value) }
            is BecomeVendorIntent.OnExplanation -> _state.update { it.copy(explanation = intent.value) }
            is BecomeVendorIntent.Submit -> submit()
        }
    }

    private fun loadRastehs() {
        viewModelScope.launch {
            when (val result = repository.getRastehs()) {
                is AppResult.Success -> _state.update { it.copy(rastehs = result.data) }
                is AppResult.Error -> _state.update { it.copy(error = getString(Resources.String.VmRastehsLoadFailed)) }
                is AppResult.Loading -> {}
            }
        }
    }

    private fun onRasteh(rasteh: Rasteh) {
        _state.update {
            it.copy(
                selectedRasteh = rasteh,
                selectedLocation = null,
                locations = emptyList(),
                isLocationsLoading = true,
            )
        }
        viewModelScope.launch {
            val result = repository.getLocationsByRasteh(rasteh.id)
            _state.update {
                if (it.selectedRasteh?.id != rasteh.id) it else it.copy(
                    isLocationsLoading = false,
                    locations = if (result is AppResult.Success) result.data else emptyList(),
                )
            }
        }
    }

    private var lastSubmission: Pair<StoreDraft, String>? = null

    @OptIn(kotlin.uuid.ExperimentalUuidApi::class)
    private fun submit() {
        val form = _state.value
        if (!form.canSubmit) return
        val draft = StoreDraft(
            form.name.trim(), form.phone.trim().ifBlank { null },
            listOfNotNull(
                form.selectedLocation?.cityName, form.selectedLocation?.name,
                form.floor.trim().ifBlank { null }, form.address.trim(),
            ).joinToString("، "),
        )
        val key = lastSubmission?.takeIf { it.first == draft }?.second ?: kotlin.uuid.Uuid.random().toString()
        lastSubmission = draft to key
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val result = if (form.correctionId == null) management.submit(draft, key, form.consent)
                else management.appeal(form.correctionId, form.explanation)
            val record = (result as? AppResult.Success)?.data
            val accepted = record?.status in setOf("SUBMITTED", "UNDER_REVIEW")
            val correction = record?.status in setOf("NEEDS_CHANGES", "REJECTED")
            val message = when {
                accepted -> null
                correction -> listOfNotNull(getString(Resources.String.ApplicationNeedsEdit), record?.reason).joinToString(" · ")
                else -> getString(Resources.String.VmSubmitRetry)
            }
            _state.update {
                it.copy(isSubmitting = false, submitted = accepted, error = message,
                    correctionId = if (correction) record?.id else it.correctionId)
            }
        }
    }
}
