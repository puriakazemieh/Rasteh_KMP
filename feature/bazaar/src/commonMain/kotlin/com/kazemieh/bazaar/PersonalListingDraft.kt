package com.kazemieh.bazaar

import androidx.compose.foundation.background
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.bazaar.component.SelectField
import com.kazemieh.common.AppResult
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.SegmentedControl
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.marketplace.City
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Rasteh
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

data class PersonalListingDraft(
    val step: Int = 0,
    val category: Rasteh? = null,
    val title: String = "",
    val description: String = "",
    val used: Boolean = false,
    val price: String = "",
    val city: City? = null,
    val neighborhood: String = "",
    val requestKey: String = exchangeKey(),
    // Keep the image while the sheet is closed, but never serialize megabytes into Android saved state.
    val picture: String? = null,
) {
    internal fun priceAmount() = wholeAmount(price)?.toLong()?.takeIf { it in 1..999_999_999_999_999L }

    val canAdvance get() = when (step) {
        0 -> category != null
        1 -> title.isNotBlank() && description.isNotBlank()
        2 -> city != null && neighborhood.isNotBlank() && priceAmount() != null
        else -> false
    }
}

internal fun PersonalListingDraft.submission(id: String): com.kazemieh.common.exchange.ListingInput? {
    if (step != 3 || title.isBlank() || description.isBlank() || neighborhood.isBlank()) return null
    val amount = priceAmount() ?: return null
    return com.kazemieh.common.exchange.ListingInput(id, category?.id ?: return null, city?.id ?: return null,
        title.trim(), description.trim(), neighborhood.trim(), used, amount)
}

// Only restore a draft after authentication supplies the same stable account ID.
internal fun PersonalListingDraft.snapshot(owner: Long) = listOf(
    owner.toString(), step.toString(), category?.id?.toString().orEmpty(), category?.label.orEmpty(),
    title, description, used.toString(), price, city?.id?.toString().orEmpty(), city?.name.orEmpty(),
    city?.province.orEmpty(), neighborhood, requestKey,
)

internal fun restoreListing(owner: Long, values: List<String>): PersonalListingDraft? {
    if (values.size !in 12..13 || values.first().toLongOrNull() != owner) return null
    val step = values[1].toIntOrNull()?.takeIf { it in 0..3 } ?: return null
    return PersonalListingDraft(
        step, values[2].toLongOrNull()?.let { Rasteh(it, values[3], null, null, 0) },
        values[4], values[5], values[6].toBoolean(), values[7],
        values[8].toLongOrNull()?.let { City(it, values[9], values[10].ifEmpty { null }) }, values[11], values.getOrNull(12) ?: exchangeKey(),
    )
}

@Composable
fun rememberPersonalDraft(owner: Long?): MutableState<PersonalListingDraft> {
    if (owner == null) return remember { mutableStateOf(PersonalListingDraft()) }
    return androidx.compose.runtime.saveable.rememberSaveable(
        owner, stateSaver = androidx.compose.runtime.saveable.listSaver<PersonalListingDraft, String>(
            save = { it.snapshot(owner) }, restore = { restoreListing(owner, it) },
        ),
    ) { mutableStateOf(PersonalListingDraft()) }
}

class ListingOptionsViewModel(private val marketplace: MarketplaceRepository) : ViewModel() {
    var categories by mutableStateOf<AppResult<List<Rasteh>>>(AppResult.Loading)
        private set
    var cities by mutableStateOf<AppResult<List<City>>>(AppResult.Loading)
        private set

    init {
        reloadCategories()
        reloadCities()
    }

    fun reloadCategories() {
        categories = AppResult.Loading
        viewModelScope.launch { categories = marketplace.getRastehs() }
    }

