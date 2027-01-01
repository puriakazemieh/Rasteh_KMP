package com.kazemieh.bazaar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import com.kazemieh.designsystem.ActionButton
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.TextButton
import androidx.compose.runtime.*
import com.kazemieh.common.util.toFaDigits
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.RastehPriceFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.rfq.RfqQuote
import com.kazemieh.domain.rfq.RfqQuoteStatus
import com.kazemieh.domain.rfq.RfqWithQuotes
import org.jetbrains.compose.resources.stringResource
import kotlinx.coroutines.launch

/**
 * Multi-quote RFQ comparison screen (Task 13B, inspired by Sanjagh).
 * Displays competing merchant quotes sorted by exact Long IRR price and lets the consumer accept one atomically.
 */
@Composable
fun RfqComparisonScreen(
    data: RfqWithQuotes,
    onAcceptQuote: (String) -> Unit,
    onCheckout: ((RfqQuote) -> Unit)? = null,
) {
    var pending by remember(data) { mutableStateOf<RfqQuote?>(null) }
    pending?.let { quote ->
        AlertDialog(
            onDismissRequest = { pending = null },
            title = { Text(stringResource(Resources.String.RfqConfirm)) },
            text = {
                OrderQuoteReview(data, quote)
            },
            confirmButton = {
                TextButton(onClick = { pending = null; onAcceptQuote(quote.id) }) {
                    Text(stringResource(Resources.String.CapRfqAcceptQuote))
                }
            },
            dismissButton = { TextButton(onClick = { pending = null }) { Text(stringResource(Resources.String.Cancel)) } },
        )
    }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "rfq-header") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = data.rfq.title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.rastehHeading(),
                )
                data.rfq.description?.let {
                    Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                RastehBadge(
                    text = stringResource(Resources.String.CapRfqStatusFormat, data.rfq.status.name),
                    style = if (data.rfq.acceptedQuoteId != null) BadgeStyle.InStock else BadgeStyle.New,
                )
            }
        }

        if (data.quotes.isEmpty()) {
            item(key = "empty") {
                Text(
                    text = stringResource(Resources.String.CapRfqEmptyQuotes),
                    fontSize = FontSize.REGULAR,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else {
            items(data.quotes.sortedBy { it.priceMinorUnits + it.shippingMinorUnits }, key = { it.id }) { quote ->
                RfqQuoteCard(
                    quote = quote,
                    canAccept = data.canAcceptQuote(quote.id) ||
                        (onCheckout != null && data.rfq.acceptedQuoteId == quote.id),
                    onAccept = { if (onCheckout != null) onCheckout(quote) else pending = quote },
                )
            }
        }
    }
}

@Composable
private fun RfqQuoteCard(
    quote: RfqQuote,
    canAccept: Boolean,
    onAccept: () -> Unit,
) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = RastehPriceFormatter.checkoutIrr(quote.priceMinorUnits + quote.shippingMinorUnits),
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f),
                    fontSize = FontSize.REGULAR,
                )
                RastehBadge(
                    text = quote.status.name,
                    style = when (quote.status) {
                        RfqQuoteStatus.ACCEPTED -> BadgeStyle.InStock
                        RfqQuoteStatus.DECLINED, RfqQuoteStatus.EXPIRED -> BadgeStyle.LastStock
                        RfqQuoteStatus.SUBMITTED -> BadgeStyle.Rating
                    },
                )
            }
            quote.availabilityNote?.let {
                Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (canAccept) {
                ActionButton(
                    onClick = onAccept,
                    modifier = Modifier.fillMaxWidth().minTouchTarget(),
                ) {
                    Text(stringResource(Resources.String.CapRfqAcceptQuote), fontSize = FontSize.SMALL)
                }
            }
        }
    }
}


@Composable
internal fun OrderQuoteReview(data: RfqWithQuotes, quote: RfqQuote) {
    Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(data.rfq.title)
        Text(stringResource(Resources.String.RfqQuantity) + " " + data.rfq.quantity.toFaDigits())
        val count = data.rfq.quantity.coerceAtLeast(1)
        if (quote.priceMinorUnits % count == 0L) {
            ExchangeMetric(Resources.String.CheckoutUnitPrice, RastehPriceFormatter.checkoutIrr(quote.priceMinorUnits / count))
        }
        ExchangeMetric(Resources.String.SubtotalLabel, RastehPriceFormatter.checkoutIrr(quote.priceMinorUnits))
        ExchangeMetric(Resources.String.ShippingLabel, RastehPriceFormatter.checkoutIrr(quote.shippingMinorUnits))
        ExchangeMetric(Resources.String.CoPayable, RastehPriceFormatter.checkoutIrr(quote.priceMinorUnits + quote.shippingMinorUnits), true)
        quote.availabilityNote?.let { Text(it) }
        if (quote.validUntil.isNotBlank()) Text(stringResource(Resources.String.RfqValidUntil) + " " + numericRun(quote.validUntil.take(16).replace('T', ' ')))
    }
}

