package com.kazemieh.network.workspace

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable data class VendorShopSummaryDto(val shopLocationId: String, val name: String, val cityId: Long? = null, val clusterId: String? = null)
@Serializable data class VendorTodayProjectionDto(val shopLocationId: String, val activeOffersCount: Long = 0, val staleOffersCount: Long = 0, val pendingReservationsCount: Long = 0, val capabilities: List<String> = emptyList())
@Serializable data class AgentWorkspaceSummaryDto(val syncedDraftsCount: Long = 0, val conflictDraftsCount: Long = 0, val pendingClaimDraftsCount: Long = 0, val capabilities: List<String> = emptyList())
@Serializable data class AdminExceptionQueueDto(val openReportsCount: Long = 0, val pendingApplicationsCount: Long = 0, val staleOffersCount: Long = 0, val pendingMergesCount: Long = 0, val capabilities: List<String> = emptyList())
@Serializable data class SyncAgentDraftDto(val clusterId: String? = null, val clientIdempotencyKey: String, val shopName: String, val payloadJson: String = "{}")

interface WorkspaceApi {
    suspend fun listVendorShops(): List<VendorShopSummaryDto>
    suspend fun getVendorToday(shopLocationId: String): VendorTodayProjectionDto
    suspend fun getAgentSummary(): AgentWorkspaceSummaryDto
    suspend fun syncAgentDraft(body: SyncAgentDraftDto)
    suspend fun getAdminExceptions(): AdminExceptionQueueDto
}

class WorkspaceApiImpl(private val client: HttpClient) : WorkspaceApi {
    override suspend fun listVendorShops(): List<VendorShopSummaryDto> = safeApiCallRaw { client.get("api/v1/workspaces/vendor/shops") }
    override suspend fun getVendorToday(shopLocationId: String): VendorTodayProjectionDto = safeApiCallRaw { client.get("api/v1/workspaces/vendor/$shopLocationId/today") }
    override suspend fun getAgentSummary(): AgentWorkspaceSummaryDto = safeApiCallRaw { client.get("api/v1/workspaces/agent/summary") }
    override suspend fun syncAgentDraft(body: SyncAgentDraftDto) {
        safeApiCallRaw<Unit> { client.post("api/v1/workspaces/agent/drafts/sync") { contentType(ContentType.Application.Json); setBody(body) } }
    }
    override suspend fun getAdminExceptions(): AdminExceptionQueueDto = safeApiCallRaw { client.get("api/admin/v1/workspaces/exceptions") }
}
