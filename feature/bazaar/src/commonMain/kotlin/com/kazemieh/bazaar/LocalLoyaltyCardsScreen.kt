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
import com.kazemieh.domain.loyalty.ShopStampProgram
import com.kazemieh.domain.loyalty.UserStampCard
import org.jetbrains.compose.resources.stringResource

/** Non-monetary digital stamp cards & loyalty programs screen (Task 13S). */
@Composable
fun LocalLoyaltyCardsScreen(
    programs: List<ShopStampProgram>,
    myCards: List<UserStampCard>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapLoyaltyTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(myCards, key = { "card-${it.id}" }) { card ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Resources.String.CapLoyaltyShopFormat, card.shopLocationId.toString()), fontWeight = FontWeight.Bold)
                    RastehBadge(stringResource(Resources.String.CapLoyaltyStampsBadge, RastehNumberFormatter.toLocalizedDigits(card.stampsEarned.toString())), BadgeStyle.InStock)
                }
            }
        }
        items(programs, key = { "prog-${it.id}" }) { prog ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(prog.titleFa, fontWeight = FontWeight.SemiBold)
                    Text(prog.rewardDescriptionFa, fontSize = FontSize.SMALL)
                    Text(stringResource(Resources.String.CapLoyaltyRequiredFormat, RastehNumberFormatter.toLocalizedDigits(prog.requiredStamps.toString())), fontSize = FontSize.SMALL)
                }
            }
        }
    }
}
