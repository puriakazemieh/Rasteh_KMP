package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import com.kazemieh.common.util.toFaDigits
import androidx.compose.runtime.Composable
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.IconButton
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.kazemieh.designsystem.SegmentedControl
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.LocationPickerSheet
import com.kazemieh.bazaar.component.ProductCard
import com.kazemieh.bazaar.component.RastehCard
import com.kazemieh.bazaar.component.ShopCard
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.windowSizeClass
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.domain.interaction.Bookmark
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.viewmodel.koinViewModel

@Composable
fun RastehHomeScreen(
    navigateToRastehSearch: (rastehId: Long, rastehLabel: String, locationId: Long, locationName: String) -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToProduct: (Long) -> Unit,
    navigateToBookmarks: () -> Unit,
    navigateToSearch: () -> Unit,
    viewModel: RastehHomeViewModel = koinViewModel(),
    stories: @Composable () -> Unit = {},
) {
    val state by viewModel.state.collectAsState()

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is RastehHomeEffect.NavigateToRastehSearch ->
                    navigateToRastehSearch(effect.rastehId, effect.rastehLabel, effect.locationId, effect.locationName)
            }
        }
    }

    HomeContent(
        state, viewModel::handleIntent, viewModel::loadNewest,
        navigateToShop, navigateToProduct, navigateToBookmarks, navigateToSearch, stories,
    )
}

@Composable
internal fun HomeContent(
    state: RastehHomeState,
    onIntent: (RastehHomeIntent) -> Unit,
    reloadNewest: () -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToProduct: (Long) -> Unit,
    navigateToBookmarks: () -> Unit,
    navigateToSearch: () -> Unit,
    stories: @Composable () -> Unit = {},
) {
    val isExpanded = windowSizeClass().isExpanded
    var filtersOpen by rememberSaveable { mutableStateOf(false) }
    if (filtersOpen) {
        ProductFilterSheet(state.productFilters ?: ProductFilters(), dismiss = { filtersOpen = false }) {
            filtersOpen = false
            onIntent(RastehHomeIntent.FilterProducts(it.takeUnless { value -> value == ProductFilters() }))
        }
    }
    var cityPicker by rememberSaveable { mutableStateOf(false) }
    var cityCatalog by rememberSaveable { mutableStateOf(false) }
    if (cityPicker) {
        LaunchedEffect(Unit) { onIntent(RastehHomeIntent.LoadCities) }
        MarketCitySheet(state.cities, state.city, { cityPicker = false },
            retry = { onIntent(RastehHomeIntent.LoadCities) },
            choose = { city ->
                onIntent(RastehHomeIntent.PickCity(city))
                cityPicker = false
                cityCatalog = city != null
            }
        )
    }
    if (cityCatalog) {
        CityCatalogSheet(state.city, state.homeTab) { cityCatalog = false }
    }
    val latestTitle: @Composable () -> Unit = {
        val shops = state.homeTab == HomeTab.SHOPS
        if (!shops && state.productFilters != null) SectionTitle(stringResource(Resources.String.HomeTabProducts))
        else SectionHeaderWithAll(
            title = stringResource(if (shops) Resources.String.HomeNewestShops else Resources.String.HomeNewestProducts),
            onAll = { cityCatalog = true },
        )
    }
    val cityTitle: @Composable () -> Unit = {
        MarketCityHeader(state.city, onPick = { cityPicker = true }, onBrowse = { cityCatalog = true })
    }
    val shopBookmarks = state.bookmarks.filter { it.shopId != null }

    if (isExpanded) {
        MasterDetailLayout(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            showDetailOnCompact = false,
            listPane = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(bottom = 24.dp),
                ) {
                    item { SearchField(navigateToSearch) { filtersOpen = true } }
                    item { cityTitle() }
                    item(key = "home-stories") { stories() }
                    item {
                        RastehGridSection(
                            state = state,
                            onRetry = { onIntent(RastehHomeIntent.LoadRastehs) },
                            columns = 3,
                            onRastehClick = { onIntent(RastehHomeIntent.OnRastehClick(it)) },
                        )
                    }
                    if (shopBookmarks.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            SectionHeaderWithAll(title = stringResource(Resources.String.HomeBookmarksTitle), onAll = navigateToBookmarks)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(shopBookmarks, key = { "bm-${it.id}" }) { bm ->
                                    BookmarkChip(bm = bm, onClick = { bm.shopId?.let(navigateToShop) })
                                }
                            }
                        }
                    }
                    if (state.recentProducts.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            SectionTitle(stringResource(Resources.String.HomeRecentTitle))
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 18.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(state.recentProducts, key = { "rv-${it.id}" }) { product ->
                                    RecentlyViewedChip(product = product, onClick = { navigateToProduct(product.id) })
                                }
                            }
                        }
                    }
                }
            },
            detailPane = {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(top = 10.dp, bottom = 24.dp),
                ) {
                    item {
                        SegmentedTabs(
                            selected = state.homeTab,
                            onSelect = { onIntent(RastehHomeIntent.OnHomeTab(it)) },
                        )
                    }
                    item { latestTitle() }
                    newestItemsContent(
                        onIntent = onIntent,
                        state = state,
                        onRetry = reloadNewest,
                        navigateToShop = navigateToShop,
                        navigateToProduct = navigateToProduct,
                    )
                }
            },
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background),
            contentPadding = PaddingValues(bottom = 24.dp),
        ) {
            item { SearchField(navigateToSearch) { filtersOpen = true } }
            item { cityTitle() }
            item(key = "home-stories") { stories() }
            item {
                RastehGridSection(
                    state = state,
                    onRetry = { onIntent(RastehHomeIntent.LoadRastehs) },
                    columns = if (windowSizeClass().widthDp < 350.dp) 4 else 5,
                    onRastehClick = { onIntent(RastehHomeIntent.OnRastehClick(it)) },
                )
            }
            item {
                Spacer(Modifier.height(12.dp))
                SegmentedTabs(
                    selected = state.homeTab,
                    onSelect = { onIntent(RastehHomeIntent.OnHomeTab(it)) },
                )
            }
            if (state.homeTab == HomeTab.SHOPS && shopBookmarks.isNotEmpty()) {
                item {
                    SectionHeaderWithAll(title = stringResource(Resources.String.HomeBookmarksTitle), onAll = navigateToBookmarks)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(shopBookmarks, key = { "bm-${it.id}" }) { bm ->
                            BookmarkChip(bm = bm, onClick = { bm.shopId?.let(navigateToShop) })
                        }
                    }
                }
            }
            if (state.homeTab == HomeTab.PRODUCTS && state.recentProducts.isNotEmpty()) {
                item {
                    SectionTitle(stringResource(Resources.String.HomeRecentTitle))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 18.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.recentProducts, key = { "rv-${it.id}" }) { product ->
                            RecentlyViewedChip(product = product, onClick = { navigateToProduct(product.id) })
                        }
                    }
                }
            }
            item { latestTitle() }
            newestItemsContent(
                onIntent = onIntent,
                state = state,
                onRetry = reloadNewest,
                navigateToShop = navigateToShop,
                navigateToProduct = navigateToProduct,
            )
        }
    }

    val sheetRasteh = state.sheetRasteh
    if (sheetRasteh != null) {
        LocationPickerSheet(
            rastehLabel = listOfNotNull(sheetRasteh.label, state.city?.name).joinToString(" · "),
            locations = state.locations,
            onRetry = { onIntent(RastehHomeIntent.OnRastehClick(sheetRasteh)) },
            onDismiss = { onIntent(RastehHomeIntent.DismissSheet) },
            onLocationClick = { onIntent(RastehHomeIntent.OnLocationClick(it)) },
        )
    }
}

