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
import com.kazemieh.domain.marketplace.ListingDraftRecord
import com.kazemieh.domain.marketplace.ListingDraftStore
import org.koin.compose.koinInject
import com.kazemieh.domain.marketplace.Rasteh
import kotlinx.coroutines.launch
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.conflate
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
    val picture: String? = null,
    val neighborhoodId: String? = null,
    val storageFailed: Boolean = false,
    val storagePending: Boolean = false,
    val otherPictures: List<String> = emptyList(),
) {
    val pictures get() = listOfNotNull(picture) + otherPictures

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
        title.trim(), description.trim(), neighborhood.trim(), used, amount, neighborhoodId = neighborhoodId)
}

// Only restore a draft after authentication supplies the same stable account ID.
internal fun PersonalListingDraft.snapshot(owner: Long) = listOf(
    owner.toString(), step.toString(), category?.id?.toString().orEmpty(), category?.label.orEmpty(),
    title, description, used.toString(), price, city?.id?.toString().orEmpty(), city?.name.orEmpty(),
    city?.province.orEmpty(), neighborhood, requestKey, neighborhoodId.orEmpty(),
)

internal fun restoreListing(owner: Long, values: List<String>): PersonalListingDraft? {
    if (values.size !in 12..14 || values.first().toLongOrNull() != owner) return null
    val step = values[1].toIntOrNull()?.takeIf { it in 0..3 } ?: return null
    return PersonalListingDraft(
        step, values[2].toLongOrNull()?.let { Rasteh(it, values[3], null, null, 0) },
        values[4], values[5], values[6].toBoolean(), values[7],
        values[8].toLongOrNull()?.let { City(it, values[9], values[10].ifEmpty { null }) }, values[11], values.getOrNull(12) ?: exchangeKey(),
        neighborhoodId = values.getOrNull(13)?.ifBlank { null },
    )
}

@Composable
fun rememberPersonalDraft(owner: Long?): MutableState<PersonalListingDraft> {
    if (owner == null) return remember { mutableStateOf(PersonalListingDraft()) }
    val store = koinInject<ListingDraftStore>()
    val fallback = androidx.compose.runtime.saveable.rememberSaveable(
        owner, stateSaver = androidx.compose.runtime.saveable.listSaver<PersonalListingDraft, String>(
            save = { it.snapshot(owner) }, restore = { restoreListing(owner, it) },
        ),
    ) { mutableStateOf(PersonalListingDraft()) }
    val state = remember(owner) { mutableStateOf(fallback.value) }
    var retry by remember(owner) { mutableIntStateOf(0) }
    LaunchedEffect(owner, store) {
        val before = state.value
        var synced = before.copy(storageFailed = false, storagePending = false)
        var lastRetry = retry
        try {
            val restored = store.load(owner)?.let { record ->
                val pictures = record.picture?.split('\n').orEmpty()
                restoreListing(owner, record.fields)?.copy(picture = pictures.firstOrNull(), otherPictures = pictures.drop(1))
            }
            if (state.value == before && restored != null) {
                synced = restored
                state.value = restored
            }
        } catch (failure: CancellationException) {
            throw failure
        } catch (_: Exception) {
            state.value = state.value.copy(storageFailed = true)
        }
        snapshotFlow { state.value.copy(storageFailed = false, storagePending = false) to retry }.conflate().collect { (draft, refresh) ->
            if (draft == synced && refresh == lastRetry) {
                if (state.value.storagePending) state.value = state.value.copy(storagePending = false)
                return@collect
            }
            val blank = draft.step == 0 && draft.category == null && draft.title.isEmpty() &&
                draft.description.isEmpty() && draft.price.isEmpty() && draft.city == null &&
                draft.neighborhood.isEmpty() && draft.pictures.isEmpty()
            val saved = try {
                if (blank) store.clear(owner)
                else store.save(owner, ListingDraftRecord(draft.snapshot(owner), draft.pictures.joinToString("\n").ifEmpty { null }))
                true
            } catch (failure: CancellationException) {
                throw failure
            } catch (_: Exception) {
                false
            }
            if (saved) {
                synced = draft
                lastRetry = refresh
            }
            if (state.value.copy(storageFailed = false, storagePending = false) == draft) state.value = draft.copy(storageFailed = !saved)
            fallback.value = draft.copy(picture = null, otherPictures = emptyList())
        }
    }
    return remember(owner, state) {
        object : MutableState<PersonalListingDraft> {
            override var value: PersonalListingDraft
                get() = state.value
                set(next) {
                    if (next == state.value && next.storageFailed) retry++
                    else state.value = next.copy(storagePending = state.value.storagePending || next.pictures != state.value.pictures)
                }
            override fun component1() = value
            override fun component2(): (PersonalListingDraft) -> Unit = { value = it }
        }
    }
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
    val requestId = draft.requestKey
    var confirm by remember { mutableStateOf(false) }
    var pickingArea by remember { mutableStateOf(false) }
    if (pickingArea) MarketNeighborhoodPicker(emptyList(), city = draft.city?.id, multi = false,
        close = { pickingArea = false }, apply = { choices ->
            choices.singleOrNull()?.let { onChange(draft.copy(neighborhood = it.name, neighborhoodId = it.id)) }
            pickingArea = false
        })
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
                    ListingDraftGallery(draft.pictures, !session.busy) { pictures ->
                        onChange(draft.copy(picture = pictures.firstOrNull(), otherPictures = pictures.drop(1)))
                    }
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
                            cities.data, { it.name }, { onChange(draft.copy(city = it, neighborhood = "", neighborhoodId = null)) },
                        )
                    }
                    OutlinedButton(onClick = { pickingArea = true }, enabled = draft.city != null) {
                        Text(stringResource(Resources.String.MarketManualArea))
                    }
                    OutlinedTextField(draft.neighborhood, { onChange(draft.copy(neighborhood = it.take(100), neighborhoodId = null)) }, Modifier.fillMaxWidth(),
                        singleLine = true, label = { Text(stringResource(Resources.String.ListingNeighborhood)) })
                }
                else -> {
                    Text(stringResource(Resources.String.ExchangeSubmitInfo), color = MaterialTheme.colorScheme.onSurfaceVariant)
                    ListingGallery(draft.pictures)
                    Text(draft.title, style = MaterialTheme.typography.titleMedium)
                    Text(listOfNotNull(draft.category?.label, condition, draft.city?.name, draft.neighborhood).joinToString(" • "))
                    Text(draft.description)
                    draft.priceAmount()?.let {
                        Text(stringResource(Resources.String.VendorPriceTomanFormat, it.toFaPrice()), color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            if (draft.storageFailed) StatusMessage(stringResource(Resources.String.AdDraftSaveFailed)) { onChange(draft) }
            session.error?.let { Text(failure(it), color = MaterialTheme.colorScheme.error) }
            if (session.busy) LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            if (confirm) ExchangeConfirm(stringResource(Resources.String.ExchangeSubmitInfo) + "\n" + draft.title,
                session.busy, { confirm = false }) {
                confirm = false
                draft.submission(requestId)?.let { input ->
                    session.execute({ session.api.create(input.copy(photos = draft.pictures)) }) { result ->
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
                    modifier = Modifier.weight(1f), enabled = !session.busy && !draft.storagePending && (draft.canAdvance || draft.submission(requestId) != null),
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
