package com.kazemieh.domain.meetup

import com.kazemieh.common.AppResult
import kotlinx.serialization.Serializable

@Serializable
data class SafeMeetupSpot(
    val id: Long = 0,
    val clusterId: Long = 0,
    val titleFa: String = "",
    val addressHint: String = "",
    val latitude: Double = 0.0,
    val longitude: Double = 0.0,
    val hasCctv: Boolean = false,
    val hasSecurityDesk: Boolean = false,
    val activeHoursFa: String = "",
)

@Serializable
data class HandoverAppointment(
    val id: Long = 0,
    val conversationId: Long = 0,
    val spotId: Long = 0,
    val scheduledAt: String = "",
    val status: String = "PROPOSED",
)

interface SafeMeetupRepository {
    suspend fun listVerifiedSpots(clusterId: Long): AppResult<List<SafeMeetupSpot>>
    suspend fun listByConversation(conversationId: Long): AppResult<List<HandoverAppointment>>
    suspend fun proposeAppointment(
        conversationId: Long,
        spotId: Long,
        sellerUserId: Long,
        scheduledAt: String,
    ): AppResult<HandoverAppointment>
}
