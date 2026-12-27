package com.kazemieh.data.rfq

import com.kazemieh.common.AppResult
import com.kazemieh.domain.rfq.RfqQuote
import com.kazemieh.domain.rfq.RfqQuoteStatus
import com.kazemieh.domain.rfq.RfqRepository
import com.kazemieh.domain.rfq.RfqRequest
import com.kazemieh.domain.rfq.RfqStatus
import com.kazemieh.domain.rfq.RfqWithQuotes
import com.kazemieh.network.common.safeApiCall
import com.kazemieh.network.rfq.CreateRfqDto
import com.kazemieh.network.rfq.RfqApi
import com.kazemieh.network.rfq.RfqQuoteDto
import com.kazemieh.network.rfq.RfqRequestDto

class RfqRepositoryImpl(private val api: RfqApi) : RfqRepository {
    override suspend fun createRfq(
        cityId: Long?,
        clusterId: String?,
        title: String,
        description: String?,
        quantity: Int,
        idempotencyKey: String,
    ): AppResult<RfqRequest> = safeApiCall {
        api.createRfq(CreateRfqDto(cityId, clusterId, title, description, quantity, idempotencyKey)).toDomain()
    }

    override suspend fun listMyRfqs(): AppResult<List<RfqRequest>> = safeApiCall {
        api.listMyRfqs().map { it.toDomain() }
    }

    override suspend fun getRfqWithQuotes(rfqId: String): AppResult<RfqWithQuotes> = safeApiCall {
        val dto = api.getRfqWithQuotes(rfqId)
        RfqWithQuotes(dto.rfq.toDomain(), dto.quotes.map { it.toDomain() })
    }

    override suspend fun acceptQuote(rfqId: String, quoteId: String): AppResult<RfqWithQuotes> = safeApiCall {
        val dto = api.acceptQuote(rfqId, quoteId)
        RfqWithQuotes(dto.rfq.toDomain(), dto.quotes.map { it.toDomain() })
    }

    private fun RfqRequestDto.toDomain() = RfqRequest(
        id = id,
        title = title,
        description = description,
        quantity = quantity,
        status = runCatching { RfqStatus.valueOf(status) }.getOrDefault(RfqStatus.OPEN),
        acceptedQuoteId = acceptedQuoteId,
        expiresAt = expiresAt,
    )

    private fun RfqQuoteDto.toDomain() = RfqQuote(
        id = id,
        rfqId = rfqId,
        shopLocationId = shopLocationId,
        priceMinorUnits = priceMinorUnits,
        currency = currency,
        availabilityNote = availabilityNote,
        validUntil = validUntil,
        status = runCatching { RfqQuoteStatus.valueOf(status) }.getOrDefault(RfqQuoteStatus.SUBMITTED),
    )
}
