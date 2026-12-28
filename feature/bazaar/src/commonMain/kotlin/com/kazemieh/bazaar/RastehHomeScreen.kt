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
import androidx.compose.runtime.Composable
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
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.domain.interaction.Bookmark
import com.kazemieh.domain.marketplace.Product
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.flow.collectLatest
import org.koin.compose.viewmodel.koinViewModel

/**
 * خانهٔ v3 (design_handoff_final): سرچ + گریدِ راسته (۵ ستون) + تب‌های فروشگاه/محصول
 * + نشان‌شده‌ها + جدیدترین. در حالت دسکتاپ/وب (expanded) دوپنی با MasterDetailLayout.
 */
@Composable
fun RastehHomeScreen(
    navigateToRastehSearch: (rastehId: Long, rastehLabel: String, locationId: Long, locationName: String) -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToProduct: (Long) -> Unit,
    navigateToBookmarks: () -> Unit,
    navigateToSearch: () -> Unit,
    viewModel: RastehHomeViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val isExpanded = windowSizeClass().isExpanded

    LaunchedEffect(Unit) {
        viewModel.effect.collectLatest { effect ->
            when (effect) {
                is RastehHomeEffect.NavigateToRastehSearch ->
                    navigateToRastehSearch(effect.rastehId, effect.rastehLabel, effect.locationId, effect.locationName)
            }
        }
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
                    item { SearchField(onClick = navigateToSearch) }
                    item { SectionTitle(stringResource(Resources.String.HomeRastehsTitle)) }
                    item {
                        RastehGridSection(
                            state = state,
                            columns = 3,
                            onRastehClick = { viewModel.handleIntent(RastehHomeIntent.OnRastehClick(it)) },
                        )
                    }
                    if (shopBookmarks.isNotEmpty()) {
                        item {
                            Spacer(Modifier.height(8.dp))
                            SectionHeaderWithAll(title = stringResource(Resources.String.HomeBookmarksTitle), onAll = navigateToBookmarks)
                            LazyRow(
                                modifier = Modifier.fillMaxWidth(),
                                contentPadding = PaddingValues(horizontal = 16.dp),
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
                                contentPadding = PaddingValues(horizontal = 16.dp),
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
                            onSelect = { viewModel.handleIntent(RastehHomeIntent.OnHomeTab(it)) },
                        )
                    }
                    item { SectionTitle(stringResource(if (state.homeTab == HomeTab.SHOPS) Resources.String.HomeNewestShops else Resources.String.HomeNewestProducts)) }
                    newestItemsContent(
                        state = state,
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
            item { SearchField(onClick = navigateToSearch) }
            item { SectionTitle(stringResource(Resources.String.HomeRastehsTitle)) }
            item {
                RastehGridSection(
                    state = state,
                    columns = 5,
                    onRastehClick = { viewModel.handleIntent(RastehHomeIntent.OnRastehClick(it)) },
                )
            }
            item {
                Spacer(Modifier.height(12.dp))
                SegmentedTabs(
                    selected = state.homeTab,
                    onSelect = { viewModel.handleIntent(RastehHomeIntent.OnHomeTab(it)) },
                )
            }
            if (shopBookmarks.isNotEmpty()) {
                item {
                    SectionHeaderWithAll(title = stringResource(Resources.String.HomeBookmarksTitle), onAll = navigateToBookmarks)
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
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
                    SectionTitle(stringResource(Resources.String.HomeRecentTitle))
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        items(state.recentProducts, key = { "rv-${it.id}" }) { product ->
                            RecentlyViewedChip(product = product, onClick = { navigateToProduct(product.id) })
                        }
                    }
                }
            }
            item { SectionTitle(stringResource(if (state.homeTab == HomeTab.SHOPS) Resources.String.HomeNewestShops else Resources.String.HomeNewestProducts)) }
            newestItemsContent(
                state = state,
                navigateToShop = navigateToShop,
                navigateToProduct = navigateToProduct,
            )
        }
    }

    val sheetRasteh = state.sheetRasteh
    if (sheetRasteh != null) {
        LocationPickerSheet(
            rastehLabel = sheetRasteh.label,
            locations = state.locations,
            onDismiss = { viewModel.handleIntent(RastehHomeIntent.DismissSheet) },
            onLocationClick = { viewModel.handleIntent(RastehHomeIntent.OnLocationClick(it)) },
        )
    }
}

