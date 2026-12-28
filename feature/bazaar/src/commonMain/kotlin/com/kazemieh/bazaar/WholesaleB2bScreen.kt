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
import com.kazemieh.domain.wholesale.ProformaInvoice
import com.kazemieh.domain.wholesale.WholesalePriceTier
import org.jetbrains.compose.resources.stringResource

/** B2B wholesale MOQ tiers & formal proforma invoices screen (Task 13R, inspired by Faire). */
@Composable
fun WholesaleB2bScreen(
    tiers: List<WholesalePriceTier>,
    proformas: List<ProformaInvoice>,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "tiers-title") {
            Text(stringResource(Resources.String.CapWholesaleTiersTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(tiers, key = { "tier-${it.id}-${it.minQuantity}" }) { tier ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Resources.String.CapWholesaleMinQtyFormat, RastehNumberFormatter.toLocalizedDigits(tier.minQuantity.toString())), fontWeight = FontWeight.SemiBold)
                    Text(RastehPriceFormatter.format(tier.unitPriceMinorUnits), fontWeight = FontWeight.Bold)
                }
            }
        }
        if (proformas.isNotEmpty()) {
            item(key = "pf-title") {
                Text(stringResource(Resources.String.CapWholesaleProformasTitle), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
            }
            items(proformas, key = { "pf-${it.id}" }) { pf ->
                Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(pf.invoiceNumber, fontWeight = FontWeight.Bold)
                            RastehBadge(pf.status, if (pf.status == "ACCEPTED") BadgeStyle.InStock else BadgeStyle.Rating)
                        }
                        Text(stringResource(Resources.String.CapWholesaleTotalFormat, RastehPriceFormatter.format(pf.totalMinorUnits)), fontWeight = FontWeight.SemiBold)
                        Text(stringResource(Resources.String.CapWholesaleValidUntilFormat, pf.validUntil), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
    }
}
