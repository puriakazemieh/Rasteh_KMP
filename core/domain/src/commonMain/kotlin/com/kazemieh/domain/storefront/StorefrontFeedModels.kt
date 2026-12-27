package com.kazemieh.domain.storefront

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class ShopPortfolioItem(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val title: String = "",
    val description: String = "",
    val mediaIntentId: Long? = null,
    val createdAt: String = "",
)

@Serializable
data class ShopCollectionItem(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val title: String = "",
    val offerIdsJson: String = "[]",
)

@Serializable
data class PublicStorefront(
    val shopLocationId: Long = 0,
    val tagline: String = "",
    val storyMarkdown: String = "",
    val qrPublicPath: String = "",
    val portfolios: List<ShopPortfolioItem> = emptyList(),
    val collections: List<ShopCollectionItem> = emptyList(),
)

@Serializable
data class FeedSyncRunSummary(
    val id: Long = 0,
    val connectionId: Long = 0,
    val shopLocationId: Long = 0,
    val status: String = "",
    val processedCount: Int = 0,
    val succeededCount: Int = 0,
    val failedCount: Int = 0,
    val rowErrorsJson: String = "[]",
)

interface StorefrontFeedRepository {
    suspend fun getPublicStorefront(shopLocationId: Long): AppResult<PublicStorefront>
    suspend fun listSyncRuns(shopLocationId: Long): AppResult<List<FeedSyncRunSummary>>
}
