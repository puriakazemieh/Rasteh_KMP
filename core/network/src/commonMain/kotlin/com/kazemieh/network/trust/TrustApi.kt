package com.kazemieh.network.trust

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable data class SaveItemDto(val targetType: String, val targetId: String)
@Serializable data class SavedItemResponseDto(val id: String, val targetType: String, val targetId: String, val createdAt: String? = null)
@Serializable data class FollowShopDto(val shopLocationId: String, val notifyPriceDrop: Boolean = true, val notifyRestock: Boolean = true)
@Serializable data class ShopFollowResponseDto(
    val id: String, val shopLocationId: String, val notifyPriceDrop: Boolean = true,
    val notifyRestock: Boolean = true, val shopName: String? = null,
)
@Serializable data class CreateReservationDto(val offerId: String, val quantity: Int = 1, val idempotencyKey: String)
@Serializable data class ReservationDetailDto(val id: String, val offerId: String, val shopLocationId: String, val status: String, val quantity: Int, val expiresAt: String)
@Serializable data class ReservationCreatedResponseDto(val reservation: ReservationDetailDto, val visitCode: String? = null)
@Serializable data class SubmitReportDto(val targetType: String, val targetId: String, val reason: String, val detail: String? = null)
@Serializable data class HighIntentEventDto(val eventType: String, val shopLocationId: String? = null)
@Serializable data class ActivityItemResponseDto(
    val id: String, val kind: String, val status: String, val title: String,
    val shopLocationId: String? = null, val createdAt: String? = null,
    val reviewText: String? = null, val merchantReply: String? = null, val shopName: String? = null,
)

interface TrustApi {
    suspend fun saveItem(body: SaveItemDto): SavedItemResponseDto
    suspend fun unsaveItem(targetType: String, targetId: String)
    suspend fun listSaved(): List<SavedItemResponseDto>
    suspend fun listFollows(): List<ShopFollowResponseDto>
    suspend fun followShop(body: FollowShopDto): ShopFollowResponseDto
    suspend fun unfollowShop(shopLocationId: String)
    suspend fun createReservation(body: CreateReservationDto): ReservationCreatedResponseDto
    suspend fun submitReport(body: SubmitReportDto)
    suspend fun recordHighIntentEvent(body: HighIntentEventDto)
    suspend fun getActivity(page: Int = 0, size: Int = 20, kind: String? = null): List<ActivityItemResponseDto>
}

class TrustApiImpl(private val client: HttpClient) : TrustApi {
    override suspend fun saveItem(body: SaveItemDto): SavedItemResponseDto = safeApiCallRaw {
        client.post("api/v1/trust/saved") { contentType(ContentType.Application.Json); setBody(body) }
    }
    override suspend fun unsaveItem(targetType: String, targetId: String) {
        safeApiCallRaw<Unit> {
            client.delete("api/v1/trust/saved") { parameter("targetType", targetType); parameter("targetId", targetId) }
        }
    }
    override suspend fun listSaved(): List<SavedItemResponseDto> = safeApiCallRaw { client.get("api/v1/trust/saved") }
    override suspend fun listFollows(): List<ShopFollowResponseDto> = safeApiCallRaw {
        client.get("api/v1/trust/follows")
    }
    override suspend fun followShop(body: FollowShopDto): ShopFollowResponseDto = safeApiCallRaw {
        client.post("api/v1/trust/follows") { contentType(ContentType.Application.Json); setBody(body) }
    }
    override suspend fun unfollowShop(shopLocationId: String) {
        safeApiCallRaw<Unit> { client.delete("api/v1/trust/follows/$shopLocationId") }
    }
    override suspend fun createReservation(body: CreateReservationDto): ReservationCreatedResponseDto = safeApiCallRaw {
        client.post("api/v1/trust/reservations") { contentType(ContentType.Application.Json); setBody(body) }
    }
    override suspend fun submitReport(body: SubmitReportDto) {
        safeApiCallRaw<Unit> { client.post("api/v1/trust/reports") { contentType(ContentType.Application.Json); setBody(body) } }
    }
    override suspend fun recordHighIntentEvent(body: HighIntentEventDto) {
        safeApiCallRaw<Unit> { client.post("api/v1/trust/events/intent") { contentType(ContentType.Application.Json); setBody(body) } }
    }
    override suspend fun getActivity(page: Int, size: Int, kind: String?): List<ActivityItemResponseDto> = safeApiCallRaw {
        client.get("api/v1/trust/activity") { parameter("page", page); parameter("size", size); kind?.let { parameter("kind", it) } }
    }
}
