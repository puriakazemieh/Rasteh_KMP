package com.kazemieh.bazaar

import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.kazemieh.common.AppResult
import com.kazemieh.common.exchange.*
import com.kazemieh.common.util.toFaDigits
import com.kazemieh.common.util.toFaPrice
import com.kazemieh.designsystem.Resources.String as S
import com.kazemieh.designsystem.StatusMessage
import com.kazemieh.domain.exchange.ExchangeRepository
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import kotlinx.coroutines.delay
import androidx.compose.foundation.lazy.items
import com.kazemieh.common.PersianNormalizer
import com.kazemieh.common.discovery.NeighborhoodItem

internal fun exchangeLabel(code: String): StringResource = when (code) {
    "PENDING" -> S.ExchangePending
    "ACTIVE" -> S.ExchangeActive
    "REJECTED" -> S.ExchangeRejected
    "APPEALED" -> S.ExchangeAppealed
    "REPORTED" -> S.ExchangeReported
    "CLOSED" -> S.ExchangeClosed
    "APPROVED" -> S.ExchangeApproved
    "PAID" -> S.ExchangePaid
    "CANCELLED" -> S.ExchangeCancelled
    "EDIT" -> S.ExchangeEdit
    "URGENT" -> S.ExchangeUrgent
    "TOP" -> S.ExchangeTop
    "EXTEND" -> S.ExchangeExtend
    "SUBMIT" -> S.ExchangeSubmit
    "APPROVE" -> S.AdminShopsApprove
    "REJECT" -> S.VendorReject
    "CLOSE" -> S.ExchangeClose
    "PROMOTE" -> S.ExchangePromote
    "APPEAL" -> S.ExchangeAppeal
    "REPORT" -> S.LegacyReportViolation
    else -> S.ExchangeRead
}

@Composable
internal fun AdsPanel(session: ExchangeSession, page: ExchangePage, initialListing: Listing?) {
    val api = session.api
    var selected by remember { mutableStateOf(initialListing.takeUnless { page == ExchangePage.Review }) }
    var moderationQuery by rememberSaveable { mutableStateOf("") }
    var moderationFilter by rememberSaveable { mutableStateOf("") }
    var chat by remember { mutableStateOf<Listing?>(null) }
    var areas by remember { mutableStateOf(emptyList<NeighborhoodItem>()) }
    var pickingAreas by rememberSaveable { mutableStateOf(false) }
    chat?.let { ad ->
        ListingChat(session, ad, page == ExchangePage.Mine || ad.mine) { chat = null }
        return
    }
    fun open(id: String, count: Boolean) {
        session.execute({
            when {
                page == ExchangePage.Review -> api.moderate(id)
                page == ExchangePage.Browse && count -> api.view(id)
                else -> api.detail(id)
            }
        }) { selected = it }
    }
    LaunchedEffect(initialListing?.id) {
        if (page == ExchangePage.Review && initialListing != null) open(initialListing.id, false)
    }
    val current = selected
    if (current != null) {
        LaunchedEffect(session.revision) { if (session.revision > 0) open(current.id, false) }
        TextButton(enabled = !session.busy, onClick = { selected = null; session.refresh() }) {
            Text(stringResource(S.ExchangeBack))
        }
        key(current.id, current.revision) {
            ListingDetails(current, page, session.busy, startChat = { chat = current }) { command ->
                session.execute({
                    if (page == ExchangePage.Review) api.review(current.id, command)
                    else api.action(current.id, command)
                }) { updated ->
                    selected = when (page) {
                        ExchangePage.Browse -> null
                        ExchangePage.Review -> updated.copy(duplicateAssessment = current.duplicateAssessment)
                        else -> updated
                    }
                }
            }
        }
        return
    }
    if (page == ExchangePage.Review) {
        ModerationQueue(session, moderationQuery, moderationFilter, { moderationQuery = it }, { moderationFilter = it }) {
            open(it.id, false)
        }
        return
    }
    if (page == ExchangePage.Browse && pickingAreas) {
        MarketNeighborhoodPicker(areas, multi = true, close = { pickingAreas = false },
            apply = { areas = it; pickingAreas = false })
    }
    key(areas) {
        ExchangeLoad(session, {
            when (page) {
                ExchangePage.Mine -> api.mine()
                ExchangePage.Contacted -> api.contacted()
                else -> api.browse(areas.map { it.id })
            }
        }) { ads ->
            ListingList(ads, page, session.busy, neighborhoodCount = areas.size,
                neighborhoodPicker = if (page == ExchangePage.Browse) ({ pickingAreas = true }) else null) { ad ->
                if (page == ExchangePage.Contacted) chat = ad else open(ad.id, true)
            }
        }
    }
}

