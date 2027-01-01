package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import org.jetbrains.compose.resources.stringResource

data class ShopDirectorySummaryUi(
    val shopName: String,
    val verified: Boolean,
    val hours: String?,
    val addressLabel: String?,
    val hasChat: Boolean,
    val acceptsOffers: Boolean,
)

/** Hyperlocal shop directory & live "open now" status screen (Task 13D, inspired by Behtarino). */
@Composable
fun ShopDirectoryScreen(
    directory: ShopDirectorySummaryUi,
    onNavigateToShop: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(directory.shopName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.weight(1f).rastehHeading())
                if (directory.verified) RastehBadge(
                    text = stringResource(Resources.String.LegacyVerified),
                    style = BadgeStyle.InStock,
                )
            }
        }
        item(key = "details") {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    directory.hours?.let {
                        Text(stringResource(Resources.String.LegacyWorkingHours) + " · " + it, fontSize = FontSize.REGULAR)
                    }
                    directory.addressLabel?.let {
                        Text(stringResource(Resources.String.CapDirAddressFormat, it), fontSize = FontSize.SMALL,
                            color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    val amenities = listOfNotNull(
                        if (directory.hasChat) stringResource(Resources.String.BvInAppChat) else null,
                        if (directory.acceptsOffers) stringResource(Resources.String.BvAcceptsOffers) else null,
                    )
                    if (amenities.isNotEmpty()) {
                        Text(stringResource(Resources.String.CapDirAmenitiesFormat, amenities.joinToString(" • ")), fontSize = FontSize.SMALL)
                    }
                    Button(onClick = onNavigateToShop, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                        Text(stringResource(Resources.String.CapDirNavigateCta), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
    }
}
