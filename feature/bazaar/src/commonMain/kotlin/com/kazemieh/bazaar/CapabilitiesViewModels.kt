package com.kazemieh.bazaar

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.basket.BasketOptimizationResult
import com.kazemieh.domain.basket.BasketOptimizerRepository
import com.kazemieh.domain.basket.CategorySpecDefinition
import com.kazemieh.domain.basket.ShoppingListSummary
import com.kazemieh.domain.chattools.ChatOfferCard
import com.kazemieh.domain.chattools.ChatToolsRepository
import com.kazemieh.domain.chattools.MerchantQuickReply
import com.kazemieh.domain.indoor.IndoorDirectoryRepository
import com.kazemieh.domain.indoor.OfflineBuildingPack
import com.kazemieh.domain.insights.DemandRadarItem
import com.kazemieh.domain.insights.DemandRadarRepository
import com.kazemieh.domain.insights.PriceCompetitivenessReport
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Shop
import com.kazemieh.domain.meetup.SafeMeetupRepository
import com.kazemieh.domain.meetup.SafeMeetupSpot
import com.kazemieh.domain.reviews.PublicQaThread
import com.kazemieh.domain.reviews.ShopReviewsOverview
import com.kazemieh.domain.reviews.VerifiedReviewRepository
import com.kazemieh.domain.rfq.RfqRepository
import com.kazemieh.domain.rfq.RfqWithQuotes
import com.kazemieh.domain.scorecard.PublicTrustCard
import com.kazemieh.domain.scorecard.SellerScorecardRepository
import com.kazemieh.domain.substitution.SubstitutionProposal
import com.kazemieh.domain.substitution.SubstitutionRepository
import com.kazemieh.domain.surplus.SurplusBagRepository
import com.kazemieh.domain.surplus.SurplusLocalBag
import com.kazemieh.domain.wholesale.ProformaInvoice
import com.kazemieh.domain.wholesale.WholesalePriceTier
import com.kazemieh.domain.wholesale.WholesaleRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface CapabilityUiState<out T> {
    data object Loading : CapabilityUiState<Nothing>
    data object Empty : CapabilityUiState<Nothing>
    data class Error(val code: Int? = null) : CapabilityUiState<Nothing>
    data class Ready<T>(val data: T) : CapabilityUiState<T>
}

/** Real server-backed context chip used when a Hub route opens without an explicit target ID. */
data class ContextOption(
    val id: Long,
    val label: String,
    val secondaryId: Long = 0L,
    val tertiaryId: Long = 0L,
)

private suspend fun loadRealLocations(marketplace: MarketplaceRepository): List<ContextOption> {
    val rastehs = (marketplace.getRastehs() as? AppResult.Success)?.data ?: return emptyList()
    val byId = linkedMapOf<Long, ContextOption>()
    for (rasteh in rastehs.take(5)) {
        val locs = (marketplace.getLocationsByRasteh(rasteh.id) as? AppResult.Success)?.data ?: continue
        for (loc in locs) {
            byId.getOrPut(loc.id) { ContextOption(id = loc.id, label = loc.name) }
        }
        if (byId.size >= 12) break
    }
    return byId.values.toList()
}

private suspend fun loadRealShops(marketplace: MarketplaceRepository): List<ContextOption> {
    val shops = (marketplace.searchShops(null, null, null, null, "rating") as? AppResult.Success)?.data
        ?: return emptyList()
    return shops.take(12).map { shop ->
        ContextOption(
            id = shop.id,
            label = shop.name,
            secondaryId = shop.locationId ?: 0L,
            tertiaryId = shop.ownerUserId ?: 0L,
        )
    }
}

private suspend fun loadRealOrders(marketplace: MarketplaceRepository): List<ContextOption> {
    val orders = (marketplace.getMyOrders() as? AppResult.Success)?.data ?: return emptyList()
    return orders.take(12).map { order ->
        ContextOption(
            id = order.id,
            label = order.shopName ?: "#${order.id}",
            secondaryId = order.shopId ?: 0L,
        )
    }
}

