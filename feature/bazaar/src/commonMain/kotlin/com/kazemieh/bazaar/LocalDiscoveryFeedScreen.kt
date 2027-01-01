package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import com.kazemieh.common.util.toFaDigits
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
import com.kazemieh.domain.discovery.LocalFeedItem
import com.kazemieh.domain.discovery.SavedSearch
import org.jetbrains.compose.resources.stringResource

/** Saved searches & local discovery feed screen (Task 13E, inspired by Divar & Ring). */
@Composable
fun LocalDiscoveryFeedScreen(
    savedSearches: List<SavedSearch> = emptyList(),
    feedItems: List<LocalFeedItem>,
    onDeleteSavedSearch: ((String) -> Unit)? = null,
    onOpenOffer: (LocalFeedItem) -> Unit,
    controls: (@Composable () -> Unit)? = null,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        if (savedSearches.isNotEmpty()) item(key = "saved-title") {
            Text(stringResource(Resources.String.CapDiscoverySavedTitle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(savedSearches, key = { "saved-${it.id}" }) { saved ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(saved.queryRaw, fontWeight = FontWeight.SemiBold, fontSize = FontSize.REGULAR)
                        saved.maxPriceMinorUnits?.let {
                            Text(stringResource(Resources.String.CapDiscoveryMaxPriceFormat, RastehPriceFormatter.format(it)), fontSize = FontSize.SMALL)
                        }
                    }
                    if (onDeleteSavedSearch != null) TextButton(onClick = { onDeleteSavedSearch(saved.id) }, modifier = Modifier.minTouchTarget()) {
                        Text(stringResource(Resources.String.CapDiscoveryDelete), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
        item(key = "feed-title") {
            Text(stringResource(Resources.String.CapDiscoveryFeedTitle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        if (controls != null) item(key = "feed-controls") { Column(verticalArrangement = Arrangement.spacedBy(6.dp)) { controls() } }
        items(feedItems, key = { "feed-${it.offerId}" }) { item ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp), onClick = { onOpenOffer(item) }) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(item.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                        RastehBadge(item.saleMode, BadgeStyle.Rating)
                    }
                    Text(item.shopName, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    item.distanceMeters?.let { Text(stringResource(Resources.String.MarketDistanceMeters, it.toFaDigits()),
                        style = MaterialTheme.typography.bodySmall) }
                    item.priceMinorUnits?.let { Text(RastehPriceFormatter.format(it, item.currency), fontWeight = FontWeight.SemiBold) }
                }
            }
        }
    }
}
