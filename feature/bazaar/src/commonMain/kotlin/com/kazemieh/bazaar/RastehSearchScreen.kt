package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Place
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.designsystem.SegmentedControl
import androidx.compose.foundation.layout.Spacer
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.bazaar.component.ProductCard
import com.kazemieh.bazaar.component.ShopCard
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.responsiveMaxWidth
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/**
 * جست‌وجوی درون‌محلی (rastehSearch v3): دو تبِ فروشگاه/محصول.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RastehSearchScreen(
    rastehId: Long,
    rastehLabel: String,
    locationId: Long,
    locationName: String,
    navigateBack: () -> Unit,
    navigateToShop: (Long) -> Unit,
    navigateToProduct: (Long) -> Unit,
    navigateToWayfind: (Long, String) -> Unit = { _, _ -> },
    viewModel: RastehSearchViewModel = koinViewModel(),
) {
    LaunchedEffect(locationId, rastehId) {
        viewModel.load(locationId, rastehId.takeIf { it > 0 })
    }
    val state by viewModel.state.collectAsState()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(text = rastehLabel, fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold)
                        Text(text = locationName, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack) {
                        Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack))
                    }
                },
                actions = {
                    IconButton(onClick = { navigateToWayfind(locationId, locationName) }) {
                        Icon(imageVector = Icons.Default.Place, contentDescription = stringResource(Resources.String.WfTitle))
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            SegmentedControl(
                options = HomeTab.entries,
                selected = state.tab,
                label = { stringResource(if (it == HomeTab.SHOPS) Resources.String.HomeTabShops else Resources.String.HomeTabProducts) },
                onSelect = viewModel::onTab,
                modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
            )

            Box(modifier = Modifier.fillMaxSize()) {
                if (state.tab == HomeTab.SHOPS) {
                    when (val s = state.shops) {
                        is AppResult.Loading -> Center { CircularProgressIndicator() }
                        is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.HomeShopsError)) { viewModel.load(locationId, rastehId.takeIf { it > 0 }) } }
                        is AppResult.Success -> {
                            if (s.data.isEmpty()) Center { Text(stringResource(Resources.String.RsEmptyShops), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
                            else LazyColumn(
                                modifier = Modifier.fillMaxSize().responsiveMaxWidth(),
                                contentPadding = PaddingValues(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(s.data, key = { it.id }) { shop -> ShopCard(shop = shop, onClick = { navigateToShop(shop.id) }) }
                            }
                        }
                    }
                } else {
                    when (val p = state.products) {
                        is AppResult.Loading -> Center { CircularProgressIndicator() }
                        is AppResult.Error -> Center { StatusMessage(stringResource(Resources.String.HomeProductsError)) { viewModel.load(locationId, rastehId.takeIf { it > 0 }) } }
                        is AppResult.Success -> {
                            if (p.data.isEmpty()) Center { Text(stringResource(Resources.String.RsEmptyProducts), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
                            else LazyColumn(
                                modifier = Modifier.fillMaxSize().responsiveMaxWidth(),
                                contentPadding = PaddingValues(18.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                items(p.data.chunked(2), key = { it.first().id }) { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                                        row.forEach { product ->
                                            ProductCard(product, Modifier.weight(1f), onClick = { navigateToProduct(product.id) })
                                        }
                                        if (row.size == 1) Spacer(Modifier.weight(1f))
                                    }
                                }
                            }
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
