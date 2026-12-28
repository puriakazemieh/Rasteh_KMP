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
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.kazemieh.domain.pricing.ComparedOffer
import com.kazemieh.domain.pricing.DailyPriceHistoryPoint
import com.kazemieh.domain.pricing.ProductComparison
import org.jetbrains.compose.resources.stringResource

/**
 * Multi-shop offer comparison & exact-IRR price history view (Task 13A).
 * Highlights best fresh non-outlier offer and labels stale/outlier offers honestly.
 */
@Composable
fun PriceComparisonScreen(
    comparison: ProductComparison,
    history: List<DailyPriceHistoryPoint>,
    onEnablePriceAlert: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = stringResource(Resources.String.CapPriceCompTitle),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.rastehHeading(),
                )
                comparison.bestFreshPriceMinorUnits?.let { bestPrice ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = stringResource(Resources.String.CapPriceCompBestFormat, RastehPriceFormatter.format(bestPrice)),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = FontSize.REGULAR,
                        )
                        Button(
                            onClick = { onEnablePriceAlert(bestPrice) },
                            modifier = Modifier.minTouchTarget(),
                        ) {
                            Text(stringResource(Resources.String.CapPriceCompAlertCta), fontSize = FontSize.SMALL)
                        }
                    }
                }
            }
        }

        if (history.isNotEmpty()) {
            item(key = "history") {
                val minEver = history.minOf { it.minMinorUnits }
                val maxEver = history.maxOf { it.maxMinorUnits }
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(stringResource(Resources.String.CapPriceCompHistoryFormat, history.size.toString()), fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                        Text(stringResource(Resources.String.CapPriceCompMinFormat, RastehPriceFormatter.format(minEver)), fontSize = FontSize.SMALL)
                        Text(stringResource(Resources.String.CapPriceCompMaxFormat, RastehPriceFormatter.format(maxEver)), fontSize = FontSize.SMALL)
                    }
                }
            }
        }

        items(comparison.offers, key = { it.offerId }) { offer ->
            ComparedOfferCard(offer)
        }
    }
}

@Composable
private fun ComparedOfferCard(offer: ComparedOffer) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Text(offer.shopName, fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                when {
                    offer.bestAvailable -> RastehBadge(stringResource(Resources.String.CapPriceCompBestBadge), BadgeStyle.InStock)
                    offer.outlierPrice -> RastehBadge(stringResource(Resources.String.CapPriceCompOutlierBadge), BadgeStyle.LastStock)
                    offer.stale -> RastehBadge(stringResource(Resources.String.CapPriceCompStaleBadge), BadgeStyle.LastStock)
                    else -> RastehBadge(offer.saleMode, BadgeStyle.Rating)
                }
            }
            offer.priceMinorUnits?.let { price ->
                Text(RastehPriceFormatter.format(price, offer.currency), fontWeight = FontWeight.SemiBold, fontSize = FontSize.REGULAR)
            }
        }
    }
}
