package com.kazemieh.network.waitlist

import com.kazemieh.common.AppResult
import com.kazemieh.network.common.safeApiCall
import io.ktor.client.HttpClient
import io.ktor.client.call.body
import io.ktor.client.request.get
import kotlinx.serialization.Serializable

@Serializable
data class WaitlistTicketDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val queueNumber: Int = 0,
    val estimatedWaitMinutes: Int = 0,
    val status: String = "WAITING",
)

@Serializable
data class CheckInOfferDto(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val titleFa: String = "",
    val rewardDescriptionFa: String = "",
    val maxRedemptionsPerUser: Int = 1,
    val expiresAt: String? = null,
)

interface WaitlistApi {
    suspend fun listMyTickets(): AppResult<List<WaitlistTicketDto>>
    suspend fun listCheckInOffers(shopLocationId: Long): AppResult<List<CheckInOfferDto>>
}

class WaitlistApiImpl(private val client: HttpClient) : WaitlistApi {
    override suspend fun listMyTickets(): AppResult<List<WaitlistTicketDto>> =
        safeApiCall { client.get("/api/v1/waitlist/mine").body() }

    override suspend fun listCheckInOffers(shopLocationId: Long): AppResult<List<CheckInOfferDto>> =
        safeApiCall { client.get("/api/v1/shops/$shopLocationId/checkin-offers").body() }
}
