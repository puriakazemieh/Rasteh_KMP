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
import com.kazemieh.designsystem.RastehPriceFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.surplus.SurplusLocalBag
import org.jetbrains.compose.resources.stringResource

/** Surplus bags & end-of-day local clearance screen (Task 13Q, inspired by Too Good To Go). */
@Composable
fun SurplusBagsScreen(
    bags: List<SurplusLocalBag>,
    onReserveBag: (SurplusLocalBag) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapSurplusTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(bags, key = { it.id }) { bag ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(bag.titleFa, fontWeight = FontWeight.Bold)
                        RastehBadge(bag.conditionType, BadgeStyle.InStock)
                    }
                    if (bag.conditionDisclosureFa.isNotBlank()) {
                        Text(stringResource(Resources.String.CapSurplusConditionFormat, bag.conditionDisclosureFa), fontSize = FontSize.SMALL)
                    }
                    Text(stringResource(Resources.String.CapSurplusRealValueFormat, RastehPriceFormatter.format(bag.originalValueMinorUnits)), fontSize = FontSize.SMALL)
                    Text(stringResource(Resources.String.CapSurplusBagPriceFormat, RastehPriceFormatter.format(bag.bagPriceMinorUnits)), fontWeight = FontWeight.SemiBold)
                    Text(stringResource(Resources.String.CapSurplusRemainingFormat, RastehNumberFormatter.toLocalizedDigits(bag.quantityRemaining.toString())), fontSize = FontSize.SMALL)
                    Button(onClick = { onReserveBag(bag) }, enabled = bag.quantityRemaining > 0, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                        Text(stringResource(Resources.String.CapSurplusReserveCta), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
    }
}
