package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.domain.marketplace.Order
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

internal fun statusLabelRes(status: String) = when (status) {
    "PENDING" -> Resources.String.OrdersStatusPending
    "CONFIRMED" -> Resources.String.OrdersStatusConfirmed
    "PREPARING" -> Resources.String.OrdersStatusPreparing
    "READY" -> Resources.String.OrdersStatusReady
    "COMPLETED" -> Resources.String.OrdersStatusCompleted
    "CANCELLED" -> Resources.String.OrdersStatusCancelled
    else -> null
}

/** سفارش‌های من (خریدار). */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyOrdersScreen(
    navigateBack: () -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToSubstitutions: (orderId: Long) -> Unit = {},
    navigateToTrustCard: (shopLocationId: Long) -> Unit = {},
    viewModel: MyOrdersViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.OrdersTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack))
                    }
                },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                is AppResult.Loading -> Center { CircularProgressIndicator() }
                is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.OrdersLoadError)) { viewModel.load() } }
                is AppResult.Success -> {
                    if (s.data.isEmpty()) {
                        Center { Text(stringResource(Resources.String.OrdersEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(18.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(s.data, key = { it.id }) { order ->
                                OrderCard(
                                    order = order,
                                    onShopClick = { order.shopId?.let(navigateToShop) },
                                    onSubstitutionsClick = { navigateToSubstitutions(order.id) },
                                    onTrustCardClick = { order.shopId?.let(navigateToTrustCard) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OrderCard(
    order: Order,
    onShopClick: () -> Unit,
    onSubstitutionsClick: () -> Unit,
    onTrustCardClick: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(MaterialTheme.colorScheme.surface)
            .padding(16.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Resources.String.VendorOrderIdFormat, order.id.toFaDigits()), fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
            Text(statusLabelRes(order.status)?.let { stringResource(it) } ?: order.status, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.primary)
        }
        Spacer(Modifier.height(4.dp))
        order.shopName?.let {
            Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(Modifier.height(10.dp))
        OrderStatusTimeline(order.status)
        Spacer(Modifier.height(10.dp))
        order.items.forEach { item ->
            Row(modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp)) {
                Text("${item.productName} ×${item.quantity.toFaDigits()}", fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurface, modifier = Modifier.weight(1f))
                Text("${item.lineTotal.toLong().toFaPrice()}", fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Spacer(Modifier.height(8.dp))
        Text(
            stringResource(Resources.String.OrdersTotalFormat, order.totalAmount.toLong().toFaPrice()),
            fontSize = FontSize.REGULAR,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
        )
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            OutlinedButton(
                onClick = onSubstitutionsClick,
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(10.dp),
            ) {
                Text(stringResource(Resources.String.CapHub13OTitle), fontSize = FontSize.EXTRA_SMALL, maxLines = 1)
            }
            if (order.shopId != null) {
                TextButton(
                    onClick = onTrustCardClick,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(stringResource(Resources.String.CapHub13HTitle), fontSize = FontSize.EXTRA_SMALL, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun Center(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

/** تایم‌لاینِ رهگیریِ سفارش (tracking) · استنتاجِ کلاینت‌ساید از وضعیتِ فعلی. */
@Composable
internal fun OrderStatusTimeline(status: String) {
    if (status == "CANCELLED") {
        Text(stringResource(Resources.String.OrdersCancelledNotice), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error)
        return
    }
    val stages = listOf(
        "PENDING" to Resources.String.OrdersStagePlaced,
        "CONFIRMED" to Resources.String.OrdersStageConfirmed,
        "PREPARING" to Resources.String.OrdersStagePreparing,
        "READY" to Resources.String.OrdersStageReady,
        "COMPLETED" to Resources.String.OrdersStageDelivered,
    )
    val current = stages.indexOfFirst { it.first == status }.let { if (it < 0) 0 else it }
    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        stages.forEachIndexed { i, stage ->
            val reached = i <= current
            val color = if (reached) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
            Column(modifier = Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(modifier = Modifier.size(12.dp).clip(RoundedCornerShape(50)).background(color))
                Spacer(Modifier.height(4.dp))
                Text(
                    stringResource(stage.second),
                    fontSize = FontSize.EXTRA_SMALL,
                    fontWeight = if (i == current) FontWeight.Bold else FontWeight.Normal,
                    color = if (reached) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
