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
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.meetup.SafeMeetupSpot
import org.jetbrains.compose.resources.stringResource

/** Verified Safe MeetUp spots in passages & bazaars (Task 13M, inspired by OfferUp). */
@Composable
fun SafeMeetupSpotsScreen(
    spots: List<SafeMeetupSpot>,
    onSelectSpot: (SafeMeetupSpot) -> Unit,
) {
    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "title") {
            Text(stringResource(Resources.String.CapMeetupTitle), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, modifier = Modifier.rastehHeading())
        }
        items(spots, key = { it.id }) { spot ->
            Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                        Text(spot.titleFa, fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                        RastehBadge(stringResource(Resources.String.CapMeetupVerified), BadgeStyle.InStock)
                    }
                    if (spot.addressHint.isNotBlank()) Text(spot.addressHint, fontSize = FontSize.SMALL)
                    val cctvLabel = stringResource(Resources.String.CapMeetupCctv)
                    val securityLabel = stringResource(Resources.String.CapMeetupSecurity)
                    val features = buildList {
                        if (spot.hasCctv) add(cctvLabel)
                        if (spot.hasSecurityDesk) add(securityLabel)
                    }.joinToString(" • ")
                    if (features.isNotBlank()) Text(features, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Button(onClick = { onSelectSpot(spot) }, modifier = Modifier.fillMaxWidth().minTouchTarget()) {
                        Text(stringResource(Resources.String.CapMeetupSelectCta), fontSize = FontSize.SMALL)
                    }
                }
            }
        }
    }
}
