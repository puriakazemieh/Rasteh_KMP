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
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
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
    navigateToShop: (Long) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val isExpanded = windowSizeClass().isExpanded
    var selectedCanonical by remember { mutableStateOf<CanonicalSearchResult?>(null) }
    var selectedShop by remember { mutableStateOf<Shop?>(null) }

    val listPaneContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            TextField(
                value = state.query,
                onValueChange = viewModel::onQuery,
                modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 16.dp, top = 16.dp).clip(RoundedCornerShape(16.dp)),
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
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                FilterChip(
                    selected = state.freshOnly,
                    onClick = {
                        viewModel.onFreshOnly(!state.freshOnly)
                        if (state.query.isNotBlank()) viewModel.search()
                    },
                    label = { Text(stringResource(Resources.String.SearchFreshOnly), fontSize = FontSize.SMALL) },
                )
                if (state.normalizedQuery.isNotBlank() && state.normalizedQuery != state.query.trim()) {
                    Text(
                        text = stringResource(Resources.String.SearchForFormat, state.normalizedQuery),
                        fontSize = FontSize.SMALL,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            Box(modifier = Modifier.fillMaxSize()) {
                when (val canonical = state.canonicalResults) {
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
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                items(page.items, key = { it.id }) { item ->
                                    CanonicalSearchResultCard(
                                        item = item,
                                        onClick = if (isExpanded) {
                                            {
                                                selectedShop = null
                                                selectedCanonical = item
                                            }
                                        } else null,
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
private fun CanonicalSearchResultCard(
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
                Text(item.title, fontWeight = FontWeight.Bold, fontSize = FontSize.REGULAR)
                if (item.sponsored) {
                    Text(stringResource(Resources.String.SearchSponsored), color = MaterialTheme.colorScheme.primary, fontSize = FontSize.SMALL)
                }
            }
            val statusSuffix = stringResource(if (item.stale) Resources.String.SearchNeedsConfirm else Resources.String.SearchVerifiedDot)
            Text(
                text = "${item.shopName}$statusSuffix",
                fontSize = FontSize.SMALL,
                color = if (item.stale) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
            )
            item.priceMinorUnits?.let { price ->
                Text(text = "$price ${item.currency}", fontWeight = FontWeight.SemiBold, fontSize = FontSize.SMALL)
            }
            if (item.rankingReasons.isNotEmpty()) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    item.rankingReasons.forEach { reason ->
                        AssistChip(
                            onClick = {},
                            label = { Text(reason.labelFa, fontSize = FontSize.SMALL) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LegacyShopSearchResults(
    state: SearchState,
    navigateToShop: (Long) -> Unit,
) {
    when (val res = state.results) {
        null -> Center { Text(stringResource(Resources.String.SearchEnterQuery), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
        is AppResult.Loading -> Center { CircularProgressIndicator() }
        is AppResult.Error -> Center { Text(stringResource(Resources.String.SearchError), color = MaterialTheme.colorScheme.error, fontSize = FontSize.REGULAR) }
        is AppResult.Success -> {
            if (res.data.isEmpty()) {
                Center { Text(stringResource(Resources.String.SearchNoResults), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR) }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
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
