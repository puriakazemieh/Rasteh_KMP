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
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.insights.DemandRadarItem
import com.kazemieh.domain.insights.PriceCompetitivenessReport
import org.jetbrains.compose.resources.stringResource

/** Merchant demand radar (k-anonymity >= 5) & price competitiveness screen (Task 13U). */
@Composable
fun DemandRadarInsightsScreen(
    demandItems: List<DemandRadarItem>,
    priceReport: PriceCompetitivenessReport?,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapRadarTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        priceReport?.let { rep ->
            item(key = "benchmark") {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Resources.String.CapRadarPositionTitle), fontWeight = FontWeight.Bold)
                            RastehBadge(rep.position, if (rep.position == "BELOW_MEDIAN") BadgeStyle.InStock else BadgeStyle.Rating)
                        }
                        Text(stringResource(Resources.String.CapRadarMyPriceFormat, RastehPriceFormatter.format(rep.myPriceMinorUnits)), fontSize = FontSize.REGULAR)
                        Text(stringResource(Resources.String.CapRadarLocalMedianFormat, RastehPriceFormatter.format(rep.localMedianMinorUnits)), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
        items(demandItems, key = { it.normalizedQuery }) { item ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text(item.normalizedQuery, fontWeight = FontWeight.SemiBold)
                        Text(stringResource(Resources.String.CapRadarZeroResultsFormat, RastehNumberFormatter.toLocalizedDigits(item.zeroResultCount.toString())), fontSize = FontSize.SMALL)
                    }
                    RastehBadge(stringResource(Resources.String.CapRadarSearchesCountFormat, RastehNumberFormatter.toLocalizedDigits(item.searchCount.toString())), BadgeStyle.New)
                }
            }
        }
    }
}
