package com.kazemieh.data.marketplace.repository

import com.kazemieh.common.AppResult
import com.kazemieh.domain.authorization.*
import com.kazemieh.network.authorization.*
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.onboarding.*

class StoreManagementRepositoryImpl(
    private val api: OnboardingApi,
    private val accessApi: StoreAccessApi,
) : StoreManagementRepository {
    override suspend fun submit(draft: StoreDraft, key: String, consent: Boolean): AppResult<StoreApplication> = safeApiCall {
        require(consent && key.isNotBlank() && draft.name.isNotBlank() && draft.address.isNotBlank())
        // Reopening the same key returns the last confirmed server state after a lost response.
        var record = api.createDraft(ShopApplicationRequest(key, draft.name, draft.phone, draft.address))
        val id = record.id
        check(id.isNotBlank())
        if (record.status == "DRAFT") record = api.consent(id).also { check(it.id == id) }
        if (record.status == "CONSENTED") record = api.submit(id).also { check(it.id == id) }
        record.domain()
    }

    override suspend fun appeal(id: String, explanation: String): AppResult<StoreApplication> = safeApiCall {
        require(explanation.isNotBlank())
        api.appeal(id, explanation.trim()).also { check(it.id == id) }.domain()
    }

    override suspend fun access(shopId: Long?): AppResult<CapabilitySnapshot> = safeApiCall {
        val known = apiCapabilities(shopId)
        CapabilitySnapshot(shopId, known)
    }

    override suspend fun platformManagers(): AppResult<List<PlatformManager>> = safeApiCall {
        accessApi.platformManagers().map { PlatformManager(it.id, it.userId, it.displayName, it.role, it.grantedAt) }
    }

    private suspend fun apiCapabilities(shopId: Long?) = accessApi.access(shopId).capabilities
        .mapNotNull { name -> Capability.entries.find { it.name == name } }.toSet()

    override suspend fun members(shopId: Long): AppResult<List<StoreMember>> = safeApiCall {
        accessApi.members(shopId).map { check(it.shopId == shopId); it.domain() }
    }

    override suspend fun invite(shopId: Long, userId: Long, role: InviteRole): AppResult<StoreMember> = safeApiCall {
        require(userId > 0 && shopId > 0)
        accessApi.invite(shopId, InviteDto(userId, role.name)).also {
            check(it.shopId == shopId && it.userId == userId && it.role == role.name)
        }.domain()
    }

    override suspend fun revoke(member: StoreMember): AppResult<Unit> = safeApiCall {
        require(member.role != "OWNER" && member.status in listOf("ACTIVE", "INVITED"))
        accessApi.revoke(member.shopId, member.id)
    }

    override suspend fun queue(): AppResult<List<StoreApplication>> = safeApiCall {
        api.queue().filter { it.status == "SUBMITTED" }.map { it.domain() }
    }

    override suspend fun review(id: String, decision: ApplicationDecision, reason: String?): AppResult<StoreApplication> = safeApiCall {
        require(decision == ApplicationDecision.APPROVED || !reason.isNullOrBlank())
        api.review(id, ReviewDecision(decision.name, reason)).also {
            check(it.id == id && it.status == if (decision == ApplicationDecision.APPROVED) "CLAIM_PENDING" else decision.name)
        }.domain()
    }

    private fun MemberDto.domain() = StoreMember(id, shopId, userId, role, status)
    private fun ShopApplicationResponse.domain() = StoreApplication(id, status, name, address, reviewReason, appealText)
}