    fun reloadCities() {
        cities = AppResult.Loading
        viewModelScope.launch { cities = marketplace.getCities(null) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PersonalListingSheet(
    draft: PersonalListingDraft,
    onChange: (PersonalListingDraft) -> Unit,
    dismiss: () -> Unit,
    onSubmitted: (com.kazemieh.common.exchange.Listing) -> Unit,
    options: ListingOptionsViewModel = koinViewModel(),
) {
    val session = rememberExchange()
    ModalBottomSheet(onDismissRequest = { if (!session.busy) dismiss() },
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true, confirmValueChange = { !session.busy })) {
        ListingForm(draft, onChange, onSubmitted, options, session)
    }
}

@Composable
internal fun ListingForm(
    draft: PersonalListingDraft,
    onChange: (PersonalListingDraft) -> Unit,
    onSubmitted: (com.kazemieh.common.exchange.Listing) -> Unit,
    options: ListingOptionsViewModel,
    session: ExchangeSession,
) {
    val picture = draft.picture
    val requestId = draft.requestKey
    var confirm by remember { mutableStateOf(false) }
    key(draft.step) {
        val condition = stringResource(if (draft.used) Resources.String.VendorConditionUsed else Resources.String.VendorConditionNew)
        Column(
            Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Text(stringResource(when (draft.step) {
                0 -> Resources.String.ApCategory
                1 -> Resources.String.AdMediaStep
                2 -> Resources.String.AdPricingStep
                else -> Resources.String.ListingPreview
            }), style = MaterialTheme.typography.titleLarge)
            Row(Modifier.fillMaxWidth().semantics {
                progressBarRangeInfo = ProgressBarRangeInfo((draft.step + 1).toFloat(), 1f..4f, 2)
            }, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                repeat(4) { index ->
                    Spacer(Modifier.weight(1f).height(5.dp).background(
                        if (index <= draft.step) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                        RoundedCornerShape(4.dp),
                    ))
                }
            }
            if (draft.step == 0 || draft.step == 3) {
                Text(stringResource(Resources.String.ExchangeAdHint), color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            when (draft.step) {
                0 -> when (val categories = options.categories) {
                    AppResult.Loading -> CircularProgressIndicator()
                    is AppResult.Error -> StatusMessage(stringResource(Resources.String.HomeRastehsError), options::reloadCategories)
                    is AppResult.Success -> if (categories.data.isEmpty()) StatusMessage(stringResource(Resources.String.CapCommonEmpty))
                    else SelectField(
                        stringResource(Resources.String.ApCategory), draft.category,
                        categories.data, { it.label }, { onChange(draft.copy(category = it)) },
                    )
                }
                1 -> {
                    ListingPicker(picture) { onChange(draft.copy(picture = it)) }
                    OutlinedTextField(draft.title, { onChange(draft.copy(title = it.take(120))) }, Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Resources.String.ListingTitle)) }, singleLine = true)
                    SegmentedControl(
                        listOf(false, true), draft.used,
                        { stringResource(if (it) Resources.String.VendorConditionUsed else Resources.String.VendorConditionNew) },
                        { onChange(draft.copy(used = it)) },
                    )
                    OutlinedTextField(draft.description, { onChange(draft.copy(description = it.take(3000))) }, Modifier.fillMaxWidth(),
                        label = { Text(stringResource(Resources.String.ApDescription)) }, minLines = 3)
                }
                2 -> {
                    OutlinedTextField(draft.price, { if (it.length <= 15 && it.all(Char::isDigit)) onChange(draft.copy(price = it)) },
                        Modifier.fillMaxWidth(), singleLine = true, label = { Text(stringResource(Resources.String.ListingPrice)) })
                    when (val cities = options.cities) {
                        AppResult.Loading -> CircularProgressIndicator()
                        is AppResult.Error -> StatusMessage(stringResource(Resources.String.LpLoadError), options::reloadCities)
                        is AppResult.Success -> if (cities.data.isEmpty()) StatusMessage(stringResource(Resources.String.CapCommonEmpty))
                        else SelectField(
                            stringResource(Resources.String.CityPlaceholder), draft.city,
                            cities.data, { it.name }, { onChange(draft.copy(city = it, neighborhood = "")) },
                        )
                    }
                    OutlinedTextField(draft.neighborhood, { onChange(draft.copy(neighborhood = it.take(100))) }, Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text(stringResource(Resources.String.ListingNeighborhood)) })
                }
                else -> {
                    Text(stringResource(Resources.String.ExchangeSubmitInfo), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ListingImage(picture)
                    Text(draft.title, style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(draft.category?.label, condition, draft.city?.name, draft.neighborhood).joinToString(" • "))
                    Text(draft.description)
                    draft.priceAmount()?.let {
                        Text(stringResource(Resources.String.VendorPriceTomanFormat, it.toFaPrice()), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            session.error?.let { Text(failure(it), color = MaterialTheme.colorScheme.error) }
            if (session.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (confirm) ExchangeConfirm(stringResource(Resources.String.ExchangeSubmitInfo) + "\n" + draft.title,
                session.busy, { confirm = false }) {
                confirm = false
                draft.submission(requestId)?.let { input ->
                    session.execute({ session.api.create(input.copy(photo = picture)) }) { result ->
                        if (result.id == input.id) onSubmitted(result)
                    }
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                if (draft.step > 0) OutlinedButton(enabled = !session.busy, onClick = { onChange(draft.copy(step = draft.step - 1)) }) {
                    Text(stringResource(Resources.String.LegacyBack))
                }
                ActionButton(
                    onClick = { if (draft.step == 3) confirm = true else if (draft.canAdvance) onChange(draft.copy(step = draft.step + 1)) },
                    modifier = Modifier.weight(1f), enabled = !session.busy && (draft.canAdvance || draft.submission(requestId) != null),
                ) {
                    Text(stringResource(when (draft.step) {
                        1 -> Resources.String.AdNextPrice
                        2 -> Resources.String.ListingPreview
                        3 -> Resources.String.ExchangeSubmit
                        else -> Resources.String.ListingContinue
                    }))
                }
            }
        }
    }
}
