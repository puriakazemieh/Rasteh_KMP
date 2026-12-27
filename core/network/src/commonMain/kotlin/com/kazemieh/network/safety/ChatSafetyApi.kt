package com.kazemieh.network.safety

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class ChatSafetyFindingDto(
    val ruleCode: String = "",
    val severity: String = "",
    val warningBannerFa: String = "",
)

@Serializable
data class ChatSafetyScanResultDto(
    val flagged: Boolean = false,
    val highestSeverity: String? = null,
    val findings: List<ChatSafetyFindingDto> = emptyList(),
    val primaryWarningBannerFa: String? = null,
)

@Serializable
data class ChatUserBlockDto(
    val id: Long = 0,
    val blockerUserId: Long = 0,
    val blockedUserId: Long = 0,
    val reason: String = "",
    val createdAt: String = "",
)

@Serializable
data class PhoneRevealDecisionDto(
    val allowed: Boolean = false,
    val maskedOrPhone: String? = null,
    val reasonFa: String? = null,
)

@Serializable
data class SafeDealIntentDto(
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

@Serializable
data class ScanChatMessageRequestDto(
    val conversationId: Long,
    val body: String,
)

@Serializable
data class BlockChatUserRequestDto(
    val blockedUserId: Long,
    val reason: String = "",
)

interface ChatSafetyApi {
    suspend fun scanMessage(conversationId: Long, body: String): AppResult<ChatSafetyScanResultDto>
    suspend fun blockUser(blockedUserId: Long, reason: String): AppResult<ChatUserBlockDto>
    suspend fun unblockUser(blockedUserId: Long): AppResult<Unit>
    suspend fun listBlockedUsers(): AppResult<List<ChatUserBlockDto>>
    suspend fun requestPhoneReveal(shopLocationId: Long, phone: String): AppResult<PhoneRevealDecisionDto>
    suspend fun listMySafeDeals(): AppResult<List<SafeDealIntentDto>>
}

class ChatSafetyApiImpl(
    private val client: HttpClient,
) : ChatSafetyApi {
    override suspend fun scanMessage(conversationId: Long, body: String): AppResult<ChatSafetyScanResultDto> =
        safeApiCall {
            client.post("/api/v1/chat/safety/scan") {
                contentType(ContentType.Application.Json)
                setBody(ScanChatMessageRequestDto(conversationId, body))
            }.body()
        }

    override suspend fun blockUser(blockedUserId: Long, reason: String): AppResult<ChatUserBlockDto> =
        safeApiCall {
            client.post("/api/v1/chat/blocks") {
                contentType(ContentType.Application.Json)
                setBody(BlockChatUserRequestDto(blockedUserId, reason))
            }.body()
        }

    override suspend fun unblockUser(blockedUserId: Long): AppResult<Unit> =
        safeApiCall {
            client.delete("/api/v1/chat/blocks/$blockedUserId")
            Unit
        }

    override suspend fun listBlockedUsers(): AppResult<List<ChatUserBlockDto>> =
        safeApiCall {
            client.get("/api/v1/chat/blocks").body()
        }

    override suspend fun requestPhoneReveal(shopLocationId: Long, phone: String): AppResult<PhoneRevealDecisionDto> =
        safeApiCall {
            client.post("/api/v1/shops/$shopLocationId/phone-reveal") {
                parameter("phone", phone)
            }.body()
        }

    override suspend fun listMySafeDeals(): AppResult<List<SafeDealIntentDto>> =
        safeApiCall {
            client.get("/api/v1/safe-deals/mine").body()
        }
}
