package com.kazemieh.network.rfq

import com.kazemieh.network.common.safeApiCallRaw
import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.parameter
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.http.ContentType
import io.ktor.http.contentType
import kotlinx.serialization.Serializable

@Serializable
data class CreateRfqDto(
    val cityId: Long? = null,
    val clusterId: String? = null,
    val title: String,
    val description: String? = null,
    val quantity: Int = 1,
    val idempotencyKey: String,
)

@Serializable
data class RfqRequestDto(
    val id: String,
    val title: String,
    val description: String? = null,
    val quantity: Int = 1,
    val status: String = "OPEN",
    val acceptedQuoteId: String? = null,
    val expiresAt: String = "",
)

@Serializable
data class RfqQuoteDto(
    val id: String,
    val rfqId: String,
    val shopLocationId: String,
    val priceMinorUnits: Long,
    val currency: String = "IRR",
    val availabilityNote: String? = null,
    val validUntil: String = "",
    val status: String = "SUBMITTED",
    val shippingMinorUnits: Long = 0,
)

@Serializable
data class RfqWithQuotesDto(
    val rfq: RfqRequestDto,
    val quotes: List<RfqQuoteDto> = emptyList(),
)

@Serializable
data class SubmitQuoteDto(
    val shopLocationId: String,
    val priceMinorUnits: Long,
    val availabilityNote: String?,
    val validHours: Int,
    val shippingMinorUnits: Long = 0,
    val unitPriceMinorUnits: Long? = null,
)

interface RfqApi {
    suspend fun clusterInbox(clusterId: String): List<RfqRequestDto>
    suspend fun submitQuote(requestId: String, body: SubmitQuoteDto): RfqQuoteDto
    suspend fun createRfq(body: CreateRfqDto): RfqRequestDto
    suspend fun listMyRfqs(): List<RfqRequestDto>
    suspend fun getRfqWithQuotes(rfqId: String): RfqWithQuotesDto
    suspend fun acceptQuote(rfqId: String, quoteId: String): RfqWithQuotesDto
}

class RfqApiImpl(private val client: HttpClient) : RfqApi {
    override suspend fun clusterInbox(clusterId: String): List<RfqRequestDto> = safeApiCallRaw {
        client.get("api/v1/rfqs/inbox") { parameter("clusterId", clusterId) }
    }
    override suspend fun submitQuote(requestId: String, body: SubmitQuoteDto): RfqQuoteDto = safeApiCallRaw {
        client.post("api/v1/rfqs/$requestId/quotes") {
            contentType(ContentType.Application.Json)
            setBody(body)
        }
    }
    override suspend fun createRfq(body: CreateRfqDto): RfqRequestDto = safeApiCallRaw {
        client.post("api/v1/rfqs") { contentType(ContentType.Application.Json); setBody(body) }
    }
    override suspend fun listMyRfqs(): List<RfqRequestDto> = safeApiCallRaw { client.get("api/v1/rfqs/mine") }
    override suspend fun getRfqWithQuotes(rfqId: String): RfqWithQuotesDto = safeApiCallRaw { client.get("api/v1/rfqs/$rfqId") }
    override suspend fun acceptQuote(rfqId: String, quoteId: String): RfqWithQuotesDto = safeApiCallRaw {
        client.post("api/v1/rfqs/$rfqId/quotes/$quoteId/accept")
    }
}
