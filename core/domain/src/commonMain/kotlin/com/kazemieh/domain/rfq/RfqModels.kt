package com.kazemieh.domain.rfq

import com.kazemieh.common.AppResult

enum class RfqStatus { OPEN, QUOTED, ACCEPTED, EXPIRED, CANCELLED }
enum class RfqQuoteStatus { SUBMITTED, ACCEPTED, DECLINED, EXPIRED }

data class RfqRequest(
    val id: String,
    val title: String,
    val description: String? = null,
    val quantity: Int = 1,
    val status: RfqStatus = RfqStatus.OPEN,
    val acceptedQuoteId: String? = null,
    val expiresAt: String = "",
)

data class RfqQuote(
    val id: String,
    val rfqId: String,
    val shopLocationId: String,
    val priceMinorUnits: Long,
    val currency: String = "IRR",
    val availabilityNote: String? = null,
    val validUntil: String = "",
    val status: RfqQuoteStatus = RfqQuoteStatus.SUBMITTED,
    val shippingMinorUnits: Long = 0,
)

data class RfqWithQuotes(
    val rfq: RfqRequest,
    val quotes: List<RfqQuote>,
)

interface RfqRepository {
    suspend fun createRfq(
        cityId: Long?,
        clusterId: String?,
        title: String,
        description: String?,
        quantity: Int,
        idempotencyKey: String,
    ): AppResult<RfqRequest>

    suspend fun clusterInbox(clusterId: String): AppResult<List<RfqRequest>>
    suspend fun submitQuote(
        requestId: String, shopLocationId: String, priceMinorUnits: Long, note: String?, validHours: Int,
    ): AppResult<RfqQuote>
    suspend fun submitPricedQuote(
        requestId: String, shopLocationId: String, unitPrice: Long, shipping: Long, note: String?, validHours: Int,
    ): AppResult<RfqQuote> = AppResult.Error("Quote pricing unavailable")
    suspend fun listMyRfqs(): AppResult<List<RfqRequest>>
    suspend fun getRfqWithQuotes(rfqId: String): AppResult<RfqWithQuotes>
    suspend fun acceptQuote(rfqId: String, quoteId: String): AppResult<RfqWithQuotes>
}