@Composable
private fun ModerationQueue(
    session: ExchangeSession,
    query: String,
    filter: String,
    onQuery: (String) -> Unit,
    onFilter: (String) -> Unit,
    open: (Listing) -> Unit,
) {
    var items by remember(query, filter, session.revision) { mutableStateOf(emptyList<Listing>()) }
    var cursor by remember(query, filter, session.revision) { mutableStateOf<String?>(null) }
    var requested by remember(query, filter, session.revision) { mutableStateOf<String?>(null) }
    var attempt by remember(query, filter, session.revision) { mutableIntStateOf(0) }
    var loading by remember(query, filter, session.revision) { mutableStateOf(true) }
    var error by remember(query, filter, session.revision) { mutableStateOf<AppResult.Error?>(null) }
    LaunchedEffect(query, filter, session.revision, requested, attempt) {
        loading = true
        error = null
        if (requested == null && query.isNotBlank() && attempt == 0) delay(300)
        when (val result = session.api.moderationPage(query.trim(), filter.ifBlank { null }, requested)) {
            is AppResult.Success -> {
                items = (items + result.data.items).distinctBy { it.id }
                cursor = result.data.nextCursor
            }
            is AppResult.Error -> error = result
            AppResult.Loading -> Unit
        }
        loading = false
    }
    ModerationQueueContent(
        query, filter, items, session.busy, loading, error, cursor != null,
        onQuery, onFilter, { attempt++ }, {
            loading = true
            requested = cursor
        }, open,
    )
}

@Composable
internal fun ModerationQueueContent(
    query: String,
    filter: String,
    ads: List<Listing>,
    busy: Boolean,
    loading: Boolean,
    error: AppResult.Error?,
    hasMore: Boolean,
    onQuery: (String) -> Unit,
    onFilter: (String) -> Unit,
    retry: () -> Unit,
    more: () -> Unit,
    open: (Listing) -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(query, { onQuery(it.take(160)) }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(stringResource(S.ExchangeSearch)) })
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(listOf("", "PENDING", "REPORTED", "APPEALED")) { state ->
                FilterChip(selected = filter == state, onClick = { onFilter(state) }, label = {
                    Text(stringResource(if (state.isBlank()) S.ExchangeAll else exchangeLabel(state)))
                })
            }
        }
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(ads, key = { it.id }) { ad -> ListingSummaryCard(ad, busy, open) }
            when {
                loading -> item { LinearProgressIndicator(Modifier.fillMaxWidth()) }
                error != null -> item { StatusMessage(failure(error), retry) }
                ads.isEmpty() -> item { StatusMessage(stringResource(S.CapCommonEmpty)) }
                hasMore -> item {
                    OutlinedButton(onClick = more, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(S.ModerationLoadMore))
                    }
                }
            }
        }
    }
}

@Composable
private fun ListingSummaryCard(ad: Listing, busy: Boolean, open: (Listing) -> Unit) {
    OutlinedCard(onClick = { open(ad) }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) { ListingSummary(ad) }
    }
}

internal fun Listing.areaName() = listOf(city.trim(), neighborhood.trim()).filter(String::isNotEmpty).joinToString(" • ")

