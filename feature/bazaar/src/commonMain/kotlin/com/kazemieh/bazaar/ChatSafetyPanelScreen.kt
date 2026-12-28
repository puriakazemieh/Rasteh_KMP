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
import com.kazemieh.domain.safety.ChatSafetyScanResult
import com.kazemieh.domain.safety.SafeDealIntent
import org.jetbrains.compose.resources.stringResource

/** Chat anti-scam warning banner, block control & fail-closed partner safe deal card (Task 13F). */
@Composable
fun ChatSafetyPanelScreen(
    scanResult: ChatSafetyScanResult?,
    safeDeals: List<SafeDealIntent>,
    partnerEscrowEnabled: Boolean,
    onBlockUser: () -> Unit,
    onReportMessage: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapSafetyTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        if (scanResult?.flagged == true && scanResult.primaryWarningBannerFa != null) {
            item(key = "warning") {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RastehBadge(stringResource(Resources.String.CapSafetyWarningBadge), BadgeStyle.LastStock)
                        Text(scanResult.primaryWarningBannerFa!!, fontSize = FontSize.REGULAR, color = MaterialTheme.colorScheme.onErrorContainer)
                    }
                }
            }
        }
        item(key = "actions") {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = onBlockUser, modifier = Modifier.weight(1f).minTouchTarget()) {
                    Text(stringResource(Resources.String.CapSafetyBlockCta), fontSize = FontSize.SMALL)
                }
                OutlinedButton(onClick = onReportMessage, modifier = Modifier.weight(1f).minTouchTarget()) {
                    Text(stringResource(Resources.String.CapSafetyReportCta), fontSize = FontSize.SMALL)
                }
            }
        }
        if (partnerEscrowEnabled && safeDeals.isNotEmpty()) {
            items(safeDeals, key = { it.id }) { deal ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(stringResource(Resources.String.CapSafetyDealFormat, deal.id.toString()), fontWeight = FontWeight.Bold)
                            RastehBadge(deal.status, BadgeStyle.InStock)
                        }
                        Text(RastehPriceFormatter.format(deal.amountMinorUnits, deal.currency), fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
