package com.kazemieh.network.storefront

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class ShopPortfolioDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val title: String = "",
    val description: String = "",
    val mediaIntentId: Long? = null,
    val createdAt: String = "",
)

@Serializable
data class ShopCollectionDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val title: String = "",
    val offerIdsJson: String = "[]",
)

@Serializable
data class PublicStorefrontDto(
    val shopLocationId: Long = 0,
    val tagline: String = "",
    val storyMarkdown: String = "",
    val qrPublicPath: String = "",
    val portfolios: List<ShopPortfolioDto> = emptyList(),
    val collections: List<ShopCollectionDto> = emptyList(),
)

@Serializable
data class FeedSyncRunDto(
    val id: Long = 0,
    val connectionId: Long = 0,
    val shopLocationId: Long = 0,
    val status: String = "",
    val processedCount: Int = 0,
    val succeededCount: Int = 0,
    val failedCount: Int = 0,
    val rowErrorsJson: String = "[]",
)

interface StorefrontFeedApi {
    suspend fun getPublicStorefront(shopLocationId: Long): AppResult<PublicStorefrontDto>
    suspend fun listSyncRuns(shopLocationId: Long): AppResult<List<FeedSyncRunDto>>
}

class StorefrontFeedApiImpl(
    private val client: HttpClient,
) : StorefrontFeedApi {
    override suspend fun getPublicStorefront(shopLocationId: Long): AppResult<PublicStorefrontDto> =
        safeApiCall {
            client.get("/api/v1/shops/$shopLocationId/storefront").body()
        }

    override suspend fun listSyncRuns(shopLocationId: Long): AppResult<List<FeedSyncRunDto>> =
        safeApiCall {
            client.get("/api/v1/shops/$shopLocationId/feed-runs").body()
        }
}
