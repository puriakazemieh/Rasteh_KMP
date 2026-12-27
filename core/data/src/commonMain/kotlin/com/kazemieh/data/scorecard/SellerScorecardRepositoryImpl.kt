package com.kazemieh.data.scorecard

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.scorecard.GuaranteeClaim
import com.kazemieh.domain.scorecard.PublicTrustBadge
import com.kazemieh.domain.scorecard.PublicTrustCard
import com.kazemieh.domain.scorecard.SellerScorecardRepository
import com.kazemieh.network.scorecard.GuaranteeClaimDto
import com.kazemieh.network.scorecard.OpenGuaranteeClaimRequestDto
import com.kazemieh.network.scorecard.SellerScorecardApi

class SellerScorecardRepositoryImpl(
    private val api: SellerScorecardApi,
) : SellerScorecardRepository {
    override suspend fun getPublicTrustCard(shopLocationId: Long): AppResult<PublicTrustCard> =
        api.getPublicTrustCard(shopLocationId).map { dto ->
            PublicTrustCard(
                shopLocationId = dto.shopLocationId,
                tier = dto.tier,
                freshnessSlaRate = dto.freshnessSlaRate,
                responseMedianMinutes = dto.responseMedianMinutes,
                oosCancelRate = dto.oosCancelRate,
                verifiedVisits30d = dto.verifiedVisits30d,
                openComplaintsCount = dto.openComplaintsCount,
                activeBadges = dto.activeBadges.map { PublicTrustBadge(it.badgeType, it.verifiedAt, it.expiresAt) },
                rankingReasons = dto.rankingReasons,
                computedAt = dto.computedAt,
            )
        }

    override suspend fun openGuaranteeClaim(
        shopLocationId: Long,
        referenceType: String,
        referenceId: Long,
        reason: String,
    ): AppResult<GuaranteeClaim> =
        api.openGuaranteeClaim(
            OpenGuaranteeClaimRequestDto(shopLocationId, referenceType, referenceId, reason),
        ).map { it.toDomain() }

    override suspend fun listMyClaims(): AppResult<List<GuaranteeClaim>> =
        api.listMyClaims().map { list -> list.map { it.toDomain() } }

    private fun GuaranteeClaimDto.toDomain() = GuaranteeClaim(
        id = id,
        userId = userId,
        shopLocationId = shopLocationId,
        referenceType = referenceType,
        referenceId = referenceId,
        reason = reason,
        status = status,
        resolutionNote = resolutionNote,
        createdAt = createdAt,
    )
}
