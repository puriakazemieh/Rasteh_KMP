package com.kazemieh.data.substitution

import com.kazemieh.common.AppResult
import com.kazemieh.common.map
import com.kazemieh.domain.substitution.SubstitutionProposal
import com.kazemieh.domain.substitution.SubstitutionRepository
import com.kazemieh.network.substitution.SubstitutionApi
import com.kazemieh.network.substitution.SubstitutionProposalDto

class SubstitutionRepositoryImpl(private val api: SubstitutionApi) : SubstitutionRepository {
    override suspend fun listByOrder(orderId: Long): AppResult<List<SubstitutionProposal>> =
        api.listByOrder(orderId).map { list -> list.map { it.toDomain() } }

    override suspend fun decide(proposalId: Long, approve: Boolean): AppResult<SubstitutionProposal> =
        api.decide(proposalId, approve).map { it.toDomain() }

    private fun SubstitutionProposalDto.toDomain() = SubstitutionProposal(
        id, orderId, shopLocationId, originalOfferId, proposedOfferId,
        proposedTitleFa, originalPriceMinorUnits, proposedPriceMinorUnits,
        priceDeltaMinorUnits, status, expiresAt,
    )
}
