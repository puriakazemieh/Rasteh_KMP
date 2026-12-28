package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.RastehNumberFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.waitlist.CheckInOffer
import com.kazemieh.domain.waitlist.WaitlistTicket
import org.jetbrains.compose.resources.stringResource

/** Live shop waitlist & QR check-in offers screen (Task 13N, inspired by Yelp). */
@Composable
fun ShopWaitlistAndCheckInScreen(
    tickets: List<WaitlistTicket>,
    offers: List<CheckInOffer>,
    onRedeemOffer: (CheckInOffer) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapWaitlistTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(tickets, key = { "t-${it.id}" }) { ticket ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(stringResource(Resources.String.CapWaitlistTicketFormat, RastehNumberFormatter.toLocalizedDigits(ticket.queueNumber.toString())), fontWeight = FontWeight.Bold)
                        Text(stringResource(Resources.String.CapWaitlistEtaFormat, RastehNumberFormatter.toLocalizedDigits(ticket.estimatedWaitMinutes.toString())), fontSize = FontSize.SMALL)
                    }
                    RastehBadge(ticket.status, BadgeStyle.Rating)
                }
            }
        }
        items(offers, key = { "o-${it.id}" }) { offer ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(offer.titleFa, fontWeight = FontWeight.Bold)
                    Text(offer.rewardDescriptionFa, fontSize = FontSize.SMALL)
                    Button(onClick = { onRedeemOffer(offer) }, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                        Text(stringResource(Resources.String.CapWaitlistRedeemCta), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
    }
}
