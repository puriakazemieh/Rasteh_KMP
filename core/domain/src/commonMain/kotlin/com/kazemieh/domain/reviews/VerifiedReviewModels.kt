package com.kazemieh.domain.reviews

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class ReviewSummary(
    val totalCount: Int = 0,
    val verifiedCount: Int = 0,
    val unverifiedCount: Int = 0,
    val verifiedSharePercent: Int = 0,
    val weightedAverageScore: Double = 0.0,
    val averagePriceHonesty: Double = 0.0,
    val averageStockAccuracy: Double = 0.0,
    val averageService: Double = 0.0,
)

@Serializable
data class VerifiedReview(
    val id: Long = 0,
    val userId: Long = 0,
    val shopLocationId: Long = 0,
    val verificationType: String = "UNVERIFIED",
    val priceHonestyScore: Int = 5,
    val stockAccuracyScore: Int = 5,
    val serviceScore: Int = 5,
    val comment: String = "",
    val merchantReply: String? = null,
)

@Serializable
data class ShopReviewsOverview(
    val shopLocationId: Long = 0,
    val summary: ReviewSummary = ReviewSummary(),
    val reviews: List<VerifiedReview> = emptyList(),
)

@Serializable
data class PublicQaAnswer(
    val id: Long = 0,
    val questionId: Long = 0,
    val isOfficialMerchant: Boolean = false,
    val answerText: String = "",
)

@Serializable
data class PublicQaQuestion(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val questionText: String = "",
)

@Serializable
data class PublicQaThread(
    val question: PublicQaQuestion = PublicQaQuestion(),
    val answers: List<PublicQaAnswer> = emptyList(),
)

interface VerifiedReviewRepository {
    suspend fun getShopReviews(shopLocationId: Long): AppResult<ShopReviewsOverview>
    suspend fun listShopQa(shopLocationId: Long): AppResult<List<PublicQaThread>>
}
