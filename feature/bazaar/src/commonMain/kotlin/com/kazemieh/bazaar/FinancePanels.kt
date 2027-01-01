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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items

// Keep ISO dates and counts in logical order inside RTL labels.
internal fun numericRun(value: String) = "\u2066" + value.toFaDigits() + "\u2069"

@OptIn(kotlin.uuid.ExperimentalUuidApi::class)
internal fun exchangeKey() = kotlin.uuid.Uuid.random().toString()

@Composable
internal fun CreditPanel(session: ExchangeSession, productId: Long) {
    var purchased by remember { mutableStateOf<CreditPlan?>(null) }
    val key = rememberSaveable(productId) { exchangeKey() }
    val record = purchased
    if (record != null) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            PlanSummary(record, session.busy) { due ->
                session.execute({ session.api.pay(requireNotNull(record.orderId), PayDue(due.number, due.amount)) }) {
                    purchased = it
                }
            }
        }
    } else ExchangeLoad(session, { session.api.quote(productId) }) { quote ->
        var schedule by rememberSaveable { mutableStateOf(false) }
        CreditQuote(quote, schedule, session.busy, { schedule = it }) {
            session.execute({ session.api.purchase(Purchase(key, productId, quote.total, quote.dues)) }) {
                purchased = it
            }
        }
    }
}

@Composable
internal fun CreditQuote(quote: CreditPlan, schedule: Boolean, busy: Boolean, switch: (Boolean) -> Unit, buy: () -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (!schedule) {
            ExchangeCard {
                Text(stringResource(S.ExchangeAvailable))
                Text(money(quote.available), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                ExchangeMetric(S.ExchangeLimit, money(quote.ceiling))
            }
        } else Text(stringResource(S.ExchangeSchedule), style = MaterialTheme.typography.titleLarge)
        Text(quote.title, style = MaterialTheme.typography.titleMedium)
        ExchangeMetric(S.ExchangeTotal, money(quote.total), true)
        if (quote.dues.isEmpty()) {
            StatusMessage(stringResource(S.ExchangeUnavailable))
        } else {
            Text(stringResource(S.ExchangeCreditInfo), color = MaterialTheme.colorScheme.onSurfaceVariant)
            ExchangeMetric(S.ExchangePayments, quote.dues.size.toFaDigits())
            ExchangeMetric(S.ExchangeFee, money(0))
            ExchangeMetric(S.ExchangeFirst, money(quote.dues.first().amount), true)
            if (schedule) DueRows(quote.dues)
            Button(onClick = { if (schedule) confirm = true else switch(true) },
                modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                Text(stringResource(if (schedule) S.ExchangeBuy else S.ExchangeSchedule))
            }
            if (schedule) TextButton(onClick = { switch(false) }, enabled = !busy) { Text(stringResource(S.LegacyBack)) }
        }
    }
    if (confirm) ExchangeConfirm(
        stringResource(S.ExchangeBuy) + "\n" + quote.title + "\n" + money(quote.total) + "\n" + stringResource(S.ExchangeFirst) + " " + money(quote.dues.first().amount) + "\n" + stringResource(S.ExchangeCreditInfo),
        busy, { confirm = false },
    ) { confirm = false; buy() }
}

@Composable
private fun DueRows(dues: List<Due>) {
    dues.forEach { due ->
        HorizontalDivider()
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(stringResource(S.ExchangeDue) + " " + due.number.toFaDigits(), style = MaterialTheme.typography.titleSmall)
                Text(stringResource(S.ExchangeUntil) + " " + numericRun(due.date), style = MaterialTheme.typography.bodySmall)
            }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                Text(money(due.amount), color = MaterialTheme.colorScheme.primary)
                if (due.paid) Text(stringResource(S.ExchangePaid), style = MaterialTheme.typography.labelLarge)
            }
        }
    }
}

