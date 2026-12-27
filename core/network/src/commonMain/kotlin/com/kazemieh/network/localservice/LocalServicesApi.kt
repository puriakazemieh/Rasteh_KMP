package com.kazemieh.network.localservice

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class LocalServiceItemDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val baseTariffMinorUnits: Long,
    val currency: String = "IRR",
    val pricingType: String = "ESTIMATE",
    val warrantyDays: Int = 7,
)

@Serializable
data class VerifiedSpecialistDto(
    val id: String,
    val displayName: String,
    val shopLocationId: String? = null,
)

@Serializable
data class CreateServiceBookingDto(
    val serviceItemId: String,
    val specialistId: String,
    val slotStart: String,
    val slotEnd: String,
    val idempotencyKey: String,
)

@Serializable
data class ServiceBookingDetailDto(
    val id: String,
    val status: String,
    val estimatedMinorUnits: Long,
)

@Serializable
data class ServiceBookingCreatedDto(
    val booking: ServiceBookingDetailDto,
    val completionCode: String? = null,
)

interface LocalServicesApi {
    suspend fun getCatalog(): List<LocalServiceItemDto>
    suspend fun getVerifiedSpecialists(): List<VerifiedSpecialistDto>
    suspend fun createBooking(body: CreateServiceBookingDto): ServiceBookingCreatedDto
}

class LocalServicesApiImpl(private val client: HttpClient) : LocalServicesApi {
    override suspend fun getCatalog(): List<LocalServiceItemDto> = safeApiCallRaw { client.get("api/v1/local-services/catalog") }
    override suspend fun getVerifiedSpecialists(): List<VerifiedSpecialistDto> = safeApiCallRaw { client.get("api/v1/local-services/specialists") }
    override suspend fun createBooking(body: CreateServiceBookingDto): ServiceBookingCreatedDto = safeApiCallRaw {
        client.post("api/v1/local-services/bookings") { contentType(ContentType.Application.Json); setBody(body) }
    }
}
