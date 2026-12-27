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
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading

data class ShopDirectorySummaryUi(
    val shopName: String,
    val isOpenNow: Boolean,
    val todayHoursLabel: String,
    val addressLabel: String,
    val amenities: List<String>,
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
                Text(directory.shopName, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
                RastehBadge(
                    text = if (directory.isOpenNow) "الان باز است" else "الان بسته است",
                    style = if (directory.isOpenNow) BadgeStyle.InStock else BadgeStyle.LastStock,
                )
            }
        }
        item(key = "details") {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("ساعت کاری امروز: ${directory.todayHoursLabel}", fontSize = FontSize.REGULAR)
                    Text("نشانی: ${directory.addressLabel}", fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    if (directory.amenities.isNotEmpty()) {
                        Text("امکانات: ${directory.amenities.joinToString(" • ")}", fontSize = FontSize.SMALL)
                    }
                    Button(onClick = onNavigateToShop, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                        Text("مسیریابی تا فروشگاه", fontSize = FontSize.SMALL)
                    }
                }
            }
        }
    }
}
