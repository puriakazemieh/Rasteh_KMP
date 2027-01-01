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

/**
 * Multi-quote RFQ comparison screen (Task 13B, inspired by Sanjagh).
 * Displays competing merchant quotes sorted by exact Long IRR price and lets the consumer accept one atomically.
 */
@Composable
fun RfqComparisonScreen(
    data: RfqWithQuotes,
    onAcceptQuote: (String) -> Unit,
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
            items(data.quotes.sortedBy { it.priceMinorUnits }, key = { it.id }) { quote ->
                RfqQuoteCard(
                    quote = quote,
                    canAccept = data.canAcceptQuote(quote.id),
                    onAccept = { pending = quote },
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
                    text = RastehPriceFormatter.format(quote.priceMinorUnits, quote.currency),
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
        Text(RastehPriceFormatter.format(quote.priceMinorUnits, quote.currency), color = MaterialTheme.colorScheme.primary)
        quote.availabilityNote?.let { Text(it) }
        if (quote.validUntil.isNotBlank()) Text(stringResource(Resources.String.RfqValidUntil) + " " + numericRun(quote.validUntil.take(16).replace('T', ' ')))
    }
}
