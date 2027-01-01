package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import com.kazemieh.designsystem.ActionButton
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Switch
import androidx.compose.material3.TextButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.text.AnnotatedString
import com.kazemieh.domain.services.GiftCard
import androidx.compose.runtime.Composable
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** کارت‌های هدیه (giftcard): ساخت، دریافت با کد، فهرست. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GiftCardsScreen(
    navigateBack: () -> Unit,
    viewModel: GiftCardsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    var amount by rememberSaveable { mutableStateOf("") }
    var recipient by rememberSaveable { mutableStateOf("") }
    var phone by rememberSaveable { mutableStateOf("") }
    var note by rememberSaveable { mutableStateOf("") }
    var sms by rememberSaveable { mutableStateOf(true) }
    var issue by rememberSaveable { mutableStateOf(false) }
    val canEdit = !state.busy && state.pending == null
    val snackbar = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    LaunchedEffect(state.latest) { if (state.latest != null) listState.animateScrollToItem(0) }
    var code by remember { mutableStateOf("") }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.GcTitle), style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            state = listState,
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.latest?.let { card -> item { GiftReceipt(card) } }
            item {
                Text(stringResource(Resources.String.GcIssueTitle), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            item {
                val value = wholeAmount(amount)?.toLong()?.takeIf { it in 1..10_000_000 }
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(listOf(250_000L, 500_000L, 1_000_000L)) { option ->
                            FilterChip(value == option, { amount = option.toString() }, { Text(money(option)) }, enabled = canEdit)
                        }
                    }
                    TextField(amount, { if (it.all(Char::isDigit) && it.length <= 8) amount = it },
                        Modifier.fillMaxWidth(), singleLine = true, enabled = canEdit,
                        label = { Text(stringResource(Resources.String.MarketIssueAmount)) })
                    TextField(recipient, { recipient = it.take(80) }, Modifier.fillMaxWidth(),
                        singleLine = true, enabled = canEdit, label = { Text(stringResource(Resources.String.GiftRecipientName)) })
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Resources.String.GiftSendSms))
                        Switch(sms, { sms = it }, enabled = canEdit)
                    }
                    if (sms) {
                        TextField(phone, { phone = it.take(22) }, Modifier.fillMaxWidth(),
                            singleLine = true, enabled = canEdit, label = { Text(stringResource(Resources.String.GiftRecipientPhone)) })
                        TextField(note, { note = it.take(300) }, Modifier.fillMaxWidth(), maxLines = 3,
                            enabled = canEdit, label = { Text(stringResource(Resources.String.GiftNote)) })
                    }
                    ActionButton(onClick = { issue = true }, enabled = value != null && canEdit && (!sms || phone.isNotBlank()),
                        modifier = Modifier.fillMaxWidth()) { Text(stringResource(Resources.String.GcIssueTitle)) }
                    state.pending?.let {
                        OutlinedButton(onClick = viewModel::retryPurchase, enabled = !state.busy,
                            modifier = Modifier.fillMaxWidth()) { Text(stringResource(Resources.String.GiftRetryPurchase)) }
                    }
                    if (state.busy) CircularProgressIndicator()
                }
                if (issue && value != null) ExchangeConfirm(stringResource(Resources.String.GiftWalletCharge, money(value)),
                    state.busy, { issue = false }) {
                    issue = false
                    viewModel.issue(value, recipient, phone.takeIf { sms }.orEmpty(), note.takeIf { sms }.orEmpty(), sms)
                }
            }
            item {
                Text(stringResource(Resources.String.GcRedeemTitle), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextField(value = code, onValueChange = { code = it }, modifier = Modifier.fillMaxWidth(), placeholder = { Text(stringResource(Resources.String.GcCodePlaceholder)) }, singleLine = true)
                    ActionButton(onClick = { viewModel.redeem(code) }, enabled = !state.busy && code.isNotBlank(), modifier = Modifier.fillMaxWidth()) { Text(stringResource(Resources.String.GcRedeemCta)) }
                }
            }
            item {
                Spacer(Modifier.height(4.dp))
                Text(stringResource(Resources.String.GcMineTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            }
            when (val c = state.cards) {
                is AppResult.Loading -> item { Box(Modifier.fillMaxWidth().height(60.dp), Alignment.Center) { CircularProgressIndicator() } }
                is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.EscrowLoadError)) { viewModel.load() } }
                is AppResult.Success -> {
                    if (c.data.isEmpty()) item { Text(stringResource(Resources.String.GcEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL) }
                    else items(c.data.filterNot { it.id == state.latest?.id }, key = { it.id }) { card ->
                        GiftReceipt(card)
                    }
                }
            }
        }
    }
}


@Composable
internal fun GiftReceipt(card: GiftCard) {
    val clipboard = LocalClipboardManager.current
    Column(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
        .background(MaterialTheme.colorScheme.secondaryContainer).padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(stringResource(Resources.String.GcCodeFormat, "\u2066${card.code}\u2069"),
            style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSecondaryContainer)
        if (card.redeemed) Text(stringResource(Resources.String.GiftRedeemed))
        Text(stringResource(Resources.String.GcBalanceFormat, card.balance.toLong().toFaPrice()))
        card.chargedAmount?.let { Text(stringResource(Resources.String.GiftWalletCharge, money(it))) }
        card.debitId?.let { Text(stringResource(Resources.String.GiftPurchaseReference, it.toFaDigits())) }
        card.walletCreditedAmount?.let { Text(stringResource(Resources.String.GiftWalletCredit, money(it))) }
        if (card.debitId != null) {
            Text(stringResource(when (card.smsStatus) {
                "SENT" -> Resources.String.GiftSmsAccepted
                "PENDING" -> Resources.String.GiftSmsPending
                "ATTEMPTING", "UNCONFIRMED" -> Resources.String.GiftSmsUnconfirmed
                else -> Resources.String.GiftSmsSkipped
            }))
        }
        if (!card.redeemed) TextButton(onClick = { clipboard.setText(AnnotatedString(card.code)) }) {
            Text(stringResource(Resources.String.Copy))
        }
    }
}
