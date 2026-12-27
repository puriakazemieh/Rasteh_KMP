package com.kazemieh.network.scorecard

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class PublicTrustBadgeDto(
    val badgeType: String = "",
    val verifiedAt: String = "",
    val expiresAt: String? = null,
)

@Serializable
data class PublicTrustCardDto(
    val shopLocationId: Long = 0,
    val tier: String = "STANDARD",
    val freshnessSlaRate: Double = 0.0,
    val responseMedianMinutes: Int = 60,
    val oosCancelRate: Double = 0.0,
    val verifiedVisits30d: Int = 0,
    val openComplaintsCount: Int = 0,
    val activeBadges: List<PublicTrustBadgeDto> = emptyList(),
    val rankingReasons: List<String> = emptyList(),
    val computedAt: String = "",
)

@Serializable
data class GuaranteeClaimDto(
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

@Serializable
data class OpenGuaranteeClaimRequestDto(
    val shopLocationId: Long,
    val referenceType: String,
    val referenceId: Long,
    val reason: String,
)

interface SellerScorecardApi {
    suspend fun getPublicTrustCard(shopLocationId: Long): AppResult<PublicTrustCardDto>
    suspend fun openGuaranteeClaim(request: OpenGuaranteeClaimRequestDto): AppResult<GuaranteeClaimDto>
    suspend fun listMyClaims(): AppResult<List<GuaranteeClaimDto>>
}

class SellerScorecardApiImpl(
    private val client: HttpClient,
) : SellerScorecardApi {
    override suspend fun getPublicTrustCard(shopLocationId: Long): AppResult<PublicTrustCardDto> =
        safeApiCall {
            client.get("/api/v1/shops/$shopLocationId/trust-card").body()
        }

    override suspend fun openGuaranteeClaim(request: OpenGuaranteeClaimRequestDto): AppResult<GuaranteeClaimDto> =
        safeApiCall {
            client.post("/api/v1/guarantee-claims") {
                contentType(ContentType.Application.Json)
                setBody(request)
            }.body()
        }

    override suspend fun listMyClaims(): AppResult<List<GuaranteeClaimDto>> =
        safeApiCall {
            client.get("/api/v1/guarantee-claims/mine").body()
        }
}
