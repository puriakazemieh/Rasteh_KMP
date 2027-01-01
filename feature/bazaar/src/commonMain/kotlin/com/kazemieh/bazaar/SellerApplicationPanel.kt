package com.kazemieh.bazaar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import com.kazemieh.common.AppResult
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.SelectField
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.Resources.String as S
import org.jetbrains.compose.resources.stringResource

@Composable
internal fun SellerApplicationSelector(state: BecomeVendorState, model: BecomeVendorViewModel) {
    if (state.applications.isNotEmpty()) {
        SelectField(stringResource(S.VendorApplicationTracking), state.progress?.application, state.applications,
            { it.name }, { model.openApplication(it.id) }, enabled = !state.isSubmitting && !state.loadingProgress)
    }
}

@Composable
internal fun SellerApplicationPanel(state: BecomeVendorState, model: BecomeVendorViewModel, modifier: Modifier, openVendor: () -> Unit) {
    state.documentPreview?.let { DocumentPreview(it, model::closeDocument) }
    Column(modifier.verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        SellerApplicationSelector(state, model)
        if (state.loadingProgress || state.isSubmitting) LinearProgressIndicator(Modifier.fillMaxWidth())
        val progress = state.progress
        val app = progress?.application
        if (app != null) {
            val enabled = !state.isSubmitting && !state.loadingProgress
            val status = when (app.status) {
                "DRAFT", "CONSENTED" -> S.VendorApplicationDraft
                "CLAIM_PENDING" -> if (progress.claimStatus == "VERIFIED") S.VendorApplicationOwnershipReview else S.VendorApplicationClaim
                "ACTIVE" -> S.VendorApplicationActive
                "NEEDS_CHANGES", "REJECTED" -> S.ApplicationNeedsEdit
                else -> S.VendorApplicationReviewing
            }
            Text(app.name, style = MaterialTheme.typography.titleLarge)
            Text(stringResource(status), style = MaterialTheme.typography.titleMedium)
            app.address?.let { Text(it) }
            app.reason?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            Text(stringResource(S.VendorDocuments), style = MaterialTheme.typography.titleMedium)
            progress.documents.forEachIndexed { index, document ->
                if (document.available) {
                    TextButton(onClick = { model.viewDocument(document.id) }, enabled = enabled) {
                        Text(stringResource(S.VendorDocumentItem, (index + 1).toFaDigits()))
                    }
                } else Text(stringResource(S.VendorDocumentUnavailable))
            }
            if (app.status in setOf("DRAFT", "CONSENTED", "NEEDS_CHANGES", "REJECTED")) {
                ListingPicker(state.documentPhoto, enabled = enabled, select = model::selectDocument)
                if (state.documentPhoto != null) {
                    TextButton(onClick = model::uploadDocument, enabled = enabled) { Text(stringResource(S.VendorDocumentUpload)) }
                }
            }
            when (app.status) {
                "ACTIVE" -> ActionButton(openVendor, Modifier.fillMaxWidth(), enabled) {
                    Text(stringResource(S.VendorPanelTitle))
                }
                "DRAFT", "CONSENTED" -> {
                    if (app.status == "DRAFT") ToggleRow(stringResource(S.StoreApplicationConsent), state.consent) {
                        model.handleIntent(BecomeVendorIntent.OnConsent(it))
                    }
                    ActionButton({ if (state.documentPhoto != null) model.submitWithDocument() else model.finishApplication() },
                        Modifier.fillMaxWidth(), enabled && (app.status == "CONSENTED" || state.consent)) {
                        Text(stringResource(S.VendorApplicationSubmit))
                    }
                }
                "NEEDS_CHANGES", "REJECTED" -> {
                    OutlinedTextField(state.explanation, { model.handleIntent(BecomeVendorIntent.OnExplanation(it)) },
                        Modifier.fillMaxWidth(), label = { Text(stringResource(S.VendorApplicationAppeal)) })
                    ActionButton(model::appealApplication, Modifier.fillMaxWidth(), enabled && state.explanation.isNotBlank()) {
                        Text(stringResource(S.VendorApplicationAppeal))
                    }
                }
                "CLAIM_PENDING" -> if (progress.claimStatus != "VERIFIED") {
                    TextButton(onClick = model::sendClaimCode, enabled = enabled && state.claimWait == 0) {
                        Text(if (state.claimWait == 0) stringResource(S.VendorClaimSend)
                            else stringResource(S.OtpRetryIn, state.claimWait.toFaDigits()))
                    }
                    OutlinedTextField(state.claimOtp, model::setClaimOtp, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(stringResource(S.VendorClaimCode)) },
                        keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = androidx.compose.ui.text.input.KeyboardType.Number))
                    ActionButton(model::verifyClaim, Modifier.fillMaxWidth(), enabled && state.claimOtp.length == 6) {
                        Text(stringResource(S.VendorClaimVerify))
                    }
                }
            }
            TextButton(onClick = { model.refreshApplications() }, enabled = enabled) { Text(stringResource(S.SessionRefresh)) }
            TextButton(onClick = model::newApplication, enabled = enabled) { Text(stringResource(S.VendorApplicationNew)) }
        }
        state.error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
internal fun DocumentPreview(photo: String, dismiss: () -> Unit) {
    AlertDialog(onDismissRequest = dismiss, title = { Text(stringResource(S.VendorDocuments)) },
        text = { ListingImage(photo) }, confirmButton = { TextButton(onClick = dismiss) { Text(stringResource(S.GoBack)) } })
}

@Composable
internal fun ReviewSellerDocuments(
    model: StoreAccessViewModel,
    record: com.kazemieh.domain.authorization.StoreApplication,
    close: () -> Unit,
) {
    val detail by androidx.compose.runtime.produceState<AppResult<com.kazemieh.domain.authorization.SellerApplicationProgress>?>(null, record.id) {
        value = model.detail(record)
    }
    var selected by remember(record.id) { mutableStateOf<String?>(null) }
    val photo by androidx.compose.runtime.produceState<AppResult<String>?>(null, selected) {
        value = selected?.let { model.readDocument(record, it) }
    }
    val progress = (detail as? AppResult.Success)?.data
    val canApprove = record.status == "CLAIM_PENDING" && progress?.claimStatus == "VERIFIED"
    AlertDialog(
        onDismissRequest = { if (!model.busy) close() },
        title = { Text(record.name) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                if (detail == null || selected != null && photo == null) LinearProgressIndicator(Modifier.fillMaxWidth())
                if (detail is AppResult.Error || photo is AppResult.Error) Text(stringResource(S.VendorDocumentFailed))
                progress?.documents?.forEachIndexed { index, document ->
                    TextButton(onClick = { selected = document.id }, enabled = document.available && !model.busy) {
                        Text(stringResource(S.VendorDocumentItem, (index + 1).toFaDigits()))
                    }
                }
                if (record.status == "CLAIM_PENDING") {
                    Text(stringResource(if (canApprove) S.VendorApplicationOwnershipReview else S.VendorApplicationClaim))
                }
                if (model.failed) Text(stringResource(S.UnknownError), color = MaterialTheme.colorScheme.error)
            }
        },
        confirmButton = {
            if (canApprove) TextButton(onClick = { model.approveClaim(record) }, enabled = !model.busy) {
                Text(stringResource(S.VendorClaimApprove))
            }
        },
        dismissButton = { TextButton(onClick = close, enabled = !model.busy) { Text(stringResource(S.GoBack)) } },
    )
    (photo as? AppResult.Success)?.data?.let { DocumentPreview(it) { selected = null } }
}
