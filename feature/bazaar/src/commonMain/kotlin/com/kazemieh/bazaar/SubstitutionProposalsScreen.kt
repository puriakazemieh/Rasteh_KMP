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
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.substitution.SubstitutionProposal

/** Smart out-of-stock substitution approval screen (Task 13O, inspired by Instacart). */
@Composable
fun SubstitutionProposalsScreen(
    proposals: List<SubstitutionProposal>,
    onApprove: (Long) -> Unit,
    onReject: (Long) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text("پیشنهادهای جایگزین کالا", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(proposals, key = { it.id }) { prop ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(prop.proposedTitleFa, fontWeight = FontWeight.Bold)
                        RastehBadge(prop.status, if (prop.status == "APPROVED") BadgeStyle.InStock else BadgeStyle.Rating)
                    }
                    Text("قیمت جایگزین: ${RastehPriceFormatter.format(prop.proposedPriceMinorUnits)}", fontSize = FontSize.REGULAR)
                    Text("اختلاف قیمت: ${RastehPriceFormatter.format(prop.priceDeltaMinorUnits)}", fontSize = FontSize.SMALL)
                    if (prop.status == "PENDING") {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(onClick = { onApprove(prop.id) }, modifier = Modifier.weight(1f).minTouchTarget()) {
                                Text("تأیید جایگزین", fontSize = FontSize.SMALL)
                            }
                            OutlinedButton(onClick = { onReject(prop.id) }, modifier = Modifier.weight(1f).minTouchTarget()) {
                                Text("رد پیشنهاد", fontSize = FontSize.SMALL)
                            }
                        }
                    }
                }
            }
        }
    }
}
