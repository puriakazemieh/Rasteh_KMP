package com.kazemieh.bazaar

import androidx.compose.foundation.layout.*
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun <T> CapabilityRouteShell(
    titleRes: StringResource,
    state: CapabilityUiState<T>,
    onRetry: () -> Unit,
    navigateBack: () -> Unit,
    snackbarHostState: SnackbarHostState = remember { SnackbarHostState() },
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
        Box(modifier = Modifier.fillMaxSize().padding(padding)) {
            when (state) {
                CapabilityUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                CapabilityUiState.Empty -> {
                    Text(
                        text = stringResource(Resources.String.CapCommonEmpty),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                    )
                }
                is CapabilityUiState.Error -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center).padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = stringResource(Resources.String.CapCommonError),
                            color = MaterialTheme.colorScheme.error,
                        )
                        Button(onClick = onRetry, modifier = Modifier.minTouchTarget()) {
                            Text(stringResource(Resources.String.CapCommonRetry), fontSize = FontSize.SMALL)
                        }
                    }
                }
                is CapabilityUiState.Ready -> content(state.data)
            }
        }
    }
}

@Composable
fun RfqComparisonRoute(
    rfqId: String = "",
    navigateBack: () -> Unit,
    viewModel: RfqComparisonViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(rfqId) { viewModel.load(rfqId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13BTitle,
        state = state,
        onRetry = { viewModel.load(rfqId) },
        navigateBack = navigateBack,
    ) { data ->
        RfqComparisonScreen(data = data, onAcceptQuote = viewModel::acceptQuote)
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
    LaunchedEffect(shopId) { viewModel.load(shopId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13DTitle,
        state = state,
        onRetry = { viewModel.load(shopId) },
        navigateBack = navigateBack,
    ) { (id, summary) ->
        ShopDirectoryScreen(directory = summary, onNavigateToShop = { navigateToShop(id) })
    }
}

@Composable
fun BasketOptimizerRoute(
    categoryId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: BasketOptimizerViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(categoryId) { viewModel.load(categoryId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13KTitle,
        state = state,
        onRetry = { viewModel.load(categoryId) },
        navigateBack = navigateBack,
    ) { data ->
        BasketOptimizerScreen(specs = data.specs, result = data.result)
    }
}

@Composable
fun VerifiedReviewsRoute(
    shopLocationId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: VerifiedReviewsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(shopLocationId) { viewModel.load(shopLocationId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13LTitle,
        state = state,
        onRetry = { viewModel.load(shopLocationId) },
        navigateBack = navigateBack,
    ) { data ->
        VerifiedReviewsAndQaScreen(overview = data.overview, qaThreads = data.qaThreads)
    }
}

@Composable
fun SafeMeetupSpotsRoute(
    clusterId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: SafeMeetupSpotsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    LaunchedEffect(clusterId) { viewModel.load(clusterId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13MTitle,
        state = state,
        onRetry = { viewModel.load(clusterId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
    ) { spots ->
        SafeMeetupSpotsScreen(
            spots = spots,
            onSelectSpot = { spot ->
                viewModel.proposeHandover(
                    conversationId = 1L,
                    spotId = spot.id,
                    sellerUserId = 1L,
                    scheduledAt = "2026-12-29T12:00:00Z",
                ) { ok ->
                    scope.launch { snackbarHostState.showSnackbar(if (ok) savedMsg else errorMsg) }
                }
            },
        )
    }
}

@Composable
fun SubstitutionProposalsRoute(
    orderId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: SubstitutionProposalsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(orderId) { viewModel.load(orderId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13OTitle,
        state = state,
        onRetry = { viewModel.load(orderId) },
        navigateBack = navigateBack,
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
    offerId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: WholesaleB2bViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(offerId) { viewModel.load(offerId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13RTitle,
        state = state,
        onRetry = { viewModel.load(offerId) },
        navigateBack = navigateBack,
    ) { data ->
        WholesaleB2bScreen(tiers = data.tiers, proformas = data.proformas)
    }
}

@Composable
fun CommerceChatToolsRoute(
    shopLocationId: Long = 1L,
    conversationId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: CommerceChatToolsViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    LaunchedEffect(shopLocationId, conversationId) { viewModel.load(shopLocationId, conversationId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13TTitle,
        state = state,
        onRetry = { viewModel.load(shopLocationId, conversationId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
    ) { data ->
        CommerceChatToolsScreen(
            quickReplies = data.quickReplies,
            offerCards = data.offerCards,
            onAcceptOfferCard = { card ->
                viewModel.acceptOfferCard(card.id, shopLocationId, conversationId) { ok ->
                    scope.launch { snackbarHostState.showSnackbar(if (ok) savedMsg else errorMsg) }
                }
            },
        )
    }
}

@Composable
fun DemandRadarRoute(
    clusterId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: DemandRadarViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    LaunchedEffect(clusterId) { viewModel.load(clusterId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13UTitle,
        state = state,
        onRetry = { viewModel.load(clusterId) },
        navigateBack = navigateBack,
    ) { data ->
        DemandRadarInsightsScreen(demandItems = data.demandItems, priceReport = data.priceReport)
    }
}

@Composable
fun IndoorDirectoryRoute(
    clusterId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: IndoorDirectoryViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    LaunchedEffect(clusterId) { viewModel.load(clusterId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapHub13VTitle,
        state = state,
        onRetry = { viewModel.load(clusterId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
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
    shopLocationId: Long = 1L,
    navigateBack: () -> Unit,
    viewModel: SellerTrustCardViewModel = koinViewModel(),
) {
    val state by viewModel.state.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val savedMsg = stringResource(Resources.String.CapCommonActionSaved)
    val errorMsg = stringResource(Resources.String.CapCommonError)
    var showClaimDialog by remember { mutableStateOf(false) }
    var claimReason by remember { mutableStateOf("") }
    LaunchedEffect(shopLocationId) { viewModel.load(shopLocationId) }
    CapabilityRouteShell(
        titleRes = Resources.String.CapTrustTitle,
        state = state,
        onRetry = { viewModel.load(shopLocationId) },
        navigateBack = navigateBack,
        snackbarHostState = snackbarHostState,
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
                TextField(
                    value = claimReason,
                    onValueChange = { claimReason = it },
                    placeholder = { Text(stringResource(Resources.String.LegacyReportReasonPlaceholder)) },
                )
            },
            confirmButton = {
                TextButton(
                    enabled = claimReason.isNotBlank(),
                    onClick = {
                        val reason = claimReason.trim()
                        showClaimDialog = false
                        claimReason = ""
                        viewModel.openGuaranteeClaim(shopLocationId, reason) { ok ->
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
