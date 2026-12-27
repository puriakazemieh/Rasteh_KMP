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
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.indoor.OfflineBuildingPack

/** Multi-floor indoor passage directory & versioned offline pack screen (Task 13V). */
@Composable
fun IndoorPassageDirectoryScreen(
    pack: OfflineBuildingPack,
    onDownloadOfflinePack: () -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "header") {
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(pack.nameFa, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
                        RastehBadge("نسخه ${RastehNumberFormatter.toLocalizedDigits(pack.packVersion.toString())}", BadgeStyle.New)
                    }
                    Text("تعداد طبقات: ${RastehNumberFormatter.toLocalizedDigits(pack.floorsCount.toString())}", fontSize = FontSize.SMALL)
                    Button(onClick = onDownloadOfflinePack, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                        Text("ذخیرهٔ راهنمای آفلاین پاساژ", fontSize = FontSize.SMALL)
                    }
                }
            }
        }
        items(pack.units, key = { it.shopLocationId }) { unit ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Row(modifier = Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("پلاک ${unit.unitNumber} — راهرو ${unit.corridorNameFa}", fontWeight = FontWeight.Bold)
                        if (unit.nearestEntranceFa.isNotBlank()) {
                            Text("نزدیک‌ترین ورودی: ${unit.nearestEntranceFa}", fontSize = FontSize.SMALL)
                        }
                    }
                    RastehBadge("طبقه ${RastehNumberFormatter.toLocalizedDigits(unit.floorNumber.toString())}", BadgeStyle.Rating)
                }
            }
        }
    }
}
