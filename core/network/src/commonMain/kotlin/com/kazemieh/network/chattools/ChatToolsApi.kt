package com.kazemieh.network.chattools

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeHttpCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import kotlinx.serialization.Serializable

@Serializable
data class MerchantQuickReplyDto(val id: Long = 0, val shopLocationId: Long = 0, val shortcutKey: String = "", val titleFa: String = "", val bodyFa: String = "")
@Serializable
data class ChatOfferCardDto(val id: Long = 0, val conversationId: Long = 0, val shopLocationId: Long = 0, val titleFa: String = "", val quotedPriceMinorUnits: Long = 0, val quantity: Int = 1, val status: String = "SENT")

interface ChatToolsApi {
    suspend fun listQuickReplies(shopLocationId: Long): AppResult<List<MerchantQuickReplyDto>>
    suspend fun listConversationOfferCards(conversationId: Long): AppResult<List<ChatOfferCardDto>>
    suspend fun acceptOfferCard(cardId: Long): AppResult<ChatOfferCardDto>
}

class ChatToolsApiImpl(private val client: HttpClient) : ChatToolsApi {
    override suspend fun listQuickReplies(shopLocationId: Long): AppResult<List<MerchantQuickReplyDto>> =
        safeHttpCall { client.get("/api/v1/chat-tools/shops/$shopLocationId/quick-replies") }
    override suspend fun listConversationOfferCards(conversationId: Long): AppResult<List<ChatOfferCardDto>> =
        safeHttpCall { client.get("/api/v1/chat-tools/conversations/$conversationId/offer-cards") }
    override suspend fun acceptOfferCard(cardId: Long): AppResult<ChatOfferCardDto> =
        safeHttpCall { client.post("/api/v1/chat-tools/offer-cards/$cardId/accept") }
}
