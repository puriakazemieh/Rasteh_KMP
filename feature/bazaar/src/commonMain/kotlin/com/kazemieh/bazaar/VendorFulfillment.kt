package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.designsystem.SegmentedControl
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.marketplace.Order
import kotlin.time.Clock
import kotlin.time.Instant
import org.jetbrains.compose.resources.stringResource

internal fun Order.nextFulfillment() = when (status) {
    "PENDING" -> "CONFIRMED"
    "CONFIRMED" -> "PREPARING"
    "PREPARING" -> "READY"
    "READY" -> "COMPLETED"
    else -> null
}

@Composable
internal fun OrdersTab(state: VendorPanelState, onRetry: () -> Unit, onStatus: (Long, String) -> Unit) {
    when (val result = state.orders) {
        AppResult.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
        is AppResult.Error -> StatusMessage(stringResource(S.VendorError), onRetry)
        is AppResult.Success -> VendorOrderList(result.data, state.busy, onStatus)
    }
}

@Composable
internal fun VendorOrderList(orders: List<Order>, busy: Boolean, onStatus: (Long, String) -> Unit) {
    var filter by rememberSaveable { mutableStateOf("") }
    var selected by rememberSaveable { mutableStateOf<Long?>(null) }
    val detail = orders.firstOrNull { it.id == selected }
    if (detail != null) {
        Fulfillment(detail, busy, { selected = null }, onStatus)
        return
    }
    val visible = orders.filter { filter.isEmpty() || it.status == filter }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp)) {
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("", "PENDING", "CONFIRMED", "PREPARING", "READY", "COMPLETED", "CANCELLED")) { key ->
                val count = orders.count { key.isEmpty() || it.status == key }
                FilterChip(filter == key, { filter = key }, {
                    Text(stringResource(statusLabelRes(key) ?: S.ExchangeAll) + " " + count.toFaDigits())
                })
            }
        }
        if (visible.isEmpty()) StatusMessage(stringResource(S.VendorNoOrders))
        LazyColumn(contentPadding = PaddingValues(vertical = 12.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            items(visible, key = { it.id }) { order ->
                OutlinedCard(onClick = { selected = order.id }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(order.customerName ?: stringResource(S.LegacyUser), Modifier.weight(1f), style = MaterialTheme.typography.titleSmall)
                            Text(money(order.totalAmount.toLong()), Modifier.weight(1.2f), color = MaterialTheme.colorScheme.primary)
                        }
                        Text(stringResource(S.VendorOrderIdFormat, order.id.toFaDigits()) + " • " +
                            (statusLabelRes(order.status)?.let { stringResource(it) } ?: order.status))
                        order.createdAt?.let { Text(numericRun(it.take(16).replace('T', ' ')), style = MaterialTheme.typography.bodySmall) }
                    }
                }
            }
        }
    }
}

@Composable
internal fun Fulfillment(order: Order, busy: Boolean, back: () -> Unit, change: (Long, String) -> Unit) {
    val next = order.nextFulfillment()
    var confirm by remember(order.id, order.status) { mutableStateOf(false) }
    val label = when (next) {
        "CONFIRMED" -> S.VendorConfirmNext
        "PREPARING" -> S.VendorPrepareNext
        "READY" -> S.VendorReadyNext
        "COMPLETED" -> S.VendorDoneNext
        else -> null
    }
    val number = stringResource(S.VendorOrderIdFormat, order.id.toFaDigits())
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item {
            TextButton(onClick = back, enabled = !busy) { Text(stringResource(S.LegacyBack)) }
            Text(stringResource(S.VendorPrepareTitle), style = MaterialTheme.typography.titleLarge)
            Text(number)
            OrderStatusTimeline(order.status)
        }
        items(order.items, key = { it.id }) { line ->
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(line.productName + " × " + line.quantity.toFaDigits(), Modifier.weight(1f))
                Text(money(line.lineTotal.toLong()), Modifier.weight(1f))
            }
            HorizontalDivider()
        }
        item {
            ExchangeMetric(S.ExchangeTotal, money(order.totalAmount.toLong()), true)
            order.customerName?.let { ExchangeMetric(S.ExchangeBuyer, it) }
            order.note?.takeIf { it.isNotBlank() }?.let { Text(it) }
        }
        if (label != null && next != null) item {
            ActionButton(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth(), enabled = !busy) {
                Text(stringResource(label))
            }
        }
    }
    if (confirm && label != null && next != null) ExchangeConfirm(number + "\n" + stringResource(label), busy,
        { confirm = false }) { confirm = false; change(order.id, next) }
}

