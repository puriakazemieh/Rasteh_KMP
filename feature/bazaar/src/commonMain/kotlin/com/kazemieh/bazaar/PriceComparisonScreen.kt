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
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.height
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.designsystem.SegmentedControl
import com.kazemieh.common.AppResult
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
    viewModel: PriceHistoryViewModel,
) {
    val state by viewModel.state.collectAsState()
    val comparison = when (val result = state.comparison) {
        AppResult.Loading -> { CircularProgressIndicator(); return }
        is AppResult.Error -> {
            StatusMessage(stringResource(Resources.String.SearchError)) {
                viewModel.load(state.offerId, state.productId.takeIf { it.isNotBlank() })
            }
            return
        }
        is AppResult.Success -> result.data
    }
    val history = (state.history as? AppResult.Success)?.data.orEmpty().filter { it.sampleCount > 0 }.sortedBy { it.date }
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(18.dp),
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
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Text(
                            text = stringResource(Resources.String.CapPriceCompBestFormat, RastehPriceFormatter.format(bestPrice)),
                            fontWeight = FontWeight.SemiBold,
                            fontSize = FontSize.REGULAR,
                        )
                        com.kazemieh.designsystem.ActionButton(
                            enabled = state.alert !is AppResult.Loading && state.alert !is AppResult.Success && bestPrice > 0,
                            onClick = { viewModel.enableAlert(bestPrice) },
                            modifier = Modifier.minTouchTarget(),
                        ) {
                            Text(stringResource(if (state.alert is AppResult.Success) Resources.String.CapCommonActionSaved else Resources.String.CapPriceCompAlertCta))
                        }
                    }
                }
            }
        }

        item {
            if (state.alert is AppResult.Error) Text(stringResource(Resources.String.UnknownError), color = MaterialTheme.colorScheme.error)
            SegmentedControl(
                options = listOf(7, 30, 90),
                selected = state.days,
                label = { stringResource(Resources.String.CapPriceCompHistoryFormat, it.toFaDigits()) },
                onSelect = viewModel::selectRange,
            )
        }
        if (state.history is AppResult.Loading) item { CircularProgressIndicator() }
        if (state.history is AppResult.Error) item {
            StatusMessage(stringResource(Resources.String.SearchError)) { viewModel.selectRange(state.days) }
        }
        if (state.history is AppResult.Success && history.isEmpty()) item { StatusMessage(stringResource(Resources.String.CapCommonEmpty)) }
        if (history.isNotEmpty()) {
            item(key = "history") {
                val minEver = history.minOf { it.minMinorUnits }
                val maxEver = history.maxOf { it.maxMinorUnits }
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        DailyPriceChart(history)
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
                Text(offer.shopName, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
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

@Composable
internal fun DailyPriceChart(points: List<DailyPriceHistoryPoint>) {
    if (points.isEmpty()) return
    val color = MaterialTheme.colorScheme.primary
    val low = points.minOf { it.minMinorUnits }
    val high = points.maxOf { it.minMinorUnits }
    val summary = points.joinToString("، ") { it.date + " " + RastehPriceFormatter.format(it.minMinorUnits) }
    Text(stringResource(Resources.String.PriceTrend), style = MaterialTheme.typography.titleMedium)
    Canvas(Modifier.fillMaxWidth().height(138.dp).padding(6.dp).semantics { contentDescription = summary }) {
        var previous: Offset? = null
        points.forEachIndexed { index, point ->
            val x = if (points.size == 1) size.width / 2 else size.width * index / points.lastIndex
            val y = if (high == low) size.height / 2 else size.height * (high - point.minMinorUnits).toFloat() / (high - low)
            val next = Offset(x, y)
            previous?.let { drawLine(color, it, next, 2.dp.toPx()) }
            drawCircle(color, 3.dp.toPx(), next)
            previous = next
        }
    }
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        Text(points.last().date.toFaDigits(), style = MaterialTheme.typography.bodySmall)
        Text(points.first().date.toFaDigits(), style = MaterialTheme.typography.bodySmall)
    }
}