@Composable
internal fun PlansPanel(session: ExchangeSession) {
    ExchangeLoad(session, { session.api.plans() }) { plans ->
        if (plans.isEmpty()) StatusMessage(stringResource(S.CapCommonEmpty))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(plans, key = { requireNotNull(it.orderId) }) { initial ->
                var plan by remember(initial) { mutableStateOf(initial) }
                PlanSummary(plan, session.busy) { due ->
                    session.execute({ session.api.pay(requireNotNull(plan.orderId), PayDue(due.number, due.amount)) }) { plan = it }
                }
            }
        }
    }
}

@Composable
internal fun PlanSummary(plan: CreditPlan, busy: Boolean, pay: (Due) -> Unit) {
    var confirm by remember { mutableStateOf(false) }
    val next = plan.dues.firstOrNull { !it.paid }
    ExchangeCard {
        Text(stringResource(S.ExchangeOrder) + " " + plan.orderId?.toFaDigits().orEmpty(),
            style = MaterialTheme.typography.titleMedium)
        Text(plan.title)
        if (plan.status == "CANCELLED") Text(stringResource(S.ExchangeCancelled)) else {
            ExchangeMetric(S.ExchangeDebt, money(plan.dues.filterNot { it.paid }.sumOf { it.amount }), true)
            ExchangeMetric(S.ExchangePaid, numericRun("${plan.dues.count { it.paid }} / ${plan.dues.size}"))
            if (next != null) ExchangeMetric(S.ExchangeNextDue, numericRun(next.date))
            LinearProgressIndicator(
                progress = { plan.dues.count { it.paid }.toFloat() / plan.dues.size.coerceAtLeast(1) },
                modifier = Modifier.fillMaxWidth(),
            )
            DueRows(plan.dues)
            if (next != null && plan.status == "COMPLETED") {
                Button(onClick = { confirm = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(S.ExchangePay))
                }
            } else if (next != null) Text(stringResource(S.ExchangeWaiting))
        }
    }
    if (confirm && next != null) ExchangeConfirm(
        stringResource(S.ExchangePay) + "\n" + plan.title + "\n" + money(next.amount) + "\n" + stringResource(S.Wallet),
        busy, { confirm = false },
    ) { confirm = false; pay(next) }
}

internal fun normalizeIban(raw: String) = raw.filterNot { it.isWhitespace() || it == '-' }.uppercase()
    .map { if (it.isDigit()) it.digitToInt().digitToChar() else it }.joinToString("")

internal fun validPayoutIban(value: String): Boolean {
    if (!value.matches(Regex("IR[0-9]{24}"))) return false
    return (value.drop(4) + "1827" + value.substring(2, 4)).fold(0) { r, digit ->
        (r * 10 + digit.digitToInt()) % 97
    } == 1
}

@Composable
internal fun SettlementPanel(session: ExchangeSession) {
    ExchangeLoad(session, { session.api.balances() }) { balances ->
        if (balances.isEmpty()) StatusMessage(stringResource(S.MyShopsEmpty))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(balances, key = { it.shopId }) { initial ->
                var balance by remember(initial) { mutableStateOf(initial) }
                SettlementSummary(balance, session.busy) { iban, amount ->
                    val request = Payout(iban, balance.net, balance.orders, amount)
                    session.execute({ session.api.payout(balance.shopId, request) }) { balance = it }
                }
            }
        }
    }
}

internal fun payoutAmount(text: String, net: Long) = wholeAmount(text)?.toLong()?.takeIf {
    it in 1..minOf(net, 9_999_999_999L)
}

