package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.exchange.*
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.exchange.ExchangeRepository
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.lifecycle.ViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.koin.compose.viewmodel.koinViewModel

enum class ExchangePage { Mine, Browse, Review, Credit, Plans, Payout, Contacted, Grant }

class ExchangeViewModel(val repository: ExchangeRepository) : ViewModel()

// Kept in the sheet composition so authenticated data never survives an account switch.
internal class ExchangeSession(val api: ExchangeRepository, private val scope: CoroutineScope) {
    var busy by mutableStateOf(false)
        private set
    var error by mutableStateOf<AppResult.Error?>(null)
        private set
    var revision by mutableIntStateOf(0)
        private set

    fun refresh() {
        if (!busy) {
            error = null
            revision++
        }
    }

    fun <T> execute(call: suspend () -> AppResult<T>, done: (T) -> Unit) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                when (val result = call()) {
                    is AppResult.Success -> done(result.data)
                    is AppResult.Error -> error = result
                    AppResult.Loading -> Unit
                }
            } finally {
                busy = false
            }
        }
    }
}

@Composable
internal fun rememberExchange(): ExchangeSession {
    val model = koinViewModel<ExchangeViewModel>()
    val scope = rememberCoroutineScope()
    return remember(model, scope) { ExchangeSession(model.repository, scope) }
}

@Composable
internal fun failure(value: AppResult.Error) = stringResource(when (value.code) {
    401 -> S.ExchangeLogin
    403 -> S.ExchangeDenied
    else -> S.ExchangeFailed
})

@Composable
internal fun <T> ExchangeLoad(session: ExchangeSession, request: suspend () -> AppResult<T>, content: @Composable (T) -> Unit) {
    key(session.revision) {
        val result by produceState<AppResult<T>>(AppResult.Loading) { value = request() }
        when (val value = result) {
            AppResult.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
            is AppResult.Error -> StatusMessage(failure(value), session::refresh)
            is AppResult.Success -> content(value.data)
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExchangeSheet(page: ExchangePage, productId: Long? = null, initialListing: Listing? = null, dismiss: () -> Unit) {
    val session = rememberExchange()
    ModalBottomSheet(
        onDismissRequest = { if (!session.busy) dismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !session.busy }),
    ) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(stringResource(when (page) {
                    ExchangePage.Contacted -> S.ExchangeChat
                    ExchangePage.Grant -> S.ExchangeManageLimit
                    ExchangePage.Mine -> S.ExchangeMyListings
                    ExchangePage.Browse -> S.ExchangeBrowse
                    ExchangePage.Review -> S.ExchangeModeration
                    ExchangePage.Credit -> S.ExchangeCredit
                    ExchangePage.Plans -> S.ExchangePlans
                    ExchangePage.Payout -> S.ExchangePayout
                }), Modifier.weight(1f), style = MaterialTheme.typography.titleLarge)
                TextButton(onClick = session::refresh, enabled = !session.busy) { Text(stringResource(S.ExchangeUpdated)) }
            }
            if (session.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            session.error?.let {
                val message = if (page == ExchangePage.Payout && it.code == 429) {
                    stringResource(S.PayoutVerificationCooldown)
                } else failure(it)
                Text(message, color = MaterialTheme.colorScheme.error)
            }
            when (page) {
                ExchangePage.Grant -> GrantPanel(session)
                ExchangePage.Contacted, ExchangePage.Mine, ExchangePage.Browse, ExchangePage.Review -> AdsPanel(session, page, initialListing)
                ExchangePage.Credit -> CreditPanel(session, requireNotNull(productId))
                ExchangePage.Plans -> PlansPanel(session)
                ExchangePage.Payout -> SettlementPanel(session)
            }
        }
    }
}

@Composable
internal fun money(value: Long) = stringResource(S.VendorPriceTomanFormat, value.toFaPrice())

@Composable
internal fun ExchangeMetric(label: StringResource, value: String, highlight: Boolean = false) {
    Row(Modifier.fillMaxWidth().padding(vertical = 4.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(value, Modifier.weight(1.25f), style = MaterialTheme.typography.titleSmall,
            color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface)
    }
}

@Composable
internal fun ExchangeCard(content: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)) {
        Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = content)
    }
}

@Composable
internal fun ExchangeConfirm(text: String, busy: Boolean, cancel: () -> Unit, confirm: () -> Unit) {
    AlertDialog(
        onDismissRequest = { if (!busy) cancel() },
        title = { Text(stringResource(S.ExchangeConfirm)) },
        text = { Text(text, Modifier.verticalScroll(rememberScrollState())) },
        confirmButton = { Button(onClick = confirm, enabled = !busy) { Text(stringResource(S.Confirm)) } },
        dismissButton = { TextButton(onClick = cancel, enabled = !busy) { Text(stringResource(S.Cancel)) } },
    )
}
