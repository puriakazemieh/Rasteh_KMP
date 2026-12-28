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
import com.kazemieh.domain.ecosystem.LocalFlashDeal
import com.kazemieh.domain.ecosystem.PartnerInstallation
import org.jetbrains.compose.resources.stringResource

/** Verified flash deals (anti-fake-discount) & "Kenar Rasteh" plugin consent list (Task 13J). */
@Composable
fun PromotionsAndPluginsScreen(
    flashDeals: List<LocalFlashDeal>,
    plugins: List<PartnerInstallation>,
    onRevokePlugin: (PartnerInstallation) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "deals-title") {
            Text(stringResource(Resources.String.CapPromoDealsTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(flashDeals, key = { "deal-${it.id}" }) { deal ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(stringResource(Resources.String.CapPromoOfferIdFormat, deal.offerId.toString()), fontWeight = FontWeight.Bold)
                        RastehBadge(stringResource(Resources.String.CapPromoRealDiscountFormat, RastehNumberFormatter.toLocalizedDigits(deal.discountPercent.toString())), BadgeStyle.InStock)
                    }
                    Text(stringResource(Resources.String.CapPromoPrevPriceFormat, RastehPriceFormatter.format(deal.referenceBasePriceMinorUnits)), fontSize = FontSize.SMALL)
                    Text(stringResource(Resources.String.CapPromoDealPriceFormat, RastehPriceFormatter.format(deal.dealPriceMinorUnits)), fontWeight = FontWeight.SemiBold)
                }
            }
        }
        if (plugins.isNotEmpty()) {
            item(key = "plugins-title") {
                Text(stringResource(Resources.String.CapPromoPluginsTitle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
            }
            items(plugins, key = { "plg-${it.id}" }) { plugin ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Column {
                            Text(stringResource(Resources.String.CapPromoPartnerIdFormat, plugin.partnerId.toString()), fontWeight = FontWeight.SemiBold)
                            Text(stringResource(Resources.String.CapPromoScopesFormat, plugin.grantedScopesJson), fontSize = FontSize.SMALL)
                        }
                        TextButton(onClick = { onRevokePlugin(plugin) }, modifier = Modifier.minTouchTarget()) {
                            Text(stringResource(Resources.String.CapPromoRevokeCta), fontSize = FontSize.SMALL)
                        }
                    }
                }
            }
        }
    }
}
