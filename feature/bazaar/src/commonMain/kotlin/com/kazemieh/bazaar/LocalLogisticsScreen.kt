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
import com.kazemieh.domain.logistics.DeliveryQuote
import com.kazemieh.domain.logistics.ShipmentSummary
import org.jetbrains.compose.resources.stringResource

/** Local same-day logistics, pickup-first quote & shipment tracking screen (Task 13I). */
@Composable
fun LocalLogisticsScreen(
    quotes: List<DeliveryQuote>,
    shipments: List<ShipmentSummary>,
    onSelectMode: (DeliveryQuote) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapLogisticsTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(quotes, key = { it.mode }) { quote ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(if (quote.mode == "SHOP_PICKUP") stringResource(Resources.String.CapLogisticsPickup) else quote.mode, fontWeight = FontWeight.Bold)
                        Text(
                            if (quote.deliveryFeeMinorUnits == 0L) stringResource(Resources.String.CapLogisticsFree) else RastehPriceFormatter.format(quote.deliveryFeeMinorUnits, quote.currency),
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                    Button(onClick = { onSelectMode(quote) }, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                        Text(stringResource(Resources.String.CapLogisticsSelectCta), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
        items(shipments, key = { "ship-${it.id}" }) { ship ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Resources.String.CapLogisticsShipmentFormat, ship.id.toString()), fontWeight = FontWeight.SemiBold)
                    RastehBadge(ship.status, if (ship.status == "DELIVERED") BadgeStyle.InStock else BadgeStyle.Rating)
                }
            }
        }
    }
}
