package com.kazemieh.bazaar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import com.kazemieh.domain.trust.ActivityItem
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Unified consumer activity timeline screen (reservations, verified reviews, moderation reports).
 */
@Composable
fun TrustActivityScreen(
    viewModel: TrustActivityViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        if (state.items == null) viewModel.load(0)
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = stringResource(Resources.String.ActTitle),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.rastehHeading().padding(bottom = 12.dp),
        )

        when (val result = state.items) {
            null, is AppResult.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is AppResult.Error -> Column(
                modifier = Modifier.fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(stringResource(Resources.String.ActLoadError), color = MaterialTheme.colorScheme.error, fontSize = FontSize.REGULAR)
                TextButton(
                    onClick = { viewModel.load(state.page) },
                    modifier = Modifier.minTouchTarget(),
                ) { Text(stringResource(Resources.String.VwRetry)) }
            }
            is AppResult.Success -> {
                if (result.data.isEmpty()) {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(Resources.String.ActEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR)
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(vertical = 4.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(result.data, key = { it.id }) { item ->
                            ActivityRow(item)
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ActivityRow(item: ActivityItem) {
    val badgeStyle = when (item.kind) {
        "RESERVATION" -> BadgeStyle.InStock
        "REVIEW" -> BadgeStyle.Rating
        "REPORT" -> BadgeStyle.LastStock
        else -> BadgeStyle.New
    }
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    item.shopName?.let { Text(it, style = MaterialTheme.typography.titleSmall) }
                    Text(item.title, fontWeight = FontWeight.SemiBold, fontSize = FontSize.REGULAR)
                }
                RastehBadge(text = item.status, style = badgeStyle)
            }
            item.reviewText?.takeIf { it.isNotBlank() }?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            item.merchantReply?.takeIf { it.isNotBlank() }?.let {
                Text(stringResource(Resources.String.ActivitySellerReply), style = MaterialTheme.typography.labelMedium)
                Text(it, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item.createdAt?.let {
                Text(text = it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}