// 13B — Multi-quote RFQ Comparison
data class QuoteRequestDraft(
    val title: String = "",
    val quantity: String = "",
    val details: String = "",
    val sending: Boolean = false,
    val failed: Boolean = false,
    val createdId: String? = null,
) {
    val valid get() = title.trim().length in 1..180 && (quantity.toIntOrNull() ?: 0) > 0
}

class RfqComparisonViewModel(
    private val repository: RfqRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<RfqWithQuotes>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()
    var currentRfqId: String = ""
        private set
    private val requestList = MutableStateFlow<List<com.kazemieh.domain.rfq.RfqRequest>>(emptyList())
    val requests = requestList.asStateFlow()
    private val form = MutableStateFlow(QuoteRequestDraft())
    val draft = form.asStateFlow()
    private var submissionKey: String? = null
    private var loading: kotlinx.coroutines.Job? = null

    fun consumeCreated() { form.value = form.value.copy(createdId = null) }

    fun edit(value: QuoteRequestDraft) {
        if (form.value.sending) return
        submissionKey = null
        form.value = value.copy(createdId = null, failed = false)
    }

    @OptIn(kotlin.uuid.ExperimentalUuidApi::class)
    fun submit() {
        val value = form.value
        if (!value.valid || value.sending) return
        val key = submissionKey ?: kotlin.uuid.Uuid.random().toString().also { submissionKey = it }
        form.value = value.copy(sending = true, failed = false)
        viewModelScope.launch {
            val result = repository.createRfq(null, null, value.title.trim(), value.details.trim().ifBlank { null },
                value.quantity.toInt(), key)
            if (result is AppResult.Success) {
                submissionKey = null
                form.value = QuoteRequestDraft(createdId = result.data.id)
                load(result.data.id)
            } else form.value = value.copy(failed = true)
        }
    }

    fun load(rfqId: String = "") {
        currentRfqId = rfqId
        loading?.cancel()
        _state.value = CapabilityUiState.Loading
        loading = viewModelScope.launch {
            val mine = repository.listMyRfqs()
            if (mine is AppResult.Success) requestList.value = mine.data
            if (rfqId.isBlank() && mine is AppResult.Error) {
                _state.value = CapabilityUiState.Error(mine.code)
                return@launch
            }
            val targetId = rfqId.ifBlank { requestList.value.firstOrNull()?.id.orEmpty() }
            if (targetId.isBlank()) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            currentRfqId = targetId
            when (val detail = repository.getRfqWithQuotes(targetId)) {
                is AppResult.Success -> _state.value = CapabilityUiState.Ready(detail.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(detail.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun acceptQuote(quoteId: String) {
        val ready = _state.value as? CapabilityUiState.Ready ?: return
        val id = currentRfqId
        if (id.isBlank() || ready.data.rfq.id != id) return
        if (!ready.data.canAcceptQuote(quoteId)) {
            load(id)
            return
        }
        if (!_state.compareAndSet(ready, CapabilityUiState.Loading)) return
        viewModelScope.launch {
            val res = repository.acceptQuote(id, quoteId)
            if (currentRfqId != id) return@launch
            when (res) {
                is AppResult.Success -> _state.value = CapabilityUiState.Ready(res.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }
}

// 13D — Hyperlocal Shop Directory
class ShopDirectoryViewModel(
    private val repository: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<Pair<Long, ShopDirectorySummaryUi>>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    fun load(shopId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val options = if (_contextOptions.value.isEmpty()) loadRealShops(repository) else _contextOptions.value
            if (_contextOptions.value.isEmpty()) _contextOptions.value = options
            val targetId = if (shopId > 0L) shopId else options.firstOrNull()?.id ?: 0L
            if (targetId <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            _selectedContextId.value = targetId
            when (val res = repository.getShop(targetId)) {
                is AppResult.Success -> {
                    val shop: Shop = res.data
                    _state.value = CapabilityUiState.Ready(shop.id to ShopDirectorySummaryUi(
                        shopName = shop.name,
                        verified = shop.verified,
                        hours = shop.workingHoursJson?.takeIf { it.isNotBlank() },
                        addressLabel = shop.address?.takeIf { it.isNotBlank() },
                        hasChat = shop.hasChat,
                        acceptsOffers = shop.acceptsOffers,
                    ))
                }
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }
}

// 13K — Parametric Specs & Basket Optimizer
data class BasketOptimizerUiData(
    val specs: List<CategorySpecDefinition> = emptyList(),
    val lists: List<ShoppingListSummary> = emptyList(),
    val result: BasketOptimizationResult? = null,
)

class BasketOptimizerViewModel(
    private val repository: BasketOptimizerRepository,
    private val marketplace: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<BasketOptimizerUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    fun load(categoryId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val options = if (_contextOptions.value.isEmpty()) {
                (marketplace.getRastehs() as? AppResult.Success)?.data
                    ?.map { ContextOption(id = it.id, label = it.label) }
                    .orEmpty()
            } else {
                _contextOptions.value
            }
            if (_contextOptions.value.isEmpty()) _contextOptions.value = options
            val targetId = if (categoryId > 0L) categoryId else options.firstOrNull()?.id ?: 0L
            _selectedContextId.value = targetId

            val listsRes = repository.listMyShoppingLists()
            val lists = if (listsRes is AppResult.Success) listsRes.data else emptyList()
            val specsRes = if (targetId > 0L) repository.listCategorySpecs(targetId) else null
            val specs = if (specsRes is AppResult.Success) specsRes.data else emptyList()
            if (specsRes is AppResult.Error && listsRes is AppResult.Error) {
                _state.value = CapabilityUiState.Error(specsRes.code)
            } else if (specs.isEmpty() && lists.isEmpty()) {
                _state.value = CapabilityUiState.Empty
            } else {
                _state.value = CapabilityUiState.Ready(BasketOptimizerUiData(specs = specs, lists = lists))
            }
        }
    }
}

// 13L — Verified Reviews & Public Q&A
data class VerifiedReviewsUiData(
    val overview: ShopReviewsOverview,
    val qaThreads: List<PublicQaThread>,
)

class VerifiedReviewsViewModel(
    private val repository: VerifiedReviewRepository,
    private val marketplace: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<VerifiedReviewsUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    fun load(shopLocationId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val options = if (_contextOptions.value.isEmpty()) loadRealShops(marketplace) else _contextOptions.value
            if (_contextOptions.value.isEmpty()) _contextOptions.value = options
            val targetId = if (shopLocationId > 0L) shopLocationId else options.firstOrNull()?.id ?: 0L
            if (targetId <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            _selectedContextId.value = targetId
            val revRes = repository.getShopReviews(targetId)
            val qaRes = repository.listShopQa(targetId)
            when (revRes) {
                is AppResult.Success -> {
                    val qa = if (qaRes is AppResult.Success) qaRes.data else emptyList()
                    _state.value = CapabilityUiState.Ready(VerifiedReviewsUiData(revRes.data, qa))
                }
                is AppResult.Error -> _state.value = CapabilityUiState.Error(revRes.code)
                AppResult.Loading -> Unit
            }
        }
    }
}

// 13M — Safe MeetUp Spots
class SafeMeetupSpotsViewModel(
    private val repository: SafeMeetupRepository,
    private val marketplace: MarketplaceRepository,
    private val interaction: InteractionRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<List<SafeMeetupSpot>>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    // id = conversationId, secondaryId = sellerUserId, tertiaryId = shopLocationId
    private val _handoverTargets = MutableStateFlow<List<ContextOption>>(emptyList())
    val handoverTargets = _handoverTargets.asStateFlow()

    fun load(clusterId: Long = 0L, conversationId: Long = 0L, sellerUserId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val locations = if (_contextOptions.value.isEmpty()) loadRealLocations(marketplace) else _contextOptions.value
            if (_contextOptions.value.isEmpty()) _contextOptions.value = locations

            val conversations = (interaction.getConversations() as? AppResult.Success)?.data.orEmpty()
            val resolvedTargets = conversations.take(12).mapNotNull { convo ->
                val sid = convo.shopId ?: return@mapNotNull null
                val shop = (marketplace.getShop(sid) as? AppResult.Success)?.data
                val ownerId = shop?.ownerUserId ?: 0L
                val locId = shop?.locationId ?: 0L
                if (ownerId <= 0L) return@mapNotNull null
                ContextOption(
                    id = convo.id,
                    label = convo.shopName ?: shop?.name ?: "#${convo.id}",
                    secondaryId = ownerId,
                    tertiaryId = locId,
                )
            }
            _handoverTargets.value = if (conversationId > 0L && sellerUserId > 0L && resolvedTargets.none { it.id == conversationId }) {
                listOf(ContextOption(id = conversationId, label = "#$conversationId", secondaryId = sellerUserId)) + resolvedTargets
            } else {
                resolvedTargets
            }

            val fromConversationLocation = if (conversationId > 0L) {
                resolvedTargets.firstOrNull { it.id == conversationId }?.tertiaryId ?: 0L
            } else 0L
            val targetClusterId = when {
                clusterId > 0L -> clusterId
                fromConversationLocation > 0L -> fromConversationLocation
                else -> locations.firstOrNull()?.id ?: 0L
            }
            if (targetClusterId <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            _selectedContextId.value = targetClusterId
            when (val res = repository.listVerifiedSpots(targetClusterId)) {
                is AppResult.Success -> _state.value = if (res.data.isEmpty()) CapabilityUiState.Empty else CapabilityUiState.Ready(res.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun proposeHandover(
        conversationId: Long,
        spotId: Long,
        sellerUserId: Long,
        scheduledAt: String,
        onResult: (Boolean) -> Unit,
    ) {
        if (conversationId <= 0L || sellerUserId <= 0L || scheduledAt.isBlank()) {
            onResult(false)
            return
        }
        viewModelScope.launch {
            when (repository.proposeAppointment(conversationId, spotId, sellerUserId, scheduledAt.trim())) {
                is AppResult.Success -> onResult(true)
                else -> onResult(false)
            }
        }
    }
}

// 13O — Out-of-stock Substitution Proposals
class SubstitutionProposalsViewModel(
    private val repository: SubstitutionRepository,
    private val marketplace: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<List<SubstitutionProposal>>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    private var currentOrderId: Long = 0L

    fun load(orderId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val orders = if (_contextOptions.value.isEmpty()) loadRealOrders(marketplace) else _contextOptions.value
            if (_contextOptions.value.isEmpty()) _contextOptions.value = orders
            val targetId = if (orderId > 0L) orderId else orders.firstOrNull()?.id ?: 0L
            if (targetId <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            currentOrderId = targetId
            _selectedContextId.value = targetId
            when (val res = repository.listByOrder(targetId)) {
                is AppResult.Success -> _state.value = if (res.data.isEmpty()) CapabilityUiState.Empty else CapabilityUiState.Ready(res.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun decide(proposalId: Long, approve: Boolean) {
        if (currentOrderId <= 0L) return
        viewModelScope.launch {
            when (val res = repository.decide(proposalId, approve)) {
                is AppResult.Success -> load(currentOrderId)
                is AppResult.Error -> _state.update { CapabilityUiState.Error(res.code) }
                AppResult.Loading -> Unit
            }
        }
    }
}

// 13Q — Surplus Bags
class SurplusBagsViewModel(
    private val repository: SurplusBagRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<List<SurplusLocalBag>>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load() {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            when (val res = repository.listToday()) {
                is AppResult.Success -> _state.value = if (res.data.isEmpty()) CapabilityUiState.Empty else CapabilityUiState.Ready(res.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun reserveBag(bagId: Long, quantity: Int = 1, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (repository.reserveBag(bagId, quantity)) {
                is AppResult.Success -> {
                    load()
                    onResult(true)
                }
                else -> onResult(false)
            }
        }
    }
}

// 13R — Wholesale B2B & Proformas
data class WholesaleB2bUiData(
    val tiers: List<WholesalePriceTier> = emptyList(),
    val proformas: List<ProformaInvoice> = emptyList(),
)

class WholesaleB2bViewModel(
    private val repository: WholesaleRepository,
    private val marketplace: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<WholesaleB2bUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    fun load(offerId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val options = if (_contextOptions.value.isEmpty()) {
                (marketplace.searchProducts(null, null, null, null, null, null) as? AppResult.Success)?.data
                    ?.take(12)
                    ?.map { ContextOption(id = it.id, label = it.name, secondaryId = it.shopId ?: 0L) }
                    .orEmpty()
            } else {
                _contextOptions.value
            }
            if (_contextOptions.value.isEmpty()) _contextOptions.value = options
            val targetId = if (offerId > 0L) offerId else options.firstOrNull()?.id ?: 0L
            _selectedContextId.value = targetId

            val pfRes = repository.listMyProformas()
            val proformas = if (pfRes is AppResult.Success) pfRes.data else emptyList()
            val tiersRes = if (targetId > 0L) repository.listTiers(targetId) else null
            val tiers = if (tiersRes is AppResult.Success) tiersRes.data else emptyList()
            if (tiersRes is AppResult.Error && pfRes is AppResult.Error) {
                _state.value = CapabilityUiState.Error(tiersRes.code)
            } else if (tiers.isEmpty() && proformas.isEmpty()) {
                _state.value = CapabilityUiState.Empty
            } else {
                _state.value = CapabilityUiState.Ready(WholesaleB2bUiData(tiers = tiers, proformas = proformas))
            }
        }
    }
}

// 13T — Commerce Chat Tools
data class CommerceChatToolsUiData(
    val quickReplies: List<MerchantQuickReply> = emptyList(),
    val offerCards: List<ChatOfferCard> = emptyList(),
)

class CommerceChatToolsViewModel(
    private val repository: ChatToolsRepository,
    private val interaction: InteractionRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<CommerceChatToolsUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    // id = conversationId, secondaryId = shopId
    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedConversationId = MutableStateFlow(0L)
    val selectedConversationId = _selectedConversationId.asStateFlow()

    private val _selectedShopId = MutableStateFlow(0L)
    val selectedShopId = _selectedShopId.asStateFlow()

    fun load(shopLocationId: Long = 0L, conversationId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val options = if (_contextOptions.value.isEmpty()) {
                (interaction.getConversations() as? AppResult.Success)?.data
                    ?.take(12)
                    ?.map { ContextOption(id = it.id, label = it.shopName ?: "#${it.id}", secondaryId = it.shopId ?: 0L) }
                    .orEmpty()
            } else {
                _contextOptions.value
            }
            if (_contextOptions.value.isEmpty()) _contextOptions.value = options

            val targetConvo = when {
                conversationId > 0L -> conversationId
                else -> options.firstOrNull()?.id ?: 0L
            }
            val targetShop = when {
                shopLocationId > 0L -> shopLocationId
                else -> options.firstOrNull { it.id == targetConvo }?.secondaryId ?: options.firstOrNull()?.secondaryId ?: 0L
            }
            if (targetConvo <= 0L && targetShop <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            _selectedConversationId.value = targetConvo
            _selectedShopId.value = targetShop

            val qrRes = if (targetShop > 0L) repository.listQuickReplies(targetShop) else null
            val cardRes = if (targetConvo > 0L) repository.listConversationOfferCards(targetConvo) else null
            val qr = if (qrRes is AppResult.Success) qrRes.data else emptyList()
            val cards = if (cardRes is AppResult.Success) cardRes.data else emptyList()
            if (qrRes is AppResult.Error && cardRes is AppResult.Error) {
                _state.value = CapabilityUiState.Error(qrRes.code)
            } else if (qr.isEmpty() && cards.isEmpty()) {
                _state.value = CapabilityUiState.Empty
            } else {
                _state.value = CapabilityUiState.Ready(CommerceChatToolsUiData(quickReplies = qr, offerCards = cards))
            }
        }
    }

    fun acceptOfferCard(cardId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (repository.acceptOfferCard(cardId)) {
                is AppResult.Success -> {
                    load(_selectedShopId.value, _selectedConversationId.value)
                    onResult(true)
                }
                else -> onResult(false)
            }
        }
    }
}

// 13U — Demand Radar & Price Benchmark
data class DemandRadarUiData(
    val demandItems: List<DemandRadarItem> = emptyList(),
    val priceReport: PriceCompetitivenessReport? = null,
)

class DemandRadarViewModel(
    private val repository: DemandRadarRepository,
    private val marketplace: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<DemandRadarUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    fun load(clusterId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val locations = if (_contextOptions.value.isEmpty()) loadRealLocations(marketplace) else _contextOptions.value
            if (_contextOptions.value.isEmpty()) _contextOptions.value = locations
            val targetId = if (clusterId > 0L) clusterId else locations.firstOrNull()?.id ?: 0L
            if (targetId <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            _selectedContextId.value = targetId
            when (val res = repository.getClusterDemandRadar(targetId)) {
                is AppResult.Success -> {
                    if (res.data.isEmpty()) {
                        _state.value = CapabilityUiState.Empty
                    } else {
                        _state.value = CapabilityUiState.Ready(DemandRadarUiData(demandItems = res.data))
                    }
                }
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }
}

// 13H — Transparent Seller Health Card
class SellerTrustCardViewModel(
    private val repository: SellerScorecardRepository,
    private val marketplace: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<PublicTrustCard>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    private val _claimOrders = MutableStateFlow<List<ContextOption>>(emptyList())
    val claimOrders = _claimOrders.asStateFlow()

    fun load(shopLocationId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val shops = if (_contextOptions.value.isEmpty()) loadRealShops(marketplace) else _contextOptions.value
            if (_contextOptions.value.isEmpty()) _contextOptions.value = shops
            if (_claimOrders.value.isEmpty()) _claimOrders.value = loadRealOrders(marketplace)

            val targetId = if (shopLocationId > 0L) shopLocationId else shops.firstOrNull()?.id ?: 0L
            if (targetId <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            _selectedContextId.value = targetId
            when (val res = repository.getPublicTrustCard(targetId)) {
                is AppResult.Success -> _state.value = CapabilityUiState.Ready(res.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun openGuaranteeClaim(
        shopLocationId: Long,
        reason: String,
        orderId: Long = 0L,
        onResult: (Boolean) -> Unit,
    ) {
        if (shopLocationId <= 0L) {
            onResult(false)
            return
        }
        val refType = if (orderId > 0L) "ORDER" else "SHOP"
        val refId = if (orderId > 0L) orderId else shopLocationId
        viewModelScope.launch {
            when (repository.openGuaranteeClaim(shopLocationId, refType, refId, reason)) {
                is AppResult.Success -> {
                    load(shopLocationId)
                    onResult(true)
                }
                else -> onResult(false)
            }
        }
    }
}

// 13V — Indoor Passage Directory & Offline Pack
class IndoorDirectoryViewModel(
    private val repository: IndoorDirectoryRepository,
    private val marketplace: MarketplaceRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<OfflineBuildingPack>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    private val _contextOptions = MutableStateFlow<List<ContextOption>>(emptyList())
    val contextOptions = _contextOptions.asStateFlow()

    private val _selectedContextId = MutableStateFlow(0L)
    val selectedContextId = _selectedContextId.asStateFlow()

    fun load(clusterId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val locations = if (_contextOptions.value.isEmpty()) loadRealLocations(marketplace) else _contextOptions.value
            if (_contextOptions.value.isEmpty()) _contextOptions.value = locations
            val targetId = if (clusterId > 0L) clusterId else locations.firstOrNull()?.id ?: 0L
            if (targetId <= 0L) {
                _state.value = CapabilityUiState.Empty
                return@launch
            }
            _selectedContextId.value = targetId
            when (val buildingsRes = repository.listBuildings(targetId)) {
                is AppResult.Success -> {
                    val first = buildingsRes.data.firstOrNull()
                    if (first == null) {
                        _state.value = CapabilityUiState.Empty
                        return@launch
                    }
                    when (val packRes = repository.getOfflinePack(first.id)) {
                        is AppResult.Success -> _state.value = CapabilityUiState.Ready(packRes.data)
                        is AppResult.Error -> _state.value = CapabilityUiState.Error(packRes.code)
                        AppResult.Loading -> Unit
                    }
                }
                is AppResult.Error -> _state.value = CapabilityUiState.Error(buildingsRes.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun refreshAndVerifyOfflinePack(buildingId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (val packRes = repository.getOfflinePack(buildingId)) {
                is AppResult.Success -> {
                    _state.value = CapabilityUiState.Ready(packRes.data)
                    onResult(packRes.data.sha256Checksum.isNotBlank())
                }
                else -> onResult(false)
            }
        }
    }
}
