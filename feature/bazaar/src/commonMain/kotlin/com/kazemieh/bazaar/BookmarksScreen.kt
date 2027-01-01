package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.progressSemantics
import androidx.compose.material.icons.filled.Bookmark
import androidx.compose.material3.Button
import androidx.compose.material3.TextButton
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.kazemieh.bazaar.component.MarketImage
import com.kazemieh.designsystem.SegmentedControl
import com.kazemieh.domain.interaction.Bookmark
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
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
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** نشان‌شده‌ها (bookmarks) · فروشگاه/کالا. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BookmarksScreen(
    navigateBack: () -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToProduct: (Long) -> Unit,
    navigateToPriceAlerts: () -> Unit,
    viewModel: BookmarksViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.BmTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack))
                    }
                },
            )
        },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding)) {
            BookmarkContent(state, viewModel::load, viewModel::remove, navigateBack, navigateToShop,
                navigateToProduct, navigateToPriceAlerts)
        }
    }
}

@Composable
internal fun BookmarkContent(
    state: AppResult<List<Bookmark>>, retry: () -> Unit, remove: (Long) -> Unit,
    browse: () -> Unit, shop: (Long) -> Unit, product: (Long) -> Unit, alerts: () -> Unit,
) {
    var tab by rememberSaveable { mutableStateOf(HomeTab.PRODUCTS) }
    Column(Modifier.fillMaxSize().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
        SegmentedControl(HomeTab.entries, tab, {
            stringResource(if (it == HomeTab.PRODUCTS) Resources.String.HomeTabProducts else Resources.String.HomeTabShops)
        }, { tab = it })
        when (state) {
            AppResult.Loading -> BookmarkLoading(tab == HomeTab.PRODUCTS)
            is AppResult.Error -> StatusMessage(stringResource(Resources.String.BmLoadError), retry)
            is AppResult.Success -> {
                val products = tab == HomeTab.PRODUCTS
                val entries = state.data.filter { (it.productId != null) == products }
                if (entries.isEmpty()) {
                    LazyColumn(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(14.dp), contentPadding = PaddingValues(vertical = 24.dp)) {
                        item { Icon(Icons.Default.Bookmark, null, Modifier.size(48.dp), tint = MaterialTheme.colorScheme.primary) }
                        item { Text(stringResource(Resources.String.BmEmpty), style = MaterialTheme.typography.titleMedium) }
                        item { Text(stringResource(if (products) Resources.String.BookmarkEmptyProducts else Resources.String.BookmarkEmptyShops)) }
                        item { Button(onClick = browse) { Text(stringResource(Resources.String.BookmarkBrowseMarket)) } }
                    }
                } else {
                    LazyVerticalGrid(columns = GridCells.Fixed(if (products) 2 else 1), modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(16.dp),
                        contentPadding = PaddingValues(bottom = 16.dp)) {
                        items(entries, key = { it.id }) { entry ->
                            Column(Modifier.fillMaxWidth().clickable(enabled = entry.productId != null || entry.shopId != null) {
                                entry.productId?.let(product) ?: entry.shopId?.let(shop)
                            }) {
                                MarketImage(entry.imageUrl, Modifier.fillMaxWidth().height(if (products) 166.dp else 110.dp), !products)
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Column(Modifier.weight(1f)) {
                                        Text(entry.productName ?: entry.shopName ?: stringResource(Resources.String.BmFallback),
                                            style = MaterialTheme.typography.titleSmall)
                                        entry.productPrice?.takeIf { it > 0 }?.let {
                                            Text(money(it), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                                        }
                                    }
                                    IconButton(onClick = { remove(entry.id) }) {
                                        Icon(Icons.Default.Bookmark, stringResource(Resources.String.PaDelete),
                                            tint = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                    if (products) TextButton(onClick = alerts, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                        Text(stringResource(Resources.String.FeatPriceAlert))
                    }
                }
            }
        }
    }
}

@Composable
private fun BookmarkLoading(products: Boolean) {
    val surface = MaterialTheme.colorScheme.surfaceVariant
    LazyVerticalGrid(GridCells.Fixed(if (products) 2 else 1), Modifier.fillMaxSize().progressSemantics(),
        horizontalArrangement = Arrangement.spacedBy(12.dp), verticalArrangement = Arrangement.spacedBy(18.dp)) {
        items(if (products) 6 else 3) {
            Column(verticalArrangement = Arrangement.spacedBy(9.dp)) {
                for ((fraction, height) in listOf(1f to (if (products) 166 else 110), 0.8f to 15, 0.53f to 14)) {
                    Spacer(Modifier.fillMaxWidth(fraction).height(height.dp).background(surface, RoundedCornerShape(14.dp)))
                }
            }
        }
    }
}
