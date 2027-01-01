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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import com.kazemieh.designsystem.AppTheme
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
    var purchased by remember(productId) { mutableStateOf<CreditPlan?>(null) }
    var schedule by rememberSaveable(productId) { mutableStateOf(false) }
    var quantity by rememberSaveable(productId) { mutableIntStateOf(1) }
    var delivery by rememberSaveable(productId) { mutableStateOf("PICKUP") }
    var addressId by rememberSaveable(productId) { mutableStateOf<Long?>(null) }
    var method by rememberSaveable(productId) { mutableStateOf("WALLET") }
    val addressService = org.koin.compose.koinInject<com.kazemieh.domain.address.GetAddressesUseCase>()
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val current = purchased
    if (current != null) {
        Column(Modifier.verticalScroll(rememberScrollState()).padding(bottom = 20.dp)) {
            CreditPaymentControls(current, session) { purchased = it }
            PlanSummary(current, session.busy) { due ->
                session.execute({ session.api.pay(requireNotNull(current.orderId), PayDue(due.number, due.amount)) }) { purchased = it }
            }
        }
        return
    }

    Column(Modifier.fillMaxWidth()) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(S.RfqQuantity) + " " + quantity.toFaDigits(), Modifier.weight(1f))
            OutlinedButton({ quantity--; schedule = false }, enabled = quantity > 1 && !session.busy) { Text("−") }
            OutlinedButton({ quantity++; schedule = false }, enabled = quantity < 1000 && !session.busy) { Text("+") }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            FilterChip(delivery == "PICKUP", { delivery = "PICKUP"; schedule = false },
                label = { Text(stringResource(S.CheckoutPickup)) }, enabled = !session.busy)
            FilterChip(delivery == "COURIER", { delivery = "COURIER"; schedule = false },
                label = { Text(stringResource(S.CheckoutCourier)) }, enabled = !session.busy)
        }
        if (delivery == "COURIER") {
            ExchangeLoad(session, { addressService() }) { addresses ->
                if (addresses.isEmpty()) Text(stringResource(S.NoAddressesFound))
                var choosingAddress by remember { mutableStateOf(false) }
                val selected = addresses.firstOrNull { it.id == addressId }
                OutlinedButton({ choosingAddress = true }, enabled = !session.busy && addresses.isNotEmpty()) {
                    Text(selected?.let { "${it.city} · ${it.addressLine1}" } ?: stringResource(S.SelectAddress), maxLines = 2)
                }
                DropdownMenu(choosingAddress, { choosingAddress = false }) {
                    addresses.forEach { address ->
                        DropdownMenuItem(text = { Text("${address.city} · ${address.addressLine1}") }, onClick = {
                            addressId = address.id
                            schedule = false
                            choosingAddress = false
                        })
                    }
                }
            }
            if (addressId == null) return@Column
        }
        val destination = if (delivery == "COURIER") addressId else null
        key(quantity, delivery, destination) {
            ExchangeLoad(session, { session.api.quote(productId, quantity, delivery, destination) }) { quote ->
                val methods = buildSet {
                    add("WALLET")
                    if (quote.gatewayEnabled && quote.dues.isNotEmpty()) add("GATEWAY")
                    if (quote.fullPayment != null) add("GATEWAY_FULL")
                }
                val selectedMethod = method.takeIf { it in methods } ?: "WALLET"
                val full = selectedMethod == "GATEWAY_FULL"
                val dues = if (full) listOfNotNull(quote.fullPayment) else quote.dues
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(selectedMethod == "WALLET", { method = "WALLET" },
                        label = { Text(stringResource(S.CheckoutWallet)) }, enabled = !session.busy)
                    if ("GATEWAY" in methods) FilterChip(selectedMethod == "GATEWAY", { method = "GATEWAY" },
                        label = { Text(stringResource(S.PayWithZarinpal)) }, enabled = !session.busy)
                }
                if ("GATEWAY_FULL" in methods) FilterChip(full, { method = if (full) "WALLET" else "GATEWAY_FULL"; schedule = false },
                    label = { Text(stringResource(S.CheckoutFullPayment)) }, enabled = !session.busy)
                val attempt = rememberSaveable(productId, quote.total, dues.joinToString(), selectedMethod, destination) { exchangeKey() }
                CreditQuote(quote.copy(firstMethod = selectedMethod, dues = dues), schedule || full, session.busy, { schedule = it }) {
                    session.execute({
                        session.api.purchase(Purchase(attempt, productId, quote.total, dues,
                            quantity, delivery, destination, selectedMethod))
                    }) { result ->
                        purchased = result
                        result.paymentUrl?.let { runCatching { uri.openUri(it) } }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreditPaymentControls(plan: CreditPlan, session: ExchangeSession, update: (CreditPlan) -> Unit) {
    if (plan.status != "PENDING" || plan.firstMethod !in setOf("GATEWAY", "GATEWAY_FULL") || plan.dues.firstOrNull()?.paid != false) return
    val id = plan.orderId ?: return
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    Text(stringResource(S.CheckoutCreditPending))
    TextButton(onClick = {
        session.execute({ session.api.resumeCredit(id) }) { result ->
            update(result)
            result.paymentUrl?.let { runCatching { uri.openUri(it) } }
        }
    }, enabled = !session.busy) { Text(stringResource(S.CheckoutResume)) }
    plan.receiptId?.let { receipt ->
        TextButton(onClick = {
            com.kazemieh.common.PaymentEventBus.publish(com.kazemieh.common.PaymentResult("pending", receipt))
        }) { Text(stringResource(S.CheckoutReceiptAction)) }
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
        } else Text(stringResource(if (quote.firstMethod == "GATEWAY_FULL") S.CheckoutFullPayment else S.ExchangeSchedule),
            style = MaterialTheme.typography.titleLarge)
        Text(quote.title, style = MaterialTheme.typography.titleMedium)
        ExchangeMetric(S.RfqQuantity, quote.quantity.toFaDigits())
        ExchangeMetric(S.SubtotalLabel, money(quote.total - quote.shipping))
        ExchangeMetric(S.ShippingLabel, money(quote.shipping))
        ExchangeMetric(S.ExchangeTotal, money(quote.total), true)
        if (quote.dues.isEmpty()) {
            StatusMessage(stringResource(S.ExchangeUnavailable))
        } else {
            Text(stringResource(if (quote.firstMethod != "WALLET") S.PayWithZarinpal else S.ExchangeCreditInfo),
                color = MaterialTheme.colorScheme.onSurfaceVariant)
            ExchangeMetric(S.ExchangePayments, quote.dues.size.toFaDigits())
            ExchangeMetric(S.ExchangeFee, money(0))
            ExchangeMetric(S.ExchangeFirst, money(quote.dues.first().amount), true)
            if (schedule) DueRows(quote.dues)
            Button(onClick = { if (schedule) confirm = true else switch(true) },
                modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                Text(stringResource(if (schedule) S.ExchangeBuy else S.ExchangeSchedule))
            }
            if (schedule && quote.firstMethod != "GATEWAY_FULL") TextButton(onClick = { switch(false) }, enabled = !busy) { Text(stringResource(S.LegacyBack)) }
        }
    }
    if (confirm) ExchangeConfirm(
        stringResource(S.ExchangeBuy) + "\n" + quote.title + "\n" + money(quote.total) + "\n" + stringResource(S.ExchangeFirst) + " " + money(quote.dues.first().amount) + "\n" + stringResource(if (quote.firstMethod != "WALLET") S.PayWithZarinpal else S.ExchangeCreditInfo),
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
                CreditPaymentControls(plan, session) { plan = it }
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
                SettlementSummary(balance, session.busy, verifyOwnership = { id, code ->
                    session.execute({ session.api.verifyPayoutOwnership(balance.shopId, id, VerifyPayoutOwnership(code)) }) {
                        balance = it
                    }
                }) { iban, amount ->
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
internal fun SettlementSummary(
    balance: SellerBalance,
    busy: Boolean,
    verifyOwnership: ((Long, String) -> Unit)? = null,
    request: (String, Long) -> Unit,
) {
    var input by remember(balance) { mutableStateOf(minOf(balance.net, 9_999_999_999L).toFaDigits()) }
    val amount = payoutAmount(input, balance.net)
    var iban by remember(balance) { mutableStateOf("") }
    var confirm by remember(balance) { mutableStateOf(false) }
    val palette = AppTheme.colors.palette
    var verifying by remember(balance.shopId) { mutableStateOf<Long?>(null) }
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(13.dp)) {
        if (balance.name.isNotBlank()) Text(balance.name, style = MaterialTheme.typography.titleMedium)
        Surface(shape = RoundedCornerShape(20.dp), color = palette.action, contentColor = palette.onAction) {
            Column(Modifier.fillMaxWidth().padding(21.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(S.ExchangeNet), style = MaterialTheme.typography.titleSmall)
                Text(money(balance.net), style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.ExtraBold)
            }
        }
        Surface(shape = RoundedCornerShape(15.dp), color = MaterialTheme.colorScheme.surface) {
            Column(Modifier.fillMaxWidth().padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SettlementLine(S.ExchangeGross, balance.gross)
                SettlementLine(S.ExchangeFee, balance.fee)
                SettlementLine(S.ExchangeHeld, balance.pending)
            }
        }
        Text(stringResource(S.ExchangeSettlementInfo), style = MaterialTheme.typography.bodySmall)
        if (!balance.canWithdraw && balance.net > 0) Text(stringResource(S.ExchangeOffline))
        if (balance.net > 0 && balance.canWithdraw) {
            Text(stringResource(S.PayoutDestinationAccount), style = MaterialTheme.typography.titleMedium)
            OutlinedTextField(iban, { iban = normalizeIban(it) }, Modifier.fillMaxWidth(), singleLine = true,
                enabled = !busy, label = { Text(stringResource(S.Iban)) },
                isError = iban.isNotBlank() && !validPayoutIban(iban))
            if (iban.isNotBlank() && !validPayoutIban(iban)) {
                Text(stringResource(S.WalInvalidIban), color = MaterialTheme.colorScheme.error)
            }
            OutlinedTextField(input, { if (it.length <= 10 && it.all(Char::isDigit)) input = it }, Modifier.fillMaxWidth(),
                enabled = !busy, singleLine = true, label = { Text(stringResource(S.ExchangeAmount)) },
                isError = amount == null)
            if (amount == null) Text(stringResource(S.ExchangePayoutError), color = MaterialTheme.colorScheme.error)
            else SettlementLine(S.ExchangeRemainder, balance.net - amount)
            Text(stringResource(S.PayoutManualTimeline), style = MaterialTheme.typography.bodySmall)
            Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp),
                shape = RoundedCornerShape(15.dp),
                colors = ButtonDefaults.buttonColors(containerColor = palette.action, contentColor = palette.onAction),
                enabled = !busy && amount != null && validPayoutIban(iban)) {
                Text(stringResource(S.ExchangeWithdraw))
            }
        }
        if (balance.withdrawals.isNotEmpty()) Text(stringResource(S.ExchangeWithdrawals), style = MaterialTheme.typography.titleMedium)
        balance.withdrawals.forEach { item ->
            ExchangeCard {
                SettlementLine(exchangeLabel(item.status), item.amount)
                val masked = "\u2066•••• ${item.suffix.toFaDigits()}\u2069"
                Text(item.bankName?.let { "$it  ·  $masked" } ?: masked, style = MaterialTheme.typography.bodySmall)
                Text(stringResource(S.payoutOwnership(item.ownership)), style = MaterialTheme.typography.bodySmall)
                item.note?.let { Text(it) }
                if (item.canVerifyOwnership && item.ownership != "VERIFIED" && verifyOwnership != null) {
                    TextButton(onClick = { verifying = item.id }, enabled = !busy) {
                        Text(stringResource(S.PayoutSellerVerify))
                    }
                }
            }
        }
    }
    verifying?.let { id ->
        if (verifyOwnership != null) PayoutOwnershipDialog(
            onDismiss = { verifying = null },
            onConfirm = { nationalCode ->
                verifying = null
                verifyOwnership(id, nationalCode)
            },
        )
    }
    if (confirm && amount != null) ExchangeConfirm(balance.name + "\n" + iban + "\n" + money(amount) +
        "\n" + stringResource(S.ExchangeRemainder) + " " + money(balance.net - amount), busy, { confirm = false }) {
        confirm = false
        request(iban, amount)
    }
}

@Composable
private fun PayoutOwnershipDialog(onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var nationalCode by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(S.PayoutSellerVerify)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(stringResource(S.PayoutSellerVerificationHelp))
                OutlinedTextField(nationalCode, { input ->
                    if (input.length <= 10 && input.all(Char::isDigit)) {
                        nationalCode = input.map { it.digitToInt().digitToChar() }.joinToString("")
                    }
                }, Modifier.fillMaxWidth(), label = { Text(stringResource(S.PayoutNationalCode)) }, singleLine = true,
                    keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(
                        keyboardType = androidx.compose.ui.text.input.KeyboardType.NumberPassword),
                    visualTransformation = androidx.compose.ui.text.input.PasswordVisualTransformation(),
                )
            }
        },
        confirmButton = {
            Button({ onConfirm(nationalCode) }, enabled = nationalCode.length == 10 && nationalCode.toSet().size > 1) {
                Text(stringResource(S.Confirm))
            }
        },
        dismissButton = { TextButton(onDismiss) { Text(stringResource(S.Cancel)) } },
    )
}

@Composable
private fun SettlementLine(label: StringResource, amount: Long) {
    Row(Modifier.fillMaxWidth().heightIn(min = 34.dp), horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Text(stringResource(label), Modifier.weight(1f), style = MaterialTheme.typography.bodyMedium)
        Text(money(amount), Modifier.weight(1f), textAlign = TextAlign.End, style = MaterialTheme.typography.titleSmall)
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
