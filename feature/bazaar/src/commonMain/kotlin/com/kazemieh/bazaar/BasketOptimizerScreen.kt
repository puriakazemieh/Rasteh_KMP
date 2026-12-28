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
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.basket.BasketOptimizationResult
import com.kazemieh.domain.basket.CategorySpecDefinition
import org.jetbrains.compose.resources.stringResource

/** Parametric specs & exact-IRR multi-shop basket optimizer screen (Task 13K, inspired by Geizhals.de). */
@Composable
fun BasketOptimizerScreen(
    specs: List<CategorySpecDefinition>,
    result: BasketOptimizationResult?,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Text(stringResource(Resources.String.CapBasketTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        result?.bestSingleShop?.let { single ->
            item(key = "single") {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Resources.String.CapBasketSingleShop), fontWeight = FontWeight.Bold)
                            RastehBadge(stringResource(if (single.coveredAllItems) Resources.String.CapBasketComplete else Resources.String.CapBasketPartial), if (single.coveredAllItems) BadgeStyle.InStock else BadgeStyle.LastStock)
                        }
                        Text(RastehPriceFormatter.format(single.totalMinorUnits, single.currency), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        result?.bestTwoShopInCluster?.let { pair ->
            item(key = "pair") {
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Resources.String.CapBasketTwoShop), fontWeight = FontWeight.Bold)
                            RastehBadge(stringResource(if (pair.coveredAllItems) Resources.String.CapBasketCheaper else Resources.String.CapBasketPartial), BadgeStyle.Rating)
                        }
                        Text(RastehPriceFormatter.format(pair.totalMinorUnits, pair.currency), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
        if (specs.isNotEmpty()) {
            item(key = "specs-title") {
                Text(stringResource(Resources.String.CapBasketSpecsTitle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
            }
            items(specs, key = { it.specKey }) { spec ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(spec.labelFa, fontWeight = FontWeight.SemiBold)
                        RastehBadge(spec.dataType, BadgeStyle.New)
                    }
                }
            }
        }
    }
}
