package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.MasterDetailLayout
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.windowSizeClass
import com.kazemieh.domain.marketplace.Shop
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

/** صفحهٔ صفِ تأییدِ فروشندگان برای ادمین. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AdminShopsScreen(
    navigateBack: () -> Unit,
    viewModel: AdminShopsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val isExpanded = windowSizeClass().isExpanded
    var selectedShopId by remember { mutableStateOf<Long?>(null) }

    val statuses = listOf(
        "PENDING" to Resources.String.AdminShopsPending,
        "APPROVED" to Resources.String.AdminShopsApproved,
        "SUSPENDED" to Resources.String.AdminShopsSuspended,
        "REJECTED" to Resources.String.AdminShopsRejected,
    )

    val listPaneContent: @Composable () -> Unit = {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                statuses.forEach { (value, labelRes) ->
                    FilterChip(
                        selected = state.status == value,
                        onClick = {
                            selectedShopId = null
                            viewModel.handleIntent(AdminShopsIntent.OnStatusChange(value))
                        },
                        label = { Text(stringResource(labelRes), fontSize = FontSize.SMALL) },
                    )
                }
            }

            when (val shops = state.shops) {
                is AppResult.Loading -> CenterBox { CircularProgressIndicator() }
                is AppResult.Error -> CenterBox {
                    StatusMessage(stringResource(Resources.String.AdminShopsLoadError)) { viewModel.handleIntent(AdminShopsIntent.Refresh) }
                }
                is AppResult.Success -> {
                    if (shops.data.isEmpty()) {
                        CenterBox {
                            Text(stringResource(Resources.String.AdminShopsEmpty), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.REGULAR)
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            items(shops.data, key = { it.id }) { shop ->
                                ShopReviewCard(
                                    shop = shop,
                                    selected = isExpanded && selectedShopId == shop.id,
                                    showInlineActions = !isExpanded,
                                    acting = state.actingId == shop.id,
                                    onSelect = if (isExpanded) { { selectedShopId = shop.id } } else null,
                                    onApprove = { viewModel.handleIntent(AdminShopsIntent.Approve(shop.id)) },
                                    onReject = { viewModel.handleIntent(AdminShopsIntent.Reject(shop.id)) },
                                    onSuspend = { viewModel.handleIntent(AdminShopsIntent.Suspend(shop.id)) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            Row(
                modifier = Modifier.fillMaxWidth().background(MaterialTheme.colorScheme.background).padding(horizontal = 12.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(onClick = navigateBack) {
                    Icon(imageVector = Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack), tint = MaterialTheme.colorScheme.onBackground)
                }
                Spacer(Modifier.width(4.dp))
                Column {
                    Text(stringResource(Resources.String.AdminShopsTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onBackground)
                    Text(stringResource(Resources.String.AdminShopsSubtitle), fontSize = FontSize.EXTRA_SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        },
    ) { padding ->
        MasterDetailLayout(
            modifier = Modifier.fillMaxSize().padding(padding),
            showDetailOnCompact = false,
            listPane = listPaneContent,
            detailPane = {
                val activeShop = (state.shops as? AppResult.Success)?.data?.firstOrNull { it.id == selectedShopId }
                if (activeShop == null) {
                    CenterBox {
                        Text(
                            text = stringResource(Resources.String.AdminShopsSelectHint),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = FontSize.REGULAR,
                        )
                    }
                } else {
                    Column(
                        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        ShopReviewCard(
                            shop = activeShop,
                            selected = false,
                            showInlineActions = true,
                            acting = state.actingId == activeShop.id,
                            onSelect = null,
                            onApprove = { viewModel.handleIntent(AdminShopsIntent.Approve(activeShop.id)) },
                            onReject = { viewModel.handleIntent(AdminShopsIntent.Reject(activeShop.id)) },
                            onSuspend = { viewModel.handleIntent(AdminShopsIntent.Suspend(activeShop.id)) },
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.surface)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            activeShop.category?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            activeShop.phone?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurface) }
                            activeShop.address?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurface) }
                            activeShop.floor?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.EXTRA_SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            activeShop.workingHoursJson?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.EXTRA_SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                            activeShop.about?.takeIf { it.isNotBlank() }?.let { Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant) }
                        }
                    }
                }
            },
        )
    }
}

@Composable
internal fun ShopReviewCard(
    shop: Shop,
    selected: Boolean,
    showInlineActions: Boolean,
    acting: Boolean,
    onSelect: (() -> Unit)?,
    onApprove: () -> Unit,
    onReject: () -> Unit,
    onSuspend: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
            .let { mod -> if (onSelect != null) mod.clickable(onClick = onSelect) else mod }
            .padding(16.dp),
    ) {
        Text(text = shop.name, fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
        Spacer(Modifier.height(4.dp))
        val subtitle = listOfNotNull(shop.rastehLabel, shop.locationName).joinToString(" · ")
        if (subtitle.isNotBlank()) {
            Text(text = subtitle, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(2.dp))
        }
        Text(
            text = stringResource(if (shop.isBuyable) Resources.String.BvBuyable else Resources.String.BvVisitOnly),
            fontSize = FontSize.EXTRA_SMALL,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (showInlineActions) {
            Spacer(Modifier.height(12.dp))

            if (acting) {
                Box(modifier = Modifier.fillMaxWidth().height(40.dp), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator(modifier = Modifier.height(22.dp))
                }
            } else {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    when (shop.status) {
                        "PENDING" -> {
                            FilledActionButton(stringResource(Resources.String.AdminShopsApprove), com.kazemieh.designsystem.AppTheme.colors.palette.green, MaterialTheme.colorScheme.background, Modifier.weight(1f), onApprove)
                            OutlineActionButton(stringResource(Resources.String.AdminDismiss), MaterialTheme.colorScheme.error, Modifier.weight(1f), onReject)
                        }
                        "APPROVED" -> {
                            OutlineActionButton(stringResource(Resources.String.AdminShopsSuspend), MaterialTheme.colorScheme.error, Modifier.fillMaxWidth(), onSuspend)
                        }
                        "SUSPENDED", "REJECTED" -> {
                            FilledActionButton(stringResource(Resources.String.AdminShopsReapprove), com.kazemieh.designsystem.AppTheme.colors.palette.green, MaterialTheme.colorScheme.background, Modifier.fillMaxWidth(), onApprove)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FilledActionButton(label: String, bg: Color, fg: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp)).background(bg).clickable(onClick = onClick).padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = fg) }
}

@Composable
private fun OutlineActionButton(label: String, tint: Color, modifier: Modifier, onClick: () -> Unit) {
    Box(
        modifier = modifier.heightIn(min = 48.dp).clip(RoundedCornerShape(15.dp)).border(1.dp, tint.copy(alpha = 0.6f), RoundedCornerShape(10.dp)).clickable(onClick = onClick).padding(vertical = 11.dp),
        contentAlignment = Alignment.Center,
    ) { Text(label, fontSize = FontSize.SMALL, fontWeight = FontWeight.Bold, color = tint) }
}

@Composable
private fun CenterBox(content: @Composable () -> Unit) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}
