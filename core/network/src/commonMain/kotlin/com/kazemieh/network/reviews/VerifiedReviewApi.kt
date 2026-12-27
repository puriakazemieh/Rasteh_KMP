package com.kazemieh.network.reviews

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class ReviewSummaryDto(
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
data class VerifiedReviewDto(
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
data class ShopReviewsOverviewDto(
    val shopLocationId: Long = 0,
    val summary: ReviewSummaryDto = ReviewSummaryDto(),
    val reviews: List<VerifiedReviewDto> = emptyList(),
)

@Serializable
data class PublicQaAnswerDto(
    val id: Long = 0,
    val questionId: Long = 0,
    val isOfficialMerchant: Boolean = false,
    val answerText: String = "",
)

@Serializable
data class PublicQaQuestionDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val questionText: String = "",
)

@Serializable
data class PublicQaThreadDto(
    val question: PublicQaQuestionDto = PublicQaQuestionDto(),
    val answers: List<PublicQaAnswerDto> = emptyList(),
)

interface VerifiedReviewApi {
    suspend fun getShopReviews(shopLocationId: Long): AppResult<ShopReviewsOverviewDto>
    suspend fun listShopQa(shopLocationId: Long): AppResult<List<PublicQaThreadDto>>
}

class VerifiedReviewApiImpl(private val client: HttpClient) : VerifiedReviewApi {
    override suspend fun getShopReviews(shopLocationId: Long): AppResult<ShopReviewsOverviewDto> =
        safeApiCall { client.get("/api/v1/shops/$shopLocationId/verified-reviews").body() }

    override suspend fun listShopQa(shopLocationId: Long): AppResult<List<PublicQaThreadDto>> =
        safeApiCall { client.get("/api/v1/shops/$shopLocationId/qa").body() }
}