@Composable
internal fun NeighborhoodChoices(areas: List<String>, selected: List<String>, apply: (List<String>) -> Unit) {
    var pending by rememberSaveable { mutableStateOf(selected) }
    var query by rememberSaveable { mutableStateOf("") }
    val matches = areas.filter { PersianNormalizer.normalize(it).contains(PersianNormalizer.normalize(query.trim())) }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(stringResource(S.ListingNeighborhood), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(stringResource(S.ExchangeSearch)) })
        LazyColumn(Modifier.weight(1f)) {
            if (matches.isEmpty()) item { StatusMessage(stringResource(S.CapCommonEmpty)) }
            items(matches, key = { it }) { area ->
                Row(Modifier.fillMaxWidth().toggleable(area in pending, role = androidx.compose.ui.semantics.Role.Checkbox) {
                    pending = if (it) pending + area else pending - area
                }.heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(area in pending, onCheckedChange = null)
                    Text(area, Modifier.weight(1f).padding(horizontal = 12.dp))
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            TextButton({ pending = emptyList() }) { Text(stringResource(S.ExchangeAll)) }
            com.kazemieh.designsystem.ActionButton({ apply(pending) }, Modifier.weight(1f)) {
                Text(stringResource(S.Confirm) + " " + pending.size.toFaDigits())
            }
        }
    }
}

@Composable
internal fun ListingList(ads: List<Listing>, page: ExchangePage, busy: Boolean,
    neighborhoodCount: Int = 0, neighborhoodPicker: (() -> Unit)? = null, open: (Listing) -> Unit,
) {
    var query by rememberSaveable { mutableStateOf("") }
    var chosen by rememberSaveable(page) { mutableStateOf(emptyList<String>()) }
    var choosing by rememberSaveable(page) { mutableStateOf(false) }
    val areas = remember(ads) { ads.map { it.areaName() }.filter(String::isNotBlank).distinct().sorted() }
    val selected = chosen.filter { it in areas }
    if (page == ExchangePage.Browse && choosing && areas.isNotEmpty()) {
        NeighborhoodChoices(areas, selected) { chosen = it; choosing = false }
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(query, { query = it }, Modifier.fillMaxWidth(), singleLine = true,
            label = { Text(stringResource(S.ExchangeSearch)) })
        if (neighborhoodPicker != null) {
            OutlinedButton(onClick = neighborhoodPicker, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(S.MarketNeighborhoods) + " · " +
                    if (neighborhoodCount == 0) stringResource(S.ExchangeAll) else neighborhoodCount.toFaDigits())
            }
        } else if (page == ExchangePage.Browse && areas.isNotEmpty()) {
            OutlinedButton(onClick = { choosing = true }, modifier = Modifier.fillMaxWidth()) {
                Text(stringResource(S.ListingNeighborhood) + " · " + if (selected.isEmpty()) stringResource(S.ExchangeAll) else selected.size.toFaDigits())
            }
        }
        val visible = remember(ads, query, selected) {
            val term = PersianNormalizer.normalize(query.trim())
            ads.filter { ad ->
                (selected.isEmpty() || ad.areaName() in selected) &&
                    PersianNormalizer.normalize("${ad.title} ${ad.city} ${ad.category} ${ad.neighborhood} ${ad.id}").contains(term)
            }
        }
        if (visible.isEmpty()) StatusMessage(stringResource(S.CapCommonEmpty))
        LazyColumn(contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            items(visible, key = { it.id }) { ad -> ListingSummaryCard(ad, busy, open) }
        }
    }
}

