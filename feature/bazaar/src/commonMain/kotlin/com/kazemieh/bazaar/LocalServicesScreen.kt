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
import com.kazemieh.designsystem.RastehNumberFormatter
import com.kazemieh.designsystem.RastehPriceFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.localservice.LocalServiceItem
import org.jetbrains.compose.resources.stringResource

/**
 * Local services catalog screen with transparent base tariffs and warranty badges (Task 13C, inspired by Achareh).
 */
@Composable
fun LocalServicesScreen(
    items: List<LocalServiceItem>,
    onBookService: (LocalServiceItem) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "services-header") {
            Text(
                text = stringResource(Resources.String.CapServicesTitle),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.rastehHeading(),
            )
        }
        items(items, key = { it.id }) { item ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                        RastehBadge(
                            text = stringResource(Resources.String.CapServicesWarrantyFormat, RastehNumberFormatter.toLocalizedDigits(item.warrantyDays.toString())),
                            style = BadgeStyle.InStock,
                        )
                    }
                    item.description?.let {
                        Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text(
                        text = stringResource(Resources.String.CapServicesTariffFormat, RastehPriceFormatter.format(item.baseTariffMinorUnits, item.currency)),
                        fontWeight = FontWeight.SemiBold,
                        fontSize = FontSize.REGULAR,
                    )
                    Button(
                        onClick = { onBookService(item) },
                        modifier = Modifier.fillMaxWidth().minTouchTarget(),
                    ) {
                        Text(stringResource(Resources.String.CapServicesBookCta), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
    }
}
