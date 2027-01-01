package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Spacer
import com.kazemieh.bazaar.component.ProductCard
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.designsystem.StatusMessage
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.ShopCard
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.RastehPriceFormatter
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.windowSizeClass
import com.kazemieh.domain.marketplace.Shop
import com.kazemieh.domain.search.CanonicalSearchResult
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** جست‌وجوی فروشگاه‌ها و محصولات (تب جست‌وجو) با پشتیبانی از ranking reasons، تازگی موجودی و دوپنِ دسکتاپ/وب. */
@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SearchScreen(
    navigateToProduct: (Long) -> Unit,
    navigateToShop: (Long) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
    pricing: PriceHistoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val isExpanded = windowSizeClass().isExpanded
    var selectedCanonical by remember { mutableStateOf<CanonicalSearchResult?>(null) }
    var selectedShop by remember { mutableStateOf<Shop?>(null) }

    if (!isExpanded) selectedCanonical?.let { result ->
        ModalBottomSheet(onDismissRequest = { selectedCanonical = null }) {
            LazyColumn(contentPadding = PaddingValues(18.dp)) {
                item {
                    CanonicalSearchResultCard(result)
                    result.legacyShopId?.takeIf { it > 0 }?.let { id ->
                        Button(onClick = { selectedCanonical = null; navigateToShop(id) }) {
                            Text(stringResource(Resources.String.SearchOpenShop))
                        }
                    }
                }
            }
        }
    }

    var showPrices by rememberSaveable { mutableStateOf(false) }
    var showLocal by rememberSaveable { mutableStateOf(false) }
    var manualArea by rememberSaveable { mutableStateOf(false) }
    var locating by remember { mutableStateOf(false) }
    var locationIssue by remember { mutableStateOf<MarketLocationResult?>(null) }
    val getPosition = rememberMarketLocation { result ->
        if (showLocal && locating) {
            locating = false
            locationIssue = result.takeUnless { it is MarketLocationResult.Located }
            if (result is MarketLocationResult.Located) viewModel.filterLocalFeed(point = result.point)
            else { manualArea = true; viewModel.loadFilterReferences() }
        }
    }
    if (showPrices) {
        ModalBottomSheet(onDismissRequest = { showPrices = false }) {
            PriceComparisonScreen(pricing)
        }
    } else if (showLocal) {
        ModalBottomSheet(onDismissRequest = { showLocal = false; manualArea = false; locating = false }) {
            LocalDiscoveryFeedScreen(
                feedItems = (state.localFeed as? AppResult.Success)?.data.orEmpty(),
                onOpenOffer = { pricing.load(it.offerId, it.productId); showPrices = true },
                controls = {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { locating = true; getPosition() }, enabled = !locating) {
                            Text(stringResource(if (locating) Resources.String.MarketLocatePending else Resources.String.MarketUseLocation))
                        }
                        TextButton(onClick = { locating = false; manualArea = true; viewModel.loadFilterReferences() }) { Text(stringResource(Resources.String.MarketManualArea)) }
                    }
                    state.marketArea?.let { Text(it.label) }
                    state.marketCity?.let { Text(it.name) }
                    if (state.marketPoint != null) Text(stringResource(Resources.String.MarketLocationActive))
                    if (locationIssue != null) Text(stringResource(if (locationIssue == MarketLocationResult.Denied)
                        Resources.String.MarketLocationDenied else Resources.String.MarketLocationMissing))
                    if (state.marketArea != null || state.marketPoint != null || state.marketCity != null) TextButton(onClick = {
                        locating = false
                        locationIssue = null
                        viewModel.filterLocalFeed()
                    }) { Text(stringResource(Resources.String.ExchangeAll)) }
                    when (val feed = state.localFeed) {
                        AppResult.Loading -> LinearProgressIndicator(Modifier.fillMaxWidth())
                        is AppResult.Error -> StatusMessage(stringResource(Resources.String.SearchError), viewModel::loadLocalFeed)
                        is AppResult.Success -> if (feed.data.isEmpty()) StatusMessage(stringResource(Resources.String.CapCommonEmpty))
                    }
                },
            )
        }
        if (manualArea) MarketNeighborhoodPicker(
            listOfNotNull(state.marketArea), city = state.marketArea?.cityId ?: state.marketCity?.id,
            multi = false, close = { manualArea = false },
            cities = (state.filterCities as? AppResult.Success)?.data.orEmpty(),
            useCity = { chosen ->
                locationIssue = null
                viewModel.filterLocalFeed(city = chosen)
                manualArea = false
            },
            apply = { selected ->
                locationIssue = null
                viewModel.filterLocalFeed(area = selected.singleOrNull())
                manualArea = false
            })
    }
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    if (filtersOpen) {
        ProductFilterSheet(state.filters ?: ProductFilters(), dismiss = { filtersOpen = false },
            cities = state.filterCities, categories = state.filterCategories, retry = viewModel::loadFilterReferences) {
            filtersOpen = false
            selectedShop = null
            selectedCanonical = null
            viewModel.applyFilters(it)
        }
    }
    var showSaved by rememberSaveable { mutableStateOf(false) }
    if (showSaved) {
        ModalBottomSheet(onDismissRequest = { showSaved = false }) {
            SavedQueries(state, viewModel) { savedQuery ->
                showSaved = false
                selectedCanonical = null
                selectedShop = null
                viewModel.openSaved(savedQuery)
            }
        }
    }

    val listPaneContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            TextField(
                value = state.query,
                onValueChange = viewModel::onQuery,
                modifier = Modifier.fillMaxWidth().padding(start = 18.dp, end = 18.dp, top = 12.dp).clip(RoundedCornerShape(15.dp)),
                placeholder = { Text(stringResource(Resources.String.HomeSearchPlaceholder), fontSize = FontSize.REGULAR) },
                leadingIcon = { Icon(painterResource(Resources.Icon.Search), contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(20.dp)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    selectedCanonical = null
                    selectedShop = null
                    viewModel.search()
                }),
                colors = TextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                    focusedIndicatorColor = Color.Transparent,
                    unfocusedIndicatorColor = Color.Transparent,
                    disabledIndicatorColor = Color.Transparent,
                ),
            )

            Row(
                modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()).padding(horizontal = 18.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = state.filters != null,
                    onClick = { filtersOpen = true; viewModel.loadFilterReferences() },
                    label = { Text(stringResource(Resources.String.ProductFilters)) },
                )
                if (state.filters != null) {
                    TextButton(onClick = { viewModel.applyFilters(null) }) { Text(stringResource(Resources.String.Cancel)) }
                } else FilterChip(
                    selected = state.freshOnly,
                    onClick = {
                        viewModel.onFreshOnly(!state.freshOnly)
                        if (state.query.isNotBlank()) viewModel.search()
                    },
                    label = { Text(stringResource(Resources.String.SearchFreshOnly), fontSize = FontSize.SMALL) },
                )
                TextButton(onClick = { showLocal = true; viewModel.loadLocalFeed() }) {
                    Text(stringResource(Resources.String.LocalProducts))
                }
                TextButton(onClick = { showSaved = true; viewModel.loadSaved(); viewModel.loadFilterReferences() }) {
                    Text(stringResource(Resources.String.CapDiscoverySavedTitle), fontSize = FontSize.SMALL)
                }
                if (state.normalizedQuery.isNotBlank() && state.normalizedQuery != state.query.trim()) {
                    Text(
                        text = stringResource(Resources.String.SearchForFormat, state.normalizedQuery),
                        fontSize = FontSize.SMALL,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                if (state.filters != null) {
                    when (val products = state.products) {
                        AppResult.Loading -> Center { CircularProgressIndicator() }
                        is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.SearchError)) { viewModel.search() } }
                        is AppResult.Success -> if (products.data.isEmpty()) {
                            StatusMessage(stringResource(Resources.String.SearchNoResults))
                        } else LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            items(products.data.chunked(2), key = { it.first().id }) { row ->
                                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                    row.forEach { product ->
                                        ProductCard(product, Modifier.weight(1f), onClick = { navigateToProduct(product.id) })
                                    }
                                    if (row.size == 1) Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                    }
                } else when (val canonical = state.canonicalResults) {
                    is AppResult.Loading -> Center { CircularProgressIndicator() }
                    is AppResult.Success -> {
                        val page = canonical.data
                        if (page.zeroResult) {
                            Column(
                                modifier = Modifier.fillMaxSize().padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(stringResource(Resources.String.SearchNoResults), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR)
                                page.suggestions.forEach { suggestion ->
                                    Text(
                                        text = "• $suggestion",
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontSize = FontSize.SMALL,
                                        modifier = Modifier.padding(top = 4.dp),
                                    )
                                }
                            }
                        } else {
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(page.items, key = { it.id }) { item ->
                                    CanonicalSearchResultCard(
                                        item = item,
                                        onClick = if (item.entityType == com.kazemieh.domain.search.SearchEntityType.PRODUCT) {
                                            {
                                                pricing.load(item.id)
                                                showPrices = true
                                            }
                                        } else {
                                            {
                                                selectedShop = null
                                                selectedCanonical = item
                                            }
                                        },
                                    )
                                }
                                if (page.totalPages > 1) {
                                    item(key = "pagination") {
                                        Row(
                                            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically,
                                        ) {
                                            TextButton(
                                                enabled = page.page > 0,
                                                onClick = { viewModel.search(page.page - 1) },
                                            ) { Text(stringResource(Resources.String.SearchPrevPage)) }
                                            Text(
                                                text = stringResource(Resources.String.SearchPageOfFormat, page.page + 1, page.totalPages),
                                                fontSize = FontSize.SMALL,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            )
                                            TextButton(
                                                enabled = page.page + 1 < page.totalPages,
                                                onClick = { viewModel.search(page.page + 1) },
                                            ) { Text(stringResource(Resources.String.SearchNextPage)) }
                                        }
                                    }
                                }
                            }
                        }
                    }
                    else -> LegacyShopSearchResults(
                        onRetry = { viewModel.search() },
                        state = state,
                        navigateToShop = { shopId ->
                            if (isExpanded) {
                                val shop = (state.results as? AppResult.Success)?.data?.firstOrNull { it.id == shopId }
                                if (shop != null) {
                                    selectedCanonical = null
                                    selectedShop = shop
                                } else {
                                    navigateToShop(shopId)
                                }
                            } else {
                                navigateToShop(shopId)
                            }
                        },
                    )
                }
            }
        }
    }

    MasterDetailLayout(
        modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
        showDetailOnCompact = false,
        listPane = listPaneContent,
        detailPane = {
            val activeCanonical = selectedCanonical
            val activeShop = selectedShop
            when {
                activeCanonical != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        CanonicalSearchResultCard(item = activeCanonical)
                        activeCanonical.legacyShopId?.takeIf { it > 0 }?.let { id ->
                            Button(onClick = { navigateToShop(id) }) {
                                Text(stringResource(Resources.String.SearchOpenShop))
                            }
                        }
                    }
                }
                activeShop != null -> {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ShopCard(shop = activeShop, onClick = { navigateToShop(activeShop.id) })
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            activeShop.category?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            activeShop.address?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurface) }
                            activeShop.phone?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurface) }
                            activeShop.about?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            Button(onClick = { navigateToShop(activeShop.id) }) {
                                Text(stringResource(Resources.String.SearchOpenShop))
                            }
                        }
                    }
                }
                else -> Center {
                    Text(
                        text = stringResource(Resources.String.SearchSelectHint),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = FontSize.REGULAR,
                    )
                }
            }
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CanonicalSearchResultCard(
    item: CanonicalSearchResult,
    onClick: (() -> Unit)? = null,
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .let { mod -> if (onClick != null) mod.clickable(onClick = onClick) else mod },
        shape = RoundedCornerShape(14.dp),
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(item.title, modifier = Modifier.weight(1f), fontWeight = FontWeight.Bold,
                    fontSize = FontSize.REGULAR, color = MaterialTheme.colorScheme.onSurface)
                if (item.sponsored) {
                    Text(stringResource(Resources.String.SearchSponsored), color = MaterialTheme.colorScheme.primary, fontSize = FontSize.SMALL)
                }
            }
            val statusSuffix = when {
                item.stale -> stringResource(Resources.String.SearchNeedsConfirm)
                item.verified -> stringResource(Resources.String.SearchVerifiedDot)
                else -> ""
            }
            Text(
                text = "${item.shopName}$statusSuffix",
                fontSize = FontSize.SMALL,
                color = if (item.stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (onClick == null) {
                item.distanceKm?.let { Text(stringResource(Resources.String.DistanceInKm, it.toString())) }
                item.lastConfirmedAt?.let { Text(stringResource(Resources.String.LastConfirmedTime, it)) }
            }
            item.priceMinorUnits?.let { price ->
                Text(
                    text = RastehPriceFormatter.format(price, item.currency),
                    fontWeight = FontWeight.SemiBold,
                    fontSize = FontSize.SMALL,
                    color = MaterialTheme.colorScheme.primary,
                )
            }
            if (item.rankingReasons.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.rankingReasons.forEach { reason ->
                        Text(
                            reason.labelFa, fontSize = FontSize.SMALL,
                            modifier = Modifier.padding(vertical = 4.dp)
                                .background(MaterialTheme.colorScheme.surface, RoundedCornerShape(10.dp))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegacyShopSearchResults(
    onRetry: () -> Unit,
    state: SearchState,
    navigateToShop: (Long) -> Unit,
) {
    when (val res = state.results) {
        null -> Center { Text(stringResource(Resources.String.SearchEnterQuery), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
        is AppResult.Loading -> Center { CircularProgressIndicator() }
        is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.SearchError), onRetry) }
        is AppResult.Success -> {
            if (res.data.isEmpty()) {
                Center { Text(stringResource(Resources.String.SearchNoResults), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(res.data, key = { it.id }) { shop ->
                        ShopCard(shop = shop, onClick = { navigateToShop(shop.id) })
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


@Composable
internal fun SavedQueries(state: SearchState, viewModel: SearchViewModel, open: (com.kazemieh.domain.discovery.SavedSearch) -> Unit) {
    LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        item { Text(stringResource(Resources.String.CapDiscoverySavedTitle), style = MaterialTheme.typography.titleMedium) }
        if (state.saveFailed) item { Text(stringResource(Resources.String.UnknownError), color = MaterialTheme.colorScheme.error) }
        when (val saved = state.saved) {
            null, AppResult.Loading -> item { CircularProgressIndicator() }
            is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.SearchError), viewModel::loadSaved) }
            is AppResult.Success -> {
                if (state.query.isNotBlank() && saved.data.none { it.queryNormalized == state.normalizedQuery && it.filters == state.savedMarketFilters() }) {
                    item {
                        com.kazemieh.designsystem.ActionButton(viewModel::saveQuery, Modifier.fillMaxWidth(), !state.saving) {
                            Text(stringResource(Resources.String.SaveSearchQuery) + " «" + state.query + "»")
                        }
                        Text(stringResource(Resources.String.MarketFiltersSaved), style = MaterialTheme.typography.bodySmall)
                    }
                }
                if (saved.data.isEmpty()) item { StatusMessage(stringResource(Resources.String.CapCommonEmpty)) }
                items(saved.data, key = { it.id }) { savedQuery ->
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        TextButton(modifier = Modifier.weight(1f), onClick = {
                            open(savedQuery)
                        }) {
                            Column {
                                Text(savedQuery.queryRaw)
                                val labels = savedFilterLabels(savedQuery.filters, state)
                                if (labels.isNotEmpty()) Text(labels.joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                        TextButton(enabled = !state.saving, onClick = { viewModel.removeSaved(savedQuery.id) }) {
                            Text(stringResource(Resources.String.CapDiscoveryDelete), color = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}


@Composable
private fun savedFilterLabels(filters: com.kazemieh.common.discovery.SavedMarketFilters, state: SearchState): List<String> {
    val cities = (state.filterCities as? AppResult.Success)?.data.orEmpty()
    val categories = (state.filterCategories as? AppResult.Success)?.data.orEmpty()
    return listOfNotNull(
        cities.firstOrNull { it.id == filters.cityId }?.name,
        categories.firstOrNull { it.id == filters.categoryId }?.label,
        filters.minimum?.let { stringResource(Resources.String.MinProductPrice) + " " + money(it) },
        filters.maximum?.let { stringResource(Resources.String.MaxProductPrice) + " " + money(it) },
        filters.sort?.let { stringResource(when (it) {
            "cheapest" -> Resources.String.SortPriceAsc
            "expensive" -> Resources.String.SortPriceDesc
            else -> Resources.String.SortNewest
        }) },
        if (filters.neighborhoodIds.isNotEmpty()) stringResource(Resources.String.MarketNeighborhoods) + " " +
            com.kazemieh.designsystem.RastehNumberFormatter.toLocalizedDigits(filters.neighborhoodIds.size.toString()) else null,
        filters.condition?.let {
            stringResource(when (it) {
                "USED" -> Resources.String.VendorConditionUsed
                "REFURBISHED" -> Resources.String.PdConditionRefurbished
                else -> Resources.String.VendorConditionNew
            })
        },
        stringResource(Resources.String.SearchFreshOnly).takeIf { filters.freshOnly },
    )
}