@Composable
internal fun SettlementSummary(balance: SellerBalance, busy: Boolean, request: (String, Long) -> Unit) {
    var input by remember(balance) { mutableStateOf(minOf(balance.net, 9_999_999_999L).toFaDigits()) }
    val amount = payoutAmount(input, balance.net)
    var iban by remember(balance) { mutableStateOf("") }
    var confirm by remember(balance) { mutableStateOf(false) }
    ExchangeCard {
        Text(balance.name, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(S.ExchangeNet))
        Text(money(balance.net), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
        HorizontalDivider()
        ExchangeMetric(S.ExchangeGross, money(balance.gross))
        ExchangeMetric(S.ExchangeFee, money(balance.fee))
        ExchangeMetric(S.ExchangeHeld, money(balance.pending))
        Text(stringResource(S.ExchangeSettlementInfo), style = MaterialTheme.typography.bodySmall)
        if (!balance.canWithdraw && balance.net > 0) Text(stringResource(S.ExchangeOffline))
        if (balance.net > 0 && balance.canWithdraw) {
            OutlinedTextField(input, { if (it.all(Char::isDigit)) input = it }, Modifier.fillMaxWidth(),
                enabled = !busy, singleLine = true, label = { Text(stringResource(S.ExchangeAmount)) },
                isError = amount == null)
            if (amount == null) Text(stringResource(S.ExchangePayoutError), color = MaterialTheme.colorScheme.error)
            else ExchangeMetric(S.ExchangeRemainder, money(balance.net - amount))
            OutlinedTextField(iban, { iban = normalizeIban(it) }, Modifier.fillMaxWidth(), singleLine = true, enabled = !busy,
                label = { Text(stringResource(S.Iban)) }, isError = iban.isNotBlank() && !validPayoutIban(iban))
            if (iban.isNotBlank() && !validPayoutIban(iban)) Text(stringResource(S.WalInvalidIban), color = MaterialTheme.colorScheme.error)
            Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth(), enabled = !busy && amount != null && validPayoutIban(iban)) {
                Text(stringResource(S.ExchangeWithdraw))
            }
        }
        if (balance.withdrawals.isNotEmpty()) Text(stringResource(S.ExchangeWithdrawals), style = MaterialTheme.typography.titleMedium)
        balance.withdrawals.forEach { item ->
            HorizontalDivider()
            ExchangeMetric(exchangeLabel(item.status), money(item.amount))
            Text("•••• " + item.suffix.toFaDigits(), style = MaterialTheme.typography.bodySmall)
            item.note?.let { Text(it) }
        }
    }
    if (confirm && amount != null) ExchangeConfirm(balance.name + "\n" + iban + "\n" + money(amount) +
        "\n" + stringResource(S.ExchangeRemainder) + " " + money(balance.net - amount), busy, { confirm = false }) {
        confirm = false
        request(iban, amount)
    }
}

@Composable
internal fun GrantPanel(session: ExchangeSession) {
    var customer by remember { mutableStateOf("") }
    var limit by remember { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    var saved by remember { mutableStateOf(false) }
    val id = customer.positiveNumber()
    val value = wholeAmount(limit, allowZero = true)?.toLong()
    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(S.ExchangeLimitHint))
        OutlinedTextField(customer, { if (it.all(Char::isDigit)) customer = it; saved = false }, Modifier.fillMaxWidth(),
            enabled = !session.busy, label = { Text(stringResource(S.ExchangeUser)) })
        OutlinedTextField(limit, { if (it.all(Char::isDigit)) limit = it; saved = false }, Modifier.fillMaxWidth(),
            enabled = !session.busy, label = { Text(stringResource(S.ExchangeLimit)) })
        if (saved) Text(stringResource(S.ExchangeSaved))
        Button(onClick = { confirm = true }, enabled = !session.busy && id != null && value != null) {
            Text(stringResource(S.Confirm))
        }
    }
    if (confirm && id != null && value != null) ExchangeConfirm(
        stringResource(S.ExchangeUser) + " " + id.toFaDigits() + "\n" + money(value),
        session.busy, { confirm = false },
    ) {
        confirm = false
        session.execute({ session.api.grant(id, CreditLimit(value)) }) {
            saved = it.amount == value
            customer = ""
            limit = ""
        }
    }
}
