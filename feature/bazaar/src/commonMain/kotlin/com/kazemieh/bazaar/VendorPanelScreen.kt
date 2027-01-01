package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.Composable
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.foundation.verticalScroll
import com.kazemieh.designsystem.AppTheme
import com.kazemieh.designsystem.SegmentedControl
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val VENDOR_TAB_RES = listOf(
    Resources.String.VendorTabDashboard,
    Resources.String.VendorTabProducts,
    Resources.String.VendorTabOrders,
    Resources.String.VendorTabOffers,
    Resources.String.MoreStatsPerf,
)

/** پنلِ فروشنده (Vendor app v3): داشبورد/محصولات/سفارش‌ها/پیشنهادها. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VendorPanelScreen(
    navigateBack: () -> Unit,
    navigateToBecomeVendor: () -> Unit,
    viewModel: VendorPanelViewModel = koinViewModel(),
    initialTab: Int = 0,
) {
    val state by viewModel.state.collectAsState()
    val snackbar = remember { SnackbarHostState() }
    var appliedTab by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(initialTab) {
        if (!appliedTab) {
            viewModel.onTab(initialTab.coerceIn(VENDOR_TAB_RES.indices))
            appliedTab = true
        }
    }
    var showAdd by rememberSaveable(state.shopId, state.published) { mutableStateOf(false) }
    LaunchedEffect(state.message) { state.message?.let { snackbar.showSnackbar(it); viewModel.consumeMessage() } }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbar) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(state.shopName.ifBlank { stringResource(Resources.String.VendorPanelTitle) }, fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) } },
            )
        },
        floatingActionButton = {
            if (state.shopId != null && state.tab == 1) {
                FloatingActionButton(onClick = { showAdd = true }) { Icon(Icons.Default.Add, contentDescription = stringResource(Resources.String.VendorAddProduct)) }
            }
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val shops = state.shops) {
                is AppResult.Loading -> Center { CircularProgressIndicator() }
                is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.VendorLoadError), viewModel::loadShops) }
                is AppResult.Success -> {
                    if (shops.data.isEmpty() || state.shopId == null) {
                        Center {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(stringResource(Resources.String.VendorNoShops), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR)
                                Spacer(Modifier.height(12.dp))
                                OutlinedButton(onClick = navigateToBecomeVendor, shape = RoundedCornerShape(11.dp)) { Text(stringResource(Resources.String.VendorRegisterShop)) }
                            }
                        }
                    } else {
                        Column(modifier = Modifier.fillMaxSize()) {
                            if (shops.data.size > 1) {
                                com.kazemieh.designsystem.SegmentedControl(
                                    options = shops.data, selected = shops.data.firstOrNull { it.id == state.shopId } ?: shops.data.first(),
                                    label = { it.name },
                                    onSelect = { if (!state.busy) viewModel.selectShop(it.id, it.name) },
                                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                                )
                            }
                            TabBar(tab = state.tab, onTab = viewModel::onTab)
                            when (state.tab) {
                                0 -> DashboardTab(state, viewModel::reloadShop, viewModel::onTab, { showAdd = true })
                                1 -> ProductsTab(state, viewModel::reloadShop, onDelete = viewModel::deleteProduct, onToggle = viewModel::toggleProductActive)
                                2 -> OrdersTab(state, viewModel::reloadShop, onStatus = viewModel::updateOrderStatus)
                                4 -> VendorSales(state.orders, viewModel::reloadShop)
                                else -> OffersTab(state, viewModel::reloadShop, onAccept = viewModel::acceptOffer, onReject = viewModel::rejectOffer)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAdd) {
        AddProductDialog(busy = state.busy, onDismiss = { if (!state.busy) showAdd = false }) { name, price, stock, condition ->
            viewModel.createProduct(name, price, stock, condition)
        }
    }
}

@Composable
private fun TabBar(tab: Int, onTab: (Int) -> Unit) {
    SegmentedControl(
        options = VENDOR_TAB_RES.indices.toList(),
        selected = tab,
        label = { stringResource(VENDOR_TAB_RES[it]) },
        onSelect = onTab,
        modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp),
    )
}

@Composable
internal fun DashboardTab(
    state: VendorPanelState, onRetry: () -> Unit, onTab: (Int) -> Unit,
    onAdd: () -> Unit, now: kotlin.time.Instant = kotlin.time.Clock.System.now(),
) {
    val a = state.analytics
    Column(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (state.analyticsFailed) {
            StatusMessage(stringResource(Resources.String.VendorError), onRetry)
            return@Column
        }
        if (a == null) { Box(Modifier.fillMaxWidth().height(80.dp), Alignment.Center) { CircularProgressIndicator() }; return@Column }
        Box(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp)).background(AppTheme.colors.palette.action).padding(18.dp)) {
            Column {
                Text(stringResource(Resources.String.VendorTotalRevenue), fontSize = FontSize.SMALL, color = AppTheme.colors.palette.onAction)
                Spacer(Modifier.height(6.dp))
                Text(stringResource(Resources.String.VendorPriceTomanFormat, a.revenue.toLong().toFaPrice()), fontSize = FontSize.LARGE, fontWeight = FontWeight.Bold, color = AppTheme.colors.palette.onAction)
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            StatCard(stringResource(Resources.String.VendorTabOrders), a.orderCount.toFaDigits(), Modifier.weight(1f))
            StatCard(stringResource(Resources.String.VendorTabProducts), a.productCount.toFaDigits(), Modifier.weight(1f))
            StatCard(stringResource(Resources.String.VendorPendingOffers), a.pendingOffers.toFaDigits(), Modifier.weight(1f))
        }
        when (val orders = state.orders) {
            AppResult.Loading -> CircularProgressIndicator()
            is AppResult.Error -> StatusMessage(stringResource(Resources.String.VendorError), onRetry)
            is AppResult.Success -> {
                WeeklyRevenue(orders.data, now) { onTab(4) }
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Text(stringResource(Resources.String.VendorTabOrders), Modifier.weight(1f), fontWeight = FontWeight.Bold)
                    TextButton(onClick = { onTab(2) }) { Text(stringResource(Resources.String.HomeSeeAll)) }
                }
                orders.data.firstOrNull { it.nextFulfillment() != null }?.let { order ->
                    Column(Modifier.fillMaxWidth().clickable { onTab(2) }.padding(vertical = 12.dp)) {
                        Text(order.customerName ?: stringResource(Resources.String.LegacyUser), fontWeight = FontWeight.Bold)
                        Text(stringResource(Resources.String.VendorOrderIdFormat, order.id.toFaDigits()) +
                            " · " + money(order.totalAmount.toLong()), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
        }
        com.kazemieh.designsystem.ActionButton(onAdd, Modifier.fillMaxWidth(), !state.busy) {
            Text(stringResource(Resources.String.VendorAddProduct))
        }
        Text(stringResource(Resources.String.VendorRating) + " · " + a.rating.toString().toFaDigits(),
            style = MaterialTheme.typography.bodySmall)
    }
}

@Composable
private fun StatCard(label: String, value: String, modifier: Modifier = Modifier) {
    Column(modifier = modifier.clip(RoundedCornerShape(14.dp)).background(AppTheme.colors.palette.metric).padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = FontSize.MEDIUM, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(4.dp))
        Text(label, fontSize = FontSize.EXTRA_SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable
internal fun ProductsTab(state: VendorPanelState, onRetry: () -> Unit, onDelete: (Long) -> Unit, onToggle: (Long, Boolean) -> Unit) {
    var removing by rememberSaveable(state.shopId) { mutableStateOf<Long?>(null) }
    (state.products as? AppResult.Success)?.data?.firstOrNull { it.id == removing }?.let { product ->
        ExchangeConfirm(stringResource(Resources.String.DeleteProduct) + "\n" + product.name,
            state.busy, { removing = null }) {
            removing = null
            onDelete(product.id)
        }
    }
    when (val p = state.products) {
        is AppResult.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is AppResult.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { StatusMessage(stringResource(Resources.String.VendorError), onRetry) }
        is AppResult.Success -> {
            if (p.data.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) { Text(stringResource(Resources.String.VendorNoProducts), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL) }
            else LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(p.data, key = { it.id }) { product ->
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp)).padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(product.name, fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                                Spacer(Modifier.height(3.dp))
                                Text(
                                    stringResource(if (product.active) Resources.String.VendorActive else Resources.String.VendorInactive),
                                    fontSize = FontSize.EXTRA_SMALL, fontWeight = FontWeight.Bold,
                                    color = if (product.active) AppTheme.colors.palette.green else MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Text(stringResource(Resources.String.VendorPriceTomanFormat, product.price.toLong().toFaPrice()), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(10.dp)).clickable(enabled = !state.busy) { onToggle(product.id, !product.active) }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(stringResource(if (product.active) Resources.String.VendorPause else Resources.String.VendorActivate), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface) }
                            Box(
                                modifier = Modifier.weight(1f).clip(RoundedCornerShape(10.dp)).border(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.6f), RoundedCornerShape(10.dp)).clickable(enabled = !state.busy) { removing = product.id }.padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) { Text(stringResource(Resources.String.VendorDelete), fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.error) }
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun OffersTab(state: VendorPanelState, onRetry: () -> Unit, onAccept: (Long) -> Unit, onReject: (Long) -> Unit) {
    when (val o = state.offers) {
        is AppResult.Loading -> Box(Modifier.fillMaxSize(), Alignment.Center) { CircularProgressIndicator() }
        is AppResult.Error -> Box(Modifier.fillMaxSize(), Alignment.Center) { StatusMessage(stringResource(Resources.String.VendorError), onRetry) }
        is AppResult.Success -> {
            if (o.data.isEmpty()) Box(Modifier.fillMaxSize(), Alignment.Center) { Text(stringResource(Resources.String.VendorNoOffers), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL) }
            else LazyColumn(modifier = Modifier.fillMaxSize(), contentPadding = PaddingValues(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                items(o.data, key = { it.id }) { offer ->
                    Column(modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.surface).padding(14.dp)) {
                        Text("${offer.customerName ?: stringResource(Resources.String.LegacyUser)} · ${stringResource(Resources.String.VendorPriceTomanFormat, offer.amount.toLong().toFaPrice())}", fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                        offer.message?.let { Spacer(Modifier.height(4.dp)); Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        Spacer(Modifier.height(8.dp))
                        if (offer.status == "PENDING") {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextButton(enabled = !state.busy, onClick = { onAccept(offer.id) }) { Text(stringResource(Resources.String.VendorAccept)) }
                                OutlinedButton(enabled = !state.busy, onClick = { onReject(offer.id) }, shape = RoundedCornerShape(10.dp)) { Text(stringResource(Resources.String.VendorReject)) }
                            }
                        } else {
                            Text(stringResource(if (offer.status == "ACCEPTED") Resources.String.VendorAccepted else Resources.String.VendorRejected), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AddProductDialog(busy: Boolean, onDismiss: () -> Unit, onSubmit: (String, Double, Int, String) -> Unit) {
    var name by rememberSaveable { mutableStateOf("") }
    var price by rememberSaveable { mutableStateOf("") }
    var stock by rememberSaveable { mutableStateOf("") }
    var condition by rememberSaveable { mutableStateOf("NEW") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(Resources.String.VendorAddProduct), fontWeight = FontWeight.Bold) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                TextField(enabled = !busy, value = name, onValueChange = { name = it }, placeholder = { Text(stringResource(Resources.String.VendorProductName)) }, singleLine = true)
                Spacer(Modifier.height(8.dp))
                TextField(enabled = !busy, value = price, onValueChange = { if (it.all { c -> c.isDigit() }) price = it }, placeholder = { Text(stringResource(Resources.String.VendorPriceInput)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Spacer(Modifier.height(8.dp))
                TextField(enabled = !busy, value = stock, onValueChange = { if (it.all { c -> c.isDigit() }) stock = it.map { c -> c.digitToInt() }.joinToString("") }, placeholder = { Text(stringResource(Resources.String.VendorStockInput)) }, singleLine = true, keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number))
                Spacer(Modifier.height(8.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    listOf("NEW" to Resources.String.VendorConditionNew, "USED" to Resources.String.VendorConditionUsed).forEach { (v, lblRes) ->
                        val lbl = stringResource(lblRes)
                        OutlinedButton(enabled = !busy, onClick = { condition = v }, shape = RoundedCornerShape(10.dp)) { Text(if (condition == v) "● $lbl" else lbl) }
                    }
                }
            }
        },
        confirmButton = { TextButton(onClick = { wholeAmount(price, allowZero = true)?.let { onSubmit(name, it, stock.toIntOrNull() ?: 0, condition) } }, enabled = !busy && name.isNotBlank() && wholeAmount(price, allowZero = true) != null && (stock.isBlank() || stock.toIntOrNull()?.let { it >= 0 } == true)) { Text(stringResource(Resources.String.VendorAdd)) } },
        dismissButton = { TextButton(onClick = onDismiss) { Text(stringResource(Resources.String.LegacyCancel)) } },
    )
}

@Composable
private fun Center(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}
