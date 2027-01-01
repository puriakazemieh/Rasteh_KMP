package com.kazemieh.domain.authorization

import com.kazemieh.common.AppResult

data class StoreApplication(
    val id: String, val status: String, val name: String, val address: String?,
    val reason: String?, val appeal: String?,
)

data class StoreDraft(val name: String, val phone: String?, val address: String)
data class StoreMember(val id: String, val shopId: Long, val userId: Long, val role: String, val status: String)
data class PlatformManager(val id: String, val userId: Long, val displayName: String, val role: String, val grantedAt: String)
enum class InviteRole { SUPPORT, ORDER_OPERATOR, CATALOG_EDITOR, MANAGER }
enum class ApplicationDecision { NEEDS_CHANGES, REJECTED, APPROVED }

interface StoreManagementRepository {
    suspend fun submit(draft: StoreDraft, key: String, consent: Boolean): AppResult<StoreApplication>
    suspend fun appeal(id: String, explanation: String): AppResult<StoreApplication>
    suspend fun access(shopId: Long? = null): AppResult<CapabilitySnapshot>
    suspend fun platformManagers(): AppResult<List<PlatformManager>>
    suspend fun members(shopId: Long): AppResult<List<StoreMember>>
    suspend fun invite(shopId: Long, userId: Long, role: InviteRole): AppResult<StoreMember>
    suspend fun revoke(member: StoreMember): AppResult<Unit>
    suspend fun queue(): AppResult<List<StoreApplication>>
    suspend fun review(id: String, decision: ApplicationDecision, reason: String?): AppResult<StoreApplication>
}
