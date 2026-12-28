package com.kazemieh.network.meetup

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
data class SafeMeetupSpotDto(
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
data class HandoverAppointmentDto(
    val id: Long = 0,
    val conversationId: Long = 0,
    val spotId: Long = 0,
    val scheduledAt: String = "",
    val status: String = "PROPOSED",
)

@Serializable
data class ProposeHandoverRequestDto(
    val conversationId: Long,
    val reservationId: Long? = null,
    val spotId: Long,
    val sellerUserId: Long,
    val scheduledAt: String,
    val checklistJson: String = "[]",
)

interface SafeMeetupApi {
    suspend fun listVerifiedSpots(clusterId: Long): AppResult<List<SafeMeetupSpotDto>>
    suspend fun listByConversation(conversationId: Long): AppResult<List<HandoverAppointmentDto>>
    suspend fun proposeAppointment(req: ProposeHandoverRequestDto): AppResult<HandoverAppointmentDto>
}

class SafeMeetupApiImpl(private val client: HttpClient) : SafeMeetupApi {
    override suspend fun listVerifiedSpots(clusterId: Long): AppResult<List<SafeMeetupSpotDto>> =
        safeHttpCall { client.get("/api/v1/clusters/$clusterId/safe-meetup-spots") }

    override suspend fun listByConversation(conversationId: Long): AppResult<List<HandoverAppointmentDto>> =
        safeHttpCall { client.get("/api/v1/handovers/conversation/$conversationId") }

    override suspend fun proposeAppointment(req: ProposeHandoverRequestDto): AppResult<HandoverAppointmentDto> =
        safeHttpCall {
            client.post("/api/v1/handovers") {
                contentType(ContentType.Application.Json)
                setBody(req)
            }
        }
}
