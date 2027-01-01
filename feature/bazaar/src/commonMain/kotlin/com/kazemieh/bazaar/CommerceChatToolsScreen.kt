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
import com.kazemieh.designsystem.RastehPriceFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.chattools.ChatOfferCard
import com.kazemieh.domain.chattools.MerchantQuickReply
import org.jetbrains.compose.resources.stringResource

/** Structured commerce chat quick replies & in-chat offer cards screen (Task 13T). */
@Composable
fun CommerceChatToolsScreen(
    quickReplies: List<MerchantQuickReply>,
    offerCards: List<ChatOfferCard>,
    onAcceptOfferCard: (ChatOfferCard) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapChatToolsTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(offerCards, key = { "card-${it.id}" }) { card ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(card.titleFa, fontWeight = FontWeight.Bold)
                        RastehBadge(card.status, if (card.status == "ACCEPTED") BadgeStyle.InStock else BadgeStyle.Rating)
                    }
                    Text(RastehPriceFormatter.format(card.quotedPriceMinorUnits), fontWeight = FontWeight.SemiBold)
                    if (card.status == "SENT") {
                        Button(onClick = { onAcceptOfferCard(card) }, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                            Text(stringResource(Resources.String.CapChatToolsAcceptCard), fontSize = FontSize.SMALL)
                        }
                    }
                }
            }
        }
        items(quickReplies, key = { "qr-${it.id}" }) { qr ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("/${qr.shortcutKey} — ${qr.titleFa}", fontWeight = FontWeight.SemiBold)
                    Text(qr.bodyFa, fontSize = FontSize.SMALL)
                }
            }
        }
    }
}
