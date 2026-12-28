package com.kazemieh.domain.chattools

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class MerchantQuickReply(val id: Long = 0, val shopLocationId: Long = 0, val shortcutKey: String = "", val titleFa: String = "", val bodyFa: String = "")
@Serializable
data class ChatOfferCard(val id: Long = 0, val conversationId: Long = 0, val shopLocationId: Long = 0, val titleFa: String = "", val quotedPriceMinorUnits: Long = 0, val quantity: Int = 1, val status: String = "SENT")

interface ChatToolsRepository {
    suspend fun listQuickReplies(shopLocationId: Long): AppResult<List<MerchantQuickReply>>
    suspend fun listConversationOfferCards(conversationId: Long): AppResult<List<ChatOfferCard>>
    suspend fun acceptOfferCard(cardId: Long): AppResult<ChatOfferCard>
}
