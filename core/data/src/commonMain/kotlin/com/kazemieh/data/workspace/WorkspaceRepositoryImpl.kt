package com.kazemieh.data.workspace

import com.kazemieh.common.AppResult
import com.kazemieh.domain.workspace.AdminExceptionQueue
import com.kazemieh.domain.workspace.AgentWorkspaceSummary
import com.kazemieh.domain.workspace.VendorShopSummary
import com.kazemieh.domain.workspace.VendorTodayProjection
import com.kazemieh.domain.workspace.WorkspaceCapability
import com.kazemieh.domain.workspace.WorkspaceRepository
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.workspace.SyncAgentDraftDto
import com.kazemieh.network.workspace.WorkspaceApi

class WorkspaceRepositoryImpl(private val api: WorkspaceApi) : WorkspaceRepository {
    override suspend fun listVendorShops(): AppResult<List<VendorShopSummary>> = safeApiCall {
        api.listVendorShops().map { VendorShopSummary(it.shopLocationId, it.name, it.cityId, it.clusterId) }
    }

    override suspend fun getVendorToday(shopLocationId: String): AppResult<VendorTodayProjection> = safeApiCall {
        val dto = api.getVendorToday(shopLocationId)
        VendorTodayProjection(
            shopLocationId = dto.shopLocationId,
            activeOffersCount = dto.activeOffersCount,
            staleOffersCount = dto.staleOffersCount,
            pendingReservationsCount = dto.pendingReservationsCount,
            capabilities = dto.capabilities.mapNotNull { runCatching { WorkspaceCapability.valueOf(it) }.getOrNull() }.toSet(),
        )
    }

    override suspend fun getAgentSummary(): AppResult<AgentWorkspaceSummary> = safeApiCall {
        val dto = api.getAgentSummary()
        AgentWorkspaceSummary(
            syncedDraftsCount = dto.syncedDraftsCount,
            conflictDraftsCount = dto.conflictDraftsCount,
            pendingClaimDraftsCount = dto.pendingClaimDraftsCount,
            capabilities = dto.capabilities.mapNotNull { runCatching { WorkspaceCapability.valueOf(it) }.getOrNull() }.toSet(),
        )
    }

    override suspend fun syncAgentDraft(clusterId: String?, clientIdempotencyKey: String, shopName: String, payloadJson: String): AppResult<Unit> = safeApiCall {
        api.syncAgentDraft(SyncAgentDraftDto(clusterId, clientIdempotencyKey, shopName, payloadJson))
    }

    override suspend fun getAdminExceptions(): AppResult<AdminExceptionQueue> = safeApiCall {
        val dto = api.getAdminExceptions()
        AdminExceptionQueue(
            openReportsCount = dto.openReportsCount,
            pendingApplicationsCount = dto.pendingApplicationsCount,
            staleOffersCount = dto.staleOffersCount,
            pendingMergesCount = dto.pendingMergesCount,
            capabilities = dto.capabilities.mapNotNull { runCatching { WorkspaceCapability.valueOf(it) }.getOrNull() }.toSet(),
        )
    }
}