@Composable
private fun RastehGridSection(
    state: RastehHomeState,
    onRetry: () -> Unit,
    columns: Int,
    onRastehClick: (com.kazemieh.domain.marketplace.Rasteh) -> Unit,
) {
    when (val rastehs = state.rastehs) {
        is AppResult.Loading -> CenterBox(90) { CircularProgressIndicator() }
        is AppResult.Error -> StatusMessage(stringResource(Resources.String.HomeRastehsError), onRetry)
        is AppResult.Success -> {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rastehs.data.chunked(columns).forEach { rowItems ->
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        rowItems.forEach { rasteh ->
                            Box(modifier = Modifier.weight(1f)) {
                                RastehCard(
                                    rasteh = rasteh,
                                    onClick = { onRastehClick(rasteh) },
                                )
                            }
                        }
                        repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

private fun androidx.compose.foundation.lazy.LazyListScope.newestItemsContent(
    onIntent: (RastehHomeIntent) -> Unit,
    state: RastehHomeState,
    onRetry: () -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToProduct: (Long) -> Unit,
) {
    if (state.homeTab == HomeTab.SHOPS) {
        when (val shops = state.newestShops) {
            is AppResult.Loading -> item { CenterBox(80) { CircularProgressIndicator() } }
            is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.HomeShopsError), onRetry) }
            is AppResult.Success -> {
                if (shops.data.isEmpty()) item { PadText(stringResource(Resources.String.HomeShopsEmpty)) }
                else items(shops.data, key = { "s-${it.id}" }) { shop ->
                    Box(modifier = Modifier.padding(horizontal = 18.dp, vertical = 6.dp)) {
                        ShopCard(shop = shop, onClick = { navigateToShop(shop.id) })
                    }
                }
            }
        }
    } else {
        if (state.bookmarkFailed) item { StatusMessage(stringResource(Resources.String.VmBookmarkError)) }
        if (state.productFilters != null) item {
            androidx.compose.material3.TextButton(
                onClick = { onIntent(RastehHomeIntent.FilterProducts(null)) },
                modifier = Modifier.padding(horizontal = 12.dp),
            ) {
                Text(stringResource(Resources.String.ProductFilters) + " ×")
            }
        }
        when (val products = state.newestProducts) {
            is AppResult.Loading -> item { CenterBox(80) { CircularProgressIndicator() } }
            is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.HomeProductsError), onRetry) }
            is AppResult.Success -> {
                if (products.data.isEmpty()) item { PadText(stringResource(Resources.String.HomeProductsEmpty)) }
                else items(products.data.chunked(2), key = { row -> "p-${row.first().id}" }) { rowItems ->
                    val related = if (state.productFilters == null && products.data.first().id == rowItems.first().id) {
                        val shops = (state.newestShops as? AppResult.Success)?.data.orEmpty()
                        rowItems.firstNotNullOfOrNull { product -> shops.find { it.id == product.shopId } }
                    } else null
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        rowItems.forEach { product ->
                            Box(modifier = Modifier.weight(1f)) {
                                ProductCard(
                                    product = product,
                                    onClick = { navigateToProduct(product.id) },
                                    bookmarked = state.bookmarks.any { it.productId == product.id },
                                    bookmarkBusy = product.id in state.bookmarkPending,
                                    onBookmark = { onIntent(RastehHomeIntent.ToggleProductBookmark(product.id)) },
                                )
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                    if (related != null) {
                        Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp)) {
                            androidx.compose.material3.HorizontalDivider()
                            Row(Modifier.fillMaxWidth().clickable { navigateToShop(related.id) }.padding(vertical = 16.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                com.kazemieh.bazaar.component.MarketImage(related.logoUrl ?: related.coverUrl, Modifier.size(54.dp), store = true)
                                Column(Modifier.weight(1f)) {
                                    Text(related.name, style = MaterialTheme.typography.titleSmall)
                                    val info = listOfNotNull(related.locationName, related.rating.takeIf { related.reviewsCount > 0 }?.toString()?.toFaDigits())
                                    if (info.isNotEmpty()) Text(info.joinToString(" • "), style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                                Text(stringResource(Resources.String.OffView), color = MaterialTheme.colorScheme.primary)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(onClick: () -> Unit, onFilter: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 18.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(15.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .heightIn(min = 50.dp).padding(start = 14.dp, end = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Icon(
            painter = painterResource(Resources.Icon.Search),
            contentDescription = stringResource(Resources.String.HomeSearchCd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            modifier = Modifier.weight(1f),
            text = stringResource(Resources.String.HomeSearchPlaceholder),
            fontSize = FontSize.REGULAR,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        IconButton(onClick = onFilter) {
            Icon(Icons.Default.Tune, stringResource(Resources.String.ProductFilters), tint = MaterialTheme.colorScheme.primary)
        }
    }
}

@Composable
private fun SegmentedTabs(selected: HomeTab, onSelect: (HomeTab) -> Unit) {
    SegmentedControl(
        options = HomeTab.entries,
        selected = selected,
        label = { stringResource(if (it == HomeTab.SHOPS) Resources.String.HomeTabShops else Resources.String.HomeTabProducts) },
        onSelect = onSelect,
        modifier = Modifier.padding(horizontal = 18.dp),
    )
}

@Composable
private fun BookmarkChip(bm: Bookmark, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(64.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(58.dp).clip(CircleShape).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Resources.Icon.StorePin),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(26.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = bm.shopName ?: stringResource(Resources.String.LegacyShopTitle),
            fontSize = FontSize.EXTRA_SMALL,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
    }
}

@Composable
private fun RecentlyViewedChip(product: Product, onClick: () -> Unit) {
    Column(
        modifier = Modifier.width(96.dp).clickable(onClick = onClick),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(80.dp).clip(RoundedCornerShape(14.dp)).background(MaterialTheme.colorScheme.primaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(Resources.Icon.Orders),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(Modifier.height(4.dp))
        Text(
            text = product.name,
            fontSize = FontSize.EXTRA_SMALL,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
        Text(
            text = stringResource(Resources.String.VendorPriceTomanFormat, product.price.toLong().toFaPrice()),
            fontSize = FontSize.EXTRA_SMALL,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary,
            maxLines = 1,
        )
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp, vertical = 8.dp),
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SectionHeaderWithAll(title: String, onAll: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Row(modifier = Modifier.sizeIn(minHeight = 48.dp, minWidth = 48.dp).clickable(onClick = onAll), horizontalArrangement = Arrangement.End, verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Resources.String.HomeSeeAll), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.primary)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun PadText(text: String) {
    Text(text, modifier = Modifier.padding(horizontal = 18.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL)
}

@Composable
private fun CenterBox(heightDp: Int, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(heightDp.dp), contentAlignment = Alignment.Center) { content() }
}
