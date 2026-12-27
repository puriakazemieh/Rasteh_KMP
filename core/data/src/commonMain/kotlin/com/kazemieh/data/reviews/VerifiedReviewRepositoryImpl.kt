package com.kazemieh.data.reviews

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.reviews.*
import com.kazemieh.network.reviews.VerifiedReviewApi

class VerifiedReviewRepositoryImpl(private val api: VerifiedReviewApi) : VerifiedReviewRepository {
    override suspend fun getShopReviews(shopLocationId: Long): AppResult<ShopReviewsOverview> =
        api.getShopReviews(shopLocationId).map { dto ->
            ShopReviewsOverview(
                shopLocationId = dto.shopLocationId,
                summary = ReviewSummary(
                    dto.summary.totalCount, dto.summary.verifiedCount, dto.summary.unverifiedCount,
                    dto.summary.verifiedSharePercent, dto.summary.weightedAverageScore,
                    dto.summary.averagePriceHonesty, dto.summary.averageStockAccuracy, dto.summary.averageService,
                ),
                reviews = dto.reviews.map {
                    VerifiedReview(it.id, it.userId, it.shopLocationId, it.verificationType, it.priceHonestyScore, it.stockAccuracyScore, it.serviceScore, it.comment, it.merchantReply)
                },
            )
        }

    override suspend fun listShopQa(shopLocationId: Long): AppResult<List<PublicQaThread>> =
        api.listShopQa(shopLocationId).map { list ->
            list.map {
                PublicQaThread(
                    question = PublicQaQuestion(it.question.id, it.question.shopLocationId, it.question.questionText),
                    answers = it.answers.map { a -> PublicQaAnswer(a.id, a.questionId, a.isOfficialMerchant, a.answerText) },
                )
            }
        }
}
