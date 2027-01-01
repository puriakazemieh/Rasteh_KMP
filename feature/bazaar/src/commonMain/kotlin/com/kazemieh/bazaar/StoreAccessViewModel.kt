package com.kazemieh.bazaar

import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kazemieh.common.AppResult
import com.kazemieh.domain.authorization.*
import com.kazemieh.domain.marketplace.MarketplaceRepository
import com.kazemieh.domain.marketplace.Shop
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

class StoreAccessViewModel(
    private val management: StoreManagementRepository,
    private val marketplace: MarketplaceRepository,
    private val sellerApplications: SellerApplicationRepository? = null,
) : ViewModel() {
    var shops by mutableStateOf<AppResult<List<Shop>>>(AppResult.Loading)
        private set
    var access by mutableStateOf<AppResult<CapabilitySnapshot>>(AppResult.Loading)
        private set
    var members by mutableStateOf<AppResult<List<StoreMember>>>(AppResult.Loading)
        private set
    var platformManagers by mutableStateOf<AppResult<List<PlatformManager>>>(AppResult.Loading)
        private set
    var applications by mutableStateOf<AppResult<List<StoreApplication>>>(AppResult.Loading)
        private set
    var selected by mutableStateOf<Shop?>(null)
        private set
    var busy by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var revision by mutableIntStateOf(0)
        private set
    private var request: Job? = null
    private var admin = false

    fun start(asAdmin: Boolean) {
        if (busy) return
        admin = asAdmin
        request?.cancel()
        shops = AppResult.Loading
        reset(null)
        request = viewModelScope.launch {
            if (asAdmin) {
                val snapshot = management.access()
                if (!isActive) return@launch
                access = snapshot
                if (allowed(Capability.PLATFORM_ROLE_READ)) launch {
                    val result = management.platformManagers()
                    if (isActive) platformManagers = result
                }
                if (allowed(Capability.SHOP_APPLICATION_REVIEW)) {
                    val queue = management.queue()
                    val claims = sellerApplications?.reviewClaims()
                    if (isActive) applications = when {
                        queue is AppResult.Success && claims is AppResult.Success ->
                            AppResult.Success((queue.data + claims.data).distinctBy { it.id })
                        else -> queue
                    }
                }
                if (!isActive || !allowed(Capability.SHOP_MEMBERSHIP_MANAGE)) return@launch
            }
            val list = if (asAdmin) marketplace.getAdminShops("APPROVED") else marketplace.getMyShops()
            if (isActive) shops = list
        }
    }

    private fun reset(shop: Shop?) {
        selected = shop
        failed = false
        access = AppResult.Loading
        applications = AppResult.Loading
        platformManagers = AppResult.Loading
        members = AppResult.Loading
    }

    fun select(shop: Shop) {
        if (busy || (shops as? AppResult.Success)?.data?.none { it.id == shop.id } != false) return
        request?.cancel()
        reset(shop)
        request = viewModelScope.launch {
            val snapshot = management.access(shop.id)
            if (!isActive) return@launch
            access = snapshot
            if (allowed(Capability.SHOP_MEMBERSHIP_MANAGE)) {
                val result = management.members(shop.id)
                if (isActive) members = result
            }
        }
    }

    fun allowed(capability: Capability): Boolean {
        val scope = (access as? AppResult.Success)?.data ?: return false
        return scope.shopId == selected?.id && scope.allows(capability)
    }

    fun invite(userId: Long, role: InviteRole) {
        val shop = selected ?: return
        if (userId <= 0 || !allowed(Capability.SHOP_MEMBERSHIP_MANAGE)) return
        val current = (members as? AppResult.Success)?.data ?: return
        if (current.any { it.userId == userId && it.role == role.name && it.status != "REVOKED" }) {
            failed = true
            return
        }
        change {
            val result = management.invite(shop.id, userId, role)
            if (result is AppResult.Success) members = AppResult.Success(current + result.data)
            result
        }
    }

    fun revoke(member: StoreMember) {
        val current = (members as? AppResult.Success)?.data ?: return
        if (member !in current || member.shopId != selected?.id || member.role == "OWNER" ||
            member.status !in listOf("INVITED", "ACTIVE") || !allowed(Capability.SHOP_MEMBERSHIP_MANAGE)) return
        change {
            val result = management.revoke(member)
            if (result is AppResult.Success) members = AppResult.Success(current.map {
                if (it.id == member.id) it.copy(status = "REVOKED") else it
            })
            result
        }
    }

    fun review(record: StoreApplication, decision: ApplicationDecision, reason: String) {
        if (!admin || selected != null || !allowed(Capability.SHOP_APPLICATION_REVIEW)) return
        val queue = (applications as? AppResult.Success)?.data ?: return
        if (record !in queue || record.status != "SUBMITTED") return
        if (decision != ApplicationDecision.APPROVED && reason.isBlank()) return
        change {
            val result = management.review(record.id, decision, reason.trim().ifBlank { null })
            if (result is AppResult.Success) applications = AppResult.Success(queue - record)
            result
        }
    }

    suspend fun detail(record: StoreApplication) = sellerApplications?.detail(record.id)
    suspend fun readDocument(record: StoreApplication, document: String) = sellerApplications?.document(record.id, document)

    fun approveClaim(record: StoreApplication) {
        if (!admin || selected != null || !allowed(Capability.SHOP_APPLICATION_REVIEW)) return
        val queue = (applications as? AppResult.Success)?.data ?: return
        if (record !in queue || record.status != "CLAIM_PENDING") return
        change {
            val result = sellerApplications?.approve(record.id) ?: AppResult.Error("CLAIM_UNAVAILABLE")
            if (result is AppResult.Success) applications = AppResult.Success(queue - record)
            result
        }
    }

    private fun change(action: suspend () -> AppResult<*>) {
        if (busy) return
        busy = true
        failed = false
        viewModelScope.launch {
            try {
                failed = action() !is AppResult.Success
                if (!failed) revision++
            } finally {
                busy = false
            }
        }
    }
}
