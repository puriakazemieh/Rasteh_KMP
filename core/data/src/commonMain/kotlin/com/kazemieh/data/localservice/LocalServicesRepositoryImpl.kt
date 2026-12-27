package com.kazemieh.data.localservice

import com.kazemieh.common.AppResult
import com.kazemieh.domain.localservice.LocalServiceItem
import com.kazemieh.domain.localservice.LocalServicesRepository
import com.kazemieh.domain.localservice.ServiceBookingCreated
import com.kazemieh.domain.localservice.ServicePricingType
import com.kazemieh.domain.localservice.VerifiedSpecialist
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.localservice.CreateServiceBookingDto
import com.kazemieh.network.localservice.LocalServicesApi

class LocalServicesRepositoryImpl(private val api: LocalServicesApi) : LocalServicesRepository {
    override suspend fun getCatalog(): AppResult<List<LocalServiceItem>> = safeApiCall {
        api.getCatalog().map {
            LocalServiceItem(
                id = it.id,
                title = it.title,
                description = it.description,
                baseTariffMinorUnits = it.baseTariffMinorUnits,
                currency = it.currency,
                pricingType = runCatching { ServicePricingType.valueOf(it.pricingType) }.getOrDefault(ServicePricingType.ESTIMATE),
                warrantyDays = it.warrantyDays,
            )
        }
    }

    override suspend fun getVerifiedSpecialists(): AppResult<List<VerifiedSpecialist>> = safeApiCall {
        api.getVerifiedSpecialists().map { VerifiedSpecialist(it.id, it.displayName, it.shopLocationId) }
    }

    override suspend fun createBooking(
        serviceItemId: String,
        specialistId: String,
        slotStart: String,
        slotEnd: String,
        idempotencyKey: String,
    ): AppResult<ServiceBookingCreated> = safeApiCall {
        val dto = api.createBooking(CreateServiceBookingDto(serviceItemId, specialistId, slotStart, slotEnd, idempotencyKey))
        ServiceBookingCreated(dto.booking.id, dto.booking.status, dto.booking.estimatedMinorUnits, dto.completionCode)
    }
}
