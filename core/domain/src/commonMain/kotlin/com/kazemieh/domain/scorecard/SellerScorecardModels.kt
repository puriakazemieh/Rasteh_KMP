package com.kazemieh.domain.scorecard

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class PublicTrustBadge(
    val badgeType: String = "",
    val verifiedAt: String = "",
    val expiresAt: String? = null,
)

@Serializable
data class PublicTrustCard(
    val shopLocationId: Long = 0,
    val tier: String = "STANDARD",
    val freshnessSlaRate: Double = 0.0,
    val responseMedianMinutes: Int = 60,
    val oosCancelRate: Double = 0.0,
    val verifiedVisits30d: Int = 0,
    val openComplaintsCount: Int = 0,
    val activeBadges: List<PublicTrustBadge> = emptyList(),
    val rankingReasons: List<String> = emptyList(),
    val computedAt: String = "",
)

@Serializable
data class GuaranteeClaim(
    val id: Long = 0,
    val userId: Long = 0,
    val shopLocationId: Long = 0,
    val referenceType: String = "RESERVATION",
    val referenceId: Long = 0,
    val reason: String = "",
    val status: String = "OPEN",
    val resolutionNote: String = "",
    val createdAt: String = "",
)

interface SellerScorecardRepository {
    suspend fun getPublicTrustCard(shopLocationId: Long): AppResult<PublicTrustCard>
    suspend fun openGuaranteeClaim(
        shopLocationId: Long,
        referenceType: String,
        referenceId: Long,
        reason: String,
    ): AppResult<GuaranteeClaim>
    suspend fun listMyClaims(): AppResult<List<GuaranteeClaim>>
}
