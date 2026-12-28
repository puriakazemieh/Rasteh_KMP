package com.kazemieh.data.chattools

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.chattools.*
import com.kazemieh.network.chattools.ChatToolsApi

class ChatToolsRepositoryImpl(private val api: ChatToolsApi) : ChatToolsRepository {
    override suspend fun listQuickReplies(shopLocationId: Long): AppResult<List<MerchantQuickReply>> =
        api.listQuickReplies(shopLocationId).map { list -> list.map { MerchantQuickReply(it.id, it.shopLocationId, it.shortcutKey, it.titleFa, it.bodyFa) } }
    override suspend fun listConversationOfferCards(conversationId: Long): AppResult<List<ChatOfferCard>> =
        api.listConversationOfferCards(conversationId).map { list -> list.map { ChatOfferCard(it.id, it.conversationId, it.shopLocationId, it.titleFa, it.quotedPriceMinorUnits, it.quantity, it.status) } }
    override suspend fun acceptOfferCard(cardId: Long): AppResult<ChatOfferCard> =
        api.acceptOfferCard(cardId).map { ChatOfferCard(it.id, it.conversationId, it.shopLocationId, it.titleFa, it.quotedPriceMinorUnits, it.quantity, it.status) }
}
