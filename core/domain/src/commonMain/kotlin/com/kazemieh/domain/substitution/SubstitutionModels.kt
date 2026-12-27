package com.kazemieh.domain.substitution

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class SubstitutionProposal(
    val id: Long = 0,
    val orderId: Long = 0,
    val shopLocationId: Long = 0,
    val originalOfferId: Long = 0,
    val proposedOfferId: Long = 0,
    val proposedTitleFa: String = "",
    val originalPriceMinorUnits: Long = 0,
    val proposedPriceMinorUnits: Long = 0,
    val priceDeltaMinorUnits: Long = 0,
    val status: String = "PENDING",
    val expiresAt: String = "",
)

interface SubstitutionRepository {
    suspend fun listByOrder(orderId: Long): AppResult<List<SubstitutionProposal>>
    suspend fun decide(proposalId: Long, approve: Boolean): AppResult<SubstitutionProposal>
}
