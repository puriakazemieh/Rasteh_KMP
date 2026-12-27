package com.kazemieh.domain.workspace

import com.kazemieh.common.AppResult

enum class WorkspaceType { VENDOR, AGENT, ADMIN }

enum class WorkspaceCapability {
    VENDOR_TODAY_READ,
    VENDOR_CATALOG_WRITE,
    VENDOR_RESERVATIONS_MANAGE,
    VENDOR_TEAM_MANAGE,
    VENDOR_INSIGHTS_READ,
    AGENT_CLUSTER_READ,
    AGENT_DRAFT_SYNC,
    AGENT_CLAIM_HANDOFF,
    ADMIN_EXCEPTIONS_READ,
    ADMIN_MODERATION_WRITE,
    ADMIN_AUDIT_READ,
}

data class WorkspaceContext(
    val workspace: WorkspaceType,
    val selectedShopId: String? = null,
    val clusterId: String? = null,
    val capabilities: Set<WorkspaceCapability> = emptySet(),
)

/** Centralized client route guard. Server remains the authoritative security boundary. */
object WorkspaceRouteGuard {
    fun canAccess(context: WorkspaceContext, required: WorkspaceCapability): Boolean {
        if (required !in context.capabilities) return false
        if (context.workspace == WorkspaceType.VENDOR && context.selectedShopId.isNullOrBlank()) {
            return false
        }
        return true
    }
}

data class VendorShopSummary(
    val shopLocationId: String,
    val name: String,
    val cityId: Long? = null,
    val clusterId: String? = null,
)

data class VendorTodayProjection(
    val shopLocationId: String,
    val activeOffersCount: Long,
    val staleOffersCount: Long,
    val pendingReservationsCount: Long,
    val capabilities: Set<WorkspaceCapability>,
)

data class AgentWorkspaceSummary(
    val syncedDraftsCount: Long,
    val conflictDraftsCount: Long,
    val pendingClaimDraftsCount: Long,
    val capabilities: Set<WorkspaceCapability>,
)

data class AdminExceptionQueue(
    val openReportsCount: Long,
    val pendingApplicationsCount: Long,
    val staleOffersCount: Long,
    val pendingMergesCount: Long,
    val capabilities: Set<WorkspaceCapability>,
)

interface WorkspaceRepository {
    suspend fun listVendorShops(): AppResult<List<VendorShopSummary>>
    suspend fun getVendorToday(shopLocationId: String): AppResult<VendorTodayProjection>
    suspend fun getAgentSummary(): AppResult<AgentWorkspaceSummary>
    suspend fun syncAgentDraft(clusterId: String?, clientIdempotencyKey: String, shopName: String, payloadJson: String = "{}"): AppResult<Unit>
    suspend fun getAdminExceptions(): AppResult<AdminExceptionQueue>
}
