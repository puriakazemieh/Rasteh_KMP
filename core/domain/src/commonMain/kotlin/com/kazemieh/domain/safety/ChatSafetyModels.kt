package com.kazemieh.domain.safety

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class ChatSafetyFinding(
    val ruleCode: String,
    val severity: String,
    val warningBannerFa: String,
)

@Serializable
data class ChatSafetyScanResult(
    val flagged: Boolean = false,
    val highestSeverity: String? = null,
    val findings: List<ChatSafetyFinding> = emptyList(),
    val primaryWarningBannerFa: String? = null,
)

@Serializable
data class ChatUserBlock(
    val id: Long = 0,
    val blockerUserId: Long = 0,
    val blockedUserId: Long = 0,
    val reason: String = "",
    val createdAt: String = "",
)

@Serializable
data class PhoneRevealDecision(
    val allowed: Boolean = false,
    val maskedOrPhone: String? = null,
    val reasonFa: String? = null,
)

@Serializable
data class SafeDealIntent(
    val id: Long = 0,
    val buyerUserId: Long = 0,
    val sellerUserId: Long = 0,
    val shopLocationId: Long = 0,
    val offerId: Long? = null,
    val amountMinorUnits: Long = 0,
    val currency: String = "IRR",
    val status: String = "OFFERED",
    val partnerCode: String = "UNCONFIGURED",
    val partnerRef: String? = null,
    val idempotencyKey: String = "",
)

interface ChatSafetyRepository {
    suspend fun scanMessage(conversationId: Long, body: String): AppResult<ChatSafetyScanResult>
    suspend fun blockUser(blockedUserId: Long, reason: String = ""): AppResult<ChatUserBlock>
    suspend fun unblockUser(blockedUserId: Long): AppResult<Unit>
    suspend fun listBlockedUsers(): AppResult<List<ChatUserBlock>>
    suspend fun requestPhoneReveal(shopLocationId: Long, phone: String = ""): AppResult<PhoneRevealDecision>
    suspend fun listMySafeDeals(): AppResult<List<SafeDealIntent>>
}
