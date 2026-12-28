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
import com.kazemieh.domain.scorecard.PublicTrustCard
import org.jetbrains.compose.resources.stringResource

/** Transparent Seller Scorecard, trust badges (no raw documents) & guarantee claim CTA (Task 13H). */
@Composable
fun SellerTrustCardScreen(
    card: PublicTrustCard,
    onOpenGuaranteeClaim: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "summary") {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Resources.String.CapTrustTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
                        RastehBadge(card.tier, if (card.tier == "TOP_LOCAL") BadgeStyle.InStock else BadgeStyle.Rating)
                    }
                    val freshnessPct = (card.freshnessSlaRate * 100).toInt()
                    val oosPct = (card.oosCancelRate * 100).toInt()
                    Text(stringResource(Resources.String.CapTrustFreshnessFormat, RastehNumberFormatter.toLocalizedDigits(freshnessPct.toString())), fontSize = FontSize.REGULAR)
                    Text(stringResource(Resources.String.CapTrustResponseFormat, RastehNumberFormatter.toLocalizedDigits(card.responseMedianMinutes.toString())), fontSize = FontSize.REGULAR)
                    Text(stringResource(Resources.String.CapTrustOosFormat, RastehNumberFormatter.toLocalizedDigits(oosPct.toString())), fontSize = FontSize.REGULAR)
                    Text(stringResource(Resources.String.CapTrustComplaintsFormat, RastehNumberFormatter.toLocalizedDigits(card.openComplaintsCount.toString())), fontSize = FontSize.SMALL)
                }
            }
        }
        items(card.activeBadges, key = { it.badgeType }) { badge ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(badge.badgeType, fontWeight = FontWeight.SemiBold)
                    RastehBadge(stringResource(Resources.String.CapMeetupVerified), BadgeStyle.InStock)
                }
            }
        }
        item(key = "claim") {
            OutlinedButton(onClick = onOpenGuaranteeClaim, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                Text(stringResource(Resources.String.CapTrustGuaranteeCta), fontSize = FontSize.SMALL)
            }
        }
    }
}
