package com.kazemieh.bazaar

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.rfq.RfqRepository
import com.kazemieh.domain.rfq.RfqRequest
import com.kazemieh.domain.rfq.RfqStatus
import com.kazemieh.domain.trust.ActivityItem
import com.kazemieh.domain.trust.ShopFollow
import com.kazemieh.domain.trust.TrustRepository
import com.kazemieh.domain.workspace.VendorShopSummary
import com.kazemieh.domain.workspace.WorkspaceRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Clock
import kotlin.time.Instant

enum class AccountSection { Following, Reviews, Quotes }

internal fun RfqRequest.acceptsProposals(now: Instant = Clock.System.now()): Boolean =
    status in setOf(RfqStatus.OPEN, RfqStatus.QUOTED) && acceptedQuoteId == null && quantity > 0 &&
        runCatching { Instant.parse(expiresAt) > now }.getOrDefault(false)

internal fun String.positiveNumber(): Long? =
    takeIf { it.all(Char::isDigit) }?.map { it.digitToInt() }?.joinToString("")?.toLongOrNull()?.takeIf { it > 0 }

class AccountHistoryViewModel(
    private val trust: TrustRepository,
    private val workspace: WorkspaceRepository,
    private val rfqs: RfqRepository,
) : ViewModel() {
    var follows by mutableStateOf<AppResult<List<ShopFollow>>>(AppResult.Loading)
        private set
    var activity by mutableStateOf<AppResult<List<ActivityItem>>>(AppResult.Loading)
        private set
    var page by mutableStateOf(0)
        private set
    var shops by mutableStateOf<AppResult<List<VendorShopSummary>>>(AppResult.Loading)
        private set
    var selected by mutableStateOf<VendorShopSummary?>(null)
        private set
    var inbox by mutableStateOf<AppResult<List<RfqRequest>>>(AppResult.Loading)
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var submitted by mutableStateOf<String?>(null)
        private set
    private var reading: Job? = null

    fun load(section: AccountSection, index: Int = 0) {
        if (busy) return
        reading?.cancel()
        failed = false
        page = index.coerceAtLeast(0)
        follows = AppResult.Loading
        activity = AppResult.Loading
        shops = AppResult.Loading
        selected = null
        submitted = null
        reading = viewModelScope.launch {
            when (section) {
                AccountSection.Following -> trust.listFollows().let { if (isActive) follows = it }
                AccountSection.Reviews -> trust.getActivity(page, 20, kind = "REVIEW").let { if (isActive) activity = it }
                AccountSection.Quotes -> {
                    val result = workspace.listVendorShops()
                    if (!isActive) return@launch
                    shops = result
                    if (result is AppResult.Success) {
                        result.data.firstOrNull { !it.clusterId.isNullOrBlank() }?.let(::choose)
                    }
                }
            }
        }
    }

    fun choose(shop: VendorShopSummary) {
        val allowed = (shops as? AppResult.Success)?.data ?: return
        if (busy || shop !in allowed) return
        val cluster = shop.clusterId?.takeIf { it.isNotBlank() } ?: return
        reading?.cancel()
        submitted = null
        failed = false
        selected = shop
        inbox = AppResult.Loading
        reading = viewModelScope.launch {
            val result = rfqs.clusterInbox(cluster)
            if (isActive) inbox = result
        }
    }

    fun unfollow(item: ShopFollow) {
        val list = (follows as? AppResult.Success)?.data ?: return
        if (busy || item !in list) return
        busy = true
        failed = false
        viewModelScope.launch {
            val result = trust.unfollowShop(item.shopLocationId)
            if (result is AppResult.Success) follows = AppResult.Success(list - item) else failed = true
            busy = false
        }
    }

    fun submit(request: RfqRequest, amount: String, hours: String, note: String, shipping: String? = null) {
        val shop = selected ?: return
        val list = (inbox as? AppResult.Success)?.data ?: return
        val price = amount.positiveNumber() ?: return
        val shippingAmount = if (shipping.isNullOrBlank()) 0L
            else shipping.map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("").toLongOrNull()
                ?.takeIf { it in 0..9_999_999_999 } ?: return
        if (request.quantity !in 1..100_000 || price > (9_999_999_999 - shippingAmount) / request.quantity) return
        val validity = hours.positiveNumber()?.takeIf { it in 1L..72L } ?: return
        if (busy || request !in list || request.id == submitted || note.length > 1000) return
        if (!request.acceptsProposals()) {
            failed = true
            return
        }
        busy = true
        failed = false
        viewModelScope.launch {
            val description = note.trim().ifBlank { null }
            val subtotal = if (shipping == null) price else price * request.quantity
            val result = if (shipping == null) rfqs.submitQuote(request.id, shop.shopLocationId, price, description, validity.toInt())
                else rfqs.submitPricedQuote(request.id, shop.shopLocationId, price, shippingAmount, description, validity.toInt())
            if (result is AppResult.Success && result.data.rfqId == request.id &&
                result.data.shopLocationId == shop.shopLocationId && result.data.priceMinorUnits == subtotal &&
                result.data.shippingMinorUnits == shippingAmount
            ) submitted = request.id else failed = true
            busy = false
        }
    }
}