internal data class SalesPeriod(val sales: Long, val counts: List<Int>, val top: String?, val units: Int, val missing: Boolean, val revenue: List<Long>)

internal fun salesPeriod(orders: List<Order>, days: Int, now: Instant): SalesPeriod {
    require(days in listOf(7, 30, 365))
    fun day(instant: Instant) = (instant.epochSeconds + 12600L) / 86400L
    val counts = IntArray(if (days == 7) 7 else if (days == 30) 6 else 12)
    val revenue = LongArray(counts.size)
    var missing = false
    val completed = orders.filter { order ->
        if (order.status != "COMPLETED") return@filter false
        val date = order.createdAt?.let { Instant.parseOrNull(it) }
        if (date == null) { missing = true; return@filter false }
        val age = day(now) - day(date)
        if (date > now || age !in 0L until days.toLong()) return@filter false
        val bucket = counts.lastIndex - (age * counts.size / days).toInt()
        counts[bucket]++
        revenue[bucket] += order.totalAmount.toLong()
        true
    }
    val top = completed.flatMap { it.items }.groupBy { it.productId to it.productName }
        .mapValues { (_, lines) -> lines.sumOf { it.quantity } }.maxByOrNull { it.value }
    return SalesPeriod(completed.sumOf { it.totalAmount.toLong() }, counts.toList(), top?.key?.second, top?.value ?: 0, missing, revenue.toList())
}

@Composable
internal fun VendorSales(result: AppResult<List<Order>>, retry: () -> Unit, now: Instant = Clock.System.now()) {
    val orders = when (result) {
        AppResult.Loading -> { LinearProgressIndicator(Modifier.fillMaxWidth()); return }
        is AppResult.Error -> { StatusMessage(stringResource(S.VendorError), retry); return }
        is AppResult.Success -> result.data
    }
    var days by rememberSaveable { mutableIntStateOf(7) }
    val report = remember(orders, days, now.epochSeconds / 60) { salesPeriod(orders, days, now) }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item { SegmentedControl(listOf(7, 30, 365), days, { stringResource(S.ExchangeDays, it.toFaDigits()) }, { days = it }) }
        item {
            ExchangeCard {
                Text(stringResource(S.VendorSalesNetLabel))
                Text(money(report.sales), style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.primary)
                ExchangeMetric(S.VendorTabOrders, report.counts.sum().toFaDigits())
            }
        }
        item {
            Text(stringResource(S.VendorGroups), style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().height(150.dp), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                for (count in report.counts) Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(count.toFaDigits(), style = MaterialTheme.typography.labelSmall)
                    Spacer(Modifier.fillMaxWidth().height((3 + 104f * count / report.counts.max().coerceAtLeast(1)).dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(8.dp)))
                }
            }
        }
        report.top?.let { item { ExchangeMetric(S.VendorTopItem, it + " × " + report.units.toFaDigits()) } }
        if (report.missing) item { Text(stringResource(S.VendorMissingDates)) }
    }
}

@Composable
internal fun WeeklyRevenue(orders: List<Order>, now: Instant, open: () -> Unit) {
    val report = remember(orders, now.epochSeconds / 60) { salesPeriod(orders, 7, now) }
    val peak = report.revenue.max().coerceAtLeast(1L)
    val palette = com.kazemieh.designsystem.AppTheme.colors.palette
    OutlinedCard(onClick = open, modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp)) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(S.AdmWeeklySales), style = MaterialTheme.typography.titleMedium)
            Text(money(report.sales), color = palette.brand, style = MaterialTheme.typography.titleSmall)
            Row(Modifier.fillMaxWidth().height(96.dp), verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.SpaceEvenly) {
                report.revenue.forEach { value ->
                    Spacer(Modifier.width(22.dp).height((2 + 94f * value / peak).dp)
                        .background(if (value == peak) palette.action else palette.bar, RoundedCornerShape(6.dp)))
                }
            }
            Text(stringResource(S.VendorSalesNetLabel), style = MaterialTheme.typography.bodySmall)
            if (report.missing) Text(stringResource(S.VendorMissingDates))
        }
    }
}
