package com.kazemieh.data.safety

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.safety.ChatSafetyFinding
import com.kazemieh.domain.safety.ChatSafetyRepository
import com.kazemieh.domain.safety.ChatSafetyScanResult
import com.kazemieh.domain.safety.ChatUserBlock
import com.kazemieh.domain.safety.PhoneRevealDecision
import com.kazemieh.domain.safety.SafeDealIntent
import com.kazemieh.network.safety.ChatSafetyApi
import com.kazemieh.network.safety.ChatSafetyScanResultDto
import com.kazemieh.network.safety.ChatUserBlockDto
import com.kazemieh.network.safety.PhoneRevealDecisionDto
import com.kazemieh.network.safety.SafeDealIntentDto

class ChatSafetyRepositoryImpl(
    private val api: ChatSafetyApi,
) : ChatSafetyRepository {
    override suspend fun scanMessage(conversationId: Long, body: String): AppResult<ChatSafetyScanResult> =
        api.scanMessage(conversationId, body).map { it.toDomain() }

    override suspend fun blockUser(blockedUserId: Long, reason: String): AppResult<ChatUserBlock> =
        api.blockUser(blockedUserId, reason).map { it.toDomain() }

    override suspend fun unblockUser(blockedUserId: Long): AppResult<Unit> =
        api.unblockUser(blockedUserId)

    override suspend fun listBlockedUsers(): AppResult<List<ChatUserBlock>> =
        api.listBlockedUsers().map { list -> list.map { it.toDomain() } }

    override suspend fun requestPhoneReveal(shopLocationId: Long, phone: String): AppResult<PhoneRevealDecision> =
        api.requestPhoneReveal(shopLocationId, phone).map { it.toDomain() }

    override suspend fun listMySafeDeals(): AppResult<List<SafeDealIntent>> =
        api.listMySafeDeals().map { list -> list.map { it.toDomain() } }

    private fun ChatSafetyScanResultDto.toDomain() = ChatSafetyScanResult(
        flagged = flagged,
        highestSeverity = highestSeverity,
        findings = findings.map { ChatSafetyFinding(it.ruleCode, it.severity, it.warningBannerFa) },
        primaryWarningBannerFa = primaryWarningBannerFa,
    )

    private fun ChatUserBlockDto.toDomain() = ChatUserBlock(
        id = id,
        blockerUserId = blockerUserId,
        blockedUserId = blockedUserId,
        reason = reason,
        createdAt = createdAt,
    )

    private fun PhoneRevealDecisionDto.toDomain() = PhoneRevealDecision(
        allowed = allowed,
        maskedOrPhone = maskedOrPhone,
        reasonFa = reasonFa,
    )

    private fun SafeDealIntentDto.toDomain() = SafeDealIntent(
        id = id,
        buyerUserId = buyerUserId,
        sellerUserId = sellerUserId,
        shopLocationId = shopLocationId,
        offerId = offerId,
        amountMinorUnits = amountMinorUnits,
        currency = currency,
        status = status,
        partnerCode = partnerCode,
        partnerRef = partnerRef,
        idempotencyKey = idempotencyKey,
    )
}