@Composable
internal fun ListingSummary(ad: Listing) {
    Text(stringResource(exchangeLabel(ad.state)), color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.labelLarge)
    Text(ad.title, style = MaterialTheme.typography.titleMedium)
    Text(listOf(ad.category, ad.city, ad.neighborhood, stringResource(if (ad.used) S.VendorConditionUsed else S.VendorConditionNew))
        .joinToString(" • "), color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (ad.price > 0) Text(money(ad.price), color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.titleMedium)
    if (ad.urgent) Text(stringResource(S.ExchangeUrgent), color = MaterialTheme.colorScheme.error)
    if (ad.promoted) Text(stringResource(S.ExchangeBoosted) + " " + numericRun(ad.promotedUntil.orEmpty().take(10)))
}

@Composable
internal fun ListingDetails(ad: Listing, page: ExchangePage, busy: Boolean, initialMode: String = "", startChat: () -> Unit, send: (AdAction) -> Unit) {
    var mode by rememberSaveable(ad.id, ad.revision) { mutableStateOf(initialMode) }
    var picture by remember { mutableStateOf<String?>(null) }
    var price by remember { mutableStateOf("") }
    var title by remember { mutableStateOf(ad.title) }
    var description by remember { mutableStateOf(ad.description) }
    var selected by remember { mutableStateOf(ad.choices.firstOrNull()) }
    var reason by rememberSaveable(ad.id, ad.revision, mode) { mutableStateOf("") }
    var confirm by remember { mutableStateOf(false) }
    val owner = page == ExchangePage.Mine
    val review = page == ExchangePage.Review
    val commands = when {
        review && !ad.mine && ad.state in listOf("PENDING", "REPORTED", "APPEALED") -> listOf("APPROVE", "REJECT")
        owner && ad.state == "REJECTED" -> listOf("APPEAL", "EDIT")
        owner && ad.state == "PENDING" -> listOf("EDIT")
        owner && ad.state == "ACTIVE" -> listOfNotNull("EDIT", "PROMOTE".takeIf { ad.choices.isNotEmpty() }, "CLOSE")
        page == ExchangePage.Browse && !ad.mine && ad.state == "ACTIVE" -> listOf("REPORT")
        else -> emptyList()
    }
    key(mode) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Text(stringResource(when {
                mode.isNotBlank() -> exchangeLabel(mode)
                review -> S.ExchangeAdReview
                else -> S.ExchangeRead
            }), style = MaterialTheme.typography.titleLarge)
            ExchangeCard { ListingSummary(ad) }
            if (mode.isBlank()) {
                if (owner && ad.state == "PENDING") Text(stringResource(S.ExchangeAdHint))
                ListingGallery(ad.photos.ifEmpty { listOfNotNull(ad.photo) })
                Text(ad.description)
                if (review) DuplicateAssessmentCard(ad.duplicateAssessment)
                ad.expires?.let { ExchangeMetric(S.ExchangeDate, numericRun(it.take(10))) }
                ad.finalPrice?.let { ExchangeMetric(S.ExchangeFinal, money(it)) }
                ExchangeMetric(S.ExchangeReviewCode, ad.id)
                if (owner && ad.state == "ACTIVE") ListingStats(ad)
                if ((owner && ad.messages > 0) || (page == ExchangePage.Browse && !ad.mine)) {
                    Button(onClick = startChat, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
                        Text(stringResource(S.ExchangeChat))
                    }
                }
                commands.forEach { action ->
                    OutlinedButton(onClick = {
                        price = if (action == "EDIT") ad.price.toString() else ""
                        picture = null
                        mode = action
                    }, Modifier.fillMaxWidth(), enabled = !busy) {
                        Text(stringResource(exchangeLabel(action)))
                    }
                }
                if (ad.events.isNotEmpty()) Text(stringResource(S.ExchangeHistory), style = MaterialTheme.typography.titleMedium)
                ad.events.forEach { item ->
                    HorizontalDivider()
                    Text(stringResource(exchangeLabel(item.action)) + " • " + numericRun(item.at.take(10)))
                    if (item.reason.isNotEmpty()) Text(item.reason)
                }
            } else {
                if (mode == "PROMOTE") {
                    ad.choices.forEach { choice ->
                        FilterChip(selected == choice, { selected = choice }, enabled = !busy,
                            modifier = Modifier.fillMaxWidth().heightIn(min = 52.dp), label = {
                                Text(listOf(stringResource(exchangeLabel(choice.code)),
                                    stringResource(S.ExchangeDays, choice.days.toFaDigits()), money(choice.cost)).joinToString(" • "))
                            })
                    }
                    Text(stringResource(S.ExchangeWalletNotice))
                } else if (mode == "EDIT") {
                    Text(stringResource(S.ExchangeToReview))
                    OutlinedTextField(title, { title = it.take(120) }, Modifier.fillMaxWidth(), label = { Text(stringResource(S.ListingTitle)) })
                    OutlinedTextField(description, { description = it.take(3000) }, Modifier.fillMaxWidth(), label = { Text(stringResource(S.ApDescription)) })
                    ListingPicker(picture) { picture = it }
                } else if (mode == "CLOSE") {
                    listOf(S.ExchangeSold, S.ExchangeElsewhere, S.ExchangeChanged).forEach {
                        val label = stringResource(it)
                        FilterChip(reason == label, { reason = label }, { Text(label) }, enabled = !busy)
                    }
                } else if (mode != "APPROVE") {
                    if (mode == "APPEAL") ListingPicker(picture) { picture = it }
                    if (mode == "APPEAL") ad.events.firstOrNull { it.action == "REJECT" }?.let { Text(it.reason) }
                    OutlinedTextField(reason, { if (it.length <= 1000) reason = it }, Modifier.fillMaxWidth(),
                        enabled = !busy, minLines = 3, label = { Text(stringResource(S.ExchangeReason)) })
                }
                if (mode == "EDIT" || mode == "CLOSE") {
                    OutlinedTextField(price, { if (it.all(Char::isDigit)) price = it.take(15) }, Modifier.fillMaxWidth(),
                        label = { Text(stringResource(if (mode == "EDIT") S.ListingPrice else S.ExchangeFinal)) })
                }
                val ready = when (mode) {
                    "EDIT" -> title.isNotBlank() && description.isNotBlank() && price.positiveNumber() != null
                    "CLOSE" -> reason.isNotBlank() && (price.isEmpty() || price.positiveNumber() != null)
                    "PROMOTE" -> selected != null
                    "APPROVE" -> true
                    else -> reason.isNotBlank()
                }
                Button(onClick = { confirm = true }, modifier = Modifier.fillMaxWidth(),
                    enabled = !busy && mode in commands && ready) {
                    Text(stringResource(exchangeLabel(mode)))
                }
                TextButton(onClick = { mode = "" }, enabled = !busy) { Text(stringResource(S.Cancel)) }
            }
        }
    }
    if (confirm) ExchangeConfirm(
        listOf(stringResource(exchangeLabel(mode)), ad.title, if (mode == "PROMOTE") money(requireNotNull(selected).cost) else reason).joinToString("\n"),
        busy, { confirm = false },
    ) {
        confirm = false
        send(AdAction(ad.revision, mode, reason.trim(), photo = picture,
            finalPrice = price.positiveNumber().takeIf { mode == "CLOSE" },
            boost = selected?.code ?: "TOP", expectedCost = selected?.cost, expectedDays = selected?.days,
            title = title, description = description, price = price.positiveNumber().takeIf { mode == "EDIT" }))

    }
}


@Composable
private fun DuplicateAssessmentCard(assessment: DuplicateAssessment?) {
    ExchangeCard {
        Text(stringResource(S.ModerationDuplicateTitle), style = MaterialTheme.typography.titleMedium)
        when {
            assessment == null -> Text(stringResource(S.ModerationDuplicateUnavailable))
            assessment.matches.isEmpty() -> Text(stringResource(S.ModerationDuplicateNone))
            else -> {
                Text(stringResource(S.ModerationDuplicateFound), color = MaterialTheme.colorScheme.error)
                assessment.matches.forEach { match ->
                    HorizontalDivider()
                    Text(match.title, style = MaterialTheme.typography.titleSmall)
                    Text(stringResource(exchangeLabel(match.state)) + " · " + stringResource(
                        if (match.indicator == "PHOTO") S.ModerationDuplicatePhoto else S.ModerationDuplicateText,
                    ))
                    ExchangeMetric(S.ExchangeReviewCode, match.id)
                }
                if (assessment.hasMore) Text(stringResource(S.ModerationDuplicateMore))
            }
        }
    }
}
