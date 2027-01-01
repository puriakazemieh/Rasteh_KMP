package com.kazemieh.bazaar

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.MarketImage
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.*
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.domain.marketplace.Product
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CompareScreen(
    productId: Long,
    navigateBack: () -> Unit,
    navigateToShop: (Long) -> Unit,
    viewModel: CompareViewModel = koinViewModel(),
) {
    LaunchedEffect(productId) { viewModel.load(productId) }
    val state by viewModel.state.collectAsState()
    var locating by remember { mutableStateOf(false) }
    var locationError by remember { mutableStateOf<MarketLocationResult?>(null) }
    val getPosition = rememberMarketLocation { result ->
        locating = false
        locationError = result.takeUnless { it is MarketLocationResult.Located }
        if (result is MarketLocationResult.Located) viewModel.load(productId, result.point)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.CmpTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = { IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) } },
            )
        },
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (val s = state) {
                is AppResult.Loading -> Center { CircularProgressIndicator() }
                is AppResult.Error -> Center { com.kazemieh.designsystem.StatusMessage(stringResource(Resources.String.SearchError)) { viewModel.retry(productId) } }
                is AppResult.Success -> {
                    if (s.data.isEmpty()) Center { Text(stringResource(Resources.String.CmpEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
                    else {
                        val alert by viewModel.alert.collectAsState()
                        key(productId) {
                            SellerComparison(s.data, alert, navigateToShop, viewModel::saveAlert, controls = {
                                OutlinedButton(onClick = { locating = true; getPosition() }, enabled = !locating) {
                                    Text(stringResource(if (locating) S.MarketLocatePending else S.MarketUseLocation))
                                }
                                if (locationError != null) Text(stringResource(S.MarketDistanceMissing))
                            })
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Center(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}

internal fun orderedSellers(products: List<Product>, rating: Boolean, nearest: Boolean = false): List<Product> {
    val price = compareBy<Product> { it.price.takeIf { price -> price > 0 } ?: Double.MAX_VALUE }
    return products.sortedWith(when {
        nearest -> compareBy<Product> { it.sellerDistanceMeters ?: Int.MAX_VALUE }.then(price)
        rating -> compareByDescending<Product> { it.shopRating ?: -1.0 }.then(price)
        else -> price
    })
}

@Composable
internal fun SellerComparison(
    products: List<Product>, alert: AppResult<Boolean>?, open: (Long) -> Unit, save: (Product, Long) -> Unit,
    startSpecs: Boolean = false, startAlert: Boolean = false, controls: (@Composable () -> Unit)? = null,
) {
    val base = products.first()
    var sort by rememberSaveable { mutableStateOf(0) }
    var specs by rememberSaveable { mutableStateOf(startSpecs) }
    var target by rememberSaveable { mutableStateOf("") }
    var showAlert by rememberSaveable { mutableStateOf(startAlert) }
    var selected by rememberSaveable { mutableStateOf(products.getOrNull(1)?.id) }
    var different by rememberSaveable { mutableStateOf(false) }
    val other = products.firstOrNull { it.id == selected && it.id != base.id }
    val hasDistance = products.any { it.sellerDistanceMeters != null }
    val cheapest = products.filter { it.price > 0 }.minOfOrNull { it.price }
    LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)) {
        item {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                MarketImage(base.imageUrl, Modifier.size(72.dp))
                Column(Modifier.weight(1f)) {
                    Text(base.name, style = MaterialTheme.typography.titleMedium)
                    base.shopName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
                    if (base.price > 0) Text(money(base.price.toLong()), color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (controls != null) item { Column { controls() } }
        if (specs && other != null) {
            item {
                Text(stringResource(S.MarketCompareChoice), style = MaterialTheme.typography.titleSmall)
                androidx.compose.foundation.lazy.LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(products.drop(1), key = { it.id }) { candidate ->
                        FilterChip(selected == candidate.id, { selected = candidate.id }, {
                            Text(candidate.shopName ?: candidate.name)
                        })
                    }
                }
                SegmentedControl(listOf(false, true), different, {
                    stringResource(if (it) S.MarketDifferent else S.MarketAllSpecs)
                }, { different = it })
            }
            item { SpecificationTable(base, other, different) }
            item { ActionButton(onClick = { specs = false }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(S.MarketCompare)) } }
        } else {
            if (products.size > 1) item {
                val options = if (hasDistance) listOf(0, 1, 2) else listOf(0, 1)
                SegmentedControl(options, sort.takeIf { it in options } ?: 0, {
                    stringResource(when (it) { 1 -> S.MarketRatingSort; 2 -> S.MarketNearestSort; else -> S.SortPriceAsc })
                }, { sort = it })
            }
            items(orderedSellers(products, sort == 1, sort == 2 && hasDistance), key = { it.id }) { product ->
                Row(Modifier.fillMaxWidth().clickable(enabled = product.shopId != null) { product.shopId?.let(open) }
                    .padding(vertical = 8.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    MarketImage(product.shopLogo, Modifier.size(52.dp), store = true)
                    Column(Modifier.weight(1f)) {
                        Text(product.shopName ?: stringResource(S.ApptShopFallback), style = MaterialTheme.typography.titleSmall)
                        val details = listOfNotNull(product.shopRating?.let { it.toString().toFaDigits() + " ★" },
                            product.shopLocation, product.sellerDistanceMeters?.let {
                                stringResource(S.MarketDistanceMeters, it.toFaDigits())
                            } ?: stringResource(S.MarketDistanceMissing)).joinToString(" • ")
                        if (details.isNotBlank()) Text(details, style = MaterialTheme.typography.bodySmall)
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.End) {
                        Text(if (product.price > 0) money(product.price.toLong()) else stringResource(S.PcShowcaseCall),
                            color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleSmall)
                        if (product.price == cheapest && products.size > 1) Text(stringResource(S.CmpCheapestSuffix).trim(' ', '•', '·'),
                            color = AppTheme.colors.ok, style = MaterialTheme.typography.bodySmall)
                    }
                }
                HorizontalDivider()
            }
            if (other != null) item {
                OutlinedButton(onClick = { specs = true }, modifier = Modifier.fillMaxWidth()) { Text(stringResource(S.MarketSpecCompare)) }
            }
        }
        if (base.price > 1) item {
            val amount = wholeAmount(target)?.toLong()?.takeIf { it < base.price }
            val editable = alert !is AppResult.Loading && alert !is AppResult.Success
            if (showAlert && alert !is AppResult.Success) {
                OutlinedTextField(target, { if (it.length <= 15 && it.all(Char::isDigit)) target = it },
                    Modifier.fillMaxWidth(), label = { Text(stringResource(S.MarketAlertTarget)) },
                    enabled = editable, singleLine = true, isError = target.isNotBlank() && amount == null)
                Text(stringResource(S.MarketAlertHelp), style = MaterialTheme.typography.bodySmall)
                if (alert is AppResult.Error) Text(stringResource(S.UnknownError), color = MaterialTheme.colorScheme.error)
            }
            if (alert is AppResult.Loading) LinearProgressIndicator(Modifier.fillMaxWidth())
            if (alert is AppResult.Success) Text(stringResource(S.CapCommonActionSaved), color = AppTheme.colors.ok)
            else ActionButton(onClick = { if (!showAlert) showAlert = true else amount?.let { save(base, it) } },
                modifier = Modifier.fillMaxWidth(), enabled = editable && (!showAlert || amount != null)) {
                Text(stringResource(S.FeatPriceAlert))
            }
        }
    }
}

@Composable
internal fun SpecificationTable(left: Product, right: Product, different: Boolean) {
    val extra = (left.specifications + right.specifications).filter { it.key.isNotBlank() }.distinctBy { it.key }
    val properties = listOf(S.MarketCondition, S.ApCategory, S.MarketInventoryQty, S.Price, S.ApDescription).map {
        stringResource(it)
    } + extra.map { it.label }
    @Composable fun condition(p: Product) = stringResource(when (p.condition) {
        "USED" -> S.VendorConditionUsed
        "REFURBISHED" -> S.PdConditionRefurbished
        else -> S.VendorConditionNew
    })
    @Composable fun values(p: Product) = listOf(condition(p), p.categoryName, p.stock.toFaDigits(),
        if (p.price > 0) money(p.price.toLong()) else null, p.description) +
        extra.map { key -> p.specifications.firstOrNull { it.key == key.key }?.value }
    val a = values(left)
    val b = values(right)
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            for (item in listOf(left, right)) Column(Modifier.weight(1f)) {
                MarketImage(item.imageUrl, Modifier.fillMaxWidth().height(115.dp))
                Text(item.name, style = MaterialTheme.typography.titleSmall)
                item.shopName?.let { Text(it, style = MaterialTheme.typography.bodySmall) }
            }
        }
        val visible = properties.indices.filter { (!different || a[it] != b[it]) && (a[it] != null || b[it] != null) }
        if (visible.isEmpty()) Text(stringResource(S.CapCommonEmpty))
        for (index in visible) {
            HorizontalDivider()
            Text(properties[index], style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                for (value in listOf(a[index], b[index])) Text(value ?: "—", Modifier.weight(1f),
                    style = MaterialTheme.typography.bodyMedium)
            }
        }
    }
}