@Composable
private fun RastehGridSection(
    state: RastehHomeState,
    columns: Int,
    onRastehClick: (com.kazemieh.domain.marketplace.Rasteh) -> Unit,
) {
    when (val rastehs = state.rastehs) {
        is AppResult.Loading -> CenterBox(90) { CircularProgressIndicator() }
        is AppResult.Error -> CenterBox(90) {
            Text(stringResource(Resources.String.HomeRastehsError), color = MaterialTheme.colorScheme.error, fontSize = FontSize.REGULAR)
        }
        is AppResult.Success -> {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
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
    state: RastehHomeState,
    navigateToShop: (Long) -> Unit,
    navigateToProduct: (Long) -> Unit,
) {
    if (state.homeTab == HomeTab.SHOPS) {
        when (val shops = state.newestShops) {
            is AppResult.Loading -> item { CenterBox(80) { CircularProgressIndicator() } }
            is AppResult.Error -> item { PadText(stringResource(Resources.String.HomeShopsError)) }
            is AppResult.Success -> {
                if (shops.data.isEmpty()) item { PadText(stringResource(Resources.String.HomeShopsEmpty)) }
                else items(shops.data, key = { "s-${it.id}" }) { shop ->
                    Box(modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp)) {
                        ShopCard(shop = shop, onClick = { navigateToShop(shop.id) })
                    }
                }
            }
        }
    } else {
        when (val products = state.newestProducts) {
            is AppResult.Loading -> item { CenterBox(80) { CircularProgressIndicator() } }
            is AppResult.Error -> item { PadText(stringResource(Resources.String.HomeProductsError)) }
            is AppResult.Success -> {
                if (products.data.isEmpty()) item { PadText(stringResource(Resources.String.HomeProductsEmpty)) }
                else items(products.data.chunked(2), key = { row -> "p-${row.first().id}" }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { product ->
                            Box(modifier = Modifier.weight(1f)) {
                                ProductCard(product = product, onClick = { navigateToProduct(product.id) })
                            }
                        }
                        if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchField(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp)
            .clip(RoundedCornerShape(11.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(horizontal = 13.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Icon(
            painter = painterResource(Resources.Icon.Search),
            contentDescription = stringResource(Resources.String.HomeSearchCd),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp),
        )
        Text(
            text = stringResource(Resources.String.HomeSearchPlaceholder),
            fontSize = FontSize.REGULAR,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun SegmentedTabs(selected: HomeTab, onSelect: (HomeTab) -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .padding(3.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        HomeTab.entries.forEach { tab ->
            val isSel = tab == selected
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(8.dp))
                    .background(if (isSel) MaterialTheme.colorScheme.surface else Color.Transparent)
                    .clickable { onSelect(tab) }
                    .padding(vertical = 9.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = stringResource(if (tab == HomeTab.SHOPS) Resources.String.HomeTabShops else Resources.String.HomeTabProducts),
                    fontSize = FontSize.SMALL,
                    fontWeight = FontWeight.Bold,
                    color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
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
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        fontSize = FontSize.EXTRA_REGULAR,
        fontWeight = FontWeight.Bold,
        color = MaterialTheme.colorScheme.onSurface,
    )
}

@Composable
private fun SectionHeaderWithAll(title: String, onAll: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, modifier = Modifier.weight(1f), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Row(modifier = Modifier.clickable(onClick = onAll), verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Resources.String.HomeSeeAll), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.primary)
            Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun PadText(text: String) {
    Text(text, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL)
}

@Composable
private fun CenterBox(heightDp: Int, content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxWidth().height(heightDp.dp), contentAlignment = Alignment.Center) { content() }
}
