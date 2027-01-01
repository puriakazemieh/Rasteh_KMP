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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import com.kazemieh.domain.authorization.SellerApplicationRepository
import com.kazemieh.domain.authorization.SellerApplicationProgress
import com.kazemieh.domain.authorization.StoreApplication
import org.jetbrains.compose.resources.getString

class BecomeVendorViewModel(
    private val management: StoreManagementRepository,
    private val repository: MarketplaceRepository,
    private val tracking: SellerApplicationRepository? = null,
) : ViewModel() {

    private val _state = MutableStateFlow(BecomeVendorState())
    val state = _state.asStateFlow()

    init {
        loadRastehs()
        refreshApplications(openLatest = true)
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

    private var claimTimer: Job? = null

    fun refreshApplications(openLatest: Boolean = false) {
        val api = tracking ?: return
        if (_state.value.loadingProgress || _state.value.isSubmitting) return
        _state.update { it.copy(loadingProgress = true) }
        viewModelScope.launch {
            val result = api.mine()
            if (result is AppResult.Success) {
                _state.update { it.copy(applications = result.data, loadingProgress = false) }
                val active = _state.value.progress?.application?.id
                val wanted = active ?: result.data.firstOrNull()?.id.takeIf { openLatest }
                if (wanted != null) openApplication(wanted)
            } else {
                _state.update { it.copy(loadingProgress = false, error = getString(Resources.String.VendorApplicationLoadFailed)) }
            }
        }
    }

    fun openApplication(id: String) {
        val api = tracking ?: return
        if (_state.value.isSubmitting || _state.value.loadingProgress) return
        val changed = _state.value.progress?.application?.id != id
        if (changed) claimTimer?.cancel()
        _state.update {
            it.copy(loadingProgress = true, error = null, documentPreview = null,
                claimWait = if (changed) 0 else it.claimWait, claimOtp = if (changed) "" else it.claimOtp)
        }
        viewModelScope.launch {
            val result = api.detail(id)
            if (result is AppResult.Success) show(result.data)
            else _state.update { it.copy(loadingProgress = false, error = getString(Resources.String.VendorApplicationLoadFailed)) }
        }
    }

    fun newApplication() {
        if (_state.value.isSubmitting || _state.value.loadingProgress) return
        claimTimer?.cancel()
        lastSubmission = null
        _state.update { BecomeVendorState(rastehs = it.rastehs, applications = it.applications) }
    }

    fun selectDocument(photo: String?) = _state.update { if (it.isSubmitting) it else it.copy(documentPhoto = photo) }
    fun setClaimOtp(value: String) = _state.update { it.copy(claimOtp = value.mapNotNull { ch -> ch.digitToIntOrNull() }.joinToString("").take(6)) }
    fun closeDocument() = _state.update { it.copy(documentPreview = null) }

    fun uploadDocument() {
        val api = tracking ?: return
        val state = _state.value
        val photo = state.documentPhoto ?: return
        if (state.progress == null && (state.name.isBlank() || state.address.isBlank())) return
        mutate(Resources.String.VendorDocumentFailed) {
            val existing = state.progress?.application
            val draft = storeDraft(state)
            val record = existing ?: (api.draft(draft, submissionKey(draft)) as? AppResult.Success)?.data
                ?: return@mutate false
            val uploaded = api.upload(record.id, photo) is AppResult.Success
            if (uploaded) _state.update { it.copy(documentPhoto = null) }
            sync(record) && uploaded
        }
    }

    fun submitWithDocument() {
        val api = tracking ?: return
        val state = _state.value
        val photo = state.documentPhoto ?: return
        val draft = storeDraft(state)
        if (state.progress == null && !state.canSubmit) return
        if (state.progress?.application?.status == "DRAFT" && !state.consent) return
        mutate(Resources.String.VendorDocumentFailed) {
            val record = state.progress?.application
                ?: (api.draft(draft, submissionKey(draft)) as? AppResult.Success)?.data
                ?: return@mutate false
            if (api.upload(record.id, photo) !is AppResult.Success) {
                sync(record)
                return@mutate false
            }
            _state.update { it.copy(documentPhoto = null) }
            val submitted = (api.submit(record.id, record.status == "CONSENTED") as? AppResult.Success)?.data
            sync(submitted ?: record) && submitted != null
        }
    }

    fun viewDocument(documentId: String) {
        val id = _state.value.progress?.application?.id ?: return
        mutate(Resources.String.VendorDocumentFailed) {
            val photo = (tracking?.document(id, documentId) as? AppResult.Success)?.data ?: return@mutate false
            _state.update { it.copy(documentPreview = photo) }
            true
        }
    }

    fun finishApplication() {
        val record = _state.value.progress?.application ?: return
        if (!_state.value.consent && record.status == "DRAFT") return
        mutate {
            val result = tracking?.submit(record.id, record.status != "DRAFT")
            val updated = (result as? AppResult.Success)?.data ?: return@mutate false
            sync(updated)
        }
    }

    fun appealApplication() {
        val id = _state.value.progress?.application?.id ?: return
        val text = _state.value.explanation
        if (text.isBlank()) return
        val photo = _state.value.documentPhoto
        mutate {
            if (photo != null) {
                if (tracking?.upload(id, photo) !is AppResult.Success) return@mutate false
                _state.update { it.copy(documentPhoto = null) }
            }
            val result = management.appeal(id, text)
            val record = (result as? AppResult.Success)?.data ?: return@mutate false
            _state.update { it.copy(explanation = "") }
            sync(record)
        }
    }

    fun sendClaimCode() {
        val record = _state.value.progress?.application ?: return
        if (_state.value.claimWait > 0) return
        mutate(Resources.String.VendorClaimSendFailed) {
            val delivery = (tracking?.sendCode(record.id) as? AppResult.Success)?.data ?: return@mutate false
            markWait(delivery.retryAfterSeconds)
            sync(record)
        }
    }

    fun verifyClaim() {
        val record = _state.value.progress?.application ?: return
        val otp = _state.value.claimOtp
        if (otp.length != 6) return
        mutate(Resources.String.InvalidOtp) {
            if (tracking?.verify(record.id, otp) !is AppResult.Success) return@mutate false
            _state.update { it.copy(claimOtp = "", claimWait = 0) }
            claimTimer?.cancel()
            sync(record)
        }
    }

    private fun markWait(seconds: Int) {
        claimTimer?.cancel()
        _state.update { it.copy(claimWait = seconds) }
        claimTimer = viewModelScope.launch {
            repeat(seconds) {
                delay(1000)
                _state.update { it.copy(claimWait = (it.claimWait - 1).coerceAtLeast(0)) }
            }
        }
    }

    private fun mutate(message: org.jetbrains.compose.resources.StringResource = Resources.String.VmSubmitRetry, work: suspend () -> Boolean) {
        if (_state.value.isSubmitting || _state.value.loadingProgress) return
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            try {
                if (!work()) _state.update { it.copy(error = getString(message)) }
            } finally {
                _state.update { it.copy(isSubmitting = false) }
            }
        }
    }

    private suspend fun sync(record: StoreApplication): Boolean {
        val api = tracking ?: return false
        val detail = api.detail(record.id)
        if (detail is AppResult.Success) show(detail.data)
        else show(SellerApplicationProgress(record, null, emptyList(), null))
        return detail is AppResult.Success
    }

    private fun show(detail: SellerApplicationProgress) {
        val record = detail.application
        _state.update {
            val known = it.applications
            it.copy(progress = detail, loadingProgress = false,
                applications = if (known.any { app -> app.id == record.id }) {
                    known.map { app -> if (app.id == record.id) record else app }
                } else listOf(record) + known)
        }
    }

    private fun storeDraft(form: BecomeVendorState) = StoreDraft(
        form.name.trim(), form.phone.trim().ifBlank { null },
        listOfNotNull(form.selectedLocation?.cityName, form.selectedLocation?.name,
            form.floor.trim().ifBlank { null }, form.address.trim()).joinToString("، "),
    )

    @OptIn(kotlin.uuid.ExperimentalUuidApi::class)
    private fun submissionKey(draft: StoreDraft): String {
        val key = lastSubmission?.takeIf { it.first == draft }?.second ?: kotlin.uuid.Uuid.random().toString()
        lastSubmission = draft to key
        return key
    }

    private var lastSubmission: Pair<StoreDraft, String>? = null

    private fun submit() {
        val form = _state.value
        if (!form.canSubmit) return
        val draft = storeDraft(form)
        val key = submissionKey(draft)
        _state.update { it.copy(isSubmitting = true, error = null) }
        viewModelScope.launch {
            val result = if (form.correctionId == null) management.submit(draft, key, form.consent)
                else management.appeal(form.correctionId, form.explanation)
            val record = (result as? AppResult.Success)?.data
            if (record != null && tracking != null) {
                sync(record)
                _state.update { it.copy(isSubmitting = false) }
                return@launch
            }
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
