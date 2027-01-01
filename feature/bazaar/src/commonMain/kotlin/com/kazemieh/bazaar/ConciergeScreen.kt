package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.bazaar.component.ProductCard
import org.koin.compose.viewmodel.koinViewModel
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.material3.OutlinedTextField
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.selection.toggleable
import com.kazemieh.designsystem.component.PrimaryButton
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

/**
 * Shopping assistant (concierge) · MVP: FAQ with ready answers + shortcut to search.
 */
private data class ConciergeQa(val q: StringResource, val a: StringResource)

private val CONCIERGE_QA = listOf(
    ConciergeQa(Resources.String.ConcQ1, Resources.String.ConcA1),
    ConciergeQa(Resources.String.ConcQ2, Resources.String.ConcA2),
    ConciergeQa(Resources.String.ConcQ3, Resources.String.ConcA3),
    ConciergeQa(Resources.String.ConcQ4, Resources.String.ConcA4),
    ConciergeQa(Resources.String.ConcQ5, Resources.String.ConcA5),
    ConciergeQa(Resources.String.ConcQ6, Resources.String.ConcA6),
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ConciergeScreen(
    navigateBack: () -> Unit,
    navigateToProduct: (Long) -> Unit,
    viewModel: SearchViewModel = koinViewModel(),
    navigateToSearch: () -> Unit,
) {
    val state by viewModel.state.collectAsState()
    var product by rememberSaveable { mutableStateOf(state.query) }
    var budget by rememberSaveable { mutableStateOf(state.filters?.maximum?.toString().orEmpty()) }
    val range = parsePriceRange("", budget, ProductSort.Cheapest)
    val loading = state.filters != null && state.products is AppResult.Loading
    var openIndex by rememberSaveable { mutableStateOf(-1) }
    var query by rememberSaveable { mutableStateOf("") }
    val answers = CONCIERGE_QA.map { stringResource(it.q) to stringResource(it.a) }
    val matches = answers.indices.filter { i ->
        answers[i].first.contains(query.trim(), true) || answers[i].second.contains(query.trim(), true)
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(Resources.String.ConcTitle), fontSize = FontSize.EXTRA_REGULAR, fontWeight = FontWeight.Bold) },
                navigationIcon = {
                    IconButton(onClick = navigateBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(Resources.String.LegacyBack)) }
                },
            )
        },
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding),
            contentPadding = PaddingValues(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(product, { product = it.take(120) }, Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text(stringResource(Resources.String.RfqProduct)) })
                    OutlinedTextField(budget, { budget = it }, Modifier.fillMaxWidth(), singleLine = true,
                        label = { Text(stringResource(Resources.String.MaxProductPrice)) }, isError = range == null)
                    if (range == null) Text(stringResource(Resources.String.PriceRangeError), color = MaterialTheme.colorScheme.error)
                    ActionButton({
                        viewModel.onQuery(product.trim())
                        viewModel.applyFilters(range)
                    }, Modifier.fillMaxWidth(), product.isNotBlank() && range != null && !loading) {
                        Text(stringResource(Resources.String.SearchTab))
                    }
                }
            }
            if (state.filters != null) {
                item { Text(stringResource(Resources.String.SearchForFormat, state.query), style = MaterialTheme.typography.titleMedium) }
                when (val result = state.products) {
                    AppResult.Loading -> item { androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth()) }
                    is AppResult.Error -> item { StatusMessage(stringResource(Resources.String.SearchError)) { viewModel.search() } }
                    is AppResult.Success -> {
                        if (result.data.isEmpty()) item { StatusMessage(stringResource(Resources.String.SearchNoResults)) }
                        items(result.data.take(3), key = { "match-${it.id}" }) { match ->
                            ProductCard(match, Modifier.fillMaxWidth(), onClick = { navigateToProduct(match.id) })
                        }
                    }
                }
            }
            item {
                Text(stringResource(Resources.String.ConcIntro), fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            item {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it; openIndex = -1 },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    label = { Text(stringResource(Resources.String.FaqSearchHint)) }
                )
            }
            if (matches.isEmpty()) item { Text(stringResource(Resources.String.SearchNoResults)) }
            items(matches, key = { it }) { i ->
                Column(
                    modifier = Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .toggleable(openIndex == i) { openIndex = if (it) i else -1 }
                        .heightIn(min = 48.dp)
                        .padding(14.dp),
                ) {
                    Text(answers[i].first, fontSize = FontSize.REGULAR, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onSurface)
                    if (openIndex == i) {
                        Spacer(Modifier.height(6.dp))
                        Text(answers[i].second, fontSize = FontSize.SMALL, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
            item {
                Spacer(Modifier.height(8.dp))
                PrimaryButton(text = stringResource(Resources.String.ConcSearchCta), onClick = navigateToSearch)
            }
        }
    }
}
