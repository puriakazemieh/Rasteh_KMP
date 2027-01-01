package com.kazemieh.data.interaction.source

import com.kazemieh.common.AppResult
import com.kazemieh.domain.interaction.Bookmark
import com.kazemieh.domain.interaction.Conversation
import com.kazemieh.domain.interaction.Message
import com.kazemieh.domain.interaction.Offer

interface InteractionDataSource {
    suspend fun startConversation(shopId: Long): AppResult<Conversation>
    suspend fun getConversations(): AppResult<List<Conversation>>
    suspend fun getShopConversations(shopId: Long, page: Int): AppResult<com.kazemieh.domain.interaction.ShopInbox>
    suspend fun getMessages(conversationId: Long): AppResult<List<Message>>
    suspend fun sendMessage(conversationId: Long, body: String): AppResult<Message>
    suspend fun startProductConversation(shopId: Long, productId: Long): AppResult<Conversation>
    suspend fun getConversation(id: Long): AppResult<Conversation>
    suspend fun getLatestMessages(id: Long, page: Int): AppResult<List<Message>>
    suspend fun getPhoto(id: Long, messageId: Long): AppResult<String>
    suspend fun sendPhoto(id: Long, body: String, photo: String, requestId: String): AppResult<Message>

    suspend fun createOffer(shopId: Long, productId: Long?, amount: Double, message: String?): AppResult<Offer>
    suspend fun getMyOffers(): AppResult<List<Offer>>
    suspend fun getShopOffers(shopId: Long): AppResult<List<Offer>>
    suspend fun acceptOffer(id: Long): AppResult<Offer>
    suspend fun rejectOffer(id: Long): AppResult<Offer>
    suspend fun getBookmarks(): AppResult<List<Bookmark>>
    suspend fun addBookmark(shopId: Long?, productId: Long?): AppResult<Bookmark>
    suspend fun removeBookmark(id: Long): AppResult<Unit>
}
