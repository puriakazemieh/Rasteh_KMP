package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import com.kazemieh.bazaar.component.SelectField
import com.kazemieh.common.AppResult
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.marketplace.City
import com.kazemieh.domain.marketplace.Rasteh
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
    val cityId: Long? = null,
    val categoryId: Long? = null,
    val condition: String? = null,
    val neighborhoodIds: List<String> = emptyList(),
)

internal fun parsePriceRange(lower: String, upper: String, sort: ProductSort): ProductFilters? {
    fun number(text: String): Long? {
        if (text.any { !it.isDigit() }) return null
        return text.map { it.digitToInt() }.joinToString("").toLongOrNull()?.takeIf { it <= Long.MAX_VALUE / 10 }
    }
    val minimum = if (lower.isBlank()) null else number(lower) ?: return null
    val maximum = if (upper.isBlank()) null else number(upper) ?: return null
    if (minimum != null && maximum != null && minimum > maximum) return null
    return ProductFilters(minimum, maximum, sort)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun ProductFilterSheet(
    current: ProductFilters, dismiss: () -> Unit, cities: AppResult<List<City>>? = null,
    categories: AppResult<List<Rasteh>>? = null, retry: () -> Unit = {}, apply: (ProductFilters) -> Unit,
) {
    ModalBottomSheet(onDismissRequest = dismiss) {
        ProductFilterContent(current, apply, cities, categories, retry)
    }
}

@Composable
internal fun ProductFilterContent(
    current: ProductFilters,
    apply: (ProductFilters) -> Unit,
    cities: AppResult<List<City>>? = null,
    categories: AppResult<List<Rasteh>>? = null,
    retry: () -> Unit = {},
) {
    var lower by rememberSaveable { mutableStateOf(current.minimum?.toString().orEmpty()) }
    var upper by rememberSaveable { mutableStateOf(current.maximum?.toString().orEmpty()) }
    var sort by rememberSaveable { mutableStateOf(current.sort) }
    var city by rememberSaveable { mutableStateOf(current.cityId) }
    var category by rememberSaveable { mutableStateOf(current.categoryId) }
    var condition by rememberSaveable { mutableStateOf(current.condition) }
    var areas by rememberSaveable { mutableStateOf(current.neighborhoodIds) }
    var chooseArea by rememberSaveable { mutableStateOf(false) }
    val range = parsePriceRange(lower, upper, sort)?.copy(
        cityId = city, categoryId = category, condition = condition, neighborhoodIds = areas,
    )
    if (chooseArea) MarketNeighborhoodPicker(emptyList(), city = city, multi = true,
        close = { chooseArea = false }, initialIds = areas, apply = {}, applyIds = {
            areas = it
            chooseArea = false
        })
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
        val allCities = stringResource(Resources.String.MarketAllCities)
        val allCategories = stringResource(Resources.String.MarketAllCategories)
        if (cities is AppResult.Success) {
            val options = listOf(0L to allCities) + cities.data.map { it.id to it.name }
            SelectField(allCities, options.firstOrNull { it.first == (city ?: 0L) }, options, { it.second },
                { choice ->
                    val id = choice.first.takeIf { it != 0L }
                    if (city != id) areas = emptyList()
                    city = id
                })
        }
        if (categories is AppResult.Success) {
            val options = listOf(0L to allCategories) + categories.data.map { it.id to it.label }
            SelectField(allCategories, options.firstOrNull { it.first == (category ?: 0L) }, options, { it.second },
                { category = it.first.takeIf { id -> id != 0L } })
        }
        if (cities is AppResult.Error || categories is AppResult.Error) StatusMessage(stringResource(Resources.String.SearchError), retry)
        else if (cities is AppResult.Loading || categories is AppResult.Loading) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (cities != null) {
            OutlinedButton(onClick = { chooseArea = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(Resources.String.MarketNeighborhoods) + " · " + areas.size)
            }
            val conditions = listOf(
                "" to stringResource(Resources.String.ExchangeAll),
                "NEW" to stringResource(Resources.String.VendorConditionNew),
                "USED" to stringResource(Resources.String.VendorConditionUsed),
                "REFURBISHED" to stringResource(Resources.String.PdConditionRefurbished),
            )
            SelectField(stringResource(Resources.String.MarketCondition), conditions.firstOrNull { it.first == (condition ?: "") },
                conditions, { it.second }, { condition = it.first.ifBlank { null } })
        }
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
