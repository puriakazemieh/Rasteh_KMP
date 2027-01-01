package com.kazemieh.data.interaction.repository

import com.kazemieh.common.AppResult
import com.kazemieh.data.interaction.source.InteractionDataSource
import com.kazemieh.domain.interaction.Bookmark
import com.kazemieh.domain.interaction.Conversation
import com.kazemieh.domain.interaction.InteractionRepository
import com.kazemieh.domain.interaction.Message
import com.kazemieh.domain.interaction.Offer

class InteractionRepositoryImpl(
    private val dataSource: InteractionDataSource
) : InteractionRepository {
    override suspend fun startConversation(shopId: Long): AppResult<Conversation> = dataSource.startConversation(shopId)
    override suspend fun getShopConversations(shopId: Long, page: Int) = dataSource.getShopConversations(shopId, page)

    override suspend fun getConversations(): AppResult<List<Conversation>> = dataSource.getConversations()
    override suspend fun getMessages(conversationId: Long): AppResult<List<Message>> = dataSource.getMessages(conversationId)
    override suspend fun sendMessage(conversationId: Long, body: String): AppResult<Message> = dataSource.sendMessage(conversationId, body)
    override suspend fun startProductConversation(shopId: Long, productId: Long): AppResult<Conversation> =
        dataSource.startProductConversation(shopId, productId)

    override suspend fun getConversation(id: Long): AppResult<Conversation> =
        dataSource.getConversation(id)

    override suspend fun getLatestMessages(id: Long, page: Int): AppResult<List<Message>> =
        dataSource.getLatestMessages(id, page)

    override suspend fun getPhoto(id: Long, messageId: Long): AppResult<String> =
        dataSource.getPhoto(id, messageId)

    override suspend fun sendPhoto(id: Long, body: String, photo: String, requestId: String): AppResult<Message> =
        dataSource.sendPhoto(id, body, photo, requestId)

    override suspend fun createOffer(shopId: Long, productId: Long?, amount: Double, message: String?): AppResult<Offer> =
        dataSource.createOffer(shopId, productId, amount, message)
    override suspend fun getMyOffers(): AppResult<List<Offer>> = dataSource.getMyOffers()
    override suspend fun getShopOffers(shopId: Long): AppResult<List<Offer>> = dataSource.getShopOffers(shopId)
    override suspend fun acceptOffer(id: Long): AppResult<Offer> = dataSource.acceptOffer(id)
    override suspend fun rejectOffer(id: Long): AppResult<Offer> = dataSource.rejectOffer(id)
    private val changes = kotlinx.coroutines.flow.MutableSharedFlow<Unit>(
        extraBufferCapacity = 1,
        onBufferOverflow = kotlinx.coroutines.channels.BufferOverflow.DROP_OLDEST,
    )
    override val bookmarkChanges: kotlinx.coroutines.flow.Flow<Unit> = changes

    override suspend fun getBookmarks(): AppResult<List<Bookmark>> = dataSource.getBookmarks()
    override suspend fun addBookmark(shopId: Long?, productId: Long?): AppResult<Bookmark> =
        dataSource.addBookmark(shopId, productId).also { if (it is AppResult.Success) changes.tryEmit(Unit) }
    override suspend fun removeBookmark(id: Long): AppResult<Unit> =
        dataSource.removeBookmark(id).also { if (it is AppResult.Success) changes.tryEmit(Unit) }
}
