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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.TextButton
import com.kazemieh.common.discovery.MarketRoute
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.designsystem.FontSize
import com.kazemieh.domain.marketplace.Shop
import org.koin.compose.viewmodel.koinViewModel
import org.jetbrains.compose.resources.painterResource
import org.jetbrains.compose.resources.stringResource
import com.kazemieh.designsystem.Resources

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WayfindScreen(
    locationId: Long,
    locationName: String,
    navigateBack: () -> Unit,
    navigateToShop: (Long) -> Unit,
    viewModel: WayfindViewModel = koinViewModel(),
) {
    LaunchedEffect(locationId) { viewModel.load(locationId) }
    val state by viewModel.state.collectAsState()
    var destination by rememberSaveable(locationId) { mutableStateOf<Long?>(null) }
    destination?.let { id ->
        val route by viewModel.route.collectAsState()
        LaunchedEffect(locationId, id) { viewModel.routeTo(locationId, id) }
        ModalBottomSheet(onDismissRequest = { destination = null }) {
            LazyColumn(contentPadding = PaddingValues(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                item {
                    Text(state.shops.let { (it as? AppResult.Success)?.data?.find { shop -> shop.id == id }?.name }
                        ?: stringResource(Resources.String.MarketStartRoute), style = MaterialTheme.typography.titleLarge)
                    when (val response = route?.takeIf { it.first == id }?.second ?: AppResult.Loading) {
                        AppResult.Loading -> CircularProgressIndicator()
                        is AppResult.Error -> com.kazemieh.designsystem.StatusMessage(stringResource(Resources.String.SearchError)) {
                            viewModel.routeTo(locationId, id)
                        }
                        is AppResult.Success -> MarketRouteCard(response.data)
                    }
                    TextButton(onClick = { destination = null; navigateToShop(id) }) {
                        Text(stringResource(Resources.String.SearchOpenShop))
                    }
                }
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(stringResource(Resources.String.WfTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold)
                        Text(state.location?.name ?: locationName, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) }
                },
            )
        },
    ) { padding ->
        val unknownFloor = stringResource(Resources.String.WfUnknownFloor)
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            state.location?.let { loc ->
                loc.mapImageUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    item {
                        androidx.compose.foundation.Image(
                            painter = com.seiko.imageloader.rememberImagePainter(url),
                            contentDescription = loc.name,
                            modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(16.dp))
                                .background(com.kazemieh.designsystem.AppTheme.colors.palette.map),
                            contentScale = androidx.compose.ui.layout.ContentScale.FillWidth,
                        )
                    }
                }
                item {
                    Column(
                        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                            .background(MaterialTheme.colorScheme.primaryContainer).padding(16.dp),
                    ) {
                        Text(loc.name, fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        loc.address?.takeIf { it.isNotBlank() }?.let {
                            Spacer(Modifier.height(4.dp))
                            Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        }
                        Spacer(Modifier.height(4.dp))
                        Text(stringResource(Resources.String.WfFloorCountFormat, loc.floorCount.toFaDigits()), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onPrimaryContainer)
                    }
                }
            }

            when (val s = state.shops) {
                is AppResult.Loading -> item { Box(Modifier.fillMaxWidth().height(120.dp), Alignment.Center) { CircularProgressIndicator() } }
                is AppResult.Error -> item { com.kazemieh.designsystem.StatusMessage(stringResource(Resources.String.HomeShopsError)) { viewModel.load(locationId) } }
                is AppResult.Success -> {
                    val byFloor = s.data.groupBy { it.floor?.takeIf { f -> f.isNotBlank() } ?: unknownFloor }
                    val floors = byFloor.keys.sortedWith(compareBy({ it == unknownFloor }, { it }))
                    if (s.data.isEmpty()) {
                        item { Text(stringResource(Resources.String.WfEmptyShops), color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = FontSize.SMALL) }
                    } else {
                        floors.forEach { floor ->
                            val shops = byFloor.getValue(floor)
                            item(key = "floor-$floor") {
                                Text(
                                    stringResource(Resources.String.WfFloorHeaderFormat, floor, shops.size.toFaDigits()),
                                    fontSize = FontSize.REGULAR,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    modifier = Modifier.padding(top = 4.dp),
                                )
                            }
                            shops.forEach { shop ->
                                item(key = "shop-${shop.id}") {
                                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        WayfindShopRow(shop = shop, onClick = { navigateToShop(shop.id) })
                                        TextButton(onClick = { destination = shop.id }) {
                                            Text(stringResource(Resources.String.MarketStartRoute))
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
}

@Composable
private fun WayfindShopRow(shop: Shop, onClick: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant).clickable(onClick = onClick).padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier.size(40.dp).clip(RoundedCornerShape(10.dp)).background(MaterialTheme.colorScheme.surface),
            contentAlignment = Alignment.Center,
        ) { Icon(painterResource(Resources.Icon.StorePin), contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(19.dp)) }
        Column(modifier = Modifier.weight(1f)) {
            Text(shop.name, fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
            shop.category?.takeIf { it.isNotBlank() }?.let {
                Text(it, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}


@Composable
internal fun MarketRouteCard(route: MarketRoute) {
    if (route.steps.isEmpty()) {
        com.kazemieh.designsystem.StatusMessage(stringResource(Resources.String.MarketRouteUnavailable))
        return
    }
    var position by rememberSaveable(route.steps.size) { mutableStateOf(0) }
    val step = route.steps[position.coerceIn(route.steps.indices)]
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(Resources.String.MarketRouteProgress, (position + 1).toFaDigits(),
            route.steps.size.toFaDigits()), color = MaterialTheme.colorScheme.primary)
        Text(step.title, style = MaterialTheme.typography.titleMedium)
        Text(step.instruction.toFaDigits())
        step.distanceMeters?.let { Text(stringResource(Resources.String.MarketRouteDistance, it.toFaDigits())) }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { position-- }, enabled = position > 0) {
                Text(stringResource(Resources.String.MarketRoutePrevious))
            }
            OutlinedButton(onClick = { position++ }, enabled = position < route.steps.lastIndex) {
                Text(stringResource(Resources.String.MarketRouteNext))
            }
        }
    }
}
