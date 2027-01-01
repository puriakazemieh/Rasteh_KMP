package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.SegmentedControl
import org.jetbrains.compose.resources.stringResource

enum class ProductSort(val api: String) {
    Newest("newest"), Cheapest("cheapest"), MostExpensive("expensive")
}

data class ProductFilters(
    val minimum: Long? = null,
    val maximum: Long? = null,
    val sort: ProductSort = ProductSort.Newest,
)

internal fun parsePriceRange(lower: String, upper: String, sort: ProductSort): ProductFilters? {
    fun number(text: String): Long? {
        if (text.any { !it.isDigit() }) return null
        return text.map { it.digitToInt() }.joinToString("").toLongOrNull()
    }
    val minimum = if (lower.isBlank()) null else number(lower) ?: return null
    val maximum = if (upper.isBlank()) null else number(upper) ?: return null
    if (minimum != null && maximum != null && minimum > maximum) return null
    return ProductFilters(minimum, maximum, sort)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProductFilterSheet(current: ProductFilters, dismiss: () -> Unit, apply: (ProductFilters) -> Unit) {
    ModalBottomSheet(onDismissRequest = dismiss) {
        ProductFilterContent(current, apply)
    }
}

@Composable
internal fun ProductFilterContent(current: ProductFilters, apply: (ProductFilters) -> Unit) {
    var lower by rememberSaveable { mutableStateOf(current.minimum?.toString().orEmpty()) }
    var upper by rememberSaveable { mutableStateOf(current.maximum?.toString().orEmpty()) }
    var sort by rememberSaveable { mutableStateOf(current.sort) }
    val range = parsePriceRange(lower, upper, sort)
    Column(
        Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(stringResource(Resources.String.ProductFilters), style = MaterialTheme.typography.titleLarge)
        SegmentedControl(
            options = ProductSort.entries,
            selected = sort,
            label = { stringResource(when (it) {
                ProductSort.Newest -> Resources.String.SortNewest
                ProductSort.Cheapest -> Resources.String.SortPriceAsc
                ProductSort.MostExpensive -> Resources.String.SortPriceDesc
            }) },
            onSelect = { sort = it },
        )
        OutlinedTextField(lower, { lower = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(stringResource(Resources.String.MinProductPrice)) })
        OutlinedTextField(upper, { upper = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(stringResource(Resources.String.MaxProductPrice)) })
        if (range == null) Text(stringResource(Resources.String.PriceRangeError), color = MaterialTheme.colorScheme.error)
        ActionButton(onClick = { range?.let(apply) }, modifier = Modifier.fillMaxWidth(), enabled = range != null) {
            Text(stringResource(Resources.String.Confirm))
        }
    }
}