@Composable
internal fun WholesaleCheckoutDialog(
    data: RfqWithQuotes,
    selected: RfqQuote,
    dismiss: () -> Unit,
) {
    val checkout = org.koin.compose.koinInject<com.kazemieh.domain.order.CheckoutRepository>()
    val sessionScope = androidx.compose.runtime.rememberCoroutineScope()
    val uri = androidx.compose.ui.platform.LocalUriHandler.current
    val id = data.rfq.id
    var invoice by androidx.compose.runtime.saveable.rememberSaveable(id, selected.id) { mutableStateOf("") }
    var busy by remember { mutableStateOf(false) }
    var failure by remember { mutableStateOf(false) }
    var attempt by remember { mutableStateOf(0) }
    var link by remember { mutableStateOf<com.kazemieh.common.checkout.CheckoutPaymentLink?>(null) }
    val price by androidx.compose.runtime.produceState<com.kazemieh.common.AppResult<com.kazemieh.common.checkout.WholesaleCheckoutQuote>>(
        com.kazemieh.common.AppResult.Loading, id, selected.id, attempt,
    ) {
        value = com.kazemieh.common.AppResult.Loading
        value = checkout.wholesaleQuote(id, selected.id)
    }
    val quote = (price as? com.kazemieh.common.AppResult.Success)?.data
    AlertDialog(
        onDismissRequest = { if (!busy) dismiss() },
        title = { Text(stringResource(Resources.String.RfqConfirm)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(data.rfq.title)
                when {
                    quote != null -> {
                        ExchangeMetric(Resources.String.RfqQuantity, quote.quantity.toFaDigits())
                        ExchangeMetric(Resources.String.SubtotalLabel, RastehPriceFormatter.checkoutIrr(quote.subtotal))
                        ExchangeMetric(Resources.String.ShippingLabel, RastehPriceFormatter.checkoutIrr(quote.shipping))
                        ExchangeMetric(Resources.String.CoPayable, RastehPriceFormatter.checkoutIrr(quote.total), true)
                        Text(stringResource(Resources.String.RfqValidUntil) + " " + numericRun(quote.validUntil.take(16).replace('T', ' ')))
                        androidx.compose.material3.OutlinedTextField(invoice, { if (it.length <= 300) invoice = it },
                            enabled = !busy && link == null, label = { Text(stringResource(Resources.String.CheckoutInvoice)) })
                    }
                    price is com.kazemieh.common.AppResult.Error -> com.kazemieh.designsystem.StatusMessage(
                        stringResource(Resources.String.CheckoutQuoteError),
                    ) { attempt++ }
                    else -> androidx.compose.material3.CircularProgressIndicator()
                }
                if (failure) com.kazemieh.designsystem.StatusMessage(stringResource(Resources.String.PendingPaymentCheck))
                link?.let { reference ->
                    TextButton(onClick = {
                        com.kazemieh.common.PaymentEventBus.publish(com.kazemieh.common.PaymentResult("pending", reference.receiptId))
                        dismiss()
                    }) { Text(stringResource(Resources.String.CheckoutReceiptAction)) }
                }
            }
        },
        confirmButton = {
            TextButton(enabled = !busy && quote != null && (invoice.isBlank() || invoice.trim().length >= 3), onClick = {
                val exact = requireNotNull(quote)
                busy = true
                failure = false
                sessionScope.launch {
                    try {
                        val result = checkout.wholesalePay(id, selected.id,
                            com.kazemieh.common.checkout.ConfirmWholesaleQuote(exact, invoice.trim().ifBlank { null }))
                        if (result is com.kazemieh.common.AppResult.Success) {
                            link = result.data
                            val url = result.data.url
                            if (url != null) failure = runCatching { uri.openUri(url) }.isFailure
                            else com.kazemieh.common.PaymentEventBus.publish(com.kazemieh.common.PaymentResult("pending", result.data.receiptId))
                        } else {
                            failure = true
                            if (result is com.kazemieh.common.AppResult.Error && result.code == 409) attempt++
                        }
                    } finally {
                        busy = false
                    }
                }
            }) { Text(stringResource(Resources.String.SecurePayment)) }
        },
        dismissButton = { TextButton(onClick = dismiss, enabled = !busy) { Text(stringResource(Resources.String.Cancel)) } },
    )
}
