package com.kazemieh.bazaar

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.RastehNumberFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.component.BadgeStyle
import com.kazemieh.designsystem.component.RastehBadge
import com.kazemieh.designsystem.component.RastehFilterChip
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * Multi-shop vendor workspace using adaptive MasterDetailLayout.
 * Never defaults to the first shop; the vendor must explicitly select a shop.
 */
@Composable
fun VendorWorkspaceScreen(
    viewModel: VendorWorkspaceViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        if (state.shops == null) viewModel.loadShops()
    }

    Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
        Text(
            text = stringResource(Resources.String.VwTitle),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.rastehHeading().padding(bottom = 12.dp),
        )

        MasterDetailLayout(
            showDetailOnCompact = state.context.selectedShopId != null,
            listPane = {
                when (val shops = state.shops) {
                    null, is AppResult.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is AppResult.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(stringResource(Resources.String.VwShopsError), color = MaterialTheme.colorScheme.error)
                            TextButton(onClick = viewModel::loadShops, modifier = Modifier.minTouchTarget()) {
                                Text(stringResource(Resources.String.VwRetry))
                            }
                        }
                    }
                    is AppResult.Success -> {
                        if (shops.data.isEmpty()) {
                            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                Text(stringResource(Resources.String.VwNoActiveShops), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        } else {
                            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(shops.data, key = { it.shopLocationId }) { shop ->
                                    val selected = state.context.selectedShopId == shop.shopLocationId
                                    RastehFilterChip(
                                        text = shop.name,
                                        selected = selected,
                                        onClick = { viewModel.selectShop(shop.shopLocationId) },
                                        modifier = Modifier.fillMaxWidth(),
                                    )
                                }
                            }
                        }
                    }
                }
            },
            detailPane = {
                when (val today = state.today) {
                    null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(Resources.String.VwSelectShopHint), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    is AppResult.Loading -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                    is AppResult.Error -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text(stringResource(Resources.String.VwTodayError), color = MaterialTheme.colorScheme.error)
                    }
                    is AppResult.Success -> {
                        val p = today.data
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            MetricCard(stringResource(Resources.String.VwActiveOffers), p.activeOffersCount, BadgeStyle.InStock)
                            MetricCard(stringResource(Resources.String.VwStaleOffers), p.staleOffersCount, BadgeStyle.LastStock)
                            MetricCard(stringResource(Resources.String.VwPendingReservations), p.pendingReservationsCount, BadgeStyle.New)
                        }
                    }
                }
            },
        )
    }
}

@Composable
private fun MetricCard(label: String, count: Long, style: BadgeStyle) {
    Card(modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(14.dp)) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(label, fontSize = FontSize.REGULAR, fontWeight = FontWeight.Medium)
            RastehBadge(text = RastehNumberFormatter.toLocalizedDigits(count.toString()), style = style)
        }
    }
}
