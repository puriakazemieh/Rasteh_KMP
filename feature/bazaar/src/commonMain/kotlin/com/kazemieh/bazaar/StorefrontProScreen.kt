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
import com.kazemieh.domain.storefront.FeedSyncRunSummary
import com.kazemieh.domain.storefront.PublicStorefront
import org.jetbrains.compose.resources.stringResource

/** Storefront Pro view (story, portfolios, collections, QR path) & feed sync log (Task 13G). */
@Composable
fun StorefrontProScreen(
    storefront: PublicStorefront,
    syncRuns: List<FeedSyncRunSummary> = emptyList(),
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "story") {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(stringResource(Resources.String.CapStorefrontTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
                    if (storefront.tagline.isNotBlank()) Text(storefront.tagline, fontWeight = FontWeight.SemiBold)
                    if (storefront.storyMarkdown.isNotBlank()) Text(storefront.storyMarkdown, fontSize = FontSize.SMALL)
                    RastehBadge(stringResource(Resources.String.CapStorefrontQrFormat, storefront.qrPublicPath), BadgeStyle.New)
                }
            }
        }
        items(storefront.portfolios, key = { "pf-${it.id}" }) { pf ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(pf.title, fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                    if (pf.description.isNotBlank()) Text(pf.description, fontSize = FontSize.SMALL)
                }
            }
        }
        items(storefront.collections, key = { "col-${it.id}" }) { col ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Resources.String.CapStorefrontCollectionFormat, col.title), fontWeight = FontWeight.SemiBold)
                    RastehBadge(stringResource(Resources.String.CapStorefrontCollectionBadge), BadgeStyle.Rating)
                }
            }
        }
        if (syncRuns.isNotEmpty()) {
            item(key = "sync-header") {
                Text(stringResource(Resources.String.CapStorefrontSyncTitle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
            }
            items(syncRuns, key = { "run-${it.id}" }) { run ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            stringResource(
                                Resources.String.CapStorefrontSyncStatsFormat,
                                RastehNumberFormatter.toLocalizedDigits(run.succeededCount.toString()),
                                RastehNumberFormatter.toLocalizedDigits(run.failedCount.toString()),
                            ),
                            fontSize = FontSize.SMALL,
                        )
                        RastehBadge(run.status, if (run.failedCount == 0) BadgeStyle.InStock else BadgeStyle.LastStock)
                    }
                }
            }
        }
    }
}
