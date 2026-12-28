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
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.neighborhood.NeighborhoodBulletin
import com.kazemieh.domain.neighborhood.NeighborhoodFaveRank
import org.jetbrains.compose.resources.stringResource

/** Neighborhood circles, seasonal local faves & bulletins screen (Task 13P, inspired by Nebenan.de / Nextdoor). */
@Composable
fun NeighborhoodCircleScreen(
    circleName: String,
    leaderboard: List<NeighborhoodFaveRank>,
    bulletins: List<NeighborhoodBulletin>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapCircleTitleFormat, circleName), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(leaderboard, key = { "rank-${it.shopLocationId}" }) { item ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Resources.String.CapLoyaltyShopFormat, item.shopLocationId.toString()), fontWeight = FontWeight.Bold)
                    RastehBadge(stringResource(Resources.String.CapCircleVotesFormat, RastehNumberFormatter.toLocalizedDigits(item.voteCount.toString())), BadgeStyle.InStock)
                }
            }
        }
        items(bulletins, key = { "bul-${it.id}" }) { b ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(b.titleFa, fontWeight = FontWeight.SemiBold)
                    Text(b.bodyFa, fontSize = FontSize.SMALL)
                }
            }
        }
    }
}
