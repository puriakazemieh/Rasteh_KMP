package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.rfq.RfqRequest
import com.kazemieh.domain.trust.ShopFollow
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AccountHistorySheet(
    section: AccountSection,
    onDismiss: () -> Unit,
    vm: AccountHistoryViewModel = koinViewModel(),
) {
    var ready by remember(section) { mutableStateOf(false) }
    LaunchedEffect(section) {
        vm.load(section)
        ready = true
    }
    ModalBottomSheet(
        onDismissRequest = { if (!vm.busy) onDismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !vm.busy }),
    ) {
        AccountHistoryContent(section, vm, ready)
    }
}

@Composable
internal fun AccountHistoryContent(section: AccountSection, vm: AccountHistoryViewModel, ready: Boolean) {
    var removing by remember { mutableStateOf<ShopFollow?>(null) }
    var proposal by remember { mutableStateOf<RfqRequest?>(null) }
    removing?.let { item ->
        AlertDialog(
            onDismissRequest = { removing = null },
            title = { Text(stringResource(Resources.String.StopFollowing)) },
            text = { Text(item.shopLocationId) },
            confirmButton = {
                TextButton(onClick = { removing = null; vm.unfollow(item) }) { Text(stringResource(Resources.String.Confirm)) }
            },
            dismissButton = { TextButton(onClick = { removing = null }) { Text(stringResource(Resources.String.Cancel)) } }
        )
    }
    LazyColumn(
        Modifier.fillMaxWidth().imePadding(),
        contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            Text(stringResource(when (section) {
                AccountSection.Following -> Resources.String.MoreFollowedShops
                AccountSection.Reviews -> Resources.String.MoreMyReviews
                AccountSection.Quotes -> Resources.String.QuoteInbox
            }), style = MaterialTheme.typography.titleLarge)
        }
        if (!ready) return@LazyColumn
        if (vm.failed) item { Text(stringResource(Resources.String.UnknownError), color = MaterialTheme.colorScheme.error) }
        if (vm.busy) item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
        when (section) {
            AccountSection.Following -> when (val result = vm.follows) {
                AppResult.Loading -> item { CircularProgressIndicator() }
                is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.ActLoadError)) { vm.load(section) } }
                is AppResult.Success -> {
                    if (result.data.isEmpty()) item { StatusMessage(stringResource(Resources.String.CapCommonEmpty)) }
                    items(result.data, key = { it.id }) { shop ->
                        Card(Modifier.fillMaxWidth()) {
                            Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(shop.shopName ?: stringResource(Resources.String.ShopCode), style = MaterialTheme.typography.titleSmall)
                                if (shop.shopName == null) Text(shop.shopLocationId, style = MaterialTheme.typography.bodySmall)
                                if (shop.notifyPriceDrop) Text(stringResource(Resources.String.PriceDropNotice))
                                if (shop.notifyRestock) Text(stringResource(Resources.String.RestockNotice))
                                TextButton(enabled = !vm.busy, onClick = { removing = shop }) {
                                    Text(stringResource(Resources.String.StopFollowing), color = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
            AccountSection.Reviews -> when (val result = vm.activity) {
                AppResult.Loading -> item { CircularProgressIndicator() }
                is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.ActLoadError)) { vm.load(section, vm.page) } }
                is AppResult.Success -> {
                    val reviews = result.data.filter { it.kind == "REVIEW" }
                    if (reviews.isEmpty()) item { StatusMessage(stringResource(Resources.String.NoReviewsHere)) }
                    items(reviews, key = { it.id }) { ActivityRow(it) }
                    if (vm.page > 0) item {
                        TextButton(onClick = { vm.load(section, vm.page - 1) }) { Text(stringResource(Resources.String.SearchPrevPage)) }
                    }
                    if (result.data.size == 20) item {
                        TextButton(onClick = { vm.load(section, vm.page + 1) }) { Text(stringResource(Resources.String.SearchNextPage)) }
                    }
                }
            }
            AccountSection.Quotes -> when (val result = vm.shops) {
                AppResult.Loading -> item { CircularProgressIndicator() }
                is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.ActLoadError)) { vm.load(section) } }
                is AppResult.Success -> {
                    val shop = vm.selected
                    if (shop == null) {
                        item { StatusMessage(stringResource(Resources.String.QuoteNoShop)) }
                        return@LazyColumn
                    }
                    val request = proposal
                    if (request != null) {
                        item {
                            Text(shop.name, style = MaterialTheme.typography.titleMedium)
                            QuoteEditor(request, vm) { proposal = null }
                        }
                        return@LazyColumn
                    }
                    items(result.data.filter { !it.clusterId.isNullOrBlank() }) {
                        OutlinedButton(onClick = { vm.choose(it) }, enabled = shop != it, modifier = Modifier.fillMaxWidth()) {
                            Text(it.name)
                        }
                    }
                    when (val requests = vm.inbox) {
                        AppResult.Loading -> item { CircularProgressIndicator() }
                        is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.ActLoadError)) { vm.choose(shop) } }
                        is AppResult.Success -> {
                            if (requests.data.isEmpty()) item { StatusMessage(stringResource(Resources.String.CapCommonEmpty)) }
                            items(requests.data, key = { it.id }) { entry ->
                                Card(Modifier.fillMaxWidth()) {
                                    Column(Modifier.padding(14.dp)) {
                                        RequestSummary(entry)
                                        if (entry.acceptsProposals() && entry.id != vm.submitted) {
                                            TextButton(onClick = { proposal = entry }) { Text(stringResource(Resources.String.QuoteSend)) }
                                        } else Text(stringResource(if (entry.id == vm.submitted) Resources.String.QuoteSent else Resources.String.QuoteExpired))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RequestSummary(entry: RfqRequest) {
    Text(entry.title, style = MaterialTheme.typography.titleMedium)
    entry.description?.let { Text(it) }
    Text(stringResource(Resources.String.RfqQuantity) + " " + entry.quantity.toString().toFaDigits())
    Text(stringResource(Resources.String.RfqValidUntil) + " " + entry.expiresAt, style = MaterialTheme.typography.bodySmall)
}

@Composable
internal fun QuoteEditor(entry: RfqRequest, vm: AccountHistoryViewModel, back: () -> Unit) {
    var amount by rememberSaveable(entry.id) { mutableStateOf("") }
    var shipping by rememberSaveable(entry.id) { mutableStateOf("0") }
    var hours by rememberSaveable(entry.id) { mutableStateOf("24") }
    var note by rememberSaveable(entry.id) { mutableStateOf("") }
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        RequestSummary(entry)
        if (vm.submitted == entry.id) {
            StatusMessage(stringResource(Resources.String.QuoteSent))
        } else {
            OutlinedTextField(amount, { amount = it }, Modifier.fillMaxWidth(), enabled = !vm.busy,
                label = { Text(stringResource(Resources.String.CheckoutUnitPrice) + " · " + stringResource(Resources.String.QuoteAmountRial)) }, singleLine = true)
            OutlinedTextField(shipping, { input -> if (input.all(Char::isDigit) && input.length <= 10) shipping = input },
                Modifier.fillMaxWidth(), enabled = !vm.busy, label = { Text(stringResource(Resources.String.ShippingLabel) + " · IRR") },
                singleLine = true)
            OutlinedTextField(hours, { hours = it }, Modifier.fillMaxWidth(), enabled = !vm.busy,
                label = { Text(stringResource(Resources.String.QuoteHours)) }, singleLine = true)
            OutlinedTextField(note, { if (it.length <= 1000) note = it }, Modifier.fillMaxWidth(), enabled = !vm.busy,
                label = { Text(stringResource(Resources.String.LegacyNoteOptional)) })
            ActionButton(
                onClick = { vm.submit(entry, amount, hours, note, shipping) },
                enabled = !vm.busy && amount.positiveNumber() != null && hours.positiveNumber()?.let { it in 1L..72L } == true && entry.acceptsProposals(),
                modifier = Modifier.fillMaxWidth()
            ) { Text(stringResource(Resources.String.QuoteSend)) }
        }
        TextButton(onClick = back, enabled = !vm.busy) { Text(stringResource(Resources.String.LegacyBack)) }
    }
}
