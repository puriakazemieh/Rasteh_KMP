package com.kazemieh.domain.localservice

import com.kazemieh.common.AppResult

enum class ServicePricingType { FIXED, ESTIMATE, QUOTE_ONLY }

data class LocalServiceItem(
    val id: String,
    val title: String,
    val description: String? = null,
    val baseTariffMinorUnits: Long,
    val currency: String = "IRR",
    val pricingType: ServicePricingType = ServicePricingType.ESTIMATE,
    val warrantyDays: Int = 7,
)

data class VerifiedSpecialist(
    val id: String,
    val displayName: String,
    val shopLocationId: String? = null,
)

data class ServiceBookingCreated(
    val id: String,
    val status: String,
    val estimatedMinorUnits: Long,
    val completionCode: String? = null,
)

interface LocalServicesRepository {
    suspend fun getCatalog(): AppResult<List<LocalServiceItem>>
    suspend fun getVerifiedSpecialists(): AppResult<List<VerifiedSpecialist>>
    suspend fun createBooking(
        serviceItemId: String,
        specialistId: String,
        slotStart: String,
        slotEnd: String,
        idempotencyKey: String,
    ): AppResult<ServiceBookingCreated>
}
