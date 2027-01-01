package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.bazaar.component.SelectField
import com.kazemieh.domain.marketplace.City
import com.kazemieh.common.discovery.NeighborhoodItem
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.discovery.DiscoveryFeedRepository
import kotlinx.coroutines.delay
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.koinInject

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun MarketNeighborhoodPicker(
    initial: List<NeighborhoodItem>,
    city: Long? = null,
    multi: Boolean,
    close: () -> Unit,
    apply: (List<NeighborhoodItem>) -> Unit,
    applyIds: ((List<String>) -> Unit)? = null,
    initialIds: List<String> = initial.map { it.id },
    cities: List<City> = emptyList(),
    useCity: ((City) -> Unit)? = null,
    repository: DiscoveryFeedRepository = koinInject(),
) {
    var scopeCity by rememberSaveable(city) { mutableStateOf(city) }
    var query by rememberSaveable { mutableStateOf("") }
    var selected by remember { mutableStateOf(initial) }
    var waitingIds by remember { mutableStateOf(initialIds.toSet() - initial.map { it.id }.toSet()) }
    var rows by remember(query, scopeCity) { mutableStateOf(emptyList<NeighborhoodItem>()) }
    var next by remember(query, scopeCity) { mutableStateOf<Int?>(null) }
    var offset by remember(query, scopeCity) { mutableIntStateOf(0) }
    var retry by remember(query, scopeCity) { mutableIntStateOf(0) }
    var busy by remember(query, scopeCity) { mutableStateOf(true) }
    var failed by remember(query, scopeCity) { mutableStateOf(false) }
    LaunchedEffect(query, scopeCity, offset, retry) {
        busy = true
        failed = false
        if (offset == 0 && query.isNotBlank() && retry == 0) delay(250)
        when (val page = repository.neighborhoods(scopeCity, query.trim(), offset)) {
            is AppResult.Success -> {
                rows = (rows + page.data.items).distinctBy { it.id }
                val loaded = page.data.items.filter { it.id in waitingIds }
                selected = (selected + loaded).distinctBy { it.id }
                waitingIds = waitingIds - loaded.map { it.id }.toSet()
                next = page.data.nextOffset
            }
            else -> failed = true
        }
        busy = false
    }
    ModalBottomSheet(onDismissRequest = close, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)) {
        Column(Modifier.fillMaxWidth().imePadding().padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(stringResource(if (multi) S.MarketNeighborhoods else S.MarketManualArea),
                style = MaterialTheme.typography.titleLarge)
            if (useCity != null && cities.isNotEmpty()) {
                val chosenCity = cities.firstOrNull { it.id == scopeCity }
                SelectField(stringResource(S.CityPlaceholder), chosenCity, cities, { it.name }, { scopeCity = it.id })
                if (chosenCity != null) TextButton(onClick = { useCity(chosenCity) }) {
                    Text(stringResource(S.Confirm) + " · " + chosenCity.name)
                }
            }
            OutlinedTextField(query, { query = it.take(120) }, Modifier.fillMaxWidth(), singleLine = true,
                label = { Text(stringResource(S.ExchangeSearch)) })
            LazyColumn(Modifier.weight(1f, fill = false).heightIn(max = 430.dp)) {
                items(rows, key = { it.id }) { area ->
                    val checked = selected.any { it.id == area.id }
                    val enabled = !multi || checked || selected.size + waitingIds.size < 20
                    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp)
                        .toggleable(checked, enabled = enabled, role = if (multi) Role.Checkbox else Role.RadioButton) {
                            if (multi) selected = if (it) selected + area else selected.filterNot { choice -> choice.id == area.id }
                            else apply(listOf(area))
                        }, verticalAlignment = Alignment.CenterVertically) {
                        if (multi) Checkbox(checked, onCheckedChange = null, enabled = enabled)
                        else RadioButton(selected = checked, onClick = null)
                        Text(if (scopeCity == null) area.label else area.name, Modifier.padding(horizontal = 10.dp))
                    }
                }
                when {
                    busy -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    failed -> item { StatusMessage(stringResource(S.SearchError)) { retry++ } }
                    rows.isEmpty() -> item { StatusMessage(stringResource(S.CapCommonEmpty)) }
                    next != null -> item {
                        TextButton(onClick = { next?.let { offset = it }; busy = true }) {
                            Text(stringResource(S.MarketLoadAreas))
                        }
                    }
                }
            }
            if (multi) {
                if (selected.size + waitingIds.size == 20) Text(stringResource(S.MarketAreaLimit))
                Row {
                    TextButton(onClick = { selected = emptyList(); waitingIds = emptySet() }) { Text(stringResource(S.ExchangeAll)) }
                    Button(onClick = {
                        if (applyIds == null) apply(selected) else applyIds(selected.map { it.id } + waitingIds)
                    }, modifier = Modifier.weight(1f)) { Text(stringResource(S.Confirm)) }
                }
            }
        }
    }
}
