package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.common.PersianNormalizer
import com.kazemieh.designsystem.*
import com.kazemieh.domain.marketplace.City
import com.kazemieh.domain.search.*
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

@Composable
internal fun MarketCityHeader(city: City?, onPick: () -> Unit, onBrowse: () -> Unit) {
    Column(Modifier.fillMaxWidth().padding(horizontal = 18.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(stringResource(Resources.String.HomeRastehsTitle), Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            TextButton(onClick = onPick, modifier = Modifier.widthIn(max = 146.dp).heightIn(min = 48.dp)) {
                Text(city?.name ?: stringResource(Resources.String.ChooseMarketCity))
                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, null, Modifier.size(18.dp))
            }
        }
        if (city != null) {
            Text(stringResource(Resources.String.CityOnlyResults), style = MaterialTheme.typography.bodySmall)
            TextButton(onClick = onBrowse) { Text(stringResource(Resources.String.CityCatalog) + " " + city.name) }
        }
    }
}

internal fun matchingCities(cities: List<City>, query: String): List<City> {
    val term = PersianNormalizer.normalize(query.trim())
    return cities.filter { PersianNormalizer.normalize(it.name + " " + it.province.orEmpty()).contains(term) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarketCitySheet(
    result: AppResult<List<City>>?, current: City?, dismiss: () -> Unit, retry: () -> Unit, choose: (City?) -> Unit,
) {
    var selected by rememberSaveable(current?.id) { mutableStateOf(current?.id) }
    var query by rememberSaveable { mutableStateOf("") }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Resources.String.ChooseMarketCity), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(Resources.String.SearchMarketCities)) })
            when (result) {
                null, AppResult.Loading -> CircularProgressIndicator()
                is AppResult.Error -> StatusMessage(stringResource(Resources.String.SearchError), retry)
                is AppResult.Success -> {
                    val filtered = remember(query, result) { matchingCities(result.data, query) }
                    val choice = result.data.firstOrNull { it.id == selected }
                    LazyColumn(Modifier.weight(1f, fill = false).selectableGroup()) {
                        item { CityOption(stringResource(Resources.String.AllMarketCities), null, selected == null) { selected = null } }
                        if (filtered.isEmpty()) item { StatusMessage(stringResource(Resources.String.SearchNoResults)) }
                        items(filtered, key = { it.id }) { city ->
                            CityOption(city.name, city.province, city.id == selected) { selected = city.id }
                        }
                    }
                    ActionButton({ choose(choice) }, Modifier.fillMaxWidth(), selected == null || choice != null) {
                        Text(listOfNotNull(stringResource(Resources.String.Confirm), choice?.name).joinToString(" "))
                    }
                }
            }
        }
    }
}

@Composable
internal fun CityOption(name: String, province: String?, chosen: Boolean, pick: () -> Unit) {
    Row(Modifier.fillMaxWidth().heightIn(min = 56.dp).selectable(chosen, role = Role.RadioButton, onClick = pick),
        verticalAlignment = Alignment.CenterVertically) {
        Column(Modifier.weight(1f)) {
            Text(name, style = MaterialTheme.typography.titleSmall)
            province?.let { Text(it, color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        RadioButton(chosen, null)
    }
}

class CityCatalogViewModel(private val search: CanonicalSearchRepository) : ViewModel() {
    var result by mutableStateOf<AppResult<CanonicalSearchPage>>(AppResult.Loading)
        private set
    private var request: Job? = null

    fun load(cityId: Long?, tab: HomeTab, term: String, page: Int) {
        request?.cancel()
        result = AppResult.Loading
        request = viewModelScope.launch {
            val response = search.search(CanonicalSearchQuery(
                query = PersianNormalizer.normalize(term).ifBlank { null },
                cityId = cityId, page = page,
                entityType = if (tab == HomeTab.SHOPS) SearchEntityType.SHOP else SearchEntityType.PRODUCT,
            ))
            if (isActive) result = response
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CityCatalogSheet(city: City?, initial: HomeTab, dismiss: () -> Unit) {
    val vm = koinViewModel<CityCatalogViewModel>()
    val pricing = koinViewModel<PriceHistoryViewModel>()
    val focus = LocalFocusManager.current
    var tab by rememberSaveable(city?.id) { mutableStateOf(initial.name) }
    var query by rememberSaveable(city?.id) { mutableStateOf("") }
    var term by rememberSaveable(city?.id) { mutableStateOf("") }
    var page by rememberSaveable(city?.id) { mutableIntStateOf(0) }
    var showPrice by remember { mutableStateOf(false) }
    fun load() = vm.load(city?.id, HomeTab.valueOf(tab), term, page)
    fun submit() {
        focus.clearFocus()
        if (page == 0 && term == query) load()
        page = 0
        term = query
    }
    LaunchedEffect(city?.id, tab, term, page) { load() }
    ModalBottomSheet(onDismissRequest = dismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(horizontal = 18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(Resources.String.CityCatalog) + " " + (city?.name ?: stringResource(Resources.String.AllMarketCities)), style = MaterialTheme.typography.titleLarge)
            OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(Resources.String.CityCatalogHint)) },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { submit() }),
                trailingIcon = { IconButton(onClick = ::submit) { Icon(Icons.Default.Search, stringResource(Resources.String.HomeSearchCd)) } })
            SegmentedControl(HomeTab.entries, HomeTab.valueOf(tab),
                label = { TextLabel(it) }, onSelect = { page = 0; tab = it.name })
            when (val result = vm.result) {
                AppResult.Loading -> CircularProgressIndicator()
                is AppResult.Error -> StatusMessage(stringResource(Resources.String.SearchError), ::load)
                is AppResult.Success -> key(tab, term, page) {
                    LazyColumn(Modifier.weight(1f, fill = false), contentPadding = PaddingValues(bottom = 20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (result.data.items.isEmpty()) item { StatusMessage(stringResource(Resources.String.SearchNoResults)) }
                        items(result.data.items, key = { it.id }) { item ->
                            if (item.entityType == SearchEntityType.PRODUCT) {
                                CanonicalSearchResultCard(item) { pricing.load(item.id); showPrice = true }
                            } else CanonicalSearchResultCard(item)
                        }
                        if (page > 0) item { TextButton({ page-- }) { Text(stringResource(Resources.String.SearchPrevPage)) } }
                        if (page + 1 < result.data.totalPages) item { TextButton({ page++ }) { Text(stringResource(Resources.String.SearchNextPage)) } }
                    }
                }
            }
        }
    }
    if (showPrice) ModalBottomSheet(onDismissRequest = { showPrice = false }) { PriceComparisonScreen(pricing) }
}

@Composable
private fun TextLabel(tab: HomeTab) = stringResource(if (tab == HomeTab.SHOPS) Resources.String.HomeTabShops else Resources.String.HomeTabProducts)
