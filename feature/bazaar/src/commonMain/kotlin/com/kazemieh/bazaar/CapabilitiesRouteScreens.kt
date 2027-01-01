package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import com.kazemieh.designsystem.ActionButton
import com.kazemieh.designsystem.StatusMessage
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kazemieh.designsystem.FontSize
import com.kazemieh.designsystem.Resources
import com.kazemieh.designsystem.minTouchTarget
import com.kazemieh.designsystem.rastehHeading
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel
import kotlin.time.Clock
import kotlin.time.Duration.Companion.hours
import kotlin.time.ExperimentalTime

@OptIn(ExperimentalTime::class)
private fun defaultTomorrowIsoUtc(): String {
    val iso = (Clock.System.now() + 24.hours).toString()
    return if ('.' in iso) iso.substringBefore('.') + "Z" else iso
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> CapabilityRouteShell(
    titleRes: StringResource,
    state: CapabilityUiState<T>,
    onRetry: () -> Unit,
    navigateBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
    header: @Composable () -> Unit = {},
    contextOptions: List<ContextOption> = emptyList(),
    selectedContextId: Long = 0L,
    onSelectContext: (ContextOption) -> Unit = {},
    content: @Composable (T) -> Unit,
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(titleRes),
                        fontSize = FontSize.EXTRA_REGULAR,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.rastehHeading(),
                    )
                },
                navigationIcon = {
                    IconButton(onClick = navigateBack, modifier = Modifier.minTouchTarget()) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = stringResource(Resources.String.CapHubBack),
                        )
                    }
                },
            )
        },
    ) { padding ->
        Column(modifier = Modifier.fillMaxSize().padding(padding)) {
            header()
            if (contextOptions.size > 1) {
                LazyRow(
                    modifier = Modifier.fillMaxWidth(),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    items(contextOptions, key = { it.id }) { option ->
                        FilterChip(
                            selected = option.id == selectedContextId,
                            onClick = { onSelectContext(option) },
                            label = { Text(option.label, fontSize = FontSize.SMALL) },
                        )
                    }
                }
            }
            Box(modifier = Modifier.fillMaxWidth().weight(1f)) {
                when (state) {
                    CapabilityUiState.Loading -> {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                    CapabilityUiState.Empty -> Box(Modifier.align(Alignment.Center)) {
                        StatusMessage(stringResource(Resources.String.CapCommonEmpty))
                    }
                    is CapabilityUiState.Error -> Box(Modifier.align(Alignment.Center)) {
                        StatusMessage(stringResource(Resources.String.CapCommonError), onRetry)
                    }
                    is CapabilityUiState.Ready -> content(state.data)
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RfqComparisonRoute(
    rfqId: String = "",
    navigateBack: () -> Unit,
    viewModel: RfqComparisonViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val requests by viewModel.requests.collectAsState()
    val draft by viewModel.draft.collectAsState()
    var showForm by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(rfqId) { viewModel.load(rfqId) }
    LaunchedEffect(draft.createdId) {
        if (draft.createdId != null) {
            showForm = false
            viewModel.consumeCreated()
        }
    }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13BTitle,
        state = state,
        onRetry = { viewModel.load(viewModel.currentRfqId) },
        navigateBack = navigateBack,
        header = {
            LazyRow(contentPadding = PaddingValues(horizontal = 18.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    TextButton(onClick = { showForm = true }) { Text(stringResource(Resources.String.RfqNew)) }
                }
                items(requests, key = { it.id }) { request ->
                    FilterChip(
                        selected = (state as? CapabilityUiState.Ready)?.data?.rfq?.id == request.id,
                        onClick = { viewModel.load(request.id) },
                        label = { Text(request.title) },
                    )
                }
            }
        },
    ) { data ->
        var selected by remember(data.rfq.id) { mutableStateOf<com.kazemieh.domain.rfq.RfqQuote?>(null) }
        RfqComparisonScreen(data = data, onAcceptQuote = viewModel::acceptQuote, onCheckout = { selected = it })
        selected?.let { quote -> WholesaleCheckoutDialog(data, quote, dismiss = { selected = null }) }
    }
    if (showForm) {
        ModalBottomSheet(onDismissRequest = { showForm = false }) {
            QuoteRequestForm(draft, viewModel::edit, viewModel::submit)
        }
    }
}

@Composable
fun ShopDirectoryRoute(
    shopId: Long = 0L,
    navigateToShop: (Long) -> Unit,
    navigateBack: () -> Unit,
    viewModel: ShopDirectoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    LaunchedEffect(shopId) { viewModel.load(shopId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13DTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: shopId) },
        navigateBack = navigateBack,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { (id, summary) ->
        ShopDirectoryScreen(directory = summary, onNavigateToShop = { navigateToShop(id) })
    }
}

@Composable
fun BasketOptimizerRoute(
    categoryId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: BasketOptimizerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    LaunchedEffect(categoryId) { viewModel.load(categoryId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13KTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: categoryId) },
        navigateBack = navigateBack,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { data ->
        BasketOptimizerScreen(specs = data.specs, result = data.result)
    }
}

@Composable
fun VerifiedReviewsRoute(
    shopLocationId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: VerifiedReviewsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    LaunchedEffect(shopLocationId) { viewModel.load(shopLocationId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13LTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: shopLocationId) },
        navigateBack = navigateBack,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { data ->
        VerifiedReviewsAndQaScreen(overview = data.overview, qaThreads = data.qaThreads)
    }
}

@Composable
fun SafeMeetupSpotsRoute(
    clusterId: Long = 0L,
    conversationId: Long = 0L,
    sellerUserId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: SafeMeetupSpotsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    val handoverTargets by viewModel.handoverTargets.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)

    var pendingSpotId by remember { mutableStateOf<Long?>(null) }
    var selectedTargetId by remember(conversationId, handoverTargets) {
        mutableStateOf(
            if (conversationId > 0L) conversationId
            else handoverTargets.firstOrNull()?.id ?: 0L,
        )
    }
    var scheduledAt by remember { mutableStateOf(defaultTomorrowIsoUtc()) }

    LaunchedEffect(clusterId, conversationId, sellerUserId) {
        viewModel.load(clusterId, conversationId, sellerUserId)
    }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13MTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: clusterId, conversationId, sellerUserId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id, conversationId, sellerUserId) },
    ) { spots ->
        SafeMeetupSpotsScreen(
            spots = spots,
            onSelectSpot = { spot ->
                scheduledAt = defaultTomorrowIsoUtc()
                pendingSpotId = spot.id
            },
        )
    }

    pendingSpotId?.let { spotId ->
        val activeTarget = handoverTargets.firstOrNull { it.id == selectedTargetId }
        val resolvedConversationId = activeTarget?.id ?: conversationId
        val resolvedSellerId = activeTarget?.secondaryId ?: sellerUserId
        AlertDialog(
            onDismissRequest = { pendingSpotId = null },
            title = { Text(stringResource(Resources.String.CapMeetupDialogTitle), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (handoverTargets.isEmpty() && (conversationId <= 0L || sellerUserId <= 0L)) {
                        Text(
                            text = stringResource(Resources.String.CapMeetupNoConversations),
                            fontSize = FontSize.SMALL,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else if (handoverTargets.isNotEmpty()) {
                        Text(stringResource(Resources.String.CapMeetupConversationLabel), fontSize = FontSize.SMALL)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(handoverTargets, key = { it.id }) { target ->
                                FilterChip(
                                    selected = target.id == selectedTargetId,
                                    onClick = { selectedTargetId = target.id },
                                    label = { Text(target.label, fontSize = FontSize.SMALL) },
                                )
                            }
                        }
                    }
                    OutlinedTextField(
                        value = scheduledAt,
                        onValueChange = { scheduledAt = it },
                        label = { Text(stringResource(Resources.String.CapMeetupTimeLabel)) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = resolvedConversationId > 0L && resolvedSellerId > 0L && scheduledAt.isNotBlank(),
                    onClick = {
                        val targetTime = scheduledAt.trim()
                        pendingSpotId = null
                        viewModel.proposeHandover(
                            conversationId = resolvedConversationId,
                            spotId = spotId,
                            sellerUserId = resolvedSellerId,
                            scheduledAt = targetTime,
                        ) { ok ->
                            scope.launch { snackbarHostState.showSnackbar(if (ok) savedMsg else errorMsg) }
                        }
                    },
                ) { Text(stringResource(Resources.String.CapMeetupConfirmCta)) }
            },
            dismissButton = {
                TextButton(onClick = { pendingSpotId = null }) {
                    Text(stringResource(Resources.String.LegacyCancel))
                }
            },
        )
    }
}

@Composable
fun SubstitutionProposalsRoute(
    orderId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: SubstitutionProposalsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    LaunchedEffect(orderId) { viewModel.load(orderId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13OTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: orderId) },
        navigateBack = navigateBack,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { proposals ->
        SubstitutionProposalsScreen(
            proposals = proposals,
            onApprove = { viewModel.decide(it, true) },
            onReject = { viewModel.decide(it, false) },
        )
    }
}

@Composable
fun SurplusBagsRoute(
    navigateBack: () -> Unit,
    viewModel: SurplusBagsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    LaunchedEffect(Unit) { viewModel.load() }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13QTitle,
        state = state,
        onRetry = viewModel::load,
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
    ) { bags ->
        SurplusBagsScreen(
            bags = bags,
            onReserveBag = { bag ->
                viewModel.reserveBag(bag.id, 1) { ok ->
                    scope.launch { snackbarHostState.showSnackbar(if (ok) savedMsg else errorMsg) }
                }
            },
        )
    }
}

@Composable
fun WholesaleB2bRoute(
    offerId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: WholesaleB2bViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    LaunchedEffect(offerId) { viewModel.load(offerId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13RTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: offerId) },
        navigateBack = navigateBack,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { data ->
        WholesaleB2bScreen(tiers = data.tiers, proformas = data.proformas)
    }
}

@Composable
fun CommerceChatToolsRoute(
    shopLocationId: Long = 0L,
    conversationId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: CommerceChatToolsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedConversationId by viewModel.selectedConversationId.collectAsState()
    val selectedShopId by viewModel.selectedShopId.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    LaunchedEffect(shopLocationId, conversationId) { viewModel.load(shopLocationId, conversationId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13TTitle,
        state = state,
        onRetry = { viewModel.load(selectedShopId, selectedConversationId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
        contextOptions = options,
        selectedContextId = selectedConversationId,
        onSelectContext = { viewModel.load(shopLocationId = it.secondaryId, conversationId = it.id) },
    ) { data ->
        CommerceChatToolsScreen(
            quickReplies = data.quickReplies,
            offerCards = data.offerCards,
            onAcceptOfferCard = { card ->
                viewModel.acceptOfferCard(card.id) { ok ->
                    scope.launch { snackbarHostState.showSnackbar(if (ok) savedMsg else errorMsg) }
                }
            },
        )
    }
}

@Composable
fun DemandRadarRoute(
    clusterId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: DemandRadarViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    LaunchedEffect(clusterId) { viewModel.load(clusterId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13UTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: clusterId) },
        navigateBack = navigateBack,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { data ->
        DemandRadarInsightsScreen(demandItems = data.demandItems, priceReport = data.priceReport)
    }
}

@Composable
fun IndoorDirectoryRoute(
    clusterId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: IndoorDirectoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    LaunchedEffect(clusterId) { viewModel.load(clusterId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13VTitle,
        state = state,
        onRetry = { viewModel.load(selectedId.takeIf { it > 0L } ?: clusterId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { pack ->
        IndoorPassageDirectoryScreen(
            pack = pack,
            onDownloadOfflinePack = {
                viewModel.refreshAndVerifyOfflinePack(pack.buildingId) { ok ->
                    scope.launch { snackbarHostState.showSnackbar(if (ok) savedMsg else errorMsg) }
                }
            },
        )
    }
}

@Composable
fun SellerTrustCardRoute(
    shopLocationId: Long = 0L,
    navigateBack: () -> Unit,
    viewModel: SellerTrustCardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val options by viewModel.contextOptions.collectAsState()
    val selectedId by viewModel.selectedContextId.collectAsState()
    val claimOrders by viewModel.claimOrders.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    var showClaimDialog by remember { mutableStateOf(false) }
    var claimReason by remember { mutableStateOf("") }
    var selectedOrderId by remember { mutableStateOf(0L) }

    val effectiveShopId = selectedId.takeIf { it > 0L } ?: shopLocationId
    LaunchedEffect(shopLocationId) { viewModel.load(shopLocationId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapTrustTitle,
        state = state,
        onRetry = { viewModel.load(effectiveShopId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
        contextOptions = options,
        selectedContextId = selectedId,
        onSelectContext = { viewModel.load(it.id) },
    ) { card ->
        SellerTrustCardScreen(
            card = card,
            onOpenGuaranteeClaim = { showClaimDialog = true },
        )
    }
    if (showClaimDialog) {
        AlertDialog(
            onDismissRequest = { showClaimDialog = false },
            title = { Text(stringResource(Resources.String.CapTrustGuaranteeCta), fontWeight = FontWeight.Bold) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    if (claimOrders.isNotEmpty()) {
                        Text(stringResource(Resources.String.CapTrustOrderRefLabel), fontSize = FontSize.SMALL)
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            item {
                                FilterChip(
                                    selected = selectedOrderId == 0L,
                                    onClick = { selectedOrderId = 0L },
                                    label = { Text(stringResource(Resources.String.CapTrustNoOrderRef), fontSize = FontSize.SMALL) },
                                )
                            }
                            items(claimOrders, key = { it.id }) { order ->
                                FilterChip(
                                    selected = selectedOrderId == order.id,
                                    onClick = { selectedOrderId = order.id },
                                    label = {
                                        Text(
                                            stringResource(Resources.String.CapOrderChipFormat, order.id, order.label),
                                            fontSize = FontSize.SMALL,
                                        )
                                    },
                                )
                            }
                        }
                    }
                    TextField(
                        value = claimReason,
                        onValueChange = { claimReason = it },
                        placeholder = { Text(stringResource(Resources.String.LegacyReportReasonPlaceholder)) },
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
            },
            confirmButton = {
                TextButton(
                    enabled = claimReason.isNotBlank() && effectiveShopId > 0L,
                    onClick = {
                        val reason = claimReason.trim()
                        val orderRef = selectedOrderId
                        showClaimDialog = false
                        claimReason = ""
                        selectedOrderId = 0L
                        viewModel.openGuaranteeClaim(effectiveShopId, reason, orderRef) { ok ->
                            scope.launch { snackbarHostState.showSnackbar(if (ok) savedMsg else errorMsg) }
                        }
                    },
                ) { Text(stringResource(Resources.String.LegacySend)) }
            },
            dismissButton = {
                TextButton(onClick = { showClaimDialog = false }) {
                    Text(stringResource(Resources.String.LegacyCancel))
                }
            },
        )
    }
}


@Composable
internal fun QuoteRequestForm(draft: QuoteRequestDraft, edit: (QuoteRequestDraft) -> Unit, submit: () -> Unit) {
    Column(
        Modifier.fillMaxWidth().imePadding().verticalScroll(rememberScrollState()).padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(stringResource(Resources.String.RfqNew), style = MaterialTheme.typography.titleLarge)
        OutlinedTextField(draft.title, { edit(draft.copy(title = it)) }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(Resources.String.RfqProduct)) }, enabled = !draft.sending, singleLine = true)
        OutlinedTextField(draft.quantity, { edit(draft.copy(quantity = it)) }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(Resources.String.RfqQuantity)) }, enabled = !draft.sending, singleLine = true)
        OutlinedTextField(draft.details, { edit(draft.copy(details = it)) }, Modifier.fillMaxWidth(),
            label = { Text(stringResource(Resources.String.RfqDetails)) }, enabled = !draft.sending)
        if (draft.failed) Text(stringResource(Resources.String.CapCommonError), color = MaterialTheme.colorScheme.error)
        ActionButton(submit, Modifier.fillMaxWidth(), draft.valid && !draft.sending) {
            Text(stringResource(if (draft.failed) Resources.String.CapCommonRetry else Resources.String.LegacySubmit))
        }
    }
}
