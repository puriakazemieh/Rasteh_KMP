package com.kazemieh.data.storefront

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.storefront.FeedSyncRunSummary
import com.kazemieh.domain.storefront.PublicStorefront
import com.kazemieh.domain.storefront.ShopCollectionItem
import com.kazemieh.domain.storefront.ShopPortfolioItem
import com.kazemieh.domain.storefront.StorefrontFeedRepository
import com.kazemieh.network.storefront.StorefrontFeedApi

class StorefrontFeedRepositoryImpl(
    private val api: StorefrontFeedApi,
) : StorefrontFeedRepository {
    override suspend fun getPublicStorefront(shopLocationId: Long): AppResult<PublicStorefront> =
        api.getPublicStorefront(shopLocationId).map { dto ->
            PublicStorefront(
                shopLocationId = dto.shopLocationId,
                tagline = dto.tagline,
                storyMarkdown = dto.storyMarkdown,
                qrPublicPath = dto.qrPublicPath,
                portfolios = dto.portfolios.map {
                    ShopPortfolioItem(it.id, it.shopLocationId, it.title, it.description, it.mediaIntentId, it.createdAt)
                },
                collections = dto.collections.map {
                    ShopCollectionItem(it.id, it.shopLocationId, it.title, it.offerIdsJson)
                },
            )
        }

    override suspend fun listSyncRuns(shopLocationId: Long): AppResult<List<FeedSyncRunSummary>> =
        api.listSyncRuns(shopLocationId).map { list ->
            list.map {
                FeedSyncRunSummary(
                    id = it.id,
                    connectionId = it.connectionId,
                    shopLocationId = it.shopLocationId,
                    status = it.status,
                    processedCount = it.processedCount,
                    succeededCount = it.succeededCount,
                    failedCount = it.failedCount,
                    rowErrorsJson = it.rowErrorsJson,
                )
            }
        }
}
