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

// 13B — Multi-quote RFQ Comparison
class RfqComparisonViewModel(
    private val repository: RfqRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<RfqWithQuotes>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()
    private var currentRfqId: String = ""

    fun load(rfqId: String = "") {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val targetId = rfqId.ifBlank {
                when (val mine = repository.listMyRfqs()) {
                    is AppResult.Success -> mine.data.firstOrNull()?.id.orEmpty()
                    is AppResult.Error -> {
                        _state.value = CapabilityUiState.Error(mine.code)
                        return@launch
                    }
                    AppResult.Loading -> ""
                }
            }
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
        if (currentRfqId.isBlank()) return
        viewModelScope.launch {
            when (val res = repository.acceptQuote(currentRfqId, quoteId)) {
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

    fun load(shopId: Long = 0L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val res: AppResult<Shop?> = if (shopId > 0L) {
                when (val single = repository.getShop(shopId)) {
                    is AppResult.Success -> AppResult.Success(single.data)
                    is AppResult.Error -> single
                    AppResult.Loading -> AppResult.Loading
                }
            } else {
                when (val list = repository.searchShops(null, null, null, null, "rating")) {
                    is AppResult.Success -> AppResult.Success(list.data.firstOrNull())
                    is AppResult.Error -> list
                    AppResult.Loading -> AppResult.Loading
                }
            }
            when (res) {
                is AppResult.Success -> {
                    val shop = res.data
                    if (shop == null) {
                        _state.value = CapabilityUiState.Empty
                    } else {
                        val amenities = buildList {
                            if (shop.verified) add("✓")
                            if (shop.hasChat) add("Chat")
                            if (shop.acceptsOffers) add("Offers")
                        }
                        _state.value = CapabilityUiState.Ready(
                            shop.id to ShopDirectorySummaryUi(
                                shopName = shop.name,
                                isOpenNow = shop.status.equals("APPROVED", ignoreCase = true),
                                todayHoursLabel = shop.workingHoursJson?.takeIf { it.isNotBlank() } ?: "09:00 - 21:00",
                                addressLabel = shop.address?.takeIf { it.isNotBlank() } ?: "-",
                                amenities = amenities,
                            ),
                        )
                    }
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<BasketOptimizerUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(categoryId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val specsRes = repository.listCategorySpecs(categoryId)
            val listsRes = repository.listMyShoppingLists()
            val specs = if (specsRes is AppResult.Success) specsRes.data else emptyList()
            val lists = if (listsRes is AppResult.Success) listsRes.data else emptyList()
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<VerifiedReviewsUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(shopLocationId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val revRes = repository.getShopReviews(shopLocationId)
            val qaRes = repository.listShopQa(shopLocationId)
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<List<SafeMeetupSpot>>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(clusterId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            when (val res = repository.listVerifiedSpots(clusterId)) {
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
        viewModelScope.launch {
            when (repository.proposeAppointment(conversationId, spotId, sellerUserId, scheduledAt)) {
                is AppResult.Success -> onResult(true)
                else -> onResult(false)
            }
        }
    }
}

// 13O — Out-of-stock Substitution Proposals
class SubstitutionProposalsViewModel(
    private val repository: SubstitutionRepository,
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<List<SubstitutionProposal>>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()
    private var currentOrderId: Long = 1L

    fun load(orderId: Long = 1L) {
        currentOrderId = orderId
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            when (val res = repository.listByOrder(orderId)) {
                is AppResult.Success -> _state.value = if (res.data.isEmpty()) CapabilityUiState.Empty else CapabilityUiState.Ready(res.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun decide(proposalId: Long, approve: Boolean) {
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<WholesaleB2bUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(offerId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val tiersRes = repository.listTiers(offerId)
            val pfRes = repository.listMyProformas()
            val tiers = if (tiersRes is AppResult.Success) tiersRes.data else emptyList()
            val proformas = if (pfRes is AppResult.Success) pfRes.data else emptyList()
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<CommerceChatToolsUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(shopLocationId: Long = 1L, conversationId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            val qrRes = repository.listQuickReplies(shopLocationId)
            val cardRes = repository.listConversationOfferCards(conversationId)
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

    fun acceptOfferCard(cardId: Long, shopLocationId: Long, conversationId: Long, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            when (repository.acceptOfferCard(cardId)) {
                is AppResult.Success -> {
                    load(shopLocationId, conversationId)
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<DemandRadarUiData>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(clusterId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            when (val res = repository.getClusterDemandRadar(clusterId)) {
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<PublicTrustCard>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(shopLocationId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            when (val res = repository.getPublicTrustCard(shopLocationId)) {
                is AppResult.Success -> _state.value = CapabilityUiState.Ready(res.data)
                is AppResult.Error -> _state.value = CapabilityUiState.Error(res.code)
                AppResult.Loading -> Unit
            }
        }
    }

    fun openGuaranteeClaim(
        shopLocationId: Long,
        reason: String,
        referenceType: String = "ORDER",
        referenceId: Long = shopLocationId,
        onResult: (Boolean) -> Unit,
    ) {
        viewModelScope.launch {
            when (repository.openGuaranteeClaim(shopLocationId, referenceType, referenceId, reason)) {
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
) : ViewModel() {
    private val _state = MutableStateFlow<CapabilityUiState<OfflineBuildingPack>>(CapabilityUiState.Loading)
    val state = _state.asStateFlow()

    fun load(clusterId: Long = 1L) {
        _state.value = CapabilityUiState.Loading
        viewModelScope.launch {
            when (val buildingsRes = repository.listBuildings(clusterId)) {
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
