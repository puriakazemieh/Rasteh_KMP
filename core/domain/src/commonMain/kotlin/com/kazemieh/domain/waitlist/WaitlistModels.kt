package com.kazemieh.domain.waitlist

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class WaitlistTicket(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val queueNumber: Int = 0,
    val estimatedWaitMinutes: Int = 0,
    val status: String = "WAITING",
)

@Serializable
data class CheckInOffer(
    val id: Long = 0,
    val shopLocationId: Long = 0,
    val titleFa: String = "",
    val rewardDescriptionFa: String = "",
    val maxRedemptionsPerUser: Int = 1,
    val expiresAt: String? = null,
)

interface WaitlistRepository {
    suspend fun listMyTickets(): AppResult<List<WaitlistTicket>>
    suspend fun listCheckInOffers(shopLocationId: Long): AppResult<List<CheckInOffer>>
}
