package com.kazemieh.network.substitution

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeHttpCall
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class SubstitutionProposalDto(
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

@Serializable
data class DecideSubstitutionRequestDto(val approve: Boolean)

interface SubstitutionApi {
    suspend fun listByOrder(orderId: Long): AppResult<List<SubstitutionProposalDto>>
    suspend fun decide(proposalId: Long, approve: Boolean): AppResult<SubstitutionProposalDto>
}

class SubstitutionApiImpl(private val client: HttpClient) : SubstitutionApi {
    override suspend fun listByOrder(orderId: Long): AppResult<List<SubstitutionProposalDto>> =
        safeHttpCall { client.get("/api/v1/orders/$orderId/substitutions") }

    override suspend fun decide(proposalId: Long, approve: Boolean): AppResult<SubstitutionProposalDto> =
        safeHttpCall {
            client.post("/api/v1/substitutions/$proposalId/decide") {
                contentType(ContentType.Application.Json)
                setBody(DecideSubstitutionRequestDto(approve))
            }
        }
}
